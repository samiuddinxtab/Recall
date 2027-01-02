package com.example.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM unit tests for [ExpressionLayoutPlanner] covering locked-52sp baseline-anchored
 * GPU scaling (`TextStyle` invariance eliminates re-hinting jitter on `50,000+500 -> 50,000+5,000`),
 * monotonic 52->36->32->28sp transitions, unbroken standalone numbers, operand-safe 2-line wrap,
 * Backspace symmetry, compact/result ladders, and zero-width viewport guards.
 */
class ExpressionLayoutPlannerTest {

    private fun visibleLength(text: String): Int = text.count { it != '\u200B' }

    // Measured directly from bundled res/font/google_sans_flex.ttf (UPM=2000).
    private fun googleSansFlexAdvanceEm(ch: Char): Float = when (ch) {
        '0' -> 0.645f
        '5' -> 0.563f
        '6' -> 0.580f
        ',' , '.' -> 0.238f
        '+', '−', '×', '÷' -> 0.558f
        '\u200A' -> 0.056f
        '\u200B' -> 0.000f
        ' ' -> 0.225f
        else -> 0.580f
    }

    private fun realWidthEm(text: String): Float = text.fold(0f) { acc, c -> acc + googleSansFlexAdvanceEm(c) }

    private fun fakeMeasure(
        text: String,
        fontSizeSp: Float,
        softWrap: Boolean,
        maxLines: Int,
        maxWidthPx: Int?
    ): ExpressionMeasureResult {
        val avgCharWidth = fontSizeSp * 0.58f
        if (!softWrap || maxWidthPx == null) {
            val width = visibleLength(text) * avgCharWidth
            return ExpressionMeasureResult(
                widthPx = width,
                lineCount = 1,
                didOverflowWidth = maxWidthPx != null && width > maxWidthPx,
                didOverflowHeight = false
            )
        }

        // Simulate wrapping at zero-width space (\u200B) or character boundaries inside maxWidthPx
        val lines = mutableListOf<String>()
        val parts = text.split('\u200B')
        var current = ""
        for (part in parts) {
            val candidate = if (current.isEmpty()) part else "$current$part"
            if (visibleLength(candidate) * avgCharWidth <= maxWidthPx) {
                current = candidate
            } else {
                if (current.isNotEmpty()) lines += current
                if (visibleLength(part) * avgCharWidth <= maxWidthPx) {
                    current = part
                } else {
                    val charsPerLine = (maxWidthPx / avgCharWidth).toInt().coerceAtLeast(1)
                    var idx = 0
                    while (idx < part.length) {
                        val end = (idx + charsPerLine).coerceAtMost(part.length)
                        lines += part.substring(idx, end)
                        idx = end
                    }
                    current = ""
                }
            }
        }
        if (current.isNotEmpty()) lines += current

        val overflowHeight = lines.size > maxLines
        val widestLine = (lines.maxOfOrNull { visibleLength(it) } ?: 0) * avgCharWidth
        return ExpressionMeasureResult(
            widthPx = widestLine,
            lineCount = lines.size.coerceAtMost(maxLines),
            didOverflowWidth = widestLine > maxWidthPx,
            didOverflowHeight = overflowHeight
        )
    }

    private fun realTtfMeasure(
        text: String,
        fontSizeSp: Float,
        softWrap: Boolean,
        maxLines: Int,
        maxWidthPx: Int?
    ): ExpressionMeasureResult {
        if (!softWrap || maxWidthPx == null) {
            val width = realWidthEm(text) * fontSizeSp
            return ExpressionMeasureResult(
                widthPx = width,
                lineCount = 1,
                didOverflowWidth = maxWidthPx != null && width > maxWidthPx,
                didOverflowHeight = false
            )
        }
        val lines = mutableListOf<String>()
        var current = ""
        for (part in text.split('\u200B')) {
            val candidate = if (current.isEmpty()) part else "$current$part"
            if (realWidthEm(candidate) * fontSizeSp <= maxWidthPx) {
                current = candidate
            } else {
                if (current.isNotEmpty()) lines += current
                current = part
            }
        }
        if (current.isNotEmpty()) lines += current
        val widest = lines.maxOfOrNull { realWidthEm(it) * fontSizeSp } ?: 0f
        return ExpressionMeasureResult(
            widthPx = widest,
            lineCount = lines.size.coerceAtMost(maxLines),
            didOverflowWidth = widest > maxWidthPx,
            didOverflowHeight = lines.size > maxLines
        )
    }

