package dev.everhabit.domain

import dev.everhabit.domain.model.CheckInStatus
import dev.everhabit.domain.model.TrackingType
import dev.everhabit.domain.usecase.CreateBinaryHabit
import dev.everhabit.domain.usecase.HabitValidationException
import dev.everhabit.domain.validation.HabitName
import java.time.LocalDate
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CreateBinaryHabitTest {

    private val habits = FakeHabitRepository()
    private val schedules = FakeScheduleRepository()
    private val transactions = FakeTransactionRunner()
    private val time = FixedTimeProvider()
    private val useCase = CreateBinaryHabit(
        habitRepository = habits,
        scheduleRepository = schedules,
        transactionRunner = transactions,
        idProvider = SequentialIdProvider(),
        timeProvider = time,
    )

    @Test
    fun `blank name is rejected without writing anything`() = runTest {
        val result = useCase("   ", time.today())

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is HabitValidationException)
        assertEquals(HabitName.Issue.BLANK, (result.exceptionOrNull() as HabitValidationException).issue)
        assertEquals(0, transactions.committedBlocks)
        assertTrue(habits.stored.value.isEmpty())
        assertTrue(schedules.stored.value.isEmpty())
    }

    @Test
    fun `over long name is rejected`() = runTest {
        val result = useCase("x".repeat(HabitName.MAX_LENGTH + 1), time.today())

        assertTrue(result.isFailure)
        assertEquals(
            HabitName.Issue.TOO_LONG,
            (result.exceptionOrNull() as HabitValidationException).issue,
        )
        assertTrue(habits.stored.value.isEmpty())
    }

    @Test
    fun `creates binary habit and daily schedule in one transaction`() = runTest {
        val startDate = LocalDate.of(2026, 12, 1)

        val result = useCase("  Drink water  ", startDate)

        assertTrue(result.isSuccess)
        assertEquals(1, transactions.committedBlocks)

        val habit = habits.stored.value.single()
        assertEquals("Drink water", habit.name)
        assertEquals(TrackingType.BINARY, habit.trackingType)
        assertNotNull(habit.createdAt)

        val schedule = schedules.stored.value.single()
        assertEquals(habit.id, schedule.habitId)
        assertEquals(startDate, schedule.effectiveFrom)
        assertEquals(null, schedule.effectiveUntilExclusive)
        assertEquals(dev.everhabit.domain.model.Recurrence.Daily, schedule.recurrence)
    }

    @Test
    fun `creates habit with weekday schedule when requested`() = runTest {
        val weekdays = dev.everhabit.domain.model.Recurrence.Weekdays(
            setOf(java.time.DayOfWeek.MONDAY, java.time.DayOfWeek.FRIDAY),
        )

        val result = useCase("Gym", LocalDate.of(2026, 12, 7), weekdays)

        assertTrue(result.isSuccess)
        assertEquals(weekdays, schedules.stored.value.single().recurrence)
    }
}

class HabitNameTest {

    @Test
    fun `trims surrounding whitespace`() {
        val result = HabitName.validate("  Read 20 pages \n")
        assertEquals(HabitName.Result.Valid("Read 20 pages"), result)
    }

    @Test
    fun `rejects whitespace only`() {
        assertEquals(HabitName.Result.Invalid(HabitName.Issue.BLANK), HabitName.validate("\t \n"))
    }

    @Test
    fun `accepts exactly the maximum length and rejects one more`() {
        val accepted = HabitName.validate("a".repeat(HabitName.MAX_LENGTH))
        assertEquals(HabitName.Result.Valid("a".repeat(HabitName.MAX_LENGTH)), accepted)

        val rejected = HabitName.validate("a".repeat(HabitName.MAX_LENGTH + 1))
        assertEquals(HabitName.Result.Invalid(HabitName.Issue.TOO_LONG), rejected)
    }

    @Test
    fun `completed check in is settled`() = runTest {
        val checkIns = FakeCheckInRepository()
        val habitId = dev.everhabit.domain.model.HabitId("h1")
        checkIns.upsertCompleted(habitId, LocalDate.of(2026, 11, 30), FixedTimeProvider().now())

        assertEquals(
            CheckInStatus.COMPLETED,
            checkIns.stored.value[habitId to LocalDate.of(2026, 11, 30)]?.status,
        )
    }
}
