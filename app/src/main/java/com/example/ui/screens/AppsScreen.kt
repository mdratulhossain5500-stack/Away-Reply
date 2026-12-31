package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.SupportedAppsCatalog
import com.example.data.model.SupportedMessagingApp
import com.example.ui.components.AppMonogramBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.UtilityCard

@Composable
fun AppsScreen(
    enabledPackages: Set<String>,
    installedPackages: Set<String>,
    onTogglePackage: (String, Boolean) -> Unit,
    onEnableAll: () -> Unit,
    onDisableAll: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val (installedApps, otherApps) = remember(installedPackages) {
        SupportedAppsCatalog.all.partition { it.packageName in installedPackages }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp,
            start = 16.dp,
            end = 16.dp
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.apps_header_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row {
                        TextButton(
                            onClick = onEnableAll,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("apps_enable_all_button")
                        ) {
                            Text(stringResource(R.string.apps_enable_all))
                        }
                        TextButton(
                            onClick = onDisableAll,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("apps_disable_all_button")
                        ) {
                            Text(stringResource(R.string.apps_disable_all))
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.apps_header_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (installedApps.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SectionHeader(title = stringResource(R.string.apps_installed_section))
                    UtilityCard {
                        installedApps.forEachIndexed { index, app ->
                            MessagingAppRow(
                                app = app,
                                isInstalled = true,
                                isEnabled = app.packageName in enabledPackages,
                                onToggle = { enabled -> onTogglePackage(app.packageName, enabled) }
                            )
                            if (index < installedApps.lastIndex) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                    modifier = Modifier.padding(start = 72.dp, end = 16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (otherApps.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SectionHeader(
                        title = if (installedApps.isNotEmpty()) {
                            stringResource(R.string.apps_other_section)
                        } else {
                            "Supported apps"
                        }
                    )
                    UtilityCard {
                        otherApps.forEachIndexed { index, app ->
                            MessagingAppRow(
                                app = app,
                                isInstalled = false,
                                isEnabled = app.packageName in enabledPackages,
                                onToggle = { enabled -> onTogglePackage(app.packageName, enabled) }
                            )
                            if (index < otherApps.lastIndex) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                    modifier = Modifier.padding(start = 72.dp, end = 16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MessagingAppRow(
    app: SupportedMessagingApp,
    isInstalled: Boolean,
    isEnabled: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle(!isEnabled) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.Top
    ) {
        AppMonogramBadge(shortCode = app.shortCode, isEnabled = isEnabled)

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = app.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (isInstalled) {
                    StatusPill(
                        label = stringResource(R.string.apps_installed_badge),
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = app.packageName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
            )

            if (app.note != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = app.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Switch(
            checked = isEnabled,
            onCheckedChange = onToggle,
            modifier = Modifier.testTag("app_switch_${app.shortCode.lowercase()}")
        )
    }
}
