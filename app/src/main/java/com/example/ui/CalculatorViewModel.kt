package com.example.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.example.data.AppContainer
import com.example.data.HistoryRepository
import com.example.data.SettingsRepository
import com.example.domain.AppSettings
import com.example.domain.CalculationError
import com.example.domain.CalculationResult
import com.example.domain.CalculatorEngine
import com.example.domain.DecimalPrecision
import com.example.domain.HistoryAutoDelete
import com.example.domain.HistoryEntry
import com.example.domain.NumberFormatter
import com.example.domain.OneHandedSide
import com.example.domain.RepeatedOperation
import com.example.domain.SecondaryKeyAction
import com.example.domain.SeparatorStyle
import com.example.domain.ThemeMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Single ViewModel coordinating calculation logic, memory register,
 * Room history persistence, DataStore preferences, and process-death recovery.
 */
class CalculatorViewModel(
    private val engine: CalculatorEngine,
    private val historyRepository: HistoryRepository,
    private val settingsRepository: SettingsRepository,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    companion object {
        private const val KEY_EXPRESSION = "saved_expression"
        private const val KEY_RESULT_DISPLAYED = "saved_result_displayed"
        private const val KEY_LAST_RESULT_CANONICAL = "saved_last_result_canonical"
        private const val KEY_ERROR = "saved_error"
        private const val KEY_REPEAT_OP = "saved_repeat_op"
        private const val KEY_REPEAT_OPERAND = "saved_repeat_operand"
        private const val KEY_REPEAT_IS_PERCENT = "saved_repeat_is_percent"
        private const val KEY_ONE_HANDED_MODE = "saved_one_handed_mode"
        private val MEMORY_MATH_CONTEXT = MathContext(34, RoundingMode.HALF_UP)
    }

    private var currentExpression: String = savedStateHandle.get<String>(KEY_EXPRESSION).orEmpty()
    private var selectionStart: Int = currentExpression.length
    private var selectionEnd: Int = currentExpression.length
    private var isResultDisplayed: Boolean = savedStateHandle.get<Boolean>(KEY_RESULT_DISPLAYED) ?: false
    private var lastResultCanonical: String = savedStateHandle.get<String>(KEY_LAST_RESULT_CANONICAL).orEmpty()
    private var lastResultExact: BigDecimal? = null
    private var currentError: CalculationError = restoreSavedError()
    private var lastRepeatedOp: RepeatedOperation? = restoreSavedRepeatedOp()
    private var isOneHandedMode: Boolean = savedStateHandle.get<Boolean>(KEY_ONE_HANDED_MODE) ?: false
    private var memoryValue: BigDecimal = BigDecimal.ZERO
    private val cachedTheme = settingsRepository.readCachedThemeSettings()
    private var currentSettings: AppSettings = AppSettings(
        themeMode = cachedTheme.themeMode,
        dynamicColor = cachedTheme.dynamicColor
    )
    private var lastPrunedPolicy: HistoryAutoDelete? = null
    private var rawHistoryEntries: List<HistoryEntry> = emptyList()
    private var hasModifiedSession = false
    private var hasModifiedMemory = false

    private var saveSessionJob: Job? = null
    private var saveMemoryJob: Job? = null
    private val pendingSettingsJobs = mutableMapOf<String, Job>()
    private var pendingThemeMode: ThemeMode? = null
    private var pendingDynamicColor: Boolean? = null
    private var pendingHapticsEnabled: Boolean? = null
    private var pendingSoundEnabled: Boolean? = null
    private var pendingDecimalPrecision: DecimalPrecision? = null
    private var pendingSeparatorStyle: SeparatorStyle? = null
    private var pendingKeepScreenOn: Boolean? = null
    private var pendingHistoryEnabled: Boolean? = null
    private var pendingHistoryAutoDelete: HistoryAutoDelete? = null
    private var pendingOneHandedSide: OneHandedSide? = null
    private var pendingOneHandedScale: Float? = null
    private var pendingSecondaryKeyAction: SecondaryKeyAction? = null
    private var pendingUseVectorKeycapGlyphs: Boolean? = null
    private var pendingSeparateDecimalKey: Boolean? = null
    private var pendingMemoryPulseEnabled: Boolean? = null
    private var pendingOnboardingCompleted: Boolean? = null
    private var pendingOneHandedTipSeen: Boolean? = null
    private var memoryPulseCount: Int = 0

    private var effectiveLocale: Locale = Locale.getDefault()
    private var cachedHistorySource: List<HistoryEntry>? = null
    private var cachedNextMidnightMillis: Long = 0L
    private var cachedZoneId: ZoneId? = null
    private var cachedHistoryLocale: Locale? = null
    private var cachedHistoryGroups: List<HistoryGroup> = emptyList()
    private var cachedFormatterLocale: Locale? = null
    private var cachedDateFormatter: DateTimeFormatter? = null

    private val _uiState = MutableStateFlow(CalculatorUiState(settings = currentSettings))
    val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

    private val _feedback = MutableSharedFlow<CalculatorFeedback>(extraBufferCapacity = 8)
    val feedback: SharedFlow<CalculatorFeedback> = _feedback.asSharedFlow()

    init {
        if (currentExpression.isNotEmpty() || lastResultCanonical.isNotEmpty() || currentError != CalculationError.NONE || isOneHandedMode) {
            emitState()
        }
        observeSettings()
        observeHistory()
        restorePersistedSession()
    }

    private fun restoreSavedError(): CalculationError {
        val raw = savedStateHandle.get<String>(KEY_ERROR) ?: return CalculationError.NONE
        return CalculationError.entries.firstOrNull { it.name == raw } ?: CalculationError.NONE
    }

    private fun restoreSavedRepeatedOp(): RepeatedOperation? {
        val opStr = savedStateHandle.get<String>(KEY_REPEAT_OP) ?: return null
        val opChar = opStr.firstOrNull() ?: return null
        val operandStr = savedStateHandle.get<String>(KEY_REPEAT_OPERAND) ?: return null
        val operand = parseBigDecimalSafe(operandStr) ?: return null
        val isPercent = savedStateHandle.get<Boolean>(KEY_REPEAT_IS_PERCENT) ?: false
        return RepeatedOperation(operator = opChar, operand = operand, isPercent = isPercent)
    }

    private fun saveRepeatedOpState(op: RepeatedOperation?) {
        lastRepeatedOp = op
        if (op == null) {
            savedStateHandle.remove<String>(KEY_REPEAT_OP)
            savedStateHandle.remove<String>(KEY_REPEAT_OPERAND)
            savedStateHandle.remove<Boolean>(KEY_REPEAT_IS_PERCENT)
        } else {
            savedStateHandle[KEY_REPEAT_OP] = op.operator.toString()
            savedStateHandle[KEY_REPEAT_OPERAND] = op.operand.toString()
            savedStateHandle[KEY_REPEAT_IS_PERCENT] = op.isPercent
        }
    }

    private fun saveErrorState(error: CalculationError) {
        currentError = error
        savedStateHandle[KEY_ERROR] = error.name
    }

    private fun observeSettings() {
        viewModelScope.launch {
            settingsRepository.settingsFlow.collect { settings ->
                currentSettings = mergeIncomingSettings(settings)
                if (currentSettings.historyAutoDelete != lastPrunedPolicy) {
                    lastPrunedPolicy = currentSettings.historyAutoDelete
                    currentSettings.historyAutoDelete.days?.let { days ->
                        historyRepository.pruneOlderThanDays(days)
                    }
                }
                emitState(overrideError = currentError.takeIf { it != CalculationError.NONE }, isSettingsLoaded = true)
            }
        }
    }

    private fun observeHistory() {
        viewModelScope.launch {
            historyRepository.historyFlow.collect { entries ->
                rawHistoryEntries = entries
                val grouped = getCachedHistoryGroups(entries)
                _uiState.update { it.copy(historyGroups = grouped) }
            }
        }
    }

    private fun restorePersistedSession() {
        viewModelScope.launch {
            val persisted = settingsRepository.persistedStateFlow.first()
            if (!hasModifiedMemory) {
                memoryValue = persisted.memoryValue
            }
            if (!hasModifiedSession && currentExpression.isEmpty() && lastResultCanonical.isEmpty() && currentError == CalculationError.NONE) {
                currentExpression = persisted.expression
                selectionStart = currentExpression.length
                selectionEnd = currentExpression.length
                isResultDisplayed = persisted.isResultDisplayed
                lastResultCanonical = persisted.lastResultCanonical
            }
            emitState(overrideError = currentError.takeIf { it != CalculationError.NONE })
        }
    }

    /**
     * Synchronizes formatting and paste-sanitization locale with the active UI configuration
     * (supporting Android 13+ per-app languages and runtime locale changes).
     */
    fun updateLocale(locale: Locale) {
        if (effectiveLocale == locale) return
        effectiveLocale = locale
        emitState(overrideError = currentError.takeIf { it != CalculationError.NONE })
    }

    /**
     * Single entry point for all user actions from Compose UI.
     */
    fun onAction(action: CalculatorAction) {
        when (action) {
            is CalculatorAction.Digit -> handleDigit(action.digit)
            CalculatorAction.DoubleZero -> handleDoubleZero()
            CalculatorAction.Decimal -> handleDecimal()
            CalculatorAction.Parenthesis -> handleParenthesis()
            CalculatorAction.ToggleSign -> handleToggleSign()
            is CalculatorAction.Operator -> handleOperator(action.symbol)
            CalculatorAction.Percent -> handlePercent()
            CalculatorAction.Backspace -> handleBackspace()
            CalculatorAction.ClearAll -> handleClearAll()
            CalculatorAction.Equals -> handleEquals()
            CalculatorAction.MemoryClear -> handleMemoryClear()
            CalculatorAction.MemoryAdd -> handleMemoryDelta(isAdd = true)
            CalculatorAction.MemorySubtract -> handleMemoryDelta(isAdd = false)
            CalculatorAction.MemoryRecall -> handleMemoryRecall()
            is CalculatorAction.PasteText -> handlePaste(action.rawText)
            is CalculatorAction.SetExpressionSelection -> handleSetSelection(action.start, action.end)
            is CalculatorAction.LoadHistoryEntry -> handleLoadHistoryEntry(action.entry)
            is CalculatorAction.DeleteHistoryEntry -> handleDeleteHistoryEntry(action.entry)
            is CalculatorAction.UndoDeleteHistoryEntry -> handleUndoDeleteHistoryEntry(action.entry)
            CalculatorAction.ClearAllHistory -> handleClearAllHistory()
            is CalculatorAction.SetThemeMode -> setThemeMode(action.mode)
            is CalculatorAction.SetDynamicColor -> setDynamicColor(action.enabled)
            is CalculatorAction.SetHapticsEnabled -> setHapticsEnabled(action.enabled)
            is CalculatorAction.SetSoundEnabled -> setSoundEnabled(action.enabled)
            is CalculatorAction.SetDecimalPrecision -> setDecimalPrecision(action.precision)
            is CalculatorAction.SetSeparatorStyle -> setSeparatorStyle(action.style)
            is CalculatorAction.SetKeepScreenOn -> setKeepScreenOn(action.enabled)
            is CalculatorAction.SetHistoryEnabled -> setHistoryEnabled(action.enabled)
            is CalculatorAction.SetHistoryAutoDelete -> setHistoryAutoDelete(action.policy)
            CalculatorAction.ToggleOneHandedMode -> setOneHandedMode(!isOneHandedMode)
            is CalculatorAction.SetOneHandedMode -> setOneHandedMode(action.enabled)
            CalculatorAction.ToggleOneHandedSide -> {
                val next = if (currentSettings.oneHandedSide == OneHandedSide.RIGHT) {
                    OneHandedSide.LEFT
                } else {
                    OneHandedSide.RIGHT
                }
                setOneHandedSide(next)
            }
            is CalculatorAction.SetOneHandedSide -> setOneHandedSide(action.side)
            is CalculatorAction.SetOneHandedScale -> setOneHandedScale(action.scale)
            is CalculatorAction.SetSecondaryKeyAction -> setSecondaryKeyAction(action.action)
            is CalculatorAction.SetUseVectorKeycapGlyphs -> setUseVectorKeycapGlyphs(action.enabled)
            is CalculatorAction.SetSeparateDecimalKey -> setSeparateDecimalKey(action.enabled)
            is CalculatorAction.SetMemoryPulseEnabled -> setMemoryPulseEnabled(action.enabled)
            is CalculatorAction.SetOnboardingCompleted -> setOnboardingCompleted(action.completed)
            is CalculatorAction.SetOneHandedTipSeen -> setOneHandedTipSeen(action.seen)
            is CalculatorAction.LoadSampleExpression -> handleLoadSampleExpression(action.expression)
        }
    }

    private fun launchSettingsWrite(key: String, block: suspend () -> Unit) {
        pendingSettingsJobs[key]?.cancel()
        pendingSettingsJobs[key] = viewModelScope.launch {
            block()
        }
    }

    private fun mergeIncomingSettings(incoming: AppSettings): AppSettings {
        var merged = incoming
        pendingThemeMode?.let { target ->
            if (incoming.themeMode == target) {
                pendingThemeMode = null
            } else {
                merged = merged.copy(themeMode = target)
            }
        }
        pendingDynamicColor?.let { target ->
            if (incoming.dynamicColor == target) {
                pendingDynamicColor = null
            } else {
                merged = merged.copy(dynamicColor = target)
            }
        }
        pendingHapticsEnabled?.let { target ->
            if (incoming.hapticsEnabled == target) {
                pendingHapticsEnabled = null
            } else {
                merged = merged.copy(hapticsEnabled = target)
            }
        }
        pendingSoundEnabled?.let { target ->
            if (incoming.soundEnabled == target) {
                pendingSoundEnabled = null
            } else {
                merged = merged.copy(soundEnabled = target)
            }
        }
        pendingDecimalPrecision?.let { target ->
            if (incoming.decimalPrecision == target) {
                pendingDecimalPrecision = null
            } else {
                merged = merged.copy(decimalPrecision = target)
            }
        }
        pendingSeparatorStyle?.let { target ->
            if (incoming.separatorStyle == target) {
                pendingSeparatorStyle = null
            } else {
                merged = merged.copy(separatorStyle = target)
            }
        }
        pendingKeepScreenOn?.let { target ->
            if (incoming.keepScreenOn == target) {
                pendingKeepScreenOn = null
            } else {
                merged = merged.copy(keepScreenOn = target)
            }
        }
        pendingHistoryEnabled?.let { target ->
            if (incoming.historyEnabled == target) {
                pendingHistoryEnabled = null
            } else {
                merged = merged.copy(historyEnabled = target)
            }
        }
        pendingHistoryAutoDelete?.let { target ->
            if (incoming.historyAutoDelete == target) {
                pendingHistoryAutoDelete = null
            } else {
                merged = merged.copy(historyAutoDelete = target)
            }
        }
        pendingOneHandedSide?.let { target ->
            if (incoming.oneHandedSide == target) {
                pendingOneHandedSide = null
            } else {
                merged = merged.copy(oneHandedSide = target)
            }
        }
        pendingOneHandedScale?.let { target ->
            if (kotlin.math.abs(incoming.oneHandedScale - target) < 0.0005f) {
                pendingOneHandedScale = null
            } else {
                merged = merged.copy(oneHandedScale = target)
            }
        }
        pendingSecondaryKeyAction?.let { target ->
            if (incoming.secondaryKeyAction == target) {
                pendingSecondaryKeyAction = null
            } else {
                merged = merged.copy(secondaryKeyAction = target)
            }
        }
        pendingUseVectorKeycapGlyphs?.let { target ->
            if (incoming.useVectorKeycapGlyphs == target) {
                pendingUseVectorKeycapGlyphs = null
            } else {
                merged = merged.copy(useVectorKeycapGlyphs = target)
            }
        }
        pendingSeparateDecimalKey?.let { target ->
            if (incoming.separateDecimalKey == target) {
                pendingSeparateDecimalKey = null
            } else {
                merged = merged.copy(separateDecimalKey = target)
            }
        }
        pendingMemoryPulseEnabled?.let { target ->
            if (incoming.memoryPulseEnabled == target) {
                pendingMemoryPulseEnabled = null
            } else {
                merged = merged.copy(memoryPulseEnabled = target)
            }
        }
        pendingOnboardingCompleted?.let { target ->
            if (incoming.hasCompletedOnboarding == target) {
                pendingOnboardingCompleted = null
            } else {
                merged = merged.copy(hasCompletedOnboarding = target)
            }
        }
        pendingOneHandedTipSeen?.let { target ->
            if (incoming.hasSeenOneHandedTip == target) {
                pendingOneHandedTipSeen = null
            } else {
                merged = merged.copy(hasSeenOneHandedTip = target)
            }
        }
        return merged
    }

    private fun setThemeMode(mode: ThemeMode) {
        pendingThemeMode = mode
        currentSettings = currentSettings.copy(themeMode = mode)
        _uiState.update { it.copy(settings = currentSettings) }
        launchSettingsWrite("theme_mode") { settingsRepository.setThemeMode(mode) }
    }

    private fun setDynamicColor(enabled: Boolean) {
        pendingDynamicColor = enabled
        currentSettings = currentSettings.copy(dynamicColor = enabled)
        _uiState.update { it.copy(settings = currentSettings) }
        launchSettingsWrite("dynamic_color") { settingsRepository.setDynamicColor(enabled) }
    }

    private fun setHapticsEnabled(enabled: Boolean) {
        pendingHapticsEnabled = enabled
        currentSettings = currentSettings.copy(hapticsEnabled = enabled)
        _uiState.update { it.copy(settings = currentSettings) }
        launchSettingsWrite("haptics_enabled") { settingsRepository.setHapticsEnabled(enabled) }
    }

    private fun setSoundEnabled(enabled: Boolean) {
        pendingSoundEnabled = enabled
        currentSettings = currentSettings.copy(soundEnabled = enabled)
        _uiState.update { it.copy(settings = currentSettings) }
        launchSettingsWrite("sound_enabled") { settingsRepository.setSoundEnabled(enabled) }
    }

    private fun setDecimalPrecision(precision: DecimalPrecision) {
        pendingDecimalPrecision = precision
        currentSettings = currentSettings.copy(decimalPrecision = precision)
        emitState(overrideError = currentError.takeIf { it != CalculationError.NONE })
        launchSettingsWrite("decimal_precision") { settingsRepository.setDecimalPrecision(precision) }
    }

    private fun setSeparatorStyle(style: SeparatorStyle) {
        pendingSeparatorStyle = style
        currentSettings = currentSettings.copy(separatorStyle = style)
        emitState(overrideError = currentError.takeIf { it != CalculationError.NONE })
        launchSettingsWrite("separator_style") { settingsRepository.setSeparatorStyle(style) }
    }

    private fun setKeepScreenOn(enabled: Boolean) {
        pendingKeepScreenOn = enabled
        currentSettings = currentSettings.copy(keepScreenOn = enabled)
        _uiState.update { it.copy(settings = currentSettings) }
        launchSettingsWrite("keep_screen_on") { settingsRepository.setKeepScreenOn(enabled) }
    }

    private fun setHistoryEnabled(enabled: Boolean) {
        pendingHistoryEnabled = enabled
        currentSettings = currentSettings.copy(historyEnabled = enabled)
        _uiState.update { it.copy(settings = currentSettings) }
        launchSettingsWrite("history_enabled") { settingsRepository.setHistoryEnabled(enabled) }
    }

    private fun setHistoryAutoDelete(policy: HistoryAutoDelete) {
        pendingHistoryAutoDelete = policy
        lastPrunedPolicy = policy
        currentSettings = currentSettings.copy(historyAutoDelete = policy)
        _uiState.update { it.copy(settings = currentSettings) }
        launchSettingsWrite("history_auto_delete") {
            settingsRepository.setHistoryAutoDelete(policy)
            policy.days?.let { days -> historyRepository.pruneOlderThanDays(days) }
        }
    }

    private fun setOnboardingCompleted(completed: Boolean) {
        pendingOnboardingCompleted = completed
        currentSettings = currentSettings.copy(hasCompletedOnboarding = completed)
        _uiState.update { it.copy(settings = currentSettings) }
        launchSettingsWrite("onboarding_completed") { settingsRepository.setOnboardingCompleted(completed) }
    }

    private fun setOneHandedTipSeen(seen: Boolean) {
        pendingOneHandedTipSeen = seen
        currentSettings = currentSettings.copy(hasSeenOneHandedTip = seen)
        _uiState.update { it.copy(settings = currentSettings) }
        launchSettingsWrite("one_handed_tip_seen") { settingsRepository.setOneHandedTipSeen(seen) }
    }

    private fun handleLoadSampleExpression(expression: String) {
        if (currentExpression.isNotEmpty() || isResultDisplayed) return
        hasModifiedSession = true
        saveErrorState(CalculationError.NONE)
        currentExpression = engine.normalizeInput(expression).take(CalculatorEngine.MAX_EXPRESSION_LENGTH)
        setCursorEnd()
        isResultDisplayed = false
        lastResultCanonical = ""
        lastResultExact = null
        saveRepeatedOpState(null)
        persistAndEmit()
    }

    private fun setOneHandedSide(side: OneHandedSide) {
        pendingOneHandedSide = side
        currentSettings = currentSettings.copy(oneHandedSide = side)
        _uiState.update { it.copy(settings = currentSettings) }
        launchSettingsWrite("one_handed_side") { settingsRepository.setOneHandedSide(side) }
    }

    private fun setOneHandedScale(scale: Float) {
        val clamped = AppSettings.clampOneHandedScale(scale)
        pendingOneHandedScale = clamped
        currentSettings = currentSettings.copy(oneHandedScale = clamped)
        _uiState.update { it.copy(settings = currentSettings) }
        launchSettingsWrite("one_handed_scale") { settingsRepository.setOneHandedScale(clamped) }
    }

    private fun setSecondaryKeyAction(action: SecondaryKeyAction) {
        pendingSecondaryKeyAction = action
        currentSettings = currentSettings.copy(secondaryKeyAction = action)
        _uiState.update { it.copy(settings = currentSettings) }
        launchSettingsWrite("secondary_key_action") { settingsRepository.setSecondaryKeyAction(action) }
    }

    private fun setUseVectorKeycapGlyphs(enabled: Boolean) {
        pendingUseVectorKeycapGlyphs = enabled
        currentSettings = currentSettings.copy(useVectorKeycapGlyphs = enabled)
        _uiState.update { it.copy(settings = currentSettings) }
        launchSettingsWrite("use_vector_keycap_glyphs") { settingsRepository.setUseVectorKeycapGlyphs(enabled) }
    }

    private fun setSeparateDecimalKey(enabled: Boolean) {
        pendingSeparateDecimalKey = enabled
        currentSettings = currentSettings.copy(separateDecimalKey = enabled)
        _uiState.update { it.copy(settings = currentSettings) }
        launchSettingsWrite("separate_decimal_key") { settingsRepository.setSeparateDecimalKey(enabled) }
    }

    private fun setMemoryPulseEnabled(enabled: Boolean) {
        pendingMemoryPulseEnabled = enabled
        currentSettings = currentSettings.copy(memoryPulseEnabled = enabled)
        _uiState.update { it.copy(settings = currentSettings) }
        launchSettingsWrite("memory_pulse_enabled") { settingsRepository.setMemoryPulseEnabled(enabled) }
    }

    private fun setOneHandedMode(enabled: Boolean) {
        if (isOneHandedMode == enabled) return
        isOneHandedMode = enabled
        savedStateHandle[KEY_ONE_HANDED_MODE] = enabled
        _uiState.update { it.copy(isOneHandedMode = enabled) }
    }

    private fun setCursor(pos: Int) {
        val clamped = pos.coerceIn(0, currentExpression.length)
        selectionStart = clamped
        selectionEnd = clamped
    }

    private fun setCursorEnd() {
        val end = currentExpression.length
        selectionStart = end
        selectionEnd = end
    }

    private fun handleSetSelection(start: Int, end: Int) {
        val clampedStart = start.coerceIn(0, currentExpression.length)
        val clampedEnd = end.coerceIn(0, currentExpression.length)
        if (selectionStart == clampedStart && selectionEnd == clampedEnd) return
        selectionStart = clampedStart
        selectionEnd = clampedEnd
        _uiState.update {
            it.copy(
                expressionSelectionStart = clampedStart,
                expressionSelectionEnd = clampedEnd
            )
        }
    }

    private fun handleDigit(digit: Char) {
        val hadError = currentError != CalculationError.NONE
        hasModifiedSession = true
        saveErrorState(CalculationError.NONE)
        if (isResultDisplayed) {
            currentExpression = digit.toString()
            setCursorEnd()
            isResultDisplayed = false
            lastResultCanonical = ""
            lastResultExact = null
            saveRepeatedOpState(null)
            persistAndEmit()
        } else {
            val edit = engine.insertDigitAt(currentExpression, selectionStart, selectionEnd, digit)
            if (edit.expression != currentExpression || edit.cursor != selectionStart || selectionStart != selectionEnd || hadError) {
                currentExpression = edit.expression
                setCursor(edit.cursor)
                persistAndEmit()
            }
        }
    }

    private fun handleDoubleZero() {
        val hadError = currentError != CalculationError.NONE
        hasModifiedSession = true
        saveErrorState(CalculationError.NONE)
        if (isResultDisplayed) {
            currentExpression = "0"
            setCursorEnd()
            isResultDisplayed = false
            lastResultCanonical = ""
            lastResultExact = null
            saveRepeatedOpState(null)
            persistAndEmit()
        } else {
            val edit = engine.insertDoubleZeroAt(currentExpression, selectionStart, selectionEnd)
            if (edit.expression != currentExpression || edit.cursor != selectionStart || selectionStart != selectionEnd || hadError) {
                currentExpression = edit.expression
                setCursor(edit.cursor)
                persistAndEmit()
            }
        }
    }

    private fun handleDecimal() {
        val hadError = currentError != CalculationError.NONE
        hasModifiedSession = true
        saveErrorState(CalculationError.NONE)
        if (isResultDisplayed) {
            currentExpression = "0."
            setCursorEnd()
            isResultDisplayed = false
            lastResultCanonical = ""
            lastResultExact = null
            saveRepeatedOpState(null)
            persistAndEmit()
        } else {
            val edit = engine.insertDecimalAt(currentExpression, selectionStart, selectionEnd)
            if (edit.expression != currentExpression || edit.cursor != selectionStart || selectionStart != selectionEnd || hadError) {
                currentExpression = edit.expression
                setCursor(edit.cursor)
                persistAndEmit()
            }
        }
    }

    private fun handleParenthesis() {
        val hadError = currentError != CalculationError.NONE
        hasModifiedSession = true
        saveErrorState(CalculationError.NONE)
        if (isResultDisplayed) {
            currentExpression = "${NumberFormatter.CHAR_OPEN_PAREN}"
            setCursorEnd()
            isResultDisplayed = false
            lastResultCanonical = ""
            lastResultExact = null
            saveRepeatedOpState(null)
            persistAndEmit()
        } else {
            val edit = engine.insertParenthesisAt(currentExpression, selectionStart, selectionEnd)
            if (edit.expression != currentExpression || edit.cursor != selectionStart || selectionStart != selectionEnd || hadError) {
                currentExpression = edit.expression
                setCursor(edit.cursor)
                persistAndEmit()
            }
        }
    }

    private fun handleToggleSign() {
        val hadError = currentError != CalculationError.NONE
        if (!hadError && isResultDisplayed) {
            val currentVal = lastResultExact ?: parseBigDecimalSafe(lastResultCanonical) ?: return
            hasModifiedSession = true
            saveErrorState(CalculationError.NONE)
            val negated = NumberFormatter.normalizeZero(currentVal.negate())
            val canonical = NumberFormatter.toCanonicalString(negated)
            currentExpression = if (canonical.startsWith('-')) {
                "${NumberFormatter.CHAR_MINUS}${canonical.drop(1)}"
            } else {
                canonical
            }
            setCursorEnd()
            isResultDisplayed = false
            lastResultCanonical = ""
            lastResultExact = null
            saveRepeatedOpState(null)
            persistAndEmit()
            return
        }
        hasModifiedSession = true
        saveErrorState(CalculationError.NONE)
        if (hadError) {
            currentExpression = "${NumberFormatter.CHAR_MINUS}"
            setCursorEnd()
            isResultDisplayed = false
            lastResultCanonical = ""
            lastResultExact = null
            saveRepeatedOpState(null)
            persistAndEmit()
            return
        }
        val edit = engine.toggleSignAt(currentExpression, selectionStart, selectionEnd)
        if (edit.expression != currentExpression || edit.cursor != selectionStart || selectionStart != selectionEnd) {
            currentExpression = edit.expression
            setCursor(edit.cursor)
            persistAndEmit()
        }
    }

    private fun handleOperator(symbol: Char) {
        val hadError = currentError != CalculationError.NONE
        hasModifiedSession = true
        saveErrorState(CalculationError.NONE)
        if (isResultDisplayed) {
            val base = lastResultCanonical.ifEmpty { currentExpression }
            currentExpression = engine.appendOperator(base, symbol)
            setCursorEnd()
            isResultDisplayed = false
            lastResultCanonical = ""
            lastResultExact = null
            saveRepeatedOpState(null)
            persistAndEmit()
        } else {
            val edit = engine.insertOperatorAt(currentExpression, selectionStart, selectionEnd, symbol)
            if (edit.expression != currentExpression || edit.cursor != selectionStart || selectionStart != selectionEnd || hadError) {
                currentExpression = edit.expression
                setCursor(edit.cursor)
                persistAndEmit()
            }
        }
    }

    private fun handlePercent() {
        val hadError = currentError != CalculationError.NONE
        hasModifiedSession = true
        saveErrorState(CalculationError.NONE)
        if (isResultDisplayed) {
            val base = lastResultCanonical.ifEmpty { currentExpression }
            currentExpression = engine.appendPercent(base)
            setCursorEnd()
            isResultDisplayed = false
            lastResultCanonical = ""
            lastResultExact = null
            saveRepeatedOpState(null)
            persistAndEmit()
        } else {
            val edit = engine.insertPercentAt(currentExpression, selectionStart, selectionEnd)
            if (edit.expression != currentExpression || edit.cursor != selectionStart || selectionStart != selectionEnd || hadError) {
                currentExpression = edit.expression
                setCursor(edit.cursor)
                persistAndEmit()
            }
        }
    }

    private fun handleBackspace() {
        if (currentExpression.isEmpty() && !isResultDisplayed && currentError == CalculationError.NONE) return
        hasModifiedSession = true
        saveErrorState(CalculationError.NONE)
        if (isResultDisplayed) {
            val base = lastResultCanonical.ifEmpty { currentExpression }
            currentExpression = engine.backspace(base)
            setCursorEnd()
            isResultDisplayed = false
            lastResultCanonical = ""
            lastResultExact = null
            saveRepeatedOpState(null)
        } else {
            val edit = engine.backspaceAt(currentExpression, selectionStart, selectionEnd)
            currentExpression = edit.expression
            setCursor(edit.cursor)
        }
        persistAndEmit()
    }

    private fun handleClearAll() {
        hasModifiedSession = true
        if (currentExpression.isEmpty() && lastResultCanonical.isEmpty() && !isResultDisplayed && currentError == CalculationError.NONE) return
        saveErrorState(CalculationError.NONE)
        currentExpression = ""
        setCursorEnd()
        isResultDisplayed = false
        lastResultCanonical = ""
        lastResultExact = null
        saveRepeatedOpState(null)
        persistAndEmit()
    }

    private fun handleEquals() {
        if (currentExpression.isEmpty() && lastResultCanonical.isEmpty()) return
        hasModifiedSession = true

        // Smart repeated "=": repeat last binary operation using full internal precision
        val repeated = lastRepeatedOp
        if (isResultDisplayed && repeated != null && lastResultCanonical.isNotEmpty()) {
            val currentVal = lastResultExact ?: parseBigDecimalSafe(lastResultCanonical) ?: return
            when (val res = engine.applyRepeatedOperation(currentVal, repeated)) {
                is CalculationResult.Success -> {
                    val repeatExprCanonical = buildString {
                        append(NumberFormatter.toCanonicalString(currentVal))
                        append(repeated.operator)
                        append(
                            if (repeated.isPercent) {
                                "${NumberFormatter.toCanonicalString(repeated.operand.multiply(BigDecimal("100")))}%"
                            } else {
                                NumberFormatter.toCanonicalString(repeated.operand)
                            }
                        )
                    }
                    val formattedResult = formatResultValue(res.value)
                    currentExpression = repeatExprCanonical
                    setCursorEnd()
                    lastResultExact = res.value
                    lastResultCanonical = NumberFormatter.toCanonicalString(res.value)
                    isResultDisplayed = true
                    saveErrorState(CalculationError.NONE)
                    saveHistoryIfEnabled(repeatExprCanonical, formattedResult)
                    persistAndEmit()
                }
                is CalculationResult.Error -> {
                    saveRepeatedOpState(null)
                    isResultDisplayed = true
                    lastResultCanonical = ""
                    lastResultExact = null
                    saveErrorState(res.error)
                    persistAndEmit(overrideError = res.error)
                }
                CalculationResult.Empty -> Unit
            }
            return
        }

        // Standard evaluation
        val evalExpr = engine.autoCloseParentheses(currentExpression)
        when (val result = engine.evaluate(evalExpr)) {
            is CalculationResult.Success -> {
                saveRepeatedOpState(engine.extractRepeatedOperation(evalExpr))
                val formattedResult = formatResultValue(result.value)
                currentExpression = evalExpr
                setCursorEnd()
                lastResultExact = result.value
                lastResultCanonical = NumberFormatter.toCanonicalString(result.value)
                isResultDisplayed = true
                saveErrorState(CalculationError.NONE)
                if (engine.shouldShowLivePreview(evalExpr)) {
                    saveHistoryIfEnabled(evalExpr, formattedResult)
                }
                persistAndEmit()
            }
            is CalculationResult.Error -> {
                isResultDisplayed = false
                lastResultCanonical = ""
                lastResultExact = null
                saveRepeatedOpState(null)
                saveErrorState(result.error)
                persistAndEmit(overrideError = result.error)
            }
            CalculationResult.Empty -> Unit
        }
    }

    private fun handleMemoryClear() {
        hasModifiedMemory = true
        memoryValue = BigDecimal.ZERO
        persistMemory(BigDecimal.ZERO)
        emitState(overrideError = currentError.takeIf { it != CalculationError.NONE })
    }

    private fun handleMemoryDelta(isAdd: Boolean) {
        if (currentError != CalculationError.NONE || _uiState.value.error != CalculationError.NONE) return
        val currentValue = currentEvaluatedValueOrNull() ?: return
        hasModifiedMemory = true
        memoryValue = try {
            val updated = if (isAdd) {
                memoryValue.add(currentValue, MEMORY_MATH_CONTEXT)
            } else {
                memoryValue.subtract(currentValue, MEMORY_MATH_CONTEXT)
            }
            NumberFormatter.normalizeZero(updated)
        } catch (_: ArithmeticException) {
            return
        }
        persistMemory(memoryValue)
        if (memoryValue.compareTo(BigDecimal.ZERO) != 0) {
            memoryPulseCount++
        }
        emitState(overrideError = currentError.takeIf { it != CalculationError.NONE })
    }

    private fun handleMemoryRecall() {
        if (memoryValue.compareTo(BigDecimal.ZERO) == 0) return
        hasModifiedSession = true
        val memCanonical = NumberFormatter.toCanonicalString(memoryValue)
        val isNegative = memCanonical.startsWith(NumberFormatter.CHAR_MINUS) || memCanonical.startsWith('-')
        val hasAnyError = currentError != CalculationError.NONE || _uiState.value.error != CalculationError.NONE
        if (isResultDisplayed || currentExpression.isEmpty() || hasAnyError) {
            currentExpression = memCanonical
            setCursorEnd()
            isResultDisplayed = false
            lastResultCanonical = ""
            lastResultExact = null
            saveRepeatedOpState(null)
            saveErrorState(CalculationError.NONE)
        } else {
            val lo = minOf(selectionStart, selectionEnd).coerceIn(0, currentExpression.length)
            val hi = maxOf(selectionStart, selectionEnd).coerceIn(0, currentExpression.length)
            if (lo < hi) {
                val base = currentExpression.removeRange(lo, hi)
                val prefix = base.substring(0, lo)
                val suffix = base.substring(lo)
                val prev = prefix.lastOrNull()
                val safeMem = when {
                    prev != null && engine.isBinaryOperator(prev) && isNegative &&
                        (prev == NumberFormatter.CHAR_MINUS || prev == NumberFormatter.CHAR_PLUS) -> "($memCanonical)"
                    prev == NumberFormatter.CHAR_PERCENT || prev == NumberFormatter.CHAR_CLOSE_PAREN -> "×$memCanonical"
                    else -> memCanonical
                }
                val candidate = "$prefix$safeMem$suffix"
                if (candidate.length <= CalculatorEngine.MAX_EXPRESSION_LENGTH) {
                    currentExpression = candidate
                    setCursor(prefix.length + safeMem.length)
                } else {
                    currentExpression = memCanonical
                    setCursorEnd()
                }
            } else if (lo < currentExpression.length) {
                val prefix = currentExpression.substring(0, lo)
                val suffix = currentExpression.substring(lo)
                val prev = prefix.lastOrNull()
                val safeMem = when {
                    prev != null && engine.isBinaryOperator(prev) && isNegative &&
                        (prev == NumberFormatter.CHAR_MINUS || prev == NumberFormatter.CHAR_PLUS) -> "($memCanonical)"
                    prev == NumberFormatter.CHAR_PERCENT || prev == NumberFormatter.CHAR_CLOSE_PAREN -> "×$memCanonical"
                    else -> memCanonical
                }
                val candidate = "$prefix$safeMem$suffix"
                if (candidate.length <= CalculatorEngine.MAX_EXPRESSION_LENGTH) {
                    currentExpression = candidate
                    setCursor(prefix.length + safeMem.length)
                } else {
                    currentExpression = memCanonical
                    setCursorEnd()
                }
            } else {
                val last = currentExpression.last()
                val candidate = when {
                    engine.isBinaryOperator(last) -> {
                        val safeMem = if (isNegative && (last == NumberFormatter.CHAR_MINUS || last == NumberFormatter.CHAR_PLUS)) {
                            "($memCanonical)"
                        } else {
                            memCanonical
                        }
                        currentExpression + safeMem
                    }
                    last == NumberFormatter.CHAR_PERCENT -> "$currentExpression×$memCanonical"
                    else -> memCanonical
                }
                currentExpression = if (candidate.length <= CalculatorEngine.MAX_EXPRESSION_LENGTH) candidate else memCanonical
                setCursorEnd()
            }
        }
        memoryPulseCount++
        persistAndEmit()
    }

    private fun handlePaste(rawText: String) {
        val sanitized = NumberFormatter.sanitizePasteInput(rawText, effectiveLocale)
        if (sanitized.isEmpty()) {
            _feedback.tryEmit(CalculatorFeedback.NothingToPaste)
            return
        }
        val hadError = currentError != CalculationError.NONE || _uiState.value.error != CalculationError.NONE
        hasModifiedSession = true
        saveErrorState(CalculationError.NONE)
        val normalizedPaste = engine.normalizeInput(sanitized)
        if (isResultDisplayed || currentExpression.isEmpty() || hadError) {
            currentExpression = normalizedPaste.take(CalculatorEngine.MAX_EXPRESSION_LENGTH)
            setCursorEnd()
            isResultDisplayed = false
            lastResultCanonical = ""
            lastResultExact = null
            saveRepeatedOpState(null)
        } else {
            val lo = minOf(selectionStart, selectionEnd).coerceIn(0, currentExpression.length)
            val hi = maxOf(selectionStart, selectionEnd).coerceIn(0, currentExpression.length)
            if (lo < hi || lo < currentExpression.length) {
                val base = currentExpression.removeRange(lo, hi)
                val prefix = base.substring(0, lo)
                val suffix = base.substring(lo)
                val mergedPrefix = mergePastedExpression(prefix, normalizedPaste)
                val combined = engine.normalizeInput("$mergedPrefix$suffix")
                    .take(CalculatorEngine.MAX_EXPRESSION_LENGTH)
                currentExpression = combined
                setCursor(mergedPrefix.length.coerceAtMost(combined.length))
            } else {
                val merged = mergePastedExpression(currentExpression, normalizedPaste)
                currentExpression = merged.take(CalculatorEngine.MAX_EXPRESSION_LENGTH)
                setCursorEnd()
            }
        }
        _feedback.tryEmit(CalculatorFeedback.Pasted)
        persistAndEmit()
    }

    private fun mergePastedExpression(existing: String, pasted: String): String {
        val base = if (existing == "0" && pasted.first().isDigit()) "" else existing
        if (base.isEmpty()) return pasted

        var safePasted = pasted
        val lastBase = base.last()
        // Avoid duplicating decimal point across the paste boundary (e.g. "1.2" + ".3")
        val trailingSegment = base.takeLastWhile { it.isDigit() || it == NumberFormatter.CHAR_DOT }
        if (trailingSegment.contains(NumberFormatter.CHAR_DOT) && safePasted.startsWith(NumberFormatter.CHAR_DOT)) {
            safePasted = safePasted.drop(1)
        }
        // Collapse operator if both existing end and pasted start are binary operators
        val combined = if (engine.isBinaryOperator(lastBase) && safePasted.isNotEmpty() && engine.isBinaryOperator(safePasted.first())) {
            engine.normalizeInput(base + safePasted)
        } else {
            base + safePasted
        }
        return engine.normalizeInput(combined)
    }

    private fun handleLoadHistoryEntry(entry: HistoryEntry) {
        hasModifiedSession = true
        saveErrorState(CalculationError.NONE)
        currentExpression = entry.expression.take(CalculatorEngine.MAX_EXPRESSION_LENGTH)
        setCursorEnd()
        isResultDisplayed = false
        lastResultCanonical = ""
        lastResultExact = null
        saveRepeatedOpState(null)
        persistAndEmit()
    }

    private fun handleDeleteHistoryEntry(entry: HistoryEntry) {
        viewModelScope.launch {
            historyRepository.deleteEntry(entry.id)
            _feedback.tryEmit(CalculatorFeedback.EntryDeleted(entry))
        }
    }

    private fun handleUndoDeleteHistoryEntry(entry: HistoryEntry) {
        viewModelScope.launch {
            historyRepository.restoreEntry(entry)
        }
    }

    private fun handleClearAllHistory() {
        if (rawHistoryEntries.isEmpty()) return
        viewModelScope.launch {
            historyRepository.clearAll()
            _feedback.tryEmit(CalculatorFeedback.HistoryCleared)
        }
    }

    private fun currentEvaluatedValueOrNull(): BigDecimal? {
        if (isResultDisplayed && lastResultCanonical.isNotEmpty()) {
            return lastResultExact ?: parseBigDecimalSafe(lastResultCanonical)
        }
        val eval = engine.evaluate(currentExpression)
        return (eval as? CalculationResult.Success)?.value
    }

    private fun parseBigDecimalSafe(raw: String): BigDecimal? {
        return try {
            BigDecimal(raw.replace(NumberFormatter.CHAR_MINUS, '-'))
        } catch (_: NumberFormatException) {
            null
        } catch (_: ArithmeticException) {
            null
        }
    }

    private fun saveHistoryIfEnabled(expression: String, formattedResult: String) {
        if (!currentSettings.historyEnabled) return
        viewModelScope.launch {
            historyRepository.addEntry(expression = expression, result = formattedResult)
        }
    }

    private fun persistMemory(value: BigDecimal) {
        saveMemoryJob?.cancel()
        saveMemoryJob = viewModelScope.launch {
            settingsRepository.saveMemory(value)
        }
    }

    private fun persistAndEmit(overrideError: CalculationError? = null) {
        val exprSnapshot = currentExpression
        val resultDisplayedSnapshot = isResultDisplayed
        val lastResultSnapshot = lastResultCanonical
        savedStateHandle[KEY_EXPRESSION] = exprSnapshot
        savedStateHandle[KEY_RESULT_DISPLAYED] = resultDisplayedSnapshot
        savedStateHandle[KEY_LAST_RESULT_CANONICAL] = lastResultSnapshot
        saveSessionJob?.cancel()
        saveSessionJob = viewModelScope.launch {
            settingsRepository.saveSessionState(
                expression = exprSnapshot,
                isResultDisplayed = resultDisplayedSnapshot,
                lastResultCanonical = lastResultSnapshot
            )
        }
        emitState(overrideError = overrideError)
    }

    private fun emitState(
        overrideError: CalculationError? = null,
        isSettingsLoaded: Boolean = _uiState.value.isSettingsLoaded
    ) {
        val sep = currentSettings.separatorStyle
        val prec = currentSettings.decimalPrecision
        val locale = effectiveLocale
        val formattedExpr = NumberFormatter.formatExpression(currentExpression, sep, locale)

        var displayResult = ""
        var livePreview = ""
        var rawCopy = ""
        var error = overrideError ?: CalculationError.NONE

        if (error == CalculationError.NONE) {
            if (isResultDisplayed && lastResultCanonical.isNotEmpty()) {
                val value = lastResultExact ?: parseBigDecimalSafe(lastResultCanonical)
                if (value != null) {
                    displayResult = NumberFormatter.formatResult(value, prec, sep, locale)
                    rawCopy = displayResult
                }
            } else if (currentExpression.isNotEmpty() && engine.shouldShowLivePreview(currentExpression)) {
                when (val eval = engine.evaluate(currentExpression)) {
                    is CalculationResult.Success -> {
                        livePreview = NumberFormatter.formatResult(eval.value, prec, sep, locale)
                        rawCopy = livePreview
                    }
                    is CalculationResult.Error -> {
                        if (eval.error == CalculationError.DIVIDE_BY_ZERO || eval.error == CalculationError.OVERFLOW) {
                            error = eval.error
                        }
                    }
                    CalculationResult.Empty -> Unit
                }
            } else if (currentExpression.isNotEmpty()) {
                rawCopy = formattedExpr
            }
        }

        val hasMem = memoryValue.compareTo(BigDecimal.ZERO) != 0
        val formattedMem = if (hasMem) {
            NumberFormatter.formatResult(memoryValue, prec, sep, locale)
        } else {
            ""
        }

        val groupedHistory = getCachedHistoryGroups(rawHistoryEntries)

        val clampedStart = selectionStart.coerceIn(0, currentExpression.length)
        val clampedEnd = selectionEnd.coerceIn(0, currentExpression.length)
        selectionStart = clampedStart
        selectionEnd = clampedEnd

        _uiState.update {
            CalculatorUiState(
                rawExpression = currentExpression,
                formattedExpression = formattedExpr,
                expressionSelectionStart = clampedStart,
                expressionSelectionEnd = clampedEnd,
                displayResult = displayResult,
                livePreview = livePreview,
                rawResultForCopy = rawCopy,
                error = error,
                isResultDisplayed = isResultDisplayed,
                hasMemory = hasMem,
                formattedMemory = formattedMem,
                memoryPulseCount = memoryPulseCount,
                effectiveLocale = locale,
                historyGroups = groupedHistory,
                settings = currentSettings,
                isSettingsLoaded = isSettingsLoaded,
                isOneHandedMode = isOneHandedMode
            )
        }
    }

    private fun formatResultValue(value: BigDecimal): String {
        return NumberFormatter.formatResult(
            value = value,
            precision = currentSettings.decimalPrecision,
            separatorStyle = currentSettings.separatorStyle,
            locale = effectiveLocale
        )
    }

    private fun getCachedHistoryGroups(entries: List<HistoryEntry>): List<HistoryGroup> {
        if (entries.isEmpty()) {
            cachedHistorySource = entries
            cachedHistoryGroups = emptyList()
            return emptyList()
        }
        val nowMillis = System.currentTimeMillis()
        val zone = ZoneId.systemDefault()
        val locale = effectiveLocale
        if (entries === cachedHistorySource &&
            nowMillis < cachedNextMidnightMillis &&
            zone == cachedZoneId &&
            locale == cachedHistoryLocale
        ) {
            return cachedHistoryGroups
        }
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        val nextMidnight = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val formatter = if (locale == cachedFormatterLocale && cachedDateFormatter != null) {
            cachedDateFormatter!!
        } else {
            DateTimeFormatter.ofPattern("d MMMM yyyy", locale).also {
                cachedFormatterLocale = locale
                cachedDateFormatter = it
            }
        }
        val groups = groupHistoryByDate(entries, zone, today, formatter)
        cachedHistorySource = entries
        cachedNextMidnightMillis = nextMidnight
        cachedZoneId = zone
        cachedHistoryLocale = locale
        cachedHistoryGroups = groups
        return groups
    }

    private fun groupHistoryByDate(
        entries: List<HistoryEntry>,
        zone: ZoneId,
        today: LocalDate,
        formatter: DateTimeFormatter
    ): List<HistoryGroup> {
        if (entries.isEmpty()) return emptyList()
        val yesterday = today.minusDays(1)

        val groupedMap = LinkedHashMap<HistoryDateHeader, MutableList<HistoryEntry>>()
        for (entry in entries) {
            val entryDate = Instant.ofEpochMilli(entry.timestampMillis).atZone(zone).toLocalDate()
            val header = when (entryDate) {
                today -> HistoryDateHeader.Today
                yesterday -> HistoryDateHeader.Yesterday
                else -> HistoryDateHeader.DateLabel(entryDate.format(formatter))
            }
            groupedMap.getOrPut(header) { mutableListOf() }.add(entry)
        }

        return groupedMap.map { (header, list) -> HistoryGroup(header = header, entries = list) }
    }

    /**
     * Manual DI factory using [SavedStateHandle] and Application context.
     */
    class Factory : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
            val application = checkNotNull(extras[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
            val savedStateHandle = extras.createSavedStateHandle()
            val container = AppContainer.getInstance(application)
            return CalculatorViewModel(
                engine = container.calculatorEngine,
                historyRepository = container.historyRepository,
                settingsRepository = container.settingsRepository,
                savedStateHandle = savedStateHandle
            ) as T
        }
    }
}
