package com.looker.droidify.compose.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabPosition
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import kotlin.math.abs
import kotlin.math.roundToInt
import com.looker.droidify.compose.theme.LocalAccentBarColor
import com.looker.droidify.compose.theme.LocalIsTelevision
import com.looker.droidify.compose.theme.LocalOnAccentBarColor
import com.looker.droidify.datastore.model.HomeTabsStyle

// Material3's suggested replacements (PrimaryTabRow/SecondaryTabRow) don't just rename this: their
// `indicator` lambda is scoped to a different receiver (TabIndicatorScope, not this custom indicator's
// List<TabPosition>) and their default colours belong to a distinct visual variant, so swapping would
// risk a real look change, not a mechanical one, for no functional benefit here (every colour/indicator
// this row cares about is already explicitly set below).
/**
 * A [TabRow] styled to blend into the accent-coloured header above it, same background colour, a
 * short rounded pill under the selected tab instead of a full-width bar, no divider line, so the tabs
 * read as part of one continuous header instead of a separate bar underneath it. Shared by every
 * screen whose tabs sit directly below the top app bar. Callers supply their own [Tab][androidx.compose.material3.Tab]
 * children (each still setting its own selected/unselected content colour), only the row's own chrome
 * lives here.
 *
 * [position] places the pill between tabs, as a tab index with a fraction (1.5 is halfway from the
 * second tab to the third), for tabs that are pages it can follow as they are dragged. Read only when
 * the pill is placed, so a drag moves it without recomposing the row.
 */
@Suppress("DEPRECATION")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccentTabRow(
    selectedTabIndex: Int,
    modifier: Modifier = Modifier,
    position: (() -> Float)? = null,
    tabs: @Composable () -> Unit,
) {
    TabRow(
        modifier = modifier,
        selectedTabIndex = selectedTabIndex,
        containerColor = LocalAccentBarColor.current,
        contentColor = LocalOnAccentBarColor.current,
        indicator = { tabPositions ->
            AccentTabIndicator(position ?: { selectedTabIndex.toFloat() }, tabPositions)
        },
        divider = {},
        tabs = tabs,
    )
}

@Composable
private fun AccentTabIndicator(position: () -> Float, tabPositions: List<TabPosition>) {
    if (tabPositions.isNotEmpty()) {
        val pillWidth = 28.dp
        Box(
            Modifier
                .fillMaxWidth()
                .wrapContentSize(Alignment.BottomStart)
                .offset {
                    val at = position().coerceIn(0f, tabPositions.lastIndex.toFloat())
                    val from = tabPositions[at.toInt()]
                    val to = tabPositions[minOf(at.toInt() + 1, tabPositions.lastIndex)]
                    val centre = lerp(
                        (from.left + from.width / 2).toPx(),
                        (to.left + to.width / 2).toPx(),
                        at - at.toInt(),
                    )
                    IntOffset((centre - pillWidth.toPx() / 2).roundToInt(), (-8).dp.roundToPx())
                }
                .width(pillWidth)
                .height(5.dp)
                .clip(RoundedCornerShape(50))
                .background(LocalOnAccentBarColor.current),
        )
    }
}

/**
 * Tabs named by [labels] under an accent header: pills on a touch screen ([AccentPillTabRow]), the header's
 * own tab row on a television ([AccentTabRow]). With [icons], one per label, the pills are the home tabs'
 * own, shown as [style] has it ([AccentIconPillTab]). Given [position], where swipeable pages stand (see
 * [TabPages.position]), the pills trade colours as the pages move.
 */
@Composable
fun AccentTabs(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    icons: List<Int>? = null,
    style: HomeTabsStyle = HomeTabsStyle.ICONS_AND_TEXT,
    position: (() -> Float)? = null,
) {
    fun shownOf(index: Int): (() -> Float)? = position?.let { { (1f - abs(it() - index)).coerceIn(0f, 1f) } }
    if (LocalIsTelevision.current) {
        AccentTabRow(selectedTabIndex = selectedIndex, modifier = modifier) {
            labels.forEachIndexed { index, label ->
                Tab(
                    selected = index == selectedIndex,
                    onClick = { onSelect(index) },
                    modifier = Modifier.tvFocusScale(),
                    selectedContentColor = LocalOnAccentBarColor.current,
                    unselectedContentColor = LocalOnAccentBarColor.current.copy(alpha = 0.7f),
                    text = { Text(label) },
                )
            }
        }
    } else {
        AccentPillTabRow(modifier) {
            labels.forEachIndexed { index, label ->
                if (icons != null) {
                    AccentIconPillTab(
                        style = style,
                        selected = index == selectedIndex,
                        onClick = { onSelect(index) },
                        name = label,
                        icon = icons[index],
                        shown = shownOf(index),
                    )
                } else {
                    AccentPillTab(
                        selected = index == selectedIndex,
                        onClick = { onSelect(index) },
                        description = label,
                        shown = shownOf(index),
                    ) { shown ->
                        AccentPillFace(shown) { color, faceModifier ->
                            AccentPillLabel(label, color, faceModifier.padding(horizontal = 12.dp))
                        }
                    }
                }
            }
        }
    }
}

