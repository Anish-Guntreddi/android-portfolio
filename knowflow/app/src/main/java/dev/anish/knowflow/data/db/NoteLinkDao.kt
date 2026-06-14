package dev.anish.knowflow.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteLinkDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(links: List<NoteLinkEntity>)

    @Query("DELETE FROM note_links WHERE sourceNoteId = :sourceNoteId")
    suspend fun deleteLinksForNote(sourceNoteId: Long)

    @Transaction
    suspend fun replaceLinksForNote(sourceNoteId: Long, links: List<NoteLinkEntity>) {
        deleteLinksForNote(sourceNoteId)
        if (links.isNotEmpty()) insertAll(links)
    }

    @Query(
        """
        SELECT notes.* FROM notes
        JOIN note_links ON note_links.sourceNoteId = notes.id
        WHERE note_links.targetTitle = :title COLLATE NOCASE
        """
    )
    fun observeBacklinks(title: String): Flow<List<NoteEntity>>
}
