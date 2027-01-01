package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.min

/**
 * Complete catalog of custom double-shot rounded vector glyphs covering every single keycap
 * character in Recall (digits, multi-character keys, operators, clear states, memory row,
 * parentheses, plus/minus, and backspace).
 */
enum class KeycapGlyph {
    // Digits
    ZERO,
    ONE,
    TWO,
    THREE,
    FOUR,
    FIVE,
    SIX,
    SEVEN,
    EIGHT,
    NINE,
    DOUBLE_ZERO,
    DECIMAL,

    // Clear states
    ALL_CLEAR,
    CLEAR,

    // Secondary utility keys (both settings options)
    PARENTHESES,
    PLUS_MINUS,

    // Operators & modifier
    PERCENT,
    DIVIDE,
    MULTIPLY,
    MINUS,
    PLUS,
    EQUALS,

    // Memory function row
    MEMORY_CLEAR,
    MEMORY_ADD,
    MEMORY_MINUS,
    MEMORY_RECALL,

    // Action icon
    BACKSPACE;

    val isWidePair: Boolean
        get() = when (this) {
            DOUBLE_ZERO,
            ALL_CLEAR,
            PARENTHESES,
            PLUS_MINUS,
            MEMORY_CLEAR,
            MEMORY_ADD,
            MEMORY_MINUS,
            MEMORY_RECALL -> true
            else -> false
        }

    companion object {
        fun forDigit(digit: Char): KeycapGlyph = when (digit) {
            '0' -> ZERO
            '1' -> ONE
            '2' -> TWO
            '3' -> THREE
            '4' -> FOUR
            '5' -> FIVE
            '6' -> SIX
            '7' -> SEVEN
            '8' -> EIGHT
            else -> NINE
        }
    }
}

/**
 * Renders any [KeycapGlyph] as a uniform, thick, rounded-stroke Compose vector path so every
 * character on the Tactile Keycap keyboard shares one cohesive double-shot molded geometry.
 */
@Composable
fun KeycapVectorGlyph(
    glyph: KeycapGlyph,
    color: Color,
    modifier: Modifier = Modifier,
    decimalSeparatorLegend: Char? = null
) {
    val fillFraction = if (glyph.isWidePair) 0.72f else 0.56f
    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            val virtualW = if (glyph.isWidePair) 144f else 100f
            val virtualH = 100f
            val scale = min((w * fillFraction) / virtualW, (h * fillFraction) / virtualH)
            val tx = (w - virtualW * scale) * 0.5f
            val ty = (h - virtualH * scale) * 0.5f
            val strokeWidth = if (glyph.isWidePair) 9.8f else 11.5f
            val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)

            withTransform({
                translate(left = tx, top = ty)
                scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
            }) {
                drawKeycapGlyph(glyph, color, strokeWidth, stroke, decimalSeparatorLegend)
            }

            if (decimalSeparatorLegend != null && glyph != KeycapGlyph.DECIMAL) {
                drawDecimalLegendVector(
                    separator = decimalSeparatorLegend,
                    color = color.copy(alpha = 0.78f),
                    canvasW = w,
                    canvasH = h
                )
            }
        }
    }
}

