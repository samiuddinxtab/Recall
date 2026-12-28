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
    error = NordicClearFg,
    onError = Color.White,
    errorContainer = NordicClearBg,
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
    error = ObsidianClearFg,
    onError = Color(0xFF450A0A),
    errorContainer = ObsidianClearBg,
    onErrorContainer = ObsidianClearFg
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
    val memoryActiveContainer: Color,
    val memoryActiveContent: Color,
    val memoryChipContainer: Color,
    val memoryChipContent: Color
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
        clear = DarkClearFg,
        equals = DarkPrimary
    )
    ThemeMode.AMOLED -> ThemeSwatch(
        canvas = AmoledBlack,
        digit = AmoledDigitBg,
        operator = AmoledOperatorBg,
        clear = AmoledClearFg,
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
        clear = ObsidianClearFg,
        equals = ObsidianPrimary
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
    memoryActiveContainer = LightMemoryActiveBg,
    memoryActiveContent = LightMemoryActiveFg,
    memoryChipContainer = LightMemoryChipBg,
    memoryChipContent = LightMemoryChipFg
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
    memoryActiveContainer = DarkMemoryActiveBg,
    memoryActiveContent = DarkMemoryActiveFg,
    memoryChipContainer = DarkMemoryChipBg,
    memoryChipContent = DarkMemoryChipFg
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
    memoryActiveContainer = AmoledMemoryActiveBg,
    memoryActiveContent = AmoledMemoryActiveFg,
    memoryChipContainer = AmoledMemoryChipBg,
    memoryChipContent = AmoledMemoryChipFg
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
    memoryActiveContainer = BraunMemoryActiveBg,
    memoryActiveContent = BraunMemoryActiveFg,
    memoryChipContainer = BraunMemoryChipBg,
    memoryChipContent = BraunMemoryChipFg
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
    memoryActiveContainer = NordicMemoryActiveBg,
    memoryActiveContent = NordicMemoryActiveFg,
    memoryChipContainer = NordicMemoryChipBg,
    memoryChipContent = NordicMemoryChipFg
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
    memoryActiveContainer = ObsidianMemoryActiveBg,
    memoryActiveContent = ObsidianMemoryActiveFg,
    memoryChipContainer = ObsidianMemoryChipBg,
    memoryChipContent = ObsidianMemoryChipFg
)

val LocalCalculatorKeyColors = staticCompositionLocalOf { LightKeyColors }

private val CalculatorShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun CalculatorTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT, ThemeMode.BRAUN, ThemeMode.NORDIC_SLATE -> false
        ThemeMode.DARK, ThemeMode.AMOLED, ThemeMode.OBSIDIAN_AMBER -> true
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
            operatorContainer = if (useAmoled) colorScheme.secondaryContainer.copy(alpha = 0.68f) else colorScheme.secondaryContainer,
            operatorContent = colorScheme.onSecondaryContainer,
            equalsContainer = colorScheme.primary,
            equalsContent = colorScheme.onPrimary,
            clearContainer = if (useAmoled) AmoledClearBg else if (useDark) DarkClearBg else LightClearBg,
            clearContent = if (useAmoled) AmoledClearFg else if (useDark) DarkClearFg else LightClearFg,
            utilityContainer = if (useAmoled) AmoledUtilityBg else colorScheme.surfaceContainerHighest,
            utilityContent = colorScheme.onSurface,
            memoryContainer = if (useAmoled) AmoledMemoryBg else colorScheme.tertiaryContainer,
            memoryContent = if (useAmoled) AmoledMemoryFg else colorScheme.onTertiaryContainer,
            memoryActiveContainer = if (useAmoled) AmoledMemoryActiveBg else colorScheme.tertiary,
            memoryActiveContent = if (useAmoled) AmoledMemoryActiveFg else colorScheme.onTertiary,
            memoryChipContainer = if (useAmoled) AmoledMemoryChipBg else colorScheme.tertiaryContainer,
            memoryChipContent = if (useAmoled) AmoledMemoryChipFg else colorScheme.onTertiaryContainer
        )
    } else {
        when (themeMode) {
            ThemeMode.BRAUN -> BraunKeyColors
            ThemeMode.NORDIC_SLATE -> NordicKeyColors
            ThemeMode.OBSIDIAN_AMBER -> ObsidianKeyColors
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

    CompositionLocalProvider(LocalCalculatorKeyColors provides keyColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = CalculatorTypography,
            shapes = CalculatorShapes,
            content = content
        )
    }
}
