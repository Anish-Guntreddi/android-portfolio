package dev.anish.knowflow.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "note_links",
    primaryKeys = ["sourceNoteId", "targetTitle"],
    foreignKeys = [
        ForeignKey(
            entity = NoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["sourceNoteId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("sourceNoteId")],
)
data class NoteLinkEntity(
    val sourceNoteId: Long,
    val targetTitle: String,
)
