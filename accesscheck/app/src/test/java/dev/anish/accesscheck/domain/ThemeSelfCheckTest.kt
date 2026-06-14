package dev.anish.accesscheck.domain

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * META-GATE: the app must pass its own accessibility audit.
 *
 * Verifies that all theme color pairs meet WCAG AA contrast (≥ 4.5:1) in
 * both light and dark schemes, using the exact ARGB values from
 * [ThemeColors] (which mirrors [dev.anish.accesscheck.ui.theme.Theme.kt]).
 *
 * Pairs checked:
 *   Light: onPrimary (0xFFFFFFFF) vs primary (0xFF4355B9)
 *   Light: onSurface (0xFF1D1B20) vs surface (0xFFFEF7FF)
 *   Dark:  onPrimary (0xFF381E72) vs primary (0xFFBAC3FF)
 *   Dark:  onSurface (0xFFE6E0E9) vs surface (0xFF141218)
 */
class ThemeSelfCheckTest {

    @Test
    fun `light scheme onPrimary vs primary passes AA`() {
        val ratio = ContrastMath.contrastRatio(ThemeColors.LIGHT_ON_PRIMARY, ThemeColors.LIGHT_PRIMARY)
        assertTrue(
            "Light onPrimary/primary ratio was $ratio — expected ≥ 4.5 (AA). Fix Theme.kt.",
            ratio >= 4.5,
        )
    }

    @Test
    fun `light scheme onSurface vs surface passes AA`() {
        val ratio = ContrastMath.contrastRatio(ThemeColors.LIGHT_ON_SURFACE, ThemeColors.LIGHT_SURFACE)
        assertTrue(
            "Light onSurface/surface ratio was $ratio — expected ≥ 4.5 (AA).",
            ratio >= 4.5,
        )
    }

    @Test
    fun `dark scheme onPrimary vs primary passes AA`() {
        val ratio = ContrastMath.contrastRatio(ThemeColors.DARK_ON_PRIMARY, ThemeColors.DARK_PRIMARY)
        assertTrue(
            "Dark onPrimary/primary ratio was $ratio — expected ≥ 4.5 (AA). Fix Theme.kt.",
            ratio >= 4.5,
        )
    }

    @Test
    fun `dark scheme onSurface vs surface passes AA`() {
        val ratio = ContrastMath.contrastRatio(ThemeColors.DARK_ON_SURFACE, ThemeColors.DARK_SURFACE)
        assertTrue(
            "Dark onSurface/surface ratio was $ratio — expected ≥ 4.5 (AA).",
            ratio >= 4.5,
        )
    }
}
