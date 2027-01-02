# Architecture — Recall

**Recall** follows **MVVM with Unidirectional Data Flow (UDF)** and strict separation between pure-Kotlin domain math, local persistence repositories, and declarative Jetpack Compose UI.

---

## 1. Layer Diagram

```text
┌──────────────────────────────────────────────────────────────────────┐
│                         UI Layer (Jetpack Compose)                   │
│  MainActivity ─▶ CalculatorApp ─▶ OneHandedContainer                 │
│     ├─ CalculatorDisplay / CalculatorKeypad / HardwareKeyboardHandler│
│     ├─ TactileKeycapButton / KeycapVectorGlyphs / LocalCalculatorFonts │
│     ├─ TactileFeedbackController (LocalTactileFeedback)              │
│     ├─ ChainsScreen (Canvas, Dock, CursorStrip, SheetsDrawer, Art)   │
│     ├─ Modes UI (ModesLauncherSheet, ModesNavigationRail,            │
│     │    FinancialScreen, ConverterScreen, DateTimeScreen, QuickStat)│
│     ├─ HistoryPanel (HistoryScreen.kt)                               │
│     ├─ SettingsScreen / AboutScreen                                  │
│     └─ OnboardingOverlay (Welcome + Spotlight Coach Marks)           │
└───────────────────────────────┬──────────────────────▲───────────────┘
      CalculatorAction /        │                      │ StateFlow<*UiState>
     Chains / Modes Actions     ▼                      │ SharedFlow<*Feedback>
┌──────────────────────────────────────────────────────┴───────────────┐
│                   Presentation Layer (ViewModels)                    │
│  CalculatorViewModel │ ChainsViewModel │ Financial/Converter/Everyday│
└──────────────┬───────────────────────────────────────┬───────────────┘
               │                                       │
               ▼                                       ▼
┌──────────────────────────────┐        ┌──────────────────────────────┐
│     Domain Layer (Pure KT)   │        │      Data Layer (Local)      │
│  • CalculatorEngine          │        │  • AppContainer (Manual DI)  │
│  • ChainsGraphEvaluator      │        │  • HistoryRepository (Room)  │
│  • ChainTokenCodec           │        │  • Chains / Financial /      │
│  • NumberFormatter           │        │    CurrencyRepos (Room v4)   │
│  • Financial/Unit/Currency/  │        │  • SettingsRepository        │
│    DateTime/QuickStat Solvers│        │    (Preferences DataStore)   │
└──────────────────────────────┘        └──────────────────────────────┘
```

---

## 2. Domain Layer (`app/src/main/java/com/example/domain/`)

Zero Android dependencies—runs identically on JVM unit tests and Android runtime.

- **`CalculatorEngine.kt`**:
  - Recursive-descent parser (`MAX_PARSER_DEPTH = 64`, `MAX_EXPRESSION_LENGTH = 200`, `MAX_EVALUATION_LENGTH = 512`) using `MathContext(34, RoundingMode.HALF_UP)` (IEEE `decimal128`) internally.
  - Phone-calculator percentage semantics (`50% = 0.5`, `200 + 10% = 220`, `200 × 10% = 20`), parentheses auto-closing, smart single-key `appendParenthesis` toggle, `toggleSign` (`+/−`) with negative paren wrapping/unwrapping and scientific notation awareness, implicit multiplication (checking `expression.length + 2 <= MAX_EXPRESSION_LENGTH` when auto-inserting `×` after `)` or `%`), unary signs, and duplicate operator collapsing (`5++3` → `5+3`).
  - `shouldShowLivePreview` ignores standalone signed or scientific literals via `isSingleNumberLiteral` so plain numbers do not emit preview noise or duplicate history rows.
  - Extracts trailing binary operands (`RepeatedOperation`) for repeated `=` evaluation.
- **`NumberFormatter.kt`**:
  - Formats expressions and results across 6 grouping styles (`INDIAN`, `LOCALE`, `COMMA`, `SPACE`, `PERIOD`, `NONE`) and 8 precision modes (`WHOLE`, `UP_TO_2`, `UP_TO_3`, `FIXED_2`, `FIXED_4`, `FIXED_6`, `FIXED_8`, `AUTO`), converting `-0` to `0` and falling back cleanly to scientific notation when needed.
  - Reformats persisted history results (`reformatResultSeparators`) when displaying, copying, or sharing under a changed separator style while leaving recorded decimal digits untouched.
  - Sanitizes clipboard pastes (`sanitizePasteInput`).
