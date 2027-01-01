package com.example.ui.onboarding

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateRectAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.OneHandedSide
import com.example.domain.ThemeMode
import com.example.ui.components.LocalTactileFeedback
import com.example.ui.components.TactileEffect
import com.example.ui.theme.themeSwatchFor
import kotlin.math.roundToInt

/**
 * Named UI targets that interactive spotlight coach marks can highlight in real time.
 */
enum class OnboardingTarget {
    DISPLAY,
    MEMORY_ROW,
    EQUALS,
    SETTINGS,
    RESIZE_HANDLE
}

/**
 * Holds live root-space bounding rectangles for [OnboardingTarget] elements without forcing
 * unrelated recompositions when layout changes.
 */
@Stable
class OnboardingBoundsState {
    private val boundsMap = mutableStateMapOf<OnboardingTarget, Rect>()

    fun update(target: OnboardingTarget, rect: Rect) {
        if (!rect.isEmpty && boundsMap[target] != rect) {
            boundsMap[target] = rect
        }
    }

    fun get(target: OnboardingTarget): Rect? = boundsMap[target]
}

@Composable
fun rememberOnboardingBoundsState(): OnboardingBoundsState = remember { OnboardingBoundsState() }

/**
 * Registers this composable's live root-space bounds as an onboarding spotlight target.
 */
fun Modifier.onboardingTarget(
    target: OnboardingTarget,
    boundsState: OnboardingBoundsState
): Modifier = this.onGloballyPositioned { coordinates ->
    boundsState.update(target, coordinates.boundsInRoot())
}

/**
 * Metadata for a single interactive spotlight coach mark step.
 */
@Immutable
data class CoachMarkStep(
    val target: OnboardingTarget,
    val titleRes: Int,
    val bodyRes: Int,
    val cornerRadius: Dp = 24.dp,
    val padding: Dp = 6.dp,
    val tryActionLabelRes: Int? = null
)

val CalculatorTourSteps: List<CoachMarkStep> = listOf(
    CoachMarkStep(
        target = OnboardingTarget.DISPLAY,
        titleRes = R.string.coach_display_title,
        bodyRes = R.string.coach_display_body,
        cornerRadius = 28.dp,
        padding = 4.dp
    ),
    CoachMarkStep(
        target = OnboardingTarget.MEMORY_ROW,
        titleRes = R.string.coach_memory_title,
        bodyRes = R.string.coach_memory_body,
        cornerRadius = 28.dp,
        padding = 4.dp
    ),
    CoachMarkStep(
        target = OnboardingTarget.EQUALS,
        titleRes = R.string.coach_equals_title,
        bodyRes = R.string.coach_equals_body,
        cornerRadius = 26.dp,
        padding = 5.dp,
        tryActionLabelRes = R.string.onboarding_try_one_handed
    ),
    CoachMarkStep(
        target = OnboardingTarget.SETTINGS,
        titleRes = R.string.coach_settings_title,
        bodyRes = R.string.coach_settings_body,
        cornerRadius = 24.dp,
        padding = 4.dp
    )
)

val OneHandedResizeTipStep = CoachMarkStep(
    target = OnboardingTarget.RESIZE_HANDLE,
    titleRes = R.string.coach_resize_title,
    bodyRes = R.string.coach_resize_body,
    cornerRadius = 26.dp,
    padding = 6.dp
)

private data class WelcomeThemeOption(
    val mode: ThemeMode,
    val labelRes: Int
)

private val WelcomeThemeOptions = listOf(
    WelcomeThemeOption(ThemeMode.BRAUN, R.string.onboarding_theme_braun),
    WelcomeThemeOption(ThemeMode.TACTILE_KEYCAP, R.string.onboarding_theme_tactile_keycap),
    WelcomeThemeOption(ThemeMode.NORDIC_SLATE, R.string.onboarding_theme_nordic),
    WelcomeThemeOption(ThemeMode.AMOLED, R.string.onboarding_theme_amoled)
)

/**
 * Compact, single-screen fresh-install personalization overlay shown once before the user
 * starts calculating. Palette and hand choices update the live calculator immediately behind it.
 */
