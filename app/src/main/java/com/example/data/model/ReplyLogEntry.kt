package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class ReplyOutcome {
    SENT,
    SKIPPED_COOLDOWN,
    SKIPPED_GROUP_DISABLED,
    SKIPPED_SCREEN_ON,
    BLOCKED_HIDDEN_CONTENT,
    BLOCKED_NO_REPLY_ACTION,
    FAILED
}

/**
 * Local-only audit row stored on device. Never stores incoming message body text.
 */
@Entity(tableName = "reply_logs")
data class ReplyLogEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val packageName: String,
    val appName: String,
    val chatLabel: String,
    val isGroup: Boolean,
    val outcome: String,
    val detail: String,
    val timestampMillis: Long = System.currentTimeMillis()
) {
    val outcomeEnum: ReplyOutcome
        get() = runCatching { ReplyOutcome.valueOf(outcome) }.getOrDefault(ReplyOutcome.FAILED)
}
