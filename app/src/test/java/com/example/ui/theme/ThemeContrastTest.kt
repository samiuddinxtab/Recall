package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.domain.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

class ThemeContrastTest {

    private data class PaletteSnapshot(
        val name: String,
        val mode: ThemeMode,
        val background: Color,
        val displaySurface: Color,
        val onSurfaceVariant: Color,
        val digitBg: Color,
        val digitFg: Color,
        val operatorBg: Color,
        val operatorFg: Color,
        val equalsBg: Color,
        val equalsFg: Color,
        val clearBg: Color,
        val clearFg: Color,
        val memoryBg: Color,
        val memoryFg: Color,
        val memoryChipBg: Color,
        val memoryChipFg: Color
    )

    private val palettes = listOf(
        PaletteSnapshot(
            name = "Light",
            mode = ThemeMode.LIGHT,
            background = LightBackground,
            displaySurface = LightDisplaySurface,
            onSurfaceVariant = LightOnSurfaceVariant,
            digitBg = LightDigitBg,
            digitFg = LightDigitFg,
            operatorBg = LightOperatorBg,
            operatorFg = LightOperatorFg,
            equalsBg = LightPrimary,
            equalsFg = LightOnPrimary,
            clearBg = LightClearBg,
            clearFg = LightClearFg,
            memoryBg = LightMemoryBg,
            memoryFg = LightMemoryFg,
            memoryChipBg = LightMemoryChipBg,
            memoryChipFg = LightMemoryChipFg
        ),
        PaletteSnapshot(
            name = "Dark",
            mode = ThemeMode.DARK,
            background = DarkBackground,
            displaySurface = DarkDisplaySurface,
            onSurfaceVariant = DarkOnSurfaceVariant,
            digitBg = DarkDigitBg,
            digitFg = DarkDigitFg,
            operatorBg = DarkOperatorBg,
            operatorFg = DarkOperatorFg,
            equalsBg = DarkPrimary,
            equalsFg = DarkOnPrimary,
            clearBg = DarkClearBg,
            clearFg = DarkClearFg,
            memoryBg = DarkMemoryBg,
            memoryFg = DarkMemoryFg,
            memoryChipBg = DarkMemoryChipBg,
            memoryChipFg = DarkMemoryChipFg
        ),
        PaletteSnapshot(
            name = "AMOLED",
            mode = ThemeMode.AMOLED,
            background = AmoledBlack,
            displaySurface = AmoledDisplaySurface,
            onSurfaceVariant = AmoledOnSurfaceVariant,
            digitBg = AmoledDigitBg,
            digitFg = AmoledDigitFg,
            operatorBg = AmoledOperatorBg,
            operatorFg = AmoledOperatorFg,
            equalsBg = AmoledPrimary,
            equalsFg = AmoledOnPrimary,
            clearBg = AmoledClearBg,
            clearFg = AmoledClearFg,
            memoryBg = AmoledMemoryBg,
            memoryFg = AmoledMemoryFg,
            memoryChipBg = AmoledMemoryChipBg,
            memoryChipFg = AmoledMemoryChipFg
        ),
        PaletteSnapshot(
            name = "Braun",
            mode = ThemeMode.BRAUN,
            background = BraunBackground,
            displaySurface = BraunDisplaySurface,
            onSurfaceVariant = BraunOnSurfaceVariant,
            digitBg = BraunDigitBg,
            digitFg = BraunDigitFg,
            operatorBg = BraunOperatorBg,
            operatorFg = BraunOperatorFg,
            equalsBg = BraunPrimary,
            equalsFg = BraunOnPrimary,
            clearBg = BraunClearBg,
            clearFg = BraunClearFg,
            memoryBg = BraunMemoryBg,
            memoryFg = BraunMemoryFg,
            memoryChipBg = BraunMemoryChipBg,
            memoryChipFg = BraunMemoryChipFg
        ),
        PaletteSnapshot(
            name = "Nordic",
            mode = ThemeMode.NORDIC_SLATE,
            background = NordicBackground,
            displaySurface = NordicDisplaySurface,
            onSurfaceVariant = NordicOnSurfaceVariant,
            digitBg = NordicDigitBg,
            digitFg = NordicDigitFg,
            operatorBg = NordicOperatorBg,
            operatorFg = NordicOperatorFg,
            equalsBg = NordicPrimary,
            equalsFg = NordicOnPrimary,
            clearBg = NordicClearBg,
            clearFg = NordicClearFg,
            memoryBg = NordicMemoryBg,
            memoryFg = NordicMemoryFg,
            memoryChipBg = NordicMemoryChipBg,
            memoryChipFg = NordicMemoryChipFg
        ),
        PaletteSnapshot(
            name = "Obsidian",
            mode = ThemeMode.OBSIDIAN_AMBER,
            background = ObsidianBackground,
            displaySurface = ObsidianDisplaySurface,
            onSurfaceVariant = ObsidianOnSurfaceVariant,
            digitBg = ObsidianDigitBg,
            digitFg = ObsidianDigitFg,
            operatorBg = ObsidianOperatorBg,
            operatorFg = ObsidianOperatorFg,
            equalsBg = ObsidianPrimary,
            equalsFg = ObsidianOnPrimary,
            clearBg = ObsidianClearBg,
            clearFg = ObsidianClearFg,
            memoryBg = ObsidianMemoryBg,
            memoryFg = ObsidianMemoryFg,
            memoryChipBg = ObsidianMemoryChipBg,
            memoryChipFg = ObsidianMemoryChipFg
        ),
        PaletteSnapshot(
            name = "TactileKeycap",
            mode = ThemeMode.TACTILE_KEYCAP,
            background = KeycapBackground,
            displaySurface = KeycapDisplaySurface,
            onSurfaceVariant = KeycapOnSurfaceVariant,
            digitBg = KeycapDigitBg,
            digitFg = KeycapDigitFg,
            operatorBg = KeycapOperatorBg,
            operatorFg = KeycapOperatorFg,
            equalsBg = KeycapEqualsBg,
            equalsFg = KeycapEqualsFg,
            clearBg = KeycapClearBg,
            clearFg = KeycapClearFg,
            memoryBg = KeycapMemoryBg,
            memoryFg = KeycapMemoryFg,
            memoryChipBg = KeycapMemoryChipBg,
            memoryChipFg = KeycapMemoryChipFg
        )
    )

