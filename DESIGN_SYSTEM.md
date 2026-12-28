# Design System — Recall

**Recall** merges **Material Design 3** foundations with **tactile hardware minimalism** inspired by Braun / Dieter Rams industrial design and Samsung One UI reachability ergonomics.

---

## 1. Functional Color Roles

Every surface and key category maps to an explicit semantic token inside `LocalCalculatorKeyColors` (`app/src/main/java/com/example/ui/theme/Theme.kt`):

| Semantic Role | Controls | Visual Intent |
| :--- | :--- | :--- |
| **Display Surface** | `displaySurface` | Recessed tonal container separating expression/result from keypad keys |
| **Digits** | `0–9`, `00`, `.`, `⌫` (`digitContainer` / `digitContent`) | High-legibility, low-glare primary keycaps |
| **Memory** | `mc`, `m+`, `m−`, `mr`, `m =` chip (`memory*`) | Receding background; intensifies (`memoryActive*`) only when memory is non-zero |
| **Operators & Modifier** | `÷`, `×`, `−`, `+` (`operator*`), `%` (`utility*`) | Medium tonal weight creating a distinct logic/arithmetic column and row |
| **Clear (`C`)** | `C` (`clearContainer` / `clearContent`) | Cautionary coral / terracotta tint signaling destructive reset |
| **Equals (`=`)** | `=` (`equalsContainer` / `equalsContent`) | Sole dominant focal anchor mapped to `colorScheme.primary` |

---

## 2. Color Palettes & Tokens

All hex values are defined in `app/src/main/java/com/example/ui/theme/Color.kt`.

### Standard & Dynamic Modes
Dynamic Color (Android 12+ / API 31+) is supported on `SYSTEM`, `LIGHT`, `DARK`, and `AMOLED` modes when enabled by the user.

| Mode | Canvas (`background`) | Display (`displaySurface`) | Digits | Operators (`÷ × − +`) | Clear (`C`) | Equals (`=`) |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Light (Refined Material You)** | `#F3F5FA` | `#ECEFF7` | `#FFFFFF` / `#161B29` | `#D3DCF2` / `#14328A` | `#FDE2E1` / `#B91C1C` | `#1D4ED8` / `#FFFFFF` |
| **Dark (Refined Material You)** | `#11141C` | `#181C27` | `#202635` / `#EEF1F6` | `#26355E` / `#98BAFF` | `#3B2025` / `#F87171` | `#6099FF` / `#0B1426` |
| **AMOLED Black** | `#000000` | `#0C0F16` | `#171B24` / `#E9EDF2` | `#1E2B4D` / `#91B4FF` | `#361C20` / `#F87171` | `#5B93FF` / `#091122` |

### Curated Fixed Palettes (`ThemeMode.isCuratedPalette == true`)
Curated palettes disable wallpaper Dynamic Color (`dynamicColorAllowed = supportsDynamicColor && !settings.themeMode.isCuratedPalette`) to preserve calibrated contrast:

| Palette | Canvas | Display | Digits | Operators & `%` | Clear (`C`) | Equals (`=`) |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **Braun / Dieter Rams** | `#F2F0EC` | `#E8E5DF` | `#FFFFFF` / `#1C1C1E` | `#D6D2C9` / `#1C1C1E` | `#E05A47` / `#FFFFFF` | `#1C1C1E` / `#FFFFFF` |
| **Nordic Slate & Sage** | `#F4F6F5` | `#EBF0ED` | `#FFFFFF` / `#1E2923` | `#D3E0D9` / `#1E2923` | `#F2D6D3` / `#9E3B33` | `#2D6A4F` / `#FFFFFF` |
| **Obsidian & Amber** | `#121316` | `#1A1C20` | `#22252A` / `#F3F4F6` | `#2C3038` / `#F59E0B` | `#3A2022` / `#F87171` | `#F59E0B` / `#121316` |

> **System Bar Contrast:** `CalculatorTheme` automatically updates `isAppearanceLightStatusBars` and `isAppearanceLightNavigationBars` from `colorScheme.background.luminance() > 0.5f`. Never hardcode hex values inside UI Composables—always read from `MaterialTheme.colorScheme` or `LocalCalculatorKeyColors.current`.

---

## 3. Typography & Tabular Numerals

Recall bundles **Outfit** (`res/font/outfit.ttf`) and **Inter** (`res/font/inter.ttf`) locally via `Type.kt` (no downloadable fonts). OpenType **tabular figures (`tnum`)** are enabled on numeric styles so values align cleanly and never jitter horizontally as expressions update.

| Token | Font Family | Weight | Size / Line Height | Tracking / Features | Usage |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `displayLarge` | Outfit | Normal | `54sp` / `60sp` | `-1.0sp`, `tnum` | Primary expression & result base |
| `displayMedium` | Outfit | Normal | `42sp` / `48sp` | `-0.5sp`, `tnum` | Compact large display figures |
| `headlineLarge` | Outfit | Medium | `30sp` / `36sp` | `tnum` | Secondary expression / preview scaling |
| `headlineMedium` | Outfit | Medium | `24sp` / `30sp` | `tnum` | History entry results |
| `titleLarge` | Outfit | SemiBold | `22sp` / `28sp` | — | Screen titles (History, Settings) |
| `titleMedium` | Inter | SemiBold | `16sp` / `22sp` | `+0.1sp` | Empty-state headings, one-handed header |
| `titleSmall` | Inter | SemiBold | `13sp` / `18sp` | `+0.4sp` | Settings section headers, History date headers |
| `bodyLarge` | Inter | Normal | `16sp` / `22sp` | — | Settings item titles, onboarding copy |
| `bodyMedium` | Inter | Normal | `14sp` / `20sp` | — | Settings subtitles, History expressions |
| `labelLarge` | Inter | Medium | `14sp` / `20sp` | `tnum` | Buttons, memory chip (`m = ...`), scale badge |
| `labelMedium` | Inter | Medium | `12sp` / `16sp` | `tnum` | Compact badges & captions |

