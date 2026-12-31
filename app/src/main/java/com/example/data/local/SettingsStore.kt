package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AutoReplySettings
import com.example.data.model.CooldownOption
import com.example.data.model.SupportedAppsCatalog
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.awayReplyDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "away_reply_settings"
)

class SettingsStore(private val context: Context) {

    private object Keys {
        val IS_ENABLED = booleanPreferencesKey("is_enabled")
        val REPLY_MESSAGE = stringPreferencesKey("reply_message")
        val USE_SEPARATE_GROUP_MESSAGE = booleanPreferencesKey("use_separate_group_message")
        val GROUP_REPLY_MESSAGE = stringPreferencesKey("group_reply_message")
        val INCLUDE_PREFIX = booleanPreferencesKey("include_prefix")
        val REPLY_TO_GROUPS = booleanPreferencesKey("reply_to_groups")
        val ONLY_WHEN_SCREEN_OFF = booleanPreferencesKey("only_when_screen_off")
        val COOLDOWN_MINUTES = intPreferencesKey("cooldown_minutes")
        val ENABLED_PACKAGES = stringSetPreferencesKey("enabled_packages")
        val LOG_SENDER_LABELS = booleanPreferencesKey("log_sender_labels")
    }

    val settingsFlow: Flow<AutoReplySettings> = context.awayReplyDataStore.data
        .catch { error ->
            if (error is IOException) {
                emit(emptyPreferences())
            } else {
                throw error
            }
        }
        .map { prefs ->
            AutoReplySettings(
                isEnabled = prefs[Keys.IS_ENABLED] ?: false,
                replyMessage = prefs[Keys.REPLY_MESSAGE] ?: AutoReplySettings.DEFAULT_REPLY_MESSAGE,
                useSeparateGroupMessage = prefs[Keys.USE_SEPARATE_GROUP_MESSAGE] ?: false,
                groupReplyMessage = prefs[Keys.GROUP_REPLY_MESSAGE]
                    ?: AutoReplySettings.DEFAULT_GROUP_MESSAGE,
                includePrefix = prefs[Keys.INCLUDE_PREFIX] ?: true,
                replyToGroups = prefs[Keys.REPLY_TO_GROUPS] ?: false,
                onlyWhenScreenOff = prefs[Keys.ONLY_WHEN_SCREEN_OFF] ?: false,
                cooldownMinutes = prefs[Keys.COOLDOWN_MINUTES] ?: CooldownOption.FIFTEEN_MIN.minutes,
                enabledPackages = prefs[Keys.ENABLED_PACKAGES]
                    ?: SupportedAppsCatalog.defaultEnabledPackages,
                logSenderLabels = prefs[Keys.LOG_SENDER_LABELS] ?: true
            )
        }

    suspend fun setEnabled(enabled: Boolean) {
        context.awayReplyDataStore.edit { it[Keys.IS_ENABLED] = enabled }
    }

    suspend fun setReplyMessage(message: String) {
        context.awayReplyDataStore.edit { it[Keys.REPLY_MESSAGE] = message }
    }

    suspend fun setUseSeparateGroupMessage(enabled: Boolean) {
        context.awayReplyDataStore.edit { it[Keys.USE_SEPARATE_GROUP_MESSAGE] = enabled }
    }

    suspend fun setGroupReplyMessage(message: String) {
        context.awayReplyDataStore.edit { it[Keys.GROUP_REPLY_MESSAGE] = message }
    }

    suspend fun setIncludePrefix(include: Boolean) {
        context.awayReplyDataStore.edit { it[Keys.INCLUDE_PREFIX] = include }
    }

    suspend fun setReplyToGroups(enabled: Boolean) {
        context.awayReplyDataStore.edit { it[Keys.REPLY_TO_GROUPS] = enabled }
    }

    suspend fun setOnlyWhenScreenOff(enabled: Boolean) {
        context.awayReplyDataStore.edit { it[Keys.ONLY_WHEN_SCREEN_OFF] = enabled }
    }

    suspend fun setCooldownMinutes(minutes: Int) {
        context.awayReplyDataStore.edit { it[Keys.COOLDOWN_MINUTES] = minutes }
    }

    suspend fun setPackageEnabled(packageName: String, enabled: Boolean) {
        context.awayReplyDataStore.edit { prefs ->
            val current = (prefs[Keys.ENABLED_PACKAGES]
                ?: SupportedAppsCatalog.defaultEnabledPackages).toMutableSet()
            if (enabled) current.add(packageName) else current.remove(packageName)
            prefs[Keys.ENABLED_PACKAGES] = current
        }
    }

    suspend fun setEnabledPackages(packages: Set<String>) {
        context.awayReplyDataStore.edit { it[Keys.ENABLED_PACKAGES] = packages }
    }

    suspend fun setLogSenderLabels(enabled: Boolean) {
        context.awayReplyDataStore.edit { it[Keys.LOG_SENDER_LABELS] = enabled }
    }
}
