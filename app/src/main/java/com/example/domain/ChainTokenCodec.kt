package com.example.domain

/**
 * Zero-dependency, versioned pure-Kotlin codec serializing a [ChainLine]'s [ExprToken] list
 * for local Room storage without requiring additional Gradle serialization plugins.
 *
 * Wire format (version 1):
 * Records separated by ASCII Unit Separator (`\u001F`); fields inside a record separated by
 * ASCII Record Separator (`\u001E`). Any control character in unexpected input is stripped.
 */
object ChainTokenCodec {

    const val CURRENT_FORMAT_VERSION = 1

    private const val TOKEN_SEP = '\u001F'
    private const val FIELD_SEP = '\u001E'

    private const val TAG_NUMBER = "N"
    private const val TAG_REF = "R"
    private const val TAG_PINNED = "P"
    private const val TAG_OP = "O"
    private const val TAG_OPEN = "("
    private const val TAG_CLOSE = ")"
    private const val TAG_PERCENT = "%"

    fun encode(tokens: List<ExprToken>): String {
        if (tokens.isEmpty()) return ""
        return tokens.joinToString(TOKEN_SEP.toString()) { token ->
            val safeId = sanitizeField(token.id)
            when (token) {
                is ExprToken.NumberLiteral -> "$TAG_NUMBER$FIELD_SEP$safeId$FIELD_SEP${sanitizeField(token.rawDigits)}"
                is ExprToken.LineRef -> "$TAG_REF$FIELD_SEP$safeId$FIELD_SEP${sanitizeField(token.sourceLineId)}"
                is ExprToken.PinnedValue -> "$TAG_PINNED$FIELD_SEP$safeId$FIELD_SEP${sanitizeField(token.rawCanonicalValue)}"
                is ExprToken.Operator -> "$TAG_OP$FIELD_SEP$safeId$FIELD_SEP${token.symbol}"
                is ExprToken.OpenParen -> "$TAG_OPEN$FIELD_SEP$safeId"
                is ExprToken.CloseParen -> "$TAG_CLOSE$FIELD_SEP$safeId"
                is ExprToken.Percent -> "$TAG_PERCENT$FIELD_SEP$safeId"
            }
        }
    }

    fun decode(payload: String, formatVersion: Int = CURRENT_FORMAT_VERSION): List<ExprToken> {
        if (payload.isEmpty() || formatVersion < 1) return emptyList()
        val result = ArrayList<ExprToken>()
        for (record in payload.split(TOKEN_SEP)) {
            if (record.isEmpty()) continue
            val parts = record.split(FIELD_SEP)
            val tag = parts.getOrNull(0) ?: continue
            val id = parts.getOrNull(1)?.takeIf { it.isNotEmpty() } ?: ChainIds.next()
            val token: ExprToken? = when (tag) {
                TAG_NUMBER -> parts.getOrNull(2)?.let { ExprToken.NumberLiteral(id = id, rawDigits = it) }
                TAG_REF -> parts.getOrNull(2)?.takeIf { it.isNotEmpty() }?.let {
                    ExprToken.LineRef(id = id, sourceLineId = it)
                }
                TAG_PINNED -> parts.getOrNull(2)?.takeIf { it.isNotEmpty() }?.let {
                    ExprToken.PinnedValue(id = id, rawCanonicalValue = it)
                }
                TAG_OP -> parts.getOrNull(2)?.firstOrNull()?.takeIf { isValidOp(it) }?.let {
                    ExprToken.Operator(id = id, symbol = it)
                }
                TAG_OPEN -> ExprToken.OpenParen(id = id)
                TAG_CLOSE -> ExprToken.CloseParen(id = id)
                TAG_PERCENT -> ExprToken.Percent(id = id)
                else -> null
            }
            if (token != null) result.add(token)
        }
        return result
    }

    private fun sanitizeField(raw: String): String =
        raw.filter { it != TOKEN_SEP && it != FIELD_SEP }

    private fun isValidOp(ch: Char): Boolean =
        ch == NumberFormatter.CHAR_PLUS ||
            ch == NumberFormatter.CHAR_MINUS ||
            ch == NumberFormatter.CHAR_MULTIPLY ||
            ch == NumberFormatter.CHAR_DIVIDE
}
