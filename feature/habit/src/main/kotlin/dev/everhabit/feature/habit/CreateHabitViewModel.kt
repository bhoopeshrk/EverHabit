package dev.everhabit.feature.habit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.everhabit.domain.model.Recurrence
import dev.everhabit.domain.port.TimeProvider
import dev.everhabit.domain.usecase.CreateBinaryHabit
import dev.everhabit.domain.usecase.HabitValidationException
import dev.everhabit.domain.validation.HabitName
import java.time.DayOfWeek
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class CreateHabitViewModel @Inject constructor(
    private val createBinaryHabit: CreateBinaryHabit,
    timeProvider: TimeProvider,
) : ViewModel() {

    private val _state = MutableStateFlow(
        CreateHabitUiState(startDate = timeProvider.today()),
    )
    val state: StateFlow<CreateHabitUiState> = _state.asStateFlow()

    fun onNameChange(value: String) {
        _state.update { it.copy(name = value, nameIssue = null, saveFailed = false) }
    }

    fun onStartDateChange(date: LocalDate) {
        _state.update { it.copy(startDate = date) }
    }

    fun onUseWeekdayScheduleChange(value: Boolean) {
        _state.update { it.copy(useWeekdaySchedule = value, weekdayIssue = false) }
    }

    fun onToggleWeekday(day: DayOfWeek) {
        _state.update { state ->
            val updated = if (day in state.selectedWeekdays) {
                state.selectedWeekdays - day
            } else {
                state.selectedWeekdays + day
            }
            state.copy(selectedWeekdays = updated, weekdayIssue = false)
        }
    }

    fun onSave() {
        val current = _state.value
        if (current.saving) return

        val recurrence = if (current.useWeekdaySchedule) {
            if (current.selectedWeekdays.isEmpty()) {
                _state.update { it.copy(weekdayIssue = true) }
                return
            }
            Recurrence.Weekdays(current.selectedWeekdays)
        } else {
            Recurrence.Daily
        }

        _state.update {
            it.copy(saving = true, saveFailed = false, nameIssue = null, weekdayIssue = false)
        }

        viewModelScope.launch {
            val result = createBinaryHabit(current.name, current.startDate, recurrence)
            result.fold(
                onSuccess = {
                    _state.update { it.copy(saving = false, saved = true) }
                },
                onFailure = { error ->
                    val issue = (error as? HabitValidationException)?.issue
                    _state.update {
                        it.copy(
                            saving = false,
                            saveFailed = issue == null,
                            nameIssue = when (issue) {
                                HabitName.Issue.BLANK -> CreateHabitUiState.NameIssue.BLANK
                                HabitName.Issue.TOO_LONG -> CreateHabitUiState.NameIssue.TOO_LONG
                                null -> null
                            },
                        )
                    }
                },
            )
        }
    }
}
