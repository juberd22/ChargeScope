package com.chargescope.app.domain.calculator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BatteryUnitConverterTest {

    @Test
    fun microAmpsToMilliAmps_convertsSignedValues() {
        assertEquals(1500.0, BatteryUnitConverter.microAmpsToMilliAmps(1_500_000)!!, 0.0001)
        assertEquals(-420.5, BatteryUnitConverter.microAmpsToMilliAmps(-420_500)!!, 0.0001)
        assertEquals(0.0, BatteryUnitConverter.microAmpsToMilliAmps(0)!!, 0.0001)
    }

    @Test
    fun microAmpsToMilliAmps_returnsNullForUnavailable() {
        assertNull(BatteryUnitConverter.microAmpsToMilliAmps(null))
        assertNull(BatteryUnitConverter.microAmpsToMilliAmps(Int.MIN_VALUE))
    }

    @Test
    fun microAmpsToAmps_convertsSignedValues() {
        assertEquals(2.25, BatteryUnitConverter.microAmpsToAmps(2_250_000)!!, 0.00001)
        assertEquals(-0.75, BatteryUnitConverter.microAmpsToAmps(-750_000)!!, 0.00001)
        assertNull(BatteryUnitConverter.microAmpsToAmps(Int.MIN_VALUE))
        assertNull(BatteryUnitConverter.microAmpsToAmps(null))
    }

    @Test
    fun millivoltsToVolts_validAndInvalid() {
        assertEquals(4.185, BatteryUnitConverter.millivoltsToVolts(4185)!!, 0.0001)
        assertNull(BatteryUnitConverter.millivoltsToVolts(null))
        assertNull(BatteryUnitConverter.millivoltsToVolts(0))
        assertNull(BatteryUnitConverter.millivoltsToVolts(-100))
    }

    @Test
    fun tenthsCelsiusToCelsius_validAndInvalid() {
        assertEquals(32.5, BatteryUnitConverter.tenthsCelsiusToCelsius(325)!!, 0.0001)
        assertEquals(-2.0, BatteryUnitConverter.tenthsCelsiusToCelsius(-20)!!, 0.0001)
        assertNull(BatteryUnitConverter.tenthsCelsiusToCelsius(null))
        assertNull(BatteryUnitConverter.tenthsCelsiusToCelsius(Int.MIN_VALUE))
    }

    @Test
    fun microAmpHoursToMilliAmpHours_handlesUnavailableAndZero() {
        assertEquals(3850.0, BatteryUnitConverter.microAmpHoursToMilliAmpHours(3_850_000)!!, 0.001)
        assertNull(BatteryUnitConverter.microAmpHoursToMilliAmpHours(null))
        assertNull(BatteryUnitConverter.microAmpHoursToMilliAmpHours(Int.MIN_VALUE))
        assertNull(BatteryUnitConverter.microAmpHoursToMilliAmpHours(0))
        assertNull(BatteryUnitConverter.microAmpHoursToMilliAmpHours(-500))
    }

    @Test
    fun celsiusToFahrenheit_convertsCorrectly() {
        assertEquals(32.0, BatteryUnitConverter.celsiusToFahrenheit(0.0), 0.001)
        assertEquals(212.0, BatteryUnitConverter.celsiusToFahrenheit(100.0), 0.001)
        assertEquals(95.0, BatteryUnitConverter.celsiusToFahrenheit(35.0), 0.001)
    }

    @Test
    fun computePercent_handlesNormalAndEdgeCases() {
        assertEquals(50, BatteryUnitConverter.computePercent(50, 100))
        assertEquals(75, BatteryUnitConverter.computePercent(150, 200))
        assertNull(BatteryUnitConverter.computePercent(null, 100))
        assertNull(BatteryUnitConverter.computePercent(50, 0))
        assertNull(BatteryUnitConverter.computePercent(-1, 100))
    }

    @Test
    fun normalizeCapacity_rejectsUnavailableAndOutOfRange() {
        assertEquals(84, BatteryUnitConverter.normalizeCapacity(84))
        assertNull(BatteryUnitConverter.normalizeCapacity(Int.MIN_VALUE))
        assertNull(BatteryUnitConverter.normalizeCapacity(-5))
        assertNull(BatteryUnitConverter.normalizeCapacity(101))
    }
}
