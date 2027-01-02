package com.example.domain

import java.math.BigDecimal
import java.util.UUID

/**
 * Generates compact unique identifiers for Chains sheets, lines, and expression tokens.
 */
object ChainIds {
    fun next(): String = UUID.randomUUID().toString().replace("-", "").take(12)
}

/**
 * Rounding policy applied to a line's evaluated value before display and downstream propagation.
 */
enum class ChainRoundingMode {
    EXACT,
    DECIMALS_2,
    WHOLE
}

/**
 * Typed expression token inside a reactive [ChainLine].
 * Representing formulas structurally eliminates regex parsing bugs across grouping separators,
 * negative line references, drag-and-drop replacements, and in-number cursor editing.
 */
sealed interface ExprToken {
    val id: String

    data class NumberLiteral(
        override val id: String = ChainIds.next(),
        val rawDigits: String
    ) : ExprToken

    data class LineRef(
        override val id: String = ChainIds.next(),
        val sourceLineId: String
    ) : ExprToken

    data class PinnedValue(
        override val id: String = ChainIds.next(),
        val rawCanonicalValue: String
    ) : ExprToken

    data class Operator(
        override val id: String = ChainIds.next(),
        val symbol: Char
    ) : ExprToken

    data class OpenParen(
        override val id: String = ChainIds.next()
    ) : ExprToken

    data class CloseParen(
        override val id: String = ChainIds.next()
    ) : ExprToken

    data class Percent(
        override val id: String = ChainIds.next()
    ) : ExprToken
}

/**
 * Directed dependency edge from an upstream line's output to a specific downstream [ExprToken.LineRef].
 */
data class ChainDependencyEdge(
    val fromLineId: String,
    val toLineId: String,
    val toTokenId: String
)

/**
 * A single reactive calculation line inside a [ChainSheet].
 */
data class ChainLine(
    val id: String = ChainIds.next(),
    val position: Int = 0,
    val label: String = "",
    val tokens: List<ExprToken> = emptyList(),
    val roundingMode: ChainRoundingMode = ChainRoundingMode.EXACT,
    val evaluatedValue: BigDecimal? = null,
    val rawValueBeforeRounding: BigDecimal? = null,
    val wasRounded: Boolean = false,
    val formattedResult: String = "",
    val error: CalculationError = CalculationError.NONE,
    val hasUpstreamError: Boolean = false
) {
    val isEvaluated: Boolean get() = evaluatedValue != null && error == CalculationError.NONE && !hasUpstreamError
}

/**
 * A named, locally persisted reactive calculation sheet containing ordered [ChainLine] items.
 */
data class ChainSheet(
    val id: String = ChainIds.next(),
    val title: String,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val lines: List<ChainLine> = emptyList()
)

/**
 * Outcome of evaluating all lines in a [ChainSheet] in topological order.
 */
data class ChainEvaluationResult(
    val lines: List<ChainLine>,
    val edges: List<ChainDependencyEdge>,
    val cyclicLineIds: Set<String> = emptySet()
)

/**
 * Result of removing a line while preserving dependent formulas by pinning its last known value.
 */
data class ChainLineDeleteResult(
    val lines: List<ChainLine>,
    val pinnedCount: Int
)

/**
 * Bidirectional offset mapping for editing a single [ExprToken.NumberLiteral] inside the
 * enlarged cursor strip while displaying locale/style thousands separators.
 */
data class NumberCursorMapping(
    val canonical: String,
    val formatted: String,
    val canonicalToFormatted: IntArray,
    val formattedToCanonical: IntArray
)
