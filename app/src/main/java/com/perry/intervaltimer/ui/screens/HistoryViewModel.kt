package com.perry.intervaltimer.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.perry.intervaltimer.data.CompletedWorkoutEntity
import com.perry.intervaltimer.data.HistoryRepository
import com.perry.intervaltimer.data.HistoryStats
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HistoryUiState(
    val entries: List<CompletedWorkoutEntity> = emptyList(),
    val stats: HistoryStats = HistoryStats(0, 0, 0, 0),
    val loaded: Boolean = false
)

class HistoryViewModel(private val repository: HistoryRepository) : ViewModel() {

    val uiState: StateFlow<HistoryUiState> = repository.observeHistory()
        .map { entries ->
            HistoryUiState(entries, HistoryStats.from(entries, System.currentTimeMillis()), loaded = true)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HistoryUiState())

    fun delete(id: Long) {
        viewModelScope.launch { repository.delete(id) }
    }

    fun clearAll() {
        viewModelScope.launch { repository.clear() }
    }
}
