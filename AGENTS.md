# AGENTS.md — AI Assistant Context & Conventions

This guide gives AI coding assistants exact repository context, architectural invariants, and environment constraints for **Recall**.

---

## 1. Project Identity & Environment Rules

- **App Name:** `Recall` (synced across `app/src/main/res/values/strings.xml`, `settings.gradle.kts`, and `metadata.json`).
- **Package / IDs:** `namespace = "com.example"`, `applicationId = "com.aistudio.basiccalc.qvxrmk"`. Do **not** rename `com/example/` packages or change `applicationId`.
- **SDK & Versions:** `minSdk = 26`, `compileSdk = 37`, `targetSdk = 37`, AGP `9.1.1`, Kotlin `2.4.21`, Java `11`. Do **not** alter SDK, AGP, or Kotlin plugin versions unless explicitly asked.
- **Version Catalog (`gradle/libs.versions.toml`):** Convert kebab-case aliases to dot-notation in `app/build.gradle.kts` (e.g., `androidx-core-ktx` → `libs.androidx.core.ktx`). Keep unused dependencies commented out to minimize APK size.
- **Build & Test Commands:**
  - Verify compilation: `./gradlew :app:assembleDebug` (or `compile_applet`).
  - Run tests: `./gradlew :app:testDebugUnitTest --console=plain`.
  - **No Emulator / ADB:** Never create `androidTest/` instrumented tests, Espresso tests, or run `adb` commands. Use Robolectric + `ui-test-junit4`.
- **Forbidden Mutations:**
  - Never create or modify `local.properties`.
  - Never delete or rename `build.gradle.kts`, `app/build.gradle.kts`, `settings.gradle.kts`, or `AndroidManifest.xml`.
  - Never modify `debug.keystore`, `debug.keystore.base64`, `signingConfigs`, or `buildTypes.*.signingConfig`.
  - Never remove `"MAJOR_CAPABILITY_SERVER_SIDE_GEMINI_API"` from `metadata.json`.
  - Keep `metadata.json` `"name"` identical to `<string name="app_name">` in `strings.xml`.

---

## 2. Architecture & Domain Invariants

- **Unidirectional Data Flow (MVVM):** User actions flow as `CalculatorAction` into `CalculatorViewModel.onAction(...)`, emitting immutable `CalculatorUiState` (`StateFlow`) and one-shot `CalculatorFeedback` (`SharedFlow`).
- **Manual DI (`AppContainer.kt`):** Use constructor injection and `AppContainer`—do not introduce Hilt/Dagger unless explicitly requested.
- **Pure-Kotlin `BigDecimal` Math (`domain/`):**
  - Never use `Double` or `Float` for calculations or memory operations. Both `CalculatorEngine` and `CalculatorViewModel.handleMemoryDelta` must use `BigDecimal` with `MathContext(34, RoundingMode.HALF_UP)`.
  - Keep `domain/` free of `android.*` imports.
  - Maintain edge-case guards: `isSingleNumberLiteral` filtering in `shouldShowLivePreview`, `expression.length + 2 <= MAX_EXPRESSION_LENGTH` when auto-inserting `×` after `)`/`%`, clearing `lastResultExact = null` on recall/paste/history load, and overriding error states cleanly on paste.
- **Optimistic DataStore Overrides (`CalculatorViewModel.kt`):**
  - When updating any mutable setting rapidly (theme, dynamic color, haptics, sound, separator style, keep screen on, history enabled/auto-delete, one-handed side/scale, onboarding flags), update `currentSettings` immediately and set the corresponding typed pending field via `launchSettingsWrite(...)`. Clear each field in `mergeIncomingSettings(...)` only once `settingsFlow` confirms that exact value.
  - Keep `hasModifiedSession = true` before early returns in `handleClearAll()`.
  - Keep `formattedMemory` formatted with `currentSettings.decimalPrecision` and `effectiveLocale` while keeping `memoryValue` at full 34-digit `BigDecimal` internal precision.
- **Permissions & Tactile Feedback (`TactileFeedback.kt`):**
  - Only `android.permission.VIBRATE` (install-time, no runtime prompt) is declared in `AndroidManifest.xml`.
  - Route keypad/chip/gesture haptics and bundled key sound through `LocalTactileFeedback.current` (`VibratorManager` + `SoundPool` with `USAGE_GAME`, respecting `RINGER_MODE_NORMAL` and `STREAM_MUSIC > 0`) with `View.performHapticFeedback` fallback when null.

