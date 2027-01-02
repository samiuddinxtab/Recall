package com.example.ui.components

import kotlin.math.roundToInt

internal enum class ExpressionStage {
    SINGLE_LINE,
    TWO_LINE,
    SCROLL_LINE
}

internal data class ExpressionLayoutPlan(
    val stage: ExpressionStage,
    val baseFontSizeSp: Float,
    val gpuScale: Float,
    val letterSpacingSp: Float,
    val lineHeightMultiplier: Float,
    val maxLines: Int,
    val baselinePivotY: Float = ExpressionLayoutPlanner.BASELINE_PIVOT_Y
)

internal data class ExpressionMeasureResult(
    val widthPx: Float,
    val lineCount: Int,
    val didOverflowWidth: Boolean,
    val didOverflowHeight: Boolean,
    val baselinePx: Float? = null,
    val heightPx: Float? = null
)

/**
 * Pure, monotonic 3-stage layout planner for the calculator expression line.
 *
 * Design invariants:
 * - Standard mode keeps `SINGLE_LINE` locked at a constant `52sp` `TextStyle` (`letterSpacing = 0sp`)
 *   and applies a synchronous baseline-anchored GPU `scaleX/scaleY` (`gpuScale`) down to:
 *   - `36sp` equivalent for multi-term expressions (matching the first 2-line wrap candidate),
 *   - `28sp` equivalent for standalone single numbers (never sliced mid-number across two lines).
 *   Keeping `fontSize`, `lineHeight`, and `letterSpacing` constant across every keystroke in
 *   `SINGLE_LINE` eliminates CPU glyph re-hinting, baseline drift, and horizontal jitter on fast
 *   entry such as `50,000+500 -> 50,000+5,000` (where adding a digit also inserts a comma).
 * - Multi-term expressions wrap onto 2 lines (`36sp -> 32sp -> 28sp`) strictly at binary-operator
 *   boundaries (`\u200B`) so operands stay unbroken whenever avoidable.
 * - Horizontal scrolling starts at the exact same `28sp` floor (zero size cliff).
 * - Result-displayed mode scales `26sp -> 22sp` (multi-term) or `26sp -> 20sp` (single number),
 *   wraps `22sp -> 20sp` on two lines, and scrolls at `20sp`.
 * - Pure & deterministic: returns the exact scale immediately with zero elastic bounce.
 */
internal object ExpressionLayoutPlanner {
    private const val COMPACT_SCALE = 0.76f
    private const val MIN_GPU_SCALE_FLOOR = 0.45f
    private const val SINGLE_LINE_HEIGHT_MULT = 1.16f
    private const val TWO_LINE_HEIGHT_MULT = 1.16f
    private const val BASE_SINGLE_STANDARD_SP = 52f
    private const val BASE_SINGLE_RESULT_SP = 26f

    /**
     * Exact normalized baseline pivot (`baselineY / lineHeight`) fallback for Google Sans Flex
     * (`asc = 1932`, `desc = -572`, `UPM = 2000`) with `includeFontPadding = false` and
     * `SINGLE_LINE_HEIGHT_MULT = 1.16f`: `((1.16 - 1.252) / 2 + 0.966) / 1.16 ≈ 0.793f`.
     */
    const val BASELINE_PIVOT_Y = 0.79f

    fun baseSingleLineHeightSp(isResultDisplayed: Boolean, isCompact: Boolean): Float {
        val compactScale = if (isCompact) COMPACT_SCALE else 1f
        val baseSingleSp = (if (isResultDisplayed) BASE_SINGLE_RESULT_SP else BASE_SINGLE_STANDARD_SP) * compactScale
        return baseSingleSp * SINGLE_LINE_HEIGHT_MULT
    }

    fun maxTwoLineHeightSp(isResultDisplayed: Boolean, isCompact: Boolean): Float {
        val compactScale = if (isCompact) COMPACT_SCALE else 1f
        val maxTwoLineSp = if (isResultDisplayed) {
            (22f * compactScale).coerceAtLeast(16f)
        } else {
            (36f * compactScale).coerceAtLeast(20f)
        }
        return maxTwoLineSp * TWO_LINE_HEIGHT_MULT * 2f
    }

