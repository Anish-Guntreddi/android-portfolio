package dev.anish.knowflow.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(note: NoteEntity): Long

    @Update
    suspend fun update(note: NoteEntity)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Transaction
    @Query("SELECT * FROM notes ORDER BY updatedAt DESC")
    fun observeAllWithTags(): Flow<List<NoteWithTags>>

    @Transaction
    @Query("SELECT * FROM notes WHERE id = :id")
    fun observeByIdWithTags(id: Long): Flow<NoteWithTags?>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun getById(id: Long): NoteEntity?

    @Query("SELECT * FROM notes WHERE LOWER(title) = LOWER(:title) LIMIT 1")
    suspend fun getByTitle(title: String): NoteEntity?

    @Transaction
    @Query("SELECT * FROM notes WHERE isFavorite = 1 ORDER BY updatedAt DESC")
    fun observeFavoritesWithTags(): Flow<List<NoteWithTags>>

    @Query("UPDATE notes SET isFavorite = NOT isFavorite WHERE id = :id")
    suspend fun toggleFavorite(id: Long)

    /**
     * FTS search. The caller is responsible for sanitizing the query string
     * (appending `*` for prefix matching).
     */
    @Transaction
    @Query(
        """
        SELECT notes.* FROM notes
        JOIN notes_fts ON notes.id = notes_fts.rowid
        WHERE notes_fts MATCH :query
        ORDER BY notes.updatedAt DESC
        """
    )
    fun searchWithTags(query: String): Flow<List<NoteWithTags>>

    @Transaction
    @Query(
        """
        SELECT notes.* FROM notes
        JOIN note_tag_cross_ref ON note_tag_cross_ref.noteId = notes.id
        JOIN tags ON tags.id = note_tag_cross_ref.tagId
        WHERE tags.name = :tagName
        ORDER BY notes.updatedAt DESC
        """
    )
    fun observeByTagWithTags(tagName: String): Flow<List<NoteWithTags>>

    @Query("SELECT COUNT(*) FROM notes")
    suspend fun count(): Int
}
