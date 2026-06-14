# ReceiptIQ

*Snap a receipt; extract merchant, date, and total; categorize and chart.*

![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?style=flat&logo=kotlin&logoColor=white) ![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-4285F4?style=flat&logo=jetpackcompose&logoColor=white) ![Min SDK](https://img.shields.io/badge/Min%20SDK-26-brightgreen?style=flat) ![Material 3](https://img.shields.io/badge/Material%203-757575?style=flat&logo=materialdesign&logoColor=white)

> ReceiptIQ is an OCR-powered expense tracker that eliminates manual data entry. ML Kit runs text recognition entirely on-device, a testable parser derives merchant names, dates, and totals from the raw text, and the app organizes spending by category with budget alerts and monthly charts.

## Features

- CameraX receipt capture with a live viewfinder
- ML Kit on-device text recognition — no data leaves the device
- Intelligent OCR parsing to extract merchant, date, and total
- Expense categorization and multi-criteria filtering
- Monthly spending charts with configurable budget alerts
- CSV export of expense history

## Tech Stack

**UI**
- Jetpack Compose
- Material 3
- Navigation Compose

**Architecture**
- Hilt (dependency injection, KSP)
- Kotlin Coroutines + Flow (async, reactive state)
- WorkManager (background export and alert jobs)

**Data**
- Room (local expense database)
- KSP (Room code generation)

**Camera & ML**
- CameraX (core, camera2, lifecycle, view)
- ML Kit Text Recognition (on-device OCR)

## Architecture

ReceiptIQ follows clean architecture with `ui`, `domain`, and `data` layers. The `data` layer owns Room DAOs for expenses and categories, CameraX integration, and the ML Kit text recognition pipeline; the `domain` layer contains the OCR parsing use cases and budget-alert logic, both of which are pure Kotlin and fully unit-testable without Android dependencies; the `ui` layer drives the camera viewfinder, review screen, and analytics dashboard via `StateFlow`-backed ViewModels consumed by Compose. Hilt wires the full graph, and all state flows unidirectionally from the on-device database through domain use cases into Compose UI.

## Build & Run

A `local.properties` file at the repo root with a valid `sdk.dir` pointing to your Android SDK is required (this file is gitignored and never committed).

```bash
# Assemble a debug APK
./gradlew :app:assembleDebug

# Run JVM unit tests (includes OCR parser and budget logic)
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
