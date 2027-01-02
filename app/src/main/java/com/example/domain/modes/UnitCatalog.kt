package com.example.domain.modes

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * Pure-Kotlin unit conversion catalog supporting linear ratios, affine temperature conversions,
 * explicit SI vs IEC binary data storage, and regional US/Metric/Imperial cooking units.
 */
object UnitCatalog {
    val MC: MathContext = MathContext(34, RoundingMode.HALF_UP)

    data class UnitDef(
        val id: String,
        val symbol: String,
        val label: String,
        val category: UnitCategory,
        val factorToBase: BigDecimal,
        val tag: String? = null
    )

    data class ConversionResult(
        val value: BigDecimal,
        val belowAbsoluteZero: Boolean = false
    )

    val lengthUnits: List<UnitDef> = listOf(
        UnitDef("mm", "mm", "Millimeter", UnitCategory.LENGTH, BigDecimal("0.001")),
        UnitDef("cm", "cm", "Centimeter", UnitCategory.LENGTH, BigDecimal("0.01")),
        UnitDef("m", "m", "Meter", UnitCategory.LENGTH, BigDecimal.ONE),
        UnitDef("km", "km", "Kilometer", UnitCategory.LENGTH, BigDecimal("1000")),
        UnitDef("in", "in", "Inch", UnitCategory.LENGTH, BigDecimal("0.0254")),
        UnitDef("ft", "ft", "Foot", UnitCategory.LENGTH, BigDecimal("0.3048")),
        UnitDef("yd", "yd", "Yard", UnitCategory.LENGTH, BigDecimal("0.9144")),
        UnitDef("mi", "mi", "Mile", UnitCategory.LENGTH, BigDecimal("1609.344"))
    )

    val weightUnits: List<UnitDef> = listOf(
        UnitDef("mg", "mg", "Milligram", UnitCategory.WEIGHT, BigDecimal("0.000001")),
        UnitDef("g", "g", "Gram", UnitCategory.WEIGHT, BigDecimal("0.001")),
        UnitDef("kg", "kg", "Kilogram", UnitCategory.WEIGHT, BigDecimal.ONE),
        UnitDef("t", "t", "Metric ton", UnitCategory.WEIGHT, BigDecimal("1000")),
        UnitDef("oz", "oz", "Ounce", UnitCategory.WEIGHT, BigDecimal("0.028349523125")),
        UnitDef("lb", "lb", "Pound", UnitCategory.WEIGHT, BigDecimal("0.45359237")),
        UnitDef("st", "st", "Stone", UnitCategory.WEIGHT, BigDecimal("6.35029318"))
    )

    val temperatureUnits: List<UnitDef> = listOf(
        UnitDef("c", "°C", "Celsius", UnitCategory.TEMPERATURE, BigDecimal.ONE),
        UnitDef("f", "°F", "Fahrenheit", UnitCategory.TEMPERATURE, BigDecimal.ONE),
        UnitDef("k", "K", "Kelvin", UnitCategory.TEMPERATURE, BigDecimal.ONE)
    )

    val dataSiUnits: List<UnitDef> = listOf(
        UnitDef("bit", "b", "Bit", UnitCategory.DATA_STORAGE, BigDecimal("0.125"), "SI"),
        UnitDef("byte", "B", "Byte", UnitCategory.DATA_STORAGE, BigDecimal.ONE, "SI"),
        UnitDef("kb", "KB", "Kilobyte (1000 B)", UnitCategory.DATA_STORAGE, BigDecimal("1000"), "SI"),
        UnitDef("mb", "MB", "Megabyte", UnitCategory.DATA_STORAGE, BigDecimal("1000000"), "SI"),
        UnitDef("gb", "GB", "Gigabyte", UnitCategory.DATA_STORAGE, BigDecimal("1000000000"), "SI"),
        UnitDef("tb", "TB", "Terabyte", UnitCategory.DATA_STORAGE, BigDecimal("1000000000000"), "SI"),
        UnitDef("pb", "PB", "Petabyte", UnitCategory.DATA_STORAGE, BigDecimal("1000000000000000"), "SI")
    )

