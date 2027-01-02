package com.example.domain.modes

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.pow

/**
 * Pure-Kotlin BigDecimal financial solvers covering TVM (hybrid Newton-Raphson + bisection),
 * Loan amortization with exact penny reconciliation, Compound Interest, Profit Margins, and Tax/GST.
 */
object FinancialSolvers {
    val MC: MathContext = MathContext(34, RoundingMode.HALF_UP)
    private val ZERO = BigDecimal.ZERO
    private val ONE = BigDecimal.ONE
    private val HUNDRED = BigDecimal("100")
    private const val FIELD_SEP = '\u001F'
    private const val KV_SEP = '\u001E'
    private const val PAYLOAD_VERSION = "v1"

    enum class ErrorCode {
        NONE,
        INVALID_INPUT,
        NO_SIGN_CHANGE,
        NO_CONVERGENCE,
        ZERO_PERIODS,
        NEGATIVE_RATE_OUT_OF_RANGE,
        MARGIN_OUT_OF_RANGE,
        DIVISION_BY_ZERO
    }

    data class TvmInput(
        val solveFor: TvmTarget,
        val n: BigDecimal,
        val annualRatePercent: BigDecimal,
        val pv: BigDecimal,
        val pmt: BigDecimal,
        val fv: BigDecimal,
        val paymentsPerYear: Int = 12,
        val compoundingPerYear: Int = 12,
        val timing: PaymentTiming = PaymentTiming.END
    )

    data class TvmResult(
        val solvedTarget: TvmTarget,
        val value: BigDecimal,
        val periodicRatePercent: BigDecimal,
        val totalPayments: BigDecimal,
        val totalInterest: BigDecimal,
        val error: ErrorCode = ErrorCode.NONE
    )

    data class AmortizationRow(
        val period: Int,
        val payment: BigDecimal,
        val principal: BigDecimal,
        val interest: BigDecimal,
        val extraPayment: BigDecimal,
        val endingBalance: BigDecimal
    )

    data class LoanResult(
        val scheduledPayment: BigDecimal,
        val baseTotalInterest: BigDecimal,
        val totalInterest: BigDecimal,
        val interestSaved: BigDecimal,
        val totalPaid: BigDecimal,
        val totalPeriods: Int,
        val basePeriods: Int,
        val periodsSaved: Int,
        val principalShareFraction: Float,
        val schedule: List<AmortizationRow>,
        val error: ErrorCode = ErrorCode.NONE
    )

    data class CompoundYearPoint(
        val year: Int,
        val principalTotal: BigDecimal,
        val interestTotal: BigDecimal,
        val endingBalance: BigDecimal
    )

    data class CompoundResult(
        val endingBalance: BigDecimal,
        val totalContributions: BigDecimal,
        val totalInterest: BigDecimal,
        val apyPercent: BigDecimal,
        val yearlyPoints: List<CompoundYearPoint>,
        val error: ErrorCode = ErrorCode.NONE
    )

    data class MarginResult(
        val cost: BigDecimal,
        val price: BigDecimal,
        val profit: BigDecimal,
        val marginPercent: BigDecimal,
        val markupPercent: BigDecimal,
        val error: ErrorCode = ErrorCode.NONE
    )

    data class TaxResult(
        val netAmount: BigDecimal,
        val totalTax: BigDecimal,
        val grossAmount: BigDecimal,
        val splitFirst: BigDecimal,
        val splitSecond: BigDecimal,
        val error: ErrorCode = ErrorCode.NONE
    )

    /** Computes effective periodic rate from nominal APR (`annualRatePercent`), `P/Y`, and `C/Y`. */
    fun periodicRate(annualRatePercent: BigDecimal, py: Int, cy: Int): BigDecimal {
        if (py <= 0 || cy <= 0 || annualRatePercent.compareTo(ZERO) == 0) return ZERO
        val rNominal = annualRatePercent.divide(HUNDRED, MC)
        val perCompound = rNominal.divide(BigDecimal(cy), MC)
        if (py == cy) return perCompound
        val base = 1.0 + perCompound.toDouble()
        if (base <= 0.0) return BigDecimal("-1")
        val eff = base.pow(cy.toDouble() / py.toDouble()) - 1.0
        return if (eff.isFinite()) BigDecimal.valueOf(eff) else ZERO
    }