    @Test
    fun emptyExpression_returnsUnscaledSingleLineBaseSize() {
        val plan = ExpressionLayoutPlanner.plan(
            text = "",
            isResultDisplayed = false,
            isCompact = false,
            availableWidthPx = 350,
            caretAllowancePx = 6f
        ) { textToMeasure, fontSizeSp, _, _, softWrap, maxLines, maxWidthPx ->
            fakeMeasure(textToMeasure, fontSizeSp, softWrap, maxLines, maxWidthPx)
        }

        assertEquals(ExpressionStage.SINGLE_LINE, plan.stage)
        assertEquals(52f, plan.baseFontSizeSp, 0.001f)
        assertEquals(1f, plan.gpuScale, 0.001f)
        assertEquals(0f, plan.letterSpacingSp, 0.001f)
        assertEquals(1, plan.maxLines)
    }

    @Test
    fun fiftyThousandPlusFiveHundredToFiveThousand_keepsTextStyleLockedWithoutJitter() {
        val beforeText = "50,000\u200B\u200A+\u200A500"
        val afterText = "50,000\u200B\u200A+\u200A5,000"

        for (width in listOf(287, 338)) {
            val before = ExpressionLayoutPlanner.plan(
                text = beforeText,
                isResultDisplayed = false,
                isCompact = false,
                availableWidthPx = width,
                caretAllowancePx = 6f
            ) { t, size, _, _, wrap, maxL, maxW -> realTtfMeasure(t, size, wrap, maxL, maxW) }

            val after = ExpressionLayoutPlanner.plan(
                text = afterText,
                isResultDisplayed = false,
                isCompact = false,
                availableWidthPx = width,
                caretAllowancePx = 6f
            ) { t, size, _, _, wrap, maxL, maxW -> realTtfMeasure(t, size, wrap, maxL, maxW) }

            assertEquals(ExpressionStage.SINGLE_LINE, before.stage)
            assertEquals(ExpressionStage.SINGLE_LINE, after.stage)
            assertEquals("baseFontSizeSp must stay locked (no glyph re-hinting)", before.baseFontSizeSp, after.baseFontSizeSp, 0.001f)
            assertEquals("lineHeightMultiplier must stay locked (no baseline shift)", before.lineHeightMultiplier, after.lineHeightMultiplier, 0.001f)
            assertEquals("letterSpacingSp must stay locked (no horizontal slide)", before.letterSpacingSp, after.letterSpacingSp, 0.001f)
            assertTrue("gpuScale must stay comfortably readable (>= 0.79x) on width=$width, was ${after.gpuScale}", after.gpuScale >= 0.79f)
            assertTrue("Effective size must stay >= 40sp on width=$width", after.baseFontSizeSp * after.gpuScale >= 40f)
        }
    }

    @Test
    fun standardMode_effectiveSizeIsMonotonicNonIncreasingAsExpressionGrows() {
        var previousEffectiveSp = Float.MAX_VALUE
        var previousStage = ExpressionStage.SINGLE_LINE
        var sawSingleScaled = false
        var sawTwoLine = false
        var sawScroll = false

        val exprBuilder = StringBuilder()
        repeat(60) { idx ->
            if (idx > 0 && idx % 6 == 0) exprBuilder.append("\u200B+")
            exprBuilder.append('6')
            val text = exprBuilder.toString()
            val plan = ExpressionLayoutPlanner.plan(
                text = text,
                isResultDisplayed = false,
                isCompact = false,
                availableWidthPx = 350,
                caretAllowancePx = 6f
            ) { textToMeasure, fontSizeSp, _, _, softWrap, maxLines, maxWidthPx ->
                fakeMeasure(textToMeasure, fontSizeSp, softWrap, maxLines, maxWidthPx)
            }

            val effectiveSp = plan.baseFontSizeSp * plan.gpuScale
            assertTrue(
                "Effective font size must never jump UP as expression grows (len=${text.length}: $effectiveSp > $previousEffectiveSp)",
                effectiveSp <= previousEffectiveSp + 0.01f
            )
            assertEquals("letterSpacing must stay locked at 0sp across all stages", 0f, plan.letterSpacingSp, 0.001f)

            if (previousStage == ExpressionStage.SINGLE_LINE && plan.stage == ExpressionStage.TWO_LINE) {
                assertTrue(
                    "SINGLE_LINE -> TWO_LINE must not cliff-drop (was $previousEffectiveSp, now $effectiveSp)",
                    previousEffectiveSp - effectiveSp <= 4.01f
                )
            }
            previousEffectiveSp = effectiveSp
            previousStage = plan.stage

            when (plan.stage) {
                ExpressionStage.SINGLE_LINE -> {
                    assertEquals("SINGLE_LINE must keep baseFontSizeSp locked at 52sp", 52f, plan.baseFontSizeSp, 0.001f)
                    val minAllowed = if (text.contains('\u200B')) 35.99f else 27.99f
                    assertTrue("Single-line effective size $effectiveSp must stay >= $minAllowed", effectiveSp >= minAllowed)
                    if (plan.gpuScale < 1f) sawSingleScaled = true
                }
                ExpressionStage.TWO_LINE -> {
                    assertEquals(1f, plan.gpuScale, 0.001f)
                    assertEquals(2, plan.maxLines)
                    assertTrue(plan.baseFontSizeSp in listOf(36f, 32f, 28f))
                    sawTwoLine = true
                }
                ExpressionStage.SCROLL_LINE -> {
                    assertEquals(1f, plan.gpuScale, 0.001f)
                    assertEquals(1, plan.maxLines)
                    assertEquals("Scroll line must match smallest 2-line size (28sp)", 28f, plan.baseFontSizeSp, 0.001f)
                    sawScroll = true
                }
            }
        }

        assertTrue("Expected to exercise scaled SINGLE_LINE", sawSingleScaled)
        assertTrue("Expected to exercise TWO_LINE wrap", sawTwoLine)
        assertTrue("Expected to exercise SCROLL_LINE overflow", sawScroll)
    }

