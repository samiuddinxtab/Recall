package com.example.ui.modes

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.modes.AppMode
import com.example.ui.components.LocalTactileFeedback
import com.example.ui.components.TactileEffect
import com.example.ui.theme.LocalCalculatorKeyColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun modeTitle(mode: AppMode): String = when (mode) {
    AppMode.STANDARD -> stringResource(R.string.mode_standard)
    AppMode.CHAINS -> stringResource(R.string.mode_chains)
    AppMode.FINANCIAL -> stringResource(R.string.mode_financial)
    AppMode.CONVERTER -> stringResource(R.string.mode_converter)
    AppMode.DATE_TIME -> stringResource(R.string.mode_date_time)
    AppMode.QUICK_STAT -> stringResource(R.string.mode_quick_stat)
}

@Composable
fun modeDescription(mode: AppMode): String = when (mode) {
    AppMode.STANDARD -> stringResource(R.string.mode_standard_desc)
    AppMode.CHAINS -> stringResource(R.string.mode_chains_desc)
    AppMode.FINANCIAL -> stringResource(R.string.mode_financial_desc)
    AppMode.CONVERTER -> stringResource(R.string.mode_converter_desc)
    AppMode.DATE_TIME -> stringResource(R.string.mode_date_time_desc)
    AppMode.QUICK_STAT -> stringResource(R.string.mode_quick_stat_desc)
}

fun modeIcon(mode: AppMode, selected: Boolean): ImageVector = when (mode) {
    AppMode.STANDARD -> if (selected) Icons.Rounded.Calculate else Icons.Outlined.Calculate
    AppMode.CHAINS -> if (selected) Icons.Rounded.AccountTree else Icons.Outlined.AccountTree
    AppMode.FINANCIAL -> if (selected) Icons.Rounded.AccountBalance else Icons.Outlined.AccountBalance
    AppMode.CONVERTER -> if (selected) Icons.Rounded.SwapHoriz else Icons.Outlined.SwapHoriz
    AppMode.DATE_TIME -> if (selected) Icons.Rounded.CalendarMonth else Icons.Outlined.CalendarMonth
    AppMode.QUICK_STAT -> if (selected) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder
}

/**
 * Shared top bar across Financial, Converter, Date & Time, and Quick-Stat modes.
 * Features a tappable mode title pill to switch tools directly without returning to Standard.
 */
