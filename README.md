# Recall

**Recall** is a modern, expressive Android calculator built with **100% Jetpack Compose**, **Material Design 3**, and **precision `BigDecimal` math**. Named for its seamless memory chip, instant history recall, and persistent session state, Recall combines tactile hardware-inspired typography and curated color palettes with a Samsung One UI–inspired **One-Handed Mode**.

---

## Documentation Index

| Document | Audience | Purpose |
| :--- | :--- | :--- |
| **[README.md](README.md)** | Everyone | Project overview, features, setup, usage guide, and directory map |
| **[DESIGN_SYSTEM.md](DESIGN_SYSTEM.md)** | Designers & UI Engineers | Color tokens, typography scale, shapes, motion curves, icon spec, and accessibility |
| **[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)** | Engineers | MVVM/UDF architecture, `CalculatorEngine` math pipeline, Room & DataStore persistence |
| **[docs/GESTURES_AND_NAVIGATION.md](docs/GESTURES_AND_NAVIGATION.md)** | Engineers & QA | Gesture physics, hit-test barriers, navigation state machine, and keyboard shortcuts |
| **[TESTING.md](TESTING.md)** | Engineers & QA | Testing strategy, Robolectric + JUnit setup, `testTag` registry, and commands |
| **[AGENTS.md](AGENTS.md)** | AI Coding Assistants | Repository invariants, Gradle/build constraints, and engineering guardrails |
| **[CONTRIBUTING.md](CONTRIBUTING.md)** | Contributors | Development workflow, Kotlin/Compose conventions, and PR checklist |
| **[CHANGELOG.md](CHANGELOG.md)** | Everyone | Version history and release notes template |

---

## Features

### Consumer Highlights
- **Precision Math & Live Preview:** Evaluates expressions dynamically as you type with 34-digit IEEE `decimal128` (`BigDecimal`) internal precision, phone-calculator percentage behavior (`200 + 10% = 220`, `200 × 10% = 20`), repeated `=` chaining, and clear error states (`Can't divide by zero`, `Invalid expression`, `Number is too large`).
- **One-Handed Reachability Mode:** Double-tap `=` while the display is empty to dock and scale the entire app (including History and Settings) into the bottom-left or bottom-right corner (`58%`–`90%`). Drag the glowing corner grip to resize, double-tap the grip to reset (`76%`), or tap the side chevron to swap hands.
- **Date-Grouped Calculation History:** Swipe down on the display (or tap the History icon) to browse past calculations grouped by *Today*, *Yesterday*, and date. Swipe up to close, tap any entry to reload it into the editor, delete with an *Undo* snackbar, share/copy entries, or enable 7-day / 30-day auto-pruning.
- **Always-Visible Memory (`mc`, `m+`, `m−`, `mr`):** Displays a live `m = ...` chip directly in the display card—tap the chip to recall into the expression, or long-press to clear.
- **Curated Themes & Regional Formatting:** Seven visual themes (*System*, *Light*, *Dark*, *AMOLED Black*, *Braun / Dieter Rams*, *Nordic Slate & Sage*, and *Obsidian & Amber*), Android 12+ *Dynamic Color*, configurable decimal precision (*Auto* to *8 decimals*), and 6 number grouping styles (*Indian `5,24,895.50`*, *Locale*, *Comma*, *Space*, *Period*, *None*).
- **Adaptive & Keyboard-Ready:** Switches automatically to a split two-pane Calculator + History workspace on tablets, foldables, and wide landscape viewports, and supports physical keyboards and numpads.

### Technical Highlights
- **Zero-Reflow GPU One-Handed Mode:** `OneHandedContainer` applies uniform scale, translation, rounded clipping, and elevation via Compose `graphicsLayer` with zero per-frame child re-measure or text reflow.
- **Offline-First Local Persistence:** Backed by **Room** (`calculator_history.db`, v2 with indexed timestamps and 500-row query cap) and **Jetpack DataStore Preferences** (`calculator_preferences`) alongside `SavedStateHandle` for instant process-death recovery.
- **Bundled Tabular Fonts:** Local `Outfit` and `Inter` `.ttf` fonts with OpenType tabular figures (`tnum`) prevent digit jitter.

---

## Setup & Requirements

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
```

> Never modify `debug.keystore`, `debug.keystore.base64`, or the `signingConfigs` in `app/build.gradle.kts`. See [AGENTS.md](AGENTS.md) for all environment guardrails.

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
│   └── SettingsDataStore.kt             # Preferences DataStore + session/memory persistence
└── ui/
    ├── CalculatorApp.kt                 # Root Scaffold, adaptive layout, onboarding & snackbars
    ├── CalculatorViewModel.kt           # StateFlow reducer, optimistic settings sync, actions
    ├── CalculatorUiState.kt             # Immutable state, CalculatorAction, CalculatorFeedback
    ├── components/                      # CalculatorDisplay, CalculatorKeypad, OneHandedContainer, Keyboard, Clipboard
    ├── history/HistoryScreen.kt         # Date-grouped history panel & swipe-up dismiss
    ├── settings/SettingsScreen.kt       # Grouped Material 3 preferences & palette swatches
    ├── onboarding/OnboardingOverlay.kt  # First-run welcome sheet & spotlight coach marks
    └── theme/                           # Color.kt, Theme.kt, Type.kt
```
