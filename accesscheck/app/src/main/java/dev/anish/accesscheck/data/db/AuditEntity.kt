package dev.anish.accesscheck.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "audits")
data class AuditEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val appUnderTest: String,
    val createdAt: Long,
    /** Null when not created from a template. */
    val templateId: Long? = null,
)
