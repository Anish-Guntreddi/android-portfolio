# FocusGrid — Emulator Smoke Test

Fresh install: `./gradlew installDebug`. API 26+ emulator/device.

## 1. First launch & seed
- [ ] Launches to Agenda without crashing; 7-day chip row centered on today
- [ ] Seed visible: task "Review today's plan"; routines "Stretch" (daily) and, on Mon/Wed/Fri, "Gym"

## 2. Agenda interactions
- [ ] Toggle a routine's checkbox → it shows completed; toggle back works
- [ ] FAB → new task dialog → create with due date today → appears in list

## 3. Routines
- [ ] Cards show human-readable rules ("Every day", "Weekly on Mon, Wed, Fri", "Monthly on day 1") and a correct "Next:" date
- [ ] Create routine: Weekly + select two weekdays → appears with correct rule text and next date
- [ ] Enable a reminder (alarm icon) → on API 33+ a notification permission prompt appears first

## 4. Focus
- [ ] Start → timer ticks (mm:ss increments); Stop before 1 min → no session saved
- [ ] Run ≥ 1 min (or temporarily accept) → session appears in Today's Sessions

## 5. Stats
- [ ] Completion card shows a percentage; completing a routine occurrence today changes it
- [ ] 7-day focus bar chart renders

## 6. Dark mode
- [ ] `adb shell "cmd uimode night yes"` → legible, no crash; restore with `night no`

Result log:

**2026-06-12 — PASS (automated subset) — Pixel_7_API_34 emulator (headless)**
Verified via adb/uiautomator: cold launch + seed agenda with correct weekday recurrence
("Gym" on Friday ✓), 7-day chips Wed 10–Mon 15 centered on Fri Jun 12 ✓; Routines tab shows
"Every day" / "Weekly on Mon, Wed, Fri" with Next: Jun 12 ✓; Focus timer ticks (00:05) and
Stop works ✓; Stats renders completion card + 7-day chart ✓. All 4 tabs crash-free.
Instrumentation: 7/7 (DAO + WorkManager reminder idempotency) on emulator.
Known v1 deviations: routine deletion not exposed in UI; stats completion rate counts
routines only (tasks excluded).
