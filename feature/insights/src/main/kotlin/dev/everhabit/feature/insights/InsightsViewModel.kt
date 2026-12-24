package dev.everhabit.feature.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.everhabit.domain.port.TimeProvider
import dev.everhabit.domain.usecase.ObserveInsightsOverview
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class InsightsViewModel @Inject constructor(
    observeInsightsOverview: ObserveInsightsOverview,
    timeProvider: TimeProvider,
) : ViewModel() {

    private val today = timeProvider.today()

    val state: StateFlow<InsightsUiState> = observeInsightsOverview(today)
        .map { InsightsUiState.Content(it) as InsightsUiState }
        .catch { error ->
            emit(InsightsUiState.Error(error.message ?: "Could not load insights"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = InsightsUiState.Loading,
        )
}
