package dev.anish.focusgrid.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val notes: String? = null,
    val dueDate: Long? = null,       // LocalDate.toEpochDay(), null means no due date
    val isDone: Boolean = false,
    val createdAt: Long,
)
