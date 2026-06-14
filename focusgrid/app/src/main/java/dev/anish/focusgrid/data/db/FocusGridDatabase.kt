package dev.anish.focusgrid.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        TaskEntity::class,
        RoutineEntity::class,
        RoutineCompletionEntity::class,
        FocusSessionEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class FocusGridDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun routineDao(): RoutineDao
    abstract fun routineCompletionDao(): RoutineCompletionDao
    abstract fun focusSessionDao(): FocusSessionDao
}
