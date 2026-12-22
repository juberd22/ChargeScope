package com.chargescope.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.chargescope.app.domain.model.CurrentUnit
import com.chargescope.app.domain.model.TemperatureUnit
import com.chargescope.app.domain.model.ThemeMode
import com.chargescope.app.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.chargeScopeDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "chargescope_preferences"
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val TEMPERATURE_UNIT = stringPreferencesKey("temperature_unit")
        val CURRENT_UNIT = stringPreferencesKey("current_unit")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    }

    val userPreferences: Flow<UserPreferences> = context.chargeScopeDataStore.data.map { prefs ->
        UserPreferences(
            themeMode = prefs[Keys.THEME_MODE]
                ?.let { raw -> runCatching { ThemeMode.valueOf(raw) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
            temperatureUnit = prefs[Keys.TEMPERATURE_UNIT]
                ?.let { raw -> runCatching { TemperatureUnit.valueOf(raw) }.getOrNull() }
                ?: TemperatureUnit.CELSIUS,
            currentUnit = prefs[Keys.CURRENT_UNIT]
                ?.let { raw -> runCatching { CurrentUnit.valueOf(raw) }.getOrNull() }
                ?: CurrentUnit.MILLIAMPS,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true
        )
    }

    suspend fun getCurrentPreferences(): UserPreferences = userPreferences.first()

    suspend fun setThemeMode(mode: ThemeMode) {
        context.chargeScopeDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setTemperatureUnit(unit: TemperatureUnit) {
        context.chargeScopeDataStore.edit { it[Keys.TEMPERATURE_UNIT] = unit.name }
    }

    suspend fun setCurrentUnit(unit: CurrentUnit) {
        context.chargeScopeDataStore.edit { it[Keys.CURRENT_UNIT] = unit.name }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.chargeScopeDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }
}