/** An unpicked pill: the accent darkened a little, whatever accent the user chose. */
private val UnpickedPillColor = Color.Black.copy(alpha = 0.18f)

/** What an [AccentPillTab] is drawn in: [picked]'s ground and [onPicked]'s face for the one shown,
 *  [unpicked] and [onUnpicked] for the others. */
@Immutable
data class PillColors(val picked: Color, val onPicked: Color, val unpicked: Color, val onUnpicked: Color)

/** Pills on the header's accent: the one shown in the header's contrasting colour, the accent on its face. */
@Composable
fun accentBarPillColors(): PillColors = PillColors(
    picked = LocalOnAccentBarColor.current,
    onPicked = LocalAccentBarColor.current,
    unpicked = UnpickedPillColor,
    onUnpicked = LocalOnAccentBarColor.current,
)

/** Pills on a card's own surface: the one shown filled with the accent, the others a neutral grey. */
@Composable
fun surfacePillColors(): PillColors = PillColors(
    picked = LocalAccentBarColor.current,
    onPicked = LocalOnAccentBarColor.current,
    unpicked = MaterialTheme.colorScheme.surfaceContainerHigh,
    onUnpicked = MaterialTheme.colorScheme.onSurface,
)

/**
 * The tabs under an accent header on a touch screen: a pill each, side by side across the header, with
 * the header's bottom margin below them. Filled with [AccentPillTab]s. Television keeps [AccentTabRow].
 */
@Composable
fun AccentPillTabRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .background(LocalAccentBarColor.current)
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 18.dp),
        content = content,
    )
}

/**
 * One tab of an [AccentPillTabRow]. The one shown takes the header's contrasting colour, with the accent
 * on its face ([AccentPillFace]). [shown] says how far it is the one shown, 0 to 1, for tabs that follow
 * pages as they are dragged; read only while drawing, so following a drag recomposes nothing. Left out,
 * it eases between the two as [selected] changes. [content] gets the same value.
 */
@Composable
fun RowScope.AccentPillTab(
    selected: Boolean,
    onClick: () -> Unit,
    description: String,
    modifier: Modifier = Modifier,
    shown: (() -> Float)? = null,
    height: Dp = 44.dp,
    shape: Shape = CircleShape,
    colors: PillColors = accentBarPillColors(),
    content: @Composable BoxScope.(shown: () -> Float) -> Unit,
) {
    val eased = animateFloatAsState(if (selected) 1f else 0f, label = "pillTab")
    val shownNow = shown ?: { eased.value }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .weight(1f)
            .height(height)
            .clip(shape)
            .drawBehind { drawRect(lerp(colors.unpicked, colors.picked, shownNow())) }
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = description
                this.selected = selected
                role = Role.Tab
            },
    ) {
        content(shownNow)
    }
}

/**
 * An [AccentPillTab]'s face (its name, its icon or both), drawn twice: in [colors]' unpicked face colour,
 * and in its picked one on top of it, crossfading as [shown] goes from 0 to 1.
 */
@Composable
fun AccentPillFace(
    shown: () -> Float,
    colors: PillColors = accentBarPillColors(),
    face: @Composable (color: Color, modifier: Modifier) -> Unit,
) {
    Box(contentAlignment = Alignment.Center) {
        face(colors.onUnpicked, Modifier.graphicsLayer { alpha = 1f - shown() })
        face(colors.onPicked, Modifier.graphicsLayer { alpha = shown() })
    }
}

