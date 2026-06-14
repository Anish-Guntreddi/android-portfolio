# MacroLens — Build Spec (v1)

Barcode nutrition scanner: ML Kit barcode scan (or manual barcode entry) → Open Food Facts lookup → cache → log servings to meals → macro dashboard vs goals → saved foods → weekly trends.

**Min SDK 26, compile/target SDK 35.** Package root `dev.anish.macrolens`. Spine exists. Copy /Users/anishguntreddi/Documents/kotlin_projects/knowflow conventions.

## Out of v1
Photo portion estimation, recipes, paid DBs, social, micronutrients beyond the big 4.

## REQUIRED build changes (the only allowed ones):
- CameraX 1.4.1 (core, camera2, lifecycle, view) + com.google.mlkit:barcode-scanning:17.3.0
- Retrofit 2.11.0 + com.squareup.retrofit2:converter-gson + com.google.code.gson:gson 2.11.0 (Gson keeps it simple — no kotlin-serialization plugin changes)
- okhttp 4.12.0 (BOM not needed; retrofit pulls it — only add explicitly if needed)
- Manifest: INTERNET + CAMERA permissions, camera uses-feature required=false

## API (data/api)
Open Food Facts v2, no key: `GET https://world.openfoodfacts.org/api/v2/product/{barcode}?fields=product_name,brands,nutriments,serving_quantity`
DTOs (Gson): product_name, brands, serving_quantity (Double?, grams), nutriments map fields: `energy-kcal_100g`, `proteins_100g`, `carbohydrates_100g`, `fat_100g` (all Double?, use @SerializedName). status field == 1 means found.
`FoodRemoteSource.fetch(barcode): RemoteFood?` — null on status!=1 / HTTP error / missing name. UNIT TEST the DTO→domain mapping with a hardcoded JSON string parsed via Gson (no network in tests). Include the real Nutella barcode JSON shape as fixture: product_name "Nutella", nutriments energy-kcal_100g 539.0, proteins 6.3, carbs 57.5, fat 30.9, serving_quantity 15.0.

## Domain contracts (PURE KOTLIN, tested)
```kotlin
data class Food(val barcode: String, val name: String, val brand: String?, val kcalPer100g: Double, val proteinPer100g: Double, val carbsPer100g: Double, val fatPer100g: Double, val servingGrams: Double?)
data class LoggedPortion(val food: Food, val grams: Double)  // grams consumed
object MacroMath {
    fun portionMacros(p: LoggedPortion): Macros            // per100g * grams/100, each macro
    fun dayTotals(portions: List<LoggedPortion>): Macros
    fun goalProgress(totals: Macros, goals: Macros): MacroProgress  // fraction per macro, 0 when goal 0
    fun weeklySeries(byDay: Map<LocalDate, Macros>, today: LocalDate): List<Pair<LocalDate, Macros>> // exactly 7 entries ending today, zero-filled
}
```
FIXTURES (verbatim tests): Nutella 15g serving → kcal 80.85 (±0.01), protein 0.945, carbs 8.625, fat 4.635. dayTotals over two portions sums. goalProgress: totals 50/goals 100 → 0.5; goal 0 → 0.0 (no div-by-zero). weeklySeries zero-fills missing days, exactly 7, ordered.

## Room schema
- `foods`: barcode PK (cache of lookups + manual foods; manual get barcode "manual-<uuid>"), name, brand, per-100g macros, servingGrams, cachedAt
- `log_entries`: id PK, foodBarcode FK→foods (RESTRICT delete; foods are never deleted in v1), dateEpochDay, grams, meal (BREAKFAST/LUNCH/DINNER/SNACK), createdAt
- `goals`: single row id=1: kcal, protein, carbs, fat (Doubles, defaults 2000/150/250/70)
- `saved_foods`: barcode PK (favorites)
- Repository: lookupFood(barcode) = cache-first → remote → cache (offline-tolerant: remote failure with cache hit still works); log/edit/delete entries; day Flow; week Flow; goals get/set; favorites toggle/list; manual food create; seedIfEmpty(): goals + 3 cached foods (incl. Nutella by real barcode 3017624010701) + 4 log entries today/yesterday + 1 favorite.

## UI (bottom nav: Today | Scan | Foods | Trends)
- Today: date header, 4 macro progress bars (kcal/protein/carbs/fat vs goals, color shifts when >100%), meals sections with entries (food name, grams, kcal), tap entry → edit grams dialog, swipe-delete; FAB → Scan.
- Scan: CameraX preview + ML Kit BarcodeScanning analyzer (throttle: process every frame but act on first hit, debounce 2s); on barcode → lookup (spinner) → PortionSheet (grams field prefilled with servingGrams ?: 100, meal selector, Add). Manual barcode text field below preview ("Enter barcode") for emulator/smoke. Lookup failure → offer "Create manually" (name + per-100g macros form). Runtime CAMERA permission; denial leaves manual entry usable.
- Foods: search cached foods by name, star toggles saved_foods, tap → PortionSheet quick-log.
- Trends: 7-day kcal bar chart (Canvas) + protein line under each bar label or second row of bars; week totals + daily average vs goal summary.
- @Preview per screen on stateless content.

## Verification gates
1. `./gradlew test` — MacroMath fixtures, DTO mapping fixture, goal/series tests green
2. assembleDebug clean; 3. lintDebug no errors
4. Instrumentation: DAO tests (cache upsert, day query, goals upsert) on emulator
5. SMOKE.md: manual barcode 3017624010701 (cache-seeded → works offline) → portion sheet → log → Today updates → Trends shows bar. Real-network scan path documented for device.