    fun solveTvm(input: TvmInput): TvmResult {
        val py = input.paymentsPerYear.coerceAtLeast(1)
        val cy = input.compoundingPerYear.coerceAtLeast(1)
        val k = if (input.timing == PaymentTiming.BEGIN) 1.0 else 0.0

        fun err(code: ErrorCode) = TvmResult(
            solvedTarget = input.solveFor,
            value = ZERO,
            periodicRatePercent = ZERO,
            totalPayments = ZERO,
            totalInterest = ZERO,
            error = code
        )

        val iDec = periodicRate(input.annualRatePercent, py, cy)
        val i = iDec.toDouble()
        val n = input.n.toDouble()
        val pv = input.pv.toDouble()
        val pmt = input.pmt.toDouble()
        val fv = input.fv.toDouble()

        fun buildOk(target: TvmTarget, solved: Double, usedI: Double, usedN: Double, usedPv: Double, usedPmt: Double, usedFv: Double): TvmResult {
            if (!solved.isFinite()) return err(ErrorCode.NO_CONVERGENCE)
            val valBd = BigDecimal.valueOf(solved).round(MC).stripTrailingZeros()
            val totalPmts = BigDecimal.valueOf(usedPmt * usedN).round(MC)
            val totalInt = BigDecimal.valueOf(usedPv + usedPmt * usedN + usedFv).round(MC).negate()
            return TvmResult(
                solvedTarget = target,
                value = if (valBd.compareTo(ZERO) == 0) ZERO else valBd,
                periodicRatePercent = BigDecimal.valueOf(usedI * 100.0).round(MC),
                totalPayments = totalPmts,
                totalInterest = totalInt,
                error = ErrorCode.NONE
            )
        }

        return when (input.solveFor) {
            TvmTarget.FV -> {
                if (n < 0.0) return err(ErrorCode.INVALID_INPUT)
                val solvedFv = if (abs(i) < 1e-12) {
                    -(pv + pmt * n)
                } else {
                    val g = (1.0 + i).pow(n)
                    -(pv * g + pmt * (1.0 + i * k) * ((g - 1.0) / i))
                }
                buildOk(TvmTarget.FV, solvedFv, i, n, pv, pmt, solvedFv)
            }
            TvmTarget.PV -> {
                if (n < 0.0) return err(ErrorCode.INVALID_INPUT)
                val solvedPv = if (abs(i) < 1e-12) {
                    -(fv + pmt * n)
                } else {
                    val g = (1.0 + i).pow(n)
                    -(fv + pmt * (1.0 + i * k) * ((g - 1.0) / i)) / g
                }
                buildOk(TvmTarget.PV, solvedPv, i, n, solvedPv, pmt, fv)
            }
            TvmTarget.PMT -> {
                if (n <= 0.0) return err(ErrorCode.ZERO_PERIODS)
                val solvedPmt = if (abs(i) < 1e-12) {
                    -(pv + fv) / n
                } else {
                    val g = (1.0 + i).pow(n)
                    val denom = (1.0 + i * k) * ((g - 1.0) / i)
                    if (abs(denom) < 1e-15) return err(ErrorCode.DIVISION_BY_ZERO)
                    -(pv * g + fv) / denom
                }
                buildOk(TvmTarget.PMT, solvedPmt, i, n, pv, solvedPmt, fv)
            }
            TvmTarget.N -> {
                val solvedN = if (abs(i) < 1e-12) {
                    if (abs(pmt) < 1e-12) return err(ErrorCode.DIVISION_BY_ZERO)
                    -(pv + fv) / pmt
                } else {
                    val c = pmt * (1.0 + i * k) / i
                    val num = c - fv
                    val den = c + pv
                    if (den == 0.0 || num / den <= 0.0) return err(ErrorCode.NO_SIGN_CHANGE)
                    ln(num / den) / ln(1.0 + i)
                }
                if (!solvedN.isFinite() || solvedN < 0.0) return err(ErrorCode.NO_SIGN_CHANGE)
                buildOk(TvmTarget.N, solvedN, i, solvedN, pv, pmt, fv)
            }
            TvmTarget.RATE -> {
                if (n <= 0.0) return err(ErrorCode.ZERO_PERIODS)
                // Require at least one positive and one negative cash flow across PV, PMT, FV
                val hasPos = pv > 0.0 || pmt > 0.0 || fv > 0.0
                val hasNeg = pv < 0.0 || pmt < 0.0 || fv < 0.0
                if (!hasPos || !hasNeg) return err(ErrorCode.NO_SIGN_CHANGE)

                fun tvmResidual(rate: Double): Double {
                    if (abs(rate) < 1e-12) return pv + pmt * n + fv
                    val base = 1.0 + rate
                    if (base <= 0.0) return Double.NaN
                    val g = base.pow(n)
                    return pv * g + pmt * (1.0 + rate * k) * ((g - 1.0) / rate) + fv
                }

                // Hybrid Newton-Raphson + bracketed bisection scan for robust convergence
                val solvedPeriodic = solvePeriodicRateHybrid(n, pv, pmt, fv, k, ::tvmResidual)
                    ?: return err(ErrorCode.NO_CONVERGENCE)
                val nominalAnnualPct = if (py == cy) {
                    solvedPeriodic * py * 100.0
                } else {
                    ((1.0 + solvedPeriodic).pow(py.toDouble() / cy.toDouble()) - 1.0) * cy * 100.0
                }
                if (!nominalAnnualPct.isFinite()) return err(ErrorCode.NO_CONVERGENCE)
                buildOk(TvmTarget.RATE, nominalAnnualPct, solvedPeriodic, n, pv, pmt, fv)
            }
        }
    }

