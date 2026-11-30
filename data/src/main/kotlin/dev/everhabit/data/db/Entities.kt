package dev.everhabit.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "habits")
data class HabitRow(
    @PrimaryKey val id: String,
    val name: String,
    val description: String?,
    @ColumnInfo(name = "tracking_type") val trackingType: String,
    val unit: String?,
    @ColumnInfo(name = "category_id") val categoryId: String?,
    @ColumnInfo(name = "is_archived") val isArchived: Boolean,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long?,
)

@Entity(
    tableName = "habit_schedules",
    foreignKeys = [
        ForeignKey(
            entity = HabitRow::class,
            parentColumns = ["id"],
            childColumns = ["habit_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["habit_id", "effective_from", "effective_until_exclusive"])],
)
data class HabitScheduleRow(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "habit_id") val habitId: String,
    @ColumnInfo(name = "schedule_type") val scheduleType: String,
    @ColumnInfo(name = "schedule_config") val scheduleConfig: String,
    /** Inclusive local date, ISO `yyyy-MM-dd`. */
    @ColumnInfo(name = "effective_from") val effectiveFrom: String,
    /** Exclusive local date, ISO `yyyy-MM-dd`. Null means open ended. */
    @ColumnInfo(name = "effective_until_exclusive") val effectiveUntilExclusive: String?,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)

@Entity(
    tableName = "check_ins",
    foreignKeys = [
        ForeignKey(
            entity = HabitRow::class,
            parentColumns = ["id"],
            childColumns = ["habit_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = HabitScheduleRow::class,
            parentColumns = ["id"],
            childColumns = ["schedule_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["habit_id", "occurrence_date"], unique = true),
        Index(value = ["schedule_id"]),
    ],
)
data class CheckInRow(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "habit_id") val habitId: String,
    @ColumnInfo(name = "schedule_id") val scheduleId: String?,
    /** Local occurrence date, ISO `yyyy-MM-dd`. Never a UTC instant. */
    @ColumnInfo(name = "occurrence_date") val occurrenceDate: String,
    val status: String,
    @ColumnInfo(name = "numeric_value") val numericValue: Double?,
    @ColumnInfo(name = "count_value") val countValue: Int?,
    @ColumnInfo(name = "duration_seconds") val durationSeconds: Long?,
    val note: String?,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)
