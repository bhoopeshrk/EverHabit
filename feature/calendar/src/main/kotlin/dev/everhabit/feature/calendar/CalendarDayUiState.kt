package dev.everhabit.feature.calendar

import dev.everhabit.domain.model.CalendarDay
import dev.everhabit.domain.model.Habit
import java.time.LocalDate

sealed interface CalendarDayUiState {

    data object Loading : CalendarDayUiState

    data class Error(val message: String) : CalendarDayUiState

    data class Content(
        val date: LocalDate,
        val day: CalendarDay,
        val habits: List<Habit>,
        val actionError: String? = null,
    ) : CalendarDayUiState
}
