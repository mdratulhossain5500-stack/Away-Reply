package com.example.domain

import com.example.data.model.AutoReplySettings
import com.example.data.model.ReplyOutcome
import java.util.concurrent.ConcurrentHashMap

data class IncomingNotificationSignal(
    val packageName: String,
    val conversationKey: String,
    val chatLabel: String,
    val isGroup: Boolean,
    val hasReplyAction: Boolean,
    val isContentHiddenOrRedacted: Boolean,
    val isScreenInteractive: Boolean
)

sealed interface ReplyDecision {
    data class SendReply(val text: String, val reason: String) : ReplyDecision
    data class Skip(val outcome: ReplyOutcome, val reason: String) : ReplyDecision
    data object IgnoreSilently : ReplyDecision
}

/**
 * Pure Kotlin decision engine for evaluating whether an incoming messaging notification
 * should receive an automatic reply. Easy to unit test and reused by the Rule Simulator.
 */
object ReplyPolicyEngine {

    fun evaluate(
        signal: IncomingNotificationSignal,
        settings: AutoReplySettings,
        lastReplyTimestampMillis: Long?,
        nowMillis: Long,
        ownPackageName: String
    ): ReplyDecision {
        if (!settings.isEnabled) return ReplyDecision.IgnoreSilently
        if (signal.packageName == ownPackageName) return ReplyDecision.IgnoreSilently
        if (signal.packageName !in settings.enabledPackages) return ReplyDecision.IgnoreSilently

        if (signal.isContentHiddenOrRedacted) {
            return ReplyDecision.Skip(
                outcome = ReplyOutcome.BLOCKED_HIDDEN_CONTENT,
                reason = "Message preview hidden by app lock or OS privacy settings"
            )
        }

        if (!signal.hasReplyAction) {
            return ReplyDecision.Skip(
                outcome = ReplyOutcome.BLOCKED_NO_REPLY_ACTION,
                reason = "No inline reply button attached (check app lock or notification settings)"
            )
        }

        if (signal.isGroup && !settings.replyToGroups) {
            return ReplyDecision.Skip(
                outcome = ReplyOutcome.SKIPPED_GROUP_DISABLED,
                reason = "Group chat replies are turned off"
            )
        }

        if (settings.onlyWhenScreenOff && signal.isScreenInteractive) {
            return ReplyDecision.Skip(
                outcome = ReplyOutcome.SKIPPED_SCREEN_ON,
                reason = "Paused because your screen is currently on"
            )
        }

        val cooldownMs = settings.cooldownOption.millis
        if (lastReplyTimestampMillis != null) {
            val elapsed = nowMillis - lastReplyTimestampMillis
            if (elapsed in 0 until cooldownMs) {
                val remainingMinutes = ((cooldownMs - elapsed) + 59_999L) / 60_000L
                return ReplyDecision.Skip(
                    outcome = ReplyOutcome.SKIPPED_COOLDOWN,
                    reason = "Cooldown active (${remainingMinutes}m left)"
                )
            }
        }

        val message = settings.buildOutgoingMessage(isGroup = signal.isGroup)
        if (message.isBlank()) {
            return ReplyDecision.Skip(
                outcome = ReplyOutcome.FAILED,
                reason = "Away message text is empty"
            )
        }

        return ReplyDecision.SendReply(
            text = message,
            reason = if (signal.isGroup) "Replied to group chat" else "Replied via notification"
        )
    }
}

/**
 * Thread-safe per-conversation cooldown tracker that prevents rapid-fire replies
 * and duplicate notification loops.
 */
class CooldownTracker {
    private val lastRepliedAt = ConcurrentHashMap<String, Long>()
    private val lastAnyNotificationHash = ConcurrentHashMap<String, Long>()

    fun lastReplyTime(conversationKey: String): Long? = lastRepliedAt[conversationKey]

    fun recordReply(conversationKey: String, timestampMillis: Long = System.currentTimeMillis()) {
        lastRepliedAt[conversationKey] = timestampMillis
    }

    /**
     * Suppresses identical duplicate notification updates emitted within [windowMillis]
     * (common when WhatsApp/Telegram re-posts the same message summary).
     */
    fun isDuplicateBurst(
        burstKey: String,
        nowMillis: Long = System.currentTimeMillis(),
        windowMillis: Long = 2_500L
    ): Boolean {
        val previous = lastAnyNotificationHash.put(burstKey, nowMillis)
        return previous != null && (nowMillis - previous) in 0 until windowMillis
    }

    fun clear() {
        lastRepliedAt.clear()
        lastAnyNotificationHash.clear()
    }
}
