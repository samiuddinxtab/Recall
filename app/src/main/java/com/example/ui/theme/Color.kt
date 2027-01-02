package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Harmonious, ergonomically calibrated calculator palettes.
// Functional anchors:
// - Digits (0–9, 00, ⌫): Neutral, low-glare primary keycaps lifted off canvas
// - Memory (mc, m+, m−, mr): Distinct, static, flat accent keycaps (95% size, invariant across states)
// - Operators (÷ × − +) & Modifier (% / ( ) / +/−): Distinct directional/logic weight
// - Clear (AC / C): Bold Braun-inspired solid signal terracotta/crimson keycap with crisp ink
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

val LightClearBg = Color(0xFFC42D35) // Braun-inspired solid signal crimson (AC / C)
val LightClearFg = Color(0xFFFFFFFF)

val LightUtilityBg = Color(0xFFE2E7F5) // 25% saturation tint (%, ( ), +/−)
val LightUtilityFg = Color(0xFF1E2E5C)

val LightDigitBg = Color(0xFFFFFFFF) // Pure crisp white (0–9, 00, ⌫)
val LightDigitFg = Color(0xFF161B29)

val LightMemoryBg = Color(0xFFDCE6FA) // Distinct static royal-blue tint (mc m+ m- mr)
val LightMemoryFg = Color(0xFF1E3F8A)
val LightMemoryChipBg = Color(0xFFD1DFFA)
val LightMemoryChipFg = Color(0xFF123387)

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
val DarkPrimaryContainer = Color(0xFF283966)
val DarkOnPrimaryContainer = Color(0xFFD6E2FF)

val DarkOperatorBg = Color(0xFF283966) // Lifted operators (÷ × − +)
val DarkOperatorFg = Color(0xFFA2C2FF)

val DarkClearBg = Color(0xFFC43B34) // Braun-inspired solid signal terracotta-crimson (AC / C)
val DarkClearFg = Color(0xFFFFFFFF)

val DarkUtilityBg = Color(0xFF2B344C) // Lifted modifier (%, ( ), +/−)
val DarkUtilityFg = Color(0xFFA9C2F8)

val DarkDigitBg = Color(0xFF232A3A) // Lifted graphite indigo (0–9, 00, ⌫)
val DarkDigitFg = Color(0xFFEEF1F6)

val DarkMemoryBg = Color(0xFF213050) // Distinct static indigo accent (mc m+ m- mr)
val DarkMemoryFg = Color(0xFFC2D5FC)
val DarkMemoryChipBg = Color(0xFF26375C)
val DarkMemoryChipFg = Color(0xFFD8E5FF)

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

val AmoledOperatorBg = Color(0xFF213159) // Lifted operators (÷ × − +)
val AmoledOperatorFg = Color(0xFF9EBEFF)

val AmoledClearBg = Color(0xFFB8352F) // Anti-halation solid signal crimson-terracotta (AC / C)
val AmoledClearFg = Color(0xFFFFFFFF)

val AmoledUtilityBg = Color(0xFF232B3F) // Lifted modifier (%, ( ), +/−)
val AmoledUtilityFg = Color(0xFFADC4F7)

val AmoledDigitBg = Color(0xFF191E29) // Lifted digits (0–9, 00, ⌫)
val AmoledDigitFg = Color(0xFFE9EDF2)

val AmoledMemoryBg = Color(0xFF182542) // Distinct static accent (mc m+ m- mr)
val AmoledMemoryFg = Color(0xFFB9D0FC)
val AmoledMemoryChipBg = Color(0xFF1E2E52)
val AmoledMemoryChipFg = Color(0xFFD2E2FF)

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

val BraunOperatorBg = Color(0xFFD6D2C9) // Warm Pebble (÷ × − + % ( ) +/−)
val BraunOperatorFg = Color(0xFF1C1C1E)

val BraunClearBg = Color(0xFFBD3B29) // WCAG AA Signal Terracotta (AC / C)
val BraunClearFg = Color(0xFFFFFFFF)

