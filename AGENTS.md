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
  - When updating any mutable setting rapidly (theme, dynamic color, haptics, sound, memory pulse, separator style, keep screen on, history enabled/auto-delete, one-handed side/scale, secondary key action, separate decimal key, vector keycap glyphs, onboarding flags), update `currentSettings` immediately and set the corresponding typed pending field via `launchSettingsWrite(...)`. Clear each field in `mergeIncomingSettings(...)` only once `settingsFlow` confirms that exact value.
  - Keep `hasModifiedSession = true` before early returns in `handleClearAll()`.
  - Keep `formattedMemory` formatted with `currentSettings.decimalPrecision` and `effectiveLocale` while keeping `memoryValue` at full 34-digit `BigDecimal` internal precision.
- **Permissions & Tactile Feedback (`TactileFeedback.kt`):**
  - Only `android.permission.VIBRATE` (install-time, no runtime prompt) is declared in `AndroidManifest.xml`.
  - Route keypad/chip/gesture haptics and bundled key sound through `LocalTactileFeedback.current` (`VibratorManager` + `SoundPool` with `USAGE_GAME`, respecting `RINGER_MODE_NORMAL` and `STREAM_MUSIC > 0`) with `View.performHapticFeedback` fallback when null.

---

## 3. UI, Compose & Gesture Invariants

- **Material 3 & Local Assets:**
  - Never hardcode hex colors inside Composables; consume `MaterialTheme.colorScheme` or `LocalCalculatorKeyColors.current`.
  - Use the single bundled official Google Sans Flex v6.000 variable font (`res/font/google_sans_flex.ttf`, axes `wght`/`opsz`/`wdth`/`ROND`/`slnt`/`SPAC` + `tnum, lnum`) via `LocalCalculatorFonts.current` in `Type.kt`—no Downloadable Fonts and no re-introduced static font files.
  - Keep all user-visible text in `res/values/strings.xml`.
  - Keep `androidx.compose.animation.AnimatedVisibility` explicitly qualified inside `Box` nested inside `RowScope` (`CalculatorDisplay.kt`) to avoid `RowScope` receiver shadowing.
- **GPU One-Handed Mode (`OneHandedContainer.kt`):**
  - Transform `one_handed_frame` solely via `graphicsLayer` (`scaleX`, `scaleY`, `translationX`, `translationY`) so inner views never re-measure or reflow text.
  - Keep `SettingsScreen` and `HistoryPanel` *inside* `OneHandedContainer` for single-pane layouts (passing `applyWindowInsets = false` to `SettingsScreen` when embedded in the root `Scaffold`).
  - Keep the `PointerEventPass.Final` `pointerInput` barrier on `one_handed_frame` (after `graphicsLayer`, active only when `active == true`) so missed keypad taps never fall through to `one_handed_backdrop`.
  - Keep `RESIZE_HANDLE_OUTSET = 32.dp` so the `48.dp` corner grip never steals taps from `SettingsScreen`'s Back button.
- **History Swipe Direction (`HistoryScreen.kt`):**
  - Display opens History on **swipe down**; History dismisses on **swipe up** via a stationary untranslated outer `Box` (`PointerEventPass.Initial` + `lazyListState.canScrollForward`, avoiding `graphicsLayer.translationY` coordinate feedback loops). Keep the zero-division guard `(dismissThresholdPx * 2.6f).coerceAtLeast(1f)`.
- **Accessibility & `testTag`s:**
  - Enforce `>= 48.dp` touch targets on all interactive controls (`minimumInteractiveComponentSize()` or `IconButton`).
  - Keep existing `snake_case` `testTag` identifiers intact and document additions in `TESTING.md`.
- **Onboarding Backdrop Semantics (`OnboardingOverlay.kt`):**
  - Keep the welcome overlay scrim `.clickable(onClick = {})` on a sibling `Box` behind `onboarding_welcome_card` rather than on a parent wrapper so card semantics are never swallowed. Welcome picker displays Braun, Tactile Keycap, Nordic Slate, and AMOLED Black in a 2×2 grid.
