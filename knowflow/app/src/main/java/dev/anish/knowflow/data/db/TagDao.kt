package dev.anish.knowflow.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TagDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(tag: TagEntity): Long

    @Query("SELECT * FROM tags WHERE name = :name LIMIT 1")
    suspend fun getByName(name: String): TagEntity?

    @Query(
        """
        SELECT tags.* FROM tags
        JOIN note_tag_cross_ref ON note_tag_cross_ref.tagId = tags.id
        WHERE note_tag_cross_ref.noteId = :noteId
        """
    )
    suspend fun getTagsForNote(noteId: Long): List<TagEntity>

    @Query(
        """
        SELECT tags.*, COUNT(note_tag_cross_ref.noteId) AS noteCount
        FROM tags
        LEFT JOIN note_tag_cross_ref ON note_tag_cross_ref.tagId = tags.id
        GROUP BY tags.id
        ORDER BY tags.name ASC
        """
    )
    fun observeAllWithCounts(): Flow<List<TagWithCount>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCrossRef(crossRef: NoteTagCrossRef)

    @Query("DELETE FROM note_tag_cross_ref WHERE noteId = :noteId")
    suspend fun deleteAllCrossRefsForNote(noteId: Long)
}
