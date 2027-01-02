package com.example.domain

import com.example.domain.NumberFormatter.CHAR_CLOSE_PAREN
import com.example.domain.NumberFormatter.CHAR_DIVIDE
import com.example.domain.NumberFormatter.CHAR_DOT
import com.example.domain.NumberFormatter.CHAR_MINUS
import com.example.domain.NumberFormatter.CHAR_MULTIPLY
import com.example.domain.NumberFormatter.CHAR_OPEN_PAREN
import com.example.domain.NumberFormatter.CHAR_PERCENT
import com.example.domain.NumberFormatter.CHAR_PLUS
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.util.ArrayDeque
import java.util.Locale

/**
 * Pure Kotlin reactive DAG evaluator for **Chains**.
 *
 * Evaluates typed [ExprToken] lists directly using 34-digit [BigDecimal] arithmetic (matching
 * [CalculatorEngine]'s IEEE decimal128 internal precision and phone-calculator percent rules),
 * avoiding string concatenation bugs on negative references (`10 − [−5] = 15`) and eliminating
 * string-length evaluation caps on deeply linked repeating decimals (`1 ÷ 3`).
 */
object ChainsGraphEvaluator {

    val INTERNAL_MC: MathContext = MathContext(34, RoundingMode.HALF_UP)
    private val HUNDRED = BigDecimal("100")
    private const val MAX_PARSER_DEPTH = 64

    private sealed interface EvalToken {
        data class Value(val bd: BigDecimal) : EvalToken
        data class Op(val symbol: Char) : EvalToken
        data object LParen : EvalToken
        data object RParen : EvalToken
        data object Percent : EvalToken
    }

    private data class EvalNode(
        val value: BigDecimal,
        val isPercentTerm: Boolean = false,
        val percentFactor: BigDecimal? = null
    )

    private class DivisionByZeroException : RuntimeException()
    private class UpstreamErrorException : RuntimeException()
    private class InvalidExprException : RuntimeException()

