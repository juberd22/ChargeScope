package com.chargescope.app.domain.calculator

/**
 * Pure unit conversion functions for Android BatteryManager hardware readings.
 *
 * Rules:
 * - [Int.MIN_VALUE] always means "unsupported / unavailable" in BatteryManager and returns null.
 * - Unavailable values are never coerced to zero.
 */
object BatteryUnitConverter {
    private const val MICRO_TO_MILLI = 1_000.0
    private const val MICRO_TO_BASE = 1_000_000.0
    private const val MILLI_TO_BASE = 1_000.0
    private const val TENTHS_TO_UNIT = 10.0

    fun isAvailableProperty(rawValue: Int): Boolean {
        return rawValue != Int.MIN_VALUE
    }

    /**
     * Converts microamperes (µA) to milliamperes (mA), preserving sign.
     * Returns null if [microAmps] is null or [Int.MIN_VALUE].
     */
    fun microAmpsToMilliAmps(microAmps: Int?): Double? {
        if (microAmps == null || !isAvailableProperty(microAmps)) return null
        return microAmps.toDouble() / MICRO_TO_MILLI
    }

    /**
     * Converts microamperes (µA) to amperes (A), preserving sign.
     * Returns null if [microAmps] is null or [Int.MIN_VALUE].
     */
    fun microAmpsToAmps(microAmps: Int?): Double? {
        if (microAmps == null || !isAvailableProperty(microAmps)) return null
        return microAmps.toDouble() / MICRO_TO_BASE
    }

    /**
     * Converts millivolts (mV) to volts (V).
     * Returns null if [millivolts] is null or non-positive.
     */
    fun millivoltsToVolts(millivolts: Int?): Double? {
        if (millivolts == null || millivolts <= 0) return null
        return millivolts.toDouble() / MILLI_TO_BASE
    }

    /**
     * Converts tenths of a degree Celsius (e.g. 325 -> 32.5 °C).
     * Returns null if [tenthsCelsius] is null or [Int.MIN_VALUE].
     */
    fun tenthsCelsiusToCelsius(tenthsCelsius: Int?): Double? {
        if (tenthsCelsius == null || !isAvailableProperty(tenthsCelsius)) return null
        return tenthsCelsius.toDouble() / TENTHS_TO_UNIT
    }

    /**
     * Converts microampere-hours (µAh) to milliampere-hours (mAh).
     * Returns null if [microAmpHours] is null, [Int.MIN_VALUE], or negative.
     * A value of 0 is treated as unavailable because Android devices without a coulomb counter
     * commonly return 0 or [Int.MIN_VALUE].
     */
    fun microAmpHoursToMilliAmpHours(microAmpHours: Int?): Double? {
        if (microAmpHours == null || !isAvailableProperty(microAmpHours) || microAmpHours <= 0) {
            return null
        }
        return microAmpHours.toDouble() / MICRO_TO_MILLI
    }

    /**
     * Converts Celsius to Fahrenheit for display.
     */
    fun celsiusToFahrenheit(celsius: Double): Double {
        return (celsius * 9.0 / 5.0) + 32.0
    }

    /**
     * Computes percentage from EXTRA_LEVEL and EXTRA_SCALE.
     * Returns null if either is missing or scale <= 0.
     */
    fun computePercent(level: Int?, scale: Int?): Int? {
        if (level == null || scale == null || level < 0 || scale <= 0) return null
        return ((level * 100.0) / scale).toInt().coerceIn(0, 100)
    }

    /**
     * Normalizes BATTERY_PROPERTY_CAPACITY. Returns null when outside 0..100 or [Int.MIN_VALUE].
     */
    fun normalizeCapacity(rawCapacity: Int?): Int? {
        if (rawCapacity == null || !isAvailableProperty(rawCapacity)) return null
        return if (rawCapacity in 0..100) rawCapacity else null
    }
}
