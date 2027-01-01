package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

/**
 * OpenType typographic feature strings applied on top of variable-font axes.
 * `tnum` keeps numeric columns fixed-width during live calculations; `lnum` ensures lining height.
 */
const val TabularFeatures = "tnum, lnum"
const val SlashedZeroTabularFeatures = "tnum, lnum, zero"

private const val AXIS_ROUNDNESS = "ROND"
private const val AXIS_SPACING = "SPAC"

const val STANDARD_ROUNDNESS = 14f
const val KEYCAP_ROUNDNESS = 88f

/**
 * Weight ramp mapping Compose [FontWeight] steps onto Google Sans Flex v6.000 `wght` coordinates.
 * Large numerals use lighter interpolated weights for refined precision (reserving heavier strokes
 * for a future high-contrast mode), while small UI labels stay crisp and effortlessly legible.
 */
private data class VariableWeightRamp(
    val light: Int,
    val normal: Int,
    val medium: Int,
    val semiBold: Int,
    val bold: Int
)

private val DisplayWeights = VariableWeightRamp(
    light = 260,
    normal = 320,
    medium = 440,
    semiBold = 540,
    bold = 640
)

private val KeycapWeights = VariableWeightRamp(
    light = 280,
    normal = 340,
    medium = 460,
    semiBold = 560,
    bold = 660
)

private val OperatorWeights = VariableWeightRamp(
    light = 200,
    normal = 260,
    medium = 360,
    semiBold = 460,
    bold = 560
)

private val KeycapThemeWeights = VariableWeightRamp(
    light = 300,
    normal = 360,
    medium = 480,
    semiBold = 580,
    bold = 680
)

private val KeycapThemeOperatorWeights = VariableWeightRamp(
    light = 220,
    normal = 280,
    medium = 380,
    semiBold = 480,
    bold = 580
)

private val HeadingWeights = VariableWeightRamp(
    light = 300,
    normal = 370,
    medium = 470,
    semiBold = 550,
    bold = 650
)

private val UiWeights = VariableWeightRamp(
    light = 300,
    normal = 390,
    medium = 490,
    semiBold = 580,
    bold = 680
)

private val LabelWeights = VariableWeightRamp(
    light = 320,
    normal = 400,
    medium = 500,
    semiBold = 580,
    bold = 680
)

/**
 * Builds a multi-axis variable [FontFamily] from the single bundled Google Sans Flex v6.000 TTF
 * with full Light–Bold weight continuity across every width and optical-size bucket.
 */
@OptIn(ExperimentalTextApi::class)
private fun googleSansFlexFamily(
    opsz: Float,
    weights: VariableWeightRamp,
    wdth: Float = 100f,
    roundness: Float = STANDARD_ROUNDNESS,
    spacing: Float = 0f,
    slant: Float = 0f
): FontFamily {
    fun variant(weight: Int, fontWeight: FontWeight): Font = Font(
        resId = R.font.google_sans_flex,
        weight = fontWeight,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(weight),
            FontVariation.width(wdth),
            FontVariation.opticalSizing(opsz.sp),
            FontVariation.slant(slant),
            FontVariation.Setting(AXIS_ROUNDNESS, roundness),
            FontVariation.Setting(AXIS_SPACING, spacing)
        )
    )

    return FontFamily(
        variant(weights.light, FontWeight.Light),
        variant(weights.normal, FontWeight.Normal),
        variant(weights.medium, FontWeight.Medium),
        variant(weights.semiBold, FontWeight.SemiBold),
        variant(weights.bold, FontWeight.Bold)
    )
}

/**
 * Semantic, pre-cached variable font families keyed by role and display width bucket so
 * dynamic width condensing, optical operator balancing, and theme roundness incur zero
 * per-frame font allocations.
 */
@Immutable
data class CalculatorFontPalette(
    val displayWidth100: FontFamily,
    val displayWidth90: FontFamily,
    val displayWidth80: FontFamily,
    val displayWidth72: FontFamily,
    val keycap: FontFamily,
    val operator: FontFamily,
    val ui: FontFamily,
    val heading: FontFamily,
    val label: FontFamily,
    val subtleSlant: FontFamily,
    val roundness: Float
) {
    /**
     * Returns the natural-proportion `wdth = 100`, `opsz = 60` display family consistently
     * across all lengths so typing long expressions never triggers jarring width or optical-size
     * snapping mid-entry.
     */
    fun displayFamilyForLength(@Suppress("UNUSED_PARAMETER") charCount: Int): FontFamily =
        displayWidth100
}

