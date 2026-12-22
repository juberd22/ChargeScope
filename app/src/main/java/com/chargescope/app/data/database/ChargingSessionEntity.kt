package com.chargescope.app.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.chargescope.app.domain.model.ChargerSource
import com.chargescope.app.domain.model.ChargingSession

@Entity(tableName = "charging_sessions")
data class ChargingSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val startTimestampMs: Long,
    val endTimestampMs: Long?,
    val initialPercent: Int?,
    val finalPercent: Int?,
    val durationMs: Long,
    val avgValidCurrentMa: Double?,
    val peakPowerWatts: Double?,
    val peakTempCelsius: Double?,
    val chargingSource: String,
    val isComplete: Boolean,
    val wasInterrupted: Boolean
) {
    fun toDomain(): ChargingSession {
        val source = runCatching { ChargerSource.valueOf(chargingSource) }
            .getOrDefault(ChargerSource.OTHER)
        return ChargingSession(
            id = id,
            startTimestampMs = startTimestampMs,
            endTimestampMs = endTimestampMs,
            initialPercent = initialPercent,
            finalPercent = finalPercent,
            durationMs = durationMs,
            avgValidCurrentMa = avgValidCurrentMa,
            peakPowerWatts = peakPowerWatts,
            peakTempCelsius = peakTempCelsius,
            chargingSource = source,
            isComplete = isComplete,
            wasInterrupted = wasInterrupted
        )
    }

    companion object {
        fun fromDomain(session: ChargingSession): ChargingSessionEntity {
            return ChargingSessionEntity(
                id = session.id,
                startTimestampMs = session.startTimestampMs,
                endTimestampMs = session.endTimestampMs,
                initialPercent = session.initialPercent,
                finalPercent = session.finalPercent,
                durationMs = session.durationMs,
                avgValidCurrentMa = session.avgValidCurrentMa,
                peakPowerWatts = session.peakPowerWatts,
                peakTempCelsius = session.peakTempCelsius,
                chargingSource = session.chargingSource.name,
                isComplete = session.isComplete,
                wasInterrupted = session.wasInterrupted
            )
        }
    }
}
