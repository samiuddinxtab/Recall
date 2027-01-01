package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.example.ui.theme.KeycapFaceStyle
import com.example.ui.theme.LocalCalculatorFonts
import kotlin.math.min

/**
 * Continuous-curvature squircle (superellipse-inspired) [Shape] where curved corners
 * blend smoothly into straight edges like a sculpted mechanical keycap.
 */
class ContinuousSquircleShape(
    private val cornerRadius: Dp,
    private val smoothing: Float = 0.62f
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val radiusPx = with(density) { cornerRadius.toPx() }
        val path = Path()
        addSquirclePath(
            path = path,
            left = 0f,
            top = 0f,
            right = size.width,
            bottom = size.height,
            cornerRadiusPx = radiusPx,
            smoothing = smoothing
        )
        return Outline.Generic(path)
    }
}

/**
 * Appends a smooth continuous-corner squircle contour into [path] using cubic Bezier curves
 * with Figma-style corner smoothing so corners transition seamlessly from straight edges.
 */
internal fun addSquirclePath(
    path: Path,
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    cornerRadiusPx: Float,
    smoothing: Float = 0.62f
) {
    path.reset()
    val width = (right - left).coerceAtLeast(0f)
    val height = (bottom - top).coerceAtLeast(0f)
    if (width <= 0f || height <= 0f) return

    val maxR = min(width, height) * 0.5f
    val r = cornerRadiusPx.coerceIn(0f, maxR)
    val s = smoothing.coerceIn(0f, 1f)
    val p = min(r * (1f + s * 0.52f), maxR)
    val handleOuter = p * 0.42f
    val handleInner = r * 0.08f

    path.moveTo(left + p, top)
    path.lineTo(right - p, top)
    path.cubicTo(
        right - handleOuter, top,
        right, top + handleInner,
        right, top + p
    )
    path.lineTo(right, bottom - p)
    path.cubicTo(
        right, bottom - handleInner,
        right - handleOuter, bottom,
        right - p, bottom
    )
    path.lineTo(left + p, bottom)
    path.cubicTo(
        left + handleOuter, bottom,
        left, bottom - handleInner,
        left, bottom - p
    )
    path.lineTo(left, top + p)
    path.cubicTo(
        left, top + handleInner,
        left + handleOuter, top,
        left + p, top
    )
    path.close()
}

