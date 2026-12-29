# Changelog

All notable changes to **Recall** are documented in this file.
The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

---

## [Unreleased]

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
