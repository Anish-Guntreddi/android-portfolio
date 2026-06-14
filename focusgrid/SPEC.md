# FocusGrid — Build Spec (v1)

Local-first task & routine planner: tasks with due dates, recurring routines, agenda view, focus-session timer, WorkManager reminders, local analytics, export. Offline only.

**Min SDK 26, compile/target SDK 35.** Package root: `dev.anish.focusgrid`. Spine (Gradle, Hilt app + WorkManager wiring, theme, MainActivity, FileProvider manifest entry, HiltTestRunner) exists and matches KnowFlow's proven setup — do not modify build files.

## Out of v1 (do NOT build)
Cloud sync, shared calendars, full RRULE, sub-tasks, widgets, notification actions beyond open-app.

## Architecture

```
dev.anish.focusgrid
├── data/
│   ├── db/        Room: TaskEntity, RoutineEntity, FocusSessionEntity, RoutineCompletionEntity + DAOs
│   ├── repo/      PlannerRepository
│   └── reminder/  ReminderScheduler (WorkManager) + ReminderWorker (posts notification)
├── domain/        PURE KOTLIN (java.time allowed; no android.*)
│   ├── RecurrenceRule.kt + RecurrenceEngine.kt   ← the heart; contract below
│   └── Analytics.kt                               completion rate + focus aggregation
└── ui/            agenda/ (start), routines/, focus/, stats/  + bottom nav bar
```

## Recurrence contract (EXACT semantics — write tests from the fixtures below FIRST)

```kotlin
sealed interface RecurrenceRule {
    data class Daily(val interval: Int) : RecurrenceRule          // every N days, N >= 1
    data class Weekly(val days: Set<DayOfWeek>) : RecurrenceRule  // weekly on these days, non-empty
    data class Monthly(val dayOfMonth: Int) : RecurrenceRule      // 1..31, clamped to month length
}
object RecurrenceEngine {
    /** First [count] occurrence dates of [rule] anchored at [anchor], on/after [from]. */
    fun nextOccurrences(rule: RecurrenceRule, anchor: LocalDate, from: LocalDate, count: Int): List<LocalDate>
    fun occursOn(rule: RecurrenceRule, anchor: LocalDate, date: LocalDate): Boolean
}
```

Semantics:
- Daily(n): occurrences are anchor + k*n days, k ≥ 0. Result = first `count` of those that are ≥ from.
- Weekly(days): occurrences are every date ≥ anchor whose dayOfWeek ∈ days (anchor itself included only if its weekday matches). Result = first `count` ≥ max(anchor, from).
- Monthly(d): for each month m starting at anchor's month: candidate = m.atDay(min(d, m.lengthOfMonth())). Occurrence if candidate ≥ anchor. Result = first `count` ≥ from.
- `from` < anchor behaves as from = anchor. count ≤ 0 → empty. Daily interval < 1 or Weekly empty set or Monthly d outside 1..31 → require() throws IllegalArgumentException.
- Serialization for Room: encode as a single string column — `"D:3"`, `"W:MON,WED,FRI"`, `"M:31"` — with RecurrenceRule.encode()/decode() round-trip tested.

GOLDEN FIXTURES (must appear as unit tests verbatim):
1. Daily(1), anchor 2026-01-01, from 2026-01-01, count 3 → [01-01, 01-02, 01-03]
2. Daily(3), anchor 2026-01-01, from 2026-01-05, count 3 → [01-07, 01-10, 01-13]  (grid stays anchored)
3. Weekly({MON,FRI}), anchor Thu 2026-01-01, from 2026-01-01, count 4 → [01-02 Fri, 01-05 Mon, 01-09 Fri, 01-12 Mon]
4. Monthly(31), anchor 2026-01-31, from 2026-02-01, count 4 → [02-28, 03-31, 04-30, 05-31]  (clamping)
5. Monthly(31) in leap year 2028: from 2028-02-01, anchor 2028-01-31, count 1 → [2028-02-29]
6. Daily(2), from BEFORE anchor (from 2025-12-01, anchor 2026-01-01), count 2 → [01-01, 01-03]
7. occursOn: Daily(3) anchor 01-01 → true for 01-04, false for 01-05
8. Weekly occursOn date before anchor → false
9. encode/decode round-trip for all three rule types
10. Daily(0) and Weekly(emptySet()) and Monthly(0) → IllegalArgumentException

