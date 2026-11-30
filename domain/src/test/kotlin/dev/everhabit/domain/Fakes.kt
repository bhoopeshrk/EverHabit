package dev.everhabit.domain

import dev.everhabit.domain.model.CheckIn
import dev.everhabit.domain.model.CheckInId
import dev.everhabit.domain.model.CheckInStatus
import dev.everhabit.domain.model.Habit
import dev.everhabit.domain.model.HabitId
import dev.everhabit.domain.model.HabitSchedule
import dev.everhabit.domain.model.ScheduleId
import dev.everhabit.domain.port.CheckInRepository
import dev.everhabit.domain.port.HabitRepository
import dev.everhabit.domain.port.IdProvider
import dev.everhabit.domain.port.ScheduleRepository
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

    override fun observeHabit(id: HabitId): Flow<Habit?> =
        stored.map { habits -> habits.firstOrNull { it.id == id } }

    override suspend fun insert(habit: Habit) {
        stored.value = stored.value + habit
    }
}

class FakeScheduleRepository : ScheduleRepository {
    val stored = MutableStateFlow<List<HabitSchedule>>(emptyList())

    override fun observeSchedulesForDate(date: LocalDate): Flow<List<HabitSchedule>> =
        stored.map { schedules -> schedules.filter { it.covers(date) } }

    override fun observeScheduleForDate(habitId: HabitId, date: LocalDate): Flow<HabitSchedule?> =
        stored.map { schedules ->
            schedules.firstOrNull { it.habitId == habitId && it.covers(date) }
        }

    override suspend fun insert(schedule: HabitSchedule): ScheduleId {
        stored.value = stored.value + schedule
        return schedule.id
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

    override suspend fun upsertCompleted(habitId: HabitId, date: LocalDate, at: Instant): CheckInId {
        writeCount++
        val key = habitId to date
        val existing = stored.value[key]
        val checkIn = CheckIn(
            id = existing?.id ?: CheckInId("checkin-$habitId-$date"),
            habitId = habitId,
            scheduleId = existing?.scheduleId,
            occurrenceDate = date,
            status = CheckInStatus.COMPLETED,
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
