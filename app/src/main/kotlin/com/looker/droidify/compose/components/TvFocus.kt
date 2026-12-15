package com.looker.droidify.compose.components

import android.util.Log
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.looker.droidify.BuildConfig
import com.looker.droidify.compose.theme.LocalIsTelevision
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Android TV overscan safe-area inset: every screen with a scrollable grid/list should add this to its
 * content padding so a focused item's scaled-up highlight near a screen edge isn't clipped by the TV's
 * overscan. Shared so every screen uses the same inset instead of drifting apart.
 */
val TvOverscan = 24.dp

/**
 * Temporary D-pad navigation diagnostics: when [debugLabel] is set on a `tvFocus*`/`tvReadable`/
 * `tvPageScroll` call, every focus gain and every D-pad key seen by [Modifier.tvDpadKeyLog] is logged
 * under this tag with a timestamp, so a logcat capture (`adb logcat -s TvFocusDebug`) shows exactly
 * which element gained focus after which key press — far more precise than a verbal description for
 * chasing an intermittent "down jumps back up" / "left jumps to the bottom" style bug. Remove once the
 * underlying issue is found; not meant to ship long-term (labels are opt-in and default to null/no-op
 * everywhere they aren't explicitly passed, so leaving this in is otherwise inert).
 */
internal const val TV_FOCUS_DEBUG_TAG = "TvFocusDebug"

/** Takes the message as a lambda so that outside debug builds it is never even built. */
internal inline fun tvFocusDebugLog(message: () -> String) {
    if (BuildConfig.TRACES) Log.d(TV_FOCUS_DEBUG_TAG, message())
}

/**
 * Android TV D-pad navigation diagnostics: logs every key event this node's `onPreviewKeyEvent` sees,
 * before anything else on the screen gets a chance to act on or consume it — attach at a screen's root
 * (e.g. the `Scaffold`'s own modifier) to get one authoritative timeline of every D-pad press, to
 * correlate against the `tvFocus*` modifiers' own "gained focus" logs elsewhere on the same screen. See
 * [tvFocusDebugLog]. Never consumes the event (always returns false), so it can't change behavior.
 */
fun Modifier.tvDpadKeyLog(screenLabel: String): Modifier = if (!BuildConfig.TRACES) {
    this
} else {
    onPreviewKeyEvent { event ->
        if (event.type == KeyEventType.KeyDown) {
            tvFocusDebugLog { "[$screenLabel] KEY ${event.key} at ${System.currentTimeMillis()}" }
        }
        false
    }
}

/**
 * Android TV only: lands the D-pad focus on [requester] when the screen opens, retrying briefly until its
 * node is laid out. Android TV must always hold focus somewhere, or a remote press with nothing focused
 * times out input dispatch. A no-op on touch.
 */
@Composable
fun TvInitialFocus(requester: FocusRequester) {
    if (!LocalIsTelevision.current) return
    LaunchedEffect(Unit) {
        repeat(20) {
            if (runCatching { requester.requestFocus() }.getOrDefault(false)) return@LaunchedEffect
            delay(50)
        }
    }
}

/**
 * Android TV only: for a sidebar whose pick fills the content beside it. The returned function, called
 * once the pick is made, moves the focus into [requester]'s content, retrying briefly until the new
 * content is laid out.
 */
@Composable
fun rememberTvEnterContent(requester: FocusRequester): () -> Unit {
    var picks by remember { mutableIntStateOf(0) }
    LaunchedEffect(picks) {
        if (picks == 0) return@LaunchedEffect
        repeat(20) {
            if (runCatching { requester.requestFocus() }.getOrDefault(false)) return@LaunchedEffect
            delay(50)
        }
    }
    return { picks++ }
}

/**
 * Android TV only: the focused element scales up and is lifted above its neighbours. Draw-only
 * (graphicsLayer + zIndex), so layout never moves; the zIndex means that when the zoom does spill past
 * the element's box it pops *in front* of its neighbours rather than appearing to collide with them.
 * The modest default keeps that spill small enough to sit within normal row gaps. A no-op on touch. Not
 * suited to full-width rows, whose scaled width would overflow the screen — use [tvFocusFill] there.
 */
