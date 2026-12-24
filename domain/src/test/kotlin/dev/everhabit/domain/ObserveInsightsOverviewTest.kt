package dev.everhabit.domain

import dev.everhabit.domain.engine.DefaultScheduleEngine
import dev.everhabit.domain.engine.DefaultStreakEngine
import dev.everhabit.domain.model.Habit
import dev.everhabit.domain.model.HabitId
import dev.everhabit.domain.model.HabitSchedule
import dev.everhabit.domain.model.Recurrence
import dev.everhabit.domain.model.ScheduleId
import dev.everhabit.domain.model.TrackingType
import dev.everhabit.domain.usecase.ObserveInsightsOverview
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ObserveInsightsOverviewTest {

    private val habits = FakeHabitRepository()
    private val schedules = FakeScheduleRepository()
    private val checkIns = FakeCheckInRepository()
    private val settings = FakeSettingsRepository()
    private val time = FixedTimeProvider()
    private val useCase = ObserveInsightsOverview(
        habitRepository = habits,
        scheduleRepository = schedules,
        checkInRepository = checkIns,
        settingsRepository = settings,
        scheduleEngine = DefaultScheduleEngine(),
        streakEngine = DefaultStreakEngine(),
    )

    // Monday 2026-11-30; ISO week is Mon 2026-11-30 .. Sun 2026-12-06.
    private val asOf = LocalDate.of(2026, 11, 30)

    private suspend fun seedHabit(
        id: HabitId,
        name: String,
        recurrence: Recurrence,
        from: LocalDate,
        archived: Boolean = false,
    ) {
        habits.insert(
            Habit(
                id = id,
                name = name,
                trackingType = TrackingType.BINARY,
                archived = archived,
                createdAt = Instant.EPOCH,
                updatedAt = Instant.EPOCH,
            ),
        )
        schedules.insert(
            HabitSchedule(
                id = ScheduleId("s-$id"),
                habitId = id,
                recurrence = recurrence,
                effectiveFrom = from,
            ),
        )
    }

    @Test
    fun `period boundaries are the ISO week and calendar month containing asOf`() = runTest {
        val overview = useCase(asOf).first()

        assertEquals(LocalDate.of(2026, 11, 30), overview.weekStart)
        assertEquals(LocalDate.of(2026, 12, 6), overview.weekEnd)
        assertEquals(YearMonth.of(2026, 11), overview.month)
        assertEquals(asOf, overview.asOfDate)
    }

    @Test
    fun `all-time weekly and monthly rates use completed over completed plus missed`() = runTest {
        val habitId = HabitId("h1")
        seedHabit(habitId, "Drink water", Recurrence.Daily, LocalDate.of(2026, 11, 23))
        checkIns.upsertCompleted(habitId, LocalDate.of(2026, 11, 23), time.now())
        checkIns.upsertCompleted(habitId, LocalDate.of(2026, 11, 24), time.now())
        checkIns.upsertSkipped(habitId, LocalDate.of(2026, 11, 25), time.now())
        // 2026-11-26 .. 2026-11-29 unrecorded: missed. 2026-11-30 is today: pending.

        val insight = useCase(asOf).first().habits.single()

        assertEquals(2, insight.completionRate.completed)
        assertEquals(4, insight.completionRate.missed)
        assertEquals(1, insight.completionRate.skipped)
        assertEquals(2.0 / 6.0, insight.completionRate.rate!!, 0.0001)

        // This week contains only today (pending), so no rate yet.
        assertEquals(0, insight.weekly.completed)
        assertEquals(0, insight.weekly.missed)
        assertNull(insight.weekly.rate)

        // This month has the same history as all-time for this habit.
        assertEquals(2, insight.monthly.completed)
        assertEquals(4, insight.monthly.missed)
        assertEquals(2.0 / 6.0, insight.monthly.rate!!, 0.0001)

        // Streak: C C, neutral skip, miss (tolerated), miss breaks tolerance 1.
        assertEquals(0, insight.streak.currentStreak)
        assertEquals(2, insight.streak.longestStreak)
    }

    @Test
    fun `weekly rate counts only the current week`() = runTest {
        val habitId = HabitId("h2")
        seedHabit(
            habitId,
            "Gym",
            Recurrence.Weekdays(setOf(DayOfWeek.MONDAY)),
            LocalDate.of(2026, 11, 2),
        )
        checkIns.upsertCompleted(habitId, asOf, time.now()) // this Monday (today)
        checkIns.upsertCompleted(habitId, LocalDate.of(2026, 11, 23), time.now())

        val insight = useCase(asOf).first().habits.single()

        assertEquals(1, insight.weekly.completed)
        assertEquals(0, insight.weekly.missed)
        assertEquals(1.0, insight.weekly.rate!!, 0.0)
        assertEquals(2, insight.monthly.completed)
        // Mondays 2026-11-02, 2026-11-09 and 2026-11-16 missed within November.
        assertEquals(3, insight.monthly.missed)
        // Completed Mondays 2026-11-23 and 2026-11-30 form the current streak.
        assertEquals(2, insight.streak.currentStreak)
    }

    @Test
    fun `archived habits are excluded`() = runTest {
        seedHabit(
            HabitId("h3"),
            "Old habit",
            Recurrence.Daily,
            LocalDate.of(2026, 11, 1),
            archived = true,
        )

        val overview = useCase(asOf).first()

        assertTrue(overview.habits.isEmpty())
    }
}
