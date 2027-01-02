package com.example.domain.modes

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/**
 * Strictly offline currency metadata, USD-pivot BigDecimal cross-rate triangulation,
 * inverse rate helpers, and clipboard Quick-Paste rate importer.
 */
object CurrencyEngine {
    val MC: MathContext = MathContext(34, RoundingMode.HALF_UP)
    const val BASELINE_DATE = "2026-12-01"

    data class CurrencyInfo(
        val code: String,
        val name: String,
        val symbol: String,
        val minorUnits: Int,
        val baselineRateFromUsd: String
    )

    data class ParsedRate(
        val code: String,
        val rateFromUsd: BigDecimal,
        val rawLine: String
    )

    data class PasteParseResult(
        val parsed: List<ParsedRate>,
        val ignoredCount: Int
    )

    val supportedCurrencies: List<CurrencyInfo> = listOf(
        CurrencyInfo("USD", "US Dollar", "$", 2, "1"),
        CurrencyInfo("EUR", "Euro", "€", 2, "0.925"),
        CurrencyInfo("GBP", "British Pound", "£", 2, "0.788"),
        CurrencyInfo("INR", "Indian Rupee", "₹", 2, "84.45"),
        CurrencyInfo("JPY", "Japanese Yen", "¥", 0, "152.30"),
        CurrencyInfo("CNY", "Chinese Yuan", "¥", 2, "7.24"),
        CurrencyInfo("AUD", "Australian Dollar", "A$", 2, "1.53"),
        CurrencyInfo("CAD", "Canadian Dollar", "C$", 2, "1.39"),
        CurrencyInfo("CHF", "Swiss Franc", "Fr", 2, "0.882"),
        CurrencyInfo("SGD", "Singapore Dollar", "S$", 2, "1.34"),
        CurrencyInfo("AED", "UAE Dirham", "د.إ", 2, "3.6725"),
        CurrencyInfo("SAR", "Saudi Riyal", "﷼", 2, "3.75"),
        CurrencyInfo("HKD", "Hong Kong Dollar", "HK$", 2, "7.78"),
        CurrencyInfo("NZD", "New Zealand Dollar", "NZ$", 2, "1.68"),
        CurrencyInfo("KRW", "South Korean Won", "₩", 0, "1395"),
        CurrencyInfo("MXN", "Mexican Peso", "MX$", 2, "20.25"),
        CurrencyInfo("BRL", "Brazilian Real", "R$", 2, "5.80"),
        CurrencyInfo("ZAR", "South African Rand", "R", 2, "18.10"),
        CurrencyInfo("TRY", "Turkish Lira", "₺", 2, "34.50"),
        CurrencyInfo("SEK", "Swedish Krona", "kr", 2, "10.85"),
        CurrencyInfo("NOK", "Norwegian Krone", "kr", 2, "11.02"),
        CurrencyInfo("DKK", "Danish Krone", "kr", 2, "6.90"),
        CurrencyInfo("THB", "Thai Baht", "฿", 2, "34.30"),
        CurrencyInfo("MYR", "Malaysian Ringgit", "RM", 2, "4.44")
    )

    private val byCode: Map<String, CurrencyInfo> = supportedCurrencies.associateBy { it.code }
    private val symbolToCode: Map<String, String> = mapOf(
        "₹" to "INR",
        "€" to "EUR",
        "£" to "GBP",
        "₩" to "KRW",
        "฿" to "THB",
        "₺" to "TRY",
        "$" to "USD"
    )

    fun infoFor(code: String): CurrencyInfo = byCode[code.uppercase()] ?: supportedCurrencies.first()

