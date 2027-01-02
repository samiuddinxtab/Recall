# Testing Guide — Recall

**Recall** uses fast **JVM unit tests** and **Robolectric + Compose UI tests** under `app/src/test/`. Instrumented Android tests (`androidTest/`) and `adb` emulator commands are not used in this workflow—all UI, Room database, DataStore, and domain logic are verified directly on the JVM.

---

## 1. Test Execution Commands

```bash
# Run the complete unit + Robolectric suite (151 tests)
./gradlew :app:testDebugUnitTest --console=plain

# Run a specific test class
./gradlew :app:testDebugUnitTest --tests "com.example.ui.CalculatorAppRobolectricTest" --console=plain

# Run a single test method
./gradlew :app:testDebugUnitTest --tests "com.example.domain.CalculatorEngineTest.percent_phoneCalculatorSemantics" --console=plain

# Verify full debug APK compilation
./gradlew :app:assembleDebug

# Optional: run Android Lint (slower; use only when auditing lint warnings)
./gradlew :app:lintDebug
```

Test results and XML/HTML reports are written to `app/build/test-results/testDebugUnitTest/` and `app/build/reports/tests/testDebugUnitTest/index.html`.

---

## 2. Test Suite Inventory (151 Tests)

| Suite | Environment | Tests | Coverage |
| :--- | :--- | :---: | :--- |
| `domain/CalculatorEngineTest.kt` | Pure JVM | 32 | IEEE `decimal128` accuracy (`0.1+0.2=0.3`), operator precedence, parentheses auto-close, smart `appendParenthesis` toggle, `toggleSign`, cursor/selection-aware editing (`insertDigitAt`, `insertDoubleZeroAt`, `insertDecimalAt`, `insertOperatorAt`, `insertParenthesisAt` selection wrap, `toggleSignAt`, `backspaceAt`), implicit `×` length guard (`MAX_EXPRESSION_LENGTH`), phone percent semantics, duplicate operator collapsing, division by zero, repeated `=`, standalone signed/scientific literal filtering in live preview, `NumberFormatter` Indian/Locale grouping, `formatResult` locale-decimal `FIXED_2` small-value formatting, `formatExpressionWithMapping` canonical/formatted/display index mapping (including non-trailing-whitespace / non-orphan trailing binary operators), `cleanForClipboard`, `reformatResultSeparators`, scientific notation bounds |
| `domain/ChainTokenCodecTest.kt` | Pure JVM | 4 | Versioned zero-dependency token codec round-trip across all `ExprToken` subtypes, empty lists, corrupt record skipping, and unsupported version fallback |
| `domain/ChainsGraphEvaluatorTest.kt` | Pure JVM | 10 | Starter sheet cascade (`10+5=15` → `[15]+100=115` → `117`), negative upstream refs (`10 − [−5] = 15`, `[−5]×[−5]=25`), 20-hop repeating decimal (`1÷3`) with no string cap, diamond DAG topological sort, direct/indirect cycle blocking (`wouldCreateCycle`), upstream `÷0` propagation & recovery, per-line rounding (`DECIMALS_2`), pin-on-delete baking, phone percent semantics (`200+[10]%=220`), cursor separator mapping (`INDIAN`, `PERIOD`, `SPACE` `\u2009`, `NONE`) |
| `domain/modes/FinancialSolversTest.kt` | Pure JVM | 8 | Hybrid Newton-Raphson + bisection TVM solver (`PMT`/`RATE`, `BGN`/`END`, `P/Y`≠`C/Y`, no-sign-change guard), Loan `0%` APR + final-payment exact `0.00` reconciliation + extra payment clamping, Compound Interest APY, Margin `>= 100%` guard, Tax inclusive/exclusive + odd-penny CGST/SGST split, payload codec round-trip |
| `domain/modes/EverydaySolversTest.kt` | Pure JVM | 5 | Affine temperature (`−40°C == −40°F`, `< 0 K` warning), US/Metric/Imperial cooking cups, SI (`1000`) vs IEC (`1024`) data storage, Currency USD-pivot + inverse + Quick-Paste parser, `java.time` leap-year/month-end/DST (`23h`)/`Fri–Sat` business days, adult BMI, penny-exact Tip split sum reconciliation, Stackable vs Additive discounts |
| `data/modes/ModesDatabaseRobolectricTest.kt` | Robolectric (API 36) | 2 | Room v4 idempotent seeding (6 default GST/VAT presets, 24 offline currencies), scenario save/Undo/clear, Travel Rate Profiles, custom rate override & reset to baseline |
| `ui/theme/ThemeContrastTest.kt` | Pure JVM | 4 | Automated WCAG 2.1 contrast assertions across all 7 palettes (`Light`, `Dark`, `AMOLED`, `Braun`, `Nordic`, `Obsidian`, `TactileKeycap`) covering digits, utility, operators, equals, clear, static memory, memory chip, `0.92α` live preview, `>= 1.08:1` digit & `>= 1.12:1` memory separation vs canvas, distinctness from operators, Braun-inspired solid Clear keycap & swatch accuracy, decoupled `error`/`errorContainer` contrast, and **Chains semantic link tokens** (`linkAccent`, `linkContainer`, `onLinkContainer`) |
| `ui/theme/TypographyAndGlyphsTest.kt` | Pure JVM | 4 | `KeycapGlyph` completeness (all digits `0–9`, `00`, standalone decimal, `AC`/`C`, `( )`/`+/−`, operators, memory row, backspace, `forDigit` mapping, `isWidePair`), `CalculatorFontPalette.displayFamilyForLength` width bucket selection & `ROND` roundness (`14f` vs `88f`), and `ThemeMode.TACTILE_KEYCAP.isCuratedPalette` |
| `data/HistoryDatabaseRobolectricTest.kt` | Robolectric (API 36) | 6 | Room insert & newest-first ordering (`timestampMillis DESC, id DESC`), delete & undo restore, `pruneOlderThanDays` cutoff, `MAX_HISTORY_ENTRIES = 500` query limit + SQLite `trimToLimit` enforcement, `clearAll` |
| `data/ChainsDatabaseRobolectricTest.kt` | Robolectric (API 36) | 3 | Atomic `saveSheetWithLines` & token round-trip, `updatedAtMillis DESC` ordering, rename, FK `ON DELETE CASCADE` line cleanup, and explicit `MIGRATION_2_3` + `MIGRATION_3_4` preserving pre-existing `calculation_history` rows |
| `ui/TactileAndKeyboardRobolectricTest.kt` | Robolectric (API 36) | 4 | `TactileFeedbackController` haptic/sound gating & release, `AudioManager` ringer/media-volume status detection, `Shift+=` → `Operator('+')` hardware key fix, `(` / `)` → `Parenthesis`, `NumPadComma`, and `Ctrl+C`/`Ctrl+V` shortcut mapping |
| `ui/ChainsScreenRobolectricTest.kt` | Robolectric + Compose (`w411dp-h891dp-mdpi`) | 4 | Navigation via `action_open_modes` → `mode_item_chains` and back, first-run guide banner load & dismiss, live upstream edit cascade, Undo/Redo, self-link spawning new line below, `Keys`/`Model` dock tab switch, keypad collapse/expand, `FocusedCursorStrip` middle-digit editing (`19|0` → `195` / `295`), pin-on-delete + Undo restore |
| `ui/ModesScreenRobolectricTest.kt` | Robolectric + Compose (`w411dp-h891dp-mdpi`, `w720dp-h800dp-mdpi`, `w900dp-h1000dp-mdpi`) | 5 | Display top-bar icon-only `action_open_modes` + `action_open_settings` verification, `ModesLauncherSheet` & `modes_title_switcher` traversal across Financial / Converter / Date & Time / Quick Stats and back, `>= 840dp` persistent `modes_navigation_rail`, closed-by-default tablet History opening on the left beside an interactive right Calculator, and foldable two-pane History via `modes_sheet_history_item` and display swipe-down |
| `ui/components/ExpressionLayoutPlannerTest.kt` | Pure JVM | 14 | Locked `52sp` baseline-anchored GPU `SINGLE_LINE` (`52→36sp` multi-term, `52→28sp` unbroken standalone), real Google Sans Flex TTF metrics tests for `50,000+500 → 50,000+5,000` and `50,000+50,000+` (including no orphan `+` wrap), operand-safe `TWO_LINE` (`36→32→28sp`), `SCROLL_LINE` (steady `28sp`), 10-digit US/Indian single-line sizing, 24-digit unbroken scrolling, pressing operator after long number, exact Backspace symmetry, compact/result ladders, `maxTwoLineHeightSp`, measured `baselinePivotY`, and zero-width viewport guards |
| `ui/CalculatorAppRobolectricTest.kt` | Robolectric + Compose (`w411dp-h891dp-mdpi`) | 44 | `BuildConfig` `2.0.0` (`versionCode = 3`) verification, arithmetic UI flow, dynamic `AC`/`C` key state transitions, 95% memory key sizing, touch-down (`onPress`) haptic/sound dispatch without release double-firing, dual `0` tap / long-press decimal entry, separate decimal key toggle, default `( )` parentheses & Settings switch to `+/−`, Tactile Keycap theme & `useVectorKeycapGlyphs` Settings gating/toggle, Tactile Keycap `AC`/`C` + `( )`/`+/−` + memory + locale `.`/`,` decimal in vector and Google Sans Flex modes, idle cursor suppression with hold-to-focus expression cursor, constant-height zero-bounce single-line GPU scaling, `50,000+500 → 5,000 → 50,000+` steady container & live-preview updates, non-blinking single-node live preview updates, repeated `60000+70000` overflow stability, `6+6+1` digit wrap and instant Backspace reversal, mid-expression cursor editing & selection pill (`Copy`, `Share`, `Select all`, long-press `Share`), onboarding hardware-keyboard gating, memory chip add/recall, memory chip decimal & separator parity + subtle `memoryPulseEnabled` toggle, dot-free `memory_indicator_chip`, optimistic settings toggles & `updateLocale`, async UPI QR loading, privacy badge copy, paste over error state, one-handed entry/side-switch/resize/exit, History (via display swipe-down) & Settings inside one-handed mode, History swipe-up dismiss, onboarding 2×2 theme grid + spotlight tour |
| `ExampleRobolectricTest.kt` | Robolectric Smoke | 1 | Verifies `R.string.app_name` loads non-blank from `ApplicationProvider` |
| `ExampleUnitTest.kt` | JVM Smoke | 1 | Basic JUnit arithmetic smoke check |

