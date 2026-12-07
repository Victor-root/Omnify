package com.looker.droidify.compose.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.looker.droidify.R
import kotlinx.coroutines.launch
import kotlin.math.exp
import kotlin.math.min

/**
 * A FAB that appears once [scrollState] has scrolled a fair distance down and smooth-scrolls it back to
 * the top on tap, bringing back the screen's [header] with it: a scroll made in code doesn't pass
 * through the header the way a finger's does, so it would otherwise stay slid away, the top of the page
 * hidden under where it was. Shared by the app pages: each a single long column (a tall header card,
 * then a description or README below it) where jumping back to the header without a long swipe is
 * worth offering.
 */
@Composable
fun ScrollToTopFab(scrollState: ScrollState, header: CollapsibleHeader) {
    val coroutineScope = rememberCoroutineScope()
    // Derived, so scrolling only recomposes this when the threshold is crossed, not on every pixel.
    val scrolledFar by remember(scrollState) { derivedStateOf { scrollState.value > 800 } }
    AnimatedVisibility(
        visible = scrolledFar,
        enter = fadeIn() + scaleIn(),
        exit = fadeOut() + scaleOut(),
    ) {
        ScrollToTopButton(
            onClick = {
                // The header slides back in on the way up, in the same motion.
                coroutineScope.launch {
                    header.scrollAlong(scrollState, -scrollState.value.toFloat(), show = true)
                }
            },
        )
    }
}

/** The same FAB for a page with no header sliding away, such as the changelog: it just scrolls back up. */
@Composable
fun ScrollToTopFab(scrollState: ScrollState) {
    val coroutineScope = rememberCoroutineScope()
    val scrolledFar by remember(scrollState) { derivedStateOf { scrollState.value > 800 } }
    AnimatedVisibility(
        visible = scrolledFar,
        enter = fadeIn() + scaleIn(),
        exit = fadeOut() + scaleOut(),
    ) {
        ScrollToTopButton(onClick = { coroutineScope.launch { scrollState.animateScrollTo(0) } })
    }
}

/**
 * The button all the [ScrollToTopFab]s show: small and round, on the sheets' ground with the accent's
 * chevron, so it sits over the page without covering it the way a full-size filled FAB did.
 */
@Composable
private fun ScrollToTopButton(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = accentSheetColor().copy(alpha = BUTTON_ALPHA),
        contentColor = MaterialTheme.colorScheme.primary,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = BORDER_ALPHA)),
        shadowElevation = 3.dp,
        modifier = Modifier.size(44.dp).tvFocusScale(),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowUp,
                contentDescription = stringResource(R.string.scroll_to_top),
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

private const val BUTTON_ALPHA = 0.92f
private const val BORDER_ALPHA = 0.14f

/**
 * Same FAB, for the home screen's app grid ([LazyGridState] instead of a plain [ScrollState]).
 *
 * A [LazyGridState] has no "smooth scroll to the top pixel" the way a [ScrollState] does:
 * [LazyGridState.animateScrollToItem] scrolls item-by-item, which visibly snapped between this grid's
 * very differently-sized items (huge carousels vs small tiles), and a decay fling decelerates and stops
 * short of the top from a deep position (leaving a teleport for the remainder). So the scroll is driven
 * here one frame at a time until the grid genuinely can't scroll up any further (see [scrollToTop]).
 */
@Composable
fun ScrollToTopFab(gridState: LazyGridState, header: CollapsibleHeader) {
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    AnimatedVisibility(
        visible = gridState.canScrollBackward,
        enter = fadeIn() + scaleIn(),
        exit = fadeOut() + scaleOut(),
    ) {
        ScrollToTopButton(
            onClick = {
                // The header once at the top rather than on the way: sliding it in while the grid glides
                // lays the whole grid out again every frame, which a modest phone could not keep up with.
                coroutineScope.launch {
                    gridState.scrollToTop(density)
                    header.reveal()
                }
            },
        )
    }
}

/**
 * Takes the grid back to its top: a jump to [TOP_TRIP_GLIDE_SCREENS] screens from it when further, then
 * a glide the rest of the way, at most [TOP_TRIP_SPEED] a second and slowing into the top rather than
 * stopping dead.
 *
 * Every pixel scrolled brings in rows to compose. Gliding the whole way from deep down, the twenty
 * screens of Explore's categories, either took a few seconds or, as fast as it was before, built a whole
 * new screen each frame, 60 to 125 ms a frame on a modest phone: a few stills rather than a scroll. The
 * jump builds one screen once; the glide brings in a little at a time, each frame as light as a
 * finger's fling. How far the top lies comes from the rows on screen, those above taken to be as tall
 * (see [distanceToTop]).
 */
private suspend fun LazyGridState.scrollToTop(density: Density) {
    val glideRows = layoutInfo.viewportSize.height * TOP_TRIP_GLIDE_SCREENS / rowHeight()
    val glideStart = (glideRows * itemsPerRow()).toInt()
    if (glideStart < firstVisibleItemIndex) scrollToItem(glideStart)
    val topSpeedPx = with(density) { TOP_TRIP_SPEED.toPx() }
    scroll {
        var lastFrameNanos = 0L
        while (canScrollBackward) {
            val elapsedSeconds = withFrameNanos { now ->
                (if (lastFrameNanos == 0L) 0f else (now - lastFrameNanos) / 1e9f).also { lastFrameNanos = now }
            }
            if (elapsedSeconds <= 0f) continue
            val fastest = topSpeedPx * elapsedSeconds
            val easing = distanceToTop() * (1f - exp(-elapsedSeconds / TOP_TRIP_SLOWDOWN_SECONDS))
            // At least a pixel, so the last few always get covered.
            if (scrollBy(-min(fastest, easing).coerceAtLeast(1f)) == 0f) break
        }
    }
}

/** How far up the grid's top lies, from the rows on screen: exact once its first item is on screen. */
private fun LazyGridState.distanceToTop(): Float =
    firstVisibleItemIndex / itemsPerRow() * rowHeight() + firstVisibleItemScrollOffset

/** The average height of the rows on screen. */
private fun LazyGridState.rowHeight(): Float {
    val rows = layoutInfo.visibleItemsInfo.groupBy { it.row }.values
    return if (rows.isEmpty()) 1f else rows.sumOf { row -> row.maxOf { it.size.height } }.toFloat() / rows.size
}

/** How many items the rows on screen hold on average. */
private fun LazyGridState.itemsPerRow(): Float {
    val visible = layoutInfo.visibleItemsInfo
    return if (visible.isEmpty()) 1f else visible.size.toFloat() / visible.distinctBy { it.row }.size
}

/** How far from the top [scrollToTop] glides from, in screens, any further being jumped. */
private const val TOP_TRIP_GLIDE_SCREENS = 2

/** The top speed of [scrollToTop]'s glide, a second: each frame bringing in about 50 dp at 60 frames a
 *  second, which keeps a modest phone's frames on time where twice that did not. */
private val TOP_TRIP_SPEED = 3000.dp

/** How quickly [scrollToTop] slows into the top: the time over which the distance left shrinks by about
 *  two thirds. */
private const val TOP_TRIP_SLOWDOWN_SECONDS = 0.1f
