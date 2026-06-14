package dev.anish.focusgrid.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RoutineCompletionDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(completion: RoutineCompletionEntity)

    @Query("DELETE FROM routine_completions WHERE routineId = :routineId AND date = :epochDay")
    suspend fun delete(routineId: Long, epochDay: Long)

    @Query("SELECT * FROM routine_completions WHERE date BETWEEN :startEpochDay AND :endEpochDay")
    fun observeInRange(startEpochDay: Long, endEpochDay: Long): Flow<List<RoutineCompletionEntity>>

    @Query("SELECT * FROM routine_completions WHERE routineId = :routineId AND date = :epochDay LIMIT 1")
    suspend fun getForRoutineAndDate(routineId: Long, epochDay: Long): RoutineCompletionEntity?

    @Query("SELECT COUNT(*) FROM routine_completions WHERE routineId = :routineId")
    suspend fun countForRoutine(routineId: Long): Int
}
