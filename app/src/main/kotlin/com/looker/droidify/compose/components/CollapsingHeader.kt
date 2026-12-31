package com.looker.droidify.compose.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.looker.droidify.compose.theme.LocalEdgeToEdge
import com.looker.droidify.compose.theme.LocalHeaderAway
import com.looker.droidify.compose.theme.LocalIsTelevision
import com.looker.droidify.compose.theme.LocalStatusBarContent
import com.looker.droidify.compose.theme.accentHeaderShape
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * The header behaviour every screen shares: the whole header slides off the top as the page scrolls down
 * and comes back on the slightest scroll up (Material 3 "enter always"), edge-to-edge or not. Pinned on
 * TV, where a remote couldn't bring it back. Hand [scaffoldModifier] to the
 * screen's Scaffold and [headerModifier] to the outermost element of its top bar slot.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Stable
class CollapsibleHeader internal constructor(
    private val scrollBehavior: TopAppBarScrollBehavior,
    private val enabled: Boolean,
    shaped: Boolean,
) {
    /** Lets the screen's scrolling content drive the header. */
    val scaffoldModifier: Modifier =
        if (enabled) Modifier.nestedScroll(scrollBehavior.nestedScrollConnection) else Modifier

    /** Slides the header off the top as the content scrolls, and rounds off a header with tabs (see
     *  [accentHeaderShape]). */
    val headerModifier: Modifier =
        (if (enabled) Modifier.collapsingHeader(scrollBehavior) else Modifier)
            .then(if (shaped) Modifier.accentHeaderShape() else Modifier)

    /** How many pixels of the header have slid away: 0 while it is fully shown. */
    val collapsedPx: Int get() = -scrollBehavior.state.heightOffset.roundToInt()

    /** Brings the header back, for when what sits below it changes enough that it could otherwise stay
     *  hidden with nothing left to scroll (a short tab, for one). Slides it down, the content with it,
     *  rather than dropping it in place in one frame. */
    suspend fun reveal() {
        val state = scrollBehavior.state
        if (state.heightOffset == 0f) return
        animate(state.heightOffset, 0f, animationSpec = RevealSpring) { value, _ -> state.heightOffset = value }
    }

    /** How many pixels of the header are still on screen. */
    val shownPx: Float get() = if (enabled) scrollBehavior.state.run { heightOffset - heightOffsetLimit } else 0f

    /**
     * Scrolls [page] by [by] pixels while the header slides in ([show]) or away, both in one motion. The
     * header then the scroll read as the page stopping halfway and setting off again.
     */
    suspend fun scrollAlong(page: ScrollState, by: Float, show: Boolean) {
        val state = scrollBehavior.state
        val from = state.heightOffset
        val to = when {
            !enabled -> from
            show -> 0f
            else -> state.heightOffsetLimit
        }
        // Settled at the pixel, whichever of the two moves further.
        val threshold = 1f / maxOf(abs(by), abs(to - from), 1f)
        page.scroll {
            var scrolled = 0f
            animate(0f, 1f, animationSpec = spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow, threshold)) { fraction, _ ->
                state.heightOffset = from + (to - from) * fraction
                scrolled += scrollBy(by * fraction - scrolled)
            }
        }
    }

    /** Shows the header at once, for a screen just put back on screen with it slid away. */
    fun show() {
        scrollBehavior.state.heightOffset = 0f
    }

    /** Brings the header back whenever one of [keys] changes: slid down on a change, shown at once when
     *  the screen comes (back) into composition, so a page coming back doesn't slide it in under the
     *  transition. */
    @Composable
    fun RevealOnChange(vararg keys: Any?) {
        val composed = remember { mutableStateOf(false) }
        LaunchedEffect(*keys) {
            if (composed.value) reveal() else show()
            composed.value = true
        }
    }
}

/** The spring a top app bar settles with, so the header comes back as it moves everywhere else. Done at
 *  the pixel: each frame of it lays the page out again, and the default settles a hundredth of one, a
 *  long tail of frames nobody can see move. */
private val RevealSpring = spring(stiffness = Spring.StiffnessMediumLow, visibilityThreshold = 1f)

