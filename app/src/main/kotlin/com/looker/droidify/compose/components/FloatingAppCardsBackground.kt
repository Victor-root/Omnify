package com.looker.droidify.compose.components

import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.looker.droidify.compose.theme.AccentHeaderCornerRadius
import com.looker.droidify.compose.theme.LocalBackgroundStyle
import com.looker.droidify.compose.theme.LocalEdgeToEdge
import com.looker.droidify.compose.theme.LocalIsTelevision
import com.looker.droidify.datastore.model.BackgroundStyle
import kotlinx.coroutines.delay
import kotlin.math.PI

/**
 * The abstract backdrop behind a screen's real content, in the style the user picked in the settings
 * ([LocalBackgroundStyle]): tinted from their accent and following the light, dark and black themes,
 * with a slow drift so it never looks frozen. Purely cosmetic: ignores touch, never intercepts input.
 *
 * Meant to be the FIRST child inside a screen's own content [Box] (right after applying
 * `contentPadding`, before the real list/content), so whatever the screen composes afterwards in
 * that same Box draws on top and is never obscured by this. Use [PaddingValues.forFloatingBackground]
 * rather than a screen's raw `contentPadding` for this specific composable's own modifier — see that
 * function's doc comment for why.
 *
 * Off on TV unless [enableOnTelevision] is set, which [com.looker.droidify.compose.tv.TvAccentBackground]
 * does: most TV screens paint their own solid surface and would only be covered by it.
 */
@Composable
fun FloatingAppCardsBackground(
    modifier: Modifier = Modifier,
    // Off on TV by default; TvAccentBackground opts in so TV screens get the chosen backdrop.
    enableOnTelevision: Boolean = false,
    // Multiplies the strength of the decoration. TV sits ~1.7× the phone value so it reads clearly on
    // the big screen (its content is sparser and further away). Phone callers keep 1×.
    intensity: Float = 1f,
) {
    if (LocalIsTelevision.current && !enableOnTelevision) return
    val background = MaterialTheme.colorScheme.background
    // Read off the theme actually applied, not the system setting, so a forced light or dark theme gets
    // its own look.
    val dark = background.luminance() < 0.5f
    // The user's own chosen accent (MaterialTheme.colorScheme.primary is that accent, not a muted
    // derived tone, only made readable on the page: see DroidifyTheme.withReadableAccent) as the seed
    // for every colour.
    val accent = MaterialTheme.colorScheme.primary
    val style = LocalBackgroundStyle.current
    if (style == BackgroundStyle.NONE) {
        Spacer(modifier.fillMaxSize().background(if (dark) Color.Black else Color.White))
        return
    }
    if (style == BackgroundStyle.AURORA) {
        AuroraBackground(modifier, accent, dark, intensity)
        return
    }
    val tones = remember(accent, dark, background, intensity) {
        BackdropTones(accent, dark, black = background == Color.Black, intensity)
    }
    val clock = rememberDriftClock()
    // The clock is read inside the draw lambda only, so each tick re-runs that draw and nothing else.
    Spacer(
        modifier
            .fillMaxSize()
            // The glows are larger than the screen on purpose, and drawing is not clipped by default:
            // without this they spill over whatever sits beside the backdrop (the TV's side rail).
            // Drawn into a texture of its own and kept there: between two drift steps, and through every
            // frame of a scroll or a screen transition, the GPU lays that texture down once instead of
            // drawing every gradient, wave and grain again. The base is opaque, so the result is the same.
            .graphicsLayer(clip = true, compositingStrategy = CompositingStrategy.Offscreen)
            .drawWithCache {
                val backdrop = Backdrop(style, tones, size, density)
                onDrawBehind {
                    val phase = 2 * PI.toFloat() * (clock.value % BackdropCycleMillis) / BackdropCycleMillis
                    with(backdrop) { drawBackdrop(phase) }
                }
            },
    )
}

/**
 * How long a backdrop's drift has been running, in milliseconds, moving on every [DriftStepMillis].
 *
 * A drift this slow moves less than a pixel between two steps, so following the display's refresh rate
 * showed nothing more, and it cost a full-screen redraw on every frame of every screen, for as long as
 * the app is open: on a 120 Hz phone or a TV's slow GPU, the bulk of what the app ever draws. Between two
 * steps nothing runs at all, so a screen at rest lets the CPU and GPU sleep.
 *
 * Follows the system's animation scale like any other animation, and stands still when it is off.
 */
