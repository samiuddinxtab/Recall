<div align="center">
  <img src="app/src/main/res/drawable/ic_calc_expressive.jpg" width="96" height="96" alt="Recall App Icon" style="border-radius: 22px;" />
  <h1>Recall</h1>
  <p><strong>100% Offline • Zero Permissions • Material You &amp; One-Handed Android Calculator</strong></p>

  <p>
    <a href="https://github.com/samiuddinxtab/Recall/releases/latest">
      <img src="https://img.shields.io/badge/Download-Latest%20APK-1D4ED8?style=for-the-badge&logo=android&logoColor=white" alt="Download Latest APK" />
    </a>
    <a href="LICENSE">
      <img src="https://img.shields.io/badge/License-MIT-2D6A4F?style=for-the-badge" alt="MIT License" />
    </a>
    <img src="https://img.shields.io/badge/Permissions-Zero-1C1C1E?style=for-the-badge" alt="Zero Permissions" />
  </p>
</div>

---

**Recall** is a modern, expressive Android calculator built with **100% Jetpack Compose**, **Material Design 3**, and **precision `BigDecimal` math**. Named for its always-visible memory chip, instant history recall, and persistent session state, Recall pairs hardware-inspired typography and curated color palettes with a Samsung One UI–inspired **One-Handed Mode**—with zero ads, zero tracking, and zero Android permissions.

---

## Visual Showcase

> Drop captured screenshots and 5–10s demo clips into `docs/images/` before tagging a release so this showcase renders live on GitHub.

| Theme & Layout | Ergonomics & History |
| :---: | :---: |
| **Braun / Dieter Rams & AMOLED Black**<br/>`docs/images/showcase-themes.png` | **Double-Tap `=` Corner Docking & Resize**<br/>`docs/images/demo-one-handed.gif` |
| **Swipe-Down Date-Grouped History**<br/>`docs/images/showcase-history.png` | **About, Privacy Badge & UPI Support**<br/>`docs/images/showcase-about.png` |

---

## Key Features

### Consumer Highlights
- **100% Offline & Zero Permissions:** Declares zero `<uses-permission>` entries in `AndroidManifest.xml`. All history and settings remain strictly on-device.
- **Precision Math & Live Preview:** Evaluates expressions dynamically as you type with 34-digit IEEE `decimal128` (`BigDecimal`) internal precision, phone-calculator percentage behavior (`200 + 10% = 220`, `200 × 10% = 20`), repeated `=` chaining, and clear error states (`Can't divide by zero`, `Invalid expression`, `Number is too large`).
- **One-Handed Reachability Mode:** Double-tap `=` while the display is empty to dock and scale the entire app (including History, Settings, and About) into the bottom-left or bottom-right corner (`58%`–`90%`). Drag the glowing corner grip to resize, double-tap the grip to reset (`76%`), or tap the side chevron to swap hands.
- **Date-Grouped Calculation History:** Swipe down on the display (or tap the History icon) to browse past calculations grouped by *Today*, *Yesterday*, and date. Swipe up to close, tap any entry to reload it into the editor, delete with an *Undo* snackbar, share/copy entries, or enable 7-day / 30-day auto-pruning.
- **Always-Visible Memory (`mc`, `m+`, `m−`, `mr`):** Displays a live `m = ...` chip directly in the display card—tap the chip to recall into the expression, or long-press to clear.
- **Curated Themes & Regional Formatting:** Seven visual themes (*System*, *Light*, *Dark*, *AMOLED Black*, *Braun / Dieter Rams*, *Nordic Slate & Sage*, and *Obsidian & Amber*), Android 12+ *Dynamic Color*, configurable decimal precision (*Auto* to *8 decimals*), and 6 number grouping styles (*Indian `5,24,895.50`*, *Locale*, *Comma*, *Space*, *Period*, *None*).
- **Adaptive & Keyboard-Ready:** Switches automatically to a split two-pane Calculator + History workspace on tablets, foldables, and wide landscape viewports, and supports physical keyboards and numpads.
- **Transparent About & Indie Tipping:** Dedicated **About** screen inside Settings displaying the dynamic app version, offline privacy badge, GitHub source/issue links, pre-filled developer email action, MIT & dependency licenses, and a zero-SDK UPI tip button (`upi://pay` with automatic clipboard fallback).

### Tech Stack & Architecture
- **UI & Motion:** 100% Jetpack Compose + Material Design 3, zero-reflow GPU `graphicsLayer` transforms in `OneHandedContainer`, and bundled local `Outfit` & `Inter` `.ttf` fonts with OpenType tabular figures (`tnum`).
- **Architecture:** Clean **MVVM + Unidirectional Data Flow (UDF)** (`CalculatorAction` → `CalculatorViewModel` → `StateFlow<CalculatorUiState>`) with thread-safe manual constructor injection (`AppContainer`).
- **Offline Persistence:** **Room** (`calculator_history.db`, v2 with indexed timestamps and 500-row query cap) + **Jetpack DataStore Preferences** + `SavedStateHandle`.
- **Release Optimization:** R8 code shrinking (`isMinifyEnabled = true`) and resource shrinking (`isShrinkResources = true`) with tailored ProGuard keep rules.

---

## Documentation Index

