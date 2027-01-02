package com.example.ui.chains

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.example.data.AppContainer
import com.example.data.ChainsRepository
import com.example.data.SettingsRepository
import com.example.domain.ChainIds
import com.example.domain.ChainLine
import com.example.domain.ChainRoundingMode
import com.example.domain.ChainSheet
import com.example.domain.ChainsGraphEvaluator
import com.example.domain.DecimalPrecision
import com.example.domain.ExprToken
import com.example.domain.NumberFormatter
import com.example.domain.NumberFormatter.CHAR_CLOSE_PAREN
import com.example.domain.NumberFormatter.CHAR_DIVIDE
import com.example.domain.NumberFormatter.CHAR_DOT
import com.example.domain.NumberFormatter.CHAR_MINUS
import com.example.domain.NumberFormatter.CHAR_MULTIPLY
import com.example.domain.NumberFormatter.CHAR_OPEN_PAREN
import com.example.domain.NumberFormatter.CHAR_PLUS
import com.example.domain.SeparatorStyle
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * ViewModel powering **Chains** with reactive topological recalculation, 50-step Undo/Redo
 * (coalescing rapid digit edits within 750ms), cycle-guarded drag-and-drop replacement,
 * safe pin-on-delete for upstream lines, and debounced multi-sheet Room persistence.
 */
