package com.example.ui

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.CalculationError
import com.example.domain.HistoryEntry
import com.example.domain.NumberFormatter
import com.example.ui.components.CalculatorDisplay
import com.example.ui.components.CalculatorKeypad
import com.example.ui.components.ClipboardHelper
import com.example.ui.components.HardwareShortcut
import com.example.ui.components.LocalTactileFeedback
import com.example.ui.components.OneHandedContainer
import com.example.ui.components.TactileFeedbackController
import com.example.ui.components.mapHardwareKeyEvent
import com.example.ui.components.mapHardwareShortcut
import java.util.Locale
import com.example.ui.history.HistoryPanel
import com.example.ui.onboarding.CalculatorTourSteps
import com.example.ui.onboarding.CoachMarkSpotlightOverlay
import com.example.ui.onboarding.OneHandedResizeTipStep
import com.example.ui.onboarding.OnboardingTarget
import com.example.ui.onboarding.WelcomePersonalizeOverlay
import com.example.ui.onboarding.onboardingTarget
import com.example.ui.onboarding.rememberOnboardingBoundsState
import com.example.ui.about.AboutScreen
import com.example.ui.chains.ChainsScreen
import com.example.ui.chains.ChainsViewModel
import com.example.data.AppContainer
import com.example.domain.modes.AppMode
import com.example.ui.modes.ConverterScreen
import com.example.ui.modes.ConverterViewModel
import com.example.ui.modes.DateTimeScreen
import com.example.ui.modes.EverydayViewModel
import com.example.ui.modes.FinancialScreen
import com.example.ui.modes.FinancialViewModel
import com.example.ui.modes.ModesLauncherSheet
import com.example.ui.modes.ModesNavigationRail
import com.example.ui.modes.QuickStatScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.theme.CalculatorTheme
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Root composable hosting theme, keep-screen-on handling, snackbars, hardware keyboard input,
 * adaptive two-pane layout, smooth History transition, Samsung One UI–style
 * one-handed mode, and Settings navigation.
 */
