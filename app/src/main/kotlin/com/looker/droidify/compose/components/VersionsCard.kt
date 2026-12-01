package com.looker.droidify.compose.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.looker.droidify.R
import com.looker.droidify.compose.theme.LocalAccentBarColor
import com.looker.droidify.compose.theme.LocalOnAccentBarColor
import com.looker.droidify.compose.theme.accentHeaderShape

/**
 * An app page's version list as one card: a band in the header's accent holding the "Versions" title
 * (with [titleAction] at its end, the pre-release choice), then on the card's own surface [tabs] (the
 * sources offering the app, when there is more than one), [header] (which source the updates come from)
 * and the versions themselves as rows of the card ([content]), each opened by a [VersionsCardDivider].
 * Shared by the catalogue's and the tracked sources' pages, so both read as the same list. The accent
 * stops at the band: the sources on it too made the card one large coloured block.
 *
 * [tabs] spans the card's whole width, so a carousel in it scrolls right to the card's edges: what it
 * holds keeps clear of them with [VersionsCardHeaderPadding]. What the band holds is drawn in the
 * header's contrasting colour ([LocalContentColor]).
 */
@Composable
fun VersionsCard(
    modifier: Modifier = Modifier,
    titleAction: (@Composable () -> Unit)? = null,
    tabs: (@Composable ColumnScope.() -> Unit)? = null,
    header: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    val onAccent = LocalOnAccentBarColor.current
    Surface(
        shape = VersionsCardShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, primary.copy(alpha = 0.35f)),
        modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp),
    ) {
        Column {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    // Rounded off over the card like the screen's own header over the page.
                    .accentHeaderShape()
                    .background(LocalAccentBarColor.current)
                    .padding(vertical = 4.dp),
            ) {
                CompositionLocalProvider(LocalContentColor provides onAccent) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .padding(start = VersionsCardHeaderPadding + 6.dp, end = VersionsCardHeaderPadding),
                    ) {
                        Text(
                            text = stringResource(R.string.versions),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        // The title keeps its own width: a long choice wraps beside it instead.
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
                            titleAction?.invoke()
                        }
                    }
                }
            }
            tabs?.let { sources ->
                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), content = sources)
            }
            header?.invoke(this)
            content()
        }
    }
}

/** What opens each row of a [VersionsCard], the show-more row included. */
@Composable
fun VersionsCardDivider() {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
}

/**
 * A version row's background: the card's own, except the suggested one ([highlighted]) in a list card
 * ([inList]), tinted with the accent. A version standing on its own marks it with a border instead.
 */
@Composable
fun versionRowColor(highlighted: Boolean, inList: Boolean): Color {
    val surface = MaterialTheme.colorScheme.surface
    return if (highlighted && inList) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.07f).compositeOver(surface)
    } else {
        surface
    }
}

private val VersionsCardShape = RoundedCornerShape(22.dp)

/** How far below the status bar a page's version list stops when its card's link jumps to it. */
private val VersionsJumpGap = 20.dp

/** Where on the window a page's version list stops when its card's link jumps to it, in pixels. */
@Composable
fun versionsJumpTopPx(): Float {
    val density = LocalDensity.current
    return WindowInsets.statusBars.getTop(density) + with(density) { VersionsJumpGap.toPx() }
}

/**
 * Brings a page's version list, its card standing at [card], up to [topPx] down the window: what the hero
 * card's "see all versions" does. The header slides away on the way, so the whole screenful is the list:
 * the page moves up by what is left of it, and the scroll covers the rest.
 */
suspend fun ScrollState.scrollToVersions(card: LayoutCoordinates?, topPx: Float, header: CollapsibleHeader) {
    val coordinates = card?.takeIf { it.isAttached } ?: return
    header.scrollAlong(this, coordinates.positionInWindow().y - topPx - header.shownPx, show = false)
}

/** How far what a [VersionsCard]'s header holds keeps from the card's edges. */
val VersionsCardHeaderPadding = 10.dp
