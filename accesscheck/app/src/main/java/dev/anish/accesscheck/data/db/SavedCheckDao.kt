package dev.anish.accesscheck.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedCheckDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(check: SavedCheckEntity): Long

    @Query("SELECT * FROM saved_checks WHERE auditId = :auditId ORDER BY id ASC")
    fun observeForAudit(auditId: Long): Flow<List<SavedCheckEntity>>

    @Query("SELECT * FROM saved_checks WHERE auditId = :auditId ORDER BY id ASC")
    suspend fun getForAudit(auditId: Long): List<SavedCheckEntity>

    @Query("DELETE FROM saved_checks WHERE id = :id")
    suspend fun deleteById(id: Long)
}
