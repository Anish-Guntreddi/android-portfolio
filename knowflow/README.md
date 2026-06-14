# KnowFlow

*A Notion/Obsidian-style notes app with markdown, tags, backlinks, and full-text search.*

![Kotlin](https://img.shields.io/badge/Kotlin-7F52FF?style=flat&logo=kotlin&logoColor=white) ![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-4285F4?style=flat&logo=jetpackcompose&logoColor=white) ![Min SDK](https://img.shields.io/badge/Min%20SDK-26-brightgreen?style=flat) ![Material 3](https://img.shields.io/badge/Material%203-757575?style=flat&logo=materialdesign&logoColor=white)

> KnowFlow is an offline-first personal knowledge base built for fast capture and retrieval. It combines markdown editing with wiki-style linking, automatic backlinks, and powerful full-text search — everything runs entirely on-device with no cloud dependency.

## Features

- Markdown notes with live preview
- Wiki-style `[[links]]` with automatic backlink tracking
- Full-text search powered by Room FTS4 across all notes
- Tag-based filtering and organization
- Export and import as a zip archive of markdown files
- Dark mode with Material 3 theming

## Tech Stack

**UI**
- Jetpack Compose
- Material 3
- Navigation Compose

**Architecture**
- Hilt (dependency injection, KSP)
- Kotlin Coroutines + Flow (async, reactive state)
- WorkManager (background export/import jobs)

**Data**
- Room with FTS4 (local database + full-text search)
- KSP (Room code generation)

**Other**
- CommonMark (markdown parsing and rendering)

## Architecture

KnowFlow follows clean architecture with distinct `ui`, `domain`, and `data` layers. The `data` layer owns Room DAOs and WorkManager workers; the `domain` layer exposes use cases for note creation, backlink resolution, and FTS4 search queries; the `ui` layer consumes `StateFlow`s via ViewModels and renders purely with Compose. Hilt wires every layer together, and all state flows unidirectionally from the database through the domain into Compose UI — no mutable shared state crosses layer boundaries.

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
