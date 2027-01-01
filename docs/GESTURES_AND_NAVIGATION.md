# Gestures & Navigation — Recall

**Recall** uses state-driven navigation inside a single edge-to-edge `Scaffold` paired with custom gesture coordinators so **Calculator**, **History**, **Settings**, and **One-Handed Mode** transition fluidly on both portrait phones and two-pane tablets.

---

## 1. Screen & Mode State Machine (`CalculatorApp.kt`)

| State Flag | Purpose | Back Handling |
| :--- | :--- | :--- |
| `showSettings` | Renders `SettingsScreen` inside the active container (two-pane full width or single-pane `OneHandedContainer` with `applyWindowInsets = false`) | `BackHandler { onNavigateBack }` inside `SettingsScreen` |
| `showHistoryView` | Cross-slides `HistoryPanel` in place of Display + Keypad using `SharedTransitionLayout` (`calc_surface` shared bounds) | `BackHandler { showHistoryView = false }` |
| `state.isOneHandedMode` | Activates `OneHandedContainer` when `!isTwoPane && maxHeight >= 520.dp` | `BackHandler(enabled = active, onBack = onExit)` |
| `showTour` / `showOneHandedTip` | Displays `CoachMarkSpotlightOverlay` anchored to `OnboardingBoundsState` | `BackHandler` dismisses spotlight |

---

## 2. One-Handed Mode Gestures (`OneHandedContainer.kt`)

1. **Enter / Toggle (`CalculatorKeypad.kt`)**:
   - Double-tap `=` within `420ms` (`DOUBLE_TAP_WINDOW_MS`) while `isCalculationEmpty && canUseOneHanded`.
   - `LaunchedEffect(isCalculationEmpty)` clears `lastEmptyEqualsTapMillis = -1L` as soon as an expression becomes non-empty so fast enter-delete-equals sequences cannot accidentally toggle one-handed mode.
2. **Exit**:
   - Tap outside the shrunk window (`one_handed_backdrop`).
   - Tap the **Full screen** pill (`one_handed_exit_button`) in the top reachability header.
   - Press system Back.
3. **Hit-Test Barrier (`PointerEventPass.Final`)**:
   - `one_handed_frame` attaches a `Modifier.pointerInput(Unit)` awaiting `PointerEventPass.Final` (placed after `graphicsLayer` and only active when `active == true`).
   - Observing `Final` without consuming lets child button taps, long-presses, drags, and scrolls execute normally while blocking missed taps on keypad gaps, rounded corners, and outer padding from falling through to `one_handed_backdrop`.
4. **Live Corner Resize & Side Switch**:
   - Dragging `one_handed_resize_handle` tracks pointer movement in root coordinates (`handleRootOffset` stored in a mutable `OffsetHolder` to avoid recomposition) across `58%`–`90%`, updating `one_handed_scale_badge` in real time with boundary tick haptics.
   - Double-tapping the corner grip resets scale to `76%` (`AppSettings.DEFAULT_ONE_HANDED_SCALE`).
   - `RESIZE_HANDLE_OUTSET = 32.dp` positions the `48.dp` grip outside the frame's top inner corner so it never overlaps `SettingsScreen`'s top-left Back button.
   - Side-switch chevron (`one_handed_switch_side_button`) smoothly fades out via `derivedStateOf` as the frame scales near full width (`> 83%`–`89%`).

---

## 3. Display, History & Onboarding Gestures

| Surface | Gesture | Action & Edge-Case Behavior |
| :--- | :--- | :--- |
| **Display Card** (`calculator_display_surface`) | Swipe down (`> 48.dp`) | Opens History (`onSwipeDownOpenHistory`, suppressed during long-press text selection drags) |
| **Display Card** | Long press | Opens Copy / Share / Paste dropdown (`display_menu_copy`, `display_menu_share`, `display_menu_paste`) |
| **Expression Field** (`expression_text`) | Touch-and-hold / Handle drag | Reveals cursor while held (hidden when idle/typing, with soft keyboard suppressed via `InterceptPlatformTextInput`) or selects any range, showing inline `selection_action_pill` (**Copy**, **Share**, **Select all**) |
| **Result Row** (`result_container`) | Tap | Copies result with optional haptic feedback (`LocalTactileFeedback`) |
| **Memory Chip** (`memory_indicator_chip`) | Tap / Long press | Recalls memory (`mr`) / Clears memory (`mc`) |
| **Clear Key** (`key_clear`) | Tap (fires feedback on touch-down) | Displays `AC` when empty and `C` when active/showing result/error; executes `ClearAll` |
| **Zero Key** (`key_0`) | Tap / Long press | Enters `0` / Enters locale decimal separator (`.` or `,`, `Decimal`) with `HEAVY_CLICK` tactile pulse (light tick on touch-down) |
| **Extra Keypad Key** (`key_parentheses` / `key_plus_minus`) | Tap | Smart parentheses toggle `( )` (default) or sign toggle `+/−` (configurable in **Settings → Extra keypad key**) |
| **Backspace Key** (`key_backspace`) | Tap / Long press | Deletes character/selection at cursor / Clears all (`ClearAll`, guarded by `hapticsEnabled`) |
| **Tactile Keycap Theme** (`TactileKeycapButton.kt`) | Touch-down (`PressInteraction.Press`) | Spring-depresses keycap onto its extruded skirt, compresses ambient shadow, fires unified `LocalTactileFeedback` haptic + `SoundPool` click (`onPressDown`) with ripple disabled (`indication = null`) |
| **History Panel** (`HistoryScreen.kt`) | Swipe up (`>= 64.dp` or fling velocity `< -650px/s`) | Dismisses History upward across `history_header`, `history_drag_handle`, empty/disabled states, and bottom overscroll of `history_list`; alpha fade guards denominator with `(dismissThresholdPx * 2.6f).coerceAtLeast(1f)` |
| **Welcome Overlay** (`OnboardingOverlay.kt`) | Tap dimmed scrim | Consumed by a sibling `Box` behind `onboarding_welcome_card` so card accessibility semantics stay intact |

---

## 4. Physical Keyboard & Numpad Bindings (`HardwareKeyboardHandler.kt`)

Active whenever `!showSettings && !showAbout && !showHistoryView`:

- **Digits & Decimal:** `0`–`9`, `.`, `,`, `NumPadDot`, `NumPadComma`
- **Operators:** `+` (including `Shift+=` via printable-first lookup), `-`, `*`, `x`, `X`, `/`, `%`, `(`, `)` (smart `Parenthesis` toggle), `NumPadAdd`, `NumPadSubtract`, `NumPadMultiply`, `NumPadDivide`
- **Evaluate:** `Enter`, `NumPadEnter`, `=`, `NumPadEquals`
- **Edit / Clear:** `Backspace` (`Backspace`), `Delete` / `Escape` (`ClearAll`)
- **Clipboard Shortcuts:** `Ctrl+C` / `Cmd+C` (Copy), `Ctrl+V` / `Cmd+V` (Paste)
