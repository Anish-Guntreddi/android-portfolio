package dev.anish.accesscheck.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Golden-fixture unit tests for [ContrastMath].
 *
 * Tolerance: ratios ±0.01, luminance ±0.001.
 */
class ContrastMathTest {

    private fun assertRatioEquals(expected: Double, actual: Double) {
        assertEquals(expected, actual, 0.01)
    }

    private fun assertLuminanceEquals(expected: Double, actual: Double) {
        assertEquals(expected, actual, 0.001)
    }

    // ── Luminance fixtures ────────────────────────────────────────────────────

    @Test
    fun `white luminance is 1_0`() {
        assertLuminanceEquals(1.0, ContrastMath.relativeLuminance(0xFFFFFFFF.toInt()))
    }

    @Test
    fun `black luminance is 0_0`() {
        assertLuminanceEquals(0.0, ContrastMath.relativeLuminance(0xFF000000.toInt()))
    }

    @Test
    fun `808080 luminance is 0_2159`() {
        assertLuminanceEquals(0.2159, ContrastMath.relativeLuminance(0xFF808080.toInt()))
    }

    // ── Contrast ratio fixtures ───────────────────────────────────────────────

    @Test
    fun `black on white is 21_0`() {
        assertRatioEquals(21.0, ContrastMath.contrastRatio(0xFF000000.toInt(), 0xFFFFFFFF.toInt()))
    }

    @Test
    fun `white on black is 21_0 symmetry`() {
        assertRatioEquals(21.0, ContrastMath.contrastRatio(0xFFFFFFFF.toInt(), 0xFF000000.toInt()))
    }

    @Test
    fun `767676 on white is 4_54 passes aaNormal`() {
        val ratio = ContrastMath.contrastRatio(0xFF767676.toInt(), 0xFFFFFFFF.toInt())
        assertRatioEquals(4.54, ratio)
        val v = ContrastMath.verdict(ratio)
        assertTrue("aaNormal should pass at 4.54", v.aaNormal)
    }

    @Test
    fun `777777 on white is 4_48 fails aaNormal passes aaLarge`() {
        val ratio = ContrastMath.contrastRatio(0xFF777777.toInt(), 0xFFFFFFFF.toInt())
        assertRatioEquals(4.48, ratio)
        val v = ContrastMath.verdict(ratio)
        assertFalse("aaNormal should fail at 4.48", v.aaNormal)
        assertTrue("aaLarge should pass at 4.48", v.aaLarge)
    }

    @Test
    fun `red FF0000 on white is 4_00`() {
        val ratio = ContrastMath.contrastRatio(0xFFFF0000.toInt(), 0xFFFFFFFF.toInt())
        assertRatioEquals(4.00, ratio)
        val v = ContrastMath.verdict(ratio)
        assertFalse("aaNormal should fail at 4.00", v.aaNormal)
        assertTrue("aaLarge should pass at 4.00", v.aaLarge)
    }

    @Test
    fun `same color on itself is 1_0 all false`() {
        val ratio = ContrastMath.contrastRatio(0xFF4355B9.toInt(), 0xFF4355B9.toInt())
        assertRatioEquals(1.0, ratio)
        val v = ContrastMath.verdict(ratio)
        assertFalse(v.aaNormal)
        assertFalse(v.aaLarge)
        assertFalse(v.aaaNormal)
        assertFalse(v.aaaLarge)
    }

    // ── Verdict thresholds ────────────────────────────────────────────────────

    @Test
    fun `verdict at exactly 4_5 passes aaNormal and aaLarge`() {
        val v = ContrastMath.verdict(4.5)
        assertTrue(v.aaNormal)
        assertTrue(v.aaLarge)
        assertFalse(v.aaaNormal)
        assertTrue(v.aaaLarge)
    }

    @Test
    fun `verdict at 7_0 passes all criteria`() {
        val v = ContrastMath.verdict(7.0)
        assertTrue(v.aaNormal)
        assertTrue(v.aaLarge)
        assertTrue(v.aaaNormal)
        assertTrue(v.aaaLarge)
    }

    @Test
    fun `verdict at 3_0 passes only aaLarge`() {
        val v = ContrastMath.verdict(3.0)
        assertFalse(v.aaNormal)
        assertTrue(v.aaLarge)
        assertFalse(v.aaaNormal)
        assertFalse(v.aaaLarge)
    }

    @Test
    fun `contrastRatio is symmetric`() {
        val fg = 0xFF4355B9.toInt()
        val bg = 0xFFFFFFFF.toInt()
        assertEquals(
            ContrastMath.contrastRatio(fg, bg),
            ContrastMath.contrastRatio(bg, fg),
            0.0001,
        )
    }
}
