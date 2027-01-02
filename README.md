<div align="center">
  <img src="app/src/main/res/drawable/ic_calc_expressive.jpg" width="96" height="96" alt="Recall App Icon" style="border-radius: 22px;" />
  <h1>Recall</h1>
  <p><strong>100% Offline • Vibration Permission Only • Material You &amp; One-Handed Android Calculator</strong></p>

  <p>
    <a href="https://github.com/samiuddinxtab/Recall/releases/latest">
      <img src="https://img.shields.io/badge/Download-Latest%20APK-1D4ED8?style=for-the-badge&logo=android&logoColor=white" alt="Download Latest APK" />
    </a>
    <a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22com.aistudio.basiccalc.qvxrmk%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Fsamiuddinxtab%2FRecall%22%2C%22author%22%3A%22samiuddinxtab%22%2C%22name%22%3A%22Recall%22%7D">
      <img src="https://img.shields.io/badge/Get%20it%20on-Obtainium-6750A4?style=for-the-badge&logo=android&logoColor=white" alt="Get it on Obtainium" />
    </a>
    <a href="LICENSE">
      <img src="https://img.shields.io/badge/License-MIT-2D6A4F?style=for-the-badge" alt="MIT License" />
    </a>
    <img src="https://img.shields.io/badge/Permissions-Vibration%20Only-1C1C1E?style=for-the-badge" alt="Vibration Permission Only" />
  </p>
</div>

---

**Recall** is a modern, expressive Android calculator built with **100% Jetpack Compose**, **Material Design 3**, and **precision `BigDecimal` math**. Named for its always-visible memory chip, instant history recall, and persistent session state, Recall pairs hardware-inspired typography and curated WCAG AA color palettes with a Samsung One UI–inspired **One-Handed Mode**—with zero ads, zero tracking, and only the normal install-time `VIBRATE` permission for crisp tactile feedback.

---

## Install / Update via Obtainium

