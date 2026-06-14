# MacroLens — Emulator Smoke Test

Fresh install: `./gradlew installDebug`. API 26+ emulator/device.

The barcode-scan path needs a real camera; on an emulator use the **manual barcode** field
(the seed cache makes the Nutella barcode resolve fully offline). The real-network scan path
is documented in §6 for a physical device.

Seeded on first launch (`seedIfEmpty`): goals 2000 kcal / 150 P / 250 C / 70 F; 3 cached foods
(Nutella `3017624010701`, Banana `0011110891334`, Rolled Oats `0016000275287`); 4 log entries
(today: Nutella 15 g BREAKFAST, Banana 120 g SNACK — yesterday: Oats 40 g BREAKFAST, Nutella 30 g SNACK);
Nutella favorited.

## 1. First launch & seed
- [ ] Launches to **Today** without crashing; bottom nav shows Today / Scan / Foods / Trends
- [ ] Date header = today; 4 progress bars (kcal/protein/carbs/fat) show value vs goal
- [ ] Seeded entries visible: BREAKFAST → Nutella (15 g), SNACK → Banana (120 g)
- [ ] kcal bar ≈ 188 / 2000 (Nutella 80.85 + Banana 106.8); none over goal → primary color

## 2. Manual lookup → portion → log (emulator-friendly, offline)
- [ ] Scan tab → camera permission prompt (grant or deny — manual entry must work either way)
- [ ] In "Enter barcode" type `3017624010701` → **Look up** → spinner → PortionSheet opens
- [ ] Grams prefilled `15` (Nutella servingGrams); meal chips selectable; live macro preview updates as grams change
- [ ] Set meal LUNCH, grams 30 → preview ≈ 161.7 kcal → **Add to log** → returns to Today
- [ ] Today now shows a LUNCH section with Nutella (30 g); kcal total increased accordingly

## 3. Edit & delete on Today
- [ ] Tap an entry → edit-grams dialog prefilled → change grams → Save → totals & bars update
- [ ] Swipe an entry away → entry deleted; totals & bars update
- [ ] Drive kcal over goal (e.g. log Oats 600 g) → kcal bar turns **error color** (>100%)

## 4. Foods search, favorite, quick-log
- [ ] Foods tab → search "nut" → Nutella row (brand Ferrero, 539 kcal/100 g) with **filled star**
- [ ] Search "oat" → Rolled Oats with empty star; tap star → fills (saved); tap again → clears
- [ ] Tap a food row → PortionSheet → Add → logs to Today (default SNACK)

## 5. Trends
- [ ] Trends tab → 7-day **kcal bar chart** (Canvas) ending today, with day-of-week labels
- [ ] Goal line marker visible at 2000 kcal; today and yesterday bars non-zero (seeded), other days zero-filled
- [ ] Below chart: week total kcal, daily average, average-vs-goal summary; protein shown as second series

## 6. Barcode scan path (physical device recommended)
- [ ] Scan tab with camera granted → point at a product barcode → first hit debounced (2 s) → live Open Food Facts lookup → PortionSheet
- [ ] Unknown/garbage barcode → "not found" → **Create manually** → name + per-100 g macros → Create → PortionSheet for the new food

## 7. Dark mode
- [ ] `adb shell "cmd uimode night yes"` → all four screens legible, no crash; restore with `night no`

Result log:
