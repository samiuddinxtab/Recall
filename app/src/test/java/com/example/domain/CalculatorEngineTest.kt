package com.example.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.util.Locale

class CalculatorEngineTest {

    private val engine = CalculatorEngine()

    private fun evalFormatted(
        expr: String,
        precision: DecimalPrecision = DecimalPrecision.AUTO,
        style: SeparatorStyle = SeparatorStyle.NONE
    ): String {
        val result = engine.evaluate(expr)
        assertTrue("Expected success for '$expr' but got $result", result is CalculationResult.Success)
        val value = (result as CalculationResult.Success).value
        return NumberFormatter.formatResult(value, precision, style, Locale.US)
    }

    @Test
    fun decimalPrecision_zeroPointOnePlusZeroPointTwoEqualsZeroPointThree() {
        assertEquals("0.3", evalFormatted("0.1+0.2"))
    }

    @Test
    fun operatorPrecedence_twoPlusThreeTimesFourEqualsFourteen() {
        assertEquals("14", evalFormatted("2+3×4"))
        assertEquals("10", evalFormatted("20−20÷2"))
    }

    @Test
    fun parentheses_groupedEvaluation() {
        assertEquals("20", evalFormatted("(2+3)×4"))
    }

    @Test
    fun parentheses_autoClosesUnmatchedOpeningParens() {
        assertEquals("((2+3))", engine.autoCloseParentheses("((2+3"))
        assertEquals("5", evalFormatted("((2+3"))
    }

    @Test
    fun percent_phoneCalculatorSemantics() {
        assertEquals("220", evalFormatted("200+10%"))
        assertEquals("20", evalFormatted("200×10%"))
        assertEquals("0.5", evalFormatted("50%"))
        assertEquals("180", evalFormatted("200−10%"))
        assertEquals("2000", evalFormatted("200÷10%"))
    }

    @Test
    fun divisionByZero_returnsError() {
        assertEquals(
            CalculationResult.Error(CalculationError.DIVIDE_BY_ZERO),
            engine.evaluate("5÷0")
        )
        assertEquals(
            CalculationResult.Error(CalculationError.DIVIDE_BY_ZERO),
            engine.evaluate("0÷0")
        )
    }

    @Test
    fun duplicateOperators_collapsesFivePlusPlusThreeToFivePlusThree() {
        assertEquals("5+3", engine.normalizeInput("5++3"))
        assertEquals("8", evalFormatted("5++3"))

        var expr = ""
        expr = engine.appendDigit(expr, '5')
        expr = engine.appendOperator(expr, '+')
        expr = engine.appendOperator(expr, '+')
        expr = engine.appendDigit(expr, '3')
        assertEquals("5+3", expr)
        assertEquals("8", evalFormatted(expr))
    }

    @Test
    fun decimal_blocksSecondDotInSameNumber() {
        var expr = ""
        expr = engine.appendDigit(expr, '1')
        expr = engine.appendDecimal(expr)
        expr = engine.appendDigit(expr, '2')
        expr = engine.appendDecimal(expr)
        expr = engine.appendDigit(expr, '3')
        assertEquals("1.23", expr)
        assertEquals("0.", engine.appendDecimal(""))
        assertEquals("5+0.", engine.appendDecimal("5+"))
    }

    @Test
    fun doubleNegation_evaluatesToPositiveFive() {
        assertEquals("5", evalFormatted("-(-5)"))
        assertEquals("5", evalFormatted("−(−5)"))
    }

    @Test
    fun scientificNotation_largeProductUsesScientificNotation() {
        val result = evalFormatted("999999999999×999999999999")
        assertTrue("Expected scientific notation for huge product, got '$result'", result.contains("E+"))
        assertEquals("9.99999999998E+23", result)
    }

    @Test
    fun repeatingDecimal_oneDividedByThreeShowsTwelveDigits() {
        assertEquals("0.333333333333", evalFormatted("1÷3"))
    }

    @Test
    fun doubleZero_avoidsLeadingZerosAndExtendsValidNumbers() {
        assertEquals("0", engine.appendDoubleZero(""))
        assertEquals("0", engine.appendDoubleZero("0"))
        assertEquals("5+0", engine.appendDoubleZero("5+"))
        assertEquals("500", engine.appendDoubleZero("5"))
        assertEquals("1200", engine.appendDoubleZero("12"))
        assertEquals("0.00", engine.appendDoubleZero("0."))
        assertEquals("5+100", engine.appendDoubleZero("5+1"))
    }

    @Test
    fun chainedEquals_repeatsLastOperation() {
        val op = engine.extractRepeatedOperation("5+3")
        assertNotNull(op)
        val first = (engine.evaluate("5+3") as CalculationResult.Success).value
        val second = (engine.applyRepeatedOperation(first, op!!) as CalculationResult.Success).value
        val third = (engine.applyRepeatedOperation(second, op) as CalculationResult.Success).value
        assertEquals("8", NumberFormatter.formatResult(first, separatorStyle = SeparatorStyle.NONE))
        assertEquals("11", NumberFormatter.formatResult(second, separatorStyle = SeparatorStyle.NONE))
        assertEquals("14", NumberFormatter.formatResult(third, separatorStyle = SeparatorStyle.NONE))
    }

    @Test
    fun pasteSanitizer_stripsLettersCurrencyAndNormalizesSeparators() {
        assertEquals("1234.56+78.90", NumberFormatter.sanitizePasteInput("$1,234.56 + €78.90", Locale.US))
        assertEquals("1234.56", NumberFormatter.sanitizePasteInput("USD 1.234,56", Locale.GERMANY))
        assertEquals("25×4÷2", NumberFormatter.sanitizePasteInput("25 * 4 / 2", Locale.US))
    }

    @Test
    fun formatting_respectsPrecisionAndSeparatorStyles() {
        val bd = BigDecimal("14000.5")
        assertEquals("14,000.5", NumberFormatter.formatResult(bd, DecimalPrecision.AUTO, SeparatorStyle.COMMA))
        assertEquals("14,000.50", NumberFormatter.formatResult(bd, DecimalPrecision.FIXED_2, SeparatorStyle.COMMA))
        assertEquals("14.000,50", NumberFormatter.formatResult(bd, DecimalPrecision.FIXED_2, SeparatorStyle.PERIOD))
        assertEquals("14000.5000", NumberFormatter.formatResult(bd, DecimalPrecision.FIXED_4, SeparatorStyle.NONE))
    }

    @Test
    fun formatting_supportsWholeAndUpToPrecisionModes() {
        val sample = BigDecimal("37375.9565217")
        assertEquals("37,376", NumberFormatter.formatResult(sample, DecimalPrecision.WHOLE, SeparatorStyle.INDIAN))
        assertEquals("37,375.96", NumberFormatter.formatResult(sample, DecimalPrecision.UP_TO_2, SeparatorStyle.INDIAN))
        assertEquals("37,375.957", NumberFormatter.formatResult(sample, DecimalPrecision.UP_TO_3, SeparatorStyle.INDIAN))

        // Clean integers stay clutter-free under UP_TO_2 / UP_TO_3 while FIXED_2 pads
        val whole = BigDecimal("4")
        assertEquals("4", NumberFormatter.formatResult(whole, DecimalPrecision.WHOLE, SeparatorStyle.INDIAN))
        assertEquals("4", NumberFormatter.formatResult(whole, DecimalPrecision.UP_TO_2, SeparatorStyle.INDIAN))
        assertEquals("4", NumberFormatter.formatResult(whole, DecimalPrecision.UP_TO_3, SeparatorStyle.INDIAN))
        assertEquals("4.00", NumberFormatter.formatResult(whole, DecimalPrecision.FIXED_2, SeparatorStyle.INDIAN))

        // Negative tiny values round cleanly to positive zero without "-0"
        assertEquals("0", NumberFormatter.formatResult(BigDecimal("-0.001"), DecimalPrecision.UP_TO_2, SeparatorStyle.INDIAN))
        assertEquals("0.00", NumberFormatter.formatResult(BigDecimal("-0.001"), DecimalPrecision.FIXED_2, SeparatorStyle.INDIAN))

        // Huge numbers still use scientific notation under UP_TO_2
        assertEquals(
            "9.99999999998E+23",
            evalFormatted("999999999999×999999999999", precision = DecimalPrecision.UP_TO_2)
        )
    }

    @Test
    fun edgeCases_loneDecimalAndEmptyParensReturnInvalidExpression() {
        assertEquals(
            CalculationResult.Error(CalculationError.INVALID_EXPRESSION),
            engine.evaluate(".")
        )
        assertEquals(
            CalculationResult.Error(CalculationError.INVALID_EXPRESSION),
            engine.evaluate("5×()")
        )
        assertEquals(CalculationResult.Empty, engine.evaluate("   "))
        assertEquals(CalculationResult.Empty, engine.evaluate("−"))
    }

    @Test
    fun edgeCases_stackedPercentAndNegativeParenthesizedSubtraction() {
        assertEquals("0.005", evalFormatted("50%%"))
        assertEquals("15", evalFormatted("10−(−5)"))
        assertEquals("5", evalFormatted("10+(−5)"))
        assertEquals("−15", evalFormatted("5×−3"))
    }

    @Test
    fun edgeCases_scientificNotationGuardsAgainstDigitAndDecimalCorruption() {
        assertEquals("1.23E+15×2", engine.appendDigit("1.23E+15", '2'))
        assertEquals("1.23E+15×0", engine.appendDoubleZero("1.23E+15"))
        assertEquals("1.23E+15×0.", engine.appendDecimal("1.23E+15"))
        assertEquals("9.99999999998E+23", NumberFormatter.sanitizePasteInput("9.99999999998E+23", Locale.US))
        assertEquals("1.5E-10", NumberFormatter.sanitizePasteInput("1.5e-10", Locale.US))
        assertEquals("1.5E-10", NumberFormatter.sanitizePasteInput("1.5e−10", Locale.US))
    }

    @Test
    fun edgeCases_hugeExponentOverflowDoesNotReportDivideByZero() {
        val result = engine.evaluate("1E+2147483647×1E+2147483647")
        assertTrue(
            "Expected OVERFLOW or INVALID_EXPRESSION, got $result",
            result == CalculationResult.Error(CalculationError.OVERFLOW) ||
                result == CalculationResult.Error(CalculationError.INVALID_EXPRESSION)
        )
        // Also ensure formatting a value slightly past Int.MAX_VALUE exponent uses Long math cleanly
        val hugeSuccess = engine.evaluate("1E+2147483647×10") as CalculationResult.Success
        val formatted = NumberFormatter.formatResult(hugeSuccess.value, DecimalPrecision.AUTO, SeparatorStyle.NONE, Locale.US)
        assertEquals("1E+2147483648", formatted)
    }

    @Test
    fun edgeCases_hugePasteInputIsBoundedSafely() {
        val hugePaste = "9".repeat(5000)
        val sanitized = NumberFormatter.sanitizePasteInput(hugePaste, Locale.US)
        assertTrue("Sanitized paste should be capped", sanitized.length <= 2048)
    }

    @Test
    fun indianFormat_groupsThreeThenTwoDigits() {
        assertEquals("999", NumberFormatter.formatResult(BigDecimal("999"), DecimalPrecision.AUTO, SeparatorStyle.INDIAN))
        assertEquals("1,000", NumberFormatter.formatResult(BigDecimal("1000"), DecimalPrecision.AUTO, SeparatorStyle.INDIAN))
        assertEquals("5,24,895", NumberFormatter.formatResult(BigDecimal("524895"), DecimalPrecision.AUTO, SeparatorStyle.INDIAN))
        assertEquals("1,23,45,678.9", NumberFormatter.formatResult(BigDecimal("12345678.9"), DecimalPrecision.AUTO, SeparatorStyle.INDIAN))
        assertEquals("−5,24,895.50", NumberFormatter.formatResult(BigDecimal("-524895.5"), DecimalPrecision.FIXED_2, SeparatorStyle.INDIAN))
        assertEquals("5,24,895+10,000", NumberFormatter.formatExpression("524895+10000", SeparatorStyle.INDIAN))
        assertEquals("5,24,895", NumberFormatter.formatResult(BigDecimal("524895"), DecimalPrecision.AUTO, SeparatorStyle.LOCALE, Locale.forLanguageTag("en-IN")))
    }

    @Test
    fun formatExpressionForDisplay_insertsHairSpacesAndBreakHintsOnlyAroundBinaryOperators() {
        val zwsp = NumberFormatter.CHAR_ZERO_WIDTH_SPACE
        val hair = NumberFormatter.CHAR_HAIR_SPACE
        val formatted = NumberFormatter.formatExpression("59684+65932−6593×(5−3)+50%÷2", SeparatorStyle.INDIAN)
        val display = NumberFormatter.formatExpressionForDisplay(formatted)
        assertEquals(
            "59,684$zwsp$hair+$hair" +
                "65,932$zwsp$hair−$hair" +
                "6,593$zwsp$hair×$hair(5$zwsp$hair−$hair" +
                "3)$zwsp$hair+$hair" +
                "50%$zwsp$hair÷$hair" +
                "2",
            display
        )
        // Unary minus and scientific notation remain tight
        assertEquals("−5", NumberFormatter.formatExpressionForDisplay("−5"))
        assertEquals("(−5)", NumberFormatter.formatExpressionForDisplay("(−5)"))
        assertEquals("5$zwsp$hair×$hair−3", NumberFormatter.formatExpressionForDisplay("5×−3"))
        assertEquals("1.5E+12", NumberFormatter.formatExpressionForDisplay("1.5E+12"))
        assertEquals("0,5", NumberFormatter.formatExpressionForDisplay("0,5"))
        // Paste sanitizer strips invisible display spacing cleanly
        assertEquals("59684+65932−6593×(5−3)+50%÷2", NumberFormatter.sanitizePasteInput(display, Locale.US))
    }

