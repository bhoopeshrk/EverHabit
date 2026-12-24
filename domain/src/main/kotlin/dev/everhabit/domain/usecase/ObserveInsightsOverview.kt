package dev.everhabit.domain.usecase

import dev.everhabit.domain.engine.CompletionRateCalculator
import dev.everhabit.domain.engine.ScheduleEngine
import dev.everhabit.domain.engine.StreakEngine
import dev.everhabit.domain.model.CompletionRate
import dev.everhabit.domain.model.HabitInsight
import dev.everhabit.domain.model.InsightsOverview
import dev.everhabit.domain.model.ScheduledOccurrence
import dev.everhabit.domain.port.CheckInRepository
import dev.everhabit.domain.port.HabitRepository
import dev.everhabit.domain.port.ScheduleRepository
import dev.everhabit.domain.port.SettingsRepository
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

/**
 * Insights read model (EH-090/EH-091/EH-092) for active habits.
 *
 * Streaks and every completion rate come from the shared engines with the approved semantics:
 * rate is `completed / (completed + missed)` through [asOfDate]; skipped, pending-today, and
 * future occurrences never enter the denominator. Weekly period is the ISO week
 * (Monday..Sunday) containing [asOfDate]; monthly period is its calendar month. Both are
 * bounded by [asOfDate] because the calculator only counts occurrences up to it.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ObserveInsightsOverview(
    private val habitRepository: HabitRepository,
    private val scheduleRepository: ScheduleRepository,
    private val checkInRepository: CheckInRepository,
    private val settingsRepository: SettingsRepository,
    private val scheduleEngine: ScheduleEngine,
    private val streakEngine: StreakEngine,
) {

    operator fun invoke(asOfDate: LocalDate): Flow<InsightsOverview> {
        val weekStart = asOfDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val weekEnd = weekStart.plusDays(6)
        val month = YearMonth.from(asOfDate)
        val monthStart = month.atDay(1)

        return combine(
            habitRepository.observeActiveHabits(),
            scheduleRepository.observeAllSchedules(),
            settingsRepository.observeStreakPolicy(),
        ) { habits, schedules, policy -> Triple(habits, schedules, policy) }
            .flatMapLatest { (habits, schedules, policy) ->
                // All-time rates need every check-in since the earliest schedule version.
                val fromAll = schedules.minOfOrNull { it.effectiveFrom } ?: asOfDate
                checkInRepository.observeCheckInsBetween(fromAll, asOfDate.plusDays(1))
                    .map { checkIns ->
            val schedulesByHabit = schedules.groupBy { it.habitId }
            val checkInsByHabit = checkIns.groupBy { it.habitId }

            val insights = habits.map { habit ->
                val habitSchedules = schedulesByHabit[habit.id].orEmpty()
                val habitCheckIns = checkInsByHabit[habit.id].orEmpty()
                val from = habitSchedules.minOfOrNull { it.effectiveFrom } ?: asOfDate
                val occurrences = if (habitSchedules.isEmpty()) {
                    emptyList()
                } else {
                    scheduleEngine.occurrencesBetween(
                        schedules = habitSchedules,
                        from = from,
                        untilExclusive = asOfDate.plusDays(1),
                    ).toList()
                }

                HabitInsight(
                    habit = habit,
                    streak = streakEngine.calculate(occurrences, habitCheckIns, policy, asOfDate),
                    completionRate = CompletionRateCalculator.calculate(
                        occurrences,
                        habitCheckIns,
                        asOfDate,
                    ),
                    weekly = rateInPeriod(
                        occurrences.filter { inWeek(it, weekStart, weekEnd) },
                        habitCheckIns,
                        asOfDate,
                    ),
                    monthly = rateInPeriod(
                        occurrences.filter { inMonth(it, monthStart, asOfDate) },
                        habitCheckIns,
                        asOfDate,
                    ),
                )
            }

            InsightsOverview(
                asOfDate = asOfDate,
                weekStart = weekStart,
                weekEnd = weekEnd,
                month = month,
                habits = insights.sortedWith(
                    compareBy({ it.habit.createdAt }, { it.habit.id.value }),
                ),
            )
                }
            }
    }

    private fun inWeek(occurrence: ScheduledOccurrence, weekStart: LocalDate, weekEnd: LocalDate) =
        !occurrence.date.isBefore(weekStart) && !occurrence.date.isAfter(weekEnd)

    private fun inMonth(occurrence: ScheduledOccurrence, monthStart: LocalDate, asOfDate: LocalDate) =
        !occurrence.date.isBefore(monthStart) && !occurrence.date.isAfter(asOfDate)

    private fun rateInPeriod(
        occurrences: List<ScheduledOccurrence>,
        checkIns: List<dev.everhabit.domain.model.CheckIn>,
        asOfDate: LocalDate,
    ): CompletionRate = CompletionRateCalculator.calculate(occurrences, checkIns, asOfDate)
}
