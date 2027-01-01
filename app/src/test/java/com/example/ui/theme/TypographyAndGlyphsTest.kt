package com.example.ui.theme

import com.example.domain.AppSettings
import com.example.domain.ThemeMode
import com.example.ui.components.KeycapGlyph
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TypographyAndGlyphsTest {

    @Test
    fun keycapGlyph_coversAllDigitsAndKeyVariantsWithExpectedWidePairFlags() {
        // Complete set: 10 digits + 00 + decimal + AC/C + ( )/+/− + 6 ops + 4 memory + backspace = 27
        assertEquals(27, KeycapGlyph.entries.size)

        val expectedDigits = listOf(
            '0' to KeycapGlyph.ZERO,
            '1' to KeycapGlyph.ONE,
            '2' to KeycapGlyph.TWO,
            '3' to KeycapGlyph.THREE,
            '4' to KeycapGlyph.FOUR,
            '5' to KeycapGlyph.FIVE,
            '6' to KeycapGlyph.SIX,
            '7' to KeycapGlyph.SEVEN,
            '8' to KeycapGlyph.EIGHT,
            '9' to KeycapGlyph.NINE
        )
        expectedDigits.forEach { (ch, expected) ->
            assertEquals("forDigit('$ch') mismatch", expected, KeycapGlyph.forDigit(ch))
            assertFalse("$expected must be single-cell width", expected.isWidePair)
        }

        val expectedWidePairs = setOf(
            KeycapGlyph.DOUBLE_ZERO,
            KeycapGlyph.ALL_CLEAR,
            KeycapGlyph.PARENTHESES,
            KeycapGlyph.PLUS_MINUS,
            KeycapGlyph.MEMORY_CLEAR,
            KeycapGlyph.MEMORY_ADD,
            KeycapGlyph.MEMORY_MINUS,
            KeycapGlyph.MEMORY_RECALL
        )
        KeycapGlyph.entries.forEach { glyph ->
            assertEquals(
                "isWidePair mismatch for $glyph",
                glyph in expectedWidePairs,
                glyph.isWidePair
            )
        }
    }

    @Test
    fun calculatorFontPalette_locksDisplayWidth100AndDedicatedOperatorFamily() {
        assertEquals(14f, StandardFontPalette.roundness, 0.001f)
        assertEquals(88f, KeycapFontPalette.roundness, 0.001f)
        assertTrue(KeycapFontPalette.roundness > StandardFontPalette.roundness)

        listOf(StandardFontPalette, KeycapFontPalette).forEach { palette ->
            listOf(0, 8, 9, 12, 13, 16, 17, 64).forEach { len ->
                assertEquals(
                    "Display width must stay locked to wdth=100 at length $len",
                    palette.displayWidth100,
                    palette.displayFamilyForLength(len)
                )
            }
            assertNotEquals("Operator family should use lighter weight ramp than keycap", palette.keycap, palette.operator)
        }
    }

    @Test
    fun resolveThemeBackgroundColor_matchesEveryThemePaletteCanvas() {
        assertEquals(BraunBackground, resolveThemeBackgroundColor(ThemeMode.BRAUN, systemDark = false))
        assertEquals(NordicBackground, resolveThemeBackgroundColor(ThemeMode.NORDIC_SLATE, systemDark = true))
        assertEquals(ObsidianBackground, resolveThemeBackgroundColor(ThemeMode.OBSIDIAN_AMBER, systemDark = false))
        assertEquals(KeycapBackground, resolveThemeBackgroundColor(ThemeMode.TACTILE_KEYCAP, systemDark = false))
        assertEquals(AmoledBlack, resolveThemeBackgroundColor(ThemeMode.AMOLED, systemDark = false))
        assertEquals(DarkBackground, resolveThemeBackgroundColor(ThemeMode.DARK, systemDark = false))
        assertEquals(LightBackground, resolveThemeBackgroundColor(ThemeMode.LIGHT, systemDark = true))
        assertEquals(LightBackground, resolveThemeBackgroundColor(ThemeMode.SYSTEM, systemDark = false))
        assertEquals(DarkBackground, resolveThemeBackgroundColor(ThemeMode.SYSTEM, systemDark = true))
    }

    @Test
    fun tactileKeycapTheme_isCuratedAndMatchesExpectedKeycapMetadata() {
        assertEquals(ThemeMode.BRAUN, AppSettings().themeMode)
        assertTrue(ThemeMode.TACTILE_KEYCAP.isCuratedPalette)
        assertEquals(8, ThemeMode.entries.size)
        assertEquals(
            setOf(
                ThemeMode.BRAUN,
                ThemeMode.NORDIC_SLATE,
                ThemeMode.OBSIDIAN_AMBER,
                ThemeMode.TACTILE_KEYCAP
            ),
            ThemeMode.entries.filter { it.isCuratedPalette }.toSet()
        )
    }
}
