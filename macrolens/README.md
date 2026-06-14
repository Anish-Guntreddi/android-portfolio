# MacroLens

*Scan a barcode, look up the food, log macros and calories.*

![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?style=flat&logo=kotlin&logoColor=white) ![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-4285F4?style=flat&logo=jetpackcompose&logoColor=white) ![Min SDK](https://img.shields.io/badge/Min%20SDK-26-brightgreen?style=flat) ![Material 3](https://img.shields.io/badge/Material%203-757575?style=flat&logo=materialdesign&logoColor=white)

> MacroLens is a barcode-driven nutrition tracker. Scan a product UPC to pull nutrition data from the Open Food Facts API, cache it locally for offline use, and track daily macros against personal goals with weekly trends.

## Features

- ML Kit barcode scanning on live CameraX frames
- Food lookup via the Open Food Facts API with local Room caching
- Meal logging with adjustable serving-size tracking
- Macro dashboard showing protein, carbs, fat, and calories vs. daily goals
- Saved and favourite foods for quick re-logging without rescanning
- Weekly nutrition trends rendered with Canvas-based charts

## Tech Stack

**UI**
- Jetpack Compose
- Material 3
- Navigation Compose
- Canvas-based charts (custom Compose drawing)

**Architecture**
- Hilt (dependency injection, KSP)
- Kotlin Coroutines + Flow (async, reactive state)
- WorkManager (background cache-refresh jobs)

**Data**
- Room (local food and meal-log database, offline cache)
- Retrofit + Gson (Open Food Facts API client)
- KSP (Room code generation)

**Camera & ML**
- CameraX (core, camera2, lifecycle, view)
- ML Kit Barcode Scanning (on-device, real-time)

## Architecture

MacroLens follows clean architecture across `ui`, `domain`, and `data` layers. The `data` layer encapsulates Room DAOs for meal logs and the food cache alongside a Retrofit-backed Open Food Facts repository that serves cached data first and fetches from the network only on a cache miss; the `domain` layer exposes use cases for barcode lookup, macro aggregation, and goal-vs-actual calculation; the `ui` layer drives the scanner, food-detail, logging, and dashboard screens via `StateFlow`-backed ViewModels consumed by Compose. Hilt wires the full dependency graph, and all state flows unidirectionally from the offline-first data layer through domain use cases into Compose UI.

## Build & Run

A `local.properties` file at the repo root with a valid `sdk.dir` pointing to your Android SDK is required (this file is gitignored and never committed). The Open Food Facts API is public and requires no key.

```bash
# Assemble a debug APK
./gradlew :app:assembleDebug

# Run JVM unit tests (includes macro aggregation and repository logic)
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
