package com.chargescope.app.data.battery

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.chargescope.app.domain.calculator.BatteryPowerCalculator
import com.chargescope.app.domain.calculator.BatteryUnitConverter
import com.chargescope.app.domain.calculator.ChargingDirectionResolver
import com.chargescope.app.domain.model.BatterySnapshot
import com.chargescope.app.domain.model.ChargerSource
import com.chargescope.app.domain.model.ChargingState

/**
 * Reads raw hardware battery telemetry from Android [BatteryManager] and the sticky
 * [Intent.ACTION_BATTERY_CHANGED] broadcast.
 *
 * Unavailable values (e.g. [Int.MIN_VALUE]) are mapped strictly to null and never coerced to zero.
 */
class BatteryReader(context: Context) {
    private val appContext = context.applicationContext
    private val batteryManager =
        appContext.getSystemService(Context.BATTERY_SERVICE) as BatteryManager

    fun readCurrentSnapshot(
        stickyIntent: Intent? = readStickyBatteryIntent(),
        timestampMs: Long = System.currentTimeMillis()
    ): BatterySnapshot {
        val rawCapacity = readIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val rawCurrentMicroAmps = readIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        val rawChargeCounterMicroAh = readIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)

        val extraLevel = stickyIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, Int.MIN_VALUE)
            ?.takeIf { it != Int.MIN_VALUE }
        val extraScale = stickyIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, Int.MIN_VALUE)
            ?.takeIf { it != Int.MIN_VALUE }
        val extraVoltageMv = stickyIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, Int.MIN_VALUE)
            ?.takeIf { it != Int.MIN_VALUE }
        val extraTempTenthsC = stickyIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
            ?.takeIf { it != Int.MIN_VALUE }
        val extraStatus = stickyIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val extraPlugged = stickyIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0

        val normalizedCapacity = BatteryUnitConverter.normalizeCapacity(rawCapacity)
        val levelFromIntent = BatteryUnitConverter.computePercent(extraLevel, extraScale)
        val effectivePercent = levelFromIntent ?: normalizedCapacity

        val chargingState = mapChargingState(extraStatus)
        val chargerSource = mapChargerSource(extraPlugged)

        val currentMa = BatteryUnitConverter.microAmpsToMilliAmps(rawCurrentMicroAmps)
        val currentAmps = BatteryUnitConverter.microAmpsToAmps(rawCurrentMicroAmps)
        val currentDirection = ChargingDirectionResolver.resolve(chargingState, currentMa)
        val normalizedDisplayMa =
            ChargingDirectionResolver.toNormalizedDisplayMa(currentMa, currentDirection)

        val voltageVolts = BatteryUnitConverter.millivoltsToVolts(extraVoltageMv)
        val batteryPowerWatts = BatteryPowerCalculator.calculatePowerMagnitudeWatts(
            voltageVolts = voltageVolts,
            currentAmps = currentAmps
        )
        val tempCelsius = BatteryUnitConverter.tenthsCelsiusToCelsius(extraTempTenthsC)
        val chargeCounterMah =
            BatteryUnitConverter.microAmpHoursToMilliAmpHours(rawChargeCounterMicroAh)

        return BatterySnapshot(
            timestampMs = timestampMs,
            levelPercent = effectivePercent,
            rawCapacityPercent = normalizedCapacity,
            rawCurrentMicroAmps = rawCurrentMicroAmps?.takeIf { BatteryUnitConverter.isAvailableProperty(it) },
            rawChargeCounterMicroAh = rawChargeCounterMicroAh?.takeIf { BatteryUnitConverter.isAvailableProperty(it) && it > 0 },
            rawVoltageMillivolts = extraVoltageMv?.takeIf { it > 0 },
            rawTemperatureTenthsC = extraTempTenthsC,
            chargingState = chargingState,
            chargerSource = chargerSource,
            currentDirection = currentDirection,
            currentMa = currentMa,
            currentAmps = currentAmps,
            signedDisplayCurrentMa = normalizedDisplayMa,
            voltageVolts = voltageVolts,
            batteryPowerWatts = batteryPowerWatts,
            temperatureCelsius = tempCelsius,
            chargeCounterMah = chargeCounterMah
        )
    }

    fun readStickyBatteryIntent(): Intent? {
        return try {
            appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        } catch (_: Exception) {
            null
        }
    }

    private fun readIntProperty(propertyId: Int): Int? {
        return try {
            val value = batteryManager.getIntProperty(propertyId)
            if (value == Int.MIN_VALUE) null else value
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        fun mapChargingState(status: Int): ChargingState {
            return when (status) {
                BatteryManager.BATTERY_STATUS_CHARGING -> ChargingState.CHARGING
                BatteryManager.BATTERY_STATUS_DISCHARGING -> ChargingState.DISCHARGING
                BatteryManager.BATTERY_STATUS_NOT_CHARGING -> ChargingState.NOT_CHARGING
                BatteryManager.BATTERY_STATUS_FULL -> ChargingState.FULL
                else -> ChargingState.UNKNOWN
            }
        }

        fun mapChargerSource(plugged: Int): ChargerSource {
            return when {
                plugged and BatteryManager.BATTERY_PLUGGED_AC != 0 -> ChargerSource.AC
                plugged and BatteryManager.BATTERY_PLUGGED_USB != 0 -> ChargerSource.USB
                plugged and BatteryManager.BATTERY_PLUGGED_WIRELESS != 0 -> ChargerSource.WIRELESS
                plugged and BatteryManager.BATTERY_PLUGGED_DOCK != 0 -> ChargerSource.OTHER
                plugged > 0 -> ChargerSource.OTHER
                else -> ChargerSource.NONE
            }
        }
    }
}
