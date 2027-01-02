package com.example.domain.modes

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.roundToInt

/**
 * Pure-Kotlin offline solvers for adult BMI, Running Pace & Splits,
 * Penny-exact Tip Splitting, and Stackable Percentage Discounts.
 */
object HealthAndStatSolvers {
    val MC: MathContext = MathContext(34, RoundingMode.HALF_UP)
    private val HUNDRED = BigDecimal("100")

    enum class BmiCategory {
        UNDERWEIGHT,
        HEALTHY,
        OVERWEIGHT,
        OBESE
    }

    data class BmiResult(
        val bmi: BigDecimal,
        val category: BmiCategory,
        val healthyMinKg: BigDecimal,
        val healthyMaxKg: BigDecimal,
        val gaugeFraction: Float,
        val valid: Boolean
    )

    data class PaceSplitRow(
        val label: String,
        val distanceKm: BigDecimal,
        val cumulativeSeconds: Long
    )

    data class PaceResult(
        val paceSecPerKm: Double,
        val paceSecPerMile: Double,
        val speedKmh: BigDecimal,
        val speedMph: BigDecimal,
        val splits: List<PaceSplitRow>,
        val valid: Boolean
    )

    data class TipSplitResult(
        val billAmount: BigDecimal,
        val taxAmount: BigDecimal,
        val tipBase: BigDecimal,
        val tipAmount: BigDecimal,
        val grandTotal: BigDecimal,
        val perPersonShares: List<BigDecimal>,
        val displayPerPerson: BigDecimal,
        val roundingSurplus: BigDecimal,
        val reconciledTotal: BigDecimal,
        val valid: Boolean
    )

    data class DiscountResult(
        val originalPrice: BigDecimal,
        val stackableFinalPrice: BigDecimal,
        val stackableSavings: BigDecimal,
        val stackableEffectivePercent: BigDecimal,
        val additiveFinalPrice: BigDecimal,
        val additiveEffectivePercent: BigDecimal,
        val taxAmount: BigDecimal,
        val finalWithTax: BigDecimal,
        val valid: Boolean
    )

    fun solveBmi(weightKg: BigDecimal, heightCm: BigDecimal): BmiResult {
        if (weightKg <= BigDecimal.ZERO || heightCm <= BigDecimal("20") || heightCm > BigDecimal("300")) {
            return BmiResult(BigDecimal.ZERO, BmiCategory.HEALTHY, BigDecimal.ZERO, BigDecimal.ZERO, 0f, false)
        }
        val heightM = heightCm.divide(HUNDRED, MC)
        val heightSq = heightM.multiply(heightM, MC)
        if (heightSq <= BigDecimal.ZERO) {
            return BmiResult(BigDecimal.ZERO, BmiCategory.HEALTHY, BigDecimal.ZERO, BigDecimal.ZERO, 0f, false)
        }
        val bmi = weightKg.divide(heightSq, MC).setScale(1, RoundingMode.HALF_UP)
        val bDouble = bmi.toDouble()
        val category = when {
            bDouble < 18.5 -> BmiCategory.UNDERWEIGHT
            bDouble < 25.0 -> BmiCategory.HEALTHY
            bDouble < 30.0 -> BmiCategory.OVERWEIGHT
            else -> BmiCategory.OBESE
        }
        val minHealthy = BigDecimal("18.5").multiply(heightSq, MC).setScale(1, RoundingMode.HALF_UP)
        val maxHealthy = BigDecimal("24.9").multiply(heightSq, MC).setScale(1, RoundingMode.HALF_UP)
        // Map BMI [14..38] cleanly onto gauge [0..1]
        val gauge = ((bDouble - 14.0) / 24.0).toFloat().coerceIn(0f, 1f)
        return BmiResult(bmi, category, minHealthy, maxHealthy, gauge, true)
    }

    fun feetInchesToCm(feet: BigDecimal, inches: BigDecimal): BigDecimal =
        feet.multiply(BigDecimal("12"), MC).add(inches, MC).multiply(BigDecimal("2.54"), MC)

    fun lbToKg(lb: BigDecimal): BigDecimal = lb.multiply(BigDecimal("0.45359237"), MC)
    fun kgToLb(kg: BigDecimal): BigDecimal = kg.divide(BigDecimal("0.45359237"), MC)

    fun solvePace(distanceKm: BigDecimal, totalSeconds: Long): PaceResult {
        if (distanceKm <= BigDecimal.ZERO || totalSeconds <= 0L) {
            return PaceResult(0.0, 0.0, BigDecimal.ZERO, BigDecimal.ZERO, emptyList(), false)
        }
        val dist = distanceKm.toDouble()
        val secPerKm = totalSeconds.toDouble() / dist
        val secPerMile = secPerKm * 1.609344
        val hours = totalSeconds.toDouble() / 3600.0
        val speedKmh = BigDecimal.valueOf(dist / hours).setScale(2, RoundingMode.HALF_UP)
        val speedMph = BigDecimal.valueOf((dist / 1.609344) / hours).setScale(2, RoundingMode.HALF_UP)

        val checkpoints = listOf(1.0, 5.0, 10.0, 15.0, 21.0975, 30.0, 42.195)
            .filter { it < dist - 0.05 }
        val splits = checkpoints.map { km ->
            val label = when (km) {
                21.0975 -> "Half"
                42.195 -> "Full"
                else -> "${km.toInt()} km"
            }
            PaceSplitRow(label, BigDecimal.valueOf(km), (km * secPerKm).roundToInt().toLong())
        } + PaceSplitRow(
            label = "Finish",
            distanceKm = distanceKm,
            cumulativeSeconds = totalSeconds
        )

        return PaceResult(secPerKm, secPerMile, speedKmh, speedMph, splits, true)
    }

