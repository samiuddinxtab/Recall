package com.example.domain

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Pure Kotlin locale-aware formatter and paste sanitizer for the calculator.
 * Uses [BigDecimal] exclusively and never converts values through Double.
 */
object NumberFormatter {

    const val CHAR_PLUS = '+'
    const val CHAR_MINUS = '−'
    const val CHAR_MULTIPLY = '×'
    const val CHAR_DIVIDE = '÷'
    const val CHAR_PERCENT = '%'
    const val CHAR_OPEN_PAREN = '('
    const val CHAR_CLOSE_PAREN = ')'
    const val CHAR_DOT = '.'
    const val CHAR_HAIR_SPACE = '\u200A'
    const val CHAR_ZERO_WIDTH_SPACE = '\u200B'

    private val DISPLAY_MATH_CONTEXT = MathContext(12, RoundingMode.HALF_UP)
    private val SCIENTIFIC_HIGH_THRESHOLD = BigDecimal("1E12")
    private val SCIENTIFIC_LOW_THRESHOLD = BigDecimal("1E-9")
    private val HUNDRED = BigDecimal("100")
    private const val MAX_RAW_PASTE_LENGTH = 2048

    data class Symbols(
        val decimalSeparator: Char,
        val groupingSeparator: Char?,
        val useIndianGrouping: Boolean = false
    )

    data class FormattedExpressionMapping(
        val formatted: String,
        val display: String,
        val canonicalToFormatted: IntArray,
        val formattedToCanonical: IntArray,
        val formattedToDisplay: IntArray,
        val displayToFormatted: IntArray
    ) {
        fun canonicalRangeToFormatted(start: Int, end: Int): Pair<Int, Int> {
            val s = start.coerceIn(0, canonicalToFormatted.lastIndex)
            val e = end.coerceIn(0, canonicalToFormatted.lastIndex)
            val lo = minOf(s, e)
            val hi = maxOf(s, e)
            return canonicalToFormatted[lo] to canonicalToFormatted[hi]
        }

        fun formattedRangeToCanonical(start: Int, end: Int): Pair<Int, Int> {
            val s = start.coerceIn(0, formattedToCanonical.lastIndex)
            val e = end.coerceIn(0, formattedToCanonical.lastIndex)
            val lo = minOf(s, e)
            val hi = maxOf(s, e)
            return formattedToCanonical[lo] to formattedToCanonical[hi]
        }
    }

    /**
     * Resolves the effective decimal and thousands separator for the given style and locale.
     */
    fun resolveSymbols(
        style: SeparatorStyle,
        locale: Locale = Locale.getDefault()
    ): Symbols {
        return when (style) {
            SeparatorStyle.INDIAN -> Symbols(
                decimalSeparator = '.',
                groupingSeparator = ',',
                useIndianGrouping = true
            )
            SeparatorStyle.LOCALE -> {
                val dfs = DecimalFormatSymbols.getInstance(locale)
                Symbols(
                    decimalSeparator = dfs.decimalSeparator,
                    groupingSeparator = dfs.groupingSeparator,
                    useIndianGrouping = locale.country.equals("IN", ignoreCase = true)
                )
            }
            SeparatorStyle.COMMA -> Symbols(decimalSeparator = '.', groupingSeparator = ',')
            SeparatorStyle.SPACE -> Symbols(decimalSeparator = '.', groupingSeparator = '\u2009')
            SeparatorStyle.PERIOD -> Symbols(decimalSeparator = ',', groupingSeparator = '.')
            SeparatorStyle.NONE -> Symbols(decimalSeparator = '.', groupingSeparator = null)
        }
    }

