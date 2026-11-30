package dev.everhabit.feature.habit

import java.time.LocalDate

data class CreateHabitUiState(
    val name: String = "",
    val nameIssue: NameIssue? = null,
    val startDate: LocalDate,
    val saving: Boolean = false,
    val saveFailed: Boolean = false,
    val saved: Boolean = false,
) {
    enum class NameIssue { BLANK, TOO_LONG }
}
