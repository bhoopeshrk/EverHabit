package dev.everhabit.feature.habit

import dev.everhabit.domain.model.HabitDetails
import dev.everhabit.domain.model.HabitProgress
import java.time.LocalDate

sealed interface HabitDetailsUiState {

    data object Loading : HabitDetailsUiState

    data object NotFound : HabitDetailsUiState

    data class Content(
        val details: HabitDetails,
        val date: LocalDate,
        val progress: HabitProgress? = null,
    ) : HabitDetailsUiState

    data class Error(val message: String) : HabitDetailsUiState
}
