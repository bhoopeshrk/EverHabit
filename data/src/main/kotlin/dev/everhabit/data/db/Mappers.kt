package dev.everhabit.data.db

import dev.everhabit.domain.model.CheckIn
import dev.everhabit.domain.model.CheckInId
import dev.everhabit.domain.model.CheckInStatus
import dev.everhabit.domain.model.Habit
import dev.everhabit.domain.model.HabitId
import dev.everhabit.domain.model.HabitSchedule
import dev.everhabit.domain.model.Recurrence
import dev.everhabit.domain.model.ScheduleId
import dev.everhabit.domain.model.TrackingType
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate

/**
 * Encodes the schedule type/config pair. `schedule_config` carries an explicit format version so a
 * later custom-recurrence model can be added without guessing what old rows mean.
 */
object RecurrenceCodec {

    const val TYPE_DAILY = "DAILY"
    const val CONFIG_V1_DAILY = """{"version":1}"""
    const val TYPE_WEEKDAYS = "WEEKDAYS"

    fun encode(recurrence: Recurrence): Pair<String, String> = when (recurrence) {
        Recurrence.Daily -> TYPE_DAILY to CONFIG_V1_DAILY
        is Recurrence.Weekdays -> {
            val days = recurrence.days.sortedBy { it.value }
                .joinToString(separator = ",") { "\"${it.name}\"" }
            TYPE_WEEKDAYS to """{"version":1,"days":[$days]}"""
        }
    }

    fun decode(type: String, config: String): Recurrence = when (type) {
        TYPE_DAILY -> Recurrence.Daily
        TYPE_WEEKDAYS -> Recurrence.Weekdays(parseWeekdayDays(config))
        else -> error("unsupported schedule_type '$type' (config=$config)")
    }

    private fun parseWeekdayDays(config: String): Set<DayOfWeek> {
        val match = WEEKDAYS_CONFIG.matchEntire(config)
            ?: error("unsupported WEEKDAYS schedule_config '$config'")
        val raw = match.groupValues[1].trim()
        if (raw.isEmpty()) error("WEEKDAYS schedule_config has no days: '$config'")
        return raw.split(",").map { token ->
            val name = token.trim().trim('"')
            try {
                DayOfWeek.valueOf(name)
            } catch (e: IllegalArgumentException) {
                throw IllegalStateException("unknown weekday '$name' in schedule_config '$config'")
            }
        }.toSet()
    }

    // Android regex (ICU) rejects [^\]] and a bare ] used by the JVM tests, so capture greedily.
    private val WEEKDAYS_CONFIG =
        Regex("""\{"version":1,"days":\[(.*)\]\}""")
}

fun HabitRow.toDomain(): Habit = Habit(
    id = HabitId(id),
    name = name,
    description = description,
    trackingType = TrackingType.valueOf(trackingType),
    unit = unit,
    categoryId = categoryId,
    archived = isArchived,
    createdAt = Instant.ofEpochMilli(createdAt),
    updatedAt = Instant.ofEpochMilli(updatedAt),
)

fun Habit.toRow(): HabitRow = HabitRow(
    id = id.value,
    name = name,
    description = description,
    trackingType = trackingType.name,
    unit = unit,
    categoryId = categoryId,
    isArchived = archived,
    createdAt = createdAt.toEpochMilli(),
    updatedAt = updatedAt.toEpochMilli(),
    deletedAt = null,
)

fun HabitScheduleRow.toDomain(): HabitSchedule = HabitSchedule(
    id = ScheduleId(id),
    habitId = HabitId(habitId),
    recurrence = RecurrenceCodec.decode(scheduleType, scheduleConfig),
    effectiveFrom = LocalDate.parse(effectiveFrom),
    effectiveUntilExclusive = effectiveUntilExclusive?.let(LocalDate::parse),
)

fun HabitSchedule.toRow(createdAt: Instant): HabitScheduleRow {
    val (type, config) = RecurrenceCodec.encode(recurrence)
    return HabitScheduleRow(
        id = id.value,
        habitId = habitId.value,
        scheduleType = type,
        scheduleConfig = config,
        effectiveFrom = effectiveFrom.toString(),
        effectiveUntilExclusive = effectiveUntilExclusive?.toString(),
        createdAt = createdAt.toEpochMilli(),
    )
}

fun CheckInRow.toDomain(): CheckIn = CheckIn(
    id = CheckInId(id),
    habitId = HabitId(habitId),
    scheduleId = scheduleId?.let(::ScheduleId),
    occurrenceDate = LocalDate.parse(occurrenceDate),
    status = CheckInStatus.valueOf(status),
    note = note,
    createdAt = Instant.ofEpochMilli(createdAt),
    updatedAt = Instant.ofEpochMilli(updatedAt),
)

fun CheckIn.toRow(): CheckInRow = CheckInRow(
    id = id.value,
    habitId = habitId.value,
    scheduleId = scheduleId?.value,
    occurrenceDate = occurrenceDate.toString(),
    status = status.name,
    numericValue = null,
    countValue = null,
    durationSeconds = null,
    note = note,
    createdAt = createdAt.toEpochMilli(),
    updatedAt = updatedAt.toEpochMilli(),
)
