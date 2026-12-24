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
 * ([LocalScreenCovered]). While not [isOnTop], covered or on its way there or back, it takes no touch and is
 * not read out.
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
        CompositionLocalProvider(LocalScreenCovered provides covered, content = content)
    }
}
