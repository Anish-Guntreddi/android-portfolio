package dev.anish.receiptiq.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class ReceiptParserTest {

    // ── Fixture 1: standard receipt ──────────────────────────────────────────
    @Test
    fun fixture1_standardReceipt() {
        val text = "TRADER JOE'S\n123 Main St\n01/15/2026\nMILK 3.49\nBREAD 2.99\nSUBTOTAL 6.48\nTAX 0.52\nTOTAL 7.00"
        val result = ReceiptParser.parse(text)
        assertEquals("TRADER JOE'S", result.merchant)
        assertEquals(LocalDate.of(2026, 1, 15), result.date)
        assertEquals(700L, result.totalCents)
    }

    // ── Fixture 2: SUBTOTAL-only trap → max fallback ─────────────────────────
    @Test
    fun fixture2_subtotalOnlyTrap() {
        val text = "CORNER CAFE\nSUBTOTAL 10.00\nTAX 0.80\n10.80"
        val result = ReceiptParser.parse(text)
        assertEquals("CORNER CAFE", result.merchant)
        // No TOTAL keyword line → max fallback = 10.80 → 1080 cents
        assertEquals(1080L, result.totalCents)
    }

    // ── Fixture 3: phone line skipped, ISO date, AMOUNT DUE ─────────────────
    @Test
    fun fixture3_phoneSkippedIsoDate() {
        val text = "WALGREENS\n555-867-5309\n2026-03-02\nAMOUNT DUE \$23.45"
        val result = ReceiptParser.parse(text)
        assertEquals("WALGREENS", result.merchant)
        assertEquals(LocalDate.of(2026, 3, 2), result.date)
        assertEquals(2345L, result.totalCents)
    }

    // ── Fixture 4: thousands separator + month-name date ────────────────────
    @Test
    fun fixture4_thousandsSeparatorAndMonthName() {
        val text = "BEST BUY\nTOTAL \$1,299.99\nMar 2, 2026"
        val result = ReceiptParser.parse(text)
        assertEquals(129999L, result.totalCents)
        assertEquals(LocalDate.of(2026, 3, 2), result.date)
    }

    // ── Fixture 5: two TOTAL lines → last wins ───────────────────────────────
    @Test
    fun fixture5_twoTotalLinesLastWins() {
        val text = "TARGET\nTOTAL 50.00\n...\nTOTAL 45.00"
        val result = ReceiptParser.parse(text)
        assertEquals(4500L, result.totalCents)
    }

    // ── Fixture 6: garbage input → all nulls ────────────────────────────────
    @Test
    fun fixture6a_emptyString() {
        val result = ReceiptParser.parse("")
        assertNull(result.merchant)
        assertNull(result.date)
        assertNull(result.totalCents)
    }

    @Test
    fun fixture6b_garbageString() {
        val result = ReceiptParser.parse("@@@\n###")
        assertNull(result.merchant)
        assertNull(result.date)
        assertNull(result.totalCents)
    }

    // ── Fixture 7: 2-digit year, digit-start merchant → null ────────────────
    @Test
    fun fixture7_twoDigitYear_digitMerchant() {
        val text = "7-ELEVEN\n01/05/26\nTOTAL 5.00"
        val result = ReceiptParser.parse(text)
        // "7-ELEVEN" starts with a digit → merchant skipped → null
        assertNull(result.merchant)
        assertEquals(LocalDate.of(2026, 1, 5), result.date)
        assertEquals(500L, result.totalCents)
    }
}