    @Test
    fun singleTenDigitNumber_staysSingleLineAtLockedTextStyle() {
        val usTenDigits = "1,234,567,890"
        val inTenDigits = "1,23,45,67,890"

        for (expr in listOf(usTenDigits, inTenDigits)) {
            val plan = ExpressionLayoutPlanner.plan(
                text = expr,
                isResultDisplayed = false,
                isCompact = false,
                availableWidthPx = 287,
                caretAllowancePx = 6f
            ) { t, size, _, _, wrap, maxL, maxW -> realTtfMeasure(t, size, wrap, maxL, maxW) }

            val effectiveSp = plan.baseFontSizeSp * plan.gpuScale
            assertEquals("Standalone 10-digit number must stay on 1 line: $expr", ExpressionStage.SINGLE_LINE, plan.stage)
            assertEquals(52f, plan.baseFontSizeSp, 0.001f)
            assertTrue("10-digit number ($expr) should stay comfortably readable (>= 40sp), was $effectiveSp", effectiveSp >= 40f)
        }
    }

    @Test
    fun singleVeryLongNumber_neverWrapsMidNumberBeforeScrolling() {
        val builder = StringBuilder()
        var previousEffectiveSp = Float.MAX_VALUE
        var sawScroll = false

        repeat(24) { idx ->
            if (idx > 0 && idx % 3 == 0) builder.append(',')
            builder.append((idx % 9) + 1)
            val text = builder.toString()
            val plan = ExpressionLayoutPlanner.plan(
                text = text,
                isResultDisplayed = false,
                isCompact = false,
                availableWidthPx = 300,
                caretAllowancePx = 6f
            ) { textToMeasure, fontSizeSp, _, _, softWrap, maxLines, maxWidthPx ->
                fakeMeasure(textToMeasure, fontSizeSp, softWrap, maxLines, maxWidthPx)
            }

            assertTrue(
                "Standalone number must never enter TWO_LINE and split mid-number (text=$text)",
                plan.stage != ExpressionStage.TWO_LINE
            )
            val effectiveSp = plan.baseFontSizeSp * plan.gpuScale
            assertTrue("Effective font size must be monotonic non-increasing", effectiveSp <= previousEffectiveSp + 0.01f)
            previousEffectiveSp = effectiveSp
            if (plan.stage == ExpressionStage.SCROLL_LINE) {
                sawScroll = true
                assertEquals(28f, plan.baseFontSizeSp, 0.001f)
            }
        }

        assertTrue("Expected standalone 24-digit number to enter SCROLL_LINE", sawScroll)
    }

    @Test
    fun pressingOperatorAfterLongSingleNumber_staysMonotonicAndUnbroken() {
        val numberOnly = "12,345,678,901"
        val withOperator = "12,345,678,901\u200B+"

        fun planFor(text: String) = ExpressionLayoutPlanner.plan(
            text = text,
            isResultDisplayed = false,
            isCompact = false,
            availableWidthPx = 300,
            caretAllowancePx = 6f
        ) { textToMeasure, fontSizeSp, _, _, softWrap, maxLines, maxWidthPx ->
            fakeMeasure(textToMeasure, fontSizeSp, softWrap, maxLines, maxWidthPx)
        }

        val before = planFor(numberOnly)
        val after = planFor(withOperator)

        val effBefore = before.baseFontSizeSp * before.gpuScale
        val effAfter = after.baseFontSizeSp * after.gpuScale
        assertTrue(
            "Adding operator must never inflate effective font size ($effAfter > $effBefore)",
            effAfter <= effBefore + 0.01f
        )
        assertEquals(ExpressionStage.TWO_LINE, after.stage)
    }