@Composable
private fun rememberDriftClock(): State<Long> {
    val clock = remember { mutableLongStateOf(0L) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        var elapsedNanos = 0L
        // Stands still with the screen it lies behind: the home stays composed under the others (see
        // HomeLayer), and picks the drift up where it left it.
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var last = withInfiniteAnimationFrameNanos { it }
            while (true) {
                delay(DriftStepMillis)
                val now = withInfiniteAnimationFrameNanos { it }
                val scale = coroutineContext[MotionDurationScale]?.scaleFactor ?: 1f
                if (scale > 0f) {
                    elapsedNanos += ((now - last) / scale).toLong()
                    clock.longValue = elapsedNanos / 1_000_000
                }
                last = now
            }
        }
    }
    return clock
}

private const val DriftStepMillis = 50L

/**
 * The original backdrop, kept as [BackgroundStyle.AURORA]: a handful of large, softly overlapping
 * colour fields drifting very slowly over the plain neutral background, like the diffuse colour wash
 * on Aurora Store's own icon rather than any literal shape.
 */
@Composable
private fun AuroraBackground(modifier: Modifier, accent: Color, dark: Boolean, intensity: Float) {
    val alpha = (if (dark) DarkAlpha else LightAlpha) * intensity
    val palette = remember(accent) { auroraPaletteFrom(accent) }
    // Read directly inside the Canvas draw lambda below (not hoisted via `by`), so only that draw phase
    // re-runs on each tick instead of the whole composable recomposing.
    val clock = rememberDriftClock()
    // Everything is drawn into ONE Canvas/layer with additive blending, not one Box per blob: several
    // separately composited layers (even borderless ones) still showed as visually distinct dots
    // where they overlapped instead of merging into a continuous colour field. A single draw pass
    // blending every gradient with BlendMode.Plus is what actually reads as one flowing multi-colour
    // wash.
    // BlendMode.Plus needs an alpha channel to blend against — drawn straight onto the screen's own
    // opaque backing surface it composites wrong (nothing visible at all). Forcing this Canvas into
    // its own offscreen ARGB layer first gives it one; that whole layer is then composited normally
    // on top of the real background.
    Canvas(
        modifier
            .fillMaxSize()
            // One layer for both: clipToBounds is itself a clipping graphicsLayer on the same bounds.
            .graphicsLayer(clip = true, compositingStrategy = CompositingStrategy.Offscreen),
    ) {
        AURORA_BLOB_SPECS.forEachIndexed { index, spec ->
            val center = Offset(
                x = size.width * (0.5f + spec.xBias / 2f) + spec.driftDp.dp.toPx() * spec.driftX(clock.value),
                y = size.height * (0.5f + spec.yBias / 2f) + spec.driftDp.dp.toPx() * spec.driftY(clock.value),
            )
            val radius = spec.sizeDp.dp.toPx()
            val color = palette[index]
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = alpha), color.copy(alpha = 0f)),
                    center = center,
                    radius = radius,
                ),
                radius = radius,
                center = center,
                blendMode = BlendMode.Plus,
            )
        }
    }
}

/**
 * [this] with its bottom inset (the navigation-bar-safe area a `Scaffold`'s default
 * `contentWindowInsets` reserves) dropped when edge-to-edge is on — for [FloatingAppCardsBackground]'s
 * own modifier specifically, never for a screen's real (interactive) content padding.
 *
 * Confirmed real on a physical device: a `Scaffold` always paints its own (theme-neutral, never
 * accent-coloured — see `DroidifyTheme.withNeutralSurfaces`) `containerColor` across its FULL bounds,
 * genuinely reaching under a transparent edge-to-edge navigation bar; only the CONTENT handed
 * `contentPadding` is inset away from that bar, not the Scaffold's own background paint. With every
 * caller previously padding this composable by the same full `contentPadding` as their real content,
 * the aurora wash stopped artificially short of the bottom edge, leaving that flat, static, neutral
 * `containerColor` as the only thing visible under the nav bar — a hard seam that never moved or
 * followed the live accent, exactly matching the reported bug. Dropping just the bottom inset here
 * lets the wash itself reach the transparent bar and blend with it, while a screen's actual
 * interactive content keeps its full, correct `contentPadding` (still clear of the gesture area).
 *
 * The bottom inset is kept when edge-to-edge is OFF: `DroidifyTheme` then paints its own opaque accent
 * bar over that exact region regardless (see its edge-to-edge Box), so there is nothing to blend with
 * there. The side insets are always dropped: in landscape, the navigation bar and a camera cutout sit
 * on the sides, and the wash stopping short of them left a plain strip down each edge.
 */
