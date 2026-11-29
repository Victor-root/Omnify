package com.looker.droidify.compose.components

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.modifiers.TextAutoSizeLayoutScope
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import kotlin.math.floor

/** The smallest a label is shrunk to: still readable, and below it the label is cut instead. */
private val MIN_FIT_TEXT_SIZE = 10.sp

/** The step [TextAutoSize.StepBased] takes by default, which this keeps. */
private val FIT_STEP = 0.25.sp

/** Shrinks a one-line label from [size] just enough to show it whole, where large text would cut it
 *  ("Expl…" for Explore in the home's tabs). */
fun shrinkToFit(size: TextUnit): TextAutoSize = ShrinkToFit(size)

/**
 * [TextAutoSize.StepBased] from [MIN_FIT_TEXT_SIZE] to [size], laying the label out once at [size] first.
 * StepBased searches its way up through about six layouts even for a label that fits whole, as nearly
 * every one does: these sit in the home's tabs and on every app page, laid out again with each of them.
 * When it fits, the size StepBased's search lands on is worked out without laying anything out, the same
 * steps taken with every one of them fitting; when it doesn't, StepBased searches as it always did.
 */
private class ShrinkToFit(private val size: TextUnit) : TextAutoSize {
    private val stepBased = TextAutoSize.StepBased(minFontSize = MIN_FIT_TEXT_SIZE, maxFontSize = size)

    override fun TextAutoSizeLayoutScope.getFontSize(constraints: Constraints, text: AnnotatedString): TextUnit {
        val step = FIT_STEP.toPx()
        val smallest = MIN_FIT_TEXT_SIZE.toPx()
        val largest = size.toPx()
        if (smallest > largest || performLayout(constraints, text, largest.toSp()).didOverflow()) {
            return with(stepBased) { getFontSize(constraints, text) }
        }
        var min = smallest
        val max = largest
        while ((max - min) >= step) min = (min + max) / 2
        var current = floor((min - smallest) / step) * step + smallest
        if ((current + step) <= largest) current += step
        return current.toSp()
    }

    /** Whether the text overflows, as StepBased judges it. */
    private fun TextLayoutResult.didOverflow(): Boolean = when (layoutInput.overflow) {
        TextOverflow.Clip, TextOverflow.Visible -> didOverflowWidth || didOverflowHeight
        else -> when (lineCount) {
            0 -> false
            1 -> isLineEllipsized(0)
            else -> when (layoutInput.overflow) {
                TextOverflow.Ellipsis -> isLineEllipsized(lineCount - 1)
                else -> didOverflowWidth || didOverflowHeight
            }
        }
    }

    override fun equals(other: Any?): Boolean = other is ShrinkToFit && other.size == size

    override fun hashCode(): Int = size.hashCode()
}