class ChainsViewModel(
    private val chainsRepository: ChainsRepository,
    private val settingsRepository: SettingsRepository,
    private val starterTitle: String = "Quick Example",
    private val starterBaseLabel: String = "Base cost",
    private val starterTotalLabel: String = "Plus extra",
    private val newSheetTitlePrefix: String = "Sheet"
) : ViewModel() {

    private data class Snapshot(
        val lines: List<ChainLine>,
        val focusedLineId: String?,
        val focusedTokenId: String?,
        val cursorOffsetCanonical: Int
    )

    private val _uiState = MutableStateFlow(ChainsUiState())
    val uiState: StateFlow<ChainsUiState> = _uiState.asStateFlow()

    private val _feedback = MutableSharedFlow<ChainsFeedback>(extraBufferCapacity = 16)
    val feedback: SharedFlow<ChainsFeedback> = _feedback.asSharedFlow()

    private val undoStack = ArrayDeque<Snapshot>()
    private val redoStack = ArrayDeque<Snapshot>()

    private var lastCoalesceKey: String? = null
    private var lastCoalesceMillis: Long = 0L

    private var sheetsCache: List<ChainSheet> = emptyList()
    private var activeSheetId: String? = null
    private var workingLines: List<ChainLine> = emptyList()
    private var activeSheetTitle: String = ""
    private var activeSheetCreatedAt: Long = 0L
    private var focusedLineId: String? = null
    private var focusedTokenId: String? = null
    private var isCursorEditorOpen: Boolean = false
    private var cursorOffsetCanonical: Int = 0
    private var isKeypadExpanded: Boolean = true
    private var activeKeypadPage: Int = 0
    private var showGuideBanner: Boolean = false
    private var pendingGuideDismissed: Boolean? = null
    private var cascadePulseLineIds: Set<String> = emptySet()
    private var cascadePulseVersion: Int = 0

    private var decimalPrecision: DecimalPrecision = DecimalPrecision.UP_TO_2
    private var separatorStyle: SeparatorStyle = SeparatorStyle.INDIAN
    private var effectiveLocale: Locale = Locale.getDefault()

    private var isLoaded: Boolean = false
    private var persistJob: Job? = null
    private var hasSeededInSession: Boolean = false

    init {
        viewModelScope.launch {
            // Seed starter example sheet strictly once on first open so intentionally deleted sheets stay deleted.
            val prefs = settingsRepository.chainsPrefsFlow.first()
            showGuideBanner = !prefs.hasDismissedGuide
            if (!prefs.hasSeededStarter && !hasSeededInSession) {
                hasSeededInSession = true
                if (chainsRepository.sheetCount() == 0) {
                    val starter = ChainsGraphEvaluator.createStarterSheet(
                        sheetTitle = starterTitle,
                        baseLabel = starterBaseLabel,
                        totalLabel = starterTotalLabel
                    )
                    chainsRepository.saveSheet(starter)
                }
                settingsRepository.setChainsStarterSeeded(true)
            }

            combine(
                chainsRepository.sheetsFlow,
                settingsRepository.settingsFlow,
                settingsRepository.chainsPrefsFlow
            ) { sheets, settings, chainsPrefs ->
                Triple(sheets, settings, chainsPrefs)
            }.collect { (sheets, settings, chainsPrefs) ->
                val formatChanged = decimalPrecision != settings.decimalPrecision ||
                    separatorStyle != settings.separatorStyle
                decimalPrecision = settings.decimalPrecision
                separatorStyle = settings.separatorStyle
                if (pendingGuideDismissed != null && chainsPrefs.hasDismissedGuide == pendingGuideDismissed) {
                    pendingGuideDismissed = null
                }
                showGuideBanner = !(pendingGuideDismissed ?: chainsPrefs.hasDismissedGuide)
                sheetsCache = sheets

                if (!isLoaded) {
                    isLoaded = true
                    val initialSheet = sheets.firstOrNull()
                    if (initialSheet != null) {
                        loadSheetIntoMemory(initialSheet, resetHistory = true)
                    } else {
                        emitEvaluated(trackCascade = false)
                    }
                } else {
                    // Keep active sheet synchronized if missing (e.g., deleted) without clobbering unsaved edits.
                    if (activeSheetId != null && sheets.none { it.id == activeSheetId }) {
                        val next = sheets.firstOrNull()
                        if (next != null) {
                            loadSheetIntoMemory(next, resetHistory = true)
                        } else {
                            activeSheetId = null
                            activeSheetTitle = ""
                            workingLines = emptyList()
                            focusedLineId = null
                            focusedTokenId = null
                            isCursorEditorOpen = false
                            emitEvaluated(trackCascade = false)
                        }
                    } else if (formatChanged) {
                        emitEvaluated(trackCascade = false)
                    } else {
                        // Refresh sheet list metadata in UI state.
                        _uiState.value = _uiState.value.copy(
                            sheets = sheetsCache,
                            showGuideBanner = showGuideBanner
                        )
                    }
                }
            }
        }
    }

    fun updateLocale(locale: Locale) {
        if (effectiveLocale != locale) {
            effectiveLocale = locale
            if (isLoaded) {
                emitEvaluated(trackCascade = false)
            }
        }
    }

    fun onAction(action: ChainsAction) {
        when (action) {
            is ChainsAction.Digit -> handleInsertDigit(action.digit)
            ChainsAction.DoubleZero -> handleInsertDoubleZero()
            ChainsAction.Decimal -> handleInsertDecimal()
            is ChainsAction.Operator -> handleInsertOperator(action.symbol)
            ChainsAction.Parenthesis -> handleInsertParenthesis()
            ChainsAction.ToggleSign -> handleToggleSign()
            ChainsAction.Percent -> handleInsertPercent()
            ChainsAction.Backspace -> handleBackspace()
            ChainsAction.ClearLine -> handleClearLine()
            ChainsAction.CommitNextLine -> handleCommitNextLine()

            is ChainsAction.ApplyPercentDelta -> handleApplyPercentDelta(action.percent, action.isAdd)
            is ChainsAction.DivideBy -> handleDivideBy(action.divisor)
            ChainsAction.LinkPreviousLine -> handleLinkPreviousLine()
            ChainsAction.DuplicateFocusedLine -> handleDuplicateFocusedLine()
            ChainsAction.CycleFocusedRounding -> {
                focusedLineId?.let { handleCycleLineRounding(it) }
            }

            is ChainsAction.AddLine -> handleAddLine(action.afterLineId)
            is ChainsAction.DeleteLine -> handleDeleteLine(action.lineId)
            is ChainsAction.FocusLine -> handleFocusLine(action.lineId, action.expandKeypad)
            is ChainsAction.RenameLineLabel -> handleRenameLineLabel(action.lineId, action.label)
            is ChainsAction.CycleLineRounding -> handleCycleLineRounding(action.lineId)
            is ChainsAction.SetLineRounding -> handleSetLineRounding(action.lineId, action.mode)
            is ChainsAction.TapOutputPill -> handleTapOutputPill(action.sourceLineId)
            is ChainsAction.TapNumberToken -> handleTapNumberToken(action.lineId, action.tokenId)
            is ChainsAction.TapRefToken -> {
                focusedLineId = action.sourceLineId
                isCursorEditorOpen = false
                focusedTokenId = null
                emitCurrentState()
            }
            is ChainsAction.SetCursorOffset -> handleSetCursorOffset(action.canonicalOffset)
            is ChainsAction.MoveCursor -> handleMoveCursor(action.delta)
            ChainsAction.CloseCursorEditor -> {
                isCursorEditorOpen = false
                focusedTokenId = null
                lastCoalesceKey = null
                emitCurrentState()
            }
            is ChainsAction.ReplaceTokenWithNumber -> {
                handleReplaceTokenWithNumber(action.targetLineId, action.targetTokenId, action.rawDigits)
            }
            is ChainsAction.ReplaceTokenWithLineRef -> {
                handleReplaceTokenWithLineRef(action.targetLineId, action.targetTokenId, action.sourceLineId)
            }

            ChainsAction.Undo -> handleUndo()
            ChainsAction.Redo -> handleRedo()

            is ChainsAction.SetKeypadExpanded -> {
                isKeypadExpanded = action.expanded
                if (!action.expanded) isCursorEditorOpen = false
                emitCurrentState()
            }
            ChainsAction.ToggleKeypadExpanded -> {
                isKeypadExpanded = !isKeypadExpanded
                if (!isKeypadExpanded) isCursorEditorOpen = false
                emitCurrentState()
            }
            is ChainsAction.SetKeypadPage -> {
                activeKeypadPage = action.page.coerceIn(0, 1)
                emitCurrentState()
            }

            is ChainsAction.SelectSheet -> handleSelectSheet(action.sheetId)
            is ChainsAction.CreateSheet -> handleCreateSheet(action.title)
            is ChainsAction.RenameSheet -> handleRenameSheet(action.sheetId, action.title)
            is ChainsAction.DuplicateSheet -> handleDuplicateSheet(action.sheetId)
            is ChainsAction.DeleteSheet -> handleDeleteSheet(action.sheetId)
            ChainsAction.LoadExampleIntoActiveSheet -> handleLoadExampleIntoActiveSheet()

            ChainsAction.DismissGuideBanner -> {
                pendingGuideDismissed = true
                showGuideBanner = false
                emitCurrentState()
                viewModelScope.launch { settingsRepository.setChainsGuideDismissed(true) }
            }
            ChainsAction.RequestCopySummary -> {
                val summary = buildSummaryText()
                if (summary.isNotEmpty()) {
                    _feedback.tryEmit(ChainsFeedback.CopiedSummary(summary))
                }
            }
        }
    }

    private fun loadSheetIntoMemory(sheet: ChainSheet, resetHistory: Boolean) {
        activeSheetId = sheet.id
        activeSheetTitle = sheet.title
        activeSheetCreatedAt = sheet.createdAtMillis
        workingLines = sheet.lines
        focusedLineId = sheet.lines.firstOrNull()?.id
        focusedTokenId = null
        isCursorEditorOpen = false
        cursorOffsetCanonical = 0
        cascadePulseLineIds = emptySet()
        if (resetHistory) {
            undoStack.clear()
            redoStack.clear()
            lastCoalesceKey = null
        }
        emitEvaluated(trackCascade = false)
    }

    private fun ensureActiveSheetAndLine(): String {
        if (activeSheetId == null) {
            val now = System.currentTimeMillis()
            val sheet = ChainSheet(
                id = ChainIds.next(),
                title = "$newSheetTitlePrefix ${sheetsCache.size + 1}",
                createdAtMillis = now,
                updatedAtMillis = now,
                lines = emptyList()
            )
            activeSheetId = sheet.id
            activeSheetTitle = sheet.title
            activeSheetCreatedAt = now
            sheetsCache = listOf(sheet) + sheetsCache
        }
        val currentFocused = focusedLineId?.takeIf { id -> workingLines.any { it.id == id } }
        if (currentFocused != null) return currentFocused
        val newLine = ChainLine(id = ChainIds.next(), position = workingLines.size)
        workingLines = workingLines + newLine
        focusedLineId = newLine.id
        return newLine.id
    }

    private fun recordUndo(coalesceKey: String? = null) {
        val now = System.currentTimeMillis()
        if (coalesceKey != null &&
            coalesceKey == lastCoalesceKey &&
            (now - lastCoalesceMillis) < UNDO_COALESCE_WINDOW_MS &&
            undoStack.isNotEmpty()
        ) {
            lastCoalesceMillis = now
            return
        }
        undoStack.addLast(
            Snapshot(
                lines = workingLines,
                focusedLineId = focusedLineId,
                focusedTokenId = focusedTokenId,
                cursorOffsetCanonical = cursorOffsetCanonical
            )
        )
        while (undoStack.size > MAX_UNDO_STEPS) {
            undoStack.removeFirst()
        }
        redoStack.clear()
        lastCoalesceKey = coalesceKey
        lastCoalesceMillis = now
    }

    private fun handleUndo() {
        val prev = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(
            Snapshot(
                lines = workingLines,
                focusedLineId = focusedLineId,
                focusedTokenId = focusedTokenId,
                cursorOffsetCanonical = cursorOffsetCanonical
            )
        )
        workingLines = prev.lines
        focusedLineId = prev.focusedLineId?.takeIf { id -> workingLines.any { it.id == id } }
            ?: workingLines.firstOrNull()?.id
        focusedTokenId = prev.focusedTokenId?.takeIf { tid ->
            workingLines.any { line -> line.tokens.any { it.id == tid } }
        }
        if (focusedTokenId == null) isCursorEditorOpen = false
        cursorOffsetCanonical = prev.cursorOffsetCanonical
        lastCoalesceKey = null
        emitEvaluated(trackCascade = true, editedLineId = null)
        schedulePersist()
    }

    private fun handleRedo() {
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(
            Snapshot(
                lines = workingLines,
                focusedLineId = focusedLineId,
                focusedTokenId = focusedTokenId,
                cursorOffsetCanonical = cursorOffsetCanonical
            )
        )
        workingLines = next.lines
        focusedLineId = next.focusedLineId?.takeIf { id -> workingLines.any { it.id == id } }
            ?: workingLines.firstOrNull()?.id
        focusedTokenId = next.focusedTokenId?.takeIf { tid ->
            workingLines.any { line -> line.tokens.any { it.id == tid } }
        }
        if (focusedTokenId == null) isCursorEditorOpen = false
        cursorOffsetCanonical = next.cursorOffsetCanonical
        lastCoalesceKey = null
        emitEvaluated(trackCascade = true, editedLineId = null)
        schedulePersist()
    }

    private fun handleInsertDigit(digit: Char) {
        if (!digit.isDigit()) return
        val lineId = ensureActiveSheetAndLine()
        val line = workingLines.firstOrNull { it.id == lineId } ?: return

        if (isCursorEditorOpen && focusedTokenId != null) {
            val tokIdx = line.tokens.indexOfFirst { it.id == focusedTokenId }
            val numTok = line.tokens.getOrNull(tokIdx) as? ExprToken.NumberLiteral
            if (numTok != null) {
                val safePos = cursorOffsetCanonical.coerceIn(0, numTok.rawDigits.length)
                val updatedDigits = insertDigitIntoCanonical(numTok.rawDigits, safePos, digit)
                if (updatedDigits != numTok.rawDigits) {
                    recordUndo(coalesceKey = "digit_${lineId}_${numTok.id}")
                    val delta = updatedDigits.length - numTok.rawDigits.length
                    cursorOffsetCanonical = (safePos + delta.coerceAtLeast(0)).coerceIn(0, updatedDigits.length)
                    replaceTokenAt(lineId, tokIdx, numTok.copy(rawDigits = updatedDigits))
                }
                return
            }
        }

        val last = line.tokens.lastOrNull()
        recordUndo(coalesceKey = "append_digit_$lineId")
        val updatedTokens = when {
            last is ExprToken.NumberLiteral -> {
                val nextDigits = appendDigitToCanonical(last.rawDigits, digit)
                if (nextDigits == last.rawDigits) return
                line.tokens.dropLast(1) + last.copy(rawDigits = nextDigits)
            }
            last is ExprToken.LineRef || last is ExprToken.PinnedValue ||
                last is ExprToken.CloseParen || last is ExprToken.Percent -> {
                line.tokens + ExprToken.Operator(symbol = CHAR_MULTIPLY) +
                    ExprToken.NumberLiteral(rawDigits = digit.toString())
            }
            else -> {
                line.tokens + ExprToken.NumberLiteral(rawDigits = digit.toString())
            }
        }
        updateLineTokens(lineId, updatedTokens)
    }

    private fun handleInsertDoubleZero() {
        val lineId = ensureActiveSheetAndLine()
        val line = workingLines.firstOrNull { it.id == lineId } ?: return
        if (isCursorEditorOpen && focusedTokenId != null) {
            handleInsertDigit('0')
            handleInsertDigit('0')
            return
        }
        val last = line.tokens.lastOrNull()
        if (last is ExprToken.NumberLiteral) {
            if (last.rawDigits == "0" || last.rawDigits == "-0") return
            if (last.rawDigits.length + 2 > MAX_NUMBER_DIGITS) return
            recordUndo(coalesceKey = "append_digit_$lineId")
            updateLineTokens(lineId, line.tokens.dropLast(1) + last.copy(rawDigits = last.rawDigits + "00"))
        } else {
            handleInsertDigit('0')
        }
    }

    private fun handleInsertDecimal() {
        val lineId = ensureActiveSheetAndLine()
        val line = workingLines.firstOrNull { it.id == lineId } ?: return

        if (isCursorEditorOpen && focusedTokenId != null) {
            val tokIdx = line.tokens.indexOfFirst { it.id == focusedTokenId }
            val numTok = line.tokens.getOrNull(tokIdx) as? ExprToken.NumberLiteral
            if (numTok != null) {
                if (numTok.rawDigits.contains(CHAR_DOT)) return
                recordUndo(coalesceKey = "digit_${lineId}_${numTok.id}")
                val pos = cursorOffsetCanonical.coerceIn(0, numTok.rawDigits.length)
                val inserted = if (pos == 0 || numTok.rawDigits.substring(0, pos) == "-") "0." else "."
                val updated = numTok.rawDigits.substring(0, pos) + inserted + numTok.rawDigits.substring(pos)
                cursorOffsetCanonical = pos + inserted.length
                replaceTokenAt(lineId, tokIdx, numTok.copy(rawDigits = updated))
                return
            }
        }

        val last = line.tokens.lastOrNull()
        if (last is ExprToken.NumberLiteral) {
            if (last.rawDigits.contains(CHAR_DOT)) return
            recordUndo(coalesceKey = "append_digit_$lineId")
            updateLineTokens(lineId, line.tokens.dropLast(1) + last.copy(rawDigits = last.rawDigits + "."))
        } else if (last is ExprToken.LineRef || last is ExprToken.PinnedValue ||
            last is ExprToken.CloseParen || last is ExprToken.Percent
        ) {
            recordUndo()
            updateLineTokens(
                lineId,
                line.tokens + ExprToken.Operator(symbol = CHAR_MULTIPLY) +
                    ExprToken.NumberLiteral(rawDigits = "0.")
            )
        } else {
            recordUndo()
            updateLineTokens(lineId, line.tokens + ExprToken.NumberLiteral(rawDigits = "0."))
        }
    }

    private fun handleInsertOperator(symbol: Char) {
        val lineId = ensureActiveSheetAndLine()
        val line = workingLines.firstOrNull { it.id == lineId } ?: return
        isCursorEditorOpen = false
        focusedTokenId = null
        val op = when (symbol) {
            '-' -> CHAR_MINUS
            '*' -> CHAR_MULTIPLY
            '/' -> CHAR_DIVIDE
            else -> symbol
        }
        if (!ChainsGraphEvaluator.isBinaryOperator(op)) return

        val last = line.tokens.lastOrNull()
        if (last == null || last is ExprToken.OpenParen) {
            if (op == CHAR_MINUS) {
                recordUndo()
                updateLineTokens(lineId, line.tokens + ExprToken.Operator(symbol = CHAR_MINUS))
            }
            return
        }
        if (last is ExprToken.Operator) {
            if (last.symbol == op) return
            recordUndo()
            updateLineTokens(lineId, line.tokens.dropLast(1) + last.copy(symbol = op))
            return
        }
        recordUndo()
        updateLineTokens(lineId, line.tokens + ExprToken.Operator(symbol = op))
    }

    private fun handleInsertParenthesis() {
        val lineId = ensureActiveSheetAndLine()
        val line = workingLines.firstOrNull { it.id == lineId } ?: return
        isCursorEditorOpen = false
        focusedTokenId = null

        var openCount = 0
        for (tok in line.tokens) {
            when (tok) {
                is ExprToken.OpenParen -> openCount++
                is ExprToken.CloseParen -> if (openCount > 0) openCount--
                else -> Unit
            }
        }

        val last = line.tokens.lastOrNull()
        recordUndo()
        val updated = when {
            last == null || last is ExprToken.Operator || last is ExprToken.OpenParen -> {
                line.tokens + ExprToken.OpenParen()
            }
            openCount > 0 -> {
                line.tokens + ExprToken.CloseParen()
            }
            else -> {
                line.tokens + ExprToken.Operator(symbol = CHAR_MULTIPLY) + ExprToken.OpenParen()
            }
        }
        updateLineTokens(lineId, updated)
    }

    private fun handleToggleSign() {
        val lineId = ensureActiveSheetAndLine()
        val line = workingLines.firstOrNull { it.id == lineId } ?: return

        val targetIdx = if (isCursorEditorOpen && focusedTokenId != null) {
            line.tokens.indexOfFirst { it.id == focusedTokenId }.takeIf { it >= 0 }
        } else {
            line.tokens.indexOfLast { it is ExprToken.NumberLiteral || it is ExprToken.LineRef || it is ExprToken.PinnedValue }
                .takeIf { it >= 0 }
        }

        recordUndo()
        if (targetIdx == null) {
            updateLineTokens(lineId, listOf(ExprToken.Operator(symbol = CHAR_MINUS)))
            return
        }

        val tok = line.tokens[targetIdx]
        when (tok) {
            is ExprToken.NumberLiteral -> {
                val toggled = if (tok.rawDigits.startsWith("-")) {
                    tok.rawDigits.drop(1)
                } else if (tok.rawDigits == "0") {
                    tok.rawDigits
                } else {
                    "-${tok.rawDigits}"
                }
                if (toggled != tok.rawDigits) {
                    if (isCursorEditorOpen) {
                        cursorOffsetCanonical = (cursorOffsetCanonical + if (toggled.startsWith("-")) 1 else -1)
                            .coerceIn(0, toggled.length)
                    }
                    replaceTokenAt(lineId, targetIdx, tok.copy(rawDigits = toggled))
                }
            }
            is ExprToken.PinnedValue -> {
                val toggled = if (tok.rawCanonicalValue.startsWith("-")) {
                    tok.rawCanonicalValue.drop(1)
                } else {
                    "-${tok.rawCanonicalValue}"
                }
                replaceTokenAt(lineId, targetIdx, tok.copy(rawCanonicalValue = toggled))
            }
            is ExprToken.LineRef -> {
                val prev = line.tokens.getOrNull(targetIdx - 1)
                if (prev is ExprToken.Operator && prev.symbol == CHAR_MINUS &&
                    (targetIdx == 1 || line.tokens.getOrNull(targetIdx - 2) is ExprToken.OpenParen)
                ) {
                    val copy = line.tokens.toMutableList()
                    copy.removeAt(targetIdx - 1)
                    updateLineTokens(lineId, copy)
                } else {
                    val copy = line.tokens.toMutableList()
                    copy.add(targetIdx, ExprToken.OpenParen())
                    copy.add(targetIdx + 1, ExprToken.Operator(symbol = CHAR_MINUS))
                    copy.add(targetIdx + 3, ExprToken.CloseParen())
                    updateLineTokens(lineId, copy)
                }
            }
            else -> Unit
        }
    }

    private fun handleInsertPercent() {
        val lineId = ensureActiveSheetAndLine()
        val line = workingLines.firstOrNull { it.id == lineId } ?: return
        isCursorEditorOpen = false
        focusedTokenId = null
        val last = line.tokens.lastOrNull() ?: return
        if (last is ExprToken.NumberLiteral || last is ExprToken.LineRef ||
            last is ExprToken.PinnedValue || last is ExprToken.CloseParen
        ) {
            recordUndo()
            updateLineTokens(lineId, line.tokens + ExprToken.Percent())
        }
    }

    private fun handleBackspace() {
        val lineId = focusedLineId ?: return
        val line = workingLines.firstOrNull { it.id == lineId } ?: return

        if (isCursorEditorOpen && focusedTokenId != null) {
            val tokIdx = line.tokens.indexOfFirst { it.id == focusedTokenId }
            val numTok = line.tokens.getOrNull(tokIdx) as? ExprToken.NumberLiteral
            if (numTok != null) {
                val pos = cursorOffsetCanonical.coerceIn(0, numTok.rawDigits.length)
                if (pos == 0) return
                recordUndo(coalesceKey = "bksp_${lineId}_${numTok.id}")
                val nextDigits = numTok.rawDigits.removeRange(pos - 1, pos)
                if (nextDigits.isEmpty() || nextDigits == "-") {
                    isCursorEditorOpen = false
                    focusedTokenId = null
                    cursorOffsetCanonical = 0
                    val removed = line.tokens.toMutableList().apply { removeAt(tokIdx) }
                    updateLineTokens(lineId, removed)
                } else {
                    cursorOffsetCanonical = (pos - 1).coerceIn(0, nextDigits.length)
                    replaceTokenAt(lineId, tokIdx, numTok.copy(rawDigits = nextDigits))
                }
                return
            }
        }

        if (line.tokens.isEmpty()) return
        val last = line.tokens.last()
        recordUndo(coalesceKey = "bksp_end_$lineId")
        val updated = if (last is ExprToken.NumberLiteral && last.rawDigits.length > 1) {
            line.tokens.dropLast(1) + last.copy(rawDigits = last.rawDigits.dropLast(1))
        } else {
            line.tokens.dropLast(1)
        }
        updateLineTokens(lineId, updated)
    }

    private fun handleClearLine() {
        val lineId = focusedLineId ?: return
        val line = workingLines.firstOrNull { it.id == lineId } ?: return
        if (line.tokens.isEmpty()) return
        recordUndo()
        isCursorEditorOpen = false
        focusedTokenId = null
        updateLineTokens(lineId, emptyList())
    }

    private fun handleCommitNextLine() {
        isCursorEditorOpen = false
        focusedTokenId = null
        lastCoalesceKey = null
        val currentIdx = workingLines.indexOfFirst { it.id == focusedLineId }
        if (currentIdx >= 0 && currentIdx < workingLines.lastIndex) {
            focusedLineId = workingLines[currentIdx + 1].id
            emitCurrentState()
        } else {
            handleAddLine(afterLineId = focusedLineId)
        }
    }

    private fun handleApplyPercentDelta(percent: Int, isAdd: Boolean) {
        val lineId = ensureActiveSheetAndLine()
        val line = workingLines.firstOrNull { it.id == lineId } ?: return
        isCursorEditorOpen = false
        focusedTokenId = null
        recordUndo()
        val op = if (isAdd) CHAR_PLUS else CHAR_MINUS
        val base = if (line.tokens.lastOrNull() is ExprToken.Operator) line.tokens.dropLast(1) else line.tokens
        val suffix = listOf(
            ExprToken.Operator(symbol = op),
            ExprToken.NumberLiteral(rawDigits = percent.toString()),
            ExprToken.Percent()
        )
        val next = if (base.isEmpty()) {
            val idx = workingLines.indexOfFirst { it.id == lineId }
            val prevLine = if (idx > 0) workingLines[idx - 1] else null
            if (prevLine != null) {
                listOf(ExprToken.LineRef(sourceLineId = prevLine.id)) + suffix
            } else {
                suffix.drop(1)
            }
        } else {
            base + suffix
        }
        updateLineTokens(lineId, next)
    }

    private fun handleDivideBy(divisor: Int) {
        val lineId = ensureActiveSheetAndLine()
        val line = workingLines.firstOrNull { it.id == lineId } ?: return
        isCursorEditorOpen = false
        focusedTokenId = null
        recordUndo()
        val base = if (line.tokens.lastOrNull() is ExprToken.Operator) line.tokens.dropLast(1) else line.tokens
        val suffix = listOf(
            ExprToken.Operator(symbol = CHAR_DIVIDE),
            ExprToken.NumberLiteral(rawDigits = divisor.toString())
        )
        val next = if (base.isEmpty()) {
            val idx = workingLines.indexOfFirst { it.id == lineId }
            val prevLine = if (idx > 0) workingLines[idx - 1] else null
            if (prevLine != null) {
                listOf(ExprToken.LineRef(sourceLineId = prevLine.id)) + suffix
            } else {
                listOf(ExprToken.NumberLiteral(rawDigits = divisor.toString()))
            }
        } else {
            base + suffix
        }
        updateLineTokens(lineId, next)
    }

    private fun handleLinkPreviousLine() {
        val targetId = ensureActiveSheetAndLine()
        val idx = workingLines.indexOfFirst { it.id == targetId }
        if (idx <= 0) return
        val prevLine = workingLines[idx - 1]
        insertLineRefIntoLine(targetId, prevLine.id)
    }

    private fun handleDuplicateFocusedLine() {
        val current = workingLines.firstOrNull { it.id == focusedLineId } ?: return
        recordUndo()
        val clonedTokens = current.tokens.map { tok ->
            when (tok) {
                is ExprToken.NumberLiteral -> tok.copy(id = ChainIds.next())
                is ExprToken.LineRef -> tok.copy(id = ChainIds.next())
                is ExprToken.PinnedValue -> tok.copy(id = ChainIds.next())
                is ExprToken.Operator -> tok.copy(id = ChainIds.next())
                is ExprToken.OpenParen -> tok.copy(id = ChainIds.next())
                is ExprToken.CloseParen -> tok.copy(id = ChainIds.next())
                is ExprToken.Percent -> tok.copy(id = ChainIds.next())
            }
        }
        val clone = current.copy(
            id = ChainIds.next(),
            label = current.label,
            tokens = clonedTokens
        )
        val idx = workingLines.indexOfFirst { it.id == current.id }
        val updated = workingLines.toMutableList().apply { add(idx + 1, clone) }
        workingLines = updated
        focusedLineId = clone.id
        isCursorEditorOpen = false
        focusedTokenId = null
        emitEvaluated(trackCascade = false)
        schedulePersist()
        _feedback.tryEmit(ChainsFeedback.LineDuplicated)
    }

    private fun handleAddLine(afterLineId: String?) {
        ensureActiveSheetAndLine().also {
            if (workingLines.isEmpty()) return
        }
        recordUndo()
        val newLine = ChainLine(id = ChainIds.next())
        val insertIdx = afterLineId
            ?.let { id -> workingLines.indexOfFirst { it.id == id } }
            ?.takeIf { it >= 0 }
            ?.plus(1)
            ?: workingLines.size
        workingLines = workingLines.toMutableList().apply { add(insertIdx, newLine) }
        focusedLineId = newLine.id
        focusedTokenId = null
        isCursorEditorOpen = false
        isKeypadExpanded = true
        emitEvaluated(trackCascade = false)
        schedulePersist()
    }

    private fun handleDeleteLine(lineId: String) {
        if (workingLines.none { it.id == lineId }) return
        recordUndo()
        val result = ChainsGraphEvaluator.deleteLineAndPinDependents(workingLines, lineId)
        workingLines = result.lines
        if (focusedLineId == lineId) {
            focusedLineId = workingLines.firstOrNull()?.id
            focusedTokenId = null
            isCursorEditorOpen = false
        }
        emitEvaluated(trackCascade = result.pinnedCount > 0)
        schedulePersist()
        _feedback.tryEmit(ChainsFeedback.LineDeleted(result.pinnedCount))
    }

    private fun handleFocusLine(lineId: String, expandKeypad: Boolean) {
        if (workingLines.none { it.id == lineId }) return
        focusedLineId = lineId
        isCursorEditorOpen = false
        focusedTokenId = null
        if (expandKeypad) isKeypadExpanded = true
        emitCurrentState()
    }

    private fun handleRenameLineLabel(lineId: String, label: String) {
        val idx = workingLines.indexOfFirst { it.id == lineId }
        if (idx < 0) return
        val cleaned = label.trim().take(36)
        if (workingLines[idx].label == cleaned) return
        recordUndo()
        workingLines = workingLines.toMutableList().apply {
            this[idx] = this[idx].copy(label = cleaned)
        }
        emitEvaluated(trackCascade = false)
        schedulePersist()
    }

    private fun handleCycleLineRounding(lineId: String) {
        val idx = workingLines.indexOfFirst { it.id == lineId }
        if (idx < 0) return
        val nextMode = when (workingLines[idx].roundingMode) {
            ChainRoundingMode.EXACT -> ChainRoundingMode.DECIMALS_2
            ChainRoundingMode.DECIMALS_2 -> ChainRoundingMode.WHOLE
            ChainRoundingMode.WHOLE -> ChainRoundingMode.EXACT
        }
        handleSetLineRounding(lineId, nextMode)
    }

    private fun handleSetLineRounding(lineId: String, mode: ChainRoundingMode) {
        val idx = workingLines.indexOfFirst { it.id == lineId }
        if (idx < 0 || workingLines[idx].roundingMode == mode) return
        recordUndo()
        workingLines = workingLines.toMutableList().apply {
            this[idx] = this[idx].copy(roundingMode = mode)
        }
        emitEvaluated(trackCascade = true, editedLineId = lineId)
        schedulePersist()
    }

    /**
     * Tapping a line's **own** output pill automatically spawns a new linked line below it;
     * tapping another line's output inserts a live reference into the active line (cycle-guarded).
     */
    private fun handleTapOutputPill(sourceLineId: String) {
        val sourceIdx = workingLines.indexOfFirst { it.id == sourceLineId }
        if (sourceIdx < 0) return

        val currentTargetId = focusedLineId
        if (currentTargetId == null || currentTargetId == sourceLineId) {
            recordUndo()
            val newLine = ChainLine(
                id = ChainIds.next(),
                tokens = listOf(ExprToken.LineRef(sourceLineId = sourceLineId))
            )
            workingLines = workingLines.toMutableList().apply { add(sourceIdx + 1, newLine) }
            focusedLineId = newLine.id
            focusedTokenId = null
            isCursorEditorOpen = false
            isKeypadExpanded = true
            emitEvaluated(trackCascade = false)
            schedulePersist()
            _feedback.tryEmit(ChainsFeedback.LinkedResult)
            return
        }

        insertLineRefIntoLine(currentTargetId, sourceLineId)
    }

    private fun insertLineRefIntoLine(targetLineId: String, sourceLineId: String) {
        if (ChainsGraphEvaluator.wouldCreateCycle(workingLines, targetLineId, sourceLineId)) {
            _feedback.tryEmit(ChainsFeedback.CycleBlocked)
            return
        }
        val line = workingLines.firstOrNull { it.id == targetLineId } ?: return
        recordUndo()
        isCursorEditorOpen = false
        focusedTokenId = null
        val last = line.tokens.lastOrNull()
        val ref = ExprToken.LineRef(sourceLineId = sourceLineId)
        val updated = if (last is ExprToken.NumberLiteral || last is ExprToken.LineRef ||
            last is ExprToken.PinnedValue || last is ExprToken.CloseParen || last is ExprToken.Percent
        ) {
            line.tokens + ExprToken.Operator(symbol = CHAR_MULTIPLY) + ref
        } else {
            line.tokens + ref
        }
        updateLineTokens(targetLineId, updated)
        isKeypadExpanded = true
        _feedback.tryEmit(ChainsFeedback.LinkedResult)
    }

    private fun handleTapNumberToken(lineId: String, tokenId: String) {
        val line = workingLines.firstOrNull { it.id == lineId } ?: return
        val tok = line.tokens.firstOrNull { it.id == tokenId } ?: return
        val editableDigits = when (tok) {
            is ExprToken.NumberLiteral -> tok.rawDigits
            is ExprToken.PinnedValue -> tok.rawCanonicalValue
            else -> return
        }
        focusedLineId = lineId
        isKeypadExpanded = true
        if (tok is ExprToken.PinnedValue) {
            // Convert pinned token to editable NumberLiteral when tapped so digits can be changed seamlessly.
            val idx = line.tokens.indexOfFirst { it.id == tokenId }
            recordUndo()
            val numTok = ExprToken.NumberLiteral(id = tok.id, rawDigits = tok.rawCanonicalValue)
            focusedTokenId = numTok.id
            isCursorEditorOpen = true
            cursorOffsetCanonical = numTok.rawDigits.length
            replaceTokenAt(lineId, idx, numTok)
            return
        }
        focusedTokenId = tokenId
        isCursorEditorOpen = true
        cursorOffsetCanonical = editableDigits.length
        emitCurrentState()
    }

    private fun handleSetCursorOffset(offset: Int) {
        val token = focusedToken() ?: return
        cursorOffsetCanonical = offset.coerceIn(0, token.rawDigits.length)
        emitCurrentState()
    }

    private fun handleMoveCursor(delta: Int) {
        val token = focusedToken() ?: return
        cursorOffsetCanonical = (cursorOffsetCanonical + delta).coerceIn(0, token.rawDigits.length)
        emitCurrentState()
    }

    private fun handleReplaceTokenWithNumber(
        targetLineId: String,
        targetTokenId: String,
        rawDigits: String
    ) {
        val lineIdx = workingLines.indexOfFirst { it.id == targetLineId }
        if (lineIdx < 0) return
        val tokIdx = workingLines[lineIdx].tokens.indexOfFirst { it.id == targetTokenId }
        if (tokIdx < 0) return
        val existing = workingLines[lineIdx].tokens[tokIdx]
        if (existing !is ExprToken.NumberLiteral && existing !is ExprToken.LineRef && existing !is ExprToken.PinnedValue) {
            return
        }
        recordUndo()
        isCursorEditorOpen = false
        focusedTokenId = null
        focusedLineId = targetLineId
        val replacement = ExprToken.NumberLiteral(id = existing.id, rawDigits = rawDigits)
        replaceTokenAt(targetLineId, tokIdx, replacement)
        _feedback.tryEmit(ChainsFeedback.ReplacedValue)
    }

    private fun handleReplaceTokenWithLineRef(
        targetLineId: String,
        targetTokenId: String,
        sourceLineId: String
    ) {
        if (ChainsGraphEvaluator.wouldCreateCycle(workingLines, targetLineId, sourceLineId)) {
            _feedback.tryEmit(ChainsFeedback.CycleBlocked)
            return
        }
        val lineIdx = workingLines.indexOfFirst { it.id == targetLineId }
        if (lineIdx < 0) return
        val tokIdx = workingLines[lineIdx].tokens.indexOfFirst { it.id == targetTokenId }
        if (tokIdx < 0) return
        val existing = workingLines[lineIdx].tokens[tokIdx]
        if (existing !is ExprToken.NumberLiteral && existing !is ExprToken.LineRef && existing !is ExprToken.PinnedValue) {
            return
        }
        recordUndo()
        isCursorEditorOpen = false
        focusedTokenId = null
        focusedLineId = targetLineId
        val replacement = ExprToken.LineRef(id = existing.id, sourceLineId = sourceLineId)
        replaceTokenAt(targetLineId, tokIdx, replacement)
        _feedback.tryEmit(ChainsFeedback.LinkedResult)
    }

    private fun handleSelectSheet(sheetId: String) {
        if (sheetId == activeSheetId) return
        flushPendingPersist()
        val sheet = sheetsCache.firstOrNull { it.id == sheetId } ?: return
        loadSheetIntoMemory(sheet, resetHistory = true)
    }

    private fun handleCreateSheet(title: String) {
        flushPendingPersist()
        val now = System.currentTimeMillis()
        val cleanTitle = title.trim().ifEmpty { "$newSheetTitlePrefix ${sheetsCache.size + 1}" }
        val firstLine = ChainLine(id = ChainIds.next(), position = 0)
        val sheet = ChainSheet(
            id = ChainIds.next(),
            title = cleanTitle.take(48),
            createdAtMillis = now,
            updatedAtMillis = now,
            lines = listOf(firstLine)
        )
        loadSheetIntoMemory(sheet, resetHistory = true)
        viewModelScope.launch { chainsRepository.saveSheet(sheet) }
    }

    private fun handleRenameSheet(sheetId: String, title: String) {
        val cleanTitle = title.trim().take(48)
        if (cleanTitle.isEmpty()) return
        val now = System.currentTimeMillis()
        if (sheetId == activeSheetId) {
            activeSheetTitle = cleanTitle
            emitCurrentState()
        }
        viewModelScope.launch { chainsRepository.renameSheet(sheetId, cleanTitle, now) }
    }

    private fun handleDuplicateSheet(sheetId: String) {
        val source = sheetsCache.firstOrNull { it.id == sheetId } ?: return
        flushPendingPersist()
        val now = System.currentTimeMillis()
        val idMap = source.lines.associate { it.id to ChainIds.next() }
        val clonedLines = source.lines.mapIndexed { idx, line ->
            line.copy(
                id = idMap[line.id] ?: ChainIds.next(),
                position = idx,
                tokens = line.tokens.map { tok ->
                    when (tok) {
                        is ExprToken.NumberLiteral -> tok.copy(id = ChainIds.next())
                        is ExprToken.LineRef -> ExprToken.LineRef(
                            id = ChainIds.next(),
                            sourceLineId = idMap[tok.sourceLineId] ?: tok.sourceLineId
                        )
                        is ExprToken.PinnedValue -> tok.copy(id = ChainIds.next())
                        is ExprToken.Operator -> tok.copy(id = ChainIds.next())
                        is ExprToken.OpenParen -> tok.copy(id = ChainIds.next())
                        is ExprToken.CloseParen -> tok.copy(id = ChainIds.next())
                        is ExprToken.Percent -> tok.copy(id = ChainIds.next())
                    }
                }
            )
        }
        val copySheet = ChainSheet(
            id = ChainIds.next(),
            title = "${source.title} (Copy)".take(48),
            createdAtMillis = now,
            updatedAtMillis = now,
            lines = clonedLines
        )
        loadSheetIntoMemory(copySheet, resetHistory = true)
        viewModelScope.launch { chainsRepository.saveSheet(copySheet) }
    }

    private fun handleDeleteSheet(sheetId: String) {
        if (activeSheetId == sheetId) {
            persistJob?.cancel()
            activeSheetId = null
        }
        viewModelScope.launch {
            chainsRepository.deleteSheet(sheetId)
            _feedback.tryEmit(ChainsFeedback.SheetDeleted)
        }
    }

    private fun handleLoadExampleIntoActiveSheet() {
        val starter = ChainsGraphEvaluator.createStarterSheet(
            sheetTitle = activeSheetTitle.ifBlank { starterTitle },
            baseLabel = starterBaseLabel,
            totalLabel = starterTotalLabel
        )
        if (activeSheetId == null) {
            loadSheetIntoMemory(starter, resetHistory = true)
            viewModelScope.launch { chainsRepository.saveSheet(starter) }
        } else {
            recordUndo()
            workingLines = starter.lines
            focusedLineId = workingLines.firstOrNull()?.id
            focusedTokenId = null
            isCursorEditorOpen = false
            emitEvaluated(trackCascade = true)
            schedulePersist()
        }
    }

    private fun replaceTokenAt(lineId: String, tokenIndex: Int, replacement: ExprToken) {
        val lineIdx = workingLines.indexOfFirst { it.id == lineId }
        if (lineIdx < 0) return
        val tokens = workingLines[lineIdx].tokens.toMutableList()
        if (tokenIndex !in tokens.indices) return
        tokens[tokenIndex] = replacement
        updateLineTokens(lineId, tokens)
    }

    private fun updateLineTokens(lineId: String, tokens: List<ExprToken>) {
        val idx = workingLines.indexOfFirst { it.id == lineId }
        if (idx < 0) return
        workingLines = workingLines.toMutableList().apply {
            this[idx] = this[idx].copy(tokens = tokens)
        }
        emitEvaluated(trackCascade = true, editedLineId = lineId)
        schedulePersist()
    }

    private fun emitEvaluated(trackCascade: Boolean, editedLineId: String? = null) {
        val prevById = workingLines.associateBy { it.id }
        val result = ChainsGraphEvaluator.evaluateSheet(
            lines = workingLines,
            displayPrecision = decimalPrecision,
            separatorStyle = separatorStyle,
            locale = effectiveLocale
        )
        workingLines = result.lines

        if (trackCascade) {
            val changedDownstream = result.lines
                .filter { line ->
                    line.id != editedLineId &&
                        line.tokens.any { it is ExprToken.LineRef } &&
                        prevById[line.id]?.formattedResult != line.formattedResult
                }
                .map { it.id }
                .toSet()
            if (changedDownstream.isNotEmpty()) {
                cascadePulseLineIds = changedDownstream
                cascadePulseVersion += 1
            } else {
                cascadePulseLineIds = emptySet()
            }
        } else {
            cascadePulseLineIds = emptySet()
        }

        _uiState.value = ChainsUiState(
            isLoaded = isLoaded,
            sheets = sheetsCache,
            activeSheetId = activeSheetId,
            activeSheetTitle = activeSheetTitle,
            lines = workingLines,
            edges = result.edges,
            focusedLineId = focusedLineId,
            focusedTokenId = focusedTokenId,
            isCursorEditorOpen = isCursorEditorOpen,
            cursorOffsetCanonical = cursorOffsetCanonical,
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
            isKeypadExpanded = isKeypadExpanded,
            activeKeypadPage = activeKeypadPage,
            showGuideBanner = showGuideBanner,
            cascadePulseLineIds = cascadePulseLineIds,
            cascadePulseVersion = cascadePulseVersion,
            decimalPrecision = decimalPrecision,
            separatorStyle = separatorStyle,
            effectiveLocale = effectiveLocale
        )
    }

    private fun emitCurrentState() {
        _uiState.value = _uiState.value.copy(
            sheets = sheetsCache,
            activeSheetId = activeSheetId,
            activeSheetTitle = activeSheetTitle,
            focusedLineId = focusedLineId,
            focusedTokenId = focusedTokenId,
            isCursorEditorOpen = isCursorEditorOpen,
            cursorOffsetCanonical = cursorOffsetCanonical,
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
            isKeypadExpanded = isKeypadExpanded,
            activeKeypadPage = activeKeypadPage,
            showGuideBanner = showGuideBanner
        )
    }

    private fun focusedToken(): ExprToken.NumberLiteral? {
        val lineId = focusedLineId ?: return null
        val tokId = focusedTokenId ?: return null
        return workingLines.firstOrNull { it.id == lineId }
            ?.tokens?.firstOrNull { it.id == tokId } as? ExprToken.NumberLiteral
    }

    private fun buildSummaryText(): String {
        if (workingLines.isEmpty()) return ""
        val byId = workingLines.associateBy { it.id }
        val indexById = workingLines.mapIndexed { idx, line -> line.id to (idx + 1) }.toMap()
        val header = activeSheetTitle.takeIf { it.isNotBlank() }?.let { "$it\n" }.orEmpty()
        val body = workingLines.mapIndexed { idx, line ->
            val expr = line.tokens.joinToString(" ") { tok ->
                when (tok) {
                    is ExprToken.NumberLiteral -> NumberFormatter.formatExpression(
                        tok.rawDigits,
                        separatorStyle,
                        effectiveLocale
                    )
                    is ExprToken.PinnedValue -> NumberFormatter.formatExpression(
                        tok.rawCanonicalValue,
                        separatorStyle,
                        effectiveLocale
                    )
                    is ExprToken.LineRef -> byId[tok.sourceLineId]?.formattedResult?.takeIf { it.isNotEmpty() }
                        ?.let { "[$it]" }
                        ?: "[#${indexById[tok.sourceLineId] ?: "?"}]"
                    is ExprToken.Operator -> tok.symbol.toString()
                    is ExprToken.OpenParen -> "("
                    is ExprToken.CloseParen -> ")"
                    is ExprToken.Percent -> "%"
                }
            }
            val labelPart = if (line.label.isNotBlank()) "${line.label}: " else ""
            val eqSign = if (line.wasRounded) "≈" else "="
            val resultPart = when {
                line.isEvaluated -> " $eqSign ${line.formattedResult}"
                line.hasUpstreamError -> " → Upstream error"
                line.error != com.example.domain.CalculationError.NONE -> " → Error"
                else -> ""
            }
            "#${idx + 1} $labelPart$expr$resultPart".trim()
        }.joinToString("\n")
        return header + body
    }

    private fun schedulePersist() {
        persistJob?.cancel()
        persistJob = viewModelScope.launch {
            delay(PERSIST_DEBOUNCE_MS)
            persistSnapshotNow()
        }
    }

    fun flushPendingPersist() {
        persistJob?.cancel()
        val snapshotSheet = currentSheetSnapshot() ?: return
        viewModelScope.launch { chainsRepository.saveSheet(snapshotSheet) }
    }

    private suspend fun persistSnapshotNow() {
        val snapshotSheet = currentSheetSnapshot() ?: return
        chainsRepository.saveSheet(snapshotSheet)
    }

    private fun currentSheetSnapshot(): ChainSheet? {
        val id = activeSheetId ?: return null
        return ChainSheet(
            id = id,
            title = activeSheetTitle.ifBlank { starterTitle },
            createdAtMillis = activeSheetCreatedAt.takeIf { it > 0L } ?: System.currentTimeMillis(),
            updatedAtMillis = System.currentTimeMillis(),
            lines = workingLines
        )
    }

    override fun onCleared() {
        persistJob?.cancel()
        super.onCleared()
    }

    private fun appendDigitToCanonical(raw: String, digit: Char): String {
        if (raw.length >= MAX_NUMBER_DIGITS) return raw
        if (raw == "0") return digit.toString()
        if (raw == "-0") return "-$digit"
        return raw + digit
    }

    private fun insertDigitIntoCanonical(raw: String, pos: Int, digit: Char): String {
        if (raw.length >= MAX_NUMBER_DIGITS) return raw
        val prefix = raw.substring(0, pos)
        val suffix = raw.substring(pos)
        if (prefix == "0") return digit.toString() + suffix
        if (prefix == "-0") return "-$digit$suffix"
        return prefix + digit + suffix
    }

    class Factory(
        private val starterTitle: String = "Quick Example",
        private val starterBaseLabel: String = "Base cost",
        private val starterTotalLabel: String = "Plus extra",
        private val newSheetTitlePrefix: String = "Sheet"
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
            val app = checkNotNull(extras[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
            val container = AppContainer.getInstance(app)
            return ChainsViewModel(
                chainsRepository = container.chainsRepository,
                settingsRepository = container.settingsRepository,
                starterTitle = starterTitle,
                starterBaseLabel = starterBaseLabel,
                starterTotalLabel = starterTotalLabel,
                newSheetTitlePrefix = newSheetTitlePrefix
            ) as T
        }
    }

    private companion object {
        const val MAX_UNDO_STEPS = 50
        const val UNDO_COALESCE_WINDOW_MS = 750L
        const val PERSIST_DEBOUNCE_MS = 250L
        const val MAX_NUMBER_DIGITS = 24
    }
}
