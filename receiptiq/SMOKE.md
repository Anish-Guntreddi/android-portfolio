# ReceiptIQ — Emulator Smoke Test

Fresh install: `./gradlew installDebug`. API 26+ emulator/device.
For the gallery path on an emulator, push a receipt image first:
`adb push sample-receipt.png /sdcard/Pictures/` (a generator lives in this repo's history; any clear, high-contrast receipt photo works).

## 1. First launch & seed
- [ ] Launches to Expenses without crashing; month header (current month) with seeded, date-grouped entries and category labels

## 2. Capture → OCR → Review (gallery path, emulator-friendly)
- [ ] Capture tab → camera permission prompt (grant or deny — gallery must work either way)
- [ ] "From gallery" → photo picker → select receipt image
- [ ] Review screen appears with OCR-prefilled merchant / date / total — for the sample TRADER JOE'S receipt: merchant `TRADER JOE'S`, date `2026-06-10`, total `11.60` (NOT the 10.73 subtotal)
- [ ] Fields are editable; category selectable; Save returns to the app

## 3. List & stats reflect the save
- [ ] Expenses list shows the new entry under its date
- [ ] Stats month total includes it; category bar updates; budget banner appears if ≥80% of budget

## 4. CSV export
- [ ] Expenses overflow → Export CSV → share sheet with `expenses-<yyyy-MM>.csv`

## 5. Camera path (physical device recommended)
- [ ] "Take photo" captures and routes into the same Review flow

## 6. Dark mode
- [ ] `adb shell "cmd uimode night yes"` → legible, no crash; restore

Result log:

**2026-06-12 — PASS (automated subset) — Pixel_7_API_34 emulator (headless)**
Verified via adb/uiautomator: launch + seeded grouped list ✓; camera permission grant ✓; camera
preview screen renders (shutter + gallery) ✓; photo picker → ML Kit OCR on synthetic receipt →
review prefilled EXACTLY per parser fixtures (TRADER JOE'S / 2026-06-10 / 11.60, subtotal trap
avoided) ✓; save → entry in list under Wed Jun 10 ✓; stats total $210.01/$500.00 includes the
capture, category bars render ✓. Instrumentation: 5/5 DAO tests. Not exercised: physical-camera
shutter (needs device), CSV share sheet (covered by CsvBuilder unit tests + same share code path
as siblings), swipe-delete/undo.