val BraunDigitBg = Color(0xFFFFFFFF) // Pure Crisp White (0–9, 00, ⌫)
val BraunDigitFg = Color(0xFF1C1C1E)

val BraunMemoryBg = Color(0xFFE3DDD0) // Distinct static warm stone accent (mc m+ m- mr)
val BraunMemoryFg = Color(0xFF2E2922)
val BraunMemoryChipBg = Color(0xFFDBD3C4)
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
val NordicPrimaryContainer = Color(0xFFCFE0D7)
val NordicOnPrimaryContainer = Color(0xFF1E2923)

val NordicOperatorBg = Color(0xFFCFE0D7) // Muted Sage (÷ × − + % ( ) +/−)
val NordicOperatorFg = Color(0xFF1E2923)

val NordicClearBg = Color(0xFFB64035) // Braun-inspired harmonized brick-terracotta (AC / C)
val NordicClearFg = Color(0xFFFFFFFF)

val NordicDigitBg = Color(0xFFFFFFFF) // Pure Crisp White (0–9, 00, ⌫)
val NordicDigitFg = Color(0xFF1E2923)

val NordicMemoryBg = Color(0xFFD8E7DF) // Distinct static eucalyptus accent (mc m+ m- mr)
val NordicMemoryFg = Color(0xFF1B4633)
val NordicMemoryChipBg = Color(0xFFCBE0D5)
val NordicMemoryChipFg = Color(0xFF163D2C)

// ---- 6. Obsidian & Amber (OLED-First Precision Dark Mode) ----
val ObsidianBackground = Color(0xFF121316) // Deep Carbon
val ObsidianDisplaySurface = Color(0xFF1A1C20) // Elevated Charcoal
val ObsidianOnSurface = Color(0xFFF3F4F6) // Soft Off-White
val ObsidianOnSurfaceVariant = Color(0xFF9CA3AF)
val ObsidianOutline = Color(0xFF6B7280)
val ObsidianOutlineVariant = Color(0xFF282C34)

val ObsidianPrimary = Color(0xFFF59E0B) // Warm Amber (=)
val ObsidianOnPrimary = Color(0xFF121316)
val ObsidianPrimaryContainer = Color(0xFF2E333D)
val ObsidianOnPrimaryContainer = Color(0xFFF59E0B)

val ObsidianOperatorBg = Color(0xFF2E333D) // Lifted Steel (÷ × − + % ( ) +/−)
val ObsidianOperatorFg = Color(0xFFF59E0B) // Warm Amber

val ObsidianClearBg = Color(0xFFB83E28) // Braun-inspired burnt vermilion-terracotta (AC / C)
val ObsidianClearFg = Color(0xFFFFFFFF)

val ObsidianDigitBg = Color(0xFF252930) // Lifted Graphite (0–9, 00, ⌫)
val ObsidianDigitFg = Color(0xFFF3F4F6)

val ObsidianMemoryBg = Color(0xFF2C271B) // Distinct static muted amber accent (mc m+ m- mr)
val ObsidianMemoryFg = Color(0xFFF5CB76)
val ObsidianMemoryChipBg = Color(0xFF362E19)
val ObsidianMemoryChipFg = Color(0xFFFCD36E)

// ---- 7. Tactile Keycap (3D PBT Double-Shot Mechanical Keycap Aesthetic) ----
val KeycapBackground = Color(0xFF141D28) // Deep desaturated navy-charcoal chassis
val KeycapDisplaySurface = Color(0xFF101822) // Slightly recessed bezel display
val KeycapOnSurface = Color(0xFFF1F5F9) // Crisp cool off-white display digits
val KeycapOnSurfaceVariant = Color(0xFFA5B4C7) // High-contrast muted slate expression text
val KeycapOutline = Color(0xFF4F627A)
val KeycapOutlineVariant = Color(0xFF243243)

