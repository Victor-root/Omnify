package com.looker.droidify.compose.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.progressSemantics
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/*
 * The progress indicators for a device whose animations are switched off. Material's say "working on it" by
 * moving, and freeze there into a plain line or ring that says nothing: a wait whose progress is known fills
 * up instead, and any other shows three dots lighting up in turn.
 */

/**
 * False once the system's animations are switched off, or while nobody can see them
 * ([LocalScreenCovered]). Read from the very scale Compose's animations run at, so it is true exactly when
 * they move, and follows a change made while the app is open.
 */
@Composable
fun animationsEnabled(): Boolean {
    if (LocalScreenCovered.current()) return false
    val motion = rememberCoroutineScope().coroutineContext[MotionDurationScale] ?: return true
    return motion.scaleFactor > 0f
}

/** The moving circle [indicator], given [modifier], or [LoadingDots] in its place where nothing moves. */
@Composable
fun SpinnerOrDots(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    indicator: @Composable (Modifier) -> Unit,
) {
    if (animationsEnabled()) indicator(modifier) else LoadingDots(modifier.size(SpinnerSize), color)
}

/** [SpinnerOrDots] for a moving bar. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BarOrDots(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    indicator: @Composable (Modifier) -> Unit,
) {
    if (animationsEnabled()) {
        indicator(modifier)
    } else {
        LoadingDots(modifier.height(WavyProgressIndicatorDefaults.LinearContainerHeight), color)
    }
}

/** Three dots lighting up in turn, in the middle of the space given: nothing moves, but something still
 *  happens. Paced by a plain delay, the one thing the system's animation setting does not stop. */
@Composable
fun LoadingDots(modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.primary) {
    val lit = rememberLitStep()
    Canvas(modifier.progressSemantics()) {
        val diameter = minOf(size.width * 0.22f, size.height * 0.6f, MaxDotSize.toPx())
        repeat(LIT_STEPS) { index ->
            drawCircle(
                color = color,
                radius = diameter / 2,
                center = Offset(center.x + (index - 1) * diameter * DOT_SPACING, center.y),
                alpha = if (index == lit.value) 1f else UNLIT_ALPHA,
            )
        }
    }
}

/** Which of the [LIT_STEPS] parts of an indicator is lit, moving on by itself. */
@Composable
internal fun rememberLitStep(): State<Int> {
    val step = remember { mutableIntStateOf(0) }
    val covered = LocalScreenCovered.current()
    LaunchedEffect(covered) {
        while (!covered) {
            delay(LIT_STEP_MS)
            step.intValue = (step.intValue + 1) % LIT_STEPS
        }
    }
    return step
}

/**
 * The very first catalogue's progress, the longest wait of the app: the usual spinner around how far it has
 * come ([fraction]), or a ring filling up where animations are off. No figure before there is something to
 * say (waiting for the network, for the first server): standing at 0 %, it would read as stuck.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FirstSyncProgress(fraction: Float?, trackColor: Color, modifier: Modifier = Modifier) {
    val known = fraction?.takeIf { it >= 0.01f }
    if (animationsEnabled()) {
        Box(contentAlignment = Alignment.Center, modifier = modifier) {
            CircularWavyProgressIndicator(modifier = Modifier.size(64.dp), trackColor = trackColor)
            if (known != null) {
                Text(
                    text = syncPercentText(known),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    } else {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier) {
            if (known != null) {
                Box(contentAlignment = Alignment.Center) {
                    val stroke = with(LocalDensity.current) { Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round) }
                    CircularWavyProgressIndicator(
                        progress = { known },
                        trackColor = trackColor,
                        stroke = stroke,
                        trackStroke = stroke,
                        amplitude = NoWave,
                        modifier = Modifier.size(120.dp),
                    )
                    Text(
                        text = syncPercentText(known),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
            LoadingDots(Modifier.size(48.dp, 16.dp))
        }
    }
}

/** A wavy indicator's amplitude where its wave could not run: none. */
internal val NoWave: (Float) -> Float = { 0f }

internal const val LIT_STEPS = 3
private const val LIT_STEP_MS = 450L
private const val UNLIT_ALPHA = 0.3f
private const val DOT_SPACING = 1.55f
private val MaxDotSize = 10.dp

/** The size of Material's own spinner. */
private val SpinnerSize = 48.dp
