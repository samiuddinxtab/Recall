package com.example.ui.modes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.SettingsRepository
import com.example.domain.modes.DateAddUnit
import com.example.domain.modes.DateTimeSolvers
import com.example.domain.modes.DateTimeTab
import com.example.domain.modes.HealthAndStatSolvers
import com.example.domain.modes.MeasurementSystem
import com.example.domain.modes.QuickStatTool
import com.example.domain.modes.TipRoundingMode
import com.example.domain.modes.WeekendPattern
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class DateTimeUiState(
    val activeTab: DateTimeTab = DateTimeTab.INTERVAL,
    val startDate: LocalDate = LocalDate.now(),
    val endDate: LocalDate = LocalDate.now().plusDays(30),
    val inclusiveEnd: Boolean = false,
    val weekendPattern: WeekendPattern = WeekendPattern.SAT_SUN,
    val addBaseDate: LocalDate = LocalDate.now(),
    val addAmountText: String = "10",
    val addUnit: DateAddUnit = DateAddUnit.BUSINESS_DAYS,
    val addSubtract: Boolean = false,
    val zoneOffsetMinutes: Int = 0,
    val use24Hour: Boolean = false,
    val referenceInstant: Instant = Instant.now(),
    val homeZoneId: ZoneId = ZoneId.systemDefault()
) {
    val intervalResult: DateTimeSolvers.DateIntervalResult
        get() = DateTimeSolvers.calculateInterval(startDate, endDate, inclusiveEnd, weekendPattern, homeZoneId)

    val computedTargetDate: LocalDate
        get() = DateTimeSolvers.addOrSubtract(
            baseDate = addBaseDate,
            amount = addAmountText.toIntOrNull()?.coerceIn(0, 50_000) ?: 0,
            unit = addUnit,
            subtract = addSubtract,
            weekendPattern = weekendPattern
        )

    val cityClocks: List<DateTimeSolvers.CityClockRow>
        get() = DateTimeSolvers.buildCityClocks(
            referenceInstant = referenceInstant,
            homeZone = homeZoneId,
            offsetMinutes = zoneOffsetMinutes,
            use24Hour = use24Hour
        )
}

data class QuickStatUiState(
    val activeTool: QuickStatTool = QuickStatTool.BMI,
    // BMI
    val bmiSystem: MeasurementSystem = MeasurementSystem.METRIC,
    val weightKgText: String = "70",
    val heightCmText: String = "175",
    val weightLbText: String = "154",
    val heightFtText: String = "5",
    val heightInText: String = "9",
    // Pace
    val paceDistanceKmText: String = "10",
    val paceHoursText: String = "0",
    val paceMinutesText: String = "50",
    val paceSecondsText: String = "0",
    // Tip
    val tipBillText: String = "120",
    val tipTaxPctText: String = "8",
    val tipPctText: String = "15",
    val tipBeforeTax: Boolean = true,
    val tipPeople: Int = 4,
    val tipRounding: TipRoundingMode = TipRoundingMode.NONE,
    // Discount
    val discountPriceText: String = "150",
    val discount1Text: String = "20",
    val discount2Text: String = "10",
    val discount3Text: String = "0",
    val discountTaxText: String = "0"
) {
    val bmiResult: HealthAndStatSolvers.BmiResult
        get() = if (bmiSystem == MeasurementSystem.METRIC) {
            HealthAndStatSolvers.solveBmi(
                weightKg = weightKgText.toBigDecimalOrNull() ?: BigDecimal.ZERO,
                heightCm = heightCmText.toBigDecimalOrNull() ?: BigDecimal.ZERO
            )
        } else {
            val kg = HealthAndStatSolvers.lbToKg(weightLbText.toBigDecimalOrNull() ?: BigDecimal.ZERO)
            val cm = HealthAndStatSolvers.feetInchesToCm(
                heightFtText.toBigDecimalOrNull() ?: BigDecimal.ZERO,
                heightInText.toBigDecimalOrNull() ?: BigDecimal.ZERO
            )
            HealthAndStatSolvers.solveBmi(kg, cm)
        }

    val paceResult: HealthAndStatSolvers.PaceResult
        get() {
            val dist = paceDistanceKmText.toBigDecimalOrNull() ?: BigDecimal.ZERO
            val sec = (paceHoursText.toLongOrNull() ?: 0L) * 3600L +
                (paceMinutesText.toLongOrNull() ?: 0L) * 60L +
                (paceSecondsText.toLongOrNull() ?: 0L)
            return HealthAndStatSolvers.solvePace(dist, sec)
        }

    val tipResult: HealthAndStatSolvers.TipSplitResult
        get() = HealthAndStatSolvers.solveTipSplit(
            billAmount = tipBillText.toBigDecimalOrNull() ?: BigDecimal.ZERO,
            taxPercent = tipTaxPctText.toBigDecimalOrNull() ?: BigDecimal.ZERO,
            tipPercent = tipPctText.toBigDecimalOrNull() ?: BigDecimal.ZERO,
            tipBeforeTax = tipBeforeTax,
            people = tipPeople,
            roundingMode = tipRounding
        )

    val discountResult: HealthAndStatSolvers.DiscountResult
        get() = HealthAndStatSolvers.solveDiscount(
            originalPrice = discountPriceText.toBigDecimalOrNull() ?: BigDecimal.ZERO,
            discountPercents = listOf(
                discount1Text.toBigDecimalOrNull() ?: BigDecimal.ZERO,
                discount2Text.toBigDecimalOrNull() ?: BigDecimal.ZERO,
                discount3Text.toBigDecimalOrNull() ?: BigDecimal.ZERO
            ),
            taxAfterPercent = discountTaxText.toBigDecimalOrNull() ?: BigDecimal.ZERO
        )
}

