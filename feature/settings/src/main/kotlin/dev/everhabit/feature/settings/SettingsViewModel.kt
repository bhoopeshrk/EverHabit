package dev.everhabit.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.everhabit.domain.usecase.ObserveStreakPolicy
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
    private val setStreakTolerance: SetStreakTolerance,
) : ViewModel() {

    private val errorMessage = MutableStateFlow<String?>(null)

    val state: StateFlow<SettingsUiState> = combine(
        observeStreakPolicy(),
        errorMessage,
    ) { policy, error ->
        SettingsUiState(
            tolerance = policy.toleratedMissedOccurrences,
            loading = false,
            errorMessage = error,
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
