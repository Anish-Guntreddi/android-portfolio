package dev.anish.knowflow.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.anish.knowflow.data.db.KnowFlowDatabase
import dev.anish.knowflow.data.db.NoteLinkEntity
import dev.anish.knowflow.data.db.NoteEntity
import dev.anish.knowflow.data.db.TagEntity
import dev.anish.knowflow.data.db.NoteTagCrossRef
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatabaseTest {

    private lateinit var db: KnowFlowDatabase

    @Before
    fun createDb() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            KnowFlowDatabase::class.java,
        ).allowMainThreadQueries().build()
    }

    @After
    fun closeDb() {
        db.close()
    }

    // ── FTS search ────────────────────────────────────────────────────────────

    @Test
    fun ftsSearch_returnsMatchingNote() = runBlocking {
        val noteDao = db.noteDao()
        noteDao.insert(
            NoteEntity(
                title = "Alpha Note",
                body = "This note contains the word photosynthesis.",
                createdAt = 1000L,
                updatedAt = 1000L,
            )
        )
        noteDao.insert(
            NoteEntity(
                title = "Beta Note",
                body = "Unrelated content about other topics.",
                createdAt = 2000L,
                updatedAt = 2000L,
            )
        )

        val results = noteDao.searchWithTags("photosynthesis*").first()
        assertEquals(1, results.size)
        assertEquals("Alpha Note", results[0].note.title)
    }

    @Test
    fun ftsSearch_returnsNoResultsForAbsentKeyword() = runBlocking {
        val noteDao = db.noteDao()
        noteDao.insert(
            NoteEntity(
                title = "Only Note",
                body = "Content about cats and dogs.",
                createdAt = 1000L,
                updatedAt = 1000L,
            )
        )

        val results = noteDao.searchWithTags("supercalifragilistic*").first()
        assertTrue(results.isEmpty())
    }

    // ── Backlink query ────────────────────────────────────────────────────────

    @Test
    fun backlinkQuery_returnsLinkinNotesCaseInsensitively() = runBlocking {
        val noteDao = db.noteDao()
        val noteLinkDao = db.noteLinkDao()

        val sourceId = noteDao.insert(
            NoteEntity(
                title = "Linking Note",
                body = "See [[Target Note]]",
                createdAt = 1000L,
                updatedAt = 1000L,
            )
        )
        noteDao.insert(
            NoteEntity(
                title = "Target Note",
                body = "The target.",
                createdAt = 2000L,
                updatedAt = 2000L,
            )
        )
        noteDao.insert(
            NoteEntity(
                title = "Unrelated",
                body = "No links here.",
                createdAt = 3000L,
                updatedAt = 3000L,
            )
        )

        noteLinkDao.insertAll(listOf(NoteLinkEntity(sourceNoteId = sourceId, targetTitle = "Target Note")))

        // Query with different casing — COLLATE NOCASE must match
        val backlinks = noteLinkDao.observeBacklinks("target note").first()
        assertEquals(1, backlinks.size)
        assertEquals("Linking Note", backlinks[0].title)
    }

    // ── Cascade delete ────────────────────────────────────────────────────────

    @Test
    fun deleteNote_cascadesNoteLinksAndCrossRefs() = runBlocking {
        val noteDao = db.noteDao()
        val noteLinkDao = db.noteLinkDao()
        val tagDao = db.tagDao()

        val noteId = noteDao.insert(
            NoteEntity(
                title = "Note To Delete",
                body = "Links to [[Other]]",
                createdAt = 1000L,
                updatedAt = 1000L,
            )
        )
        noteLinkDao.insertAll(listOf(NoteLinkEntity(sourceNoteId = noteId, targetTitle = "Other")))

        val tagId = tagDao.insertIfAbsent(TagEntity(name = "testtag"))
        tagDao.insertCrossRef(NoteTagCrossRef(noteId = noteId, tagId = tagId))

        // Verify links/tags exist before delete
        val beforeLinks = noteLinkDao.observeBacklinks("Other").first()
        assertEquals(1, beforeLinks.size)

        // Delete the note — cascades should remove note_links and note_tag_cross_ref
        noteDao.deleteById(noteId)

        val afterLinks = noteLinkDao.observeBacklinks("Other").first()
        assertTrue(afterLinks.isEmpty())

        val afterTags = tagDao.getTagsForNote(noteId)
        assertTrue(afterTags.isEmpty())
    }
}
