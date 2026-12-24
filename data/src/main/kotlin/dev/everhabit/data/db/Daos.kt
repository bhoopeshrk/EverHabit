package dev.everhabit.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {

    @Query("SELECT * FROM habits WHERE is_archived = 0 AND deleted_at IS NULL ORDER BY created_at, id")
    fun observeActive(): Flow<List<HabitRow>>

    @Query("SELECT * FROM habits WHERE is_archived = 1 AND deleted_at IS NULL ORDER BY created_at, id")
    fun observeArchived(): Flow<List<HabitRow>>

    @Query("SELECT * FROM habits WHERE id = :id AND deleted_at IS NULL")
    fun observeById(id: String): Flow<HabitRow?>

    @Query("SELECT * FROM habits WHERE id = :id AND deleted_at IS NULL")
    suspend fun findById(id: String): HabitRow?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(row: HabitRow)

    @Query(
        """
        UPDATE habits
        SET name = :name,
            description = :description,
            tracking_type = :trackingType,
            unit = :unit,
            category_id = :categoryId,
            is_archived = :isArchived,
            updated_at = :updatedAt
        WHERE id = :id
        """,
    )
    suspend fun updateFields(
        id: String,
        name: String,
        description: String?,
        trackingType: String,
        unit: String?,
        categoryId: String?,
        isArchived: Boolean,
        updatedAt: Long,
    )

    @Query("SELECT COUNT(*) FROM habits")
    suspend fun count(): Int
}

@Dao
interface ScheduleDao {

    /**
     * `effective_from` is inclusive, `effective_until_exclusive` is exclusive. ISO `yyyy-MM-dd`
     * strings sort chronologically, so plain string comparison is correct and index friendly.
     */
    @Query(
        """
        SELECT * FROM habit_schedules
        WHERE :date >= effective_from
          AND (effective_until_exclusive IS NULL OR :date < effective_until_exclusive)
        ORDER BY habit_id, effective_from
        """,
    )
    fun observeCovering(date: String): Flow<List<HabitScheduleRow>>

    @Query(
        """
        SELECT * FROM habit_schedules
        WHERE habit_id = :habitId
          AND :date >= effective_from
          AND (effective_until_exclusive IS NULL OR :date < effective_until_exclusive)
        ORDER BY effective_from DESC
        LIMIT 1
        """,
    )
    fun observeCoveringForHabit(habitId: String, date: String): Flow<HabitScheduleRow?>

    @Query(
        """
        SELECT * FROM habit_schedules
        WHERE habit_id = :habitId
          AND :date >= effective_from
          AND (effective_until_exclusive IS NULL OR :date < effective_until_exclusive)
        ORDER BY effective_from DESC
        LIMIT 1
        """,
    )
    suspend fun findCoveringForHabit(habitId: String, date: String): HabitScheduleRow?

    @Query("SELECT * FROM habit_schedules WHERE habit_id = :habitId ORDER BY effective_from ASC, id ASC")
    fun observeForHabit(habitId: String): Flow<List<HabitScheduleRow>>

    @Query("SELECT * FROM habit_schedules ORDER BY habit_id, effective_from ASC, id ASC")
    fun observeAll(): Flow<List<HabitScheduleRow>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(row: HabitScheduleRow)

    @Query(
        """
        UPDATE habit_schedules
        SET effective_until_exclusive = :untilExclusive
        WHERE id = :scheduleId
        """,
    )
    suspend fun closeVersion(scheduleId: String, untilExclusive: String)
}

@Dao
interface CheckInDao {

    @Query("SELECT * FROM check_ins WHERE occurrence_date = :date ORDER BY created_at, id")
    fun observeForDate(date: String): Flow<List<CheckInRow>>

    @Query("SELECT * FROM check_ins WHERE habit_id = :habitId AND occurrence_date = :date LIMIT 1")
    fun observeForOccurrence(habitId: String, date: String): Flow<CheckInRow?>

    @Query("SELECT * FROM check_ins WHERE habit_id = :habitId AND occurrence_date = :date LIMIT 1")
    suspend fun findByOccurrence(habitId: String, date: String): CheckInRow?

    @Query("SELECT * FROM check_ins WHERE habit_id = :habitId ORDER BY occurrence_date ASC, id ASC")
    fun observeForHabit(habitId: String): Flow<List<CheckInRow>>

    @Query("SELECT COUNT(*) FROM check_ins WHERE occurrence_date = :date")
    suspend fun countForDate(date: String): Int

    @Query(
        """
        SELECT * FROM check_ins
        WHERE occurrence_date >= :from AND occurrence_date < :untilExclusive
        ORDER BY occurrence_date ASC, id ASC
        """,
    )
    fun observeBetween(from: String, untilExclusive: String): Flow<List<CheckInRow>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(row: CheckInRow)

    @Query(
        """
        UPDATE check_ins
        SET status = :status, updated_at = :updatedAt
        WHERE habit_id = :habitId AND occurrence_date = :date
        """,
    )
    suspend fun updateStatusForOccurrence(
        habitId: String,
        date: String,
        status: String,
        updatedAt: Long,
    )

    @Query("DELETE FROM check_ins WHERE habit_id = :habitId AND occurrence_date = :date")
    suspend fun deleteForOccurrence(habitId: String, date: String)
}
