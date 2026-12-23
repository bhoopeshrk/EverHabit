package dev.everhabit.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.everhabit.domain.model.HabitId
import dev.everhabit.domain.usecase.ObserveArchivedHabits
import dev.everhabit.domain.usecase.ObserveStreakPolicy
import dev.everhabit.domain.usecase.RestoreHabit
import dev.everhabit.domain.usecase.SetStreakTolerance
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    observeStreakPolicy: ObserveStreakPolicy,
    observeArchivedHabits: ObserveArchivedHabits,
    private val setStreakTolerance: SetStreakTolerance,
    private val restoreHabit: RestoreHabit,
) : ViewModel() {

    private val errorMessage = MutableStateFlow<String?>(null)

    val state: StateFlow<SettingsUiState> = combine(
        observeStreakPolicy(),
        errorMessage,
        observeArchivedHabits(),
    ) { policy, error, archived ->
        SettingsUiState(
            tolerance = policy.toleratedMissedOccurrences,
            loading = false,
            errorMessage = error,
            archivedHabits = archived,
        )
    }
        .catch { error ->
            emit(
                SettingsUiState(
                    loading = false,
                    errorMessage = error.message ?: "Could not load settings.",
                ),
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SettingsUiState(),
        )

    fun onRestoreArchived(habitId: HabitId) {
        viewModelScope.launch {
            errorMessage.value = null
            val result = restoreHabit(habitId)
            if (result.isFailure) {
                errorMessage.value = "Could not restore habit. Nothing was changed."
            }
        }
    }

    fun onToleranceSelected(value: Int) {
        viewModelScope.launch {
            errorMessage.value = null
            val result = setStreakTolerance(value)
            if (result.isFailure) {
                errorMessage.value = "Could not save tolerance. Nothing was changed."
            }
        }
    }
}