class EverydayViewModel(private val settingsRepo: SettingsRepository) : ViewModel() {
    private val _dateTimeState = MutableStateFlow(DateTimeUiState())
    val dateTimeState: StateFlow<DateTimeUiState> = _dateTimeState.asStateFlow()

    private val _quickStatState = MutableStateFlow(QuickStatUiState())
    val quickStatState: StateFlow<QuickStatUiState> = _quickStatState.asStateFlow()

    init {
        viewModelScope.launch {
            settingsRepo.modesPrefsFlow.collect { prefs ->
                _dateTimeState.update { it.copy(weekendPattern = prefs.weekendPattern) }
            }
        }
    }

    // Date & Time actions
    fun selectDateTab(tab: DateTimeTab) = _dateTimeState.update { it.copy(activeTab = tab) }
    fun setStartDate(date: LocalDate) = _dateTimeState.update { it.copy(startDate = date) }
    fun setEndDate(date: LocalDate) = _dateTimeState.update { it.copy(endDate = date) }
    fun swapDates() = _dateTimeState.update { it.copy(startDate = it.endDate, endDate = it.startDate) }
    fun setInclusiveEnd(inclusive: Boolean) = _dateTimeState.update { it.copy(inclusiveEnd = inclusive) }
    fun setWeekendPattern(pattern: WeekendPattern) {
        _dateTimeState.update { it.copy(weekendPattern = pattern) }
        viewModelScope.launch { settingsRepo.setWeekendPattern(pattern) }
    }
    fun setAddBaseDate(date: LocalDate) = _dateTimeState.update { it.copy(addBaseDate = date) }
    fun setAddAmount(raw: String) = _dateTimeState.update { it.copy(addAmountText = raw.filter(Char::isDigit).take(5)) }
    fun setAddUnit(unit: DateAddUnit) = _dateTimeState.update { it.copy(addUnit = unit) }
    fun setAddSubtract(subtract: Boolean) = _dateTimeState.update { it.copy(addSubtract = subtract) }
    fun setZoneOffsetMinutes(minutes: Int) = _dateTimeState.update { it.copy(zoneOffsetMinutes = minutes.coerceIn(-720, 720)) }
    fun resetZoneToNow() = _dateTimeState.update { it.copy(zoneOffsetMinutes = 0, referenceInstant = Instant.now()) }
    fun toggleUse24Hour() = _dateTimeState.update { it.copy(use24Hour = !it.use24Hour) }

    // Quick-Stat actions
    fun selectQuickStatTool(tool: QuickStatTool) = _quickStatState.update { it.copy(activeTool = tool) }

