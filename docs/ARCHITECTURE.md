# Architecture — Recall

**Recall** follows **MVVM with Unidirectional Data Flow (UDF)** and strict separation between pure-Kotlin domain math, local persistence repositories, and declarative Jetpack Compose UI.

---

## 1. Layer Diagram

```text
┌──────────────────────────────────────────────────────────────────────┐
│                         UI Layer (Jetpack Compose)                   │
│  MainActivity ─▶ CalculatorApp ─▶ OneHandedContainer                 │
│     ├─ CalculatorDisplay / CalculatorKeypad / HardwareKeyboardHandler│
│     ├─ HistoryPanel (HistoryScreen.kt)                               │
│     ├─ SettingsScreen                                                │
│     └─ OnboardingOverlay (Welcome + Spotlight Coach Marks)           │
└───────────────────────────────┬──────────────────────▲───────────────┘
          CalculatorAction      │                      │ StateFlow<CalculatorUiState>
                                ▼                      │ SharedFlow<CalculatorFeedback>
┌──────────────────────────────────────────────────────┴───────────────┐
│                   Presentation Layer (ViewModel)                     │
│  CalculatorViewModel + SavedStateHandle                              │
└──────────────┬───────────────────────────────────────┬───────────────┘
               │                                       │
               ▼                                       ▼
┌──────────────────────────────┐        ┌──────────────────────────────┐
│     Domain Layer (Pure KT)   │        │      Data Layer (Local)      │
│  • CalculatorEngine          │        │  • AppContainer (Manual DI)  │
│  • NumberFormatter           │        │  • HistoryRepository (Room)  │
│  • CalculatorModels          │        │  • SettingsRepository        │
└──────────────────────────────┘        │    (Preferences DataStore)   │
                                        └──────────────────────────────┘
```

---

## 2. Domain Layer (`app/src/main/java/com/example/domain/`)

Zero Android dependencies—runs identically on JVM unit tests and Android runtime.

- **`CalculatorEngine.kt`**:
  - Recursive-descent parser (`MAX_PARSER_DEPTH = 64`, `MAX_EXPRESSION_LENGTH = 200`, `MAX_EVALUATION_LENGTH = 512`) using `MathContext(34, RoundingMode.HALF_UP)` (IEEE `decimal128`) internally.
  - Phone-calculator percentage semantics (`50% = 0.5`, `200 + 10% = 220`, `200 × 10% = 20`), parentheses auto-closing, implicit multiplication (checking `expression.length + 2 <= MAX_EXPRESSION_LENGTH` when auto-inserting `×` after `)` or `%`), unary signs, and duplicate operator collapsing (`5++3` → `5+3`).
  - `shouldShowLivePreview` ignores standalone signed or scientific literals via `isSingleNumberLiteral` so plain numbers do not emit preview noise or duplicate history rows.
  - Extracts trailing binary operands (`RepeatedOperation`) for repeated `=` evaluation.
- **`NumberFormatter.kt`**:
  - Formats expressions and results across 6 grouping styles (`INDIAN`, `LOCALE`, `COMMA`, `SPACE`, `PERIOD`, `NONE`) and 5 precision modes (`AUTO`, `FIXED_2`..`FIXED_8`), converting `-0` to `0` and falling back cleanly to scientific notation when needed.
  - Sanitizes clipboard pastes (`sanitizePasteInput`).
- **`CalculatorModels.kt`**:
  - Defines `ThemeMode`, `DecimalPrecision`, `SeparatorStyle`, `HistoryAutoDelete`, `OneHandedSide`, `AppSettings` (`MIN/DEFAULT/MAX_ONE_HANDED_SCALE`), `HistoryEntry`, `CalculationError`, `CalculationResult`, and `RepeatedOperation`.

---

## 3. Data Layer (`app/src/main/java/com/example/data/`)

- **`AppContainer.kt`**: Thread-safe singleton manual dependency container providing `database`, `historyRepository`, `settingsRepository`, and `calculatorEngine`.
- **`CalculatorDatabase.kt` & `HistoryDao.kt`**:
  - SQLite Room database (`calculator_history.db`, version `2`) with `HistoryEntity` (`id`, `expression`, `result`, `timestampMillis`).
  - `MIGRATION_1_2` adds `index_calculation_history_timestampMillis` for fast descending queries (`LIMIT 500`) and retention pruning (`deleteOlderThan`).
- **`HistoryRepository.kt`**: Reactive `historyFlow: Flow<List<HistoryEntry>>` and suspend mutations (`addEntry`, `deleteEntry`, `restoreEntry`, `clearAll`, `pruneOlderThanDays`).
- **`SettingsDataStore.kt` (`SettingsRepository`)**:
  - Backed by Preferences DataStore (`calculator_preferences`) with `IOException -> emptyPreferences()` fault recovery.
  - Persists preferences (`AppSettings`), memory (`MEMORY_VALUE` via compact `stripTrailingZeros().toString()`), and active session snapshot (`EXPRESSION`, `IS_RESULT_DISPLAYED`, `LAST_RESULT_CANONICAL`).

---

## 4. Presentation Layer (`CalculatorViewModel` & `CalculatorUiState`)

- **Process-Death & Restart Recovery**:
  - `SavedStateHandle` immediately restores `saved_expression`, `saved_result_displayed`, `saved_last_result_canonical`, `saved_error`, `saved_repeat_*`, and `saved_one_handed_mode`.
  - Durable DataStore restoration (`restorePersistedSession`) runs asynchronously and yields to user edits via `hasModifiedSession` and `hasModifiedMemory` (`hasModifiedSession = true` is set before early returns in `handleClearAll`).
- **Memory & Clipboard Precision Edge Cases**:
  - `handleMemoryDelta` computes `m+` / `m−` using `MEMORY_MATH_CONTEXT` (`MathContext(34, RoundingMode.HALF_UP)`) to avoid unbounded `BigDecimal` expansion on repeating decimals.
  - `handlePaste` replaces the expression when `hadError` is true; `handleMemoryRecall`, `handlePaste`, and `handleLoadHistoryEntry` explicitly clear `lastResultExact = null`.
- **Optimistic Settings Synchronization**:
  - Rapid setting writes update `currentSettings` immediately and record typed pending overrides (`pendingThemeMode`, `pendingOneHandedSide`, `pendingOneHandedScale`, `pendingOnboardingCompleted`, `pendingOneHandedTipSeen`), cleared inside `observeSettings()` only once `settingsFlow` confirms the matching value.
- **Render & Allocation Optimization**:
  - History date grouping caches `(rawHistoryEntries, currentDate, locale)` so key presses never recompute date buckets.
  - No-op keypad actions (when neither the expression nor `currentError` changes) skip redundant `persistAndEmit()` calls.
