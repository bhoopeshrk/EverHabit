package dev.everhabit.data.repository

import androidx.room.withTransaction
import dev.everhabit.data.db.CheckInRow
import dev.everhabit.data.db.EverHabitDatabase
import dev.everhabit.data.db.toDomain
import dev.everhabit.data.db.toRow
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
import kotlinx.coroutines.flow.map

class RoomHabitRepository(
    private val database: EverHabitDatabase,
) : HabitRepository {

    override fun observeActiveHabits(): Flow<List<Habit>> =
        database.habits().observeActive().map { rows -> rows.map { it.toDomain() } }

    override fun observeArchivedHabits(): Flow<List<Habit>> =
        database.habits().observeArchived().map { rows -> rows.map { it.toDomain() } }

    override fun observeHabit(id: HabitId): Flow<Habit?> =
        database.habits().observeById(id.value).map { it?.toDomain() }

    override suspend fun insert(habit: Habit) {
        database.habits().insert(habit.toRow())
    }

    override suspend fun update(habit: Habit) {
        database.habits().updateFields(
            id = habit.id.value,
            name = habit.name,
            description = habit.description,
            trackingType = habit.trackingType.name,
            unit = habit.unit,
            categoryId = habit.categoryId,
            isArchived = habit.archived,
            updatedAt = habit.updatedAt.toEpochMilli(),
        )
    }
}

class RoomScheduleRepository(
    private val database: EverHabitDatabase,
    private val timeProvider: TimeProvider,
) : ScheduleRepository {

    override fun observeAllSchedules(): Flow<List<HabitSchedule>> =
        database.schedules().observeAll()
            .map { rows -> rows.map { it.toDomain() } }

    override fun observeSchedulesForDate(date: LocalDate): Flow<List<HabitSchedule>> =
        database.schedules().observeCovering(date.toString())
            .map { rows -> rows.map { it.toDomain() } }

    override fun observeScheduleForDate(habitId: HabitId, date: LocalDate): Flow<HabitSchedule?> =
        database.schedules().observeCoveringForHabit(habitId.value, date.toString())
            .map { it?.toDomain() }

    override fun observeSchedulesForHabit(habitId: HabitId): Flow<List<HabitSchedule>> =
        database.schedules().observeForHabit(habitId.value)
            .map { rows -> rows.map { it.toDomain() } }

    override suspend fun insert(schedule: HabitSchedule): ScheduleId {
        database.schedules().insert(schedule.toRow(createdAt = timeProvider.now()))
        return schedule.id
    }

    override suspend fun closeVersion(scheduleId: ScheduleId, untilExclusive: LocalDate) {
        database.schedules().closeVersion(scheduleId.value, untilExclusive.toString())
    }
}

class RoomCheckInRepository(
    private val database: EverHabitDatabase,
    private val idProvider: IdProvider,
) : CheckInRepository {

    override fun observeCheckInsForDate(date: LocalDate): Flow<List<CheckIn>> =
        database.checkIns().observeForDate(date.toString())
            .map { rows -> rows.map { it.toDomain() } }

    override fun observeCheckIn(habitId: HabitId, date: LocalDate): Flow<CheckIn?> =
        database.checkIns().observeForOccurrence(habitId.value, date.toString())
            .map { it?.toDomain() }

    override fun observeCheckInsForHabit(habitId: HabitId): Flow<List<CheckIn>> =
        database.checkIns().observeForHabit(habitId.value)
            .map { rows -> rows.map { it.toDomain() } }

    override fun observeCheckInsBetween(
        from: LocalDate,
        untilExclusive: LocalDate,
    ): Flow<List<CheckIn>> =
        database.checkIns().observeBetween(from.toString(), untilExclusive.toString())
            .map { rows -> rows.map { it.toDomain() } }

    override suspend fun upsertCompleted(
        habitId: HabitId,
        date: LocalDate,
        at: Instant,
    ): CheckInId = upsertStatus(habitId, date, CheckInStatus.COMPLETED, at)

    override suspend fun upsertSkipped(
        habitId: HabitId,
        date: LocalDate,
        at: Instant,
    ): CheckInId = upsertStatus(habitId, date, CheckInStatus.SKIPPED, at)

    private suspend fun upsertStatus(
        habitId: HabitId,
        date: LocalDate,
        status: CheckInStatus,
        at: Instant,
    ): CheckInId = database.withTransaction {
        val isoDate = date.toString()
        val existing = database.checkIns().findByOccurrence(habitId.value, isoDate)
        if (existing != null) {
            database.checkIns().updateStatusForOccurrence(
                habitId = habitId.value,
                date = isoDate,
                status = status.name,
                updatedAt = at.toEpochMilli(),
            )
            CheckInId(existing.id)
        } else {
            val scheduleId = database.schedules()
                .findCoveringForHabit(habitId.value, isoDate)
                ?.id
            val id = idProvider.newId()
            database.checkIns().insert(
                CheckInRow(
                    id = id,
                    habitId = habitId.value,
                    scheduleId = scheduleId,
                    occurrenceDate = isoDate,
                    status = status.name,
                    numericValue = null,
                    countValue = null,
                    durationSeconds = null,
                    note = null,
                    createdAt = at.toEpochMilli(),
                    updatedAt = at.toEpochMilli(),
                ),
            )
            CheckInId(id)
        }
    }

    override suspend fun deleteForOccurrence(habitId: HabitId, date: LocalDate) {
        database.checkIns().deleteForOccurrence(habitId.value, date.toString())
    }
}

class RoomTransactionRunner(
    private val database: EverHabitDatabase,
) : TransactionRunner {
    override suspend fun <T> inTransaction(block: suspend () -> T): T =
        database.withTransaction { block() }
}
