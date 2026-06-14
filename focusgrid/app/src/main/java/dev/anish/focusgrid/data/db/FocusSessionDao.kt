package dev.anish.focusgrid.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FocusSessionDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: FocusSessionEntity): Long

    @Query("SELECT * FROM focus_sessions ORDER BY startedAt DESC")
    fun observeAll(): Flow<List<FocusSessionEntity>>

    @Query(
        """
        SELECT * FROM focus_sessions
        WHERE startedAt BETWEEN :startMillis AND :endMillis
        ORDER BY startedAt DESC
        """
    )
    fun observeInRange(startMillis: Long, endMillis: Long): Flow<List<FocusSessionEntity>>

    @Query("SELECT COUNT(*) FROM focus_sessions")
    suspend fun count(): Int
}
