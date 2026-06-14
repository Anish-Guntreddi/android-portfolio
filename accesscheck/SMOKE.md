# AccessCheck — Emulator Smoke Test

Fresh install: `./gradlew installDebug`. API 26+ emulator/device.

## 1. First launch & seed
- [ ] Launches to Audits; seeded "Sample: Settings screen" audit shows progress **5 / 8**

## 2. Audit detail
- [ ] Items grouped by section with WCAG ref chips and PASS/FAIL/NA segmented buttons
- [ ] Answer a PENDING item → progress count updates on the list screen
- [ ] Add a note to an item → persists after navigating away and back

## 3. Report export
- [ ] "Export report" → share sheet with `<name>.md`; report contains [x]/[ ]/[-] items, notes, summary counts, attached checks

## 4. Contrast checker
- [ ] Defaults #777777 / #FFFFFF show ratio **4.48:1**, AA Normal FAIL, AA Large PASS
- [ ] Change foreground to #767676 → **4.54:1**, AA Normal PASS (the WCAG boundary pair)
- [ ] Attach to audit → appears in the audit's attached checks + report

## 5. Tap target checker
- [ ] 48×48 dp → pass Material + WCAG; 44×44 → fail Material, pass WCAG; 43×48 → fail both (min-axis)
- [ ] px+dpi mode: 144px @ 480dpi → 48dp

## 6. Guide
- [ ] TalkBack walkthrough renders all step cards and the gestures table

## 7. Meta-gate
- [ ] The app passes its own Quick pass checklist (icons labeled, ≥48dp targets, AA theme — theme contrast proven in unit tests)

Result log:

**2026-06-12 — PASS (automated subset) — Pixel_7_API_34 emulator (headless)**
Verified via adb/uiautomator: launch + seeded audit at 5/8 ✓ (after fixing a list-progress Flow
bug found in this smoke — see below); detail sections with WCAG chips + segmented buttons ✓;
contrast defaults show 4.48:1 with verdict chips ✓; tap-target dp/px+dpi modes render with both
standards ✓; report export share sheet with Sample__Settings_screen.md ✓. Instrumentation: 5/5
DAO tests. Not exercised: note persistence round-trip, attach-to-audit write path (covered by
DAO tests), guide content review.
Smoke-found defect (fixed): audits list showed 0/0 — the ViewModel read .value of a
just-created stateIn Flow (always null). Replaced with a @Transaction @Relation DAO query
(observeAllWithItems) and a plain three-way combine.
