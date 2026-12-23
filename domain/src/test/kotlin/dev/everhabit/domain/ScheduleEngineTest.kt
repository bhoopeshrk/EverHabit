package dev.everhabit.domain

import dev.everhabit.domain.engine.CompletionRateCalculator
import dev.everhabit.domain.engine.DefaultScheduleEngine
import dev.everhabit.domain.engine.DefaultStreakEngine
import dev.everhabit.domain.model.CheckIn
import dev.everhabit.domain.model.CheckInId
import dev.everhabit.domain.model.CheckInStatus
import dev.everhabit.domain.model.HabitId
import dev.everhabit.domain.model.HabitSchedule
import dev.everhabit.domain.model.Recurrence
import dev.everhabit.domain.model.ScheduleId
import dev.everhabit.domain.model.StreakPolicy
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleEngineTest {

    private val scheduleEngine = DefaultScheduleEngine()
    private val streakEngine = DefaultStreakEngine()
    private val habitId = HabitId("h1")
    private val scheduleId = ScheduleId("s1")

    // 2026-01-05 is a Monday.
    private val monWedFri = Recurrence.Weekdays(
        setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY),
    )

    @Test
    fun `empty weekday set is rejected`() {
        assertThrows(IllegalArgumentException::class.java) {
            Recurrence.Weekdays(emptySet())
        }
    }

    @Test
    fun `weekday occurrences fall only on selected days`() {
        val schedule = schedule(monWedFri, from = LocalDate.of(2026, 1, 5))

        val dates = scheduleEngine
            .occurrencesBetween(listOf(schedule), LocalDate.of(2026, 1, 5), LocalDate.of(2026, 1, 13))
            .map { it.date }
            .toList()

        assertEquals(
            listOf(
                LocalDate.of(2026, 1, 5),
                LocalDate.of(2026, 1, 7),
                LocalDate.of(2026, 1, 9),
                LocalDate.of(2026, 1, 12),
            ),
            dates,
        )
    }

    @Test
    fun `isScheduled respects weekday and effective bounds`() {
        val schedule = schedule(
            Recurrence.Weekdays(setOf(DayOfWeek.MONDAY)),
            from = LocalDate.of(2026, 1, 5),
            untilExclusive = LocalDate.of(2026, 1, 19),
        )

        assertTrue(scheduleEngine.isScheduled(schedule, LocalDate.of(2026, 1, 5)))
        assertTrue(scheduleEngine.isScheduled(schedule, LocalDate.of(2026, 1, 12)))
        assertFalse(scheduleEngine.isScheduled(schedule, LocalDate.of(2026, 1, 6)))
        // Exclusive end: Monday 2026-01-19 is outside the version.
        assertFalse(scheduleEngine.isScheduled(schedule, LocalDate.of(2026, 1, 19)))
    }

    @Test
    fun `non-scheduled weekend days are never missed`() {
        val schedule = schedule(monWedFri, from = LocalDate.of(2026, 1, 5))
        val occurrences = scheduleEngine
            .occurrencesBetween(listOf(schedule), LocalDate.of(2026, 1, 5), LocalDate.of(2026, 1, 12))
            .toList()
        val checkIns = listOf(
            checkIn(LocalDate.of(2026, 1, 5), CheckInStatus.COMPLETED),
            checkIn(LocalDate.of(2026, 1, 7), CheckInStatus.COMPLETED),
            checkIn(LocalDate.of(2026, 1, 9), CheckInStatus.COMPLETED),
        )
        val sunday = LocalDate.of(2026, 1, 11)

        val streak = streakEngine.calculate(occurrences, checkIns, StreakPolicy(0), sunday)
        assertEquals(3, streak.currentStreak)
        assertTrue(streak.isCurrentlyActive)

        val rate = CompletionRateCalculator.calculate(occurrences, checkIns, sunday)
        assertEquals(3, rate.completed)
        assertEquals(0, rate.missed)
        assertEquals(1.0, rate.rate!!, 0.0)
    }

    @Test
    fun `misses either side of a non-scheduled gap concatenate`() {
        val schedule = schedule(monWedFri, from = LocalDate.of(2026, 1, 5))
        val occurrences = scheduleEngine
            .occurrencesBetween(listOf(schedule), LocalDate.of(2026, 1, 5), LocalDate.of(2026, 1, 13))
            .toList()
        // Complete Mon + Wed, miss Fri 2026-01-09 and Mon 2026-01-12 across the weekend.
        val checkIns = listOf(
            checkIn(LocalDate.of(2026, 1, 5), CheckInStatus.COMPLETED),
            checkIn(LocalDate.of(2026, 1, 7), CheckInStatus.COMPLETED),
        )

        val streak = streakEngine.calculate(
            occurrences,
            checkIns,
            StreakPolicy(1),
            LocalDate.of(2026, 1, 13),
        )

        assertEquals(0, streak.currentStreak)
        assertEquals(2, streak.longestStreak)
        assertFalse(streak.isCurrentlyActive)
    }

    @Test
    fun `weekday schedule generates occurrences across month boundary`() {
        val schedule = schedule(
            Recurrence.Weekdays(setOf(DayOfWeek.SATURDAY)),
            from = LocalDate.of(2026, 1, 31),
        )

        val dates = scheduleEngine
            .occurrencesBetween(listOf(schedule), LocalDate.of(2026, 1, 31), LocalDate.of(2026, 2, 15))
            .map { it.date }
            .toList()

        assertEquals(listOf(LocalDate.of(2026, 1, 31), LocalDate.of(2026, 2, 7), LocalDate.of(2026, 2, 14)), dates)
    }

    private fun schedule(
        recurrence: Recurrence,
        from: LocalDate,
        untilExclusive: LocalDate? = null,
    ) = HabitSchedule(
        id = scheduleId,
        habitId = habitId,
        recurrence = recurrence,
        effectiveFrom = from,
        effectiveUntilExclusive = untilExclusive,
    )

    private fun checkIn(date: LocalDate, status: CheckInStatus) = CheckIn(
        id = CheckInId("c-$date"),
        habitId = habitId,
        scheduleId = scheduleId,
        occurrenceDate = date,
        status = status,
        createdAt = Instant.EPOCH,
        updatedAt = Instant.EPOCH,
    )
}