Keep **Recall** automatically updated directly from GitHub Releases using [Obtainium](https://obtainium.imranr.dev/):

- **One-Click Install:** [**Add Recall to Obtainium**](https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22com.aistudio.basiccalc.qvxrmk%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Fsamiuddinxtab%2FRecall%22%2C%22author%22%3A%22samiuddinxtab%22%2C%22name%22%3A%22Recall%22%7D)
- **Manual Repo URL:** `https://github.com/samiuddinxtab/Recall`

> Because **Recall** uses the same signing key for all GitHub Releases (and includes Fastlane metadata with zero proprietary trackers for **IzzyOnDroid**), you can switch seamlessly between GitHub Releases, Obtainium, and IzzyOnDroid without uninstalling.

---

## Visual Showcase

| Calculator (Braun Theme) | History | Settings | Themes & One-Handed Mode |
| :---: | :---: | :---: | :---: |
| <img src="screenshots/01-calculator-braun.jpg" width="200" alt="Recall Calculator Braun Theme" /> | <img src="screenshots/03-empty history.jpg" width="200" alt="Recall Empty History" /> | <img src="screenshots/05-settings.jpg" width="200" alt="Recall Settings" /> | <img src="screenshots/07-themes.jpg" width="200" alt="Recall Theme Picker" /> |
| <img src="screenshots/02-calculation.jpg" width="200" alt="Recall Calculation Result" /> | <img src="screenshots/04-history.jpg" width="200" alt="Recall Calculation History" /> | <img src="screenshots/06-settings.jpg" width="200" alt="Recall Settings Display and History" /> | <img src="screenshots/08-one handed mode.jpg" width="200" alt="Recall One-Handed Mode" /> |

---

## Key Features

### Consumer Highlights
- **100% Offline & Minimal Permission:** Declares only `android.permission.VIBRATE` (install-time, no runtime prompt) for crisp hardware haptics. Zero network, storage, or tracking permissions; all history and settings stay on-device.
- **Precision Math & Live Preview:** Evaluates expressions dynamically as you type with 34-digit IEEE `decimal128` (`BigDecimal`) internal precision, phone-calculator percentage behavior (`200 + 10% = 220`, `200 × 10% = 20`), repeated `=` chaining, and clear error states (`Can't divide by zero`, `Invalid expression`, `Number is too large`).
- **One-Handed Reachability Mode:** Double-tap `=` while the display is empty to dock and scale the entire app (including History, Settings, and About) into the bottom-left or bottom-right corner (`58%`–`90%`). Drag the glowing corner grip to resize, double-tap the grip to reset (`76%`), or tap the side chevron to swap hands.
- **Date-Grouped Calculation History:** Swipe down on the display on phones, tablets, and foldables (or tap **History** in the `>= 840dp` side rail / `Modes` sheet on medium two-pane devices) to browse past calculations grouped by *Today*, *Yesterday*, and date. On large screens History starts closed and slides open on the **left** while the Calculator stays live on the **right**. Swipe up or press **Close** / **Back** to dismiss, tap any entry to reload it, delete with an *Undo* snackbar, share/copy entries (aligned to your active separator style), or enable 7-day / 30-day auto-pruning.
- **Chains — Reactive Linked Calculations:** Open **Chains** from the **Modes** icon (`GridView`) in the top bar (or persistent side rail on tablets `>= 840dp`) for a multi-sheet node-free reactive scratchpad where results (`10 + 5 = 15`) stay live-linked to downstream lines (`[15] + 100 = 115`) with emerald connector arrows, live upstream cascades, cycle-guarded drag-and-drop replacement, safe pin-on-delete, an enlarged inline cursor strip for multi-digit edits (`12,345`), 50-step Undo/Redo, a collapsible 2-page keypad (`Keys` | `Model`), and Braun-editorial illustrations.
- **Multi-Mode Offline Suite (Icon-Only `Modes` Button / `NavigationRail`):** Tap the grid icon in the calculator top bar (or persistent side rail on tablets `>= 840dp`) to switch between **Standard**, **Chains**, **Financial & Business** (TVM hybrid solver, penny-exact Loan amortization, Compound Growth chart, Margin, Tax/GST presets & saved scenarios), **Offline Unit & Currency Converter** (24 bundled currencies, Travel Rate Profiles, Quick-Paste import, affine Temp, SI/IEC Data, US/Metric/Imperial Cooking—still zero `INTERNET` permission!), **Date & Time** (`java.time` DST-safe intervals, business days & World Clock scrubber), and **Quick Stats** (BMI spectrum gauge, Pace splits, penny-exact Tip splitting, Stackable Discounts).
- **Flat Borderless Keypad & Distinct Memory Row (`mc`, `m+`, `m−`, `mr`):** Every button is completely flat with zero drop shadows, zero elevation, and zero perimeter borders—relying on clean tonal surface separation, uniform Regular-weight typography across every key and display line (with enlarged operators, memory labels, `AC`, `( )`, matching `00` sizing, and a clear decimal legend inside `0`), a snappy `0.955×` press scale (`60ms`) with an instant fill shift, and immediate touch-down feedback. The distinct, static memory keys sit centered at **95%** of the size of all other keys with no indicator dots, and the flat borderless `m = ...` chip matches the main display's decimal precision and separator style while preserving full 34-digit `BigDecimal` internal precision.
- **Instant Touch-Down Haptics & Sound:** Dedicated `TactileFeedbackController` uses `VibratorManager`/`VibrationEffect` and bundled low-latency `SoundPool` audio triggered immediately on touch-down (`PressInteraction.Press`) rather than on release, working independently of Android's global touch-feedback toggles while respecting Silent/Vibrate ringer mode.
- **Curated Themes & Regional Formatting:** Eight visual themes (*System*, *Light*, *Dark*, *AMOLED Black*, *Braun / Dieter Rams*, *Nordic Slate & Sage*, *Obsidian & Amber*, and the 3D sculpted *Tactile Keycap* theme with optional **Vector keycap glyphs** covering all 24 keys including `AC`/`C`, `( )`, `+/−`, memory row, and decimal `.`/`,`), Android 12+ *Dynamic Color*, 8 configurable decimal precision modes (*Whole*, *Up to 2/3*, *Fixed 2/4/6/8*, *Auto*), and 6 number grouping styles (*Indian `5,24,895.50`*, *Locale*, *Comma*, *Space*, *Period*, *None*).
- **Adaptive & Keyboard-Ready:** Gives the Calculator full width on tablets, foldables, and wide landscape viewports with a collapsible **left** History pane (`[Rail] | [History] | [Calculator]` at `>= 840dp`), and supports physical keyboards, numpads, `Shift+=` (`+`), and `Ctrl+C` / `Ctrl+V` even while History is open beside the Calculator.
- **Transparent About & Indie Tipping:** Dedicated **About** screen inside Settings displaying the dynamic app version, offline privacy badge, GitHub source/issue links, pre-filled developer email action, MIT & dependency licenses, and an asynchronously generated UPI QR tip dialog (`upi://pay` with automatic clipboard fallback).

### Tech Stack & Architecture
- **UI & Motion:** 100% Jetpack Compose + Material Design 3, zero-reflow GPU `graphicsLayer` transforms in `OneHandedContainer`, Coil (`coil-compose`) for bundled editorial artwork, and a single bundled official **Google Sans Flex v6.000** variable `.ttf` font leveraging `wght`, `opsz`, dynamic `wdth` condensing, theme-tuned `ROND`, `SPAC`, `slnt`, and OpenType tabular lining figures (`tnum, lnum`).
- **Architecture:** Clean **MVVM + Unidirectional Data Flow (UDF)** (`CalculatorAction` / `ChainsAction` → ViewModels → `StateFlow` UI states) with thread-safe manual constructor injection (`AppContainer`).
- **Offline Persistence:** **Room** (`calculator_history.db`, v4 with `calculation_history`, `chains_sheets`, `chains_lines`, `tax_presets`, `financial_scenarios`, `currency_profiles`, and `currency_rates` + explicit `MIGRATION_2_3` & `MIGRATION_3_4`) + **Jetpack DataStore Preferences** + `SavedStateHandle`.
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
| **[PRIVACY_POLICY.md](PRIVACY_POLICY.md)** | Users & Play Console | Offline data safety disclosure and permission summary |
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

# Build a Play Store Android App Bundle (.aab)
KEYSTORE_PATH=/path/to/upload.jks STORE_PASSWORD=... KEY_PASSWORD=... ./gradlew :app:bundleRelease

# Generate SHA-256 checksums for GitHub Release notes
sha256sum app/build/outputs/apk/release/app-release.apk app/build/outputs/bundle/release/app-release.aab
```

> Never commit `.jks`, `.keystore`, or `keystore.properties` files, and never modify `debug.keystore`, `debug.keystore.base64`, or the `signingConfigs` in `app/build.gradle.kts`. See [AGENTS.md](AGENTS.md) for all environment guardrails.

---

## Usage Guide

| Action | Gesture / Input |
| :--- | :--- |
| **Enter / Exit One-Handed Mode** | Double-tap `=` on an empty display (or tap outside / **Full screen** pill / Back) |
| **Resize One-Handed Window** | Drag the glowing top inner corner grip (`58%`–`90%`); double-tap grip to reset to `76%` |
| **Switch Left / Right Hand** | Tap the side-gutter chevron button or configure in **Settings → One-handed side** |
| **Open History** | Swipe down on the display card (or tap **History** in the `>= 840dp` side rail / medium two-pane Modes sheet) |
| **Close History** | Swipe up inside History, tap the **Close** (`×`) button, press Back, or toggle the rail item |
| **Delete Last Character** | Tap `⌫` or swipe left/right across the expression text |
| **Clear Expression (`AC` / `C`)** | Tap `AC` (shown when empty) / `C` (shown while editing, showing a result, or on error), or long-press `⌫` |
| **Decimal Point (`.` / `,`)** | Long-press the `0` key (marked with a bottom-right decimal legend) |
| **Parentheses `( )` / Sign Toggle `+/−`** | Tap Row 1, Column 2 (`( )` by default; switch to `+/−` in **Settings → Extra keypad key**) |
| **Copy / Paste Expression** | Tap the result line to copy, or long-press the display surface for Copy / Paste |
| **Memory Recall / Clear** | Tap `mr` or the `m = ...` chip to recall; tap `mc` or long-press the chip to clear |
| **Open Modes & Chains** | Tap the Modes grid icon in the calculator display top bar (or use the `>= 840dp` side rail) |
| **About & Indie Support** | Open **Settings** and tap the Info icon or **About Recall** row |

---

## Project Structure

```text
app/src/main/java/com/example/
├── MainActivity.kt                      # Edge-to-edge ComponentActivity host
├── domain/
│   ├── CalculatorEngine.kt              # Pure Kotlin BigDecimal recursive-descent engine
│   ├── CalculatorModels.kt              # ThemeMode, AppSettings, HistoryEntry, CalculationResult
│   ├── ChainsGraphEvaluator.kt          # Pure Kotlin DAG evaluator, cycle guard & pin-on-delete
│   ├── ChainsModels.kt                  # ExprToken, ChainLine, ChainSheet, ChainDependencyEdge
│   ├── ChainTokenCodec.kt               # Zero-dependency versioned token serializer for Room
│   ├── NumberFormatter.kt               # Grouping styles, precision rounding, scientific fallback
│   └── modes/                           # AppMode, FinancialSolvers, UnitCatalog, CurrencyEngine, DateTimeSolvers, HealthAndStatSolvers
├── data/
│   ├── AppContainer.kt                  # Thread-safe manual DI container
│   ├── CalculatorDatabase.kt            # Room DB v4 + MIGRATION_1_2 + MIGRATION_2_3 + MIGRATION_3_4
│   ├── ChainsDao.kt & ChainsEntities.kt # Normalized chains_sheets & chains_lines (FK cascade)
│   ├── ChainsRepository.kt              # Reactive multi-sheet Flow & atomic save/delete
│   ├── HistoryDao.kt & HistoryEntity.kt # Room entity & capped descending queries
│   ├── HistoryRepository.kt             # Domain mapping, insert/delete/restore/prune
│   ├── SettingsDataStore.kt           # Preferences DataStore + session/memory/Chains/Modes flags
│   └── modes/                           # Financial & Currency Room entities, DAOs & repositories
└── ui/
    ├── CalculatorApp.kt                 # Root Scaffold, adaptive layout, onboarding & snackbars
    ├── CalculatorViewModel.kt           # StateFlow reducer, optimistic settings sync, actions
    ├── CalculatorUiState.kt             # Immutable state, CalculatorAction, CalculatorFeedback
    ├── chains/                          # ChainsScreen, ChainsViewModel, ChainsCanvas, ChainsDock, ChainsSheetsDrawer, ChainsArtwork
    ├── modes/                           # ModesLauncherSheet, ModesNavigationRail, FinancialScreen, ConverterScreen, DateTimeScreen, QuickStatScreen, ModesCharts
    ├── components/                      # CalculatorDisplay, CalculatorKeypad, TactileKeycapButton, KeycapVectorGlyphs, OneHandedContainer, TactileFeedback, Keyboard, Clipboard
    ├── history/HistoryScreen.kt         # Date-grouped history panel & swipe-up dismiss
    ├── settings/SettingsScreen.kt       # Grouped Material 3 preferences & palette swatches
    ├── about/AboutScreen.kt             # App identity, privacy badge, GitHub/email, licenses & UPI tip jar
    ├── onboarding/OnboardingOverlay.kt  # First-run welcome sheet & spotlight coach marks
    └── theme/                           # Color.kt, Theme.kt, Type.kt
```
