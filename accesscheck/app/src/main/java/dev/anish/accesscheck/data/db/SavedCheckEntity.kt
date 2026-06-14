package dev.anish.accesscheck.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A contrast or tap-target check result attached to a specific audit.
 */
@Entity(
    tableName = "saved_checks",
    foreignKeys = [
        ForeignKey(
            entity = AuditEntity::class,
            parentColumns = ["id"],
            childColumns = ["auditId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("auditId")],
)
data class SavedCheckEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val auditId: Long,
    /** "CONTRAST" or "TAP_TARGET" */
    val type: String,
    /** Human-readable summary of the inputs, e.g. "#777777 on #FFFFFF". */
    val inputsJson: String,
    /** Human-readable result, e.g. "4.48 – FAIL AA". */
    val resultSummary: String,
)
