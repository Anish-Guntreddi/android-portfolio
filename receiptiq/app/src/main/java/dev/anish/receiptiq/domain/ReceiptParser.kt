package dev.anish.receiptiq.domain

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

data class ParsedReceipt(
    val merchant: String?,
    val date: LocalDate?,
    val totalCents: Long?,
)

object ReceiptParser {

    // ── Regexes ───────────────────────────────────────────────────────────────

    /** Matches currency amounts like $1,299.99 or 7.00 */
    private val AMOUNT_RE = Regex("""[$]?\d{1,3}(?:,\d{3})*\.\d{2}|[$]?\d+\.\d{2}""")

    /** Lines that indicate a grand total (but not subtotal/tax lines) */
    private val TOTAL_KEYWORD_RE = Regex(
        """(?i)\b(?:total|amount\s+due|balance\s+due)\b""",
    )
    private val SUBTOTAL_KEYWORD_RE = Regex("""(?i)\b(?:subtotal|sub-total|tax)\b""")

    private val PHONE_RE = Regex("""^\(?\d{3}\)?[-. ]?\d{3}[-. ]?\d{4}$""")

    // Date patterns (checked in priority order)
    private val DATE_MMDDYYYY = Regex("""(\d{2})/(\d{2})/(\d{4})""")
    private val DATE_MMDDYY   = Regex("""(\d{2})/(\d{2})/(\d{2})(?!\d)""")
    private val DATE_YYYYMMDD = Regex("""(\d{4})-(\d{2})-(\d{2})""")
    private val DATE_MONTHNAME = Regex(
        """(January|February|March|April|May|June|July|August|September|October|November|December|Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)\s+(\d{1,2}),?\s+(\d{4})""",
        RegexOption.IGNORE_CASE,
    )

    // ── Public API ────────────────────────────────────────────────────────────

    fun parse(ocrText: String): ParsedReceipt {
        if (ocrText.isBlank()) return ParsedReceipt(null, null, null)
        val lines = ocrText.lines()
        return ParsedReceipt(
            merchant = parseMerchant(lines),
            date = parseDate(ocrText),
            totalCents = parseTotal(lines),
        )
    }

    // ── Merchant ──────────────────────────────────────────────────────────────

    private fun parseMerchant(lines: List<String>): String? {
        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.length < 3) continue
            if (trimmed[0].isDigit()) continue
            if (PHONE_RE.matches(trimmed)) continue
            // Must contain at least one letter (reject pure-symbol garbage like "@@@")
            if (!trimmed.any { it.isLetter() }) continue
            // Skip receipt keyword lines (TOTAL / AMOUNT DUE / etc.) — not a merchant
            if (TOTAL_KEYWORD_RE.containsMatchIn(trimmed)) continue
            return trimmed
        }
        return null
    }

    // ── Date ──────────────────────────────────────────────────────────────────

    private fun parseDate(text: String): LocalDate? {
        // 1. MM/DD/YYYY
        for (match in DATE_MMDDYYYY.findAll(text)) {
            val (mm, dd, yyyy) = match.destructured
            tryParseDate("$yyyy-$mm-$dd")?.let { return it }
        }
        // 2. MM/DD/YY → 20YY
        for (match in DATE_MMDDYY.findAll(text)) {
            val (mm, dd, yy) = match.destructured
            tryParseDate("20$yy-$mm-$dd")?.let { return it }
        }
        // 3. YYYY-MM-DD
        for (match in DATE_YYYYMMDD.findAll(text)) {
            val (yyyy, mm, dd) = match.destructured
            tryParseDate("$yyyy-$mm-$dd")?.let { return it }
        }
        // 4. Month name D, YYYY
        for (match in DATE_MONTHNAME.findAll(text)) {
            val (monthStr, day, year) = match.destructured
            val paddedDay = day.padStart(2, '0')
            val monthNum = monthNameToNumber(monthStr) ?: continue
            tryParseDate("$year-$monthNum-$paddedDay")?.let { return it }
        }
        return null
    }

    private fun tryParseDate(isoStr: String): LocalDate? = try {
        LocalDate.parse(isoStr, DateTimeFormatter.ISO_LOCAL_DATE)
    } catch (_: DateTimeParseException) {
        null
    }

    private fun monthNameToNumber(name: String): String? = when (name.lowercase(Locale.ROOT).take(3)) {
        "jan" -> "01"
        "feb" -> "02"
        "mar" -> "03"
        "apr" -> "04"
        "may" -> "05"
        "jun" -> "06"
        "jul" -> "07"
        "aug" -> "08"
        "sep" -> "09"
        "oct" -> "10"
        "nov" -> "11"
        "dec" -> "12"
        else  -> null
    }

    // ── Total ─────────────────────────────────────────────────────────────────

    private fun parseTotal(lines: List<String>): Long? {
        // Priority 1: last line with total/amount-due/balance-due keyword that has no subtotal/tax
        var lastTotalCents: Long? = null
        for (line in lines) {
            if (TOTAL_KEYWORD_RE.containsMatchIn(line) && !SUBTOTAL_KEYWORD_RE.containsMatchIn(line)) {
                val amount = largestAmountOnLine(line)
                if (amount != null) lastTotalCents = amount
            }
        }
        if (lastTotalCents != null) return lastTotalCents

        // Priority 2: maximum amount in entire document
        var maxCents: Long? = null
        for (line in lines) {
            val amount = largestAmountOnLine(line)
            if (amount != null && (maxCents == null || amount > maxCents)) {
                maxCents = amount
            }
        }
        return maxCents
    }

    private fun largestAmountOnLine(line: String): Long? {
        val amounts = AMOUNT_RE.findAll(line)
            .map { parseCents(it.value) }
            .filterNotNull()
            .toList()
        return amounts.maxOrNull()
    }

    private fun parseCents(raw: String): Long? {
        val cleaned = raw.trimStart('$').replace(",", "")
        return try {
            (cleaned.toDouble() * 100).toLong()
        } catch (_: NumberFormatException) {
            null
        }
    }
}