/** The [CollapsibleHeader] for the screen calling it. Created unconditionally so the call site stays
 *  stable, and only wired up when the header may actually collapse. [endsWithTabs] when the header ends
 *  with pill tabs rather than its title bar (see [accentHeaderShape]). [canScroll] tells whether the
 *  content has anything to scroll: while it doesn't, a drag leaves the header where it is. Once some of
 *  it has slid away it always follows the drag: content that fits in the room it left has nothing to
 *  scroll any more, and the header could never come back. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun rememberCollapsibleHeader(endsWithTabs: Boolean = false, canScroll: () -> Boolean = { true }): CollapsibleHeader {
    // The latest canScroll behind one lambda, so a caller's new lambda doesn't rebuild the behaviour.
    val currentCanScroll by rememberUpdatedState(canScroll)
    val state = rememberTopAppBarState()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior(
        state = state,
        canScroll = remember(state) { { state.heightOffset < 0f || currentCanScroll() } },
    )
    val isTelevision = LocalIsTelevision.current
    val enabled = !isTelevision
    if (enabled) CollapsingHeaderStatusBar(scrollBehavior, LocalEdgeToEdge.current)
    return remember(scrollBehavior, enabled, isTelevision, endsWithTabs) {
        CollapsibleHeader(scrollBehavior, enabled, shaped = endsWithTabs && !isTelevision)
    }
}

/**
 * Collapses the element this modifies (a screen's whole header) off the top of the screen as the body
 * scrolls, driven by [scrollBehavior]'s enter-always logic. It reports a height that shrinks with the
 * scroll offset, so the Scaffold slides the body up into the freed space, and translates the header by
 * the same amount, so the header leaves and the content slides behind the status bar together.
 */
@OptIn(ExperimentalMaterial3Api::class)
private fun Modifier.collapsingHeader(scrollBehavior: TopAppBarScrollBehavior): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        // The header can collapse by its full height; tell the scroll behaviour so it clamps there.
        scrollBehavior.state.heightOffsetLimit = -placeable.height.toFloat()
        val offsetY = scrollBehavior.state.heightOffset.roundToInt() // 0 (shown) .. -height (hidden)
        val measuredHeight = (placeable.height + offsetY).coerceAtLeast(0)
        layout(placeable.width, measuredHeight) {
            placeable.place(0, offsetY)
        }
    }

/**
 * Tells the theme what the status bar shows as this screen's header slides away. Under [edgeToEdge],
 * whenever the screen's content rather than the header fills most of it, so the status-bar icons switch
 * from contrasting with the header's accent to contrasting with that content (white icons would otherwise
 * land on a white page in light mode); otherwise, once the header has moved at all, so the theme paints
 * the status bar itself (see [LocalHeaderAway]). Driven off the scroll state through a snapshotFlow, so
 * the screen doesn't recompose on every frame of the scroll.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CollapsingHeaderStatusBar(scrollBehavior: TopAppBarScrollBehavior, edgeToEdge: Boolean) {
    val statusBarContent = LocalStatusBarContent.current
    val headerAway = LocalHeaderAway.current
    val statusBarPx = WindowInsets.statusBars.getTop(LocalDensity.current)
    val owner = remember { Any() }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(scrollBehavior, statusBarContent, headerAway, statusBarPx, edgeToEdge, lifecycle) {
        // Only while the screen shows: the home stays composed under the others (see HomeLayer).
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            try {
                snapshotFlow {
                    val headerHeightPx = -scrollBehavior.state.heightOffsetLimit
                    val offsetPx = scrollBehavior.state.heightOffset
                    val headerBottomPx = offsetPx + headerHeightPx
                    headerHeightPx > 0f && if (edgeToEdge) {
                        statusBarPx > 0 && statusBarPx - headerBottomPx > statusBarPx / 2f
                    } else {
                        offsetPx < 0f
                    }
                }.collect { away ->
                    if (edgeToEdge) statusBarContent.publish(owner, away) else headerAway.publish(owner, away)
                }
            } finally {
                if (edgeToEdge) statusBarContent.release(owner) else headerAway.release(owner)
            }
        }
    }
}