    @Test
    fun pasteSanitizer_doesNotTurnWordsWithXIntoMultiply() {
        assertEquals("500", NumberFormatter.sanitizePasteInput("Tax: 500", Locale.US))
        assertEquals("100", NumberFormatter.sanitizePasteInput("Expense: $100", Locale.US))
        assertEquals("2×3", NumberFormatter.sanitizePasteInput("Box 2 x 3", Locale.US))
        assertEquals("10×(5)", NumberFormatter.sanitizePasteInput("10x(5)", Locale.US))
        assertEquals("3×4", NumberFormatter.sanitizePasteInput("3X4", Locale.US))
    }

    @Test
    fun edgeCases_deepNestingAndOversizedExpressionFailGracefully() {
        val deepParens = "(".repeat(120) + "1" + ")".repeat(120)
        assertEquals(
            CalculationResult.Error(CalculationError.INVALID_EXPRESSION),
            engine.evaluate(deepParens)
        )
        val deepMinus = "−".repeat(120) + "5"
        assertEquals(
            CalculationResult.Success(BigDecimal("-5")),
            engine.evaluate(deepMinus)
        )
        val oversized = "1+".repeat(300) + "1"
        assertEquals(
            CalculationResult.Error(CalculationError.INVALID_EXPRESSION),
            engine.evaluate(oversized)
        )
    }

    @Test
    fun livePreview_ignoresStandaloneScientificLiteralsAndRespectsImplicitMultiplyLimit() {
        assertEquals(false, engine.shouldShowLivePreview("1.23E+15"))
        assertEquals(false, engine.shouldShowLivePreview("1.5E-10"))
        assertEquals(false, engine.shouldShowLivePreview("−1.5E−10"))
        assertEquals(true, engine.shouldShowLivePreview("1.5E-10+1"))

        val maxMinusOne = "1".repeat(CalculatorEngine.MAX_EXPRESSION_LENGTH - 2) + "%"
        assertEquals(maxMinusOne, engine.appendDigit(maxMinusOne, '2'))
    }

    @Test
    fun reformatResultSeparators_alignsSavedResultsWithActiveSeparatorStyle() {
        assertEquals(
            "1,23,456.78",
            NumberFormatter.reformatResultSeparators("123,456.78", SeparatorStyle.INDIAN, Locale.US)
        )
        assertEquals(
            "123.456,78",
            NumberFormatter.reformatResultSeparators("1,23,456.78", SeparatorStyle.PERIOD, Locale.GERMANY)
        )
        assertEquals(
            "123\u2009456.78",
            NumberFormatter.reformatResultSeparators("123.456,78", SeparatorStyle.SPACE, Locale.US)
        )
        assertEquals(
            "123456.78",
            NumberFormatter.reformatResultSeparators("123,456.78", SeparatorStyle.NONE, Locale.US)
        )
        assertEquals(
            "−1,23,456.50",
            NumberFormatter.reformatResultSeparators("−123456.50", SeparatorStyle.INDIAN, Locale.US)
        )
        // Preserves exact trailing decimal zeros from saved precision
        assertEquals(
            "12,345.5000",
            NumberFormatter.reformatResultSeparators("12345.5000", SeparatorStyle.COMMA, Locale.US)
        )
        // Preserves scientific notation and swaps decimal marker safely
        assertEquals(
            "9,99999999998E+23",
            NumberFormatter.reformatResultSeparators("9.99999999998E+23", SeparatorStyle.PERIOD, Locale.GERMANY)
        )
        // Non-numeric strings pass through untouched
        assertEquals(
            "Cannot divide by 0",
            NumberFormatter.reformatResultSeparators("Cannot divide by 0", SeparatorStyle.INDIAN, Locale.US)
        )
    }

