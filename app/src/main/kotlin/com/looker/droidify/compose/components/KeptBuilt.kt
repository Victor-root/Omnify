package com.looker.droidify.compose.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.looker.droidify.compose.theme.swallowTouches

/**
 * Whether the content this is read in is out of sight, kept built under something else (see [KeptBuilt]). An
 * animation that never ends would otherwise go on unseen, redrawing at every frame.
 */
val LocalScreenCovered = staticCompositionLocalOf<() -> Boolean> { { false } }

/**
 * Keeps [content] built while something else is over it, for what is too heavy to be built again on the way
 * back. While [isCovered], fully out of sight, it is not drawn and what moves in it stands still
 * ([LocalScreenCovered]). While not [isOnTop], covered or on its way there or back, it takes no touch, is not
 * read out and is not given what changes meanwhile (see [HeldWhileHidden]).
 */
@Composable
fun KeptBuilt(
    isCovered: () -> Boolean,
    isOnTop: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val isOuterCovered = LocalScreenCovered.current
    val currentIsCovered by rememberUpdatedState(isCovered)
    val covered = remember(isOuterCovered) { { currentIsCovered() || isOuterCovered() } }
    Box(
        modifier
            .fillMaxSize()
            // Nothing is drawn at zero opacity.
            .graphicsLayer { alpha = if (covered()) 0f else 1f }
            .then(if (isOnTop) Modifier else Modifier.clearAndSetSemantics {})
            .swallowTouches(!isOnTop),
    ) {
        CompositionLocalProvider(LocalScreenCovered provides covered) {
            HeldWhileHidden(isHidden = !isOnTop, content = content)
        }
    }
}

/**
 * [content] as it last was in sight while [isHidden], its latest version waiting for it to be seen again: what
 * a hidden part of the screen is made of would otherwise be composed again each time anything it is given
 * changes, at every letter typed in the search for the tabs out of sight.
 */
@Composable
fun HeldWhileHidden(isHidden: Boolean, content: @Composable () -> Unit) {
    val held = remember { Held(content) }
    if (!isHidden) held.content = content
    held.content()
}

private class Held(var content: @Composable () -> Unit)
