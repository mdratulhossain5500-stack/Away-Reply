package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.DeviceHealthStatus

@Composable
fun SetupChecklistCard(
    health: DeviceHealthStatus,
    onOpenNotificationSettings: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenLockGuide: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Auto-expand when notification access is missing; collapse quietly once healthy
    var expanded by remember(health.isNotificationAccessGranted) {
        mutableStateOf(!health.isNotificationAccessGranted)
    }

    val needsAttention = !health.isNotificationAccessGranted || !health.isIgnoringBatteryOptimizations
    val headerBg = if (needsAttention) {
        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = headerBg,
        border = BorderStroke(
            width = 1.dp,
            color = if (needsAttention) {
                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.32f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
            }
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("setup_checklist_header"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (needsAttention) Icons.Rounded.WarningAmber else Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = if (needsAttention) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.setup_card_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!expanded) {
                            Text(
                                text = if (needsAttention) {
                                    if (!health.isNotificationAccessGranted) {
                                        "Tap to grant notification access & check tips"
                                    } else {
                                        "Battery check & lock-screen tips available"
                                    }
                                } else {
                                    stringResource(R.string.setup_all_good)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse checklist" else "Expand checklist",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )

                    ChecklistItemRow(
                        icon = if (health.isNotificationAccessGranted) {
                            Icons.Rounded.CheckCircle
                        } else {
                            Icons.Rounded.NotificationsActive
                        },
                        iconTint = if (health.isNotificationAccessGranted) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.tertiary
                        },
                        title = stringResource(R.string.setup_notif_access_title),
                        description = if (health.isNotificationAccessGranted) {
                            stringResource(R.string.setup_notif_access_granted)
                        } else {
                            stringResource(R.string.setup_notif_access_missing)
                        },
                        actionLabel = if (!health.isNotificationAccessGranted) {
                            stringResource(R.string.setup_open_settings)
                        } else null,
                        actionTag = "open_notif_settings_button",
                        isPrimaryAction = !health.isNotificationAccessGranted,
                        onAction = onOpenNotificationSettings
                    )

                    if (health.needsRestrictedSettingsHelp) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        ChecklistItemRow(
                            icon = Icons.Rounded.LockOpen,
                            iconTint = MaterialTheme.colorScheme.tertiary,
                            title = stringResource(R.string.setup_restricted_title),
                            description = stringResource(R.string.setup_restricted_desc),
                            actionLabel = stringResource(R.string.setup_open_app_info),
                            actionTag = "open_app_info_button",
                            isPrimaryAction = false,
                            onAction = onOpenAppInfo
                        )
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    ChecklistItemRow(
                        icon = Icons.Rounded.Fingerprint,
                        iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                        title = stringResource(R.string.setup_lock_title),
                        description = stringResource(R.string.setup_lock_desc),
                        actionLabel = stringResource(R.string.setup_view_guide),
                        actionTag = "view_lock_guide_button",
                        isPrimaryAction = false,
                        onAction = onOpenLockGuide
                    )

                    if (!health.isIgnoringBatteryOptimizations) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        ChecklistItemRow(
                            icon = Icons.Rounded.BatteryAlert,
                            iconTint = MaterialTheme.colorScheme.tertiary,
                            title = stringResource(R.string.setup_battery_title),
                            description = stringResource(R.string.setup_battery_warn),
                            actionLabel = stringResource(R.string.setup_battery_button),
                            actionTag = "open_battery_settings_button",
                            isPrimaryAction = false,
                            onAction = onOpenBatterySettings
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChecklistItemRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    description: String,
    actionLabel: String?,
    actionTag: String,
    isPrimaryAction: Boolean,
    onAction: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(19.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (actionLabel != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    if (isPrimaryAction) {
                        FilledTonalButton(
                            onClick = onAction,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag(actionTag)
                        ) {
                            Text(text = actionLabel)
                        }
                    } else {
                        OutlinedButton(
                            onClick = onAction,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag(actionTag)
                        ) {
                            Text(text = actionLabel)
                        }
                    }
                }
            }
        }
    }
}