    @Test
    fun appendParenthesis_smartToggleHandlesOpenCloseImplicitMultiplyAndGuards() {
        assertEquals("(", engine.appendParenthesis(""))
        assertEquals("(2+3)", engine.appendParenthesis("(2+3"))
        assertEquals("(2+3)×(", engine.appendParenthesis("(2+3)"))
        assertEquals("2×(", engine.appendParenthesis("2"))
        assertEquals("2+(", engine.appendParenthesis("2+"))
        assertEquals("2+((", engine.appendParenthesis("2+("))
        assertEquals("50%×(", engine.appendParenthesis("50%"))
        assertEquals("(50%)", engine.appendParenthesis("(50%"))
        assertEquals("((2+3))", engine.appendParenthesis("((2+3)"))
        assertEquals("0.", engine.appendParenthesis("0."))

        assertEquals("20", evalFormatted("(2+3)×4"))
        assertEquals("14", evalFormatted("2×(3+4"))

        val maxMinusOne = "1".repeat(CalculatorEngine.MAX_EXPRESSION_LENGTH - 1)
        assertEquals(maxMinusOne, engine.appendParenthesis(maxMinusOne))
    }

    @Test
    fun toggleSign_handlesEmptyStandaloneTrailingClosedNegativeAndScientific() {
        assertEquals("−", engine.toggleSign(""))
        assertEquals("", engine.toggleSign("−"))
        assertEquals("0", engine.toggleSign("0"))
        assertEquals("−0.", engine.toggleSign("0."))
        assertEquals("0.", engine.toggleSign("−0."))
        assertEquals("−5", engine.toggleSign("5"))
        assertEquals("5", engine.toggleSign("−5"))
        assertEquals("5+(−3", engine.toggleSign("5+3"))
        assertEquals("5+3", engine.toggleSign("5+(−3"))
        assertEquals("5+3", engine.toggleSign("5+(−3)"))
        assertEquals("5+(−", engine.toggleSign("5+"))
        assertEquals("5+", engine.toggleSign("5+(−"))
        assertEquals("5+(−", engine.toggleSign("5+("))
        assertEquals("5×3", engine.toggleSign("5×−3"))
        assertEquals("5×", engine.toggleSign("5×−"))
        assertEquals("−1.23E+15", engine.toggleSign("1.23E+15"))
        assertEquals("1.23E+15", engine.toggleSign("−1.23E+15"))
        assertEquals("50%×(−", engine.toggleSign("50%"))

        assertEquals("2", evalFormatted("5+(−3"))
        assertEquals("−27", evalFormatted("5+(−32"))
        assertEquals("13", evalFormatted("10−(−3"))

        val maxMinusOne = "1".repeat(CalculatorEngine.MAX_EXPRESSION_LENGTH - 1)
        assertEquals("−$maxMinusOne", engine.toggleSign(maxMinusOne))
        val maxLen = "1".repeat(CalculatorEngine.MAX_EXPRESSION_LENGTH)
        assertEquals(maxLen, engine.toggleSign(maxLen))
    }

    @Test
    fun formatResult_smallNonZeroFixedTwo_usesLocaleDecimalSeparator() {
        assertEquals(
            "0,00",
            NumberFormatter.formatResult(
                value = BigDecimal("0.0001"),
                precision = DecimalPrecision.FIXED_2,
                separatorStyle = SeparatorStyle.PERIOD,
                locale = Locale.GERMANY
            )
        )
        assertEquals(
            "0.00",
            NumberFormatter.formatResult(
                value = BigDecimal("-0.0001"),
                precision = DecimalPrecision.FIXED_2,
                separatorStyle = SeparatorStyle.COMMA,
                locale = Locale.US
            )
        )
    }