    private fun solvePeriodicRateHybrid(
        n: Double,
        pv: Double,
        pmt: Double,
        fv: Double,
        k: Double,
        f: (Double) -> Double
    ): Double? {
        // 1. Check near-zero root first
        if (abs(f(0.0)) < 1e-9) return 0.0

        // 2. Scan logarithmically for a sign-change bracket on (-0.99, 10.0]
        val probes = listOf(
            -0.95, -0.5, -0.2, -0.1, -0.05, -0.02, -0.005, -0.001, -0.0001,
            0.0, 0.0001, 0.001, 0.0025, 0.005, 0.0075, 0.01, 0.02, 0.03,
            0.05, 0.08, 0.12, 0.2, 0.35, 0.5, 1.0, 2.0, 5.0, 10.0
        )
        var lo = Double.NaN
        var hi = Double.NaN
        var fLo = Double.NaN
        var prevX = probes.first()
        var prevF = f(prevX)
        for (idx in 1 until probes.size) {
            val x = probes[idx]
            val fx = f(x)
            if (fx.isFinite() && abs(fx) < 1e-10) return x
            if (prevF.isFinite() && fx.isFinite() && prevF * fx < 0.0) {
                lo = prevX
                hi = x
                fLo = prevF
                break
            }
            prevX = x
            prevF = fx
        }
        if (lo.isNaN()) return null

        // 3. Safeguarded Newton-Bisection inside [lo, hi]
        var x = 0.5 * (lo + hi)
        var fX = f(x)
        val eps = 1e-8
        repeat(120) {
            if (!fX.isFinite() || abs(fX) < 1e-10 || abs(hi - lo) < 1e-12) {
                return if (fX.isFinite()) x else 0.5 * (lo + hi)
            }
            val df = (f(x + eps) - f(x - eps)) / (2.0 * eps)
            val candidate = if (df.isFinite() && abs(df) > 1e-14) x - fX / df else Double.NaN
            val next = if (candidate.isFinite() && candidate > lo && candidate < hi) {
                candidate
            } else {
                0.5 * (lo + hi)
            }
            val nextF = f(next)
            if (nextF.isFinite() && fLo * nextF <= 0.0) {
                hi = next
            } else {
                lo = next
                fLo = nextF
            }
            x = next
            fX = nextF
        }
        return if (abs(fX) < 1e-4) x else null
    }

