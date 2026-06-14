package dev.anish.accesscheck.domain

/**
 * Tap-target size math per Material Design 3 and WCAG 2.5.5.
 *
 * Material minimum: 48 × 48 dp (both axes).
 * WCAG 2.5.5 (AAA) minimum: 44 × 44 dp.
 *
 * The minimum-axis rule is applied: a target fails if either dimension is below
 * the threshold.
 */
object TapTargetMath {

    /**
     * Converts pixels to dp using the device density.
     *
     * @param px         dimension in physical pixels
     * @param densityDpi device screen density in dots-per-inch
     * @return dimension in density-independent pixels
     */
    fun pxToDp(px: Float, densityDpi: Int): Float =
        px / (densityDpi / 160f)

    /**
     * Returns pass/fail verdicts for a tap target with the given dimensions.
     *
     * Min-axis rule: BOTH width AND height must meet the threshold.
     *
     * @param widthDp  target width in dp
     * @param heightDp target height in dp
     */
    fun verdict(widthDp: Float, heightDp: Float): TapTargetVerdict = TapTargetVerdict(
        passMaterial = widthDp >= 48f && heightDp >= 48f,
        passWcag44 = widthDp >= 44f && heightDp >= 44f,
    )
}

/**
 * Tap-target size verdict.
 *
 * @param passMaterial true if both axes ≥ 48 dp (Material Design 3 minimum)
 * @param passWcag44   true if both axes ≥ 44 dp (WCAG 2.5.5 AAA)
 */
data class TapTargetVerdict(
    val passMaterial: Boolean,
    val passWcag44: Boolean,
)
