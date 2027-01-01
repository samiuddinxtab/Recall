# Design System — Recall

**Recall** merges **Material Design 3** foundations with **tactile hardware minimalism** inspired by Braun / Dieter Rams industrial design and Samsung One UI reachability ergonomics.

---

## 1. Functional Color Roles

Every surface and key category maps to an explicit semantic token inside `LocalCalculatorKeyColors` (`app/src/main/java/com/example/ui/theme/Theme.kt`):

| Semantic Role | Controls | Visual Intent |
| :--- | :--- | :--- |
| **Display Surface** | `displaySurface` | Recessed tonal container separating expression/result from keypad keys |
| **Digits** | `0–9` (with hold-for-decimal legend inside `0`), `00`, `⌫` (`digitContainer` / `digitContent`) | High-legibility, low-glare primary keycaps |
| **Memory** | `mc`, `m+`, `m−`, `mr`, `m =` chip (`memory*`) | Distinct, static, flat borderless accent squircles scaled to **95%** of all other keys (`memoryContainer` / `memoryContent`, invariant across memory states), paired with a flat borderless, dot-free `m = ...` display chip |
| **Operators & Modifier** | `÷`, `×`, `−`, `+` (`operator*`), `( )` / `+/−` & `%` (`utility*`) | Medium tonal weight creating a distinct logic/arithmetic column and row |
| **Clear (`AC` / `C`)** | `AC` when empty / `C` otherwise (`clearContainer` / `clearContent`) | Bold Braun-inspired solid signal crimson/terracotta keycap with crisp `#FFFFFF` ink across every theme |
| **Equals (`=`)** | `=` (`equalsContainer` / `equalsContent`) | Sole dominant focal anchor mapped to `colorScheme.primary` |

---

## 2. Color Palettes & Tokens

All hex values are defined in `app/src/main/java/com/example/ui/theme/Color.kt`.

### Standard & Dynamic Modes
Dynamic Color (Android 12+ / API 31+) is supported on `SYSTEM`, `LIGHT`, `DARK`, and `AMOLED` modes when enabled by the user.

| Mode | Canvas (`background`) | Display (`displaySurface`) | Digits | Operators (`÷ × − +`) | Clear (`AC` / `C`) | Equals (`=`) |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Light (Refined Material You)** | `#F3F5FA` | `#ECEFF7` | `#FFFFFF` / `#161B29` | `#D3DCF2` / `#14328A` | `#C42D35` / `#FFFFFF` | `#1D4ED8` / `#FFFFFF` |
| **Dark (Refined Material You)** | `#11141C` | `#181C27` | `#232A3A` / `#EEF1F6` | `#283966` / `#A2C2FF` | `#C43B34` / `#FFFFFF` | `#6099FF` / `#0B1426` |
| **AMOLED Black** | `#000000` | `#0C0F16` | `#191E29` / `#E9EDF2` | `#213159` / `#9EBEFF` | `#B8352F` / `#FFFFFF` | `#5B93FF` / `#091122` |

### Curated Fixed Palettes (`ThemeMode.isCuratedPalette == true`)
Curated palettes disable wallpaper Dynamic Color (`dynamicColorAllowed = supportsDynamicColor && !settings.themeMode.isCuratedPalette`) to preserve calibrated contrast:

| Palette | Canvas | Display | Digits | Operators & `%` | Clear (`AC` / `C`) | Equals (`=`) |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Braun / Dieter Rams** | `#F2F0EC` | `#E8E5DF` | `#FFFFFF` / `#1C1C1E` | `#D6D2C9` / `#1C1C1E` | `#BD3B29` / `#FFFFFF` | `#1C1C1E` / `#FFFFFF` |
| **Nordic Slate & Sage** | `#F4F6F5` | `#EBF0ED` | `#FFFFFF` / `#1E2923` | `#CFE0D7` / `#1E2923` | `#B64035` / `#FFFFFF` | `#2D6A4F` / `#FFFFFF` |
| **Obsidian & Amber** | `#121316` | `#1A1C20` | `#252930` / `#F3F4F6` | `#2E333D` / `#F59E0B` | `#B83E28` / `#FFFFFF` | `#F59E0B` / `#121316` |
| **Tactile Keycap** | `#141D28` | `#101822` | `#EEF2F6` / `#141D28` *(skirt `#B0B7C0`)* | `#D7DEE6` / `#141D28` *(skirt `#98A2AE`)* | `#B42C36` / `#FFFFFF` *(skirt `#7A1921`, rim `#EB7F87`)* | `#D14114` / `#FFFFFF` *(top `#F26A36`, skirt `#B83B14`, rim `#FFB088`)* |

