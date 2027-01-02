package com.example.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.domain.ThemeMode

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightUtilityFg,
    onSecondary = Color.White,
    secondaryContainer = LightOperatorBg,
    onSecondaryContainer = LightOperatorFg,
    tertiary = LightMemoryFg,
    onTertiary = Color.White,
    tertiaryContainer = LightMemoryBg,
    onTertiaryContainer = LightMemoryFg,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightBackground,
    onSurface = LightOnSurface,
    surfaceVariant = LightDigitBg,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = LightDisplaySurface,
    surfaceContainerLow = LightDisplaySurface,
    surfaceContainer = LightMemoryBg,
    surfaceContainerHigh = LightUtilityBg,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = LightError,
    onError = LightOnError,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkUtilityFg,
    onSecondary = DarkBackground,
    secondaryContainer = DarkOperatorBg,
    onSecondaryContainer = DarkOperatorFg,
    tertiary = DarkMemoryFg,
    onTertiary = DarkBackground,
    tertiaryContainer = DarkMemoryBg,
    onTertiaryContainer = DarkMemoryFg,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkBackground,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkDigitBg,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkDisplaySurface,
    surfaceContainer = DarkMemoryBg,
    surfaceContainerHigh = DarkUtilityBg,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer
)

private val BraunColorScheme = lightColorScheme(
    primary = BraunPrimary,
    onPrimary = BraunOnPrimary,
    primaryContainer = BraunPrimaryContainer,
    onPrimaryContainer = BraunOnPrimaryContainer,
    secondary = BraunClearBg,
    onSecondary = BraunClearFg,
    secondaryContainer = BraunOperatorBg,
    onSecondaryContainer = BraunOperatorFg,
    tertiary = BraunMemoryFg,
    onTertiary = Color.White,
    tertiaryContainer = BraunMemoryBg,
    onTertiaryContainer = BraunMemoryFg,
    background = BraunBackground,
    onBackground = BraunOnSurface,
    surface = BraunBackground,
    onSurface = BraunOnSurface,
    surfaceVariant = BraunDigitBg,
    onSurfaceVariant = BraunOnSurfaceVariant,
    surfaceContainerLowest = BraunDigitBg,
    surfaceContainerLow = BraunDisplaySurface,
    surfaceContainer = BraunMemoryBg,
    surfaceContainerHigh = BraunOperatorBg,
    outline = BraunOutline,
    outlineVariant = BraunOutlineVariant,
    error = BraunClearBg,
    onError = BraunClearFg,
    errorContainer = Color(0xFFF9DDD8),
    onErrorContainer = Color(0xFF7D2318)
)

private val NordicSlateColorScheme = lightColorScheme(
    primary = NordicPrimary,
    onPrimary = NordicOnPrimary,
    primaryContainer = NordicPrimaryContainer,
    onPrimaryContainer = NordicOnPrimaryContainer,
    secondary = NordicMemoryFg,
    onSecondary = Color.White,
    secondaryContainer = NordicOperatorBg,
    onSecondaryContainer = NordicOperatorFg,
    tertiary = NordicMemoryFg,
    onTertiary = Color.White,
    tertiaryContainer = NordicMemoryBg,
    onTertiaryContainer = NordicMemoryFg,
    background = NordicBackground,
    onBackground = NordicOnSurface,
    surface = NordicBackground,
    onSurface = NordicOnSurface,
    surfaceVariant = NordicDigitBg,
    onSurfaceVariant = NordicOnSurfaceVariant,
    surfaceContainerLowest = NordicDigitBg,
    surfaceContainerLow = NordicDisplaySurface,
    surfaceContainer = NordicMemoryBg,
    surfaceContainerHigh = NordicOperatorBg,
    outline = NordicOutline,
    outlineVariant = NordicOutlineVariant,
    error = NordicClearBg,
    onError = NordicClearFg,
    errorContainer = Color(0xFFF2D6D3),
    onErrorContainer = Color(0xFF6B201A)
)

