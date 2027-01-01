# Changelog

All notable changes to **Recall** are documented in this file.
The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

---

## [Unreleased]

### Added
- **Dual `0` / Decimal Key & Configurable Extra Key:** Moved the decimal point into the `0` key (single tap enters `0`, long-press enters the active locale decimal separator with a subtle bottom-right legend and `HEAVY_CLICK` feedback). Filled the freed Row 1, Column 2 slot with smart parentheses `( )` by default, plus a persisted **Settings → Extra keypad key** option to switch it to sign toggle `+/−` (`SecondaryKeyAction`), supported across `CalculatorEngine`, `CalculatorViewModel` (with optimistic DataStore override), and hardware keyboards (`(` / `)`).
- **Dedicated Tactile & Audio Engine (`TactileFeedback.kt`):** Added `VibratorManager`/`VibrationEffect` haptics (`USAGE_HARDWARE_FEEDBACK` on API 33+, `VIBRATE` install-time permission) and bundled low-latency `SoundPool` key-press WAV assets (`USAGE_GAME`) so in-app feedback toggles work even when Android's global touch toggles are off, while politely respecting Silent/Vibrate ringer mode. Settings now plays an immediate confirmation pulse/click when enabled and shows an inline hint when muted or media volume is zero.
- **Hardware Clipboard Shortcuts:** Added `Ctrl+C` / `Cmd+C` (Copy), `Ctrl+V` / `Cmd+V` (Paste), and `Key.NumPadComma` support.
- **Expanded Verification Suite (70 Tests):** Added `ThemeContrastTest` (WCAG 2.1 verification across all 6 curated palettes, utility contrast, digit/memory canvas separation, Braun-inspired Clear keycap/swatch checks, and decoupled error container contrast), `TactileAndKeyboardRobolectricTest`, `appendParenthesis`/`toggleSign` engine unit tests, dynamic `AC`/`C`, 95% memory key sizing, touch-down (`onPress`) feedback, dual `0`/decimal & Settings extra-key UI tests, memory precision/separator parity tests, dot-free memory chip regression tests, optimistic settings tests, and `reformatResultSeparators` coverage.

### Changed
- **Flat Borderless Keycaps (Zero Elevation, Zero Shadows, Zero Borders):** Removed all drop shadows, tonal elevation, and perimeter hairline borders from keypad buttons, the `memory_indicator_chip`, and the one-handed side-switch button. Tactile feel comes from lifted tonal surface separation across Dark/AMOLED/Obsidian/Nordic/Braun palettes, instant pressed fill shifts, a snappy `0.955×` scale-down (`60ms` press / `110ms` release), and subtle ripple feedback.
- **Immediate Touch-Down Haptics & Sound:** Moved keypad haptic and sound dispatch from release (`onClick`) to touch-down (`PressInteraction.Press`) with a semantic TalkBack fallback so feedback feels instantaneous with zero double-firing.
- **Regular-Weight Enlarged Key Typography & 95% Memory Keys:** Set every keypad glyph and display line to Regular weight (`FontWeight.Normal`), sized digits, `00`, `C`, and `( )` (natural spacing) equally (`40–48sp` standard / `32–40sp` compact), enlarged operators (`+`, `−`, `×`, `÷`, `%`, `=`) to `1.12×` digit scale (`45–54sp` / `36–44sp`), enlarged paired labels (`mc`/`m+`/`m−`/`mr`, `AC`, `+/−`) to `36–42sp` (`28–36sp` compact), and kept a large Regular-weight decimal legend inside `0` (`34–42sp` / `26–34sp` at `0.78f` alpha) while keeping memory keys visually static and dot-free at **95%** of all other button dimensions.
- **Dynamic `AC` / `C` Clear Key:** Displays `AC` (*all clear*) when the calculation area is empty (both single-pane and two-pane layouts) and `C` (*clear*) while entering an expression, displaying a result, or showing an error.
- **Braun-Inspired Clear (`AC` / `C`) Across All Themes:** Adapted Braun's bold solid terracotta/crimson keycap + crisp `#FFFFFF` ink across Light (`#C42D35`), Dark (`#C43B34`), AMOLED (`#B8352F`), Braun (`#BD3B29`), Nordic Slate (`#B64035`), and Obsidian Amber (`#B83E28`), updating theme picker swatches to display solid `clearBg` dots and decoupling Nordic/Obsidian `errorContainer` tokens.
- **Honest Privacy Badge:** Updated About privacy badge from *Zero Permissions* to *Vibration Only* to reflect `android.permission.VIBRATE` (and aligned `.github/workflows/release.yml` release notes).
- **Asynchronous QR Generation:** Moved ZXing UPI QR rendering in `AboutScreen` to `produceState` on `Dispatchers.Default` with a themed loading placeholder.

