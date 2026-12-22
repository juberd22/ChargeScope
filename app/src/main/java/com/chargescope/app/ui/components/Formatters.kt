package com.chargescope.app.ui.components

import com.chargescope.app.domain.calculator.BatteryUnitConverter
import com.chargescope.app.domain.model.CurrentUnit
import com.chargescope.app.domain.model.TemperatureUnit
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object Formatters {
    const val UNAVAILABLE = "—"

    fun formatPercent(percent: Int?): String {
        return percent?.let { "$it%" } ?: UNAVAILABLE
    }

    fun formatCurrent(currentMa: Double?, unit: CurrentUnit): String {
        if (currentMa == null || !currentMa.isFinite()) return UNAVAILABLE
        return when (unit) {
            CurrentUnit.MILLIAMPS -> String.format(Locale.US, "%+.0f mA", currentMa)
            CurrentUnit.AMPS -> String.format(Locale.US, "%+.2f A", currentMa / 1_000.0)
        }
    }

    fun formatCurrentMagnitude(currentMa: Double?, unit: CurrentUnit): String {
        if (currentMa == null || !currentMa.isFinite()) return UNAVAILABLE
        val mag = abs(currentMa)
        return when (unit) {
            CurrentUnit.MILLIAMPS -> String.format(Locale.US, "%.0f mA", mag)
            CurrentUnit.AMPS -> String.format(Locale.US, "%.2f A", mag / 1_000.0)
        }
    }

    fun formatVoltage(voltageVolts: Double?): String {
        if (voltageVolts == null || !voltageVolts.isFinite()) return UNAVAILABLE
        return String.format(Locale.US, "%.2f V", voltageVolts)
    }

    fun formatPower(powerWatts: Double?): String {
        if (powerWatts == null || !powerWatts.isFinite()) return UNAVAILABLE
        return String.format(Locale.US, "%.2f W", powerWatts)
    }

    fun formatTemperature(tempCelsius: Double?, unit: TemperatureUnit): String {
        if (tempCelsius == null || !tempCelsius.isFinite()) return UNAVAILABLE
        return when (unit) {
            TemperatureUnit.CELSIUS -> String.format(Locale.US, "%.1f °C", tempCelsius)
            TemperatureUnit.FAHRENHEIT -> {
                val f = BatteryUnitConverter.celsiusToFahrenheit(tempCelsius)
                String.format(Locale.US, "%.1f °F", f)
            }
        }
    }

    fun formatChargeCounter(chargeCounterMah: Double?): String {
        if (chargeCounterMah == null || !chargeCounterMah.isFinite()) return UNAVAILABLE
        return String.format(Locale.US, "%.0f mAh", chargeCounterMah)
    }

    fun formatDuration(durationMs: Long?): String {
        if (durationMs == null || durationMs < 0L) return UNAVAILABLE
        val totalSeconds = durationMs / 1_000L
        val hours = totalSeconds / 3_600L
        val minutes = (totalSeconds % 3_600L) / 60L
        val seconds = totalSeconds % 60L
        return when {
            hours > 0 -> "${hours}h ${minutes}m"
            minutes > 0 -> "${minutes}m ${seconds}s"
            else -> "${seconds}s"
        }
    }

    fun formatEta(etaMs: Long?, isPluggedIn: Boolean, isFull: Boolean): String {
        if (isFull) return "Full"
        if (!isPluggedIn) return UNAVAILABLE
        if (etaMs == null) return "Calculating…"
        if (etaMs <= 0L) return "Full"
        val totalMinutes = (etaMs + 59_999L) / 60_000L
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            hours > 0 -> "~${hours}h ${minutes}m"
            else -> "~${minutes}m"
        }
    }

    fun formatDateTime(timestampMs: Long?): String {
        if (timestampMs == null) return UNAVAILABLE
        return DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            .format(Date(timestampMs))
    }

    fun formatShortTime(timestampMs: Long?): String {
        if (timestampMs == null) return UNAVAILABLE
        return DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(timestampMs))
    }
}
