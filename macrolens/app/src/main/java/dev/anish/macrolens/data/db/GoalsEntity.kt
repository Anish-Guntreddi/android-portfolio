package dev.anish.macrolens.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "goals")
data class GoalsEntity(
    @PrimaryKey val id: Int = 1,
    val kcal: Double = 2000.0,
    val protein: Double = 150.0,
    val carbs: Double = 250.0,
    val fat: Double = 70.0,
)
