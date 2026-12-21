package com.looker.droidify.compose.tv

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.looker.droidify.R
import com.looker.droidify.compose.components.CANCELLED_SHOWN_MS
import com.looker.droidify.compose.components.SyncPercent
import com.looker.droidify.compose.components.TvOverscan
import com.looker.droidify.compose.components.animatedBackground
import com.looker.droidify.compose.components.tvBringIntoViewOnFocus
import kotlinx.coroutines.delay

internal val RailWidth = 180.dp

/** How close two presses of the sidebar's Sync must come to stop a sync: a remote's button is pressed
 *  slower than a screen is tapped, so the touch double tap's window would miss most of them. */
private const val DOUBLE_PRESS_MS = 700L

/** The widest a sidebar grows for its buttons' names: past it, a name wraps where its button lets it. */
private val MaxRailWidth = 280.dp

/** What a sidebar button takes beside its name: the rail's padding and the button's, its icon and the gap
 *  after it (see TvRail and TvRailButton), with a little room for the bold of the section shown. */
private val RailButtonChrome = 12.dp * 2 + 12.dp * 2 + 26.dp + 14.dp + 6.dp

// The rail always uses the dark theme's own NEUTRAL colours (its exact values, see withNeutralSurfaces) so
// light mode shows the same dark sidebar as dark mode. Only the neutrals are fixed: the accent (selection,
// focus, badge) still comes from MaterialTheme so a custom accent colour keeps working.
private val RailNeutralBg = Color(0xFF1B1B1C)      // dark surfaceContainerLow
private val RailNeutralContent = Color(0xFFBDC1C6) // dark onSurfaceVariant
internal val RailNeutralStrong = Color.White        // dark onSurface

private val RailButtonShape = RoundedCornerShape(16.dp)

/** The orange of the Git mark in Omnify's logo (ic_omnify_logo). */
internal val OmnifyLogoOrange = Color(0xFFFFB780)

/** How long a rail button takes to turn into the focused pill, or back. */
private const val RAIL_FOCUS_MS = 120

/**
 * How wide a [TvRail] stands for buttons named [labels]: enough for the longest on one line, never
 * narrower than the home's ever was, nor wider than MaxRailWidth. A fixed width cut "Repositories" and
 * the like short, in a language with longer names than the one it was set for.
 */
@Composable
internal fun rememberTvRailWidth(labels: List<String>): Dp {
    val measurer = rememberTextMeasurer()
    val style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
    val density = LocalDensity.current
    return remember(labels, style, density) {
        val widest = labels.maxOfOrNull { measurer.measure(it, style, softWrap = false, maxLines = 1).size.width } ?: 0
        with(density) { widest.toDp() + RailButtonChrome }.coerceIn(RailWidth, MaxRailWidth)
    }
}

/**
 * The dark sidebar of the TV screens: the home's sections, a page's own (Repositories', Settings'). Its
 * [content] runs down it, a header first. Scrolls once its buttons outgrow the screen (a TV's short
 * effective height, plus the debug build's Journal, pushed Settings out of reach), while filling at least
 * the whole height so a flexible spacer still sends a last group to the bottom when everything fits;
 * focus moving down scrolls it along, through each button's tvBringIntoViewOnFocus. Coming into it from
 * the content on the left, the focus lands on [sectionFocus], the button of what is shown, and Back from
 * anywhere outside it brings the focus there too: Back leaves the page only from the rail. Its [width]
 * fits its buttons' names (see rememberTvRailWidth).
 */
@Composable
internal fun TvRail(
    sectionFocus: FocusRequester,
    width: Dp,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    BackHandler(enabled = !focused) { runCatching { sectionFocus.requestFocus() } }
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxHeight()
            .width(width)
            .background(RailNeutralBg)
            .then(modifier)
            .onFocusChanged { focused = it.hasFocus }
            .focusProperties {
                onEnter = { if (requestedFocusDirection == FocusDirection.Left) sectionFocus.requestFocus() }
            }
            .focusGroup(),
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(horizontal = 12.dp, vertical = TvOverscan),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = spacedBy(4.dp),
            content = content,
        )
    }
}

/** A page's own name at the head of its [TvRail], under its [icon] on a tile in the accent, as the home's
 *  logo and name head the home's. */
