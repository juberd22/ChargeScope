package com.chargescope.app.domain.calculator

import com.chargescope.app.domain.model.ChargingState
import com.chargescope.app.domain.model.CurrentDirection
import kotlin.math.abs

/**
 * Resolves the effective current direction from Android charging status and signed current.
 *
 * Android OEMs disagree on the sign convention of BATTERY_PROPERTY_CURRENT_NOW:
 * - Standard AOSP expects positive = charging, negative = discharging.
 * - Several OEMs (e.g., some Samsung, Xiaomi, OnePlus kernels) report inverted signs.
 *
 * We therefore NEVER silently discard the raw value (callers preserve it), and we determine
 * [CurrentDirection] primarily from the hardware [ChargingState] when unambiguous, falling back
 * to the sign of [currentMa] when status is unknown.
 */
object ChargingDirectionResolver {
    private const val IDLE_THRESHOLD_MA = 5.0

    fun resolve(
        chargingState: ChargingState,
        currentMa: Double?
    ): CurrentDirection {
        if (currentMa != null && abs(currentMa) < IDLE_THRESHOLD_MA && chargingState == ChargingState.FULL) {
            return CurrentDirection.IDLE
        }

        return when (chargingState) {
            ChargingState.CHARGING -> CurrentDirection.CHARGING
            ChargingState.DISCHARGING -> CurrentDirection.DISCHARGING
            ChargingState.FULL -> {
                when {
                    currentMa == null -> CurrentDirection.IDLE
                    abs(currentMa) < IDLE_THRESHOLD_MA -> CurrentDirection.IDLE
                    else -> CurrentDirection.IDLE
                }
            }
            ChargingState.NOT_CHARGING -> {
                when {
                    currentMa == null -> CurrentDirection.IDLE
                    abs(currentMa) < IDLE_THRESHOLD_MA -> CurrentDirection.IDLE
                    else -> CurrentDirection.DISCHARGING
                }
            }
            ChargingState.UNKNOWN -> {
                when {
                    currentMa == null -> CurrentDirection.UNKNOWN
                    abs(currentMa) < IDLE_THRESHOLD_MA -> CurrentDirection.IDLE
                    currentMa > 0.0 -> CurrentDirection.CHARGING
                    else -> CurrentDirection.DISCHARGING
                }
            }
        }
    }

    /**
     * Returns a display-normalized current in mA where charging is positive and discharging is
     * negative, while preserving null when unavailable. Raw signed values remain intact in
     * BatterySnapshot.rawCurrentMicroAmps and BatterySnapshot.currentMa.
     */
    fun toNormalizedDisplayMa(
        currentMa: Double?,
        direction: CurrentDirection
    ): Double? {
        if (currentMa == null || !currentMa.isFinite()) return null
        return when (direction) {
            CurrentDirection.CHARGING -> abs(currentMa)
            CurrentDirection.DISCHARGING -> -abs(currentMa)
            CurrentDirection.IDLE, CurrentDirection.UNKNOWN -> currentMa
        }
    }
}
