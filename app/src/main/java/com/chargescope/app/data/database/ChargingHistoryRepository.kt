package com.chargescope.app.data.database

import com.chargescope.app.domain.calculator.SessionAggregator
import com.chargescope.app.domain.model.BatterySnapshot
import com.chargescope.app.domain.model.ChargingSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Manages local charging history and the active charging session.
 * Minimizes database writes by aggregating stats in memory and flushing only on start,
 * periodic checkpoints, and session completion.
 */
class ChargingHistoryRepository(
    private val dao: ChargingSessionDao
) {
    private val sessionMutex = Mutex()
    private var activeAggregator: SessionAggregator? = null
    private var lastCheckpointMs: Long = 0L

    private val _activeSession = MutableStateFlow<ChargingSession?>(null)
    val activeSession: StateFlow<ChargingSession?> = _activeSession.asStateFlow()

    val completedSessions: Flow<List<ChargingSession>> =
        dao.observeCompletedSessions().map { entities ->
            entities.map { it.toDomain() }
        }

    /**
     * Reconciles persisted active sessions with the actual current charging state after process
     * start or device reboot.
     */
    suspend fun reconcileOnStartup(currentSnapshot: BatterySnapshot) = sessionMutex.withLock {
        val incomplete = dao.getAllActiveSessions()
        if (currentSnapshot.isPluggedIn) {
            val latest = incomplete.firstOrNull()
            // Mark any duplicate stale incomplete sessions as interrupted & complete.
            incomplete.drop(1).forEach { stale ->
                dao.update(
                    stale.copy(
                        endTimestampMs = stale.startTimestampMs + stale.durationMs,
                        isComplete = true,
                        wasInterrupted = true
                    )
                )
            }
            if (latest != null) {
                val aggregator = SessionAggregator(
                    sessionId = latest.id,
                    startTimestampMs = latest.startTimestampMs,
                    initialPercent = latest.initialPercent,
                    chargingSource = latest.toDomain().chargingSource
                )
                aggregator.record(currentSnapshot)
                activeAggregator = aggregator
                lastCheckpointMs = currentSnapshot.timestampMs
                _activeSession.value = aggregator.toSession(isComplete = false)
            } else {
                startSessionLocked(currentSnapshot)
            }
        } else {
            // Device is unplugged: close any leftover incomplete sessions cleanly.
            incomplete.forEach { stale ->
                val endMs = stale.startTimestampMs + stale.durationMs
                dao.update(
                    stale.copy(
                        endTimestampMs = endMs.coerceAtMost(currentSnapshot.timestampMs),
                        durationMs = SessionAggregator.calculateDurationMs(
                            stale.startTimestampMs,
                            endMs.coerceAtMost(currentSnapshot.timestampMs)
                        ),
                        isComplete = true,
                        wasInterrupted = true
                    )
                )
            }
            activeAggregator = null
            _activeSession.value = null
        }
    }

    suspend fun onPowerConnected(snapshot: BatterySnapshot) = sessionMutex.withLock {
        if (activeAggregator == null) {
            startSessionLocked(snapshot)
        } else {
            activeAggregator?.record(snapshot)
            _activeSession.value = activeAggregator?.toSession(isComplete = false)
        }
    }

    suspend fun onPowerDisconnected(snapshot: BatterySnapshot) = sessionMutex.withLock {
        val aggregator = activeAggregator
        if (aggregator != null) {
            aggregator.record(snapshot)
            val completed = aggregator.toSession(
                endTimestampMs = snapshot.timestampMs,
                isComplete = true,
                wasInterrupted = false
            )
            dao.update(ChargingSessionEntity.fromDomain(completed))
        } else {
            // Process might have been killed between connect and disconnect; finalize DB row if any.
            dao.getAllActiveSessions().forEach { entity ->
                val completed = entity.copy(
                    endTimestampMs = snapshot.timestampMs,
                    finalPercent = snapshot.levelPercent ?: entity.finalPercent,
                    durationMs = SessionAggregator.calculateDurationMs(
                        entity.startTimestampMs,
                        snapshot.timestampMs
                    ),
                    isComplete = true,
                    wasInterrupted = true
                )
                dao.update(completed)
            }
        }
        activeAggregator = null
        _activeSession.value = null
    }

    suspend fun onSnapshotReceived(snapshot: BatterySnapshot) = sessionMutex.withLock {
        if (!snapshot.isPluggedIn) {
            if (activeAggregator != null) {
                val aggregator = activeAggregator!!
                val completed = aggregator.toSession(
                    endTimestampMs = snapshot.timestampMs,
                    isComplete = true,
                    wasInterrupted = false
                )
                dao.update(ChargingSessionEntity.fromDomain(completed))
                activeAggregator = null
                _activeSession.value = null
            }
            return@withLock
        }

        val aggregator = activeAggregator ?: run {
            startSessionLocked(snapshot)
            return@withLock
        }

        aggregator.record(snapshot)
        val inProgress = aggregator.toSession(isComplete = false)
        _activeSession.value = inProgress

        if (snapshot.timestampMs - lastCheckpointMs >= CHECKPOINT_INTERVAL_MS) {
            dao.update(ChargingSessionEntity.fromDomain(inProgress))
            lastCheckpointMs = snapshot.timestampMs
        }
    }

    suspend fun deleteSession(id: Long) {
        dao.deleteById(id)
    }

    suspend fun clearAllCompletedHistory() {
        dao.deleteAllCompleted()
    }

    private suspend fun startSessionLocked(snapshot: BatterySnapshot) {
        val initialEntity = ChargingSessionEntity(
            startTimestampMs = snapshot.timestampMs,
            endTimestampMs = null,
            initialPercent = snapshot.levelPercent,
            finalPercent = snapshot.levelPercent,
            durationMs = 0L,
            avgValidCurrentMa = null,
            peakPowerWatts = null,
            peakTempCelsius = snapshot.temperatureCelsius,
            chargingSource = snapshot.chargerSource.name,
            isComplete = false,
            wasInterrupted = false
        )
        val id = dao.insert(initialEntity)
        val aggregator = SessionAggregator(
            sessionId = id,
            startTimestampMs = snapshot.timestampMs,
            initialPercent = snapshot.levelPercent,
            chargingSource = snapshot.chargerSource
        )
        aggregator.record(snapshot)
        activeAggregator = aggregator
        lastCheckpointMs = snapshot.timestampMs
        _activeSession.value = aggregator.toSession(isComplete = false)
    }

    companion object {
        private const val CHECKPOINT_INTERVAL_MS = 60_000L
    }
}