    val dataIecUnits: List<UnitDef> = listOf(
        UnitDef("bit", "b", "Bit", UnitCategory.DATA_STORAGE, BigDecimal("0.125"), "IEC"),
        UnitDef("byte", "B", "Byte", UnitCategory.DATA_STORAGE, BigDecimal.ONE, "IEC"),
        UnitDef("kib", "KiB", "Kibibyte (1024 B)", UnitCategory.DATA_STORAGE, BigDecimal("1024"), "IEC"),
        UnitDef("mib", "MiB", "Mebibyte", UnitCategory.DATA_STORAGE, BigDecimal("1048576"), "IEC"),
        UnitDef("gib", "GiB", "Gibibyte", UnitCategory.DATA_STORAGE, BigDecimal("1073741824"), "IEC"),
        UnitDef("tib", "TiB", "Tebibyte", UnitCategory.DATA_STORAGE, BigDecimal("1099511627776"), "IEC"),
        UnitDef("pib", "PiB", "Pebibyte", UnitCategory.DATA_STORAGE, BigDecimal("1125899906842624"), "IEC")
    )

    private val commonVolumeUnits: List<UnitDef> = listOf(
        UnitDef("ml", "mL", "Milliliter", UnitCategory.COOKING, BigDecimal.ONE),
        UnitDef("l", "L", "Liter", UnitCategory.COOKING, BigDecimal("1000"))
    )

    val cookingUsUnits: List<UnitDef> = commonVolumeUnits + listOf(
        UnitDef("tsp_us", "tsp", "US teaspoon (4.93 mL)", UnitCategory.COOKING, BigDecimal("4.92892159375"), "US"),
        UnitDef("tbsp_us", "tbsp", "US tablespoon (14.79 mL)", UnitCategory.COOKING, BigDecimal("14.78676478125"), "US"),
        UnitDef("floz_us", "fl oz", "US fluid ounce (29.57 mL)", UnitCategory.COOKING, BigDecimal("29.5735295625"), "US"),
        UnitDef("cup_us", "cup", "US cup (236.59 mL)", UnitCategory.COOKING, BigDecimal("236.5882365"), "US"),
        UnitDef("pt_us", "pt", "US pint (473.18 mL)", UnitCategory.COOKING, BigDecimal("473.176473"), "US"),
        UnitDef("qt_us", "qt", "US quart (946.35 mL)", UnitCategory.COOKING, BigDecimal("946.352946"), "US"),
        UnitDef("gal_us", "gal", "US gallon (3.79 L)", UnitCategory.COOKING, BigDecimal("3785.411784"), "US")
    )

    val cookingMetricUnits: List<UnitDef> = commonVolumeUnits + listOf(
        UnitDef("tsp_m", "tsp", "Metric teaspoon (5 mL)", UnitCategory.COOKING, BigDecimal("5"), "Metric"),
        UnitDef("tbsp_m", "tbsp", "Metric tablespoon (15 mL)", UnitCategory.COOKING, BigDecimal("15"), "Metric"),
        UnitDef("cup_m", "cup", "Metric cup (250 mL)", UnitCategory.COOKING, BigDecimal("250"), "Metric")
    )

