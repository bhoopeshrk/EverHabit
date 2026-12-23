package dev.everhabit.feature.today

import dev.everhabit.domain.model.HabitId
import dev.everhabit.domain.model.HabitProgress
import dev.everhabit.domain.model.TodayHabit
import java.time.LocalDate

sealed interface DashboardUiState {

    data object Loading : DashboardUiState

    data class Content(
        val date: LocalDate,
        val habits: List<TodayHabit>,
        val settledCount: Int,
        val progressByHabit: Map<HabitId, HabitProgress> = emptyMap(),
    ) : DashboardUiState

    data class Empty(val date: LocalDate) : DashboardUiState

    data class Error(val message: String) : DashboardUiState
}

sealed interface DashboardEvent {
    data class ToggleCheckIn(val habit: TodayHabit) : DashboardEvent
    data class OpenHabit(val id: HabitId) : DashboardEvent
}
