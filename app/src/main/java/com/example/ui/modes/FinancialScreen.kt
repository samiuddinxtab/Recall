package com.example.ui.modes

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.modes.AppMode
import com.example.domain.modes.CompoundFrequency
import com.example.domain.modes.FinancialSolvers
import com.example.domain.modes.FinancialTool
import com.example.domain.modes.LoanFrequency
import com.example.domain.modes.MarginSolveMode
import com.example.domain.modes.PaymentTiming
import com.example.domain.modes.TaxMode
import com.example.domain.modes.TvmTarget
import com.example.ui.components.ClipboardHelper
import com.example.ui.theme.LocalCalculatorKeyColors
import com.example.ui.theme.TabularFeatures
import java.math.RoundingMode

@Composable
fun FinancialScreen(
    viewModel: FinancialViewModel,
    hapticsEnabled: Boolean,
    onNavigateBack: () -> Unit,
    onOpenModeSwitcher: () -> Unit,
    onSendToStandard: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showSavedSheet by remember { mutableStateOf(false) }
    var showAddPresetDialog by remember { mutableStateOf(false) }

    val savedTemplate = stringResource(R.string.snackbar_scenario_saved)
    val deletedMsg = stringResource(R.string.snackbar_scenario_deleted)
    val presetDeletedMsg = stringResource(R.string.snackbar_preset_deleted)
    val presetSavedMsg = stringResource(R.string.snackbar_preset_saved)
    val clearedMsg = stringResource(R.string.snackbar_scenarios_cleared)
    val undoLabel = stringResource(R.string.action_undo)
    val copiedMsg = stringResource(R.string.snackbar_copied)

    BackHandler(enabled = !showSavedSheet && !showAddPresetDialog) { onNavigateBack() }

    LaunchedEffect(viewModel) {
        viewModel.feedback.collect { ev ->
            snackbarHostState.currentSnackbarData?.dismiss()
            when (ev) {
                is FinancialFeedback.ScenarioSaved ->
                    snackbarHostState.showSnackbar(savedTemplate.format(ev.title), duration = SnackbarDuration.Short)
                is FinancialFeedback.ScenarioDeleted -> {
                    val res = snackbarHostState.showSnackbar(
                        deletedMsg, actionLabel = undoLabel, duration = SnackbarDuration.Short
                    )
                    if (res == SnackbarResult.ActionPerformed) viewModel.restoreScenario(ev.entity)
                }
                is FinancialFeedback.TaxPresetDeleted -> {
                    val res = snackbarHostState.showSnackbar(
                        presetDeletedMsg, actionLabel = undoLabel, duration = SnackbarDuration.Short
                    )
                    if (res == SnackbarResult.ActionPerformed) viewModel.restoreTaxPreset(ev.entity)
                }
                FinancialFeedback.AllScenariosCleared ->
                    snackbarHostState.showSnackbar(clearedMsg, duration = SnackbarDuration.Short)
                FinancialFeedback.PresetSaved ->
                    snackbarHostState.showSnackbar(presetSavedMsg, duration = SnackbarDuration.Short)
            }
        }
    }

    Box(modifier = modifier.fillMaxSize().testTag("financial_screen")) {
        Column(modifier = Modifier.fillMaxSize()) {
            ModesTopBar(
                activeMode = AppMode.FINANCIAL,
                onNavigateBack = onNavigateBack,
                onOpenModeSwitcher = onOpenModeSwitcher,
                trailing = {
                    IconButton(
                        onClick = { showSavedSheet = true },
                        modifier = Modifier.testTag("fin_open_saved_button")
                    ) {
                        Icon(
                            imageVector = if (state.savedScenarios.isNotEmpty()) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = stringResource(R.string.cd_fin_saved_scenarios),
                            tint = if (state.savedScenarios.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { viewModel.saveCurrentScenario() },
                        modifier = Modifier.testTag("fin_save_scenario_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Save,
                            contentDescription = stringResource(R.string.action_save_scenario),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )

            // Tool selector strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val tools = listOf(
                    FinancialTool.LOAN to R.string.fin_tab_loan,
                    FinancialTool.TVM to R.string.fin_tab_tvm,
                    FinancialTool.COMPOUND to R.string.fin_tab_compound,
                    FinancialTool.MARGIN to R.string.fin_tab_margin,
                    FinancialTool.TAX to R.string.fin_tab_tax
                )
                tools.forEach { (tool, labelRes) ->
                    SelectableModeChip(
                        label = stringResource(labelRes),
                        selected = state.activeTool == tool,
                        onClick = { viewModel.selectTool(tool) },
                        hapticsEnabled = hapticsEnabled,
                        modifier = Modifier.testTag("fin_tab_${tool.name.lowercase()}")
                    )
                }
            }

            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val wide = maxWidth >= 600.dp || (maxWidth > maxHeight && maxWidth >= 520.dp)
                val scrollState = rememberScrollState()
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .padding(bottom = 72.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val contentWidthModifier = if (wide) Modifier.fillMaxWidth() else Modifier.widthIn(max = 600.dp).fillMaxWidth()
                    Box(modifier = contentWidthModifier) {
                        when (state.activeTool) {
                            FinancialTool.LOAN -> LoanToolContent(
                                state = state,
                                hapticsEnabled = hapticsEnabled,
                                onUpdate = viewModel::updateLoan,
                                onToggleAdvanced = viewModel::toggleAdvanced,
                                onToggleSchedule = viewModel::toggleScheduleExpanded,
                                onCopy = { text ->
                                    ClipboardHelper.copyText(context, context.getString(R.string.app_name), text)
                                },
                                onSendToStandard = onSendToStandard
                            )
                            FinancialTool.TVM -> TvmToolContent(
                                state = state,
                                hapticsEnabled = hapticsEnabled,
                                onUpdate = viewModel::updateTvm,
                                onToggleAdvanced = viewModel::toggleAdvanced,
                                onSendToStandard = onSendToStandard
                            )
                            FinancialTool.COMPOUND -> CompoundToolContent(
                                state = state,
                                hapticsEnabled = hapticsEnabled,
                                onUpdate = viewModel::updateCompound,
                                onSendToStandard = onSendToStandard
                            )
                            FinancialTool.MARGIN -> MarginToolContent(
                                state = state,
                                hapticsEnabled = hapticsEnabled,
                                onUpdate = viewModel::updateMargin,
                                onSendToStandard = onSendToStandard
                            )
                            FinancialTool.TAX -> TaxToolContent(
                                state = state,
                                hapticsEnabled = hapticsEnabled,
                                onUpdate = viewModel::updateTax,
                                onApplyPreset = viewModel::applyTaxPreset,
                                onDeletePreset = viewModel::deleteTaxPreset,
                                onOpenAddPreset = { showAddPresetDialog = true },
                                onSendToStandard = onSendToStandard
                            )
                        }
                    }
                    // Tiny copy-confirmation hint spacer kept minimal
                    if (copiedMsg.isNotEmpty()) Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 8.dp)
        )
    }

    if (showSavedSheet) {
        SavedScenariosSheet(
            scenarios = state.savedScenarios,
            hapticsEnabled = hapticsEnabled,
            onLoad = {
                viewModel.loadScenario(it)
                showSavedSheet = false
            },
            onDelete = viewModel::deleteScenario,
            onClearAll = viewModel::clearAllScenarios,
            onSaveCurrent = {
                viewModel.saveCurrentScenario()
                showSavedSheet = false
            },
            onDismiss = { showSavedSheet = false }
        )
    }

    if (showAddPresetDialog) {
        AddTaxPresetDialog(
            defaultRate = state.taxRate,
            defaultSplit = state.taxSplitEqual,
            onConfirm = { name, rate, split ->
                viewModel.saveCustomTaxPreset(name, rate, split)
                showAddPresetDialog = false
            },
            onDismiss = { showAddPresetDialog = false }
        )
    }
}

@Composable
private fun NumericField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    signed: Boolean = false,
    suffix: String? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        singleLine = true,
        suffix = suffix?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(
            keyboardType = if (signed) KeyboardType.Decimal else KeyboardType.Decimal
        ),
        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = TabularFeatures),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
private fun ResultHeroCard(
    label: String,
    value: String,
    subtitle: String? = null,
    onSendToStandard: (() -> Unit)? = null,
    onCopy: (() -> Unit)? = null
) {
    val keyColors = LocalCalculatorKeyColors.current
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        tonalElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.Normal,
                    fontFeatureSettings = TabularFeatures
                ),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
            if (subtitle != null) {
                StaticStatusBadge(
                    text = subtitle,
                    containerColor = keyColors.linkContainer,
                    contentColor = keyColors.onLinkContainer
                )
            }
            if (onSendToStandard != null || onCopy != null) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onCopy != null) {
                        OutlinedButton(onClick = onCopy, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(stringResource(R.string.action_copy_summary), maxLines = 1)
                        }
                    }
                    if (onSendToStandard != null) {
                        Button(onClick = onSendToStandard, modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.action_send_to_calc), maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoanToolContent(
    state: FinancialUiState,
    hapticsEnabled: Boolean,
    onUpdate: (String?, String?, String?, LoanFrequency?, String?, String?) -> Unit,
    onToggleAdvanced: () -> Unit,
    onToggleSchedule: () -> Unit,
    onCopy: (String) -> Unit,
    onSendToStandard: (String) -> Unit
) {
    val r = state.loanResult
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ResultHeroCard(
            label = stringResource(R.string.fin_loan_payment_label),
            value = if (r.error == FinancialSolvers.ErrorCode.NONE) r.scheduledPayment.toPlainString() else "—",
            subtitle = if (r.error == FinancialSolvers.ErrorCode.NONE && (r.interestSaved.signum() > 0 || r.periodsSaved > 0)) {
                stringResource(R.string.fin_loan_saved_label, r.interestSaved.toPlainString(), r.periodsSaved)
            } else if (r.error == FinancialSolvers.ErrorCode.NONE) {
                "${stringResource(R.string.fin_loan_interest_label)}: ${r.totalInterest.toPlainString()}"
            } else null,
            onCopy = {
                onCopy("Payment: ${r.scheduledPayment}, Total Interest: ${r.totalInterest}, Total Paid: ${r.totalPaid}")
            },
            onSendToStandard = if (r.error == FinancialSolvers.ErrorCode.NONE) {
                { onSendToStandard(r.scheduledPayment.toPlainString()) }
            } else null
        )

        if (r.error == FinancialSolvers.ErrorCode.NONE) {
            LoanBreakdownBar(principalShare = r.principalShareFraction)
        } else {
            StaticStatusBadge(
                text = stringResource(R.string.fin_tvm_err_invalid),
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer
            )
        }

        NumericField(
            label = stringResource(R.string.fin_loan_principal),
            value = state.loanPrincipal,
            onValueChange = { onUpdate(it, null, null, null, null, null) }
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NumericField(
                label = stringResource(R.string.fin_loan_rate),
                value = state.loanRate,
                onValueChange = { onUpdate(null, it, null, null, null, null) },
                suffix = "%",
                modifier = Modifier.weight(1f)
            )
            NumericField(
                label = stringResource(R.string.fin_loan_years),
                value = state.loanYears,
                onValueChange = { onUpdate(null, null, it, null, null, null) },
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SelectableModeChip(
                label = stringResource(R.string.fin_loan_monthly),
                selected = state.loanFrequency == LoanFrequency.MONTHLY,
                onClick = { onUpdate(null, null, null, LoanFrequency.MONTHLY, null, null) },
                hapticsEnabled = hapticsEnabled
            )
            SelectableModeChip(
                label = stringResource(R.string.fin_loan_biweekly),
                selected = state.loanFrequency == LoanFrequency.BIWEEKLY,
                onClick = { onUpdate(null, null, null, LoanFrequency.BIWEEKLY, null, null) },
                hapticsEnabled = hapticsEnabled
            )
        }

        // Progressive disclosure for extra prepayments
        TextButton(onClick = onToggleAdvanced) {
            Icon(
                imageVector = if (state.showAdvanced) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null
            )
            Spacer(Modifier.size(4.dp))
            Text(stringResource(R.string.action_advanced))
        }
        AnimatedVisibility(visible = state.showAdvanced) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NumericField(
                    label = stringResource(R.string.fin_loan_extra),
                    value = state.loanExtraPayment,
                    onValueChange = { onUpdate(null, null, null, null, it, null) },
                    modifier = Modifier.weight(1f)
                )
                NumericField(
                    label = stringResource(R.string.fin_loan_lump),
                    value = state.loanAnnualLump,
                    onValueChange = { onUpdate(null, null, null, null, null, it) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (r.schedule.isNotEmpty()) {
            OutlinedButton(
                onClick = onToggleSchedule,
                modifier = Modifier.fillMaxWidth().testTag("fin_loan_schedule_toggle")
            ) {
                Text(
                    if (state.showScheduleExpanded) stringResource(R.string.fin_loan_hide_schedule)
                    else stringResource(R.string.fin_loan_show_schedule, r.schedule.size)
                )
            }
            AnimatedVisibility(visible = state.showScheduleExpanded) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("#", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Principal", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Interest", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Balance", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        HorizontalDivider()
                        val displayRows = if (r.schedule.size <= 36) r.schedule else r.schedule.take(24) + r.schedule.takeLast(12)
                        displayRows.forEach { row ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${row.period}", style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = TabularFeatures))
                                Text(row.principal.toPlainString(), style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = TabularFeatures))
                                Text(row.interest.toPlainString(), style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = TabularFeatures))
                                Text(row.endingBalance.toPlainString(), style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = TabularFeatures))
                            }
                        }
                        if (r.schedule.size > 36) {
                            Text(
                                text = "Showing first 24 and final 12 periods (final balance exact ${r.schedule.last().endingBalance.toPlainString()})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TvmToolContent(
    state: FinancialUiState,
    hapticsEnabled: Boolean,
    onUpdate: (TvmTarget?, String?, String?, String?, String?, String?, String?, String?, PaymentTiming?) -> Unit,
    onToggleAdvanced: () -> Unit,
    onSendToStandard: (String) -> Unit
) {
    val r = state.tvmResult
    val errText = when (r.error) {
        FinancialSolvers.ErrorCode.NO_SIGN_CHANGE -> stringResource(R.string.fin_tvm_err_no_sign_change)
        FinancialSolvers.ErrorCode.NO_CONVERGENCE -> stringResource(R.string.fin_tvm_err_no_convergence)
        FinancialSolvers.ErrorCode.ZERO_PERIODS -> stringResource(R.string.fin_tvm_err_zero_periods)
        FinancialSolvers.ErrorCode.NONE -> null
        else -> stringResource(R.string.fin_tvm_err_invalid)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ResultHeroCard(
            label = "Solve for ${state.tvmSolveFor.name}",
            value = if (r.error == FinancialSolvers.ErrorCode.NONE) {
                r.value.setScale(if (state.tvmSolveFor == TvmTarget.N) 2 else 2, RoundingMode.HALF_UP).toPlainString()
            } else "—",
            subtitle = if (errText == null) "Eff. periodic rate: ${r.periodicRatePercent.setScale(4, RoundingMode.HALF_UP)}%" else null,
            onSendToStandard = if (errText == null) {
                { onSendToStandard(r.value.setScale(2, RoundingMode.HALF_UP).toPlainString()) }
            } else null
        )

        if (errText != null) {
            StaticStatusBadge(
                text = errText,
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer
            )
        } else {
            Text(
                text = stringResource(R.string.fin_tvm_hint_signs),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TvmTarget.entries.forEach { target ->
                SelectableModeChip(
                    label = target.name,
                    selected = state.tvmSolveFor == target,
                    onClick = { onUpdate(target, null, null, null, null, null, null, null, null) },
                    hapticsEnabled = hapticsEnabled
                )
            }
        }

        if (state.tvmSolveFor != TvmTarget.N) {
            NumericField("N (Periods)", state.tvmN, { onUpdate(null, it, null, null, null, null, null, null, null) }, signed = true)
        }
        if (state.tvmSolveFor != TvmTarget.RATE) {
            NumericField("I/Y (Annual Rate %)", state.tvmRate, { onUpdate(null, null, it, null, null, null, null, null, null) }, signed = true, suffix = "%")
        }
        if (state.tvmSolveFor != TvmTarget.PV) {
            NumericField("PV (Present Value)", state.tvmPv, { onUpdate(null, null, null, it, null, null, null, null, null) }, signed = true)
        }
        if (state.tvmSolveFor != TvmTarget.PMT) {
            NumericField("PMT (Payment)", state.tvmPmt, { onUpdate(null, null, null, null, it, null, null, null, null) }, signed = true)
        }
        if (state.tvmSolveFor != TvmTarget.FV) {
            NumericField("FV (Future Value)", state.tvmFv, { onUpdate(null, null, null, null, null, it, null, null, null) }, signed = true)
        }

        TextButton(onClick = onToggleAdvanced) {
            Icon(if (state.showAdvanced) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, contentDescription = null)
            Spacer(Modifier.size(4.dp))
            Text(stringResource(R.string.action_advanced))
        }
        AnimatedVisibility(visible = state.showAdvanced) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NumericField("P/Y", state.tvmPy, { onUpdate(null, null, null, null, null, null, it, null, null) }, modifier = Modifier.weight(1f))
                    NumericField("C/Y", state.tvmCy, { onUpdate(null, null, null, null, null, null, null, it, null) }, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SelectableModeChip(
                        label = "END (Ordinary)",
                        selected = state.tvmTiming == PaymentTiming.END,
                        onClick = { onUpdate(null, null, null, null, null, null, null, null, PaymentTiming.END) },
                        hapticsEnabled = hapticsEnabled
                    )
                    SelectableModeChip(
                        label = "BGN (Annuity Due)",
                        selected = state.tvmTiming == PaymentTiming.BEGIN,
                        onClick = { onUpdate(null, null, null, null, null, null, null, null, PaymentTiming.BEGIN) },
                        hapticsEnabled = hapticsEnabled
                    )
                }
            }
        }
    }
}

@Composable
private fun CompoundToolContent(
    state: FinancialUiState,
    hapticsEnabled: Boolean,
    onUpdate: (String?, String?, String?, String?, CompoundFrequency?, Boolean?) -> Unit,
    onSendToStandard: (String) -> Unit
) {
    val r = state.compResult
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ResultHeroCard(
            label = stringResource(R.string.fin_comp_ending),
            value = if (r.error == FinancialSolvers.ErrorCode.NONE) r.endingBalance.toPlainString() else "—",
            subtitle = if (r.error == FinancialSolvers.ErrorCode.NONE) {
                stringResource(R.string.fin_comp_apy, r.apyPercent.toPlainString()) +
                    " · ${stringResource(R.string.fin_comp_interest)} ${r.totalInterest.toPlainString()}"
            } else null,
            onSendToStandard = if (r.error == FinancialSolvers.ErrorCode.NONE) {
                { onSendToStandard(r.endingBalance.toPlainString()) }
            } else null
        )

        if (r.yearlyPoints.isNotEmpty()) {
            CompoundGrowthChart(points = r.yearlyPoints)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NumericField(
                label = stringResource(R.string.fin_comp_initial),
                value = state.compInitial,
                onValueChange = { onUpdate(it, null, null, null, null, null) },
                modifier = Modifier.weight(1f)
            )
            NumericField(
                label = stringResource(R.string.fin_comp_contrib),
                value = state.compContribution,
                onValueChange = { onUpdate(null, it, null, null, null, null) },
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NumericField(
                label = stringResource(R.string.fin_comp_rate),
                value = state.compRate,
                onValueChange = { onUpdate(null, null, it, null, null, null) },
                suffix = "%",
                modifier = Modifier.weight(1f)
            )
            NumericField(
                label = stringResource(R.string.fin_comp_years),
                value = state.compYears,
                onValueChange = { onUpdate(null, null, null, it, null, null) },
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CompoundFrequency.entries.forEach { freq ->
                SelectableModeChip(
                    label = freq.name.lowercase().replaceFirstChar { it.uppercase() },
                    selected = state.compFrequency == freq,
                    onClick = { onUpdate(null, null, null, null, freq, null) },
                    hapticsEnabled = hapticsEnabled
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(stringResource(R.string.fin_comp_at_start), style = MaterialTheme.typography.bodyMedium)
            Switch(checked = state.compAtStart, onCheckedChange = { onUpdate(null, null, null, null, null, it) })
        }
    }
}

@Composable
private fun MarginToolContent(
    state: FinancialUiState,
    hapticsEnabled: Boolean,
    onUpdate: (MarginSolveMode?, String?, String?) -> Unit,
    onSendToStandard: (String) -> Unit
) {
    val r = state.marginResult
    val modes = listOf(
        MarginSolveMode.COST_AND_PRICE to "Cost + Price",
        MarginSolveMode.COST_AND_MARGIN to "Cost + Margin%",
        MarginSolveMode.COST_AND_MARKUP to "Cost + Markup%",
        MarginSolveMode.PRICE_AND_MARGIN to "Price + Margin%"
    )
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ResultHeroCard(
            label = stringResource(R.string.fin_margin_profit),
            value = if (r.error == FinancialSolvers.ErrorCode.NONE) r.profit.setScale(2, RoundingMode.HALF_UP).toPlainString() else "—",
            subtitle = if (r.error == FinancialSolvers.ErrorCode.NONE) {
                "Margin ${r.marginPercent.setScale(2, RoundingMode.HALF_UP)}% · Markup ${r.markupPercent.setScale(2, RoundingMode.HALF_UP)}%"
            } else null,
            onSendToStandard = if (r.error == FinancialSolvers.ErrorCode.NONE) {
                { onSendToStandard(r.price.setScale(2, RoundingMode.HALF_UP).toPlainString()) }
            } else null
        )
        if (r.error == FinancialSolvers.ErrorCode.MARGIN_OUT_OF_RANGE) {
            StaticStatusBadge(
                text = stringResource(R.string.fin_margin_err_range),
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            modes.forEach { (m, label) ->
                SelectableModeChip(
                    label = label,
                    selected = state.marginMode == m,
                    onClick = { onUpdate(m, null, null) },
                    hapticsEnabled = hapticsEnabled
                )
            }
        }
        val firstLabel = if (state.marginMode == MarginSolveMode.PRICE_AND_MARGIN) {
            stringResource(R.string.fin_margin_price)
        } else {
            stringResource(R.string.fin_margin_cost)
        }
        val secondLabel = when (state.marginMode) {
            MarginSolveMode.COST_AND_PRICE -> stringResource(R.string.fin_margin_price)
            MarginSolveMode.COST_AND_MARKUP -> stringResource(R.string.fin_margin_markup_pct)
            else -> stringResource(R.string.fin_margin_margin_pct)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NumericField(firstLabel, state.marginFirst, { onUpdate(null, it, null) }, modifier = Modifier.weight(1f))
            NumericField(secondLabel, state.marginSecond, { onUpdate(null, null, it) }, signed = true, modifier = Modifier.weight(1f))
        }
        if (r.error == FinancialSolvers.ErrorCode.NONE) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(stringResource(R.string.fin_margin_cost), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(r.cost.setScale(2, RoundingMode.HALF_UP).toPlainString(), style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = TabularFeatures))
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(stringResource(R.string.fin_margin_price), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(r.price.setScale(2, RoundingMode.HALF_UP).toPlainString(), style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = TabularFeatures))
                    }
                }
            }
        }
    }
}

@Composable
private fun TaxToolContent(
    state: FinancialUiState,
    hapticsEnabled: Boolean,
    onUpdate: (String?, String?, TaxMode?, Boolean?) -> Unit,
    onApplyPreset: (com.example.data.modes.TaxPresetEntity) -> Unit,
    onDeletePreset: (com.example.data.modes.TaxPresetEntity) -> Unit,
    onOpenAddPreset: () -> Unit,
    onSendToStandard: (String) -> Unit
) {
    val r = state.taxResult
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ResultHeroCard(
            label = stringResource(R.string.fin_tax_gross),
            value = r.grossAmount.toPlainString(),
            subtitle = if (state.taxSplitEqual) {
                "CGST ${r.splitFirst.toPlainString()} + SGST ${r.splitSecond.toPlainString()} = ${r.totalTax.toPlainString()}"
            } else {
                "${stringResource(R.string.fin_tax_total)}: ${r.totalTax.toPlainString()} (${stringResource(R.string.fin_tax_net)} ${r.netAmount.toPlainString()})"
            },
            onSendToStandard = { onSendToStandard(r.grossAmount.toPlainString()) }
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SelectableModeChip(
                label = stringResource(R.string.fin_tax_exclusive),
                selected = state.taxMode == TaxMode.EXCLUSIVE,
                onClick = { onUpdate(null, null, TaxMode.EXCLUSIVE, null) },
                hapticsEnabled = hapticsEnabled
            )
            SelectableModeChip(
                label = stringResource(R.string.fin_tax_inclusive),
                selected = state.taxMode == TaxMode.INCLUSIVE,
                onClick = { onUpdate(null, null, TaxMode.INCLUSIVE, null) },
                hapticsEnabled = hapticsEnabled
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NumericField(
                label = stringResource(R.string.fin_tax_amount),
                value = state.taxAmount,
                onValueChange = { onUpdate(it, null, null, null) },
                modifier = Modifier.weight(1.2f)
            )
            NumericField(
                label = stringResource(R.string.fin_tax_rate),
                value = state.taxRate,
                onValueChange = { onUpdate(null, it, null, null) },
                suffix = "%",
                modifier = Modifier.weight(0.8f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(stringResource(R.string.fin_tax_split_toggle), style = MaterialTheme.typography.bodyMedium)
            Switch(checked = state.taxSplitEqual, onCheckedChange = { onUpdate(null, null, null, it) })
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(stringResource(R.string.fin_tax_presets), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = onOpenAddPreset) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text(stringResource(R.string.fin_tax_add_preset))
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            state.taxPresets.forEach { preset ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SelectableModeChip(
                        label = preset.name,
                        selected = state.taxRate == preset.primaryRatePercent,
                        onClick = { onApplyPreset(preset) },
                        hapticsEnabled = hapticsEnabled
                    )
                    if (!preset.isDefault) {
                        IconButton(onClick = { onDeletePreset(preset) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete preset", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SavedScenariosSheet(
    scenarios: List<com.example.data.modes.FinancialScenarioEntity>,
    hapticsEnabled: Boolean,
    onLoad: (com.example.data.modes.FinancialScenarioEntity) -> Unit,
    onDelete: (com.example.data.modes.FinancialScenarioEntity) -> Unit,
    onClearAll: () -> Unit,
    onSaveCurrent: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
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
                    text = stringResource(R.string.fin_saved_title),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.semantics { heading() }
                )
                if (scenarios.isNotEmpty()) {
                    HoldToDeleteButton(
                        label = stringResource(R.string.action_hold_to_clear),
                        onConfirmed = onClearAll,
                        hapticsEnabled = hapticsEnabled,
                        modifier = Modifier.testTag("fin_hold_clear_scenarios")
                    )
                }
            }

            if (scenarios.isEmpty()) {
                EditorialIllustrationCard(
                    resId = R.drawable.img_financial_empty,
                    contentDescription = stringResource(R.string.cd_fin_empty_art),
                    aspectRatio = 4f / 3f,
                    modifier = Modifier.widthIn(max = 260.dp).align(Alignment.CenterHorizontally)
                )
                Text(
                    text = stringResource(R.string.fin_saved_empty_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                Text(
                    text = stringResource(R.string.fin_saved_empty_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                Button(
                    onClick = onSaveCurrent,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text(stringResource(R.string.fin_saved_cta))
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().height(320.dp)
                ) {
                    items(scenarios, key = { it.id }) { scn ->
                        Surface(
                            onClick = { onLoad(scn) },
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(scn.title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        scn.summaryLine,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = TabularFeatures),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDelete(scn) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete scenario")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddTaxPresetDialog(
    defaultRate: String,
    defaultSplit: Boolean,
    onConfirm: (String, String, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var rate by remember { mutableStateOf(defaultRate) }
    var split by remember { mutableStateOf(defaultSplit) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.fin_tax_add_preset)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name (e.g., GST 18%)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
                NumericField(stringResource(R.string.fin_tax_rate), rate, { rate = it }, suffix = "%")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.fin_tax_split_toggle), style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = split, onCheckedChange = { split = it })
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(name, rate, split) }) {
                Text(stringResource(R.string.action_apply))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