private val ObsidianAmberColorScheme = darkColorScheme(
    primary = ObsidianPrimary,
    onPrimary = ObsidianOnPrimary,
    primaryContainer = ObsidianPrimaryContainer,
    onPrimaryContainer = ObsidianOnPrimaryContainer,
    secondary = ObsidianOperatorFg,
    onSecondary = ObsidianBackground,
    secondaryContainer = ObsidianOperatorBg,
    onSecondaryContainer = ObsidianOperatorFg,
    tertiary = ObsidianMemoryFg,
    onTertiary = ObsidianBackground,
    tertiaryContainer = ObsidianMemoryBg,
    onTertiaryContainer = ObsidianMemoryFg,
    background = ObsidianBackground,
    onBackground = ObsidianOnSurface,
    surface = ObsidianBackground,
    onSurface = ObsidianOnSurface,
    surfaceVariant = ObsidianDigitBg,
    onSurfaceVariant = ObsidianOnSurfaceVariant,
    surfaceContainerLowest = ObsidianBackground,
    surfaceContainerLow = ObsidianDisplaySurface,
    surfaceContainer = ObsidianMemoryBg,
    surfaceContainerHigh = ObsidianOperatorBg,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineVariant,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF3A2022),
    onErrorContainer = Color(0xFFF87171)
)

private val TactileKeycapColorScheme = darkColorScheme(
    primary = KeycapEqualsBg,
    onPrimary = KeycapEqualsFg,
    primaryContainer = KeycapEqualsSkirt,
    onPrimaryContainer = KeycapEqualsFg,
    secondary = KeycapMemoryTop,
    onSecondary = KeycapDigitFg,
    secondaryContainer = KeycapMemoryChipBg,
    onSecondaryContainer = KeycapMemoryChipFg,
    tertiary = KeycapMemoryTop,
    onTertiary = KeycapDigitFg,
    tertiaryContainer = KeycapMemoryChipBg,
    onTertiaryContainer = KeycapMemoryChipFg,
    background = KeycapBackground,
    onBackground = KeycapOnSurface,
    surface = KeycapBackground,
    onSurface = KeycapOnSurface,
    surfaceVariant = Color(0xFF1D2836),
    onSurfaceVariant = KeycapOnSurfaceVariant,
    surfaceContainerLowest = KeycapDisplaySurface,
    surfaceContainerLow = Color(0xFF192431),
    surfaceContainer = Color(0xFF1F2C3B),
    surfaceContainerHigh = Color(0xFF253446),
    outline = KeycapOutline,
    outlineVariant = KeycapOutlineVariant,
    error = KeycapError,
    onError = KeycapOnError,
    errorContainer = KeycapErrorContainer,
    onErrorContainer = KeycapOnErrorContainer
)

/**
 * Physical surface lighting colors for a single 3D sculpted keycap.
 */
@Immutable
data class KeycapFaceStyle(
    val faceTop: Color,
    val faceBottom: Color,
    val skirt: Color,
    val topRim: Color,
    val content: Color
)

/**
 * Collection of 3D keycap surface treatments active only in [ThemeMode.TACTILE_KEYCAP].
 */
@Immutable
data class TactileKeycapPalette(
    val digit: KeycapFaceStyle,
    val operator: KeycapFaceStyle,
    val utility: KeycapFaceStyle,
    val memory: KeycapFaceStyle,
    val clear: KeycapFaceStyle,
    val equals: KeycapFaceStyle,
    val shadowColor: Color
)

/**
 * Semantic key colors for every calculator button category and the memory chip.
 */
@Immutable
data class CalculatorKeyColors(
    val displaySurface: Color,
    val digitContainer: Color,
    val digitContent: Color,
    val operatorContainer: Color,
    val operatorContent: Color,
    val equalsContainer: Color,
    val equalsContent: Color,
    val clearContainer: Color,
    val clearContent: Color,
    val utilityContainer: Color,
    val utilityContent: Color,
    val memoryContainer: Color,
    val memoryContent: Color,
    val memoryChipContainer: Color,
    val memoryChipContent: Color,
    val linkAccent: Color = LinkAccentLight,
    val linkContainer: Color = LinkContainerLight,
    val onLinkContainer: Color = OnLinkContainerLight,
    val keycap3D: TactileKeycapPalette? = null
)

/**
 * Compact 5-dot swatch representation used in Settings theme pickers.
 */
