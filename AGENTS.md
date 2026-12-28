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
  - When updating settings rapidly (theme, one-handed side/scale, onboarding flags), update `currentSettings` immediately and set the typed pending field (`pendingThemeMode`, `pendingOneHandedSide`, `pendingOneHandedScale`, `pendingOnboardingCompleted`, `pendingOneHandedTipSeen`). Clear each field in `observeSettings()` only once `settingsFlow` confirms that exact value.
  - Keep `hasModifiedSession = true` before early returns in `handleClearAll()`.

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
