# Changelog

All notable changes to **Recall** are documented in this file.
The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

---

## [Unreleased]

### Added
- **Multi-Mode Expansion — Financial & Everyday Utilities (`domain/modes/`, `data/modes/`, `ui/modes/`):** Added four 100% offline workspaces behind an icon-only **Modes** button (`action_open_modes`, `Icons.Rounded.GridView`) in the display top bar (removing the written `"Modes"` label, History icon, and Chains top-bar icon so the header stays clean with `[Modes]` + `[Settings]`, while History opens via display swipe-down and tablets `>= 840dp` expand to a persistent `NavigationRail`):
  - **Financial & Business:** Hybrid Newton-Raphson + bisection **TVM Solver** (`N`/`I/Y`/`PV`/`PMT`/`FV`, `BGN`/`END`, `P/Y`≠`C/Y`), penny-exact **Loan & Amortization** (extra payment + annual lump sum, colorblind-safe hatched `LoanBreakdownBar`, expandable schedule), **Compound Interest** (APY + interactive tap-to-inspect `CompoundGrowthChart`), bidirectional **Profit Margins**, **Tax / GST Presets** (Inclusive/Exclusive + penny-exact CGST/SGST split), and **Saved Scenarios** sheet with Undo + `1.1s` **Hold-to-Delete** clear all.
  - **Offline Unit & Currency Converter (Zero `INTERNET`):** Keeps `android.permission.VIBRATE` as the sole permission. Bundles 24 currencies with USD-pivot `BigDecimal` cross-rates, inverse-rate editing, named **Travel Rate Profiles**, clipboard **Quick-Paste Rate Importer**, and **Hold-to-Delete** reset to baseline; plus linear/affine **Length**, **Weight**, **Temperature** (with `< 0 K` warning), **Data Storage** (`SI 1000` / `IEC 1024`), and **Cooking** (`US` / `Metric` / `Imperial`).
  - **Date & Time Calculator:** Pure `java.time` DST-safe **Interval** (`Period` + business days + configurable weekend pairs + DST shift badge + inclusive toggle), **Add/Subtract** with month-end clamping, and offline **Time-Zone Offset Planner** with `DaylightArcStrip` and 30-min hour scrubber.
  - **Health & Quick-Stat Calculators:** Adult **BMI & Healthy Range** (metric/imperial sync + animated `BmiSpectrumGauge` + neutral WHO disclaimer), **Pace & Checkpoint Splits** (`5K`/`10K`/`Half`/`Full`), **Tip & Bill Split** (exact remainder-penny reconciliation + rounding surplus), and **Stackable vs. Additive Discounts**.
