# AccessCheck

*A developer tool for testing accessibility — contrast, tap targets, and WCAG checks.*

![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?style=flat&logo=kotlin&logoColor=white) ![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-4285F4?style=flat&logo=jetpackcompose&logoColor=white) ![Min SDK](https://img.shields.io/badge/Min%20SDK-26-brightgreen?style=flat) ![Material 3](https://img.shields.io/badge/Material%203-757575?style=flat&logo=materialdesign&logoColor=white)

> AccessCheck is a developer-focused accessibility testing companion. It guides engineers and QA teams through WCAG checks, contrast-ratio verification, and tap-target validation, then produces shareable audit reports — making it easy to catch and document accessibility issues before they reach users.

## Features

- WCAG and Material accessibility checklist with per-item pass/fail tracking
- Contrast-ratio calculator that maps foreground/background colour pairs to WCAG AA and AAA verdicts
- Tap-target size validator against the 48 dp minimum guideline
- TalkBack testing guide with step-by-step instructions
- Exportable audit reports for sharing with teammates or filing in issue trackers
- Reusable audit templates and saved checklists for recurring review workflows

## Tech Stack

**UI**
- Jetpack Compose
- Material 3
- Navigation Compose

**Architecture**
- Hilt (dependency injection, KSP)
- Kotlin Coroutines + Flow (async, reactive state)
- WorkManager (background report-export jobs)

**Data**
- Room (local audit and checklist database)
- KSP (Room code generation)

**Platform**
- Android AccessibilityManager APIs

## Architecture

AccessCheck follows clean architecture with `ui`, `domain`, and `data` layers. The `data` layer manages Room DAOs for audit sessions, checklist templates, and saved results alongside WorkManager workers for exporting reports; the `domain` layer contains pure-Kotlin use cases for contrast-ratio calculation, tap-target evaluation, and WCAG rule scoring — all testable without Android instrumentation; the `ui` layer renders the checklist, calculator, and report screens via `StateFlow`-backed ViewModels consumed by Compose. Hilt provides the dependency graph, and state flows unidirectionally from the local database through domain logic into Compose UI.

## Build & Run

A `local.properties` file at the repo root with a valid `sdk.dir` pointing to your Android SDK is required (this file is gitignored and never committed).

```bash
# Assemble a debug APK
./gradlew :app:assembleDebug

# Run JVM unit tests (includes contrast-ratio and tap-target calculation logic)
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
