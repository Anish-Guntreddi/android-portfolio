package dev.anish.macrolens.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface LogEntryDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: LogEntryEntity): Long

    @Query("UPDATE log_entries SET grams = :grams WHERE id = :id")
    suspend fun updateGrams(id: Long, grams: Double)

    @Query("DELETE FROM log_entries WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Transaction
    @Query("SELECT * FROM log_entries WHERE dateEpochDay = :epochDay ORDER BY createdAt ASC")
    fun observeDay(epochDay: Long): Flow<List<LogEntryWithFood>>

    @Transaction
    @Query("SELECT * FROM log_entries WHERE dateEpochDay >= :fromEpochDay AND dateEpochDay <= :toEpochDay ORDER BY dateEpochDay ASC, createdAt ASC")
    fun observeWeekRange(fromEpochDay: Long, toEpochDay: Long): Flow<List<LogEntryWithFood>>
}