> **Tactile Keycap Memory Row:** Uses cool slate caps (`#C6D2E0` / `#141D28`, skirt `#8392A4`) at 95% dimensions with no indicator dots.

> **System Bar Contrast:** `CalculatorTheme` automatically updates `isAppearanceLightStatusBars` and `isAppearanceLightNavigationBars` from `colorScheme.background.luminance() > 0.5f`. Never hardcode hex values inside UI Composables—always read from `MaterialTheme.colorScheme` or `LocalCalculatorKeyColors.current`.

---

## 3. Typography & Variable Font System

Recall bundles a single official **Google Sans Flex v6.000 Android** variable font (`res/font/google_sans_flex.ttf`, `Type.kt`, no downloadable fonts). All 6 variable axes (`wght`, `opsz`, `wdth`, `ROND`, `slnt`, `SPAC`) are pre-cached into semantic `CalculatorFontPalette` instances (`LocalCalculatorFonts`) for zero per-frame allocations. OpenType **tabular lining figures (`tnum, lnum`)** prevent horizontal jitter as expressions update (`SlashedZeroTabularFeatures = "tnum, lnum, zero"` is also exposed).

| Theme Roundness (`ROND`) | Palette Instance | Character |
| :--- | :--- | :--- |
| `14f` (`STANDARD_ROUNDNESS`) | `StandardFontPalette` | Refined, crisp geometric precision across all 7 standard themes |
| `88f` (`KEYCAP_ROUNDNESS`) | `KeycapFontPalette` | Friendly, rounded double-shot molding feel exclusively for **Tactile Keycap** |

### Locked Display Width (`displayWidth100`)
Active expressions, results, and history cards stay locked to natural-proportion `displayWidth100` (`wdth = 100`, `opsz = 60`, `SPAC = 0`) across all lengths so typing long numbers never triggers jarring horizontal squishing or optical-size snapping mid-entry (`displayWidth90` / `80` / `72` remain pre-cached inside `CalculatorFontPalette` if needed in the future).

| Token | Role Family | `opsz` / `SPAC` | Variable `wght` (Normal/Medium) | Size / Line Height | Tracking / Features | Usage |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `displayLarge` | `displayWidth100` | `60` / `0` | `320` (Normal) | `54sp` / `60sp` | `-0.8sp`, `tnum, lnum` | Primary expression & result base |
| `displayMedium` | `displayWidth100` | `60` / `0` | `320` (Normal) | `42sp` / `48sp` | `-0.4sp`, `tnum, lnum` | Compact large display figures |
| `headlineLarge` | `heading` | `24` / `0` | `370` (Normal) | `30sp` / `36sp` | `-0.2sp`, `tnum, lnum` | Secondary expression / preview scaling |
| `headlineMedium` | `heading` | `24` / `0` | `370` (Normal) | `24sp` / `30sp` | `-0.1sp`, `tnum, lnum` | History entry results (uses `displayFamilyForLength`, Medium `440`) |
| `titleLarge` | `heading` | `24` / `0` | `470` (Medium) | `22sp` / `28sp` | — | Screen titles (History, Settings, About) |
| `titleMedium` | `ui` | `15` / `1` | `490` (Medium) | `16sp` / `22sp` | `+0.05sp` | Empty-state headings, one-handed header |
| `titleSmall` | `label` | `12` / `5` | `500` (Medium) | `13sp` / `18sp` | `+0.25sp` | Settings section headers, History date headers |
| `bodyLarge` | `ui` | `15` / `1` | `390` (Normal) | `16sp` / `22sp` | — | Settings item titles, onboarding copy |
| `bodyMedium` | `ui` | `15` / `1` | `390` (Normal) | `14sp` / `20sp` | — | Settings subtitles, History expressions |
| `labelLarge` | `label` | `12` / `5` | `500` (Medium) | `14sp` / `20sp` | `tnum, lnum` | Buttons, memory chip (`m = ...`), scale badge |
| `labelMedium` | `label` | `12` / `5` | `500` (Medium) | `12sp` / `16sp` | `tnum, lnum` | Compact badges & captions |