    @Test
    fun allCuratedPalettes_meetWcagAaTextContrastAndMemorySeparation() {
        palettes.forEach { p ->
            assertContrast(p.name, "digit", p.digitFg, p.digitBg, 4.5)
            assertContrast(p.name, "operator", p.operatorFg, p.operatorBg, 4.5)
            assertContrast(p.name, "equals", p.equalsFg, p.equalsBg, 4.5)
            assertContrast(p.name, "clear", p.clearFg, p.clearBg, 4.5)
            assertContrast(p.name, "memory", p.memoryFg, p.memoryBg, 4.5)
            assertContrast(p.name, "memory chip", p.memoryChipFg, p.memoryChipBg, 4.5)

            // Live preview uses onSurfaceVariant at alpha=0.92 over displaySurface
            val blendedPreview = blendOver(p.onSurfaceVariant.copy(alpha = 0.92f), p.displaySurface)
            assertContrast(p.name, "live preview (0.92α)", blendedPreview, p.displaySurface, 4.5)

            // Memory keys must visibly separate from the surrounding canvas and stay distinct from operators
            val separation = contrastRatio(p.memoryBg, p.background)
            assertTrue(
                "${p.name} memory key separation vs canvas too low: %.2f:1 (expected >= 1.12:1)".format(separation),
                separation >= 1.12
            )
            // Digit keys must show subtle tonal separation against the flat keypad canvas
            val digitSeparation = contrastRatio(p.digitBg, p.background)
            assertTrue(
                "${p.name} digit key separation vs canvas too low: %.2f:1 (expected >= 1.08:1)".format(digitSeparation),
                digitSeparation >= 1.08
            )
            assertNotEquals(
                "${p.name} memory key fill must remain distinct from operator key fill",
                p.operatorBg,
                p.memoryBg
            )
        }
        assertContrast("Light", "utility", LightUtilityFg, LightUtilityBg, 4.5)
        assertContrast("Dark", "utility", DarkUtilityFg, DarkUtilityBg, 4.5)
        assertContrast("AMOLED", "utility", AmoledUtilityFg, AmoledUtilityBg, 4.5)
    }

    @Test
    fun allCuratedPalettes_useBoldBraunInspiredClearKeycapAndAccurateSwatches() {
        palettes.forEach { p ->
            assertEquals("${p.name} Clear keycap ink should be crisp white", Color.White, p.clearFg)
            val clearLum = relativeLuminance(p.clearBg)
            assertTrue(
                "${p.name} Clear keycap should be a solid mid-dark signal accent (luminance %.3f)".format(clearLum),
                clearLum in 0.08..0.19
            )
            val swatch = themeSwatchFor(p.mode, systemDark = p.mode == ThemeMode.DARK)
            assertEquals("${p.name} theme swatch clear dot must reflect clearBg", p.clearBg, swatch.clear)
            assertNotEquals("${p.name} theme swatch clear dot must not be white", Color.White, swatch.clear)
        }
    }

