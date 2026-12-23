package dev.everhabit.feature.habit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.everhabit.domain.model.HabitId
import dev.everhabit.domain.port.TimeProvider
import dev.everhabit.domain.usecase.ArchiveHabit
import dev.everhabit.domain.usecase.CompleteHabit
import dev.everhabit.domain.usecase.ObserveHabitDetails
import dev.everhabit.domain.usecase.ObserveHabitProgress
import dev.everhabit.domain.usecase.RestoreHabit
import dev.everhabit.domain.usecase.SkipHabit
import dev.everhabit.domain.usecase.UndoCheckIn
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class HabitDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeHabitDetails: ObserveHabitDetails,
    observeHabitProgress: ObserveHabitProgress,
    private val completeHabit: CompleteHabit,
    private val skipHabit: SkipHabit,
    private val undoCheckIn: UndoCheckIn,
    private val archiveHabit: ArchiveHabit,
    private val restoreHabit: RestoreHabit,
    timeProvider: TimeProvider,
) : ViewModel() {

    private val habitId = HabitId(checkNotNull(savedStateHandle["habitId"]))
    private val today: LocalDate = timeProvider.today()

    val state: StateFlow<HabitDetailsUiState> = combine(
        observeHabitDetails(habitId, today),
        observeHabitProgress(habitId, today),
    ) { details, progress ->
        if (details == null) {
            HabitDetailsUiState.NotFound
        } else {
            HabitDetailsUiState.Content(
                details = details,
                date = today,
                progress = progress,
            )
        }
    }
        .catch { error ->
            emit(HabitDetailsUiState.Error(error.message ?: "Could not load this habit"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HabitDetailsUiState.Loading,
        )

    fun onToggle() {
        val current = state.value as? HabitDetailsUiState.Content ?: return
        viewModelScope.launch {
            if (current.details.isSettled) {
                undoCheckIn(habitId, today)
            } else {
                completeHabit(habitId, today)
            }
        }
    }

    fun onSkip() {
        viewModelScope.launch {
            skipHabit(habitId, today)
        }
    }

    fun onUndo() {
        viewModelScope.launch {
            undoCheckIn(habitId, today)
        }
    }

    fun onArchive() {
        viewModelScope.launch {
            archiveHabit(habitId)
        }
    }

    fun onRestore() {
        viewModelScope.launch {
            restoreHabit(habitId)
        }
    }
}