- **Room v4 & Braun Editorial Artwork:** Added `MIGRATION_3_4` (`tax_presets`, `financial_scenarios`, `currency_profiles`, `currency_rates`), DataStore `ModesPrefs`, three matching matte Braun-editorial illustrations (`img_financial_empty.jpg`, `img_currency_travel.jpg`, `img_everyday_empty.jpg`) rendered via Coil `AsyncImage`, and 18 new tests (`FinancialSolversTest`, `EverydaySolversTest`, `ModesDatabaseRobolectricTest`, `ModesScreenRobolectricTest`).
- **Chains — Reactive Linked Calculations (`ui/chains/`, `domain/Chains*.kt`, `data/Chains*.kt`):** Added a dedicated multi-sheet linked scratchpad accessible inside **Modes** (`mode_item_chains` / `rail_mode_chains`). Values stay live-linked across lines (`10 + 5 = 15` → `[15] + 100 = 115`) with emerald Bézier connector arrows, off-screen upstream jump stubs, cycle-guarded drag-and-drop replacement, edge auto-scrolling during drags, safe pin-on-delete baking, self-link auto-spawn, enlarged inline `FocusedCursorStrip` editing inside multi-digit formatted numbers, 50-step Undo/Redo (750ms digit coalescing), copyable summary export, and an adaptive 1/2/3-pane layout.
- **Collapsible 2-Page Chains Keypad Dock (`ChainsDock.kt`):** Added swipeable `Keys` | `Model` pages with vertical drag/tap collapse, tappable header tabs, `TactileKeycapButton` parity, and one-tap modeling shortcuts (`+5%`, `+10%`, `+18%`, `−10%`, `÷2`, `÷3`, `÷4`, `±`, `Link ↑`, `Clone`, rounding toggle, `+ Line`).
- **Editorial Illustrations & Coil (`ChainsArtwork.kt`, `res/drawable/img_chains_*.jpg`):** Added three Braun/Dieter Rams matte editorial illustrations for Chains empty sheet, empty sheets drawer, and first-run guide banner, rendered via `coil.compose.AsyncImage`.
- **Room v3 & Semantic Link Tokens (`CalculatorDatabase.kt`, `Color.kt`, `Theme.kt`):** Added normalized `chains_sheets` and `chains_lines` tables (FK `ON DELETE CASCADE`), zero-dependency versioned `ChainTokenCodec`, explicit `MIGRATION_2_3` preserving `calculation_history`, `ChainsPrefs` DataStore flags, and WCAG AA `linkAccent`/`linkContainer`/`onLinkContainer` tokens across all 8 themes.
- **Chains Test Coverage (+22 Tests):** Added `ChainTokenCodecTest`, `ChainsGraphEvaluatorTest`, `ChainsDatabaseRobolectricTest` (including `MIGRATION_2_3` → `MIGRATION_3_4`), `ChainsScreenRobolectricTest`, and link-token contrast assertions in `ThemeContrastTest`.

### Changed
- **Collapsible Left-Side Two-Pane History (`CalculatorApp.kt`, `ModesSharedComponents.kt`):** On tablets, foldables, and wide landscape screens (`isTwoPane`), History now starts **closed** so the Calculator gets full width. Opening History slides a collapsible **left** `HistoryPanel` (`41%` width, clamped `260.dp..380.dp`, tonal surface + divider) beside the live **right** Calculator (`[Rail] | [History] | [Calculator]` at `>= 840dp`), while keeping the top bar icon-only and adding discoverable History toggles in `ModesNavigationRail` (`rail_action_history`) and medium two-pane `ModesLauncherSheet` (`modes_sheet_history_item`) alongside display swipe-down. Hardware keyboard input and expression cursor editing remain active on the right Calculator pane while History is open on the left.

### Fixed
- **Zero-Jitter Expression Scaling & Trailing Operator Fix (`NumberFormatter.kt`, `ExpressionLayoutPlanner.kt`, `CalculatorDisplay.kt`):** Eliminated re-hinting, trailing-whitespace alignment mismatch, orphan-operator wrapping, and `BasicTextField` layout jitter across sequences like `50,000+500 → 50,000+5,000` and `50,000+50,000 → 50,000+50,000+`. Omitted `\u200B` break hints and trailing `\u200A` hair spaces on trailing binary operators until a right operand is entered; rendered live `SINGLE_LINE` / `TWO_LINE` keypad entry via pure `Text` (keeping `BasicTextField` with `singleLine = maxLines == 1` synced for cursor hold, selection, `SCROLL_LINE`, and semantics); locked `SINGLE_LINE` (`52sp`, `0sp` tracking, `includeFontPadding = false`) and `TWO_LINE` (`36→32→28sp`) container heights with bottom alignment and exact measured `baselinePivotY` `TransformOrigin`; and expanded tests to `151` total.
- **Non-Blinking Live Preview Updates (`CalculatorDisplay.kt`):** Keyed the result/preview `AnimatedContent` strictly on `ResultDisplayMode` (`EMPTY`, `LIVE_PREVIEW`, `FINAL_RESULT`, `ERROR`) with `SizeTransform { _, _ -> snap() }` so numeric live-preview updates render instantaneously in place with zero overlapping crossfades, ghosting, or flickering.
- **Modes Launcher Sheet Scroll Safety (`ModesSharedComponents.kt`):** Added `verticalScroll(rememberScrollState())` inside `ModesLauncherSheet` so all mode entries and the History toggle remain reachable on shorter foldable and landscape viewports.
- **Chains First-Run Guide Banner & Optimistic Dismiss (`ChainsCanvas.kt`, `ChainsViewModel.kt`):** Guarded `GuideBannerCard` behind `state.isLoaded && state.showGuideBanner` with scroll-to-top anchor reset so `LazyColumn` never scrolls past the banner on first load, and added a `pendingGuideDismissed` optimistic DataStore override so late emissions cannot resurrect a dismissed banner.

