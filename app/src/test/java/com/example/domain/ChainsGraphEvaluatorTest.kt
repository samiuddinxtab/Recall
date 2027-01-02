package com.example.domain

import com.example.domain.NumberFormatter.CHAR_DIVIDE
import com.example.domain.NumberFormatter.CHAR_MINUS
import com.example.domain.NumberFormatter.CHAR_MULTIPLY
import com.example.domain.NumberFormatter.CHAR_PLUS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.util.Locale

class ChainsGraphEvaluatorTest {

    private fun num(raw: String, id: String = ChainIds.next()) = ExprToken.NumberLiteral(id = id, rawDigits = raw)
    private fun op(ch: Char, id: String = ChainIds.next()) = ExprToken.Operator(id = id, symbol = ch)
    private fun ref(sourceId: String, id: String = ChainIds.next()) = ExprToken.LineRef(id = id, sourceLineId = sourceId)

    @Test
    fun starterSheet_evaluatesLinkAndCascadesUpstreamEdits() {
        val starter = ChainsGraphEvaluator.createStarterSheet("Example", "Base", "Total")
        assertEquals(2, starter.lines.size)
        assertEquals(0, BigDecimal("15").compareTo(starter.lines[0].evaluatedValue))
        assertEquals(0, BigDecimal("115").compareTo(starter.lines[1].evaluatedValue))

        // Edit line 1: 10 + 5 -> 10 + 7; dependent line 2 cascades automatically to 117
        val l1Edited = starter.lines[0].copy(
            tokens = listOf(num("10"), op(CHAR_PLUS), num("7"))
        )
        val cascaded = ChainsGraphEvaluator.evaluateSheet(
            lines = listOf(l1Edited, starter.lines[1]),
            displayPrecision = DecimalPrecision.UP_TO_2,
            separatorStyle = SeparatorStyle.COMMA,
            locale = Locale.US
        )
        assertEquals(0, BigDecimal("17").compareTo(cascaded.lines[0].evaluatedValue))
        assertEquals(0, BigDecimal("117").compareTo(cascaded.lines[1].evaluatedValue))
        assertEquals("117", cascaded.lines[1].formattedResult)
        assertEquals(1, cascaded.edges.size)
        assertEquals(starter.lines[0].id, cascaded.edges[0].fromLineId)
        assertEquals(starter.lines[1].id, cascaded.edges[0].toLineId)
    }

    @Test
    fun negativeLineReference_evaluatesWithoutStringCollapseBug() {
        val l1 = ChainLine(id = "l1", tokens = listOf(num("0"), op(CHAR_MINUS), num("5"))) // -5
        val l2 = ChainLine(id = "l2", tokens = listOf(num("10"), op(CHAR_MINUS), ref("l1"))) // 10 - (-5) = 15
        val l3 = ChainLine(id = "l3", tokens = listOf(ref("l1"), op(CHAR_MULTIPLY), ref("l1"))) // (-5) * (-5) = 25

        val res = ChainsGraphEvaluator.evaluateSheet(listOf(l1, l2, l3), locale = Locale.US)
        assertEquals(0, BigDecimal("-5").compareTo(res.lines[0].evaluatedValue))
        assertEquals(0, BigDecimal("15").compareTo(res.lines[1].evaluatedValue))
        assertEquals(0, BigDecimal("25").compareTo(res.lines[2].evaluatedValue))
    }

    @Test
    fun deepRepeatingDecimalChain_succeedsWithNoStringLengthCap() {
        val lines = mutableListOf<ChainLine>()
        lines.add(ChainLine(id = "l0", tokens = listOf(num("1"), op(CHAR_DIVIDE), num("3"))))
        for (i in 1..20) {
            lines.add(ChainLine(id = "l$i", tokens = listOf(ref("l${i - 1}"), op(CHAR_MULTIPLY), num("1"))))
        }
        val res = ChainsGraphEvaluator.evaluateSheet(lines, DecimalPrecision.FIXED_4, SeparatorStyle.COMMA, Locale.US)
        val leaf = res.lines.last()
        assertTrue(leaf.isEvaluated)
        assertEquals(CalculationError.NONE, leaf.error)
        assertEquals("0.3333", leaf.formattedResult)
    }

    @Test
    fun diamondDag_evaluatesTopologicallyOnceWithConsistentValues() {
        val l1 = ChainLine(id = "l1", tokens = listOf(num("10")))
        val l2 = ChainLine(id = "l2", tokens = listOf(ref("l1"), op(CHAR_PLUS), num("5"))) // 15
        val l3 = ChainLine(id = "l3", tokens = listOf(ref("l1"), op(CHAR_MULTIPLY), num("2"))) // 20
        val l4 = ChainLine(id = "l4", tokens = listOf(ref("l2"), op(CHAR_PLUS), ref("l3"))) // 35

        // Deliberately supply in reverse order to prove topological sorting
        val res = ChainsGraphEvaluator.evaluateSheet(listOf(l4, l3, l2, l1), locale = Locale.US)
        val byId = res.lines.associateBy { it.id }
        assertEquals(0, BigDecimal("35").compareTo(byId["l4"]!!.evaluatedValue))
        assertEquals(4, res.edges.size)
        assertTrue(res.cyclicLineIds.isEmpty())
    }

