package dev.everhabit.domain.usecase

import dev.everhabit.domain.engine.ScheduleEngine
import dev.everhabit.domain.model.CalendarDay
import dev.everhabit.domain.model.CalendarOccurrence
import dev.everhabit.domain.model.CalendarOccurrenceStatus
import dev.everhabit.domain.model.CheckInStatus
import dev.everhabit.domain.model.MonthOverview
import dev.everhabit.domain.port.CheckInRepository
import dev.everhabit.domain.port.HabitRepository
import dev.everhabit.domain.port.ScheduleRepository
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * Month calendar read model (EH-080).
 *
 * Occurrences come from the shared [ScheduleEngine] over each habit's full schedule history, so
 * schedule versions, weekday recurrences, and inclusive/exclusive bounds behave exactly as in
 * streak calculations. Statuses are derived here, in the domain layer: a past occurrence with no
 * row is [CalendarOccurrenceStatus.MISSED], the evaluation date's unrecorded occurrence is
 * [CalendarOccurrenceStatus.NOT_RECORDED_YET], and future occurrences are
 * [CalendarOccurrenceStatus.SCHEDULED_FUTURE]. Non-scheduled days have no occurrences.
 */
class ObserveMonthOverview(
    private val habitRepository: HabitRepository,
    private val scheduleRepository: ScheduleRepository,
    private val checkInRepository: CheckInRepository,
    private val scheduleEngine: ScheduleEngine,
) {

    operator fun invoke(month: YearMonth, asOfDate: LocalDate): Flow<MonthOverview> {
        val from = month.atDay(1)
        val untilExclusive = month.plusMonths(1).atDay(1)
        return combine(
            habitRepository.observeActiveHabits(),
            scheduleRepository.observeAllSchedules(),
            checkInRepository.observeCheckInsBetween(from, untilExclusive),
        ) { habits, schedules, checkIns ->
            val checkInByOccurrence = checkIns.associateBy { it.habitId to it.occurrenceDate }
            val schedulesByHabit = schedules.groupBy { it.habitId }

            val occurrencesByDate = mutableMapOf<LocalDate, MutableList<CalendarOccurrence>>()
            habits.forEach { habit ->
                val habitSchedules = schedulesByHabit[habit.id].orEmpty()
                if (habitSchedules.isEmpty()) return@forEach
                scheduleEngine.occurrencesBetween(habitSchedules, from, untilExclusive)
                    .forEach { occurrence ->
                        val status = when (
                            checkInByOccurrence[occurrence.habitId to occurrence.date]?.status
                        ) {
                            CheckInStatus.COMPLETED -> CalendarOccurrenceStatus.COMPLETED
                            CheckInStatus.SKIPPED -> CalendarOccurrenceStatus.SKIPPED
                            null -> when {
                                occurrence.date.isBefore(asOfDate) ->
                                    CalendarOccurrenceStatus.MISSED
                                occurrence.date == asOfDate ->
                                    CalendarOccurrenceStatus.NOT_RECORDED_YET
                                else -> CalendarOccurrenceStatus.SCHEDULED_FUTURE
                            }
                        }
                        occurrencesByDate.getOrPut(occurrence.date) { mutableListOf() }
                            .add(CalendarOccurrence(habit.id, status))
                    }
            }

            val days = (0 until month.lengthOfMonth()).map { offset ->
                val date = from.plusDays(offset.toLong())
                CalendarDay(
                    date = date,
                    occurrences = occurrencesByDate[date].orEmpty()
                        .sortedBy { it.habitId.value },
                )
            }
            MonthOverview(month = month, habits = habits, days = days)
        }
    }
}
