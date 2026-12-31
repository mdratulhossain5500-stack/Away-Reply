package com.example.data.model

/**
 * Metadata for messaging apps supported by AwayReply's notification-based reply engine.
 */
data class SupportedMessagingApp(
    val packageName: String,
    val displayName: String,
    val shortCode: String,
    val supportsGroupReply: Boolean = true,
    val defaultEnabled: Boolean = false,
    val note: String? = null
)

object SupportedAppsCatalog {
    val all: List<SupportedMessagingApp> = listOf(
        SupportedMessagingApp(
            packageName = "com.whatsapp",
            displayName = "WhatsApp",
            shortCode = "WA",
            supportsGroupReply = true,
            defaultEnabled = true,
            note = "If Fingerprint/App Lock is enabled, turn on \"Show content in notifications\" so replies stay available."
        ),
        SupportedMessagingApp(
            packageName = "com.whatsapp.w4b",
            displayName = "WhatsApp Business",
            shortCode = "WB",
            supportsGroupReply = true,
            defaultEnabled = false,
            note = "Uses the same quick-reply mechanism as WhatsApp. Avoid running duplicate away messages inside Business tools."
        ),
        SupportedMessagingApp(
            packageName = "com.facebook.orca",
            displayName = "Messenger",
            shortCode = "MS",
            supportsGroupReply = true,
            defaultEnabled = true,
            note = "Keep notification previews visible so Messenger attaches the quick-reply action."
        ),
        SupportedMessagingApp(
            packageName = "org.thoughtcrime.securesms",
            displayName = "Signal",
            shortCode = "SG",
            supportsGroupReply = true,
            defaultEnabled = true,
            note = "Set Signal → Notifications → Show to \"Name and message\" (Screen Lock can still stay on for the app itself)."
        ),
        SupportedMessagingApp(
            packageName = "org.telegram.messenger",
            displayName = "Telegram",
            shortCode = "TG",
            supportsGroupReply = true,
            defaultEnabled = true,
            note = "Ensure Background Notifications are on and message previews aren't hidden by passcode lock."
        ),
        SupportedMessagingApp(
            packageName = "org.thunderdog.challegram",
            displayName = "Telegram X",
            shortCode = "TX",
            supportsGroupReply = true,
            defaultEnabled = false,
            note = "Supports direct notification replies for private and group chats."
        ),
        SupportedMessagingApp(
            packageName = "com.facebook.mlite",
            displayName = "Messenger Lite",
            shortCode = "ML",
            supportsGroupReply = true,
            defaultEnabled = false
        ),
        SupportedMessagingApp(
            packageName = "com.google.android.apps.messaging",
            displayName = "Google Messages (SMS)",
            shortCode = "SM",
            supportsGroupReply = true,
            defaultEnabled = false,
            note = "Works for SMS/RCS notifications that include an inline Reply button."
        ),
        SupportedMessagingApp(
            packageName = "com.viber.voip",
            displayName = "Viber",
            shortCode = "VB",
            supportsGroupReply = true,
            defaultEnabled = false
        ),
        SupportedMessagingApp(
            packageName = "jp.naver.line.android",
            displayName = "LINE",
            shortCode = "LN",
            supportsGroupReply = true,
            defaultEnabled = false
        ),
        SupportedMessagingApp(
            packageName = "com.discord",
            displayName = "Discord",
            shortCode = "DC",
            supportsGroupReply = true,
            defaultEnabled = false,
            note = "Direct messages and server mentions work when inline reply is enabled."
        )
    )

    val byPackage: Map<String, SupportedMessagingApp> = all.associateBy { it.packageName }

    val defaultEnabledPackages: Set<String> =
        all.filter { it.defaultEnabled }.mapTo(linkedSetOf()) { it.packageName }

    fun displayNameFor(packageName: String): String =
        byPackage[packageName]?.displayName ?: packageName
}
