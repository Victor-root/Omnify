package com.looker.droidify.compose.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.looker.droidify.R
import com.looker.droidify.compose.theme.EmphasizedDecelerate
import com.looker.droidify.compose.theme.LocalOnAccentBarColor
import kotlinx.coroutines.delay

/**
 * A header's [title] (the home's wordmark, a page's name), standing aside for a sync bar while a sync
 * runs: two independently shown/hidden pieces overlaid in a [Box]. [title] puts the modifier it is
 * handed on the text to reveal and erase.
 *
 * The wordmark is revealed and erased with a hand-drawn horizontal mask ([drawWithContent] +
 * [clipRect]) bound to its own [AnimatedVisibility] transition, not [expandHorizontally]/
 * [shrinkHorizontally] or any other [Alignment]-driven transition: those resize the composable's own
 * layout width over the course of the animation, which is fine for the wavy bar below (nothing to
 * misalign) but would make the wordmark's text reflow/re-measure mid-reveal. Its AnimatedVisibility
 * instead uses [EnterTransition.None]/[ExitTransition.None], so the Text is measured and placed at
 * its final size for the transition's whole duration; only the pixels the mask lets through change,
 * so it never slides, resizes, or affects the action buttons in the TopAppBar's separate slot.
 * Entering, the clip's right edge runs 0 -> size.width, revealing left to right (the leftmost glyph
 * first). Leaving, the clip's LEFT edge runs 0 -> size.width, erasing left to right too, not the
 * mirror image a size-based shrink would give it. Both progresses come from `transition.animateFloat`
 * (this AnimatedVisibility's own transition), not an independent `animateFloatAsState`, so they're
 * torn down the moment the Text itself is, same as the wavy bar's still-built-in transitions below,
 * and are always in absolute local pixels, never `Alignment.Start`/`End`, so the sweep direction is
 * identical whatever the layout direction resolves to.
 *
 * The wavy bar keeps its original matched expandHorizontally(Start)/shrinkHorizontally(End) pair
 * (mirrors the home's search field reveal), which already reads correctly and isn't part of this.
 *
 * Two separate [AnimatedVisibility]s rather than one [AnimatedContent], since the latter's own
 * container-size reconciliation between a short wordmark and a bar filling the whole row fought the
 * per-content transitions instead of leaving them alone, and it also stops the wavy bar's own
 * animation the moment it finishes leaving instead of running it forever off-screen. Replaces the old
 * strip that used to sit under the tabs and cost the app list real height for every sync; the action
 * buttons beside the title live in a separate TopAppBar slot, so they never move.
 *
 * No visible label: "syncing" runs long in several locales (German, French, ...) and would crowd the
 * action buttons on a phone-width bar, unlike the old full-width strip that had room to spare. Spoken
 * to accessibility services only.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HeaderTitleOrSync(
    syncing: Boolean,
    // How far the whole synchronisation has come, repositories and external sources together; shown
    // beside the bar, and with it only.
    syncFraction: Float?,
    // Stops the sync: the bar, tapped twice, says so for a moment before it gives way to the name.
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    title: @Composable (Modifier) -> Unit,
) {
    val syncingLabel = stringResource(R.string.syncing)
    val cancelLabel = stringResource(R.string.sync_cancel_action)
    val haptics = LocalHapticFeedback.current
    var cancelled by remember { mutableStateOf(false) }
    LaunchedEffect(cancelled) {
        if (cancelled) {
            delay(CANCELLED_SHOWN_MS)
            cancelled = false
        }
    }
    val cancel = {
        if (!cancelled) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            cancelled = true
            onCancel()
        }
    }
    // Shown on past the sync's end while the cancellation is said, so the bar leaves only after that.
    val shown = syncing || cancelled
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
        AnimatedVisibility(
            visible = !shown,
            enter = EnterTransition.None,
            exit = ExitTransition.None,
        ) {
            // 0 while this Text is entering (both PreEnter and Visible map to it), animating 0 -> 1
            // only across PreEnter -> Visible. Drives the clip's right edge.
            val enterProgress by transition.animateFloat(
                transitionSpec = { tween(260) },
                label = "titleEnter",
            ) { state -> if (state == EnterExitState.PreEnter) 0f else 1f }
            // Mirror image of enterProgress: 0 while this Text is still fully shown (PreEnter and
            // Visible both map to it), animating 0 -> 1 only across Visible -> PostExit. Drives the
            // clip's left edge, so leaving erases left to right instead of mirroring the reveal.
            val exitProgress by transition.animateFloat(
                transitionSpec = { tween(260) },
                label = "titleExit",
            ) { state -> if (state == EnterExitState.PostExit) 1f else 0f }
            title(
                Modifier.drawWithContent {
                    // Visible span is [size.width * exitProgress, size.width * enterProgress]. Entering,
                    // exitProgress is pinned at 0 and the right edge alone sweeps 0 -> size.width.
                    // Leaving, enterProgress is pinned at 1 and the left edge alone sweeps the same
                    // 0 -> size.width, eating the text away left to right rather than right to left.
                    clipRect(left = size.width * exitProgress, right = size.width * enterProgress) {
                        this@drawWithContent.drawContent()
                    }
                },
            )
        }
        AnimatedVisibility(
            visible = shown,
            enter = expandHorizontally(tween(260), expandFrom = Alignment.Start) + fadeIn(tween(260)),
            exit = shrinkHorizontally(tween(260), shrinkTowards = Alignment.End) + fadeOut(tween(260)),
            modifier = Modifier
                .pointerInput(Unit) { detectTapGestures(onDoubleTap = { cancel() }) }
                .semantics { onClick(label = cancelLabel) { cancel(); true } },
        ) {
            AnimatedContent(
                targetState = cancelled,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                label = "syncCancelled",
            ) { isCancelled ->
                if (isCancelled) {
                    SyncCancelled()
                } else {
                    // The same wavy bar shown while an app installs, so the two read as the same kind of
                    // work. Fills the width the caller's weight(1f) hands this composable (see the title
                    // block above), so it reaches to (almost) the action buttons on any screen size
                    // instead of a fixed dp guess that undershoots a wide bar and risks overflowing a
                    // narrow one.
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LinearWavyProgressIndicator(
                            // Its own layer: its every frame drew the whole header again (see LoadingBar).
                            modifier = Modifier
                                .weight(1f)
                                .graphicsLayer()
                                .semantics { contentDescription = syncingLabel },
                            color = LocalOnAccentBarColor.current,
                            trackColor = LocalOnAccentBarColor.current.copy(alpha = 0.24f),
                        )
                        if (syncFraction != null) {
                            Spacer(Modifier.width(8.dp))
                            SyncPercent(fraction = syncFraction, color = LocalOnAccentBarColor.current)
                        }
                    }
                }
            }
        }
    }
}

/** How long the header says a sync was cancelled before the name comes back. */
internal const val CANCELLED_SHOWN_MS = 1400L

/**
 * What the sync bar turns into once cancelled: the line, gone flat, draws back into its middle while
 * a cross and "Cancelled" grow in its place.
 */
@Composable
private fun SyncCancelled() {
    val onAccent = LocalOnAccentBarColor.current
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(650, easing = EmphasizedDecelerate)) }
    Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.fillMaxWidth().height(24.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .graphicsLayer {
                    scaleX = 1f - progress.value
                    alpha = 1f - progress.value
                }
                .background(onAccent.copy(alpha = 0.8f), CircleShape),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.graphicsLayer {
                alpha = progress.value
                val scale = 0.85f + 0.15f * progress.value
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0f, 0.5f)
            },
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = null,
                tint = onAccent,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = stringResource(R.string.sync_cancelled),
                color = onAccent,
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}