> **Additional Role Families:** `keycap` (`opsz = 40`, `wght = 340` standard / `360` Tactile Keycap, `SPAC = 0`) renders digits, `00`, `AC`/`C`, `( )`, `+/−`, `%`, and memory legends; `operator` (`opsz = 56`, `wght = 260` standard / `280` Tactile Keycap, `SPAC = 0`) balances the stroke thickness of optically enlarged `+`, `−`, `×`, `÷`, `=`; `subtleSlant` (`opsz = 16`, `slnt = -7f`, `SPAC = 1`) provides a subtle italic accent family. Heavier weights are intentionally reserved for a future high-contrast mode.

### Responsive Font Scaling Rules
- **Expression Overflow, GPU Scaling & Hair Spaces (`CalculatorDisplay.kt`, `NumberFormatter.kt`):** Binary operators (`+`, `−`, `×`, `÷`) are rendered with thin hair spaces (`\u200A`) and zero-width break hints (`\u200B`) strictly inside a `VisualTransformation` for display without mutating canonical expressions or clipboard copy/share (`NumberFormatter.cleanForClipboard`). Overflow follows a smooth 3-stage pipeline measured via `TextMeasurer` with locked `wdth = 100` proportions around a single keyboard-suppressed `BasicTextField`: (1) continuous single-line GPU `placeWithLayer` scaling (`56sp` down to `30sp` equivalent, `22sp` compact floor) inside a fixed-height container (`Animatable` snaps cleanly when shrinking so newly entered digits fit inside bounds on frame 0 with zero horizontal sawtooth or vertical bounce, and eases upward on Backspace), (2) clean 2-line wrap preferring breaks before binary operators (`28sp → 24sp`, `20sp` floor), and (3) horizontal scrolling with `DstIn` alpha gradient edge fade masks (`26.dp`) only if still overflowing 2 lines.
- **Result & Live Preview:** `50sp` (`≤ 10`), `38sp` (`≤ 14`), `30sp` (`> 14`) for final results; `28sp` at `92%` alpha for WCAG AA live previews; `24sp` in `error` color on errors (`0.74f` multiplier, `16sp` floor when compact). `result_container` uses `.heightIn(min = ...)` so wrapped text never clips at high font scales.
- **Accessibility Keycap Safety (`CalculatorKeypad.kt`):** `keyScaleFactor = if (fontScale > 1.3f) 1.3f / fontScale else 1f` prevents label clipping on `360dp` displays at 200% OS font scaling.

---

## 4. Shapes, Spacing & Adaptive Grid

### Shape Tokens (`CalculatorShapes`)
- `small`: `12.dp`
- `medium`: `18.dp` (`HistoryEntryCard`)
- `large`: `28.dp` (`CalculatorDisplay` surface, History panel surface, onboarding welcome card)
- `extraLarge`: `32.dp`
- **All Keypad Keys:** Unified adaptive squircle corner radius (`min(keyWidth, rowKeyHeight) * 0.30f`, clamped `14.dp..28.dp`) with **zero drop shadow, zero elevation, and zero perimeter borders**. Memory keys (`mc`, `m+`, `m−`, `mr`) scale to **95%** of the main keycap width, height, and corner radius, centered inside equal-height grid slots.
- **Memory Indicator Chip (`m = ...`):** Flat, borderless, dot-free `CircleShape` tonal pill (`shadowElevation = 0.dp`, `tonalElevation = 0.dp`).
- **One-Handed Frame:** Interpolates corner radius `0.dp → 36.dp` (`FRAME_MAX_CORNER`), elevation `0.dp → 10.dp`, with `8.dp` (`FRAME_OUTER_MARGIN`) screen margin.

