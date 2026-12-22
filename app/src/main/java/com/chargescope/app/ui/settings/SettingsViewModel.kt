package com.chargescope.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.chargescope.app.data.battery.BatteryRepository
import com.chargescope.app.data.database.ChargingHistoryRepository
import com.chargescope.app.data.preferences.PreferencesRepository
import com.chargescope.app.domain.model.CurrentUnit
import com.chargescope.app.domain.model.TemperatureUnit
import com.chargescope.app.domain.model.ThemeMode
import com.chargescope.app.domain.model.UserPreferences
import com.chargescope.app.notification.ChargingNotificationManager
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val preferencesRepository: PreferencesRepository,
    private val historyRepository: ChargingHistoryRepository,
    private val batteryRepository: BatteryRepository,
    private val notificationManager: ChargingNotificationManager
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = preferencesRepository.userPreferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = UserPreferences()
        )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    fun setTemperatureUnit(unit: TemperatureUnit) {
        viewModelScope.launch {
            preferencesRepository.setTemperatureUnit(unit)
        }
    }

    fun setCurrentUnit(unit: CurrentUnit) {
        viewModelScope.launch {
            preferencesRepository.setCurrentUnit(unit)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setNotificationsEnabled(enabled)
            if (enabled) {
                val snapshot = batteryRepository.readSnapshotNow()
                notificationManager.showOrUpdateChargingNotification(snapshot, enabled = true)
            } else {
                notificationManager.dismiss()
            }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            historyRepository.clearAllCompletedHistory()
        }
    }

    fun hasNotificationPermission(): Boolean = notificationManager.hasNotificationPermission()

    class Factory(
        private val preferencesRepository: PreferencesRepository,
        private val historyRepository: ChargingHistoryRepository,
        private val batteryRepository: BatteryRepository,
        private val notificationManager: ChargingNotificationManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(
                preferencesRepository = preferencesRepository,
                historyRepository = historyRepository,
                batteryRepository = batteryRepository,
                notificationManager = notificationManager
            ) as T
        }
    }
}
