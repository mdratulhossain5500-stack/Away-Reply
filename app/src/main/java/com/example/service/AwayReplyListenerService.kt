package com.example.service

import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import android.os.PowerManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.RemoteInput
import com.example.AwayReplyApp
import com.example.data.model.ReplyLogEntry
import com.example.data.model.ReplyOutcome
import com.example.data.model.SupportedAppsCatalog
import com.example.domain.IncomingNotificationSignal
import com.example.domain.ReplyDecision
import com.example.domain.ReplyPolicyEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Lightweight, privacy-first NotificationListenerService that replies directly via Android's
 * RemoteInput inline reply action without opening the target app or touching the network.
 */
class AwayReplyListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onListenerConnected() {
        super.onListenerConnected()
        _isConnected.value = true
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        _isConnected.value = false
    }

    override fun onDestroy() {
        _isConnected.value = false
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val app = application as? AwayReplyApp ?: return
        val container = app.container

        val parsed = NotificationReplyExtractor.extract(sbn) ?: return
        if (parsed.isSelfMessage) return

        // Fast-path duplicate burst filter before launching coroutine
        if (container.cooldownTracker.isDuplicateBurst(parsed.dedupeFingerprint)) {
            return
        }

        serviceScope.launch {
            val settings = container.settingsStore.settingsFlow.first()
            val now = System.currentTimeMillis()
            val powerManager = getSystemService(PowerManager::class.java)
            val isScreenOn = powerManager?.isInteractive ?: false

            val signal = IncomingNotificationSignal(
                packageName = parsed.packageName,
                conversationKey = parsed.conversationKey,
                chatLabel = parsed.chatLabel,
                isGroup = parsed.isGroup,
                hasReplyAction = parsed.replyAction != null,
                isContentHiddenOrRedacted = parsed.isContentHiddenOrRedacted,
                isScreenInteractive = isScreenOn
            )

            val lastReplyAt = container.cooldownTracker.lastReplyTime(parsed.conversationKey)
            val decision = ReplyPolicyEngine.evaluate(
                signal = signal,
                settings = settings,
                lastReplyTimestampMillis = lastReplyAt,
                nowMillis = now,
                ownPackageName = packageName
            )

            val displayLabel = if (settings.logSenderLabels) {
                parsed.chatLabel
            } else {
                if (parsed.isGroup) "Group chat" else "Private chat"
            }

            when (decision) {
                is ReplyDecision.IgnoreSilently -> Unit
                is ReplyDecision.Skip -> {
                    container.replyActivityRepository.recordEvent(
                        ReplyLogEntry(
                            packageName = parsed.packageName,
                            appName = SupportedAppsCatalog.displayNameFor(parsed.packageName),
                            chatLabel = displayLabel,
                            isGroup = parsed.isGroup,
                            outcome = decision.outcome.name,
                            detail = decision.reason,
                            timestampMillis = now
                        )
                    )
                }
                is ReplyDecision.SendReply -> {
                    val replyAction = parsed.replyAction ?: return@launch
                    val sendResult = sendInlineReply(replyAction, decision.text)
                    if (sendResult.isSuccess) {
                        container.cooldownTracker.recordReply(parsed.conversationKey, now)
                        container.replyActivityRepository.recordEvent(
                            ReplyLogEntry(
                                packageName = parsed.packageName,
                                appName = SupportedAppsCatalog.displayNameFor(parsed.packageName),
                                chatLabel = displayLabel,
                                isGroup = parsed.isGroup,
                                outcome = ReplyOutcome.SENT.name,
                                detail = decision.reason,
                                timestampMillis = now
                            )
                        )
                    } else {
                        val reason = sendResult.exceptionOrNull()?.let {
                            if (it is PendingIntent.CanceledException) {
                                "Notification reply expired before sending"
                            } else {
                                "Could not send reply (${it.javaClass.simpleName})"
                            }
                        } ?: "Failed to dispatch notification reply"

                        container.replyActivityRepository.recordEvent(
                            ReplyLogEntry(
                                packageName = parsed.packageName,
                                appName = SupportedAppsCatalog.displayNameFor(parsed.packageName),
                                chatLabel = displayLabel,
                                isGroup = parsed.isGroup,
                                outcome = ReplyOutcome.FAILED.name,
                                detail = reason,
                                timestampMillis = now
                            )
                        )
                    }
                }
            }
        }
    }

    private fun sendInlineReply(action: ExtractedReplyAction, replyText: String): Result<Unit> {
        return runCatching {
            val fillInIntent = Intent()
            val resultsBundle = Bundle()
            for (input in action.remoteInputs) {
                resultsBundle.putCharSequence(input.resultKey, replyText)
            }
            RemoteInput.addResultsToIntent(
                action.remoteInputs.toTypedArray(),
                fillInIntent,
                resultsBundle
            )
            action.actionIntent.send(this, 0, fillInIntent)
        }
    }

    companion object {
        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()
    }
}