---

## [2.0.0] - 2026-12-31

### Added
- **Expression Cursor, Selection, Copy & Share (`CalculatorDisplay.kt`, `CalculatorEngine.kt`, `NumberFormatter.kt`):** Added a visible blinking insertion cursor in the calculation area (with Android's soft keyboard permanently suppressed via `InterceptPlatformTextInput`), touch-and-hold cursor positioning and draggable selection handles, inline **Copy**, **Share**, and **Select all** pill buttons when text is selected, and cursor-aware insertions, parentheses wrapping, sign toggling, paste, memory recall, and backspace across both canonical and locale-formatted expressions.
- **Tactile Keycap 3D Theme (`ThemeMode.TACTILE_KEYCAP`):** Added an eighth curated palette featuring a deep navy chassis (`#141D28`), sculpted `ContinuousSquircleShape` keycaps with extruded skirts, overhead vertical gradients, beveled top-edge rims, compressing 3-pass ambient shadows, spring press travel (`indication = null`), burnt-orange `=` (`#D14114`/`#FFFFFF`), ruby-crimson `AC`/`C` (`#B42C36`/`#FFFFFF`), and dialed-up `ROND = 90` variable-font roundness—leaving all 7 existing themes flat and borderless.
- **Full Keycap Vector Glyph Set & Settings Toggle (`KeycapVectorGlyphs.kt`):** Expanded custom rounded-stroke double-shot vector paths to cover **all 24 keys** (`0–9`, `00`, `AC`/`C`, `( )`, `+/−`, `%`, `÷`, `×`, `−`, `+`, `=`, `mc`/`m+`/`m−`/`mr`, `⌫`, and locale `.`/`,` decimal legend on `0`), controlled by a persisted **Settings → Vector keycap glyphs** toggle (`useVectorKeycapGlyphs`, default ON, enabled when *Tactile Keycap* is active) with optimistic DataStore sync.
- **Dual `0` / Decimal Key & Configurable Extra Key:** Moved the decimal point into the `0` key (single tap enters `0`, long-press enters the active locale decimal separator with a subtle bottom-right legend and `HEAVY_CLICK` feedback). Filled the freed Row 1, Column 2 slot with smart parentheses `( )` by default, plus a persisted **Settings → Extra keypad key** option to switch it to sign toggle `+/−` (`SecondaryKeyAction`), supported across `CalculatorEngine`, `CalculatorViewModel` (with optimistic DataStore override), and hardware keyboards (`(` / `)`).
- **Dedicated Tactile & Audio Engine (`TactileFeedback.kt`):** Added `VibratorManager`/`VibrationEffect` haptics (`USAGE_HARDWARE_FEEDBACK` on API 33+, `VIBRATE` install-time permission) and bundled low-latency `SoundPool` key-press WAV assets (`USAGE_GAME`) so in-app feedback toggles work even when Android's global touch toggles are off, while politely respecting Silent/Vibrate ringer mode. Settings now plays an immediate confirmation pulse/click when enabled and shows an inline hint when muted or media volume is zero.
- **Hardware Clipboard Shortcuts:** Added `Ctrl+C` / `Cmd+C` (Copy), `Ctrl+V` / `Cmd+V` (Paste), and `Key.NumPadComma` support.
- **Expanded Verification Suite (75 Tests):** Added `ThemeContrastTest` (WCAG 2.1 verification across all 7 palettes including `TactileKeycap`, utility contrast, digit/memory canvas separation, Braun-inspired Clear keycap/swatch checks, and decoupled error container contrast), `TypographyAndGlyphsTest` (`KeycapGlyph` completeness, `CalculatorFontPalette` width buckets/roundness, and `TACTILE_KEYCAP` metadata), `TactileAndKeyboardRobolectricTest`, `appendParenthesis`/`toggleSign` engine unit tests, Tactile Keycap vector-toggle & `AC`/`C`/`( )`/`+/−`/locale-decimal UI tests, dynamic `AC`/`C`, 95% memory key sizing, touch-down (`onPress`) feedback, dual `0`/decimal & Settings extra-key UI tests, memory precision/separator parity tests, dot-free memory chip regression tests, optimistic settings tests, and `reformatResultSeparators` coverage.

### Changed
- **Google Sans Flex v6.000 Variable Font Migration:** Replaced bundled static `outfit.ttf` and `inter.ttf` with the single official **Google Sans Flex v6.000 Android** variable `.ttf` (`google_sans_flex.ttf`), activating true interpolated weights (`300`–`700`), optical sizing (`opsz`), horizontal display condensing buckets (`wdth = 100/90/80/72`), theme-aware roundness (`ROND = 25` standard / `90` Tactile Keycap), axis spacing (`SPAC`), subtle slant family (`slnt = -8`), and OpenType tabular lining figures (`tnum, lnum`). Updated About open-source licenses accordingly.
- **Flat Borderless Keycaps (Standard Themes):** Removed all drop shadows, tonal elevation, and perimeter hairline borders from keypad buttons, the `memory_indicator_chip`, and the one-handed side-switch button across the 7 standard themes. Tactile feel comes from lifted tonal surface separation across Dark/AMOLED/Obsidian/Nordic/Braun palettes, instant pressed fill shifts, a snappy `0.955×` scale-down (`60ms` press / `110ms` release), and subtle ripple feedback.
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
- **Display Gesture & Font-Scale Safety:** Switched swipe-down/swipe-delete thresholds from raw pixels to density-scaled `48.dp`/`40.dp`, replaced the swipe-down sentinel with a clean boolean trigger guard, guarded horizontal swipe-to-delete when long expressions scroll horizontally, and changed `result_container` from fixed `.height(...)` to `.heightIn(min = ...)`.
- **Theme Flash on Reopen from RAM:** Added a lightweight synchronous `SharedPreferences` theme cache (`recall_theme_cache`) mirrored by `SettingsRepository` and read on frame 0 in both `CalculatorViewModel` and `MainActivity` (with `resolveThemeBackgroundColor` and matching `values/themes.xml` & `values-night/themes.xml` window backgrounds) so closing and reopening from RAM never flashes the default Blue `SYSTEM` theme.
- **Jittery History Swipe-Up Dismissal:** Replaced per-frame coroutine `Animatable.snapTo(...)` calls and pre-close snap-back in `HistoryPanel` with a synchronous `mutableFloatStateOf` drag offset, `VelocityTracker` flick detection across header/handle/empty states, hoisted locale lookup, and a clean GPU-composited `AnimatedContent` vertical exit (removing the competing `sharedBounds` morph and `animateContentSize` thrash).
- **Button Press Blinking (Standard Themes):** Replaced abrupt fill swaps and out-of-phase circular ripples in `CalcKeyButton` with synchronized `animateColorAsState` tonal fill interpolation (`6%–10%` delta), GPU `graphicsLayer` `0.955×` scale-down (`55ms` down / `165ms` up), and `indication = null` across all 7 standard themes.
- **Refined Google Sans Flex v6.000 Type System & Optical Operator Balancing:** Calibrated lighter interpolated variable weights (`display` `320`, `keycap` `340`, `ui` `390`, `label` `400`, reserving heavier strokes for a future high-contrast mode), ensured full `Light`–`Bold` continuity across all 4 `wdth` buckets, tuned `ROND` (`14f` standard / `88f` Tactile Keycap) and `opsz`/`SPAC` coordinates, fixed tight tracking on small display previews/errors, enlarged `+ − × ÷ =` to `1.42×` digits with `+0.048em` optical lift and a dedicated lighter `fonts.operator` family (`260` standard / `280` Tactile Keycap), and kept `%` balanced at `1.03×`.
- **Performance & Edge-Case Audit Fixes:** Deferred `OneHandedContainer` resize-scale reads into `layout`/`graphicsLayer` phases, removed per-frame `listOf(Triple(...))` shadow allocations in `TactileKeycapButton`, short-circuited empty history grouping before touching `ZoneId`/`LocalDate`, guarded `handleToggleSign` null checks before mutating session state, and aligned `handleMemoryDelta`/`handleMemoryRecall` error checks across both persisted and live-preview errors.
- **Optimistic Settings Consistency:** Extended typed pending DataStore overrides to all remaining mutable settings (`dynamicColor`, `hapticsEnabled`, `soundEnabled`, `separatorStyle`, `keepScreenOn`, `historyEnabled`, `historyAutoDelete`, `separateDecimalKey`, `memoryPulseEnabled`).
- **3-Stage Expression Overflow & Hair-Space Operators:** Added `NumberFormatter.formatExpressionForDisplay` inserting thin hair spaces (`\u200A`) and zero-width break hints (`\u200B`) strictly around binary operators for display (keeping canonical expressions and copy/share strings compact, and stripping them on paste). Upgraded `CalculatorDisplay` to auto-shrink single-line first, wrap cleanly onto two lines before binary operators second, and switch to horizontal scrolling with `DstIn` alpha edge fade masks only if still overflowing.
- **Minimal Memory Chip Pulse & Settings Toggle:** Refined the `memory_indicator_chip` pulse on `m+`, `m−`, and `mr` to a whisper-subtle, non-snapping `1.012×` micro-breath (`90ms` in / `220ms` out) with a `4.5%` monochrome luminance lift toward `memoryChipContent` (no `primary` hue bleed, skipped on initial `0 → non-zero` reveal and when system animations are disabled), plus a persisted **Settings → Feedback → Memory chip pulse** toggle (`memoryPulseEnabled`). Upgraded top-right History and Settings icons to `Icons.Rounded.*` to match the geometric weight of `⌫`.
- **Braun Fresh-Install Default Theme:** Changed the default `ThemeMode` from `SYSTEM` to `BRAUN` across `AppSettings`, `SettingsRepository` (including cold-start `CachedThemeSettings`), `CalculatorTheme`, and `themes.xml`/`values-night/themes.xml` (`#F2F0EC`) so first launches open directly in Braun with zero theme flash.
- **Stable Display Typography (`wdth = 100`):** Stopped `CalculatorFontPalette.displayFamilyForLength()` from snapping Google Sans Flex across squished `90/80/72` width and `48/38/28` optical-size buckets while typing, locking active expressions, results, and history cards to natural `wdth = 100`, `opsz = 60` proportions with gentler font-size steps (`56 → 48 → 40 → 34 → 30sp` single-line, `30 → 26 → 24sp` two-line wrap, then scroll with edge fades).
- **Optional Separate Decimal Key Toggle:** Kept `00` + combined `0.` (long-press decimal) as the default bottom row and added **Settings → Separate decimal key** (`separateDecimalKey`, with `KeycapGlyph.DECIMAL` support for Tactile Keycap) to switch to standalone `0` + `.`/`,` keys.
- **Stationary History Swipe-Up Dismissal Fix:** Moved vertical drag-to-dismiss handling in `HistoryPanel` onto an untranslated stationary outer `Box` (`PointerEventPass.Initial` + `lazyListState.canScrollForward`) so `graphicsLayer.translationY` can no longer shift pointer coordinates under the finger and trigger jitter/vibration.
- **Onboarding 2×2 Theme Picker:** Replaced the cramped 4-column welcome theme row with a spacious 2×2 grid displaying **Braun**, **Tactile Keycap**, **Nordic Slate**, and **AMOLED Black**.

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
