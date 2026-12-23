package dev.everhabit.domain.engine

import dev.everhabit.domain.model.HabitId
import dev.everhabit.domain.model.HabitSchedule
import dev.everhabit.domain.model.Recurrence
import dev.everhabit.domain.model.ScheduleId
import dev.everhabit.domain.model.ScheduledOccurrence
import java.time.LocalDate

interface ScheduleEngine {
    fun isScheduled(schedule: HabitSchedule, date: LocalDate): Boolean

    fun occurrencesBetween(
        schedules: List<HabitSchedule>,
        from: LocalDate,
        untilExclusive: LocalDate,
    ): Sequence<ScheduledOccurrence>
}

/**
 * Deterministic occurrence enumeration for the implemented recurrence types.
 *
 * Schedule versions are evaluated in descending [HabitSchedule.effectiveFrom] order so a newer
 * version wins if data ever contains an overlap; callers should still prevent overlaps at write
 * time. Dates are local dates, never UTC instants.
 */
class DefaultScheduleEngine : ScheduleEngine {

    override fun isScheduled(schedule: HabitSchedule, date: LocalDate): Boolean =
        schedule.covers(date) && recursOn(schedule.recurrence, date)

    override fun occurrencesBetween(
        schedules: List<HabitSchedule>,
        from: LocalDate,
        untilExclusive: LocalDate,
    ): Sequence<ScheduledOccurrence> {
        if (schedules.isEmpty() || !from.isBefore(untilExclusive)) return emptySequence()

        val ordered = schedules.sortedWith(
            compareByDescending<HabitSchedule> { it.effectiveFrom }
                .thenBy { it.id.value },
        )

        return sequence {
            var date = from
            while (date.isBefore(untilExclusive)) {
                val covering = ordered.firstOrNull { isScheduled(it, date) }
                if (covering != null) {
                    yield(
                        ScheduledOccurrence(
                            habitId = HabitId(covering.habitId.value),
                            scheduleId = ScheduleId(covering.id.value),
                            date = date,
                        ),
                    )
                }
                date = date.plusDays(1)
            }
        }
    }

    private fun recursOn(recurrence: Recurrence, date: LocalDate): Boolean = when (recurrence) {
        Recurrence.Daily -> true
        is Recurrence.Weekdays -> date.dayOfWeek in recurrence.days
    }
}
