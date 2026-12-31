package com.example.data.model

enum class CooldownOption(val minutes: Int, val label: String) {
    ONE_MIN(1, "1 min"),
    FIVE_MIN(5, "5 min"),
    FIFTEEN_MIN(15, "15 min"),
    THIRTY_MIN(30, "30 min"),
    ONE_HOUR(60, "1 hour"),
    SIX_HOURS(360, "6 hours"),
    ONE_DAY(1440, "24 hours");

    val millis: Long get() = minutes * 60_000L

    companion object {
        fun fromMinutes(minutes: Int): CooldownOption =
            entries.firstOrNull { it.minutes == minutes } ?: FIFTEEN_MIN
    }
}

data class ReplyTemplate(
    val id: String,
    val label: String,
    val message: String,
    val groupMessage: String
)

object ReplyTemplates {
    val all: List<ReplyTemplate> = listOf(
        ReplyTemplate(
            id = "away",
            label = "Away",
            message = "I'm away from my phone right now and will get back to you soon.",
            groupMessage = "I'm currently away and will catch up on this group chat shortly."
        ),
        ReplyTemplate(
            id = "driving",
            label = "Driving",
            message = "I'm driving right now and can't check messages. I'll reply once I've parked safely.",
            groupMessage = "I'm driving right now and will catch up here once I stop."
        ),
        ReplyTemplate(
            id = "meeting",
            label = "In a meeting",
            message = "I'm in a meeting at the moment. Please call if it's urgent — otherwise I'll reply afterward.",
            groupMessage = "I'm in a meeting right now and will check this thread afterward."
        ),
        ReplyTemplate(
            id = "sleeping",
            label = "Sleeping",
            message = "I'm asleep right now with notifications silenced. I'll read and reply in the morning.",
            groupMessage = "Offline for the night — I'll catch up in the morning."
        ),
        ReplyTemplate(
            id = "focus",
            label = "Focus mode",
            message = "Taking a break from messages to focus right now. I'll respond when I'm back online.",
            groupMessage = "Stepped away to focus — I'll catch up here later."
        ),
        ReplyTemplate(
            id = "vacation",
            label = "On vacation",
            message = "I'm currently away on vacation with limited phone access. I'll reply when I'm back!",
            groupMessage = "Away on vacation right now — I'll catch up when I return."
        )
    )
}

data class AutoReplySettings(
    val isEnabled: Boolean = false,
    val replyMessage: String = DEFAULT_REPLY_MESSAGE,
    val useSeparateGroupMessage: Boolean = false,
    val groupReplyMessage: String = DEFAULT_GROUP_MESSAGE,
    val includePrefix: Boolean = true,
    val replyToGroups: Boolean = false,
    val onlyWhenScreenOff: Boolean = false,
    val cooldownMinutes: Int = CooldownOption.FIFTEEN_MIN.minutes,
    val enabledPackages: Set<String> = SupportedAppsCatalog.defaultEnabledPackages,
    val logSenderLabels: Boolean = true
) {
    val cooldownOption: CooldownOption
        get() = CooldownOption.fromMinutes(cooldownMinutes)

    fun buildOutgoingMessage(isGroup: Boolean, prefixText: String = DEFAULT_PREFIX): String {
        val base = if (isGroup && useSeparateGroupMessage && groupReplyMessage.isNotBlank()) {
            groupReplyMessage.trim()
        } else {
            replyMessage.trim()
        }
        if (base.isEmpty()) return ""
        return if (includePrefix && !base.startsWith(prefixText, ignoreCase = true)) {
            "$prefixText $base"
        } else {
            base
        }
    }

    companion object {
        const val DEFAULT_PREFIX = "[Auto-reply]"
        const val DEFAULT_REPLY_MESSAGE =
            "I'm away from my phone right now and will get back to you soon."
        const val DEFAULT_GROUP_MESSAGE =
            "I'm currently away and will catch up on this group chat shortly."
    }
}