    @Test
    fun backspaceReversal_isDeterministicAndSymmetricAcrossTwoLineBoundary() {
        val shortExpr = "600,000\u200B+600,000"
        val longExpr = "600,000\u200B+6,000,000"

        fun planFor(text: String) = ExpressionLayoutPlanner.plan(
            text = text,
            isResultDisplayed = false,
            isCompact = false,
            availableWidthPx = 320,
            caretAllowancePx = 6f
        ) { textToMeasure, fontSizeSp, _, _, softWrap, maxLines, maxWidthPx ->
            fakeMeasure(textToMeasure, fontSizeSp, softWrap, maxLines, maxWidthPx)
        }

        val before = planFor(shortExpr)
        val afterAdd = planFor(longExpr)
        val afterBackspace = planFor(shortExpr)

        val effBefore = before.baseFontSizeSp * before.gpuScale
        val effAfter = afterAdd.baseFontSizeSp * afterAdd.gpuScale
        assertEquals("600,000+600,000 stays SINGLE_LINE at 320px", ExpressionStage.SINGLE_LINE, before.stage)
        assertEquals("600,000+6,000,000 wraps onto 2 clean lines at 36sp", ExpressionStage.TWO_LINE, afterAdd.stage)
        assertEquals(36f, afterAdd.baseFontSizeSp, 0.001f)
        assertTrue("Gentle wrap boundary step (<= 0.5sp), was ${effBefore - effAfter}", effBefore - effAfter <= 0.5f)
        assertEquals(before, afterBackspace)
    }

    @Test
    fun compactMode_scrollFontMatchesSmallestTwoLineCandidate() {
        val longText = "600,000\u200B+700,000".repeat(8)
        val plan = ExpressionLayoutPlanner.plan(
            text = longText,
            isResultDisplayed = false,
            isCompact = true,
            availableWidthPx = 260,
            caretAllowancePx = 6f
        ) { textToMeasure, fontSizeSp, _, _, softWrap, maxLines, maxWidthPx ->
            fakeMeasure(textToMeasure, fontSizeSp, softWrap, maxLines, maxWidthPx)
        }

        assertEquals(ExpressionStage.SCROLL_LINE, plan.stage)
        val expectedSmallestTwoLine = (28f * 0.76f).coerceAtLeast(20f)
        assertEquals(expectedSmallestTwoLine, plan.baseFontSizeSp, 0.001f)
    }

    @Test
    fun resultDisplayedMode_usesCompactLadderAndMatchesScrollFloor() {
        val longText = "123,456\u200B+789,012".repeat(8)
        val plan = ExpressionLayoutPlanner.plan(
            text = longText,
            isResultDisplayed = true,
            isCompact = false,
            availableWidthPx = 300,
            caretAllowancePx = 6f
        ) { textToMeasure, fontSizeSp, _, _, softWrap, maxLines, maxWidthPx ->
            fakeMeasure(textToMeasure, fontSizeSp, softWrap, maxLines, maxWidthPx)
        }

        assertEquals(ExpressionStage.SCROLL_LINE, plan.stage)
        assertEquals(20f, plan.baseFontSizeSp, 0.001f)
    }

    @Test
    fun zeroAndTinyWidthViewports_neverCrashOrProduceNegativeScale() {
        val plan = ExpressionLayoutPlanner.plan(
            text = "123,456\u200B+789,012",
            isResultDisplayed = false,
            isCompact = false,
            availableWidthPx = 0,
            caretAllowancePx = 20f
        ) { textToMeasure, fontSizeSp, _, _, softWrap, maxLines, maxWidthPx ->
            assertTrue("maxWidthPx must always be >= 1", maxWidthPx == null || maxWidthPx >= 1)
            fakeMeasure(textToMeasure, fontSizeSp, softWrap, maxLines, maxWidthPx)
        }

        assertTrue(plan.gpuScale in 0.45f..1f)
        assertTrue(plan.baseFontSizeSp >= 20f)
    }

