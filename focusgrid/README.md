# FocusGrid

*Tasks, recurring routines, calendar view, and focus sessions — all offline.*

![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?style=flat&logo=kotlin&logoColor=white) ![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-4285F4?style=flat&logo=jetpackcompose&logoColor=white) ![Min SDK](https://img.shields.io/badge/Min%20SDK-26-brightgreen?style=flat) ![Material 3](https://img.shields.io/badge/Material%203-757575?style=flat&logo=materialdesign&logoColor=white)

> FocusGrid is a local-first task and routine planner for structuring the day around tasks, recurring habits, and focused work blocks. Scheduling, reminders, and productivity analytics all run on-device via WorkManager — no cloud sync required.

## Features

- Tasks with due dates and completion tracking
- Recurring routines with daily, weekly, and custom recurrence rules
- Calendar and agenda views for daily and weekly planning
- Pomodoro-style focus timer with per-session logging
- WorkManager-powered scheduled reminders and routine resets
- Local analytics dashboard (completion rate, focus minutes) rendered with Canvas-based charts

## Tech Stack

**UI**
- Jetpack Compose
- Material 3
- Navigation Compose
- Canvas-based charts (custom Compose drawing)

**Architecture**
- Hilt (dependency injection, KSP)
- Kotlin Coroutines + Flow (async, reactive state)
- WorkManager (reminders, routine scheduling)

**Data**
- Room (local task and session database)
- KSP (Room code generation)

## Architecture

FocusGrid follows clean architecture across `ui`, `domain`, and `data` layers. The `data` layer manages Room DAOs for tasks, routines, and focus sessions alongside WorkManager workers for reminder dispatch; the `domain` layer contains use cases for scheduling logic and analytics aggregation; the `ui` layer drives calendar, agenda, timer, and dashboard screens via `StateFlow`-backed ViewModels consumed by Compose. Hilt provides the full dependency graph, and state flows unidirectionally from persistent storage through domain use cases into the Compose UI.

## Build & Run

A `local.properties` file at the repo root with a valid `sdk.dir` pointing to your Android SDK is required (this file is gitignored and never committed).

```bash
# Assemble a debug APK
./gradlew :app:assembleDebug

# Run JVM unit tests
./gradlew test

# Run Room DAO instrumentation tests (requires a running emulator or connected device)
./gradlew connectedAndroidTest
```

Build requirements: minSdk 26, targetSdk 35, compileSdk 35, JDK 17.

## Project Status

All verification gates pass:

- JVM unit tests: green
- Debug build: clean (zero errors)
- `lintDebug`: 0 errors
- Room DAO instrumentation tests: pass on API 26+ emulator
- Manual smoke walkthrough: pass — see [SMOKE.md](SMOKE.md)
