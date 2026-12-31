package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.SystemStatusHelper
import com.example.ui.components.LockAndPrivacyGuideSheet
import com.example.ui.components.RuleSimulatorSheet
import com.example.ui.state.AwayReplyViewModel

private enum class AppTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME(
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Rounded.Bedtime,
        unselectedIcon = Icons.Outlined.Bedtime,
        testTag = "nav_tab_home"
    ),
    APPS(
        labelRes = R.string.nav_apps,
        selectedIcon = Icons.Rounded.Apps,
        unselectedIcon = Icons.Outlined.Apps,
        testTag = "nav_tab_apps"
    ),
    ACTIVITY(
        labelRes = R.string.nav_activity,
        selectedIcon = Icons.Rounded.History,
        unselectedIcon = Icons.Outlined.History,
        testTag = "nav_tab_activity"
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AwayReplyAppShell(viewModel: AwayReplyViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var currentTab by rememberSaveable { mutableStateOf(AppTab.HOME) }
    var showGuideSheet by rememberSaveable { mutableStateOf(false) }
    var showSimulatorSheet by rememberSaveable { mutableStateOf(false) }

    // Refresh Notification Access & battery optimization status whenever user returns from Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshDeviceHealth()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Back from secondary tabs returns to Away Home tab first
    if (currentTab != AppTab.HOME) {
        BackHandler {
            currentTab = AppTab.HOME
        }
    }

    if (showGuideSheet) {
        LockAndPrivacyGuideSheet(
            onDismiss = { showGuideSheet = false },
            onOpenNotificationSettings = { SystemStatusHelper.openNotificationListenerSettings(context) },
            onOpenAppInfo = { SystemStatusHelper.openAppDetailsSettings(context) }
        )
    }

    if (showSimulatorSheet) {
        RuleSimulatorSheet(
            settings = uiState.settings,
            onDismiss = { showSimulatorSheet = false }
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = { showGuideSheet = true },
                            modifier = Modifier.testTag("privacy_guide_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Shield,
                                contentDescription = stringResource(R.string.privacy_action),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    NavigationRail(
                        modifier = Modifier.padding(top = innerPadding.calculateTopPadding()),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    Crossfade(
                        targetState = currentTab,
                        label = "tab_crossfade"
                    ) { tab ->
                        when (tab) {
                            AppTab.HOME -> HomeScreen(
                                settings = uiState.settings,
                                health = uiState.health,
                                onToggleAutoReply = viewModel::setAutoReplyEnabled,
                                onUpdateReplyMessage = viewModel::updateReplyMessage,
                                onUpdateGroupReplyMessage = viewModel::updateGroupReplyMessage,
                                onSetUseSeparateGroupMessage = viewModel::setUseSeparateGroupMessage,
                                onApplyTemplate = viewModel::applyTemplate,
                                onSetIncludePrefix = viewModel::setIncludePrefix,
                                onSetReplyToGroups = viewModel::setReplyToGroups,
                                onSetOnlyWhenScreenOff = viewModel::setOnlyWhenScreenOff,
                                onSetCooldown = viewModel::setCooldown,
                                onOpenNotificationSettings = {
                                    SystemStatusHelper.openNotificationListenerSettings(context)
                                },
                                onOpenAppInfo = {
                                    SystemStatusHelper.openAppDetailsSettings(context)
                                },
                                onOpenBatterySettings = {
                                    SystemStatusHelper.openBatteryOptimizationSettings(context)
                                },
                                onOpenLockGuide = { showGuideSheet = true },
                                onOpenSimulator = { showSimulatorSheet = true },
                                contentPadding = innerPadding
                            )

                            AppTab.APPS -> AppsScreen(
                                enabledPackages = uiState.settings.enabledPackages,
                                installedPackages = uiState.health.installedSupportedPackages,
                                onTogglePackage = viewModel::toggleAppPackage,
                                onEnableAll = viewModel::enableAllApps,
                                onDisableAll = viewModel::disableAllApps,
                                contentPadding = innerPadding
                            )

                            AppTab.ACTIVITY -> ActivityScreen(
                                logs = uiState.logs,
                                stats = uiState.stats,
                                logSenderLabels = uiState.settings.logSenderLabels,
                                onToggleLogSenderLabels = viewModel::setLogSenderLabels,
                                onClearLogs = viewModel::clearLogs,
                                contentPadding = innerPadding
                            )
                        }
                    }
                }
            }
        }
    }
}
