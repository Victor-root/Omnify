package com.looker.droidify.compose.components

import android.os.SystemClock
import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.LayoutAwareModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.unit.Constraints

/**
 * Keeps what is on screen in a scrolled page where it is when something above it, out of sight,
 * changes height: an app page's action buttons turning into a download bar while its version list is
 * on screen moved the whole page by that much, as if it scrolled on its own.
 *
 * [scrollAnchoring] goes on the scrolling container, before its `verticalScroll`, and
 * [keepsScrollPlace] on each part of the page that may change height while scrolled past.
 */
@Stable
class ScrollAnchor internal constructor(internal val scrollState: ScrollState) {
    /** How much the parts above the screen grew in the layout pass under way, to scroll by in turn. */
    internal var pendingPx = 0

    /** Where the scrolling container stands, the screen the parts are above or not. */
    internal var viewport: LayoutCoordinates? = null

    private var pausedUntil = 0L

    /**
     * Stops following the parts' changes for [millis]. A part holding the row the reader just tapped, to
     * unfold the list under it, grows on screen, under the reader's eyes: following it scrolled the page
     * by the whole list, to its end, and back up when folded.
     */
    fun pause(millis: Long = UNFOLD_PAUSE_MS) {
        pausedUntil = SystemClock.uptimeMillis() + millis
    }

    internal val isPaused: Boolean get() = SystemClock.uptimeMillis() < pausedUntil
}

/** The anchor of the page composed under it, for what unfolds on the page to pause (see [Unfolding]). */
val LocalScrollAnchor = staticCompositionLocalOf<ScrollAnchor?> { null }

/** A little over the time a section takes to unfold or fold (see [Unfolding]). */
private const val UNFOLD_PAUSE_MS = 700L

@Composable
fun rememberScrollAnchor(scrollState: ScrollState): ScrollAnchor = remember(scrollState) { ScrollAnchor(scrollState) }

/**
 * Scrolls by what [keepsScrollPlace] parts grew while out of sight, in the same layout pass: once the
 * scroll container has measured its content, so the new length is already allowed for, and before it
 * places it, so not a frame shows the page moved.
 */
fun Modifier.scrollAnchoring(anchor: ScrollAnchor): Modifier = this then ScrollAnchoringElement(anchor)

/** A part of [anchor]'s page whose change of height, while it starts above the screen, is scrolled by,
 *  its bottom kept where it was on screen; as it was without an [anchor]. */
fun Modifier.keepsScrollPlace(anchor: ScrollAnchor?): Modifier =
    if (anchor == null) this else this then KeepsScrollPlaceElement(anchor)

private data class ScrollAnchoringElement(val anchor: ScrollAnchor) : ModifierNodeElement<ScrollAnchoringNode>() {
    override fun create() = ScrollAnchoringNode(anchor)

    override fun update(node: ScrollAnchoringNode) {
        node.anchor = anchor
    }
}

private class ScrollAnchoringNode(var anchor: ScrollAnchor) :
    Modifier.Node(),
    LayoutModifierNode,
    LayoutAwareModifierNode {
    override fun onPlaced(coordinates: LayoutCoordinates) {
        anchor.viewport = coordinates
    }

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val scrolled = anchor.scrollState.value
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) {
            val pending = anchor.pendingPx
            if (pending != 0) {
                anchor.pendingPx = 0
                if (anchor.isPaused) return@layout placeable.place(0, 0)
                // From where the page stood: at its very end, a shorter page has already pulled the scroll
                // back by what it lost, which scrolling by all of it again counted twice.
                anchor.scrollState.dispatchRawDelta((scrolled + pending - anchor.scrollState.value).toFloat())
            }
            placeable.place(0, 0)
        }
    }
}

private data class KeepsScrollPlaceElement(val anchor: ScrollAnchor) : ModifierNodeElement<KeepsScrollPlaceNode>() {
    override fun create() = KeepsScrollPlaceNode(anchor)

    override fun update(node: KeepsScrollPlaceNode) {
        node.anchor = anchor
    }
}

private class KeepsScrollPlaceNode(var anchor: ScrollAnchor) :
    Modifier.Node(),
    LayoutModifierNode,
    LayoutAwareModifierNode {
    /** Where this part last stood, and how tall it was; unknown before it was first placed. */
    private var coordinates: LayoutCoordinates? = null
    private var height = -1

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val placeable = measurable.measure(constraints)
        if (placeable.height != height && height >= 0 && startsAboveScreen()) {
            anchor.pendingPx += placeable.height - height
        }
        height = placeable.height
        return layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }

    /**
     * Whether it started above the screen: whatever it grows or shrinks by then moves everything below it
     * by as much, its own end still on screen included. Only once wholly above it, as before, missed the
     * end of a page whose last part above the version list still showed at the top of a tall screen.
     */
    private fun startsAboveScreen(): Boolean {
        val viewport = anchor.viewport?.takeIf { it.isAttached } ?: return false
        val part = coordinates?.takeIf { it.isAttached } ?: return false
        return viewport.localPositionOf(part, Offset.Zero).y < 0f
    }

    override fun onPlaced(coordinates: LayoutCoordinates) {
        this.coordinates = coordinates
    }
}
