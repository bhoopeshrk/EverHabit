package dev.everhabit.feature.habit

import dev.everhabit.domain.model.HabitDetails
import java.time.LocalDate

sealed interface HabitDetailsUiState {

    data object Loading : HabitDetailsUiState

    data object NotFound : HabitDetailsUiState

    data class Content(
        val details: HabitDetails,
        val date: LocalDate,
    ) : HabitDetailsUiState

    data class Error(val message: String) : HabitDetailsUiState
}
