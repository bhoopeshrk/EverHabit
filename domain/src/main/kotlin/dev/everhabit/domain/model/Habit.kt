package dev.everhabit.domain.model

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate

@JvmInline
value class HabitId(val value: String)

@JvmInline
value class ScheduleId(val value: String)

@JvmInline
value class CheckInId(val value: String)

enum class TrackingType {
    BINARY,
    NUMERICAL,
    COUNT,
    DURATION,
}

enum class CheckInStatus {
    COMPLETED,
    SKIPPED,
}

data class Habit(
    val id: HabitId,
    val name: String,
    val description: String? = null,
    val trackingType: TrackingType,
    val unit: String? = null,
    val categoryId: String? = null,
    val archived: Boolean = false,
    val createdAt: Instant,
    val updatedAt: Instant,
)

/**
 * A schedule version. The interval is inclusive at [effectiveFrom] and exclusive at
 * [effectiveUntilExclusive]. A null upper bound means "open ended".
 */
data class HabitSchedule(
    val id: ScheduleId,
    val habitId: HabitId,
    val recurrence: Recurrence,
    val effectiveFrom: LocalDate,
    val effectiveUntilExclusive: LocalDate? = null,
) {
    /** True when this version applies to [date]. Single source of truth for interval semantics. */
    fun covers(date: LocalDate): Boolean =
        !date.isBefore(effectiveFrom) &&
            (effectiveUntilExclusive == null || date.isBefore(effectiveUntilExclusive))
}

sealed interface Recurrence {
    data object Daily : Recurrence

    /** Scheduled only on [days]. Empty selection is invalid (EH-051). */
    data class Weekdays(val days: Set<DayOfWeek>) : Recurrence {
        init {
            require(days.isNotEmpty()) { "weekday schedule cannot be empty" }
        }
    }

    // Declared by the parent specification; intentionally absent from this slice.
    // data class Custom(val rule: CustomScheduleRule) : Recurrence
}

data class CheckIn(
    val id: CheckInId,
    val habitId: HabitId,
    val scheduleId: ScheduleId?,
    /** Local occurrence date. Never derived from a UTC instant. */
    val occurrenceDate: LocalDate,
    val status: CheckInStatus,
    val note: String? = null,
    val createdAt: Instant,
    val updatedAt: Instant,
)

/** Read model for the dashboard: one habit that is scheduled for the requested date. */
data class TodayHabit(
    val habit: Habit,
    val schedule: HabitSchedule,
    val checkIn: CheckIn?,
) {
    val isSettled: Boolean get() = checkIn?.status == CheckInStatus.COMPLETED
    val isSkipped: Boolean get() = checkIn?.status == CheckInStatus.SKIPPED
}

/** Read model for the habit details screen. */
data class HabitDetails(
    val habit: Habit,
    val schedule: HabitSchedule?,
    val checkIn: CheckIn?,
) {
    val isSettled: Boolean get() = checkIn?.status == CheckInStatus.COMPLETED
    val isSkipped: Boolean get() = checkIn?.status == CheckInStatus.SKIPPED
}
