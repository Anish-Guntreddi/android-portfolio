package dev.anish.accesscheck.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AuditItemDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<AuditItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: AuditItemEntity)

    @Query("SELECT * FROM audit_items WHERE auditId = :auditId")
    fun observeItemsForAudit(auditId: Long): Flow<List<AuditItemEntity>>

    @Query("SELECT * FROM audit_items WHERE auditId = :auditId")
    suspend fun getItemsForAudit(auditId: Long): List<AuditItemEntity>

    @Query(
        "UPDATE audit_items SET status = :status, note = :note " +
        "WHERE auditId = :auditId AND checklistItemId = :checklistItemId"
    )
    suspend fun updateStatus(
        auditId: Long,
        checklistItemId: String,
        status: ItemStatus,
        note: String,
    )

    @Query("SELECT COUNT(*) FROM audit_items WHERE auditId = :auditId")
    suspend fun totalCount(auditId: Long): Int

    @Query(
        "SELECT COUNT(*) FROM audit_items " +
        "WHERE auditId = :auditId AND status != 'PENDING'"
    )
    suspend fun answeredCount(auditId: Long): Int
}