    /**
     * Checks whether inserting a reference to [sourceLineId] inside [targetLineId] would create
     * a direct or indirect circular dependency.
     */
    fun wouldCreateCycle(
        lines: List<ChainLine>,
        targetLineId: String,
        sourceLineId: String
    ): Boolean {
        if (targetLineId == sourceLineId) return true
        val lineById = lines.associateBy { it.id }
        val visited = HashSet<String>()
        val queue = ArrayDeque<String>()
        queue.add(sourceLineId)
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            if (current == targetLineId) return true
            if (!visited.add(current)) continue
            val line = lineById[current] ?: continue
            for (token in line.tokens) {
                if (token is ExprToken.LineRef) {
                    queue.add(token.sourceLineId)
                }
            }
        }
        return false
    }

    /**
     * Evaluates every line in [lines] in topological order (Kahn's algorithm) so diamond DAGs
     * update downstream nodes exactly once with consistent upstream values.
     */
    fun evaluateSheet(
        lines: List<ChainLine>,
        displayPrecision: DecimalPrecision = DecimalPrecision.UP_TO_2,
        separatorStyle: SeparatorStyle = SeparatorStyle.INDIAN,
        locale: Locale = Locale.getDefault()
    ): ChainEvaluationResult {
        if (lines.isEmpty()) {
            return ChainEvaluationResult(emptyList(), emptyList(), emptySet())
        }

        val lineIds = lines.map { it.id }.toSet()
        val lineById = lines.associateBy { it.id }
        val dependents = HashMap<String, MutableList<String>>()
        val inDegree = HashMap<String, Int>()
        val edges = ArrayList<ChainDependencyEdge>()

        for (line in lines) {
            inDegree[line.id] = 0
        }

        for (line in lines) {
            val seenUpstreamForLine = HashSet<String>()
            for (token in line.tokens) {
                if (token is ExprToken.LineRef && token.sourceLineId in lineIds) {
                    edges.add(
                        ChainDependencyEdge(
                            fromLineId = token.sourceLineId,
                            toLineId = line.id,
                            toTokenId = token.id
                        )
                    )
                    if (seenUpstreamForLine.add(token.sourceLineId)) {
                        dependents.getOrPut(token.sourceLineId) { ArrayList() }.add(line.id)
                        inDegree[line.id] = (inDegree[line.id] ?: 0) + 1
                    }
                }
            }
        }

        val queue = ArrayDeque<String>()
        for (line in lines) {
            if ((inDegree[line.id] ?: 0) == 0) {
                queue.add(line.id)
            }
        }

        val evaluatedMap = HashMap<String, ChainLine>(lines.size)
        val resolvedValues = HashMap<String, BigDecimal>(lines.size)
        val errorLineIds = HashSet<String>()

        while (queue.isNotEmpty()) {
            val currentId = queue.removeFirst()
            val original = lineById[currentId] ?: continue
            val evaluated = evaluateSingleLine(
                line = original,
                knownLineIds = lineIds,
                resolvedValues = resolvedValues,
                errorLineIds = errorLineIds,
                displayPrecision = displayPrecision,
                separatorStyle = separatorStyle,
                locale = locale
            )
            evaluatedMap[currentId] = evaluated
            if (evaluated.isEvaluated && evaluated.evaluatedValue != null) {
                resolvedValues[currentId] = evaluated.evaluatedValue
            } else if (evaluated.error != CalculationError.NONE || evaluated.hasUpstreamError) {
                errorLineIds.add(currentId)
            }

            dependents[currentId]?.forEach { depId ->
                val nextDeg = (inDegree[depId] ?: 1) - 1
                inDegree[depId] = nextDeg
                if (nextDeg == 0) queue.add(depId)
            }
        }

        val cyclicIds = lines.map { it.id }.filterNot { it in evaluatedMap }.toSet()
        for (cycleId in cyclicIds) {
            val orig = lineById[cycleId] ?: continue
            evaluatedMap[cycleId] = orig.copy(
                evaluatedValue = null,
                rawValueBeforeRounding = null,
                wasRounded = false,
                formattedResult = "",
                error = CalculationError.INVALID_EXPRESSION,
                hasUpstreamError = false
            )
        }

        val ordered = lines.mapIndexed { idx, line ->
            (evaluatedMap[line.id] ?: line).copy(position = idx)
        }

        return ChainEvaluationResult(
            lines = ordered,
            edges = edges,
            cyclicLineIds = cyclicIds
        )
    }

    /**
     * Deletes [lineId] while safely baking any downstream [ExprToken.LineRef] targeting it into
     * an editable [ExprToken.PinnedValue] carrying the deleted line's last evaluated value.
     */
    fun deleteLineAndPinDependents(
        lines: List<ChainLine>,
        lineId: String
    ): ChainLineDeleteResult {
        val target = lines.firstOrNull { it.id == lineId } ?: return ChainLineDeleteResult(lines, 0)
        val bakedCanonical = target.evaluatedValue
            ?.let { NumberFormatter.normalizeZero(it).stripTrailingZeros().toPlainString() }
            ?: "0"
        var pinnedCount = 0
        val remaining = lines
            .filterNot { it.id == lineId }
            .mapIndexed { index, line ->
                val updatedTokens = line.tokens.map { token ->
                    if (token is ExprToken.LineRef && token.sourceLineId == lineId) {
                        pinnedCount++
                        ExprToken.PinnedValue(id = token.id, rawCanonicalValue = bakedCanonical)
                    } else {
                        token
                    }
                }
                line.copy(position = index, tokens = updatedTokens)
            }
        return ChainLineDeleteResult(lines = remaining, pinnedCount = pinnedCount)
    }

    /**
     * Builds the starter 2-line interactive example (`10 + 5 = 15` → `[15] + 100 = 115`).
     */
    fun createStarterSheet(
        sheetTitle: String,
        baseLabel: String,
        totalLabel: String,
        nowMillis: Long = System.currentTimeMillis()
    ): ChainSheet {
        val line1Id = ChainIds.next()
        val line2Id = ChainIds.next()
        val line1 = ChainLine(
            id = line1Id,
            position = 0,
            label = baseLabel,
            tokens = listOf(
                ExprToken.NumberLiteral(rawDigits = "10"),
                ExprToken.Operator(symbol = CHAR_PLUS),
                ExprToken.NumberLiteral(rawDigits = "5")
            )
        )
        val line2 = ChainLine(
            id = line2Id,
            position = 1,
            label = totalLabel,
            tokens = listOf(
                ExprToken.LineRef(sourceLineId = line1Id),
                ExprToken.Operator(symbol = CHAR_PLUS),
                ExprToken.NumberLiteral(rawDigits = "100")
            )
        )
        val eval = evaluateSheet(listOf(line1, line2))
        return ChainSheet(
            id = ChainIds.next(),
            title = sheetTitle,
            createdAtMillis = nowMillis,
            updatedAtMillis = nowMillis,
            lines = eval.lines
        )
    }

    /**
     * Maps a single [ExprToken.NumberLiteral]'s canonical digits (ASCII `.` and optional `-`)
     * to a formatted string with thousands grouping and bidirectional cursor offset maps.
     */
    fun mapNumberTokenForCursor(
        rawDigits: String,
        separatorStyle: SeparatorStyle,
        locale: Locale = Locale.getDefault()
    ): NumberCursorMapping {
        if (rawDigits.isEmpty()) {
            return NumberCursorMapping(
                canonical = "",
                formatted = "",
                canonicalToFormatted = intArrayOf(0),
                formattedToCanonical = intArrayOf(0)
            )
        }
        val mapping = NumberFormatter.formatExpressionWithMapping(rawDigits, separatorStyle, locale)
        return NumberCursorMapping(
            canonical = rawDigits,
            formatted = mapping.formatted,
            canonicalToFormatted = mapping.canonicalToFormatted,
            formattedToCanonical = mapping.formattedToCanonical
        )
    }

    /**
     * Returns whether an operator char represents a binary operator supported by Chains.
     */
    fun isBinaryOperator(ch: Char): Boolean =
        ch == CHAR_PLUS || ch == CHAR_MINUS || ch == CHAR_MULTIPLY || ch == CHAR_DIVIDE

    /**
     * Formats a plain canonical number string (used for copy/share or pinned value baking).
     */
    fun formatTokenValue(
        value: BigDecimal,
        precision: DecimalPrecision,
        separatorStyle: SeparatorStyle,
        locale: Locale
    ): String = NumberFormatter.formatResult(value, precision, separatorStyle, locale)

    private fun evaluateSingleLine(
        line: ChainLine,
        knownLineIds: Set<String>,
        resolvedValues: Map<String, BigDecimal>,
        errorLineIds: Set<String>,
        displayPrecision: DecimalPrecision,
        separatorStyle: SeparatorStyle,
        locale: Locale
    ): ChainLine {
        if (line.tokens.isEmpty()) {
            return line.copy(
                evaluatedValue = null,
                rawValueBeforeRounding = null,
                wasRounded = false,
                formattedResult = "",
                error = CalculationError.NONE,
                hasUpstreamError = false
            )
        }

        val evalTokens = try {
            toEvalTokens(line.tokens, knownLineIds, resolvedValues, errorLineIds)
        } catch (_: UpstreamErrorException) {
            return line.copy(
                evaluatedValue = null,
                rawValueBeforeRounding = null,
                wasRounded = false,
                formattedResult = "",
                error = CalculationError.NONE,
                hasUpstreamError = true
            )
        } catch (_: InvalidExprException) {
            return line.copy(
                evaluatedValue = null,
                rawValueBeforeRounding = null,
                wasRounded = false,
                formattedResult = "",
                error = CalculationError.INVALID_EXPRESSION,
                hasUpstreamError = false
            )
        }

        val trimmed = trimTrailingOperators(evalTokens)
        if (trimmed.isEmpty()) {
            return line.copy(
                evaluatedValue = null,
                rawValueBeforeRounding = null,
                wasRounded = false,
                formattedResult = "",
                error = CalculationError.NONE,
                hasUpstreamError = false
            )
        }
        val autoClosed = autoCloseParens(trimmed)

        return try {
            val parser = TokenParser(autoClosed)
            val node = parser.parseExpression()
            if (!parser.isAtEnd()) {
                throw InvalidExprException()
            }
            val rawValue = NumberFormatter.normalizeZero(node.value)
            val finalValue = applyRounding(rawValue, line.roundingMode)
            val wasRounded = rawValue.compareTo(finalValue) != 0
            val effectivePrecision = when (line.roundingMode) {
                ChainRoundingMode.EXACT -> displayPrecision
                ChainRoundingMode.DECIMALS_2 -> DecimalPrecision.FIXED_2
                ChainRoundingMode.WHOLE -> DecimalPrecision.WHOLE
            }
            val formatted = NumberFormatter.formatResult(
                value = finalValue,
                precision = effectivePrecision,
                separatorStyle = separatorStyle,
                locale = locale
            )
            line.copy(
                evaluatedValue = finalValue,
                rawValueBeforeRounding = rawValue,
                wasRounded = wasRounded,
                formattedResult = formatted,
                error = CalculationError.NONE,
                hasUpstreamError = false
            )
        } catch (_: DivisionByZeroException) {
            line.copy(
                evaluatedValue = null,
                rawValueBeforeRounding = null,
                wasRounded = false,
                formattedResult = "",
                error = CalculationError.DIVIDE_BY_ZERO,
                hasUpstreamError = false
            )
        } catch (_: ArithmeticException) {
            line.copy(
                evaluatedValue = null,
                rawValueBeforeRounding = null,
                wasRounded = false,
                formattedResult = "",
                error = CalculationError.OVERFLOW,
                hasUpstreamError = false
            )
        } catch (_: InvalidExprException) {
            line.copy(
                evaluatedValue = null,
                rawValueBeforeRounding = null,
                wasRounded = false,
                formattedResult = "",
                error = CalculationError.INVALID_EXPRESSION,
                hasUpstreamError = false
            )
        }
    }

    private fun applyRounding(value: BigDecimal, mode: ChainRoundingMode): BigDecimal {
        val scaled = when (mode) {
            ChainRoundingMode.EXACT -> value
            ChainRoundingMode.DECIMALS_2 -> value.setScale(2, RoundingMode.HALF_UP)
            ChainRoundingMode.WHOLE -> value.setScale(0, RoundingMode.HALF_UP)
        }
        return NumberFormatter.normalizeZero(scaled)
    }

    private fun toEvalTokens(
        tokens: List<ExprToken>,
        knownLineIds: Set<String>,
        resolvedValues: Map<String, BigDecimal>,
        errorLineIds: Set<String>
    ): List<EvalToken> {
        val out = ArrayList<EvalToken>(tokens.size + 4)

        fun appendValueWithImplicitMul(bd: BigDecimal) {
            val prev = out.lastOrNull()
            if (prev is EvalToken.Value || prev is EvalToken.RParen || prev is EvalToken.Percent) {
                out.add(EvalToken.Op(CHAR_MULTIPLY))
            }
            out.add(EvalToken.Value(bd))
        }

        for (token in tokens) {
            when (token) {
                is ExprToken.NumberLiteral -> {
                    val bd = parseNumberToken(token.rawDigits) ?: continue
                    appendValueWithImplicitMul(bd)
                }
                is ExprToken.PinnedValue -> {
                    val bd = parseNumberToken(token.rawCanonicalValue) ?: throw InvalidExprException()
                    appendValueWithImplicitMul(bd)
                }
                is ExprToken.LineRef -> {
                    if (token.sourceLineId !in knownLineIds || token.sourceLineId in errorLineIds) {
                        throw UpstreamErrorException()
                    }
                    val value = resolvedValues[token.sourceLineId] ?: throw UpstreamErrorException()
                    appendValueWithImplicitMul(value)
                }
                is ExprToken.Operator -> {
                    val normalizedOp = when (token.symbol) {
                        '-' -> CHAR_MINUS
                        '*' -> CHAR_MULTIPLY
                        '/' -> CHAR_DIVIDE
                        else -> token.symbol
                    }
                    if (!isBinaryOperator(normalizedOp)) throw InvalidExprException()
                    out.add(EvalToken.Op(normalizedOp))
                }
                is ExprToken.OpenParen -> {
                    val prev = out.lastOrNull()
                    if (prev is EvalToken.Value || prev is EvalToken.RParen || prev is EvalToken.Percent) {
                        out.add(EvalToken.Op(CHAR_MULTIPLY))
                    }
                    out.add(EvalToken.LParen)
                }
                is ExprToken.CloseParen -> out.add(EvalToken.RParen)
                is ExprToken.Percent -> out.add(EvalToken.Percent)
            }
        }
        return out
    }

    private fun parseNumberToken(raw: String): BigDecimal? {
        val cleaned = raw.trim().replace(CHAR_MINUS, '-')
        if (cleaned.isEmpty() || cleaned == "-" || cleaned == "." || cleaned == "-.") return null
        return try {
            BigDecimal(cleaned)
        } catch (_: NumberFormatException) {
            throw InvalidExprException()
        } catch (_: ArithmeticException) {
            throw InvalidExprException()
        }
    }

    private fun trimTrailingOperators(tokens: List<EvalToken>): List<EvalToken> {
        var end = tokens.size
        while (end > 0) {
            val last = tokens[end - 1]
            if (last is EvalToken.Op || last is EvalToken.LParen) {
                end--
            } else {
                break
            }
        }
        return tokens.subList(0, end)
    }

    private fun autoCloseParens(tokens: List<EvalToken>): List<EvalToken> {
        var openCount = 0
        for (t in tokens) {
            when (t) {
                EvalToken.LParen -> openCount++
                EvalToken.RParen -> if (openCount > 0) openCount--
                else -> Unit
            }
        }
        if (openCount == 0) return tokens
        val closed = ArrayList<EvalToken>(tokens.size + openCount)
        closed.addAll(tokens)
        repeat(openCount) { closed.add(EvalToken.RParen) }
        return closed
    }

    private class TokenParser(private val tokens: List<EvalToken>) {
        private var pos = 0
        private var depth = 0

        fun isAtEnd(): Boolean = pos >= tokens.size

        fun parseExpression(): EvalNode {
            var left = parseTerm()
            while (pos < tokens.size) {
                val tok = tokens[pos]
                if (tok is EvalToken.Op && (tok.symbol == CHAR_PLUS || tok.symbol == CHAR_MINUS)) {
                    pos++
                    val right = parseTerm()
                    val rhsVal = if (right.isPercentTerm && right.percentFactor != null) {
                        left.value.multiply(right.percentFactor, INTERNAL_MC)
                    } else {
                        right.value
                    }
                    val combined = if (tok.symbol == CHAR_PLUS) {
                        left.value.add(rhsVal, INTERNAL_MC)
                    } else {
                        left.value.subtract(rhsVal, INTERNAL_MC)
                    }
                    left = EvalNode(value = combined)
                } else {
                    break
                }
            }
            return left
        }

        private fun parseTerm(): EvalNode {
            var left = parseSigned()
            while (pos < tokens.size) {
                val tok = tokens[pos]
                if (tok is EvalToken.Op && (tok.symbol == CHAR_MULTIPLY || tok.symbol == CHAR_DIVIDE)) {
                    pos++
                    val right = parseSigned()
                    val combined = if (tok.symbol == CHAR_MULTIPLY) {
                        left.value.multiply(right.value, INTERNAL_MC)
                    } else {
                        if (right.value.compareTo(BigDecimal.ZERO) == 0) {
                            throw DivisionByZeroException()
                        }
                        left.value.divide(right.value, INTERNAL_MC)
                    }
                    left = EvalNode(value = combined)
                } else {
                    break
                }
            }
            return left
        }

        private fun parseSigned(): EvalNode {
            depth++
            if (depth > MAX_PARSER_DEPTH) throw InvalidExprException()
            return try {
                if (pos < tokens.size) {
                    val tok = tokens[pos]
                    if (tok is EvalToken.Op && (tok.symbol == CHAR_PLUS || tok.symbol == CHAR_MINUS)) {
                        pos++
                        val operand = parseSigned()
                        return if (tok.symbol == CHAR_MINUS) {
                            EvalNode(
                                value = operand.value.negate(),
                                isPercentTerm = operand.isPercentTerm,
                                percentFactor = operand.percentFactor?.negate()
                            )
                        } else {
                            operand
                        }
                    }
                }
                parsePostfix()
            } finally {
                depth--
            }
        }

        private fun parsePostfix(): EvalNode {
            var node = parsePrimary()
            while (pos < tokens.size && tokens[pos] is EvalToken.Percent) {
                pos++
                val factor = node.value.divide(HUNDRED, INTERNAL_MC)
                node = EvalNode(
                    value = factor,
                    isPercentTerm = true,
                    percentFactor = factor
                )
            }
            return node
        }

        private fun parsePrimary(): EvalNode {
            if (pos >= tokens.size) throw InvalidExprException()
            return when (val tok = tokens[pos]) {
                is EvalToken.Value -> {
                    pos++
                    EvalNode(value = tok.bd)
                }
                EvalToken.LParen -> {
                    pos++
                    depth++
                    if (depth > MAX_PARSER_DEPTH) throw InvalidExprException()
                    val inner = try {
                        parseExpression()
                    } finally {
                        depth--
                    }
                    if (pos >= tokens.size || tokens[pos] !is EvalToken.RParen) {
                        throw InvalidExprException()
                    }
                    pos++
                    inner
                }
                else -> throw InvalidExprException()
            }
        }
    }
}
