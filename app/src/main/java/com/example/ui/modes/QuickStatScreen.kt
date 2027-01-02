package com.example.ui.modes

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.modes.AppMode
import com.example.domain.modes.HealthAndStatSolvers
import com.example.domain.modes.MeasurementSystem
import com.example.domain.modes.QuickStatTool
import com.example.domain.modes.TipRoundingMode
import com.example.ui.theme.LocalCalculatorKeyColors
import com.example.ui.theme.TabularFeatures
import kotlin.math.roundToLong

@Composable
fun QuickStatScreen(
    viewModel: EverydayViewModel,
    hapticsEnabled: Boolean,
    onNavigateBack: () -> Unit,
    onOpenModeSwitcher: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.quickStatState.collectAsStateWithLifecycle()
    val keyColors = LocalCalculatorKeyColors.current

    BackHandler { onNavigateBack() }

    Column(modifier = modifier.fillMaxSize().testTag("quick_stat_screen")) {
        ModesTopBar(
            activeMode = AppMode.QUICK_STAT,
            onNavigateBack = onNavigateBack,
            onOpenModeSwitcher = onOpenModeSwitcher
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                QuickStatTool.BMI to R.string.qs_tab_bmi,
                QuickStatTool.PACE to R.string.qs_tab_pace,
                QuickStatTool.TIP to R.string.qs_tab_tip,
                QuickStatTool.DISCOUNT to R.string.qs_tab_discount
            ).forEach { (tool, res) ->
                SelectableModeChip(
                    label = stringResource(res),
                    selected = state.activeTool == tool,
                    onClick = { viewModel.selectQuickStatTool(tool) },
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.testTag("qs_tab_${tool.name.lowercase()}")
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (state.activeTool) {
                    QuickStatTool.BMI -> {
                        val r = state.bmiResult
                        val catLabel = when (r.category) {
                            HealthAndStatSolvers.BmiCategory.UNDERWEIGHT -> stringResource(R.string.qs_bmi_underweight)
                            HealthAndStatSolvers.BmiCategory.HEALTHY -> stringResource(R.string.qs_bmi_healthy)
                            HealthAndStatSolvers.BmiCategory.OVERWEIGHT -> stringResource(R.string.qs_bmi_overweight)
                            HealthAndStatSolvers.BmiCategory.OBESE -> stringResource(R.string.qs_bmi_obese)
                        }
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("BMI", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = if (r.valid) r.bmi.toPlainString() else "—",
                                    style = MaterialTheme.typography.headlineLarge.copy(
                                        fontWeight = FontWeight.Normal,
                                        fontFeatureSettings = TabularFeatures
                                    ),
                                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag("qs_bmi_result")
                                )
                                if (r.valid) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        StaticStatusBadge(
                                            text = catLabel,
                                            containerColor = if (r.category == HealthAndStatSolvers.BmiCategory.HEALTHY) keyColors.linkContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                            contentColor = if (r.category == HealthAndStatSolvers.BmiCategory.HEALTHY) keyColors.onLinkContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        StaticStatusBadge(
                                            text = stringResource(R.string.qs_bmi_healthy_range, r.healthyMinKg.toPlainString(), r.healthyMaxKg.toPlainString())
                                        )
                                    }
                                    BmiSpectrumGauge(fraction = r.gaugeFraction, modifier = Modifier.padding(top = 6.dp))
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SelectableModeChip(stringResource(R.string.qs_metric), state.bmiSystem == MeasurementSystem.METRIC, { viewModel.setBmiSystem(MeasurementSystem.METRIC) }, hapticsEnabled = hapticsEnabled)
                            SelectableModeChip(stringResource(R.string.qs_imperial), state.bmiSystem == MeasurementSystem.IMPERIAL, { viewModel.setBmiSystem(MeasurementSystem.IMPERIAL) }, hapticsEnabled = hapticsEnabled)
                        }

                        if (state.bmiSystem == MeasurementSystem.METRIC) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                StatField("Weight (kg)", state.weightKgText, { viewModel.updateBmiInputs(weightKg = it) }, Modifier.weight(1f))
                                StatField("Height (cm)", state.heightCmText, { viewModel.updateBmiInputs(heightCm = it) }, Modifier.weight(1f))
                            }
                        } else {
                            StatField("Weight (lb)", state.weightLbText, { viewModel.updateBmiInputs(weightLb = it) })
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                StatField("Feet", state.heightFtText, { viewModel.updateBmiInputs(heightFt = it) }, Modifier.weight(1f))
                                StatField("Inches", state.heightInText, { viewModel.updateBmiInputs(heightIn = it) }, Modifier.weight(1f))
                            }
                        }

                        StaticStatusBadge(
                            text = stringResource(R.string.qs_bmi_disclaimer),
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    QuickStatTool.PACE -> {
                        val r = state.paceResult
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("PACE / KM", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = if (r.valid) "${HealthAndStatSolvers.formatDuration(r.paceSecPerKm.roundToLong())} /km" else "—",
                                    style = MaterialTheme.typography.headlineLarge.copy(
                                        fontWeight = FontWeight.Normal,
                                        fontFeatureSettings = TabularFeatures
                                    ),
                                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                                )
                                if (r.valid) {
                                    Text(
                                        "${HealthAndStatSolvers.formatDuration(r.paceSecPerMile.roundToLong())} /mi · ${r.speedKmh} km/h (${r.speedMph} mph)",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = TabularFeatures),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("5" to "5K", "10" to "10K", "21.0975" to "Half", "42.195" to "Full").forEach { (km, lbl) ->
                                SelectableModeChip(lbl, state.paceDistanceKmText == km, { viewModel.updatePaceInputs(distanceKm = km) }, hapticsEnabled = hapticsEnabled)
                            }
                        }

                        StatField(stringResource(R.string.qs_pace_distance), state.paceDistanceKmText, { viewModel.updatePaceInputs(distanceKm = it) })
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatField("Hrs", state.paceHoursText, { viewModel.updatePaceInputs(hours = it) }, Modifier.weight(1f))
                            StatField("Min", state.paceMinutesText, { viewModel.updatePaceInputs(minutes = it) }, Modifier.weight(1f))
                            StatField("Sec", state.paceSecondsText, { viewModel.updatePaceInputs(seconds = it) }, Modifier.weight(1f))
                        }

                        if (r.splits.isNotEmpty()) {
                            Text(stringResource(R.string.qs_pace_splits), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    r.splits.forEach { sp ->
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(sp.label, style = MaterialTheme.typography.bodyMedium)
                                            Text(
                                                HealthAndStatSolvers.formatDuration(sp.cumulativeSeconds),
                                                style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = TabularFeatures)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    QuickStatTool.TIP -> {
                        val r = state.tipResult
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("PER PERSON", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = if (r.valid) r.displayPerPerson.toPlainString() else "—",
                                    style = MaterialTheme.typography.headlineLarge.copy(
                                        fontWeight = FontWeight.Normal,
                                        fontFeatureSettings = TabularFeatures
                                    ),
                                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag("qs_tip_per_person")
                                )
                                if (r.valid) {
                                    Text(
                                        "Tip ${r.tipAmount.toPlainString()} · Tax ${r.taxAmount.toPlainString()} · Total ${r.grandTotal.toPlainString()}",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = TabularFeatures),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        StaticStatusBadge(
                                            text = stringResource(R.string.qs_tip_reconciled, r.reconciledTotal.toPlainString()),
                                            containerColor = keyColors.linkContainer,
                                            contentColor = keyColors.onLinkContainer
                                        )
                                        if (r.roundingSurplus.signum() != 0) {
                                            StaticStatusBadge(
                                                text = stringResource(R.string.qs_tip_surplus, r.roundingSurplus.toPlainString())
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatField(stringResource(R.string.qs_tip_bill), state.tipBillText, { viewModel.updateTipInputs(bill = it) }, Modifier.weight(1.2f))
                            StatField(stringResource(R.string.qs_tip_tax), state.tipTaxPctText, { viewModel.updateTipInputs(taxPct = it) }, Modifier.weight(0.8f))
                        }
                        StatField(stringResource(R.string.qs_tip_pct), state.tipPctText, { viewModel.updateTipInputs(tipPct = it) })
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("10", "15", "18", "20").forEach { pct ->
                                SelectableModeChip("$pct%", state.tipPctText == pct, { viewModel.updateTipInputs(tipPct = pct) }, hapticsEnabled = hapticsEnabled)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(stringResource(R.string.qs_tip_people), style = MaterialTheme.typography.titleMedium)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { viewModel.updateTipInputs(people = state.tipPeople - 1) }) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Decrease people")
                                }
                                Text(
                                    state.tipPeople.toString(),
                                    style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = TabularFeatures)
                                )
                                IconButton(onClick = { viewModel.updateTipInputs(people = state.tipPeople + 1) }) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Increase people")
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(stringResource(R.string.qs_tip_before_tax), style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = state.tipBeforeTax, onCheckedChange = { viewModel.updateTipInputs(beforeTax = it) })
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SelectableModeChip(stringResource(R.string.qs_tip_round_none), state.tipRounding == TipRoundingMode.NONE, { viewModel.updateTipInputs(rounding = TipRoundingMode.NONE) }, hapticsEnabled = hapticsEnabled)
                            SelectableModeChip(stringResource(R.string.qs_tip_round_nearest), state.tipRounding == TipRoundingMode.NEAREST_WHOLE, { viewModel.updateTipInputs(rounding = TipRoundingMode.NEAREST_WHOLE) }, hapticsEnabled = hapticsEnabled)
                            SelectableModeChip(stringResource(R.string.qs_tip_round_up), state.tipRounding == TipRoundingMode.UP_PER_PERSON, { viewModel.updateTipInputs(rounding = TipRoundingMode.UP_PER_PERSON) }, hapticsEnabled = hapticsEnabled)
                        }
                    }

                    QuickStatTool.DISCOUNT -> {
                        val r = state.discountResult
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("FINAL PRICE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = if (r.valid) r.finalWithTax.toPlainString() else "—",
                                    style = MaterialTheme.typography.headlineLarge.copy(
                                        fontWeight = FontWeight.Normal,
                                        fontFeatureSettings = TabularFeatures
                                    ),
                                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag("qs_discount_result")
                                )
                                if (r.valid) {
                                    Text(
                                        stringResource(R.string.qs_disc_stackable, r.stackableEffectivePercent.toPlainString()) + " · Saved ${r.stackableSavings.toPlainString()}",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = TabularFeatures),
                                        color = keyColors.linkAccent
                                    )
                                    HorizontalDivider()
                                    Text(
                                        stringResource(R.string.qs_disc_additive, r.additiveEffectivePercent.toPlainString()) + " → ${r.additiveFinalPrice.toPlainString()}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = TabularFeatures),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        StatField(stringResource(R.string.qs_disc_price), state.discountPriceText, { viewModel.updateDiscountInputs(price = it) })
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatField(stringResource(R.string.qs_disc_1), state.discount1Text, { viewModel.updateDiscountInputs(d1 = it) }, Modifier.weight(1f))
                            StatField(stringResource(R.string.qs_disc_2), state.discount2Text, { viewModel.updateDiscountInputs(d2 = it) }, Modifier.weight(1f))
                            StatField(stringResource(R.string.qs_disc_3), state.discount3Text, { viewModel.updateDiscountInputs(d3 = it) }, Modifier.weight(1f))
                        }
                        StatField(stringResource(R.string.qs_disc_tax), state.discountTaxText, { viewModel.updateDiscountInputs(tax = it) })
                    }
                }

                // Cohesive Braun editorial anchor illustration beneath everyday quick tools
                Spacer(Modifier.padding(top = 6.dp))
                EditorialIllustrationCard(
                    resId = R.drawable.img_everyday_empty,
                    contentDescription = stringResource(R.string.cd_everyday_art),
                    aspectRatio = 4f / 3f,
                    modifier = Modifier.widthIn(max = 220.dp).align(Alignment.CenterHorizontally)
                )
            }
        }
    }
}

@Composable
private fun StatField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, maxLines = 1) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = TabularFeatures),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.fillMaxWidth()
    )
}
