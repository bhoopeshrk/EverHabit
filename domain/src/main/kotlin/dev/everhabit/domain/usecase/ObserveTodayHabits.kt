package dev.everhabit.domain.usecase

import dev.everhabit.domain.model.CheckIn
import dev.everhabit.domain.model.CheckInStatus
import dev.everhabit.domain.model.TodayHabit
import dev.everhabit.domain.port.CheckInRepository
import dev.everhabit.domain.port.HabitRepository
import dev.everhabit.domain.port.ScheduleRepository
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * Emits the habits that are actually scheduled for [date], joined with the check-in for that
 * occurrence. Non-scheduled days produce no row, and future occurrences never appear.
 *
 * Schedule interval semantics live in [dev.everhabit.domain.model.HabitSchedule.covers]; this use
 * case does not re-implement them.
 */
class ObserveTodayHabits(
    private val habitRepository: HabitRepository,
    private val scheduleRepository: ScheduleRepository,
    private val checkInRepository: CheckInRepository,
) {

    operator fun invoke(date: LocalDate): Flow<List<TodayHabit>> =
        combine(
            habitRepository.observeActiveHabits(),
            scheduleRepository.observeSchedulesForDate(date),
            checkInRepository.observeCheckInsForDate(date),
        ) { habits, schedules, checkIns ->
            val scheduleByHabit = schedules
                .filter { it.covers(date) }
                .associateBy { it.habitId }
            val checkInByHabit = checkIns.associateBy { it.habitId }

            habits
                .mapNotNull { habit ->
                    val schedule = scheduleByHabit[habit.id] ?: return@mapNotNull null
                    TodayHabit(
                        habit = habit,
                        schedule = schedule,
                        checkIn = checkInByHabit[habit.id],
                    )
                }
                .sortedWith(compareBy({ it.habit.createdAt }, { it.habit.id.value }))
        }

    /** Convenience for tests and callers that only need the settled count. */
    fun settledCount(habits: List<TodayHabit>): Int =
        habits.count { it.checkIn?.status == CheckInStatus.COMPLETED }
}