@Immutable
data class ThemeSwatch(
    val canvas: Color,
    val digit: Color,
    val operator: Color,
    val clear: Color,
    val equals: Color
)

fun themeSwatchFor(mode: ThemeMode, systemDark: Boolean): ThemeSwatch = when (mode) {
    ThemeMode.SYSTEM -> if (systemDark) {
        themeSwatchFor(ThemeMode.DARK, systemDark)
    } else {
        themeSwatchFor(ThemeMode.LIGHT, systemDark)
    }
    ThemeMode.LIGHT -> ThemeSwatch(
        canvas = LightBackground,
        digit = LightDigitBg,
        operator = LightOperatorBg,
        clear = LightClearBg,
        equals = LightPrimary
    )
    ThemeMode.DARK -> ThemeSwatch(
        canvas = DarkBackground,
        digit = DarkDigitBg,
        operator = DarkOperatorBg,
        clear = DarkClearBg,
        equals = DarkPrimary
    )
    ThemeMode.AMOLED -> ThemeSwatch(
        canvas = AmoledBlack,
        digit = AmoledDigitBg,
        operator = AmoledOperatorBg,
        clear = AmoledClearBg,
        equals = AmoledPrimary
    )
    ThemeMode.BRAUN -> ThemeSwatch(
        canvas = BraunBackground,
        digit = BraunDigitBg,
        operator = BraunOperatorBg,
        clear = BraunClearBg,
        equals = BraunPrimary
    )
    ThemeMode.NORDIC_SLATE -> ThemeSwatch(
        canvas = NordicBackground,
        digit = NordicDigitBg,
        operator = NordicOperatorBg,
        clear = NordicClearBg,
        equals = NordicPrimary
    )
    ThemeMode.OBSIDIAN_AMBER -> ThemeSwatch(
        canvas = ObsidianBackground,
        digit = ObsidianDigitBg,
        operator = ObsidianOperatorBg,
        clear = ObsidianClearBg,
        equals = ObsidianPrimary
    )
    ThemeMode.TACTILE_KEYCAP -> ThemeSwatch(
        canvas = KeycapBackground,
        digit = KeycapDigitBg,
        operator = KeycapOperatorBg,
        clear = KeycapClearBg,
        equals = KeycapEqualsTop
    )
}

private val LightKeyColors = CalculatorKeyColors(
    displaySurface = LightDisplaySurface,
    digitContainer = LightDigitBg,
    digitContent = LightDigitFg,
    operatorContainer = LightOperatorBg,
    operatorContent = LightOperatorFg,
    equalsContainer = LightPrimary,
    equalsContent = LightOnPrimary,
    clearContainer = LightClearBg,
    clearContent = LightClearFg,
    utilityContainer = LightUtilityBg,
    utilityContent = LightUtilityFg,
    memoryContainer = LightMemoryBg,
    memoryContent = LightMemoryFg,
    memoryChipContainer = LightMemoryChipBg,
    memoryChipContent = LightMemoryChipFg,
    linkAccent = LinkAccentLight,
    linkContainer = LinkContainerLight,
    onLinkContainer = OnLinkContainerLight
)

private val DarkKeyColors = CalculatorKeyColors(
    displaySurface = DarkDisplaySurface,
    digitContainer = DarkDigitBg,
    digitContent = DarkDigitFg,
    operatorContainer = DarkOperatorBg,
    operatorContent = DarkOperatorFg,
    equalsContainer = DarkPrimary,
    equalsContent = DarkOnPrimary,
    clearContainer = DarkClearBg,
    clearContent = DarkClearFg,
    utilityContainer = DarkUtilityBg,
    utilityContent = DarkUtilityFg,
    memoryContainer = DarkMemoryBg,
    memoryContent = DarkMemoryFg,
    memoryChipContainer = DarkMemoryChipBg,
    memoryChipContent = DarkMemoryChipFg,
    linkAccent = LinkAccentDark,
    linkContainer = LinkContainerDark,
    onLinkContainer = OnLinkContainerDark
)

