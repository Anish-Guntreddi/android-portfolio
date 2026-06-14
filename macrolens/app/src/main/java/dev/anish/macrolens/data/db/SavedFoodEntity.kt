package dev.anish.macrolens.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_foods")
data class SavedFoodEntity(
    @PrimaryKey val barcode: String,
)
