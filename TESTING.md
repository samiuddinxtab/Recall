# Testing Guide — Recall

**Recall** uses fast **JVM unit tests** and **Robolectric + Compose UI tests** under `app/src/test/`. Instrumented Android tests (`androidTest/`) and `adb` emulator commands are not used in this workflow—all UI, Room database, DataStore, and domain logic are verified directly on the JVM.

---

## 1. Test Execution Commands

```bash
# Run the complete unit + Robolectric suite (70 tests)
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

## 2. Test Suite Inventory (70 Tests)

| Suite | Environment | Tests | Coverage |
| :--- | :--- | :---: | :--- |
| `domain/CalculatorEngineTest.kt` | Pure JVM | 28 | IEEE `decimal128` accuracy (`0.1+0.2=0.3`), operator precedence, parentheses auto-close, smart `appendParenthesis` toggle, `toggleSign` (empty, standalone, trailing, closed negative parens, scientific notation), implicit `×` length guard (`MAX_EXPRESSION_LENGTH`), phone percent semantics, duplicate operator collapsing, double negation, division by zero, repeated `=`, standalone signed/scientific literal filtering in live preview, `NumberFormatter` Indian/Locale grouping, `reformatResultSeparators`, scientific notation bounds |
| `ui/theme/ThemeContrastTest.kt` | Pure JVM | 3 | Automated WCAG 2.1 contrast assertions across all 6 curated palettes (`Light`, `Dark`, `AMOLED`, `Braun`, `Nordic`, `Obsidian`) covering digits, utility, operators, equals, clear, static memory, memory chip, `0.92α` live preview, `>= 1.08:1` digit & `>= 1.12:1` memory separation vs canvas, distinctness from operators, Braun-inspired solid Clear keycap & swatch accuracy, and decoupled `error`/`errorContainer` contrast |
| `data/HistoryDatabaseRobolectricTest.kt` | Robolectric (API 36) | 5 | Room insert & newest-first ordering (`timestampMillis DESC, id DESC`), delete & undo restore, `pruneOlderThanDays` cutoff, `MAX_HISTORY_ENTRIES = 500` cap, `clearAll` |
| `ui/TactileAndKeyboardRobolectricTest.kt` | Robolectric (API 36) | 4 | `TactileFeedbackController` haptic/sound gating & release, `AudioManager` ringer/media-volume status detection, `Shift+=` → `Operator('+')` hardware key fix, `(` / `)` → `Parenthesis`, `NumPadComma`, and `Ctrl+C`/`Ctrl+V` shortcut mapping |
| `ui/CalculatorAppRobolectricTest.kt` | Robolectric + Compose (`w411dp-h891dp-mdpi`) | 28 | Arithmetic UI flow, dynamic `AC`/`C` key state transitions, 95% memory key sizing, touch-down (`onPress`) haptic/sound dispatch without release double-firing, dual `0` tap / long-press decimal entry, default `( )` parentheses & Settings switch to `+/−`, memory chip add/recall, memory chip decimal & separator parity across all 8 precisions & 5 separators, 34-digit internal memory retention under `WHOLE`, clean dot-free `memory_indicator_chip` visibility toggle, optimistic settings toggles & `updateLocale`, async UPI QR loading, privacy badge copy, paste over error state, one-handed entry/side-switch/resize/exit, History & Settings inside one-handed mode, History swipe-up dismiss, onboarding welcome + spotlight tour |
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
- Explicitly reset `ClearAll`, `MemoryClear`, `SetOneHandedMode(false)`, `SetOneHandedSide(RIGHT)`, `SetOneHandedScale(0.76f)`, `SetOnboardingCompleted(true)`, and `SetOneHandedTipSeen(true)` in `@Before`.
- Note: `handleClearAll()` marks `hasModifiedSession = true` *before* its early return so initial empty-reset calls are never overwritten by delayed DataStore hydration.
- Use `composeTestRule.waitUntil(timeoutMillis = 5_000L) { ... }` instead of short fixed sleeps when waiting for asynchronous DataStore emissions (e.g., `onboarding_welcome_card`).

### 4. Gesture Testing Notes
- **History dismissal:** Tests must swipe **up** (`Offset(0f, -180f)` / `-240f`) to dismiss History; swiping **down** on History must leave `history_panel` displayed.
- **One-handed Settings:** Verify `settings_screen`, `one_handed_frame`, `one_handed_resize_handle`, and `one_handed_exit_button` remain visible simultaneously, and `settings_back_button` returns to `calculator_display_surface` still in one-handed mode.

---

## 4. Compose `testTag` Reference

All primary interactive elements expose `snake_case` `Modifier.testTag(...)` identifiers:

- **Keypad (`CalculatorKeypad.kt`):** `key_0`–`key_9` (`key_0` long-presses for decimal point), `key_00`, `key_parentheses` (default slot) / `key_plus_minus` (Settings option), `key_add`, `key_subtract`, `key_multiply`, `key_divide`, `key_percent`, `key_clear`, `key_backspace`, `key_equals`, `key_mc`, `key_m_plus`, `key_m_minus`, `key_mr`
- **Display (`CalculatorDisplay.kt`):** `calculator_display_surface`, `expression_container`, `expression_text`, `result_container`, `result_text`, `memory_indicator_chip`, `action_open_history`, `action_open_settings`, `display_menu_copy`, `display_menu_paste`
- **One-Handed (`OneHandedContainer.kt`):** `one_handed_backdrop`, `one_handed_frame`, `one_handed_switch_side_button`, `one_handed_scale_badge`, `one_handed_resize_handle`, `one_handed_exit_button`
- **History (`HistoryScreen.kt`):** `history_panel`, `history_header`, `history_drag_handle`, `history_list`, `history_clear_all_button`, `history_close_button`, `dialog_confirm_clear_history`, `history_entry_<id>`, `history_entry_menu_<id>`, `history_empty_state`, `history_empty_try_sample_button`, `history_disabled_state`
- **Settings (`SettingsScreen.kt`):** `settings_screen`, `settings_back_button`, `action_open_about`, `setting_theme_row`, `theme_option_<mode>`, `setting_dynamic_color_switch`, `setting_haptics_switch`, `setting_sound_switch`, `setting_precision_row`, `precision_option_<mode>`, `setting_separator_row`, `setting_history_enabled_switch`, `setting_auto_delete_row`, `setting_keep_screen_on_switch`, `setting_one_handed_side_row`, `setting_secondary_key_row`, `secondary_key_option_<action>`, `setting_replay_tour_row`, `setting_about_row`
- **About (`AboutScreen.kt`):** `about_screen`, `about_back_button`, `about_version_badge`, `about_privacy_badge`, `about_support_upi_card`, `about_upi_dialog`, `about_upi_qr_loading`, `about_upi_qr_image`, `about_upi_copy_button`, `about_upi_share_qr_button`, `about_upi_open_app_button`, `about_upi_close_button`, `about_source_code_row`, `about_report_bug_row`, `about_contact_dev_row`, `about_licenses_row`, `about_licenses_dialog`, `about_licenses_close_button`
- **Onboarding (`OnboardingOverlay.kt`):** `onboarding_welcome_overlay`, `onboarding_welcome_card`, `onboarding_theme_<mode>`, `onboarding_hand_left`, `onboarding_hand_right`, `onboarding_skip_button`, `onboarding_start_tour_button`, `coach_mark_overlay`, `coach_mark_tooltip`, `coach_mark_try_action`, `coach_mark_skip_button`, `coach_mark_next_button`
