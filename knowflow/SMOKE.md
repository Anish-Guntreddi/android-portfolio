# KnowFlow — Emulator Smoke Test

Run on any API 26+ emulator/device. Fresh install (`adb uninstall dev.anish.knowflow` first if needed), then `./gradlew installDebug`.

Each step has a single observable pass condition. Stop at the first failure.

## 1. First launch & seed data
- [ ] App launches to the note list without crashing
- [ ] 4 seed notes are visible (Welcome to KnowFlow, Markdown Tips, Project Ideas, Reading List)
- [ ] At least one note shows a filled favorite star
- [ ] Tag chips (`guide`, `ideas`) appear in the filter row

## 2. Create linked notes
- [ ] FAB → editor opens; type title `Smoke Test Note`, tags `smoke`, body containing `Links to [[Markdown Tips]] and [[Brand New Note]]`
- [ ] Save returns to list; `Smoke Test Note` appears

## 3. Markdown render + wiki-links
- [ ] Open `Smoke Test Note` → body renders with `Markdown Tips` and `Brand New Note` as colored tappable links
- [ ] Tap `Markdown Tips` → navigates to that note's detail
- [ ] Back → tap `Brand New Note` → "Create" dialog appears → confirm → editor opens prefilled with title `Brand New Note` → save

## 4. Backlinks
- [ ] Open `Markdown Tips` → Backlinks section lists `Welcome to KnowFlow`, `Project Ideas`, and `Smoke Test Note`
- [ ] Tap a backlink → navigates to that note

## 5. Search (FTS)
- [ ] In list search field, type a distinctive word from a seed note's body → that note appears, unrelated notes do not
- [ ] Clear search → all notes return

## 6. Tags & favorites
- [ ] Tap tag chip `smoke` → only `Smoke Test Note` shown; tap All → reset
- [ ] Toggle favorite star on `Smoke Test Note`; enable favorites filter (app bar star) → it appears there

## 7. Export / Import
- [ ] Overflow → Export notes → share sheet appears with a zip
- [ ] Overflow → Import notes → pick the exported zip → snackbar reports imported count ≥ number of notes
- [ ] Imported duplicates appear in the list (new ids — expected v1 behavior)

## 8. Dark mode
- [ ] `adb shell "cmd uimode night yes"` → app re-renders with dark theme, text legible
- [ ] `adb shell "cmd uimode night no"` → restores light

Result: PASS / FAIL — date, emulator, notes:

**2026-06-12 — PASS (automated subset) — Pixel_7_API_34 emulator (headless)**
Verified via adb/uiautomator: cold launch + 4 seed notes + tag counts (§1), detail render with
inline code/code block/tappable wiki-links + backlinks list of 3 notes (§3–4), FTS search
"emphasis" → exactly Markdown Tips (§5), export share sheet with knowflow-export-*.zip (§7),
dark mode toggle both directions without crash, dark screenshot legible (§8).
Not exercised by automation (manual follow-up): §2 create-note typing flow, §6 favorites
filter, §7 import picker. Import logic covered by MarkdownExport round-trip unit tests.
