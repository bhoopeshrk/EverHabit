package dev.everhabit.domain

import app.cash.turbine.test
import dev.everhabit.domain.model.CheckInStatus
import dev.everhabit.domain.model.Habit
import dev.everhabit.domain.model.HabitId
import dev.everhabit.domain.model.HabitSchedule
import dev.everhabit.domain.model.Recurrence
import dev.everhabit.domain.model.ScheduleId
import dev.everhabit.domain.model.TrackingType
import dev.everhabit.domain.usecase.CompleteHabit
import dev.everhabit.domain.usecase.ObserveHabitDetails
import dev.everhabit.domain.usecase.ObserveTodayHabits
import dev.everhabit.domain.usecase.UndoCheckIn
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ObserveTodayHabitsTest {

    private val habits = FakeHabitRepository()
    private val schedules = FakeScheduleRepository()
    private val checkIns = FakeCheckInRepository()
    private val time = FixedTimeProvider()
    private val useCase = ObserveTodayHabits(habits, schedules, checkIns)

    private val today = LocalDate.of(2026, 11, 30)

    @Test
    fun `emits only habits whose schedule covers the date`() = runTest {
        habits.insert(habit("h1", "Drink water"))
        habits.insert(habit("h2", "Future habit"))
        habits.insert(habit("h3", "Ended habit"))

        schedules.insert(schedule("h1", today.minusDays(3), null))
        schedules.insert(schedule("h2", today.plusDays(1), null))
        schedules.insert(schedule("h3", today.minusDays(10), today))

        useCase(today).test {
            val emitted = awaitItem()
            assertEquals(listOf("h1"), emitted.map { it.habit.id.value })
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `settled count reflects completed check ins only`() = runTest {
        habits.insert(habit("h1", "Drink water"))
        schedules.insert(schedule("h1", today.minusDays(1), null))

        checkIns.upsertCompleted(HabitId("h1"), today, time.now())

        useCase(today).test {
            val emitted = awaitItem()
            assertEquals(1, useCase.settledCount(emitted))
            assertEquals(CheckInStatus.COMPLETED, emitted.single().checkIn?.status)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `archived habits never appear`() = runTest {
        habits.insert(habit("h1", "Archived").copy(archived = true))
        schedules.insert(schedule("h1", today.minusDays(1), null))

        useCase(today).test {
            assertTrue(awaitItem().isEmpty())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `habit details reports missing habit as null`() = runTest {
        val details = ObserveHabitDetails(habits, schedules, checkIns)
        details(HabitId("missing"), today).test {
            assertNull(awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `completing and undoing are idempotent`() = runTest {
        val complete = CompleteHabit(checkIns, time)
        val undo = UndoCheckIn(checkIns)
        val habitId = HabitId("h1")

        complete(habitId, today)
        complete(habitId, today)
        assertEquals(1, checkIns.stored.value.size)
        assertEquals(2, checkIns.writeCount)

        undo(habitId, today)
        undo(habitId, today)
        assertTrue(checkIns.stored.value.isEmpty())
        assertFalse(checkIns.stored.value.containsKey(habitId to today))
    }

    private fun habit(id: String, name: String) = Habit(
        id = HabitId(id),
        name = name,
        trackingType = TrackingType.BINARY,
        createdAt = Instant.parse("2026-11-01T00:00:00Z"),
        updatedAt = Instant.parse("2026-11-01T00:00:00Z"),
    )

    private fun schedule(id: String, from: LocalDate, until: LocalDate?) = HabitSchedule(
        id = ScheduleId("s-$id"),
        habitId = HabitId(id),
        recurrence = Recurrence.Daily,
        effectiveFrom = from,
        effectiveUntilExclusive = until,
    )
}

class HabitScheduleTest {

    @Test
    fun `interval is inclusive at start and exclusive at end`() {
        val schedule = HabitSchedule(
            id = ScheduleId("s1"),
            habitId = HabitId("h1"),
            recurrence = Recurrence.Daily,
            effectiveFrom = LocalDate.of(2026, 11, 1),
            effectiveUntilExclusive = LocalDate.of(2026, 11, 10),
        )

        assertFalse(schedule.covers(LocalDate.of(2026, 10, 31)))
        assertTrue(schedule.covers(LocalDate.of(2026, 11, 1)))
        assertTrue(schedule.covers(LocalDate.of(2026, 11, 9)))
        assertFalse(schedule.covers(LocalDate.of(2026, 11, 10)))
    }

    @Test
    fun `open ended schedule covers every later date`() {
        val schedule = HabitSchedule(
            id = ScheduleId("s1"),
            habitId = HabitId("h1"),
            recurrence = Recurrence.Daily,
            effectiveFrom = LocalDate.of(2026, 11, 1),
        )

        assertTrue(schedule.covers(LocalDate.of(2030, 1, 1)))
    }
}
