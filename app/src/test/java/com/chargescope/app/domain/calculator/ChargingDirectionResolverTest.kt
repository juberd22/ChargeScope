package com.chargescope.app.domain.calculator

import com.chargescope.app.domain.model.ChargingState
import com.chargescope.app.domain.model.CurrentDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChargingDirectionResolverTest {

    @Test
    fun resolve_prefersHardwareChargingStateOverOemSign() {
        // Inverted OEM sign during charging still resolves to CHARGING
        assertEquals(
            CurrentDirection.CHARGING,
            ChargingDirectionResolver.resolve(ChargingState.CHARGING, -1800.0)
        )
        assertEquals(
            CurrentDirection.DISCHARGING,
            ChargingDirectionResolver.resolve(ChargingState.DISCHARGING, 500.0)
        )
    }

    @Test
    fun resolve_fallsBackToCurrentSignWhenStatusUnknown() {
        assertEquals(
            CurrentDirection.CHARGING,
            ChargingDirectionResolver.resolve(ChargingState.UNKNOWN, 800.0)
        )
        assertEquals(
            CurrentDirection.DISCHARGING,
            ChargingDirectionResolver.resolve(ChargingState.UNKNOWN, -300.0)
        )
        assertEquals(
            CurrentDirection.IDLE,
            ChargingDirectionResolver.resolve(ChargingState.UNKNOWN, 2.0)
        )
        assertEquals(
            CurrentDirection.UNKNOWN,
            ChargingDirectionResolver.resolve(ChargingState.UNKNOWN, null)
        )
    }

    @Test
    fun toNormalizedDisplayMa_alignsSignToDirectionAndPreservesNull() {
        assertEquals(
            1800.0,
            ChargingDirectionResolver.toNormalizedDisplayMa(-1800.0, CurrentDirection.CHARGING)!!,
            0.001
        )
        assertEquals(
            -450.0,
            ChargingDirectionResolver.toNormalizedDisplayMa(450.0, CurrentDirection.DISCHARGING)!!,
            0.001
        )
        assertNull(
            ChargingDirectionResolver.toNormalizedDisplayMa(null, CurrentDirection.CHARGING)
        )
    }
}
