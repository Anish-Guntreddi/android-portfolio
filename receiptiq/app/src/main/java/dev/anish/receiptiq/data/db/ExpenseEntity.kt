package dev.anish.receiptiq.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val merchant: String,
    val dateEpochDay: Long,
    val totalCents: Long,
    /** Category stored as its enum name string (e.g. "GROCERIES"). */
    val category: String,
    val note: String? = null,
    val receiptImagePath: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)