    @Test
    fun decoupledErrorContainers_meetWcagAaContrast() {
        assertContrast("Light", "error", LightOnError, LightError, 4.5)
        assertContrast("Light", "errorContainer", LightOnErrorContainer, LightErrorContainer, 4.5)
        assertContrast("Dark", "error", DarkOnError, DarkError, 4.5)
        assertContrast("Dark", "errorContainer", DarkOnErrorContainer, DarkErrorContainer, 4.5)
        assertContrast("Braun", "error", BraunClearFg, BraunClearBg, 4.5)
        assertContrast("Braun", "errorContainer", Color(0xFF7D2318), Color(0xFFF9DDD8), 4.5)
        assertContrast("Nordic", "error", NordicClearFg, NordicClearBg, 4.5)
        assertContrast("Nordic", "errorContainer", Color(0xFF6B201A), Color(0xFFF2D6D3), 4.5)
        assertContrast("Obsidian", "error", Color(0xFF450A0A), Color(0xFFF87171), 4.5)
        assertContrast("Obsidian", "errorContainer", Color(0xFFF87171), Color(0xFF3A2022), 4.5)
        assertContrast("TactileKeycap", "error", KeycapOnError, KeycapError, 4.5)
        assertContrast("TactileKeycap", "errorContainer", KeycapOnErrorContainer, KeycapErrorContainer, 4.5)
    }

    @Test
    fun linkTokens_meetWcagAaContrastAcrossAllCuratedThemes() {
        assertContrast("Light", "linkAccent on background", LinkAccentLight, LightBackground, 4.5)
        assertContrast("Light", "linkAccent on display", LinkAccentLight, LightDisplaySurface, 4.5)
        assertContrast("Light", "onLinkContainer on linkContainer", OnLinkContainerLight, LinkContainerLight, 4.5)

        assertContrast("Dark", "linkAccent on background", LinkAccentDark, DarkBackground, 4.5)
        assertContrast("Dark", "linkAccent on display", LinkAccentDark, DarkDisplaySurface, 4.5)
        assertContrast("Dark", "onLinkContainer on linkContainer", OnLinkContainerDark, LinkContainerDark, 4.5)

        assertContrast("AMOLED", "linkAccent on background", LinkAccentDark, AmoledBlack, 4.5)
        assertContrast("AMOLED", "onLinkContainer on linkContainer", OnLinkContainerDark, LinkContainerDark, 4.5)

        assertContrast("Braun", "linkAccent on background", BraunLinkAccent, BraunBackground, 4.5)
        assertContrast("Braun", "linkAccent on display", BraunLinkAccent, BraunDisplaySurface, 4.5)
        assertContrast("Braun", "onLinkContainer on linkContainer", BraunOnLinkContainer, BraunLinkContainer, 4.5)

        assertContrast("Nordic", "linkAccent on background", NordicLinkAccent, NordicBackground, 4.5)
        assertContrast("Nordic", "linkAccent on display", NordicLinkAccent, NordicDisplaySurface, 4.5)
        assertContrast("Nordic", "onLinkContainer on linkContainer", NordicOnLinkContainer, NordicLinkContainer, 4.5)

        assertContrast("Obsidian", "linkAccent on background", ObsidianLinkAccent, ObsidianBackground, 4.5)
        assertContrast("Obsidian", "linkAccent on display", ObsidianLinkAccent, ObsidianDisplaySurface, 4.5)
        assertContrast("Obsidian", "onLinkContainer on linkContainer", ObsidianOnLinkContainer, ObsidianLinkContainer, 4.5)

        assertContrast("TactileKeycap", "linkAccent on background", KeycapLinkAccent, KeycapBackground, 4.5)
        assertContrast("TactileKeycap", "linkAccent on display", KeycapLinkAccent, KeycapDisplaySurface, 4.5)
        assertContrast("TactileKeycap", "onLinkContainer on linkContainer", KeycapOnLinkContainer, KeycapLinkContainer, 4.5)
    }

    private fun assertContrast(palette: String, role: String, fg: Color, bg: Color, minRatio: Double) {
        val ratio = contrastRatio(fg, bg)
        assertTrue(
            "$palette [$role] contrast %.2f:1 is below required %.1f:1".format(ratio, minRatio),
            ratio >= minRatio
        )
    }

    private fun blendOver(fg: Color, bg: Color): Color {
        val a = fg.alpha
        return Color(
            red = fg.red * a + bg.red * (1f - a),
            green = fg.green * a + bg.green * (1f - a),
            blue = fg.blue * a + bg.blue * (1f - a),
            alpha = 1f
        )
    }

    private fun contrastRatio(a: Color, b: Color): Double {
        val l1 = relativeLuminance(a)
        val l2 = relativeLuminance(b)
        return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    }

    private fun relativeLuminance(color: Color): Double {
        fun channel(c: Float): Double {
            val d = c.toDouble()
            return if (d <= 0.03928) d / 12.92 else ((d + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
    }
}
