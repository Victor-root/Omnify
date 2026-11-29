package com.looker.droidify.compose.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
