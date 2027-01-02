package com.example.ui.modes

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.SwapVert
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
import com.example.domain.modes.CookingStandard
import com.example.domain.modes.CurrencyEngine
import com.example.domain.modes.DataStandard
import com.example.domain.modes.UnitCatalog
import com.example.domain.modes.UnitCategory
import com.example.ui.theme.LocalCalculatorKeyColors
import com.example.ui.theme.TabularFeatures

@Composable
fun ConverterScreen(
    viewModel: ConverterViewModel,
    hapticsEnabled: Boolean,
    onNavigateBack: () -> Unit,
    onOpenModeSwitcher: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val keyColors = LocalCalculatorKeyColors.current
    var showManageRatesSheet by remember { mutableStateOf(false) }
    var pickingFrom by remember { mutableStateOf<Boolean?>(null) }

    val importedMsg = stringResource(R.string.snackbar_rates_imported)
    val importPartialMsg = stringResource(R.string.snackbar_rates_import_partial)
    val noneParsedMsg = stringResource(R.string.snackbar_rates_none_parsed)
    val profileCreatedMsg = stringResource(R.string.snackbar_profile_created)
    val ratesResetMsg = stringResource(R.string.snackbar_rates_reset)
    val rateUpdatedMsg = stringResource(R.string.snackbar_rate_updated)

    BackHandler(enabled = !showManageRatesSheet && pickingFrom == null) { onNavigateBack() }

    LaunchedEffect(viewModel) {
        viewModel.feedback.collect { ev ->
            snackbarHostState.currentSnackbarData?.dismiss()
            val msg = when (ev) {
                is ConverterFeedback.RatesImported -> when {
                    ev.count == 0 -> noneParsedMsg
                    ev.ignored > 0 -> importPartialMsg.format(ev.count, ev.ignored)
                    else -> importedMsg.format(ev.count)
                }
                ConverterFeedback.ProfileCreated -> profileCreatedMsg
                ConverterFeedback.RatesResetToBaseline -> ratesResetMsg
                ConverterFeedback.RateUpdated -> rateUpdatedMsg
            }
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    Box(modifier = modifier.fillMaxSize().testTag("converter_screen")) {
        Column(modifier = Modifier.fillMaxSize()) {
            ModesTopBar(
                activeMode = AppMode.CONVERTER,
                onNavigateBack = onNavigateBack,
                onOpenModeSwitcher = onOpenModeSwitcher,
                trailing = {
                    if (state.category == UnitCategory.CURRENCY) {
                        IconButton(
                            onClick = { showManageRatesSheet = true },
                            modifier = Modifier.testTag("conv_manage_rates_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = stringResource(R.string.conv_manage_rates),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            )

            // Category chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val cats = listOf(
                    UnitCategory.CURRENCY to R.string.conv_cat_currency,
                    UnitCategory.LENGTH to R.string.conv_cat_length,
                    UnitCategory.WEIGHT to R.string.conv_cat_weight,
                    UnitCategory.TEMPERATURE to R.string.conv_cat_temp,
                    UnitCategory.DATA_STORAGE to R.string.conv_cat_data,
                    UnitCategory.COOKING to R.string.conv_cat_cooking
                )
                cats.forEach { (cat, res) ->
                    SelectableModeChip(
                        label = stringResource(res),
                        selected = state.category == cat,
                        onClick = { viewModel.selectCategory(cat) },
                        hapticsEnabled = hapticsEnabled,
                        modifier = Modifier.testTag("conv_cat_${cat.name.lowercase()}")
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .padding(bottom = 72.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (state.category == UnitCategory.CURRENCY) {
                        // Offline Travel Banner + status pill
                        EditorialIllustrationCard(
                            resId = R.drawable.img_currency_travel,
                            contentDescription = stringResource(R.string.cd_conv_travel_art),
                            aspectRatio = 16f / 7.2f
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            StaticStatusBadge(
                                text = if (state.hasAnyCustomOverride) {
                                    "${state.activeProfile?.name ?: "Custom"} · ${stringResource(R.string.conv_custom_badge)}"
                                } else {
                                    stringResource(R.string.conv_baseline_badge, CurrencyEngine.BASELINE_DATE)
                                },
                                leadingIcon = Icons.Rounded.Lock,
                                containerColor = keyColors.linkContainer,
                                contentColor = keyColors.onLinkContainer
                            )
                            TextButton(onClick = { showManageRatesSheet = true }) {
                                Text(stringResource(R.string.conv_manage_rates))
                            }
                        }

                        val fromRate = state.rateFor(state.currencyFrom)
                        val toRate = state.rateFor(state.currencyTo)
                        val converted = CurrencyEngine.convert(state.numericInput, fromRate, toRate)
                        val unitRate = CurrencyEngine.convert(java.math.BigDecimal.ONE, fromRate, toRate)

                        ConverterInputCard(
                            label = stringResource(R.string.conv_from),
                            selectorLabel = "${state.currencyFrom} · ${CurrencyEngine.infoFor(state.currencyFrom).symbol}",
                            valueText = state.inputText,
                            editable = true,
                            onValueChange = viewModel::updateInput,
                            onPickUnit = { pickingFrom = true }
                        )
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Surface(
                                onClick = viewModel::swap,
                                shape = CircleShape,
                                color = keyColors.operatorContainer,
                                tonalElevation = 0.dp,
                                modifier = Modifier.testTag("conv_swap_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapVert,
                                    contentDescription = stringResource(R.string.cd_conv_swap),
                                    tint = keyColors.operatorContent,
                                    modifier = Modifier.padding(12.dp).size(22.dp)
                                )
                            }
                        }
                        ConverterInputCard(
                            label = stringResource(R.string.conv_to),
                            selectorLabel = "${state.currencyTo} · ${CurrencyEngine.infoFor(state.currencyTo).symbol}",
                            valueText = CurrencyEngine.formatAmount(converted, state.currencyTo),
                            editable = false,
                            onValueChange = {},
                            onPickUnit = { pickingFrom = false }
                        )
                        Text(
                            text = "1 ${state.currencyFrom} = ${UnitCatalog.formatValue(unitRate, 4)} ${state.currencyTo} (offline rate)",
                            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = TabularFeatures),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        // Regional Cooking / SI-IEC Data toggle
                        if (state.category == UnitCategory.COOKING) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CookingStandard.entries.forEach { std ->
                                    SelectableModeChip(
                                        label = std.name.lowercase().replaceFirstChar { it.uppercase() },
                                        selected = state.cookingStandard == std,
                                        onClick = { viewModel.setCookingStandard(std) },
                                        hapticsEnabled = hapticsEnabled
                                    )
                                }
                            }
                        } else if (state.category == UnitCategory.DATA_STORAGE) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SelectableModeChip(
                                    label = "SI (1000 B)",
                                    selected = state.dataStandard == DataStandard.SI_DECIMAL,
                                    onClick = { viewModel.setDataStandard(DataStandard.SI_DECIMAL) },
                                    hapticsEnabled = hapticsEnabled
                                )
                                SelectableModeChip(
                                    label = "IEC (1024 B)",
                                    selected = state.dataStandard == DataStandard.IEC_BINARY,
                                    onClick = { viewModel.setDataStandard(DataStandard.IEC_BINARY) },
                                    hapticsEnabled = hapticsEnabled
                                )
                            }
                        }

                        val units = UnitCatalog.unitsFor(state.category, state.cookingStandard, state.dataStandard)
                        val fromUnit = units.firstOrNull { it.id == state.fromUnitId } ?: units.first()
                        val toUnit = units.firstOrNull { it.id == state.toUnitId } ?: units.getOrElse(1) { units.first() }
                        val convResult = UnitCatalog.convert(state.numericInput, fromUnit, toUnit)

                        ConverterInputCard(
                            label = stringResource(R.string.conv_from),
                            selectorLabel = fromUnit.symbol,
                            valueText = state.inputText,
                            editable = true,
                            onValueChange = viewModel::updateInput,
                            onPickUnit = { pickingFrom = true }
                        )
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Surface(
                                onClick = viewModel::swap,
                                shape = CircleShape,
                                color = keyColors.operatorContainer,
                                tonalElevation = 0.dp,
                                modifier = Modifier.testTag("conv_swap_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapVert,
                                    contentDescription = stringResource(R.string.cd_conv_swap),
                                    tint = keyColors.operatorContent,
                                    modifier = Modifier.padding(12.dp).size(22.dp)
                                )
                            }
                        }
                        ConverterInputCard(
                            label = stringResource(R.string.conv_to),
                            selectorLabel = toUnit.symbol,
                            valueText = UnitCatalog.formatValue(convResult.value),
                            editable = false,
                            onValueChange = {},
                            onPickUnit = { pickingFrom = false }
                        )

                        if (convResult.belowAbsoluteZero) {
                            StaticStatusBadge(
                                text = stringResource(R.string.conv_abs_zero_warning),
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }

                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.conv_all_equivalents),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                UnitCatalog.convertAll(state.numericInput, fromUnit, units).forEach { (u, res) ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = u.label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${UnitCatalog.formatValue(res.value)} ${u.symbol}",
                                            style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = TabularFeatures),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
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

    if (pickingFrom != null) {
        val isFrom = pickingFrom == true
        UnitOrCurrencyPickerDialog(
            category = state.category,
            cookingStandard = state.cookingStandard,
            dataStandard = state.dataStandard,
            onPickCurrency = { code ->
                if (isFrom) viewModel.selectCurrencyFrom(code) else viewModel.selectCurrencyTo(code)
                pickingFrom = null
            },
            onPickUnit = { id ->
                if (isFrom) viewModel.selectFromUnit(id) else viewModel.selectToUnit(id)
                pickingFrom = null
            },
            onDismiss = { pickingFrom = null }
        )
    }

    if (showManageRatesSheet) {
        ManageCurrencyRatesSheet(
            state = state,
            hapticsEnabled = hapticsEnabled,
            onActivateProfile = viewModel::activateProfile,
            onCreateProfile = viewModel::createTravelProfile,
            onDeleteProfile = viewModel::deleteProfile,
            onEditRate = viewModel::setCustomCurrencyRate,
            onImportQuickPaste = viewModel::importQuickPaste,
            onResetBaseline = viewModel::resetActiveProfileToBaseline,
            onDismiss = { showManageRatesSheet = false }
        )
    }
}

@Composable
private fun ConverterInputCard(
    label: String,
    selectorLabel: String,
    valueText: String,
    editable: Boolean,
    onValueChange: (String) -> Unit,
    onPickUnit: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
        tonalElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(label.uppercase(), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(onClick = onPickUnit) {
                    Text(selectorLabel, style = MaterialTheme.typography.labelLarge)
                }
            }
            if (editable) {
                OutlinedTextField(
                    value = valueText,
                    onValueChange = onValueChange,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = TabularFeatures),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("conv_amount_input")
                )
            } else {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Normal,
                        fontFeatureSettings = TabularFeatures
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag("conv_result_output")
                )
            }
        }
    }
}

@Composable
private fun UnitOrCurrencyPickerDialog(
    category: UnitCategory,
    cookingStandard: CookingStandard,
    dataStandard: DataStandard,
    onPickCurrency: (String) -> Unit,
    onPickUnit: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (category == UnitCategory.CURRENCY) "Choose Currency" else "Choose Unit") },
        text = {
            LazyColumn(modifier = Modifier.height(320.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (category == UnitCategory.CURRENCY) {
                    items(CurrencyEngine.supportedCurrencies, key = { it.code }) { c ->
                        Surface(
                            onClick = { onPickCurrency(c.code) },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${c.code} · ${c.name}", style = MaterialTheme.typography.bodyLarge)
                                Text(c.symbol, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                } else {
                    val units = UnitCatalog.unitsFor(category, cookingStandard, dataStandard)
                    items(units, key = { it.id }) { u ->
                        Surface(
                            onClick = { onPickUnit(u.id) },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(u.label, style = MaterialTheme.typography.bodyLarge)
                                Text(u.symbol, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManageCurrencyRatesSheet(
    state: ConverterUiState,
    hapticsEnabled: Boolean,
    onActivateProfile: (String) -> Unit,
    onCreateProfile: (String, String) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onEditRate: (String, String, Boolean) -> Unit,
    onImportQuickPaste: (String) -> Unit,
    onResetBaseline: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var pasteText by remember { mutableStateOf("") }
    var newProfileName by remember { mutableStateOf("") }
    var editCode by remember { mutableStateOf(state.currencyTo.takeUnless { it == "USD" } ?: "INR") }
    var editValue by remember { mutableStateOf(UnitCatalog.formatValue(state.rateFor(editCode), 4)) }
    var inverseMode by remember { mutableStateOf(false) }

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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.conv_manage_rates),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.semantics { heading() }
                )
                HoldToDeleteButton(
                    label = stringResource(R.string.action_hold_to_reset),
                    onConfirmed = onResetBaseline,
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.testTag("conv_hold_reset_rates")
                )
            }

            // Travel Rate Profiles
            Text("Travel Profiles", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.profiles.forEach { profile ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SelectableModeChip(
                            label = profile.name,
                            selected = profile.id == state.activeProfileId,
                            onClick = { onActivateProfile(profile.id) },
                            hapticsEnabled = hapticsEnabled
                        )
                        if (!profile.isBaseline) {
                            IconButton(onClick = { onDeleteProfile(profile.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete profile", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newProfileName,
                    onValueChange = { newProfileName = it },
                    label = { Text(stringResource(R.string.conv_new_profile_hint)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = {
                    if (newProfileName.isNotBlank()) {
                        onCreateProfile(newProfileName, "Offline custom profile")
                        newProfileName = ""
                    }
                }) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }

            HorizontalDivider()

            // Single Rate Override with Inverse toggle
            Text("Override $editCode Rate", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CurrencyEngine.supportedCurrencies.filter { it.code != "USD" }.forEach { c ->
                    SelectableModeChip(
                        label = c.code,
                        selected = editCode == c.code,
                        onClick = {
                            editCode = c.code
                            val r = state.rateFor(c.code)
                            editValue = UnitCatalog.formatValue(if (inverseMode) CurrencyEngine.inverseRate(r) else r, 4)
                        },
                        hapticsEnabled = hapticsEnabled
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.conv_inverse_toggle, editCode), style = MaterialTheme.typography.bodyMedium)
                Switch(checked = inverseMode, onCheckedChange = {
                    inverseMode = it
                    val r = state.rateFor(editCode)
                    editValue = UnitCatalog.formatValue(if (it) CurrencyEngine.inverseRate(r) else r, 5)
                })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = editValue,
                    onValueChange = { editValue = it },
                    label = { Text(if (inverseMode) "1 $editCode = ? USD" else "1 USD = ? $editCode") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = TabularFeatures),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = { onEditRate(editCode, editValue, inverseMode) }) {
                    Text(stringResource(R.string.action_apply))
                }
            }

            HorizontalDivider()

            // Offline Quick-Paste Rate Importer
            Text(stringResource(R.string.conv_quick_paste_title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedTextField(
                value = pasteText,
                onValueChange = { pasteText = it },
                placeholder = { Text(stringResource(R.string.conv_quick_paste_hint)) },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("conv_quick_paste_input")
            )
            OutlinedButton(
                onClick = {
                    onImportQuickPaste(pasteText)
                    pasteText = ""
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.conv_quick_paste_cta))
            }
        }
    }
}
