package com.example.ui.state

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AwayReplyApp
import com.example.data.model.AutoReplySettings
import com.example.data.model.CooldownOption
import com.example.data.model.ReplyLogEntry
import com.example.data.model.ReplyOutcome
import com.example.data.model.ReplyTemplate
import com.example.data.model.SupportedAppsCatalog
import com.example.domain.DeviceHealthStatus
import com.example.domain.SystemStatusHelper
import com.example.service.AwayReplyListenerService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ActivityStats(
    val sentCount: Int = 0,
    val skippedCount: Int = 0,
    val blockedCount: Int = 0
)

data class AwayReplyUiState(
    val settings: AutoReplySettings = AutoReplySettings(),
    val health: DeviceHealthStatus = DeviceHealthStatus(
        isNotificationAccessGranted = false,
        isListenerConnected = false,
        isIgnoringBatteryOptimizations = true,
        isScreenCurrentlyOn = true,
        androidSdkInt = android.os.Build.VERSION.SDK_INT,
        installedSupportedPackages = emptySet()
    ),
    val logs: List<ReplyLogEntry> = emptyList(),
    val stats: ActivityStats = ActivityStats(),
    val isLoaded: Boolean = false
)

class AwayReplyViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as AwayReplyApp
    private val settingsStore = app.container.settingsStore
    private val logRepository = app.container.replyActivityRepository
    private val cooldownTracker = app.container.cooldownTracker

    private val healthRefreshTrigger = MutableStateFlow(0)

    private val deviceHealthFlow = combine(
        healthRefreshTrigger,
        AwayReplyListenerService.isConnected
    ) { _, connected ->
        SystemStatusHelper.checkStatus(getApplication(), isListenerConnected = connected)
    }

    val uiState: StateFlow<AwayReplyUiState> = combine(
        settingsStore.settingsFlow,
        deviceHealthFlow,
        logRepository.recentLogs
    ) { settings, health, logs ->
        AwayReplyUiState(
            settings = settings,
            health = health,
            logs = logs,
            stats = ActivityStats(
                sentCount = logs.count { it.outcomeEnum == ReplyOutcome.SENT },
                skippedCount = logs.count {
                    it.outcomeEnum == ReplyOutcome.SKIPPED_COOLDOWN ||
                        it.outcomeEnum == ReplyOutcome.SKIPPED_GROUP_DISABLED ||
                        it.outcomeEnum == ReplyOutcome.SKIPPED_SCREEN_ON
                },
                blockedCount = logs.count {
                    it.outcomeEnum == ReplyOutcome.BLOCKED_HIDDEN_CONTENT ||
                        it.outcomeEnum == ReplyOutcome.BLOCKED_NO_REPLY_ACTION ||
                        it.outcomeEnum == ReplyOutcome.FAILED
                }
            ),
            isLoaded = true
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AwayReplyUiState()
    )

    fun refreshDeviceHealth() {
        val status = SystemStatusHelper.checkStatus(
            getApplication(),
            isListenerConnected = AwayReplyListenerService.isConnected.value
        )
        if (status.isNotificationAccessGranted && !status.isListenerConnected) {
            SystemStatusHelper.requestListenerRebind(getApplication())
        }
        healthRefreshTrigger.value += 1
    }

    fun setAutoReplyEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsStore.setEnabled(enabled)
            if (enabled) {
                // Fresh away session clears prior cooldowns so first message always gets replied to
                cooldownTracker.clear()
                refreshDeviceHealth()
            }
        }
    }

    fun updateReplyMessage(message: String) {
        viewModelScope.launch {
            settingsStore.setReplyMessage(message)
        }
    }

    fun updateGroupReplyMessage(message: String) {
        viewModelScope.launch {
            settingsStore.setGroupReplyMessage(message)
        }
    }

    fun setUseSeparateGroupMessage(enabled: Boolean) {
        viewModelScope.launch {
            settingsStore.setUseSeparateGroupMessage(enabled)
        }
    }

    fun applyTemplate(template: ReplyTemplate) {
        viewModelScope.launch {
            settingsStore.setReplyMessage(template.message)
            settingsStore.setGroupReplyMessage(template.groupMessage)
        }
    }

    fun setIncludePrefix(include: Boolean) {
        viewModelScope.launch {
            settingsStore.setIncludePrefix(include)
        }
    }

    fun setReplyToGroups(enabled: Boolean) {
        viewModelScope.launch {
            settingsStore.setReplyToGroups(enabled)
        }
    }

    fun setOnlyWhenScreenOff(enabled: Boolean) {
        viewModelScope.launch {
            settingsStore.setOnlyWhenScreenOff(enabled)
        }
    }

    fun setCooldown(option: CooldownOption) {
        viewModelScope.launch {
            settingsStore.setCooldownMinutes(option.minutes)
        }
    }

    fun toggleAppPackage(packageName: String, enabled: Boolean) {
        viewModelScope.launch {
            settingsStore.setPackageEnabled(packageName, enabled)
        }
    }

    fun enableAllApps() {
        viewModelScope.launch {
            val allPackages = SupportedAppsCatalog.all.mapTo(linkedSetOf()) { it.packageName }
            settingsStore.setEnabledPackages(allPackages)
        }
    }

    fun disableAllApps() {
        viewModelScope.launch {
            settingsStore.setEnabledPackages(emptySet())
        }
    }

    fun setLogSenderLabels(enabled: Boolean) {
        viewModelScope.launch {
            settingsStore.setLogSenderLabels(enabled)
        }
    }

    fun clearLogs() {
        viewModelScope.launch {
            logRepository.clearLogs()
        }
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AwayReplyViewModel(application) as T
        }
    }
}
