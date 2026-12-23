package dev.everhabit.feature.habit

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.everhabit.domain.model.HabitId
import dev.everhabit.domain.model.Recurrence
import dev.everhabit.domain.model.TrackingType
import dev.everhabit.domain.port.TimeProvider
import dev.everhabit.domain.usecase.HabitValidationException
import dev.everhabit.domain.usecase.ObserveHabitDetails
import dev.everhabit.domain.usecase.UpdateHabit
import dev.everhabit.domain.validation.HabitName
import java.time.DayOfWeek
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class EditHabitViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    observeHabitDetails: ObserveHabitDetails,
    private val updateHabit: UpdateHabit,
    timeProvider: TimeProvider,
) : ViewModel() {

    private val habitId = HabitId(checkNotNull(savedStateHandle["habitId"]))
    private val today = timeProvider.today()

    private val _state = MutableStateFlow(EditHabitUiState(effectiveFrom = today))
    val state: StateFlow<EditHabitUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val details = observeHabitDetails(habitId, today).first { it != null } ?: return@launch
            val recurrence = details.schedule?.recurrence
            val weekdays = (recurrence as? Recurrence.Weekdays)?.days
            _state.update { current ->
                if (current.loaded) {
                    current
                } else {
                    current.copy(
                        loaded = true,
                        name = details.habit.name,
                        description = details.habit.description.orEmpty(),
                        trackingLabel = trackingLabel(details.habit.trackingType),
                        useWeekdaySchedule = weekdays != null,
                        selectedWeekdays = weekdays ?: DayOfWeek.entries.toSet(),
                    )
                }
            }
        }
    }

    fun onNameChange(value: String) {
        _state.update { it.copy(name = value, nameIssue = null, saveFailed = false) }
    }

    fun onDescriptionChange(value: String) {
        _state.update { it.copy(description = value, saveFailed = false) }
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
        if (current.saving || !current.loaded) return

        val recurrence: Recurrence = if (current.useWeekdaySchedule) {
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
            val result = updateHabit(
                habitId = habitId,
                name = current.name,
                description = current.description,
                recurrence = recurrence,
                effectiveFrom = today,
            )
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

    private fun trackingLabel(type: TrackingType): String = when (type) {
        TrackingType.BINARY -> "Binary"
        TrackingType.NUMERICAL -> "Numerical"
        TrackingType.COUNT -> "Count"
        TrackingType.DURATION -> "Duration"
    }
}
