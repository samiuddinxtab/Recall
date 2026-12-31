package com.example.ui.components

import android.os.SystemClock
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.NumberFormatter
import com.example.domain.SecondaryKeyAction
import com.example.ui.CalculatorAction
import com.example.ui.theme.LocalCalculatorKeyColors
import com.example.ui.theme.OutfitFontFamily

/**
 * Flat, tactile calculator keypad.
 * Every keycap renders with zero drop shadow and zero elevation, relying on crisp 1px hairline
 * borders, Braun-style subtle top-edge inner highlights, tonal surface separation, a snappy
 * 0.96x press scale with instant fill shift, and immediate touch-down haptics/sound.
 */
@Composable
fun CalculatorKeypad(
    decimalSeparator: Char,
    secondaryKeyAction: SecondaryKeyAction,
    isCalculationEmpty: Boolean,
    showAllClear: Boolean,
    hapticsEnabled: Boolean,
    soundEnabled: Boolean,
    compactHeight: Boolean,
    onAction: (CalculatorAction) -> Unit,
    modifier: Modifier = Modifier,
    memoryRowTargetModifier: Modifier = Modifier,
    equalsTargetModifier: Modifier = Modifier
) {
    val view = LocalView.current
    val tactile = LocalTactileFeedback.current
    val keyColors = LocalCalculatorKeyColors.current
    val rowSpacing = if (compactHeight) 6.dp else 8.dp
    val colSpacing = if (compactHeight) 6.dp else 8.dp
    var lastEmptyEqualsTapMillis by remember { mutableLongStateOf(-1L) }
    LaunchedEffect(isCalculationEmpty) {
        if (!isCalculationEmpty) {
            lastEmptyEqualsTapMillis = -1L
        }
    }
    val currentIsEmpty by rememberUpdatedState(isCalculationEmpty)
    val currentOnAction by rememberUpdatedState(onAction)
    val currentHaptics by rememberUpdatedState(hapticsEnabled)
    val currentSound by rememberUpdatedState(soundEnabled)

    // Gently cap font scaling inside compact keycaps so labels stay unclipped on 360dp screens at 200% font scale.
    val systemFontScale = LocalDensity.current.fontScale
    val keyScaleFactor = remember(systemFontScale) {
        if (systemFontScale > 1.3f) 1.3f / systemFontScale else 1f
    }

    val triggerFeedback: (TactileEffect, Boolean) -> Unit = remember(view, tactile) {
        { effect, accentSound ->
            if (tactile != null) {
                tactile.triggerKey(
                    hapticsEnabled = currentHaptics,
                    soundEnabled = currentSound,
                    effect = effect,
                    accentSound = accentSound,
                    fallbackView = view
                )
            } else if (currentHaptics) {
                val fallback = when (effect) {
                    TactileEffect.HEAVY_CLICK -> HapticFeedbackConstants.LONG_PRESS
                    TactileEffect.BOUNDARY -> HapticFeedbackConstants.CLOCK_TICK
                    else -> HapticFeedbackConstants.KEYBOARD_TAP
                }
                view.performHapticFeedback(fallback)
            }
        }
    }
    val triggerTap: () -> Unit = remember(triggerFeedback) {
        { triggerFeedback(TactileEffect.TICK, false) }
    }
    val triggerAccentTap: () -> Unit = remember(triggerFeedback) {
        { triggerFeedback(TactileEffect.CLICK, true) }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth()
    ) {
        val totalRows = 6 // 1 memory row + 5 main keypad rows (equal slot heights)
        val gapCount = totalRows - 1
        val availableKeyHeight = (maxHeight - rowSpacing * gapCount).coerceAtLeast(0.dp)
        val rowKeyHeight = availableKeyHeight / totalRows
        val keyWidth = (maxWidth - colSpacing * 3).coerceAtLeast(0.dp) / 4f
        val minKeyDim = minOf(keyWidth, rowKeyHeight)
        val squircleCorner = (minKeyDim * 0.30f).coerceIn(14.dp, 28.dp)
        val memorySquircleCorner = squircleCorner * MEMORY_KEY_SCALE

        // Unified, proportionate typography scale anchored to the main digit keycap dimensions.
        val baseKeyFontValue = minOf(rowKeyHeight.value * 0.44f, keyWidth.value * 0.42f)
            .coerceIn(if (compactHeight) 24f else 28f, if (compactHeight) 32f else 36f)
        val singleGlyphFontSize = (baseKeyFontValue * keyScaleFactor).sp
        val pairGlyphFontSize = (baseKeyFontValue * 0.86f * keyScaleFactor).sp
        val parensFontSize = (baseKeyFontValue * 0.84f * keyScaleFactor).sp
        val decimalLegendSize = (baseKeyFontValue * 0.54f * keyScaleFactor).sp
        val backspaceIconSize = (baseKeyFontValue * 0.90f).dp

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(rowSpacing)
        ) {
            // Memory row: 4 static accent keycaps scaled to 95% of all other buttons, centered in each column
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .then(memoryRowTargetModifier),
                horizontalArrangement = Arrangement.spacedBy(colSpacing)
            ) {
                MemoryKeyCell(
                    label = stringResource(R.string.key_mc),
                    contentDesc = stringResource(R.string.cd_memory_clear),
                    tag = "key_mc",
                    fontSize = pairGlyphFontSize,
                    cornerRadius = memorySquircleCorner,
                    onPressDown = triggerAccentTap,
                    onClick = { onAction(CalculatorAction.MemoryClear) },
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                MemoryKeyCell(
                    label = stringResource(R.string.key_m_plus),
                    contentDesc = stringResource(R.string.cd_memory_add),
                    tag = "key_m_plus",
                    fontSize = pairGlyphFontSize,
                    cornerRadius = memorySquircleCorner,
                    onPressDown = triggerAccentTap,
                    onClick = { onAction(CalculatorAction.MemoryAdd) },
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                MemoryKeyCell(
                    label = stringResource(R.string.key_m_minus),
                    contentDesc = stringResource(R.string.cd_memory_subtract),
                    tag = "key_m_minus",
                    fontSize = pairGlyphFontSize,
                    cornerRadius = memorySquircleCorner,
                    onPressDown = triggerAccentTap,
                    onClick = { onAction(CalculatorAction.MemorySubtract) },
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                MemoryKeyCell(
                    label = stringResource(R.string.key_mr),
                    contentDesc = stringResource(R.string.cd_memory_recall),
                    tag = "key_mr",
                    fontSize = pairGlyphFontSize,
                    cornerRadius = memorySquircleCorner,
                    onPressDown = triggerAccentTap,
                    onClick = { onAction(CalculatorAction.MemoryRecall) },
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }

            // Row 1: AC/C | ( ) or +/− | % | ÷
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(colSpacing)
            ) {
                CalcKeyButton(
                    label = stringResource(if (showAllClear) R.string.key_all_clear else R.string.key_clear),
                    contentDesc = stringResource(if (showAllClear) R.string.cd_key_all_clear else R.string.cd_key_clear),
                    tag = "key_clear",
                    containerColor = keyColors.clearContainer,
                    contentColor = keyColors.clearContent,
                    fontSize = if (showAllClear) pairGlyphFontSize else singleGlyphFontSize,
                    fontWeight = FontWeight.SemiBold,
                    cornerRadius = squircleCorner,
                    onPressDown = triggerAccentTap,
                    onClick = { onAction(CalculatorAction.ClearAll) },
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                when (secondaryKeyAction) {
                    SecondaryKeyAction.PARENTHESES -> {
                        CalcKeyButton(
                            label = stringResource(R.string.key_parentheses),
                            contentDesc = stringResource(R.string.cd_key_parentheses),
                            tag = "key_parentheses",
                            containerColor = keyColors.utilityContainer,
                            contentColor = keyColors.utilityContent,
                            fontSize = parensFontSize,
                            letterSpacing = (-0.5).sp,
                            fontWeight = FontWeight.Medium,
                            cornerRadius = squircleCorner,
                            onPressDown = triggerAccentTap,
                            onClick = { onAction(CalculatorAction.Parenthesis) },
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                    SecondaryKeyAction.PLUS_MINUS -> {
                        CalcKeyButton(
                            label = stringResource(R.string.key_plus_minus),
                            contentDesc = stringResource(R.string.cd_key_plus_minus),
                            tag = "key_plus_minus",
                            containerColor = keyColors.utilityContainer,
                            contentColor = keyColors.utilityContent,
                            fontSize = pairGlyphFontSize,
                            fontWeight = FontWeight.Medium,
                            cornerRadius = squircleCorner,
                            onPressDown = triggerAccentTap,
                            onClick = { onAction(CalculatorAction.ToggleSign) },
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                    }
                }
                CalcKeyButton(
                    label = stringResource(R.string.key_percent),
                    contentDesc = stringResource(R.string.cd_key_percent),
                    tag = "key_percent",
                    containerColor = keyColors.utilityContainer,
                    contentColor = keyColors.utilityContent,
                    fontSize = singleGlyphFontSize,
                    fontWeight = FontWeight.Medium,
                    cornerRadius = squircleCorner,
                    onPressDown = triggerAccentTap,
                    onClick = { onAction(CalculatorAction.Percent) },
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                CalcKeyButton(
                    label = stringResource(R.string.key_divide),
                    contentDesc = stringResource(R.string.cd_key_divide),
                    tag = "key_divide",
                    containerColor = keyColors.operatorContainer,
                    contentColor = keyColors.operatorContent,
                    fontSize = singleGlyphFontSize,
                    fontWeight = FontWeight.Medium,
                    cornerRadius = squircleCorner,
                    onPressDown = triggerAccentTap,
                    onClick = { onAction(CalculatorAction.Operator(NumberFormatter.CHAR_DIVIDE)) },
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }

            // Row 2: 7 | 8 | 9 | ×
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(colSpacing)
            ) {
                DigitKey('7', singleGlyphFontSize, squircleCorner, triggerTap, onAction, Modifier.weight(1f).fillMaxHeight())
                DigitKey('8', singleGlyphFontSize, squircleCorner, triggerTap, onAction, Modifier.weight(1f).fillMaxHeight())
                DigitKey('9', singleGlyphFontSize, squircleCorner, triggerTap, onAction, Modifier.weight(1f).fillMaxHeight())
                CalcKeyButton(
                    label = stringResource(R.string.key_multiply),
                    contentDesc = stringResource(R.string.cd_key_multiply),
                    tag = "key_multiply",
                    containerColor = keyColors.operatorContainer,
                    contentColor = keyColors.operatorContent,
                    fontSize = singleGlyphFontSize,
                    fontWeight = FontWeight.Medium,
                    cornerRadius = squircleCorner,
                    onPressDown = triggerAccentTap,
                    onClick = { onAction(CalculatorAction.Operator(NumberFormatter.CHAR_MULTIPLY)) },
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }

            // Row 3: 4 | 5 | 6 | −
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(colSpacing)
            ) {
                DigitKey('4', singleGlyphFontSize, squircleCorner, triggerTap, onAction, Modifier.weight(1f).fillMaxHeight())
                DigitKey('5', singleGlyphFontSize, squircleCorner, triggerTap, onAction, Modifier.weight(1f).fillMaxHeight())
                DigitKey('6', singleGlyphFontSize, squircleCorner, triggerTap, onAction, Modifier.weight(1f).fillMaxHeight())
                CalcKeyButton(
                    label = stringResource(R.string.key_subtract),
                    contentDesc = stringResource(R.string.cd_key_subtract),
                    tag = "key_subtract",
                    containerColor = keyColors.operatorContainer,
                    contentColor = keyColors.operatorContent,
                    fontSize = singleGlyphFontSize,
                    fontWeight = FontWeight.Medium,
                    cornerRadius = squircleCorner,
                    onPressDown = triggerAccentTap,
                    onClick = { onAction(CalculatorAction.Operator(NumberFormatter.CHAR_MINUS)) },
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }

            // Row 4: 1 | 2 | 3 | +
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(colSpacing)
            ) {
                DigitKey('1', singleGlyphFontSize, squircleCorner, triggerTap, onAction, Modifier.weight(1f).fillMaxHeight())
                DigitKey('2', singleGlyphFontSize, squircleCorner, triggerTap, onAction, Modifier.weight(1f).fillMaxHeight())
                DigitKey('3', singleGlyphFontSize, squircleCorner, triggerTap, onAction, Modifier.weight(1f).fillMaxHeight())
                CalcKeyButton(
                    label = stringResource(R.string.key_add),
                    contentDesc = stringResource(R.string.cd_key_add),
                    tag = "key_add",
                    containerColor = keyColors.operatorContainer,
                    contentColor = keyColors.operatorContent,
                    fontSize = singleGlyphFontSize,
                    fontWeight = FontWeight.Medium,
                    cornerRadius = squircleCorner,
                    onPressDown = triggerAccentTap,
                    onClick = { onAction(CalculatorAction.Operator(NumberFormatter.CHAR_PLUS)) },
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }

            // Row 5: 00 | 0 (long-press decimal) | ⌫ (long-press clears) | =
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(colSpacing)
            ) {
                CalcKeyButton(
                    label = stringResource(R.string.key_double_zero),
                    contentDesc = stringResource(R.string.cd_key_double_zero),
                    tag = "key_00",
                    containerColor = keyColors.digitContainer,
                    contentColor = keyColors.digitContent,
                    fontSize = pairGlyphFontSize,
                    fontWeight = FontWeight.Medium,
                    cornerRadius = squircleCorner,
                    onPressDown = triggerTap,
                    onClick = { onAction(CalculatorAction.DoubleZero) },
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                CalcKeyButton(
                    label = null,
                    contentDesc = stringResource(R.string.cd_key_zero_decimal),
                    tag = "key_0",
                    containerColor = keyColors.digitContainer,
                    contentColor = keyColors.digitContent,
                    fontSize = singleGlyphFontSize,
                    fontWeight = FontWeight.Medium,
                    cornerRadius = squircleCorner,
                    onPressDown = triggerTap,
                    onClick = { onAction(CalculatorAction.Digit('0')) },
                    onLongClickLabel = stringResource(R.string.cd_key_decimal),
                    onLongClick = {
                        triggerFeedback(TactileEffect.HEAVY_CLICK, false)
                        onAction(CalculatorAction.Decimal)
                    },
                    iconContent = {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Text(
                                text = "0",
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = singleGlyphFontSize,
                                color = keyColors.digitContent,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.align(Alignment.Center)
                            )
                            Text(
                                text = decimalSeparator.toString(),
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = decimalLegendSize,
                                color = keyColors.digitContent.copy(alpha = 0.68f),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(
                                        end = if (compactHeight) 8.dp else 11.dp,
                                        bottom = if (compactHeight) 5.dp else 7.dp
                                    )
                            )
                        }
                    },
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                CalcKeyButton(
                    label = null,
                    contentDesc = stringResource(R.string.cd_key_backspace),
                    tag = "key_backspace",
                    containerColor = keyColors.digitContainer,
                    contentColor = keyColors.digitContent,
                    fontSize = singleGlyphFontSize,
                    fontWeight = FontWeight.Medium,
                    cornerRadius = squircleCorner,
                    onPressDown = triggerTap,
                    onClick = { onAction(CalculatorAction.Backspace) },
                    onLongClickLabel = stringResource(R.string.cd_key_all_clear),
                    onLongClick = {
                        triggerFeedback(TactileEffect.HEAVY_CLICK, true)
                        onAction(CalculatorAction.ClearAll)
                    },
                    iconContent = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Backspace,
                            contentDescription = null,
                            tint = keyColors.digitContent,
                            modifier = Modifier.size(backspaceIconSize)
                        )
                    },
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                CalcKeyButton(
                    label = stringResource(R.string.key_equals),
                    contentDesc = if (isCalculationEmpty) {
                        stringResource(R.string.cd_key_equals_one_handed_hint)
                    } else {
                        stringResource(R.string.cd_key_equals)
                    },
                    tag = "key_equals",
                    containerColor = keyColors.equalsContainer,
                    contentColor = keyColors.equalsContent,
                    fontSize = singleGlyphFontSize,
                    fontWeight = FontWeight.Bold,
                    cornerRadius = squircleCorner,
                    onPressDown = triggerAccentTap,
                    onClick = {
                        if (currentIsEmpty) {
                            val now = SystemClock.uptimeMillis()
                            val elapsed = now - lastEmptyEqualsTapMillis
                            if (lastEmptyEqualsTapMillis >= 0L && elapsed in 0L..DOUBLE_TAP_WINDOW_MS) {
                                lastEmptyEqualsTapMillis = -1L
                                triggerFeedback(TactileEffect.HEAVY_CLICK, true)
                                currentOnAction(CalculatorAction.ToggleOneHandedMode)
                            } else {
                                lastEmptyEqualsTapMillis = now
                                currentOnAction(CalculatorAction.Equals)
                            }
                        } else {
                            lastEmptyEqualsTapMillis = -1L
                            currentOnAction(CalculatorAction.Equals)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .then(equalsTargetModifier)
                )
            }
        }
    }
}

private const val DOUBLE_TAP_WINDOW_MS = 420L
private const val MEMORY_KEY_SCALE = 0.95f
private const val PRESSED_KEY_SCALE = 0.96f
private const val PRESS_DOWN_DURATION_MS = 65
private const val PRESS_UP_DURATION_MS = 90

@Composable
private fun MemoryKeyCell(
    label: String,
    contentDesc: String,
    tag: String,
    fontSize: TextUnit,
    cornerRadius: Dp,
    onPressDown: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val keyColors = LocalCalculatorKeyColors.current
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        CalcKeyButton(
            label = label,
            contentDesc = contentDesc,
            tag = tag,
            containerColor = keyColors.memoryContainer,
            contentColor = keyColors.memoryContent,
            fontSize = fontSize,
            fontWeight = FontWeight.SemiBold,
            cornerRadius = cornerRadius,
            onPressDown = onPressDown,
            onClick = onClick,
            modifier = Modifier.fillMaxSize(MEMORY_KEY_SCALE)
        )
    }
}

@Composable
private fun DigitKey(
    digit: Char,
    fontSize: TextUnit,
    cornerRadius: Dp,
    onPressDown: () -> Unit,
    onAction: (CalculatorAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val keyColors = LocalCalculatorKeyColors.current
    CalcKeyButton(
        label = digit.toString(),
        contentDesc = stringResource(R.string.cd_digit_format, digit.toString()),
        tag = "key_$digit",
        containerColor = keyColors.digitContainer,
        contentColor = keyColors.digitContent,
        fontSize = fontSize,
        fontWeight = FontWeight.Medium,
        cornerRadius = cornerRadius,
        onPressDown = onPressDown,
        onClick = { onAction(CalculatorAction.Digit(digit)) },
        modifier = modifier
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CalcKeyButton(
    label: String?,
    contentDesc: String,
    tag: String,
    containerColor: Color,
    contentColor: Color,
    fontSize: TextUnit,
    fontWeight: FontWeight,
    cornerRadius: Dp,
    onPressDown: () -> Unit,
    onClick: () -> Unit,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    onLongClickLabel: String? = null,
    onLongClick: (() -> Unit)? = null,
    iconContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val currentOnPressDown by rememberUpdatedState(onPressDown)
    var pressFeedbackFired by remember { mutableStateOf(false) }

    // Fire haptic and sound immediately on touch-down rather than waiting for release.
    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    pressFeedbackFired = true
                    currentOnPressDown()
                }
                is PressInteraction.Cancel -> {
                    pressFeedbackFired = false
                }
            }
        }
    }

    val scale by animateFloatAsState(
        targetValue = if (isPressed) PRESSED_KEY_SCALE else 1f,
        animationSpec = tween(
            durationMillis = if (isPressed) PRESS_DOWN_DURATION_MS else PRESS_UP_DURATION_MS,
            easing = FastOutSlowInEasing
        ),
        label = "key_scale"
    )

    val isDarkCanvas = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val keyStyle = remember(containerColor, isDarkCanvas) {
        val isLightFill = containerColor.luminance() > 0.5f
        val chroma = maxOf(containerColor.red, containerColor.green, containerColor.blue) -
            minOf(containerColor.red, containerColor.green, containerColor.blue)
        val isSaturatedAccent = !isLightFill && chroma > 0.22f
        when {
            isLightFill -> FlatKeyStyle(
                pressedFill = lerp(containerColor, Color.Black, 0.08f),
                borderResting = lerp(containerColor, Color.Black, 0.16f),
                borderPressed = lerp(containerColor, Color.Black, 0.24f),
                topHighlight = Color.White.copy(alpha = 0.72f)
            )
            isSaturatedAccent -> FlatKeyStyle(
                pressedFill = if (isDarkCanvas) {
                    lerp(containerColor, Color.White, 0.14f)
                } else {
                    lerp(containerColor, Color.Black, 0.14f)
                },
                borderResting = if (isDarkCanvas) {
                    lerp(containerColor, Color.White, 0.20f)
                } else {
                    lerp(containerColor, Color.Black, 0.24f)
                },
                borderPressed = if (isDarkCanvas) {
                    lerp(containerColor, Color.White, 0.28f)
                } else {
                    lerp(containerColor, Color.Black, 0.32f)
                },
                topHighlight = Color.White.copy(alpha = 0.24f)
            )
            else -> FlatKeyStyle(
                pressedFill = lerp(containerColor, Color.White, 0.12f),
                borderResting = lerp(containerColor, Color.White, 0.14f),
                borderPressed = lerp(containerColor, Color.White, 0.22f),
                topHighlight = Color.White.copy(alpha = 0.12f)
            )
        }
    }

    val activeFill = if (isPressed) keyStyle.pressedFill else containerColor
    val activeBorder = if (isPressed) keyStyle.borderPressed else keyStyle.borderResting

    Surface(
        modifier = modifier
            .scale(scale)
            .testTag(tag)
            .semantics { contentDescription = contentDesc },
        shape = RoundedCornerShape(cornerRadius),
        color = activeFill,
        contentColor = contentColor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    drawContent()
                    val strokePx = 1f
                    val cornerPx = cornerRadius.toPx()
                    val outerInset = strokePx * 0.5f
                    // Crisp 1px outer hairline border defining the flat keycap perimeter.
                    drawRoundRect(
                        color = activeBorder,
                        topLeft = Offset(outerInset, outerInset),
                        size = Size(
                            (size.width - strokePx).coerceAtLeast(0f),
                            (size.height - strokePx).coerceAtLeast(0f)
                        ),
                        cornerRadius = CornerRadius(
                            (cornerPx - outerInset).coerceAtLeast(0f),
                            (cornerPx - outerInset).coerceAtLeast(0f)
                        ),
                        style = Stroke(width = strokePx)
                    )
                    // Subtle Braun-style 1px top-edge inner highlight that disappears on press.
                    if (!isPressed) {
                        val innerInset = strokePx * 1.5f
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                0.0f to keyStyle.topHighlight,
                                0.36f to Color.Transparent
                            ),
                            topLeft = Offset(innerInset, innerInset),
                            size = Size(
                                (size.width - innerInset * 2f).coerceAtLeast(0f),
                                (size.height - innerInset * 2f).coerceAtLeast(0f)
                            ),
                            cornerRadius = CornerRadius(
                                (cornerPx - innerInset).coerceAtLeast(0f),
                                (cornerPx - innerInset).coerceAtLeast(0f)
                            ),
                            style = Stroke(width = strokePx)
                        )
                    }
                }
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true, color = contentColor.copy(alpha = 0.08f)),
                    role = Role.Button,
                    onClick = {
                        // Fallback for semantic-only TalkBack activations that bypass PressInteraction.
                        if (!pressFeedbackFired) {
                            currentOnPressDown()
                        }
                        pressFeedbackFired = false
                        onClick()
                    },
                    onLongClickLabel = onLongClickLabel,
                    onLongClick = onLongClick
                )
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            if (iconContent != null) {
                iconContent()
            } else if (label != null) {
                Text(
                    text = label,
                    fontFamily = OutfitFontFamily,
                    fontWeight = fontWeight,
                    fontSize = fontSize,
                    letterSpacing = letterSpacing,
                    color = contentColor,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip
                )
            }
        }
    }
}

private data class FlatKeyStyle(
    val pressedFill: Color,
    val borderResting: Color,
    val borderPressed: Color,
    val topHighlight: Color
)
