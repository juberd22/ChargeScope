package com.chargescope.app.domain.model

data class ChargingSession(
    val id: Long = 0,
    val startTimestampMs: Long,
    val endTimestampMs: Long?,
    val initialPercent: Int?,
    val finalPercent: Int?,
    val durationMs: Long,
    val avgValidCurrentMa: Double?,
    val peakPowerWatts: Double?,
    val peakTempCelsius: Double?,
    val chargingSource: ChargerSource,
    val isComplete: Boolean,
    val wasInterrupted: Boolean = false
) {
    val percentGained: Int?
        get() = if (initialPercent != null && finalPercent != null) {
            finalPercent - initialPercent
        } else {
            null
        }
}

data class GraphSample(
    val timestampMs: Long,
    val currentMa: Double?,
    val powerWatts: Double?,
    val temperatureCelsius: Double?
)

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val currentUnit: CurrentUnit = CurrentUnit.MILLIAMPS,
    val notificationsEnabled: Boolean = true
)
