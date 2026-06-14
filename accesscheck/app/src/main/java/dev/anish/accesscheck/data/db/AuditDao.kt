package dev.anish.accesscheck.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AuditDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(audit: AuditEntity): Long

    @Update
    suspend fun update(audit: AuditEntity)

    @Query("DELETE FROM audits WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM audits ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<AuditEntity>>

    @Transaction
    @Query("SELECT * FROM audits ORDER BY createdAt DESC")
    fun observeAllWithItems(): Flow<List<AuditWithItems>>

    @Query("SELECT * FROM audits WHERE id = :id")
    fun observeById(id: Long): Flow<AuditEntity?>

    @Query("SELECT * FROM audits WHERE id = :id")
    suspend fun getById(id: Long): AuditEntity?

    @Query("SELECT COUNT(*) FROM audits")
    suspend fun count(): Int
}