    /**
     * Generates a penny-exact loan amortization schedule where the final ending balance is always 0.00.
     * Supports extra recurring payments and annual lump-sum prepayments.
     */
    fun solveLoan(
        principal: BigDecimal,
        annualRatePercent: BigDecimal,
        years: BigDecimal,
        frequency: LoanFrequency = LoanFrequency.MONTHLY,
        extraPerPeriod: BigDecimal = ZERO,
        annualLumpSum: BigDecimal = ZERO
    ): LoanResult {
        fun err(code: ErrorCode) = LoanResult(
            scheduledPayment = ZERO,
            baseTotalInterest = ZERO,
            totalInterest = ZERO,
            interestSaved = ZERO,
            totalPaid = ZERO,
            totalPeriods = 0,
            basePeriods = 0,
            periodsSaved = 0,
            principalShareFraction = 1f,
            schedule = emptyList(),
            error = code
        )

        if (principal <= ZERO || years <= ZERO) return err(ErrorCode.INVALID_INPUT)
        if (annualRatePercent < ZERO) return err(ErrorCode.NEGATIVE_RATE_OUT_OF_RANGE)

        val ppy = frequency.paymentsPerYear
        val totalN = years.multiply(BigDecimal(ppy)).setScale(0, RoundingMode.HALF_UP).toInt()
        if (totalN <= 0 || totalN > 1560) return err(ErrorCode.ZERO_PERIODS)

        val safeExtra = extraPerPeriod.max(ZERO)
        val safeLump = annualLumpSum.max(ZERO)
        val periodRate = if (annualRatePercent.compareTo(ZERO) == 0) {
            ZERO
        } else {
            annualRatePercent.divide(HUNDRED, MC).divide(BigDecimal(ppy), MC)
        }

        val scheduledExact = if (periodRate.compareTo(ZERO) == 0) {
            principal.divide(BigDecimal(totalN), MC)
        } else {
            val g = ONE.add(periodRate).pow(totalN, MC)
            principal.multiply(periodRate, MC).multiply(g, MC)
                .divide(g.subtract(ONE, MC), MC)
        }
        val scheduledRounded = scheduledExact.setScale(2, RoundingMode.HALF_UP)

        fun simulate(extra: BigDecimal, lump: BigDecimal): Pair<List<AmortizationRow>, BigDecimal> {
            val rows = ArrayList<AmortizationRow>(totalN)
            var balance = principal.setScale(2, RoundingMode.HALF_UP)
            var sumInterest = ZERO
            var period = 0
            while (balance > ZERO && period < totalN * 2 && period < 1560) {
                period++
                val interest = balance.multiply(periodRate, MC).setScale(2, RoundingMode.HALF_UP)
                val isFinalScheduled = period == totalN && extra.compareTo(ZERO) == 0 && lump.compareTo(ZERO) == 0
                val lumpThisPeriod = if (lump > ZERO && period % ppy == 0) lump else ZERO
                val desiredPrincipal = if (isFinalScheduled) {
                    balance
                } else {
                    scheduledRounded.subtract(interest)
                        .add(extra)
                        .add(lumpThisPeriod)
                        .max(ZERO)
                }
                // Clamp so extra payments never push ending balance below 0.00
                val actualPrincipal = desiredPrincipal.min(balance)
                val actualExtra = (actualPrincipal.subtract(scheduledRounded.subtract(interest).max(ZERO))).max(ZERO)
                val actualPayment = actualPrincipal.add(interest)
                val nextBalance = balance.subtract(actualPrincipal).let {
                    if (it.compareTo(ZERO) == 0) ZERO else it
                }
                sumInterest = sumInterest.add(interest)
                rows.add(
                    AmortizationRow(
                        period = period,
                        payment = actualPayment,
                        principal = actualPrincipal,
                        interest = interest,
                        extraPayment = actualExtra,
                        endingBalance = nextBalance
                    )
                )
                balance = nextBalance
                if (isFinalScheduled) break
            }
            return rows to sumInterest
        }

        val (baseSchedule, baseInterest) = simulate(ZERO, ZERO)
        val (accelSchedule, accelInterest) = if (safeExtra > ZERO || safeLump > ZERO) {
            simulate(safeExtra, safeLump)
        } else {
            baseSchedule to baseInterest
        }

        val totalPaid = principal.setScale(2, RoundingMode.HALF_UP).add(accelInterest)
        val interestSaved = (baseInterest.subtract(accelInterest)).max(ZERO)
        val share = if (totalPaid > ZERO) {
            principal.divide(totalPaid, MC).toFloat().coerceIn(0f, 1f)
        } else {
            1f
        }

        return LoanResult(
            scheduledPayment = scheduledRounded,
            baseTotalInterest = baseInterest,
            totalInterest = accelInterest,
            interestSaved = interestSaved,
            totalPaid = totalPaid,
            totalPeriods = accelSchedule.size,
            basePeriods = baseSchedule.size,
            periodsSaved = (baseSchedule.size - accelSchedule.size).coerceAtLeast(0),
            principalShareFraction = share,
            schedule = accelSchedule,
            error = ErrorCode.NONE
        )
    }