    /**
     * Formats a [BigDecimal] result according to precision and separator preferences.
     * Caps output at ~12 significant digits and switches to scientific notation for
     * very large (>= 1e12) or very tiny (< 1e-9) magnitudes.
     */
    fun formatResult(
        value: BigDecimal,
        precision: DecimalPrecision = DecimalPrecision.AUTO,
        separatorStyle: SeparatorStyle = SeparatorStyle.INDIAN,
        locale: Locale = Locale.getDefault()
    ): String {
        val normalized = normalizeZero(value)
        if (normalized.compareTo(BigDecimal.ZERO) == 0) {
            return if (precision.fixedScale != null && !precision.stripTrailingZeros && precision.fixedScale > 0) {
                val symbols = resolveSymbols(separatorStyle, locale)
                "0${symbols.decimalSeparator}${"0".repeat(precision.fixedScale)}"
            } else {
                "0"
            }
        }

        val absVal = normalized.abs()
        val useScientific = absVal >= SCIENTIFIC_HIGH_THRESHOLD ||
            (precision.fixedScale == null && absVal < SCIENTIFIC_LOW_THRESHOLD)
        val symbols = resolveSymbols(separatorStyle, locale)

        if (useScientific) {
            val rounded = normalized.round(DISPLAY_MATH_CONTEXT).stripTrailingZeros()
            return formatScientific(rounded, symbols.decimalSeparator)
        }

        val formattedPlain = if (precision.fixedScale != null) {
            val scaled = normalized.setScale(precision.fixedScale, RoundingMode.HALF_UP)
            if (scaled.compareTo(BigDecimal.ZERO) == 0) {
                return if (precision.stripTrailingZeros || precision.fixedScale == 0) {
                    "0"
                } else {
                    "0${symbols.decimalSeparator}${"0".repeat(precision.fixedScale)}"
                }
            } else if (precision.stripTrailingZeros) {
                scaled.stripTrailingZeros().toPlainString()
            } else {
                scaled.toPlainString()
            }
        } else {
            val rounded = normalizeZero(normalized.round(DISPLAY_MATH_CONTEXT).stripTrailingZeros())
            rounded.toPlainString()
        }

        return formatNumberString(formattedPlain, symbols)
    }

    /**
     * Formats a canonical expression (using ASCII '.', '−', '×', '÷', '+', etc.) into
     * a display string with thousands grouping and localized decimal points.
     */
    fun formatExpression(
        canonicalExpression: String,
        separatorStyle: SeparatorStyle = SeparatorStyle.INDIAN,
        locale: Locale = Locale.getDefault()
    ): String {
        if (canonicalExpression.isEmpty()) return ""
        val symbols = resolveSymbols(separatorStyle, locale)
        val out = StringBuilder(canonicalExpression.length + 8)
        var i = 0
        while (i < canonicalExpression.length) {
            val ch = canonicalExpression[i]
            if (ch.isDigit() || ch == CHAR_DOT) {
                val start = i
                while (i < canonicalExpression.length &&
                    (canonicalExpression[i].isDigit() || canonicalExpression[i] == CHAR_DOT)
                ) {
                    i++
                }
                val numToken = canonicalExpression.substring(start, i)
                out.append(formatNumberString(numToken, symbols))
            } else if (ch == 'E' && i + 1 < canonicalExpression.length &&
                (canonicalExpression[i + 1] == '+' || canonicalExpression[i + 1] == '-' ||
                    canonicalExpression[i + 1] == CHAR_MINUS || canonicalExpression[i + 1].isDigit())
            ) {
                // Keep scientific notation exponents ungrouped
                out.append('E')
                i++
                if (i < canonicalExpression.length && (canonicalExpression[i] == '+' || canonicalExpression[i] == '-' || canonicalExpression[i] == CHAR_MINUS)) {
                    out.append(if (canonicalExpression[i] == CHAR_MINUS) '-' else canonicalExpression[i])
                    i++
                }
                while (i < canonicalExpression.length && canonicalExpression[i].isDigit()) {
                    out.append(canonicalExpression[i])
                    i++
                }
            } else {
                out.append(ch)
                i++
            }
        }
        return out.toString()
    }

    /**
     * Enhances an already separator-formatted expression for display rendering by adding thin
     * hair spaces around binary operators (`+`, `−`, `×`, `÷`) and a zero-width break hint
     * immediately before each binary operator so multi-line wrapping prefers breaking before
     * operators rather than mid-number. Unary minus (`−5`, `(−5)`, `5×−3`) is left tight.
     *
     * Canonical storage, clipboard copy/share, and math evaluation remain completely untouched.
     */
    fun formatExpressionForDisplay(formattedExpression: String): String {
        if (formattedExpression.isEmpty()) return ""
        val out = StringBuilder(formattedExpression.length + 12)
        var prevSignificant: Char? = null
        for (i in formattedExpression.indices) {
            val ch = formattedExpression[i]
            val isOperator = ch == CHAR_PLUS || ch == CHAR_MINUS || ch == CHAR_MULTIPLY || ch == CHAR_DIVIDE
            val prevIsOperandEnd = prevSignificant != null && (
                prevSignificant.isDigit() || prevSignificant == CHAR_CLOSE_PAREN || prevSignificant == CHAR_PERCENT
                )
            if (isOperator && prevIsOperandEnd) {
                val hasNext = hasFollowingSignificantChar(formattedExpression, i)
                if (hasNext) {
                    out.append(CHAR_ZERO_WIDTH_SPACE)
                }
                out.append(CHAR_HAIR_SPACE)
                out.append(ch)
                if (hasNext) {
                    out.append(CHAR_HAIR_SPACE)
                }
            } else {
                out.append(ch)
            }
            if (ch != CHAR_HAIR_SPACE && ch != CHAR_ZERO_WIDTH_SPACE) {
                prevSignificant = ch
            }
        }
        return out.toString()
    }

