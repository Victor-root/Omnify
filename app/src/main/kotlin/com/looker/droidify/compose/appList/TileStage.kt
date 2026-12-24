package com.looker.droidify.compose.appList

import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalConfiguration
import kotlinx.coroutines.flow.first

/**
 * How many tiles the grid of [state] may build yet: a row more on each frame until they fill the screen, any
 * number from then on. A grid builds all it can show in the frame it first shows in, which for a screenful of
 * tiles stopped a mid-range phone for up to a fifth of a second, on the tap that opened the tab or the list.
 * Saved with the grid, so one coming back shows everything at once and gets its scroll position back.
 */
@Composable
internal fun rememberTileStage(state: LazyGridState): Int {
    val row = (LocalConfiguration.current.screenWidthDp / TILE_WIDTH_DP).coerceAtLeast(MIN_TILES_A_FRAME)
    var built by rememberSaveable { mutableIntStateOf(row) }
    if (built != ALL_TILES) {
        LaunchedEffect(state, row) {
            while (!state.canScrollForward) {
                // As many as there may be are there: a list that is short, or not read yet, waits for more.
                snapshotFlow { state.layoutInfo.totalItemsCount }.first { it >= built }
                built += row
                withFrameNanos { }
            }
            built = ALL_TILES
        }
    }
    return built
}

/** Hands out the tiles a grid may build ([limit], see [rememberTileStage]) to its lists, one after another. */
internal class TileAllowance(private var limit: Int) {
    fun <T> of(tiles: List<T>): List<T> {
        val count = minOf(tiles.size, limit)
        limit -= count
        return if (count == tiles.size) tiles else tiles.subList(0, count)
    }
}

private const val ALL_TILES = Int.MAX_VALUE
private const val TILE_WIDTH_DP = 104
private const val MIN_TILES_A_FRAME = 3