private fun DrawScope.drawKeycapGlyph(
    glyph: KeycapGlyph,
    color: Color,
    sw: Float,
    stroke: Stroke,
    decimalSeparatorLegend: Char? = null
) {
    when (glyph) {
        KeycapGlyph.ZERO -> drawDigit0(cx = 50f, cy = 50f, halfW = 20f, halfH = 31f, color = color, stroke = stroke)
        KeycapGlyph.ONE -> drawDigit1(color, stroke)
        KeycapGlyph.TWO -> drawDigit2(color, stroke)
        KeycapGlyph.THREE -> drawDigit3(color, stroke)
        KeycapGlyph.FOUR -> drawDigit4(color, stroke)
        KeycapGlyph.FIVE -> drawDigit5(color, stroke)
        KeycapGlyph.SIX -> drawDigit6(color, stroke)
        KeycapGlyph.SEVEN -> drawDigit7(color, stroke)
        KeycapGlyph.EIGHT -> drawDigit8(color, stroke)
        KeycapGlyph.NINE -> drawDigit9(color, stroke)
        KeycapGlyph.DOUBLE_ZERO -> {
            drawDigit0(cx = 43f, cy = 50f, halfW = 20f, halfH = 30f, color = color, stroke = stroke)
            drawDigit0(cx = 101f, cy = 50f, halfW = 20f, halfH = 30f, color = color, stroke = stroke)
        }
        KeycapGlyph.DECIMAL -> {
            val sep = decimalSeparatorLegend ?: '.'
            if (sep == ',') {
                val r = sw * 0.92f
                drawCircle(color = color, radius = r, center = Offset(50f, 64f))
                val comma = Path().apply {
                    moveTo(52.5f, 64f)
                    quadraticTo(56f, 78f, 43f, 88f)
                }
                drawPath(comma, color = color, style = Stroke(width = sw * 0.92f, cap = StrokeCap.Round))
            } else {
                drawCircle(color = color, radius = sw * 1.02f, center = Offset(50f, 70f))
            }
        }
        KeycapGlyph.CLEAR -> drawLetterC(cx = 52f, cy = 50f, halfW = 22f, halfH = 30f, color = color, stroke = stroke)
        KeycapGlyph.ALL_CLEAR -> {
            drawLetterA(cx = 42f, cy = 50f, halfW = 21f, halfH = 30f, color = color, stroke = stroke)
            drawLetterC(cx = 102f, cy = 50f, halfW = 21f, halfH = 30f, color = color, stroke = stroke)
        }
        KeycapGlyph.PARENTHESES -> {
            val leftParen = Path().apply {
                moveTo(56f, 18f)
                cubicTo(36f, 34f, 36f, 66f, 56f, 82f)
            }
            val rightParen = Path().apply {
                moveTo(88f, 18f)
                cubicTo(108f, 34f, 108f, 66f, 88f, 82f)
            }
            drawPath(leftParen, color = color, style = stroke)
            drawPath(rightParen, color = color, style = stroke)
        }
        KeycapGlyph.PLUS_MINUS -> {
            // Diagonal divider slash
            drawLine(color, Offset(88f, 20f), Offset(56f, 80f), strokeWidth = sw * 0.90f, cap = StrokeCap.Round)
            // Small upper-left plus
            val pSw = sw * 0.85f
            drawLine(color, Offset(24f, 34f), Offset(54f, 34f), strokeWidth = pSw, cap = StrokeCap.Round)
            drawLine(color, Offset(39f, 19f), Offset(39f, 49f), strokeWidth = pSw, cap = StrokeCap.Round)
            // Small lower-right minus
            drawLine(color, Offset(90f, 68f), Offset(120f, 68f), strokeWidth = pSw, cap = StrokeCap.Round)
        }
        KeycapGlyph.PLUS -> {
            drawLine(color, Offset(21f, 50f), Offset(79f, 50f), strokeWidth = sw * 1.08f, cap = StrokeCap.Round)
            drawLine(color, Offset(50f, 21f), Offset(50f, 79f), strokeWidth = sw * 1.08f, cap = StrokeCap.Round)
        }
        KeycapGlyph.MINUS -> {
            drawLine(color, Offset(21f, 50f), Offset(79f, 50f), strokeWidth = sw * 1.08f, cap = StrokeCap.Round)
        }
        KeycapGlyph.MULTIPLY -> {
            drawLine(color, Offset(26f, 26f), Offset(74f, 74f), strokeWidth = sw * 1.06f, cap = StrokeCap.Round)
            drawLine(color, Offset(74f, 26f), Offset(26f, 74f), strokeWidth = sw * 1.06f, cap = StrokeCap.Round)
        }
        KeycapGlyph.DIVIDE -> {
            drawLine(color, Offset(20f, 50f), Offset(80f, 50f), strokeWidth = sw * 1.06f, cap = StrokeCap.Round)
            val r = sw * 0.68f
            drawCircle(color = color, radius = r, center = Offset(50f, 26f))
            drawCircle(color = color, radius = r, center = Offset(50f, 74f))
        }
        KeycapGlyph.EQUALS -> {
            drawLine(color, Offset(20f, 36f), Offset(80f, 36f), strokeWidth = sw * 1.08f, cap = StrokeCap.Round)
            drawLine(color, Offset(20f, 64f), Offset(80f, 64f), strokeWidth = sw * 1.08f, cap = StrokeCap.Round)
        }
        KeycapGlyph.PERCENT -> {
            val pctSw = sw * 0.90f
            drawLine(color, Offset(26f, 76f), Offset(74f, 24f), strokeWidth = pctSw, cap = StrokeCap.Round)
            val ringStroke = Stroke(width = pctSw * 0.92f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawCircle(color = color, radius = 12.5f, center = Offset(30f, 31f), style = ringStroke)
            drawCircle(color = color, radius = 12.5f, center = Offset(70f, 69f), style = ringStroke)
        }
        KeycapGlyph.MEMORY_CLEAR -> {
            drawLowerM(left = 18f, top = 34f, width = 56f, bottom = 74f, color = color, stroke = stroke)
            drawLowerC(cx = 109f, cy = 54f, halfW = 16f, halfH = 20f, color = color, stroke = stroke)
        }
        KeycapGlyph.MEMORY_ADD -> {
            drawLowerM(left = 16f, top = 34f, width = 56f, bottom = 74f, color = color, stroke = stroke)
            val pSw = sw * 0.92f
            drawLine(color, Offset(92f, 54f), Offset(128f, 54f), strokeWidth = pSw, cap = StrokeCap.Round)
            drawLine(color, Offset(110f, 36f), Offset(110f, 72f), strokeWidth = pSw, cap = StrokeCap.Round)
        }
        KeycapGlyph.MEMORY_MINUS -> {
            drawLowerM(left = 16f, top = 34f, width = 56f, bottom = 74f, color = color, stroke = stroke)
            drawLine(color, Offset(92f, 54f), Offset(128f, 54f), strokeWidth = sw * 0.92f, cap = StrokeCap.Round)
        }
        KeycapGlyph.MEMORY_RECALL -> {
            drawLowerM(left = 22f, top = 34f, width = 56f, bottom = 74f, color = color, stroke = stroke)
            drawLowerR(left = 98f, top = 34f, right = 124f, bottom = 74f, color = color, stroke = stroke)
        }
        KeycapGlyph.BACKSPACE -> {
            val outline = Path().apply {
                moveTo(15f, 50f)
                lineTo(36f, 24f)
                lineTo(82f, 24f)
                quadraticTo(90f, 24f, 90f, 32f)
                lineTo(90f, 68f)
                quadraticTo(90f, 76f, 82f, 76f)
                lineTo(36f, 76f)
                close()
            }
            drawPath(outline, color = color, style = stroke)
            val xSw = sw * 0.88f
            drawLine(color, Offset(49f, 39f), Offset(71f, 61f), strokeWidth = xSw, cap = StrokeCap.Round)
            drawLine(color, Offset(71f, 39f), Offset(49f, 61f), strokeWidth = xSw, cap = StrokeCap.Round)
        }
    }
}

private fun DrawScope.drawDecimalLegendVector(
    separator: Char,
    color: Color,
    canvasW: Float,
    canvasH: Float
) {
    val dotR = (min(canvasW, canvasH) * 0.056f).coerceIn(2.6f, 6.2f)
    val cx = canvasW - (canvasW * 0.21f)
    val cy = canvasH - (canvasH * 0.22f)
    if (separator == ',') {
        val comma = Path().apply {
            moveTo(cx + dotR * 0.25f, cy - dotR * 0.2f)
            quadraticTo(cx + dotR * 0.7f, cy + dotR * 1.15f, cx - dotR * 0.75f, cy + dotR * 2.15f)
        }
        drawCircle(color = color, radius = dotR * 0.88f, center = Offset(cx, cy - dotR * 0.25f))
        drawPath(comma, color = color, style = Stroke(width = dotR * 1.05f, cap = StrokeCap.Round))
    } else {
        drawCircle(color = color, radius = dotR, center = Offset(cx, cy))
    }
}

private fun DrawScope.drawDigit0(
    cx: Float,
    cy: Float,
    halfW: Float,
    halfH: Float,
    color: Color,
    stroke: Stroke
) {
    drawRoundRect(
        color = color,
        topLeft = Offset(cx - halfW, cy - halfH),
        size = Size(halfW * 2f, halfH * 2f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(halfW, halfW),
        style = stroke
    )
}

private fun DrawScope.drawDigit1(color: Color, stroke: Stroke) {
    val path = Path().apply {
        moveTo(36f, 32f)
        lineTo(54f, 19f)
        lineTo(54f, 81f)
    }
    drawPath(path, color = color, style = stroke)
}

private fun DrawScope.drawDigit2(color: Color, stroke: Stroke) {
    val path = Path().apply {
        moveTo(29f, 35f)
        cubicTo(29f, 18f, 71f, 16f, 71f, 35f)
        cubicTo(71f, 49f, 52f, 59f, 29f, 81f)
        lineTo(72f, 81f)
    }
    drawPath(path, color = color, style = stroke)
}

private fun DrawScope.drawDigit3(color: Color, stroke: Stroke) {
    val path = Path().apply {
        moveTo(31f, 26f)
        cubicTo(42f, 14f, 70f, 17f, 70f, 34f)
        cubicTo(70f, 46f, 58f, 49f, 44f, 49f)
        cubicTo(61f, 49f, 72f, 53f, 72f, 66f)
        cubicTo(72f, 83f, 41f, 86f, 29f, 73f)
    }
    drawPath(path, color = color, style = stroke)
}

private fun DrawScope.drawDigit4(color: Color, stroke: Stroke) {
    val path = Path().apply {
        moveTo(62f, 81f)
        lineTo(62f, 19f)
        lineTo(27f, 61f)
        lineTo(74f, 61f)
    }
    drawPath(path, color = color, style = stroke)
}

private fun DrawScope.drawDigit5(color: Color, stroke: Stroke) {
    val path = Path().apply {
        moveTo(68f, 20f)
        lineTo(35f, 20f)
        lineTo(32f, 47f)
        cubicTo(40f, 40f, 71f, 40f, 71f, 62f)
        cubicTo(71f, 82f, 42f, 86f, 29f, 74f)
    }
    drawPath(path, color = color, style = stroke)
}

private fun DrawScope.drawDigit6(color: Color, stroke: Stroke) {
    val path = Path().apply {
        moveTo(64f, 21f)
        cubicTo(39f, 26f, 29f, 42f, 29f, 61f)
        cubicTo(29f, 85f, 71f, 86f, 71f, 62f)
        cubicTo(71f, 43f, 37f, 40f, 29f, 59f)
    }
    drawPath(path, color = color, style = stroke)
}

private fun DrawScope.drawDigit7(color: Color, stroke: Stroke) {
    val path = Path().apply {
        moveTo(28f, 20f)
        lineTo(72f, 20f)
        lineTo(42f, 81f)
    }
    drawPath(path, color = color, style = stroke)
}

private fun DrawScope.drawDigit8(color: Color, stroke: Stroke) {
    drawOval(
        color = color,
        topLeft = Offset(33f, 19f),
        size = Size(34f, 29f),
        style = stroke
    )
    drawOval(
        color = color,
        topLeft = Offset(29f, 48f),
        size = Size(42f, 33f),
        style = stroke
    )
}

private fun DrawScope.drawDigit9(color: Color, stroke: Stroke) {
    val path = Path().apply {
        moveTo(36f, 79f)
        cubicTo(61f, 74f, 71f, 58f, 71f, 39f)
        cubicTo(71f, 15f, 29f, 14f, 29f, 38f)
        cubicTo(29f, 57f, 63f, 60f, 71f, 41f)
    }
    drawPath(path, color = color, style = stroke)
}

private fun DrawScope.drawLetterA(
    cx: Float,
    cy: Float,
    halfW: Float,
    halfH: Float,
    color: Color,
    stroke: Stroke
) {
    val path = Path().apply {
        moveTo(cx - halfW, cy + halfH)
        lineTo(cx, cy - halfH)
        lineTo(cx + halfW, cy + halfH)
        moveTo(cx - halfW * 0.56f, cy + halfH * 0.34f)
        lineTo(cx + halfW * 0.56f, cy + halfH * 0.34f)
    }
    drawPath(path, color = color, style = stroke)
}

private fun DrawScope.drawLetterC(
    cx: Float,
    cy: Float,
    halfW: Float,
    halfH: Float,
    color: Color,
    stroke: Stroke
) {
    val rect = Rect(left = cx - halfW, top = cy - halfH, right = cx + halfW, bottom = cy + halfH)
    val path = Path().apply {
        arcTo(rect = rect, startAngleDegrees = -42f, sweepAngleDegrees = -276f, forceMoveTo = true)
    }
    drawPath(path, color = color, style = stroke)
}

private fun DrawScope.drawLowerC(
    cx: Float,
    cy: Float,
    halfW: Float,
    halfH: Float,
    color: Color,
    stroke: Stroke
) {
    val rect = Rect(left = cx - halfW, top = cy - halfH, right = cx + halfW, bottom = cy + halfH)
    val path = Path().apply {
        arcTo(rect = rect, startAngleDegrees = -40f, sweepAngleDegrees = -280f, forceMoveTo = true)
    }
    drawPath(path, color = color, style = stroke)
}

private fun DrawScope.drawLowerM(
    left: Float,
    top: Float,
    width: Float,
    bottom: Float,
    color: Color,
    stroke: Stroke
) {
    val mid = left + width * 0.5f
    val right = left + width
    val path = Path().apply {
        moveTo(left, bottom)
        lineTo(left, top)
        moveTo(left, top + 14f)
        cubicTo(left + 4f, top - 2f, mid - 2f, top - 2f, mid, top + 16f)
        lineTo(mid, bottom)
        moveTo(mid, top + 14f)
        cubicTo(mid + 4f, top - 2f, right - 2f, top - 2f, right, top + 16f)
        lineTo(right, bottom)
    }
    drawPath(path, color = color, style = stroke)
}

private fun DrawScope.drawLowerR(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    color: Color,
    stroke: Stroke
) {
    val path = Path().apply {
        moveTo(left, bottom)
        lineTo(left, top)
        moveTo(left, top + 18f)
        cubicTo(left + 5f, top, right - 6f, top - 1f, right, top + 8f)
    }
    drawPath(path, color = color, style = stroke)
}
