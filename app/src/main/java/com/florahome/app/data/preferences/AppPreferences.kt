package com.florahome.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.florahome.app.data.model.SeasonMode
import com.florahome.app.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "florahome_settings")

@Serializable
data class AppSettings(
    val seasonMode: SeasonMode = SeasonMode.AUTO,
    val winterMultiplier: Float = 1.4f,
    val vacationEnabled: Boolean = false,
    val vacationDays: Int = 7,
    val vacationStartMillis: Long = 0L,
    val doubleWateringGuardHours: Int = 3,
    val notificationsEnabled: Boolean = true,
    val groupNotifications: Boolean = true,
    val morningDigestHour: Int = 9,
    val morningDigestMinute: Int = 0,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val plantNetApiKey: String = "",
    val geminiApiKey: String = ""
)

class AppPreferences(private val context: Context) {

    private object Keys {
        val SEASON_MODE = stringPreferencesKey("season_mode")
        val WINTER_MULTIPLIER = floatPreferencesKey("winter_multiplier")
        val VACATION_ENABLED = booleanPreferencesKey("vacation_enabled")
        val VACATION_DAYS = intPreferencesKey("vacation_days")
        val VACATION_START = longPreferencesKey("vacation_start")
        val DOUBLE_WATER_GUARD_HOURS = intPreferencesKey("double_water_guard_hours")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val GROUP_NOTIFICATIONS = booleanPreferencesKey("group_notifications")
        val MORNING_HOUR = intPreferencesKey("morning_hour")
        val MORNING_MINUTE = intPreferencesKey("morning_minute")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PLANTNET_API_KEY = stringPreferencesKey("plantnet_api_key")
        val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            seasonMode = prefs[Keys.SEASON_MODE]?.let { runCatching { SeasonMode.valueOf(it) }.getOrNull() } ?: SeasonMode.AUTO,
            winterMultiplier = prefs[Keys.WINTER_MULTIPLIER] ?: 1.4f,
            vacationEnabled = prefs[Keys.VACATION_ENABLED] ?: false,
            vacationDays = prefs[Keys.VACATION_DAYS] ?: 7,
            vacationStartMillis = prefs[Keys.VACATION_START] ?: 0L,
            doubleWateringGuardHours = prefs[Keys.DOUBLE_WATER_GUARD_HOURS] ?: 3,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            groupNotifications = prefs[Keys.GROUP_NOTIFICATIONS] ?: true,
            morningDigestHour = prefs[Keys.MORNING_HOUR] ?: 9,
            morningDigestMinute = prefs[Keys.MORNING_MINUTE] ?: 0,
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM,
            plantNetApiKey = prefs[Keys.PLANTNET_API_KEY] ?: "",
            geminiApiKey = prefs[Keys.GEMINI_API_KEY] ?: ""
        )
    }

    suspend fun getSettings(): AppSettings = settingsFlow.first()

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        val current = getSettings()
        val updated = transform(current)
        saveAll(updated)
    }

    suspend fun saveAll(s: AppSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.SEASON_MODE] = s.seasonMode.name
            prefs[Keys.WINTER_MULTIPLIER] = s.winterMultiplier
            prefs[Keys.VACATION_ENABLED] = s.vacationEnabled
            prefs[Keys.VACATION_DAYS] = s.vacationDays
            prefs[Keys.VACATION_START] = s.vacationStartMillis
            prefs[Keys.DOUBLE_WATER_GUARD_HOURS] = s.doubleWateringGuardHours
            prefs[Keys.NOTIFICATIONS_ENABLED] = s.notificationsEnabled
            prefs[Keys.GROUP_NOTIFICATIONS] = s.groupNotifications
            prefs[Keys.MORNING_HOUR] = s.morningDigestHour
            prefs[Keys.MORNING_MINUTE] = s.morningDigestMinute
            prefs[Keys.THEME_MODE] = s.themeMode.name
            prefs[Keys.PLANTNET_API_KEY] = s.plantNetApiKey
            prefs[Keys.GEMINI_API_KEY] = s.geminiApiKey
        }
    }
}
