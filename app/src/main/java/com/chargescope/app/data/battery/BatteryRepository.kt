package com.chargescope.app.data.battery

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import com.chargescope.app.domain.calculator.ChargeLevelPoint
import com.chargescope.app.domain.calculator.ChargingTimeEstimator
import com.chargescope.app.domain.calculator.RollingAverage
import com.chargescope.app.domain.model.BatterySnapshot
import com.chargescope.app.domain.model.GraphSample
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Coordinates lifecycle-aware battery telemetry collection and bounded in-memory graph samples.
 *
 * No background polling occurs when the UI is not actively collecting [observeLiveBattery].
 */
class BatteryRepository(
    context: Context,
    private val batteryReader: BatteryReader
) {
    private val appContext = context.applicationContext

    private val currentSmoother = RollingAverage(SMOOTHING_WINDOW)
    private val powerSmoother = RollingAverage(SMOOTHING_WINDOW)
    private val tempSmoother = RollingAverage(SMOOTHING_WINDOW)

    private val graphBuffer = ArrayDeque<GraphSample>(MAX_GRAPH_SAMPLES)
    private val levelHistory = ArrayDeque<ChargeLevelPoint>(MAX_LEVEL_HISTORY)

    private val _graphSamples = MutableStateFlow<List<GraphSample>>(emptyList())
    val graphSamples: StateFlow<List<GraphSample>> = _graphSamples.asStateFlow()

    private val _estimatedTimeToFullMs = MutableStateFlow<Long?>(null)
    val estimatedTimeToFullMs: StateFlow<Long?> = _estimatedTimeToFullMs.asStateFlow()

    private var lastChargingState: Boolean = false

    fun readSnapshotNow(): BatterySnapshot {
        return batteryReader.readCurrentSnapshot()
    }

    /**
     * Cold Flow that registers an [Intent.ACTION_BATTERY_CHANGED] receiver and refreshes
     * instantaneous fuel-gauge current every [LIVE_REFRESH_INTERVAL_MS] strictly while collected.
     * Cleans up the receiver and timer automatically when collection stops.
     */
    fun observeLiveBattery(): Flow<BatterySnapshot> = callbackFlow {
        fun emitSnapshot(intent: Intent?) {
            val raw = batteryReader.readCurrentSnapshot(stickyIntent = intent)
            val smoothed = attachSmoothedValues(raw)
            recordInMemorySamples(smoothed)
            trySend(smoothed)
        }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                emitSnapshot(intent)
            }
        }

        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val sticky = ContextCompat.registerReceiver(
            appContext,
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        emitSnapshot(sticky)

        val refreshJob = launch(Dispatchers.Default) {
            while (isActive) {
                delay(LIVE_REFRESH_INTERVAL_MS)
                emitSnapshot(batteryReader.readStickyBatteryIntent())
            }
        }

        awaitClose {
            refreshJob.cancel()
            try {
                appContext.unregisterReceiver(receiver)
            } catch (_: IllegalArgumentException) {
                // Receiver was already unregistered.
            }
        }
    }

    @Synchronized
    private fun attachSmoothedValues(snapshot: BatterySnapshot): BatterySnapshot {
        if (snapshot.isPluggedIn != lastChargingState) {
            currentSmoother.clear()
            powerSmoother.clear()
            tempSmoother.clear()
            levelHistory.clear()
            _estimatedTimeToFullMs.value = null
            lastChargingState = snapshot.isPluggedIn
        }

        return snapshot.copy(
            smoothedCurrentMa = currentSmoother.add(snapshot.signedDisplayCurrentMa),
            smoothedPowerWatts = powerSmoother.add(snapshot.batteryPowerWatts),
            smoothedTemperatureCelsius = tempSmoother.add(snapshot.temperatureCelsius)
        )
    }

    @Synchronized
    private fun recordInMemorySamples(snapshot: BatterySnapshot) {
        val sample = GraphSample(
            timestampMs = snapshot.timestampMs,
            currentMa = snapshot.signedDisplayCurrentMa,
            powerWatts = snapshot.batteryPowerWatts,
            temperatureCelsius = snapshot.temperatureCelsius
        )
        if (graphBuffer.size >= MAX_GRAPH_SAMPLES) {
            graphBuffer.removeFirst()
        }
        graphBuffer.addLast(sample)
        _graphSamples.value = graphBuffer.toList()

        val level = snapshot.levelPercent
        if (snapshot.isPluggedIn && level != null) {
            val lastPoint = levelHistory.lastOrNull()
            if (lastPoint == null || snapshot.timestampMs - lastPoint.timestampMs >= LEVEL_SAMPLE_MIN_GAP_MS) {
                if (levelHistory.size >= MAX_LEVEL_HISTORY) {
                    levelHistory.removeFirst()
                }
                levelHistory.addLast(ChargeLevelPoint(snapshot.timestampMs, level))
            }
            _estimatedTimeToFullMs.value = ChargingTimeEstimator.estimateTimeToFullMs(
                history = levelHistory.toList(),
                currentLevelPercent = level
            )
        } else {
            _estimatedTimeToFullMs.value = null
        }
    }

    companion object {
        const val LIVE_REFRESH_INTERVAL_MS = 1_500L
        private const val SMOOTHING_WINDOW = 5
        private const val MAX_GRAPH_SAMPLES = 700 // ~17.5 minutes at 1.5s interval
        private const val MAX_LEVEL_HISTORY = 120
        private const val LEVEL_SAMPLE_MIN_GAP_MS = 15_000L
    }
}
