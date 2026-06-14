package dev.anish.accesscheck.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

/**
 * A single checklist item instance within an audit.
 * Composite primary key: (auditId, checklistItemId).
 */
@Entity(
    tableName = "audit_items",
    primaryKeys = ["auditId", "checklistItemId"],
    foreignKeys = [
        ForeignKey(
            entity = AuditEntity::class,
            parentColumns = ["id"],
            childColumns = ["auditId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("auditId")],
)
data class AuditItemEntity(
    val auditId: Long,
    val checklistItemId: String,
    val status: ItemStatus = ItemStatus.PENDING,
    val note: String = "",
)
