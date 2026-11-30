package dev.everhabit.feature.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.everhabit.domain.model.TodayHabit
import dev.everhabit.domain.port.TimeProvider
import dev.everhabit.domain.usecase.CompleteHabit
import dev.everhabit.domain.usecase.ObserveTodayHabits
import dev.everhabit.domain.usecase.UndoCheckIn
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class DashboardViewModel @Inject constructor(
    observeTodayHabits: ObserveTodayHabits,
    private val completeHabit: CompleteHabit,
    private val undoCheckIn: UndoCheckIn,
    timeProvider: TimeProvider,
) : ViewModel() {

    /** Captured once per ViewModel: the dashboard shows one occurrence date. */
    private val today: LocalDate = timeProvider.today()

    val state: StateFlow<DashboardUiState> = observeTodayHabits(today)
        .map { habits ->
            if (habits.isEmpty()) {
                DashboardUiState.Empty(today)
            } else {
                DashboardUiState.Content(
                    date = today,
                    habits = habits,
                    settledCount = habits.count { it.isSettled },
                )
            }
        }
        .catch { error -> emit(DashboardUiState.Error(error.message ?: "Could not load habits")) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DashboardUiState.Loading,
        )

    fun onToggle(habit: TodayHabit) {
        viewModelScope.launch {
            if (habit.isSettled) {
                undoCheckIn(habit.habit.id, today)
            } else {
                completeHabit(habit.habit.id, today)
            }
        }
    }
}
