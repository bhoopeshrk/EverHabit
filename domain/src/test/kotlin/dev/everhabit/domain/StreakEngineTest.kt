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
import dev.everhabit.domain.model.ScheduledOccurrence
import dev.everhabit.domain.model.SkippedOccurrenceBehavior
import dev.everhabit.domain.model.StreakPolicy
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class StreakEngineTest {

    private val engine = DefaultStreakEngine()
    private val habitId = HabitId("h1")
    private val scheduleId = ScheduleId("s1")
    private val start = LocalDate.of(2026, 1, 1)

    @Test
    fun `tolerance zero breaks on first missed scheduled occurrence`() {
        val result = engine.calculate(
            occurrences = occurrences(1, 2, 3),
            checkIns = listOf(checkIn(1, CheckInStatus.COMPLETED)),
            policy = policy(0),
            asOfDate = day(3),
        )

        assertEquals(0, result.currentStreak)
        assertEquals(1, result.longestStreak)
        assertEquals(0, result.toleratedMissesRemaining)
        assertEquals(day(1), result.lastCompletedDate)
        assertFalse(result.isCurrentlyActive)
    }

    @Test
    fun `tolerance one tolerates a single miss`() {
        val result = engine.calculate(
            occurrences = occurrences(1, 2, 3),
            checkIns = listOf(checkIn(1, CheckInStatus.COMPLETED)),
            policy = policy(1),
            asOfDate = day(3),
        )

        assertEquals(1, result.currentStreak)
        assertEquals(1, result.longestStreak)
        assertEquals(0, result.toleratedMissesRemaining)
        assertTrue(result.isCurrentlyActive)
    }

    @Test
    fun `tolerance two tolerates two misses`() {
        val result = engine.calculate(
            occurrences = occurrences(1, 2, 3, 4),
            checkIns = listOf(checkIn(1, CheckInStatus.COMPLETED)),
            policy = policy(2),
            asOfDate = day(4),
        )

        assertEquals(1, result.currentStreak)
        assertEquals(0, result.toleratedMissesRemaining)
        assertTrue(result.isCurrentlyActive)
    }

    @Test
    fun `second consecutive miss breaks tolerance one`() {
        val result = engine.calculate(
            occurrences = occurrences(1, 2, 3, 4),
            checkIns = listOf(checkIn(1, CheckInStatus.COMPLETED)),
            policy = policy(1),
            asOfDate = day(4),
        )

        assertEquals(0, result.currentStreak)
        assertEquals(1, result.longestStreak)
        assertEquals(0, result.toleratedMissesRemaining)
        assertEquals(day(1), result.lastCompletedDate)
        assertFalse(result.isCurrentlyActive)
    }

    @Test
    fun `completed occurrence resets the consecutive miss run`() {
        val result = engine.calculate(
            occurrences = occurrences(1, 2, 3, 4),
            checkIns = listOf(
                checkIn(1, CheckInStatus.COMPLETED),
                checkIn(3, CheckInStatus.COMPLETED),
            ),
            policy = policy(1),
            asOfDate = day(4),
        )

        assertEquals(2, result.currentStreak)
        assertEquals(2, result.longestStreak)
        assertEquals(1, result.toleratedMissesRemaining)
        assertEquals(day(3), result.lastCompletedDate)
        assertTrue(result.isCurrentlyActive)
    }

    @Test
    fun `completion on the evaluation date counts`() {
        val result = engine.calculate(
            occurrences = occurrences(1, 2),
            checkIns = listOf(
                checkIn(1, CheckInStatus.COMPLETED),
                checkIn(2, CheckInStatus.COMPLETED),
            ),
            policy = policy(0),
            asOfDate = day(2),
        )

        assertEquals(2, result.currentStreak)
        assertEquals(2, result.longestStreak)
        assertEquals(day(2), result.lastCompletedDate)
        assertTrue(result.isCurrentlyActive)
    }

    @Test
    fun `unrecorded evaluation date is pending and becomes missed after the date rolls over`() {
        val occurrences = occurrences(1, 2)
        val checks = listOf(checkIn(1, CheckInStatus.COMPLETED))

        val onDay2 = engine.calculate(occurrences, checks, policy(0), day(2))
        assertEquals(1, onDay2.currentStreak)
        assertTrue(onDay2.isCurrentlyActive)

        val onDay3 = engine.calculate(occurrences, checks, policy(0), day(3))
        assertEquals(0, onDay3.currentStreak)
        assertFalse(onDay3.isCurrentlyActive)
    }

    @Test
    fun `non scheduled days never count as misses`() {
        val result = engine.calculate(
            occurrences = listOf(occurrence(1), occurrence(10)),
            checkIns = listOf(
                checkIn(1, CheckInStatus.COMPLETED),
                checkIn(10, CheckInStatus.COMPLETED),
            ),
            policy = policy(0),
            asOfDate = day(10),
        )

        assertEquals(2, result.currentStreak)
        assertEquals(2, result.longestStreak)
        assertTrue(result.isCurrentlyActive)
    }

    @Test
    fun `future occurrences and future check-ins do not affect the result`() {
        val result = engine.calculate(
            occurrences = occurrences(1, 3),
            checkIns = listOf(
                checkIn(1, CheckInStatus.COMPLETED),
                checkIn(3, CheckInStatus.COMPLETED),
            ),
            policy = policy(0),
            asOfDate = day(2),
        )

        assertEquals(1, result.currentStreak)
        assertEquals(day(1), result.lastCompletedDate)
        assertTrue(result.isCurrentlyActive)
    }

    @Test
    fun `longest streak survives a later break`() {
        val result = engine.calculate(
            occurrences = occurrences(1, 2, 3, 4, 5),
            checkIns = listOf(
                checkIn(1, CheckInStatus.COMPLETED),
                checkIn(2, CheckInStatus.COMPLETED),
                checkIn(3, CheckInStatus.COMPLETED),
                checkIn(5, CheckInStatus.COMPLETED),
            ),
            policy = policy(0),
            asOfDate = day(5),
        )

        assertEquals(1, result.currentStreak)
        assertEquals(3, result.longestStreak)
        assertTrue(result.isCurrentlyActive)
    }

    @Test
    fun `neutral skip is invisible to misses and does not count as a completion`() {
        val result = engine.calculate(
            occurrences = occurrences(1, 2, 3),
            checkIns = listOf(
                checkIn(1, CheckInStatus.COMPLETED),
                checkIn(2, CheckInStatus.SKIPPED),
                checkIn(3, CheckInStatus.COMPLETED),
            ),
            policy = policy(0),
            asOfDate = day(3),
        )

        assertEquals(2, result.currentStreak)
        assertEquals(0, result.toleratedMissesRemaining)
        assertEquals(day(3), result.lastCompletedDate)
        assertTrue(result.isCurrentlyActive)
    }

    @Test
    fun `neutral skips concatenate misses on both sides`() {
        val result = engine.calculate(
            occurrences = occurrences(1, 2, 3, 4, 5),
            checkIns = listOf(
                checkIn(1, CheckInStatus.COMPLETED),
                checkIn(3, CheckInStatus.SKIPPED),
                checkIn(5, CheckInStatus.COMPLETED),
            ),
            policy = policy(1),
            asOfDate = day(5),
        )

        // Day 2 miss + day 4 miss = M 2 > 1, so the segment breaks before day 5's new streak.
        assertEquals(1, result.currentStreak)
        assertEquals(1, result.longestStreak)
        assertEquals(1, result.toleratedMissesRemaining)
        assertEquals(day(5), result.lastCompletedDate)
        assertTrue(result.isCurrentlyActive)
    }

    @Test
    fun `neutral skip before any completion does not extend the streak`() {
        val result = engine.calculate(
            occurrences = occurrences(1, 2),
            checkIns = listOf(
                checkIn(1, CheckInStatus.SKIPPED),
                checkIn(2, CheckInStatus.COMPLETED),
            ),
            policy = policy(0),
            asOfDate = day(2),
        )

        assertEquals(1, result.currentStreak)
        assertTrue(result.isCurrentlyActive)
    }

    @Test
    fun `consumes tolerance skip counts as a missed occurrence`() {
        val withTolerance = engine.calculate(
            occurrences = occurrences(1, 2, 3),
            checkIns = listOf(
                checkIn(1, CheckInStatus.COMPLETED),
                checkIn(2, CheckInStatus.SKIPPED),
                checkIn(3, CheckInStatus.COMPLETED),
            ),
            policy = policy(1, SkippedOccurrenceBehavior.CONSUMES_TOLERANCE),
            asOfDate = day(3),
        )
        assertEquals(2, withTolerance.currentStreak)
        assertEquals(1, withTolerance.toleratedMissesRemaining)

        val noTolerance = engine.calculate(
            occurrences = occurrences(1, 2),
            checkIns = listOf(
                checkIn(1, CheckInStatus.COMPLETED),
                checkIn(2, CheckInStatus.SKIPPED),
            ),
            policy = policy(0, SkippedOccurrenceBehavior.CONSUMES_TOLERANCE),
            asOfDate = day(2),
        )
        assertEquals(0, noTolerance.currentStreak)
        assertEquals(1, noTolerance.longestStreak)
        assertFalse(noTolerance.isCurrentlyActive)
    }

    @Test
    fun `breaks streak policy ends the streak even with large tolerance`() {
        val result = engine.calculate(
            occurrences = occurrences(1, 2, 3),
            checkIns = listOf(
                checkIn(1, CheckInStatus.COMPLETED),
                checkIn(2, CheckInStatus.SKIPPED),
                checkIn(3, CheckInStatus.COMPLETED),
            ),
            policy = policy(5, SkippedOccurrenceBehavior.BREAKS_STREAK),
            asOfDate = day(3),
        )

        assertEquals(1, result.currentStreak)
        assertEquals(1, result.longestStreak)
        assertEquals(day(3), result.lastCompletedDate)
        assertTrue(result.isCurrentlyActive)

        val endingOnSkip = engine.calculate(
            occurrences = occurrences(1, 2),
            checkIns = listOf(
                checkIn(1, CheckInStatus.COMPLETED),
                checkIn(2, CheckInStatus.SKIPPED),
            ),
            policy = policy(5, SkippedOccurrenceBehavior.BREAKS_STREAK),
            asOfDate = day(2),
        )
        assertEquals(0, endingOnSkip.currentStreak)
        assertEquals(1, endingOnSkip.longestStreak)
        assertFalse(endingOnSkip.isCurrentlyActive)
    }

    @Test
    fun `retroactive check-in changes streak and completion rate`() {
        val occurrences = occurrences(1, 2, 3)
        val withoutDay2 = listOf(checkIn(1, CheckInStatus.COMPLETED))
        val withDay2 = withoutDay2 + checkIn(2, CheckInStatus.COMPLETED)

        val before = engine.calculate(occurrences, withoutDay2, policy(1), day(3))
        assertEquals(1, before.currentStreak)
        assertEquals(0, before.toleratedMissesRemaining)

        val after = engine.calculate(occurrences, withDay2, policy(1), day(3))
        assertEquals(2, after.currentStreak)
        assertEquals(1, after.toleratedMissesRemaining)

        val rateBefore = CompletionRateCalculator.calculate(occurrences, withoutDay2, day(3))
        assertEquals(1, rateBefore.completed)
        assertEquals(1, rateBefore.missed)
        val rateAfter = CompletionRateCalculator.calculate(occurrences, withDay2, day(3))
        assertEquals(2, rateAfter.completed)
        assertEquals(0, rateAfter.missed)
    }

    @Test
    fun `check-ins belonging to another habit are ignored`() {
        val otherHabit = HabitId("h2")
        val otherCheckIn = checkIn(2, CheckInStatus.COMPLETED).copy(habitId = otherHabit)
        val occurrences = occurrences(1, 2)
        val checkIns = listOf(checkIn(1, CheckInStatus.COMPLETED), otherCheckIn)

        val streak = engine.calculate(occurrences, checkIns, policy(1), day(3))
        assertEquals(1, streak.currentStreak)
        assertEquals(0, streak.toleratedMissesRemaining)

        val rate = CompletionRateCalculator.calculate(occurrences, checkIns, day(3))
        assertEquals(1, rate.completed)
        assertEquals(1, rate.missed)
    }

    @Test
    fun `year and month boundaries use local dates`() {
        val dates = listOf(
            LocalDate.of(2026, 12, 30),
            LocalDate.of(2026, 12, 31),
            LocalDate.of(2027, 1, 1),
        )
        val result = engine.calculate(
            occurrences = dates.map { ScheduledOccurrence(habitId, scheduleId, it) },
            checkIns = dates.map { checkInDate(it, CheckInStatus.COMPLETED) },
            policy = policy(0),
            asOfDate = dates.last(),
        )

        assertEquals(3, result.currentStreak)
        assertEquals(3, result.longestStreak)
    }

    @Test
    fun `leap day is a normal scheduled occurrence`() {
        val dates = listOf(
            LocalDate.of(2024, 2, 28),
            LocalDate.of(2024, 2, 29),
            LocalDate.of(2024, 3, 1),
        )
        val result = engine.calculate(
            occurrences = dates.map { ScheduledOccurrence(habitId, scheduleId, it) },
            checkIns = dates.map { checkInDate(it, CheckInStatus.COMPLETED) },
            policy = policy(0),
            asOfDate = dates.last(),
        )

        assertEquals(3, result.currentStreak)
        assertEquals(3, result.longestStreak)
    }

    @Test
    fun `local dates across a daylight saving boundary remain consecutive`() {
        val dates = listOf(
            LocalDate.of(2026, 3, 7),
            LocalDate.of(2026, 3, 8),
            LocalDate.of(2026, 3, 9),
        )
        val result = engine.calculate(
            occurrences = dates.map { ScheduledOccurrence(habitId, scheduleId, it) },
            checkIns = dates.map { checkInDate(it, CheckInStatus.COMPLETED) },
            policy = policy(0),
            asOfDate = dates.last(),
        )

        assertEquals(3, result.currentStreak)
        assertEquals(3, result.longestStreak)
    }

    @Test
    fun `completion rate excludes skips pending today and future occurrences`() {
        val rate = CompletionRateCalculator.calculate(
            occurrences = occurrences(1, 2, 3, 4, 5, 6),
            checkIns = listOf(
                checkIn(1, CheckInStatus.COMPLETED),
                checkIn(2, CheckInStatus.SKIPPED),
                checkIn(4, CheckInStatus.COMPLETED),
                checkIn(6, CheckInStatus.COMPLETED),
            ),
            asOfDate = day(5),
        )

        assertEquals(2, rate.completed)
        assertEquals(1, rate.missed)
        assertEquals(1, rate.skipped)
        assertEquals(2.0 / 3.0, rate.rate!!, 0.0000001)
    }

    @Test
    fun `completion rate is null when the denominator is zero`() {
        val rate = CompletionRateCalculator.calculate(
            occurrences = occurrences(1, 2),
            checkIns = listOf(checkIn(1, CheckInStatus.SKIPPED)),
            asOfDate = day(2),
        )

        assertEquals(0, rate.completed)
        assertEquals(0, rate.missed)
        assertEquals(1, rate.skipped)
        assertNull(rate.rate)
    }

    @Test
    fun `completed evaluation date counts in completion rate`() {
        val rate = CompletionRateCalculator.calculate(
            occurrences = occurrences(1, 2),
            checkIns = listOf(
                checkIn(1, CheckInStatus.COMPLETED),
                checkIn(2, CheckInStatus.COMPLETED),
            ),
            asOfDate = day(2),
        )

        assertEquals(2, rate.completed)
        assertEquals(0, rate.missed)
        assertEquals(1.0, rate.rate!!, 0.0000001)
    }

    @Test
    fun `streak policy rejects out of range tolerance`() {
        assertThrows(IllegalArgumentException::class.java) { policy(-1) }
        assertThrows(IllegalArgumentException::class.java) { policy(6) }
    }

    @Test
    fun `schedule engine enumerates daily interval inclusive start exclusive end`() {
        val schedule = schedule("s1", day(1), day(4))
        val engine = DefaultScheduleEngine()

        val occurrences = engine.occurrencesBetween(listOf(schedule), day(1), day(5)).toList()

        assertEquals(listOf(day(1), day(2), day(3)), occurrences.map { it.date })
        assertFalse(engine.isScheduled(schedule, day(4)))
    }

    @Test
    fun `schedule engine respects schedule version history`() {
        val v1 = schedule("s1", day(1), day(5))
        val v2 = schedule("s2", day(5), null)
        val engine = DefaultScheduleEngine()

        val occurrences = engine.occurrencesBetween(listOf(v1, v2), day(3), day(7)).toList()

        assertEquals(listOf(day(3), day(4), day(5), day(6)), occurrences.map { it.date })
        assertEquals(ScheduleId("s1"), occurrences[0].scheduleId)
        assertEquals(ScheduleId("s1"), occurrences[1].scheduleId)
        assertEquals(ScheduleId("s2"), occurrences[2].scheduleId)
        assertEquals(ScheduleId("s2"), occurrences[3].scheduleId)
    }

    @Test
    fun `schedule engine returns no occurrences for invalid or unscheduled ranges`() {
        val engine = DefaultScheduleEngine()
        val schedule = schedule("s1", day(5), null)

        assertTrue(engine.occurrencesBetween(emptyList(), day(1), day(5)).none())
        assertTrue(engine.occurrencesBetween(listOf(schedule), day(5), day(5)).none())
        assertTrue(engine.occurrencesBetween(listOf(schedule), day(1), day(4)).none())
    }

    private fun day(offset: Int): LocalDate = start.plusDays((offset - 1).toLong())

    private fun occurrences(vararg offsets: Int): List<ScheduledOccurrence> =
        offsets.map { occurrence(it) }

    private fun occurrence(offset: Int): ScheduledOccurrence =
        ScheduledOccurrence(habitId = habitId, scheduleId = scheduleId, date = day(offset))

    private fun checkIn(offset: Int, status: CheckInStatus): CheckIn =
        checkInDate(day(offset), status)

    private fun checkInDate(date: LocalDate, status: CheckInStatus): CheckIn = CheckIn(
        id = CheckInId("c-$date"),
        habitId = habitId,
        scheduleId = scheduleId,
        occurrenceDate = date,
        status = status,
        createdAt = Instant.EPOCH,
        updatedAt = Instant.EPOCH,
    )

    private fun policy(
        tolerance: Int,
        behavior: SkippedOccurrenceBehavior = SkippedOccurrenceBehavior.DOES_NOT_CONSUME_TOLERANCE,
    ): StreakPolicy = StreakPolicy(
        toleratedMissedOccurrences = tolerance,
        skippedOccurrenceBehavior = behavior,
    )

    private fun schedule(
        id: String,
        from: LocalDate,
        untilExclusive: LocalDate?,
    ) = HabitSchedule(
        id = ScheduleId(id),
        habitId = habitId,
        recurrence = Recurrence.Daily,
        effectiveFrom = from,
        effectiveUntilExclusive = untilExclusive,
    )
}
