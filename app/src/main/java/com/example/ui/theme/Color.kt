package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Harmonious, ergonomically calibrated calculator palettes.
// Functional anchors:
// - Digits (0–9, 00, ., ⌫): Neutral, low-glare primary surfaces
// - Memory (mc, m+, m-, mr): Quiet, receding tint
// - Operators (÷ × − +) & Modifier (%): Distinct directional/logic weight
// - Clear (C): Cautionary coral / terracotta
// - Equals (=): Sole dominant focal anchor

// ---- 1. Refined Material You — Light (Unified cool periwinkle/indigo family) ----
val LightBackground = Color(0xFFF3F5FA)
val LightDisplaySurface = Color(0xFFECEFF7)
val LightOnSurface = Color(0xFF161B29)
val LightOnSurfaceVariant = Color(0xFF4E5A73)
val LightOutline = Color(0xFF6B7894)
val LightOutlineVariant = Color(0xFFD5DCED)

val LightPrimary = Color(0xFF1D4ED8) // Rich Royal Blue (=)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFD3DCF2)
val LightOnPrimaryContainer = Color(0xFF14328A)

val LightOperatorBg = Color(0xFFD3DCF2) // 35% saturation tint (÷ × − +)
val LightOperatorFg = Color(0xFF14328A)

val LightClearBg = Color(0xFFFDE2E1) // Warm coral-blush (C)
val LightClearFg = Color(0xFFB91C1C)

val LightUtilityBg = Color(0xFFE2E7F5) // 25% saturation tint (%)
val LightUtilityFg = Color(0xFF1E2E5C)

val LightDigitBg = Color(0xFFFFFFFF) // Pure crisp white (0–9, 00, ., ⌫)
val LightDigitFg = Color(0xFF161B29)

val LightMemoryBg = Color(0xFFEEF1F8) // 15% saturation tint (mc m+ m- mr)
val LightMemoryFg = Color(0xFF4A5673)
val LightMemoryActiveBg = Color(0xFFC9D4F0)
val LightMemoryActiveFg = Color(0xFF14328A)
val LightMemoryChipBg = Color(0xFFE2E7F5)
val LightMemoryChipFg = Color(0xFF1D3E99)

val LightError = Color(0xFFB91C1C)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFDE2E1)
val LightOnErrorContainer = Color(0xFF410002)

// ---- 2. Refined Material You — Dark (Unified indigo-slate stepped elevations) ----
val DarkBackground = Color(0xFF11141C)
val DarkDisplaySurface = Color(0xFF181C27)
val DarkOnSurface = Color(0xFFEEF1F6)
val DarkOnSurfaceVariant = Color(0xFF9AA4B8)
val DarkOutline = Color(0xFF6E7991)
val DarkOutlineVariant = Color(0xFF283044)

val DarkPrimary = Color(0xFF6099FF) // Luminous Royal Blue (=)
val DarkOnPrimary = Color(0xFF0B1426)
val DarkPrimaryContainer = Color(0xFF26355E)
val DarkOnPrimaryContainer = Color(0xFFD6E2FF)

val DarkOperatorBg = Color(0xFF26355E) // Operators (÷ × − +)
val DarkOperatorFg = Color(0xFF98BAFF)

val DarkClearBg = Color(0xFF3B2025) // Muted crimson (C)
val DarkClearFg = Color(0xFFF87171) // Soft coral

val DarkUtilityBg = Color(0xFF283148) // Modifier (%)
val DarkUtilityFg = Color(0xFF9FB8F5)

val DarkDigitBg = Color(0xFF202635) // Graphite indigo (0–9, 00, ., ⌫)
val DarkDigitFg = Color(0xFFEEF1F6)

val DarkMemoryBg = Color(0xFF171B25) // Recessed slate (mc m+ m- mr)
val DarkMemoryFg = Color(0xFF8F9BB3)
val DarkMemoryActiveBg = Color(0xFF2D3B63)
val DarkMemoryActiveFg = Color(0xFFD6E2FF)
val DarkMemoryChipBg = Color(0xFF232E4D)
val DarkMemoryChipFg = Color(0xFFC9D7FF)

val DarkError = Color(0xFFF87171)
val DarkOnError = Color(0xFF450A0A)
val DarkErrorContainer = Color(0xFF3B2025)
val DarkOnErrorContainer = Color(0xFFFECACA)

// ---- 3. Refined AMOLED Black (Unified indigo-slate, anti-halation ink) ----
val AmoledBlack = Color(0xFF000000)
val AmoledDisplaySurface = Color(0xFF0C0F16)
val AmoledOnSurface = Color(0xFFE9EDF2)
val AmoledOnSurfaceVariant = Color(0xFF939DB2)
val AmoledOutline = Color(0xFF5D677D)
val AmoledOutlineVariant = Color(0xFF1E2534)

val AmoledPrimary = Color(0xFF5B93FF) // Equals (=)
val AmoledOnPrimary = Color(0xFF091122)

val AmoledOperatorBg = Color(0xFF1E2B4D) // Operators (÷ × − +)
val AmoledOperatorFg = Color(0xFF91B4FF)

val AmoledClearBg = Color(0xFF361C20) // Clear (C)
val AmoledClearFg = Color(0xFFF87171)

val AmoledUtilityBg = Color(0xFF202738) // Modifier (%)
val AmoledUtilityFg = Color(0xFFA3BAF2)

val AmoledDigitBg = Color(0xFF171B24) // Digits (0–9, 00, ., ⌫)
val AmoledDigitFg = Color(0xFFE9EDF2)