    /**
     * Produces both the separator-formatted string ([FormattedExpressionMapping.formatted]),
     * the visual display string with binary-operator hair spaces and break hints
     * ([FormattedExpressionMapping.display]), and monotonic character offset mappings across
     * canonical, formatted, and display indices for cursor placement & text selection.
     */
    fun formatExpressionWithMapping(
        canonicalExpression: String,
        separatorStyle: SeparatorStyle = SeparatorStyle.INDIAN,
        locale: Locale = Locale.getDefault()
    ): FormattedExpressionMapping {
        if (canonicalExpression.isEmpty()) {
            val emptyInt = intArrayOf(0)
            return FormattedExpressionMapping(
                formatted = "",
                display = "",
                canonicalToFormatted = emptyInt,
                formattedToCanonical = emptyInt,
                formattedToDisplay = emptyInt,
                displayToFormatted = emptyInt
            )
        }

        val symbols = resolveSymbols(separatorStyle, locale)
        val formattedOut = StringBuilder(canonicalExpression.length + 12)
        val canonicalToFormatted = IntArray(canonicalExpression.length + 1)
        val formattedToCanonicalList = ArrayList<Int>(canonicalExpression.length + 12)

        var i = 0
        while (i < canonicalExpression.length) {
            val ch = canonicalExpression[i]
            if (ch.isDigit() || ch == CHAR_DOT) {
                val start = i
                while (i < canonicalExpression.length &&
                    (canonicalExpression[i].isDigit() || canonicalExpression[i] == CHAR_DOT)
                ) {
                    i++
                }
                val numToken = canonicalExpression.substring(start, i)
                appendNumberTokenWithMapping(
                    numToken = numToken,
                    symbols = symbols,
                    canonicalStart = start,
                    canonicalToFormatted = canonicalToFormatted,
                    formattedToCanonicalList = formattedToCanonicalList,
                    formattedOut = formattedOut
                )
            } else if (ch == 'E' && i + 1 < canonicalExpression.length &&
                (canonicalExpression[i + 1] == '+' || canonicalExpression[i + 1] == '-' ||
                    canonicalExpression[i + 1] == CHAR_MINUS || canonicalExpression[i + 1].isDigit())
            ) {
                canonicalToFormatted[i] = formattedOut.length
                formattedOut.append('E')
                formattedToCanonicalList.add(i)
                i++
                if (i < canonicalExpression.length &&
                    (canonicalExpression[i] == '+' || canonicalExpression[i] == '-' || canonicalExpression[i] == CHAR_MINUS)
                ) {
                    canonicalToFormatted[i] = formattedOut.length
                    formattedOut.append(if (canonicalExpression[i] == CHAR_MINUS) '-' else canonicalExpression[i])
                    formattedToCanonicalList.add(i)
                    i++
                }
                while (i < canonicalExpression.length && canonicalExpression[i].isDigit()) {
                    canonicalToFormatted[i] = formattedOut.length
                    formattedOut.append(canonicalExpression[i])
                    formattedToCanonicalList.add(i)
                    i++
                }
            } else {
                canonicalToFormatted[i] = formattedOut.length
                formattedOut.append(ch)
                formattedToCanonicalList.add(i)
                i++
            }
        }
        canonicalToFormatted[canonicalExpression.length] = formattedOut.length
        formattedToCanonicalList.add(canonicalExpression.length)

        val formatted = formattedOut.toString()
        val formattedToCanonical = formattedToCanonicalList.toIntArray()

        // Pass 2: formatted -> display (binary-operator hair spaces and break hints)
        val displayOut = StringBuilder(formatted.length + 12)
        val formattedToDisplay = IntArray(formatted.length + 1)
        val displayToFormattedList = ArrayList<Int>(formatted.length + 16)
        var prevSignificant: Char? = null

        for (fIdx in formatted.indices) {
            val ch = formatted[fIdx]
            val isOperator = ch == CHAR_PLUS || ch == CHAR_MINUS || ch == CHAR_MULTIPLY || ch == CHAR_DIVIDE
            val prevIsOperandEnd = prevSignificant != null && (
                prevSignificant.isDigit() || prevSignificant == CHAR_CLOSE_PAREN || prevSignificant == CHAR_PERCENT
                )
            formattedToDisplay[fIdx] = displayOut.length
            if (isOperator && prevIsOperandEnd) {
                val hasNext = hasFollowingSignificantChar(formatted, fIdx)
                if (hasNext) {
                    displayOut.append(CHAR_ZERO_WIDTH_SPACE)
                    displayToFormattedList.add(fIdx)
                }
                displayOut.append(CHAR_HAIR_SPACE)
                displayToFormattedList.add(fIdx)
                displayOut.append(ch)
                displayToFormattedList.add(fIdx)
                if (hasNext) {
                    displayOut.append(CHAR_HAIR_SPACE)
                    displayToFormattedList.add(fIdx + 1)
                }
            } else {
                displayOut.append(ch)
                displayToFormattedList.add(fIdx)
            }
            if (ch != CHAR_HAIR_SPACE && ch != CHAR_ZERO_WIDTH_SPACE) {
                prevSignificant = ch
            }
        }
        formattedToDisplay[formatted.length] = displayOut.length
        displayToFormattedList.add(formatted.length)

        return FormattedExpressionMapping(
            formatted = formatted,
            display = displayOut.toString(),
            canonicalToFormatted = canonicalToFormatted,
            formattedToCanonical = formattedToCanonical,
            formattedToDisplay = formattedToDisplay,
            displayToFormatted = displayToFormattedList.toIntArray()
        )
    }