### Fixed
- **Memory Chip Decimal & Separator Mismatch:** `emitState()` now formats `formattedMemory` with the active `DecimalPrecision` and `effectiveLocale` (synced via `CalculatorViewModel.updateLocale`) while keeping full 34-digit `BigDecimal` internal precision.
- **History Separator Consistency:** History cards, copy actions, and share payloads now run `NumberFormatter.reformatResultSeparators` so saved results match the active `SeparatorStyle` without mutating recorded digits (and pass non-numeric error strings containing digits untouched).
- **WCAG 2.1 Contrast Audit Fixes:** Upgraded Clear (`C`) across every theme to solid WCAG AA signal crimson/terracotta (`> 5:1` with white ink), ensured memory keys separate cleanly from both canvas and operators, and raised live preview alpha from `0.72f` to `0.92f`.
- **Hardware Keyboard `Shift+=` Bug:** Check resolved `utf16CodePoint` before `Key.Equals` so `Shift+=` emits `Operator('+')`.
- **Display Gesture & Font-Scale Safety:** Switched swipe-down/swipe-delete thresholds from raw pixels to density-scaled `48.dp`/`40.dp`, guarded horizontal swipe-to-delete when long expressions scroll horizontally, and changed `result_container` from fixed `.height(...)` to `.heightIn(min = ...)`.
- **Optimistic Settings Consistency:** Extended typed pending DataStore overrides to all remaining mutable settings (`dynamicColor`, `hapticsEnabled`, `soundEnabled`, `separatorStyle`, `keepScreenOn`, `historyEnabled`, `historyAutoDelete`).

---

## [1.1.0] - 2026-12-28

### Added
- **Everyday Decimal Precision Modes:** Added **Whole numbers (0)**, **Up to 2 decimals** (new default), **Up to 3 decimals**, and **Fixed 2 decimals (0.00)** in Settings while preserving full 34-digit internal precision for recalculation and memory.
- **Offline UPI QR Dialog & Gallery Sharing:** Added a zero-permission, locally generated ZXing QR code dialog in **About → Support Indie Dev** with **Copy UPI ID**, **Share QR** (via `FileProvider` for *Scan from Gallery*), and a simplified static `upi://pay` launcher fallback so P2P tips work reliably in BHIM, GPay, and PhonePe.

### Changed
- **Default Precision:** Changed default `DecimalPrecision` from `AUTO` to `UP_TO_2` so division results round cleanly to 2 decimals while integers omit trailing `.00`.

