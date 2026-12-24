package com.looker.droidify.compose.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

private val RingStroke = 4.dp
private val WaveAmplitude = 1.5.dp
private val WaveLength = 15.dp

/** Distance between two sampled points of the wave: small enough to read as a smooth curve. */
private val WaveStep = 2.dp
private const val WaveCycleMillis = 1000
private const val SpinMillis = 1600
private const val SweepMillis = 800
private const val MinSweep = 0.15f
private const val MaxSweep = 0.65f

/** Share of the progress at each end over which the wave flattens, so a full ring closes cleanly. */
private const val FlatEdge = 0.1f

/** How much of its third of the ring the lit part covers. */
private const val LIT_ARC = 0.8f

/**
 * The wavy progress ring of [androidx.compose.material3.CircularWavyProgressIndicator], but drawn along
 * a rounded rectangle instead of a circle, so it can run all the way around a square-ish app icon.
 * A [cornerSize] of 50 % gives back a plain circle.
 *
 * The outline runs just outside the space it is given, far enough out (half the stroke plus the wave's
 * amplitude) that neither the stroke nor the inner crests of the wave cover the box: it hugs an icon's
 * border from the outside, with its corners kept concentric to the icon's. [progress] null means an indeterminate ring (an arc that spins and breathes),
 * otherwise the ring fills clockwise from the top. The track is a plain neutral outline, like the
 * other wavy indicators of the app. Where animations are off, the wave goes flat and the indeterminate
 * ring lights up a third at a time.
 */
@Composable
fun OutlineWavyProgressIndicator(
    cornerSize: CornerSize,
    modifier: Modifier = Modifier,
    progress: (() -> Float)? = null,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
) {
    val animated = animationsEnabled()
    val motion = if (animated) rememberRingMotion() else null
    val lit = if (animated) null else rememberLitStep()
    // Everything but the animated values is worked out once per size, not on every frame.
    Spacer(
        modifier = modifier
            .fillMaxSize()
            // Its own layer, so its every frame doesn't draw again what it sits in (see LoadingBar).
            .graphicsLayer()
            .drawWithCache {
                val strokePx = RingStroke.toPx()
                val amplitudePx = WaveAmplitude.toPx()
                val outline = outlineOf(size, cornerSize)
                val stroke = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                val measure = PathMeasure().apply { setPath(outline, true) }
                val wavelengthPx = WaveLength.toPx()
                val stepPx = WaveStep.toPx()
                val wave = Path()
                onDrawBehind {
                    drawPath(outline, trackColor, style = stroke)

                    val fraction = progress?.invoke()?.coerceIn(0f, 1f)
                    val from: Float
                    val to: Float
                    val amplitude: Float
                    if (fraction == null && lit != null) {
                        from = lit.value * measure.length / LIT_STEPS
                        to = from + LIT_ARC * measure.length / LIT_STEPS
                        amplitude = 0f
                    } else if (fraction == null) {
                        from = (motion?.spin?.value ?: 0f) * measure.length
                        to = from + (motion?.sweep?.value ?: MinSweep) * measure.length
                        amplitude = amplitudePx
                    } else {
                        from = 0f
                        to = fraction * measure.length
                        amplitude = if (!animated) 0f else amplitudePx * minOf(1f, fraction / FlatEdge, (1f - fraction) / FlatEdge)
                    }
                    wave.rewind()
                    wave.traceWave(measure, from, to, amplitude, wavelengthPx, motion?.wavePhase?.value ?: 0f, stepPx)
                    drawPath(path = wave, color = color, style = stroke)
                }
            },
    )
}

/**
 * The path the ring runs along around a box of [size] whose corners are [cornerSize]: just outside the
 * box, far enough out (half the stroke plus the wave's amplitude) that neither covers it. Traced
 * clockwise from the middle of the top edge, so a share of its length is the share of the progress.
 */
internal fun Density.outlineOf(size: Size, cornerSize: CornerSize): Path {
    val outset = RingStroke.toPx() / 2 + WaveAmplitude.toPx()
    val bounds = Rect(-outset, -outset, size.width + outset, size.height + outset)
    val radius = (cornerSize.toPx(size, this) + outset).coerceIn(0f, bounds.minDimension / 2)
    return roundedRectPath(bounds, radius)
}

/** A rounded rectangle traced clockwise from the middle of its top edge. */
private fun roundedRectPath(bounds: Rect, radius: Float): Path = Path().apply {
    val diameter = radius * 2
    moveTo(bounds.center.x, bounds.top)
    lineTo(bounds.right - radius, bounds.top)
    arcTo(Rect(bounds.right - diameter, bounds.top, bounds.right, bounds.top + diameter), -90f, 90f, false)
    lineTo(bounds.right, bounds.bottom - radius)
    arcTo(Rect(bounds.right - diameter, bounds.bottom - diameter, bounds.right, bounds.bottom), 0f, 90f, false)
    lineTo(bounds.left + radius, bounds.bottom)
    arcTo(Rect(bounds.left, bounds.bottom - diameter, bounds.left + diameter, bounds.bottom), 90f, 90f, false)
    lineTo(bounds.left, bounds.top + radius)
    arcTo(Rect(bounds.left, bounds.top, bounds.left + diameter, bounds.top + diameter), 180f, 90f, false)
    close()
}

/** What moves in a ring that does: its wave's phase, and the spin and the length of an indeterminate one's arc. */
private class RingMotion(val wavePhase: State<Float>, val spin: State<Float>, val sweep: State<Float>)

@Composable
private fun rememberRingMotion(): RingMotion {
    val transition = rememberInfiniteTransition(label = "outlineWavy")
    val wavePhase = transition.animateFloat(
        initialValue = 0f,
        targetValue = 2 * PI.toFloat(),
        animationSpec = infiniteRepeatable(tween(WaveCycleMillis, easing = LinearEasing)),
        label = "wavePhase",
    )
    val spin = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(SpinMillis, easing = LinearEasing)),
        label = "spin",
    )
    val sweep = transition.animateFloat(
        initialValue = MinSweep,
        targetValue = MaxSweep,
        animationSpec = infiniteRepeatable(
            animation = tween(SweepMillis, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "sweep",
    )
    return remember(wavePhase, spin, sweep) { RingMotion(wavePhase, spin, sweep) }
}

/**
 * Adds to this path the stretch of [measure]'s outline between the distances [from] and [to], bent into
 * a sine wave across the outline. [to] may run past the outline's length: the stretch then wraps around
 * the start, and the wave stays continuous across it.
 */
private fun Path.traceWave(
    measure: PathMeasure,
    from: Float,
    to: Float,
    amplitude: Float,
    wavelength: Float,
    phase: Float,
    step: Float,
) {
    var distance = from
    while (true) {
        val d = minOf(distance, to)
        val at = d % measure.length
        val position = measure.getPosition(at)
        val tangent = measure.getTangent(at)
        val offset = amplitude * sin(2 * PI.toFloat() * d / wavelength + phase)
        val point = Offset(position.x - tangent.y * offset, position.y + tangent.x * offset)
        if (d == from) moveTo(point.x, point.y) else lineTo(point.x, point.y)
        if (d >= to) break
        distance += step
    }
}
