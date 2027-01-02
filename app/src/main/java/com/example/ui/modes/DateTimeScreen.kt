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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.domain.modes.DateAddUnit
import com.example.domain.modes.DateTimeTab
import com.example.domain.modes.WeekendPattern
import com.example.ui.theme.LocalCalculatorKeyColors
import com.example.ui.theme.TabularFeatures
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class DatePickTarget { START, END, ADD_BASE }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateTimeScreen(
    viewModel: EverydayViewModel,
    hapticsEnabled: Boolean,
    onNavigateBack: () -> Unit,
    onOpenModeSwitcher: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.dateTimeState.collectAsStateWithLifecycle()
    val keyColors = LocalCalculatorKeyColors.current
    var pickTarget by remember { mutableStateOf<DatePickTarget?>(null) }
    val dateFmt = remember { DateTimeFormatter.ofPattern("EEE, MMM d, yyyy") }

    BackHandler(enabled = pickTarget == null) { onNavigateBack() }

    Column(modifier = modifier.fillMaxSize().testTag("date_time_screen")) {
        ModesTopBar(
            activeMode = AppMode.DATE_TIME,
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
                DateTimeTab.INTERVAL to R.string.dt_tab_interval,
                DateTimeTab.ADD_SUB to R.string.dt_tab_add_sub,
                DateTimeTab.ZONES to R.string.dt_tab_zones
            ).forEach { (tab, res) ->
                SelectableModeChip(
                    label = stringResource(res),
                    selected = state.activeTab == tab,
                    onClick = { viewModel.selectDateTab(tab) },
                    hapticsEnabled = hapticsEnabled,
                    modifier = Modifier.testTag("dt_tab_${tab.name.lowercase()}")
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
                when (state.activeTab) {
                    DateTimeTab.INTERVAL -> {
                        val res = state.intervalResult
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    stringResource(R.string.dt_total_days).uppercase(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${if (res.isNegative) "−" else ""}${res.totalDays} days",
                                    style = MaterialTheme.typography.headlineLarge.copy(
                                        fontWeight = FontWeight.Normal,
                                        fontFeatureSettings = TabularFeatures
                                    ),
                                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag("dt_interval_result")
                                )
                                Text(
                                    text = "${res.years}y · ${res.months}m · ${res.days}d  (${stringResource(R.string.dt_weeks_format, res.totalWeeks, res.remainingDaysAfterWeeks)})",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = TabularFeatures),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                                    StaticStatusBadge(
                                        text = "${stringResource(R.string.dt_business_days)}: ${res.businessDays}",
                                        containerColor = keyColors.linkContainer,
                                        contentColor = keyColors.onLinkContainer
                                    )
                                    StaticStatusBadge(
                                        text = "${stringResource(R.string.dt_weekend_days)}: ${res.weekendDays}"
                                    )
                                }
                                if (res.includesDstTransition) {
                                    StaticStatusBadge(
                                        text = stringResource(R.string.dt_dst_note),
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DatePickerButton(
                                label = stringResource(R.string.dt_start_date),
                                value = state.startDate.format(dateFmt),
                                onClick = { pickTarget = DatePickTarget.START },
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = viewModel::swapDates) {
                                Icon(Icons.Rounded.SwapHoriz, contentDescription = "Swap dates")
                            }
                            DatePickerButton(
                                label = stringResource(R.string.dt_end_date),
                                value = state.endDate.format(dateFmt),
                                onClick = { pickTarget = DatePickTarget.END },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(R.string.dt_inclusive_toggle), style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = state.inclusiveEnd, onCheckedChange = viewModel::setInclusiveEnd)
                        }

                        WeekendPatternChips(state.weekendPattern, hapticsEnabled, viewModel::setWeekendPattern)
                    }

                    DateTimeTab.ADD_SUB -> {
                        val target = state.computedTargetDate
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    stringResource(R.string.dt_result_date).uppercase(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = target.format(dateFmt),
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontWeight = FontWeight.Normal,
                                        fontFeatureSettings = TabularFeatures
                                    ),
                                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag("dt_add_result")
                                )
                            }
                        }

                        DatePickerButton(
                            label = stringResource(R.string.dt_base_date),
                            value = state.addBaseDate.format(dateFmt),
                            onClick = { pickTarget = DatePickTarget.ADD_BASE },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SelectableModeChip(
                                label = stringResource(R.string.dt_add),
                                selected = !state.addSubtract,
                                onClick = { viewModel.setAddSubtract(false) },
                                hapticsEnabled = hapticsEnabled
                            )
                            SelectableModeChip(
                                label = stringResource(R.string.dt_subtract),
                                selected = state.addSubtract,
                                onClick = { viewModel.setAddSubtract(true) },
                                hapticsEnabled = hapticsEnabled
                            )
                        }

                        OutlinedTextField(
                            value = state.addAmountText,
                            onValueChange = viewModel::setAddAmount,
                            label = { Text(stringResource(R.string.dt_amount)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = TabularFeatures),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DateAddUnit.entries.forEach { u ->
                                val label = when (u) {
                                    DateAddUnit.BUSINESS_DAYS -> "Business Days"
                                    DateAddUnit.DAYS -> "Days"
                                    DateAddUnit.WEEKS -> "Weeks"
                                    DateAddUnit.MONTHS -> "Months"
                                    DateAddUnit.YEARS -> "Years"
                                }
                                SelectableModeChip(
                                    label = label,
                                    selected = state.addUnit == u,
                                    onClick = { viewModel.setAddUnit(u) },
                                    hapticsEnabled = hapticsEnabled
                                )
                            }
                        }

                        if (state.addUnit == DateAddUnit.BUSINESS_DAYS) {
                            WeekendPatternChips(state.weekendPattern, hapticsEnabled, viewModel::setWeekendPattern)
                        }
                    }

                    DateTimeTab.ZONES -> {
                        val sign = if (state.zoneOffsetMinutes >= 0) "+" else "−"
                        val absMin = abs(state.zoneOffsetMinutes)
                        val offsetLabel = "$sign${absMin / 60}h ${(absMin % 60).toString().padStart(2, '0')}m"

                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        stringResource(R.string.dt_zone_scrubber, offsetLabel),
                                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = TabularFeatures)
                                    )
                                    Row {
                                        TextButton(onClick = viewModel::toggleUse24Hour) {
                                            Text(stringResource(R.string.dt_zone_24h))
                                        }
                                        TextButton(onClick = viewModel::resetZoneToNow) {
                                            Text(stringResource(R.string.dt_zone_now))
                                        }
                                    }
                                }
                                Slider(
                                    value = state.zoneOffsetMinutes.toFloat(),
                                    onValueChange = { raw ->
                                        val snapped = (raw / 30f).roundToInt() * 30
                                        viewModel.setZoneOffsetMinutes(snapped)
                                    },
                                    valueRange = -720f..720f,
                                    modifier = Modifier.fillMaxWidth().testTag("dt_zone_slider")
                                )
                            }
                        }

                        state.cityClocks.forEach { row ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(row.city.city, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "${row.formattedDate} · ${row.utcOffsetLabel}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    DaylightArcStrip(
                                        minuteOfDay = row.minuteOfDay,
                                        phase = row.phase,
                                        modifier = Modifier.width(68.dp)
                                    )
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            row.formattedTime,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Medium,
                                                fontFeatureSettings = TabularFeatures
                                            )
                                        )
                                        if (row.dayDelta != 0) {
                                            StaticStatusBadge(
                                                text = if (row.dayDelta > 0) "+${row.dayDelta}d" else "${row.dayDelta}d"
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (pickTarget != null) {
        val current = when (pickTarget) {
            DatePickTarget.START -> state.startDate
            DatePickTarget.END -> state.endDate
            DatePickTarget.ADD_BASE -> state.addBaseDate
            null -> LocalDate.now()
        }
        val initialMillis = current.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { pickTarget = null },
            confirmButton = {
                TextButton(onClick = {
                    val millis = pickerState.selectedDateMillis
                    if (millis != null) {
                        val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        when (pickTarget) {
                            DatePickTarget.START -> viewModel.setStartDate(picked)
                            DatePickTarget.END -> viewModel.setEndDate(picked)
                            DatePickTarget.ADD_BASE -> viewModel.setAddBaseDate(picked)
                            null -> Unit
                        }
                    }
                    pickTarget = null
                }) {
                    Text(stringResource(R.string.action_apply))
                }
            },
            dismissButton = {
                TextButton(onClick = { pickTarget = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun DatePickerButton(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Column(horizontalAlignment = Alignment.Start, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(14.dp))
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = TabularFeatures), maxLines = 1)
        }
    }
}

@Composable
private fun WeekendPatternChips(
    selected: WeekendPattern,
    hapticsEnabled: Boolean,
    onSelect: (WeekendPattern) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SelectableModeChip(stringResource(R.string.dt_weekend_sat_sun), selected == WeekendPattern.SAT_SUN, { onSelect(WeekendPattern.SAT_SUN) }, hapticsEnabled = hapticsEnabled)
        SelectableModeChip(stringResource(R.string.dt_weekend_fri_sat), selected == WeekendPattern.FRI_SAT, { onSelect(WeekendPattern.FRI_SAT) }, hapticsEnabled = hapticsEnabled)
        SelectableModeChip(stringResource(R.string.dt_weekend_sun), selected == WeekendPattern.SUN_ONLY, { onSelect(WeekendPattern.SUN_ONLY) }, hapticsEnabled = hapticsEnabled)
    }
}