    /**
     * Strips invisible line-break hints and normalizes hair-spaced display operators into clean,
     * human-readable clipboard text suitable for Copy or Share actions.
     */
    fun cleanForClipboard(text: String): String {
        if (text.isEmpty()) return ""
        return text
            .replace(CHAR_ZERO_WIDTH_SPACE.toString(), "")
            .replace(CHAR_HAIR_SPACE, ' ')
    }

    private fun hasFollowingSignificantChar(text: String, afterIndex: Int): Boolean {
        for (idx in (afterIndex + 1) until text.length) {
            val ch = text[idx]
            if (ch != CHAR_HAIR_SPACE && ch != CHAR_ZERO_WIDTH_SPACE) {
                return true
            }
        }
        return false
    }

    private fun appendNumberTokenWithMapping(
        numToken: String,
        symbols: Symbols,
        canonicalStart: Int,
        canonicalToFormatted: IntArray,
        formattedToCanonicalList: MutableList<Int>,
        formattedOut: StringBuilder
    ) {
        val dotIndex = numToken.indexOf(CHAR_DOT)
        val intLen = if (dotIndex >= 0) dotIndex else numToken.length
        val groupSep = symbols.groupingSeparator
        val useGrouping = groupSep != null && intLen > 3

        for (d in 0 until intLen) {
            val canonIdx = canonicalStart + d
            val insertGroupingBefore = useGrouping && d > 0 && if (symbols.useIndianGrouping) {
                val lastThreeStart = intLen - 3
                d == lastThreeStart || (d < lastThreeStart && (lastThreeStart - d) % 2 == 0)
            } else {
                (intLen - d) % 3 == 0
            }

            canonicalToFormatted[canonIdx] = formattedOut.length
            if (insertGroupingBefore) {
                formattedOut.append(groupSep)
                formattedToCanonicalList.add(canonIdx)
            }
            formattedOut.append(numToken[d])
            formattedToCanonicalList.add(canonIdx)
        }

        if (dotIndex >= 0) {
            val dotCanonIdx = canonicalStart + dotIndex
            canonicalToFormatted[dotCanonIdx] = formattedOut.length
            formattedOut.append(symbols.decimalSeparator)
            formattedToCanonicalList.add(dotCanonIdx)

            for (f in (dotIndex + 1) until numToken.length) {
                val canonIdx = canonicalStart + f
                canonicalToFormatted[canonIdx] = formattedOut.length
                formattedOut.append(numToken[f])
                formattedToCanonicalList.add(canonIdx)
            }
        }
    }

