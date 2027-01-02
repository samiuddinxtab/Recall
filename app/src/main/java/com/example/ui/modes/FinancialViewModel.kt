package com.example.ui.modes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.modes.FinancialRepository
import com.example.data.modes.FinancialScenarioEntity
import com.example.data.modes.TaxPresetEntity
import com.example.domain.modes.CompoundFrequency
import com.example.domain.modes.FinancialSolvers
import com.example.domain.modes.FinancialTool
import com.example.domain.modes.LoanFrequency
import com.example.domain.modes.MarginSolveMode
import com.example.domain.modes.PaymentTiming
import com.example.domain.modes.TaxMode
import com.example.domain.modes.TvmTarget
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.math.RoundingMode

sealed interface FinancialFeedback {
    data class ScenarioSaved(val title: String) : FinancialFeedback
    data class ScenarioDeleted(val entity: FinancialScenarioEntity) : FinancialFeedback
    data class TaxPresetDeleted(val entity: TaxPresetEntity) : FinancialFeedback
    data object AllScenariosCleared : FinancialFeedback
    data object PresetSaved : FinancialFeedback
}

data class FinancialUiState(
    val activeTool: FinancialTool = FinancialTool.LOAN,
    val showAdvanced: Boolean = false,
    // TVM
    val tvmSolveFor: TvmTarget = TvmTarget.PMT,
    val tvmN: String = "360",
    val tvmRate: String = "6.5",
    val tvmPv: String = "250000",
    val tvmPmt: String = "0",
    val tvmFv: String = "0",
    val tvmPy: String = "12",
    val tvmCy: String = "12",
    val tvmTiming: PaymentTiming = PaymentTiming.END,
    val tvmResult: FinancialSolvers.TvmResult = FinancialSolvers.solveTvm(
        FinancialSolvers.TvmInput(
            TvmTarget.PMT, BigDecimal("360"), BigDecimal("6.5"),
            BigDecimal("250000"), BigDecimal.ZERO, BigDecimal.ZERO
        )
    ),
    // Loan
    val loanPrincipal: String = "250000",
    val loanRate: String = "6.5",
    val loanYears: String = "30",
    val loanFrequency: LoanFrequency = LoanFrequency.MONTHLY,
    val loanExtraPayment: String = "0",
    val loanAnnualLump: String = "0",
    val showScheduleExpanded: Boolean = false,
    val loanResult: FinancialSolvers.LoanResult = FinancialSolvers.solveLoan(
        BigDecimal("250000"), BigDecimal("6.5"), BigDecimal("30")
    ),
    // Compound
    val compInitial: String = "10000",
    val compContribution: String = "500",
    val compRate: String = "8",
    val compYears: String = "15",
    val compFrequency: CompoundFrequency = CompoundFrequency.MONTHLY,
    val compAtStart: Boolean = false,
    val compResult: FinancialSolvers.CompoundResult = FinancialSolvers.solveCompound(
        BigDecimal("10000"), BigDecimal("500"), BigDecimal("8"), 15
    ),
    // Margin
    val marginMode: MarginSolveMode = MarginSolveMode.COST_AND_PRICE,
    val marginFirst: String = "60",
    val marginSecond: String = "100",
    val marginResult: FinancialSolvers.MarginResult = FinancialSolvers.solveMargin(
        MarginSolveMode.COST_AND_PRICE, BigDecimal("60"), BigDecimal("100")
    ),
    // Tax / GST
    val taxAmount: String = "1000",
    val taxRate: String = "18",
    val taxMode: TaxMode = TaxMode.EXCLUSIVE,
    val taxSplitEqual: Boolean = true,
    val taxResult: FinancialSolvers.TaxResult = FinancialSolvers.solveTax(
        BigDecimal("1000"), BigDecimal("18"), TaxMode.EXCLUSIVE, true
    ),
    // Room data
    val taxPresets: List<TaxPresetEntity> = emptyList(),
    val savedScenarios: List<FinancialScenarioEntity> = emptyList(),
    val isDbLoaded: Boolean = false
)

