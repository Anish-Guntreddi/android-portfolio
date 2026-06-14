package dev.anish.macrolens.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GoalsDao {

    @Query("SELECT * FROM goals WHERE id = 1 LIMIT 1")
    fun observe(): Flow<GoalsEntity?>

    @Query("SELECT * FROM goals WHERE id = 1 LIMIT 1")
    suspend fun get(): GoalsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(goals: GoalsEntity)
}