@Composable
fun PaddingValues.forFloatingBackground(): PaddingValues = PaddingValues(
    // Up behind the header's rounded corners, which would otherwise show the plain container there.
    top = if (LocalIsTelevision.current) {
        calculateTopPadding()
    } else {
        (calculateTopPadding() - AccentHeaderCornerRadius).coerceAtLeast(0.dp)
    },
    bottom = if (LocalEdgeToEdge.current) 0.dp else calculateBottomPadding(),
)

private data class AuroraBlobSpec(
    val xBias: Float,
    val yBias: Float,
    val sizeDp: Int,
    val driftDp: Int,
    val durationMs: Int,
    val delayMs: Int,
)

/** [sizeDp] is large on purpose (well beyond a typical phone's width): with several such fields
 *  overlapping across most of the screen and blending additively, the result reads as one
 *  continuous colour wash rather than a handful of separate glowing dots. One entry per colour in
 *  [auroraPaletteFrom]'s output — matched by index in the draw loop above. */
private val AURORA_BLOB_SPECS = listOf(
    AuroraBlobSpec(-0.85f, -0.9f, 340, 42, 18000, 0),
    AuroraBlobSpec(0.9f, -0.75f, 300, 38, 21000, 3000),
    AuroraBlobSpec(-0.8f, 0.15f, 360, 46, 19500, 6000),
    AuroraBlobSpec(0.85f, 0.4f, 310, 40, 23000, 1500),
    AuroraBlobSpec(-0.6f, 0.9f, 330, 44, 20000, 4500),
    AuroraBlobSpec(0.65f, 0.92f, 290, 36, 22000, 7500),
)

/** Builds an analogous palette (one entry per [AURORA_BLOB_SPECS] item) around the user's own
 *  accent colour by rotating its hue in HSV space — the same "harmonious variations of one seed
 *  colour" technique most palette generators use, rather than picking unrelated hues. Saturation
 *  and value are nudged too (not just hue) so the palette has some lightness variety instead of
 *  every blob reading as the exact same brightness. */
private fun auroraPaletteFrom(seed: Color): List<Color> {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(seed.toArgb(), hsv)
    return HUE_OFFSETS.map { (hueOffset, satFactor, valueFactor) ->
        val shifted = floatArrayOf(
            (hsv[0] + hueOffset).mod(360f),
            (hsv[1] * satFactor).coerceIn(0.35f, 1f),
            (hsv[2] * valueFactor).coerceIn(0.55f, 1f),
        )
        Color(android.graphics.Color.HSVToColor(shifted))
    }
}

/** (hue shift in degrees, saturation multiplier, value multiplier) per blob — spread around the
 *  colour wheel rather than clustered, so the palette reads as varied even from a fairly narrow
 *  seed hue. */
private val HUE_OFFSETS = listOf(
    Triple(-50f, 0.9f, 1.05f),
    Triple(-24f, 1f, 0.9f),
    Triple(0f, 1f, 1f),
    Triple(20f, 0.85f, 1.1f),
    Triple(42f, 1f, 0.95f),
    Triple(65f, 0.8f, 1f),
)

// Additive blending brightens every overlap, so the base strength stays a little lower than the
// single-blob version did to avoid a washed-out look where three or four fields stack up.
private const val LightAlpha = 0.14f
private const val DarkAlpha = 0.22f

/** Two independent, oddly-ratioed axes (this duration vs. its own *1.3) so the drift traces a slow,
 *  organic loop rather than a straight line back and forth — an aurora doesn't pulse on a metronome.
 *  The delay staggers each blob's phase, same idea as a negative CSS animation-delay. */
private fun AuroraBlobSpec.driftX(elapsedMillis: Long): Float = drift(elapsedMillis + delayMs, durationMs)

private fun AuroraBlobSpec.driftY(elapsedMillis: Long): Float =
    drift(elapsedMillis + delayMs + 900, (durationMs * 1.3f).toInt())

/** Eased from -1 to 1 over [durationMillis], then back again. */
private fun drift(timeMillis: Long, durationMillis: Int): Float {
    val position = (timeMillis % (2L * durationMillis)).toFloat() / durationMillis
    val fraction = if (position <= 1f) position else 2f - position
    return 2f * LinearOutSlowInEasing.transform(fraction) - 1f
}
