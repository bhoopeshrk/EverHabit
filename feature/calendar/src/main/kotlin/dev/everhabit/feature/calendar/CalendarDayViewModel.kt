package dev.everhabit.feature.calendar

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.everhabit.domain.model.HabitId
import dev.everhabit.domain.port.TimeProvider
import dev.everhabit.domain.usecase.EditHistoricalCheckIn
import dev.everhabit.domain.usecase.HistoricalCheckInAction
import dev.everhabit.domain.usecase.ObserveMonthOverview
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Date detail read model (EH-081). Occurrence statuses come from the shared
 * [ObserveMonthOverview] derivation; this ViewModel only selects the requested day.
 */
@HiltViewModel
class CalendarDayViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeMonthOverview: ObserveMonthOverview,
    private val editHistoricalCheckIn: EditHistoricalCheckIn,
    timeProvider: TimeProvider,
) : ViewModel() {

    private val date: LocalDate = LocalDate.parse(checkNotNull(savedStateHandle["date"]))
    private val today: LocalDate = timeProvider.today()
    private val actionError = MutableStateFlow<String?>(null)

    val state: StateFlow<CalendarDayUiState> =
        observeMonthOverview(YearMonth.from(date), today)
            .map { overview ->
                CalendarDayUiState.Content(
                    date = date,
                    day = overview.days.single { it.date == date },
                    habits = overview.habits,
                )
            }
            .combine(actionError) { content, error -> content.copy(actionError = error) }
            .map { it as CalendarDayUiState }
            .catch { error ->
                emit(CalendarDayUiState.Error(error.message ?: "Could not load this date"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = CalendarDayUiState.Loading,
            )

    fun onComplete(habitId: HabitId) = edit(habitId, HistoricalCheckInAction.COMPLETE)

    fun onSkip(habitId: HabitId) = edit(habitId, HistoricalCheckInAction.SKIP)

    fun onUndo(habitId: HabitId) = edit(habitId, HistoricalCheckInAction.UNDO)

    private fun edit(habitId: HabitId, action: HistoricalCheckInAction) {
        viewModelScope.launch {
            actionError.value = null
            val result = editHistoricalCheckIn(habitId, date, action)
            if (result.isFailure) {
                actionError.value = "Could not update this check-in. Nothing was changed."
            }
        }
    }
}