@Composable
internal fun TvRailTitle(icon: Painter, title: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = spacedBy(12.dp),
        modifier = Modifier.padding(top = 12.dp, bottom = 20.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(64.dp)
                .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(20.dp)),
        ) {
            Icon(
                painter = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(34.dp),
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = RailNeutralStrong,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
internal fun TvRailButton(
    icon: Painter,
    label: String,
    selected: Boolean,
    badge: Int? = null,
    // A colour the glyph keeps (the orange Git mark) instead of following the focus and selected state
    // like every other rail icon.
    iconColor: Color? = null,
    // Overrides the plain label Text below with custom content (the sync button's text-or-progress-bar
    // swap) while the icon, badge, focus and click handling stay exactly the same either way. Null
    // (every other button) renders [label] as the plain Text below, unchanged.
    labelContent: (@Composable () -> Unit)? = null,
    // Takes the icon's place while set (the sync button's percentage), the icon coming back with a
    // crossfade once it is null again.
    iconContent: (@Composable () -> Unit)? = null,
    // How many lines [label] may run to, for the longer names some pages give their buttons.
    labelLines: Int = 1,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    // The focused button is a white pill with dark content, so it can't be missed on any screen: the
    // accent tint it used to take was barely there on the rail's near-black, worse still on a washed-out
    // TV. The section shown keeps the accent, so where focus is and where the page is never look alike.
    var focused by remember { mutableStateOf(false) }
    val fill by animateColorAsState(
        if (focused) RailNeutralStrong else RailNeutralStrong.copy(alpha = 0f),
        animationSpec = tween(RAIL_FOCUS_MS),
        label = "tvRailFill",
    )
    val tint by animateColorAsState(
        when {
            focused -> RailNeutralBg
            selected -> MaterialTheme.colorScheme.primary
            else -> RailNeutralContent
        },
        animationSpec = tween(RAIL_FOCUS_MS),
        label = "tvRailTint",
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        // The caller's modifier (e.g. restoreFocusTarget's focusRequester) must wrap the actual focus
        // target, so it has to come before clickable, not after, matching TvAppCard's own modifier
        // param, which is the working reference for this exact pattern.
        modifier = modifier
            .fillMaxWidth()
            .clip(RailButtonShape)
            .onFocusChanged { focused = it.isFocused }
            .animatedBackground(RailButtonShape) { fill }
            .tvBringIntoViewOnFocus()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            // Keyed on whether there is a replacement, not on the replacement itself, which is a new
            // lambda at each percentage and would restart the crossfade every time.
            Crossfade(targetState = iconContent != null, label = "tvRailIcon") { replaced ->
                when {
                    // The colour the button's own icon takes, for what stands in for it.
                    replaced -> CompositionLocalProvider(LocalContentColor provides tint) { iconContent?.invoke() }
                    else -> Icon(
                        painter = icon,
                        contentDescription = label,
                        tint = iconColor ?: tint,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
            if (badge != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                ) {
                    Text(
                        text = if (badge > 9) "9+" else badge.toString(),
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontSize = 10.sp,
                        // The text style's own line is far taller than the badge, which set the digit low.
                        lineHeight = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        Spacer(Modifier.width(14.dp))
        if (labelContent != null) {
            CompositionLocalProvider(LocalContentColor provides tint) { labelContent() }
        } else {
            Text(
                text = label,
                color = tint,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                maxLines = labelLines,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * The sidebar's sync button: the catalogue's and the external sources' sync, as the phone's header runs
 * it. While [syncing], its percentage ([syncFraction]) takes the icon's place and a wavy bar its label,
 * and pressing it twice in a row stops the sync ([onCancel]), as tapping the phone's bar twice does: a
 * single press then does nothing, rather than asking for a sync already running. "Cancelled" stands in
 * the label for a moment after.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun TvRailSyncButton(
    syncing: Boolean,
    syncFraction: Float?,
    onClick: () -> Unit,
    onCancel: () -> Unit,
) {
    var lastPress by remember { mutableLongStateOf(0L) }
    var cancelled by remember { mutableStateOf(false) }
    LaunchedEffect(cancelled) {
        if (cancelled) {
            delay(CANCELLED_SHOWN_MS)
            cancelled = false
        }
    }
    // Shown on past the sync's end while the cancellation is said, as on the phone.
    val busy = syncing || cancelled
    TvRailButton(
        icon = painterResource(R.drawable.ic_tv_sync),
        label = stringResource(if (syncing) R.string.sync_cancel_action else R.string.sync),
        selected = false,
        // While syncing, the percentage takes the icon's place, where the narrow rail always has
        // room for it (beside the progress bar it was cut off), and the label becomes the bar. Both
        // go back to the sync glyph and its label once the sync is over.
        iconContent = if (syncing && !cancelled && syncFraction != null) {
            { SyncPercent(fraction = syncFraction, color = LocalContentColor.current) }
        } else {
            null
        },
        labelContent = {
            val label = stringResource(if (cancelled) R.string.sync_cancelled else R.string.sync)
            Crossfade(targetState = busy && !cancelled, label = "tvSyncLabel") { showsBar ->
                if (showsBar) {
                    // Its own layer, so its every frame doesn't draw again what it sits in (see LoadingBar).
                    LinearWavyProgressIndicator(
                        modifier = Modifier.width(80.dp).graphicsLayer(),
                        color = LocalContentColor.current,
                        trackColor = LocalContentColor.current.copy(alpha = 0.24f),
                    )
                } else {
                    Text(
                        text = label,
                        color = LocalContentColor.current,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
    ) {
        val now = SystemClock.uptimeMillis()
        when {
            cancelled -> Unit
            !syncing -> onClick()
            now - lastPress <= DOUBLE_PRESS_MS -> {
                cancelled = true
                onCancel()
            }
            else -> lastPress = now
        }
    }
}

/**
 * For the list beside a [TvRail]: coming into it from the sidebar while it is still at its top ([atTop])
 * lands on its first row, rather than on whichever row stands level with the sidebar's button. Scrolled
 * further down, it lands on the row in front, where the list stays put. [list] is the list's own
 * requester, asked for focus as if anew, which enters it at its start.
 */
internal fun Modifier.tvEntersAtTop(list: FocusRequester, atTop: () -> Boolean): Modifier = focusProperties {
    onEnter = { if (requestedFocusDirection == FocusDirection.Right && atTop()) list.requestFocus() }
}
