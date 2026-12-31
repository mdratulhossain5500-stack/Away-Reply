package com.example.service

import android.app.Notification
import android.app.PendingIntent
import android.os.Build
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput

data class ExtractedReplyAction(
    val actionIntent: PendingIntent,
    val remoteInputs: List<RemoteInput>,
    val actionTitle: String
)

data class ParsedMessagingNotification(
    val packageName: String,
    val conversationKey: String,
    val chatLabel: String,
    val isGroup: Boolean,
    val isSelfMessage: Boolean,
    val isContentHiddenOrRedacted: Boolean,
    val replyAction: ExtractedReplyAction?,
    val dedupeFingerprint: String
)

/**
 * Extracts inline RemoteInput reply actions, MessagingStyle metadata, group conversation
 * flags, and privacy/lock-screen redaction heuristics from messaging notifications.
 */
object NotificationReplyExtractor {

    private val redactedTextMarkers = listOf(
        "sensitive notification content hidden",
        "contents hidden",
        "content hidden",
        "notification content hidden",
        "unlock to view",
        "messages hidden",
        "hidden content"
    )

    private val genericSummaryRegex = Regex("""^\d+\s+new\s+messages?(\s+from\s+\d+\s+chats?)?$""", RegexOption.IGNORE_CASE)

    fun extract(sbn: StatusBarNotification): ParsedMessagingNotification? {
        val notification = sbn.notification ?: return null

        // Ignore ongoing events (e.g., active calls, media players) and group container summaries
        val flags = notification.flags
        if ((flags and Notification.FLAG_ONGOING_EVENT) != 0) return null
        if ((flags and Notification.FLAG_GROUP_SUMMARY) != 0) return null

        // Prefer messaging category or notifications that expose MessagingStyle / inline replies
        val extras = notification.extras ?: return null
        val messagingStyle = runCatching {
            NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(notification)
        }.getOrNull()

        val replyAction = findReplyAction(notification)
        val isMessagingCategory = notification.category == Notification.CATEGORY_MESSAGE

        if (!isMessagingCategory && messagingStyle == null && replyAction == null) {
            return null
        }

        val rawTitle = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)
            ?.toString()?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()

        val latestMessage = messagingStyle?.messages?.lastOrNull()
        val rawText = latestMessage?.text?.toString()?.trim()
            ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim()
            ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()

        val isSelfMessage = isLikelyFromSelf(messagingStyle, latestMessage)

        val isGroupExtra = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            extras.getBoolean(Notification.EXTRA_IS_GROUP_CONVERSATION, false)
        } else {
            false
        }
        val isGroup = isGroupExtra ||
            messagingStyle?.isGroupConversation == true ||
            looksLikeGroupTitle(rawTitle)

        val hiddenOrRedacted = isContentLikelyHidden(rawTitle, rawText, notification)
        val chatLabel = cleanChatLabel(rawTitle, isGroup)

        val stableConversationKey = "${sbn.packageName}|${sbn.key.ifBlank { chatLabel.lowercase() }}"
        val fingerprint = "${sbn.packageName}|$chatLabel|${latestMessage?.timestamp ?: sbn.postTime}|${rawText.hashCode()}"

        return ParsedMessagingNotification(
            packageName = sbn.packageName,
            conversationKey = stableConversationKey,
            chatLabel = chatLabel.ifBlank { if (isGroup) "Group chat" else "Direct chat" },
            isGroup = isGroup,
            isSelfMessage = isSelfMessage,
            isContentHiddenOrRedacted = hiddenOrRedacted,
            replyAction = replyAction,
            dedupeFingerprint = fingerprint
        )
    }

    private fun isLikelyFromSelf(
        style: NotificationCompat.MessagingStyle?,
        latestMessage: NotificationCompat.MessagingStyle.Message?
    ): Boolean {
        if (style == null || latestMessage == null) return false
        val sender = latestMessage.person ?: return false
        val selfUser = style.user
        if (sender.key != null && selfUser.key != null && sender.key == selfUser.key) {
            return true
        }
        val senderName = sender.name?.toString()?.trim()
        val selfName = selfUser.name?.toString()?.trim()
        return !senderName.isNullOrEmpty() &&
            !selfName.isNullOrEmpty() &&
            senderName.equals(selfName, ignoreCase = true)
    }

    private fun looksLikeGroupTitle(title: String): Boolean {
        if (title.isBlank()) return false
        // WhatsApp legacy style "Group Name (3 messages): Sender" or "Sender @ Group Name"
        if (title.contains(" @ ") || title.contains(" messages):")) return true
        return false
    }

    private fun cleanChatLabel(rawTitle: String, isGroup: Boolean): String {
        if (rawTitle.isBlank()) return if (isGroup) "Group chat" else "Direct chat"
        return rawTitle
            .replace(Regex("""\s*\(\d+\s+messages?\).*$""", RegexOption.IGNORE_CASE), "")
            .trim()
            .take(64)
    }

    private fun isContentLikelyHidden(
        title: String,
        text: String,
        notification: Notification
    ): Boolean {
        val combined = "$title $text".lowercase()
        if (redactedTextMarkers.any { combined.contains(it) }) return true
        if (text.isBlank()) return true
        if (genericSummaryRegex.matches(text)) return true
        // Android publicVersion fallback with VISIBILITY_PRIVATE when extras are stripped
        if (notification.visibility == Notification.VISIBILITY_SECRET) return true
        return false
    }

    private fun findReplyAction(notification: Notification): ExtractedReplyAction? {
        val candidates = mutableListOf<ExtractedReplyAction>()

        // 1. Standard notification actions
        val standardCount = NotificationCompat.getActionCount(notification)
        for (index in 0 until standardCount) {
            val action = NotificationCompat.getAction(notification, index) ?: continue
            val intent = action.actionIntent ?: continue
            val inputs = action.remoteInputs?.filter { !it.resultKey.isNullOrBlank() }.orEmpty()
            if (inputs.isNotEmpty()) {
                candidates.add(
                    ExtractedReplyAction(
                        actionIntent = intent,
                        remoteInputs = inputs,
                        actionTitle = action.title?.toString().orEmpty()
                    )
                )
            }
        }

        // 2. WearableExtender actions (used by WhatsApp, Messenger, Telegram, Signal on several builds)
        val wearableActions = NotificationCompat.WearableExtender(notification).actions
        for (action in wearableActions) {
            val intent = action.actionIntent ?: continue
            val inputs = action.remoteInputs?.filter { !it.resultKey.isNullOrBlank() }.orEmpty()
            if (inputs.isNotEmpty()) {
                candidates.add(
                    ExtractedReplyAction(
                        actionIntent = intent,
                        remoteInputs = inputs,
                        actionTitle = action.title?.toString().orEmpty()
                    )
                )
            }
        }

        // Prefer explicitly named reply actions if multiple RemoteInput actions exist
        return candidates.firstOrNull { candidate ->
            val lower = candidate.actionTitle.lowercase()
            lower.contains("reply") || lower.contains("respond") || lower.contains("message")
        } ?: candidates.firstOrNull()
    }
}
