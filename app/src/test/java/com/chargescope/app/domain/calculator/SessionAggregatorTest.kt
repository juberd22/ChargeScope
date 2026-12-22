package com.chargescope.app.domain.calculator

import com.chargescope.app.domain.model.BatterySnapshot
import com.chargescope.app.domain.model.ChargerSource
import com.chargescope.app.domain.model.ChargingState
import com.chargescope.app.domain.model.CurrentDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionAggregatorTest {

    @Test
    fun aggregatesValidSamplesAndIgnoresNulls() {
        val aggregator = SessionAggregator(
            sessionId = 42L,
            startTimestampMs = 1_000L,
            initialPercent = 20,
            chargingSource = ChargerSource.AC
        )

        aggregator.record(
            makeSnapshot(
                timestampMs = 61_000L,
                levelPercent = 22,
                currentMa = 2000.0,
                powerWatts = 8.4,
                tempCelsius = 33.5
            )
        )
        aggregator.record(
            makeSnapshot(
                timestampMs = 121_000L,
                levelPercent = 25,
                currentMa = null, // missing reading must not lower average to 0
                powerWatts = null,
                tempCelsius = 36.2
            )
        )
        aggregator.record(
            makeSnapshot(
                timestampMs = 181_000L,
                levelPercent = 28,
                currentMa = 1000.0,
                powerWatts = 4.2,
                tempCelsius = 34.0
            )
        )

        val session = aggregator.toSession(endTimestampMs = 181_000L, isComplete = true)
        assertEquals(42L, session.id)
        assertEquals(180_000L, session.durationMs)
        assertEquals(20, session.initialPercent)
        assertEquals(28, session.finalPercent)
        assertEquals(8, session.percentGained)
        assertEquals(1500.0, session.avgValidCurrentMa!!, 0.001)
        assertEquals(8.4, session.peakPowerWatts!!, 0.001)
        assertEquals(36.2, session.peakTempCelsius!!, 0.001)
        assertTrue(session.isComplete)
    }

    @Test
    fun keepsStatsNullWhenNoValidReadingsWereObserved() {
        val aggregator = SessionAggregator(
            sessionId = 1L,
            startTimestampMs = 5_000L,
            initialPercent = 50,
            chargingSource = ChargerSource.USB
        )
        aggregator.record(
            makeSnapshot(
                timestampMs = 10_000L,
                levelPercent = 50,
                currentMa = null,
                powerWatts = null,
                tempCelsius = null
            )
        )
        val session = aggregator.toSession(endTimestampMs = 10_000L, isComplete = true)
        assertNull(session.avgValidCurrentMa)
        assertNull(session.peakPowerWatts)
        assertNull(session.peakTempCelsius)
        assertEquals(5_000L, session.durationMs)
    }

    private fun makeSnapshot(
        timestampMs: Long,
        levelPercent: Int?,
        currentMa: Double?,
        powerWatts: Double?,
        tempCelsius: Double?
    ) = BatterySnapshot(
        timestampMs = timestampMs,
        levelPercent = levelPercent,
        rawCapacityPercent = levelPercent,
        rawCurrentMicroAmps = currentMa?.let { (it * 1000).toInt() },
        rawChargeCounterMicroAh = null,
        rawVoltageMillivolts = 4200,
        rawTemperatureTenthsC = tempCelsius?.let { (it * 10).toInt() },
        chargingState = ChargingState.CHARGING,
        chargerSource = ChargerSource.AC,
        currentDirection = CurrentDirection.CHARGING,
        currentMa = currentMa,
        currentAmps = currentMa?.div(1000.0),
        signedDisplayCurrentMa = currentMa,
        voltageVolts = 4.2,
        batteryPowerWatts = powerWatts,
        temperatureCelsius = tempCelsius,
        chargeCounterMah = null
    )
}