    /**
     * Converts [amount] from [fromCode] to [toCode] via USD-pivot BigDecimal triangulation.
     */
    fun convert(
        amount: BigDecimal,
        fromRateFromUsd: BigDecimal,
        toRateFromUsd: BigDecimal
    ): BigDecimal {
        if (fromRateFromUsd <= BigDecimal.ZERO || toRateFromUsd <= BigDecimal.ZERO) return BigDecimal.ZERO
        val usd = amount.divide(fromRateFromUsd, MC)
        val out = usd.multiply(toRateFromUsd, MC)
        return if (out.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO else out.stripTrailingZeros()
    }

    /** Returns inverse exchange rate `1 / rate`, guarding zero. */
    fun inverseRate(rate: BigDecimal): BigDecimal {
        if (rate <= BigDecimal.ZERO) return BigDecimal.ZERO
        return BigDecimal.ONE.divide(rate, MC).stripTrailingZeros()
    }

    /**
     * Formats currency amount matching its minor-unit convention (e.g. JPY/KRW with 0 decimals).
     */
    fun formatAmount(amount: BigDecimal, code: String): String {
        val info = infoFor(code)
        val scaled = amount.setScale(info.minorUnits, RoundingMode.HALF_UP)
        return if (scaled.compareTo(BigDecimal.ZERO) == 0) {
            if (info.minorUnits == 0) "0" else "0." + "0".repeat(info.minorUnits)
        } else {
            scaled.toPlainString()
        }
    }

    /**
     * Offline clipboard Quick-Paste importer supporting formats such as:
     * - "1 USD = 84.20 INR"
     * - "EUR: 0.92"
     * - "JPY 152.50"
     * - "₹84.20"
     * - "USD,INR,84.20"
     */
    fun parseQuickPasteRates(rawText: String): PasteParseResult {
        if (rawText.isBlank()) return PasteParseResult(emptyList(), 0)
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val parsed = LinkedHashMap<String, ParsedRate>()
        var ignored = 0

        val eqPattern = Regex("""^\s*(?:1\s+)?([A-Za-z]{3})\s*=\s*([0-9][0-9,_.]*)\s*([A-Za-z]{3})\s*$""")
        val pairPattern = Regex("""^\s*([A-Za-z]{3})\s*[:=,\s]\s*([0-9][0-9,_.]*)\s*$""")
        val symPattern = Regex("""^\s*([₹€£₩฿₺$])\s*([0-9][0-9,_.]*)\s*$""")

        for (line in lines) {
            val eqMatch = eqPattern.find(line)
            if (eqMatch != null) {
                val base = eqMatch.groupValues[1].uppercase()
                val num = parseCleanDecimal(eqMatch.groupValues[2])
                val quote = eqMatch.groupValues[3].uppercase()
                if (base == "USD" && byCode.containsKey(quote) && num != null && num > BigDecimal.ZERO) {
                    parsed[quote] = ParsedRate(quote, num, line)
                    continue
                } else if (quote == "USD" && byCode.containsKey(base) && num != null && num > BigDecimal.ZERO) {
                    parsed[base] = ParsedRate(base, inverseRate(num), line)
                    continue
                }
            }
            val pairMatch = pairPattern.find(line)
            if (pairMatch != null) {
                val code = pairMatch.groupValues[1].uppercase()
                val num = parseCleanDecimal(pairMatch.groupValues[2])
                if (code != "USD" && byCode.containsKey(code) && num != null && num > BigDecimal.ZERO) {
                    parsed[code] = ParsedRate(code, num, line)
                    continue
                }
            }
            val symMatch = symPattern.find(line)
            if (symMatch != null) {
                val code = symbolToCode[symMatch.groupValues[1]]
                val num = parseCleanDecimal(symMatch.groupValues[2])
                if (code != null && code != "USD" && num != null && num > BigDecimal.ZERO) {
                    parsed[code] = ParsedRate(code, num, line)
                    continue
                }
            }
            ignored++
        }
        return PasteParseResult(parsed.values.toList(), ignored)
    }

    private fun parseCleanDecimal(raw: String): BigDecimal? {
        val cleaned = raw.replace(",", "").replace("_", "").trim()
        return cleaned.toBigDecimalOrNull()
    }
}
