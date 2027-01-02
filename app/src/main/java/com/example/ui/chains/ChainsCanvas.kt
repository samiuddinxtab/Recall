package com.example.ui.chains

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.domain.CalculationError
import com.example.domain.ChainLine
import com.example.domain.ChainRoundingMode
import com.example.domain.ExprToken
import com.example.domain.NumberFormatter
import com.example.ui.components.LocalTactileFeedback
import com.example.ui.components.TactileEffect
import com.example.ui.theme.LocalCalculatorFonts
import com.example.ui.theme.LocalCalculatorKeyColors
import com.example.ui.theme.TabularFeatures
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private data class DropTokenKey(val lineId: String, val tokenId: String)

/**
 * Interactive reactive line canvas for **Chains**.
 *
 * Uses **canvas-local coordinates** (`localBoundingBoxOf`) for both Bézier connector arrows and
 * long-press drag-and-drop ghosts so positions stay pixel-exact inside [com.example.ui.components.OneHandedContainer]
 * scaling and across split-pane tablet layouts.
 */
@Composable
fun ChainsCanvas(
    state: ChainsUiState,
    hapticsEnabled: Boolean,
    activeDrag: DragPayload?,
    onDragChange: (DragPayload?) -> Unit,
    onRequestRenameLine: (ChainLine) -> Unit,
    onAction: (ChainsAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val keyColors = LocalCalculatorKeyColors.current
    val view = LocalView.current
    val tactile = LocalTactileFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var canvasCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var dragPointerLocal by remember { mutableStateOf<Offset?>(null) }
    var hoveredTarget by remember { mutableStateOf<DropTokenKey?>(null) }

    val outputRects = remember { mutableStateMapOf<String, Rect>() }
    val tokenRects = remember { mutableStateMapOf<DropTokenKey, Rect>() }

    // Keep track of line-level pulse highlights when upstream edits cascade.
    var pulsingIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    LaunchedEffect(state.cascadePulseVersion) {
        val animScale = coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
        if (state.cascadePulseLineIds.isNotEmpty() && animScale > 0f) {
            pulsingIds = state.cascadePulseLineIds
            delay(280L)
            pulsingIds = emptySet()
        } else {
            pulsingIds = emptySet()
        }
    }

    // Clear stale layout maps when switching sheets.
    LaunchedEffect(state.activeSheetId) {
        outputRects.clear()
        tokenRects.clear()
        hoveredTarget = null
        dragPointerLocal = null
        onDragChange(null)
    }

    // Keep the first-run guide banner pinned at the top instead of letting LazyColumn anchor past it.
    LaunchedEffect(state.isLoaded, state.showGuideBanner) {
        if (state.isLoaded && state.showGuideBanner && listState.firstVisibleItemIndex <= 1) {
            listState.scrollToItem(0)
        }
    }

    // Clear local pointer state when parent cancels drag (e.g., via BackHandler).
    LaunchedEffect(activeDrag) {
        if (activeDrag == null) {
            dragPointerLocal = null
            hoveredTarget = null
        }
    }

    // Edge auto-scroll during drag-and-drop so users can drop onto off-screen lines.
    val edgeZonePx = with(density) { 56.dp.toPx() }
    val scrollStepPx = with(density) { 10.dp.toPx() }
    val currentActiveDrag by rememberUpdatedState(activeDrag)
    LaunchedEffect(activeDrag != null, dragPointerLocal) {
        if (dragPointerLocal == null || currentActiveDrag == null || canvasSize.height <= 0) return@LaunchedEffect
        while (currentActiveDrag != null) {
            val y = dragPointerLocal?.y ?: break
            when {
                y < edgeZonePx -> listState.scrollBy(-scrollStepPx)
                y > canvasSize.height - edgeZonePx -> listState.scrollBy(scrollStepPx)
                else -> break
            }
            delay(16L)
        }
    }

    val currentState by rememberUpdatedState(state)
    val currentHaptics by rememberUpdatedState(hapticsEnabled)
    val currentTactile by rememberUpdatedState(tactile)

    val fireHaptic: (TactileEffect) -> Unit = remember(view) {
        { effect ->
            val ctrl = currentTactile
            if (ctrl != null) {
                ctrl.performHaptic(currentHaptics, effect, fallbackView = view)
            } else if (currentHaptics) {
                val code = if (effect == TactileEffect.HEAVY_CLICK) {
                    HapticFeedbackConstants.LONG_PRESS
                } else {
                    HapticFeedbackConstants.CLOCK_TICK
                }
                view.performHapticFeedback(code)
            }
        }
    }

    fun updateHoverFor(localPos: Offset) {
        val hit = tokenRects.entries.firstOrNull { (key, rect) ->
            val padded = rect.inflate(10f)
            val isSameDragged = activeDrag is DragPayload.NumberTokenDrag &&
                activeDrag.lineId == key.lineId && activeDrag.tokenId == key.tokenId
            !isSameDragged && padded.contains(localPos)
        }?.key
        if (hit != hoveredTarget) {
            hoveredTarget = hit
            if (hit != null) fireHaptic(TactileEffect.BOUNDARY)
        }
    }

    fun commitDrop() {
        val drag = activeDrag
        val target = hoveredTarget
        if (drag != null && target != null) {
            when (drag) {
                is DragPayload.NumberTokenDrag -> {
                    onAction(
                        ChainsAction.ReplaceTokenWithNumber(
                            targetLineId = target.lineId,
                            targetTokenId = target.tokenId,
                            rawDigits = drag.rawDigits
                        )
                    )
                }
                is DragPayload.OutputPillDrag -> {
                    onAction(
                        ChainsAction.ReplaceTokenWithLineRef(
                            targetLineId = target.lineId,
                            targetTokenId = target.tokenId,
                            sourceLineId = drag.sourceLineId
                        )
                    )
                }
            }
            fireHaptic(TactileEffect.CLICK)
        }
        onDragChange(null)
        dragPointerLocal = null
        hoveredTarget = null
    }

    val linesById = remember(state.lines) { state.lines.associateBy { it.id } }
    val indexById = remember(state.lines) {
        state.lines.mapIndexed { idx, line -> line.id to idx }.toMap()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { canvasCoords = it }
            .onSizeChanged { canvasSize = it }
            .testTag("chains_canvas")
    ) {
        // Curved emerald Bézier connector arrows rendered in canvas-local coordinate space.
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(0f)
        ) {
            val gutterX = 14.dp.toPx()
            val arrowColor = keyColors.linkAccent
            val strokeWidth = 2.dp.toPx()
            val activeEdgeAlpha = 0.78f

            state.edges.forEachIndexed { idx, edge ->
                val fromRect = outputRects[edge.fromLineId] ?: return@forEachIndexed
                val toRect = tokenRects[DropTokenKey(edge.toLineId, edge.toTokenId)] ?: return@forEachIndexed

                // Stagger lane slightly for multi-edge clarity on small screens.
                val laneX = gutterX + ((idx % 3) * 4.dp.toPx())
                val start = Offset(fromRect.left, fromRect.center.y)
                val end = Offset(toRect.left, toRect.center.y)

                val path = Path().apply {
                    moveTo(start.x, start.y)
                    cubicTo(
                        laneX, start.y,
                        laneX, end.y,
                        end.x - 4.dp.toPx(), end.y
                    )
                }
                drawPath(
                    path = path,
                    color = arrowColor.copy(alpha = activeEdgeAlpha),
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                // Crisp directional arrowhead pointing into the dependent reference chip.
                val tipX = end.x
                val tipY = end.y
                val headSize = 5.dp.toPx()
                val head = Path().apply {
                    moveTo(tipX - headSize * 1.4f, tipY - headSize * 0.85f)
                    lineTo(tipX, tipY)
                    lineTo(tipX - headSize * 1.4f, tipY + headSize * 0.85f)
                }
                drawPath(
                    path = head,
                    color = arrowColor,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
        }

        if (state.isLoaded && state.lines.isEmpty()) {
            EmptySheetView(
                onAddFirstLine = { onAction(ChainsAction.AddLine()) },
                onLoadExample = { onAction(ChainsAction.LoadExampleIntoActiveSheet) },
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(1f)
            )
        } else {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(start = 26.dp, end = 14.dp, top = 10.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(1f)
                    .testTag("chains_line_list")
            ) {
                if (state.isLoaded && state.showGuideBanner) {
                    item(key = "chains_guide_banner") {
                        GuideBannerCard(
                            onDismiss = { onAction(ChainsAction.DismissGuideBanner) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 680.dp)
                        )
                    }
                }

                itemsIndexed(
                    items = state.lines,
                    key = { _, line -> line.id }
                ) { idx, line ->
                    val isFocused = line.id == state.focusedLineId
                    val isPulsing = line.id in pulsingIds

                    // Detect off-screen upstream links so users can jump straight to scrolled-away sources.
                    val offscreenRefs = line.tokens
                        .filterIsInstance<ExprToken.LineRef>()
                        .mapNotNull { ref ->
                            val srcLine = linesById[ref.sourceLineId] ?: return@mapNotNull null
                            val srcIdx = indexById[ref.sourceLineId] ?: return@mapNotNull null
                            if (outputRects.containsKey(ref.sourceLineId)) null
                            else Triple(srcLine, srcIdx, srcIdx < idx)
                        }
                        .distinctBy { it.first.id }

                    ChainLineCard(
                        line = line,
                        lineNumber = idx + 1,
                        isFocused = isFocused,
                        isPulsing = isPulsing,
                        focusedTokenId = if (isFocused && state.isCursorEditorOpen) state.focusedTokenId else null,
                        hoveredDropTokenId = hoveredTarget?.takeIf { it.lineId == line.id }?.tokenId,
                        isDropModeActive = activeDrag != null,
                        separatorStyle = state.separatorStyle,
                        locale = state.effectiveLocale,
                        linesById = linesById,
                        indexById = indexById,
                        offscreenRefs = offscreenRefs,
                        onSelectLine = { onAction(ChainsAction.FocusLine(line.id, expandKeypad = true)) },
                        onRequestRename = { onRequestRenameLine(line) },
                        onCycleRounding = { onAction(ChainsAction.CycleLineRounding(line.id)) },
                        onDeleteLine = { onAction(ChainsAction.DeleteLine(line.id)) },
                        onTapOutputPill = {
                            fireHaptic(TactileEffect.TICK)
                            onAction(ChainsAction.TapOutputPill(line.id))
                        },
                        onTapNumberToken = { tokenId ->
                            fireHaptic(TactileEffect.TICK)
                            onAction(ChainsAction.TapNumberToken(line.id, tokenId))
                        },
                        onTapRefToken = { sourceId ->
                            val targetIdx = indexById[sourceId]
                            if (targetIdx != null) {
                                scope.launch { listState.animateScrollToItem(targetIdx) }
                            }
                            onAction(ChainsAction.TapRefToken(sourceId))
                        },
                        onOutputBounds = { coords ->
                            val root = canvasCoords
                            if (root != null && root.isAttached && coords.isAttached) {
                                outputRects[line.id] = root.localBoundingBoxOf(coords, clipBounds = false)
                            }
                        },
                        onOutputDisposed = { outputRects.remove(line.id) },
                        onTokenBounds = { tokenId, coords ->
                            val root = canvasCoords
                            if (root != null && root.isAttached && coords.isAttached) {
                                tokenRects[DropTokenKey(line.id, tokenId)] =
                                    root.localBoundingBoxOf(coords, clipBounds = false)
                            }
                        },
                        onTokenDisposed = { tokenId ->
                            tokenRects.remove(DropTokenKey(line.id, tokenId))
                        },
                        onStartDragToken = { payload, startLocalOffset ->
                            fireHaptic(TactileEffect.HEAVY_CLICK)
                            onDragChange(payload)
                            dragPointerLocal = startLocalOffset
                            updateHoverFor(startLocalOffset)
                        },
                        onDragMoveBy = { deltaLocal ->
                            val next = (dragPointerLocal ?: Offset.Zero) + deltaLocal
                            dragPointerLocal = next
                            updateHoverFor(next)
                        },
                        onDragEnd = { commitDrop() },
                        onDragCancel = {
                            onDragChange(null)
                            dragPointerLocal = null
                            hoveredTarget = null
                        },
                        canvasCoordsProvider = { canvasCoords },
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 680.dp)
                            .animateItem()
                    )
                }

                item(key = "chains_add_line_footer") {
                    TextButton(
                        onClick = { onAction(ChainsAction.AddLine()) },
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .testTag("chains_footer_add_line")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = keyColors.linkAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.chains_add_line),
                            color = keyColors.linkAccent,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        // Floating drag ghost rendered directly inside canvas-local coordinates (never drifts under scaling).
        val drag = activeDrag
        val ghostPos = dragPointerLocal
        if (drag != null && ghostPos != null) {
            Surface(
                color = keyColors.linkContainer,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, keyColors.linkAccent),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .zIndex(10f)
                    .offset {
                        IntOffset(
                            (ghostPos.x - 42.dp.toPx()).roundToInt(),
                            (ghostPos.y - 54.dp.toPx()).roundToInt()
                        )
                    }
                    .testTag("chains_drag_ghost")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (drag is DragPayload.OutputPillDrag) {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = null,
                            tint = keyColors.onLinkContainer,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = if (hoveredTarget != null) {
                            stringResource(R.string.chains_drop_hint)
                        } else {
                            drag.label
                        },
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFeatureSettings = TabularFeatures,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = keyColors.onLinkContainer,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChainLineCard(
    line: ChainLine,
    lineNumber: Int,
    isFocused: Boolean,
    isPulsing: Boolean,
    focusedTokenId: String?,
    hoveredDropTokenId: String?,
    isDropModeActive: Boolean,
    separatorStyle: com.example.domain.SeparatorStyle,
    locale: java.util.Locale,
    linesById: Map<String, ChainLine>,
    indexById: Map<String, Int>,
    offscreenRefs: List<Triple<ChainLine, Int, Boolean>>,
    onSelectLine: () -> Unit,
    onRequestRename: () -> Unit,
    onCycleRounding: () -> Unit,
    onDeleteLine: () -> Unit,
    onTapOutputPill: () -> Unit,
    onTapNumberToken: (String) -> Unit,
    onTapRefToken: (String) -> Unit,
    onOutputBounds: (LayoutCoordinates) -> Unit,
    onOutputDisposed: () -> Unit,
    onTokenBounds: (String, LayoutCoordinates) -> Unit,
    onTokenDisposed: (String) -> Unit,
    onStartDragToken: (DragPayload, Offset) -> Unit,
    onDragMoveBy: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    canvasCoordsProvider: () -> LayoutCoordinates?,
    modifier: Modifier = Modifier
) {
    val keyColors = LocalCalculatorKeyColors.current
    val fonts = LocalCalculatorFonts.current
    val baseCardBg = if (isFocused) keyColors.displaySurface else MaterialTheme.colorScheme.surfaceContainerLow
    val cardBg by animateColorAsState(
        targetValue = if (isPulsing) lerp(baseCardBg, keyColors.linkAccent, 0.14f) else baseCardBg,
        animationSpec = tween(durationMillis = if (isPulsing) 90 else 280, easing = FastOutSlowInEasing),
        label = "chain_card_pulse"
    )
    val borderColor = when {
        isPulsing -> keyColors.linkAccent
        isFocused -> keyColors.linkAccent.copy(alpha = 0.65f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    }

    val roundLabel = when (line.roundingMode) {
        ChainRoundingMode.EXACT -> stringResource(R.string.chains_round_exact)
        ChainRoundingMode.DECIMALS_2 -> stringResource(R.string.chains_round_2dp)
        ChainRoundingMode.WHOLE -> stringResource(R.string.chains_round_whole)
    }
    val roundingDesc = stringResource(R.string.cd_chains_rounding_mode, roundLabel)

    Surface(
        color = cardBg,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(if (isFocused || isPulsing) 1.5.dp else 1.dp, borderColor),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onSelectLine)
            .testTag("chains_line_card_$lineNumber")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Card header: #index, optional editable label, rounding mode pill, delete icon
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = if (isFocused) keyColors.linkContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = CircleShape
                ) {
                    Text(
                        text = stringResource(R.string.chains_line_number, lineNumber),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFeatureSettings = TabularFeatures,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = if (isFocused) keyColors.onLinkContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onRequestRename)
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                        .testTag("chains_line_label_$lineNumber"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = line.label.ifBlank { stringResource(R.string.chains_line_label_placeholder) },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (line.label.isBlank()) {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (line.label.isBlank()) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                // Compact rounding toggle chip
                Surface(
                    color = if (line.roundingMode != ChainRoundingMode.EXACT) {
                        keyColors.memoryChipContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onCycleRounding)
                        .testTag("chains_line_round_$lineNumber")
                        .semantics { contentDescription = roundingDesc }
                ) {
                    Text(
                        text = roundLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (line.roundingMode != ChainRoundingMode.EXACT) {
                            keyColors.memoryChipContent
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }

                IconButton(
                    onClick = onDeleteLine,
                    modifier = Modifier.testTag("chains_line_delete_$lineNumber")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_chains_delete_line, lineNumber),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Off-screen upstream source jump stubs (so users never lose context when scrolling)
            if (offscreenRefs.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    offscreenRefs.forEach { (srcLine, srcIdx, isAbove) ->
                        val chipText = if (isAbove) {
                            stringResource(R.string.chains_jump_to_source, srcIdx + 1, srcLine.formattedResult.ifEmpty { "—" })
                        } else {
                            stringResource(R.string.chains_jump_below_source, srcIdx + 1, srcLine.formattedResult.ifEmpty { "—" })
                        }
                        Surface(
                            color = keyColors.linkContainer.copy(alpha = 0.72f),
                            shape = CircleShape,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onTapRefToken(srcLine.id) }
                                .testTag("chains_jump_stub_${srcIdx + 1}")
                        ) {
                            Text(
                                text = chipText,
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = TabularFeatures),
                                color = keyColors.onLinkContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            // Expression token row (FlowRow handles long chains & 200% font scale without clipping)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 8.dp)
            ) {
                if (line.tokens.isEmpty()) {
                    Text(
                        text = stringResource(R.string.chains_line_empty_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        itemVerticalAlignment = Alignment.CenterVertically
                    ) {
                        line.tokens.forEach { token ->
                            when (token) {
                                is ExprToken.NumberLiteral -> {
                                    val formatted = remember(token.rawDigits, separatorStyle, locale) {
                                        NumberFormatter.formatExpression(token.rawDigits, separatorStyle, locale)
                                    }
                                    val isTokenFocused = token.id == focusedTokenId
                                    val isHoveredTarget = token.id == hoveredDropTokenId
                                    DraggableValueTokenChip(
                                        text = formatted.ifEmpty { "0" },
                                        isLink = false,
                                        isPinned = false,
                                        isFocused = isTokenFocused,
                                        isHoveredTarget = isHoveredTarget,
                                        showDropHintRing = isDropModeActive,
                                        contentDesc = stringResource(R.string.cd_chains_number_chip, formatted),
                                        tag = "chains_tok_${lineNumber}_${token.id}",
                                        onTap = { onTapNumberToken(token.id) },
                                        onBounds = { coords -> onTokenBounds(token.id, coords) },
                                        onDisposeBounds = { onTokenDisposed(token.id) },
                                        dragPayloadProvider = {
                                            DragPayload.NumberTokenDrag(
                                                lineId = line.id,
                                                tokenId = token.id,
                                                rawDigits = token.rawDigits,
                                                label = formatted
                                            )
                                        },
                                        onStartDrag = onStartDragToken,
                                        onDragMoveBy = onDragMoveBy,
                                        onDragEnd = onDragEnd,
                                        onDragCancel = onDragCancel,
                                        canvasCoordsProvider = canvasCoordsProvider
                                    )
                                }
                                is ExprToken.PinnedValue -> {
                                    val formatted = remember(token.rawCanonicalValue, separatorStyle, locale) {
                                        NumberFormatter.formatExpression(token.rawCanonicalValue, separatorStyle, locale)
                                    }
                                    DraggableValueTokenChip(
                                        text = formatted,
                                        isLink = false,
                                        isPinned = true,
                                        isFocused = token.id == focusedTokenId,
                                        isHoveredTarget = token.id == hoveredDropTokenId,
                                        showDropHintRing = isDropModeActive,
                                        contentDesc = stringResource(R.string.cd_chains_number_chip, formatted),
                                        tag = "chains_tok_pinned_${lineNumber}_${token.id}",
                                        onTap = { onTapNumberToken(token.id) },
                                        onBounds = { coords -> onTokenBounds(token.id, coords) },
                                        onDisposeBounds = { onTokenDisposed(token.id) },
                                        dragPayloadProvider = {
                                            DragPayload.NumberTokenDrag(
                                                lineId = line.id,
                                                tokenId = token.id,
                                                rawDigits = token.rawCanonicalValue,
                                                label = formatted
                                            )
                                        },
                                        onStartDrag = onStartDragToken,
                                        onDragMoveBy = onDragMoveBy,
                                        onDragEnd = onDragEnd,
                                        onDragCancel = onDragCancel,
                                        canvasCoordsProvider = canvasCoordsProvider
                                    )
                                }
                                is ExprToken.LineRef -> {
                                    val srcLine = linesById[token.sourceLineId]
                                    val srcNum = (indexById[token.sourceLineId] ?: -1) + 1
                                    val displayVal = srcLine?.formattedResult?.takeIf { it.isNotEmpty() } ?: "—"
                                    val refCd = stringResource(R.string.cd_chains_ref_chip, srcNum, displayVal)
                                    DraggableValueTokenChip(
                                        text = displayVal,
                                        isLink = true,
                                        isPinned = false,
                                        isFocused = false,
                                        isHoveredTarget = token.id == hoveredDropTokenId,
                                        showDropHintRing = isDropModeActive,
                                        contentDesc = refCd,
                                        tag = "chains_ref_${lineNumber}_from_$srcNum",
                                        onTap = { onTapRefToken(token.sourceLineId) },
                                        onBounds = { coords -> onTokenBounds(token.id, coords) },
                                        onDisposeBounds = { onTokenDisposed(token.id) },
                                        dragPayloadProvider = {
                                            DragPayload.OutputPillDrag(
                                                sourceLineId = token.sourceLineId,
                                                sourceLineNumber = srcNum,
                                                label = displayVal
                                            )
                                        },
                                        onStartDrag = onStartDragToken,
                                        onDragMoveBy = onDragMoveBy,
                                        onDragEnd = onDragEnd,
                                        onDragCancel = onDragCancel,
                                        canvasCoordsProvider = canvasCoordsProvider
                                    )
                                }
                                is ExprToken.Operator -> {
                                    Text(
                                        text = token.symbol.toString(),
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontFamily = fonts.operator,
                                            fontWeight = FontWeight.Normal,
                                            fontSize = 22.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 2.dp)
                                    )
                                }
                                is ExprToken.OpenParen -> {
                                    Text(
                                        text = "(",
                                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                is ExprToken.CloseParen -> {
                                    Text(
                                        text = ")",
                                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                is ExprToken.Percent -> {
                                    Text(
                                        text = "%",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom output pill row (highlighted as a reusable output & drag source)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 8.dp, top = 2.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                when {
                    line.hasUpstreamError -> {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = CircleShape
                        ) {
                            Text(
                                text = stringResource(R.string.chains_upstream_error),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                    line.error != CalculationError.NONE -> {
                        val errMsg = when (line.error) {
                            CalculationError.DIVIDE_BY_ZERO -> stringResource(R.string.error_divide_by_zero)
                            CalculationError.OVERFLOW -> stringResource(R.string.error_overflow)
                            else -> stringResource(R.string.error_invalid_expression)
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = CircleShape
                        ) {
                            Text(
                                text = errMsg,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                    line.isEvaluated -> {
                        var outputCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
                        DisposableEffect(line.id) {
                            onDispose { onOutputDisposed() }
                        }
                        val eqSymbol = if (line.wasRounded) {
                            stringResource(R.string.chains_output_approx_prefix)
                        } else {
                            stringResource(R.string.chains_output_prefix)
                        }
                        val outputCd = stringResource(R.string.cd_chains_output_pill, lineNumber, line.formattedResult)
                        Surface(
                            color = keyColors.linkContainer,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, keyColors.linkAccent.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .onGloballyPositioned { coords ->
                                    outputCoords = coords
                                    onOutputBounds(coords)
                                }
                                .clip(RoundedCornerShape(14.dp))
                                .clickable(role = Role.Button, onClick = onTapOutputPill)
                                .pointerInput(line.id, line.formattedResult) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = { offset ->
                                            val root = canvasCoordsProvider()
                                            val local = if (root != null && outputCoords != null && root.isAttached && outputCoords!!.isAttached) {
                                                root.localPositionOf(outputCoords!!, offset)
                                            } else {
                                                Offset.Zero
                                            }
                                            onStartDragToken(
                                                DragPayload.OutputPillDrag(
                                                    sourceLineId = line.id,
                                                    sourceLineNumber = lineNumber,
                                                    label = line.formattedResult
                                                ),
                                                local
                                            )
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            onDragMoveBy(dragAmount)
                                        },
                                        onDragEnd = { onDragEnd() },
                                        onDragCancel = { onDragCancel() }
                                    )
                                }
                                .testTag("chains_output_$lineNumber")
                                .semantics { contentDescription = outputCd }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = eqSymbol,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                    color = keyColors.linkAccent
                                )
                                Text(
                                    text = line.formattedResult,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = fonts.displayWidth100,
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = TabularFeatures,
                                        fontSize = 18.sp
                                    ),
                                    color = keyColors.onLinkContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    imageVector = Icons.Rounded.Link,
                                    contentDescription = null,
                                    tint = keyColors.linkAccent,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DraggableValueTokenChip(
    text: String,
    isLink: Boolean,
    isPinned: Boolean,
    isFocused: Boolean,
    isHoveredTarget: Boolean,
    showDropHintRing: Boolean,
    contentDesc: String,
    tag: String,
    onTap: () -> Unit,
    onBounds: (LayoutCoordinates) -> Unit,
    onDisposeBounds: () -> Unit,
    dragPayloadProvider: () -> DragPayload,
    onStartDrag: (DragPayload, Offset) -> Unit,
    onDragMoveBy: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    canvasCoordsProvider: () -> LayoutCoordinates?
) {
    val keyColors = LocalCalculatorKeyColors.current
    var chipCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }

    DisposableEffect(tag) {
        onDispose { onDisposeBounds() }
    }

    val bg = when {
        isHoveredTarget -> keyColors.linkAccent.copy(alpha = 0.25f)
        isLink -> keyColors.linkContainer
        isFocused -> keyColors.memoryChipContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val fg = when {
        isLink -> keyColors.onLinkContainer
        isFocused -> keyColors.memoryChipContent
        else -> MaterialTheme.colorScheme.onSurface
    }
    val border = when {
        isHoveredTarget -> BorderStroke(2.dp, keyColors.linkAccent)
        isFocused -> BorderStroke(1.5.dp, keyColors.linkAccent)
        isLink -> BorderStroke(1.dp, keyColors.linkAccent.copy(alpha = 0.55f))
        showDropHintRing -> BorderStroke(1.dp, keyColors.linkAccent.copy(alpha = 0.45f))
        else -> null
    }

    Surface(
        color = bg,
        shape = RoundedCornerShape(12.dp),
        border = border,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .onGloballyPositioned { coords ->
                chipCoords = coords
                onBounds(coords)
            }
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onTap)
            .pointerInput(tag, text) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { offset ->
                        val root = canvasCoordsProvider()
                        val local = if (root != null && chipCoords != null && root.isAttached && chipCoords!!.isAttached) {
                            root.localPositionOf(chipCoords!!, offset)
                        } else {
                            Offset.Zero
                        }
                        onStartDrag(dragPayloadProvider(), local)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDragMoveBy(dragAmount)
                    },
                    onDragEnd = { onDragEnd() },
                    onDragCancel = { onDragCancel() }
                )
            }
            .testTag(tag)
            .semantics { contentDescription = contentDesc }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (isLink) {
                Icon(
                    imageVector = Icons.Rounded.Link,
                    contentDescription = null,
                    tint = keyColors.linkAccent,
                    modifier = Modifier.size(14.dp)
                )
            } else if (isPinned) {
                Icon(
                    imageVector = Icons.Rounded.PushPin,
                    contentDescription = stringResource(R.string.chains_pinned_badge),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFeatureSettings = TabularFeatures,
                    fontWeight = if (isLink || isFocused) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GuideBannerCard(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val keyColors = LocalCalculatorKeyColors.current
    Surface(
        color = keyColors.displaySurface,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = modifier.testTag("chains_guide_banner")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.fillMaxWidth()) {
                ChainsEditorialImage(
                    drawableRes = R.drawable.img_chains_guide_banner,
                    contentDescription = stringResource(R.string.cd_chains_guide_art),
                    cornerRadius = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 4.8f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .testTag("chains_guide_dismiss")
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        shape = CircleShape
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.chains_guide_dismiss),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(4.dp).size(18.dp)
                        )
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.chains_guide_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.chains_guide_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onDismiss) {
                    Text(
                        text = stringResource(R.string.chains_guide_dismiss),
                        color = keyColors.linkAccent
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptySheetView(
    onAddFirstLine: () -> Unit,
    onLoadExample: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .padding(horizontal = 28.dp, vertical = 20.dp)
            .testTag("chains_empty_state"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        ChainsEditorialImage(
            drawableRes = R.drawable.img_chains_empty,
            contentDescription = stringResource(R.string.cd_chains_empty_art),
            modifier = Modifier
                .widthIn(max = 260.dp)
                .fillMaxWidth(0.76f)
                .aspectRatio(4f / 3f)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.chains_empty_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.chains_empty_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 320.dp)
        )
        Spacer(modifier = Modifier.height(18.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onAddFirstLine,
                modifier = Modifier.testTag("chains_empty_add_line")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.chains_empty_start))
            }
            FilledTonalButton(
                onClick = onLoadExample,
                modifier = Modifier.testTag("chains_empty_load_example")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.chains_empty_load_example))
            }
        }
    }
}