- **`CalculatorModels.kt`**:
  - Defines `ThemeMode` (8 themes including curated `TACTILE_KEYCAP`), `DecimalPrecision`, `SeparatorStyle`, `HistoryAutoDelete`, `OneHandedSide`, `SecondaryKeyAction` (`PARENTHESES`, `PLUS_MINUS`), `AppSettings` (including `useVectorKeycapGlyphs = true`, `MIN/DEFAULT/MAX_ONE_HANDED_SCALE`), `HistoryEntry`, `CalculationError`, `CalculationResult`, and `RepeatedOperation`.
- **`ChainsModels.kt`, `ChainTokenCodec.kt`, & `ChainsGraphEvaluator.kt`**:
  - Typed `ExprToken` AST (`NumberLiteral`, `LineRef`, `PinnedValue`, `Operator`, `OpenParen`, `CloseParen`, `Percent`), zero-dependency versioned codec (`\u001F`/`\u001E`), Kahn topological DAG sort, cycle guard (`wouldCreateCycle`), direct 34-digit `BigDecimal` evaluation (avoiding negative-reference string collapse and 512-char limits), phone percent rules, per-line rounding (`EXACT`, `DECIMALS_2`, `WHOLE`), safe `deleteLineAndPinDependents`, and separator-aware `mapNumberTokenForCursor`.
- **`domain/modes/` (`AppMode.kt`, `FinancialSolvers.kt`, `UnitCatalog.kt`, `CurrencyEngine.kt`, `DateTimeSolvers.kt`, `HealthAndStatSolvers.kt`)**:
  - 100% pure-Kotlin offline solvers using `MathContext(34, RoundingMode.HALF_UP)` and `java.time`: hybrid Newton-Raphson + bisection TVM, penny-exact loan amortization, compound interest + APY, bidirectional margin, inclusive/exclusive GST/tax splits, linear/affine unit & SI/IEC data & US/Metric/Imperial cooking conversions, USD-pivot 24-currency cross-rates + Quick-Paste parser, DST-safe intervals & business days, and adult BMI / pace / penny-exact tip split / stackable discount solvers.

---

## 3. Data Layer (`app/src/main/java/com/example/data/`)

- **`AppContainer.kt`**: Thread-safe singleton manual dependency container providing `database`, `historyRepository`, `chainsRepository`, `financialRepository`, `currencyRepository`, `settingsRepository`, and `calculatorEngine`.
- **`CalculatorDatabase.kt`, `HistoryDao.kt`, `ChainsDao.kt`, & `data/modes/ModesDaos.kt`**:
  - SQLite Room database (`calculator_history.db`, version `4`) with `HistoryEntity`, `ChainSheetEntity`, `ChainLineEntity` (`ON DELETE CASCADE` on `sheetId`), `TaxPresetEntity`, `FinancialScenarioEntity`, `CurrencyProfileEntity`, and `CurrencyRateEntity` (`ON DELETE CASCADE` on `profileId`).
  - `MIGRATION_1_2` adds `index_calculation_history_timestampMillis` for fast descending queries (`LIMIT 500`) and retention pruning (`deleteOlderThan`).
  - `MIGRATION_2_3` creates `chains_sheets` and `chains_lines` with indices while preserving all existing `calculation_history` rows.
  - `MIGRATION_3_4` creates `tax_presets`, `financial_scenarios`, `currency_profiles`, and `currency_rates` while preserving all existing history and Chains rows.
- **`HistoryRepository.kt`, `ChainsRepository.kt`, & `data/modes/ModesRepositories.kt`**: Reactive Flows, idempotent baseline seeding (6 tax presets, 24 offline currencies), atomic `@Transaction saveSheetWithLines`, scenario save/undo, and travel profile overrides.
- **`SettingsDataStore.kt` (`SettingsRepository`)**:
  - Backed by Preferences DataStore (`calculator_preferences`) with `IOException -> emptyPreferences()` fault recovery.
  - Persists preferences (`AppSettings`), memory (`MEMORY_VALUE` via compact `stripTrailingZeros().toString()`), active session snapshot (`EXPRESSION`, `IS_RESULT_DISPLAYED`, `LAST_RESULT_CANONICAL`), `ChainsPrefs`, and `ModesPrefs` (last converter category/units/currencies, last BMI unit system, last weekend pattern, custom timezone cities).