    fun setBmiSystem(system: MeasurementSystem) {
        _quickStatState.update { s ->
            if (s.bmiSystem == system) return@update s
            if (system == MeasurementSystem.IMPERIAL) {
                val lb = HealthAndStatSolvers.kgToLb(s.weightKgText.toBigDecimalOrNull() ?: BigDecimal("70"))
                    .setScale(0, RoundingMode.HALF_UP).toPlainString()
                val totalIn = (s.heightCmText.toBigDecimalOrNull() ?: BigDecimal("175"))
                    .divide(BigDecimal("2.54"), HealthAndStatSolvers.MC).toDouble()
                val ft = (totalIn / 12.0).toInt()
                val remIn = (totalIn - ft * 12).toInt()
                s.copy(bmiSystem = system, weightLbText = lb, heightFtText = ft.toString(), heightInText = remIn.toString())
            } else {
                val kg = HealthAndStatSolvers.lbToKg(s.weightLbText.toBigDecimalOrNull() ?: BigDecimal("154"))
                    .setScale(1, RoundingMode.HALF_UP).toPlainString()
                val cm = HealthAndStatSolvers.feetInchesToCm(
                    s.heightFtText.toBigDecimalOrNull() ?: BigDecimal("5"),
                    s.heightInText.toBigDecimalOrNull() ?: BigDecimal("9")
                ).setScale(0, RoundingMode.HALF_UP).toPlainString()
                s.copy(bmiSystem = system, weightKgText = kg, heightCmText = cm)
            }
        }
    }

    fun updateBmiInputs(
        weightKg: String? = null,
        heightCm: String? = null,
        weightLb: String? = null,
        heightFt: String? = null,
        heightIn: String? = null
    ) = _quickStatState.update { s ->
        s.copy(
            weightKgText = weightKg?.let(::cleanDec) ?: s.weightKgText,
            heightCmText = heightCm?.let(::cleanDec) ?: s.heightCmText,
            weightLbText = weightLb?.let(::cleanDec) ?: s.weightLbText,
            heightFtText = heightFt?.filter(Char::isDigit)?.take(2) ?: s.heightFtText,
            heightInText = heightIn?.let(::cleanDec) ?: s.heightInText
        )
    }

    fun updatePaceInputs(
        distanceKm: String? = null,
        hours: String? = null,
        minutes: String? = null,
        seconds: String? = null
    ) = _quickStatState.update { s ->
        s.copy(
            paceDistanceKmText = distanceKm?.let(::cleanDec) ?: s.paceDistanceKmText,
            paceHoursText = hours?.filter(Char::isDigit)?.take(2) ?: s.paceHoursText,
            paceMinutesText = minutes?.filter(Char::isDigit)?.take(3) ?: s.paceMinutesText,
            paceSecondsText = seconds?.filter(Char::isDigit)?.take(2) ?: s.paceSecondsText
        )
    }

    fun updateTipInputs(
        bill: String? = null,
        taxPct: String? = null,
        tipPct: String? = null,
        beforeTax: Boolean? = null,
        people: Int? = null,
        rounding: TipRoundingMode? = null
    ) = _quickStatState.update { s ->
        s.copy(
            tipBillText = bill?.let(::cleanDec) ?: s.tipBillText,
            tipTaxPctText = taxPct?.let(::cleanDec) ?: s.tipTaxPctText,
            tipPctText = tipPct?.let(::cleanDec) ?: s.tipPctText,
            tipBeforeTax = beforeTax ?: s.tipBeforeTax,
            tipPeople = people?.coerceIn(1, 50) ?: s.tipPeople,
            tipRounding = rounding ?: s.tipRounding
        )
    }

    fun updateDiscountInputs(
        price: String? = null,
        d1: String? = null,
        d2: String? = null,
        d3: String? = null,
        tax: String? = null
    ) = _quickStatState.update { s ->
        s.copy(
            discountPriceText = price?.let(::cleanDec) ?: s.discountPriceText,
            discount1Text = d1?.let(::cleanDec) ?: s.discount1Text,
            discount2Text = d2?.let(::cleanDec) ?: s.discount2Text,
            discount3Text = d3?.let(::cleanDec) ?: s.discount3Text,
            discountTaxText = tax?.let(::cleanDec) ?: s.discountTaxText
        )
    }

    private fun cleanDec(raw: String): String {
        val sb = StringBuilder()
        var hasDot = false
        for (c in raw) {
            if (c.isDigit()) sb.append(c)
            else if (c == '.' && !hasDot) {
                hasDot = true
                sb.append(c)
            }
            if (sb.length >= 12) break
        }
        return sb.toString()
    }

    class Factory(private val settingsRepo: SettingsRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            EverydayViewModel(settingsRepo) as T
    }
}