    fun plan(
        text: String,
        isResultDisplayed: Boolean,
        isCompact: Boolean,
        availableWidthPx: Int,
        caretAllowancePx: Float,
        measure: (
            textToMeasure: String,
            fontSizeSp: Float,
            lineHeightSp: Float,
            letterSpacingSp: Float,
            softWrap: Boolean,
            maxLines: Int,
            maxWidthPx: Int?
        ) -> ExpressionMeasureResult
    ): ExpressionLayoutPlan {
        val safeAvailablePx = availableWidthPx.coerceAtLeast(1)
        val safeCaretPx = caretAllowancePx.coerceIn(0f, safeAvailablePx * 0.25f)
        val compactScale = if (isCompact) COMPACT_SCALE else 1f

        val baseSingleSp = (if (isResultDisplayed) BASE_SINGLE_RESULT_SP else BASE_SINGLE_STANDARD_SP) * compactScale
        val twoLineCandidates = if (isResultDisplayed) {
            listOf(22f, 20f).map { (it * compactScale).coerceAtLeast(16f) }
        } else {
            listOf(36f, 32f, 28f).map { (it * compactScale).coerceAtLeast(20f) }
        }
        val maxTwoLineSp = twoLineCandidates.first()
        val minTwoLineSp = twoLineCandidates.last()
        val hasOperatorBreak = text.indexOf('\u200B') >= 0
        val minSingleSp = if (hasOperatorBreak) maxTwoLineSp else minTwoLineSp
        val minSingleScale = (minSingleSp / baseSingleSp).coerceIn(MIN_GPU_SCALE_FLOOR, 1f)

        if (text.isEmpty()) {
            return ExpressionLayoutPlan(
                stage = ExpressionStage.SINGLE_LINE,
                baseFontSizeSp = baseSingleSp,
                gpuScale = 1f,
                letterSpacingSp = 0f,
                lineHeightMultiplier = SINGLE_LINE_HEIGHT_MULT,
                maxLines = 1,
                baselinePivotY = BASELINE_PIVOT_Y
            )
        }

        // Stage 1: Measure intrinsic single-line width ONCE at fixed baseSingleSp and scale on GPU
        // (zero TextStyle mutation, zero glyph re-hinting shimmer, zero baseline shift).
        val singleMeasured = measure(
            text,
            baseSingleSp,
            baseSingleSp * SINGLE_LINE_HEIGHT_MULT,
            0f,
            false,
            1,
            null
        )
        val measuredPivotY = if (
            singleMeasured.baselinePx != null &&
            singleMeasured.heightPx != null &&
            singleMeasured.heightPx > 0f
        ) {
            (singleMeasured.baselinePx / singleMeasured.heightPx).coerceIn(0.5f, 0.95f)
        } else {
            BASELINE_PIVOT_Y
        }

        val intrinsicWidthPx = (singleMeasured.widthPx + safeCaretPx).coerceAtLeast(1f)
        val targetSingleScale = if (intrinsicWidthPx <= safeAvailablePx) {
            1f
        } else {
            safeAvailablePx.toFloat() / intrinsicWidthPx
        }

        if (targetSingleScale >= minSingleScale) {
            return ExpressionLayoutPlan(
                stage = ExpressionStage.SINGLE_LINE,
                baseFontSizeSp = baseSingleSp,
                gpuScale = targetSingleScale.coerceIn(minSingleScale, 1f),
                letterSpacingSp = 0f,
                lineHeightMultiplier = SINGLE_LINE_HEIGHT_MULT,
                maxLines = 1,
                baselinePivotY = measuredPivotY
            )
        }

        // Single numbers (no binary operator) never split mid-number; transition straight to scroll at minTwoLineSp.
        if (!hasOperatorBreak) {
            return ExpressionLayoutPlan(
                stage = ExpressionStage.SCROLL_LINE,
                baseFontSizeSp = minTwoLineSp,
                gpuScale = 1f,
                letterSpacingSp = 0f,
                lineHeightMultiplier = SINGLE_LINE_HEIGHT_MULT,
                maxLines = 1,
                baselinePivotY = measuredPivotY
            )
        }

        // Stage 2: Gentle 2-line wrap strictly keeping each operand unbroken when possible.
        val wrapMaxWidthPx = (safeAvailablePx - safeCaretPx.roundToInt()).coerceAtLeast(1)
        val parts = text.split('\u200B')

        for (sizeSp in twoLineCandidates) {
            val allPartsFitUnbroken = parts.all { part ->
                part.isEmpty() || measure(
                    part,
                    sizeSp,
                    sizeSp * TWO_LINE_HEIGHT_MULT,
                    0f,
                    false,
                    1,
                    null
                ).widthPx <= wrapMaxWidthPx
            }
            if (!allPartsFitUnbroken) {
                continue
            }
            val measured = measure(
                text,
                sizeSp,
                sizeSp * TWO_LINE_HEIGHT_MULT,
                0f,
                true,
                2,
                wrapMaxWidthPx
            )
            if (!measured.didOverflowHeight && !measured.didOverflowWidth && measured.lineCount <= 2) {
                return ExpressionLayoutPlan(
                    stage = ExpressionStage.TWO_LINE,
                    baseFontSizeSp = sizeSp,
                    gpuScale = 1f,
                    letterSpacingSp = 0f,
                    lineHeightMultiplier = TWO_LINE_HEIGHT_MULT,
                    maxLines = 2,
                    baselinePivotY = measuredPivotY
                )
            }
        }

        // Stage 3: Horizontally scrollable single line matching the smallest 2-line candidate (zero size jump).
        return ExpressionLayoutPlan(
            stage = ExpressionStage.SCROLL_LINE,
            baseFontSizeSp = minTwoLineSp,
            gpuScale = 1f,
            letterSpacingSp = 0f,
            lineHeightMultiplier = SINGLE_LINE_HEIGHT_MULT,
            maxLines = 1,
            baselinePivotY = measuredPivotY
        )
    }
}