    fun formatDuration(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val h = safe / 3600L
        val m = (safe % 3600L) / 60L
        val s = safe % 60L
        return if (h > 0) {
            "%d:%02d:%02d".format(h, m, s)
        } else {
            "%d:%02d".format(m, s)
        }
    }

    /**
     * Tip & Bill Split with exact remainder-penny distribution so individual shares ALWAYS sum back
     * to the reconciled bill total without losing or inventing pennies.
     */
    fun solveTipSplit(
        billAmount: BigDecimal,
        taxPercent: BigDecimal,
        tipPercent: BigDecimal,
        tipBeforeTax: Boolean,
        people: Int,
        roundingMode: TipRoundingMode = TipRoundingMode.NONE
    ): TipSplitResult {
        if (billAmount <= BigDecimal.ZERO || taxPercent < BigDecimal.ZERO || tipPercent < BigDecimal.ZERO || people <= 0) {
            return TipSplitResult(
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, emptyList(), BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, false
            )
        }
        val bill = billAmount.setScale(2, RoundingMode.HALF_UP)
        val tax = bill.multiply(taxPercent.divide(HUNDRED, MC), MC).setScale(2, RoundingMode.HALF_UP)
        val tipBase = if (tipBeforeTax) bill else bill.add(tax)
        val tip = tipBase.multiply(tipPercent.divide(HUNDRED, MC), MC).setScale(2, RoundingMode.HALF_UP)
        val grandTotal = bill.add(tax).add(tip)

        val countBd = BigDecimal(people)
        val shares: List<BigDecimal>
        val surplus: BigDecimal
        when (roundingMode) {
            TipRoundingMode.NONE -> {
                val totalCents = grandTotal.movePointRight(2).toLong()
                val baseCents = totalCents / people
                val remainder = (totalCents % people).toInt()
                shares = List(people) { idx ->
                    val cents = baseCents + if (idx < remainder) 1 else 0
                    BigDecimal.valueOf(cents, 2)
                }
                surplus = BigDecimal.ZERO
            }
            TipRoundingMode.NEAREST_WHOLE -> {
                val each = grandTotal.divide(countBd, MC).setScale(0, RoundingMode.HALF_UP).setScale(2)
                shares = List(people) { each }
                surplus = each.multiply(countBd).subtract(grandTotal)
            }
            TipRoundingMode.UP_PER_PERSON -> {
                val each = grandTotal.divide(countBd, MC).setScale(0, RoundingMode.CEILING).setScale(2)
                shares = List(people) { each }
                surplus = each.multiply(countBd).subtract(grandTotal)
            }
        }
        val reconciled = shares.fold(BigDecimal.ZERO) { acc, item -> acc.add(item) }
        val displayEach = shares.firstOrNull() ?: BigDecimal.ZERO
        return TipSplitResult(
            billAmount = bill,
            taxAmount = tax,
            tipBase = tipBase,
            tipAmount = tip,
            grandTotal = grandTotal,
            perPersonShares = shares,
            displayPerPerson = displayEach,
            roundingSurplus = surplus,
            reconciledTotal = reconciled,
            valid = true
        )
    }

    /**
     * Compares true sequential (stackable) discounts against naive additive percentages.
     */
    fun solveDiscount(
        originalPrice: BigDecimal,
        discountPercents: List<BigDecimal>,
        taxAfterPercent: BigDecimal = BigDecimal.ZERO
    ): DiscountResult {
        if (originalPrice <= BigDecimal.ZERO) {
            return DiscountResult(
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, false
            )
        }
        val clamped = discountPercents.map { it.coerceIn(BigDecimal.ZERO, HUNDRED) }
        var running = originalPrice
        var additiveSum = BigDecimal.ZERO
        for (pct in clamped) {
            running = running.multiply(BigDecimal.ONE.subtract(pct.divide(HUNDRED, MC), MC), MC)
            additiveSum = additiveSum.add(pct)
        }
        val stackFinal = running.setScale(2, RoundingMode.HALF_UP)
        val stackSavings = originalPrice.setScale(2, RoundingMode.HALF_UP).subtract(stackFinal).max(BigDecimal.ZERO)
        val stackEffPct = if (originalPrice > BigDecimal.ZERO) {
            stackSavings.divide(originalPrice, MC).multiply(HUNDRED, MC).setScale(2, RoundingMode.HALF_UP)
        } else {
            BigDecimal.ZERO
        }
        val addPctClamped = additiveSum.coerceAtMost(HUNDRED)
        val addFinal = originalPrice.multiply(BigDecimal.ONE.subtract(addPctClamped.divide(HUNDRED, MC), MC), MC)
            .setScale(2, RoundingMode.HALF_UP)
        val tax = stackFinal.multiply(taxAfterPercent.max(BigDecimal.ZERO).divide(HUNDRED, MC), MC)
            .setScale(2, RoundingMode.HALF_UP)
        return DiscountResult(
            originalPrice = originalPrice.setScale(2, RoundingMode.HALF_UP),
            stackableFinalPrice = stackFinal,
            stackableSavings = stackSavings,
            stackableEffectivePercent = stackEffPct,
            additiveFinalPrice = addFinal,
            additiveEffectivePercent = addPctClamped.setScale(2, RoundingMode.HALF_UP),
            taxAmount = tax,
            finalWithTax = stackFinal.add(tax),
            valid = true
        )
    }
}
