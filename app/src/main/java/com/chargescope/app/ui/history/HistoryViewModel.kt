package com.chargescope.app.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.chargescope.app.data.database.ChargingHistoryRepository
import com.chargescope.app.data.preferences.PreferencesRepository
import com.chargescope.app.domain.model.ChargingSession
import com.chargescope.app.domain.model.UserPreferences
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HistoryUiState(
    val sessions: List<ChargingSession> = emptyList(),
    val preferences: UserPreferences = UserPreferences()
)

class HistoryViewModel(
    private val historyRepository: ChargingHistoryRepository,
    preferencesRepository: PreferencesRepository
) : ViewModel() {

    val uiState: StateFlow<HistoryUiState> = combine(
        historyRepository.completedSessions,
        preferencesRepository.userPreferences
    ) { sessions, prefs ->
        HistoryUiState(
            sessions = sessions,
            preferences = prefs
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HistoryUiState()
    )

    fun deleteSession(id: Long) {
        viewModelScope.launch {
            historyRepository.deleteSession(id)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            historyRepository.clearAllCompletedHistory()
        }
    }

    class Factory(
        private val historyRepository: ChargingHistoryRepository,
        private val preferencesRepository: PreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HistoryViewModel(
                historyRepository = historyRepository,
                preferencesRepository = preferencesRepository
            ) as T
        }
    }
}
