package com.chargescope.app.domain.calculator

import com.chargescope.app.domain.model.BatterySnapshot
import com.chargescope.app.domain.model.ChargerSource
import com.chargescope.app.domain.model.ChargingSession
import kotlin.math.abs

/**
 * Incrementally aggregates valid battery snapshots into a [ChargingSession] without storing
 * every raw sample in SQLite.
 */
class SessionAggregator(
    val sessionId: Long,
    val startTimestampMs: Long,
    val initialPercent: Int?,
    private var chargingSource: ChargerSource
) {
    private var lastTimestampMs: Long = startTimestampMs
    private var finalPercent: Int? = initialPercent
    private var currentSumMa: Double = 0.0
    private var currentSampleCount: Int = 0
    private var peakPowerWatts: Double? = null
    private var peakTempCelsius: Double? = null

    fun record(snapshot: BatterySnapshot) {
        if (snapshot.timestampMs > lastTimestampMs) {
            lastTimestampMs = snapshot.timestampMs
        }

        snapshot.levelPercent?.let { finalPercent = it }

        if (snapshot.chargerSource != ChargerSource.NONE) {
            chargingSource = snapshot.chargerSource
        }

        snapshot.currentMa?.let { ma ->
            if (ma.isFinite()) {
                currentSumMa += abs(ma)
                currentSampleCount += 1
            }
        }

        snapshot.batteryPowerWatts?.let { watts ->
            if (watts.isFinite() && watts >= 0.0) {
                val currentPeak = peakPowerWatts
                if (currentPeak == null || watts > currentPeak) {
                    peakPowerWatts = watts
                }
            }
        }

        snapshot.temperatureCelsius?.let { tempC ->
            if (tempC.isFinite()) {
                val currentPeak = peakTempCelsius
                if (currentPeak == null || tempC > currentPeak) {
                    peakTempCelsius = tempC
                }
            }
        }
    }

    fun toSession(
        endTimestampMs: Long? = null,
        isComplete: Boolean = false,
        wasInterrupted: Boolean = false
    ): ChargingSession {
        val effectiveEnd = endTimestampMs ?: lastTimestampMs
        val durationMs = calculateDurationMs(startTimestampMs, effectiveEnd)
        val avgCurrentMa = if (currentSampleCount > 0) {
            currentSumMa / currentSampleCount
        } else {
            null
        }
        return ChargingSession(
            id = sessionId,
            startTimestampMs = startTimestampMs,
            endTimestampMs = if (isComplete) effectiveEnd else null,
            initialPercent = initialPercent,
            finalPercent = finalPercent,
            durationMs = durationMs,
            avgValidCurrentMa = avgCurrentMa,
            peakPowerWatts = peakPowerWatts,
            peakTempCelsius = peakTempCelsius,
            chargingSource = chargingSource,
            isComplete = isComplete,
            wasInterrupted = wasInterrupted
        )
    }

    companion object {
        fun calculateDurationMs(startTimestampMs: Long, endTimestampMs: Long): Long {
            return (endTimestampMs - startTimestampMs).coerceAtLeast(0L)
        }
    }
}
