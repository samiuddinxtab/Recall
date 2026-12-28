# Contributing to Recall

Thank you for contributing to **Recall**! This guide outlines our development workflow, code conventions, and pull-request checklist.

---

## 1. Getting Started

1. Ensure **JDK 11+** and **Android SDK Platform 37** (`ANDROID_SDK_ROOT`) are available in your environment.
2. **Do not** create `local.properties` or alter signing configs (`debug.keystore`, `signingConfigs` in `app/build.gradle.kts`).
3. Create a focused branch from `main` for your feature or fix (e.g., `fix/one-handed-resize-bounds`, `feat/scientific-constants`).

---

## 2. Coding & UI Standards

### Kotlin & Architecture
- **Pure Kotlin Math:** Keep mathematical evaluation inside `domain/` (`CalculatorEngine`, `NumberFormatter`) with zero Android imports. Always use `BigDecimal` (`MathContext(34, HALF_UP)`)—never `Double` or `Float`—for numerical operations.
- **Unidirectional Data Flow:** Dispatch UI intents through `CalculatorAction` and expose immutable state via `CalculatorUiState` (`StateFlow`) and `CalculatorFeedback` (`SharedFlow`).
- **Keep Files Modular:** Prefer focused files under ~500 lines and avoid `Any` or unsafe casts.

### Jetpack Compose & Material 3
- **Tokens Over Hardcoding:** Read colors from `MaterialTheme.colorScheme` or `LocalCalculatorKeyColors.current`, typography from `CalculatorTypography`, and user-facing strings from `app/src/main/res/values/strings.xml`.
- **Accessibility:**
  - Every `Image`, `Icon`, or `IconButton` requires a meaningful `contentDescription` (or `null` if purely decorative inside a labeled container).
  - Preserve `>= 48.dp × 48.dp` touch targets (`IconButton`, `minimumInteractiveComponentSize()`, or `heightIn(min = 48.dp)`).
- **Testability:** Assign `snake_case` `Modifier.testTag(...)` identifiers to all new interactive components and document them in [TESTING.md](TESTING.md).
- **Adaptive Layouts:** Verify UI across both portrait phone (`w411dp-h891dp-mdpi`), one-handed mode, and wide/two-pane breakpoints (`>= 600.dp`).

---

## 3. Testing & Verification Requirements

Before opening a pull request or merging changes:

1. **Run the full test suite:**
   ```bash
   ./gradlew :app:testDebugUnitTest --console=plain
   ```
2. **Verify debug build compilation:**
   ```bash
   ./gradlew :app:assembleDebug
   ```
3. **Add targeted tests** for bug fixes or new features:
   - Math/formatting logic → `app/src/test/java/com/example/domain/CalculatorEngineTest.kt`
   - Room queries/migrations → `app/src/test/java/com/example/data/HistoryDatabaseRobolectricTest.kt`
   - End-to-end Compose flows → `app/src/test/java/com/example/ui/CalculatorAppRobolectricTest.kt`

---

## 4. Commit & Documentation Hygiene

- Use clear, scoped commit prefixes (`feat:`, `fix:`, `perf:`, `docs:`, `test:`, `refactor:`).
- Update [CHANGELOG.md](CHANGELOG.md) under `[Unreleased]` for any user-visible feature, behavior change, or bug fix.
- Update [DESIGN_SYSTEM.md](DESIGN_SYSTEM.md), [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md), or [docs/GESTURES_AND_NAVIGATION.md](docs/GESTURES_AND_NAVIGATION.md) whenever modifying color tokens, gestures, or persistence schemas.
