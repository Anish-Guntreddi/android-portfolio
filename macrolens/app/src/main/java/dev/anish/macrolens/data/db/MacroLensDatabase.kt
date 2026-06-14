package dev.anish.macrolens.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        FoodEntity::class,
        LogEntryEntity::class,
        GoalsEntity::class,
        SavedFoodEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class MacroLensDatabase : RoomDatabase() {
    abstract fun foodDao(): FoodDao
    abstract fun logEntryDao(): LogEntryDao
    abstract fun goalsDao(): GoalsDao
    abstract fun savedFoodDao(): SavedFoodDao
}