val AmoledMemoryBg = Color(0xFF10131A) // Memory (mc m+ m- mr)
val AmoledMemoryFg = Color(0xFF858FA3)
val AmoledMemoryActiveBg = Color(0xFF253257)
val AmoledMemoryActiveFg = Color(0xFFD1DEFF)
val AmoledMemoryChipBg = Color(0xFF1C253F)
val AmoledMemoryChipFg = Color(0xFFC4D4FF)

// ---- 4. Braun / Dieter Rams (Tactile Minimalism) ----
val BraunBackground = Color(0xFFF2F0EC) // Warm Alabaster
val BraunDisplaySurface = Color(0xFFE8E5DF) // Recessed Stone
val BraunOnSurface = Color(0xFF1C1C1E) // Charcoal Ink
val BraunOnSurfaceVariant = Color(0xFF5C5852)
val BraunOutline = Color(0xFF7A756D)
val BraunOutlineVariant = Color(0xFFD5D1C8)

val BraunPrimary = Color(0xFF1C1C1E) // Obsidian (=)
val BraunOnPrimary = Color(0xFFFFFFFF)
val BraunPrimaryContainer = Color(0xFFD6D2C9)
val BraunOnPrimaryContainer = Color(0xFF1C1C1E)

val BraunOperatorBg = Color(0xFFD6D2C9) // Warm Pebble (÷ × − + %)
val BraunOperatorFg = Color(0xFF1C1C1E)

val BraunClearBg = Color(0xFFE05A47) // Signal Terracotta (C)
val BraunClearFg = Color(0xFFFFFFFF)

val BraunDigitBg = Color(0xFFFFFFFF) // Pure Crisp White (0–9, 00, ., ⌫)
val BraunDigitFg = Color(0xFF1C1C1E)

val BraunMemoryBg = Color(0xFFE6E3DC) // Muted Sand (mc m+ m- mr)
val BraunMemoryFg = Color(0xFF57534C)
val BraunMemoryActiveBg = Color(0xFFCFCBC2)
val BraunMemoryActiveFg = Color(0xFF1C1C1E)
val BraunMemoryChipBg = Color(0xFFDDD9D0)
val BraunMemoryChipFg = Color(0xFF1C1C1E)

// ---- 5. Nordic Slate & Sage (Calm & Ergonomic) ----
val NordicBackground = Color(0xFFF4F6F5) // Mist White
val NordicDisplaySurface = Color(0xFFEBF0ED) // Soft Sage Tint
val NordicOnSurface = Color(0xFF1E2923) // Deep Forest Slate
val NordicOnSurfaceVariant = Color(0xFF4E6056)
val NordicOutline = Color(0xFF6B7F74)
val NordicOutlineVariant = Color(0xFFD1DBD5)

val NordicPrimary = Color(0xFF2D6A4F) // Deep Botanical Emerald (=)
val NordicOnPrimary = Color(0xFFFFFFFF)
val NordicPrimaryContainer = Color(0xFFD3E0D9)
val NordicOnPrimaryContainer = Color(0xFF1E2923)

val NordicOperatorBg = Color(0xFFD3E0D9) // Muted Sage (÷ × − + %)
val NordicOperatorFg = Color(0xFF1E2923)

val NordicClearBg = Color(0xFFF2D6D3) // Dusty Rose (C)
val NordicClearFg = Color(0xFF9E3B33)

val NordicDigitBg = Color(0xFFFFFFFF) // Pure Crisp White (0–9, 00, ., ⌫)
val NordicDigitFg = Color(0xFF1E2923)

val NordicMemoryBg = Color(0xFFE3EAE6) // Pale Eucalyptus (mc m+ m- mr)
val NordicMemoryFg = Color(0xFF465B50)
val NordicMemoryActiveBg = Color(0xFFC1D3C9)
val NordicMemoryActiveFg = Color(0xFF173B2B)
val NordicMemoryChipBg = Color(0xFFD5E2DB)
val NordicMemoryChipFg = Color(0xFF1E4633)

// ---- 6. Obsidian & Amber (OLED-First Precision Dark Mode) ----
val ObsidianBackground = Color(0xFF121316) // Deep Carbon
val ObsidianDisplaySurface = Color(0xFF1A1C20) // Elevated Charcoal
val ObsidianOnSurface = Color(0xFFF3F4F6) // Soft Off-White
val ObsidianOnSurfaceVariant = Color(0xFF9CA3AF)
val ObsidianOutline = Color(0xFF6B7280)
val ObsidianOutlineVariant = Color(0xFF282C34)

val ObsidianPrimary = Color(0xFFF59E0B) // Warm Amber (=)
val ObsidianOnPrimary = Color(0xFF121316)
val ObsidianPrimaryContainer = Color(0xFF2C3038)
val ObsidianOnPrimaryContainer = Color(0xFFF59E0B)

val ObsidianOperatorBg = Color(0xFF2C3038) // Steel (÷ × − + %)
val ObsidianOperatorFg = Color(0xFFF59E0B) // Warm Amber

val ObsidianClearBg = Color(0xFF3A2022) // Muted Crimson Fill (C)
val ObsidianClearFg = Color(0xFFF87171) // Soft Coral

val ObsidianDigitBg = Color(0xFF22252A) // Graphite (0–9, 00, ., ⌫)
val ObsidianDigitFg = Color(0xFFF3F4F6)

val ObsidianMemoryBg = Color(0xFF181A1E) // Recessed Slate (mc m+ m- mr)
val ObsidianMemoryFg = Color(0xFF8E95A2)
val ObsidianMemoryActiveBg = Color(0xFF30353F)
val ObsidianMemoryActiveFg = Color(0xFFF3F4F6)
val ObsidianMemoryChipBg = Color(0xFF2B2518)
val ObsidianMemoryChipFg = Color(0xFFFBBF24)
