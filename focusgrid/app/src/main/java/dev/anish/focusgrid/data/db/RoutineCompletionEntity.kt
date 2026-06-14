package dev.anish.focusgrid.data.db

import androidx.room.Entity
import androidx.room.ForeignKey

@Entity(
    tableName = "routine_completions",
    primaryKeys = ["routineId", "date"],
    foreignKeys = [
        ForeignKey(
            entity = RoutineEntity::class,
            parentColumns = ["id"],
            childColumns = ["routineId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
)
data class RoutineCompletionEntity(
    val routineId: Long,
    val date: Long,   // LocalDate.toEpochDay()
)