## Analytics contract (domain, tested)
- `completionRate(dueCount: Int, completedCount: Int): Double` — 0.0 when dueCount == 0; completed/due capped at 1.0
- `focusMinutesPerDay(sessions: List<SessionSpan>, lastNDays: Int, today: LocalDate): Map<LocalDate, Long>` — SessionSpan(date, minutes); zero-filled for days with no sessions, exactly lastNDays entries ending at today
- Tests: empty sessions → all zeros; capping; multi-session same-day summation.

## Room schema
- `tasks`: id PK, title, notes (nullable), dueDate (LocalDate as epochDay Long, nullable), isDone, createdAt
- `routines`: id PK, title, rule (encoded string), anchorDate (epochDay), reminderHour (0-23, nullable = no reminder), createdAt
- `routine_completions`: routineId FK CASCADE + date (epochDay), composite PK — marks a routine done on a date
- `focus_sessions`: id PK, label, startedAt (epoch millis), durationMinutes, optional routineId (FK SET_NULL)
- DAOs with Flows for agenda (tasks due on date + done state), routines list, completions in range, sessions in range.

## Reminders (data/reminder)
- ReminderWorker (@HiltWorker): when run, posts a notification ("Routine: <title>") via NotificationManagerCompat, channel "routines" created on first use. POST_NOTIFICATIONS permission: add to manifest; request at runtime on API 33+ from the routines screen when a reminder is first enabled.
- ReminderScheduler: for a routine with reminderHour set, schedule a OneTimeWorkRequest delayed to the NEXT occurrence at reminderHour (computed via RecurrenceEngine), unique name "reminder-<routineId>" with ExistingWorkPolicy.REPLACE; on worker completion the worker re-schedules the next one (self-chaining). cancel(routineId) on delete/disable. IDEMPOTENT: calling schedule twice must leave exactly one pending work (REPLACE guarantees this) — assert in an instrumentation test via WorkManager.getWorkInfosForUniqueWork.
- WorkManager test: use androidx.work:work-testing (ADD to libs.versions.toml + app/build.gradle.kts androidTestImplementation — the ONLY allowed build change) with WorkManagerTestInitHelper.

## UI (Material 3, bottom navigation: Agenda | Routines | Focus | Stats)
- Agenda: date selector row (7 horizontally scrollable day chips centered on today) + list combining tasks due that day and routine occurrences that day (occursOn) with checkboxes (task → isDone; routine → insert/delete routine_completion for that date). FAB → new task dialog (title, optional due date via DatePickerDialog, notes).
- Routines: list (title, human-readable rule like "Every 3 days" / "Weekly on Mon, Fri" / "Monthly on day 31", next occurrence date, reminder toggle + hour picker); FAB → create routine sheet: title, rule type segmented control (Daily/Weekly/Monthly) + interval stepper / weekday toggles / day-of-month field, anchor defaults today.
- Focus: big timer (mm:ss), start/stop, optional routine selector, label field; on stop ≥ 1 min → save FocusSession. Keep timing simple: record start, tick with LaunchedEffect(isRunning) + delay(1000); duration computed from clock, not tick count.
- Stats: completion rate this week (due vs completed across routines+tasks), focus minutes last 7 days as simple bar chart (Canvas), total sessions count.
- Seed on first run: 3 routines (Daily(1) "Stretch" reminder off; Weekly(MON,WED,FRI) "Gym"; Monthly(1) "Pay rent"), 2 tasks (one due today, one tomorrow), 3 focus sessions across the last 3 days. Same seedIfEmpty() repository pattern as KnowFlow.
- Every screen gets a @Preview on its stateless content composable.

## Verification gates
1. `./gradlew test` — recurrence golden fixtures (all 10), encode/decode, analytics tests green
2. `./gradlew assembleDebug` clean
3. `./gradlew lintDebug` no errors
4. Instrumentation: DAO test (agenda query, completion toggle, cascade) + WorkManager idempotency test — run on emulator
5. SMOKE.md: create routine → occurrences visible in agenda → complete one → stats reflect it → start/stop focus session

## Conventions
Same as KnowFlow (read /Users/anishguntreddi/Documents/kotlin_projects/knowflow for patterns): stateless content + thin route composables, @HiltViewModel + StateFlow<UiState>, collectAsStateWithLifecycle, strict layering, no wildcard imports.
