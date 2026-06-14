package dev.anish.focusgrid.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val rule: String,               // RecurrenceRule.encode() string
    val anchorDate: Long,           // LocalDate.toEpochDay()
    val reminderHour: Int? = null,  // 0-23; null = no reminder
    val createdAt: Long,
)
