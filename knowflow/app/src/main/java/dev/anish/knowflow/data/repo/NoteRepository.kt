package dev.anish.knowflow.data.repo

import androidx.room.withTransaction
import dev.anish.knowflow.data.db.KnowFlowDatabase
import dev.anish.knowflow.data.db.NoteEntity
import dev.anish.knowflow.data.db.NoteLinkEntity
import dev.anish.knowflow.data.db.NoteTagCrossRef
import dev.anish.knowflow.data.db.NoteWithTags
import dev.anish.knowflow.data.db.TagEntity
import dev.anish.knowflow.data.db.TagWithCount
import dev.anish.knowflow.domain.ExportedNote
import dev.anish.knowflow.domain.FtsQuery
import dev.anish.knowflow.domain.WikiLinkParser
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NoteRepository @Inject constructor(
    private val db: KnowFlowDatabase,
) {

    private val noteDao = db.noteDao()
    private val tagDao = db.tagDao()
    private val noteLinkDao = db.noteLinkDao()

    // ── Flows (UI observes these) ─────────────────────────────────────────────

    fun observeAllNotes(): Flow<List<NoteWithTags>> = noteDao.observeAllWithTags()

    fun observeNoteById(id: Long): Flow<NoteWithTags?> = noteDao.observeByIdWithTags(id)

    fun observeFavorites(): Flow<List<NoteWithTags>> = noteDao.observeFavoritesWithTags()

    fun search(query: String): Flow<List<NoteWithTags>> {
        val sanitized = FtsQuery.sanitize(query)
        if (sanitized.isEmpty()) return flowOf(emptyList())
        return noteDao.searchWithTags(sanitized)
    }

    fun observeNotesByTag(tagName: String): Flow<List<NoteWithTags>> =
        noteDao.observeByTagWithTags(tagName.lowercase())

    fun observeBacklinks(title: String): Flow<List<NoteEntity>> =
        noteLinkDao.observeBacklinks(title)

    fun observeAllTagsWithCounts(): Flow<List<TagWithCount>> =
        tagDao.observeAllWithCounts()

    // ── Suspend writes ────────────────────────────────────────────────────────

    /**
     * Insert or update a note. Parses wiki-links from body and replaces the
     * note_links rows for this note. Upserts tags and cross-refs.
     *
     * @param note entity to save; if id == 0 a new row is inserted
     * @param tagNames raw tag strings from the editor (comma-separated list,
     *   already split by the caller)
     * @return the persisted note id
     */
    suspend fun save(note: NoteEntity, tagNames: List<String>): Long {
        val savedId: Long = db.withTransaction {
            val id = if (note.id == 0L) {
                noteDao.insert(note)
            } else {
                noteDao.update(note)
                note.id
            }

            // Replace links
            val links = WikiLinkParser.extractLinks(note.body)
                .map { NoteLinkEntity(sourceNoteId = id, targetTitle = it) }
            noteLinkDao.replaceLinksForNote(id, links)

            // Replace tags
            tagDao.deleteAllCrossRefsForNote(id)
            for (rawName in tagNames) {
                val name = rawName.trim().lowercase()
                if (name.isEmpty()) continue
                val tagId = upsertTag(name)
                tagDao.insertCrossRef(NoteTagCrossRef(noteId = id, tagId = tagId))
            }

            id
        }
        return savedId
    }

    suspend fun delete(id: Long) {
        noteDao.deleteById(id)
    }

    suspend fun toggleFavorite(id: Long) {
        noteDao.toggleFavorite(id)
    }

    /** Case-insensitive lookup by title for wiki-link navigation. */
    suspend fun getByTitle(title: String): NoteEntity? = noteDao.getByTitle(title)

    suspend fun getNoteById(id: Long): NoteEntity? = noteDao.getById(id)

    /**
     * Import a note from an [ExportedNote] (e.g. from zip import). The note
     * is always inserted as a new row (fresh id). Links and tags are resolved.
     */
    suspend fun importNote(exported: ExportedNote): Long {
        val now = System.currentTimeMillis()
        val entity = NoteEntity(
            title = exported.title,
            body = exported.body,
            createdAt = if (exported.createdAt != 0L) exported.createdAt else now,
            updatedAt = if (exported.updatedAt != 0L) exported.updatedAt else now,
            isFavorite = exported.isFavorite,
        )
        return save(entity, exported.tags)
    }

    /**
     * Seeds the database with starter notes on first launch. Safe to call
     * multiple times — only runs when the notes table is empty.
     */
    suspend fun seedIfEmpty() {
        if (noteDao.count() > 0) return

        val now = System.currentTimeMillis()

        val welcome = NoteEntity(
            title = "Welcome to KnowFlow",
            body = """
                Welcome! KnowFlow is your offline-first personal knowledge base.

                ## Features
                - Write notes in **Markdown**
                - Link notes with `[[wiki-links]]`
                - Tag notes and filter by tag
                - Full-text search
                - Favorite important notes
                - Export / import as zip

                Try exploring [[Markdown Tips]] and [[Project Ideas]] to see backlinks in action.
            """.trimIndent(),
            createdAt = now,
            updatedAt = now,
            isFavorite = true,
        )

        val markdownTips = NoteEntity(
            title = "Markdown Tips",
            body = """
                # Markdown Tips

                Use `**bold**`, `*italic*`, and `` `inline code` `` for emphasis.

                ```
                # Fenced code blocks are also supported
                val x = 42
                ```

                Create wiki-links with `[[Note Title]]` — e.g. [[Welcome to KnowFlow]].

                See also [[Project Ideas]] for ideas on what to write about.
            """.trimIndent(),
            createdAt = now,
            updatedAt = now,
            isFavorite = false,
        )

        val projectIdeas = NoteEntity(
            title = "Project Ideas",
            body = """
                # Project Ideas

                - Build a personal dashboard
                - Learn [[Markdown Tips]] and write great documentation
                - Create a recipe book using KnowFlow
                - Log daily reflections and link them to [[Welcome to KnowFlow]]

                #ideas
            """.trimIndent(),
            createdAt = now,
            updatedAt = now,
            isFavorite = false,
        )

        val gettingStarted = NoteEntity(
            title = "Getting Started",
            body = """
                # Getting Started

                1. Read the [[Welcome to KnowFlow]] note first.
                2. Check out [[Markdown Tips]] for formatting help.
                3. Browse [[Project Ideas]] for inspiration.

                Tag your notes to keep them organized!
            """.trimIndent(),
            createdAt = now,
            updatedAt = now,
            isFavorite = false,
        )

        save(welcome, listOf("guide"))
        save(markdownTips, listOf("guide"))
        save(projectIdeas, listOf("ideas"))
        save(gettingStarted, listOf("guide"))
    }

    // ── Private helpers ───────────────────────────────────────────────────────

    private suspend fun upsertTag(name: String): Long {
        val existing = tagDao.getByName(name)
        if (existing != null) return existing.id
        val newId = tagDao.insertIfAbsent(TagEntity(name = name))
        if (newId != -1L) return newId
        // Concurrent insert — fetch again
        return tagDao.getByName(name)!!.id
    }

}
