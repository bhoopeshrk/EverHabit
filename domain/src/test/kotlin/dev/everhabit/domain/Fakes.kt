package dev.everhabit.domain

import dev.everhabit.domain.model.CheckIn
import dev.everhabit.domain.model.CheckInId
import dev.everhabit.domain.model.CheckInStatus
import dev.everhabit.domain.model.Habit
import dev.everhabit.domain.model.HabitId
import dev.everhabit.domain.model.HabitSchedule
import dev.everhabit.domain.model.ScheduleId
import dev.everhabit.domain.model.SkippedOccurrenceBehavior
import dev.everhabit.domain.model.StreakPolicy
import dev.everhabit.domain.model.StreakTolerance
import dev.everhabit.domain.port.CheckInRepository
import dev.everhabit.domain.port.HabitRepository
import dev.everhabit.domain.port.IdProvider
import dev.everhabit.domain.port.ScheduleRepository
import dev.everhabit.domain.port.SettingsRepository
import dev.everhabit.domain.port.TimeProvider
import dev.everhabit.domain.port.TransactionRunner
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeHabitRepository : HabitRepository {
    val stored = MutableStateFlow<List<Habit>>(emptyList())

    override fun observeActiveHabits(): Flow<List<Habit>> =
        stored.map { habits -> habits.filterNot { it.archived } }

    override fun observeArchivedHabits(): Flow<List<Habit>> =
        stored.map { habits -> habits.filter { it.archived } }

    override fun observeHabit(id: HabitId): Flow<Habit?> =
        stored.map { habits -> habits.firstOrNull { it.id == id } }

    override suspend fun insert(habit: Habit) {
        stored.value = stored.value + habit
    }

    override suspend fun update(habit: Habit) {
        stored.value = stored.value.map { if (it.id == habit.id) habit else it }
    }
}

class FakeScheduleRepository : ScheduleRepository {
    val stored = MutableStateFlow<List<HabitSchedule>>(emptyList())

    override fun observeAllSchedules(): Flow<List<HabitSchedule>> = stored

    override fun observeSchedulesForDate(date: LocalDate): Flow<List<HabitSchedule>> =
        stored.map { schedules -> schedules.filter { it.covers(date) } }

    override fun observeScheduleForDate(habitId: HabitId, date: LocalDate): Flow<HabitSchedule?> =
        stored.map { schedules ->
            schedules.firstOrNull { it.habitId == habitId && it.covers(date) }
        }

    override fun observeSchedulesForHabit(habitId: HabitId): Flow<List<HabitSchedule>> =
        stored.map { schedules -> schedules.filter { it.habitId == habitId } }

    override suspend fun insert(schedule: HabitSchedule): ScheduleId {
        stored.value = stored.value + schedule
        return schedule.id
    }

    override suspend fun closeVersion(scheduleId: ScheduleId, untilExclusive: LocalDate) {
        stored.value = stored.value.map { schedule ->
            if (schedule.id == scheduleId) {
                schedule.copy(effectiveUntilExclusive = untilExclusive)
            } else {
                schedule
            }
        }
    }
}

class FakeCheckInRepository : CheckInRepository {
    val stored = MutableStateFlow<Map<Pair<HabitId, LocalDate>, CheckIn>>(emptyMap())
    var writeCount = 0
        private set

    override fun observeCheckInsForDate(date: LocalDate): Flow<List<CheckIn>> =
        stored.map { all -> all.values.filter { it.occurrenceDate == date } }

    override fun observeCheckIn(habitId: HabitId, date: LocalDate): Flow<CheckIn?> =
        stored.map { all -> all[habitId to date] }

    override fun observeCheckInsForHabit(habitId: HabitId): Flow<List<CheckIn>> =
        stored.map { all -> all.values.filter { it.habitId == habitId } }

    override fun observeCheckInsBetween(
        from: LocalDate,
        untilExclusive: LocalDate,
    ): Flow<List<CheckIn>> =
        stored.map { all ->
            all.values.filter {
                !it.occurrenceDate.isBefore(from) && it.occurrenceDate.isBefore(untilExclusive)
            }
        }

    override suspend fun upsertCompleted(habitId: HabitId, date: LocalDate, at: Instant): CheckInId =
        upsert(habitId, date, CheckInStatus.COMPLETED, at)

    override suspend fun upsertSkipped(habitId: HabitId, date: LocalDate, at: Instant): CheckInId =
        upsert(habitId, date, CheckInStatus.SKIPPED, at)

    private fun upsert(
        habitId: HabitId,
        date: LocalDate,
        status: CheckInStatus,
        at: Instant,
    ): CheckInId {
        writeCount++
        val key = habitId to date
        val existing = stored.value[key]
        val checkIn = CheckIn(
            id = existing?.id ?: CheckInId("checkin-$habitId-$date"),
            habitId = habitId,
            scheduleId = existing?.scheduleId,
            occurrenceDate = date,
            status = status,
            createdAt = existing?.createdAt ?: at,
            updatedAt = at,
        )
        stored.value = stored.value + (key to checkIn)
        return checkIn.id
    }

    override suspend fun deleteForOccurrence(habitId: HabitId, date: LocalDate) {
        writeCount++
        stored.value = stored.value - (habitId to date)
    }
}

class FakeSettingsRepository(
    initialPolicy: StreakPolicy = StreakPolicy(
        toleratedMissedOccurrences = StreakTolerance.DEFAULT,
        skippedOccurrenceBehavior = SkippedOccurrenceBehavior.DOES_NOT_CONSUME_TOLERANCE,
    ),
) : SettingsRepository {
    val stored = MutableStateFlow(initialPolicy)
    var writeCount = 0
        private set

    override fun observeStreakPolicy(): Flow<StreakPolicy> = stored

    override suspend fun setToleratedMissedOccurrences(value: Int) {
        writeCount++
        stored.value = stored.value.copy(toleratedMissedOccurrences = value)
    }
}

class FakeTransactionRunner : TransactionRunner {
    var committedBlocks = 0
        private set

    override suspend fun <T> inTransaction(block: suspend () -> T): T {
        committedBlocks++
        return block()
    }
}

class SequentialIdProvider(private val prefix: String = "id") : IdProvider {
    private var counter = 0
    override fun newId(): String = "$prefix-${++counter}"
}

class FixedTimeProvider(
    private val instant: Instant = Instant.parse("2026-11-30T09:00:00Z"),
    private val date: LocalDate = LocalDate.of(2026, 11, 30),
) : TimeProvider {
    override fun now(): Instant = instant
    override fun today(): LocalDate = date
}