### Layout Proportions & Breakpoints
- **Portrait Single-Pane:** `Display (0.30f)` + `Keypad (0.70f)`, `12.dp` horizontal / `8.dp` vertical screen padding, `8.dp` keypad gaps (`6.dp` in compact mode).
- **Adaptive Two-Pane (`maxWidth >= 600.dp || (maxWidth > maxHeight && maxWidth >= 520.dp)`):** Calculator (`1.18f`) + `VerticalDivider` + persistent `HistoryPanel` (`0.82f`); One-Handed Mode is automatically unavailable in two-pane or short (`maxHeight < 520.dp`) viewports.

---

## 5. Component Guidelines

- **`CalcKeyButton` (`CalculatorKeypad.kt`):** Single unified flat, borderless composable for all 24 keys across the 7 standard themes (`mc`, `m+`, `m−`, `mr`, digits, operators, `( )`/`+/−`, `%`, `AC`/`C`, `⌫`, `=`). Zero `shadowElevation`, zero `tonalElevation`, zero borders, and `indication = null` (no circular ripple flash). Tactile feel comes from lifted tonal surface separation, smooth **`animateColorAsState`** pressed fill interpolation read in `drawBehind` (`6%` darker on light fills, `9%–10%` lighter/deeper on dark/accent fills) synchronized with a GPU `graphicsLayer` `0.955×` scale-down (`55ms` press / `165ms` release, `FastOutSlowInEasing`), and immediate touch-down haptics/sound via `PressInteraction.Press`. All calculator face typography uses Regular role weight (`FontWeight.Normal` mapped to lighter variable `wght`): digits (`0`–`9`, `00` with `-2.0sp` tracking, `C`, `( )`) `min(rowKeyHeight * 0.56f, keyWidth * 0.56f)` (`32..40sp` compact / `40..48sp` standard), `%` at `1.03×` digits, optically balanced operators (`÷`, `×`, `−`, `+`, `=`) at **`1.42×` digits** using the lighter `fonts.operator` family with **`+0.048em` upward centering**, 2–3 char labels (`AC`, `mc`, `m+`, `m−`, `mr`, `+/−`) `min(rowKeyHeight * 0.48f, keyWidth * 0.44f)` (`28..36sp` / `36..42sp`), and the bottom-right decimal separator legend inside `0` at `0.84×` digits (`34..42sp`, `0.78f` alpha). Memory keys stay visually static at **95%** size with no dots; Row 1 Column 2 renders `( )` by default or `+/−` via Settings; `key_clear` displays `AC` when the calculation area is empty and `C` otherwise.
- **`TactileKeycapButton` & `KeycapVectorGlyphs` (`TactileKeycapButton.kt`, `KeycapVectorGlyphs.kt`):** Activated solely by **`ThemeMode.TACTILE_KEYCAP`**. Uses `ContinuousSquircleShape` (smoothing `0.62f`, adaptive corner `18..30.dp`), a soft zero-allocation 3-pass compressing ambient shadow, an extruded side-wall skirt (`4..5.dp` main / `3.5..4.dp` memory), a vertical top-face gradient with cached stops, a `1.6.dp` beveled top-edge rim highlight, ripple-free (`indication = null`) spring travel (`dampingRatio = 0.72f`, `stiffness = 1350f`) read solely inside `Canvas`/`graphicsLayer`, and immediate `PressInteraction.Press` actuation routed through `onPressDown` (`VibratorManager` + `SoundPool`). Controlled by **Settings → Vector keycap glyphs** (`setting_vector_keycap_glyphs_switch`, default `ON`, active only in Tactile Keycap): when `ON`, all 24 keys (plus `AC`/`C`, `( )`/`+/−`, standalone decimal key, and `.`/`,` decimal legend) render uniform rounded-stroke Compose vector paths (`KeycapGlyph`, 27 entries); when `OFF`, keys render rounded Google Sans Flex (`ROND = 88f`) legends with balanced `fonts.operator` scaling/centering. **Settings → Separate decimal key** (`setting_separate_decimal_key_switch`, default `OFF`) switches the bottom row from `00` + combined `0.` to standalone `0` + dedicated decimal key (`.` / `,`).
- **`CalculatorDisplay` (`CalculatorDisplay.kt`):** Maintains a `1.dp` border (`outlineVariant` at `35%` alpha), flat borderless dot-free `memory_indicator_chip` (`shadowElevation = 0.dp`) with an ultra-subtle, toggleable micro-breath (`1.012×` smooth ease + `0.045f` monochrome lift toward `memoryChipContent`, zero `primary` hue bleed, skipped on initial `0 → non-zero` reveal and when `MotionDurationScale == 0f`, controlled by **Settings → Memory chip pulse**), bold `Icons.Rounded.History` & `Icons.Rounded.Settings` icons matching the geometric keypad weight, a keyboard-suppressed (`InterceptPlatformTextInput`) `BasicTextField` whose cursor is hidden on idle/normal typing and revealed only while touching and holding (with draggable selection handles and inline `SelectionActionPill` for **Copy**, **Share**, **Select all**), hair-spaced binary operators with locked `wdth = 100` typography and 3-stage zero-bounce GPU overflow, `LiveRegionMode.Polite` on `result_container`, `heightIn(min = ...)` font-scale safety, density-scaled swipe-down threshold (`48.dp`), and a long-press Copy/Share/Paste menu.
- **`OneHandedContainer` (`OneHandedContainer.kt`):** Renders a three-pass outer perimeter glow behind the GPU-scaled frame (`drawBehind` on the parent `BoxWithConstraints`) and an inner rim stroke (`drawWithContent`), deferring resize scale reads to `layout` / `graphicsLayer` phases so corner drags avoid parent recomposition.
- **`HistoryEntryCard` & `HistoryPanel` (`HistoryScreen.kt`):** Handles swipe-up dismissal on an untranslated stationary outer `Box` (`PointerEventPass.Initial` + `lazyListState.canScrollForward`) so `graphicsLayer.translationY` never shifts pointer coordinates under the finger—eliminating jitter/vibration across header, drag handle, empty/disabled states, and list bottom overscroll. Tracks velocity via `VelocityTracker`, releases straight into `AnimatedContent`'s GPU vertical slide exit with zero snap-back and at most one haptic tick, displays hair-spaced expressions right-aligned above `= <result>` (`Medium` `wght = 440`), and exposes a `MoreVert` overflow menu (`Copy all`, `Copy result only`, `Share`, `Delete`).
- **`SettingsScreen` (`SettingsScreen.kt`):** Constrains content width with `Modifier.widthIn(max = 640.dp)` centered horizontally, groups rows inside `22.dp` tonal cards (`64.dp` min row height), and accepts `applyWindowInsets = false` when hosted inside the root `Scaffold` / `OneHandedContainer`.

