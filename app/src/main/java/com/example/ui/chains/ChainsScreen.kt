package com.example.ui.chains

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.clickable
import com.example.R
import com.example.domain.ChainLine
import com.example.domain.ChainSheet
import com.example.ui.components.ClipboardHelper
import com.example.ui.theme.LocalCalculatorKeyColors
import java.util.Locale

/**
 * Adaptive root screen for **Chains** (reactive linked calculations):
 * - Compact portrait phone (`< 600.dp`, height `>= 520.dp`): single-column canvas + collapsible 2-page dock
 * - Compact height / phone landscape (`< 520.dp`): side-by-side canvas + sticky dock
 * - Medium tablet (`600–839.dp`): two-pane canvas + sticky dock
 * - Expanded tablet / desktop (`>= 840.dp`): three-pane Saved Sheets rail + canvas + sticky dock
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChainsScreen(
    viewModel: ChainsViewModel,
    hapticsEnabled: Boolean,
    soundEnabled: Boolean,
    useVectorKeycapGlyphs: Boolean,
    onNavigateBack: () -> Unit,
    applyWindowInsets: Boolean = true,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val configuration = LocalConfiguration.current
    val configLocale = remember(configuration) {
        val locales = configuration.locales
        if (locales.isEmpty) Locale.getDefault() else locales[0]
    }
    LaunchedEffect(configLocale) { viewModel.updateLocale(configLocale) }

    DisposableEffect(viewModel) {
        onDispose { viewModel.flushPendingPersist() }
    }

    var activeDrag by remember { mutableStateOf<DragPayload?>(null) }
    var showSheetsSheet by rememberSaveable { mutableStateOf(false) }
    var renamingSheet by remember { mutableStateOf<ChainSheet?>(null) }
    var deletingSheet by remember { mutableStateOf<ChainSheet?>(null) }
    var renamingLine by remember { mutableStateOf<ChainLine?>(null) }

    // Back precedence: cancel drag -> close cursor editor -> close sheet picker -> return to Calculator.
    BackHandler {
        when {
            activeDrag != null -> activeDrag = null
            state.isCursorEditorOpen -> viewModel.onAction(ChainsAction.CloseCursorEditor)
            showSheetsSheet -> showSheetsSheet = false
            else -> onNavigateBack()
        }
    }

    val cycleBlockedMsg by rememberUpdatedState(stringResource(R.string.chains_snackbar_cycle_blocked))
    val lineDeletedMsg by rememberUpdatedState(stringResource(R.string.chains_snackbar_line_deleted))
    val lineDeletedPinnedFmt by rememberUpdatedState(stringResource(R.string.chains_snackbar_line_deleted_pinned))
    val sheetDeletedMsg by rememberUpdatedState(stringResource(R.string.chains_snackbar_sheet_deleted))
    val replacedMsg by rememberUpdatedState(stringResource(R.string.chains_snackbar_replaced))
    val linkedMsg by rememberUpdatedState(stringResource(R.string.chains_snackbar_linked))
    val duplicatedMsg by rememberUpdatedState(stringResource(R.string.chains_snackbar_duplicated))
    val copiedMsg by rememberUpdatedState(stringResource(R.string.snackbar_copied))
    val undoLabel by rememberUpdatedState(stringResource(R.string.action_undo))
    val appLabel by rememberUpdatedState(stringResource(R.string.title_chains))

    LaunchedEffect(viewModel) {
        viewModel.feedback.collect { event ->
            snackbarHostState.currentSnackbarData?.dismiss()
            when (event) {
                ChainsFeedback.CycleBlocked -> {
                    snackbarHostState.showSnackbar(cycleBlockedMsg, duration = SnackbarDuration.Short)
                }
                is ChainsFeedback.LineDeleted -> {
                    val msg = if (event.pinnedCount > 0) {
                        lineDeletedPinnedFmt.format(event.pinnedCount)
                    } else {
                        lineDeletedMsg
                    }
                    val res = snackbarHostState.showSnackbar(
                        message = msg,
                        actionLabel = undoLabel,
                        duration = SnackbarDuration.Short
                    )
                    if (res == SnackbarResult.ActionPerformed) {
                        viewModel.onAction(ChainsAction.Undo)
                    }
                }
                ChainsFeedback.SheetDeleted -> {
                    snackbarHostState.showSnackbar(sheetDeletedMsg, duration = SnackbarDuration.Short)
                }
                ChainsFeedback.ReplacedValue -> {
                    snackbarHostState.showSnackbar(replacedMsg, duration = SnackbarDuration.Short)
                }
                ChainsFeedback.LinkedResult -> {
                    snackbarHostState.showSnackbar(linkedMsg, duration = SnackbarDuration.Short)
                }
                ChainsFeedback.LineDuplicated -> {
                    snackbarHostState.showSnackbar(duplicatedMsg, duration = SnackbarDuration.Short)
                }
                is ChainsFeedback.CopiedSummary -> {
                    ClipboardHelper.copyText(context, appLabel, event.text)
                    snackbarHostState.showSnackbar(copiedMsg, duration = SnackbarDuration.Short)
                }
            }
        }
    }

    val onActionStable: (ChainsAction) -> Unit = remember(viewModel) {
        { action -> viewModel.onAction(action) }
    }
    val createSheetTitleFmt = stringResource(R.string.chains_sheet_new_default)

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("chains_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = if (applyWindowInsets) WindowInsets.safeDrawing else WindowInsets(0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = 60.dp)
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isExpandedRail = maxWidth >= 840.dp
            val isTwoPane = maxWidth >= 600.dp || maxHeight < 520.dp
            val isCompactHeight = maxHeight < 520.dp

            Column(modifier = Modifier.fillMaxSize()) {
                ChainsTopBar(
                    sheetTitle = state.activeSheetTitle.ifBlank { stringResource(R.string.title_chains) },
                    showSheetPicker = !isExpandedRail,
                    canUndo = state.canUndo,
                    canRedo = state.canRedo,
                    hasLines = state.lines.isNotEmpty(),
                    onNavigateBack = onNavigateBack,
                    onOpenSheets = { showSheetsSheet = true },
                    onUndo = { onActionStable(ChainsAction.Undo) },
                    onRedo = { onActionStable(ChainsAction.Redo) },
                    onAddLine = { onActionStable(ChainsAction.AddLine()) },
                    onCopySummary = {
                        onActionStable(ChainsAction.RequestCopySummary)
                    }
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                if (isTwoPane) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        if (isExpandedRail) {
                            ChainsSheetsList(
                                sheets = state.sheets,
                                activeSheetId = state.activeSheetId,
                                onSelectSheet = { onActionStable(ChainsAction.SelectSheet(it)) },
                                onCreateSheet = {
                                    onActionStable(
                                        ChainsAction.CreateSheet(createSheetTitleFmt.format(state.sheets.size + 1))
                                    )
                                },
                                onRequestRenameSheet = { renamingSheet = it },
                                onDuplicateSheet = { onActionStable(ChainsAction.DuplicateSheet(it)) },
                                onRequestDeleteSheet = { deletingSheet = it },
                                modifier = Modifier
                                    .width(228.dp)
                                    .fillMaxHeight()
                            )
                            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }

                        ChainsCanvas(
                            state = state,
                            hapticsEnabled = hapticsEnabled,
                            activeDrag = activeDrag,
                            onDragChange = { activeDrag = it },
                            onRequestRenameLine = { renamingLine = it },
                            onAction = onActionStable,
                            modifier = Modifier
                                .weight(1.18f)
                                .fillMaxHeight()
                        )

                        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                        Box(
                            modifier = Modifier
                                .weight(0.82f)
                                .fillMaxHeight()
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            CollapsibleChainsDock(
                                state = state,
                                hapticsEnabled = hapticsEnabled,
                                soundEnabled = soundEnabled,
                                useVectorKeycapGlyphs = useVectorKeycapGlyphs,
                                allowCollapse = false,
                                compactHeight = isCompactHeight,
                                onAction = onActionStable
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        ChainsCanvas(
                            state = state,
                            hapticsEnabled = hapticsEnabled,
                            activeDrag = activeDrag,
                            onDragChange = { activeDrag = it },
                            onRequestRenameLine = { renamingLine = it },
                            onAction = onActionStable,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        )
                        CollapsibleChainsDock(
                            state = state,
                            hapticsEnabled = hapticsEnabled,
                            soundEnabled = soundEnabled,
                            useVectorKeycapGlyphs = useVectorKeycapGlyphs,
                            allowCollapse = true,
                            compactHeight = false,
                            onAction = onActionStable
                        )
                    }
                }
            }

            if (showSheetsSheet && !isExpandedRail) {
                ModalBottomSheet(
                    onDismissRequest = { showSheetsSheet = false },
                    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
                ) {
                    ChainsSheetsList(
                        sheets = state.sheets,
                        activeSheetId = state.activeSheetId,
                        onSelectSheet = { id ->
                            onActionStable(ChainsAction.SelectSheet(id))
                            showSheetsSheet = false
                        },
                        onCreateSheet = {
                            onActionStable(
                                ChainsAction.CreateSheet(createSheetTitleFmt.format(state.sheets.size + 1))
                            )
                            showSheetsSheet = false
                        },
                        onRequestRenameSheet = { renamingSheet = it },
                        onDuplicateSheet = { id ->
                            onActionStable(ChainsAction.DuplicateSheet(id))
                            showSheetsSheet = false
                        },
                        onRequestDeleteSheet = { deletingSheet = it },
                        modifier = Modifier.padding(bottom = 24.dp)
                    )
                }
            }
        }
    }

    // Rename sheet dialog
    renamingSheet?.let { sheet ->
        var text by remember(sheet.id) { mutableStateOf(sheet.title) }
        AlertDialog(
            onDismissRequest = { renamingSheet = null },
            title = { Text(stringResource(R.string.chains_sheet_rename_title)) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(48) },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.chains_sheet_name_hint)) },
                    modifier = Modifier.fillMaxWidth().testTag("chains_rename_sheet_input")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onActionStable(ChainsAction.RenameSheet(sheet.id, text))
                        renamingSheet = null
                    },
                    modifier = Modifier.testTag("chains_rename_sheet_save")
                ) {
                    Text(stringResource(R.string.chains_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingSheet = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    // Delete sheet confirmation dialog
    deletingSheet?.let { sheet ->
        AlertDialog(
            onDismissRequest = { deletingSheet = null },
            title = { Text(stringResource(R.string.chains_sheet_delete_title)) },
            text = { Text(stringResource(R.string.chains_sheet_delete_message, sheet.title)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onActionStable(ChainsAction.DeleteSheet(sheet.id))
                        deletingSheet = null
                    },
                    modifier = Modifier.testTag("chains_delete_sheet_confirm")
                ) {
                    Text(
                        stringResource(R.string.chains_sheet_delete),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingSheet = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    // Rename line label dialog
    renamingLine?.let { line ->
        val num = state.lines.indexOfFirst { it.id == line.id } + 1
        var text by remember(line.id) { mutableStateOf(line.label) }
        AlertDialog(
            onDismissRequest = { renamingLine = null },
            title = { Text(stringResource(R.string.chains_line_label_dialog_title, num.coerceAtLeast(1))) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(36) },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.chains_line_label_hint)) },
                    modifier = Modifier.fillMaxWidth().testTag("chains_rename_line_input")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onActionStable(ChainsAction.RenameLineLabel(line.id, text))
                        renamingLine = null
                    },
                    modifier = Modifier.testTag("chains_rename_line_save")
                ) {
                    Text(stringResource(R.string.chains_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingLine = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun ChainsTopBar(
    sheetTitle: String,
    showSheetPicker: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    hasLines: Boolean,
    onNavigateBack: () -> Unit,
    onOpenSheets: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onAddLine: () -> Unit,
    onCopySummary: () -> Unit
) {
    val keyColors = LocalCalculatorKeyColors.current
    val pickerDesc = stringResource(R.string.cd_chains_sheet_picker, sheetTitle)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .testTag("chains_top_bar"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onNavigateBack,
            modifier = Modifier.testTag("chains_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.cd_navigate_back),
                tint = MaterialTheme.colorScheme.onSurface
            )
        }

        if (showSheetPicker) {
            Surface(
                color = keyColors.displaySurface,
                shape = CircleShape,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable(onClick = onOpenSheets)
                    .testTag("chains_sheet_picker")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = sheetTitle,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Icon(
                        imageVector = Icons.Rounded.ExpandMore,
                        contentDescription = pickerDesc,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        } else {
            Text(
                text = sheetTitle,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = 4.dp)
            )
        }

        IconButton(
            onClick = onUndo,
            enabled = canUndo,
            modifier = Modifier.testTag("chains_undo_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Undo,
                contentDescription = stringResource(R.string.cd_chains_undo),
                tint = if (canUndo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier.size(21.dp)
            )
        }
        IconButton(
            onClick = onRedo,
            enabled = canRedo,
            modifier = Modifier.testTag("chains_redo_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Redo,
                contentDescription = stringResource(R.string.cd_chains_redo),
                tint = if (canRedo) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                modifier = Modifier.size(21.dp)
            )
        }
        if (hasLines) {
            IconButton(
                onClick = onCopySummary,
                modifier = Modifier.testTag("chains_copy_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = stringResource(R.string.cd_chains_copy_sheet),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        IconButton(
            onClick = onAddLine,
            modifier = Modifier.testTag("chains_add_line_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.cd_chains_add_line),
                tint = keyColors.linkAccent,
                modifier = Modifier.size(23.dp)
            )
        }
    }
}
