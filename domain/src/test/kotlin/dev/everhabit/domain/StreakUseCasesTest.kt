package dev.everhabit.domain

import app.cash.turbine.test
import dev.everhabit.domain.engine.DefaultScheduleEngine
import dev.everhabit.domain.engine.DefaultStreakEngine
import dev.everhabit.domain.model.CheckInStatus
import dev.everhabit.domain.model.HabitId
import dev.everhabit.domain.model.HabitSchedule
import dev.everhabit.domain.model.Recurrence
import dev.everhabit.domain.model.ScheduleId
import dev.everhabit.domain.model.SkippedOccurrenceBehavior
import dev.everhabit.domain.model.StreakPolicy
import dev.everhabit.domain.usecase.CompleteHabit
import dev.everhabit.domain.usecase.InvalidStreakToleranceException
import dev.everhabit.domain.usecase.ObserveHabitProgress
import dev.everhabit.domain.usecase.ObserveStreakPolicy
import dev.everhabit.domain.usecase.SetStreakTolerance
import dev.everhabit.domain.usecase.SkipHabit
import dev.everhabit.domain.usecase.UndoCheckIn
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StreakUseCasesTest {

    private val habitId = HabitId("h1")
    private val today = LocalDate.of(2026, 1, 5)
    private val time = FixedTimeProvider(
        instant = Instant.parse("2026-01-05T09:00:00Z"),
        date = today,
    )

    @Test
    fun `skip is idempotent and can become complete or be undone`() = runTest {
        val checkIns = FakeCheckInRepository()
        val skip = SkipHabit(checkIns, time)
        val complete = CompleteHabit(checkIns, time)
        val undo = UndoCheckIn(checkIns)

        assertTrue(skip(habitId, today).isSuccess)
        assertTrue(skip(habitId, today).isSuccess)
        assertEquals(1, checkIns.stored.value.size)
        assertEquals(CheckInStatus.SKIPPED, checkIns.stored.value[habitId to today]?.status)

        assertTrue(complete(habitId, today).isSuccess)
        assertEquals(1, checkIns.stored.value.size)
        assertEquals(CheckInStatus.COMPLETED, checkIns.stored.value[habitId to today]?.status)

        assertTrue(undo(habitId, today).isSuccess)
        assertTrue(checkIns.stored.value.isEmpty())
    }

    @Test
    fun `tolerance outside zero to five is rejected before writing`() = runTest {
        val settings = FakeSettingsRepository()
        val setTolerance = SetStreakTolerance(settings)
        val observePolicy = ObserveStreakPolicy(settings)

        val tooLow = setTolerance(-1)
        val tooHigh = setTolerance(6)

        assertTrue(tooLow.exceptionOrNull() is InvalidStreakToleranceException)
        assertTrue(tooHigh.exceptionOrNull() is InvalidStreakToleranceException)
        assertEquals(0, settings.writeCount)

        assertTrue(setTolerance(5).isSuccess)
        assertEquals(1, settings.writeCount)

        observePolicy().test {
            val policy = awaitItem()
            assertEquals(5, policy.toleratedMissedOccurrences)
            assertEquals(
                SkippedOccurrenceBehavior.DOES_NOT_CONSUME_TOLERANCE,
                policy.skippedOccurrenceBehavior,
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `progress observes schedule history check-ins and global tolerance`() = runTest {
        val schedules = FakeScheduleRepository()
        val checkIns = FakeCheckInRepository()
        val settings = FakeSettingsRepository(
            StreakPolicy(
                toleratedMissedOccurrences = 1,
                skippedOccurrenceBehavior = SkippedOccurrenceBehavior.DOES_NOT_CONSUME_TOLERANCE,
            ),
        )
        val start = LocalDate.of(2026, 1, 1)
        schedules.insert(
            HabitSchedule(
                id = ScheduleId("s1"),
                habitId = habitId,
                recurrence = Recurrence.Daily,
                effectiveFrom = start,
            ),
        )
        checkIns.upsertCompleted(habitId, start, time.now())
        checkIns.upsertCompleted(habitId, start.plusDays(1), time.now())
        checkIns.upsertSkipped(habitId, start.plusDays(2), time.now())

        val progress = ObserveHabitProgress(
            scheduleRepository = schedules,
            checkInRepository = checkIns,
            settingsRepository = settings,
            scheduleEngine = DefaultScheduleEngine(),
            streakEngine = DefaultStreakEngine(),
        )

        progress(habitId, today).test {
            val first = awaitItem()
            assertEquals(2, first.streak.currentStreak)
            assertEquals(2, first.streak.longestStreak)
            assertEquals(0, first.streak.toleratedMissesRemaining)
            assertEquals(2, first.completionRate.completed)
            assertEquals(1, first.completionRate.missed)
            assertEquals(1, first.completionRate.skipped)
            assertEquals(2.0 / 3.0, first.completionRate.rate!!, 0.0000001)
            assertEquals(1, first.policy.toleratedMissedOccurrences)

            settings.setToleratedMissedOccurrences(2)
            val second = awaitItem()
            assertEquals(1, second.streak.toleratedMissesRemaining)
            assertEquals(2, second.policy.toleratedMissedOccurrences)
            cancelAndIgnoreRemainingEvents()
        }
    }
}
