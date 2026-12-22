package com.chargescope.app.domain.calculator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BatteryPowerCalculatorTest {

    @Test
    fun calculateSignedPowerWatts_preservesSign() {
        assertEquals(12.0, BatteryPowerCalculator.calculateSignedPowerWatts(4.0, 3.0)!!, 0.0001)
        assertEquals(-6.0, BatteryPowerCalculator.calculateSignedPowerWatts(4.0, -1.5)!!, 0.0001)
    }

    @Test
    fun calculatePowerMagnitudeWatts_returnsPositiveValue() {
        assertEquals(10.0, BatteryPowerCalculator.calculatePowerMagnitudeWatts(4.0, -2.5)!!, 0.0001)
        assertEquals(8.4, BatteryPowerCalculator.calculatePowerMagnitudeWatts(4.2, 2.0)!!, 0.0001)
    }

    @Test
    fun calculatePower_returnsNullForMissingOrInvalidInputs() {
        assertNull(BatteryPowerCalculator.calculatePowerMagnitudeWatts(null, 2.0))
        assertNull(BatteryPowerCalculator.calculatePowerMagnitudeWatts(4.0, null))
        assertNull(BatteryPowerCalculator.calculatePowerMagnitudeWatts(0.0, 2.0))
        assertNull(BatteryPowerCalculator.calculatePowerMagnitudeWatts(-4.0, 2.0))
        assertNull(BatteryPowerCalculator.calculatePowerMagnitudeWatts(Double.NaN, 2.0))
        assertNull(BatteryPowerCalculator.calculatePowerMagnitudeWatts(4.0, Double.POSITIVE_INFINITY))
    }
}