    /**
     * Produces a clean canonical string for a [BigDecimal] suitable for placing back into
     * an expression (ASCII '.', no grouping separators, trailing zeros stripped).
     */
    fun toCanonicalString(value: BigDecimal): String {
        val normalized = normalizeZero(value.round(DISPLAY_MATH_CONTEXT).stripTrailingZeros())
        if (normalized.compareTo(BigDecimal.ZERO) == 0) return "0"
        val absVal = normalized.abs()
        return if (absVal >= SCIENTIFIC_HIGH_THRESHOLD || absVal < SCIENTIFIC_LOW_THRESHOLD) {
            // Keep plain string if small enough to be safely editable, else scientific
            formatScientific(normalized, '.')
        } else {
            normalized.toPlainString()
        }
    }

    /**
     * Formats a raw numeric string (with optional leading '-' / '−' and optional '.')
     * with grouping separators on the integer part and localized decimal separator.
     */
    internal fun formatNumberString(raw: String, symbols: Symbols): String {
        if (raw.isEmpty()) return ""
        val negative = raw.startsWith('-') || raw.startsWith(CHAR_MINUS)
        val unsigned = if (negative) raw.substring(1) else raw
        val dotIndex = unsigned.indexOf('.')
        val intPart = if (dotIndex >= 0) unsigned.substring(0, dotIndex) else unsigned
        val fracPart = if (dotIndex >= 0) unsigned.substring(dotIndex + 1) else null

        val groupedInt = if (symbols.groupingSeparator != null && intPart.length > 3) {
            val sb = StringBuilder(intPart.length + intPart.length / 2)
            if (symbols.useIndianGrouping) {
                // Indian system: keep the last 3 digits, then group preceding digits in pairs (e.g. 5,24,895)
                val lastThreeStart = intPart.length - 3
                val prefix = intPart.substring(0, lastThreeStart)
                var count = 0
                val reversedPrefix = StringBuilder(prefix.length + prefix.length / 2)
                for (idx in prefix.length - 1 downTo 0) {
                    if (count > 0 && count % 2 == 0) {
                        reversedPrefix.append(symbols.groupingSeparator)
                    }
                    reversedPrefix.append(prefix[idx])
                    count++
                }
                sb.append(reversedPrefix.reverse())
                sb.append(symbols.groupingSeparator)
                sb.append(intPart.substring(lastThreeStart))
                sb.toString()
            } else {
                var count = 0
                for (idx in intPart.length - 1 downTo 0) {
                    if (count > 0 && count % 3 == 0) {
                        sb.append(symbols.groupingSeparator)
                    }
                    sb.append(intPart[idx])
                    count++
                }
                sb.reverse().toString()
            }
        } else {
            intPart
        }

        val result = StringBuilder()
        if (negative) result.append(CHAR_MINUS)
        result.append(groupedInt)
        if (dotIndex >= 0) {
            result.append(symbols.decimalSeparator)
            if (fracPart != null) result.append(fracPart)
        }
        return result.toString()
    }

    private fun formatScientific(value: BigDecimal, decimalSeparator: Char): String {
        val unscaled = value.stripTrailingZeros()
        val unscaledDigits = unscaled.unscaledValue().abs().toString()
        val exponent = unscaledDigits.length.toLong() - 1L - unscaled.scale().toLong()
        val sign = if (unscaled.signum() < 0) "$CHAR_MINUS" else ""
        val mantissa = if (unscaledDigits.length == 1) {
            unscaledDigits
        } else {
            "${unscaledDigits[0]}$decimalSeparator${unscaledDigits.substring(1)}"
        }
        val expSign = if (exponent >= 0L) "+" else "-"
        return "$sign${mantissa}E$expSign${kotlin.math.abs(exponent)}"
    }

    /**
     * Normalizes negative zero to positive zero.
     */
    fun normalizeZero(value: BigDecimal): BigDecimal {
        return if (value.compareTo(BigDecimal.ZERO) == 0) BigDecimal.ZERO else value
    }

