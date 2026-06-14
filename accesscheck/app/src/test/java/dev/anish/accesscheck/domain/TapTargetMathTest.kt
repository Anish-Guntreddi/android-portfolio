package dev.anish.accesscheck.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Golden-fixture unit tests for [TapTargetMath].
 */
class TapTargetMathTest {

    // ── pxToDp conversion ─────────────────────────────────────────────────────

    @Test
    fun `144px at 480dpi converts to exactly 48dp`() {
        assertEquals(48f, TapTargetMath.pxToDp(144f, 480), 0.01f)
    }

    @Test
    fun `48px at 160dpi is 48dp`() {
        assertEquals(48f, TapTargetMath.pxToDp(48f, 160), 0.01f)
    }

    @Test
    fun `96px at 320dpi is 48dp`() {
        assertEquals(48f, TapTargetMath.pxToDp(96f, 320), 0.01f)
    }

    // ── Verdict fixtures ──────────────────────────────────────────────────────

    @Test
    fun `48x48dp passes both Material and WCAG44`() {
        val v = TapTargetMath.verdict(48f, 48f)
        assertTrue("Should pass Material at 48x48", v.passMaterial)
        assertTrue("Should pass WCAG44 at 48x48", v.passWcag44)
    }

    @Test
    fun `144px at 480dpi passes both Material and WCAG44`() {
        val dp = TapTargetMath.pxToDp(144f, 480)
        val v = TapTargetMath.verdict(dp, dp)
        assertTrue(v.passMaterial)
        assertTrue(v.passWcag44)
    }

    @Test
    fun `47_9x48dp fails Material passes WCAG44`() {
        val v = TapTargetMath.verdict(47.9f, 48f)
        assertFalse("47.9dp fails Material (min 48)", v.passMaterial)
        assertTrue("47.9dp passes WCAG44 (min 44)", v.passWcag44)
    }

    @Test
    fun `44x44dp fails Material passes WCAG44`() {
        val v = TapTargetMath.verdict(44f, 44f)
        assertFalse("44dp fails Material (min 48)", v.passMaterial)
        assertTrue("44dp passes WCAG44 (min 44)", v.passWcag44)
    }

    @Test
    fun `43x48dp fails both due to min-axis rule`() {
        val v = TapTargetMath.verdict(43f, 48f)
        assertFalse("43dp fails Material (min axis is 43)", v.passMaterial)
        assertFalse("43dp fails WCAG44 (min axis is 43 < 44)", v.passWcag44)
    }

    @Test
    fun `48x43dp fails both due to min-axis rule on height`() {
        val v = TapTargetMath.verdict(48f, 43f)
        assertFalse(v.passMaterial)
        assertFalse(v.passWcag44)
    }

    @Test
    fun `100x100dp passes both`() {
        val v = TapTargetMath.verdict(100f, 100f)
        assertTrue(v.passMaterial)
        assertTrue(v.passWcag44)
    }
}