private val AmoledKeyColors = CalculatorKeyColors(
    displaySurface = AmoledDisplaySurface,
    digitContainer = AmoledDigitBg,
    digitContent = AmoledDigitFg,
    operatorContainer = AmoledOperatorBg,
    operatorContent = AmoledOperatorFg,
    equalsContainer = AmoledPrimary,
    equalsContent = AmoledOnPrimary,
    clearContainer = AmoledClearBg,
    clearContent = AmoledClearFg,
    utilityContainer = AmoledUtilityBg,
    utilityContent = AmoledUtilityFg,
    memoryContainer = AmoledMemoryBg,
    memoryContent = AmoledMemoryFg,
    memoryChipContainer = AmoledMemoryChipBg,
    memoryChipContent = AmoledMemoryChipFg,
    linkAccent = LinkAccentDark,
    linkContainer = LinkContainerDark,
    onLinkContainer = OnLinkContainerDark
)

private val BraunKeyColors = CalculatorKeyColors(
    displaySurface = BraunDisplaySurface,
    digitContainer = BraunDigitBg,
    digitContent = BraunDigitFg,
    operatorContainer = BraunOperatorBg,
    operatorContent = BraunOperatorFg,
    equalsContainer = BraunPrimary,
    equalsContent = BraunOnPrimary,
    clearContainer = BraunClearBg,
    clearContent = BraunClearFg,
    utilityContainer = BraunOperatorBg,
    utilityContent = BraunOperatorFg,
    memoryContainer = BraunMemoryBg,
    memoryContent = BraunMemoryFg,
    memoryChipContainer = BraunMemoryChipBg,
    memoryChipContent = BraunMemoryChipFg,
    linkAccent = BraunLinkAccent,
    linkContainer = BraunLinkContainer,
    onLinkContainer = BraunOnLinkContainer
)

private val NordicKeyColors = CalculatorKeyColors(
    displaySurface = NordicDisplaySurface,
    digitContainer = NordicDigitBg,
    digitContent = NordicDigitFg,
    operatorContainer = NordicOperatorBg,
    operatorContent = NordicOperatorFg,
    equalsContainer = NordicPrimary,
    equalsContent = NordicOnPrimary,
    clearContainer = NordicClearBg,
    clearContent = NordicClearFg,
    utilityContainer = NordicOperatorBg,
    utilityContent = NordicOperatorFg,
    memoryContainer = NordicMemoryBg,
    memoryContent = NordicMemoryFg,
    memoryChipContainer = NordicMemoryChipBg,
    memoryChipContent = NordicMemoryChipFg,
    linkAccent = NordicLinkAccent,
    linkContainer = NordicLinkContainer,
    onLinkContainer = NordicOnLinkContainer
)

private val ObsidianKeyColors = CalculatorKeyColors(
    displaySurface = ObsidianDisplaySurface,
    digitContainer = ObsidianDigitBg,
    digitContent = ObsidianDigitFg,
    operatorContainer = ObsidianOperatorBg,
    operatorContent = ObsidianOperatorFg,
    equalsContainer = ObsidianPrimary,
    equalsContent = ObsidianOnPrimary,
    clearContainer = ObsidianClearBg,
    clearContent = ObsidianClearFg,
    utilityContainer = ObsidianOperatorBg,
    utilityContent = ObsidianOperatorFg,
    memoryContainer = ObsidianMemoryBg,
    memoryContent = ObsidianMemoryFg,
    memoryChipContainer = ObsidianMemoryChipBg,
    memoryChipContent = ObsidianMemoryChipFg,
    linkAccent = ObsidianLinkAccent,
    linkContainer = ObsidianLinkContainer,
    onLinkContainer = ObsidianOnLinkContainer
)

