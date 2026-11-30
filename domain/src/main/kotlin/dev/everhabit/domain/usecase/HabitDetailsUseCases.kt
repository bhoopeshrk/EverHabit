package dev.everhabit.domain.usecase

import dev.everhabit.domain.model.HabitDetails
import dev.everhabit.domain.model.HabitId
import dev.everhabit.domain.port.CheckInRepository
import dev.everhabit.domain.port.HabitRepository
import dev.everhabit.domain.port.ScheduleRepository
import dev.everhabit.domain.port.TimeProvider
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class ObserveHabitDetails(
    private val habitRepository: HabitRepository,
    private val scheduleRepository: ScheduleRepository,
    private val checkInRepository: CheckInRepository,
) {

    operator fun invoke(id: HabitId, date: LocalDate): Flow<HabitDetails?> =
        combine(
            habitRepository.observeHabit(id),
            scheduleRepository.observeScheduleForDate(id, date),
            checkInRepository.observeCheckIn(id, date),
        ) { habit, schedule, checkIn ->
            habit?.let {
                HabitDetails(
                    habit = it,
                    schedule = schedule?.takeIf { version -> version.covers(date) },
                    checkIn = checkIn,
                )
            }
        }
}

class CompleteHabit(
    private val checkInRepository: CheckInRepository,
    private val timeProvider: TimeProvider,
) {
    /** Idempotent: repeating it updates the same occurrence row instead of inserting a duplicate. */
    suspend operator fun invoke(habitId: HabitId, date: LocalDate): Result<Unit> =
        runCatching {
            checkInRepository.upsertCompleted(habitId, date, timeProvider.now())
            Unit
        }
}

class UndoCheckIn(
    private val checkInRepository: CheckInRepository,
) {
    /** Idempotent: calling it when nothing is recorded is a no-op, not an error. */
    suspend operator fun invoke(habitId: HabitId, date: LocalDate): Result<Unit> =
        runCatching {
            checkInRepository.deleteForOccurrence(habitId, date)
            Unit
        }
}
