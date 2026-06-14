package dev.anish.accesscheck.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * An audit template, which defines a named set of checklist items to include.
 *
 * [itemIds] is a comma-separated string of checklist item IDs, e.g.
 * "content_01,content_02,visual_01".
 */
@Entity(tableName = "templates")
data class TemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String,
    /** Comma-joined checklist item IDs. */
    val itemIds: String,
)
