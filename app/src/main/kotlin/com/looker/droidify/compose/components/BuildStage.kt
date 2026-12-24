package com.looker.droidify.compose.components

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalConfiguration
import kotlinx.coroutines.flow.first

/**
 * How many tiles the grid of [state] may build yet: a row more on each frame until they fill the screen, any
 * number from then on. A grid builds all it can show in the frame it first shows in, which for a screenful of
 * tiles stopped a mid-range phone for up to a fifth of a second, on the tap that opened the tab or the page.
 */
@Composable
fun rememberBuildStage(state: LazyGridState): Int {
    return rememberBuildStage(
        aFrame = tilesPerFrame(),
        isScrolled = remember(state) { state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > 0 },
        fillsScreen = { state.canScrollForward },
        itemCount = { state.layoutInfo.totalItemsCount },
    )
}

/** The same for the rows of a list. */
@Composable
fun rememberBuildStage(state: LazyListState): Int = rememberBuildStage(
    aFrame = ROWS_A_FRAME,
    isScrolled = remember(state) { state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > 0 },
    fillsScreen = { state.canScrollForward },
    itemCount = { state.layoutInfo.totalItemsCount },
)

/** [isScrolled] when the list comes back to a place further down, which it needs everything above to reach. */
@Composable
private fun rememberBuildStage(
    aFrame: Int,
    isScrolled: Boolean,
    fillsScreen: () -> Boolean,
    itemCount: () -> Int,
): Int {
    var built by remember { mutableIntStateOf(if (isScrolled) EVERYTHING else aFrame) }
    if (built != EVERYTHING) {
        LaunchedEffect(aFrame) {
            while (!fillsScreen()) {
                // As many as there may be are there: a list that is short, or not read yet, waits for more.
                snapshotFlow(itemCount).first { it >= built }
                built += aFrame
                withFrameNanos { }
            }
            built = EVERYTHING
        }
    }
    return built
}

/**
 * [items] taking the place of the ones the grid of [state] showed before a row a frame, the others standing
 * where they were until it is their turn. A search finding other apps at every letter otherwise built a
 * screenful of tiles anew in one frame, up to a tenth of a second long on a mid-range phone.
 */
@Composable
fun <T> rememberReplacedByRow(items: List<T>, state: LazyGridState, key: (T) -> Any): List<T> {
    val row = tilesPerFrame()
    var shown by remember { mutableStateOf(items) }
    LaunchedEffect(items) {
        val before = shown
        if (before === items) return@LaunchedEffect
        val onScreen = minOf(items.size, state.layoutInfo.visibleItemsInfo.size)
        for (replaced in row until onScreen step row) {
            shown = items.subList(0, replaced).followedBy(before.drop(replaced), key)
            withFrameNanos { }
        }
        shown = items
    }
    return shown
}

/**
 * Leaves a grid at its top there when [items] change. A grid holds on to its first tile wherever that one
 * goes: a search cleared left the full list scrolled down to the first app it had found.
 */
@Composable
fun LazyGridState.StayAtTop(items: List<*>) {
    val last = remember { arrayOf(items) }
    SideEffect {
        if (items !== last[0]) {
            last[0] = items
            if (firstVisibleItemIndex == 0 && firstVisibleItemScrollOffset == 0) requestScrollToItem(0)
        }
    }
}

/** This list then [others], less the ones already in it. */
private fun <T> List<T>.followedBy(others: List<T>, key: (T) -> Any): List<T> {
    val own = mapTo(HashSet(), key)
    return this + others.filter { key(it) !in own }
}

/** A row of tiles, as many as a frame of a mid-range phone can take. */
@Composable
private fun tilesPerFrame(): Int =
    (LocalConfiguration.current.screenWidthDp / TILE_WIDTH_DP).coerceAtLeast(MIN_TILES_A_FRAME)

/** Hands out what a list may build yet ([limit], see [rememberBuildStage]) to its parts, one after another. */
class BuildAllowance(private var limit: Int) {
    fun <T> of(items: List<T>): List<T> {
        val count = minOf(items.size, limit)
        limit -= count
        return if (count == items.size) items else items.subList(0, count)
    }
}

private const val EVERYTHING = Int.MAX_VALUE
private const val ROWS_A_FRAME = 2
private const val TILE_WIDTH_DP = 104
private const val MIN_TILES_A_FRAME = 3
