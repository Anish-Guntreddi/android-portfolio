package dev.anish.accesscheck.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.anish.accesscheck.data.db.AccessCheckDatabase
import dev.anish.accesscheck.data.db.AuditEntity
import dev.anish.accesscheck.data.db.AuditItemEntity
import dev.anish.accesscheck.data.db.ItemStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatabaseTest {

    private lateinit var db: AccessCheckDatabase

    @Before
    fun createDb() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AccessCheckDatabase::class.java,
        ).allowMainThreadQueries().build()
    }

    @After
    fun closeDb() {
        db.close()
    }

    // ── Audit + items insert ──────────────────────────────────────────────────

    @Test
    fun insertAuditAndItems_canBeObserved() = runBlocking {
        val auditId = db.auditDao().insert(
            AuditEntity(
                name = "My Audit",
                appUnderTest = "com.example",
                createdAt = 1000L,
            )
        )

        db.auditItemDao().insertAll(
            listOf(
                AuditItemEntity(auditId = auditId, checklistItemId = "visual_01"),
                AuditItemEntity(auditId = auditId, checklistItemId = "visual_02"),
            )
        )

        val items = db.auditItemDao().observeItemsForAudit(auditId).first()
        assertEquals(2, items.size)
        assertTrue(items.all { it.status == ItemStatus.PENDING })
    }

    // ── Status update reflected in Flow ──────────────────────────────────────

    @Test
    fun updateItemStatus_isReflectedInFlow() = runBlocking {
        val auditId = db.auditDao().insert(
            AuditEntity(
                name = "Status Audit",
                appUnderTest = "com.example",
                createdAt = 2000L,
            )
        )

        db.auditItemDao().insertAll(
            listOf(
                AuditItemEntity(auditId = auditId, checklistItemId = "interaction_01"),
            )
        )

        // Initially PENDING
        val before = db.auditItemDao().observeItemsForAudit(auditId).first()
        assertEquals(ItemStatus.PENDING, before.first().status)

        // Set to FAIL with a note
        db.auditItemDao().updateStatus(
            auditId = auditId,
            checklistItemId = "interaction_01",
            status = ItemStatus.FAIL,
            note = "Buttons are 40dp — below 48dp minimum.",
        )

        val after = db.auditItemDao().observeItemsForAudit(auditId).first()
        val updated = after.first { it.checklistItemId == "interaction_01" }
        assertEquals(ItemStatus.FAIL, updated.status)
        assertEquals("Buttons are 40dp — below 48dp minimum.", updated.note)
    }

    @Test
    fun updateItemStatusToPass_clearsNote() = runBlocking {
        val auditId = db.auditDao().insert(
            AuditEntity(
                name = "Pass Audit",
                appUnderTest = "com.example",
                createdAt = 3000L,
            )
        )
        db.auditItemDao().insertAll(
            listOf(AuditItemEntity(auditId = auditId, checklistItemId = "sr_01"))
        )

        db.auditItemDao().updateStatus(auditId, "sr_01", ItemStatus.PASS, "")
        val item = db.auditItemDao().observeItemsForAudit(auditId).first().first()
        assertEquals(ItemStatus.PASS, item.status)
        assertEquals("", item.note)
    }

    // ── Cascade delete ────────────────────────────────────────────────────────

    @Test
    fun deleteAudit_cascadesAuditItemsAndSavedChecks() = runBlocking {
        val auditId = db.auditDao().insert(
            AuditEntity(
                name = "Delete Me",
                appUnderTest = "com.example",
                createdAt = 4000L,
            )
        )

        db.auditItemDao().insertAll(
            listOf(
                AuditItemEntity(auditId = auditId, checklistItemId = "content_01"),
                AuditItemEntity(auditId = auditId, checklistItemId = "content_02"),
            )
        )

        db.savedCheckDao().insert(
            dev.anish.accesscheck.data.db.SavedCheckEntity(
                auditId = auditId,
                type = "CONTRAST",
                inputsJson = "#777777 on #FFFFFF",
                resultSummary = "4.48 – FAIL AA",
            )
        )

        // Verify everything exists before delete
        assertEquals(2, db.auditItemDao().getItemsForAudit(auditId).size)
        assertEquals(1, db.savedCheckDao().getForAudit(auditId).size)

        // Delete the parent audit
        db.auditDao().deleteById(auditId)

        // Items and saved checks should be gone
        val afterItems = db.auditItemDao().getItemsForAudit(auditId)
        assertTrue("audit_items should be empty after cascade delete", afterItems.isEmpty())

        val afterChecks = db.savedCheckDao().getForAudit(auditId)
        assertTrue("saved_checks should be empty after cascade delete", afterChecks.isEmpty())

        // Audit itself is gone
        assertNull(db.auditDao().getById(auditId))
    }

    // ── Audit observeById ────────────────────────────────────────────────────

    @Test
    fun observeAuditById_emitsNullAfterDelete() = runBlocking {
        val auditId = db.auditDao().insert(
            AuditEntity(
                name = "Transient",
                appUnderTest = "com.example",
                createdAt = 5000L,
            )
        )

        val before = db.auditDao().observeById(auditId).first()
        assertEquals("Transient", before?.name)

        db.auditDao().deleteById(auditId)
        val after = db.auditDao().observeById(auditId).first()
        assertNull(after)
    }
}