---

## 3. UI & Database Testing Strategy & Edge Cases

### 1. Robolectric Configuration
- Use `@RunWith(RobolectricTestRunner::class)` and `@Config(sdk = [36])`.
- Add `qualifiers = "w411dp-h891dp-mdpi"` for UI tests that exercise portrait single-pane behavior, `canUseOneHanded` (`maxHeight >= 520.dp`), or two-pane breakpoints (`maxWidth >= 600.dp`).

### 2. Preventing Room Connection-Pool Crashes on Teardown
When `CalculatorViewModel` collects `HistoryDao.getAllHistory()` in a Compose test, background Room invalidation queries can overlap with `@After database.close()` and throw `IllegalStateException: Cannot perform this operation because the connection pool has been closed`. Always attach inline executors to the test in-memory database builder:

```kotlin
database = Room.inMemoryDatabaseBuilder(context, CalculatorDatabase::class.java)
    .allowMainThreadQueries()
    .setQueryExecutor { it.run() }
    .setTransactionExecutor { it.run() }
    .build()
```

### 3. Shared DataStore Isolation Across Tests
`SettingsRepository` reads a `Context`-scoped DataStore singleton (`"calculator_preferences"`), so values written in one test can persist into the next test in the same JVM process:
- Explicitly reset `ClearAll`, `MemoryClear`, `SetThemeMode(ThemeMode.SYSTEM)`, `SetUseVectorKeycapGlyphs(true)`, `SetOneHandedMode(false)`, `SetOneHandedSide(RIGHT)`, `SetOneHandedScale(0.76f)`, `SetOnboardingCompleted(true)`, and `SetOneHandedTipSeen(true)` in `@Before`.
- Note: `handleClearAll()` marks `hasModifiedSession = true` *before* its early return so initial empty-reset calls are never overwritten by delayed DataStore hydration.
- Use `composeTestRule.waitUntil(timeoutMillis = 5_000L) { ... }` instead of short fixed sleeps when waiting for asynchronous DataStore emissions (e.g., `onboarding_welcome_card`).

