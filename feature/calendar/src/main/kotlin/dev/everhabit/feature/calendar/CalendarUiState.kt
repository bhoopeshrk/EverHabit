package dev.everhabit.feature.calendar

import dev.everhabit.domain.model.CalendarDay
import dev.everhabit.domain.model.Habit
import dev.everhabit.domain.model.HabitId
import java.time.LocalDate
import java.time.YearMonth

sealed interface CalendarUiState {

    data object Loading : CalendarUiState

    data class Error(val message: String) : CalendarUiState

    data class Content(
        val month: YearMonth,
        val today: LocalDate,
        val habits: List<Habit>,
        /** Days of [month] with occurrences already filtered to [selectedHabitId]. */
        val days: List<CalendarDay>,
        val selectedHabitId: HabitId? = null,
    ) : CalendarUiState
}