/**
 * Tactile 3D sculpted keycap used exclusively by [com.example.domain.ThemeMode.TACTILE_KEYCAP].
 * Supports toggling between the full rounded-stroke custom vector glyph set ([useVectorGlyphs] = true)
 * and rounded Google Sans Flex (`ROND = 90`) legends ([useVectorGlyphs] = false).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TactileKeycapButton(
    style: KeycapFaceStyle,
    shadowColor: Color,
    label: String?,
    contentDesc: String,
    tag: String,
    fontSize: TextUnit,
    fontWeight: FontWeight,
    cornerRadius: Dp,
    skirtDepth: Dp,
    hapticsEnabled: Boolean,
    soundEnabled: Boolean,
    useVectorGlyphs: Boolean,
    onPressDown: () -> Unit,
    onClick: () -> Unit,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    glyph: KeycapGlyph? = null,
    decimalSeparatorLegend: Char? = null,
    onLongClickLabel: String? = null,
    onLongClick: (() -> Unit)? = null,
    iconContent: (@Composable () -> Unit)? = null,
    textFontFamily: FontFamily? = null,
    textOpticalOffsetYFraction: Float = 0f,
    modifier: Modifier = Modifier
) {
    val fonts = LocalCalculatorFonts.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val currentOnPressDown by rememberUpdatedState(onPressDown)
    val density = LocalDensity.current
    var pressFeedbackFired by remember { mutableStateOf(false) }

    // Mechanical actuation: fire unified VibratorManager + SoundPool press-down feedback immediately on touch-down.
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

    val pressTravelState = animateDpAsState(
        targetValue = if (isPressed) skirtDepth else 0.dp,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = 1350f
        ),
        label = "keycap_press_travel"
    )

    val rimStrokePx = with(density) { 1.6.dp.toPx() }
    val skirtDepthPx = with(density) { skirtDepth.toPx() }
    val cornerRadiusPx = with(density) { cornerRadius.toPx() }

    val shadowBottomAllowance = 3.dp
    val shadowBottomPx = with(density) { shadowBottomAllowance.toPx() }

    val reusablePath = remember { Path() }
    val skirtDarker = remember(style.skirt) { lerp(style.skirt, Color.Black, 0.14f) }
    val skirtColors = remember(style.skirt, skirtDarker) { listOf(style.skirt, skirtDarker) }
    val faceColors = remember(style.faceTop, style.faceBottom) { listOf(style.faceTop, style.faceBottom) }
    val restRimStops = remember(style.topRim) {
        arrayOf(
            0.0f to style.topRim.copy(alpha = 0.95f),
            0.32f to style.topRim.copy(alpha = 0.28f),
            0.68f to Color.Transparent,
            1.0f to Color.Black.copy(alpha = 0.05f)
        )
    }
    val pressedRimStops = remember(style.topRim) {
        arrayOf(
            0.0f to style.topRim.copy(alpha = 0.65f),
            0.32f to style.topRim.copy(alpha = 0.14f),
            0.68f to Color.Transparent,
            1.0f to Color.Black.copy(alpha = 0.05f)
        )
    }

    Box(
        modifier = modifier
            .testTag(tag)
            .semantics { contentDescription = contentDesc }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = {
                    if (!pressFeedbackFired) {
                        currentOnPressDown()
                    }
                    pressFeedbackFired = false
                    onClick()
                },
                onLongClickLabel = onLongClickLabel,
                onLongClick = onLongClick
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            val travelPx = pressTravelState.value.toPx().coerceIn(0f, skirtDepthPx)
            val pressProgress = if (skirtDepthPx > 0f) (travelPx / skirtDepthPx).coerceIn(0f, 1f) else 0f

            val bodyBottom = (h - shadowBottomPx).coerceAtLeast(skirtDepthPx + 1f)
            val faceTop = travelPx
            val faceBottom = (bodyBottom - skirtDepthPx + travelPx).coerceAtLeast(faceTop + 1f)

            // 1. Soft multi-pass ambient drop shadow (compresses as key travels down, zero per-frame allocations)
            val shadowSpreadScale = 1f - pressProgress * 0.72f
            val shadowDropOffset = 2.8.dp.toPx() * (1f - pressProgress * 0.85f)
            val shadowAlphaScale = 1f - pressProgress * 0.55f

            fun drawShadowPass(expand: Float, yOff: Float, alpha: Float) {
                addSquirclePath(
                    path = reusablePath,
                    left = -expand * 0.3f,
                    top = (skirtDepthPx + yOff * 0.6f).coerceAtMost(bodyBottom - 1f),
                    right = w + expand * 0.3f,
                    bottom = (bodyBottom + yOff + expand * 0.35f).coerceAtMost(h),
                    cornerRadiusPx = cornerRadiusPx + expand * 0.2f
                )
                drawPath(path = reusablePath, color = shadowColor.copy(alpha = alpha))
            }

            drawShadowPass(
                expand = 3.2.dp.toPx() * shadowSpreadScale,
                yOff = shadowDropOffset + 1.4.dp.toPx() * shadowSpreadScale,
                alpha = 0.12f * shadowAlphaScale
            )
            drawShadowPass(
                expand = 1.8.dp.toPx() * shadowSpreadScale,
                yOff = shadowDropOffset + 0.6.dp.toPx() * shadowSpreadScale,
                alpha = 0.20f * shadowAlphaScale
            )
            drawShadowPass(
                expand = 0.6.dp.toPx() * shadowSpreadScale,
                yOff = shadowDropOffset,
                alpha = 0.26f * shadowAlphaScale
            )

            // 2. Extruded side-wall skirt (sits underneath top face)
            addSquirclePath(
                path = reusablePath,
                left = 0f,
                top = (faceTop + skirtDepthPx * 0.32f).coerceAtMost(bodyBottom - 1f),
                right = w,
                bottom = bodyBottom,
                cornerRadiusPx = cornerRadiusPx
            )
            drawPath(
                path = reusablePath,
                brush = Brush.verticalGradient(
                    colors = skirtColors,
                    startY = faceTop,
                    endY = bodyBottom
                )
            )

            // 3. Sculpted top face with overhead vertical gradient
            addSquirclePath(
                path = reusablePath,
                left = 0f,
                top = faceTop,
                right = w,
                bottom = faceBottom,
                cornerRadiusPx = cornerRadiusPx
            )
            drawPath(
                path = reusablePath,
                brush = Brush.verticalGradient(
                    colors = faceColors,
                    startY = faceTop,
                    endY = faceBottom
                )
            )

            // 4. Beveled top-edge inner rim highlight catching overhead light
            val rimInset = rimStrokePx * 0.55f
            addSquirclePath(
                path = reusablePath,
                left = rimInset,
                top = faceTop + rimInset,
                right = w - rimInset,
                bottom = faceBottom - rimInset,
                cornerRadiusPx = (cornerRadiusPx - rimInset).coerceAtLeast(2f)
            )
            drawPath(
                path = reusablePath,
                brush = Brush.verticalGradient(
                    colorStops = if (isPressed) pressedRimStops else restRimStops,
                    startY = faceTop,
                    endY = faceBottom
                ),
                style = Stroke(width = rimStrokePx)
            )
        }

        // Foreground legend translates vertically with the depressed top face.
        val restCenterLiftPx = -((skirtDepthPx + shadowBottomPx) * 0.5f)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val travelPx = pressTravelState.value.toPx().coerceIn(0f, skirtDepthPx)
                    translationY = restCenterLiftPx + travelPx
                }
                .padding(horizontal = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            when {
                useVectorGlyphs && glyph != null -> {
                    KeycapVectorGlyph(
                        glyph = glyph,
                        color = style.content,
                        decimalSeparatorLegend = decimalSeparatorLegend
                    )
                }
                iconContent != null -> {
                    iconContent()
                }
                label != null -> {
                    Text(
                        text = label,
                        fontFamily = textFontFamily ?: fonts.keycap,
                        fontWeight = fontWeight,
                        fontSize = fontSize,
                        letterSpacing = letterSpacing,
                        color = style.content,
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
}