class FinancialViewModel(private val repo: FinancialRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(FinancialUiState())
    val uiState: StateFlow<FinancialUiState> = _uiState.asStateFlow()

    private val _feedback = MutableSharedFlow<FinancialFeedback>(extraBufferCapacity = 8)
    val feedback: SharedFlow<FinancialFeedback> = _feedback.asSharedFlow()

    init {
        viewModelScope.launch {
            repo.ensureDefaultTaxPresets()
        }
        viewModelScope.launch {
            repo.observeTaxPresets().collect { presets ->
                _uiState.update { it.copy(taxPresets = presets, isDbLoaded = true) }
            }
        }
        viewModelScope.launch {
            repo.observeScenarios().collect { scenarios ->
                _uiState.update { it.copy(savedScenarios = scenarios, isDbLoaded = true) }
            }
        }
    }

    fun selectTool(tool: FinancialTool) = _uiState.update { it.copy(activeTool = tool) }
    fun toggleAdvanced() = _uiState.update { it.copy(showAdvanced = !it.showAdvanced) }
    fun toggleScheduleExpanded() = _uiState.update { it.copy(showScheduleExpanded = !it.showScheduleExpanded) }

    // TVM updates
    fun updateTvm(
        solveFor: TvmTarget? = null,
        n: String? = null,
        rate: String? = null,
        pv: String? = null,
        pmt: String? = null,
        fv: String? = null,
        py: String? = null,
        cy: String? = null,
        timing: PaymentTiming? = null
    ) {
        _uiState.update { s ->
            val next = s.copy(
                tvmSolveFor = solveFor ?: s.tvmSolveFor,
                tvmN = n?.let(::sanitizeSigned) ?: s.tvmN,
                tvmRate = rate?.let(::sanitizeSigned) ?: s.tvmRate,
                tvmPv = pv?.let(::sanitizeSigned) ?: s.tvmPv,
                tvmPmt = pmt?.let(::sanitizeSigned) ?: s.tvmPmt,
                tvmFv = fv?.let(::sanitizeSigned) ?: s.tvmFv,
                tvmPy = py?.filter { it.isDigit() }?.take(3) ?: s.tvmPy,
                tvmCy = cy?.filter { it.isDigit() }?.take(3) ?: s.tvmCy,
                tvmTiming = timing ?: s.tvmTiming
            )
            val result = FinancialSolvers.solveTvm(
                FinancialSolvers.TvmInput(
                    solveFor = next.tvmSolveFor,
                    n = next.tvmN.toSafeBd(),
                    annualRatePercent = next.tvmRate.toSafeBd(),
                    pv = next.tvmPv.toSafeBd(),
                    pmt = next.tvmPmt.toSafeBd(),
                    fv = next.tvmFv.toSafeBd(),
                    paymentsPerYear = next.tvmPy.toIntOrNull()?.coerceIn(1, 365) ?: 12,
                    compoundingPerYear = next.tvmCy.toIntOrNull()?.coerceIn(1, 365) ?: 12,
                    timing = next.tvmTiming
                )
            )
            next.copy(tvmResult = result)
        }
    }

    // Loan updates
    fun updateLoan(
        principal: String? = null,
        rate: String? = null,
        years: String? = null,
        frequency: LoanFrequency? = null,
        extraPayment: String? = null,
        annualLump: String? = null
    ) {
        _uiState.update { s ->
            val next = s.copy(
                loanPrincipal = principal?.let(::sanitizeUnsigned) ?: s.loanPrincipal,
                loanRate = rate?.let(::sanitizeUnsigned) ?: s.loanRate,
                loanYears = years?.let(::sanitizeUnsigned) ?: s.loanYears,
                loanFrequency = frequency ?: s.loanFrequency,
                loanExtraPayment = extraPayment?.let(::sanitizeUnsigned) ?: s.loanExtraPayment,
                loanAnnualLump = annualLump?.let(::sanitizeUnsigned) ?: s.loanAnnualLump
            )
            val result = FinancialSolvers.solveLoan(
                principal = next.loanPrincipal.toSafeBd(),
                annualRatePercent = next.loanRate.toSafeBd(),
                years = next.loanYears.toSafeBd(),
                frequency = next.loanFrequency,
                extraPerPeriod = next.loanExtraPayment.toSafeBd(),
                annualLumpSum = next.loanAnnualLump.toSafeBd()
            )
            next.copy(loanResult = result)
        }
    }

    // Compound updates
    fun updateCompound(
        initial: String? = null,
        contribution: String? = null,
        rate: String? = null,
        years: String? = null,
        frequency: CompoundFrequency? = null,
        atStart: Boolean? = null
    ) {
        _uiState.update { s ->
            val next = s.copy(
                compInitial = initial?.let(::sanitizeUnsigned) ?: s.compInitial,
                compContribution = contribution?.let(::sanitizeUnsigned) ?: s.compContribution,
                compRate = rate?.let(::sanitizeUnsigned) ?: s.compRate,
                compYears = years?.filter { it.isDigit() }?.take(3) ?: s.compYears,
                compFrequency = frequency ?: s.compFrequency,
                compAtStart = atStart ?: s.compAtStart
            )
            val result = FinancialSolvers.solveCompound(
                initialPrincipal = next.compInitial.toSafeBd(),
                periodicContribution = next.compContribution.toSafeBd(),
                annualRatePercent = next.compRate.toSafeBd(),
                years = next.compYears.toIntOrNull()?.coerceIn(1, 100) ?: 0,
                frequency = next.compFrequency,
                contributeAtStart = next.compAtStart
            )
            next.copy(compResult = result)
        }
    }

    // Margin updates
    fun updateMargin(
        mode: MarginSolveMode? = null,
        first: String? = null,
        second: String? = null
    ) {
        _uiState.update { s ->
            val next = s.copy(
                marginMode = mode ?: s.marginMode,
                marginFirst = first?.let(::sanitizeUnsigned) ?: s.marginFirst,
                marginSecond = second?.let(::sanitizeSigned) ?: s.marginSecond
            )
            val result = FinancialSolvers.solveMargin(
                mode = next.marginMode,
                first = next.marginFirst.toSafeBd(),
                second = next.marginSecond.toSafeBd()
            )
            next.copy(marginResult = result)
        }
    }

    // Tax / GST updates
    fun updateTax(
        amount: String? = null,
        rate: String? = null,
        mode: TaxMode? = null,
        splitEqual: Boolean? = null
    ) {
        _uiState.update { s ->
            val next = s.copy(
                taxAmount = amount?.let(::sanitizeUnsigned) ?: s.taxAmount,
                taxRate = rate?.let(::sanitizeUnsigned) ?: s.taxRate,
                taxMode = mode ?: s.taxMode,
                taxSplitEqual = splitEqual ?: s.taxSplitEqual
            )
            val result = FinancialSolvers.solveTax(
                amount = next.taxAmount.toSafeBd(),
                ratePercent = next.taxRate.toSafeBd(),
                mode = next.taxMode,
                splitEqual = next.taxSplitEqual
            )
            next.copy(taxResult = result)
        }
    }

    fun applyTaxPreset(preset: TaxPresetEntity) {
        updateTax(rate = preset.primaryRatePercent, splitEqual = preset.splitSecondaryEnabled)
    }

    fun saveCustomTaxPreset(name: String, rate: String, splitEqual: Boolean) {
        val cleanRate = sanitizeUnsigned(rate)
        if (cleanRate.toSafeBd() < BigDecimal.ZERO) return
        viewModelScope.launch {
            repo.saveTaxPreset(name, cleanRate.ifBlank { "0" }, splitEqual)
            _feedback.tryEmit(FinancialFeedback.PresetSaved)
        }
    }

    fun deleteTaxPreset(preset: TaxPresetEntity) {
        viewModelScope.launch {
            repo.deleteTaxPreset(preset.id)
            _feedback.tryEmit(FinancialFeedback.TaxPresetDeleted(preset))
        }
    }

    fun restoreTaxPreset(preset: TaxPresetEntity) {
        viewModelScope.launch { repo.restoreTaxPreset(preset) }
    }

    fun saveCurrentScenario(customTitle: String = "") {
        val s = _uiState.value
        val (title, summary, payloadMap) = when (s.activeTool) {
            FinancialTool.TVM -> {
                val valStr = s.tvmResult.value.setScale(2, RoundingMode.HALF_UP).toPlainString()
                Triple(
                    customTitle.ifBlank { "TVM · Solve ${s.tvmSolveFor.name}" },
                    "${s.tvmSolveFor.name} = $valStr (${s.tvmRate}% APR, ${s.tvmN} periods)",
                    mapOf(
                        "solve" to s.tvmSolveFor.name, "n" to s.tvmN, "r" to s.tvmRate,
                        "pv" to s.tvmPv, "pmt" to s.tvmPmt, "fv" to s.tvmFv,
                        "py" to s.tvmPy, "cy" to s.tvmCy, "t" to s.tvmTiming.name
                    )
                )
            }
            FinancialTool.LOAN -> Triple(
                customTitle.ifBlank { "Loan · ${s.loanPrincipal} @ ${s.loanRate}%" },
                "Payment ${s.loanResult.scheduledPayment.toPlainString()} · Interest ${s.loanResult.totalInterest.toPlainString()}",
                mapOf(
                    "p" to s.loanPrincipal, "r" to s.loanRate, "y" to s.loanYears,
                    "f" to s.loanFrequency.name, "ex" to s.loanExtraPayment, "lu" to s.loanAnnualLump
                )
            )
            FinancialTool.COMPOUND -> Triple(
                customTitle.ifBlank { "Compound · ${s.compYears}y @ ${s.compRate}%" },
                "Ending ${s.compResult.endingBalance.toPlainString()} (APY ${s.compResult.apyPercent}%)",
                mapOf(
                    "i" to s.compInitial, "c" to s.compContribution, "r" to s.compRate,
                    "y" to s.compYears, "f" to s.compFrequency.name, "s" to s.compAtStart.toString()
                )
            )
            FinancialTool.MARGIN -> Triple(
                customTitle.ifBlank { "Margin · ${s.marginResult.marginPercent.setScale(1, RoundingMode.HALF_UP)}%" },
                "Cost ${s.marginResult.cost.setScale(2, RoundingMode.HALF_UP)} → Price ${s.marginResult.price.setScale(2, RoundingMode.HALF_UP)}",
                mapOf("m" to s.marginMode.name, "a" to s.marginFirst, "b" to s.marginSecond)
            )
            FinancialTool.TAX -> Triple(
                customTitle.ifBlank { "Tax ${s.taxRate}% (${s.taxMode.name.lowercase().replaceFirstChar { it.uppercase() }})" },
                "Gross ${s.taxResult.grossAmount.toPlainString()} · Tax ${s.taxResult.totalTax.toPlainString()}",
                mapOf(
                    "a" to s.taxAmount, "r" to s.taxRate,
                    "m" to s.taxMode.name, "sp" to s.taxSplitEqual.toString()
                )
            )
        }
        viewModelScope.launch {
            repo.saveScenario(
                toolType = s.activeTool.name,
                title = title,
                summaryLine = summary,
                payloadEncoded = FinancialSolvers.encodePayload(payloadMap)
            )
            _feedback.tryEmit(FinancialFeedback.ScenarioSaved(title))
        }
    }

    fun loadScenario(scenario: FinancialScenarioEntity) {
        val fields = FinancialSolvers.decodePayload(scenario.payloadEncoded)
        val tool = runCatching { FinancialTool.valueOf(scenario.toolType) }.getOrDefault(FinancialTool.LOAN)
        selectTool(tool)
        when (tool) {
            FinancialTool.TVM -> updateTvm(
                solveFor = fields["solve"]?.let { runCatching { TvmTarget.valueOf(it) }.getOrNull() },
                n = fields["n"], rate = fields["r"], pv = fields["pv"],
                pmt = fields["pmt"], fv = fields["fv"], py = fields["py"], cy = fields["cy"],
                timing = fields["t"]?.let { runCatching { PaymentTiming.valueOf(it) }.getOrNull() }
            )
            FinancialTool.LOAN -> updateLoan(
                principal = fields["p"], rate = fields["r"], years = fields["y"],
                frequency = fields["f"]?.let { runCatching { LoanFrequency.valueOf(it) }.getOrNull() },
                extraPayment = fields["ex"], annualLump = fields["lu"]
            )
            FinancialTool.COMPOUND -> updateCompound(
                initial = fields["i"], contribution = fields["c"], rate = fields["r"],
                years = fields["y"],
                frequency = fields["f"]?.let { runCatching { CompoundFrequency.valueOf(it) }.getOrNull() },
                atStart = fields["s"]?.toBooleanStrictOrNull()
            )
            FinancialTool.MARGIN -> updateMargin(
                mode = fields["m"]?.let { runCatching { MarginSolveMode.valueOf(it) }.getOrNull() },
                first = fields["a"], second = fields["b"]
            )
            FinancialTool.TAX -> updateTax(
                amount = fields["a"], rate = fields["r"],
                mode = fields["m"]?.let { runCatching { TaxMode.valueOf(it) }.getOrNull() },
                splitEqual = fields["sp"]?.toBooleanStrictOrNull()
            )
        }
    }

    fun deleteScenario(scenario: FinancialScenarioEntity) {
        viewModelScope.launch {
            repo.deleteScenario(scenario.id)
            _feedback.tryEmit(FinancialFeedback.ScenarioDeleted(scenario))
        }
    }

    fun restoreScenario(scenario: FinancialScenarioEntity) {
        viewModelScope.launch { repo.restoreScenario(scenario) }
    }

    fun clearAllScenarios() {
        viewModelScope.launch {
            repo.clearAllScenarios()
            _feedback.tryEmit(FinancialFeedback.AllScenariosCleared)
        }
    }

    private fun String.toSafeBd(): BigDecimal =
        if (isBlank() || this == "-" || this == ".") BigDecimal.ZERO
        else toBigDecimalOrNull() ?: BigDecimal.ZERO

    private fun sanitizeUnsigned(raw: String): String {
        val sb = StringBuilder()
        var hasDot = false
        for (c in raw) {
            if (c.isDigit()) sb.append(c)
            else if (c == '.' && !hasDot) {
                hasDot = true
                sb.append(c)
            }
            if (sb.length >= 16) break
        }
        return sb.toString()
    }

    private fun sanitizeSigned(raw: String): String {
        val sb = StringBuilder()
        var hasDot = false
        for ((idx, c) in raw.withIndex()) {
            if (c == '-' && idx == 0) sb.append(c)
            else if (c.isDigit()) sb.append(c)
            else if (c == '.' && !hasDot) {
                hasDot = true
                sb.append(c)
            }
            if (sb.length >= 17) break
        }
        return sb.toString()
    }

    class Factory(private val repo: FinancialRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = FinancialViewModel(repo) as T
    }
}