/** An [AccentPillTab]'s name: one bold line whatever the language, shrunk to fit rather than wrapped or cut. */
@Composable
fun AccentPillLabel(text: String, color: Color, modifier: Modifier = Modifier, size: TextUnit = 14.sp) {
    Text(
        text = text,
        color = color,
        style = MaterialTheme.typography.labelLarge.copy(fontSize = size, fontWeight = FontWeight.Bold),
        maxLines = 1,
        autoSize = shrinkToFit(size),
        modifier = modifier,
    )
}

/**
 * A tab of an [AccentPillTabRow] shown as [style] has it: its [name], its [icon] or both. The home tabs,
 * and the tabs made to look like them. A [count] above 0 is badged on it, the home's updates for one.
 * [shown] as for [AccentPillTab].
 */
@Composable
fun RowScope.AccentIconPillTab(
    style: HomeTabsStyle,
    selected: Boolean,
    onClick: () -> Unit,
    name: String,
    @DrawableRes icon: Int,
    shown: (() -> Float)? = null,
    count: Int = 0,
) {
    val accent = LocalAccentBarColor.current
    val onAccent = LocalOnAccentBarColor.current
    AccentPillTab(
        selected = selected,
        onClick = onClick,
        description = if (count > 0) "$name ($count)" else name,
        shown = shown,
        height = when (style) {
            HomeTabsStyle.TEXT -> 44.dp
            HomeTabsStyle.ICONS -> 48.dp
            HomeTabsStyle.ICONS_AND_TEXT -> 62.dp
        },
        shape = if (style == HomeTabsStyle.ICONS_AND_TEXT) RoundedCornerShape(20.dp) else CircleShape,
    ) { shownNow ->
        if (style == HomeTabsStyle.TEXT) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 6.dp)) {
                Box(Modifier.weight(1f, fill = false)) {
                    AccentPillFace(shownNow) { color, modifier -> AccentPillLabel(name, color, modifier) }
                }
                if (count > 0) {
                    Spacer(Modifier.width(6.dp))
                    PillTabCount(count)
                }
            }
        } else {
            AccentPillFace(shownNow) { color, modifier -> PillIconFace(icon, name, style, color, modifier) }
            if (count > 0) {
                PillTabCount(
                    count = count,
                    ring = { lerp(accent, onAccent, shownNow()) },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(x = 15.dp, y = if (style == HomeTabsStyle.ICONS) 5.dp else 4.dp),
                )
            }
        }
    }
}

/** An [AccentIconPillTab]'s icon, alone or above its name. */
@Composable
private fun PillIconFace(@DrawableRes icon: Int, name: String, style: HomeTabsStyle, color: Color, modifier: Modifier) {
    if (style == HomeTabsStyle.ICONS) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = color,
            modifier = modifier.size(24.dp),
        )
    } else {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = modifier.padding(horizontal = 6.dp),
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(22.dp),
            )
            AccentPillLabel(name, color, size = 12.5.sp)
        }
    }
}

/** The colour of an [AccentPillBadge], amber so it stands out on any accent and on a picked tab's white. */
val AccentPillBadgeColor = Color(0xFFF59E0B)

/** The colour of what an [AccentPillBadge] holds. */
private val OnAccentPillBadgeColor = Color(0xFF1F1300)

/** An [AccentIconPillTab]'s count. */
@Composable
private fun PillTabCount(count: Int, modifier: Modifier = Modifier, ring: (() -> Color)? = null) {
    AccentPillBadge(modifier = modifier, ring = ring) {
        Text(
            text = if (count > 99) "99+" else count.toString(),
            color = OnAccentPillBadgeColor,
            fontSize = 11.sp,
            lineHeight = 11.sp,
            fontWeight = FontWeight.ExtraBold,
        )
    }
}

/**
 * A badge on an [AccentPillTab] (the updates count), ringed in the tab's own colour ([ring]) when it sits
 * on the tab's face.
 */
@Composable
private fun AccentPillBadge(
    modifier: Modifier = Modifier,
    ring: (() -> Color)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .then(
                if (ring != null) {
                    Modifier.drawBehind {
                        val width = 2.dp.toPx()
                        drawRoundRect(
                            color = ring(),
                            topLeft = Offset(-width, -width),
                            size = Size(size.width + 2 * width, size.height + 2 * width),
                            cornerRadius = CornerRadius(size.height / 2 + width),
                        )
                    }
                } else {
                    Modifier
                },
            )
            .defaultMinSize(minWidth = 19.dp, minHeight = 19.dp)
            .background(AccentPillBadgeColor, CircleShape)
            .padding(horizontal = 5.dp),
        content = content,
    )
}
