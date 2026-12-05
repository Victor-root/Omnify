package com.looker.droidify.compose.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.unit.Constraints
import kotlinx.coroutines.launch

/** [content] under a row that opens and closes it: unfolds and folds back, rather than showing up or
 *  going away in a single frame. */
@Composable
fun ColumnScope.Unfolding(visible: Boolean, content: @Composable ColumnScope.() -> Unit) {
    // It unfolds under the reader's eyes, so the page does not follow its change of height (see
    // ScrollAnchor.pause): paused as it is asked to open or close, before the first frame of it is laid out.
    val anchor = LocalScrollAnchor.current
    val last = remember { booleanArrayOf(visible) }
    if (last[0] != visible) {
        last[0] = visible
        anchor?.pause()
    }
    AnimatedVisibility(visible = visible) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

/**
 * Grows or shrinks to its content's height smoothly, as `animateContentSize` does, but only once
 * [unfolded]: before, it takes each new height at once. For a text a "show more" unfolds, which also
 * settles its folded height on its own as the page lays out, at a moment nobody asked it to move.
 */
fun Modifier.unfoldingHeight(unfolded: Boolean): Modifier = clipToBounds().then(UnfoldingHeightElement(unfolded))

private data class UnfoldingHeightElement(val unfolded: Boolean) : ModifierNodeElement<UnfoldingHeightNode>() {
    override fun create() = UnfoldingHeightNode(unfolded)

    override fun update(node: UnfoldingHeightNode) {
        node.unfolded = unfolded
    }
}

private class UnfoldingHeightNode(var unfolded: Boolean) : Modifier.Node(), LayoutModifierNode {
    private var height: Animatable<Int, AnimationVector1D>? = null

    override fun onDetach() {
        height = null
    }

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val placeable = measurable.measure(constraints)
        val target = placeable.height
        val current = height
        val shown = when {
            current == null || (!unfolded && !current.isRunning) -> {
                if (current?.targetValue != target) height = Animatable(target, Int.VectorConverter)
                target
            }
            else -> {
                if (current.targetValue != target) {
                    coroutineScope.launch { current.animateTo(target, UnfoldSpring) }
                }
                current.value
            }
        }
        return layout(placeable.width, shown) { placeable.place(0, 0) }
    }
}

/** The spring `animateContentSize` moves with, so this unfolds like everything else that does. */
private val UnfoldSpring = spring(stiffness = Spring.StiffnessMediumLow, visibilityThreshold = 1)