private val TactileKeycap3DPalette = TactileKeycapPalette(
    digit = KeycapFaceStyle(
        faceTop = KeycapDigitTop,
        faceBottom = KeycapDigitBottom,
        skirt = KeycapDigitSkirt,
        topRim = KeycapDigitRim,
        content = KeycapDigitFg
    ),
    operator = KeycapFaceStyle(
        faceTop = KeycapOperatorTop,
        faceBottom = KeycapOperatorBottom,
        skirt = KeycapOperatorSkirt,
        topRim = KeycapOperatorRim,
        content = KeycapOperatorFg
    ),
    utility = KeycapFaceStyle(
        faceTop = KeycapOperatorTop,
        faceBottom = KeycapOperatorBottom,
        skirt = KeycapOperatorSkirt,
        topRim = KeycapOperatorRim,
        content = KeycapOperatorFg
    ),
    memory = KeycapFaceStyle(
        faceTop = KeycapMemoryTop,
        faceBottom = KeycapMemoryBottom,
        skirt = KeycapMemorySkirt,
        topRim = KeycapMemoryRim,
        content = KeycapMemoryFg
    ),
    clear = KeycapFaceStyle(
        faceTop = KeycapClearTop,
        faceBottom = KeycapClearBottom,
        skirt = KeycapClearSkirt,
        topRim = KeycapClearRim,
        content = KeycapClearFg
    ),
    equals = KeycapFaceStyle(
        faceTop = KeycapEqualsTop,
        faceBottom = KeycapEqualsBottom,
        skirt = KeycapEqualsSkirt,
        topRim = KeycapEqualsRim,
        content = KeycapEqualsFg
    ),
    shadowColor = Color(0xFF060A10)
)

private val TactileKeycapKeyColors = CalculatorKeyColors(
    displaySurface = KeycapDisplaySurface,
    digitContainer = KeycapDigitBg,
    digitContent = KeycapDigitFg,
    operatorContainer = KeycapOperatorBg,
    operatorContent = KeycapOperatorFg,
    equalsContainer = KeycapEqualsBg,
    equalsContent = KeycapEqualsFg,
    clearContainer = KeycapClearBg,
    clearContent = KeycapClearFg,
    utilityContainer = KeycapOperatorBg,
    utilityContent = KeycapOperatorFg,
    memoryContainer = KeycapMemoryBg,
    memoryContent = KeycapMemoryFg,
    memoryChipContainer = KeycapMemoryChipBg,
    memoryChipContent = KeycapMemoryChipFg,
    linkAccent = KeycapLinkAccent,
    linkContainer = KeycapLinkContainer,
    onLinkContainer = KeycapOnLinkContainer,
    keycap3D = TactileKeycap3DPalette
)

val LocalCalculatorKeyColors = staticCompositionLocalOf { LightKeyColors }

private val CalculatorShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

/**
 * Resolves the root canvas background color for [themeMode] so native window backgrounds
 * match the Compose canvas on frame 0 (preventing cold/warm start theme flashes).
 */
fun resolveThemeBackgroundColor(themeMode: ThemeMode, systemDark: Boolean): Color = when (themeMode) {
    ThemeMode.BRAUN -> BraunBackground
    ThemeMode.NORDIC_SLATE -> NordicBackground
    ThemeMode.OBSIDIAN_AMBER -> ObsidianBackground
    ThemeMode.TACTILE_KEYCAP -> KeycapBackground
    ThemeMode.AMOLED -> AmoledBlack
    ThemeMode.DARK -> DarkBackground
    ThemeMode.LIGHT -> LightBackground
    ThemeMode.SYSTEM -> if (systemDark) DarkBackground else LightBackground
}