---

## 4. Presentation Layer (`CalculatorViewModel` & `CalculatorUiState`)

- **Process-Death & Restart Recovery**:
  - `SavedStateHandle` immediately restores `saved_expression`, `saved_result_displayed`, `saved_last_result_canonical`, `saved_error`, `saved_repeat_*`, and `saved_one_handed_mode`.
  - Durable DataStore restoration (`restorePersistedSession`) runs asynchronously and yields to user edits via `hasModifiedSession` and `hasModifiedMemory` (`hasModifiedSession = true` is set before early returns in `handleClearAll`).
- **Memory & Locale Precision Parity:**
  - `handleMemoryDelta` computes `m+` / `m−` using `MEMORY_MATH_CONTEXT` (`MathContext(34, RoundingMode.HALF_UP)`) to avoid unbounded `BigDecimal` expansion on repeating decimals.
  - `emitState()` formats `formattedMemory` using the active `DecimalPrecision` and `effectiveLocale` (synced via `updateLocale(locale)`), guaranteeing the memory chip matches the main calculation area while preserving full 34-digit internal `BigDecimal` precision.
  - `handlePaste` replaces the expression when `hadError` is true; `handleMemoryRecall`, `handlePaste`, and `handleLoadHistoryEntry` explicitly clear `lastResultExact = null`.
- **Optimistic Settings Synchronization:**
  - Rapid setting writes across all mutable preferences (theme, dynamic color, haptics, sound, separator style, keep screen on, history enabled/auto-delete, one-handed side/scale, secondary keypad key, vector keycap glyphs, onboarding flags) update `currentSettings` immediately and record typed pending overrides cleared inside `mergeIncomingSettings()` only once `settingsFlow` confirms the matching value.
- **Variable Font & Theme-Scoped Keycap Rendering (`Type.kt`, `Theme.kt`, `TactileKeycapButton.kt`, `KeycapVectorGlyphs.kt`):**
  - `LocalCalculatorFonts` provides pre-cached `CalculatorFontPalette` instances (`StandardFontPalette` with `ROND = 25f` and `KeycapFontPalette` with `ROND = 90f`) backed by the single bundled `google_sans_flex.ttf` (`v6.000` Android). Display strings select width buckets dynamically via `displayFamilyForLength(charCount)`.
  - `ThemeMode.TACTILE_KEYCAP` supplies `Keycap3DPalette` on `LocalCalculatorKeyColors`, switching `CalculatorKeypad` to `TactileKeycapButton` (`ContinuousSquircleShape`, extruded skirt, gradient face, top rim, compressing shadow, spring travel). `settings.useVectorKeycapGlyphs` toggles between all-character rounded Canvas vector paths (`KeycapGlyph`, 26 entries) and rounded Google Sans Flex legends.
- **Tactile & Audio Engine (`TactileFeedback.kt`):**
  - Provided via `LocalTactileFeedback` and released on dispose inside `CalculatorApp`.
  - Uses `VibratorManager`/`VibrationEffect` (`USAGE_HARDWARE_FEEDBACK` on API 33+, `VIBRATE` permission) and bundled low-latency `SoundPool` WAV assets (`USAGE_GAME`), triggered immediately on keypad `PressInteraction.Press` (touch-down) with a TalkBack fallback on `onClick` so toggles operate independently of Android's system touch-feedback settings while checking `RINGER_MODE_NORMAL` and `STREAM_MUSIC > 0`.
- **Render & Allocation Optimization:**
  - History date grouping caches `(rawHistoryEntries, currentDate, locale)` so key presses never recompute date buckets.
  - `SupportUpiDialog` generates its 720×720 ZXing QR bitmap asynchronously via `produceState` on `Dispatchers.Default`.
  - No-op keypad actions (when neither the expression nor `currentError` changes) skip redundant `persistAndEmit()` calls.
