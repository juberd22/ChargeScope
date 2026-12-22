package com.chargescope.app.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.chargescope.app.data.battery.BatteryRepository
import com.chargescope.app.data.database.ChargingHistoryRepository
import com.chargescope.app.data.preferences.PreferencesRepository
import com.chargescope.app.domain.model.BatterySnapshot
import com.chargescope.app.domain.model.ChargingSession
import com.chargescope.app.domain.model.GraphMetric
import com.chargescope.app.domain.model.GraphSample
import com.chargescope.app.domain.model.GraphTimeRange
import com.chargescope.app.domain.model.UserPreferences
import com.chargescope.app.notification.ChargingNotificationManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn

data class DashboardUiState(
    val snapshot: BatterySnapshot? = null,
    val activeSession: ChargingSession? = null,
    val graphSamples: List<GraphSample> = emptyList(),
    val estimatedTimeToFullMs: Long? = null,
    val preferences: UserPreferences = UserPreferences(),
    val selectedMetric: GraphMetric = GraphMetric.CURRENT,
    val selectedRange: GraphTimeRange = GraphTimeRange.FIVE_MINUTES
)

class DashboardViewModel(
    private val batteryRepository: BatteryRepository,
    private val historyRepository: ChargingHistoryRepository,
    private val preferencesRepository: PreferencesRepository,
    private val notificationManager: ChargingNotificationManager
) : ViewModel() {

    private val selectedMetric = MutableStateFlow(GraphMetric.CURRENT)
    private val selectedRange = MutableStateFlow(GraphTimeRange.FIVE_MINUTES)

    private val liveSnapshotFlow = batteryRepository.observeLiveBattery()
        .onEach { snapshot ->
            historyRepository.onSnapshotReceived(snapshot)
            val prefs = preferencesRepository.getCurrentPreferences()
            if (snapshot.isPluggedIn) {
                notificationManager.showOrUpdateChargingNotification(
                    snapshot = snapshot,
                    enabled = prefs.notificationsEnabled
                )
            } else {
                notificationManager.dismiss()
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = batteryRepository.readSnapshotNow()
        )

    private val graphAndEtaFlow = combine(
        batteryRepository.graphSamples,
        batteryRepository.estimatedTimeToFullMs,
        selectedMetric,
        selectedRange
    ) { samples, eta, metric, range ->
        Quad(samples, eta, metric, range)
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        liveSnapshotFlow,
        historyRepository.activeSession,
        preferencesRepository.userPreferences,
        graphAndEtaFlow
    ) { snapshot, session, prefs, quad ->
        DashboardUiState(
            snapshot = snapshot,
            activeSession = session,
            graphSamples = quad.first,
            estimatedTimeToFullMs = quad.second,
            preferences = prefs,
            selectedMetric = quad.third,
            selectedRange = quad.fourth
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = DashboardUiState(snapshot = batteryRepository.readSnapshotNow())
    )

    fun selectMetric(metric: GraphMetric) {
        selectedMetric.value = metric
    }

    fun selectRange(range: GraphTimeRange) {
        selectedRange.value = range
    }

    private data class Quad<A, B, C, D>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D
    )

    class Factory(
        private val batteryRepository: BatteryRepository,
        private val historyRepository: ChargingHistoryRepository,
        private val preferencesRepository: PreferencesRepository,
        private val notificationManager: ChargingNotificationManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DashboardViewModel(
                batteryRepository = batteryRepository,
                historyRepository = historyRepository,
                preferencesRepository = preferencesRepository,
                notificationManager = notificationManager
            ) as T
        }
    }
}
