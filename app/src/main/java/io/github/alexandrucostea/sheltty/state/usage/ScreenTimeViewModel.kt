package io.github.alexandrucostea.sheltty.state.usage

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.alexandrucostea.sheltty.data.usage.LabeledScreenTimeDay
import io.github.alexandrucostea.sheltty.data.usage.ScreenTimeRepository
import io.github.alexandrucostea.sheltty.state.NoticeBus
import io.github.alexandrucostea.sheltty.state.openAccessSettingsOrNotify
import java.time.LocalDate
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface ScreenTimeUiState {
    data object Loading : ScreenTimeUiState

    data object NeedsAccess : ScreenTimeUiState

    data class Days(val daysOldestFirst: List<LabeledScreenTimeDay>, val selected: LocalDate) :
        ScreenTimeUiState
}

class ScreenTimeViewModel(
    private val screenTimeRepository: ScreenTimeRepository,
    private val noticeBus: NoticeBus
) : ViewModel() {
    private val state = MutableStateFlow<ScreenTimeUiState>(ScreenTimeUiState.Loading)
    val uiState: StateFlow<ScreenTimeUiState> = state.asStateFlow()
    private var loadJob: Job? = null

    // Loads nothing itself: the screen reloads on every resume, the first one included.
    fun resetToLoading() {
        loadJob?.cancel()
        state.value = ScreenTimeUiState.Loading
    }

    fun reloadKeepingSelection() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val days = screenTimeRepository.readDaysIfAllowed()
            state.update { old -> next(old, days) }
        }
    }

    fun selectDay(date: LocalDate) {
        state.update { old ->
            if (old is ScreenTimeUiState.Days && old.daysOldestFirst.any { it.date == date }) {
                old.copy(selected = date)
            } else {
                old
            }
        }
    }

    fun openAccessSettingsOrNotify(): Boolean =
        screenTimeRepository.openAccessSettingsOrNotify(noticeBus)

    private fun next(old: ScreenTimeUiState, days: List<LabeledScreenTimeDay>?): ScreenTimeUiState {
        if (days == null) return ScreenTimeUiState.NeedsAccess
        val today = days.last().date
        val kept = (old as? ScreenTimeUiState.Days)
            ?.takeIf { it.selected != it.daysOldestFirst.last().date }
            ?.selected
            ?.takeIf { selected -> days.any { it.date == selected } }
        return ScreenTimeUiState.Days(days, kept ?: today)
    }
}
