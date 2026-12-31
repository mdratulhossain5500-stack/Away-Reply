package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AutoReplySettings
import com.example.data.model.SupportedAppsCatalog
import com.example.domain.IncomingNotificationSignal
import com.example.domain.ReplyDecision
import com.example.domain.ReplyPolicyEngine

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LockAndPrivacyGuideSheet(
    onDismiss: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenAppInfo: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.privacy_dialog_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            GuidePoint(
                icon = Icons.Rounded.Fingerprint,
                title = "WhatsApp, Signal & Messenger app lock",
                body = "When Fingerprint Lock or Screen Lock hides message previews, Android does not attach a Reply button to the notification. You can keep the app locked while allowing notification content inside each app's Notification settings."
            )

            GuidePoint(
                icon = Icons.Rounded.Lock,
                title = "Android 13+ \"Restricted settings\"",
                body = "If AwayReply was installed outside a store, Android may grey out Notification Access. Open App Info → tap the top-right ⋮ menu → choose \"Allow restricted settings\", then enable Notification Access."
            )

            GuidePoint(
                icon = Icons.Rounded.PrivacyTip,
                title = "Android 15+ sensitive content redaction",
                body = "Android 15 automatically hides notifications that look like verification codes (OTPs) from listener services. Regular chats still work normally; AwayReply skips redacted alerts safely instead of replying blindly."
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            GuidePoint(
                icon = Icons.Rounded.Shield,
                title = "Privacy by design",
                body = "AwayReply has no internet permission, no analytics, no ads, and no cloud sync. All settings and optional activity logs stay strictly on your device. Incoming message bodies are never stored."
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenAppInfo()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.setup_open_app_info))
                }
                Button(
                    onClick = {
                        onDismiss()
                        onOpenNotificationSettings()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.setup_open_settings))
                }
            }
        }
    }
}

@Composable
private fun GuidePoint(
    icon: ImageVector,
    title: String,
    body: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RuleSimulatorSheet(
    settings: AutoReplySettings,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val previewApps = remember { SupportedAppsCatalog.all.take(4) }

    var selectedPkg by remember { mutableStateOf(previewApps.first().packageName) }
    var isGroup by remember { mutableStateOf(false) }
    var isHidden by remember { mutableStateOf(false) }
    var isScreenOn by remember { mutableStateOf(false) }

    val decision = remember(settings, selectedPkg, isGroup, isHidden, isScreenOn) {
        ReplyPolicyEngine.evaluate(
            signal = IncomingNotificationSignal(
                packageName = selectedPkg,
                conversationKey = "sim",
                chatLabel = if (isGroup) "Weekend Plans" else "Alex",
                isGroup = isGroup,
                hasReplyAction = !isHidden,
                isContentHiddenOrRedacted = isHidden,
                isScreenInteractive = isScreenOn
            ),
            settings = settings.copy(isEnabled = true),
            lastReplyTimestampMillis = null,
            nowMillis = System.currentTimeMillis(),
            ownPackageName = "com.example"
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.sim_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = stringResource(R.string.sim_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = stringResource(R.string.sim_app_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                previewApps.forEach { app ->
                    FilterChip(
                        selected = selectedPkg == app.packageName,
                        onClick = { selectedPkg = app.packageName },
                        label = { Text(app.displayName) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            SimulatorToggleRow(stringResource(R.string.sim_group_toggle), isGroup) { isGroup = it }
            SimulatorToggleRow(stringResource(R.string.sim_hidden_toggle), isHidden) { isHidden = it }
            SimulatorToggleRow(stringResource(R.string.sim_screen_toggle), isScreenOn) { isScreenOn = it }

            val isSend = decision is ReplyDecision.SendReply
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = if (isSend) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                border = BorderStroke(
                    1.dp,
                    if (isSend) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    }
                )
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = when (decision) {
                            is ReplyDecision.SendReply -> Icons.Rounded.Send
                            is ReplyDecision.Skip -> Icons.Rounded.Block
                            ReplyDecision.IgnoreSilently -> Icons.Rounded.CheckCircle
                        },
                        contentDescription = null,
                        tint = if (isSend) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = when (decision) {
                                is ReplyDecision.SendReply -> "Would send reply"
                                is ReplyDecision.Skip -> "Would skip"
                                ReplyDecision.IgnoreSilently -> "Ignored (app disabled)"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isSend) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = when (decision) {
                                is ReplyDecision.SendReply -> "\"${decision.text}\""
                                is ReplyDecision.Skip -> decision.reason
                                ReplyDecision.IgnoreSilently -> "Enable this app on the Apps tab to monitor it."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isSend) {
                                MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.close))
            }
        }
    }
}

@Composable
private fun SimulatorToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
