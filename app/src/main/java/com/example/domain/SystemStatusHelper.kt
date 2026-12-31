package com.example.domain

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.service.notification.NotificationListenerService
import androidx.core.app.NotificationManagerCompat
import com.example.data.model.SupportedAppsCatalog
import com.example.service.AwayReplyListenerService

data class DeviceHealthStatus(
    val isNotificationAccessGranted: Boolean,
    val isListenerConnected: Boolean,
    val isIgnoringBatteryOptimizations: Boolean,
    val isScreenCurrentlyOn: Boolean,
    val androidSdkInt: Int,
    val installedSupportedPackages: Set<String>
) {
    val needsRestrictedSettingsHelp: Boolean
        get() = !isNotificationAccessGranted && androidSdkInt >= Build.VERSION_CODES.TIRAMISU

    val allChecksHealthy: Boolean
        get() = isNotificationAccessGranted && isIgnoringBatteryOptimizations
}

object SystemStatusHelper {

    fun checkStatus(context: Context, isListenerConnected: Boolean): DeviceHealthStatus {
        val enabledPackages = NotificationManagerCompat.getEnabledListenerPackages(context)
        val hasAccess = enabledPackages.contains(context.packageName)

        val powerManager = context.getSystemService(PowerManager::class.java)
        val ignoringBattery = powerManager?.isIgnoringBatteryOptimizations(context.packageName) ?: true
        val screenOn = powerManager?.isInteractive ?: false

        val installed = detectInstalledSupportedApps(context.packageManager)

        return DeviceHealthStatus(
            isNotificationAccessGranted = hasAccess,
            isListenerConnected = isListenerConnected,
            isIgnoringBatteryOptimizations = ignoringBattery,
            isScreenCurrentlyOn = screenOn,
            androidSdkInt = Build.VERSION.SDK_INT,
            installedSupportedPackages = installed
        )
    }

    fun detectInstalledSupportedApps(packageManager: PackageManager): Set<String> {
        val installed = linkedSetOf<String>()
        for (app in SupportedAppsCatalog.all) {
            val found = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    packageManager.getPackageInfo(
                        app.packageName,
                        PackageManager.PackageInfoFlags.of(0)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    packageManager.getPackageInfo(app.packageName, 0)
                }
            }.isSuccess
            if (found) {
                installed.add(app.packageName)
            }
        }
        return installed
    }

    fun requestListenerRebind(context: Context) {
        val component = ComponentName(context, AwayReplyListenerService::class.java)
        runCatching {
            NotificationListenerService.requestRebind(component)
        }
    }

    fun openNotificationListenerSettings(context: Context) {
        val componentName = ComponentName(context, AwayReplyListenerService::class.java)
        val detailIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).apply {
                putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, componentName.flattenToString())
            }
        } else {
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        }
        detailIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        val launched = runCatching { context.startActivity(detailIntent) }.isSuccess
        if (!launched) {
            val fallback = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(fallback) }
        }
    }

    fun openAppDetailsSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openBatteryOptimizationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching { context.startActivity(intent) }.isSuccess
        if (!launched) {
            openAppDetailsSettings(context)
        }
    }
}
