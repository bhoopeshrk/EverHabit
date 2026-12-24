package dev.everhabit.domain

import dev.everhabit.domain.engine.DefaultScheduleEngine
import dev.everhabit.domain.model.CheckInStatus
import dev.everhabit.domain.model.Habit
import dev.everhabit.domain.model.HabitId
import dev.everhabit.domain.model.HabitSchedule
import dev.everhabit.domain.model.Recurrence
import dev.everhabit.domain.model.ScheduleId
import dev.everhabit.domain.model.TrackingType
import dev.everhabit.domain.usecase.CheckInEditException
import dev.everhabit.domain.usecase.EditHistoricalCheckIn
import dev.everhabit.domain.usecase.HabitUpdateException
import dev.everhabit.domain.usecase.HistoricalCheckInAction
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EditHistoricalCheckInTest {

    private val habits = FakeHabitRepository()
    private val schedules = FakeScheduleRepository()
    private val checkIns = FakeCheckInRepository()
    // Fixed "today" is Monday 2026-11-30; the habit is scheduled on Mondays only.
    private val time = FixedTimeProvider()
    private val useCase = EditHistoricalCheckIn(
        habitRepository = habits,
        scheduleRepository = schedules,
        checkInRepository = checkIns,
        scheduleEngine = DefaultScheduleEngine(),
        timeProvider = time,
    )

    private val habitId = HabitId("h1")
    private val pastMonday = LocalDate.of(2026, 11, 23)
    private val pastTuesday = LocalDate.of(2026, 11, 24)
    private val futureMonday = LocalDate.of(2026, 12, 7)

    private suspend fun seed() {
        habits.insert(
            Habit(
                id = habitId,
                name = "Drink water",
                trackingType = TrackingType.BINARY,
                createdAt = Instant.EPOCH,
                updatedAt = Instant.EPOCH,
            ),
        )
        schedules.insert(
            HabitSchedule(
                id = ScheduleId("s1"),
                habitId = habitId,
                recurrence = Recurrence.Weekdays(setOf(DayOfWeek.MONDAY)),
                effectiveFrom = LocalDate.of(2026, 1, 5),
            ),
        )
    }

    @Test
    fun `completing a past missed occurrence writes one completed row`() = runTest {
        seed()

        val result = useCase(habitId, pastMonday, HistoricalCheckInAction.COMPLETE)

        assertTrue(result.isSuccess)
        assertEquals(
            CheckInStatus.COMPLETED,
            checkIns.stored.value[habitId to pastMonday]?.status,
        )
    }

    @Test
    fun `skipping a past occurrence writes a skipped row`() = runTest {
        seed()

        val result = useCase(habitId, pastMonday, HistoricalCheckInAction.SKIP)

        assertTrue(result.isSuccess)
        assertEquals(
            CheckInStatus.SKIPPED,
            checkIns.stored.value[habitId to pastMonday]?.status,
        )
    }

    @Test
    fun `undo removes the historical row`() = runTest {
        seed()
        checkIns.upsertCompleted(habitId, pastMonday, time.now())
        val writesBefore = checkIns.writeCount

        val result = useCase(habitId, pastMonday, HistoricalCheckInAction.UNDO)

        assertTrue(result.isSuccess)
        assertNull(checkIns.stored.value[habitId to pastMonday])
        assertEquals(writesBefore + 1, checkIns.writeCount)
    }

    @Test
    fun `completing today is allowed`() = runTest {
        seed()

        val result = useCase(habitId, time.today(), HistoricalCheckInAction.COMPLETE)

        assertTrue(result.isSuccess)
        assertEquals(
            CheckInStatus.COMPLETED,
            checkIns.stored.value[habitId to time.today()]?.status,
        )
    }

    @Test
    fun `non-scheduled date is rejected without writes`() = runTest {
        seed()

        val result = useCase(habitId, pastTuesday, HistoricalCheckInAction.COMPLETE)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is CheckInEditException)
        assertEquals(0, checkIns.writeCount)
    }

    @Test
    fun `future occurrence is rejected without writes`() = runTest {
        seed()

        val result = useCase(habitId, futureMonday, HistoricalCheckInAction.COMPLETE)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is CheckInEditException)
        assertEquals(0, checkIns.writeCount)
    }

    @Test
    fun `missing habit is rejected without writes`() = runTest {
        seed()

        val result = useCase(HabitId("nope"), pastMonday, HistoricalCheckInAction.COMPLETE)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is HabitUpdateException)
        assertEquals(0, checkIns.writeCount)
    }
}