@Composable
fun CalculatorApp(viewModel: CalculatorViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val keyboardFocusRequester = remember { FocusRequester() }
    val tactileController = remember(context) { TactileFeedbackController(context) }

    DisposableEffect(tactileController) {
        onDispose { tactileController.release() }
    }

    var showSettings by rememberSaveable { mutableStateOf(false) }
    var showAbout by rememberSaveable { mutableStateOf(false) }
    var activeModeName by rememberSaveable { mutableStateOf(AppMode.STANDARD.name) }
    val activeMode = remember(activeModeName) {
        runCatching { AppMode.valueOf(activeModeName) }.getOrDefault(AppMode.STANDARD)
    }
    var showModesSheet by rememberSaveable { mutableStateOf(false) }
    var showHistoryView by rememberSaveable { mutableStateOf(false) }
    var showTour by rememberSaveable { mutableStateOf(false) }
    var tourStepIndex by rememberSaveable { mutableIntStateOf(0) }
    var showOneHandedTip by remember { mutableStateOf(false) }
    var canUseOneHandedSnapshot by remember { mutableStateOf(true) }
    var isTwoPaneSnapshot by remember { mutableStateOf(false) }
    var isExpandedRailSnapshot by remember { mutableStateOf(false) }
    val boundsState = rememberOnboardingBoundsState()
    val appContainer = remember(context) { AppContainer.getInstance(context) }

    val navigateToMode: (AppMode) -> Unit = remember {
        { target ->
            activeModeName = target.name
            showModesSheet = false
            showSettings = false
            showAbout = false
            showHistoryView = false
        }
    }
    val onToggleHistoryFromRail: () -> Unit = remember {
        {
            if (activeModeName != AppMode.STANDARD.name || showSettings || showAbout) {
                activeModeName = AppMode.STANDARD.name
                showSettings = false
                showAbout = false
                showHistoryView = true
            } else {
                showHistoryView = !showHistoryView
            }
        }
    }
    val onToggleHistoryFromSheet: () -> Unit = remember {
        {
            showModesSheet = false
            if (activeModeName != AppMode.STANDARD.name || showSettings || showAbout) {
                activeModeName = AppMode.STANDARD.name
                showSettings = false
                showAbout = false
                showHistoryView = true
            } else {
                showHistoryView = !showHistoryView
            }
        }
    }

    // Apply Keep Screen On flag dynamically based on user preference
    DisposableEffect(context, state.settings.keepScreenOn) {
        val window = (context as? Activity)?.window
        if (state.settings.keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }



    // Collect one-shot snackbar feedback events
    val copiedMsg by rememberUpdatedState(stringResource(R.string.snackbar_copied))
    val pastedMsg by rememberUpdatedState(stringResource(R.string.snackbar_pasted))
    val nothingToPasteMsg by rememberUpdatedState(stringResource(R.string.snackbar_nothing_to_paste))
    val historyClearedMsg by rememberUpdatedState(stringResource(R.string.snackbar_history_cleared))
    val entryDeletedMsg by rememberUpdatedState(stringResource(R.string.snackbar_entry_deleted))
    val undoLabel by rememberUpdatedState(stringResource(R.string.action_undo))

    LaunchedEffect(viewModel) {
        viewModel.feedback.collect { event ->
            when (event) {
                CalculatorFeedback.Copied -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(copiedMsg, duration = SnackbarDuration.Short)
                }
                CalculatorFeedback.Pasted -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(pastedMsg, duration = SnackbarDuration.Short)
                }
                CalculatorFeedback.NothingToPaste -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(nothingToPasteMsg, duration = SnackbarDuration.Short)
                }
                CalculatorFeedback.HistoryCleared -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(historyClearedMsg, duration = SnackbarDuration.Short)
                }
                is CalculatorFeedback.EntryDeleted -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val result = snackbarHostState.showSnackbar(
                        message = entryDeletedMsg,
                        actionLabel = undoLabel,
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.onAction(CalculatorAction.UndoDeleteHistoryEntry(event.entry))
                    }
                }
            }
        }
    }

    val onActionStable: (CalculatorAction) -> Unit = remember(viewModel) {
        { action -> viewModel.onAction(action) }
    }

    val isCalculationEmpty = state.rawExpression.isEmpty() &&
        !state.isResultDisplayed &&
        state.error == CalculationError.NONE

    val currentRawResult by rememberUpdatedState(state.rawResultForCopy)
    val currentFormattedExpr by rememberUpdatedState(state.formattedExpression)
    val currentRawExpr by rememberUpdatedState(state.rawExpression)
    val currentSelStart by rememberUpdatedState(state.expressionSelectionStart)
    val currentSelEnd by rememberUpdatedState(state.expressionSelectionEnd)
    val currentSeparatorStyle by rememberUpdatedState(state.settings.separatorStyle)

    val showWelcome = state.isSettingsLoaded &&
        !state.settings.hasCompletedOnboarding &&
        !showTour &&
        !showSettings &&
        !showAbout &&
        activeMode == AppMode.STANDARD &&
        !showModesSheet &&
        !showHistoryView

    val isHistoryBlockingCalculator = showHistoryView && !isTwoPaneSnapshot

    // Request root keyboard focus when the main calculator is active so hardware keys work
    // without focusing BasicTextField (which would otherwise trigger an idle blinking cursor).
    LaunchedEffect(showSettings, showAbout, activeMode, showModesSheet, isHistoryBlockingCalculator, showWelcome, showTour, showOneHandedTip) {
        if (!showSettings && !showAbout && activeMode == AppMode.STANDARD && !showModesSheet && !isHistoryBlockingCalculator && !showWelcome && !showTour && !showOneHandedTip) {
            runCatching { keyboardFocusRequester.requestFocus() }
        }
    }

    val activeTourSteps = remember(canUseOneHandedSnapshot) {
        if (canUseOneHandedSnapshot) {
            CalculatorTourSteps
        } else {
            CalculatorTourSteps.filter { it.target != OnboardingTarget.EQUALS }
        }
    }

    LaunchedEffect(
        state.isOneHandedMode,
        canUseOneHandedSnapshot,
        state.isSettingsLoaded,
        state.settings.hasCompletedOnboarding,
        state.settings.hasSeenOneHandedTip,
        showTour,
        showSettings,
        showAbout,
        activeMode,
        showModesSheet,
        showHistoryView
    ) {
        if (state.isOneHandedMode &&
            canUseOneHandedSnapshot &&
            state.isSettingsLoaded &&
            state.settings.hasCompletedOnboarding &&
            !state.settings.hasSeenOneHandedTip &&
            !showTour &&
            !showSettings &&
            !showAbout &&
            activeMode == AppMode.STANDARD &&
            !showModesSheet &&
            !showHistoryView
        ) {
            delay(360L)
            showOneHandedTip = true
        } else {
            showOneHandedTip = false
        }
    }

    val onReplayTourStable: () -> Unit = remember(onActionStable) {
        {
            showAbout = false
            showSettings = false
            activeModeName = AppMode.STANDARD.name
            showModesSheet = false
            showHistoryView = false
            showOneHandedTip = false
            onActionStable(CalculatorAction.SetOneHandedMode(false))
            onActionStable(CalculatorAction.SetOnboardingCompleted(true))
            tourStepIndex = 0
            showTour = true
        }
    }

    val onTrySampleStable: () -> Unit = remember(onActionStable) {
        {
            showHistoryView = false
            onActionStable(CalculatorAction.LoadSampleExpression("24×15"))
        }
    }

    val configuration = LocalConfiguration.current
    val configLocale = remember(configuration) {
        val locales = configuration.locales
        if (locales.isEmpty) Locale.getDefault() else locales[0]
    }
    LaunchedEffect(configLocale) {
        viewModel.updateLocale(configLocale)
    }
    val currentLocale = state.effectiveLocale
    val currentLocaleState by rememberUpdatedState(currentLocale)

    val copyLabel = stringResource(R.string.app_name)
    val coroutineScope = rememberCoroutineScope()

    val showSnackbarMessage: (String) -> Unit = remember(snackbarHostState, coroutineScope) {
        { message ->
            coroutineScope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(message, duration = SnackbarDuration.Short)
            }
        }
    }

    val handleCopy: (String) -> Unit = remember(context, copyLabel, copiedMsg, showSnackbarMessage) {
        { text ->
            if (text.isNotEmpty()) {
                ClipboardHelper.copyText(context, copyLabel, text)
                showSnackbarMessage(copiedMsg)
            }
        }
    }

    val handlePaste: () -> Unit = remember(context, onActionStable) {
        {
            val text = ClipboardHelper.readText(context).orEmpty()
            onActionStable(CalculatorAction.PasteText(text))
        }
    }

    CompositionLocalProvider(LocalTactileFeedback provides tactileController) {
    CalculatorTheme(
        themeMode = state.settings.themeMode,
        dynamicColor = state.settings.dynamicColor
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .focusRequester(keyboardFocusRequester)
                .focusable()
                .onPreviewKeyEvent { keyEvent ->
                    if (showSettings || showAbout || activeMode != AppMode.STANDARD || showModesSheet || isHistoryBlockingCalculator || showWelcome || showTour || showOneHandedTip) {
                        return@onPreviewKeyEvent false
                    }
                    when (mapHardwareShortcut(keyEvent)) {
                        HardwareShortcut.COPY -> {
                            val selectedSlice = if (currentSelStart != currentSelEnd && currentRawExpr.isNotEmpty()) {
                                val mapping = NumberFormatter.formatExpressionWithMapping(
                                    currentRawExpr,
                                    currentSeparatorStyle,
                                    currentLocaleState
                                )
                                val (fStart, fEnd) = mapping.canonicalRangeToFormatted(currentSelStart, currentSelEnd)
                                if (fStart < fEnd) {
                                    NumberFormatter.cleanForClipboard(mapping.formatted.substring(fStart, fEnd))
                                } else {
                                    null
                                }
                            } else {
                                null
                            }
                            handleCopy(selectedSlice ?: currentRawResult.ifEmpty { currentFormattedExpr })
                            return@onPreviewKeyEvent true
                        }
                        HardwareShortcut.PASTE -> {
                            handlePaste()
                            return@onPreviewKeyEvent true
                        }
                        null -> Unit
                    }
                    val action = mapHardwareKeyEvent(keyEvent) ?: return@onPreviewKeyEvent false
                    onActionStable(action)
                    true
                },
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
            ) { innerPadding ->
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    val isTwoPane = maxWidth >= 600.dp || (maxWidth > maxHeight && maxWidth >= 520.dp)
                    val isCompactHeight = maxHeight < 520.dp
                    val canUseOneHanded = !isTwoPane && maxHeight >= 520.dp
                    LaunchedEffect(isTwoPane) { isTwoPaneSnapshot = isTwoPane }
                    LaunchedEffect(canUseOneHanded) { canUseOneHandedSnapshot = canUseOneHanded }
                    val decimalSeparator = remember(state.settings.separatorStyle, currentLocale) {
                        NumberFormatter.resolveSymbols(state.settings.separatorStyle, currentLocale).decimalSeparator
                    }



                    val canFocusKeyboard by rememberUpdatedState(
                        !showSettings && !showAbout && activeMode == AppMode.STANDARD && !showModesSheet && !isHistoryBlockingCalculator && !showWelcome && !showTour && !showOneHandedTip
                    )
                    val onReleaseCursorFocusStable: () -> Unit = remember(keyboardFocusRequester) {
                        {
                            if (canFocusKeyboard) {
                                runCatching { keyboardFocusRequester.requestFocus() }
                            }
                        }
                    }
                    val onOpenSettingsStable: () -> Unit = remember { { showSettings = true } }
                    val onOpenAboutStable: () -> Unit = remember { { showAbout = true } }
                    val onOpenModesStable: () -> Unit = remember { { showModesSheet = true } }
                    val onOpenHistoryStable: () -> Unit = remember { { showHistoryView = true } }
                    val onCloseHistoryStable: () -> Unit = remember { { showHistoryView = false } }
                    val onSelectionChangeStable: (Int, Int) -> Unit = remember(onActionStable) {
                        { start, end -> onActionStable(CalculatorAction.SetExpressionSelection(start, end)) }
                    }
                    val onMemoryRecallStable: () -> Unit = remember(onActionStable) {
                        { onActionStable(CalculatorAction.MemoryRecall) }
                    }
                    val onMemoryClearStable: () -> Unit = remember(onActionStable) {
                        { onActionStable(CalculatorAction.MemoryClear) }
                    }
                    val onResultCopyStable: () -> Unit = remember(handleCopy) {
                        { handleCopy(currentRawResult) }
                    }
                    val onDisplayCopyStable: (String?) -> Unit = remember(handleCopy) {
                        { selectedText ->
                            val payload = selectedText?.takeIf { it.isNotEmpty() }
                                ?: currentRawResult.ifEmpty { currentFormattedExpr }
                            handleCopy(payload)
                        }
                    }
                    val onDisplayShareStable: (String?) -> Unit = remember(context) {
                        { selectedText ->
                            val selected = selectedText?.takeIf { it.isNotEmpty() }
                            if (selected != null) {
                                ClipboardHelper.shareText(context, selected)
                            } else if (currentRawResult.isNotEmpty() && currentFormattedExpr.isNotEmpty() && currentFormattedExpr != currentRawResult) {
                                ClipboardHelper.shareCalculation(context, currentFormattedExpr, currentRawResult)
                            } else {
                                ClipboardHelper.shareText(context, currentRawResult.ifEmpty { currentFormattedExpr })
                            }
                        }
                    }
                    val onClearAllHistoryStable: () -> Unit = remember(onActionStable) {
                        { onActionStable(CalculatorAction.ClearAllHistory) }
                    }
                    val onCopyResultStable: (HistoryEntry) -> Unit = remember(state.settings.separatorStyle, currentLocale, handleCopy) {
                        { entry ->
                            val resultDisplay = NumberFormatter.reformatResultSeparators(
                                entry.result,
                                state.settings.separatorStyle,
                                currentLocale
                            )
                            handleCopy(resultDisplay)
                        }
                    }
                    val onDeleteHistoryStable: (HistoryEntry) -> Unit = remember(onActionStable) {
                        { entry -> onActionStable(CalculatorAction.DeleteHistoryEntry(entry)) }
                    }
                    val onCopyAllStable: (HistoryEntry) -> Unit = remember(context, state.settings.separatorStyle, currentLocale, handleCopy) {
                        { entry ->
                            val exprDisplay = NumberFormatter.formatExpression(
                                entry.expression,
                                state.settings.separatorStyle,
                                currentLocale
                            )
                            val resultDisplay = NumberFormatter.reformatResultSeparators(
                                entry.result,
                                state.settings.separatorStyle,
                                currentLocale
                            )
                            handleCopy(context.getString(R.string.share_entry_format, exprDisplay, resultDisplay))
                        }
                    }
                    val onShareStable: (HistoryEntry) -> Unit = remember(context, state.settings.separatorStyle, currentLocale) {
                        { entry ->
                            val exprDisplay = NumberFormatter.formatExpression(
                                entry.expression,
                                state.settings.separatorStyle,
                                currentLocale
                            )
                            val resultDisplay = NumberFormatter.reformatResultSeparators(
                                entry.result,
                                state.settings.separatorStyle,
                                currentLocale
                            )
                            ClipboardHelper.shareCalculation(context, exprDisplay, resultDisplay)
                        }
                    }
                    val onExitOneHandedStable: () -> Unit = remember(onActionStable) {
                        { onActionStable(CalculatorAction.SetOneHandedMode(false)) }
                    }
                    val onToggleOneHandedSideStable: () -> Unit = remember(onActionStable) {
                        { onActionStable(CalculatorAction.ToggleOneHandedSide) }
                    }
                    val onOneHandedScaleChangeStable: (Float) -> Unit = remember(onActionStable) {
                        { scale ->
                            onActionStable(CalculatorAction.SetOneHandedScale(scale))
                            onActionStable(CalculatorAction.SetOneHandedTipSeen(true))
                        }
                    }

                    val chainsStarterTitle = stringResource(R.string.chains_sheet_default_title)
                    val chainsBaseLabel = stringResource(R.string.chains_starter_label_base)
                    val chainsTotalLabel = stringResource(R.string.chains_starter_label_total)
                    val chainsPrefix = stringResource(R.string.title_chains)

                    val isExpandedRail = maxWidth >= 840.dp
                    LaunchedEffect(isExpandedRail) { isExpandedRailSnapshot = isExpandedRail }
                    val sendToStandardStable: (String) -> Unit = remember(onActionStable) {
                        { value ->
                            onActionStable(CalculatorAction.PasteText(value))
                            activeModeName = AppMode.STANDARD.name
                        }
                    }

                    @Composable
                    fun ModeSubScreenHost() {
                        when (activeMode) {
                            AppMode.CHAINS -> {
                                val chainsVm: ChainsViewModel = viewModel(
                                    factory = ChainsViewModel.Factory(
                                        starterTitle = chainsStarterTitle,
                                        starterBaseLabel = chainsBaseLabel,
                                        starterTotalLabel = chainsTotalLabel,
                                        newSheetTitlePrefix = chainsPrefix
                                    )
                                )
                                ChainsScreen(
                                    viewModel = chainsVm,
                                    hapticsEnabled = state.settings.hapticsEnabled,
                                    soundEnabled = state.settings.soundEnabled,
                                    useVectorKeycapGlyphs = state.settings.useVectorKeycapGlyphs,
                                    onNavigateBack = { activeModeName = AppMode.STANDARD.name },
                                    applyWindowInsets = false
                                )
                            }
                            AppMode.FINANCIAL -> {
                                val finVm: FinancialViewModel = viewModel(
                                    factory = FinancialViewModel.Factory(appContainer.financialRepository)
                                )
                                FinancialScreen(
                                    viewModel = finVm,
                                    hapticsEnabled = state.settings.hapticsEnabled,
                                    onNavigateBack = { activeModeName = AppMode.STANDARD.name },
                                    onOpenModeSwitcher = onOpenModesStable,
                                    onSendToStandard = sendToStandardStable
                                )
                            }
                            AppMode.CONVERTER -> {
                                val convVm: ConverterViewModel = viewModel(
                                    factory = ConverterViewModel.Factory(
                                        appContainer.currencyRepository,
                                        appContainer.settingsRepository
                                    )
                                )
                                ConverterScreen(
                                    viewModel = convVm,
                                    hapticsEnabled = state.settings.hapticsEnabled,
                                    onNavigateBack = { activeModeName = AppMode.STANDARD.name },
                                    onOpenModeSwitcher = onOpenModesStable
                                )
                            }
                            AppMode.DATE_TIME -> {
                                val everydayVm: EverydayViewModel = viewModel(
                                    factory = EverydayViewModel.Factory(appContainer.settingsRepository)
                                )
                                DateTimeScreen(
                                    viewModel = everydayVm,
                                    hapticsEnabled = state.settings.hapticsEnabled,
                                    onNavigateBack = { activeModeName = AppMode.STANDARD.name },
                                    onOpenModeSwitcher = onOpenModesStable
                                )
                            }
                            AppMode.QUICK_STAT -> {
                                val everydayVm: EverydayViewModel = viewModel(
                                    factory = EverydayViewModel.Factory(appContainer.settingsRepository)
                                )
                                QuickStatScreen(
                                    viewModel = everydayVm,
                                    hapticsEnabled = state.settings.hapticsEnabled,
                                    onNavigateBack = { activeModeName = AppMode.STANDARD.name },
                                    onOpenModeSwitcher = onOpenModesStable
                                )
                            }
                            AppMode.STANDARD -> Unit
                        }
                    }

                    if (isTwoPane) {
                        val railWidth = if (isExpandedRail && !showSettings && !showAbout) 80.dp else 0.dp
                        val contentWidth = (maxWidth - railWidth).coerceAtLeast(320.dp)
                        val historyPaneWidth = (contentWidth * 0.41f).coerceIn(260.dp, 380.dp)
                        Row(modifier = Modifier.fillMaxSize()) {
                            if (isExpandedRail && !showSettings && !showAbout) {
                                ModesNavigationRail(
                                    activeMode = activeMode,
                                    onSelectMode = navigateToMode,
                                    isHistoryOpen = showHistoryView,
                                    onToggleHistory = onToggleHistoryFromRail
                                )
                                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            }
                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                if (activeMode != AppMode.STANDARD) {
                                    ModeSubScreenHost()
                                } else if (showAbout) {
                                    AboutScreen(
                                        onNavigateBack = { showAbout = false },
                                        onShowMessage = showSnackbarMessage,
                                        applyWindowInsets = false
                                    )
                                } else if (showSettings) {
                                    SettingsScreen(
                                        settings = state.settings,
                                        onAction = onActionStable,
                                        onNavigateBack = { showSettings = false },
                                        applyWindowInsets = false,
                                        onReplayTour = onReplayTourStable,
                                        onOpenAbout = onOpenAboutStable
                                    )
                                } else {
                                    if (showHistoryView) {
                                        BackHandler { showHistoryView = false }
                                    }
                                    Row(modifier = Modifier.fillMaxSize()) {
                                        AnimatedVisibility(
                                            visible = showHistoryView,
                                            enter = expandHorizontally(
                                                animationSpec = spring(dampingRatio = 0.88f, stiffness = 380f),
                                                expandFrom = Alignment.Start
                                            ) + fadeIn(tween(180, easing = FastOutSlowInEasing)),
                                            exit = shrinkHorizontally(
                                                animationSpec = tween(200, easing = FastOutSlowInEasing),
                                                shrinkTowards = Alignment.Start
                                            ) + fadeOut(tween(140, easing = FastOutSlowInEasing))
                                        ) {
                                            Row(modifier = Modifier.fillMaxHeight()) {
                                                Surface(
                                                    color = MaterialTheme.colorScheme.surface,
                                                    tonalElevation = 1.dp,
                                                    modifier = Modifier
                                                        .width(historyPaneWidth)
                                                        .fillMaxHeight()
                                                ) {
                                                    HistoryPanel(
                                                        groups = state.historyGroups,
                                                        historyEnabled = state.settings.historyEnabled,
                                                        separatorStyle = state.settings.separatorStyle,
                                                        showCloseButton = true,
                                                        hapticsEnabled = state.settings.hapticsEnabled,
                                                        onClose = onCloseHistoryStable,
                                                        onEntryClick = { onActionStable(CalculatorAction.LoadHistoryEntry(it)) },
                                                        onCopyAll = onCopyAllStable,
                                                        onCopyResult = onCopyResultStable,
                                                        onShare = onShareStable,
                                                        onDelete = onDeleteHistoryStable,
                                                        onClearAll = onClearAllHistoryStable,
                                                        onOpenSettings = onOpenSettingsStable,
                                                        onTrySample = {
                                                            onActionStable(CalculatorAction.LoadSampleExpression("24×15"))
                                                        },
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                                VerticalDivider(
                                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                                )
                                            }
                                        }

                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxHeight()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 6.dp else 8.dp)
                                        ) {
                                            CalculatorDisplay(
                                                rawExpression = state.rawExpression,
                                                formattedExpression = state.formattedExpression,
                                                expressionSelectionStart = state.expressionSelectionStart,
                                                expressionSelectionEnd = state.expressionSelectionEnd,
                                                separatorStyle = state.settings.separatorStyle,
                                                locale = currentLocale,
                                                displayResult = state.displayResult,
                                                livePreview = state.livePreview,
                                                error = state.error,
                                                isResultDisplayed = state.isResultDisplayed,
                                                hasMemory = state.hasMemory,
                                                formattedMemory = state.formattedMemory,
                                                memoryPulseCount = state.memoryPulseCount,
                                                memoryPulseEnabled = state.settings.memoryPulseEnabled,
                                                showHistoryDragHandle = true,
                                                showModesButton = !isExpandedRail,
                                                allowCursorFocus = !showSettings && !showAbout && activeMode == AppMode.STANDARD && !showModesSheet && !showWelcome && !showTour && !showOneHandedTip,
                                                onReleaseCursorFocus = onReleaseCursorFocusStable,
                                                onOpenModes = onOpenModesStable,
                                                onOpenSettings = onOpenSettingsStable,
                                                onSelectionChange = onSelectionChangeStable,
                                                onResultCopy = onResultCopyStable,
                                                onDisplayCopy = onDisplayCopyStable,
                                                onDisplayShare = onDisplayShareStable,
                                                onDisplayPaste = handlePaste,
                                                onSwipeDownOpenHistory = onOpenHistoryStable,
                                                onMemoryRecall = onMemoryRecallStable,
                                                onMemoryClear = onMemoryClearStable,
                                                hapticsEnabled = state.settings.hapticsEnabled,
                                                settingsTargetModifier = Modifier.onboardingTarget(OnboardingTarget.SETTINGS, boundsState),
                                                modifier = Modifier
                                                    .weight(if (isCompactHeight) 0.30f else 0.31f)
                                                    .onboardingTarget(OnboardingTarget.DISPLAY, boundsState)
                                            )

                                            CalculatorKeypad(
                                                decimalSeparator = decimalSeparator,
                                                secondaryKeyAction = state.settings.secondaryKeyAction,
                                                useVectorKeycapGlyphs = state.settings.useVectorKeycapGlyphs,
                                                separateDecimalKey = state.settings.separateDecimalKey,
                                                isCalculationEmpty = false,
                                                showAllClear = isCalculationEmpty,
                                                hapticsEnabled = state.settings.hapticsEnabled,
                                                soundEnabled = state.settings.soundEnabled,
                                                compactHeight = isCompactHeight,
                                                onAction = onActionStable,
                                                memoryRowTargetModifier = Modifier.onboardingTarget(OnboardingTarget.MEMORY_ROW, boundsState),
                                                equalsTargetModifier = Modifier.onboardingTarget(OnboardingTarget.EQUALS, boundsState),
                                                modifier = Modifier.weight(if (isCompactHeight) 0.70f else 0.69f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        val oneHandedActive = state.isOneHandedMode && canUseOneHanded
                        OneHandedContainer(
                            active = oneHandedActive,
                            side = state.settings.oneHandedSide,
                            hapticsEnabled = state.settings.hapticsEnabled,
                            scale = state.settings.oneHandedScale,
                            onExit = onExitOneHandedStable,
                            onToggleSide = onToggleOneHandedSideStable,
                            onScaleChange = onOneHandedScaleChangeStable,
                            resizeHandleTargetModifier = Modifier.onboardingTarget(OnboardingTarget.RESIZE_HANDLE, boundsState)
                        ) {
                            if (activeMode != AppMode.STANDARD) {
                                ModeSubScreenHost()
                            } else if (showAbout) {
                                AboutScreen(
                                    onNavigateBack = { showAbout = false },
                                    onShowMessage = showSnackbarMessage,
                                    applyWindowInsets = false
                                )
                            } else if (showSettings) {
                                SettingsScreen(
                                    settings = state.settings,
                                    onAction = onActionStable,
                                    onNavigateBack = { showSettings = false },
                                    applyWindowInsets = false,
                                    onReplayTour = onReplayTourStable,
                                    onOpenAbout = onOpenAboutStable
                                )
                            } else {
                                AnimatedContent(
                                    targetState = showHistoryView,
                                    transitionSpec = {
                                        if (targetState) {
                                            (slideInVertically(
                                                animationSpec = spring(dampingRatio = 0.88f, stiffness = 380f),
                                                initialOffsetY = { -it / 4 }
                                            ) + fadeIn(tween(200, easing = FastOutSlowInEasing))) togetherWith
                                                fadeOut(tween(140, easing = FastOutSlowInEasing))
                                        } else {
                                            fadeIn(tween(180, easing = FastOutSlowInEasing)) togetherWith
                                                (slideOutVertically(
                                                    animationSpec = tween(200, easing = FastOutSlowInEasing),
                                                    targetOffsetY = { -it / 4 }
                                                ) + fadeOut(tween(160, easing = FastOutSlowInEasing)))
                                        }
                                    },
                                    label = "calc_history_transition",
                                    modifier = Modifier.fillMaxSize()
                                ) { showingHistory ->
                                    if (showingHistory) {
                                        BackHandler { showHistoryView = false }
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            shape = RoundedCornerShape(28.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            tonalElevation = 1.dp
                                        ) {
                                            HistoryPanel(
                                                groups = state.historyGroups,
                                                historyEnabled = state.settings.historyEnabled,
                                                separatorStyle = state.settings.separatorStyle,
                                                showCloseButton = true,
                                                hapticsEnabled = state.settings.hapticsEnabled,
                                                onClose = onCloseHistoryStable,
                                                onEntryClick = { entry ->
                                                    onActionStable(CalculatorAction.LoadHistoryEntry(entry))
                                                    showHistoryView = false
                                                },
                                                onCopyAll = onCopyAllStable,
                                                onCopyResult = onCopyResultStable,
                                                onShare = onShareStable,
                                                onDelete = onDeleteHistoryStable,
                                                onClearAll = onClearAllHistoryStable,
                                                onOpenSettings = {
                                                    showHistoryView = false
                                                    showSettings = true
                                                },
                                                onTrySample = onTrySampleStable
                                            )
                                        }
                                    } else {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(0.30f)
                                                    .fillMaxWidth()
                                            ) {
                                                CalculatorDisplay(
                                                    rawExpression = state.rawExpression,
                                                    formattedExpression = state.formattedExpression,
                                                    expressionSelectionStart = state.expressionSelectionStart,
                                                    expressionSelectionEnd = state.expressionSelectionEnd,
                                                    separatorStyle = state.settings.separatorStyle,
                                                    locale = currentLocale,
                                                    displayResult = state.displayResult,
                                                    livePreview = state.livePreview,
                                                    error = state.error,
                                                    isResultDisplayed = state.isResultDisplayed,
                                                    hasMemory = state.hasMemory,
                                                    formattedMemory = state.formattedMemory,
                                                    memoryPulseCount = state.memoryPulseCount,
                                                    memoryPulseEnabled = state.settings.memoryPulseEnabled,
                                                    showHistoryDragHandle = true,
                                                    showModesButton = true,
                                                    allowCursorFocus = !showSettings && !showAbout && activeMode == AppMode.STANDARD && !showModesSheet && !showHistoryView && !showWelcome && !showTour && !showOneHandedTip,
                                                    onReleaseCursorFocus = onReleaseCursorFocusStable,
                                                    onOpenModes = onOpenModesStable,
                                                    onOpenSettings = onOpenSettingsStable,
                                                    onSelectionChange = onSelectionChangeStable,
                                                    onResultCopy = onResultCopyStable,
                                                    onDisplayCopy = onDisplayCopyStable,
                                                    onDisplayShare = onDisplayShareStable,
                                                    onDisplayPaste = handlePaste,
                                                    onSwipeDownOpenHistory = onOpenHistoryStable,
                                                    onMemoryRecall = onMemoryRecallStable,
                                                    onMemoryClear = onMemoryClearStable,
                                                    hapticsEnabled = state.settings.hapticsEnabled,
                                                    settingsTargetModifier = Modifier.onboardingTarget(OnboardingTarget.SETTINGS, boundsState),
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .onboardingTarget(OnboardingTarget.DISPLAY, boundsState)
                                                )
                                            }

                                            CalculatorKeypad(
                                                decimalSeparator = decimalSeparator,
                                                secondaryKeyAction = state.settings.secondaryKeyAction,
                                                useVectorKeycapGlyphs = state.settings.useVectorKeycapGlyphs,
                                                separateDecimalKey = state.settings.separateDecimalKey,
                                                isCalculationEmpty = isCalculationEmpty && canUseOneHanded,
                                                showAllClear = isCalculationEmpty,
                                                hapticsEnabled = state.settings.hapticsEnabled,
                                                soundEnabled = state.settings.soundEnabled,
                                                compactHeight = false,
                                                onAction = onActionStable,
                                                memoryRowTargetModifier = Modifier.onboardingTarget(OnboardingTarget.MEMORY_ROW, boundsState),
                                                equalsTargetModifier = Modifier.onboardingTarget(OnboardingTarget.EQUALS, boundsState),
                                                modifier = Modifier
                                                    .weight(0.70f)
                                                    .padding(bottom = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Fresh-install quick personalization sheet (palette & hand choice)
            WelcomePersonalizeOverlay(
                visible = showWelcome,
                selectedTheme = state.settings.themeMode,
                selectedHand = state.settings.oneHandedSide,
                hapticsEnabled = state.settings.hapticsEnabled,
                onSelectTheme = { mode -> onActionStable(CalculatorAction.SetThemeMode(mode)) },
                onSelectHand = { side -> onActionStable(CalculatorAction.SetOneHandedSide(side)) },
                onStartTour = {
                    onActionStable(CalculatorAction.SetOnboardingCompleted(true))
                    tourStepIndex = 0
                    showTour = true
                },
                onSkip = {
                    onActionStable(CalculatorAction.SetOnboardingCompleted(true))
                }
            )

            // Multi-step interactive spotlight walkthrough
            if (showModesSheet) {
                ModesLauncherSheet(
                    activeMode = activeMode,
                    onSelectMode = navigateToMode,
                    onDismiss = { showModesSheet = false },
                    isHistoryOpen = showHistoryView,
                    onToggleHistory = if (isTwoPaneSnapshot && !isExpandedRailSnapshot) onToggleHistoryFromSheet else null
                )
            }

            if (showTour && !showSettings && !showAbout && activeMode == AppMode.STANDARD && !showModesSheet && !showHistoryView) {
                CoachMarkSpotlightOverlay(
                    steps = activeTourSteps,
                    currentStepIndex = tourStepIndex.coerceIn(0, activeTourSteps.lastIndex.coerceAtLeast(0)),
                    boundsState = boundsState,
                    hapticsEnabled = state.settings.hapticsEnabled,
                    onNext = {
                        if (tourStepIndex >= activeTourSteps.lastIndex) {
                            showTour = false
                            tourStepIndex = 0
                        } else {
                            tourStepIndex += 1
                        }
                    },
                    onSkip = {
                        showTour = false
                        tourStepIndex = 0
                    },
                    onTryAction = { step ->
                        if (step.target == OnboardingTarget.EQUALS) {
                            showTour = false
                            tourStepIndex = 0
                            onActionStable(CalculatorAction.SetOneHandedMode(true))
                        }
                    }
                )
            } else if (showOneHandedTip && !showSettings && !showAbout && activeMode == AppMode.STANDARD && !showModesSheet && !showHistoryView) {
                // Contextual one-time hint the first time the user enters one-handed mode
                CoachMarkSpotlightOverlay(
                    steps = listOf(OneHandedResizeTipStep),
                    currentStepIndex = 0,
                    boundsState = boundsState,
                    hapticsEnabled = state.settings.hapticsEnabled,
                    onNext = {
                        showOneHandedTip = false
                        onActionStable(CalculatorAction.SetOneHandedTipSeen(true))
                    },
                    onSkip = {
                        showOneHandedTip = false
                        onActionStable(CalculatorAction.SetOneHandedTipSeen(true))
                    }
                )
            }
        }
    }
    }
}