    /** Computes compound growth with periodic contributions and effective APY. */
    fun solveCompound(
        initialPrincipal: BigDecimal,
        periodicContribution: BigDecimal,
        annualRatePercent: BigDecimal,
        years: Int,
        frequency: CompoundFrequency = CompoundFrequency.MONTHLY,
        contributeAtStart: Boolean = false
    ): CompoundResult {
        fun err(code: ErrorCode) = CompoundResult(ZERO, ZERO, ZERO, ZERO, emptyList(), code)
        if (initialPrincipal < ZERO || periodicContribution < ZERO || years <= 0 || years > 100) {
            return err(ErrorCode.INVALID_INPUT)
        }
        if (annualRatePercent < ZERO) return err(ErrorCode.NEGATIVE_RATE_OUT_OF_RANGE)

        val ppy = frequency.periodsPerYear
        val periodRate = if (annualRatePercent.compareTo(ZERO) == 0) {
            ZERO
        } else {
            annualRatePercent.divide(HUNDRED, MC).divide(BigDecimal(ppy), MC)
        }
        val apy = ONE.add(periodRate).pow(ppy, MC).subtract(ONE, MC).multiply(HUNDRED, MC)

        var balance = initialPrincipal
        var contributed = initialPrincipal
        val points = ArrayList<CompoundYearPoint>(years)

        for (year in 1..years) {
            repeat(ppy) {
                if (contributeAtStart) {
                    balance = balance.add(periodicContribution, MC)
                    contributed = contributed.add(periodicContribution, MC)
                }
                balance = balance.multiply(ONE.add(periodRate, MC), MC)
                if (!contributeAtStart) {
                    balance = balance.add(periodicContribution, MC)
                    contributed = contributed.add(periodicContribution, MC)
                }
            }
            val roundedBal = balance.setScale(2, RoundingMode.HALF_UP)
            val roundedContrib = contributed.setScale(2, RoundingMode.HALF_UP)
            points.add(
                CompoundYearPoint(
                    year = year,
                    principalTotal = roundedContrib,
                    interestTotal = roundedBal.subtract(roundedContrib).max(ZERO),
                    endingBalance = roundedBal
                )
            )
        }

        val finalBal = balance.setScale(2, RoundingMode.HALF_UP)
        val finalContrib = contributed.setScale(2, RoundingMode.HALF_UP)
        return CompoundResult(
            endingBalance = finalBal,
            totalContributions = finalContrib,
            totalInterest = finalBal.subtract(finalContrib).max(ZERO),
            apyPercent = apy.setScale(2, RoundingMode.HALF_UP),
            yearlyPoints = points,
            error = ErrorCode.NONE
        )
    }

