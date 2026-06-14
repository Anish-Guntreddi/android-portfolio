package dev.anish.receiptiq.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "settings")
data class SettingsEntity(
    /** Always 1 — single-row table. */
    @PrimaryKey val id: Int = 1,
    val monthlyBudgetCents: Long = 0L,
)
