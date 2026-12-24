package dev.everhabit.domain.port

import dev.everhabit.domain.model.CheckIn
import dev.everhabit.domain.model.CheckInId
import dev.everhabit.domain.model.Habit
import dev.everhabit.domain.model.HabitId
import dev.everhabit.domain.model.HabitSchedule
import dev.everhabit.domain.model.ScheduleId
import dev.everhabit.domain.model.StreakPolicy
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

interface HabitRepository {
    fun observeActiveHabits(): Flow<List<Habit>>
    fun observeArchivedHabits(): Flow<List<Habit>>
    fun observeHabit(id: HabitId): Flow<Habit?>
    suspend fun insert(habit: Habit)

    /** Persists edits to an existing habit row. Tracking type must be preserved by the caller. */
    suspend fun update(habit: Habit)
}

interface ScheduleRepository {
    fun observeAllSchedules(): Flow<List<HabitSchedule>>
    fun observeSchedulesForDate(date: LocalDate): Flow<List<HabitSchedule>>
    fun observeScheduleForDate(habitId: HabitId, date: LocalDate): Flow<HabitSchedule?>
    fun observeSchedulesForHabit(habitId: HabitId): Flow<List<HabitSchedule>>
    suspend fun insert(schedule: HabitSchedule): ScheduleId

    /**
     * Closes a schedule version at [untilExclusive] (exclusive upper bound). The version row and
     * its historical meaning for earlier dates are preserved; only the interval end is set.
     */
    suspend fun closeVersion(scheduleId: ScheduleId, untilExclusive: LocalDate)
}

interface CheckInRepository {
    fun observeCheckInsForDate(date: LocalDate): Flow<List<CheckIn>>
    fun observeCheckIn(habitId: HabitId, date: LocalDate): Flow<CheckIn?>
    fun observeCheckInsForHabit(habitId: HabitId): Flow<List<CheckIn>>
    fun observeCheckInsBetween(from: LocalDate, untilExclusive: LocalDate): Flow<List<CheckIn>>

    /**
     * Inserts or replaces the COMPLETED check-in for the given occurrence. Implementations must be
     * idempotent so a double tap cannot create a duplicate row.
     */
    suspend fun upsertCompleted(habitId: HabitId, date: LocalDate, at: Instant): CheckInId

    /**
     * Inserts or replaces the SKIPPED check-in for the given occurrence. Like completion this is
     * idempotent and never creates a second row for the same occurrence.
     */
    suspend fun upsertSkipped(habitId: HabitId, date: LocalDate, at: Instant): CheckInId

    /** Removes the check-in for the occurrence. No-op when none exists. */
    suspend fun deleteForOccurrence(habitId: HabitId, date: LocalDate)
}

interface SettingsRepository {
    fun observeStreakPolicy(): Flow<StreakPolicy>
    suspend fun setToleratedMissedOccurrences(value: Int)
}

/** Keeps multi-table writes atomic without leaking a persistence library into the domain. */
interface TransactionRunner {
    suspend fun <T> inTransaction(block: suspend () -> T): T
}

interface IdProvider {
    fun newId(): String
}

/**
 * All "now" and "today" lookups go through this port. The domain must never call
 * [LocalDate.now] or [System.currentTimeMillis] directly.
 */
interface TimeProvider {
    fun now(): Instant
    fun today(): LocalDate
}
