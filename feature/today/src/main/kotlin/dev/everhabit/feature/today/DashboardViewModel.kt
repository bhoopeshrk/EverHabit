package dev.everhabit.feature.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.everhabit.domain.model.TodayHabit
import dev.everhabit.domain.port.TimeProvider
import dev.everhabit.domain.usecase.CompleteHabit
import dev.everhabit.domain.usecase.ObserveHabitProgress
import dev.everhabit.domain.usecase.ObserveTodayHabits
import dev.everhabit.domain.usecase.SkipHabit
import dev.everhabit.domain.usecase.UndoCheckIn
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DashboardViewModel @Inject constructor(
    observeTodayHabits: ObserveTodayHabits,
    private val observeHabitProgress: ObserveHabitProgress,
    private val completeHabit: CompleteHabit,
    private val skipHabit: SkipHabit,
    private val undoCheckIn: UndoCheckIn,
    timeProvider: TimeProvider,
) : ViewModel() {

    /** Captured once per ViewModel: the dashboard shows one occurrence date. */
    private val today: LocalDate = timeProvider.today()

    val state: StateFlow<DashboardUiState> = observeTodayHabits(today)
        .flatMapLatest { habits ->
            if (habits.isEmpty()) {
                flowOf(DashboardUiState.Empty(today))
            } else {
                val progressFlows = habits.map { habit ->
                    observeHabitProgress(habit.habit.id, today)
                        .map { progress -> habit.habit.id to progress }
                }
                combine(progressFlows) { pairs ->
                    val progressByHabit = pairs.toMap()
                    DashboardUiState.Content(
                        date = today,
                        habits = habits,
                        settledCount = habits.count { it.isSettled },
                        progressByHabit = progressByHabit,
                    )
                }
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

    fun onSkip(habit: TodayHabit) {
        viewModelScope.launch {
            skipHabit(habit.habit.id, today)
        }
    }

    fun onUndo(habit: TodayHabit) {
        viewModelScope.launch {
            undoCheckIn(habit.habit.id, today)
        }
    }
}
