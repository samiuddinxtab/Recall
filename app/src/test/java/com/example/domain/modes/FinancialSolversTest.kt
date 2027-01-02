package com.example.domain.modes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.math.RoundingMode

class FinancialSolversTest {

    @Test
    fun tvm_solvePmt_matchesStandardMortgage() {
        val result = FinancialSolvers.solveTvm(
            FinancialSolvers.TvmInput(
                solveFor = TvmTarget.PMT,
                n = BigDecimal("360"),
                annualRatePercent = BigDecimal("6.5"),
                pv = BigDecimal("250000"),
                pmt = BigDecimal.ZERO,
                fv = BigDecimal.ZERO
            )
        )
        assertEquals(FinancialSolvers.ErrorCode.NONE, result.error)
        assertEquals(BigDecimal("-1580.17"), result.value.setScale(2, RoundingMode.HALF_UP))
    }

    @Test
    fun tvm_solveRateHybrid_recoversNominalAprAndHandlesNoSignChange() {
        val solved = FinancialSolvers.solveTvm(
            FinancialSolvers.TvmInput(
                solveFor = TvmTarget.RATE,
                n = BigDecimal("360"),
                annualRatePercent = BigDecimal.ZERO,
                pv = BigDecimal("250000"),
                pmt = BigDecimal("-1580.17"),
                fv = BigDecimal.ZERO
            )
        )
        assertEquals(FinancialSolvers.ErrorCode.NONE, solved.error)
        assertEquals(6.5, solved.value.toDouble(), 0.02)

        val bad = FinancialSolvers.solveTvm(
            FinancialSolvers.TvmInput(
                solveFor = TvmTarget.RATE,
                n = BigDecimal("12"),
                annualRatePercent = BigDecimal.ZERO,
                pv = BigDecimal("1000"),
                pmt = BigDecimal("100"),
                fv = BigDecimal("500")
            )
        )
        assertEquals(FinancialSolvers.ErrorCode.NO_SIGN_CHANGE, bad.error)
    }

    @Test
    fun tvm_beginVsEnd_andDifferentPyCy() {
        val end = FinancialSolvers.solveTvm(
            FinancialSolvers.TvmInput(
                TvmTarget.FV, BigDecimal("12"), BigDecimal("6"),
                BigDecimal.ZERO, BigDecimal("-100"), BigDecimal.ZERO,
                paymentsPerYear = 12, compoundingPerYear = 2, timing = PaymentTiming.END
            )
        )
        val bgn = FinancialSolvers.solveTvm(
            FinancialSolvers.TvmInput(
                TvmTarget.FV, BigDecimal("12"), BigDecimal("6"),
                BigDecimal.ZERO, BigDecimal("-100"), BigDecimal.ZERO,
                paymentsPerYear = 12, compoundingPerYear = 2, timing = PaymentTiming.BEGIN
            )
        )
        assertEquals(FinancialSolvers.ErrorCode.NONE, end.error)
        assertEquals(FinancialSolvers.ErrorCode.NONE, bgn.error)
        assertTrue(bgn.value > end.value)
    }

    @Test
    fun loan_finalBalanceAlwaysExactZero_andExtraPaymentClamps() {
        val standard = FinancialSolvers.solveLoan(
            principal = BigDecimal("250000"),
            annualRatePercent = BigDecimal("6.5"),
            years = BigDecimal("30")
        )
        assertEquals(FinancialSolvers.ErrorCode.NONE, standard.error)
        assertEquals(0, standard.schedule.last().endingBalance.compareTo(BigDecimal.ZERO))
        assertEquals(360, standard.totalPeriods)

        val zeroApr = FinancialSolvers.solveLoan(
            principal = BigDecimal("1000"),
            annualRatePercent = BigDecimal.ZERO,
            years = BigDecimal("1")
        )
        assertEquals(0, zeroApr.totalInterest.compareTo(BigDecimal.ZERO))
        assertEquals(0, zeroApr.schedule.last().endingBalance.compareTo(BigDecimal.ZERO))

        val hugeExtra = FinancialSolvers.solveLoan(
            principal = BigDecimal("5000"),
            annualRatePercent = BigDecimal("5"),
            years = BigDecimal("3"),
            extraPerPeriod = BigDecimal("10000")
        )
        assertEquals(1, hugeExtra.totalPeriods)
        assertEquals(0, hugeExtra.schedule.last().endingBalance.compareTo(BigDecimal.ZERO))
        assertTrue(hugeExtra.interestSaved > BigDecimal.ZERO)
    }

    @Test
    fun compound_computesApyAndYearlyPoints() {
        val res = FinancialSolvers.solveCompound(
            initialPrincipal = BigDecimal("10000"),
            periodicContribution = BigDecimal.ZERO,
            annualRatePercent = BigDecimal("12"),
            years = 1,
            frequency = CompoundFrequency.MONTHLY
        )
        assertEquals(FinancialSolvers.ErrorCode.NONE, res.error)
        assertEquals(BigDecimal("12.68"), res.apyPercent)
        assertEquals(1, res.yearlyPoints.size)
        assertEquals(BigDecimal("11268.25"), res.endingBalance)
    }

    @Test
    fun margin_guards100PercentAndSolvesBidirectionally() {
        val err = FinancialSolvers.solveMargin(MarginSolveMode.COST_AND_MARGIN, BigDecimal("50"), BigDecimal("100"))
        assertEquals(FinancialSolvers.ErrorCode.MARGIN_OUT_OF_RANGE, err.error)

        val ok = FinancialSolvers.solveMargin(MarginSolveMode.COST_AND_PRICE, BigDecimal("60"), BigDecimal("100"))
        assertEquals(0, ok.profit.compareTo(BigDecimal("40")))
        assertEquals(0, ok.marginPercent.compareTo(BigDecimal("40")))
        assertEquals(BigDecimal("66.67"), ok.markupPercent.setScale(2, RoundingMode.HALF_UP))
    }

    @Test
    fun tax_oddPennySplitReconcilesExactly() {
        val exclusive = FinancialSolvers.solveTax(
            amount = BigDecimal("100.05"),
            ratePercent = BigDecimal("5"),
            mode = TaxMode.EXCLUSIVE,
            splitEqual = true
        )
        assertEquals(0, exclusive.splitFirst.add(exclusive.splitSecond).compareTo(exclusive.totalTax))
        assertEquals(0, exclusive.netAmount.add(exclusive.totalTax).compareTo(exclusive.grossAmount))

        val inclusive = FinancialSolvers.solveTax(
            amount = BigDecimal("118"),
            ratePercent = BigDecimal("18"),
            mode = TaxMode.INCLUSIVE,
            splitEqual = true
        )
        assertEquals(BigDecimal("100.00"), inclusive.netAmount)
        assertEquals(BigDecimal("18.00"), inclusive.totalTax)
    }

    @Test
    fun payloadCodec_roundTrips() {
        val original = linkedMapOf("p" to "250000", "r" to "6.5", "y" to "30", "f" to "MONTHLY")
        val decoded = FinancialSolvers.decodePayload(FinancialSolvers.encodePayload(original))
        assertEquals(original, decoded)
    }
}