@Composable
fun CalculatorTheme(
    themeMode: ThemeMode = ThemeMode.BRAUN,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT, ThemeMode.BRAUN, ThemeMode.NORDIC_SLATE -> false
        ThemeMode.DARK, ThemeMode.AMOLED, ThemeMode.OBSIDIAN_AMBER, ThemeMode.TACTILE_KEYCAP -> true
    }
    val useAmoled = themeMode == ThemeMode.AMOLED
    val context = LocalContext.current

    val usingDynamic = dynamicColor &&
        !themeMode.isCuratedPalette &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val baseScheme: ColorScheme = when (themeMode) {
        ThemeMode.BRAUN -> BraunColorScheme
        ThemeMode.NORDIC_SLATE -> NordicSlateColorScheme
        ThemeMode.OBSIDIAN_AMBER -> ObsidianAmberColorScheme
        ThemeMode.TACTILE_KEYCAP -> TactileKeycapColorScheme
        ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.AMOLED -> when {
            usingDynamic -> if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            useDark -> DarkColorScheme
            else -> LightColorScheme
        }
    }

    val colorScheme = if (useAmoled) {
        baseScheme.copy(
            background = AmoledBlack,
            surface = AmoledBlack,
            onBackground = if (usingDynamic) baseScheme.onBackground else AmoledOnSurface,
            onSurface = if (usingDynamic) baseScheme.onSurface else AmoledOnSurface,
            onSurfaceVariant = if (usingDynamic) baseScheme.onSurfaceVariant else AmoledOnSurfaceVariant,
            surfaceContainerLowest = AmoledBlack,
            surfaceContainerLow = AmoledDisplaySurface,
            surfaceContainer = AmoledMemoryBg,
            surfaceContainerHigh = AmoledUtilityBg,
            surfaceVariant = AmoledDigitBg,
            outline = if (usingDynamic) baseScheme.outline else AmoledOutline,
            outlineVariant = AmoledOutlineVariant,
            primary = if (usingDynamic) baseScheme.primary else AmoledPrimary,
            onPrimary = if (usingDynamic) baseScheme.onPrimary else AmoledOnPrimary
        )
    } else {
        baseScheme
    }

    val keyColors = if (usingDynamic) {
        CalculatorKeyColors(
            displaySurface = when {
                useAmoled -> AmoledDisplaySurface
                useDark -> colorScheme.surfaceContainerLow
                else -> colorScheme.surfaceContainer
            },
            digitContainer = when {
                useAmoled -> AmoledDigitBg
                useDark -> colorScheme.surfaceContainerHigh
                else -> Color.White
            },
            digitContent = colorScheme.onSurface,
            operatorContainer = colorScheme.secondaryContainer,
            operatorContent = colorScheme.onSecondaryContainer,
            equalsContainer = colorScheme.primary,
            equalsContent = colorScheme.onPrimary,
            clearContainer = if (useAmoled) AmoledClearBg else if (useDark) DarkClearBg else LightClearBg,
            clearContent = if (useAmoled) AmoledClearFg else if (useDark) DarkClearFg else LightClearFg,
            utilityContainer = if (useAmoled) AmoledUtilityBg else colorScheme.surfaceContainerHighest,
            utilityContent = colorScheme.onSurface,
            memoryContainer = if (useAmoled) AmoledMemoryBg else colorScheme.tertiaryContainer,
            memoryContent = if (useAmoled) AmoledMemoryFg else colorScheme.onTertiaryContainer,
            memoryChipContainer = if (useAmoled) AmoledMemoryChipBg else colorScheme.tertiaryContainer,
            memoryChipContent = if (useAmoled) AmoledMemoryChipFg else colorScheme.onTertiaryContainer,
            linkAccent = if (useDark) LinkAccentDark else LinkAccentLight,
            linkContainer = if (useDark) LinkContainerDark else LinkContainerLight,
            onLinkContainer = if (useDark) OnLinkContainerDark else OnLinkContainerLight
        )
    } else {
        when (themeMode) {
            ThemeMode.BRAUN -> BraunKeyColors
            ThemeMode.NORDIC_SLATE -> NordicKeyColors
            ThemeMode.OBSIDIAN_AMBER -> ObsidianKeyColors
            ThemeMode.TACTILE_KEYCAP -> TactileKeycapKeyColors
            ThemeMode.AMOLED -> AmoledKeyColors
            ThemeMode.DARK -> DarkKeyColors
            ThemeMode.LIGHT -> LightKeyColors
            ThemeMode.SYSTEM -> if (useDark) DarkKeyColors else LightKeyColors
        }
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                val lightBars = colorScheme.background.luminance() > 0.5f
                controller.isAppearanceLightStatusBars = lightBars
                controller.isAppearanceLightNavigationBars = lightBars
            }
        }
    }

    val fontPalette = if (themeMode == ThemeMode.TACTILE_KEYCAP) {
        KeycapFontPalette
    } else {
        StandardFontPalette
    }
    val typography = if (themeMode == ThemeMode.TACTILE_KEYCAP) {
        KeycapCalculatorTypography
    } else {
        StandardCalculatorTypography
    }

    CompositionLocalProvider(
        LocalCalculatorKeyColors provides keyColors,
        LocalCalculatorFonts provides fontPalette
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = CalculatorShapes,
            content = content
        )
    }
}