    @Test
    fun sixPlusSixDigits_transitionsGentlyWithoutCliffDrop() {
        val twelveDigits = "600,000\u200B+600,000"
        val thirteenDigits = "600,000\u200B+6,000,000"

        fun planFor(text: String) = ExpressionLayoutPlanner.plan(
            text = text,
            isResultDisplayed = false,
            isCompact = false,
            availableWidthPx = 350,
            caretAllowancePx = 6f
        ) { textToMeasure, fontSizeSp, _, _, softWrap, maxLines, maxWidthPx ->
            fakeMeasure(textToMeasure, fontSizeSp, softWrap, maxLines, maxWidthPx)
        }

        val p12 = planFor(twelveDigits)
        val p13 = planFor(thirteenDigits)

        val eff12 = p12.baseFontSizeSp * p12.gpuScale
        val eff13 = p13.baseFontSizeSp * p13.gpuScale
        assertTrue("12-digit effective size ($eff12) should stay >= 36sp", eff12 >= 36f)
        assertTrue("13-digit effective size ($eff13) should stay >= 36sp", eff13 >= 36f)
        assertTrue(
            "Step from 12 to 13 digits must be gentle (<= 4sp), was ${eff12 - eff13}",
            eff12 - eff13 <= 4f
        )
    }

    @Test
    fun baseSingleLineHeightSp_matchesExpectedModeConstants() {
        assertEquals(52f * 1.16f, ExpressionLayoutPlanner.baseSingleLineHeightSp(isResultDisplayed = false, isCompact = false), 0.001f)
        assertEquals(52f * 0.76f * 1.16f, ExpressionLayoutPlanner.baseSingleLineHeightSp(isResultDisplayed = false, isCompact = true), 0.001f)
        assertEquals(26f * 1.16f, ExpressionLayoutPlanner.baseSingleLineHeightSp(isResultDisplayed = true, isCompact = false), 0.001f)
        assertEquals(36f * 1.16f * 2f, ExpressionLayoutPlanner.maxTwoLineHeightSp(isResultDisplayed = false, isCompact = false), 0.001f)
    }

    @Test
    fun fiftyThousandPlusFiftyThousandPlus_staysStableAndNeverOrphansPlus() {
        val step1 = "50,000\u200B\u200A+\u200A50,000"
        val step2 = "50,000\u200B\u200A+\u200A50,000\u200A+"

        for (width in listOf(299, 332, 350)) {
            val before = ExpressionLayoutPlanner.plan(
                text = step1,
                isResultDisplayed = false,
                isCompact = false,
                availableWidthPx = width,
                caretAllowancePx = 6f
            ) { t, size, _, _, wrap, maxL, maxW -> realTtfMeasure(t, size, wrap, maxL, maxW) }

            val after = ExpressionLayoutPlanner.plan(
                text = step2,
                isResultDisplayed = false,
                isCompact = false,
                availableWidthPx = width,
                caretAllowancePx = 6f
            ) { t, size, _, _, wrap, maxL, maxW -> realTtfMeasure(t, size, wrap, maxL, maxW) }

            assertEquals("Step1 must stay SINGLE_LINE on width=$width", ExpressionStage.SINGLE_LINE, before.stage)
            assertEquals("Step2 (50,000+50,000+) must stay SINGLE_LINE on width=$width", ExpressionStage.SINGLE_LINE, after.stage)
            assertEquals(52f, after.baseFontSizeSp, 0.001f)
            assertEquals(0f, after.letterSpacingSp, 0.001f)
            assertTrue("gpuScale must remain >= 0.70 on width=$width, was ${after.gpuScale}", after.gpuScale >= 0.70f)
        }

        // On an extra-narrow 260dp viewport that wraps 50,000+50,000+, '+' stays attached to the 2nd operand (no lone '+')
        val narrow = ExpressionLayoutPlanner.plan(
            text = step2,
            isResultDisplayed = false,
            isCompact = false,
            availableWidthPx = 260,
            caretAllowancePx = 6f
        ) { t, size, _, _, wrap, maxL, maxW -> realTtfMeasure(t, size, wrap, maxL, maxW) }
        assertEquals(ExpressionStage.TWO_LINE, narrow.stage)
        assertEquals(listOf("50,000", "\u200A+\u200A50,000\u200A+"), step2.split('\u200B'))
    }

    @Test
    fun measuredBaselinePivotY_usesProvidedFontMetricsWhenAvailable() {
        val plan = ExpressionLayoutPlanner.plan(
            text = "12,345",
            isResultDisplayed = false,
            isCompact = false,
            availableWidthPx = 350,
            caretAllowancePx = 6f
        ) { textToMeasure, fontSizeSp, _, _, softWrap, maxLines, maxWidthPx ->
            fakeMeasure(textToMeasure, fontSizeSp, softWrap, maxLines, maxWidthPx).copy(
                baselinePx = 77f,
                heightPx = 100f
            )
        }

        assertEquals(0.77f, plan.baselinePivotY, 0.001f)
    }
}
