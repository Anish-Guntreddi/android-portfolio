package dev.anish.receiptiq.domain

import java.time.LocalDate

object CsvBuilder {

    private const val HEADER = "date,merchant,category,total,note"

    /**
     * Builds an RFC4180-compliant CSV string from the given expenses.
     * Fields containing comma, double-quote, or newline are quoted;
     * embedded double-quotes are doubled.
     * Totals are formatted as dollars with 2 decimal places.
     */
    fun build(expenses: List<ExpenseItem>): String {
        val sb = StringBuilder()
        sb.appendLine(HEADER)
        for (e in expenses) {
            val date     = LocalDate.ofEpochDay(e.dateEpochDay).toString()   // yyyy-MM-dd
            val merchant = escape(e.merchant)
            val category = e.category.name
            val total    = "%.2f".format(e.totalCents / 100.0)
            val note     = escape(e.note ?: "")
            sb.appendLine("$date,$merchant,$category,$total,$note")
        }
        return sb.toString().trimEnd('\n', '\r')
    }

    /** RFC4180 field escaping. */
    private fun escape(field: String): String {
        return if (field.contains(',') || field.contains('"') || field.contains('\n') || field.contains('\r')) {
            '"' + field.replace("\"", "\"\"") + '"'
        } else {
            field
        }
    }
}
