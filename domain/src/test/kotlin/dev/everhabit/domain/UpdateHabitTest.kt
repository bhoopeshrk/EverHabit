package dev.everhabit.domain

import dev.everhabit.domain.engine.DefaultScheduleEngine
import dev.everhabit.domain.model.Habit
import dev.everhabit.domain.model.HabitId
import dev.everhabit.domain.model.HabitSchedule
import dev.everhabit.domain.model.Recurrence
import dev.everhabit.domain.model.ScheduleId
import dev.everhabit.domain.model.TrackingType
import dev.everhabit.domain.usecase.HabitUpdateException
import dev.everhabit.domain.usecase.UpdateHabit
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class UpdateHabitTest {

    private val habits = FakeHabitRepository()
    private val schedules = FakeScheduleRepository()
    private val transactions = FakeTransactionRunner()
    private val time = FixedTimeProvider()
    private val useCase = UpdateHabit(
        habitRepository = habits,
        scheduleRepository = schedules,
        transactionRunner = transactions,
        idProvider = SequentialIdProvider(),
        timeProvider = time,
    )

    private val habitId = HabitId("h1")
    private val start = LocalDate.of(2026, 11, 30)

    @Before
    fun setUpSeed() = runTest {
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
                recurrence = Recurrence.Daily,
                effectiveFrom = start,
            ),
        )
    }

    @Test
    fun `renames habit, trims description and preserves tracking type`() = runTest {
        val result = useCase(habitId, "  Hydrate ", "  morning glass ", null, start.plusDays(1))

        assertTrue(result.isSuccess)
        val habit = habits.stored.value.single()
        assertEquals("Hydrate", habit.name)
        assertEquals("morning glass", habit.description)
        assertEquals(TrackingType.BINARY, habit.trackingType)
        assertEquals(time.now(), habit.updatedAt)
        assertEquals(1, schedules.stored.value.size)
    }

    @Test
    fun `blank description becomes null`() = runTest {
        val result = useCase(habitId, "Drink water", "   ", null, start.plusDays(1))

        assertTrue(result.isSuccess)
        assertNull(habits.stored.value.single().description)
    }

    @Test
    fun `schedule change closes old version and starts new one without overlap`() = runTest {
        val weekdays = Recurrence.Weekdays(setOf(DayOfWeek.MONDAY))
        val effective = start.plusDays(7)

        val result = useCase(habitId, "Drink water", null, weekdays, effective)

        assertTrue(result.isSuccess)
        val versions = schedules.stored.value.sortedBy { it.effectiveFrom }
        assertEquals(2, versions.size)
        assertEquals(Recurrence.Daily, versions[0].recurrence)
        assertEquals(effective, versions[0].effectiveUntilExclusive)
        assertEquals(weekdays, versions[1].recurrence)
        assertEquals(effective, versions[1].effectiveFrom)
        assertNull(versions[1].effectiveUntilExclusive)
        // Historical schedule remains queryable; new version covers only from effective date.
        assertTrue(versions[0].covers(start.plusDays(3)))
        assertEquals(false, versions[0].covers(effective))
        assertTrue(versions[1].covers(effective))
    }

    @Test
    fun `occurrences across schedule change follow each version for its interval`() = runTest {
        val effective = LocalDate.of(2026, 12, 7) // Monday
        val result = useCase(
            habitId,
            "Drink water",
            null,
            Recurrence.Weekdays(setOf(DayOfWeek.MONDAY)),
            effective,
        )
        assertTrue(result.isSuccess)

        val dates = DefaultScheduleEngine()
            .occurrencesBetween(
                schedules.stored.value,
                start,
                LocalDate.of(2026, 12, 21),
            )
            .map { it.date }
            .toList()

        // Daily 2026-11-30..2026-12-06, then Mondays only: 2026-12-07 and 2026-12-14.
        assertEquals(LocalDate.of(2026, 11, 30), dates.first())
        assertEquals(LocalDate.of(2026, 12, 6), dates[6])
        assertEquals(
            listOf(LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 14)),
            dates.drop(7),
        )
    }

    @Test
    fun `unchanged recurrence creates no new version`() = runTest {
        val result = useCase(habitId, "Drink water", null, Recurrence.Daily, start.plusDays(3))

        assertTrue(result.isSuccess)
        assertEquals(1, schedules.stored.value.size)
        assertNull(schedules.stored.value.single().effectiveUntilExclusive)
    }

    @Test
    fun `schedule change effective on current version start is rejected without writes`() = runTest {
        val result = useCase(
            habitId,
            "Hydrate",
            null,
            Recurrence.Weekdays(setOf(DayOfWeek.MONDAY)),
            start,
        )

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is HabitUpdateException)
        assertEquals(0, transactions.committedBlocks)
        assertEquals("Drink water", habits.stored.value.single().name)
        assertEquals(1, schedules.stored.value.size)
    }

    @Test
    fun `missing habit fails without writes`() = runTest {
        val result = useCase(HabitId("nope"), "Hydrate", null, null, start.plusDays(1))

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is HabitUpdateException)
        assertEquals(0, transactions.committedBlocks)
    }

    @Test
    fun `blank name is rejected without writes`() = runTest {
        val result = useCase(habitId, "  ", null, null, start.plusDays(1))

        assertTrue(result.isFailure)
        assertEquals("Drink water", habits.stored.value.single().name)
        assertEquals(0, transactions.committedBlocks)
    }
}
