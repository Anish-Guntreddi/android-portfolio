package dev.anish.receiptiq.data.repo

import dev.anish.receiptiq.data.db.ExpenseEntity
import dev.anish.receiptiq.data.db.ReceiptIQDatabase
import dev.anish.receiptiq.data.db.SettingsEntity
import dev.anish.receiptiq.domain.BudgetStatus
import dev.anish.receiptiq.domain.Category
import dev.anish.receiptiq.domain.ExpenseItem
import dev.anish.receiptiq.domain.ExpenseMath
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ExpenseRepository @Inject constructor(
    private val db: ReceiptIQDatabase,
) {

    private val expenseDao  = db.expenseDao()
    private val settingsDao = db.settingsDao()

    // ── Flows ─────────────────────────────────────────────────────────────────

    /** Emits the list of expenses for [yearMonth], re-emitting on any change. */
    fun expensesForMonth(yearMonth: YearMonth): Flow<List<ExpenseItem>> {
        val start = yearMonth.atDay(1).toEpochDay()
        val end   = yearMonth.atEndOfMonth().toEpochDay()
        return expenseDao.expensesInRange(start, end).map { list ->
            list.map { it.toItem() }
        }
    }

    /** Monthly per-category totals for [yearMonth] as a Flow. */
    fun monthlyTotalsFlow(yearMonth: YearMonth): Flow<Map<Category, Long>> =
        expensesForMonth(yearMonth).map { expenses ->
            ExpenseMath.monthlyTotals(expenses, yearMonth)
        }

    /** Total cents spent in [yearMonth] as a Flow. */
    fun monthTotalCentsFlow(yearMonth: YearMonth): Flow<Long> =
        expensesForMonth(yearMonth).map { expenses ->
            ExpenseMath.monthTotalCents(expenses, yearMonth)
        }

    /** Current budget setting as a Flow. Emits 0 when unset. */
    fun budgetFlow(): Flow<Long> =
        settingsDao.observeBudget().map { it?.monthlyBudgetCents ?: 0L }

    /** Budget status for [yearMonth] as a Flow. */
    fun budgetStatusFlow(yearMonth: YearMonth): Flow<BudgetStatus> =
        monthTotalCentsFlow(yearMonth).map { total ->
            val budget = settingsDao.observeBudget()
                .map { it?.monthlyBudgetCents ?: 0L }
            // We read the latest budget synchronously via combining flows at the
            // call-site; here we just use a snapshot. The UI should combine both.
            ExpenseMath.budgetStatus(total, 0L) // placeholder — UI combines flows
        }

    // ── Suspend writes ────────────────────────────────────────────────────────

    suspend fun save(item: ExpenseItem): Long =
        expenseDao.insert(item.toEntity())

    suspend fun update(item: ExpenseItem) =
        expenseDao.update(item.toEntity())

    suspend fun delete(id: Long) =
        expenseDao.deleteById(id)

    suspend fun setBudget(cents: Long) {
        settingsDao.upsert(SettingsEntity(id = 1, monthlyBudgetCents = cents))
    }

    // ── Seed ──────────────────────────────────────────────────────────────────

    /**
     * Seeds the database with 8 sample expenses across the current and previous
     * month, plus an initial budget of $500 (50 000 cents).
     * Safe to call multiple times — only runs when the expenses table is empty.
     */
    suspend fun seedIfEmpty() {
        if (expenseDao.count() > 0) return

        val now  = YearMonth.now()
        val prev = now.minusMonths(1)

        val seeds = listOf(
            makeEntity("Trader Joe's",    now,  1,   743L, Category.GROCERIES),
            makeEntity("Starbucks",       now,  3,   550L, Category.DINING),
            makeEntity("Uber",            now,  5,  1200L, Category.TRANSPORT),
            makeEntity("CVS Pharmacy",    now,  8,  2349L, Category.HEALTH),
            makeEntity("Best Buy",        now, 12, 14999L, Category.SHOPPING),
            makeEntity("Whole Foods",     prev, 10,  8752L, Category.GROCERIES),
            makeEntity("Chipotle",        prev, 15,  1125L, Category.DINING),
            makeEntity("Shell Gas",       prev, 20,  4500L, Category.TRANSPORT),
        )

        seeds.forEach { expenseDao.insert(it) }
        settingsDao.upsert(SettingsEntity(id = 1, monthlyBudgetCents = 50_000L))
    }

    // ── Mapping helpers ───────────────────────────────────────────────────────

    private fun ExpenseEntity.toItem() = ExpenseItem(
        id                = id,
        merchant          = merchant,
        dateEpochDay      = dateEpochDay,
        totalCents        = totalCents,
        category          = Category.valueOf(category),
        note              = note,
        receiptImagePath  = receiptImagePath,
        createdAt         = createdAt,
    )

    private fun ExpenseItem.toEntity() = ExpenseEntity(
        id                = id,
        merchant          = merchant,
        dateEpochDay      = dateEpochDay,
        totalCents        = totalCents,
        category          = category.name,
        note              = note,
        receiptImagePath  = receiptImagePath,
        createdAt         = createdAt,
    )

    private fun makeEntity(
        merchant: String,
        yearMonth: YearMonth,
        day: Int,
        cents: Long,
        category: Category,
    ) = ExpenseEntity(
        merchant     = merchant,
        dateEpochDay = yearMonth.atDay(day).toEpochDay(),
        totalCents   = cents,
        category     = category.name,
        createdAt    = System.currentTimeMillis(),
    )
}
