package com.example.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.CalculationError
import com.example.domain.NumberFormatter
import com.example.domain.SeparatorStyle
import com.example.ui.theme.LocalCalculatorFonts
import com.example.ui.theme.LocalCalculatorKeyColors
import com.example.ui.theme.TabularFeatures
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.awaitCancellation

/**
 * Full-height calculation display card featuring:
 * - Embedded top row with animated memory chip ("m = 5,465") on the left
 *   and History + Settings icon buttons on the right
 * - Smooth GPU-scaled expression field with keyboard-suppressed blinking cursor,
 *   touch-and-hold cursor dragging, draggable selection handles, 2-line wrap,
 *   horizontally scrollable overflow with subtle edge fade masks, and inline
 *   Copy / Share / Select-all actions
 * - Live preview / large result line with TalkBack live region and tap-to-copy
 * - Swipe-down gesture and visual drag handle to open History
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalComposeUiApi::class)
@Composable
fun CalculatorDisplay(
    rawExpression: String,
    formattedExpression: String,
    expressionSelectionStart: Int,
    expressionSelectionEnd: Int,
    separatorStyle: SeparatorStyle,
    locale: Locale,
    displayResult: String,
    livePreview: String,
    error: CalculationError,
    isResultDisplayed: Boolean,
    hasMemory: Boolean,
    formattedMemory: String,
    memoryPulseCount: Int = 0,
    memoryPulseEnabled: Boolean = true,
    showHistoryButton: Boolean,
    showHistoryDragHandle: Boolean,
    allowCursorFocus: Boolean = true,
    onReleaseCursorFocus: () -> Unit = {},
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectionChange: (start: Int, end: Int) -> Unit,
    onResultCopy: () -> Unit,
    onDisplayCopy: (selectedText: String?) -> Unit,
    onDisplayShare: (selectedText: String?) -> Unit,
    onDisplayPaste: () -> Unit,
    onSwipeDownOpenHistory: () -> Unit,
    onMemoryRecall: () -> Unit = {},
    onMemoryClear: () -> Unit = {},
    hapticsEnabled: Boolean = true,
    isCompact: Boolean = false,
    modifier: Modifier = Modifier,
    settingsTargetModifier: Modifier = Modifier
) {
    val keyColors = LocalCalculatorKeyColors.current
    val fonts = LocalCalculatorFonts.current
    val view = LocalView.current
    val density = LocalDensity.current
    val tactile = LocalTactileFeedback.current
    var showContextMenu by remember { mutableStateOf(false) }
    val textMeasurer = rememberTextMeasurer()
    val displayFocusRequester = remember { FocusRequester() }
    var isHoldingExpression by remember { mutableStateOf(false) }
    var isExpressionFocused by remember { mutableStateOf(false) }
    val currentOnReleaseCursorFocus by rememberUpdatedState(onReleaseCursorFocus)

    LaunchedEffect(allowCursorFocus, error) {
        if (!allowCursorFocus || error != CalculationError.NONE) {
            isHoldingExpression = false
        }
    }

    val memoryPulseScale = remember { Animatable(1f) }
    var memoryPulseHighlighted by remember { mutableStateOf(false) }
    var lastHandledPulseCount by remember { mutableIntStateOf(memoryPulseCount) }
    var lastObservedHasMemory by remember { mutableStateOf(hasMemory) }

    LaunchedEffect(memoryPulseCount, memoryPulseEnabled, hasMemory) {
        val wasMemoryVisible = lastObservedHasMemory
        lastObservedHasMemory = hasMemory
        if (!memoryPulseEnabled || !hasMemory) {
            lastHandledPulseCount = memoryPulseCount
            memoryPulseHighlighted = false
            memoryPulseScale.snapTo(1f)
            return@LaunchedEffect
        }
        val isNewPulse = memoryPulseCount > lastHandledPulseCount
        lastHandledPulseCount = memoryPulseCount
        val animScale = coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
        if (!isNewPulse || !wasMemoryVisible || animScale == 0f) {
            return@LaunchedEffect
        }
        memoryPulseHighlighted = true
        memoryPulseScale.animateTo(
            targetValue = 1.012f,
            animationSpec = tween(durationMillis = 90, easing = FastOutSlowInEasing)
        )
        memoryPulseHighlighted = false
        memoryPulseScale.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
        )
    }

    val currentOnSwipeDownOpenHistory by rememberUpdatedState(onSwipeDownOpenHistory)
    val currentHapticsEnabled by rememberUpdatedState(hapticsEnabled)
    val currentTactile by rememberUpdatedState(tactile)

    val swipeDownThresholdPx = with(density) { SWIPE_DOWN_HISTORY_THRESHOLD.toPx() }

    val errorMessage = when (error) {
        CalculationError.DIVIDE_BY_ZERO -> stringResource(R.string.error_divide_by_zero)
        CalculationError.INVALID_EXPRESSION -> stringResource(R.string.error_invalid_expression)
        CalculationError.OVERFLOW -> stringResource(R.string.error_overflow)
        CalculationError.NONE -> ""
    }

    val exprMapping = remember(rawExpression, separatorStyle, locale) {
        NumberFormatter.formatExpressionWithMapping(rawExpression, separatorStyle, locale)
    }

    val formattedSelStart = exprMapping.canonicalToFormatted[
        expressionSelectionStart.coerceIn(0, exprMapping.canonicalToFormatted.lastIndex)
    ]
    val formattedSelEnd = exprMapping.canonicalToFormatted[
        expressionSelectionEnd.coerceIn(0, exprMapping.canonicalToFormatted.lastIndex)
    ]
    val formattedSelection = TextRange(formattedSelStart, formattedSelEnd)
    val hasActiveSelection = !formattedSelection.collapsed && exprMapping.formatted.isNotEmpty()
    val selectedFormattedText = if (hasActiveSelection) {
        NumberFormatter.cleanForClipboard(
            exprMapping.formatted.substring(formattedSelection.min, formattedSelection.max)
        )
    } else {
        null
    }

    LaunchedEffect(isExpressionFocused, isHoldingExpression, hasActiveSelection) {
        if (isExpressionFocused && !isHoldingExpression && !hasActiveSelection) {
            kotlinx.coroutines.delay(350L)
            currentOnReleaseCursorFocus()
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("calculator_display_surface")
            .pointerInput(showHistoryDragHandle, swipeDownThresholdPx) {
                if (showHistoryDragHandle) {
                    val touchSlop = viewConfiguration.touchSlop
                    val longPressTimeout = viewConfiguration.longPressTimeoutMillis
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        val startPos = down.position
                        val downTime = System.currentTimeMillis()
                        var isHoldSelection = false
                        var hasTriggered = false

                        while (true) {
                            val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            val dx = change.position.x - startPos.x
                            val dy = change.position.y - startPos.y
                            val moved = abs(dx) > touchSlop || abs(dy) > touchSlop
                            if (!moved && (System.currentTimeMillis() - downTime) >= longPressTimeout) {
                                isHoldSelection = true
                            }
                            if (!hasTriggered && !isHoldSelection && dy > swipeDownThresholdPx && dy > abs(dx) * 1.4f) {
                                hasTriggered = true
                                change.consume()
                                currentOnSwipeDownOpenHistory()
                                break
                            }
                        }
                    }
                }
            },
        color = keyColors.displaySurface,
        shape = RoundedCornerShape(28.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
        tonalElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onLongPress = { showContextMenu = true }
                    )
                }
                .padding(
                    start = if (isCompact) 10.dp else 14.dp,
                    end = if (isCompact) 4.dp else 8.dp,
                    top = if (isCompact) 4.dp else 8.dp,
                    bottom = if (isCompact) 6.dp else 10.dp
                )
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.Bottom,
                horizontalAlignment = Alignment.End
            ) {
                // Embedded top action row: Memory chip (left) + History & Settings icons (right)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 4.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = hasMemory,
                            enter = fadeIn(tween(180)) + scaleIn(
                                initialScale = 0.88f,
                                animationSpec = spring(dampingRatio = 0.72f, stiffness = 500f)
                            ),
                            exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.9f)
                        ) {
                            val memoryDesc = stringResource(R.string.cd_memory_indicator, formattedMemory)
                            val targetChipColor = if (memoryPulseHighlighted && memoryPulseEnabled) {
                                lerp(keyColors.memoryChipContainer, keyColors.memoryChipContent, 0.045f)
                            } else {
                                keyColors.memoryChipContainer
                            }
                            val animatedChipColor by animateColorAsState(
                                targetValue = targetChipColor,
                                animationSpec = tween(
                                    durationMillis = if (memoryPulseHighlighted) 90 else 260,
                                    easing = FastOutSlowInEasing
                                ),
                                label = "memory_chip_pulse_color"
                            )
                            Surface(
                                color = animatedChipColor,
                                shape = CircleShape,
                                tonalElevation = 0.dp,
                                shadowElevation = 0.dp,
                                modifier = Modifier
                                    .graphicsLayer {
                                        val s = memoryPulseScale.value
                                        scaleX = s
                                        scaleY = s
                                    }
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .combinedClickable(
                                        role = Role.Button,
                                        onClickLabel = stringResource(R.string.cd_memory_recall),
                                        onClick = {
                                            val controller = currentTactile
                                            if (controller != null) {
                                                controller.performHaptic(
                                                    enabled = currentHapticsEnabled,
                                                    effect = TactileEffect.TICK,
                                                    fallbackView = view
                                                )
                                            } else if (currentHapticsEnabled) {
                                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                            }
                                            onMemoryRecall()
                                        },
                                        onLongClickLabel = stringResource(R.string.cd_memory_clear),
                                        onLongClick = {
                                            val controller = currentTactile
                                            if (controller != null) {
                                                controller.performHaptic(
                                                    enabled = currentHapticsEnabled,
                                                    effect = TactileEffect.HEAVY_CLICK,
                                                    fallbackView = view
                                                )
                                            } else if (currentHapticsEnabled) {
                                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                            }
                                            onMemoryClear()
                                        }
                                    )
                                    .testTag("memory_indicator_chip")
                                    .semantics { contentDescription = memoryDesc }
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = stringResource(R.string.memory_indicator_format, formattedMemory),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Normal,
                                            fontFeatureSettings = TabularFeatures
                                        ),
                                        color = keyColors.memoryChipContent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    if (showHistoryButton) {
                        IconButton(
                            onClick = onOpenHistory,
                            modifier = Modifier.testTag("action_open_history")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = stringResource(R.string.cd_open_history),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .then(settingsTargetModifier)
                            .testTag("action_open_settings")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.cd_open_settings),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                // Inline Copy / Share / Select-all pill whenever part of the expression is selected
                Box(
                    modifier = Modifier
                        .weight(1f, fill = true)
                        .fillMaxWidth()
                        .padding(end = 10.dp),
                    contentAlignment = Alignment.BottomEnd
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = hasActiveSelection && selectedFormattedText != null,
                        enter = fadeIn(tween(150)) + scaleIn(
                            initialScale = 0.92f,
                            animationSpec = tween(150, easing = FastOutSlowInEasing)
                        ),
                        exit = fadeOut(tween(110))
                    ) {
                        SelectionActionPill(
                            onCopy = {
                                selectedFormattedText?.let { onDisplayCopy(it) }
                                val endPos = rawExpression.length
                                onSelectionChange(endPos, endPos)
                            },
                            onShare = {
                                selectedFormattedText?.let { onDisplayShare(it) }
                            },
                            onSelectAll = {
                                onSelectionChange(0, rawExpression.length)
                            }
                        )
                    }
                }

                // Expression field: hair-spaced binary operators + 3-stage GPU-smooth overflow:
                // 1) Continuous GPU graphicsLayer scale on a single line (56sp down to 30sp equivalent, zero text re-layout jitter)
                // 2) Wrap cleanly onto 2 lines (preferring breaks before operators via \u200B)
                // 3) Single-line horizontal scroll with subtle alpha edge fade masks
                val displayExprText = exprMapping.display
                val exprCd = if (formattedExpression.isEmpty()) {
                    stringResource(R.string.cd_display_empty)
                } else {
                    stringResource(R.string.cd_display_expression, formattedExpression)
                }
                val gestureHint = stringResource(R.string.cd_swipe_to_delete_hint)
                val exprWithHintCd = stringResource(R.string.cd_display_expression_with_hint, exprCd, gestureHint)
                val baseDisplayStyle = MaterialTheme.typography.displayLarge
                val exprFontFamily = fonts.displayWidth100
                val exprColor = if (isResultDisplayed) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 12.dp)
                        .testTag("expression_container")
                        .pointerInput(allowCursorFocus, error) {
                            if (!allowCursorFocus || error != CalculationError.NONE) {
                                isHoldingExpression = false
                                return@pointerInput
                            }
                            val touchSlop = viewConfiguration.touchSlop
                            val longPressTimeout = viewConfiguration.longPressTimeoutMillis
                            awaitEachGesture {
                                val down = awaitFirstDown(
                                    requireUnconsumed = false,
                                    pass = PointerEventPass.Initial
                                )
                                var movedBeforeHold = false
                                var releasedBeforeHold = false
                                val timedOut = withTimeoutOrNull(longPressTimeout) {
                                    while (true) {
                                        val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                        if (change == null || !change.pressed) {
                                            releasedBeforeHold = true
                                            break
                                        }
                                        if ((change.position - down.position).getDistance() > touchSlop) {
                                            movedBeforeHold = true
                                            break
                                        }
                                    }
                                } == null
                                if (timedOut && !movedBeforeHold && !releasedBeforeHold) {
                                    isHoldingExpression = true
                                    runCatching { displayFocusRequester.requestFocus() }
                                    try {
                                        while (true) {
                                            val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                            val change = event.changes.firstOrNull { it.id == down.id }
                                            if (change == null || !change.pressed) break
                                        }
                                    } finally {
                                        isHoldingExpression = false
                                    }
                                }
                            }
                        }
                        .semantics {
                            contentDescription = exprWithHintCd
                        },
                    contentAlignment = Alignment.CenterEnd
                ) {
                    val availableWidthPx = with(density) { maxWidth.toPx() }.roundToInt().coerceAtLeast(1)
                    val caretAllowancePx = with(density) { 10.dp.toPx() }
                    val layoutPlan = remember(
                        displayExprText,
                        isResultDisplayed,
                        isCompact,
                        availableWidthPx,
                        exprFontFamily
                    ) {
                        val compactScale = if (isCompact) 0.76f else 1f
                        val baseSingleSp = (if (isResultDisplayed) 26f else 56f) * compactScale
                        val minSingleSp = (if (isResultDisplayed) 22f else 30f) * compactScale
                        val minSingleScale = (minSingleSp / baseSingleSp).coerceIn(0.45f, 1f)
                        val singleLetterSpacing = if (isResultDisplayed) 0.sp else (-0.25).sp

                        if (displayExprText.isEmpty()) {
                            ExpressionLayoutPlan(
                                stage = ExpressionStage.SINGLE_LINE,
                                baseFontSizeSp = baseSingleSp,
                                gpuScale = 1f,
                                letterSpacingSp = singleLetterSpacing.value,
                                lineHeightMultiplier = 1.12f,
                                maxLines = 1
                            )
                        } else {
                            // Measure intrinsic single-line width ONCE at fixed baseSingleSp
                            val singleMeasured = textMeasurer.measure(
                                text = displayExprText,
                                style = baseDisplayStyle.copy(
                                    fontFamily = exprFontFamily,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = baseSingleSp.sp,
                                    lineHeight = (baseSingleSp * 1.12f).sp,
                                    letterSpacing = singleLetterSpacing,
                                    fontFeatureSettings = TabularFeatures
                                ),
                                softWrap = false,
                                maxLines = 1,
                                constraints = Constraints()
                            )
                            val intrinsicWidthPx = singleMeasured.size.width.toFloat() + caretAllowancePx
                            val targetSingleScale = if (intrinsicWidthPx <= availableWidthPx) {
                                1f
                            } else {
                                (availableWidthPx.toFloat() / intrinsicWidthPx)
                            }

                            if (targetSingleScale >= minSingleScale) {
                                ExpressionLayoutPlan(
                                    stage = ExpressionStage.SINGLE_LINE,
                                    baseFontSizeSp = baseSingleSp,
                                    gpuScale = targetSingleScale.coerceIn(minSingleScale, 1f),
                                    letterSpacingSp = singleLetterSpacing.value,
                                    lineHeightMultiplier = 1.12f,
                                    maxLines = 1
                                )
                            } else {
                                // Stage 2: Wrap cleanly onto 2 lines (breaking before operators via \u200B)
                                val twoLineCandidates = if (isResultDisplayed) {
                                    listOf(22f, 20f).map { (it * compactScale).coerceAtLeast(16f) }
                                } else {
                                    listOf(28f, 24f).map { (it * compactScale).coerceAtLeast(20f) }
                                }
                                var twoLinePlan: ExpressionLayoutPlan? = null
                                for (sizeSp in twoLineCandidates) {
                                    val measured = textMeasurer.measure(
                                        text = displayExprText,
                                        style = baseDisplayStyle.copy(
                                            fontFamily = exprFontFamily,
                                            fontWeight = FontWeight.Normal,
                                            fontSize = sizeSp.sp,
                                            lineHeight = (sizeSp * 1.14f).sp,
                                            letterSpacing = 0.sp,
                                            fontFeatureSettings = TabularFeatures
                                        ),
                                        softWrap = true,
                                        maxLines = 2,
                                        constraints = Constraints(
                                            maxWidth = (availableWidthPx - caretAllowancePx.roundToInt()).coerceAtLeast(1)
                                        )
                                    )
                                    if (!measured.didOverflowHeight && !measured.didOverflowWidth && measured.lineCount <= 2) {
                                        twoLinePlan = ExpressionLayoutPlan(
                                            stage = ExpressionStage.TWO_LINE,
                                            baseFontSizeSp = sizeSp,
                                            gpuScale = 1f,
                                            letterSpacingSp = 0f,
                                            lineHeightMultiplier = 1.14f,
                                            maxLines = 2
                                        )
                                        break
                                    }
                                }

                                // Stage 3: Horizontally scrollable single line with subtle edge fade masks
                                twoLinePlan ?: ExpressionLayoutPlan(
                                    stage = ExpressionStage.SCROLL_LINE,
                                    baseFontSizeSp = (if (isResultDisplayed) 20f else 24f) * compactScale.coerceAtLeast(0.84f),
                                    gpuScale = 1f,
                                    letterSpacingSp = 0f,
                                    lineHeightMultiplier = 1.12f,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Scale strictly via GPU graphicsLayer (never changing layout height or overshooting left):
                    // - Snap immediately when shrinking so newly entered digits fit at x >= 0 on frame 0 (no sawtooth bounce).
                    // - Ease smoothly upward when deleting with Backspace (expanding never clips).
                    val targetGpuScale = if (layoutPlan.stage == ExpressionStage.SINGLE_LINE) layoutPlan.gpuScale else 1f
                    val gpuScaleAnim = remember { Animatable(targetGpuScale) }
                    LaunchedEffect(layoutPlan.stage, targetGpuScale) {
                        if (layoutPlan.stage != ExpressionStage.SINGLE_LINE) {
                            gpuScaleAnim.snapTo(1f)
                        } else if (targetGpuScale < gpuScaleAnim.value) {
                            gpuScaleAnim.snapTo(targetGpuScale)
                        } else if (targetGpuScale > gpuScaleAnim.value) {
                            gpuScaleAnim.animateTo(
                                targetValue = targetGpuScale,
                                animationSpec = tween(durationMillis = 130, easing = FastOutSlowInEasing)
                            )
                        }
                    }

                    val fadeWidthPx = with(density) { 26.dp.toPx() }
                    var didHorizontalOverflow by remember { mutableStateOf(false) }

                    val exprVisualTransformation = remember(exprMapping) {
                        VisualTransformation { _ ->
                            TransformedText(
                                text = AnnotatedString(exprMapping.display),
                                offsetMapping = object : OffsetMapping {
                                    override fun originalToTransformed(offset: Int): Int {
                                        val idx = offset.coerceIn(0, exprMapping.formattedToDisplay.lastIndex)
                                        return exprMapping.formattedToDisplay[idx]
                                    }

                                    override fun transformedToOriginal(offset: Int): Int {
                                        val idx = offset.coerceIn(0, exprMapping.displayToFormatted.lastIndex)
                                        return exprMapping.displayToFormatted[idx]
                                    }
                                }
                            )
                        }
                    }

                    val noOpToolbar = remember { NoOpTextToolbar() }
                    val selectionColors = TextSelectionColors(
                        handleColor = MaterialTheme.colorScheme.primary,
                        backgroundColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
                    )
                    val fieldTextStyle = baseDisplayStyle.copy(
                        color = exprColor,
                        textAlign = TextAlign.End,
                        fontFamily = exprFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = layoutPlan.baseFontSizeSp.sp,
                        lineHeight = (layoutPlan.baseFontSizeSp * layoutPlan.lineHeightMultiplier).sp,
                        letterSpacing = layoutPlan.letterSpacingSp.sp,
                        fontFeatureSettings = TabularFeatures
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (layoutPlan.stage == ExpressionStage.SCROLL_LINE) {
                                    Modifier.clipToBounds()
                                } else {
                                    Modifier
                                }
                            )
                            .then(
                                if (layoutPlan.stage == ExpressionStage.SCROLL_LINE && didHorizontalOverflow) {
                                    Modifier
                                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                                        .drawWithContent {
                                            drawContent()
                                            val w = size.width
                                            if (w <= 0f) return@drawWithContent
                                            val edge = fadeWidthPx.coerceAtMost(w * 0.22f)
                                            val showLeftFade = formattedSelection.min > 0 || formattedSelection.max == exprMapping.formatted.length
                                            val showRightFade = formattedSelection.max < exprMapping.formatted.length
                                            if (showLeftFade) {
                                                drawRect(
                                                    brush = Brush.horizontalGradient(
                                                        colors = listOf(Color.Transparent, Color.Black),
                                                        startX = 0f,
                                                        endX = edge
                                                    ),
                                                    topLeft = Offset.Zero,
                                                    size = size.copy(width = edge),
                                                    blendMode = BlendMode.DstIn
                                                )
                                            }
                                            if (showRightFade) {
                                                drawRect(
                                                    brush = Brush.horizontalGradient(
                                                        colors = listOf(Color.Black, Color.Transparent),
                                                        startX = w - edge,
                                                        endX = w
                                                    ),
                                                    topLeft = Offset(w - edge, 0f),
                                                    size = size.copy(width = edge),
                                                    blendMode = BlendMode.DstIn
                                                )
                                            }
                                        }
                                } else {
                                    Modifier
                                }
                            )
                            .layout { measurable, constraints ->
                                val unboundedSingle = layoutPlan.stage == ExpressionStage.SINGLE_LINE
                                val childConstraints = if (unboundedSingle) {
                                    constraints.copy(
                                        minWidth = availableWidthPx,
                                        maxWidth = Constraints.Infinity
                                    )
                                } else {
                                    constraints.copy(
                                        minWidth = availableWidthPx,
                                        maxWidth = availableWidthPx
                                    )
                                }
                                val placeable = measurable.measure(childConstraints)
                                val fixedHeight = placeable.height.coerceAtLeast(1)
                                layout(availableWidthPx, fixedHeight) {
                                    val x = availableWidthPx - placeable.width
                                    if (unboundedSingle) {
                                        val s = gpuScaleAnim.value.coerceIn(0.42f, 1f)
                                        placeable.placeWithLayer(x, 0) {
                                            transformOrigin = TransformOrigin(1f, 0.5f)
                                            scaleX = s
                                            scaleY = s
                                        }
                                    } else {
                                        placeable.placeRelative(x, 0)
                                    }
                                }
                            },
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        InterceptPlatformTextInput(
                            interceptor = { _, _ -> awaitCancellation() }
                        ) {
                            CompositionLocalProvider(
                                LocalTextToolbar provides noOpToolbar,
                                LocalTextSelectionColors provides selectionColors
                            ) {
                                BasicTextField(
                                    value = TextFieldValue(
                                        text = exprMapping.formatted,
                                        selection = formattedSelection
                                    ),
                                    onValueChange = { updated ->
                                        // Only accept cursor/selection updates; characters come strictly from keypad/hardware/paste.
                                        val s = exprMapping.formattedToCanonical[
                                            updated.selection.start.coerceIn(0, exprMapping.formattedToCanonical.lastIndex)
                                        ]
                                        val e = exprMapping.formattedToCanonical[
                                            updated.selection.end.coerceIn(0, exprMapping.formattedToCanonical.lastIndex)
                                        ]
                                        onSelectionChange(s, e)
                                    },
                                    textStyle = fieldTextStyle,
                                    singleLine = layoutPlan.stage == ExpressionStage.SCROLL_LINE,
                                    maxLines = layoutPlan.maxLines,
                                    visualTransformation = exprVisualTransformation,
                                    cursorBrush = if (
                                        isHoldingExpression &&
                                        allowCursorFocus &&
                                        error == CalculationError.NONE &&
                                        (exprMapping.formatted.isNotEmpty() || !isResultDisplayed)
                                    ) {
                                        SolidColor(MaterialTheme.colorScheme.primary)
                                    } else {
                                        SolidColor(Color.Transparent)
                                    },
                                    onTextLayout = { result ->
                                        didHorizontalOverflow = result.didOverflowWidth
                                    },
                                    decorationBox = { innerTextField ->
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(end = 3.dp),
                                            contentAlignment = Alignment.CenterEnd
                                        ) {
                                            if (exprMapping.formatted.isEmpty() && !isResultDisplayed && error == CalculationError.NONE) {
                                                Text(
                                                    text = "0",
                                                    style = fieldTextStyle.copy(
                                                        color = exprColor.copy(alpha = 0.72f)
                                                    ),
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.padding(end = 3.dp)
                                                )
                                            }
                                            innerTextField()
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(displayFocusRequester)
                                        .onFocusChanged { isExpressionFocused = it.isFocused }
                                        .testTag("expression_text")
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Result / live preview / error row with TalkBack live region and tap-to-copy
                val primaryResultText = when {
                    error != CalculationError.NONE -> errorMessage
                    isResultDisplayed -> displayResult
                    livePreview.isNotEmpty() -> livePreview
                    else -> ""
                }
                val isErrorState = error != CalculationError.NONE
                val resultCd = if (primaryResultText.isNotEmpty()) {
                    stringResource(R.string.cd_display_result, primaryResultText)
                } else {
                    ""
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = if (isCompact) 8.dp else 12.dp)
                        .heightIn(min = if (isCompact) 42.dp else 58.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .then(
                            if (primaryResultText.isNotEmpty() && !isErrorState) {
                                Modifier.clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(bounded = true),
                                    onClickLabel = stringResource(R.string.hint_tap_to_copy),
                                    onClick = {
                                        val controller = currentTactile
                                        if (controller != null) {
                                            controller.performHaptic(
                                                enabled = currentHapticsEnabled,
                                                effect = TactileEffect.TICK,
                                                fallbackView = view
                                            )
                                        } else if (currentHapticsEnabled) {
                                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                        }
                                        onResultCopy()
                                    }
                                )
                            } else {
                                Modifier
                            }
                        )
                        .semantics {
                            liveRegion = LiveRegionMode.Polite
                            if (resultCd.isNotEmpty()) contentDescription = resultCd
                        }
                        .testTag("result_container"),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    AnimatedContent(
                        targetState = Triple(primaryResultText, isResultDisplayed, isErrorState),
                        transitionSpec = {
                            fadeIn(animationSpec = tween(160)) togetherWith fadeOut(animationSpec = tween(100))
                        },
                        label = "result_fade"
                    ) { (text, finalShown, errShown) ->
                        if (text.isNotEmpty()) {
                            val resultScale = if (isCompact) 0.74f else 1f
                            val resultFontSize = (when {
                                errShown -> 24f
                                finalShown && text.length <= 10 -> 50f
                                finalShown && text.length <= 14 -> 38f
                                finalShown -> 30f
                                else -> 28f
                            } * resultScale).coerceAtLeast(16f).sp
                            val resultLetterSpacing = when {
                                errShown -> 0.sp
                                finalShown && resultFontSize.value >= 44f -> (-0.7).sp
                                finalShown -> (-0.25).sp
                                else -> 0.sp
                            }
                            Text(
                                text = text,
                                color = when {
                                    errShown -> MaterialTheme.colorScheme.error
                                    finalShown -> MaterialTheme.colorScheme.onSurface
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.92f)
                                },
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.End,
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontFamily = if (errShown) fonts.ui else fonts.displayWidth100,
                                    fontWeight = if (errShown) FontWeight.Medium else FontWeight.Normal,
                                    fontSize = resultFontSize,
                                    lineHeight = (resultFontSize.value * 1.1f).sp,
                                    letterSpacing = resultLetterSpacing,
                                    fontFeatureSettings = TabularFeatures
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("result_text")
                            )
                        }
                    }
                }

                if (showHistoryDragHandle) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.outlineVariant)
                        )
                    }
                }
            }

            // Long-press Copy / Share / Paste dropdown menu
            DropdownMenu(
                expanded = showContextMenu,
                onDismissRequest = { showContextMenu = false }
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.menu_copy)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = null
                        )
                    },
                    onClick = {
                        showContextMenu = false
                        onDisplayCopy(selectedFormattedText)
                    },
                    modifier = Modifier.testTag("display_menu_copy")
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.menu_share)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null
                        )
                    },
                    onClick = {
                        showContextMenu = false
                        onDisplayShare(selectedFormattedText)
                    },
                    modifier = Modifier.testTag("display_menu_share")
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.menu_paste)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.ContentPaste,
                            contentDescription = null
                        )
                    },
                    onClick = {
                        showContextMenu = false
                        onDisplayPaste()
                    },
                    modifier = Modifier.testTag("display_menu_paste")
                )
            }
        }
    }
}

@Composable
private fun SelectionActionPill(
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onSelectAll: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        tonalElevation = 2.dp,
        shadowElevation = 2.dp,
        modifier = Modifier.testTag("selection_action_pill")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(horizontal = 6.dp)
        ) {
            SelectionActionButton(
                icon = Icons.Rounded.ContentCopy,
                label = stringResource(R.string.menu_copy),
                onClick = onCopy,
                tag = "selection_copy_button"
            )
            SelectionActionButton(
                icon = Icons.Rounded.Share,
                label = stringResource(R.string.menu_share),
                onClick = onShare,
                tag = "selection_share_button"
            )
            SelectionActionButton(
                icon = Icons.Rounded.SelectAll,
                label = stringResource(R.string.menu_select_all),
                onClick = onSelectAll,
                tag = "selection_select_all_button"
            )
        }
    }
}

@Composable
private fun SelectionActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

private class NoOpTextToolbar : TextToolbar {
    override val status: TextToolbarStatus = TextToolbarStatus.Hidden
    override fun showMenu(
        rect: Rect,
        onCopyRequested: (() -> Unit)?,
        onPasteRequested: (() -> Unit)?,
        onCutRequested: (() -> Unit)?,
        onSelectAllRequested: (() -> Unit)?
    ) = Unit

    override fun hide() = Unit
}

private enum class ExpressionStage {
    SINGLE_LINE,
    TWO_LINE,
    SCROLL_LINE
}

private data class ExpressionLayoutPlan(
    val stage: ExpressionStage,
    val baseFontSizeSp: Float,
    val gpuScale: Float,
    val letterSpacingSp: Float,
    val lineHeightMultiplier: Float,
    val maxLines: Int
)

private val SWIPE_DOWN_HISTORY_THRESHOLD = 48.dp
