package dev.everhabit.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [HabitRow::class, HabitScheduleRow::class, CheckInRow::class],
    version = 1,
    exportSchema = true,
)
abstract class EverHabitDatabase : RoomDatabase() {
    abstract fun habits(): HabitDao
    abstract fun schedules(): ScheduleDao
    abstract fun checkIns(): CheckInDao

    companion object {
        const val NAME = "everhabit.db"
    }
}
