package com.chargescope.app.domain.calculator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChargingTimeEstimatorTest {

    @Test
    fun estimateTimeToFull_returnsNullWhenInsufficientData() {
        val points = listOf(
            ChargeLevelPoint(0L, 40),
            ChargeLevelPoint(60_000L, 41)
        )
        assertNull(ChargingTimeEstimator.estimateTimeToFullMs(points, 41))
        assertNull(ChargingTimeEstimator.estimateTimeToFullMs(emptyList(), 50))
        assertNull(ChargingTimeEstimator.estimateTimeToFullMs(points, null))
    }

    @Test
    fun estimateTimeToFull_returnsZeroWhenFull() {
        assertEquals(0L, ChargingTimeEstimator.estimateTimeToFullMs(emptyList(), 100))
    }

    @Test
    fun estimateTimeToFull_accountsForTaperAbove80Percent() {
        // 1% per minute steady rate from 50% to 55% over 5 minutes
        val points = listOf(
            ChargeLevelPoint(0L, 50),
            ChargeLevelPoint(300_000L, 55)
        )
        val estimate = ChargingTimeEstimator.estimateTimeToFullMs(points, 55)
        assertNotNull(estimate)
        // Linear would be 45 minutes; with 1.45x taper on last 20% it should be 25 + 29 = 54 min
        val minutes = estimate!! / 60_000.0
        assertEquals(54.0, minutes, 0.5)
    }

    @Test
    fun estimateTimeToFull_rejectsImplausiblyFastRate() {
        val points = listOf(
            ChargeLevelPoint(0L, 10),
            ChargeLevelPoint(120_000L, 50) // 20% per minute -> implausible
        )
        assertNull(ChargingTimeEstimator.estimateTimeToFullMs(points, 50))
    }

    @Test
    fun rollingAverage_maintainsWindowAndIgnoresNulls() {
        val avg = RollingAverage(3)
        assertNull(avg.averageOrNull())
        assertEquals(10.0, avg.add(10.0)!!, 0.001)
        assertEquals(15.0, avg.add(20.0)!!, 0.001)
        assertEquals(15.0, avg.add(null)!!, 0.001)
        assertEquals(20.0, avg.add(30.0)!!, 0.001)
        assertEquals(30.0, avg.add(40.0)!!, 0.001)
        assertTrue(avg.size == 3)
    }
}
