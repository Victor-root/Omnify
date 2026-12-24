package com.looker.droidify.compose.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos

/**
 * How much of a page below the fold may be composed yet: 0 for the frame its content first shows in, then
 * one more on each frame after, up to [stages]. That first frame then holds only what can be seen, where
 * it held the whole page at once, its slowest by far, while the page was still fading in; what lies below
 * comes a little at a time, no frame holding much of it. Saved with the page, so one coming back shows
 * everything at once and gets its scroll position back.
 */
@Composable
fun rememberBelowTheFoldStage(stages: Int): Int {
    var stage by rememberSaveable { mutableIntStateOf(0) }
    if (stage < stages) {
        LaunchedEffect(stage) {
            withFrameNanos { }
            stage++
        }
    }
    return stage
}

/**
 * The rows of a list built a few at a time, for one inside a page that scrolls as a whole, which builds
 * every row it is given at once: the version list, all of it in one frame, stopped the page's fade, or the
 * tap on "show more", for as long as its rows took.
 */
@Stable
class StagedRows internal constructor(built: Int = ROWS_A_FRAME) {
    private var built by mutableIntStateOf(built)

    /** How many of [count] rows may be composed yet. */
    @Composable
    fun of(count: Int): Int {
        if (built < count) {
            LaunchedEffect(built, count) {
                withFrameNanos { }
                built += ROWS_A_FRAME
            }
        }
        return minOf(built, count)
    }

    /** Back to [count] rows, the list folded: unfolding it again builds the others a few at a time too. */
    fun foldTo(count: Int) {
        built = minOf(built, count)
    }

    internal companion object {
        /** Saved with the page, so one coming back shows every row at once and gets its scroll position back. */
        val Saver: Saver<StagedRows, Int> = Saver(save = { it.built }, restore = { StagedRows(it) })
    }
}

private const val ROWS_A_FRAME = 2

@Composable
fun rememberStagedRows(): StagedRows = rememberSaveable(saver = StagedRows.Saver) { StagedRows() }
