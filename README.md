<div align="center">

# Android // Portfolio

**Five offline-first Android apps — notes, focus, expenses, nutrition, and accessibility — built with Jetpack Compose, Room, Hilt, and clean architecture.**

[![Kotlin](https://img.shields.io/badge/Kotlin-2.1.0-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Min SDK](https://img.shields.io/badge/minSdk-26-3DDC84?style=flat-square&logo=android&logoColor=white)](#)
[![Target SDK](https://img.shields.io/badge/targetSdk-35-3DDC84?style=flat-square&logo=android&logoColor=white)](#)
[![Architecture](https://img.shields.io/badge/architecture-UI%20·%20Domain%20·%20Data-14110B?style=flat-square)](#architecture)

### [→ View the live showcase](https://anish-guntreddi.github.io/android-portfolio/)

<a href="https://anish-guntreddi.github.io/android-portfolio/">
  <img src="docs/assets/preview.png" alt="Showcase site preview — Material You Brutalist design featuring the five apps" width="820" />
</a>

</div>

---

## The apps

Each project is a self-contained Android Studio module with its own data model, UI, tests, and `SMOKE.md` manual-test walkthrough. Every app works **fully offline** — the network (where used) only enriches a local Room cache.

| # | App | What it does | Signature tech |
|---|-----|--------------|----------------|
| 01 | **[KnowFlow](knowflow/)** | Notion/Obsidian-style notes with markdown, `[[backlinks]]`, tags, and full-text search. | Room **FTS4** · CommonMark |
| 02 | **[FocusGrid](focusgrid/)** | Tasks, recurring routines, calendar/agenda views, and Pomodoro focus sessions with local analytics. | WorkManager · Compose **Canvas** charts |
| 03 | **[ReceiptIQ](receiptiq/)** | Snap a receipt; on-device OCR extracts merchant, date, and total; categorize, budget, and chart. | **CameraX** · ML Kit Text Recognition |
| 04 | **[MacroLens](macrolens/)** | Scan a barcode, look up the food via Open Food Facts, and log macros/calories against goals. | ML Kit **Barcode** · Retrofit |
| 05 | **[AccessCheck](accesscheck/)** | A developer tool for accessibility testing — WCAG checklist, contrast calculator, tap-target validator, and reports. | AccessibilityManager APIs |

> Each app links to its own detailed README with features, build steps, and project status.

## Architecture

All five apps follow the same disciplined, layered shape with a **unidirectional data flow**:

```
┌─────────────────────────────────────────────┐
│  UI       Jetpack Compose screens + state    │   stateless · Material 3
│           holders (StateFlow)                │
├─────────────────────────────────────────────┤
│  Domain   Use cases + models                 │   pure Kotlin · unit-tested
├─────────────────────────────────────────────┤
│  Data     Room · Repositories · remote src   │   offline-first · Flow
└─────────────────────────────────────────────┘
        events ↑                    ↓ state
```

- **Offline-first by default** — Room is the single source of truth; the UI never blocks on connectivity.
- **Unidirectional state** — Compose renders immutable UI state; events flow up, state flows down.
- **Hilt-wired & testable** — dependencies are injected, domain logic is pure, and DAOs are instrumentation-tested against a real in-memory database.

## Tech stack

**UI** Jetpack Compose · Material 3 · Compose Canvas
**Architecture** Clean architecture (ui/domain/data) · Hilt · Coroutines · Flow · KSP
**Data** Room (+ FTS4) · Retrofit + Gson · WorkManager
**Device** CameraX · ML Kit (Text Recognition + Barcode Scanning)
**Parsing** CommonMark
**Testing** JUnit · kotlinx-coroutines-test · Room DAO instrumentation tests

## Repository layout

```
android-portfolio/
├── knowflow/       # 01 · notes, markdown, backlinks, FTS search
├── focusgrid/      # 02 · tasks, routines, focus timer, analytics
├── receiptiq/      # 03 · receipt OCR + expense tracking
├── macrolens/      # 04 · barcode nutrition tracker
├── accesscheck/    # 05 · accessibility testing tool
└── docs/           # GitHub Pages showcase site (static)
```

Each app directory is an independent Gradle project (its own `gradlew`, `settings.gradle.kts`, and `app/` module).

## Building any app

> Requires **JDK 17** and the Android SDK. Each project needs a `local.properties` with `sdk.dir=/path/to/Android/sdk` (git-ignored; Android Studio creates it automatically on first open).

```bash
cd knowflow            # or focusgrid, receiptiq, macrolens, accesscheck

./gradlew :app:assembleDebug      # build the debug APK
./gradlew test                    # JVM unit tests
./gradlew connectedAndroidTest    # Room DAO instrumentation tests (needs emulator/device)
./gradlew lintDebug               # static analysis
```

Open any project folder directly in **Android Studio** (Hedgehog or newer) to run on an emulator.

## Verification gates

Every app is held to the same green bar before it's considered "done":

| Gate | Check |
|------|-------|
| ✅ **JVM unit tests** | `./gradlew test` — green |
| ✅ **Debug build** | `./gradlew assembleDebug` — clean |
| ✅ **Lint** | `./gradlew lintDebug` — 0 errors |
| ✅ **DAO instrumentation** | `./gradlew connectedAndroidTest` — green on emulator |
| ✅ **SMOKE walkthrough** | Manual `SMOKE.md` pass on a Pixel emulator |

## The showcase site

The [`docs/`](docs/) folder is a dependency-free static site (HTML/CSS/vanilla JS) served via **GitHub Pages** at **[anish-guntreddi.github.io/android-portfolio](https://anish-guntreddi.github.io/android-portfolio/)**. It features a *Material You Brutalist* design system — thick borders and hard offset shadows fused with expressive per-app color — plus light/dark themes, scroll-reveal motion, and `prefers-reduced-motion` support.

## License

© 2026 Anish Guntreddi. Released under the [MIT License](LICENSE).