@Composable
fun Modifier.tvFocusScale(
    focusedScale: Float = 1.1f,
    debugLabel: String? = null,
    // The scale while not focused: below 1 for an element that grows back to its own size on focus.
    restingScale: Float = 1f,
): Modifier {
    if (!LocalIsTelevision.current) return this
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) focusedScale else restingScale, label = "tvFocusScale")
    return this
        .onFocusChanged {
            focused = it.isFocused
            if (it.isFocused && debugLabel != null) {
                tvFocusDebugLog { "FOCUS -> $debugLabel (tvFocusScale) at ${System.currentTimeMillis()}" }
            }
        }
        .zIndex(if (focused) 1f else 0f)
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
}

/**
 * [tvFocusScale] for an app page's action buttons. In a row filling its pane ([fillWidth]) a button
 * rests a little smaller and grows back to its own size on focus: grown past it, it spilled out of the
 * pane's card. Elsewhere it grows past its size as usual.
 */
@Composable
fun Modifier.tvActionFocusScale(fillWidth: Boolean, debugLabel: String): Modifier = if (fillWidth) {
    tvFocusScale(focusedScale = 1f, debugLabel = debugLabel, restingScale = FILL_WIDTH_RESTING_SCALE)
} else {
    tvFocusScale(1.10f, debugLabel = debugLabel)
}

private const val FILL_WIDTH_RESTING_SCALE = 0.92f

/**
 * Android TV only: turns a non-interactive block (a long description paragraph, the what's-new text…)
 * into a D-pad focus stop with a faint highlight. Without it the remote skips straight over the text
 * from one button to the next; as a focus stop, landing on it scrolls it into view so it can be read.
 * A no-op on touch.
 *
 * Left/right are consumed (not left to Compose's own focus search) rather than merely left alone: a
 * full-width block like this has no horizontal sibling to move to, so a default 2D search's own
 * distance heuristic falls back to whatever candidate is geometrically closest *anywhere on screen* —
 * confirmed with a real device log to jump all the way to the top bar's back button from a block
 * halfway down a long description, which is never useful (there's nothing intentionally reachable that
 * way from here) and reads as the D-pad randomly teleporting focus away.
 */
@Composable
fun Modifier.tvReadable(debugLabel: String? = null): Modifier {
    if (!LocalIsTelevision.current) return this
    var focused by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(8.dp)
    val alpha by animateFloatAsState(if (focused) 0.10f else 0f, label = "tvReadable")
    val primary = MaterialTheme.colorScheme.primary
    return this
        .clip(shape)
        .onFocusChanged {
            focused = it.isFocused
            if (it.isFocused && debugLabel != null) {
                tvFocusDebugLog { "FOCUS -> $debugLabel (tvReadable) at ${System.currentTimeMillis()}" }
            }
        }
        .animatedBackground(shape) { primary.copy(alpha = alpha) }
        .onPreviewKeyEvent { event ->
            val blocked = event.type == KeyEventType.KeyDown &&
                (event.key == Key.DirectionLeft || event.key == Key.DirectionRight)
            if (blocked && debugLabel != null) {
                tvFocusDebugLog {
                    "$debugLabel (tvReadable) blocks ${event.key} at ${System.currentTimeMillis()}"
                }
            }
            blocked
        }
        .focusable()
}

/**
 * Android TV only: explicitly scrolls this element into view whenever it gains D-pad focus, instead of
 * relying on Compose's own default "bring the newly focused node into view" reflex — this same screen
 * already had to work around that default behaving unreliably for the hero card (see the
 * `BringIntoViewSpec` override in AppDetailScreen), so items further down the page (version rows, …)
 * get an explicit, guaranteed request instead of trusting it happens on its own.
 */
@Composable
fun Modifier.tvBringIntoViewOnFocus(): Modifier {
    if (!LocalIsTelevision.current) return this
    val requester = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    return this
        .bringIntoViewRequester(requester)
        .onFocusEvent {
            if (it.isFocused) scope.launch { requester.bringIntoView() }
        }
}

