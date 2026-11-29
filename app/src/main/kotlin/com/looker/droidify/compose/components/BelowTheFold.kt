package com.looker.droidify.compose.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos

/**
 * Whether a page may compose what lies below the fold: false for the frame its content first shows in,
 * true from the next one on. That first frame then holds only what can be seen, where it held the whole
 * page at once, its slowest by far, while the page was still fading in. Saved with the page, so one
 * coming back shows everything at once and gets its scroll position back.
 */
@Composable
fun rememberBelowTheFoldReady(): Boolean {
    var ready by rememberSaveable { mutableStateOf(false) }
    if (!ready) {
        LaunchedEffect(Unit) {
            withFrameNanos { }
            ready = true
        }
    }
    return ready
}