    val cookingImperialUnits: List<UnitDef> = commonVolumeUnits + listOf(
        UnitDef("tsp_imp", "tsp", "Imperial tsp (5.92 mL)", UnitCategory.COOKING, BigDecimal("5.919388020833333"), "UK"),
        UnitDef("tbsp_imp", "tbsp", "Imperial tbsp (17.76 mL)", UnitCategory.COOKING, BigDecimal("17.7581640625"), "UK"),
        UnitDef("floz_imp", "fl oz", "Imperial fl oz (28.41 mL)", UnitCategory.COOKING, BigDecimal("28.4130625"), "UK"),
        UnitDef("cup_imp", "cup", "Imperial cup (284.13 mL)", UnitCategory.COOKING, BigDecimal("284.130625"), "UK"),
        UnitDef("pt_imp", "pt", "Imperial pint (568.26 mL)", UnitCategory.COOKING, BigDecimal("568.26125"), "UK"),
        UnitDef("gal_imp", "gal", "Imperial gallon (4.55 L)", UnitCategory.COOKING, BigDecimal("4546.09"), "UK")
    )

    fun unitsFor(
        category: UnitCategory,
        cookingStandard: CookingStandard = CookingStandard.METRIC,
        dataStandard: DataStandard = DataStandard.SI_DECIMAL
    ): List<UnitDef> = when (category) {
        UnitCategory.LENGTH -> lengthUnits
        UnitCategory.WEIGHT -> weightUnits
        UnitCategory.TEMPERATURE -> temperatureUnits
        UnitCategory.DATA_STORAGE -> if (dataStandard == DataStandard.IEC_BINARY) dataIecUnits else dataSiUnits
        UnitCategory.COOKING -> when (cookingStandard) {
            CookingStandard.US -> cookingUsUnits
            CookingStandard.METRIC -> cookingMetricUnits
            CookingStandard.IMPERIAL -> cookingImperialUnits
        }
        UnitCategory.CURRENCY -> emptyList()
    }

    private val ABS_ZERO_K = BigDecimal.ZERO
    private val KELVIN_OFFSET = BigDecimal("273.15")
    private val NINE = BigDecimal("9")
    private val FIVE = BigDecimal("5")
    private val THIRTY_TWO = BigDecimal("32")

    fun convert(value: BigDecimal, from: UnitDef, to: UnitDef): ConversionResult {
        if (from.category == UnitCategory.TEMPERATURE) {
            val kelvin = when (from.id) {
                "c" -> value.add(KELVIN_OFFSET, MC)
                "f" -> value.subtract(THIRTY_TWO, MC).multiply(FIVE, MC).divide(NINE, MC).add(KELVIN_OFFSET, MC)
                else -> value
            }
            val belowZero = kelvin < ABS_ZERO_K
            val out = when (to.id) {
                "c" -> kelvin.subtract(KELVIN_OFFSET, MC)
                "f" -> kelvin.subtract(KELVIN_OFFSET, MC).multiply(NINE, MC).divide(FIVE, MC).add(THIRTY_TWO, MC)
                else -> kelvin
            }
            return ConversionResult(cleanZero(out), belowAbsoluteZero = belowZero)
        }
        if (from.id == to.id) return ConversionResult(cleanZero(value))
        val base = value.multiply(from.factorToBase, MC)
        val out = base.divide(to.factorToBase, MC)
        return ConversionResult(cleanZero(out))
    }

    fun convertAll(
        value: BigDecimal,
        from: UnitDef,
        units: List<UnitDef>
    ): List<Pair<UnitDef, ConversionResult>> = units.map { target ->
        target to convert(value, from, target)
    }

    fun formatValue(value: BigDecimal, maxDecimals: Int = 6): String {
        val absVal = value.abs()
        return if (absVal > BigDecimal.ZERO && (absVal >= BigDecimal("1e12") || absVal < BigDecimal("0.000001"))) {
            value.round(MathContext(6, RoundingMode.HALF_UP)).stripTrailingZeros().toString()
        } else {
            val scaled = value.setScale(maxDecimals, RoundingMode.HALF_UP).stripTrailingZeros()
            if (scaled.compareTo(BigDecimal.ZERO) == 0) "0" else scaled.toPlainString()
        }
    }

    private fun cleanZero(v: BigDecimal): BigDecimal =
        if (v.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO else v.stripTrailingZeros()
}
