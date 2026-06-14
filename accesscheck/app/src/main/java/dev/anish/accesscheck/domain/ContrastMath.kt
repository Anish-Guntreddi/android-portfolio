package dev.anish.accesscheck.domain

/**
 * WCAG 2.1 contrast ratio mathematics.
 *
 * Formula sources:
 *   - Relative luminance: https://www.w3.org/TR/WCAG21/#dfn-relative-luminance
 *   - Contrast ratio:     https://www.w3.org/TR/WCAG21/#dfn-contrast-ratio
 */
object ContrastMath {

    /**
     * Computes the WCAG 2.1 relative luminance of an ARGB color.
     * Alpha channel is ignored (assumed fully opaque).
     *
     * c = channel/255; linear = if (c ≤ 0.03928) c/12.92 else ((c+0.055)/1.055)^2.4
     * L = 0.2126R + 0.7152G + 0.0722B
     */
    fun relativeLuminance(argb: Int): Double {
        val r = linearize((argb shr 16) and 0xFF)
        val g = linearize((argb shr 8) and 0xFF)
        val b = linearize(argb and 0xFF)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    /**
     * Computes the WCAG 2.1 contrast ratio between two colors.
     * Result is symmetric: contrastRatio(a, b) == contrastRatio(b, a).
     * Range: [1.0, 21.0].
     */
    fun contrastRatio(fgArgb: Int, bgArgb: Int): Double {
        val lFg = relativeLuminance(fgArgb)
        val lBg = relativeLuminance(bgArgb)
        val lMax = maxOf(lFg, lBg)
        val lMin = minOf(lFg, lBg)
        return (lMax + 0.05) / (lMin + 0.05)
    }

    /**
     * Returns pass/fail verdicts for all four WCAG 2.1 contrast criteria.
     *
     * Thresholds (WCAG 2.1 Success Criteria 1.4.3 and 1.4.6):
     *   - AA  Normal  ≥ 4.5  (SC 1.4.3, minimum)
     *   - AA  Large   ≥ 3.0  (SC 1.4.3, large text / UI components)
     *   - AAA Normal  ≥ 7.0  (SC 1.4.6, enhanced)
     *   - AAA Large   ≥ 4.5  (SC 1.4.6, enhanced large text)
     */
    fun verdict(ratio: Double): ContrastVerdict = ContrastVerdict(
        aaNormal = ratio >= 4.5,
        aaLarge = ratio >= 3.0,
        aaaNormal = ratio >= 7.0,
        aaaLarge = ratio >= 4.5,
    )

    // ── Private helpers ────────────────────────────────────────────────────────

    private fun linearize(channel: Int): Double {
        val c = channel / 255.0
        return if (c <= 0.03928) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
    }
}

/**
 * WCAG 2.1 contrast verdict for a color pair.
 *
 * @param aaNormal  true if ratio ≥ 4.5  (AA normal text / SC 1.4.3)
 * @param aaLarge   true if ratio ≥ 3.0  (AA large text / UI components)
 * @param aaaNormal true if ratio ≥ 7.0  (AAA normal text / SC 1.4.6)
 * @param aaaLarge  true if ratio ≥ 4.5  (AAA large text)
 */
data class ContrastVerdict(
    val aaNormal: Boolean,
    val aaLarge: Boolean,
    val aaaNormal: Boolean,
    val aaaLarge: Boolean,
)
