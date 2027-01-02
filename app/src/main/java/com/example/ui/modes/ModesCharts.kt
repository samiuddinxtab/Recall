package com.example.ui.modes

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.domain.modes.DateTimeSolvers
import com.example.domain.modes.FinancialSolvers
import com.example.ui.theme.LocalCalculatorKeyColors
import com.example.ui.theme.TabularFeatures
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Colorblind-safe Principal vs Interest horizontal breakdown bar with diagonal hatch pattern
 * on the interest segment and direct percentage labels (no legend jumping required).
 */
@Composable
fun LoanBreakdownBar(
    principalShare: Float,
    modifier: Modifier = Modifier
) {
    val keyColors = LocalCalculatorKeyColors.current
    val animatedShare by animateFloatAsState(
        targetValue = principalShare.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 300f),
        label = "loan_principal_share"
    )
    val principalPct = (animatedShare * 100f).roundToInt()
    val interestPct = 100 - principalPct
    val principalColor = keyColors.linkAccent
    val interestColor = MaterialTheme.colorScheme.secondary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = "Principal $principalPct percent, Interest $interestPct percent"
            },
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
                .clip(RoundedCornerShape(9.dp))
        ) {
            drawRoundRect(
                color = trackColor,
                size = size,
                cornerRadius = CornerRadius(9.dp.toPx(), 9.dp.toPx())
            )
            val splitX = size.width * animatedShare
            if (splitX > 0f) {
                drawRect(
                    color = principalColor,
                    topLeft = Offset.Zero,
                    size = Size(splitX, size.height)
                )
            }
            if (splitX < size.width) {
                drawRect(
                    color = interestColor.copy(alpha = 0.85f),
                    topLeft = Offset(splitX, 0f),
                    size = Size(size.width - splitX, size.height)
                )
                // Diagonal hatching for colorblind-safe pattern distinction
                clipRect(left = splitX, top = 0f, right = size.width, bottom = size.height) {
                    val step = 8.dp.toPx()
                    var x = splitX - size.height
                    while (x < size.width + size.height) {
                        drawLine(
                            color = Color.White.copy(alpha = 0.28f),
                            start = Offset(x, size.height),
                            end = Offset(x + size.height, 0f),
                            strokeWidth = 1.6.dp.toPx()
                        )
                        x += step
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Principal $principalPct%",
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = TabularFeatures),
                color = principalColor
            )
            Text(
                text = "Interest $interestPct%",
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = TabularFeatures),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Interactive colorblind-safe stacked growth bar chart for Compound Interest.
 * Tapping any bar inspects exact Principal vs Interest vs Balance for that year.
 */
@Composable
fun CompoundGrowthChart(
    points: List<FinancialSolvers.CompoundYearPoint>,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return
    val keyColors = LocalCalculatorKeyColors.current
    val sampled = remember(points) {
        if (points.size <= 16) points
        else {
            val step = (points.size.toDouble() / 16.0)
            (0 until 15).map { points[(it * step).roundToInt().coerceIn(0, points.lastIndex)] } + points.last()
        }
    }
    var selectedIdx by remember(sampled) { mutableIntStateOf(sampled.lastIndex) }
    val safeIdx = selectedIdx.coerceIn(0, sampled.lastIndex)
    val selected = sampled[safeIdx]
    val maxVal = sampled.maxOfOrNull { it.endingBalance.toDouble() }?.coerceAtLeast(1.0) ?: 1.0
    val contribColor = keyColors.linkAccent
    val interestColor = MaterialTheme.colorScheme.primary
    val highlightColor = MaterialTheme.colorScheme.onSurface

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            tonalElevation = 0.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Year ${selected.year}",
                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = TabularFeatures),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${selected.endingBalance.toPlainString()}  (+${selected.interestTotal.toPlainString()})",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = TabularFeatures),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .pointerInput(sampled.size) {
                    detectTapGestures { offset ->
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val idx = ((offset.x / w) * sampled.size).toInt().coerceIn(0, sampled.lastIndex)
                        selectedIdx = idx
                    }
                }
        ) {
            val count = sampled.size
            val slotW = size.width / count
            val barW = (slotW * 0.66f).coerceAtLeast(6.dp.toPx())
            val chartH = size.height - 6.dp.toPx()

            sampled.forEachIndexed { idx, pt ->
                val x = idx * slotW + (slotW - barW) / 2f
                val totalH = ((pt.endingBalance.toDouble() / maxVal) * chartH).toFloat().coerceAtLeast(2f)
                val contribH = ((pt.principalTotal.toDouble() / maxVal) * chartH).toFloat().coerceIn(0f, totalH)
                val intH = (totalH - contribH).coerceAtLeast(0f)
                val baseAlpha = if (idx == safeIdx) 1f else 0.72f

                // Principal base
                drawRoundRect(
                    color = contribColor.copy(alpha = baseAlpha),
                    topLeft = Offset(x, chartH - contribH),
                    size = Size(barW, contribH),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
                // Interest top with subtle stripe on selected bar for pattern clarity
                if (intH > 1f) {
                    drawRoundRect(
                        color = interestColor.copy(alpha = baseAlpha),
                        topLeft = Offset(x, chartH - totalH),
                        size = Size(barW, intH),
                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                    )
                }
                if (idx == safeIdx) {
                    drawLine(
                        color = highlightColor,
                        start = Offset(x, chartH + 4.dp.toPx()),
                        end = Offset(x + barW, chartH + 4.dp.toPx()),
                        strokeWidth = 2.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Yr ${sampled.first().year}",
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = TabularFeatures),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Tap bars to inspect · Yr ${sampled.last().year}",
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = TabularFeatures),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Animated adult WHO BMI spectrum bar with clear tick boundaries (18.5 / 25 / 30).
 */
@Composable
fun BmiSpectrumGauge(
    fraction: Float,
    modifier: Modifier = Modifier
) {
    val keyColors = LocalCalculatorKeyColors.current
    val animPos by animateFloatAsState(
        targetValue = fraction.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 340f),
        label = "bmi_gauge_pos"
    )
    val underColor = MaterialTheme.colorScheme.outline
    val healthyColor = keyColors.linkAccent
    val overColor = MaterialTheme.colorScheme.primary
    val obeseColor = MaterialTheme.colorScheme.error
    val thumbColor = MaterialTheme.colorScheme.onSurface
    val surfaceColor = MaterialTheme.colorScheme.surface

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
        ) {
            val barH = 12.dp.toPx()
            val y = (size.height - barH) / 2f
            // [14..38] => 18.5 at 0.1875, 25 at 0.4583, 30 at 0.6667
            val s1 = size.width * 0.1875f
            val s2 = size.width * 0.4583f
            val s3 = size.width * 0.6667f
            drawRect(underColor.copy(alpha = 0.55f), Offset(0f, y), Size(s1, barH))
            drawRect(healthyColor, Offset(s1, y), Size(s2 - s1, barH))
            drawRect(overColor.copy(alpha = 0.85f), Offset(s2, y), Size(s3 - s2, barH))
            drawRect(obeseColor.copy(alpha = 0.85f), Offset(s3, y), Size(size.width - s3, barH))

            val cx = size.width * animPos
            drawCircle(
                color = surfaceColor,
                radius = 10.dp.toPx(),
                center = Offset(cx, size.height / 2f)
            )
            drawCircle(
                color = thumbColor,
                radius = 7.dp.toPx(),
                center = Offset(cx, size.height / 2f)
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("14", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("18.5", style = MaterialTheme.typography.labelMedium, color = keyColors.linkAccent)
            Text("25", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("30+", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * Compact 24-hour daylight curve showing where each world city currently sits in its day/night cycle.
 */
@Composable
fun DaylightArcStrip(
    minuteOfDay: Int,
    phase: DateTimeSolvers.DayPhase,
    modifier: Modifier = Modifier
) {
    val keyColors = LocalCalculatorKeyColors.current
    val lineColor = MaterialTheme.colorScheme.outlineVariant
    val dotColor = when (phase) {
        DateTimeSolvers.DayPhase.DAY -> keyColors.linkAccent
        DateTimeSolvers.DayPhase.DAWN, DateTimeSolvers.DayPhase.DUSK -> MaterialTheme.colorScheme.primary
        DateTimeSolvers.DayPhase.NIGHT -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Canvas(modifier = modifier.height(22.dp)) {
        val w = size.width
        val h = size.height
        val path = Path()
        val steps = 28
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val y = h * 0.55f - sin(t * 2.0 * PI - PI / 2.0).toFloat() * (h * 0.34f)
            val x = w * t
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color = lineColor, style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round))

        val curT = (minuteOfDay.coerceIn(0, 1439) / 1440f)
        val dotY = h * 0.55f - sin(curT * 2.0 * PI - PI / 2.0).toFloat() * (h * 0.34f)
        drawCircle(color = dotColor, radius = 4.dp.toPx(), center = Offset(w * curT, dotY))
    }
}