private fun buildFontPalette(
    roundness: Float,
    keycapWeights: VariableWeightRamp = KeycapWeights,
    operatorWeights: VariableWeightRamp = OperatorWeights
): CalculatorFontPalette = CalculatorFontPalette(
    displayWidth100 = googleSansFlexFamily(opsz = 60f, weights = DisplayWeights, wdth = 100f, roundness = roundness, spacing = 0f),
    displayWidth90 = googleSansFlexFamily(opsz = 48f, weights = DisplayWeights, wdth = 90f, roundness = roundness, spacing = 0f),
    displayWidth80 = googleSansFlexFamily(opsz = 38f, weights = DisplayWeights, wdth = 80f, roundness = roundness, spacing = 0f),
    displayWidth72 = googleSansFlexFamily(opsz = 28f, weights = DisplayWeights, wdth = 72f, roundness = roundness, spacing = 0f),
    keycap = googleSansFlexFamily(opsz = 40f, weights = keycapWeights, wdth = 100f, roundness = roundness, spacing = 0f),
    operator = googleSansFlexFamily(opsz = 56f, weights = operatorWeights, wdth = 100f, roundness = roundness, spacing = 0f),
    ui = googleSansFlexFamily(opsz = 15f, weights = UiWeights, wdth = 100f, roundness = roundness, spacing = 1f),
    heading = googleSansFlexFamily(opsz = 24f, weights = HeadingWeights, wdth = 100f, roundness = roundness, spacing = 0f),
    label = googleSansFlexFamily(opsz = 12f, weights = LabelWeights, wdth = 100f, roundness = roundness, spacing = 5f),
    subtleSlant = googleSansFlexFamily(opsz = 16f, weights = UiWeights, wdth = 100f, roundness = roundness, spacing = 1f, slant = -7f),
    roundness = roundness
)

val StandardFontPalette: CalculatorFontPalette = buildFontPalette(
    roundness = STANDARD_ROUNDNESS,
    keycapWeights = KeycapWeights,
    operatorWeights = OperatorWeights
)
val KeycapFontPalette: CalculatorFontPalette = buildFontPalette(
    roundness = KEYCAP_ROUNDNESS,
    keycapWeights = KeycapThemeWeights,
    operatorWeights = KeycapThemeOperatorWeights
)

val LocalCalculatorFonts = staticCompositionLocalOf { StandardFontPalette }

/**
 * Builds a Material 3 [Typography] hierarchy bound to the provided [CalculatorFontPalette].
 */
fun buildCalculatorTypography(fonts: CalculatorFontPalette): Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = fonts.displayWidth100,
        fontWeight = FontWeight.Normal,
        fontSize = 54.sp,
        lineHeight = 60.sp,
        letterSpacing = (-0.8).sp,
        fontFeatureSettings = TabularFeatures
    ),
    displayMedium = TextStyle(
        fontFamily = fonts.displayWidth100,
        fontWeight = FontWeight.Normal,
        fontSize = 42.sp,
        lineHeight = 48.sp,
        letterSpacing = (-0.4).sp,
        fontFeatureSettings = TabularFeatures
    ),
    headlineLarge = TextStyle(
        fontFamily = fonts.heading,
        fontWeight = FontWeight.Normal,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.2).sp,
        fontFeatureSettings = TabularFeatures
    ),
    headlineMedium = TextStyle(
        fontFamily = fonts.heading,
        fontWeight = FontWeight.Normal,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.1).sp,
        fontFeatureSettings = TabularFeatures
    ),
    titleLarge = TextStyle(
        fontFamily = fonts.heading,
        fontWeight = FontWeight.Medium,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleMedium = TextStyle(
        fontFamily = fonts.ui,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.05.sp
    ),
    titleSmall = TextStyle(
        fontFamily = fonts.label,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.25.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = fonts.ui,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = fonts.ui,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontFamily = fonts.label,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = TabularFeatures
    ),
    labelMedium = TextStyle(
        fontFamily = fonts.label,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = TabularFeatures
    )
)

val StandardCalculatorTypography: Typography = buildCalculatorTypography(StandardFontPalette)
val KeycapCalculatorTypography: Typography = buildCalculatorTypography(KeycapFontPalette)