- **Keypad Themes & Static Memory Controls (`CalculatorKeypad.kt`, `TactileKeycapButton.kt`, `KeycapVectorGlyphs.kt`, `Color.kt`, `Theme.kt`):**
  - Standard themes (7 of 8) render all 24 keypad keys with the single zero-elevation, zero-shadow, borderless `CalcKeyButton` composable (`shadowElevation = 0.dp`, `tonalElevation = 0.dp`, no perimeter stroke), adaptive squircle corners, `0.955×` scale-down (`55ms` down / `165ms` up) with smooth `animateColorAsState` fill interpolation (`indication = null`), **Regular weight (`FontWeight.Normal`)** throughout the calculator face, generous typography, and immediate touch-down haptics/sound via `PressInteraction.Press` (with TalkBack fallback).
  - Curated **`ThemeMode.TACTILE_KEYCAP`** opts into the 3D sculpted mechanical keycap renderer (`TactileKeycapButton` with `ContinuousSquircleShape`, extruded skirt, vertical face gradient, top bevel rim, compressing multi-pass shadow, spring travel read inside `Canvas`/`graphicsLayer`, `indication = null`, unified `onPressDown` actuation via `LocalTactileFeedback`, and dialed-up `ROND = 88f` font roundness). Its full custom rounded vector glyph set (`KeycapVectorGlyphs.kt`, 27 enum entries covering every key including `0–9`, `00`, standalone decimal, `AC`/`C`, `( )`/`+/−`, `.`/`,`, operators, memory row, and `⌫`) is controlled by `settings.useVectorKeycapGlyphs` (default `true`, editable in Settings only when `TACTILE_KEYCAP` is active).
  - Keep memory keys (`mc`, `m+`, `m−`, `mr`) visually static, dot-free, and centered at **95%** of all other button dimensions (`MemoryKeyCell`), and keep `memory_indicator_chip` flat, borderless, and dot-free (ultra-subtle `1.012×` / `4.5%` monochrome luminance pulse on `m+`, `m−`, `mr` when `memoryPulseEnabled` is `true`, skipped on initial reveal and when `MotionDurationScale == 0f`).
  - Keep Clear (`AC` / `C`) as a bold Braun-inspired solid signal crimson/terracotta keycap with `#FFFFFF` ink across every theme (including `TACTILE_KEYCAP`), decoupled from `errorContainer` tokens. Pass `showAllClear = isCalculationEmpty` independently of `isCalculationEmpty` (which gates the single-pane double-tap `=` shortcut).
  - Default bottom row keeps `key_00` and combined `key_0` (tap = `0`, long-press = decimal separator with bottom-right legend). Persisted `settings.separateDecimalKey` (`false` default) switches it to standalone `key_0` + `key_decimal` directly to its right. Row 1 Column 2 renders from `settings.secondaryKeyAction` (`key_parentheses` by default, switchable to `key_plus_minus` in Settings).
- **Chains Reactive Scratchpad (`ui/chains/`, `domain/Chains*.kt`, `data/Chains*.kt`):**
  - Keep `ChainsGraphEvaluator` and `ChainTokenCodec` pure Kotlin (zero `android.*` imports, `MathContext(34, RoundingMode.HALF_UP)` direct token evaluation — never collapse negative references or hit `CalculatorEngine`'s 512-char string cap).
  - Keep `CalculatorDatabase` at **version 4** with explicit `MIGRATION_2_3` and `MIGRATION_3_4` preserving `calculation_history` rows; `chains_lines` references `chains_sheets(id)` with `ON DELETE CASCADE`, and `currency_rates` references `currency_profiles(id)` with `ON DELETE CASCADE`.
  - Keep `ChainsCanvas` connector arrows and drag-and-drop ghosts in **canvas-local coordinates** (`localBoundingBoxOf` / `localPositionOf`), never `positionInRoot()`, so positions stay pixel-exact inside `OneHandedContainer` scaling.
  - Keep `pendingGuideDismissed` optimistic override in `ChainsViewModel` and guard `GuideBannerCard` behind `state.isLoaded && state.showGuideBanner` with scroll-to-0 on initial reveal so `LazyColumn` never anchors past the banner.
  - Render bundled editorial artwork (`img_chains_empty`, `img_chains_sheets_empty`, `img_chains_guide_banner`, `img_financial_empty`, `img_currency_travel`, `img_everyday_empty`) via `coil.compose.AsyncImage` (`libs.coil.compose` enabled) and consume `linkAccent`, `linkContainer`, `onLinkContainer` from `LocalCalculatorKeyColors` (never hardcoded hex colors).
  - Keep the `CalculatorDisplay` top action row minimal: `[Memory chip (left)]` + icon-only `action_open_modes` (`Icons.Rounded.GridView`, hidden when the `>= 840dp` `ModesNavigationRail` is shown) + `action_open_settings`—no History icon, no Chains icon, and no written `"Modes"` label.
  - Keep two-pane History **closed by default**, opening on the **left** (`260.dp..380.dp`) beside the interactive **right** Calculator (`isHistoryBlockingCalculator = showHistoryView && !isTwoPaneSnapshot`), toggled via display swipe-down, `rail_action_history` (`>= 840dp`), or scrollable `ModesLauncherSheet` (`modes_sheet_history_item` at `600..839dp`).
  - Keep `NumberFormatter` free of orphan `\u200B` break hints and trailing `\u200A` hair spaces on trailing binary operators (`50,000+50,000+`) until a right operand follows; route `CalculatorDisplay` overflow through pure `ExpressionLayoutPlanner` (locked `52sp` / `0sp` tracking / `includeFontPadding = false` `SINGLE_LINE` with synchronous measured `baselinePivotY` GPU scaling down to `36sp` multi-term or `28sp` unbroken standalone, `padding(end = 15.dp)` on the outer container, operand-safe `TWO_LINE` `36→32→28sp` with steady `maxTwoLineHeightSp` bottom-aligned container, `SCROLL_LINE` matching smallest 2-line size at `baseSingleLineHeightSp`), render live `SINGLE_LINE`/`TWO_LINE` typing via pure `Text` while keeping `BasicTextField` (`singleLine = maxLines == 1`) synced for hold-cursor/selection/`SCROLL_LINE`/semantics, keep a static modifier chain, and key `AnimatedContent` solely on `ResultDisplayMode` (never `primaryResultText`).