### 4. Gesture Testing Notes
- **History dismissal:** Tests must swipe **up** (`Offset(0f, -180f)` / `-240f`) to dismiss History; swiping **down** on History must leave `history_panel` displayed.
- **One-handed Settings:** Verify `settings_screen`, `one_handed_frame`, `one_handed_resize_handle`, and `one_handed_exit_button` remain visible simultaneously, and `settings_back_button` returns to `calculator_display_surface` still in one-handed mode.

---

## 4. Compose `testTag` Reference

All primary interactive elements expose `snake_case` `Modifier.testTag(...)` identifiers:

- **Keypad (`CalculatorKeypad.kt`):** `key_0`–`key_9` (`key_0` long-presses for decimal point when combined), `key_00` (default row), `key_decimal` (when Separate decimal key is enabled), `key_parentheses` (default slot) / `key_plus_minus` (Settings option), `key_add`, `key_subtract`, `key_multiply`, `key_divide`, `key_percent`, `key_clear`, `key_backspace`, `key_equals`, `key_mc`, `key_m_plus`, `key_m_minus`, `key_mr`
- **Display (`CalculatorDisplay.kt`):** `calculator_display_surface`, `expression_container`, `expression_text`, `selection_action_pill`, `selection_copy_button`, `selection_share_button`, `selection_select_all_button`, `result_container`, `result_text`, `memory_indicator_chip`, `action_open_modes`, `action_open_settings`, `display_menu_copy`, `display_menu_share`, `display_menu_paste`
- **One-Handed (`OneHandedContainer.kt`):** `one_handed_backdrop`, `one_handed_frame`, `one_handed_switch_side_button`, `one_handed_scale_badge`, `one_handed_resize_handle`, `one_handed_exit_button`
- **Modes & Workspaces (`ui/modes/`):** `modes_launcher_sheet`, `modes_navigation_rail`, `modes_back_button`, `modes_title_switcher`, `mode_item_<mode>`, `rail_mode_<mode>`, `rail_action_history`, `modes_sheet_history_item`, `financial_screen`, `fin_open_saved_button`, `fin_save_scenario_button`, `converter_screen`, `date_time_screen`, `quick_stat_screen`
- **Chains (`ui/chains/`):** `chains_screen`, `chains_top_bar`, `chains_back_button`, `chains_sheet_picker`, `chains_undo_button`, `chains_redo_button`, `chains_copy_button`, `chains_add_line_button`, `chains_canvas`, `chains_line_list`, `chains_guide_banner`, `chains_guide_dismiss`, `chains_empty_state`, `chains_empty_add_line`, `chains_empty_load_example`, `chains_footer_add_line`, `chains_drag_ghost`, `chains_line_card_<n>`, `chains_line_label_<n>`, `chains_line_round_<n>`, `chains_line_delete_<n>`, `chains_output_<n>`, `chains_tok_<n>_<id>`, `chains_tok_pinned_<n>_<id>`, `chains_ref_<n>_from_<src>`, `chains_jump_stub_<src>`, `chains_keypad_dock`, `chains_tab_keys`, `chains_tab_model`, `chains_keypad_toggle`, `chains_keypad_pager`, `chains_page_keys`, `chains_page_model`, `chains_cursor_strip`, `chains_cursor_value`, `chains_cursor_left`, `chains_cursor_right`, `chains_cursor_done`, `chains_key_<key>`, `chains_model_<shortcut>`, `chains_rename_sheet_input`, `chains_rename_sheet_save`, `chains_delete_sheet_confirm`, `chains_rename_line_input`, `chains_rename_line_save`
- **History (`HistoryScreen.kt`):** `history_panel`, `history_header`, `history_drag_handle`, `history_list`, `history_clear_all_button`, `history_close_button`, `dialog_confirm_clear_history`, `history_entry_<id>`, `history_entry_menu_<id>`, `history_empty_state`, `history_empty_try_sample_button`, `history_disabled_state`
- **Settings (`SettingsScreen.kt`):** `settings_screen`, `settings_back_button`, `action_open_about`, `setting_theme_row`, `theme_option_<mode>`, `setting_dynamic_color_switch`, `setting_haptics_switch`, `setting_sound_switch`, `setting_memory_pulse_switch`, `setting_precision_row`, `precision_option_<mode>`, `setting_separator_row`, `setting_history_enabled_switch`, `setting_auto_delete_row`, `setting_keep_screen_on_switch`, `setting_one_handed_side_row`, `setting_secondary_key_row`, `secondary_key_option_<action>`, `setting_separate_decimal_key_switch`, `setting_vector_keycap_glyphs_switch`, `setting_replay_tour_row`, `setting_about_row`
- **About (`AboutScreen.kt`):** `about_screen`, `about_back_button`, `about_version_badge`, `about_privacy_badge`, `about_support_upi_card`, `about_upi_dialog`, `about_upi_qr_loading`, `about_upi_qr_image`, `about_upi_copy_button`, `about_upi_share_qr_button`, `about_upi_open_app_button`, `about_upi_close_button`, `about_source_code_row`, `about_report_bug_row`, `about_contact_dev_row`, `about_licenses_row`, `about_licenses_dialog`, `about_licenses_close_button`
- **Onboarding (`OnboardingOverlay.kt`):** `onboarding_welcome_overlay`, `onboarding_welcome_card`, `onboarding_theme_<mode>`, `onboarding_hand_left`, `onboarding_hand_right`, `onboarding_skip_button`, `onboarding_start_tour_button`, `coach_mark_overlay`, `coach_mark_tooltip`, `coach_mark_try_action`, `coach_mark_skip_button`, `coach_mark_next_button`
