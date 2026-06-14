package dev.anish.receiptiq.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CsvBuilderTest {

    private fun item(
        merchant: String,
        cents: Long,
        category: Category = Category.OTHER,
        note: String? = null,
        epochDay: Long = LocalDate.of(2026, 5, 1).toEpochDay(),
    ) = ExpenseItem(
        merchant = merchant,
        dateEpochDay = epochDay,
        totalCents = cents,
        category = category,
        note = note,
    )

    @Test
    fun build_emptyList_hasOnlyHeader() {
        val csv = CsvBuilder.build(emptyList())
        assertEquals("date,merchant,category,total,note", csv)
    }

    @Test
    fun build_simpleRow_formatsCorrectly() {
        val csv = CsvBuilder.build(listOf(item("TRADER JOES", 700L, Category.GROCERIES)))
        val lines = csv.lines()
        assertEquals("date,merchant,category,total,note", lines[0])
        assertEquals("2026-05-01,TRADER JOES,GROCERIES,7.00,", lines[1])
    }

    @Test
    fun build_merchantWithComma_quoted() {
        val csv = CsvBuilder.build(listOf(item("Smith, John's Market", 1050L)))
        assertTrue(csv.contains("\"Smith, John's Market\""))
    }

    @Test
    fun build_merchantWithQuote_doubledAndQuoted() {
        val csv = CsvBuilder.build(listOf(item("Joe\"s Diner", 500L)))
        // Should be: "Joe""s Diner"
        assertTrue(csv.contains("\"Joe\"\"s Diner\""))
    }

    @Test
    fun build_noteWithComma_quoted() {
        val csv = CsvBuilder.build(listOf(item("Store", 100L, note = "lunch, dinner")))
        assertTrue(csv.contains("\"lunch, dinner\""))
    }

    @Test
    fun build_totalFormattedAsDollars() {
        val csv = CsvBuilder.build(listOf(item("Store", 129999L)))
        assertTrue(csv.contains("1299.99"))
    }

    @Test
    fun build_totalWithCents_twoDecimals() {
        val csv = CsvBuilder.build(listOf(item("Store", 550L)))
        assertTrue(csv.contains("5.50"))
    }
}
