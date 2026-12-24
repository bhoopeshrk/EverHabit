package dev.everhabit.domain.usecase

import dev.everhabit.domain.engine.ScheduleEngine
import dev.everhabit.domain.model.HabitId
import dev.everhabit.domain.port.CheckInRepository
import dev.everhabit.domain.port.HabitRepository
import dev.everhabit.domain.port.ScheduleRepository
import dev.everhabit.domain.port.TimeProvider
import java.time.LocalDate
import kotlinx.coroutines.flow.first

enum class HistoricalCheckInAction { COMPLETE, SKIP, UNDO }

/** Raised when a historical check-in edit targets an invalid occurrence. */
class CheckInEditException(message: String) : IllegalArgumentException(message)

/**
 * Edits the check-in for a past or current scheduled occurrence (EH-064).
 *
 * Guards, all evaluated before any write:
 * - the habit must exist;
 * - the date must not be in the future;
 * - the date must be a scheduled occurrence under the schedule version covering it,
 *   evaluated through the shared [ScheduleEngine].
 *
 * Writes reuse the idempotent repository upserts/removal, so editing keeps exactly one row per
 * habit occurrence and streak/insights recalculate through their shared flows.
 */
class EditHistoricalCheckIn(
    private val habitRepository: HabitRepository,
    private val scheduleRepository: ScheduleRepository,
    private val checkInRepository: CheckInRepository,
    private val scheduleEngine: ScheduleEngine,
    private val timeProvider: TimeProvider,
) {

    suspend operator fun invoke(
        habitId: HabitId,
        date: LocalDate,
        action: HistoricalCheckInAction,
    ): Result<Unit> {
        habitRepository.observeHabit(habitId).first()
            ?: return Result.failure(HabitUpdateException("habit not found: ${habitId.value}"))

        if (date.isAfter(timeProvider.today())) {
            return Result.failure(CheckInEditException("cannot edit a future occurrence: $date"))
        }

        val schedules = scheduleRepository.observeSchedulesForHabit(habitId).first()
        val covering = schedules.firstOrNull { it.covers(date) }
        if (covering == null || !scheduleEngine.isScheduled(covering, date)) {
            return Result.failure(CheckInEditException("no scheduled occurrence on $date"))
        }

        val now = timeProvider.now()
        return runCatching {
            when (action) {
                HistoricalCheckInAction.COMPLETE ->
                    checkInRepository.upsertCompleted(habitId, date, now)
                HistoricalCheckInAction.SKIP ->
                    checkInRepository.upsertSkipped(habitId, date, now)
                HistoricalCheckInAction.UNDO ->
                    checkInRepository.deleteForOccurrence(habitId, date)
            }
            Unit
        }
    }
}