---

## 3. UI, Compose & Gesture Invariants

- **Material 3 & Local Assets:**
  - Never hardcode hex colors inside Composables; consume `MaterialTheme.colorScheme` or `LocalCalculatorKeyColors.current`.
  - Use bundled local `.ttf` fonts (`res/font/outfit.ttf`, `res/font/inter.ttf`)—no Downloadable Fonts.
  - Keep all user-visible text in `res/values/strings.xml`.
  - Keep `androidx.compose.animation.AnimatedVisibility` explicitly qualified inside `Box` nested inside `RowScope` (`CalculatorDisplay.kt`) to avoid `RowScope` receiver shadowing.
- **GPU One-Handed Mode (`OneHandedContainer.kt`):**
  - Transform `one_handed_frame` solely via `graphicsLayer` (`scaleX`, `scaleY`, `translationX`, `translationY`) so inner views never re-measure or reflow text.
  - Keep `SettingsScreen` and `HistoryPanel` *inside* `OneHandedContainer` for single-pane layouts (passing `applyWindowInsets = false` to `SettingsScreen` when embedded in the root `Scaffold`).
  - Keep the `PointerEventPass.Final` `pointerInput` barrier on `one_handed_frame` (after `graphicsLayer`, active only when `active == true`) so missed keypad taps never fall through to `one_handed_backdrop`.
  - Keep `RESIZE_HANDLE_OUTSET = 32.dp` so the `48.dp` corner grip never steals taps from `SettingsScreen`'s Back button.
- **History Swipe Direction (`HistoryScreen.kt`):**
  - Display opens History on **swipe down**; History dismisses on **swipe up** (`history_header`, `history_drag_handle`, empty/disabled states, and bottom overscroll of `history_list`). Keep the zero-division guard `(dismissThresholdPx * 2.6f).coerceAtLeast(1f)`.
- **Accessibility & `testTag`s:**
  - Enforce `>= 48.dp` touch targets on all interactive controls (`minimumInteractiveComponentSize()` or `IconButton`).
  - Keep existing `snake_case` `testTag` identifiers intact and document additions in `TESTING.md`.
- **Onboarding Backdrop Semantics (`OnboardingOverlay.kt`):**
  - Keep the welcome overlay scrim `.clickable(onClick = {})` on a sibling `Box` behind `onboarding_welcome_card` rather than on a parent wrapper so card semantics are never swallowed.
- **Flat Borderless Keypad & Static Memory Controls (`CalculatorKeypad.kt`, `Color.kt`, `Theme.kt`):**
  - Render all 24 keypad keys with the single zero-elevation, zero-shadow, borderless `CalcKeyButton` composable (`shadowElevation = 0.dp`, `tonalElevation = 0.dp`, no perimeter stroke), adaptive squircle corners, `0.955×` scale-down (`60ms` down / `110ms` up) with instant fill shift, **Regular weight (`FontWeight.Normal`)** throughout the calculator face, generous typography (`40..48sp` digits, `00`, `C`, & `( )`; `45..54sp` operators/`%`/`=`; `36..42sp` `AC`/memory/`+/−`; `34..42sp` decimal legend inside `0`), and immediate touch-down haptics/sound via `PressInteraction.Press` (with TalkBack fallback).
  - Keep memory keys (`mc`, `m+`, `m−`, `mr`) visually static, dot-free, and centered at **95%** of all other button dimensions (`MemoryKeyCell`), and keep `memory_indicator_chip` flat, borderless, and dot-free.
  - Keep Clear (`AC` / `C`) as a bold Braun-inspired solid signal crimson/terracotta keycap with `#FFFFFF` ink across every theme, decoupled from Nordic/Obsidian `errorContainer` tokens. Pass `showAllClear = isCalculationEmpty` independently of `isCalculationEmpty` (which gates the single-pane double-tap `=` shortcut).
  - Keep the decimal point integrated into `key_0` (tap = `0`, long-press = decimal separator with bottom-right legend), and render Row 1 Column 2 from `settings.secondaryKeyAction` (`key_parentheses` by default, switchable to `key_plus_minus` in Settings).
