package dev.anish.macrolens.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "log_entries",
    foreignKeys = [
        ForeignKey(
            entity = FoodEntity::class,
            parentColumns = ["barcode"],
            childColumns = ["foodBarcode"],
            onDelete = ForeignKey.RESTRICT,
        )
    ],
    indices = [Index("foodBarcode"), Index("dateEpochDay")],
)
data class LogEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val foodBarcode: String,
    val dateEpochDay: Long,
    val grams: Double,
    val meal: String,
    val createdAt: Long,
)