    /** Bidirectional profit margin & markup solver with strict division-by-zero and >=100% margin guards. */
    fun solveMargin(
        mode: MarginSolveMode,
        first: BigDecimal,
        second: BigDecimal
    ): MarginResult {
        fun err(code: ErrorCode) = MarginResult(ZERO, ZERO, ZERO, ZERO, ZERO, code)
        if (first <= ZERO) return err(ErrorCode.INVALID_INPUT)

        return when (mode) {
            MarginSolveMode.COST_AND_PRICE -> {
                if (second <= ZERO) return err(ErrorCode.DIVISION_BY_ZERO)
                val profit = second.subtract(first, MC)
                val margin = profit.divide(second, MC).multiply(HUNDRED, MC)
                val markup = profit.divide(first, MC).multiply(HUNDRED, MC)
                MarginResult(first, second, profit, margin, markup)
            }
            MarginSolveMode.COST_AND_MARGIN -> {
                if (second >= HUNDRED || second < BigDecimal("-1000")) return err(ErrorCode.MARGIN_OUT_OF_RANGE)
                val denom = ONE.subtract(second.divide(HUNDRED, MC), MC)
                if (denom.compareTo(ZERO) == 0) return err(ErrorCode.MARGIN_OUT_OF_RANGE)
                val price = first.divide(denom, MC)
                val profit = price.subtract(first, MC)
                val markup = profit.divide(first, MC).multiply(HUNDRED, MC)
                MarginResult(first, price, profit, second, markup)
            }
            MarginSolveMode.COST_AND_MARKUP -> {
                val price = first.multiply(ONE.add(second.divide(HUNDRED, MC), MC), MC)
                if (price <= ZERO) return err(ErrorCode.INVALID_INPUT)
                val profit = price.subtract(first, MC)
                val margin = profit.divide(price, MC).multiply(HUNDRED, MC)
                MarginResult(first, price, profit, margin, second)
            }
            MarginSolveMode.PRICE_AND_MARGIN -> {
                if (second >= HUNDRED || second < BigDecimal("-1000")) return err(ErrorCode.MARGIN_OUT_OF_RANGE)
                val cost = first.multiply(ONE.subtract(second.divide(HUNDRED, MC), MC), MC)
                if (cost <= ZERO) return err(ErrorCode.DIVISION_BY_ZERO)
                val profit = first.subtract(cost, MC)
                val markup = profit.divide(cost, MC).multiply(HUNDRED, MC)
                MarginResult(cost, first, profit, second, markup)
            }
        }
    }

    /** Inclusive / Exclusive tax & GST solver with penny-exact CGST + SGST split. */
    fun solveTax(
        amount: BigDecimal,
        ratePercent: BigDecimal,
        mode: TaxMode,
        splitEqual: Boolean
    ): TaxResult {
        fun err(code: ErrorCode) = TaxResult(ZERO, ZERO, ZERO, ZERO, ZERO, code)
        if (amount < ZERO || ratePercent < ZERO) return err(ErrorCode.INVALID_INPUT)
        val rate = ratePercent.divide(HUNDRED, MC)
        val (net, tax, gross) = when (mode) {
            TaxMode.EXCLUSIVE -> {
                val n = amount.setScale(2, RoundingMode.HALF_UP)
                val t = amount.multiply(rate, MC).setScale(2, RoundingMode.HALF_UP)
                Triple(n, t, n.add(t))
            }
            TaxMode.INCLUSIVE -> {
                val g = amount.setScale(2, RoundingMode.HALF_UP)
                val n = amount.divide(ONE.add(rate, MC), MC).setScale(2, RoundingMode.HALF_UP)
                Triple(n, g.subtract(n), g)
            }
        }
        val (splitA, splitB) = if (splitEqual) {
            val half = tax.divide(BigDecimal("2"), 2, RoundingMode.HALF_DOWN)
            half to tax.subtract(half)
        } else {
            tax to ZERO
        }
        return TaxResult(net, tax, gross, splitA, splitB, ErrorCode.NONE)
    }

    /** Zero-dependency deterministic codec for storing saved Financial scenario inputs in Room. */
    fun encodePayload(fields: Map<String, String>): String {
        val sb = StringBuilder(PAYLOAD_VERSION)
        for ((k, v) in fields) {
            val safeK = k.replace(FIELD_SEP, ' ').replace(KV_SEP, ' ')
            val safeV = v.replace(FIELD_SEP, ' ').replace(KV_SEP, ' ')
            sb.append(FIELD_SEP).append(safeK).append(KV_SEP).append(safeV)
        }
        return sb.toString()
    }

    fun decodePayload(raw: String): Map<String, String> {
        if (raw.isBlank()) return emptyMap()
        val parts = raw.split(FIELD_SEP)
        if (parts.isEmpty() || parts.first() != PAYLOAD_VERSION) return emptyMap()
        val result = LinkedHashMap<String, String>()
        for (i in 1 until parts.size) {
            val sepIdx = parts[i].indexOf(KV_SEP)
            if (sepIdx > 0) {
                result[parts[i].substring(0, sepIdx)] = parts[i].substring(sepIdx + 1)
            }
        }
        return result
    }
}
