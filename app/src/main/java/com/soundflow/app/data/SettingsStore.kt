package com.soundflow.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "soundflow_settings")

data class LastChange(val timeMillis: Long, val mode: SoundMode, val source: String)

data class LastError(val timeMillis: Long, val message: String)

data class AppSettings(
    val automationEnabled: Boolean = true,
    val notifyOnChange: Boolean = true,
    /** Scheduled triggers at or before this moment are already handled. */
    val lastProcessedMillis: Long = 0L,
    val lastChange: LastChange? = null,
    val lastError: LastError? = null,
)

class SettingsStore(context: Context) {
    private val store = context.applicationContext.dataStore

    private object Keys {
        val AUTOMATION = booleanPreferencesKey("automation_enabled")
        val NOTIFY = booleanPreferencesKey("notify_on_change")
        val LAST_PROCESSED = longPreferencesKey("last_processed")
        val CHANGE_TIME = longPreferencesKey("last_change_time")
        val CHANGE_MODE = stringPreferencesKey("last_change_mode")
        val CHANGE_SOURCE = stringPreferencesKey("last_change_source")
        val ERROR_TIME = longPreferencesKey("last_error_time")
        val ERROR_MESSAGE = stringPreferencesKey("last_error_message")
    }

    val settings: Flow<AppSettings> = store.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { p ->
            val changeTime = p[Keys.CHANGE_TIME]
            val changeMode = p[Keys.CHANGE_MODE]?.let { name ->
                SoundMode.values().firstOrNull { it.name == name }
            }
            val errorTime = p[Keys.ERROR_TIME]
            val errorMessage = p[Keys.ERROR_MESSAGE]
            AppSettings(
                automationEnabled = p[Keys.AUTOMATION] ?: true,
                notifyOnChange = p[Keys.NOTIFY] ?: true,
                lastProcessedMillis = p[Keys.LAST_PROCESSED] ?: 0L,
                lastChange = if (changeTime != null && changeMode != null) {
                    LastChange(changeTime, changeMode, p[Keys.CHANGE_SOURCE] ?: "")
                } else null,
                lastError = if (errorTime != null && errorMessage != null) {
                    LastError(errorTime, errorMessage)
                } else null,
            )
        }

    suspend fun current(): AppSettings = settings.first()

    suspend fun setAutomationEnabled(value: Boolean) {
        store.edit { it[Keys.AUTOMATION] = value }
    }

    suspend fun setNotifyOnChange(value: Boolean) {
        store.edit { it[Keys.NOTIFY] = value }
    }

    suspend fun setLastProcessed(millis: Long) {
        store.edit { it[Keys.LAST_PROCESSED] = millis }
    }

    suspend fun recordChange(mode: SoundMode, source: String, timeMillis: Long) {
        store.edit {
            it[Keys.CHANGE_TIME] = timeMillis
            it[Keys.CHANGE_MODE] = mode.name
            it[Keys.CHANGE_SOURCE] = source
            it.remove(Keys.ERROR_TIME)
            it.remove(Keys.ERROR_MESSAGE)
        }
    }

    suspend fun recordError(message: String, timeMillis: Long) {
        store.edit {
            it[Keys.ERROR_TIME] = timeMillis
            it[Keys.ERROR_MESSAGE] = message
        }
    }
}