    /**
     * Sanitizes clipboard text before pasting into the calculator expression.
     * Strips letters, currency symbols, and whitespace; interprets commas and periods
     * based on structure and locale; maps common ASCII operators to canonical symbols.
     */
    fun sanitizePasteInput(
        raw: String,
        locale: Locale = Locale.getDefault()
    ): String {
        if (raw.isBlank()) return ""
        val dfs = DecimalFormatSymbols.getInstance(locale)
        val localeDecimal = dfs.decimalSeparator

        // Cap oversized clipboard payloads early to keep main-thread processing instantaneous
        val basePre = raw.take(MAX_RAW_PASTE_LENGTH)
            .trim()
            .replace('*', CHAR_MULTIPLY)
            .replace('/', CHAR_DIVIDE)
            .replace('-', CHAR_MINUS)
            .replace('–', CHAR_MINUS)
            .replace('—', CHAR_MINUS)
            .replace('\u00A0', ' ')
            .replace('\u2009', ' ')
            .replace(CHAR_HAIR_SPACE, ' ')
            .replace(CHAR_ZERO_WIDTH_SPACE.toString(), "")
        val pre = replaceContextualMultiply(basePre)

        // Keep digits, separators (.,), operators, parentheses, percent, and valid scientific 'E±digits'
        val filtered = buildString {
            var idx = 0
            while (idx < pre.length) {
                val ch = pre[idx]
                when {
                    ch.isDigit() ||
                        ch == '.' || ch == ',' ||
                        ch == CHAR_PLUS || ch == CHAR_MINUS ||
                        ch == CHAR_MULTIPLY || ch == CHAR_DIVIDE ||
                        ch == CHAR_OPEN_PAREN || ch == CHAR_CLOSE_PAREN ||
                        ch == CHAR_PERCENT -> {
                        append(ch)
                        idx++
                    }
                    (ch == 'E' || ch == 'e') && isNotEmpty() && last().isDigit() -> {
                        var expIdx = idx + 1
                        val signChar = if (expIdx < pre.length && (pre[expIdx] == CHAR_PLUS || pre[expIdx] == CHAR_MINUS)) {
                            pre[expIdx++].let { if (it == CHAR_MINUS) '-' else '+' }
                        } else {
                            '+'
                        }
                        val digitsStart = expIdx
                        while (expIdx < pre.length && pre[expIdx].isDigit()) {
                            expIdx++
                        }
                        if (expIdx > digitsStart) {
                            append('E')
                            append(signChar)
                            append(pre.substring(digitsStart, expIdx))
                            idx = expIdx
                        } else {
                            idx++
                        }
                    }
                    else -> idx++
                }
            }
        }

        if (filtered.isEmpty()) return ""

        // Process each numeric segment independently to resolve thousands vs decimal separators
        val out = StringBuilder()
        var i = 0
        while (i < filtered.length) {
            val ch = filtered[i]
            if (ch.isDigit() || ch == '.' || ch == ',') {
                val start = i
                while (i < filtered.length &&
                    (filtered[i].isDigit() || filtered[i] == '.' || filtered[i] == ',')
                ) {
                    i++
                }
                val token = filtered.substring(start, i)
                out.append(normalizeNumberToken(token, localeDecimal))
            } else if (ch == 'E' && i + 1 < filtered.length) {
                // Keep scientific exponent untouched
                out.append('E')
                i++
                if (i < filtered.length && (filtered[i] == '+' || filtered[i] == '-')) {
                    out.append(filtered[i])
                    i++
                }
                while (i < filtered.length && filtered[i].isDigit()) {
                    out.append(filtered[i])
                    i++
                }
            } else {
                out.append(ch)
                i++
            }
        }

        return out.toString()
    }

    private fun normalizeNumberToken(token: String, localeDecimal: Char): String {
        val lastDot = token.lastIndexOf('.')
        val lastComma = token.lastIndexOf(',')

        val decimalChar: Char? = when {
            lastDot >= 0 && lastComma >= 0 -> if (lastDot > lastComma) '.' else ','
            lastDot >= 0 -> {
                val dotCount = token.count { it == '.' }
                if (dotCount > 1) null else if (localeDecimal == ',' && token.length - lastDot - 1 == 3) null else '.'
            }
            lastComma >= 0 -> {
                val commaCount = token.count { it == ',' }
                if (commaCount > 1) null else {
                    val digitsAfter = token.length - lastComma - 1
                    if (localeDecimal == ',' || digitsAfter != 3) ',' else null
                }
            }
            else -> null
        }

        val sb = StringBuilder()
        var usedDecimal = false
        for (idx in token.indices) {
            val c = token[idx]
            when {
                c.isDigit() -> sb.append(c)
                decimalChar != null && c == decimalChar -> {
                    val isLast = (c == '.' && idx == lastDot) || (c == ',' && idx == lastComma)
                    if (isLast && !usedDecimal) {
                        sb.append('.')
                        usedDecimal = true
                    }
                }
            }
        }
        return sb.toString()
    }

