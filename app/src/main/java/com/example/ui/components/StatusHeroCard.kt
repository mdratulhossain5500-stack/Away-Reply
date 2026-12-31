package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R

@Composable
fun StatusHeroCard(
    isEnabled: Boolean,
    hasNotificationAccess: Boolean,
    isListenerConnected: Boolean,
    onlyWhenScreenOff: Boolean,
    enabledAppCount: Int,
    cooldownLabel: String,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val isLive = isEnabled && hasNotificationAccess

    val containerColor by animateColorAsState(
        targetValue = when {
            isLive -> MaterialTheme.colorScheme.primary
            isEnabled && !hasNotificationAccess -> MaterialTheme.colorScheme.tertiaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainerLowest
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "hero_bg"
    )

    val contentColor by animateColorAsState(
        targetValue = when {
            isLive -> MaterialTheme.colorScheme.onPrimary
            isEnabled && !hasNotificationAccess -> MaterialTheme.colorScheme.onTertiaryContainer
            else -> MaterialTheme.colorScheme.onSurface
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "hero_fg"
    )

    val subContentColor = contentColor.copy(alpha = if (isLive) 0.84f else 0.74f)
    val borderStroke = if (isLive || (isEnabled && !hasNotificationAccess)) {
        null
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

    val ringColor = contentColor.copy(alpha = if (isLive) 0.14f else 0.06f)

    val title = when {
        isLive -> stringResource(R.string.status_active_title)
        !hasNotificationAccess && isEnabled -> stringResource(R.string.status_setup_title)
        else -> stringResource(R.string.status_paused_title)
    }

    val subtitle = when {
        isLive -> stringResource(R.string.status_active_subtitle, enabledAppCount, cooldownLabel)
        !hasNotificationAccess && isEnabled -> stringResource(R.string.status_setup_subtitle)
        else -> stringResource(R.string.status_paused_subtitle)
    }

    val icon = when {
        isLive -> Icons.Rounded.AutoMode
        !hasNotificationAccess && isEnabled -> Icons.Rounded.NotificationsOff
        else -> Icons.Rounded.Bedtime
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = containerColor,
        contentColor = contentColor,
        border = borderStroke,
        tonalElevation = if (isLive) 2.dp else 0.dp
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Subtle architectural Canvas rings for tactile depth
            Canvas(modifier = Modifier.matchParentSize()) {
                val center = Offset(size.width * 0.92f, size.height * 0.18f)
                drawCircle(
                    color = ringColor,
                    radius = size.height * 0.65f,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )
                drawCircle(
                    color = ringColor,
                    radius = size.height * 0.98f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = contentColor.copy(alpha = if (isLive) 0.18f else 0.10f),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = contentColor,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        StatusPill(
                            label = stringResource(R.string.privacy_badge).substringBefore(" ·"),
                            icon = Icons.Rounded.Shield,
                            containerColor = contentColor.copy(alpha = if (isLive) 0.16f else 0.08f),
                            contentColor = contentColor
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    val switchDescription = if (isEnabled) {
                        "Turn auto-reply off"
                    } else {
                        "Turn auto-reply on"
                    }
                    Switch(
                        checked = isEnabled,
                        onCheckedChange = onToggle,
                        modifier = Modifier
                            .testTag("auto_reply_switch")
                            .semantics { contentDescription = switchDescription },
                        thumbContent = {
                            Icon(
                                imageVector = if (isEnabled) Icons.Rounded.Check else Icons.Rounded.Close,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                        },
                        colors = if (isLive) {
                            SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.primary,
                                checkedTrackColor = MaterialTheme.colorScheme.onPrimary,
                                checkedIconColor = MaterialTheme.colorScheme.onPrimary,
                                uncheckedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                uncheckedTrackColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.28f)
                            )
                        } else {
                            SwitchDefaults.colors()
                        }
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = contentColor
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = subContentColor
                )

                if (isLive && onlyWhenScreenOff) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "• ${stringResource(R.string.status_screen_on_note)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = subContentColor
                    )
                } else if (isLive && !isListenerConnected) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "• ${stringResource(R.string.status_listener_disconnected)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = subContentColor
                    )
                }
            }
        }
    }
}
