package dev.everhabit.feature.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.everhabit.domain.model.CalendarDay
import dev.everhabit.domain.model.HabitId
import dev.everhabit.domain.port.TimeProvider
import dev.everhabit.domain.usecase.ObserveMonthOverview
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CalendarViewModel @Inject constructor(
    observeMonthOverview: ObserveMonthOverview,
    timeProvider: TimeProvider,
) : ViewModel() {

    private val today = timeProvider.today()
    private val month = MutableStateFlow(YearMonth.from(today))
    private val selectedHabitId = MutableStateFlow<HabitId?>(null)

    val state: StateFlow<CalendarUiState> = combine(month, selectedHabitId) { m, _ -> m }
        .flatMapLatest { currentMonth ->
            observeMonthOverview(currentMonth, today)
        }
        .combine(selectedHabitId) { overview, selected ->
            CalendarUiState.Content(
                month = overview.month,
                today = today,
                habits = overview.habits,
                days = overview.days.map { day -> day.filteredTo(selected) },
                selectedHabitId = selected,
            )
        }
        .map { it as CalendarUiState }
        .catch { error ->
            emit(CalendarUiState.Error(error.message ?: "Could not load calendar"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = CalendarUiState.Loading,
        )

    fun onPreviousMonth() {
        month.update { it.minusMonths(1) }
    }

    fun onNextMonth() {
        month.update { it.plusMonths(1) }
    }

    fun onToday() {
        month.value = YearMonth.from(today)
    }

    fun onHabitSelected(habitId: HabitId?) {
        selectedHabitId.value = habitId
    }

    private fun CalendarDay.filteredTo(selected: HabitId?): CalendarDay =
        if (selected == null) {
            this
        } else {
            copy(occurrences = occurrences.filter { it.habitId == selected })
        }
}
