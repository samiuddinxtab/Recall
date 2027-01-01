package com.example.domain

import java.math.BigDecimal

/**
 * Application visual theme options.
 */
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    AMOLED,
    BRAUN,
    NORDIC_SLATE,
    OBSIDIAN_AMBER,
    TACTILE_KEYCAP;

    /** Whether this theme uses a curated fixed palette that should ignore wallpaper dynamic colors. */
    val isCuratedPalette: Boolean
        get() = this == BRAUN ||
            this == NORDIC_SLATE ||
            this == OBSIDIAN_AMBER ||
            this == TACTILE_KEYCAP
}

/**
 * Controls how many decimal digits are shown in formatted results.
 */
enum class DecimalPrecision(
    val fixedScale: Int?,
    val stripTrailingZeros: Boolean = false
) {
    WHOLE(0, stripTrailingZeros = false),
    UP_TO_2(2, stripTrailingZeros = true),
    UP_TO_3(3, stripTrailingZeros = true),
    FIXED_2(2, stripTrailingZeros = false),
    FIXED_4(4, stripTrailingZeros = false),
    FIXED_6(6, stripTrailingZeros = false),
    FIXED_8(8, stripTrailingZeros = false),
    AUTO(null, stripTrailingZeros = true)
}

/**
 * Controls thousands grouping and decimal symbols for display formatting.
 */
enum class SeparatorStyle {
    INDIAN,
    LOCALE,
    COMMA,
    SPACE,
    PERIOD,
    NONE
}

/**
 * Automatic pruning schedule for saved history entries.
 */
enum class HistoryAutoDelete(val days: Int?) {
    NEVER(null),
    DAYS_7(7),
    DAYS_30(30)
}

/**
 * Screen edge alignment for one-handed mode.
 */
enum class OneHandedSide {
    LEFT,
    RIGHT
}

/**
 * Function assigned to the top-row secondary utility key (Row 1, Column 2).
 */
enum class SecondaryKeyAction {
    PARENTHESES,
    PLUS_MINUS
}

/**
 * Persisted user preferences.
 */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.BRAUN,
    val dynamicColor: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val soundEnabled: Boolean = false,
    val decimalPrecision: DecimalPrecision = DecimalPrecision.UP_TO_2,
    val separatorStyle: SeparatorStyle = SeparatorStyle.INDIAN,
    val keepScreenOn: Boolean = false,
    val historyEnabled: Boolean = true,
    val historyAutoDelete: HistoryAutoDelete = HistoryAutoDelete.NEVER,
    val oneHandedSide: OneHandedSide = OneHandedSide.RIGHT,
    val oneHandedScale: Float = DEFAULT_ONE_HANDED_SCALE,
    val secondaryKeyAction: SecondaryKeyAction = SecondaryKeyAction.PARENTHESES,
    val useVectorKeycapGlyphs: Boolean = true,
    val separateDecimalKey: Boolean = false,
    val memoryPulseEnabled: Boolean = true,
    val hasCompletedOnboarding: Boolean = false,
    val hasSeenOneHandedTip: Boolean = false
) {
    companion object {
        const val MIN_ONE_HANDED_SCALE = 0.58f
        const val DEFAULT_ONE_HANDED_SCALE = 0.76f
        const val MAX_ONE_HANDED_SCALE = 0.90f

        fun clampOneHandedScale(scale: Float): Float =
            scale.coerceIn(MIN_ONE_HANDED_SCALE, MAX_ONE_HANDED_SCALE)
    }
}

/**
 * Domain model representing a completed calculation saved in history.
 */
data class HistoryEntry(
    val id: Long = 0L,
    val expression: String,
    val result: String,
    val timestampMillis: Long
)

/**
 * Error states produced by the calculation engine.
 */
enum class CalculationError {
    NONE,
    DIVIDE_BY_ZERO,
    INVALID_EXPRESSION,
    OVERFLOW
}

/**
 * Outcome of evaluating a mathematical expression.
 */
sealed interface CalculationResult {
    data class Success(val value: BigDecimal) : CalculationResult
    data class Error(val error: CalculationError) : CalculationResult
    data object Empty : CalculationResult
}

/**
 * Represents the trailing binary operation used when pressing "=" repeatedly.
 */
data class RepeatedOperation(
    val operator: Char,
    val operand: BigDecimal,
    val isPercent: Boolean = false
)