### Included from Initial Polish
- **Recall Rebrand & Sync:** Named the app **Recall** across `strings.xml`, `settings.gradle.kts`, and `metadata.json`.
- **Repository Documentation Suite:** Added `README.md`, `DESIGN_SYSTEM.md`, `TESTING.md`, `AGENTS.md`, `CONTRIBUTING.md`, `CHANGELOG.md`, `docs/ARCHITECTURE.md`, and `docs/GESTURES_AND_NAVIGATION.md`.
- **Expressive Adaptive App Icon:** Created a modern 2×2 tactile keycap icon (`+`, `−`, `×` in crisp off-white with a coral-orange `#FF5B35` `=` focal key on `#182430`), updated Android 13+ monochrome vector (`ic_launcher_monochrome.xml`), and generated `mdpi`–`xxxhdpi` square/round fallback PNGs.
- **Settings Inside One-Handed Mode:** Opening Settings while in one-handed mode keeps `SettingsScreen` inside `OneHandedContainer` (with `applyWindowInsets = false`) and preserves one-handed state upon returning.
- **New Robolectric Coverage:** Added `oneHandedMode_openSettings_staysInsideOneHandedWindow`, `pasteOverErrorState_replacesExpressionInsteadOfAppending`, and `livePreview_ignoresStandaloneScientificLiteralsAndRespectsImplicitMultiplyLimit`.

### Changed
- **Swipe-Up History Dismissal:** Changed History dismissal from swipe-down to swipe-up across `history_header`, `history_drag_handle`, empty/disabled states, and bottom overscroll on `history_list`, paired with an upward exit animation (`targetOffsetY = { -it / 5 }`).
- **One-Handed Corner Grip Placement:** Adjusted `RESIZE_HANDLE_OUTSET` from `8.dp` to `32.dp` so the `48.dp` resize target does not block the top-left Back button in Settings.

### Fixed
- **Unexpected Full-Screen Exit While Calculating:** Added a `PointerEventPass.Final` hit-test barrier on `one_handed_frame` so missed taps on key gaps/padding never pass through to `one_handed_backdrop`, and reset the empty-equals double-tap timer whenever typing begins.
- **Precision & State Edge Cases:** Added `MathContext(34, HALF_UP)` for memory `m+`/`m−` operations, replaced fragile settings override maps with typed pending overrides, guarded History scroll alpha against zero thresholds, and separated onboarding welcome backdrop semantics from `onboarding_welcome_card`.

---

## [1.0.0] - 2026-12-26

### Added
- **Core Calculation Engine:** Pure Kotlin recursive-descent `BigDecimal` (`MathContext(34, HALF_UP)`) engine with operator precedence, auto-closed parentheses, implicit multiplication, unary signs, repeated `=`, duplicate operator collapsing, and phone-style percent semantics.
- **One-Handed Mode:** Double-tap `=` on empty display to dock and scale (`58%`–`90%`) via GPU `graphicsLayer` with resize grip, scale badge, side-switch chevron, and tap-outside exit.
- **History & Memory:** Local Room v2 database (`calculator_history.db`, indexed `timestampMillis`, 500-entry cap) with date grouping, undoable deletion, share/copy actions, auto-delete policies (`NEVER`, `7 days`, `30 days`), and persistent memory chip (`mc`, `m+`, `m−`, `mr`).
- **Themes & Typography:** Seven themes (*System*, *Light*, *Dark*, *AMOLED*, *Braun*, *Nordic Slate & Sage*, *Obsidian & Amber*), Dynamic Color (Android 12+), bundled `Outfit` + `Inter` fonts (`tnum`), and haptic/sound toggles.
- **Adaptive Layout & Onboarding:** Responsive two-pane tablet/landscape workspace, hardware keyboard/numpad support, clipboard context menu, first-run personalization sheet, and spotlight tour.

---

## Release Notes Template

Use this template when cutting a new tagged release:

```markdown
## [X.Y.Z] - YYYY-MM-DD

### Summary
Brief 1–2 sentence overview of what this release delivers for Recall users.

### Added
- New user-facing feature or developer capability (`#PR` / commit)

### Changed
- UX refinement, dependency upgrade, or performance improvement

### Fixed
- Bug fix or edge-case resolution

### Verification
- `./gradlew :app:testDebugUnitTest --console=plain` — XX/XX passed
- `./gradlew :app:assembleDebug` — succeeded
```
