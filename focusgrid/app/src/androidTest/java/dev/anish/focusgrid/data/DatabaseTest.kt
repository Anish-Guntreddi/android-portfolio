package dev.anish.focusgrid.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.anish.focusgrid.data.db.FocusGridDatabase
import dev.anish.focusgrid.data.db.RoutineCompletionEntity
import dev.anish.focusgrid.data.db.RoutineEntity
import dev.anish.focusgrid.data.db.TaskEntity
import dev.anish.focusgrid.domain.RecurrenceRule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class DatabaseTest {

    private lateinit var db: FocusGridDatabase

    @Before
    fun createDb() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            FocusGridDatabase::class.java,
        ).allowMainThreadQueries().build()
    }

    @After
    fun closeDb() {
        db.close()
    }

    // ── Task agenda query ─────────────────────────────────────────────────────

    @Test
    fun taskInsertAndAgendaQueryReturnsIt() = runBlocking {
        val today = LocalDate.of(2026, 1, 5)
        val epochDay = today.toEpochDay()

        db.taskDao().insert(
            TaskEntity(
                title = "Buy groceries",
                dueDate = epochDay,
                createdAt = System.currentTimeMillis(),
            )
        )
        db.taskDao().insert(
            TaskEntity(
                title = "Tomorrow task",
                dueDate = today.plusDays(1).toEpochDay(),
                createdAt = System.currentTimeMillis(),
            )
        )

        val results = db.taskDao().observeByDueDate(epochDay).first()
        assertEquals(1, results.size)
        assertEquals("Buy groceries", results[0].title)
    }

    // ── Routine agenda query ──────────────────────────────────────────────────

    @Test
    fun routineInsertAndObserveAllReturnsIt() = runBlocking {
        val now = System.currentTimeMillis()
        val anchor = LocalDate.of(2026, 1, 1)

        db.routineDao().insert(
            RoutineEntity(
                title = "Stretch",
                rule = RecurrenceRule.Daily(1).encode(),
                anchorDate = anchor.toEpochDay(),
                createdAt = now,
            )
        )

        val routines = db.routineDao().observeAll().first()
        assertEquals(1, routines.size)
        assertEquals("Stretch", routines[0].title)
    }

    // ── Routine completion insert / delete ────────────────────────────────────

    @Test
    fun routineCompletionInsertAndDelete() = runBlocking {
        val now = System.currentTimeMillis()
        val today = LocalDate.of(2026, 1, 5)
        val epochDay = today.toEpochDay()

        val routineId = db.routineDao().insert(
            RoutineEntity(
                title = "Gym",
                rule = RecurrenceRule.Daily(1).encode(),
                anchorDate = today.toEpochDay(),
                createdAt = now,
            )
        )

        // Insert completion
        db.routineCompletionDao().insert(
            RoutineCompletionEntity(routineId = routineId, date = epochDay)
        )

        val afterInsert = db.routineCompletionDao().getForRoutineAndDate(routineId, epochDay)
        assertNotNull(afterInsert)

        // Delete completion
        db.routineCompletionDao().delete(routineId, epochDay)

        val afterDelete = db.routineCompletionDao().getForRoutineAndDate(routineId, epochDay)
        assertNull(afterDelete)
    }

    // ── Cascade: deleting routine removes completions ─────────────────────────

    @Test
    fun deleteRoutineCascadesCompletions() = runBlocking {
        val now = System.currentTimeMillis()
        val today = LocalDate.of(2026, 1, 5)
        val epochDay = today.toEpochDay()

        val routineId = db.routineDao().insert(
            RoutineEntity(
                title = "Meditate",
                rule = RecurrenceRule.Daily(1).encode(),
                anchorDate = today.toEpochDay(),
                createdAt = now,
            )
        )

        db.routineCompletionDao().insert(
            RoutineCompletionEntity(routineId = routineId, date = epochDay)
        )

        // Verify completion exists
        val beforeCount = db.routineCompletionDao().countForRoutine(routineId)
        assertEquals(1, beforeCount)

        // Delete routine — CASCADE should remove its completions
        db.routineDao().deleteById(routineId)

        val afterCount = db.routineCompletionDao().countForRoutine(routineId)
        assertEquals(0, afterCount)
    }

    // ── Completions in range ──────────────────────────────────────────────────

    @Test
    fun completionsInRangeOnlyReturnsMatchingDates() = runBlocking {
        val now = System.currentTimeMillis()
        val base = LocalDate.of(2026, 1, 5)

        val routineId = db.routineDao().insert(
            RoutineEntity(
                title = "Run",
                rule = RecurrenceRule.Daily(1).encode(),
                anchorDate = base.toEpochDay(),
                createdAt = now,
            )
        )

        db.routineCompletionDao().insert(RoutineCompletionEntity(routineId, base.toEpochDay()))
        db.routineCompletionDao().insert(RoutineCompletionEntity(routineId, base.plusDays(1).toEpochDay()))
        db.routineCompletionDao().insert(RoutineCompletionEntity(routineId, base.plusDays(10).toEpochDay()))

        val inRange = db.routineCompletionDao()
            .observeInRange(base.toEpochDay(), base.plusDays(2).toEpochDay())
            .first()

        assertEquals(2, inRange.size)
        assertTrue(inRange.none { it.date == base.plusDays(10).toEpochDay() })
    }
}
