package com.example.domain

import com.example.domain.NumberFormatter.CHAR_DIVIDE
import com.example.domain.NumberFormatter.CHAR_MINUS
import com.example.domain.NumberFormatter.CHAR_MULTIPLY
import com.example.domain.NumberFormatter.CHAR_PLUS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChainTokenCodecTest {

    @Test
    fun roundTrip_preservesAllTokenTypesAndIds() {
        val original = listOf(
            ExprToken.OpenParen(id = "p1"),
            ExprToken.NumberLiteral(id = "n1", rawDigits = "-12345.6789"),
            ExprToken.Operator(id = "o1", symbol = CHAR_PLUS),
            ExprToken.LineRef(id = "r1", sourceLineId = "line_alpha"),
            ExprToken.CloseParen(id = "p2"),
            ExprToken.Operator(id = "o2", symbol = CHAR_MULTIPLY),
            ExprToken.PinnedValue(id = "pin1", rawCanonicalValue = "3.1415926535"),
            ExprToken.Operator(id = "o3", symbol = CHAR_DIVIDE),
            ExprToken.NumberLiteral(id = "n2", rawDigits = "100"),
            ExprToken.Percent(id = "pct1"),
            ExprToken.Operator(id = "o4", symbol = CHAR_MINUS),
            ExprToken.NumberLiteral(id = "n3", rawDigits = "0.0001")
        )

        val encoded = ChainTokenCodec.encode(original)
        val decoded = ChainTokenCodec.decode(encoded, ChainTokenCodec.CURRENT_FORMAT_VERSION)

        assertEquals(original, decoded)
    }

    @Test
    fun emptyList_encodesAndDecodesToEmpty() {
        assertEquals("", ChainTokenCodec.encode(emptyList()))
        assertTrue(ChainTokenCodec.decode("").isEmpty())
    }

    @Test
    fun malformedOrUnknownRecords_areSafelySkippedWithoutThrowing() {
        val corrupt = "UNKNOWN\u001Efoo\u001Ebar\u001FO\u001Eo1\u001E?\u001FR\u001Er1\u001E\u001FN\u001En_ok\u001E42"
        val decoded = ChainTokenCodec.decode(corrupt)
        assertEquals(1, decoded.size)
        assertEquals(ExprToken.NumberLiteral(id = "n_ok", rawDigits = "42"), decoded.first())
    }

    @Test
    fun olderUnsupportedFormatVersion_returnsEmptySafely() {
        val encoded = ChainTokenCodec.encode(listOf(ExprToken.NumberLiteral(id = "n1", rawDigits = "10")))
        assertTrue(ChainTokenCodec.decode(encoded, formatVersion = 0).isEmpty())
    }
}
