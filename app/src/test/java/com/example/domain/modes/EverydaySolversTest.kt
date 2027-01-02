package com.example.domain.modes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class EverydaySolversTest {

    @Test
    fun temperature_affineMinus40AndAbsoluteZeroWarning() {
        val c = UnitCatalog.temperatureUnits.first { it.id == "c" }
        val f = UnitCatalog.temperatureUnits.first { it.id == "f" }
        val k = UnitCatalog.temperatureUnits.first { it.id == "k" }

        val minus40 = UnitCatalog.convert(BigDecimal("-40"), c, f)
        assertEquals(BigDecimal("-40"), minus40.value.setScale(0, RoundingMode.HALF_UP))
        assertFalse(minus40.belowAbsoluteZero)

        val tooCold = UnitCatalog.convert(BigDecimal("-300"), c, k)
        assertTrue(tooCold.belowAbsoluteZero)
    }

    @Test
    fun cookingAndDataStorage_distinguishStandards() {
        val ml = UnitCatalog.cookingUsUnits.first { it.id == "ml" }
        val usCup = UnitCatalog.cookingUsUnits.first { it.id == "cup_us" }
        val metricCup = UnitCatalog.cookingMetricUnits.first { it.id == "cup_m" }
        val impCup = UnitCatalog.cookingImperialUnits.first { it.id == "cup_imp" }

        assertEquals(BigDecimal("236.59"), UnitCatalog.convert(BigDecimal.ONE, usCup, ml).value.setScale(2, RoundingMode.HALF_UP))
        assertEquals(BigDecimal("250.00"), UnitCatalog.convert(BigDecimal.ONE, metricCup, ml).value.setScale(2, RoundingMode.HALF_UP))
        assertEquals(BigDecimal("284.13"), UnitCatalog.convert(BigDecimal.ONE, impCup, ml).value.setScale(2, RoundingMode.HALF_UP))

        val kbSi = UnitCatalog.dataSiUnits.first { it.id == "kb" }
        val bSi = UnitCatalog.dataSiUnits.first { it.id == "byte" }
        val kibIec = UnitCatalog.dataIecUnits.first { it.id == "kib" }
        val bIec = UnitCatalog.dataIecUnits.first { it.id == "byte" }

        assertEquals(0, UnitCatalog.convert(BigDecimal.ONE, kbSi, bSi).value.compareTo(BigDecimal("1000")))
        assertEquals(0, UnitCatalog.convert(BigDecimal.ONE, kibIec, bIec).value.compareTo(BigDecimal("1024")))
    }

    @Test
    fun currency_crossRateInverseAndQuickPaste() {
        val converted = CurrencyEngine.convert(BigDecimal("100"), BigDecimal("0.925"), BigDecimal("84.45"))
        assertTrue(converted > BigDecimal("9000"))

        val inv = CurrencyEngine.inverseRate(BigDecimal("80"))
        assertEquals(0, inv.compareTo(BigDecimal("0.0125")))

        val parsed = CurrencyEngine.parseQuickPasteRates(
            """
            1 USD = 84.20 INR
            EUR: 0.91
            JPY 151.5
            ₹84.99
            not a valid line
            """.trimIndent()
        )
        assertEquals(3, parsed.parsed.size) // INR overwritten by ₹84.99
        assertEquals(1, parsed.ignoredCount)
        assertEquals(0, parsed.parsed.first { it.code == "INR" }.rateFromUsd.compareTo(BigDecimal("84.99")))
    }

    @Test
    fun dateTime_leapYearMonthEndDstAndWeekends() {
        val jan31 = LocalDate.of(2024, 1, 31)
        assertEquals(LocalDate.of(2024, 2, 29), DateTimeSolvers.addOrSubtract(jan31, 1, DateAddUnit.MONTHS, false))
        val jan31NonLeap = LocalDate.of(2025, 1, 31)
        assertEquals(LocalDate.of(2025, 2, 28), DateTimeSolvers.addOrSubtract(jan31NonLeap, 1, DateAddUnit.MONTHS, false))

        // DST spring-forward in America/New_York on 2026-03-08 is a 23-hour day
        val ny = ZoneId.of("America/New_York")
        val s = LocalDateTime.of(2026, 3, 8, 0, 0).atZone(ny)
        val e = LocalDateTime.of(2026, 3, 9, 0, 0).atZone(ny)
        assertEquals(23.0, DateTimeSolvers.exactHoursBetween(s, e), 0.001)

        // Friday–Saturday weekend pattern counts Sunday as a business day
        val thu = LocalDate.of(2026, 1, 1) // Thursday
        val friSat = DateTimeSolvers.addOrSubtract(thu, 2, DateAddUnit.BUSINESS_DAYS, false, WeekendPattern.FRI_SAT)
        assertEquals(LocalDate.of(2026, 1, 5), friSat) // Sun (1) -> Mon (2)
    }

    @Test
    fun healthAndStats_tipSumIntegrityAndStackableDiscount() {
        val tip = HealthAndStatSolvers.solveTipSplit(
            billAmount = BigDecimal("100.00"),
            taxPercent = BigDecimal.ZERO,
            tipPercent = BigDecimal.ZERO,
            tipBeforeTax = true,
            people = 3,
            roundingMode = TipRoundingMode.NONE
        )
        assertTrue(tip.valid)
        assertEquals(0, tip.reconciledTotal.compareTo(BigDecimal("100.00")))
        assertEquals(3, tip.perPersonShares.size)

        val disc = HealthAndStatSolvers.solveDiscount(
            originalPrice = BigDecimal("100"),
            discountPercents = listOf(BigDecimal("20"), BigDecimal("10"))
        )
        assertEquals(BigDecimal("72.00"), disc.stackableFinalPrice)
        assertEquals(BigDecimal("28.00"), disc.stackableEffectivePercent)
        assertEquals(BigDecimal("30.00"), disc.additiveEffectivePercent)

        val bmi = HealthAndStatSolvers.solveBmi(BigDecimal("70"), BigDecimal("175"))
        assertTrue(bmi.valid)
        assertEquals(HealthAndStatSolvers.BmiCategory.HEALTHY, bmi.category)
        assertEquals(BigDecimal("22.9"), bmi.bmi)
    }
}
