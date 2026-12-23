package dev.everhabit.feature.habit

import java.time.DayOfWeek
import java.time.LocalDate

data class EditHabitUiState(
    val loaded: Boolean = false,
    val name: String = "",
    val nameIssue: CreateHabitUiState.NameIssue? = null,
    val description: String = "",
    val trackingLabel: String = "Binary",
    val useWeekdaySchedule: Boolean = false,
    val selectedWeekdays: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
    val weekdayIssue: Boolean = false,
    val effectiveFrom: LocalDate,
    val saving: Boolean = false,
    val saveFailed: Boolean = false,
    val saved: Boolean = false,
)
