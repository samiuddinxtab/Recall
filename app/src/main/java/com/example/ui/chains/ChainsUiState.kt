package com.example.ui.chains

import androidx.compose.runtime.Immutable
import com.example.domain.ChainDependencyEdge
import com.example.domain.ChainLine
import com.example.domain.ChainRoundingMode
import com.example.domain.ChainSheet
import com.example.domain.DecimalPrecision
import com.example.domain.SeparatorStyle
import java.util.Locale

/**
 * Payload carried while the user long-presses and drags a number token or line output pill.
 */
sealed interface DragPayload {
    val label: String

    data class NumberTokenDrag(
        val lineId: String,
        val tokenId: String,
        val rawDigits: String,
        override val label: String
    ) : DragPayload

    data class OutputPillDrag(
        val sourceLineId: String,
        val sourceLineNumber: Int,
        override val label: String
    ) : DragPayload
}

/**
 * Immutable UI state emitted by [ChainsViewModel].
 */
@Immutable
data class ChainsUiState(
    val isLoaded: Boolean = false,
    val sheets: List<ChainSheet> = emptyList(),
    val activeSheetId: String? = null,
    val activeSheetTitle: String = "",
    val lines: List<ChainLine> = emptyList(),
    val edges: List<ChainDependencyEdge> = emptyList(),
    val focusedLineId: String? = null,
    val focusedTokenId: String? = null,
    val isCursorEditorOpen: Boolean = false,
    val cursorOffsetCanonical: Int = 0,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val isKeypadExpanded: Boolean = true,
    val activeKeypadPage: Int = 0,
    val showGuideBanner: Boolean = false,
    val cascadePulseLineIds: Set<String> = emptySet(),
    val cascadePulseVersion: Int = 0,
    val decimalPrecision: DecimalPrecision = DecimalPrecision.UP_TO_2,
    val separatorStyle: SeparatorStyle = SeparatorStyle.INDIAN,
    val effectiveLocale: Locale = Locale.getDefault()
) {
    val focusedLine: ChainLine?
        get() = lines.firstOrNull { it.id == focusedLineId }
}

/**
 * One-shot feedback events rendered via snackbar in [ChainsScreen].
 */
sealed interface ChainsFeedback {
    data object CycleBlocked : ChainsFeedback
    data class LineDeleted(val pinnedCount: Int) : ChainsFeedback
    data object SheetDeleted : ChainsFeedback
    data object ReplacedValue : ChainsFeedback
    data object LinkedResult : ChainsFeedback
    data object LineDuplicated : ChainsFeedback
    data class CopiedSummary(val text: String) : ChainsFeedback
}

/**
 * Unidirectional intents flowing from [ChainsScreen] into [ChainsViewModel].
 */
sealed interface ChainsAction {
    // Keypad input
    data class Digit(val digit: Char) : ChainsAction
    data object DoubleZero : ChainsAction
    data object Decimal : ChainsAction
    data class Operator(val symbol: Char) : ChainsAction
    data object Parenthesis : ChainsAction
    data object ToggleSign : ChainsAction
    data object Percent : ChainsAction
    data object Backspace : ChainsAction
    data object ClearLine : ChainsAction
    data object CommitNextLine : ChainsAction

    // Modeling shortcuts (Page 2)
    data class ApplyPercentDelta(val percent: Int, val isAdd: Boolean) : ChainsAction
    data class DivideBy(val divisor: Int) : ChainsAction
    data object LinkPreviousLine : ChainsAction
    data object DuplicateFocusedLine : ChainsAction
    data object CycleFocusedRounding : ChainsAction

    // Line & token direct manipulation
    data class AddLine(val afterLineId: String? = null) : ChainsAction
    data class DeleteLine(val lineId: String) : ChainsAction
    data class FocusLine(val lineId: String, val expandKeypad: Boolean = false) : ChainsAction
    data class RenameLineLabel(val lineId: String, val label: String) : ChainsAction
    data class CycleLineRounding(val lineId: String) : ChainsAction
    data class TapOutputPill(val sourceLineId: String) : ChainsAction
    data class TapNumberToken(val lineId: String, val tokenId: String) : ChainsAction
    data class TapRefToken(val sourceLineId: String) : ChainsAction
    data class SetCursorOffset(val canonicalOffset: Int) : ChainsAction
    data class MoveCursor(val delta: Int) : ChainsAction
    data object CloseCursorEditor : ChainsAction
    data class ReplaceTokenWithNumber(
        val targetLineId: String,
        val targetTokenId: String,
        val rawDigits: String
    ) : ChainsAction
    data class ReplaceTokenWithLineRef(
        val targetLineId: String,
        val targetTokenId: String,
        val sourceLineId: String
    ) : ChainsAction
    data class SetLineRounding(val lineId: String, val mode: ChainRoundingMode) : ChainsAction

    // History & undo/redo
    data object Undo : ChainsAction
    data object Redo : ChainsAction

    // Keypad dock controls
    data class SetKeypadExpanded(val expanded: Boolean) : ChainsAction
    data object ToggleKeypadExpanded : ChainsAction
    data class SetKeypadPage(val page: Int) : ChainsAction

    // Sheets CRUD
    data class SelectSheet(val sheetId: String) : ChainsAction
    data class CreateSheet(val title: String) : ChainsAction
    data class RenameSheet(val sheetId: String, val title: String) : ChainsAction
    data class DuplicateSheet(val sheetId: String) : ChainsAction
    data class DeleteSheet(val sheetId: String) : ChainsAction
    data object LoadExampleIntoActiveSheet : ChainsAction

    // Guide & export
    data object DismissGuideBanner : ChainsAction
    data object RequestCopySummary : ChainsAction
}