    @Test
    fun formatExpressionWithMapping_preservesMonotonicIndicesAndStripsInvisibleChars() {
        val canonical = "123456+789.5"
        val indian = NumberFormatter.formatExpressionWithMapping(canonical, SeparatorStyle.INDIAN, Locale.US)
        assertEquals("1,23,456+789.5", indian.formatted)
        assertEquals("1,23,456\u200B\u200A+\u200A789.5", indian.display)
        assertEquals("1,23,456 + 789.5", NumberFormatter.cleanForClipboard(indian.display))
        assertEquals("1,23,456+789.5", NumberFormatter.cleanForClipboard(indian.formatted))

        for (i in 0 until canonical.length) {
            assertTrue(indian.canonicalToFormatted[i] <= indian.canonicalToFormatted[i + 1])
        }
        for (i in 0 until indian.formatted.length) {
            assertTrue(indian.formattedToDisplay[i] <= indian.formattedToDisplay[i + 1])
        }
        assertEquals(canonical.length, indian.formattedToCanonical[indian.formatted.length])
        assertEquals(indian.formatted.length, indian.displayToFormatted[indian.display.length])

        // Cursor right after '+' (canonical index 7) maps before hair space or after '+' cleanly
        val plusMapped = indian.canonicalToFormatted[7]
        assertEquals(7, indian.formattedToCanonical[plusMapped])

        val german = NumberFormatter.formatExpressionWithMapping("1234.5", SeparatorStyle.LOCALE, Locale.GERMANY)
        assertEquals("1.234,5", german.formatted)
        assertEquals(german.formatted, NumberFormatter.cleanForClipboard(german.display))

        // Trailing binary operator must not emit an orphan wrap hint (\u200B) or trailing hair-space whitespace
        val zwsp = NumberFormatter.CHAR_ZERO_WIDTH_SPACE
        val hair = NumberFormatter.CHAR_HAIR_SPACE
        val trailingPlus = NumberFormatter.formatExpressionWithMapping("50000+50000+", SeparatorStyle.COMMA, Locale.US)
        assertEquals("50,000$zwsp$hair+$hair" + "50,000$hair+", trailingPlus.display)
        assertEquals("50,000 + 50,000 +", NumberFormatter.cleanForClipboard(trailingPlus.display))
        assertEquals("50000+50000+", NumberFormatter.sanitizePasteInput(trailingPlus.display, Locale.US))
        assertEquals(trailingPlus.formatted.length, trailingPlus.displayToFormatted[trailingPlus.display.length])
        assertEquals(trailingPlus.display.length, trailingPlus.formattedToDisplay[trailingPlus.formatted.length])

        // Appending a digit after the trailing '+' promotes it to a full hair-spaced, wrappable operator
        val withRightDigit = NumberFormatter.formatExpressionWithMapping("50000+50000+5", SeparatorStyle.COMMA, Locale.US)
        assertEquals("50,000$zwsp$hair+$hair" + "50,000$zwsp$hair+$hair" + "5", withRightDigit.display)
    }

    @Test
    fun cursorEditing_handlesMidExpressionAndSelectionAcrossOperatorsDigitsDecimalsParensSignAndBackspace() {
        // Insert digit mid-expression
        val digitMid = engine.insertDigitAt("12+34", 2, 2, '5')
        assertEquals("125+34", digitMid.expression)
        assertEquals(3, digitMid.cursor)

        // Replace selection with double-zero
        val doubleZeroSel = engine.insertDoubleZeroAt("12+34", 3, 5)
        assertEquals("12+0", doubleZeroSel.expression)
        assertEquals(4, doubleZeroSel.cursor)

        // Insert decimal mid-number & prevent duplicate decimal
        val decMid = engine.insertDecimalAt("123+4", 2, 2)
        assertEquals("12.3+4", decMid.expression)
        assertEquals(3, decMid.cursor)
        val dupDec = engine.insertDecimalAt("12.3+4", 1, 1)
        assertEquals("12.3+4", dupDec.expression)

        // Insert operator replacing adjacent operator cleanly
        val opReplace = engine.insertOperatorAt("12+34", 2, 2, '×')
        assertEquals("12×34", opReplace.expression)
        assertEquals(3, opReplace.cursor)

        // Wrap selected range in parentheses
        val wrapParen = engine.insertParenthesisAt("2+3×4", 0, 3)
        assertEquals("(2+3)×4", wrapParen.expression)
        assertEquals(5, wrapParen.cursor)

        // Sign toggle mid-expression
        val signMid = engine.toggleSignAt("5+3×2", 3, 3)
        assertEquals("5+(−3)×2", signMid.expression)
        val signMidUndo = engine.toggleSignAt(signMid.expression, signMid.cursor, signMid.cursor)
        assertEquals("5+3×2", signMidUndo.expression)

        // Mid-expression backspace & selection delete
        val bsMid = engine.backspaceAt("125+34", 3, 3)
        assertEquals("12+34", bsMid.expression)
        assertEquals(2, bsMid.cursor)

        val bsSel = engine.backspaceAt("125+34", 1, 4)
        assertEquals("134", bsSel.expression)
        assertEquals(1, bsSel.cursor)
    }
}
