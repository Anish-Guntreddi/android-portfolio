package dev.anish.macrolens.data.db

import androidx.room.Embedded
import androidx.room.Relation

data class LogEntryWithFood(
    @Embedded val entry: LogEntryEntity,
    @Relation(
        parentColumn = "foodBarcode",
        entityColumn = "barcode",
    )
    val food: FoodEntity,
)
