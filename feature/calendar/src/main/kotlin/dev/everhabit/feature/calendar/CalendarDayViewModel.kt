package dev.everhabit.feature.calendar

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.everhabit.domain.port.TimeProvider
import dev.everhabit.domain.usecase.ObserveMonthOverview
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * Date detail read model (EH-081). Occurrence statuses come from the shared
 * [ObserveMonthOverview] derivation; this ViewModel only selects the requested day.
 */
@HiltViewModel
class CalendarDayViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeMonthOverview: ObserveMonthOverview,
    timeProvider: TimeProvider,
) : ViewModel() {

    private val date: LocalDate = LocalDate.parse(checkNotNull(savedStateHandle["date"]))
    private val today: LocalDate = timeProvider.today()

    val state: StateFlow<CalendarDayUiState> =
        observeMonthOverview(YearMonth.from(date), today)
            .map { overview ->
                CalendarDayUiState.Content(
                    date = date,
                    day = overview.days.single { it.date == date },
                    habits = overview.habits,
                ) as CalendarDayUiState
            }
            .catch { error ->
                emit(CalendarDayUiState.Error(error.message ?: "Could not load this date"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = CalendarDayUiState.Loading,
            )
}