| Document | Audience | Purpose |
| :--- | :--- | :--- |
| **[README.md](README.md)** | Everyone | Project overview, features, setup, usage guide, and release instructions |
| **[DESIGN_SYSTEM.md](DESIGN_SYSTEM.md)** | Designers & UI Engineers | Color tokens, typography scale, shapes, motion curves, icon spec, and accessibility |
| **[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)** | Engineers | MVVM/UDF architecture, `CalculatorEngine` math pipeline, Room & DataStore persistence |
| **[docs/GESTURES_AND_NAVIGATION.md](docs/GESTURES_AND_NAVIGATION.md)** | Engineers & QA | Gesture physics, hit-test barriers, navigation state machine, and keyboard shortcuts |
| **[TESTING.md](TESTING.md)** | Engineers & QA | Testing strategy, Robolectric + JUnit setup, `testTag` registry, and commands |
| **[AGENTS.md](AGENTS.md)** | AI Coding Assistants | Repository invariants, Gradle/build constraints, and engineering guardrails |
| **[CONTRIBUTING.md](CONTRIBUTING.md)** | Contributors | Development workflow, Kotlin/Compose conventions, and PR checklist |
| **[CHANGELOG.md](CHANGELOG.md)** | Everyone | Version history and release notes template |
| **[LICENSE](LICENSE)** | Everyone | MIT License terms |

---

## Setup, Build & Release

### Prerequisites
- **JDK 11+** (configured in Gradle `compileOptions` and toolchain)
- **Android SDK Platform 37** (`compileSdk = 37`, `targetSdk = 37`, `minSdk = 26`)
- `ANDROID_SDK_ROOT` configured in your environment (**do not** create a `local.properties` file)

### Build & Run Tests

```bash
# Run all local JVM unit tests and Robolectric Compose UI/database tests
./gradlew :app:testDebugUnitTest --console=plain

# Build the debug APK
./gradlew :app:assembleDebug

# Build a minified & resource-shrunk release APK (requires signing env vars or keystore)
KEYSTORE_PATH=/path/to/upload.jks STORE_PASSWORD=... KEY_PASSWORD=... ./gradlew :app:assembleRelease

# Generate SHA-256 checksum for GitHub Release notes
sha256sum app/build/outputs/apk/release/app-release.apk
```

> Never commit `.jks`, `.keystore`, or `keystore.properties` files, and never modify `debug.keystore`, `debug.keystore.base64`, or the `signingConfigs` in `app/build.gradle.kts`. See [AGENTS.md](AGENTS.md) for all environment guardrails.

---

## Usage Guide

| Action | Gesture / Input |
| :--- | :--- |
| **Enter / Exit One-Handed Mode** | Double-tap `=` on an empty display (or tap outside / **Full screen** pill / Back) |
| **Resize One-Handed Window** | Drag the glowing top inner corner grip (`58%`–`90%`); double-tap grip to reset to `76%` |
| **Switch Left / Right Hand** | Tap the side-gutter chevron button or configure in **Settings → One-handed side** |
| **Open History** | Swipe down on the display card or tap the History icon |
| **Close History** | Swipe up on the History header, bottom drag handle, empty state, or list bottom |
| **Delete Last Character** | Tap `⌫` or swipe left/right across the expression text |
| **Clear Expression (`C`)** | Tap `C` or long-press `⌫` |
| **Copy / Paste Expression** | Tap the result line to copy, or long-press the display surface for Copy / Paste |
| **Memory Recall / Clear** | Tap `mr` or the `m = ...` chip to recall; tap `mc` or long-press the chip to clear |
| **About & Indie Support** | Open **Settings** and tap the Info icon or **About Recall** row |

---

## Project Structure

```text
app/src/main/java/com/example/
├── MainActivity.kt                      # Edge-to-edge ComponentActivity host
├── domain/
│   ├── CalculatorEngine.kt              # Pure Kotlin BigDecimal recursive-descent engine
│   ├── CalculatorModels.kt              # ThemeMode, AppSettings, HistoryEntry, CalculationResult
│   └── NumberFormatter.kt               # Grouping styles, precision rounding, scientific fallback
├── data/
│   ├── AppContainer.kt                  # Thread-safe manual DI container
│   ├── CalculatorDatabase.kt            # Room DB v2 + MIGRATION_1_2
│   ├── HistoryDao.kt & HistoryEntity.kt # Room entity & capped descending queries
│   ├── HistoryRepository.kt             # Domain mapping, insert/delete/restore/prune
│   └── SettingsDataStore.kt           # Preferences DataStore + session/memory persistence
└── ui/
    ├── CalculatorApp.kt                 # Root Scaffold, adaptive layout, onboarding & snackbars
    ├── CalculatorViewModel.kt           # StateFlow reducer, optimistic settings sync, actions
    ├── CalculatorUiState.kt             # Immutable state, CalculatorAction, CalculatorFeedback
    ├── components/                      # CalculatorDisplay, CalculatorKeypad, OneHandedContainer, Keyboard, Clipboard
    ├── history/HistoryScreen.kt         # Date-grouped history panel & swipe-up dismiss
    ├── settings/SettingsScreen.kt       # Grouped Material 3 preferences & palette swatches
    ├── about/AboutScreen.kt             # App identity, privacy badge, GitHub/email, licenses & UPI tip jar
    ├── onboarding/OnboardingOverlay.kt  # First-run welcome sheet & spotlight coach marks
    └── theme/                           # Color.kt, Theme.kt, Type.kt
```