    /**
     * Converts 'x' / 'X' to '×' only when used between numeric/grouping expressions
     * (e.g. "2 x 3", "10x(5)") and never inside words like "Tax: 500" or "Expense: 100".
     */
    private fun replaceContextualMultiply(input: String): String {
        if (!input.contains('x') && !input.contains('X')) return input
        val out = StringBuilder(input.length)
        for (i in input.indices) {
            val ch = input[i]
            if (ch == 'x' || ch == 'X') {
                var prevIdx = i - 1
                while (prevIdx >= 0 && input[prevIdx].isWhitespace()) prevIdx--
                var nextIdx = i + 1
                while (nextIdx < input.length && input[nextIdx].isWhitespace()) nextIdx++

                val prevChar = if (prevIdx >= 0) input[prevIdx] else null
                val nextChar = if (nextIdx < input.length) input[nextIdx] else null

                val validPrev = prevChar != null && (
                    prevChar.isDigit() || prevChar == CHAR_CLOSE_PAREN || prevChar == CHAR_PERCENT
                    )
                val validNext = nextChar != null && (
                    nextChar.isDigit() || nextChar == CHAR_OPEN_PAREN || nextChar == '.' ||
                        nextChar == ',' || nextChar == CHAR_MINUS || nextChar == CHAR_PLUS
                    )
                out.append(if (validPrev && validNext) CHAR_MULTIPLY else ch)
            } else {
                out.append(ch)
            }
        }
        return out.toString()
    }

    /**
     * Reformats the grouping and decimal separators of an already-formatted numeric result
     * string to match [targetStyle] while preserving its recorded decimal digits verbatim.
     * Leaves scientific notation exponents ungrouped and returns [formattedResult] unchanged
     * if it cannot be parsed cleanly.
     */
    fun reformatResultSeparators(
        formattedResult: String,
        targetStyle: SeparatorStyle,
        locale: Locale = Locale.getDefault()
    ): String {
        val trimmed = formattedResult.trim()
        if (trimmed.isEmpty()) return formattedResult
        val isNegative = trimmed.startsWith('-') || trimmed.startsWith(CHAR_MINUS)
        val unsigned = if (isNegative) trimmed.substring(1) else trimmed

        // Preserve scientific notation suffix (e.g. E+23, E-10)
        val expIdx = unsigned.indexOfFirst { it == 'E' || it == 'e' }
        val mantissaRaw = if (expIdx >= 0) unsigned.substring(0, expIdx) else unsigned
        val exponentRaw = if (expIdx >= 0) unsigned.substring(expIdx) else ""

        // Strip spaces used as grouping separators and resolve decimal separator heuristically
        val compact = mantissaRaw.replace(" ", "").replace("\u00A0", "").replace("\u2009", "")
        if (compact.isEmpty() || !compact.any { it.isDigit() } || !compact.all { it.isDigit() || it == '.' || it == ',' }) {
            return formattedResult
        }

        val localeDecimal = DecimalFormatSymbols.getInstance(locale).decimalSeparator
        val canonicalMantissa = normalizeNumberToken(compact, localeDecimal)
        if (canonicalMantissa.isEmpty()) return formattedResult

        val targetSymbols = resolveSymbols(targetStyle, locale)
        val formattedMantissa = formatNumberString(
            if (isNegative) "$CHAR_MINUS$canonicalMantissa" else canonicalMantissa,
            targetSymbols
        )
        if (exponentRaw.isEmpty()) return formattedMantissa
        val normalizedExp = exponentRaw.uppercase(Locale.ROOT).replace(CHAR_MINUS, '-')
        return "$formattedMantissa$normalizedExp"
    }

    /**
     * Helper to convert a percentage number into a decimal factor (x / 100).
     */
    fun toPercentFactor(value: BigDecimal, mathContext: MathContext): BigDecimal {
        return value.divide(HUNDRED, mathContext)
    }
}
