# ReceiptIQ — Build Spec (v1)

OCR expense tracker: photograph (or pick from gallery) a receipt → ML Kit on-device OCR → parse merchant/date/total → review & correct → save categorized expense → monthly charts, budget alert, CSV export.

**Min SDK 26, compile/target SDK 35.** Package root `dev.anish.receiptiq`. Spine exists (same as sibling projects). Conventions: copy /Users/anishguntreddi/Documents/kotlin_projects/knowflow patterns (stateless content + route composables, @HiltViewModel + StateFlow, strict ui/domain/data layering).

## Out of v1
Line items, cloud OCR, bank sync, multi-currency (assume USD), recurring expenses.

## REQUIRED build changes (the only allowed ones) — add to gradle/libs.versions.toml + app/build.gradle.kts:
- CameraX 1.4.1: androidx.camera:camera-core, camera-camera2, camera-lifecycle, camera-view
- ML Kit: com.google.mlkit:text-recognition:16.0.1
- Manifest: CAMERA permission + `<uses-feature android:name="android.hardware.camera" android:required="false"/>`

## Parser contract (domain/ReceiptParser.kt — PURE KOTLIN, tested on fixture strings, never on images)

```kotlin
data class ParsedReceipt(val merchant: String?, val date: LocalDate?, val totalCents: Long?)
object ReceiptParser { fun parse(ocrText: String): ParsedReceipt }
```

- **Total**: currency tokens = regex over `$?\d{1,3}(,\d{3})*\.\d{2}` or `$?\d+\.\d{2}`. Priority 1: lines containing TOTAL / AMOUNT DUE / BALANCE DUE (case-insensitive) but NOT SUBTOTAL / SUB-TOTAL / TAX — take the LAST such line's amount. Priority 2 (no keyword line): the maximum amount in the document. Store cents (Long).
- **Date**: first match of, in order: `MM/DD/YYYY`, `MM/DD/YY` (YY→20YY), `YYYY-MM-DD`, `MonthName D, YYYY` (e.g. "Jan 5, 2026", full or 3-letter month). Validate with java.time (reject 13/45/2026 → keep searching).
- **Merchant**: first line, scanning top-down, that is non-blank, has ≥ 3 chars, does not start with a digit, and is not phone-like (`\(?\d{3}\)?[-. ]?\d{3}[-. ]?\d{4}`). Preserve original casing.
- All three fields independent: any may be null; UI requires user confirmation anyway.

GOLDEN FIXTURES (verbatim unit tests; build the multiline strings exactly):
1. `"TRADER JOE'S\n123 Main St\n01/15/2026\nMILK 3.49\nBREAD 2.99\nSUBTOTAL 6.48\nTAX 0.52\nTOTAL 7.00"` → merchant "TRADER JOE'S", date 2026-01-15, total 700
2. SUBTOTAL-only trap: `"CORNER CAFE\nSUBTOTAL 10.00\nTAX 0.80\n10.80"` → total 1080 (max fallback since no TOTAL keyword line), merchant "CORNER CAFE"
3. `"WALGREENS\n555-867-5309\n2026-03-02\nAMOUNT DUE $23.45"` → merchant "WALGREENS" (phone line skipped), date 2026-03-02, total 2345
4. Thousands: `"BEST BUY\nTOTAL $1,299.99\nMar 2, 2026"` → total 129999, date 2026-03-02
5. Two TOTAL lines (rewards receipts): `"TARGET\nTOTAL 50.00\n...\nTOTAL 45.00"` → total 4500 (LAST total line)
6. Garbage: `""` and `"@@@\n###"` → all nulls
7. 2-digit year: `"7-ELEVEN\n01/05/26\nTOTAL 5.00"` → date 2026-01-05 (merchant: "7-ELEVEN" starts with digit → skipped; merchant null is acceptable — assert null)

## Budget/chart math (domain/ExpenseMath.kt, tested)
- `monthlyTotals(expenses, yearMonth): Map<Category, Long>` and `monthTotalCents`
- `budgetStatus(monthTotalCents, budgetCents): BudgetStatus { UNDER, NEAR (≥80%), OVER }`; budget 0/unset → UNDER always
- Tests: empty month, 79/80/100/101% boundaries, category grouping.

## Room schema
- `expenses`: id PK, merchant, dateEpochDay, totalCents, category (enum string: GROCERIES, DINING, TRANSPORT, HEALTH, SHOPPING, OTHER), note nullable, receiptImagePath nullable, createdAt
- `settings`: single-row (id=1) monthlyBudgetCents
- DAOs: expenses by month (Flow), insert/update/delete, totals; budget get/set.

## data/ocr
- `OcrService`: suspend fun recognize(context, uri): String — wraps ML Kit TextRecognition, awaits with suspendCancellableCoroutine or kotlinx-coroutines-play-services if already available (do NOT add new deps for this; hand-roll the await).

## UI (Material 3, bottom nav: Expenses | Capture | Stats)
- Capture: CameraX PreviewView in AndroidView + shutter FAB → temp file → OCR → ReviewScreen. Also a "From gallery" button using ActivityResultContracts.PickVisualMedia (no permission needed) → same OCR path. Runtime CAMERA permission via rememberLauncherForActivityResult; denial keeps gallery path usable.
- Review: editable merchant/date(total fields prefilled from parser (date via DatePickerDialog, total as decimal string validated to cents), category dropdown, save → Expenses.
- Expenses: month selector (chevrons ± month), list grouped by date, swipe-to-delete with undo snackbar, FAB → Capture. CSV export in overflow: writes `expenses-<yyyy-MM>.csv` (header + rows, totals in dollars with 2 decimals) to filesDir/exports, ACTION_SEND share via existing FileProvider.
- Stats: current-month total + per-category horizontal bars (Canvas), budget editor field, banner when NEAR (amber) / OVER (red).
- Seed on first run: 8 expenses across current + previous month, varied categories; budget $500.
- @Preview per screen on stateless content.

## Verification gates
1. `./gradlew test` — all parser fixtures + budget math green
2. `./gradlew assembleDebug` clean; 3. `./gradlew lintDebug` no errors
4. Instrumentation: DAO month-query + budget upsert tests on emulator
5. SMOKE.md: gallery-import a sample receipt image (adb push) → OCR → review prefilled → save → appears in list → stats update. Camera path documented for physical device.

CSV export correctness counts as gate 1 material: unit-test the CSV line builder (escaping commas/quotes in merchant).
