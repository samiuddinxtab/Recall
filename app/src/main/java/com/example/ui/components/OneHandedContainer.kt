package com.example.ui.components

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.AppSettings
import com.example.domain.OneHandedSide
import kotlin.math.roundToInt

/**
 * Samsung One UI–inspired container that shrinks, docks, and interactively resizes [content]
 * purely via GPU `graphicsLayer` transforms (uniform scale, translation, rounded clipping,
 * and elevation) paired with a subtle unclipped outer perimeter glow and a corner resize grip.
 *
 * Keeping the inner calculator at its natural measured size completely eliminates per-frame
 * re-measure/re-layout, text reflow, and recomposition jitter during enter/exit, side-switch,
 * and live resize gestures.
 */
@Composable
fun OneHandedContainer(
    active: Boolean,
    side: OneHandedSide,
    hapticsEnabled: Boolean,
    onExit: () -> Unit,
    onToggleSide: () -> Unit,
    modifier: Modifier = Modifier,
    scale: Float = AppSettings.DEFAULT_ONE_HANDED_SCALE,
    onScaleChange: (Float) -> Unit = {},
    resizeHandleTargetModifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    val density = LocalDensity.current
    val tactile = LocalTactileFeedback.current
    val isRightAligned = side == OneHandedSide.RIGHT
    val clampedTargetScale = AppSettings.clampOneHandedScale(scale)

    var isResizing by remember { mutableStateOf(false) }
    var dragScale by remember { mutableFloatStateOf(clampedTargetScale) }
    val handleRootOffset = remember { OffsetHolder() }
    val gripPath = remember { Path() }

    BackHandler(enabled = active, onBack = onExit)

    // Single cohesive curve for entering/exiting so scale, translation, corner radius,
    // scrim opacity, glow, and shadow stay strictly in phase with zero overshoot.
    val progressState = animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (active) ENTER_DURATION_MS else EXIT_DURATION_MS,
            easing = OneUiEmphasizedEasing
        ),
        label = "one_handed_progress"
    )

    // Smooth non-bouncy glide when swapping between left and right hand.
    val sideBiasState = animateFloatAsState(
        targetValue = if (isRightAligned) 1f else -1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = 460f
        ),
        label = "one_handed_side_bias"
    )

    // 1:1 fingertip tracking while dragging; crisp non-bouncy spring on external updates/resets.
    val effectiveTargetScaleState = animateFloatAsState(
        targetValue = if (isResizing) dragScale else clampedTargetScale,
        animationSpec = if (isResizing) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = 520f
            )
        },
        label = "one_handed_target_scale"
    )

    // Smoothly amplifies the perimeter glow while the user grabs the resize handle.
    val resizeHighlightState = animateFloatAsState(
        targetValue = if (isResizing && active) 1f else 0f,
        animationSpec = tween(durationMillis = 160),
        label = "one_handed_resize_highlight"
    )

    val scrimColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val frameBgColor = MaterialTheme.colorScheme.background
    val frameBorderColor = MaterialTheme.colorScheme.outlineVariant
    val glowColor = MaterialTheme.colorScheme.primary
    val backdropCd = stringResource(R.string.cd_one_handed_backdrop)
    val resizeHandleCd = stringResource(R.string.cd_one_handed_resize_handle)

    val marginPx = with(density) { FRAME_OUTER_MARGIN.toPx() }
    val maxCornerPx = with(density) { FRAME_MAX_CORNER.toPx() }
    val maxShadowPx = with(density) { FRAME_MAX_ELEVATION.toPx() }
    val handleSizePx = with(density) { RESIZE_HANDLE_SIZE.toPx() }
    val handleOutsetPx = with(density) { RESIZE_HANDLE_OUTSET.toPx() }
    val badgeTopOffsetPx = with(density) { 42.dp.toPx() }
    val badgeMinTopPx = with(density) { 8.dp.toPx() }

    val glowOuterWidthBasePx = with(density) { 18.dp.toPx() }
    val glowOuterWidthBoostPx = with(density) { 10.dp.toPx() }
    val glowMidWidthBasePx = with(density) { 9.dp.toPx() }
    val glowMidWidthBoostPx = with(density) { 5.dp.toPx() }
    val glowTightWidthBasePx = with(density) { 3.5.dp.toPx() }
    val glowTightWidthBoostPx = with(density) { 2.dp.toPx() }
    val innerRimBasePx = with(density) { 1.25.dp.toPx() }
    val innerRimBoostPx = with(density) { 0.75.dp.toPx() }

    val currentIsRightAligned by rememberUpdatedState(isRightAligned)
    val currentHapticsEnabled by rememberUpdatedState(hapticsEnabled)
    val currentTactile by rememberUpdatedState(tactile)
    val currentOnScaleChange by rememberUpdatedState(onScaleChange)
    val currentClampedTargetScale by rememberUpdatedState(clampedTargetScale)

    val displayPercent = ((if (isResizing) dragScale else clampedTargetScale) * 100f).roundToInt()
    val scalePercentText = stringResource(R.string.one_handed_scale_percent, displayPercent)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                val p = progressState.value.coerceIn(0f, 1f)
                if (p > 0.001f) {
                    drawRect(color = scrimColor.copy(alpha = MAX_SCRIM_ALPHA * p))

                    // Draw feathered outer bloom OUTSIDE the clipped calculator frame so the
                    // glow radiates smoothly across the backdrop at every scale and frame.
                    val geom = computeFrameGeometry(
                        parentWidthPx = size.width,
                        parentHeightPx = size.height,
                        progress = p,
                        targetScale = effectiveTargetScaleState.value,
                        sideBias = sideBiasState.value,
                        marginPx = marginPx,
                        maxCornerPx = maxCornerPx
                    )
                    val h = resizeHighlightState.value.coerceIn(0f, 1f)

                    val outerW = glowOuterWidthBasePx + glowOuterWidthBoostPx * h
                    val outerExpand = outerW * 0.5f
                    drawRoundRect(
                        color = glowColor.copy(alpha = (0.055f + 0.055f * h) * p),
                        topLeft = Offset(geom.left - outerExpand, geom.top - outerExpand),
                        size = Size(geom.width + outerW, geom.height + outerW),
                        cornerRadius = CornerRadius(geom.cornerPx + outerExpand, geom.cornerPx + outerExpand),
                        style = Stroke(width = outerW)
                    )
                    val midW = glowMidWidthBasePx + glowMidWidthBoostPx * h
                    val midExpand = midW * 0.5f
                    drawRoundRect(
                        color = glowColor.copy(alpha = (0.11f + 0.09f * h) * p),
                        topLeft = Offset(geom.left - midExpand, geom.top - midExpand),
                        size = Size(geom.width + midW, geom.height + midW),
                        cornerRadius = CornerRadius(geom.cornerPx + midExpand, geom.cornerPx + midExpand),
                        style = Stroke(width = midW)
                    )
                    val tightW = glowTightWidthBasePx + glowTightWidthBoostPx * h
                    val tightExpand = tightW * 0.5f
                    drawRoundRect(
                        color = glowColor.copy(alpha = (0.20f + 0.16f * h) * p),
                        topLeft = Offset(geom.left - tightExpand, geom.top - tightExpand),
                        size = Size(geom.width + tightW, geom.height + tightW),
                        cornerRadius = CornerRadius(geom.cornerPx + tightExpand, geom.cornerPx + tightExpand),
                        style = Stroke(width = tightW)
                    )
                }
            }
    ) {
        val parentWidthPx = constraints.maxWidth.toFloat()
        val parentHeightPx = constraints.maxHeight.toFloat()
        val currentParentWidthPx by rememberUpdatedState(parentWidthPx)
        val currentParentHeightPx by rememberUpdatedState(parentHeightPx)

        // Tap-outside backdrop hit layer (active only in one-handed mode)
        if (active) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("one_handed_backdrop")
                    .semantics { contentDescription = backdropCd }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClickLabel = backdropCd,
                        onClick = onExit
                    )
            )
        }

        // Upper reachability header (adapts cleanly when user resizes window close to 90% without recomposing parent)
        AnimatedVisibility(
            visible = active,
            enter = fadeIn(tween(durationMillis = 200, delayMillis = 60)),
            exit = fadeOut(tween(durationMillis = 120)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .layout { measurable, constraints ->
                    val fraction = (1f - effectiveTargetScaleState.value).coerceIn(0.10f, 0.45f)
                    val targetHeight = (constraints.maxHeight * fraction).toInt().coerceIn(0, constraints.maxHeight)
                    val placeable = measurable.measure(
                        constraints.copy(minHeight = targetHeight, maxHeight = targetHeight)
                    )
                    layout(placeable.width, placeable.height) {
                        placeable.placeRelative(0, 0)
                    }
                }
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isCompactHeader = maxHeight < 118.dp
                if (isCompactHeader) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.one_handed_label),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        ExitFullScreenPill(
                            hapticsEnabled = hapticsEnabled,
                            onExit = onExit
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.one_handed_label),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.one_handed_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        ExitFullScreenPill(
                            hapticsEnabled = hapticsEnabled,
                            onExit = onExit
                        )
                    }
                }
            }
        }

        // Signature One UI side-gutter chevron to glide between left and right hands.
        // Smoothly fades out when resized near full width so it never crowds or clips.
        val showSideChevron by remember(active) {
            derivedStateOf { active && ((0.89f - effectiveTargetScaleState.value) / 0.06f) > 0.05f }
        }
        val isChevronEnabled by remember {
            derivedStateOf { ((0.89f - effectiveTargetScaleState.value) / 0.06f) > 0.25f }
        }
        AnimatedVisibility(
            visible = showSideChevron,
            enter = fadeIn(tween(durationMillis = 200, delayMillis = 60)) +
                scaleIn(initialScale = 0.88f, animationSpec = tween(durationMillis = 220)),
            exit = fadeOut(tween(durationMillis = 110)) +
                scaleOut(targetScale = 0.88f, animationSpec = tween(durationMillis = 110)),
            modifier = Modifier
                .align(if (isRightAligned) Alignment.BottomStart else Alignment.BottomEnd)
                .layout { measurable, constraints ->
                    val scaleVal = effectiveTargetScaleState.value
                    val widthFraction = (1f - scaleVal).coerceAtLeast(0.11f)
                    val heightFraction = scaleVal.coerceIn(AppSettings.MIN_ONE_HANDED_SCALE, AppSettings.MAX_ONE_HANDED_SCALE)
                    val targetWidth = (constraints.maxWidth * widthFraction).toInt().coerceIn(0, constraints.maxWidth)
                    val targetHeight = (constraints.maxHeight * heightFraction).toInt().coerceIn(0, constraints.maxHeight)
                    val placeable = measurable.measure(
                        constraints.copy(
                            minWidth = targetWidth,
                            maxWidth = targetWidth,
                            minHeight = targetHeight,
                            maxHeight = targetHeight
                        )
                    )
                    layout(placeable.width, placeable.height) {
                        placeable.placeRelative(0, 0)
                    }
                }
                .padding(bottom = FRAME_OUTER_MARGIN)
                .graphicsLayer {
                    val chevronAlpha = ((0.89f - effectiveTargetScaleState.value) / 0.06f).coerceIn(0f, 1f)
                    alpha = chevronAlpha
                    val sc = 0.85f + 0.15f * chevronAlpha
                    scaleX = sc
                    scaleY = sc
                }
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.94f),
                    shadowElevation = 0.dp
                ) {
                    IconButton(
                        enabled = isChevronEnabled,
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
                            onToggleSide()
                        },
                        modifier = Modifier.testTag("one_handed_switch_side_button")
                    ) {
                        Icon(
                            imageVector = if (isRightAligned) {
                                Icons.AutoMirrored.Rounded.KeyboardArrowLeft
                            } else {
                                Icons.AutoMirrored.Rounded.KeyboardArrowRight
                            },
                            contentDescription = stringResource(
                                if (isRightAligned) {
                                    R.string.cd_one_handed_switch_left
                                } else {
                                    R.string.cd_one_handed_switch_right
                                }
                            ),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }

        val frameClipShape = remember(maxCornerPx) {
            object : Shape {
                override fun createOutline(
                    size: Size,
                    layoutDirection: LayoutDirection,
                    density: Density
                ): Outline {
                    val p = progressState.value.coerceIn(0f, 1f)
                    val r = maxCornerPx * p
                    return Outline.Rounded(
                        RoundRect(
                            left = 0f,
                            top = 0f,
                            right = size.width,
                            bottom = size.height,
                            cornerRadius = CornerRadius(r, r)
                        )
                    )
                }
            }
        }

        // GPU-transformed calculator frame: never re-measures or reflows children during animation
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = progressState.value.coerceIn(0f, 1f)
                    val geom = computeFrameGeometry(
                        parentWidthPx = parentWidthPx,
                        parentHeightPx = parentHeightPx,
                        progress = p,
                        targetScale = effectiveTargetScaleState.value,
                        sideBias = sideBiasState.value,
                        marginPx = marginPx,
                        maxCornerPx = maxCornerPx
                    )

                    transformOrigin = TransformOrigin.Center
                    scaleX = geom.scale
                    scaleY = geom.scale
                    translationX = geom.translationX
                    translationY = geom.translationY

                    if (p > 0.001f) {
                        shape = frameClipShape
                        clip = true
                        shadowElevation = maxShadowPx * p
                    } else {
                        clip = false
                        shadowElevation = 0f
                    }
                }
                .drawBehind {
                    if (progressState.value > 0.001f) {
                        drawRect(color = frameBgColor)
                    }
                }
                .drawWithContent {
                    drawContent()
                    val p = progressState.value.coerceIn(0f, 1f)
                    if (p > 0.01f) {
                        val s = (1f - (1f - effectiveTargetScaleState.value) * p).coerceAtLeast(0.01f)
                        val h = resizeHighlightState.value.coerceIn(0f, 1f)
                        val strokeWidth = (innerRimBasePx + innerRimBoostPx * h) / s
                        val inset = strokeWidth * 0.5f
                        val radius = (maxCornerPx * p - inset).coerceAtLeast(0f)
                        val rimColor = lerp(frameBorderColor, glowColor, 0.55f + 0.45f * h)
                        drawRoundRect(
                            color = rimColor.copy(alpha = (0.65f + 0.30f * h) * p),
                            topLeft = Offset(inset, inset),
                            size = Size(
                                (size.width - strokeWidth).coerceAtLeast(0f),
                                (size.height - strokeWidth).coerceAtLeast(0f)
                            ),
                            cornerRadius = CornerRadius(radius, radius),
                            style = Stroke(width = strokeWidth)
                        )
                    }
                }
                .then(
                    if (active) {
                        // Register a hit-test barrier inside the transformed frame bounds so missed
                        // taps on key gaps, rounded corners, or padding never fall through to
                        // one_handed_backdrop. Awaiting Final without consuming leaves all child
                        // taps, long-presses, drags, and scrolls completely unaffected.
                        Modifier.pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    awaitPointerEvent(PointerEventPass.Final)
                                }
                            }
                        }
                    } else {
                        Modifier
                    }
                )
                .testTag("one_handed_frame")
        ) {
            content()
        }

        // Sleek floating scale percentage pill shown only while actively dragging to resize
        AnimatedVisibility(
            visible = active && isResizing,
            enter = fadeIn(tween(110)) + scaleIn(initialScale = 0.88f, animationSpec = tween(140)),
            exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.88f, animationSpec = tween(140)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset {
                    val p = progressState.value.coerceIn(0f, 1f)
                    val geom = computeFrameGeometry(
                        parentWidthPx = parentWidthPx,
                        parentHeightPx = parentHeightPx,
                        progress = p,
                        targetScale = effectiveTargetScaleState.value,
                        sideBias = sideBiasState.value,
                        marginPx = marginPx,
                        maxCornerPx = maxCornerPx
                    )
                    val centerOffsetX = (geom.left + geom.width * 0.5f - parentWidthPx * 0.5f).roundToInt()
                    val y = (geom.top - badgeTopOffsetPx).coerceAtLeast(badgeMinTopPx).roundToInt()
                    IntOffset(centerOffsetX, y)
                }
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.92f),
                shadowElevation = 4.dp,
                modifier = Modifier.testTag("one_handed_scale_badge")
            ) {
                Text(
                    text = scalePercentText,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.inverseOnSurface,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }

        // Corner resize grip hugging the free top inner corner (48dp touch target)
        if (active) {
            Box(
                modifier = Modifier
                    .size(RESIZE_HANDLE_SIZE)
                    .offset {
                        val p = progressState.value.coerceIn(0f, 1f)
                        val geom = computeFrameGeometry(
                            parentWidthPx = parentWidthPx,
                            parentHeightPx = parentHeightPx,
                            progress = p,
                            targetScale = effectiveTargetScaleState.value,
                            sideBias = sideBiasState.value,
                            marginPx = marginPx,
                            maxCornerPx = maxCornerPx
                        )
                        val x = if (isRightAligned) {
                            geom.left - handleOutsetPx
                        } else {
                            geom.left + geom.width - handleSizePx + handleOutsetPx
                        }
                        val y = geom.top - handleOutsetPx
                        IntOffset(x.roundToInt(), y.roundToInt())
                    }
                    .graphicsLayer {
                        val p = progressState.value.coerceIn(0f, 1f)
                        alpha = ((p - 0.5f) / 0.5f).coerceIn(0f, 1f)
                    }
                    .onGloballyPositioned { coordinates ->
                        handleRootOffset.value = coordinates.positionInRoot()
                    }
                    .then(resizeHandleTargetModifier)
                    .testTag("one_handed_resize_handle")
                    .semantics {
                        contentDescription = resizeHandleCd
                        stateDescription = scalePercentText
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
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
                                currentOnScaleChange(AppSettings.DEFAULT_ONE_HANDED_SCALE)
                            }
                        )
                    }
                    .pointerInput(Unit) {
                        var hitBound = false
                        var dragStartScale = AppSettings.DEFAULT_ONE_HANDED_SCALE
                        var dragStartRoot = Offset.Zero
                        detectDragGestures(
                            onDragStart = { localStart ->
                                dragStartScale = currentClampedTargetScale
                                dragStartRoot = localStart + handleRootOffset.value
                                dragScale = dragStartScale
                                isResizing = true
                                hitBound = false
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
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                // Compute total displacement in root space so the handle's own
                                // offset movement never damps or distorts fingertip tracking.
                                val totalDelta = (change.position + handleRootOffset.value) - dragStartRoot
                                val dirX = if (currentIsRightAligned) -totalDelta.x else totalDelta.x
                                val dirY = -totalDelta.y
                                val w = currentParentWidthPx.coerceAtLeast(1f)
                                val h = currentParentHeightPx.coerceAtLeast(1f)
                                val delta = ((dirX / w) + (dirY / h)) * 0.5f
                                val rawNext = dragStartScale + delta
                                val clamped = AppSettings.clampOneHandedScale(rawNext)
                                val atBound = rawNext <= AppSettings.MIN_ONE_HANDED_SCALE ||
                                    rawNext >= AppSettings.MAX_ONE_HANDED_SCALE
                                if (atBound && !hitBound) {
                                    val controller = currentTactile
                                    if (controller != null) {
                                        controller.performHaptic(
                                            enabled = currentHapticsEnabled,
                                            effect = TactileEffect.BOUNDARY,
                                            fallbackView = view
                                        )
                                    } else if (currentHapticsEnabled) {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    }
                                    hitBound = true
                                } else if (!atBound) {
                                    hitBound = false
                                }
                                dragScale = clamped
                            },
                            onDragEnd = {
                                val finalScale = AppSettings.clampOneHandedScale(dragScale)
                                currentOnScaleChange(finalScale)
                                isResizing = false
                            },
                            onDragCancel = {
                                val finalScale = AppSettings.clampOneHandedScale(dragScale)
                                currentOnScaleChange(finalScale)
                                isResizing = false
                            }
                        )
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val h = resizeHighlightState.value.coerceIn(0f, 1f)
                    val s = effectiveTargetScaleState.value
                    val p = progressState.value.coerceIn(0f, 1f)

                    val gapPx = 4.5.dp.toPx()
                    val frameCornerPx = maxCornerPx * p * s
                    val arcRadius = (frameCornerPx + gapPx).coerceAtLeast(10.dp.toPx())
                    val legLength = 6.dp.toPx()
                    val strokeW = (2.8.dp + 0.9.dp * h).toPx()
                    val haloW = (7.dp + 3.dp * h).toPx()

                    // Align bracket concentrically outside the frame's rounded corner
                    val cornerOffset = handleOutsetPx - gapPx
                    gripPath.reset()
                    if (isRightAligned) {
                        val left = cornerOffset
                        val top = cornerOffset
                        gripPath.moveTo(left, top + arcRadius + legLength)
                        gripPath.lineTo(left, top + arcRadius)
                        gripPath.arcTo(
                            rect = Rect(left, top, left + arcRadius * 2f, top + arcRadius * 2f),
                            startAngleDegrees = 180f,
                            sweepAngleDegrees = 90f,
                            forceMoveTo = false
                        )
                        gripPath.lineTo(left + arcRadius + legLength, top)
                    } else {
                        val right = size.width - cornerOffset
                        val top = cornerOffset
                        gripPath.moveTo(right, top + arcRadius + legLength)
                        gripPath.lineTo(right, top + arcRadius)
                        gripPath.arcTo(
                            rect = Rect(right - arcRadius * 2f, top, right, top + arcRadius * 2f),
                            startAngleDegrees = 0f,
                            sweepAngleDegrees = -90f,
                            forceMoveTo = false
                        )
                        gripPath.lineTo(right - arcRadius - legLength, top)
                    }

                    // Soft glow halo underneath the grip
                    drawPath(
                        path = gripPath,
                        color = glowColor.copy(alpha = (0.18f + 0.16f * h) * p),
                        style = Stroke(width = haloW, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    // Crisp foreground corner grip
                    drawPath(
                        path = gripPath,
                        color = glowColor.copy(alpha = (0.72f + 0.28f * h) * p),
                        style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
        }
    }
}

@Composable
private fun ExitFullScreenPill(
    hapticsEnabled: Boolean,
    onExit: () -> Unit
) {
    val view = LocalView.current
    val tactile = LocalTactileFeedback.current
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        ),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("one_handed_exit_button")
            .clickable(role = Role.Button) {
                if (tactile != null) {
                    tactile.performHaptic(
                        enabled = hapticsEnabled,
                        effect = TactileEffect.TICK,
                        fallbackView = view
                    )
                } else if (hapticsEnabled) {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                }
                onExit()
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.OpenInFull,
                contentDescription = stringResource(R.string.cd_one_handed_exit),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.one_handed_full_screen),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class FrameGeometry(
    val scale: Float,
    val translationX: Float,
    val translationY: Float,
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
    val cornerPx: Float
)

private fun computeFrameGeometry(
    parentWidthPx: Float,
    parentHeightPx: Float,
    progress: Float,
    targetScale: Float,
    sideBias: Float,
    marginPx: Float,
    maxCornerPx: Float
): FrameGeometry {
    val p = progress.coerceIn(0f, 1f)
    val s = (1f - (1f - targetScale) * p).coerceIn(0.01f, 1f)
    val width = parentWidthPx * s
    val height = parentHeightPx * s
    val maxTx = ((parentWidthPx - width) * 0.5f - marginPx).coerceAtLeast(0f)
    val maxTy = ((parentHeightPx - height) * 0.5f - marginPx).coerceAtLeast(0f)
    val tx = maxTx * sideBias * p
    val ty = maxTy * p
    val left = (parentWidthPx - width) * 0.5f + tx
    val top = (parentHeightPx - height) * 0.5f + ty
    val cornerPx = maxCornerPx * p * s
    return FrameGeometry(
        scale = s,
        translationX = tx,
        translationY = ty,
        left = left,
        top = top,
        width = width,
        height = height,
        cornerPx = cornerPx
    )
}

private class OffsetHolder(var value: Offset = Offset.Zero)

private const val MAX_SCRIM_ALPHA = 0.55f
private const val ENTER_DURATION_MS = 280
private const val EXIT_DURATION_MS = 240
private val FRAME_OUTER_MARGIN = 8.dp
private val FRAME_MAX_CORNER = 36.dp
private val FRAME_MAX_ELEVATION = 10.dp
private val RESIZE_HANDLE_SIZE = 48.dp
private val RESIZE_HANDLE_OUTSET = 32.dp
private val OneUiEmphasizedEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