/**
 * Android TV only: when what this holds is swapped for something else ([key] changes) while the focus
 * was inside it, the focus moves to [requester] in the new content. Without it, the focused button
 * leaving the screen (Cancel giving way to Launch at the end of an install) let Android put the focus
 * wherever it chose, often far from where the person was.
 */
@Composable
fun Modifier.tvFocusFollowsSwap(key: Any, requester: FocusRequester): Modifier {
    if (!LocalIsTelevision.current) return this
    // A plain holder, not state: where the focus is must not recompose anything, only be known at
    // the moment the content changes, before the old content and its focus are gone.
    val focus = remember { FocusInside() }
    val focusedAtSwap = remember(key) { focus.inside }
    LaunchedEffect(key) {
        if (focusedAtSwap) runCatching { requester.requestFocus() }
    }
    return onFocusChanged { focus.inside = it.hasFocus }
}

private class FocusInside {
    var inside = false
}

/**
 * Android TV only: makes a tall, non-interactive block (e.g. a README rendered in a WebView) a single
 * D-pad focus stop that pages the surrounding [scrollState] up/down by [stepPx] instead of stepping
 * through the links and images inside it. "Down" pages down until the page bottom, then releases focus;
 * "up" pages up until the page top, then releases (so focus can return to the controls above). A no-op
 * on touch. The block itself should be made non-focusable internally (e.g. a non-focusable WebView) so
 * focus lands here, not on its contents.
 */
@Composable
fun Modifier.tvPageScroll(
    scrollState: ScrollState,
    stepPx: Int,
    debugLabel: String? = null,
    // Explicit hand-off targets for once a bound (top/bottom) is reached, instead of leaving Compose's
    // own default focus search to find one. This node's layout bounds span its full (often off-screen-
    // tall) content rather than just the visible viewport, and that default search reasons about those
    // oversized bounds when picking/settling on a candidate — confirmed via real logcat to silently
    // scroll the page back up by ~300px right after paging to the very bottom, even though it reported
    // having "moved focus" and no focus change was actually observed. Null means "nothing to hand off
    // to here" — the event is still consumed, just without moving focus or touching scroll further.
    downTarget: FocusRequester? = null,
    upTarget: FocusRequester? = null,
): Modifier {
    if (!LocalIsTelevision.current) return this
    val scope = rememberCoroutineScope()
    return this
        .onPreviewKeyEvent { event ->
            if (event.type != KeyEventType.KeyDown || stepPx <= 0) {
                false
            } else if (event.key == Key.DirectionDown && scrollState.value < scrollState.maxValue) {
                if (debugLabel != null) {
                    tvFocusDebugLog {
                        "$debugLabel (tvPageScroll) consumes DOWN, scrollState=${scrollState.value}/" +
                            "${scrollState.maxValue} at ${System.currentTimeMillis()}"
                    }
                }
                scope.launch { scrollState.animateScrollBy(stepPx.toFloat()) }
                true
            } else if (event.key == Key.DirectionUp && scrollState.value > 0) {
                if (debugLabel != null) {
                    tvFocusDebugLog {
                        "$debugLabel (tvPageScroll) consumes UP, scrollState=${scrollState.value}/" +
                            "${scrollState.maxValue} at ${System.currentTimeMillis()}"
                    }
                }
                scope.launch { scrollState.animateScrollBy(-stepPx.toFloat()) }
                true
            } else if (event.key == Key.DirectionDown || event.key == Key.DirectionUp) {
                // Hands off focus explicitly rather than leaving it to Compose's own default focus
                // search — see this function's own doc comment on downTarget/upTarget for why. The
                // "bring the newly focused item into view" scroll this can still trigger is suppressed at
                // the screen level (see ExternalAppDetailScreen's own BringIntoViewSpec override) rather
                // than fought here, since that reflex fires on every focus change below this point, not
                // just this one hand-off.
                val target = if (event.key == Key.DirectionDown) downTarget else upTarget
                val moved = target?.let { runCatching { it.requestFocus() }.isSuccess } ?: false
                if (debugLabel != null) {
                    tvFocusDebugLog {
                        "$debugLabel (tvPageScroll) at bound, requestFocus(${event.key})=$moved, scrollState=" +
                            "${scrollState.value}/${scrollState.maxValue} at ${System.currentTimeMillis()}"
                    }
                }
                true
            } else {
                false
            }
        }
        .onFocusChanged {
            if (it.isFocused && debugLabel != null) {
                tvFocusDebugLog { "FOCUS -> $debugLabel (tvPageScroll) at ${System.currentTimeMillis()}" }
            }
        }
        .focusable()
}

