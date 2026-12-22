package com.chargescope.app.domain.calculator

import kotlin.math.abs

/**
 * Calculates battery-side power: Power (W) = Voltage (V) * Current (A).
 *
 * Important: This is strictly battery-side power measured from the battery fuel gauge,
 * NOT USB charger output wattage (which is higher due to cable/PMIC conversion losses).
 */
object BatteryPowerCalculator {

    /**
     * Returns signed battery-side power in watts using the raw current sign.
     * Returns null if voltage or current is missing or voltage is non-positive.
     */
    fun calculateSignedPowerWatts(voltageVolts: Double?, currentAmps: Double?): Double? {
        if (voltageVolts == null || currentAmps == null) return null
        if (!voltageVolts.isFinite() || !currentAmps.isFinite()) return null
        if (voltageVolts <= 0.0) return null
        return voltageVolts * currentAmps
    }

    /**
     * Returns non-negative battery-side power magnitude in watts.
     * Returns null if voltage or current is missing or voltage is non-positive.
     */
    fun calculatePowerMagnitudeWatts(voltageVolts: Double?, currentAmps: Double?): Double? {
        val signed = calculateSignedPowerWatts(voltageVolts, currentAmps) ?: return null
        return abs(signed)
    }
}
