package com.example.ui.components

import android.os.SystemClock
import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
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
import com.example.ui.theme.KeycapFaceStyle
import com.example.ui.theme.LocalCalculatorFonts
import com.example.ui.theme.LocalCalculatorKeyColors

/**
 * Calculator keypad.
 * Standard themes render flat, borderless tonal keycaps with zero shadow/borders and ripple feedback.
 * The curated [com.example.domain.ThemeMode.TACTILE_KEYCAP] theme activates 3D extruded squircle
 * keycaps with gradient faces, top bevel rims, compressing shadows, custom vector operator glyphs,
 * and ripple-free mechanical press travel.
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
    useVectorKeycapGlyphs: Boolean = true,
    separateDecimalKey: Boolean = false,
    memoryRowTargetModifier: Modifier = Modifier,
    equalsTargetModifier: Modifier = Modifier
) {
    val view = LocalView.current
    val tactile = LocalTactileFeedback.current
    val keyColors = LocalCalculatorKeyColors.current
    val fonts = LocalCalculatorFonts.current
    val keycap3D = keyColors.keycap3D
    val isKeycapTheme = keycap3D != null
    val rowSpacing = when {
        isKeycapTheme -> if (compactHeight) 8.dp else 12.dp
        compactHeight -> 6.dp
        else -> 8.dp
    }
    val colSpacing = when {
        isKeycapTheme -> if (compactHeight) 8.dp else 12.dp
        compactHeight -> 6.dp
        else -> 8.dp
    }
    val keycapSkirtDepth = if (compactHeight) 4.dp else 5.dp
    val memorySkirtDepth = if (compactHeight) 3.5.dp else 4.dp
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
        val squircleCorner = if (isKeycapTheme) {
            (minKeyDim * 0.34f).coerceIn(18.dp, 30.dp)
        } else {
            (minKeyDim * 0.30f).coerceIn(14.dp, 28.dp)
        }
        val memorySquircleCorner = squircleCorner * MEMORY_KEY_SCALE

        // Optically calibrated Google Sans Flex typography:
        // In Google Sans Flex v6.000, digits span ~1464/2000 UPEM while + − × ÷ = span only 534–964/2000
        // and sit ~96/2000 below digit midline; enlarging operators by 1.42x with the lighter `fonts.operator`
        // weight ramp and +0.048em optical lift aligns their height, stroke width, and center with 0–9.
        val digitValue = if (isKeycapTheme) {
            (minOf(rowKeyHeight.value * 0.54f, keyWidth.value * 0.54f))
                .coerceIn(if (compactHeight) 28f else 36f, if (compactHeight) 38f else 44f)
        } else {
            minOf(rowKeyHeight.value * 0.56f, keyWidth.value * 0.56f)
                .coerceIn(if (compactHeight) 32f else 40f, if (compactHeight) 40f else 48f)
        }
        val maxOperatorFit = (minKeyDim.value * 0.88f).coerceAtLeast(digitValue * 1.15f)
        val operatorValue = (digitValue * OPERATOR_SCALE_FACTOR)
            .coerceIn(
                if (compactHeight) (if (isKeycapTheme) 38f else 42f) else (if (isKeycapTheme) 48f else 54f),
                maxOperatorFit.coerceAtMost(if (compactHeight) 56f else 68f)
            )
        // `%` already spans 1516/2000 tall and 1660/2000 wide, so keep it near digit height.
        val percentValue = (digitValue * 1.03f)
            .coerceIn(
                if (compactHeight) (if (isKeycapTheme) 29f else 33f) else (if (isKeycapTheme) 37f else 41f),
                if (compactHeight) 40f else 49f
            )
        val pairGlyphValue = if (isKeycapTheme) {
            minOf(rowKeyHeight.value * 0.44f, keyWidth.value * 0.42f)
                .coerceIn(if (compactHeight) 24f else 32f, if (compactHeight) 34f else 38f)
        } else {
            minOf(rowKeyHeight.value * 0.48f, keyWidth.value * 0.44f)
                .coerceIn(if (compactHeight) 28f else 36f, if (compactHeight) 36f else 42f)
        }
        val decimalLegendValue = (digitValue * 0.84f)
            .coerceIn(
                if (compactHeight) (if (isKeycapTheme) 24f else 26f) else (if (isKeycapTheme) 32f else 34f),
                if (compactHeight) 34f else 42f
            )

        val digitFontSize = (digitValue * keyScaleFactor).sp
        val operatorFontSize = (operatorValue * keyScaleFactor).sp
        val percentFontSize = (percentValue * keyScaleFactor).sp
        val pairGlyphFontSize = (pairGlyphValue * keyScaleFactor).sp
        val decimalLegendSize = (decimalLegendValue * keyScaleFactor).sp
        val backspaceIconSize = (digitValue * if (isKeycapTheme) 0.76f else 0.82f).dp
        val shadowColor = keycap3D?.shadowColor ?: Color.Black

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
                    keycapStyle = keycap3D?.memory,
                    keycapShadowColor = shadowColor,
                    keycapGlyph = KeycapGlyph.MEMORY_CLEAR,
                    skirtDepth = memorySkirtDepth,
                    hapticsEnabled = hapticsEnabled,
                    soundEnabled = soundEnabled,
                    useVectorGlyphs = useVectorKeycapGlyphs,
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
                    keycapStyle = keycap3D?.memory,
                    keycapShadowColor = shadowColor,
                    keycapGlyph = KeycapGlyph.MEMORY_ADD,
                    skirtDepth = memorySkirtDepth,
                    hapticsEnabled = hapticsEnabled,
                    soundEnabled = soundEnabled,
                    useVectorGlyphs = useVectorKeycapGlyphs,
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
                    keycapStyle = keycap3D?.memory,
                    keycapShadowColor = shadowColor,
                    keycapGlyph = KeycapGlyph.MEMORY_MINUS,
                    skirtDepth = memorySkirtDepth,
                    hapticsEnabled = hapticsEnabled,
                    soundEnabled = soundEnabled,
                    useVectorGlyphs = useVectorKeycapGlyphs,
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
                    keycapStyle = keycap3D?.memory,
                    keycapShadowColor = shadowColor,
                    keycapGlyph = KeycapGlyph.MEMORY_RECALL,
                    skirtDepth = memorySkirtDepth,
                    hapticsEnabled = hapticsEnabled,
                    soundEnabled = soundEnabled,
                    useVectorGlyphs = useVectorKeycapGlyphs,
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
                    fontSize = if (showAllClear) pairGlyphFontSize else digitFontSize,
                    letterSpacing = if (showAllClear) (-1.0).sp else TextUnit.Unspecified,
                    fontWeight = FontWeight.Normal,
                    cornerRadius = squircleCorner,
                    keycapStyle = keycap3D?.clear,
                    keycapShadowColor = shadowColor,
                    keycapGlyph = if (showAllClear) KeycapGlyph.ALL_CLEAR else KeycapGlyph.CLEAR,
                    skirtDepth = keycapSkirtDepth,
                    hapticsEnabled = hapticsEnabled,
                    soundEnabled = soundEnabled,
                    useVectorGlyphs = useVectorKeycapGlyphs,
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
                            fontSize = digitFontSize,
                            fontWeight = FontWeight.Normal,
                            cornerRadius = squircleCorner,
                            keycapStyle = keycap3D?.utility,
                            keycapShadowColor = shadowColor,
                            keycapGlyph = KeycapGlyph.PARENTHESES,
                            skirtDepth = keycapSkirtDepth,
                            hapticsEnabled = hapticsEnabled,
                            soundEnabled = soundEnabled,
                            useVectorGlyphs = useVectorKeycapGlyphs,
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
                            letterSpacing = (-1.4).sp,
                            fontWeight = FontWeight.Normal,
                            cornerRadius = squircleCorner,
                            keycapStyle = keycap3D?.utility,
                            keycapShadowColor = shadowColor,
                            keycapGlyph = KeycapGlyph.PLUS_MINUS,
                            skirtDepth = keycapSkirtDepth,
                            hapticsEnabled = hapticsEnabled,
                            soundEnabled = soundEnabled,
                            useVectorGlyphs = useVectorKeycapGlyphs,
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
                    fontSize = percentFontSize,
                    fontWeight = FontWeight.Normal,
                    cornerRadius = squircleCorner,
                    keycapStyle = keycap3D?.utility,
                    keycapShadowColor = shadowColor,
                    keycapGlyph = KeycapGlyph.PERCENT,
                    skirtDepth = keycapSkirtDepth,
                    hapticsEnabled = hapticsEnabled,
                    soundEnabled = soundEnabled,
                    useVectorGlyphs = useVectorKeycapGlyphs,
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
                    fontSize = operatorFontSize,
                    fontWeight = FontWeight.Normal,
                    textFontFamily = fonts.operator,
                    textOpticalOffsetYFraction = OPERATOR_OPTICAL_LIFT_EM,
                    cornerRadius = squircleCorner,
                    keycapStyle = keycap3D?.operator,
                    keycapShadowColor = shadowColor,
                    keycapGlyph = KeycapGlyph.DIVIDE,
                    skirtDepth = keycapSkirtDepth,
                    hapticsEnabled = hapticsEnabled,
                    soundEnabled = soundEnabled,
                    useVectorGlyphs = useVectorKeycapGlyphs,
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
                DigitKey('7', digitFontSize, squircleCorner, keycap3D?.digit, shadowColor, keycapSkirtDepth, hapticsEnabled, soundEnabled, useVectorKeycapGlyphs, triggerTap, onAction, Modifier.weight(1f).fillMaxHeight())
                DigitKey('8', digitFontSize, squircleCorner, keycap3D?.digit, shadowColor, keycapSkirtDepth, hapticsEnabled, soundEnabled, useVectorKeycapGlyphs, triggerTap, onAction, Modifier.weight(1f).fillMaxHeight())
                DigitKey('9', digitFontSize, squircleCorner, keycap3D?.digit, shadowColor, keycapSkirtDepth, hapticsEnabled, soundEnabled, useVectorKeycapGlyphs, triggerTap, onAction, Modifier.weight(1f).fillMaxHeight())
                CalcKeyButton(
                    label = stringResource(R.string.key_multiply),
                    contentDesc = stringResource(R.string.cd_key_multiply),
                    tag = "key_multiply",
                    containerColor = keyColors.operatorContainer,
                    contentColor = keyColors.operatorContent,
                    fontSize = operatorFontSize,
                    fontWeight = FontWeight.Normal,
                    textFontFamily = fonts.operator,
                    textOpticalOffsetYFraction = OPERATOR_OPTICAL_LIFT_EM,
                    cornerRadius = squircleCorner,
                    keycapStyle = keycap3D?.operator,
                    keycapShadowColor = shadowColor,
                    keycapGlyph = KeycapGlyph.MULTIPLY,
                    skirtDepth = keycapSkirtDepth,
                    hapticsEnabled = hapticsEnabled,
                    soundEnabled = soundEnabled,
                    useVectorGlyphs = useVectorKeycapGlyphs,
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
                DigitKey('4', digitFontSize, squircleCorner, keycap3D?.digit, shadowColor, keycapSkirtDepth, hapticsEnabled, soundEnabled, useVectorKeycapGlyphs, triggerTap, onAction, Modifier.weight(1f).fillMaxHeight())
                DigitKey('5', digitFontSize, squircleCorner, keycap3D?.digit, shadowColor, keycapSkirtDepth, hapticsEnabled, soundEnabled, useVectorKeycapGlyphs, triggerTap, onAction, Modifier.weight(1f).fillMaxHeight())
                DigitKey('6', digitFontSize, squircleCorner, keycap3D?.digit, shadowColor, keycapSkirtDepth, hapticsEnabled, soundEnabled, useVectorKeycapGlyphs, triggerTap, onAction, Modifier.weight(1f).fillMaxHeight())
                CalcKeyButton(
                    label = stringResource(R.string.key_subtract),
                    contentDesc = stringResource(R.string.cd_key_subtract),
                    tag = "key_subtract",
                    containerColor = keyColors.operatorContainer,
                    contentColor = keyColors.operatorContent,
                    fontSize = operatorFontSize,
                    fontWeight = FontWeight.Normal,
                    textFontFamily = fonts.operator,
                    textOpticalOffsetYFraction = OPERATOR_OPTICAL_LIFT_EM,
                    cornerRadius = squircleCorner,
                    keycapStyle = keycap3D?.operator,
                    keycapShadowColor = shadowColor,
                    keycapGlyph = KeycapGlyph.MINUS,
                    skirtDepth = keycapSkirtDepth,
                    hapticsEnabled = hapticsEnabled,
                    soundEnabled = soundEnabled,
                    useVectorGlyphs = useVectorKeycapGlyphs,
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
                DigitKey('1', digitFontSize, squircleCorner, keycap3D?.digit, shadowColor, keycapSkirtDepth, hapticsEnabled, soundEnabled, useVectorKeycapGlyphs, triggerTap, onAction, Modifier.weight(1f).fillMaxHeight())
                DigitKey('2', digitFontSize, squircleCorner, keycap3D?.digit, shadowColor, keycapSkirtDepth, hapticsEnabled, soundEnabled, useVectorKeycapGlyphs, triggerTap, onAction, Modifier.weight(1f).fillMaxHeight())
                DigitKey('3', digitFontSize, squircleCorner, keycap3D?.digit, shadowColor, keycapSkirtDepth, hapticsEnabled, soundEnabled, useVectorKeycapGlyphs, triggerTap, onAction, Modifier.weight(1f).fillMaxHeight())
                CalcKeyButton(
                    label = stringResource(R.string.key_add),
                    contentDesc = stringResource(R.string.cd_key_add),
                    tag = "key_add",
                    containerColor = keyColors.operatorContainer,
                    contentColor = keyColors.operatorContent,
                    fontSize = operatorFontSize,
                    fontWeight = FontWeight.Normal,
                    textFontFamily = fonts.operator,
                    textOpticalOffsetYFraction = OPERATOR_OPTICAL_LIFT_EM,
                    cornerRadius = squircleCorner,
                    keycapStyle = keycap3D?.operator,
                    keycapShadowColor = shadowColor,
                    keycapGlyph = KeycapGlyph.PLUS,
                    skirtDepth = keycapSkirtDepth,
                    hapticsEnabled = hapticsEnabled,
                    soundEnabled = soundEnabled,
                    useVectorGlyphs = useVectorKeycapGlyphs,
                    onPressDown = triggerAccentTap,
                    onClick = { onAction(CalculatorAction.Operator(NumberFormatter.CHAR_PLUS)) },
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }

            // Row 5: [00 | 0 (long-press decimal)] OR [0 | .] | ⌫ (long-press clears) | =
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(colSpacing)
            ) {
                if (separateDecimalKey) {
                    DigitKey(
                        digit = '0',
                        fontSize = digitFontSize,
                        cornerRadius = squircleCorner,
                        keycapStyle = keycap3D?.digit,
                        keycapShadowColor = shadowColor,
                        skirtDepth = keycapSkirtDepth,
                        hapticsEnabled = hapticsEnabled,
                        soundEnabled = soundEnabled,
                        useVectorGlyphs = useVectorKeycapGlyphs,
                        onPressDown = triggerTap,
                        onAction = onAction,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    CalcKeyButton(
                        label = decimalSeparator.toString(),
                        contentDesc = stringResource(R.string.cd_key_decimal),
                        tag = "key_decimal",
                        containerColor = keyColors.digitContainer,
                        contentColor = keyColors.digitContent,
                        fontSize = digitFontSize,
                        fontWeight = FontWeight.Normal,
                        cornerRadius = squircleCorner,
                        keycapStyle = keycap3D?.digit,
                        keycapShadowColor = shadowColor,
                        keycapGlyph = KeycapGlyph.DECIMAL,
                        decimalSeparatorLegend = decimalSeparator,
                        skirtDepth = keycapSkirtDepth,
                        hapticsEnabled = hapticsEnabled,
                        soundEnabled = soundEnabled,
                        useVectorGlyphs = useVectorKeycapGlyphs,
                        onPressDown = triggerTap,
                        onClick = { onAction(CalculatorAction.Decimal) },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                } else {
                    CalcKeyButton(
                        label = stringResource(R.string.key_double_zero),
                        contentDesc = stringResource(R.string.cd_key_double_zero),
                        tag = "key_00",
                        containerColor = keyColors.digitContainer,
                        contentColor = keyColors.digitContent,
                        fontSize = digitFontSize,
                        letterSpacing = (-2.0).sp,
                        fontWeight = FontWeight.Normal,
                        cornerRadius = squircleCorner,
                        keycapStyle = keycap3D?.digit,
                        keycapShadowColor = shadowColor,
                        keycapGlyph = KeycapGlyph.DOUBLE_ZERO,
                        skirtDepth = keycapSkirtDepth,
                        hapticsEnabled = hapticsEnabled,
                        soundEnabled = soundEnabled,
                        useVectorGlyphs = useVectorKeycapGlyphs,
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
                        fontSize = digitFontSize,
                        fontWeight = FontWeight.Normal,
                        cornerRadius = squircleCorner,
                        keycapStyle = keycap3D?.digit,
                        keycapShadowColor = shadowColor,
                        keycapGlyph = KeycapGlyph.ZERO,
                        decimalSeparatorLegend = decimalSeparator,
                        skirtDepth = keycapSkirtDepth,
                        hapticsEnabled = hapticsEnabled,
                        soundEnabled = soundEnabled,
                        useVectorGlyphs = useVectorKeycapGlyphs,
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
                                    fontFamily = fonts.keycap,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = digitFontSize,
                                    color = keyColors.digitContent,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.align(Alignment.Center)
                                )
                                Text(
                                    text = decimalSeparator.toString(),
                                    fontFamily = fonts.keycap,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = decimalLegendSize,
                                    lineHeight = decimalLegendSize * 0.72f,
                                    color = keyColors.digitContent.copy(alpha = 0.78f),
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(
                                            end = if (compactHeight) 10.dp else 13.dp,
                                            bottom = if (compactHeight) 6.dp else 8.dp
                                        )
                                )
                            }
                        },
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
                CalcKeyButton(
                    label = null,
                    contentDesc = stringResource(R.string.cd_key_backspace),
                    tag = "key_backspace",
                    containerColor = keyColors.digitContainer,
                    contentColor = keyColors.digitContent,
                    fontSize = digitFontSize,
                    fontWeight = FontWeight.Normal,
                    cornerRadius = squircleCorner,
                    keycapStyle = keycap3D?.digit,
                    keycapShadowColor = shadowColor,
                    keycapGlyph = KeycapGlyph.BACKSPACE,
                    skirtDepth = keycapSkirtDepth,
                    hapticsEnabled = hapticsEnabled,
                    soundEnabled = soundEnabled,
                    useVectorGlyphs = useVectorKeycapGlyphs,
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
                    fontSize = operatorFontSize,
                    fontWeight = FontWeight.Normal,
                    textFontFamily = fonts.operator,
                    textOpticalOffsetYFraction = OPERATOR_OPTICAL_LIFT_EM,
                    cornerRadius = squircleCorner,
                    keycapStyle = keycap3D?.equals,
                    keycapShadowColor = shadowColor,
                    keycapGlyph = KeycapGlyph.EQUALS,
                    skirtDepth = keycapSkirtDepth,
                    hapticsEnabled = hapticsEnabled,
                    soundEnabled = soundEnabled,
                    useVectorGlyphs = useVectorKeycapGlyphs,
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
private const val PRESSED_KEY_SCALE = 0.955f
private const val PRESS_DOWN_DURATION_MS = 55
private const val PRESS_UP_DURATION_MS = 165
private const val OPERATOR_SCALE_FACTOR = 1.42f
private const val OPERATOR_OPTICAL_LIFT_EM = 0.048f

@Composable
private fun MemoryKeyCell(
    label: String,
    contentDesc: String,
    tag: String,
    fontSize: TextUnit,
    cornerRadius: Dp,
    keycapStyle: KeycapFaceStyle?,
    keycapShadowColor: Color,
    keycapGlyph: KeycapGlyph,
    skirtDepth: Dp,
    hapticsEnabled: Boolean,
    soundEnabled: Boolean,
    useVectorGlyphs: Boolean,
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
            letterSpacing = (-1.0).sp,
            fontWeight = FontWeight.Normal,
            cornerRadius = cornerRadius,
            keycapStyle = keycapStyle,
            keycapShadowColor = keycapShadowColor,
            keycapGlyph = keycapGlyph,
            skirtDepth = skirtDepth,
            hapticsEnabled = hapticsEnabled,
            soundEnabled = soundEnabled,
            useVectorGlyphs = useVectorGlyphs,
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
    keycapStyle: KeycapFaceStyle?,
    keycapShadowColor: Color,
    skirtDepth: Dp,
    hapticsEnabled: Boolean,
    soundEnabled: Boolean,
    useVectorGlyphs: Boolean,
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
        fontWeight = FontWeight.Normal,
        cornerRadius = cornerRadius,
        keycapStyle = keycapStyle,
        keycapShadowColor = keycapShadowColor,
        keycapGlyph = KeycapGlyph.forDigit(digit),
        skirtDepth = skirtDepth,
        hapticsEnabled = hapticsEnabled,
        soundEnabled = soundEnabled,
        useVectorGlyphs = useVectorGlyphs,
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
    keycapStyle: KeycapFaceStyle? = null,
    keycapShadowColor: Color = Color.Black,
    keycapGlyph: KeycapGlyph? = null,
    decimalSeparatorLegend: Char? = null,
    skirtDepth: Dp = 5.dp,
    hapticsEnabled: Boolean = true,
    soundEnabled: Boolean = false,
    useVectorGlyphs: Boolean = true,
    onLongClickLabel: String? = null,
    onLongClick: (() -> Unit)? = null,
    iconContent: (@Composable () -> Unit)? = null,
    textFontFamily: FontFamily? = null,
    textOpticalOffsetYFraction: Float = 0f,
    modifier: Modifier = Modifier
) {
    if (keycapStyle != null) {
        TactileKeycapButton(
            style = keycapStyle,
            shadowColor = keycapShadowColor,
            label = label,
            contentDesc = contentDesc,
            tag = tag,
            fontSize = fontSize,
            fontWeight = fontWeight,
            cornerRadius = cornerRadius,
            skirtDepth = skirtDepth,
            hapticsEnabled = hapticsEnabled,
            soundEnabled = soundEnabled,
            useVectorGlyphs = useVectorGlyphs,
            onPressDown = onPressDown,
            onClick = onClick,
            letterSpacing = letterSpacing,
            glyph = keycapGlyph,
            decimalSeparatorLegend = decimalSeparatorLegend,
            onLongClickLabel = onLongClickLabel,
            onLongClick = onLongClick,
            iconContent = iconContent,
            textFontFamily = textFontFamily,
            textOpticalOffsetYFraction = textOpticalOffsetYFraction,
            modifier = modifier
        )
        return
    }
    val fonts = LocalCalculatorFonts.current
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

    val scaleState = animateFloatAsState(
        targetValue = if (isPressed) PRESSED_KEY_SCALE else 1f,
        animationSpec = tween(
            durationMillis = if (isPressed) PRESS_DOWN_DURATION_MS else PRESS_UP_DURATION_MS,
            easing = FastOutSlowInEasing
        ),
        label = "key_scale"
    )

    val isDarkCanvas = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val pressedFill = remember(containerColor, isDarkCanvas) {
        val isLightFill = containerColor.luminance() > 0.5f
        val chroma = maxOf(containerColor.red, containerColor.green, containerColor.blue) -
            minOf(containerColor.red, containerColor.green, containerColor.blue)
        val isSaturatedAccent = !isLightFill && chroma > 0.22f
        when {
            isLightFill -> lerp(containerColor, Color.Black, 0.06f)
            isSaturatedAccent -> if (isDarkCanvas) {
                lerp(containerColor, Color.White, 0.10f)
            } else {
                lerp(containerColor, Color.Black, 0.10f)
            }
            else -> lerp(containerColor, Color.White, 0.09f)
        }
    }

    // Smooth tonal fill transition synchronized with scale (zero abrupt blink or double-ripple flash).
    val animatedFillState = animateColorAsState(
        targetValue = if (isPressed) pressedFill else containerColor,
        animationSpec = tween(
            durationMillis = if (isPressed) PRESS_DOWN_DURATION_MS else PRESS_UP_DURATION_MS,
            easing = FastOutSlowInEasing
        ),
        label = "key_fill"
    )

    val roundedShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }

    Surface(
        modifier = modifier
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
            }
            .testTag(tag)
            .semantics { contentDescription = contentDesc },
        shape = roundedShape,
        color = Color.Transparent,
        contentColor = contentColor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawRect(color = animatedFillState.value)
                }
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = null,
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
                .padding(horizontal = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            if (iconContent != null) {
                iconContent()
            } else if (label != null) {
                Text(
                    text = label,
                    fontFamily = textFontFamily ?: fonts.keycap,
                    fontWeight = fontWeight,
                    fontSize = fontSize,
                    letterSpacing = letterSpacing,
                    color = contentColor,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip,
                    modifier = if (textOpticalOffsetYFraction != 0f) {
                        Modifier.graphicsLayer {
                            translationY = -(fontSize.toPx() * textOpticalOffsetYFraction)
                        }
                    } else {
                        Modifier
                    }
                )
            }
        }
    }
}
