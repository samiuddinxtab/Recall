package com.example.ui

import androidx.compose.runtime.Immutable
import com.example.domain.AppSettings
import com.example.domain.CalculationError
import com.example.domain.DecimalPrecision
import com.example.domain.HistoryAutoDelete
import com.example.domain.HistoryEntry
import com.example.domain.OneHandedSide
import com.example.domain.SecondaryKeyAction
import com.example.domain.SeparatorStyle
import com.example.domain.ThemeMode
import java.util.Locale

/**
 * Date header classification for grouped calculation history.
 */
@Immutable
sealed interface HistoryDateHeader {
    data object Today : HistoryDateHeader
    data object Yesterday : HistoryDateHeader
    data class DateLabel(val formattedDate: String) : HistoryDateHeader
}

/**
 * A chronological group of calculation history entries under a single date header.
 */
@Immutable
data class HistoryGroup(
    val header: HistoryDateHeader,
    val entries: List<HistoryEntry>
)

/**
 * Immutable UI state snapshot emitted by [CalculatorViewModel].
 */
@Immutable
data class CalculatorUiState(
    val rawExpression: String = "",
    val formattedExpression: String = "",
    val expressionSelectionStart: Int = 0,
    val expressionSelectionEnd: Int = 0,
    val displayResult: String = "",
    val livePreview: String = "",
    val rawResultForCopy: String = "",
    val error: CalculationError = CalculationError.NONE,
    val isResultDisplayed: Boolean = false,
    val hasMemory: Boolean = false,
    val formattedMemory: String = "",
    val memoryPulseCount: Int = 0,
    val effectiveLocale: Locale = Locale.getDefault(),
    val historyGroups: List<HistoryGroup> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val isSettingsLoaded: Boolean = false,
    val isOneHandedMode: Boolean = false
)

/**
 * One-shot feedback events rendered by the UI layer (snackbars, etc.).
 */
sealed interface CalculatorFeedback {
    data object Copied : CalculatorFeedback
    data object Pasted : CalculatorFeedback
    data object NothingToPaste : CalculatorFeedback
    data object HistoryCleared : CalculatorFeedback
    data class EntryDeleted(val entry: HistoryEntry) : CalculatorFeedback
}

/**
 * User intents flowing unidirectionally from the UI into [CalculatorViewModel].
 */
sealed interface CalculatorAction {
    data class Digit(val digit: Char) : CalculatorAction
    data object DoubleZero : CalculatorAction
    data object Decimal : CalculatorAction
    data object Parenthesis : CalculatorAction
    data object ToggleSign : CalculatorAction
    data class Operator(val symbol: Char) : CalculatorAction
    data object Percent : CalculatorAction
    data object Backspace : CalculatorAction
    data object ClearAll : CalculatorAction
    data object Equals : CalculatorAction
    data object MemoryClear : CalculatorAction
    data object MemoryAdd : CalculatorAction
    data object MemorySubtract : CalculatorAction
    data object MemoryRecall : CalculatorAction
    data class PasteText(val rawText: String) : CalculatorAction
    data class SetExpressionSelection(val start: Int, val end: Int) : CalculatorAction
    data class LoadHistoryEntry(val entry: HistoryEntry) : CalculatorAction
    data class DeleteHistoryEntry(val entry: HistoryEntry) : CalculatorAction
    data class UndoDeleteHistoryEntry(val entry: HistoryEntry) : CalculatorAction
    data object ClearAllHistory : CalculatorAction
    data class SetThemeMode(val mode: ThemeMode) : CalculatorAction
    data class SetDynamicColor(val enabled: Boolean) : CalculatorAction
    data class SetHapticsEnabled(val enabled: Boolean) : CalculatorAction
    data class SetSoundEnabled(val enabled: Boolean) : CalculatorAction
    data class SetDecimalPrecision(val precision: DecimalPrecision) : CalculatorAction
    data class SetSeparatorStyle(val style: SeparatorStyle) : CalculatorAction
    data class SetKeepScreenOn(val enabled: Boolean) : CalculatorAction
    data class SetHistoryEnabled(val enabled: Boolean) : CalculatorAction
    data class SetHistoryAutoDelete(val policy: HistoryAutoDelete) : CalculatorAction
    data object ToggleOneHandedMode : CalculatorAction
    data class SetOneHandedMode(val enabled: Boolean) : CalculatorAction
    data object ToggleOneHandedSide : CalculatorAction
    data class SetOneHandedSide(val side: OneHandedSide) : CalculatorAction
    data class SetOneHandedScale(val scale: Float) : CalculatorAction
    data class SetSecondaryKeyAction(val action: SecondaryKeyAction) : CalculatorAction
    data class SetUseVectorKeycapGlyphs(val enabled: Boolean) : CalculatorAction
    data class SetSeparateDecimalKey(val enabled: Boolean) : CalculatorAction
    data class SetMemoryPulseEnabled(val enabled: Boolean) : CalculatorAction
    data class SetOnboardingCompleted(val completed: Boolean) : CalculatorAction
    data class SetOneHandedTipSeen(val seen: Boolean) : CalculatorAction
    data class LoadSampleExpression(val expression: String) : CalculatorAction
}