    @Test
    fun wouldCreateCycle_blocksDirectAndIndirectLoops() {
        val l1 = ChainLine(id = "l1", tokens = listOf(num("10")))
        val l2 = ChainLine(id = "l2", tokens = listOf(ref("l1"), op(CHAR_PLUS), num("2")))
        val l3 = ChainLine(id = "l3", tokens = listOf(ref("l2"), op(CHAR_PLUS), num("3")))
        val all = listOf(l1, l2, l3)

        assertTrue(ChainsGraphEvaluator.wouldCreateCycle(all, targetLineId = "l1", sourceLineId = "l1"))
        assertTrue(ChainsGraphEvaluator.wouldCreateCycle(all, targetLineId = "l1", sourceLineId = "l2"))
        assertTrue(ChainsGraphEvaluator.wouldCreateCycle(all, targetLineId = "l1", sourceLineId = "l3"))
        assertTrue(ChainsGraphEvaluator.wouldCreateCycle(all, targetLineId = "l2", sourceLineId = "l3"))
        assertFalse(ChainsGraphEvaluator.wouldCreateCycle(all, targetLineId = "l3", sourceLineId = "l1"))
    }

    @Test
    fun upstreamDivideByZero_propagatesAndRecoversCleanly() {
        val l1 = ChainLine(id = "l1", tokens = listOf(num("10"), op(CHAR_DIVIDE), num("0")))
        val l2 = ChainLine(id = "l2", tokens = listOf(ref("l1"), op(CHAR_PLUS), num("5")))

        val broken = ChainsGraphEvaluator.evaluateSheet(listOf(l1, l2), locale = Locale.US)
        assertEquals(CalculationError.DIVIDE_BY_ZERO, broken.lines[0].error)
        assertNull(broken.lines[0].evaluatedValue)
        assertTrue(broken.lines[1].hasUpstreamError)
        assertNull(broken.lines[1].evaluatedValue)

        // Fix upstream -> downstream recovers immediately
        val fixedL1 = l1.copy(tokens = listOf(num("10"), op(CHAR_DIVIDE), num("2")))
        val recovered = ChainsGraphEvaluator.evaluateSheet(listOf(fixedL1, l2), locale = Locale.US)
        assertFalse(recovered.lines[1].hasUpstreamError)
        assertEquals(CalculationError.NONE, recovered.lines[1].error)
        assertEquals(0, BigDecimal("10").compareTo(recovered.lines[1].evaluatedValue))
    }

    @Test
    fun lineRoundingMode_feedsRoundedValueDownstreamAndMarksApprox() {
        val l1 = ChainLine(
            id = "l1",
            tokens = listOf(num("10"), op(CHAR_DIVIDE), num("3")),
            roundingMode = ChainRoundingMode.DECIMALS_2
        )
        val l2 = ChainLine(
            id = "l2",
            tokens = listOf(ref("l1"), op(CHAR_MULTIPLY), num("3"))
        )
        val res = ChainsGraphEvaluator.evaluateSheet(
            listOf(l1, l2),
            displayPrecision = DecimalPrecision.FIXED_4,
            separatorStyle = SeparatorStyle.COMMA,
            locale = Locale.US
        )
        assertTrue(res.lines[0].wasRounded)
        assertEquals("3.33", res.lines[0].formattedResult)
        assertEquals(0, BigDecimal("9.99").compareTo(res.lines[1].evaluatedValue))
    }

    @Test
    fun deleteLineAndPinDependents_bakesLastValidValueIntoPinnedToken() {
        val l1 = ChainLine(id = "l1", tokens = listOf(num("10"), op(CHAR_PLUS), num("5")))
        val l2 = ChainLine(id = "l2", tokens = listOf(ref("l1", id = "r1"), op(CHAR_PLUS), num("100")))
        val evaluated = ChainsGraphEvaluator.evaluateSheet(listOf(l1, l2), locale = Locale.US)

        val deleted = ChainsGraphEvaluator.deleteLineAndPinDependents(evaluated.lines, "l1")
        assertEquals(1, deleted.pinnedCount)
        assertEquals(1, deleted.lines.size)
        val pinned = deleted.lines.first().tokens.first()
        assertTrue(pinned is ExprToken.PinnedValue)
        assertEquals("15", (pinned as ExprToken.PinnedValue).rawCanonicalValue)

        val reEval = ChainsGraphEvaluator.evaluateSheet(deleted.lines, locale = Locale.US)
        assertEquals(0, BigDecimal("115").compareTo(reEval.lines.first().evaluatedValue))
    }

    @Test
    fun percentSemantics_matchPhoneCalculatorBehavior() {
        val pctLine = ChainLine(id = "p", tokens = listOf(num("10")))
        val total = ChainLine(
            id = "t",
            tokens = listOf(num("200"), op(CHAR_PLUS), ref("p"), ExprToken.Percent())
        )
        val res = ChainsGraphEvaluator.evaluateSheet(listOf(pctLine, total), locale = Locale.US)
        assertEquals(0, BigDecimal("220").compareTo(res.lines[1].evaluatedValue))
    }

    @Test
    fun cursorMapping_handlesAllSeparatorStylesAccurately() {
        val indian = ChainsGraphEvaluator.mapNumberTokenForCursor("1234567", SeparatorStyle.INDIAN, Locale.US)
        assertEquals("12,34,567", indian.formatted)
        assertEquals(indian.canonical.length + 1, indian.canonicalToFormatted.size)
        assertNotNull(indian.formattedToCanonical)

        val period = ChainsGraphEvaluator.mapNumberTokenForCursor("12345", SeparatorStyle.PERIOD, Locale.GERMANY)
        assertEquals("12.345", period.formatted)

        val space = ChainsGraphEvaluator.mapNumberTokenForCursor("12345", SeparatorStyle.SPACE, Locale.US)
        assertEquals("12\u2009345", space.formatted)

        val none = ChainsGraphEvaluator.mapNumberTokenForCursor("12345", SeparatorStyle.NONE, Locale.US)
        assertEquals("12345", none.formatted)
    }
}
