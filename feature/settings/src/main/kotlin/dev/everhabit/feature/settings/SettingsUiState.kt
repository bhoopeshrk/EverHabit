package dev.everhabit.feature.settings

import dev.everhabit.domain.model.Habit
import dev.everhabit.domain.model.StreakTolerance

data class SettingsUiState(
    val tolerance: Int = StreakTolerance.DEFAULT,
    val loading: Boolean = true,
    val errorMessage: String? = null,
    val archivedHabits: List<Habit> = emptyList(),
)
