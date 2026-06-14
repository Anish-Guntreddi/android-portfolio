package dev.anish.receiptiq.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.anish.receiptiq.data.db.ExpenseEntity
import dev.anish.receiptiq.data.db.ReceiptIQDatabase
import dev.anish.receiptiq.data.db.SettingsEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class DatabaseTest {

    private lateinit var db: ReceiptIQDatabase

    @Before
    fun createDb() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            ReceiptIQDatabase::class.java,
        ).allowMainThreadQueries().build()
    }

    @After
    fun closeDb() {
        db.close()
    }

    // ── Month-range query ────────────────────────────────────────────────────

    @Test
    fun expensesInRange_returnsOnlyThatMonthsRows() = runBlocking {
        val dao = db.expenseDao()

        val mayDay1  = LocalDate.of(2026, 5, 1).toEpochDay()
        val mayDay31 = LocalDate.of(2026, 5, 31).toEpochDay()
        val aprDay15 = LocalDate.of(2026, 4, 15).toEpochDay()
        val junDay1  = LocalDate.of(2026, 6, 1).toEpochDay()

        dao.insert(ExpenseEntity(merchant = "May Store",   dateEpochDay = mayDay1,  totalCents = 1000L, category = "GROCERIES"))
        dao.insert(ExpenseEntity(merchant = "Apr Store",   dateEpochDay = aprDay15, totalCents = 2000L, category = "DINING"))
        dao.insert(ExpenseEntity(merchant = "Jun Store",   dateEpochDay = junDay1,  totalCents = 3000L, category = "SHOPPING"))

        val results = dao.expensesInRange(mayDay1, mayDay31).first()

        assertEquals(1, results.size)
        assertEquals("May Store", results[0].merchant)
    }

    @Test
    fun expensesInRange_returnsAllDaysInMonth() = runBlocking {
        val dao = db.expenseDao()

        val mayStart = LocalDate.of(2026, 5, 1).toEpochDay()
        val mayEnd   = LocalDate.of(2026, 5, 31).toEpochDay()

        dao.insert(ExpenseEntity(merchant = "First",  dateEpochDay = mayStart, totalCents = 100L, category = "OTHER"))
        dao.insert(ExpenseEntity(merchant = "Last",   dateEpochDay = mayEnd,   totalCents = 200L, category = "OTHER"))
        dao.insert(ExpenseEntity(merchant = "Middle", dateEpochDay = LocalDate.of(2026, 5, 15).toEpochDay(), totalCents = 300L, category = "OTHER"))

        val results = dao.expensesInRange(mayStart, mayEnd).first()
        assertEquals(3, results.size)
    }

    // ── Budget upsert ────────────────────────────────────────────────────────

    @Test
    fun budgetUpsert_writesAndOverwritesSingleRow() = runBlocking {
        val dao = db.settingsDao()

        // First write
        dao.upsert(SettingsEntity(id = 1, monthlyBudgetCents = 10_000L))
        val first = dao.observeBudget().first()
        assertEquals(10_000L, first?.monthlyBudgetCents)

        // Overwrite — must still be a single row
        dao.upsert(SettingsEntity(id = 1, monthlyBudgetCents = 50_000L))
        val second = dao.observeBudget().first()
        assertEquals(50_000L, second?.monthlyBudgetCents)
        assertEquals(1, second?.id)
    }

    @Test
    fun budgetObserve_returnsNullWhenNotSet() = runBlocking {
        val dao = db.settingsDao()
        val result = dao.observeBudget().first()
        assertNull(result)
    }

    // ── Delete ───────────────────────────────────────────────────────────────

    @Test
    fun delete_removesExpenseRow() = runBlocking {
        val dao = db.expenseDao()
        val epoch = LocalDate.of(2026, 5, 1).toEpochDay()

        val id = dao.insert(ExpenseEntity(merchant = "Target", dateEpochDay = epoch, totalCents = 999L, category = "SHOPPING"))
        dao.deleteById(id)

        val results = dao.expensesInRange(epoch, epoch).first()
        assertTrue(results.isEmpty())
    }
}