---

## 6. Motion & App Icon

- **Easing & Springs:** One-handed enter/exit uses `CubicBezierEasing(0.2f, 0f, 0f, 1f)` (`280ms` enter / `240ms` exit); side switching and resize settling use non-bouncy springs (`DampingRatioNoBouncy`, `460f` / `520f`); live corner drag uses `snap()` for zero-lag tracking.
- **Launcher Icon:** Adaptive icon (`ic_launcher.xml`, `ic_launcher_round.xml`) featuring a 2×2 tactile keycap grid (`+`, `−`, `×` in `#F4F6FA` / `#131A26`; coral-orange `#FF5B35` `=` key) on a `#182430` background (`ic_launcher_background.xml`), paired with a vector monochrome layer (`ic_launcher_monochrome.xml`) for Android 13+ themed icons and pre-rendered `mdpi`–`xxxhdpi` square/round PNG fallbacks.

---

## 7. Accessibility Rules

- Enforce `>= 48.dp × 48.dp` touch targets on every clickable component (`IconButton`, `minimumInteractiveComponentSize()`, `heightIn(min = 48.dp)`, and `48.dp` resize grip).
- Provide non-null `contentDescription` on all functional icons/images, `onClickLabel` / `onLongClickLabel` on gesture targets, and `LiveRegionMode.Polite` on live evaluation output.
