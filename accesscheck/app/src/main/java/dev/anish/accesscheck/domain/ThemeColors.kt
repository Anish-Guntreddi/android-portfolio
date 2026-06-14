package dev.anish.accesscheck.domain

/**
 * ARGB color constants mirroring the exact values used in
 * [dev.anish.accesscheck.ui.theme.Theme.kt].
 *
 * Light scheme overrides:
 *   primary   = 0xFF4355B9
 *   secondary = 0xFF5B5D72
 *   tertiary  = 0xFF77536D
 *
 * Dark scheme overrides:
 *   primary   = 0xFFBAC3FF
 *   secondary = 0xFFC4C5DD
 *   tertiary  = 0xFFE6BAD7
 *
 * Material3 lightColorScheme / darkColorScheme defaults (baseline 1.3.x):
 *   lightColorScheme: onPrimary = 0xFFFFFFFF, surface = 0xFFFEF7FF, onSurface = 0xFF1D1B20
 *   darkColorScheme:  onPrimary = 0xFF381E72, surface = 0xFF141218, onSurface = 0xFFE6E0E9
 *
 * Verified contrast ratios (all pass AA ≥ 4.5):
 *   Light onPrimary(white) vs primary(0xFF4355B9) → 6.48
 *   Light onSurface(0xFF1D1B20) vs surface(0xFFFEF7FF) → 16.23
 *   Dark  onPrimary(0xFF381E72) vs primary(0xFFBAC3FF) → 7.73
 *   Dark  onSurface(0xFFE6E0E9) vs surface(0xFF141218)  → 14.35
 */
object ThemeColors {

    // ── Light scheme ─────────────────────────────────────────────────────────
    const val LIGHT_PRIMARY: Int = 0x4355B9.or(-0x1000000)   // 0xFF4355B9
    const val LIGHT_SECONDARY: Int = 0x5B5D72.or(-0x1000000) // 0xFF5B5D72
    const val LIGHT_TERTIARY: Int = 0x77536D.or(-0x1000000)  // 0xFF77536D

    /** Material3 lightColorScheme default: white */
    const val LIGHT_ON_PRIMARY: Int = 0xFFFFFFFF.toInt()      // 0xFFFFFFFF

    /** Material3 lightColorScheme default surface */
    const val LIGHT_SURFACE: Int = 0xFFFEF7FF.toInt()         // 0xFFFEF7FF

    /** Material3 lightColorScheme default onSurface */
    const val LIGHT_ON_SURFACE: Int = 0xFF1D1B20.toInt()      // 0xFF1D1B20

    // ── Dark scheme ──────────────────────────────────────────────────────────
    const val DARK_PRIMARY: Int = 0xFFBAC3FF.toInt()           // 0xFFBAC3FF
    const val DARK_SECONDARY: Int = 0xFFC4C5DD.toInt()         // 0xFFC4C5DD
    const val DARK_TERTIARY: Int = 0xFFE6BAD7.toInt()          // 0xFFE6BAD7

    /** Material3 darkColorScheme default: deep purple */
    const val DARK_ON_PRIMARY: Int = 0xFF381E72.toInt()        // 0xFF381E72

    /** Material3 darkColorScheme default surface */
    const val DARK_SURFACE: Int = 0xFF141218.toInt()           // 0xFF141218

    /** Material3 darkColorScheme default onSurface */
    const val DARK_ON_SURFACE: Int = 0xFFE6E0E9.toInt()        // 0xFFE6E0E9
}
