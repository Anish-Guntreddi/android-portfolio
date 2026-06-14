# AccessCheck — Build Spec (v1)

Accessibility testing companion for Android developers: WCAG/Material checklist with pass/fail tracking per audit, contrast checker, tap-target checker, guided TalkBack walkthrough, exportable markdown report, reusable audit templates.

**Min SDK 26, compile/target SDK 35.** Package root `dev.anish.accesscheck`. Spine exists. Copy /Users/anishguntreddi/Documents/kotlin_projects/knowflow conventions. No new dependencies allowed — everything ships with the existing spine.

## Out of v1
Scanning other apps' view hierarchies, automated remediation, CI integration, PDF export.

## Domain contracts (PURE KOTLIN, tested — this is the credibility core, get the math EXACT)

```kotlin
object ContrastMath {
    fun relativeLuminance(argb: Int): Double
    fun contrastRatio(fgArgb: Int, bgArgb: Int): Double          // (Lmax+0.05)/(Lmin+0.05)
    fun verdict(ratio: Double): ContrastVerdict                   // per WCAG 2.1
}
data class ContrastVerdict(val aaNormal: Boolean, val aaLarge: Boolean, val aaaNormal: Boolean, val aaaLarge: Boolean)
// thresholds: aaNormal ≥ 4.5, aaLarge ≥ 3.0, aaaNormal ≥ 7.0, aaaLarge ≥ 4.5
```
WCAG relative luminance: c = channel/255; linear = if (c ≤ 0.03928) c/12.92 else ((c+0.055)/1.055)^2.4; L = 0.2126R + 0.7152G + 0.0722B. Alpha ignored (assume opaque).

GOLDEN FIXTURES (verbatim, tolerance ±0.01 on ratios):
1. black on white → 21.0; white on black → 21.0 (symmetry)
2. #767676 on #FFFFFF → 4.54 (passes aaNormal); #777777 on #FFFFFF → 4.48 (FAILS aaNormal, passes aaLarge) — the classic boundary pair
3. #FF0000 on #FFFFFF → 4.00; verdict: aaNormal false, aaLarge true
4. same color on itself → 1.0, all false
5. luminance: white → 1.0, black → 0.0, #808080 → 0.2159 (±0.001)

```kotlin
object TapTargetMath {
    fun pxToDp(px: Float, densityDpi: Int): Float                 // px / (dpi/160)
    fun verdict(widthDp: Float, heightDp: Float): TapTargetVerdict // MIN 48dp both axes (Material); also report 44dp WCAG pass
}
```
Fixtures: 144px @ 480dpi → 48dp exactly (pass both); 47.9×48dp → fail Material, pass WCAG44; 44×44 → fail Material, pass WCAG44; 43×48 → fail both (min axis rule).

`ReportBuilder.toMarkdown(audit: AuditSnapshot): String` — deterministic markdown: title, date, per-section checklist items with [x]/[ ]/[-] (pass/fail/na) + notes, summary counts + percentage, appended contrast/tap-target check results saved into the audit. Unit test: a small snapshot renders to an exact expected string; counts correct.

## Checklist content (data/seed/ChecklistSeed.kt — curated, hardcoded)
4 sections × 5-7 items each, real guidance (Material a11y + WCAG): Content & Labels (contentDescription, decorative null, headings, link text), Visual (contrast AA, 200% text scale, color-not-sole-indicator, focus visibility), Interaction (48dp targets, keyboard/d-pad nav, custom actions, touch-&-hold alternatives, error identification), Screen reader (TalkBack order, live regions, state announcements, custom view semantics). Each: id, section, title, oneLineRationale, wcagRef (e.g. "1.4.3").

## Room schema
- `audits`: id PK, name, appUnderTest, createdAt, templateId nullable
- `audit_items`: auditId FK CASCADE + checklistItemId composite PK, status (PASS/FAIL/NA/PENDING), note
- `templates`: id PK, name, description, itemIds (comma-joined string) — seed 3 templates: "Full audit" (all), "Quick pass" (8 high-impact), "Screen-reader focus"
- `saved_checks`: id PK, auditId FK CASCADE, type (CONTRAST/TAP_TARGET), inputsJson-ish encoded string, resultSummary — checks attached to an audit appear in its report

## UI (bottom nav: Audits | Contrast | TapTarget | Guide)
- Audits: list of audits (progress ring: answered/total); FAB → new audit (name, app under test, template picker). Audit detail: sections as collapsible headers, items with PASS/FAIL/NA segmented buttons + note field; "Export report" → ReportBuilder → write filesDir/exports/<name>.md → ACTION_SEND text/markdown via existing FileProvider.
- Contrast: two color inputs (hex fields with live color swatches + sliders for RGB), big ratio display, four verdict chips (AA/AAA × normal/large), "Attach to audit" dropdown when an audit exists.
- TapTarget: width/height dp inputs (or px + dpi inputs with converted dp shown), verdict chips (Material 48 / WCAG 44), attach-to-audit.
- Guide: static TalkBack walkthrough — ordered steps (enable TalkBack, swipe navigation, explore-by-touch, reading controls, common gestures table), each step a card; final card links to the checklist's screen-reader section.
- Seed: 1 example audit ("Sample: Settings screen", Quick pass template, 5 items answered incl. 1 FAIL with note) so the report demo works immediately.
- @Preview per screen.

## META-GATE (the portfolio hook)
The app must pass its own checklist: every interactive element ≥ 48dp, icons have contentDescriptions, theme colors pass AA (verify the chosen Material scheme programmatically in a unit test: onPrimary-vs-primary and onSurface-vs-surface of both light/dark schemes ≥ 4.5 using ContrastMath on the exact color values used in ui/theme/Theme.kt — put those hex values in a shared constants object so the test reads the real values).

## Verification gates
1. `./gradlew test` — all contrast/tap-target fixtures, ReportBuilder exact-string test, theme self-check green
2. assembleDebug clean; 3. lintDebug no errors
4. Instrumentation: DAO (audit + items insert, status update, cascade) on emulator
5. SMOKE.md: open seeded audit → answer an item → export report (share sheet) → contrast checker #777777/#FFFFFF shows 4.48 FAIL AA → tap-target 44/44 shows fail-Material/pass-WCAG.
