package com.chargescope.app.domain.model

/**
 * Immutable snapshot of hardware battery readings captured at a single instant.
 * Nullable fields represent readings that the device did not report or marked unavailable
 * (e.g. [Int.MIN_VALUE] from BatteryManager). Unavailable readings are never coerced to zero.
 */
data class BatterySnapshot(
    val timestampMs: Long,
    val levelPercent: Int?,
    val rawCapacityPercent: Int?,
    val rawCurrentMicroAmps: Int?,
    val rawChargeCounterMicroAh: Int?,
    val rawVoltageMillivolts: Int?,
    val rawTemperatureTenthsC: Int?,
    val chargingState: ChargingState,
    val chargerSource: ChargerSource,
    val currentDirection: CurrentDirection,
    /** Derived current in milliamperes, preserving original hardware sign. */
    val currentMa: Double?,
    /** Derived current in amperes, preserving original hardware sign. */
    val currentAmps: Double?,
    /** Magnitude-oriented current in mA with sign aligned to [currentDirection] for display if desired. */
    val signedDisplayCurrentMa: Double?,
    val voltageVolts: Double?,
    /** Calculated battery-side power in watts: Voltage (V) * |Current (A)|. Null if either input is missing. */
    val batteryPowerWatts: Double?,
    val temperatureCelsius: Double?,
    val chargeCounterMah: Double?,
    /** Smoothed presentation values kept strictly separate from raw measurements. */
    val smoothedCurrentMa: Double? = null,
    val smoothedPowerWatts: Double? = null,
    val smoothedTemperatureCelsius: Double? = null
) {
    val isPluggedIn: Boolean
        get() = chargerSource != ChargerSource.NONE

    val isActivelyCharging: Boolean
        get() = isPluggedIn && (chargingState == ChargingState.CHARGING || chargingState == ChargingState.FULL)
}