// Pearl-white digit caps (0–9, 00, ⌫)
val KeycapDigitBg = Color(0xFFEEF2F6) // Semantic solid base
val KeycapDigitTop = Color(0xFFFFFFFF) // Overhead light face top
val KeycapDigitBottom = Color(0xFFE5EAF0) // Subtle vertical face shade
val KeycapDigitSkirt = Color(0xFFB0B7C0) // Cool grey extruded side wall
val KeycapDigitRim = Color(0xFFFFFFFF) // Pure white top bevel lip
val KeycapDigitFg = Color(0xFF141D28) // Laser-etched navy legend

// Mist-silver modifier caps (÷ × − + % ( ) +/−)
val KeycapOperatorBg = Color(0xFFD7DEE6)
val KeycapOperatorTop = Color(0xFFE6ECF2)
val KeycapOperatorBottom = Color(0xFFCAD2DC)
val KeycapOperatorSkirt = Color(0xFF98A2AE)
val KeycapOperatorRim = Color(0xFFF6F9FC)
val KeycapOperatorFg = Color(0xFF141D28)

// Muted slate-blue memory caps (mc, m+, m−, mr) — static 95% function row
val KeycapMemoryBg = Color(0xFFC6D2E0)
val KeycapMemoryTop = Color(0xFFD5DFEB)
val KeycapMemoryBottom = Color(0xFFB8C6D6)
val KeycapMemorySkirt = Color(0xFF8392A4)
val KeycapMemoryRim = Color(0xFFE8EEF5)
val KeycapMemoryFg = Color(0xFF141D28)
val KeycapMemoryChipBg = Color(0xFF243447)
val KeycapMemoryChipFg = Color(0xFFE8EFF7)

// Signature vintage ruby-crimson Clear cap (AC / C) — industrial balance to burnt-orange =
val KeycapClearBg = Color(0xFFB42C36) // WCAG AA 6.25:1 vs white, lum = 0.118
val KeycapClearTop = Color(0xFFCD3B46)
val KeycapClearBottom = Color(0xFFA7252F)
val KeycapClearSkirt = Color(0xFF7A1921)
val KeycapClearRim = Color(0xFFEB7F87)
val KeycapClearFg = Color(0xFFFFFFFF)

// Hero burnt-orange artisan Equals cap (=)
val KeycapEqualsBg = Color(0xFFD14114) // WCAG AA 4.69:1 vs white
val KeycapEqualsTop = Color(0xFFF26A36)
val KeycapEqualsBottom = Color(0xFFD14114)
val KeycapEqualsSkirt = Color(0xFFB83B14) // Deep burnt orange extruded skirt
val KeycapEqualsRim = Color(0xFFFFB088) // Bright peach-orange top bevel highlight
val KeycapEqualsFg = Color(0xFFFFFFFF)

val KeycapError = Color(0xFFB42C36)
val KeycapOnError = Color(0xFFFFFFFF)
val KeycapErrorContainer = Color(0xFF3D1A20)
val KeycapOnErrorContainer = Color(0xFFFFB4B8)

// ---- Semantic Link Tokens (Chains reactive graph accents & reference chips) ----
// Calibrated to clear WCAG AA (>= 4.5:1) against every surface in both light & dark themes.
val LinkAccentLight = Color(0xFF126341)
val LinkContainerLight = Color(0xFFD6EFE2)
val OnLinkContainerLight = Color(0xFF0E4A31)

val LinkAccentDark = Color(0xFF56D496)
val LinkContainerDark = Color(0xFF14382A)
val OnLinkContainerDark = Color(0xFF8BEFC0)

val BraunLinkAccent = Color(0xFF1A6B47)
val BraunLinkContainer = Color(0xFFD7EAE0)
val BraunOnLinkContainer = Color(0xFF104930)

val NordicLinkAccent = Color(0xFF1F664A)
val NordicLinkContainer = Color(0xFFCDE5DA)
val NordicOnLinkContainer = Color(0xFF113E2C)

val ObsidianLinkAccent = Color(0xFF58D69B)
val ObsidianLinkContainer = Color(0xFF163529)
val ObsidianOnLinkContainer = Color(0xFF8EF2C3)

val KeycapLinkAccent = Color(0xFF5CD99E)
val KeycapLinkContainer = Color(0xFF17382B)
val KeycapOnLinkContainer = Color(0xFF91F3C6)
