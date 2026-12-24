package dev.everhabit.domain.model

import java.time.LocalDate
import java.time.YearMonth

/** Derived status of one scheduled occurrence in a calendar month view. */
enum class CalendarOccurrenceStatus {
    COMPLETED,
    SKIPPED,

    /** Past scheduled occurrence with no persisted row (derived, never stored). */
    MISSED,

    /** The evaluation date's own unrecorded occurrence. */
    NOT_RECORDED_YET,

    /** Scheduled occurrence after the evaluation date. */
    SCHEDULED_FUTURE,
}

data class CalendarOccurrence(
    val habitId: HabitId,
    val status: CalendarOccurrenceStatus,
)

/** One local date in the month. [occurrences] is empty on non-scheduled days. */
data class CalendarDay(
    val date: LocalDate,
    val occurrences: List<CalendarOccurrence>,
)

/** Month overview across the supplied (active) habits, derived via the shared schedule engine. */
data class MonthOverview(
    val month: YearMonth,
    val habits: List<Habit>,
    val days: List<CalendarDay>,
)