@Composable
fun WelcomePersonalizeOverlay(
    visible: Boolean,
    selectedTheme: ThemeMode,
    selectedHand: OneHandedSide,
    hapticsEnabled: Boolean,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectHand: (OneHandedSide) -> Unit,
    onStartTour: () -> Unit,
    onSkip: () -> Unit
) {
    val view = LocalView.current
    val tactile = LocalTactileFeedback.current
    val systemDark = isSystemInDarkTheme()
    val emitTap: () -> Unit = {
        if (tactile != null) {
            tactile.performHaptic(enabled = hapticsEnabled, effect = TactileEffect.TICK, fallbackView = view)
        } else if (hapticsEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }

    BackHandler(enabled = visible, onBack = onSkip)

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.94f, animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f)),
        exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.96f, animationSpec = tween(160))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("onboarding_welcome_overlay"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.42f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            )
            Surface(
                shape = RoundedCornerShape(32.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 4.dp,
                shadowElevation = 12.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth()
                    .widthIn(max = 400.dp)
                    .testTag("onboarding_welcome_card")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 22.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.onboarding_welcome_title),
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.onboarding_welcome_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Quick Question 1: Live palette preview picker
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.onboarding_choose_theme),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WelcomeThemeOptions.chunked(2).forEach { rowOptions ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowOptions.forEach { option ->
                                        val isSelected = selectedTheme == option.mode
                                        val swatch = themeSwatchFor(option.mode, systemDark)
                                        val borderColor by animateColorAsState(
                                            targetValue = if (isSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                            },
                                            label = "welcome_theme_border"
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                            } else {
                                                MaterialTheme.colorScheme.surface
                                            },
                                            border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 56.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .clickable(role = Role.RadioButton) {
                                                    emitTap()
                                                    onSelectTheme(option.mode)
                                                }
                                                .testTag("onboarding_theme_${option.mode.name.lowercase()}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(12.dp)
                                                            .clip(CircleShape)
                                                            .background(swatch.canvas)
                                                            .border(0.75.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .size(12.dp)
                                                            .clip(CircleShape)
                                                            .background(swatch.equals)
                                                    )
                                                }
                                                Text(
                                                    text = stringResource(option.labelRes),
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Quick Question 2: Dominant hand for one-handed mode
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.onboarding_choose_hand),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HandChoiceChip(
                                label = stringResource(R.string.onboarding_hand_right),
                                selected = selectedHand == OneHandedSide.RIGHT,
                                tag = "onboarding_hand_right",
                                onClick = {
                                    emitTap()
                                    onSelectHand(OneHandedSide.RIGHT)
                                },
                                modifier = Modifier.weight(1f)
                            )
                            HandChoiceChip(
                                label = stringResource(R.string.onboarding_hand_left),
                                selected = selectedHand == OneHandedSide.LEFT,
                                tag = "onboarding_hand_left",
                                onClick = {
                                    emitTap()
                                    onSelectHand(OneHandedSide.LEFT)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                emitTap()
                                onSkip()
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("onboarding_skip_button")
                        ) {
                            Text(stringResource(R.string.onboarding_skip))
                        }
                        Button(
                            onClick = {
                                emitTap()
                                onStartTour()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("onboarding_start_tour_button")
                        ) {
                            Text(stringResource(R.string.onboarding_start_tour))
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HandChoiceChip(
    label: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            }
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.RadioButton, onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = if (selected) Icons.Rounded.Check else Icons.Rounded.PanTool,
                contentDescription = null,
                tint = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Interactive spotlight coach-mark overlay that dims the screen, punches a smooth glowing
 * rounded cutout around the live [CoachMarkStep.target], and anchors a concise tooltip card
 * with optional learn-by-doing action button.
 */
@Composable
fun CoachMarkSpotlightOverlay(
    steps: List<CoachMarkStep>,
    currentStepIndex: Int,
    boundsState: OnboardingBoundsState,
    hapticsEnabled: Boolean,
    onNext: () -> Unit,
    onSkip: () -> Unit,
    onTryAction: ((CoachMarkStep) -> Unit)? = null
) {
    val step = steps.getOrNull(currentStepIndex) ?: return
    val isLastStep = currentStepIndex >= steps.lastIndex
    val isMultiStep = steps.size > 1
    val view = LocalView.current
    val tactile = LocalTactileFeedback.current
    val density = LocalDensity.current
    val glowColor = MaterialTheme.colorScheme.primary
    val emitTap: () -> Unit = {
        if (tactile != null) {
            tactile.performHaptic(enabled = hapticsEnabled, effect = TactileEffect.TICK, fallbackView = view)
        } else if (hapticsEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }

    var overlayRootOffset by remember { mutableStateOf(Offset.Zero) }
    var tooltipHeightPx by remember { mutableIntStateOf(0) }

    BackHandler(enabled = true, onBack = onSkip)

    val rawTargetRect = boundsState.get(step.target)
    val padPx = with(density) { step.padding.toPx() }
    val localTargetRect = rawTargetRect?.let { r ->
        Rect(
            left = r.left - overlayRootOffset.x - padPx,
            top = r.top - overlayRootOffset.y - padPx,
            right = r.right - overlayRootOffset.x + padPx,
            bottom = r.bottom - overlayRootOffset.y + padPx
        )
    }

    val animatedTargetRectState = animateRectAsState(
        targetValue = localTargetRect ?: Rect.Zero,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = 380f
        ),
        label = "coach_spotlight_rect"
    )
    val animatedCornerDpState = animateDpAsState(
        targetValue = step.cornerRadius,
        animationSpec = tween(220),
        label = "coach_spotlight_corner"
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                val newOffset = coords.positionInRoot()
                if (overlayRootOffset != newOffset) {
                    overlayRootOffset = newOffset
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    emitTap()
                    onNext()
                }
            )
            .testTag("coach_mark_overlay")
    ) {
        val containerWidthPx = with(density) { maxWidth.toPx() }
        val containerHeightPx = with(density) { maxHeight.toPx() }
        val marginPx = with(density) { 16.dp.toPx() }
        val gapPx = with(density) { 16.dp.toPx() }

        // Dimmed scrim with transparent spotlight cutout and luminous border ring
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        ) {
            drawRect(color = Color.Black.copy(alpha = 0.62f))
            val animatedTargetRect = animatedTargetRectState.value
            if (localTargetRect != null && !animatedTargetRect.isEmpty) {
                val cornerPx = animatedCornerDpState.value.toPx()
                val rectTopLeft = Offset(animatedTargetRect.left, animatedTargetRect.top)
                val rectSize = Size(
                    animatedTargetRect.width.coerceAtLeast(1f),
                    animatedTargetRect.height.coerceAtLeast(1f)
                )
                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = rectTopLeft,
                    size = rectSize,
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    blendMode = BlendMode.Clear
                )
                // Soft outer halo ring
                val outerStroke = 8.dp.toPx()
                val outerExpand = outerStroke * 0.5f
                drawRoundRect(
                    color = glowColor.copy(alpha = 0.28f),
                    topLeft = Offset(rectTopLeft.x - outerExpand, rectTopLeft.y - outerExpand),
                    size = Size(rectSize.width + outerStroke, rectSize.height + outerStroke),
                    cornerRadius = CornerRadius(cornerPx + outerExpand, cornerPx + outerExpand),
                    style = Stroke(width = outerStroke)
                )
                // Crisp luminous focus border
                val innerStroke = 2.5.dp.toPx()
                drawRoundRect(
                    color = glowColor,
                    topLeft = rectTopLeft,
                    size = rectSize,
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    style = Stroke(width = innerStroke)
                )
            }
        }

        // Smart tooltip placement: below upper targets, above lower targets, clamped safely inside screen
        val tooltipY = if (localTargetRect != null && !localTargetRect.isEmpty) {
            val targetCenterY = localTargetRect.center.y
            val preferredY = if (targetCenterY < containerHeightPx * 0.48f) {
                localTargetRect.bottom + gapPx
            } else {
                localTargetRect.top - gapPx - tooltipHeightPx
            }
            val maxY = (containerHeightPx - tooltipHeightPx - marginPx).coerceAtLeast(marginPx)
            preferredY.coerceIn(marginPx, maxY).roundToInt()
        } else {
            ((containerHeightPx - tooltipHeightPx) * 0.5f).coerceAtLeast(marginPx).roundToInt()
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(0, tooltipY) }
                .padding(horizontal = 16.dp)
                .onSizeChanged { tooltipHeightPx = it.height },
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                tonalElevation = 4.dp,
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, glowColor.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = (containerWidthPx / density.density).coerceAtMost(380f).dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .testTag("coach_mark_tooltip")
            ) {
                AnimatedContent(
                    targetState = step,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                    label = "coach_mark_content"
                ) { activeStep ->
                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isMultiStep) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.onboarding_step_progress,
                                        currentStepIndex + 1,
                                        steps.size
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    steps.indices.forEach { idx ->
                                        val isActive = idx == currentStepIndex
                                        Box(
                                            modifier = Modifier
                                                .height(6.dp)
                                                .width(if (isActive) 18.dp else 6.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isActive) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.outlineVariant
                                                    }
                                                )
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = stringResource(activeStep.titleRes),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(activeStep.bodyRes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (activeStep.tryActionLabelRes != null && onTryAction != null) {
                            FilledTonalButton(
                                onClick = {
                                    emitTap()
                                    onTryAction(activeStep)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("coach_mark_try_action")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhoneAndroid,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(activeStep.tryActionLabelRes))
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isMultiStep && !isLastStep) {
                                TextButton(
                                    onClick = {
                                        emitTap()
                                        onSkip()
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("coach_mark_skip_button")
                                ) {
                                    Text(stringResource(R.string.onboarding_skip))
                                }
                            } else {
                                Spacer(modifier = Modifier.width(1.dp))
                            }

                            Button(
                                onClick = {
                                    emitTap()
                                    onNext()
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("coach_mark_next_button")
                            ) {
                                Text(
                                    stringResource(
                                        if (isLastStep) R.string.onboarding_done else R.string.onboarding_next
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
