package dev.anish.accesscheck.data.db

import androidx.room.Embedded
import androidx.room.Relation

/**
 * An audit with all its items eagerly loaded — used by the detail screen.
 */
data class AuditWithItems(
    @Embedded val audit: AuditEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "auditId",
    )
    val items: List<AuditItemEntity>,
)