@Composable
fun ModesTopBar(
    activeMode: AppMode,
    onNavigateBack: () -> Unit,
    onOpenModeSwitcher: () -> Unit,
    trailing: @Composable () -> Unit = {}
) {
    val switchCd = stringResource(R.string.cd_switch_mode, modeTitle(activeMode))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onNavigateBack,
            modifier = Modifier.testTag("modes_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.action_back),
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
        Surface(
            onClick = onOpenModeSwitcher,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainer,
            tonalElevation = 0.dp,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .semantics {
                    heading()
                    contentDescription = switchCd
                }
                .testTag("modes_title_switcher")
        ) {
            Row(
                modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = modeIcon(activeMode, selected = true),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = modeTitle(activeMode),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        trailing()
    }
}

/** Static, non-interactive status pill (visually distinct from clickable filter chips). */
@Composable
fun StaticStatusBadge(
    text: String,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    leadingIcon: ImageVector? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        tonalElevation = 0.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Interactive selectable chip enforcing >= 48dp minimum touch target and crisp selected tint. */
@Composable
fun SelectableModeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    hapticsEnabled: Boolean = true
) {
    val keyColors = LocalCalculatorKeyColors.current
    val tactile = LocalTactileFeedback.current
    val view = LocalView.current
    val bg = if (selected) keyColors.operatorContainer else MaterialTheme.colorScheme.surfaceContainerLow
    val fg = if (selected) keyColors.operatorContent else MaterialTheme.colorScheme.onSurfaceVariant
    val border = if (selected) {
        BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    }

    Surface(
        onClick = {
            if (tactile != null) {
                tactile.performHaptic(hapticsEnabled, TactileEffect.TICK, view)
            } else if (hapticsEnabled) {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            }
            onClick()
        },
        shape = CircleShape,
        color = bg,
        border = border,
        tonalElevation = 0.dp,
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Aspect-ratio-locked Coil AsyncImage wrapper preventing CLS with LocalInspectionMode preview fallback.
 */
@Composable
fun EditorialIllustrationCard(
    resId: Int,
    contentDescription: String,
    aspectRatio: Float,
    modifier: Modifier = Modifier
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(resId) else null
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        AsyncImage(
            model = resId,
            contentDescription = contentDescription,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio)
        )
    }
}

/**
 * Irreversible-action safeguard requiring a 1.1s press-and-hold with radial progress ring,
 * rising haptic ticks, early-release safe cancel, and TalkBack custom action fallback.
 */
@Composable
fun HoldToDeleteButton(
    label: String,
    onConfirmed: () -> Unit,
    modifier: Modifier = Modifier,
    holdMillis: Int = 1100,
    hapticsEnabled: Boolean = true,
    enabled: Boolean = true
) {
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val tactile = LocalTactileFeedback.current
    val view = LocalView.current
    var isHolding by remember { mutableStateOf(false) }
    val errColor = MaterialTheme.colorScheme.error
    val container = if (enabled) {
        MaterialTheme.colorScheme.errorContainer.copy(alpha = if (isHolding) 0.95f else 0.72f)
    } else {
        MaterialTheme.colorScheme.surfaceContainer
    }
    val contentColor = if (enabled) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .background(container)
            .semantics {
                if (enabled) {
                    customActions = listOf(
                        CustomAccessibilityAction(label) {
                            onConfirmed()
                            true
                        }
                    )
                }
            }
            .pointerInput(enabled, holdMillis, hapticsEnabled) {
                if (!enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isHolding = true
                    val fillJob = scope.launch {
                        progress.snapTo(0f)
                        progress.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = holdMillis, easing = LinearEasing)
                        )
                    }
                    val tickJob = scope.launch {
                        val steps = 4
                        repeat(steps) {
                            delay((holdMillis / steps).toLong())
                            if (tactile != null) {
                                tactile.performHaptic(hapticsEnabled, TactileEffect.TICK, view)
                            } else if (hapticsEnabled) {
                                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            }
                        }
                    }
                    var completed = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (progress.value >= 0.99f) {
                            completed = true
                            break
                        }
                        if (!change.pressed) break
                    }
                    fillJob.cancel()
                    tickJob.cancel()
                    isHolding = false
                    if (completed || progress.value >= 0.99f) {
                        if (tactile != null) {
                            tactile.performHaptic(hapticsEnabled, TactileEffect.HEAVY_CLICK, view)
                        } else if (hapticsEnabled) {
                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        }
                        scope.launch { progress.snapTo(0f) }
                        onConfirmed()
                    } else {
                        scope.launch { progress.animateTo(0f, tween(180)) }
                    }
                }
            }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.size(20.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.size(20.dp)) {
                    val stroke = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                    val diameter = size.minDimension - stroke.width
                    val topLeft = Offset(stroke.width / 2f, stroke.width / 2f)
                    drawArc(
                        color = contentColor.copy(alpha = 0.25f),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = Size(diameter, diameter),
                        style = stroke
                    )
                    if (progress.value > 0f) {
                        drawArc(
                            color = errColor,
                            startAngle = -90f,
                            sweepAngle = 360f * progress.value,
                            useCenter = false,
                            topLeft = topLeft,
                            size = Size(diameter, diameter),
                            style = stroke
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.DeleteForever,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

/**
 * Thumb-friendly ModalBottomSheet launching Recall's Core, Financial, and Everyday workspaces.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModesLauncherSheet(
    activeMode: AppMode,
    onSelectMode: (AppMode) -> Unit,
    onDismiss: () -> Unit,
    isHistoryOpen: Boolean = false,
    onToggleHistory: (() -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val keyColors = LocalCalculatorKeyColors.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        modifier = Modifier.testTag("modes_launcher_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.modes_sheet_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.semantics { heading() }
                )
                StaticStatusBadge(
                    text = stringResource(R.string.modes_sheet_offline_note),
                    leadingIcon = Icons.Rounded.Lock,
                    containerColor = keyColors.linkContainer,
                    contentColor = keyColors.onLinkContainer
                )
            }

            ModeGroupSection(
                heading = stringResource(R.string.modes_group_core),
                modes = listOf(AppMode.STANDARD, AppMode.CHAINS),
                activeMode = activeMode,
                onSelectMode = onSelectMode
            )
            ModeGroupSection(
                heading = stringResource(R.string.modes_group_financial),
                modes = listOf(AppMode.FINANCIAL),
                activeMode = activeMode,
                onSelectMode = onSelectMode
            )
            ModeGroupSection(
                heading = stringResource(R.string.modes_group_everyday),
                modes = listOf(AppMode.CONVERTER, AppMode.DATE_TIME, AppMode.QUICK_STAT),
                activeMode = activeMode,
                onSelectMode = onSelectMode
            )
            if (onToggleHistory != null) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                    modifier = Modifier.padding(top = 4.dp)
                )
                val historySelected = isHistoryOpen && activeMode == AppMode.STANDARD
                val bg = if (historySelected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                }
                val iconTint = if (historySelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = bg,
                    border = if (historySelected) {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                    } else {
                        null
                    },
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(role = Role.Button) { onToggleHistory() }
                        .testTag("modes_sheet_history_item")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (historySelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.title_history),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = if (historySelected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = stringResource(R.string.history_sheet_action_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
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

@Composable
private fun ModeGroupSection(
    heading: String,
    modes: List<AppMode>,
    activeMode: AppMode,
    onSelectMode: (AppMode) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = heading.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, top = 4.dp)
        )
        modes.forEach { mode ->
            val selected = mode == activeMode
            val bg = if (selected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            }
            val iconTint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = bg,
                border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)) else null,
                tonalElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(role = Role.Button) { onSelectMode(mode) }
                    .testTag("mode_item_${mode.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                else MaterialTheme.colorScheme.surfaceContainerHigh
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = modeIcon(mode, selected),
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = modeTitle(mode),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = modeDescription(mode),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Persistent NavigationRail used on Expanded screens (>= 840dp) so users switch modes effortlessly.
 */
@Composable
fun ModesNavigationRail(
    activeMode: AppMode,
    onSelectMode: (AppMode) -> Unit,
    modifier: Modifier = Modifier,
    isHistoryOpen: Boolean = false,
    onToggleHistory: (() -> Unit)? = null
) {
    NavigationRail(
        modifier = modifier.testTag("modes_navigation_rail"),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        AppMode.entries.forEach { mode ->
            val selected = mode == activeMode
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectMode(mode) },
                icon = {
                    Icon(
                        imageVector = modeIcon(mode, selected),
                        contentDescription = modeTitle(mode)
                    )
                },
                label = {
                    Text(
                        text = modeTitle(mode),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                modifier = Modifier.testTag("rail_mode_${mode.name.lowercase()}")
            )
        }
        if (onToggleHistory != null) {
            Spacer(modifier = Modifier.weight(1f))
            HorizontalDivider(
                modifier = Modifier
                    .width(36.dp)
                    .padding(vertical = 8.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            )
            NavigationRailItem(
                selected = isHistoryOpen && activeMode == AppMode.STANDARD,
                onClick = onToggleHistory,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = stringResource(R.string.cd_toggle_history)
                    )
                },
                label = {
                    Text(
                        text = stringResource(R.string.title_history),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                modifier = Modifier.testTag("rail_action_history")
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
