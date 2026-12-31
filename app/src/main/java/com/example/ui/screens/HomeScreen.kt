package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MobileOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SmartButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AutoReplySettings
import com.example.data.model.CooldownOption
import com.example.data.model.ReplyTemplate
import com.example.data.model.ReplyTemplates
import com.example.domain.DeviceHealthStatus
import com.example.ui.components.SectionHeader
import com.example.ui.components.SetupChecklistCard
import com.example.ui.components.StatusHeroCard
import com.example.ui.components.StatusPill
import com.example.ui.components.UtilityCard
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    settings: AutoReplySettings,
    health: DeviceHealthStatus,
    onToggleAutoReply: (Boolean) -> Unit,
    onUpdateReplyMessage: (String) -> Unit,
    onUpdateGroupReplyMessage: (String) -> Unit,
    onSetUseSeparateGroupMessage: (Boolean) -> Unit,
    onApplyTemplate: (ReplyTemplate) -> Unit,
    onSetIncludePrefix: (Boolean) -> Unit,
    onSetReplyToGroups: (Boolean) -> Unit,
    onSetOnlyWhenScreenOff: (Boolean) -> Unit,
    onSetCooldown: (CooldownOption) -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenLockGuide: () -> Unit,
    onOpenSimulator: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    // Keep text editing instant without cursor jumps from async DataStore writes
    var draftMessage by remember { mutableStateOf(settings.replyMessage) }
    var draftGroupMessage by remember { mutableStateOf(settings.groupReplyMessage) }
    var hasSyncedInitial by remember { mutableStateOf(false) }

    LaunchedEffect(settings.replyMessage, settings.groupReplyMessage) {
        if (!hasSyncedInitial) {
            draftMessage = settings.replyMessage
            draftGroupMessage = settings.groupReplyMessage
            hasSyncedInitial = true
        } else {
            // Sync external updates (e.g., applying a quick template)
            if (draftMessage != settings.replyMessage) {
                draftMessage = settings.replyMessage
            }
            if (draftGroupMessage != settings.groupReplyMessage) {
                draftGroupMessage = settings.groupReplyMessage
            }
        }
    }

    LaunchedEffect(draftMessage) {
        if (hasSyncedInitial && draftMessage != settings.replyMessage) {
            delay(300)
            onUpdateReplyMessage(draftMessage)
        }
    }

    LaunchedEffect(draftGroupMessage) {
        if (hasSyncedInitial && draftGroupMessage != settings.groupReplyMessage) {
            delay(300)
            onUpdateGroupReplyMessage(draftGroupMessage)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(contentPadding),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            StatusHeroCard(
                isEnabled = settings.isEnabled,
                hasNotificationAccess = health.isNotificationAccessGranted,
                isListenerConnected = health.isListenerConnected,
                onlyWhenScreenOff = settings.onlyWhenScreenOff,
                enabledAppCount = settings.enabledPackages.size,
                cooldownLabel = settings.cooldownOption.label,
                onToggle = onToggleAutoReply
            )

            SetupChecklistCard(
                health = health,
                onOpenNotificationSettings = onOpenNotificationSettings,
                onOpenAppInfo = onOpenAppInfo,
                onOpenBatterySettings = onOpenBatterySettings,
                onOpenLockGuide = onOpenLockGuide
            )

            // Away Message Editor Section
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    title = stringResource(R.string.message_section_title),
                    trailing = {
                        TextButton(
                            onClick = onOpenSimulator,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("test_rules_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.message_preview_button))
                        }
                    }
                )

                UtilityCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = draftMessage,
                            onValueChange = { if (it.length <= 400) draftMessage = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reply_message_input"),
                            label = { Text(stringResource(R.string.message_field_label)) },
                            placeholder = { Text(stringResource(R.string.message_field_placeholder)) },
                            minLines = 3,
                            maxLines = 5,
                            shape = MaterialTheme.shapes.medium,
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                focusedBorderColor = MaterialTheme.colorScheme.primary
                            )
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                label = stringResource(R.string.message_save_badge),
                                icon = Icons.Rounded.Check,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "${draftMessage.length}/400",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = stringResource(R.string.message_templates_label),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                ReplyTemplates.all.forEach { template ->
                                    SuggestionChip(
                                        onClick = {
                                            draftMessage = template.message
                                            draftGroupMessage = template.groupMessage
                                            onApplyTemplate(template)
                                        },
                                        label = { Text(template.label) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )

                        ToggleSettingRow(
                            icon = Icons.Rounded.SmartButton,
                            title = stringResource(R.string.prefix_toggle_title),
                            description = stringResource(R.string.prefix_toggle_desc),
                            checked = settings.includePrefix,
                            onCheckedChange = onSetIncludePrefix,
                            testTag = "prefix_toggle_switch"
                        )
                    }
                }
            }

            // Reply Behavior Section
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(title = stringResource(R.string.rules_section_title))

                UtilityCard {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        ToggleSettingRow(
                            icon = Icons.Rounded.Groups,
                            title = stringResource(R.string.group_reply_title),
                            description = stringResource(R.string.group_reply_desc),
                            checked = settings.replyToGroups,
                            onCheckedChange = onSetReplyToGroups,
                            testTag = "group_reply_switch",
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )

                        AnimatedVisibility(visible = settings.replyToGroups) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                                    .padding(bottom = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clickable {
                                            onSetUseSeparateGroupMessage(!settings.useSeparateGroupMessage)
                                        },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = stringResource(R.string.group_custom_toggle),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Switch(
                                        checked = settings.useSeparateGroupMessage,
                                        onCheckedChange = onSetUseSeparateGroupMessage
                                    )
                                }

                                AnimatedVisibility(visible = settings.useSeparateGroupMessage) {
                                    OutlinedTextField(
                                        value = draftGroupMessage,
                                        onValueChange = { if (it.length <= 400) draftGroupMessage = it },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("group_reply_message_input"),
                                        label = { Text(stringResource(R.string.group_message_label)) },
                                        minLines = 2,
                                        maxLines = 4,
                                        shape = MaterialTheme.shapes.medium,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                            focusedBorderColor = MaterialTheme.colorScheme.primary
                                        )
                                    )
                                }
                            }
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )

                        ToggleSettingRow(
                            icon = Icons.Rounded.MobileOff,
                            title = stringResource(R.string.screen_off_title),
                            description = stringResource(R.string.screen_off_desc),
                            checked = settings.onlyWhenScreenOff,
                            onCheckedChange = onSetOnlyWhenScreenOff,
                            testTag = "screen_off_switch",
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = stringResource(R.string.cooldown_title),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(R.string.cooldown_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                CooldownOption.entries.forEach { option ->
                                    FilterChip(
                                        selected = settings.cooldownOption == option,
                                        onClick = { onSetCooldown(option) },
                                        label = { Text(option.label) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ToggleSettingRow(
    icon: ImageVector,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
