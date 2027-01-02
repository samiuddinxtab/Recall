package com.example.ui.chains

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.ChainRoundingMode
import com.example.domain.ChainsGraphEvaluator
import com.example.domain.ExprToken
import com.example.domain.NumberFormatter
import com.example.domain.NumberFormatter.CHAR_DIVIDE
import com.example.domain.NumberFormatter.CHAR_MINUS
import com.example.domain.NumberFormatter.CHAR_MULTIPLY
import com.example.domain.NumberFormatter.CHAR_PLUS
import com.example.domain.SeparatorStyle
import com.example.ui.components.KeycapGlyph
import com.example.ui.components.LocalTactileFeedback
import com.example.ui.components.TactileEffect
import com.example.ui.components.TactileKeycapButton
import com.example.ui.theme.KeycapFaceStyle
import com.example.ui.theme.LocalCalculatorFonts
import com.example.ui.theme.LocalCalculatorKeyColors
import com.example.ui.theme.TabularFeatures
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Enlarged thumb-friendly inline cursor editor docked above the keypad whenever a user taps
 * a multi-digit number token (e.g., `12,345`) for precise single-digit edits.
 */
@Composable
fun FocusedCursorStrip(
    rawDigits: String,
    cursorOffsetCanonical: Int,
    separatorStyle: SeparatorStyle,
    locale: Locale,
    onSetCursorOffset: (Int) -> Unit,
    onMoveCursor: (Int) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val keyColors = LocalCalculatorKeyColors.current
    val fonts = LocalCalculatorFonts.current
    val mapping = remember(rawDigits, separatorStyle, locale) {
        ChainsGraphEvaluator.mapNumberTokenForCursor(rawDigits, separatorStyle, locale)
    }
    val formattedCursor = mapping.canonicalToFormatted[
        cursorOffsetCanonical.coerceIn(0, mapping.canonicalToFormatted.lastIndex)
    ]

    var caretVisible by remember { mutableStateOf(true) }
    LaunchedEffect(rawDigits, cursorOffsetCanonical) {
        caretVisible = true
        while (true) {
            delay(530L)
            caretVisible = !caretVisible
        }
    }

    var textLayout by remember { mutableStateOf<TextLayoutResult?>(null) }

    val displayText: AnnotatedString = remember(mapping.formatted, formattedCursor, caretVisible, keyColors.linkAccent) {
        val caretGlyph = "|"
        buildAnnotatedString {
            val safeIdx = formattedCursor.coerceIn(0, mapping.formatted.length)
            append(mapping.formatted.substring(0, safeIdx))
            pushStyle(
                SpanStyle(
                    color = if (caretVisible) keyColors.linkAccent else Color.Transparent,
                    fontWeight = FontWeight.Bold
                )
            )
            append(caretGlyph)
            pop()
            append(mapping.formatted.substring(safeIdx))
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("chains_cursor_strip"),
        color = keyColors.displaySurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, keyColors.linkAccent.copy(alpha = 0.5f)),
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { onMoveCursor(-1) },
                enabled = cursorOffsetCanonical > 0,
                modifier = Modifier.testTag("chains_cursor_left")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = stringResource(R.string.cd_chains_cursor_left),
                    tint = if (cursorOffsetCanonical > 0) keyColors.linkAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .pointerInput(mapping) {
                        detectTapGestures { pos ->
                            val layout = textLayout ?: return@detectTapGestures
                            val tappedCharIdx = layout.getOffsetForPosition(pos)
                            // Account for the single injected caret character inside displayText.
                            val formattedIdx = if (tappedCharIdx > formattedCursor) {
                                (tappedCharIdx - 1).coerceIn(0, mapping.formatted.length)
                            } else {
                                tappedCharIdx.coerceIn(0, mapping.formatted.length)
                            }
                            val canonicalIdx = mapping.formattedToCanonical[
                                formattedIdx.coerceIn(0, mapping.formattedToCanonical.lastIndex)
                            ]
                            onSetCursorOffset(canonicalIdx)
                        }
                    }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = displayText,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = fonts.displayWidth100,
                        fontFeatureSettings = TabularFeatures,
                        fontSize = 24.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    onTextLayout = { textLayout = it },
                    modifier = Modifier.testTag("chains_cursor_value")
                )
            }

            IconButton(
                onClick = { onMoveCursor(1) },
                enabled = cursorOffsetCanonical < rawDigits.length,
                modifier = Modifier.testTag("chains_cursor_right")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.cd_chains_cursor_right),
                    tint = if (cursorOffsetCanonical < rawDigits.length) keyColors.linkAccent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                )
            }

            TextButton(
                onClick = onDone,
                modifier = Modifier.testTag("chains_cursor_done")
            ) {
                Text(
                    text = stringResource(R.string.chains_cursor_done),
                    color = keyColors.linkAccent,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

/**
 * Collapsible two-page swipeable keypad dock for **Chains**:
 * - Header bar with vertical drag/tap collapse grip and tappable `Keys` | `Model` tabs
 * - Optional [FocusedCursorStrip] when editing digits inside a selected number token
 * - Page 0 (`Keys`): Standard digits, operators, decimal, `%`, `( )`, `⌫`, `AC`/`C`, and `= ↵`
 * - Page 1 (`Model`): Quick modeling shortcuts (`+10%`, `−10%`, `+18%`, `+5%`, `÷2`, `÷3`, `÷4`,
 *   `Link ↑`, `Clone`, `+ Line`, `±`, `( )`, and Rounding toggle)
 */
@Composable
fun CollapsibleChainsDock(
    state: ChainsUiState,
    hapticsEnabled: Boolean,
    soundEnabled: Boolean,
    useVectorKeycapGlyphs: Boolean,
    allowCollapse: Boolean,
    compactHeight: Boolean,
    onAction: (ChainsAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val keyColors = LocalCalculatorKeyColors.current
    val view = LocalView.current
    val tactile = LocalTactileFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val dragThresholdPx = with(density) { 36.dp.toPx() }
    var dragAccum by remember { mutableFloatStateOf(0f) }

    val pagerState = rememberPagerState(
        initialPage = state.activeKeypadPage.coerceIn(0, 1),
        pageCount = { 2 }
    )
    LaunchedEffect(state.activeKeypadPage) {
        if (pagerState.currentPage != state.activeKeypadPage) {
            pagerState.animateScrollToPage(state.activeKeypadPage.coerceIn(0, 1))
        }
    }
    LaunchedEffect(pagerState.currentPage) {
        if (pagerState.currentPage != state.activeKeypadPage) {
            onAction(ChainsAction.SetKeypadPage(pagerState.currentPage))
        }
    }

    val currentHaptics by rememberUpdatedState(hapticsEnabled)
    val currentSound by rememberUpdatedState(soundEnabled)
    val triggerTap: (Boolean) -> Unit = remember(view, tactile) {
        { accent ->
            if (tactile != null) {
                tactile.triggerKey(
                    hapticsEnabled = currentHaptics,
                    soundEnabled = currentSound,
                    effect = if (accent) TactileEffect.CLICK else TactileEffect.TICK,
                    accentSound = accent,
                    fallbackView = view
                )
            } else if (currentHaptics) {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            }
        }
    }

    val decimalSeparator = remember(state.separatorStyle, state.effectiveLocale) {
        NumberFormatter.resolveSymbols(state.separatorStyle, state.effectiveLocale).decimalSeparator
    }

    val focusedNumDigits = remember(state.focusedLine, state.focusedTokenId) {
        val tok = state.focusedLine?.tokens?.firstOrNull { it.id == state.focusedTokenId }
        (tok as? ExprToken.NumberLiteral)?.rawDigits
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("chains_keypad_dock"),
        color = keyColors.displaySurface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = if (allowCollapse) 0.dp else 24.dp, bottomEnd = if (allowCollapse) 0.dp else 24.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Dock header: collapse/expand drag pill + tappable Keys | Model tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (allowCollapse) {
                            Modifier.pointerInput(state.isKeypadExpanded) {
                                detectVerticalDragGestures(
                                    onDragStart = { dragAccum = 0f },
                                    onVerticalDrag = { _, dragAmount ->
                                        dragAccum += dragAmount
                                        if (state.isKeypadExpanded && dragAccum > dragThresholdPx) {
                                            onAction(ChainsAction.SetKeypadExpanded(false))
                                            dragAccum = 0f
                                        } else if (!state.isKeypadExpanded && dragAccum < -dragThresholdPx) {
                                            onAction(ChainsAction.SetKeypadExpanded(true))
                                            dragAccum = 0f
                                        }
                                    }
                                )
                            }
                        } else {
                            Modifier
                        }
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DockPageChip(
                        label = stringResource(R.string.chains_dock_tab_keys),
                        selected = pagerState.currentPage == 0,
                        tag = "chains_tab_keys",
                        onClick = {
                            triggerTap(false)
                            if (!state.isKeypadExpanded) onAction(ChainsAction.SetKeypadExpanded(true))
                            scope.launch { pagerState.animateScrollToPage(0) }
                        }
                    )
                    DockPageChip(
                        label = stringResource(R.string.chains_dock_tab_model),
                        selected = pagerState.currentPage == 1,
                        tag = "chains_tab_model",
                        onClick = {
                            triggerTap(false)
                            if (!state.isKeypadExpanded) onAction(ChainsAction.SetKeypadExpanded(true))
                            scope.launch { pagerState.animateScrollToPage(1) }
                        }
                    )
                }

                // Subtle pager dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(2) { idx ->
                        val active = pagerState.currentPage == idx
                        Box(
                            modifier = Modifier
                                .size(width = if (active) 14.dp else 6.dp, height = 6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) keyColors.linkAccent
                                    else MaterialTheme.colorScheme.outlineVariant
                                )
                        )
                    }
                }

                if (allowCollapse) {
                    val toggleDesc = stringResource(R.string.cd_chains_keypad_toggle)
                    IconButton(
                        onClick = {
                            triggerTap(false)
                            onAction(ChainsAction.ToggleKeypadExpanded)
                        },
                        modifier = Modifier
                            .testTag("chains_keypad_toggle")
                            .semantics { contentDescription = toggleDesc }
                    ) {
                        Icon(
                            imageVector = if (state.isKeypadExpanded) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(8.dp))
                }
            }

            // Enlarged thumb-friendly cursor editor bar when a number token is selected
            AnimatedVisibility(
                visible = state.isKeypadExpanded && state.isCursorEditorOpen && focusedNumDigits != null,
                enter = expandVertically() + fadeIn(tween(140)),
                exit = shrinkVertically() + fadeOut(tween(120))
            ) {
                focusedNumDigits?.let { digits ->
                    FocusedCursorStrip(
                        rawDigits = digits,
                        cursorOffsetCanonical = state.cursorOffsetCanonical,
                        separatorStyle = state.separatorStyle,
                        locale = state.effectiveLocale,
                        onSetCursorOffset = { onAction(ChainsAction.SetCursorOffset(it)) },
                        onMoveCursor = { onAction(ChainsAction.MoveCursor(it)) },
                        onDone = { onAction(ChainsAction.CloseCursorEditor) }
                    )
                }
            }

            val showPages = !allowCollapse || state.isKeypadExpanded
            AnimatedVisibility(
                visible = showPages,
                enter = expandVertically(tween(200, easing = FastOutSlowInEasing)) + fadeIn(tween(160)),
                exit = shrinkVertically(tween(180, easing = FastOutSlowInEasing)) + fadeOut(tween(120))
            ) {
                val pagerHeight = if (compactHeight) 220.dp else 264.dp
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 1,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(pagerHeight)
                        .testTag("chains_keypad_pager")
                ) { page ->
                    if (page == 0) {
                        ChainsStandardKeypadPage(
                            decimalSeparator = decimalSeparator,
                            hapticsEnabled = hapticsEnabled,
                            soundEnabled = soundEnabled,
                            useVectorKeycapGlyphs = useVectorKeycapGlyphs,
                            compactHeight = compactHeight,
                            triggerTap = triggerTap,
                            onAction = onAction
                        )
                    } else {
                        ChainsModelingShortcutsPage(
                            focusedRoundingMode = state.focusedLine?.roundingMode ?: ChainRoundingMode.EXACT,
                            canLinkPrevious = state.lines.indexOfFirst { it.id == state.focusedLineId } > 0,
                            canDuplicate = state.focusedLine != null,
                            hapticsEnabled = hapticsEnabled,
                            soundEnabled = soundEnabled,
                            triggerTap = triggerTap,
                            onAction = onAction
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DockPageChip(
    label: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    val keyColors = LocalCalculatorKeyColors.current
    val bg by animateColorAsState(
        targetValue = if (selected) keyColors.linkContainer else Color.Transparent,
        animationSpec = tween(150),
        label = "dock_tab_bg"
    )
    Surface(
        color = bg,
        shape = CircleShape,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(role = Role.Tab, onClick = onClick)
            .testTag(tag)
            .semantics { this.selected = selected }
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (selected) keyColors.onLinkContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ChainsStandardKeypadPage(
    decimalSeparator: Char,
    hapticsEnabled: Boolean,
    soundEnabled: Boolean,
    useVectorKeycapGlyphs: Boolean,
    compactHeight: Boolean,
    triggerTap: (Boolean) -> Unit,
    onAction: (ChainsAction) -> Unit
) {
    val keyColors = LocalCalculatorKeyColors.current
    val fonts = LocalCalculatorFonts.current
    val keycap3D = keyColors.keycap3D
    val spacing = if (compactHeight) 5.dp else 7.dp
    val corner = if (keycap3D != null) 16.dp else 14.dp
    val skirtDepth = 3.5.dp
    val systemFontScale = LocalDensity.current.fontScale
    val scaleFactor = if (systemFontScale > 1.3f) 1.3f / systemFontScale else 1f
    val digitSize = ((if (compactHeight) 20f else 24f) * scaleFactor).sp
    val opSize = ((if (compactHeight) 24f else 28f) * scaleFactor).sp
    val labelSize = ((if (compactHeight) 16f else 19f) * scaleFactor).sp
    val shadow = keycap3D?.shadowColor ?: Color.Black

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("chains_page_keys"),
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) {
        val rowWeight = Modifier.fillMaxWidth().weight(1f)
        // Row 1: C, ( ), %, ÷
        Row(modifier = rowWeight, horizontalArrangement = Arrangement.spacedBy(spacing)) {
            ChainKeyCell(
                label = stringResource(R.string.key_clear),
                contentDesc = stringResource(R.string.cd_key_clear),
                tag = "chains_key_clear",
                container = keyColors.clearContainer,
                content = keyColors.clearContent,
                keycapStyle = keycap3D?.clear,
                shadowColor = shadow,
                fontSize = labelSize,
                corner = corner,
                skirtDepth = skirtDepth,
                glyph = KeycapGlyph.CLEAR,
                hapticsEnabled = hapticsEnabled,
                soundEnabled = soundEnabled,
                useVectorGlyphs = useVectorKeycapGlyphs,
                onPressDown = { triggerTap(true) },
                onClick = { onAction(ChainsAction.ClearLine) },
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            ChainKeyCell(
                label = stringResource(R.string.key_parentheses),
                contentDesc = stringResource(R.string.cd_key_parentheses),
                tag = "chains_key_parens",
                container = keyColors.utilityContainer,
                content = keyColors.utilityContent,
                keycapStyle = keycap3D?.utility,
                shadowColor = shadow,
                fontSize = labelSize,
                corner = corner,
                skirtDepth = skirtDepth,
                glyph = KeycapGlyph.PARENTHESES,
                hapticsEnabled = hapticsEnabled,
                soundEnabled = soundEnabled,
                useVectorGlyphs = useVectorKeycapGlyphs,
                onPressDown = { triggerTap(false) },
                onClick = { onAction(ChainsAction.Parenthesis) },
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            ChainKeyCell(
                label = stringResource(R.string.key_percent),
                contentDesc = stringResource(R.string.cd_key_percent),
                tag = "chains_key_percent",
                container = keyColors.utilityContainer,
                content = keyColors.utilityContent,
                keycapStyle = keycap3D?.utility,
                shadowColor = shadow,
                fontSize = digitSize,
                corner = corner,
                skirtDepth = skirtDepth,
                glyph = KeycapGlyph.PERCENT,
                hapticsEnabled = hapticsEnabled,
                soundEnabled = soundEnabled,
                useVectorGlyphs = useVectorKeycapGlyphs,
                onPressDown = { triggerTap(false) },
                onClick = { onAction(ChainsAction.Percent) },
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            ChainKeyCell(
                label = stringResource(R.string.key_divide),
                contentDesc = stringResource(R.string.cd_key_divide),
                tag = "chains_key_divide",
                container = keyColors.operatorContainer,
                content = keyColors.operatorContent,
                keycapStyle = keycap3D?.operator,
                shadowColor = shadow,
                fontSize = opSize,
                corner = corner,
                skirtDepth = skirtDepth,
                glyph = KeycapGlyph.DIVIDE,
                hapticsEnabled = hapticsEnabled,
                soundEnabled = soundEnabled,
                useVectorGlyphs = useVectorKeycapGlyphs,
                onPressDown = { triggerTap(true) },
                onClick = { onAction(ChainsAction.Operator(CHAR_DIVIDE)) },
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }
        // Row 2: 7, 8, 9, ×
        Row(modifier = rowWeight, horizontalArrangement = Arrangement.spacedBy(spacing)) {
            listOf('7', '8', '9').forEach { d ->
                ChainKeyCell(
                    label = d.toString(),
                    contentDesc = d.toString(),
                    tag = "chains_key_$d",
                    container = keyColors.digitContainer,
                    content = keyColors.digitContent,
                    keycapStyle = keycap3D?.digit,
                    shadowColor = shadow,
                    fontSize = digitSize,
                    corner = corner,
                    skirtDepth = skirtDepth,
                    hapticsEnabled = hapticsEnabled,
                    soundEnabled = soundEnabled,
                    useVectorGlyphs = useVectorKeycapGlyphs,
                    onPressDown = { triggerTap(false) },
                    onClick = { onAction(ChainsAction.Digit(d)) },
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
            ChainKeyCell(
                label = stringResource(R.string.key_multiply),
                contentDesc = stringResource(R.string.cd_key_multiply),
                tag = "chains_key_multiply",
                container = keyColors.operatorContainer,
                content = keyColors.operatorContent,
                keycapStyle = keycap3D?.operator,
                shadowColor = shadow,
                fontSize = opSize,
                corner = corner,
                skirtDepth = skirtDepth,
                glyph = KeycapGlyph.MULTIPLY,
                hapticsEnabled = hapticsEnabled,
                soundEnabled = soundEnabled,
                useVectorGlyphs = useVectorKeycapGlyphs,
                onPressDown = { triggerTap(true) },
                onClick = { onAction(ChainsAction.Operator(CHAR_MULTIPLY)) },
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }
        // Row 3: 4, 5, 6, −
        Row(modifier = rowWeight, horizontalArrangement = Arrangement.spacedBy(spacing)) {
            listOf('4', '5', '6').forEach { d ->
                ChainKeyCell(
                    label = d.toString(),
                    contentDesc = d.toString(),
                    tag = "chains_key_$d",
                    container = keyColors.digitContainer,
                    content = keyColors.digitContent,
                    keycapStyle = keycap3D?.digit,
                    shadowColor = shadow,
                    fontSize = digitSize,
                    corner = corner,
                    skirtDepth = skirtDepth,
                    hapticsEnabled = hapticsEnabled,
                    soundEnabled = soundEnabled,
                    useVectorGlyphs = useVectorKeycapGlyphs,
                    onPressDown = { triggerTap(false) },
                    onClick = { onAction(ChainsAction.Digit(d)) },
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
            ChainKeyCell(
                label = stringResource(R.string.key_subtract),
                contentDesc = stringResource(R.string.cd_key_subtract),
                tag = "chains_key_subtract",
                container = keyColors.operatorContainer,
                content = keyColors.operatorContent,
                keycapStyle = keycap3D?.operator,
                shadowColor = shadow,
                fontSize = opSize,
                corner = corner,
                skirtDepth = skirtDepth,
                glyph = KeycapGlyph.MINUS,
                hapticsEnabled = hapticsEnabled,
                soundEnabled = soundEnabled,
                useVectorGlyphs = useVectorKeycapGlyphs,
                onPressDown = { triggerTap(true) },
                onClick = { onAction(ChainsAction.Operator(CHAR_MINUS)) },
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }
        // Row 4: 1, 2, 3, +
        Row(modifier = rowWeight, horizontalArrangement = Arrangement.spacedBy(spacing)) {
            listOf('1', '2', '3').forEach { d ->
                ChainKeyCell(
                    label = d.toString(),
                    contentDesc = d.toString(),
                    tag = "chains_key_$d",
                    container = keyColors.digitContainer,
                    content = keyColors.digitContent,
                    keycapStyle = keycap3D?.digit,
                    shadowColor = shadow,
                    fontSize = digitSize,
                    corner = corner,
                    skirtDepth = skirtDepth,
                    hapticsEnabled = hapticsEnabled,
                    soundEnabled = soundEnabled,
                    useVectorGlyphs = useVectorKeycapGlyphs,
                    onPressDown = { triggerTap(false) },
                    onClick = { onAction(ChainsAction.Digit(d)) },
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
            ChainKeyCell(
                label = stringResource(R.string.key_add),
                contentDesc = stringResource(R.string.cd_key_add),
                tag = "chains_key_add",
                container = keyColors.operatorContainer,
                content = keyColors.operatorContent,
                keycapStyle = keycap3D?.operator,
                shadowColor = shadow,
                fontSize = opSize,
                corner = corner,
                skirtDepth = skirtDepth,
                glyph = KeycapGlyph.PLUS,
                hapticsEnabled = hapticsEnabled,
                soundEnabled = soundEnabled,
                useVectorGlyphs = useVectorKeycapGlyphs,
                onPressDown = { triggerTap(true) },
                onClick = { onAction(ChainsAction.Operator(CHAR_PLUS)) },
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }
        // Row 5: 0, ., ⌫, ↵ (Next Line)
        Row(modifier = rowWeight, horizontalArrangement = Arrangement.spacedBy(spacing)) {
            ChainKeyCell(
                label = "0",
                contentDesc = "0",
                tag = "chains_key_0",
                container = keyColors.digitContainer,
                content = keyColors.digitContent,
                keycapStyle = keycap3D?.digit,
                shadowColor = shadow,
                fontSize = digitSize,
                corner = corner,
                skirtDepth = skirtDepth,
                hapticsEnabled = hapticsEnabled,
                soundEnabled = soundEnabled,
                useVectorGlyphs = useVectorKeycapGlyphs,
                onPressDown = { triggerTap(false) },
                onClick = { onAction(ChainsAction.Digit('0')) },
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            ChainKeyCell(
                label = decimalSeparator.toString(),
                contentDesc = stringResource(R.string.cd_key_decimal),
                tag = "chains_key_decimal",
                container = keyColors.digitContainer,
                content = keyColors.digitContent,
                keycapStyle = keycap3D?.digit,
                shadowColor = shadow,
                fontSize = digitSize,
                corner = corner,
                skirtDepth = skirtDepth,
                hapticsEnabled = hapticsEnabled,
                soundEnabled = soundEnabled,
                useVectorGlyphs = useVectorKeycapGlyphs,
                onPressDown = { triggerTap(false) },
                onClick = { onAction(ChainsAction.Decimal) },
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            ChainKeyCell(
                label = null,
                contentDesc = stringResource(R.string.cd_key_backspace),
                tag = "chains_key_backspace",
                container = keyColors.digitContainer,
                content = keyColors.digitContent,
                keycapStyle = keycap3D?.digit,
                shadowColor = shadow,
                fontSize = digitSize,
                corner = corner,
                skirtDepth = skirtDepth,
                hapticsEnabled = hapticsEnabled,
                soundEnabled = soundEnabled,
                useVectorGlyphs = useVectorKeycapGlyphs,
                iconContent = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Backspace,
                        contentDescription = null,
                        tint = keycap3D?.digit?.content ?: keyColors.digitContent,
                        modifier = Modifier.size(22.dp)
                    )
                },
                onPressDown = { triggerTap(false) },
                onClick = { onAction(ChainsAction.Backspace) },
                onLongClick = { onAction(ChainsAction.ClearLine) },
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            ChainKeyCell(
                label = null,
                contentDesc = stringResource(R.string.chains_add_line),
                tag = "chains_key_next_line",
                container = keyColors.equalsContainer,
                content = keyColors.equalsContent,
                keycapStyle = keycap3D?.equals,
                shadowColor = shadow,
                fontSize = digitSize,
                corner = corner,
                skirtDepth = skirtDepth,
                hapticsEnabled = hapticsEnabled,
                soundEnabled = soundEnabled,
                useVectorGlyphs = false,
                iconContent = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardReturn,
                        contentDescription = null,
                        tint = keycap3D?.equals?.content ?: keyColors.equalsContent,
                        modifier = Modifier.size(22.dp)
                    )
                },
                onPressDown = { triggerTap(true) },
                onClick = { onAction(ChainsAction.CommitNextLine) },
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }
    }
}

@Composable
private fun ChainsModelingShortcutsPage(
    focusedRoundingMode: ChainRoundingMode,
    canLinkPrevious: Boolean,
    canDuplicate: Boolean,
    hapticsEnabled: Boolean,
    soundEnabled: Boolean,
    triggerTap: (Boolean) -> Unit,
    onAction: (ChainsAction) -> Unit
) {
    val keyColors = LocalCalculatorKeyColors.current
    val spacing = 8.dp
    val roundLabel = when (focusedRoundingMode) {
        ChainRoundingMode.EXACT -> stringResource(R.string.chains_round_exact)
        ChainRoundingMode.DECIMALS_2 -> stringResource(R.string.chains_round_2dp)
        ChainRoundingMode.WHOLE -> stringResource(R.string.chains_round_whole)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("chains_page_model"),
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) {
        val rowMod = Modifier.fillMaxWidth().weight(1f)
        // Row 1: Percentage adjustments
        Row(modifier = rowMod, horizontalArrangement = Arrangement.spacedBy(spacing)) {
            ModelShortcutKey(
                label = stringResource(R.string.chains_model_plus_5),
                tag = "chains_model_plus_5",
                container = keyColors.operatorContainer,
                content = keyColors.operatorContent,
                onClick = { triggerTap(true); onAction(ChainsAction.ApplyPercentDelta(5, true)) },
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            ModelShortcutKey(
                label = stringResource(R.string.chains_model_plus_10),
                tag = "chains_model_plus_10",
                container = keyColors.operatorContainer,
                content = keyColors.operatorContent,
                onClick = { triggerTap(true); onAction(ChainsAction.ApplyPercentDelta(10, true)) },
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            ModelShortcutKey(
                label = stringResource(R.string.chains_model_plus_18),
                tag = "chains_model_plus_18",
                container = keyColors.operatorContainer,
                content = keyColors.operatorContent,
                onClick = { triggerTap(true); onAction(ChainsAction.ApplyPercentDelta(18, true)) },
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            ModelShortcutKey(
                label = stringResource(R.string.chains_model_minus_10),
                tag = "chains_model_minus_10",
                container = keyColors.utilityContainer,
                content = keyColors.utilityContent,
                onClick = { triggerTap(true); onAction(ChainsAction.ApplyPercentDelta(10, false)) },
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }
        // Row 2: Quick splits & sign
        Row(modifier = rowMod, horizontalArrangement = Arrangement.spacedBy(spacing)) {
            ModelShortcutKey(
                label = stringResource(R.string.chains_model_div_2),
                tag = "chains_model_div_2",
                container = keyColors.digitContainer,
                content = keyColors.digitContent,
                onClick = { triggerTap(false); onAction(ChainsAction.DivideBy(2)) },
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            ModelShortcutKey(
                label = stringResource(R.string.chains_model_div_3),
                tag = "chains_model_div_3",
                container = keyColors.digitContainer,
                content = keyColors.digitContent,
                onClick = { triggerTap(false); onAction(ChainsAction.DivideBy(3)) },
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            ModelShortcutKey(
                label = stringResource(R.string.chains_model_div_4),
                tag = "chains_model_div_4",
                container = keyColors.digitContainer,
                content = keyColors.digitContent,
                onClick = { triggerTap(false); onAction(ChainsAction.DivideBy(4)) },
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            ModelShortcutKey(
                label = stringResource(R.string.key_plus_minus),
                tag = "chains_model_sign",
                container = keyColors.utilityContainer,
                content = keyColors.utilityContent,
                onClick = { triggerTap(false); onAction(ChainsAction.ToggleSign) },
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }
        // Row 3: Structural graph shortcuts
        Row(modifier = rowMod, horizontalArrangement = Arrangement.spacedBy(spacing)) {
            ModelShortcutKey(
                label = stringResource(R.string.chains_model_link_prev),
                tag = "chains_model_link_prev",
                container = if (canLinkPrevious) keyColors.linkContainer else keyColors.digitContainer.copy(alpha = 0.5f),
                content = if (canLinkPrevious) keyColors.onLinkContainer else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                enabled = canLinkPrevious,
                icon = Icons.Rounded.Link,
                onClick = { triggerTap(true); onAction(ChainsAction.LinkPreviousLine) },
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            ModelShortcutKey(
                label = stringResource(R.string.chains_model_duplicate),
                tag = "chains_model_duplicate",
                container = keyColors.memoryContainer,
                content = keyColors.memoryContent,
                enabled = canDuplicate,
                icon = Icons.Rounded.ContentCopy,
                onClick = { triggerTap(false); onAction(ChainsAction.DuplicateFocusedLine) },
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }
        // Row 4: Rounding & New line
        Row(modifier = rowMod, horizontalArrangement = Arrangement.spacedBy(spacing)) {
            ModelShortcutKey(
                label = roundLabel,
                tag = "chains_model_rounding",
                container = keyColors.memoryContainer,
                content = keyColors.memoryContent,
                enabled = canDuplicate,
                onClick = { triggerTap(false); onAction(ChainsAction.CycleFocusedRounding) },
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
            ModelShortcutKey(
                label = stringResource(R.string.chains_model_new_line),
                tag = "chains_model_new_line",
                container = keyColors.equalsContainer,
                content = keyColors.equalsContent,
                icon = Icons.Rounded.Add,
                onClick = { triggerTap(true); onAction(ChainsAction.AddLine()) },
                modifier = Modifier.weight(1f).fillMaxHeight()
            )
        }
    }
}

@Composable
private fun ModelShortcutKey(
    label: String,
    tag: String,
    container: Color,
    content: Color,
    enabled: Boolean = true,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = container,
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = content,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFeatureSettings = TabularFeatures,
                    fontWeight = FontWeight.Medium
                ),
                color = content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChainKeyCell(
    label: String?,
    contentDesc: String,
    tag: String,
    container: Color,
    content: Color,
    keycapStyle: KeycapFaceStyle?,
    shadowColor: Color,
    fontSize: TextUnit,
    corner: Dp,
    skirtDepth: Dp,
    hapticsEnabled: Boolean,
    soundEnabled: Boolean,
    useVectorGlyphs: Boolean,
    onPressDown: () -> Unit,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    glyph: KeycapGlyph? = null,
    iconContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (keycapStyle != null) {
        TactileKeycapButton(
            style = keycapStyle,
            shadowColor = shadowColor,
            label = label,
            contentDesc = contentDesc,
            tag = tag,
            fontSize = fontSize,
            fontWeight = FontWeight.Normal,
            cornerRadius = corner,
            skirtDepth = skirtDepth,
            hapticsEnabled = hapticsEnabled,
            soundEnabled = soundEnabled,
            useVectorGlyphs = useVectorGlyphs,
            onPressDown = onPressDown,
            onClick = onClick,
            onLongClick = onLongClick,
            glyph = glyph,
            iconContent = iconContent,
            modifier = modifier
        )
        return
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val currentOnPressDown by rememberUpdatedState(onPressDown)
    var fired by remember { mutableStateOf(false) }

    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    fired = true
                    currentOnPressDown()
                }
                is PressInteraction.Cancel -> fired = false
            }
        }
    }

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.955f else 1f,
        animationSpec = tween(durationMillis = if (isPressed) 55 else 160, easing = FastOutSlowInEasing),
        label = "chain_key_scale"
    )
    val pressMix = if (container.luminance() > 0.5f) Color.Black else Color.White
    val bg by animateColorAsState(
        targetValue = if (isPressed) lerp(container, pressMix, 0.08f) else container,
        animationSpec = tween(durationMillis = if (isPressed) 55 else 160),
        label = "chain_key_bg"
    )

    Surface(
        color = bg,
        shape = RoundedCornerShape(corner),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(corner))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = {
                    if (!fired) currentOnPressDown()
                    fired = false
                    onClick()
                },
                onLongClick = onLongClick
            )
            .testTag(tag)
            .semantics { contentDescription = contentDesc }
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (iconContent != null) {
                iconContent()
            } else if (label != null) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = fontSize,
                        fontWeight = FontWeight.Normal,
                        fontFeatureSettings = TabularFeatures
                    ),
                    color = content,
                    maxLines = 1
                )
            }
        }
    }
}
