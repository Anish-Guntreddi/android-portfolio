package dev.anish.receiptiq.domain

import java.time.YearMonth

enum class Category {
    GROCERIES, DINING, TRANSPORT, HEALTH, SHOPPING, OTHER
}

enum class BudgetStatus { UNDER, NEAR, OVER }

data class ExpenseItem(
    val id: Long = 0,
    val merchant: String,
    val dateEpochDay: Long,
    val totalCents: Long,
    val category: Category,
    val note: String? = null,
    val receiptImagePath: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

object ExpenseMath {

    /** Returns per-category totals for expenses in the given month. */
    fun monthlyTotals(expenses: List<ExpenseItem>, yearMonth: YearMonth): Map<Category, Long> {
        val first = yearMonth.atDay(1).toEpochDay()
        val last  = yearMonth.atEndOfMonth().toEpochDay()
        val inMonth = expenses.filter { it.dateEpochDay in first..last }
        return inMonth
            .groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.totalCents } }
    }

    /** Sum of all cents in the given month. */
    fun monthTotalCents(expenses: List<ExpenseItem>, yearMonth: YearMonth): Long {
        val first = yearMonth.atDay(1).toEpochDay()
        val last  = yearMonth.atEndOfMonth().toEpochDay()
        return expenses
            .filter { it.dateEpochDay in first..last }
            .sumOf { it.totalCents }
    }

    /**
     * Returns budget status.
     * budgetCents == 0 (unset) → always UNDER.
     * ≥ 80% of budget → NEAR; > 100% → OVER.
     */
    fun budgetStatus(monthTotalCents: Long, budgetCents: Long): BudgetStatus {
        if (budgetCents <= 0L) return BudgetStatus.UNDER
        return when {
            monthTotalCents > budgetCents -> BudgetStatus.OVER
            monthTotalCents * 100 >= budgetCents * 80 -> BudgetStatus.NEAR
            else -> BudgetStatus.UNDER
        }
    }
}