### Responsive Font Scaling Rules
- **Expression Auto-Shrink (`CalculatorDisplay.kt`):** Smoothly spring-animates from `64sp` (`≤ 6` chars) → `56sp` → `48sp` → `40sp` → `32sp` → `28sp` → `24sp` (`> 22` chars); shrinks to `26sp` / `24sp` once a final result is shown (`0.72f` multiplier, `18sp` floor in compact two-pane layouts).
- **Result & Live Preview:** `50sp` (`≤ 10`), `38sp` (`≤ 14`), `30sp` (`> 14`) for final results; `28sp` at `72%` alpha for live previews; `24sp` in `error` color on errors (`0.74f` multiplier, `16sp` floor when compact).
- **Accessibility Keycap Safety (`CalculatorKeypad.kt`):** `keyScaleFactor = if (fontScale > 1.3f) 1.3f / fontScale else 1f` prevents label clipping on `360dp` displays at 200% OS font scaling.

---

## 4. Shapes, Spacing & Adaptive Grid

### Shape Tokens (`CalculatorShapes`)
- `small`: `12.dp`
- `medium`: `18.dp` (`HistoryEntryCard`)
- `large`: `28.dp` (`CalculatorDisplay` surface, History panel surface, onboarding welcome card)
- `extraLarge`: `32.dp`
- **Keypad Keys:** `26.dp` corner radius (`20.dp` compact); **Memory Keys & Chips:** `CircleShape` (`999.dp`).
- **One-Handed Frame:** Interpolates corner radius `0.dp → 36.dp` (`FRAME_MAX_CORNER`), elevation `0.dp → 10.dp`, with `8.dp` (`FRAME_OUTER_MARGIN`) screen margin.

### Layout Proportions & Breakpoints
- **Portrait Single-Pane:** `Display (0.30f)` + `Keypad (0.70f)`, `12.dp` horizontal / `8.dp` vertical screen padding, `8.dp` keypad gaps (`6.dp` in compact mode).
- **Adaptive Two-Pane (`maxWidth >= 600.dp || (maxWidth > maxHeight && maxWidth >= 520.dp)`):** Calculator (`1.18f`) + `VerticalDivider` + persistent `HistoryPanel` (`0.82f`); One-Handed Mode is automatically unavailable in two-pane or short (`maxHeight < 520.dp`) viewports.

---

## 5. Component Guidelines

- **`CalcKeyButton` & `PillKey` (`CalculatorKeypad.kt`):** Keep signatures limited to primitive state flags + stable lambdas so expression edits do not recompose the keypad. Keys animate scale on press (`0.94f` for grid keys, `0.93f` for memory pills).
- **`CalculatorDisplay` (`CalculatorDisplay.kt`):** Maintains a `1.dp` border (`outlineVariant` at `35%` alpha), horizontal `rememberScrollState()` auto-scrolling to end on expression updates, `LiveRegionMode.Polite` on `result_container`, and a long-press Copy/Paste menu.
- **`OneHandedContainer` (`OneHandedContainer.kt`):** Renders a three-pass outer perimeter glow behind the GPU-scaled frame (`drawBehind` on the parent `BoxWithConstraints`) and an inner rim stroke (`drawWithContent`), keeping child layout constraints completely constant.
- **`HistoryEntryCard` (`HistoryScreen.kt`):** Uses `animateContentSize()`, displays formatted expressions right-aligned above `= <result>`, and exposes a `MoreVert` overflow menu (`Copy all`, `Copy result only`, `Share`, `Delete`).
- **`SettingsScreen` (`SettingsScreen.kt`):** Constrains content width with `Modifier.widthIn(max = 640.dp)` centered horizontally, groups rows inside `22.dp` tonal cards (`64.dp` min row height), and accepts `applyWindowInsets = false` when hosted inside the root `Scaffold` / `OneHandedContainer`.

---

## 6. Motion & App Icon

- **Easing & Springs:** One-handed enter/exit uses `CubicBezierEasing(0.2f, 0f, 0f, 1f)` (`280ms` enter / `240ms` exit); side switching and resize settling use non-bouncy springs (`DampingRatioNoBouncy`, `460f` / `520f`); live corner drag uses `snap()` for zero-lag tracking.
- **Launcher Icon:** Adaptive icon (`ic_launcher.xml`, `ic_launcher_round.xml`) featuring a 2×2 tactile keycap grid (`+`, `−`, `×` in `#F4F6FA` / `#131A26`; coral-orange `#FF5B35` `=` key) on a `#182430` background (`ic_launcher_background.xml`), paired with a vector monochrome layer (`ic_launcher_monochrome.xml`) for Android 13+ themed icons and pre-rendered `mdpi`–`xxxhdpi` square/round PNG fallbacks.

---

## 7. Accessibility Rules

- Enforce `>= 48.dp × 48.dp` touch targets on every clickable component (`IconButton`, `minimumInteractiveComponentSize()`, `heightIn(min = 48.dp)`, and `48.dp` resize grip).
- Provide non-null `contentDescription` on all functional icons/images, `onClickLabel` / `onLongClickLabel` on gesture targets, and `LiveRegionMode.Polite` on live evaluation output.
