package com.example.ui.history

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.HistoryToggleOff
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import com.example.R
import com.example.domain.HistoryEntry
import com.example.domain.NumberFormatter
import com.example.domain.SeparatorStyle
import com.example.ui.HistoryDateHeader
import com.example.ui.HistoryGroup
import com.example.ui.components.LocalTactileFeedback
import com.example.ui.components.TactileEffect
import com.example.ui.theme.LocalCalculatorFonts
import com.example.ui.theme.TabularFeatures
import java.util.Locale

/**
 * Reusable History view rendered either inside a ModalBottomSheet (compact portrait)
 * or as a permanent side panel (landscape / tablet expanded layout).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HistoryPanel(
    groups: List<HistoryGroup>,
    historyEnabled: Boolean,
    separatorStyle: SeparatorStyle,
    showCloseButton: Boolean,
    onClose: () -> Unit,
    onEntryClick: (HistoryEntry) -> Unit,
    onCopyAll: (HistoryEntry) -> Unit,
    onCopyResult: (HistoryEntry) -> Unit,
    onShare: (HistoryEntry) -> Unit,
    onDelete: (HistoryEntry) -> Unit,
    onClearAll: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    hapticsEnabled: Boolean = true,
    onTrySample: (() -> Unit)? = null
) {
    var showClearDialog by rememberSaveable { mutableStateOf(false) }
    val view = LocalView.current
    val density = LocalDensity.current
    val tactile = LocalTactileFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val currentOnClose by rememberUpdatedState(onClose)
    val currentHapticsEnabled by rememberUpdatedState(hapticsEnabled)
    val currentTactile by rememberUpdatedState(tactile)

    val configuration = LocalConfiguration.current
    val currentLocale = remember(configuration) {
        val locales = configuration.locales
        if (locales.isEmpty) Locale.getDefault() else locales[0]
    }
    val pullOffsetPx = remember { mutableFloatStateOf(0f) }
    var listSlotTopPx by remember { mutableFloatStateOf(0f) }
    var listSlotBottomPx by remember { mutableFloatStateOf(0f) }
    val lazyListState = rememberLazyListState()
    val hasListContent by rememberUpdatedState(groups.isNotEmpty())
    var settleJob by remember { mutableStateOf<Job?>(null) }
    var isDismissing by remember { mutableStateOf(false) }
    val dismissThresholdPx = with(density) { SWIPE_DISMISS_THRESHOLD.toPx() }
    val minFlingOffsetPx = with(density) { 16.dp.toPx() }
    val maxPullPx = with(density) { 220.dp.toPx() }

    val triggerDismiss: () -> Unit = remember(view) {
        {
            if (!isDismissing) {
                isDismissing = true
                settleJob?.cancel()
                settleJob = null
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
                // Keep pullOffsetPx at release position so AnimatedContent exits straight upward with zero snap-back.
                currentOnClose()
            }
        }
    }

    val settleBack: () -> Unit = remember(coroutineScope) {
        {
            settleJob?.cancel()
            val start = pullOffsetPx.floatValue
            if (start > 0f) {
                settleJob = coroutineScope.launch {
                    animate(
                        initialValue = start,
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = 480f
                        )
                    ) { value, _ ->
                        pullOffsetPx.floatValue = value
                    }
                }
            }
        }
    }

    // Stationary outer Box keeps pointer coordinates untranslated so graphicsLayer.translationY
    // never shifts the hit-test target underneath the finger (eliminating swipe-up jitter/vibration).
    Box(
        modifier = modifier
            .fillMaxSize()
            .then(
                if (showCloseButton) {
                    Modifier.pointerInput(dismissThresholdPx, minFlingOffsetPx, maxPullPx) {
                        val touchSlop = viewConfiguration.touchSlop
                        val velocityTracker = VelocityTracker()
                        awaitEachGesture {
                            val down = awaitFirstDown(
                                requireUnconsumed = false,
                                pass = PointerEventPass.Initial
                            )
                            if (isDismissing) return@awaitEachGesture

                            val downY = down.position.y
                            val startedInList = hasListContent &&
                                downY >= listSlotTopPx &&
                                downY <= listSlotBottomPx
                            var lastX = down.position.x
                            var lastY = down.position.y
                            var totalDx = 0f
                            var totalDy = 0f
                            var draggingDismiss = false
                            var canceled = false
                            velocityTracker.resetTracking()
                            velocityTracker.addPosition(down.uptimeMillis, down.position)

                            while (true) {
                                val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                                val change = event.changes.firstOrNull { it.id == down.id }
                                    ?: event.changes.firstOrNull()
                                    ?: break

                                if (!change.pressed) {
                                    break
                                }
                                if (change.isConsumed && !draggingDismiss) {
                                    canceled = true
                                    break
                                }

                                val curX = change.position.x
                                val curY = change.position.y
                                val dx = curX - lastX
                                val dy = curY - lastY
                                lastX = curX
                                lastY = curY
                                totalDx += dx
                                totalDy += dy

                                if (!draggingDismiss) {
                                    val listCanScrollMore = startedInList && lazyListState.canScrollForward
                                    val pullingExisting = pullOffsetPx.floatValue > 0f
                                    val verticalDominant = abs(totalDy) > touchSlop &&
                                        abs(totalDy) > abs(totalDx) * 1.15f
                                    val shouldInterceptUp = verticalDominant && totalDy < 0f && !listCanScrollMore
                                    val shouldInterceptDown = verticalDominant && pullingExisting && totalDy > 0f
                                    val hitBottomOverscroll = startedInList &&
                                        !lazyListState.canScrollForward &&
                                        abs(totalDy) > touchSlop * 0.5f &&
                                        dy < 0f &&
                                        abs(dy) > abs(dx) * 1.15f

                                    if (shouldInterceptUp || shouldInterceptDown || hitBottomOverscroll) {
                                        draggingDismiss = true
                                        settleJob?.cancel()
                                        settleJob = null
                                        velocityTracker.resetTracking()
                                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                                        val seedDelta = if (hitBottomOverscroll && !shouldInterceptUp) dy else totalDy
                                        pullOffsetPx.floatValue =
                                            (pullOffsetPx.floatValue - seedDelta).coerceIn(0f, maxPullPx)
                                        change.consume()
                                    }
                                } else {
                                    if (isDismissing) break
                                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                                    val stepDy = if (dy != 0f) dy else change.positionChange().y
                                    pullOffsetPx.floatValue =
                                        (pullOffsetPx.floatValue - stepDy).coerceIn(0f, maxPullPx)
                                    change.consume()
                                }
                            }

                            if (draggingDismiss && !isDismissing && !canceled) {
                                val current = pullOffsetPx.floatValue
                                val velocityY = velocityTracker.calculateVelocity().y
                                val shouldDismiss = current >= dismissThresholdPx ||
                                    (current > minFlingOffsetPx && velocityY < -FLING_DISMISS_VELOCITY)
                                if (shouldDismiss) {
                                    triggerDismiss()
                                } else if (current > 0f) {
                                    settleBack()
                                }
                            } else if (!draggingDismiss && !isDismissing && pullOffsetPx.floatValue > 0f) {
                                settleBack()
                            }
                        }
                    }
                } else {
                    Modifier
                }
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (showCloseButton) {
                        val y = pullOffsetPx.floatValue
                        translationY = -y * 0.72f
                        alpha = 1f - (y / (dismissThresholdPx * 2.6f).coerceAtLeast(1f)).coerceIn(0f, 0.35f)
                    }
                }
                .testTag("history_panel")
        ) {
            // Header row (supports swipe-up-to-close via stationary outer Box)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("history_header"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.title_history),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    if (groups.isNotEmpty()) {
                        IconButton(
                            onClick = { showClearDialog = true },
                            modifier = Modifier.testTag("history_clear_all_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = stringResource(R.string.cd_clear_all_history),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (showCloseButton) {
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.testTag("history_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_close_history),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onGloballyPositioned { coords ->
                        val bounds = coords.boundsInParent()
                        listSlotTopPx = bounds.top
                        listSlotBottomPx = bounds.bottom
                    }
            ) {
                when {
                    !historyEnabled && groups.isEmpty() -> {
                        HistoryDisabledState(onOpenSettings = onOpenSettings)
                    }
                    groups.isEmpty() -> {
                        HistoryEmptyState(onTrySample = onTrySample)
                    }
                    else -> {
                        LazyColumn(
                            state = lazyListState,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("history_list"),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            groups.forEach { group ->
                                val headerText = when (val h = group.header) {
                                    HistoryDateHeader.Today -> "today"
                                    HistoryDateHeader.Yesterday -> "yesterday"
                                    is HistoryDateHeader.DateLabel -> h.formattedDate
                                }
                                stickyHeader(key = "header_$headerText") {
                                    val label = when (val h = group.header) {
                                        HistoryDateHeader.Today -> stringResource(R.string.history_today)
                                        HistoryDateHeader.Yesterday -> stringResource(R.string.history_yesterday)
                                        is HistoryDateHeader.DateLabel -> h.formattedDate
                                    }
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 6.dp, top = 10.dp, bottom = 6.dp)
                                        )
                                    }
                                }
                                items(
                                    items = group.entries,
                                    key = { it.id }
                                ) { entry ->
                                    HistoryEntryCard(
                                        entry = entry,
                                        separatorStyle = separatorStyle,
                                        currentLocale = currentLocale,
                                        onClick = { onEntryClick(entry) },
                                        onCopyAll = { onCopyAll(entry) },
                                        onCopyResult = { onCopyResult(entry) },
                                        onShare = { onShare(entry) },
                                        onDelete = { onDelete(entry) },
                                        modifier = Modifier.animateItem()
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Subtle bottom drag handle (supports swipe-up-to-close via stationary outer Box)
            if (showCloseButton) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 12.dp)
                        .testTag("history_drag_handle"),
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
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text(stringResource(R.string.dialog_clear_history_title)) },
            text = { Text(stringResource(R.string.dialog_clear_history_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearAll()
                    },
                    modifier = Modifier.testTag("dialog_confirm_clear_history")
                ) {
                    Text(
                        text = stringResource(R.string.action_clear),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun HistoryEntryCard(
    entry: HistoryEntry,
    separatorStyle: SeparatorStyle,
    currentLocale: Locale,
    onClick: () -> Unit,
    onCopyAll: () -> Unit,
    onCopyResult: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val displayExpr = remember(entry.expression, separatorStyle, currentLocale) {
        NumberFormatter.formatExpressionForDisplay(
            NumberFormatter.formatExpression(entry.expression, separatorStyle, currentLocale)
        )
    }
    val displayResult = remember(entry.result, separatorStyle, currentLocale) {
        NumberFormatter.reformatResultSeparators(entry.result, separatorStyle, currentLocale)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("history_entry_${entry.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    onClickLabel = stringResource(R.string.hint_load_history_entry),
                    onClick = onClick
                )
                .padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("history_entry_menu_${entry.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(R.string.cd_entry_more_options),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_copy_all)) },
                        leadingIcon = {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null)
                        },
                        onClick = {
                            menuExpanded = false
                            onCopyAll()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_copy_result)) },
                        leadingIcon = {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null)
                        },
                        onClick = {
                            menuExpanded = false
                            onCopyResult()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_share)) },
                        leadingIcon = {
                            Icon(Icons.Rounded.Share, contentDescription = null)
                        },
                        onClick = {
                            menuExpanded = false
                            onShare()
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = stringResource(R.string.menu_delete),
                                color = MaterialTheme.colorScheme.error
                            )
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = displayExpr,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFeatureSettings = TabularFeatures
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End
                )
                Spacer(modifier = Modifier.height(2.dp))
                val fonts = LocalCalculatorFonts.current
                Text(
                    text = stringResource(R.string.history_result_format, displayResult),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = fonts.displayWidth100,
                        fontWeight = FontWeight.Medium,
                        fontSize = 24.sp,
                        letterSpacing = (-0.2).sp,
                        fontFeatureSettings = TabularFeatures
                    )
                )
            }
        }
    }
}

@Composable
private fun HistoryEmptyState(
    onTrySample: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp, vertical = 24.dp)
            .testTag("history_empty_state"),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            tonalElevation = 1.dp,
            modifier = Modifier.size(168.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_history_empty),
                contentDescription = stringResource(R.string.cd_history_empty_illustration),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(28.dp))
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = stringResource(R.string.history_empty_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.history_empty_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (onTrySample != null) {
            Spacer(modifier = Modifier.height(20.dp))
            FilledTonalButton(
                onClick = onTrySample,
                modifier = Modifier.testTag("history_empty_try_sample_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Calculate,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.history_try_sample))
            }
        }
    }
}

@Composable
private fun HistoryDisabledState(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp, vertical = 24.dp)
            .testTag("history_disabled_state"),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.size(72.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.HistoryToggleOff,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(36.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.history_disabled_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.history_disabled_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))
        FilledTonalButton(onClick = onOpenSettings) {
            Icon(
                imageVector = Icons.Rounded.Settings,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.history_open_settings))
        }
    }
}

private val SWIPE_DISMISS_THRESHOLD = 64.dp
private const val FLING_DISMISS_VELOCITY = 650f
