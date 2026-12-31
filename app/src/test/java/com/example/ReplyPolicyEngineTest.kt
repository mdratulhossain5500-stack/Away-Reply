package com.example

import com.example.data.model.AutoReplySettings
import com.example.data.model.CooldownOption
import com.example.data.model.ReplyOutcome
import com.example.domain.CooldownTracker
import com.example.domain.IncomingNotificationSignal
import com.example.domain.ReplyDecision
import com.example.domain.ReplyPolicyEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReplyPolicyEngineTest {

    private val baseSettings = AutoReplySettings(
        isEnabled = true,
        replyMessage = "Away right now",
        groupReplyMessage = "Away from group",
        useSeparateGroupMessage = true,
        includePrefix = true,
        replyToGroups = false,
        onlyWhenScreenOff = false,
        cooldownMinutes = CooldownOption.FIFTEEN_MIN.minutes,
        enabledPackages = setOf("com.whatsapp", "org.thoughtcrime.securesms")
    )

    private val directWhatsAppSignal = IncomingNotificationSignal(
        packageName = "com.whatsapp",
        conversationKey = "com.whatsapp|alex",
        chatLabel = "Alex",
        isGroup = false,
        hasReplyAction = true,
        isContentHiddenOrRedacted = false,
        isScreenInteractive = false
    )

    @Test
    fun sendsPrefixedReplyForEnabledDirectChat() {
        val decision = ReplyPolicyEngine.evaluate(
            signal = directWhatsAppSignal,
            settings = baseSettings,
            lastReplyTimestampMillis = null,
            nowMillis = 10_000L,
            ownPackageName = "com.aistudio.awayreply.krtvmn"
        )
        assertTrue(decision is ReplyDecision.SendReply)
        assertEquals("[Auto-reply] Away right now", (decision as ReplyDecision.SendReply).text)
    }

    @Test
    fun ignoresDisabledPackageAndOwnPackage() {
        val disabledDecision = ReplyPolicyEngine.evaluate(
            signal = directWhatsAppSignal.copy(packageName = "com.discord"),
            settings = baseSettings,
            lastReplyTimestampMillis = null,
            nowMillis = 10_000L,
            ownPackageName = "com.aistudio.awayreply.krtvmn"
        )
        assertEquals(ReplyDecision.IgnoreSilently, disabledDecision)

        val selfDecision = ReplyPolicyEngine.evaluate(
            signal = directWhatsAppSignal.copy(packageName = "com.aistudio.awayreply.krtvmn"),
            settings = baseSettings,
            lastReplyTimestampMillis = null,
            nowMillis = 10_000L,
            ownPackageName = "com.aistudio.awayreply.krtvmn"
        )
        assertEquals(ReplyDecision.IgnoreSilently, selfDecision)
    }

    @Test
    fun skipsGroupWhenDisabledAndUsesSeparateGroupMessageWhenEnabled() {
        val groupSignal = directWhatsAppSignal.copy(isGroup = true, chatLabel = "Team Chat")

        val skipped = ReplyPolicyEngine.evaluate(
            signal = groupSignal,
            settings = baseSettings,
            lastReplyTimestampMillis = null,
            nowMillis = 10_000L,
            ownPackageName = "com.aistudio.awayreply.krtvmn"
        )
        assertTrue(skipped is ReplyDecision.Skip)
        assertEquals(ReplyOutcome.SKIPPED_GROUP_DISABLED, (skipped as ReplyDecision.Skip).outcome)

        val sent = ReplyPolicyEngine.evaluate(
            signal = groupSignal,
            settings = baseSettings.copy(replyToGroups = true, includePrefix = false),
            lastReplyTimestampMillis = null,
            nowMillis = 10_000L,
            ownPackageName = "com.aistudio.awayreply.krtvmn"
        )
        assertTrue(sent is ReplyDecision.SendReply)
        assertEquals("Away from group", (sent as ReplyDecision.SendReply).text)
    }

    @Test
    fun blocksHiddenContentAndMissingReplyAction() {
        val hidden = ReplyPolicyEngine.evaluate(
            signal = directWhatsAppSignal.copy(isContentHiddenOrRedacted = true),
            settings = baseSettings,
            lastReplyTimestampMillis = null,
            nowMillis = 10_000L,
            ownPackageName = "com.aistudio.awayreply.krtvmn"
        )
        assertEquals(ReplyOutcome.BLOCKED_HIDDEN_CONTENT, (hidden as ReplyDecision.Skip).outcome)

        val noAction = ReplyPolicyEngine.evaluate(
            signal = directWhatsAppSignal.copy(hasReplyAction = false),
            settings = baseSettings,
            lastReplyTimestampMillis = null,
            nowMillis = 10_000L,
            ownPackageName = "com.aistudio.awayreply.krtvmn"
        )
        assertEquals(ReplyOutcome.BLOCKED_NO_REPLY_ACTION, (noAction as ReplyDecision.Skip).outcome)
    }

    @Test
    fun enforcesCooldownAndDuplicateBurstGuard() {
        val skipped = ReplyPolicyEngine.evaluate(
            signal = directWhatsAppSignal,
            settings = baseSettings,
            lastReplyTimestampMillis = 10_000L,
            nowMillis = 10_000L + 60_000L,
            ownPackageName = "com.aistudio.awayreply.krtvmn"
        )
        assertEquals(ReplyOutcome.SKIPPED_COOLDOWN, (skipped as ReplyDecision.Skip).outcome)

        val allowedAfterCooldown = ReplyPolicyEngine.evaluate(
            signal = directWhatsAppSignal,
            settings = baseSettings,
            lastReplyTimestampMillis = 10_000L,
            nowMillis = 10_000L + CooldownOption.FIFTEEN_MIN.millis,
            ownPackageName = "com.aistudio.awayreply.krtvmn"
        )
        assertTrue(allowedAfterCooldown is ReplyDecision.SendReply)

        val tracker = CooldownTracker()
        assertFalse(tracker.isDuplicateBurst("k1", nowMillis = 1_000L))
        assertTrue(tracker.isDuplicateBurst("k1", nowMillis = 2_000L))
        assertFalse(tracker.isDuplicateBurst("k1", nowMillis = 5_000L))
    }

    @Test
    fun skipsWhenScreenOnIfOnlyWhenScreenOffEnabled() {
        val skipped = ReplyPolicyEngine.evaluate(
            signal = directWhatsAppSignal.copy(isScreenInteractive = true),
            settings = baseSettings.copy(onlyWhenScreenOff = true),
            lastReplyTimestampMillis = null,
            nowMillis = 10_000L,
            ownPackageName = "com.aistudio.awayreply.krtvmn"
        )
        assertEquals(ReplyOutcome.SKIPPED_SCREEN_ON, (skipped as ReplyDecision.Skip).outcome)
    }
}
