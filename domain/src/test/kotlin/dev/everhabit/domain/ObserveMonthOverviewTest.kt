package dev.everhabit.domain

import dev.everhabit.domain.engine.DefaultScheduleEngine
import dev.everhabit.domain.model.CalendarOccurrenceStatus
import dev.everhabit.domain.model.Habit
import dev.everhabit.domain.model.HabitId
import dev.everhabit.domain.model.HabitSchedule
import dev.everhabit.domain.model.Recurrence
import dev.everhabit.domain.model.ScheduleId
import dev.everhabit.domain.model.TrackingType
import dev.everhabit.domain.usecase.ObserveMonthOverview
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ObserveMonthOverviewTest {

    private val habits = FakeHabitRepository()
    private val schedules = FakeScheduleRepository()
    private val checkIns = FakeCheckInRepository()
    private val time = FixedTimeProvider()
    private val useCase = ObserveMonthOverview(
        habitRepository = habits,
        scheduleRepository = schedules,
        checkInRepository = checkIns,
        scheduleEngine = DefaultScheduleEngine(),
    )

    private val habitId = HabitId("h1")

    private suspend fun seed(schedule: HabitSchedule, archived: Boolean = false) {
        habits.insert(
            Habit(
                id = habitId,
                name = "Drink water",
                trackingType = TrackingType.BINARY,
                archived = archived,
                createdAt = Instant.EPOCH,
                updatedAt = Instant.EPOCH,
            ),
        )
        schedules.insert(schedule)
    }

    private fun schedule(
        recurrence: Recurrence,
        from: LocalDate,
        untilExclusive: LocalDate? = null,
    ) = HabitSchedule(
        id = ScheduleId("s1"),
        habitId = habitId,
        recurrence = recurrence,
        effectiveFrom = from,
        effectiveUntilExclusive = untilExclusive,
    )

    private fun statusOn(
        overview: dev.everhabit.domain.model.MonthOverview,
        date: LocalDate,
    ): CalendarOccurrenceStatus? =
        overview.days.single { it.date == date }.occurrences
            .singleOrNull { it.habitId == habitId }?.status

    @Test
    fun `derives completed skipped missed pending and future statuses`() = runTest {
        seed(
            schedule(
                Recurrence.Weekdays(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)),
                from = LocalDate.of(2026, 1, 5),
            ),
        )
        checkIns.upsertCompleted(habitId, LocalDate.of(2026, 1, 5), time.now())
        checkIns.upsertSkipped(habitId, LocalDate.of(2026, 1, 7), time.now())

        val asOf = LocalDate.of(2026, 1, 14) // Wednesday
        val overview = useCase(YearMonth.of(2026, 1), asOf).first()

        assertEquals(31, overview.days.size)
        assertEquals(CalendarOccurrenceStatus.COMPLETED, statusOn(overview, LocalDate.of(2026, 1, 5)))
        assertEquals(CalendarOccurrenceStatus.SKIPPED, statusOn(overview, LocalDate.of(2026, 1, 7)))
        // Friday 2026-01-09 and Monday 2026-01-12 passed unrecorded: derived missed.
        assertEquals(CalendarOccurrenceStatus.MISSED, statusOn(overview, LocalDate.of(2026, 1, 9)))
        assertEquals(CalendarOccurrenceStatus.MISSED, statusOn(overview, LocalDate.of(2026, 1, 12)))
        assertEquals(
            CalendarOccurrenceStatus.NOT_RECORDED_YET,
            statusOn(overview, LocalDate.of(2026, 1, 14)),
        )
        assertEquals(
            CalendarOccurrenceStatus.SCHEDULED_FUTURE,
            statusOn(overview, LocalDate.of(2026, 1, 16)),
        )
        // Tuesday 2026-01-06 is not scheduled: no occurrence, never a miss.
        assertTrue(overview.days.single { it.date == LocalDate.of(2026, 1, 6) }.occurrences.isEmpty())
        assertEquals(null, statusOn(overview, LocalDate.of(2026, 1, 6)))
    }

    @Test
    fun `schedule version change applies per interval within the month`() = runTest {
        seed(schedule(Recurrence.Daily, from = LocalDate.of(2026, 1, 1)))
        schedules.insert(
            HabitSchedule(
                id = ScheduleId("s2"),
                habitId = habitId,
                recurrence = Recurrence.Weekdays(setOf(DayOfWeek.MONDAY)),
                effectiveFrom = LocalDate.of(2026, 1, 12),
            ),
        )
        schedules.closeVersion(ScheduleId("s1"), LocalDate.of(2026, 1, 12))

        val overview = useCase(YearMonth.of(2026, 1), LocalDate.of(2026, 1, 31)).first()

        // Daily through Sunday 2026-01-11, then Mondays only (Mon 2026-01-12 was missed).
        assertEquals(CalendarOccurrenceStatus.MISSED, statusOn(overview, LocalDate.of(2026, 1, 11)))
        assertEquals(CalendarOccurrenceStatus.MISSED, statusOn(overview, LocalDate.of(2026, 1, 12)))
        assertEquals(null, statusOn(overview, LocalDate.of(2026, 1, 13)))
        assertEquals(CalendarOccurrenceStatus.MISSED, statusOn(overview, LocalDate.of(2026, 1, 19)))
    }

    @Test
    fun `archived habits are excluded from the overview`() = runTest {
        seed(schedule(Recurrence.Daily, from = LocalDate.of(2026, 1, 1)), archived = true)

        val overview = useCase(YearMonth.of(2026, 1), LocalDate.of(2026, 1, 15)).first()

        assertTrue(overview.habits.isEmpty())
        assertTrue(overview.days.all { it.occurrences.isEmpty() })
    }

    @Test
    fun `month with no schedules still returns every day`() = runTest {
        val overview = useCase(YearMonth.of(2026, 2), LocalDate.of(2026, 2, 10)).first()

        assertEquals(28, overview.days.size)
        assertEquals(LocalDate.of(2026, 2, 1), overview.days.first().date)
        assertEquals(LocalDate.of(2026, 2, 28), overview.days.last().date)
    }
}
