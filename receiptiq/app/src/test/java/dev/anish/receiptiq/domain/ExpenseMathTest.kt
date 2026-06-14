package dev.anish.receiptiq.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class ExpenseMathTest {

    private val MAY_2026 = YearMonth.of(2026, 5)

    private fun expense(cents: Long, category: Category, dayOfMonth: Int = 1) = ExpenseItem(
        merchant = "Store",
        dateEpochDay = LocalDate.of(2026, 5, dayOfMonth).toEpochDay(),
        totalCents = cents,
        category = category,
    )

    // ── Monthly totals ────────────────────────────────────────────────────────

    @Test
    fun monthlyTotals_emptyList_returnsEmptyMap() {
        val result = ExpenseMath.monthlyTotals(emptyList(), MAY_2026)
        assertEquals(emptyMap<Category, Long>(), result)
    }

    @Test
    fun monthlyTotals_groupsByCategory() {
        val expenses = listOf(
            expense(1000L, Category.GROCERIES, 1),
            expense(500L,  Category.GROCERIES, 3),
            expense(2000L, Category.DINING,    5),
        )
        val result = ExpenseMath.monthlyTotals(expenses, MAY_2026)
        assertEquals(1500L, result[Category.GROCERIES])
        assertEquals(2000L, result[Category.DINING])
    }

    @Test
    fun monthlyTotals_excludesOtherMonths() {
        val inMonth  = expense(1000L, Category.GROCERIES, 15)
        val outMonth = ExpenseItem(
            merchant = "Other",
            dateEpochDay = LocalDate.of(2026, 4, 15).toEpochDay(),
            totalCents = 9999L,
            category = Category.SHOPPING,
        )
        val result = ExpenseMath.monthlyTotals(listOf(inMonth, outMonth), MAY_2026)
        assertEquals(1000L, result[Category.GROCERIES])
        assertEquals(null, result[Category.SHOPPING])
    }

    // ── monthTotalCents ───────────────────────────────────────────────────────

    @Test
    fun monthTotalCents_emptyMonth_returnsZero() {
        assertEquals(0L, ExpenseMath.monthTotalCents(emptyList(), MAY_2026))
    }

    @Test
    fun monthTotalCents_sumsCorrectly() {
        val expenses = listOf(
            expense(3000L, Category.DINING,    1),
            expense(2000L, Category.TRANSPORT, 20),
        )
        assertEquals(5000L, ExpenseMath.monthTotalCents(expenses, MAY_2026))
    }

    // ── budgetStatus ──────────────────────────────────────────────────────────

    @Test
    fun budgetStatus_zeroBudget_alwaysUnder() {
        assertEquals(BudgetStatus.UNDER, ExpenseMath.budgetStatus(999_999L, 0L))
    }

    @Test
    fun budgetStatus_79percent_isUnder() {
        // 79 out of 100 → 79% < 80%
        assertEquals(BudgetStatus.UNDER, ExpenseMath.budgetStatus(79L, 100L))
    }

    @Test
    fun budgetStatus_80percent_isNear() {
        // 80 out of 100 → 80% ≥ 80%
        assertEquals(BudgetStatus.NEAR, ExpenseMath.budgetStatus(80L, 100L))
    }

    @Test
    fun budgetStatus_100percent_isNear() {
        // 100 out of 100 → exactly 100%, NOT over
        assertEquals(BudgetStatus.NEAR, ExpenseMath.budgetStatus(100L, 100L))
    }

    @Test
    fun budgetStatus_101percent_isOver() {
        // 101 out of 100 → over
        assertEquals(BudgetStatus.OVER, ExpenseMath.budgetStatus(101L, 100L))
    }
}
