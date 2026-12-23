package dev.everhabit.domain.usecase

import dev.everhabit.domain.engine.CompletionRateCalculator
import dev.everhabit.domain.engine.ScheduleEngine
import dev.everhabit.domain.engine.StreakEngine
import dev.everhabit.domain.model.HabitId
import dev.everhabit.domain.model.HabitProgress
import dev.everhabit.domain.model.StreakPolicy
import dev.everhabit.domain.model.StreakTolerance
import dev.everhabit.domain.port.CheckInRepository
import dev.everhabit.domain.port.ScheduleRepository
import dev.everhabit.domain.port.SettingsRepository
import dev.everhabit.domain.port.TimeProvider
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class SkipHabit(
    private val checkInRepository: CheckInRepository,
    private val timeProvider: TimeProvider,
) {
    /** Idempotent: repeating it keeps one SKIPPED row for the occurrence. */
    suspend operator fun invoke(habitId: HabitId, date: LocalDate): Result<Unit> =
        runCatching {
            checkInRepository.upsertSkipped(habitId, date, timeProvider.now())
            Unit
        }
}

class InvalidStreakToleranceException(val value: Int) :
    IllegalArgumentException(
        "streak tolerance must be between ${StreakTolerance.MIN} and ${StreakTolerance.MAX}, was $value",
    )

class ObserveStreakPolicy(
    private val settingsRepository: SettingsRepository,
) {
    operator fun invoke(): Flow<StreakPolicy> = settingsRepository.observeStreakPolicy()
}

class SetStreakTolerance(
    private val settingsRepository: SettingsRepository,
) {
    suspend operator fun invoke(value: Int): Result<Unit> {
        if (!StreakTolerance.isValid(value)) {
            return Result.failure(InvalidStreakToleranceException(value))
        }
        return runCatching {
            settingsRepository.setToleratedMissedOccurrences(value)
            Unit
        }
    }
}

/**
 * Single domain entry point for streak and completion-rate read models. Both the dashboard and
 * habit details observe this use case, so the numbers cannot drift between screens.
 */
class ObserveHabitProgress(
    private val scheduleRepository: ScheduleRepository,
    private val checkInRepository: CheckInRepository,
    private val settingsRepository: SettingsRepository,
    private val scheduleEngine: ScheduleEngine,
    private val streakEngine: StreakEngine,
) {
    operator fun invoke(habitId: HabitId, asOfDate: LocalDate): Flow<HabitProgress> =
        combine(
            scheduleRepository.observeSchedulesForHabit(habitId),
            checkInRepository.observeCheckInsForHabit(habitId),
            settingsRepository.observeStreakPolicy(),
        ) { schedules, checkIns, policy ->
            val earliestStart = schedules.minOfOrNull { it.effectiveFrom }
            val occurrences = if (earliestStart == null) {
                emptyList()
            } else {
                scheduleEngine.occurrencesBetween(
                    schedules = schedules,
                    from = earliestStart,
                    untilExclusive = asOfDate.plusDays(1),
                ).toList()
            }
            HabitProgress(
                streak = streakEngine.calculate(occurrences, checkIns, policy, asOfDate),
                completionRate = CompletionRateCalculator.calculate(occurrences, checkIns, asOfDate),
                policy = policy,
            )
        }
}