/**
 * D-pad bridge: when the focused descendant is at the bottom of this container and the user presses
 * "down", hand focus to [target] (typically the screen content below a top bar or tab row). Material3's
 * top bars and tab rows don't release focus downward on their own, leaving a remote user stuck in the
 * header; this is the explicit escape hatch. A no-op on touch (touch never sends D-pad keys), so it
 * needs no television guard.
 */
fun Modifier.tvDpadDownTo(target: FocusRequester, debugLabel: String? = null): Modifier =
    onPreviewKeyEvent { event ->
        if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown) {
            val result = runCatching { target.requestFocus() }
            if (debugLabel != null) {
                tvFocusDebugLog {
                    "$debugLabel (tvDpadDownTo) redirects DOWN, requestFocus success=" +
                        "${result.isSuccess} at ${System.currentTimeMillis()}"
                }
            }
            result.isSuccess
        } else {
            false
        }
    }

/**
 * Android TV only: fills the background of a focused composable with a soft accent tint, aligned to
 * the element's own bounds and [shape]. Layout-neutral (only a background draw, no size change), so it
 * is safe inside scrolling lists and is the right choice for full-width rows (section headers, list
 * rows) where a scale would overflow the screen edges. A no-op on touch.
 *
 * The [clip] is applied first, above the caller's `clickable`, so the focused element's default
 * Material focus indication (a grey state layer drawn on the clickable's own rectangular bounds) is
 * forced into the same rounded [shape]; otherwise that grey layer stays a hard square regardless of
 * the fill shape.
 */
@Composable
fun Modifier.tvFocusFill(
    shape: Shape,
    color: Color = MaterialTheme.colorScheme.primary,
    debugLabel: String? = null,
): Modifier {
    if (!LocalIsTelevision.current) return this
    var focused by remember { mutableStateOf(false) }
    val alpha by animateFloatAsState(if (focused) 0.16f else 0f, label = "tvFocusFill")
    return this
        .clip(shape)
        .onFocusChanged {
            focused = it.isFocused
            if (it.isFocused && debugLabel != null) {
                tvFocusDebugLog { "FOCUS -> $debugLabel (tvFocusFill) at ${System.currentTimeMillis()}" }
            }
        }
        .animatedBackground(shape) { color.copy(alpha = alpha) }
}

/**
 * Draws exactly what [androidx.compose.foundation.background] draws, but reads [color] at draw time: an
 * animated colour then only redraws this node, instead of recomposing whoever builds the modifier on
 * every frame of the animation.
 */
fun Modifier.animatedBackground(shape: Shape = RectangleShape, color: () -> Color): Modifier =
    if (shape === RectangleShape) {
        drawBehind { drawRect(color()) }
    } else {
        drawWithCache {
            val outline = shape.createOutline(size, layoutDirection, this)
            onDrawBehind { drawOutline(outline, color()) }
        }
    }

/**
 * Android TV only: draws an accent outline around a focused composable. Layout-neutral, so it is safe
 * in scrolling lists. A no-op on touch. Still used on the detail screen; the home screen now uses
 * [tvFocusScale] / [tvFocusFill] for a cleaner look.
 */
@Composable
fun Modifier.tvFocusOutline(
    shape: Shape,
    color: Color = MaterialTheme.colorScheme.primary,
    width: Dp = 3.dp,
): Modifier {
    if (!LocalIsTelevision.current) return this
    var focused by remember { mutableStateOf(false) }
    val alpha by animateFloatAsState(if (focused) 1f else 0f, label = "tvFocusOutline")
    return this
        // hasFocus rather than isFocused, so the outline can sit on a wrapper (a card with its own
        // border) and still light up when the focusable inside it is focused.
        .onFocusChanged { focused = it.hasFocus }
        .border(width, color.copy(alpha = alpha), shape)
}
