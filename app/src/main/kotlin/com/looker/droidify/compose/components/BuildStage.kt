package com.looker.droidify.compose.components

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
    val row = (LocalConfiguration.current.screenWidthDp / TILE_WIDTH_DP).coerceAtLeast(MIN_TILES_A_FRAME)
    return rememberBuildStage(
        aFrame = row,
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
