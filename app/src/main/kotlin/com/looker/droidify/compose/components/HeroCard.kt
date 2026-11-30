package com.looker.droidify.compose.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.looker.droidify.R
import com.looker.droidify.compose.theme.LocalIsTelevision

/**
 * The shared "hero card" shell for an app's detail screen: a centred icon, bold name, an optional
 * subtitle and tagline, an optional favourite toggle overlaid top-end, an optional stats row, the primary action
 * content, and an optional footer line — used identically by the F-Droid catalogue and the external
 * (GitHub/GitLab/Codeberg) detail screens, so the two read as the same app page rather than two
 * different designs. Each screen supplies its own icon/actions content; only the card's shape, spacing
 * and stats-row look live here.
 */
@Composable
fun HeroCard(
    icon: @Composable () -> Unit,
    name: String,
    subtitle: String?,
    actions: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    // The app's one-line summary, under the author (see AppTagline).
    tagline: String? = null,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    // Android's own "App info" page (uninstall, clear cache/data, permissions, battery, notifications).
    // Overlaid top-start, mirroring the favourite heart at top-end, so it no longer competes for space
    // with the primary action buttons below (where a long localised label, e.g. French "Mettre à jour",
    // could otherwise get squeezed and truncated). Only shown once there's somewhere for it to go
    // (an installed app); null hides it entirely.
    onManageClick: (() -> Unit)? = null,
    // Which install source this app is recorded with: Google Play (true) or Omnify (false), as picked in
    // Settings and overridden per app. Shown as a row under the action buttons, written out in words.
    // null hides it, since the choice only exists while Google Play is the default install source.
    playStoreSource: Boolean? = null,
    onToggleInstallSource: (() -> Unit)? = null,
    badge: (@Composable () -> Unit)? = null,
    stats: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    // Edge to edge along the card's bottom, under a divider (see heroBottomBar).
    bottomBar: (@Composable () -> Unit)? = null,
) {
    val shape = MaterialTheme.shapes.large
    // The border lives on this outer Box, not inside Surface's own modifier: Surface paints its
    // background as part of its internal implementation, which chains after whatever modifier
    // it's given — a border passed straight into Surface's modifier ended up painted OVER by
    // that internal fill and was never actually visible. Drawn on a wrapping Box instead, it's
    // guaranteed to render on top of the Surface, not underneath it.
    Box(modifier = modifier.fillMaxWidth().then(premiumCardBorder(shape))) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            // Plain white (not the grey surfaceContainerHigh): against the aurora background
            // behind it (see FloatingAppCardsBackground), a flat grey card read as washed-out and
            // didn't stand out. The gradient border (premiumCardBorder) above is what ties it
            // back to the theme instead of a flat colour fill.
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = shape,
        ) {
        Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, top = 20.dp, end = 20.dp, bottom = if (bottomBar != null) 16.dp else 20.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                icon()
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (tagline != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    AppTagline(tagline, centred = true)
                }
                if (badge != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    badge()
                }
                if (stats != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    stats()
                }
                Spacer(modifier = Modifier.height(16.dp))
                actions()
                if (playStoreSource != null && onToggleInstallSource != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    InstallSourceRow(playStore = playStoreSource, onToggle = onToggleInstallSource)
                }
                if (footer != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    footer()
                }
            }

            // The "manage" gear, mirroring the heart on the opposite corner: no container, overlaid
            // top-start so it doesn't disturb the centred column either.
            if (onManageClick != null) {
                IconButton(
                    onClick = onManageClick,
                    // TV: square so the focus halo is a clean circle, and the icon scales up on focus.
                    // No-op on touch.
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .then(if (LocalIsTelevision.current) Modifier.size(48.dp) else Modifier)
                        .tvFocusScale(debugLabel = "hero-manage-gear"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = stringResource(R.string.manage),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            // Just the heart, no container (the tonal toggle button squashed it into an oval): a larger
            // filled red heart when favourited, a neutral outline when not. Overlaid top-end so it
            // doesn't disturb the centred icon/name/subtitle column. Only the F-Droid catalogue supports
            // favourites today, so external sources simply pass no callback and no heart shows.
            if (onToggleFavorite != null) {
                IconToggleButton(
                    checked = isFavorite,
                    onCheckedChange = { onToggleFavorite() },
                    // TV: square so the focus halo is a clean circle, and the heart scales up on focus.
                    // No-op on touch.
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .then(if (LocalIsTelevision.current) Modifier.size(48.dp) else Modifier)
                        .tvFocusScale(debugLabel = "hero-favorite-heart"),
                ) {
                    Icon(
                        painter = painterResource(
                            if (isFavorite) R.drawable.ic_favourite_checked else R.drawable.ic_favourite,
                        ),
                        contentDescription = stringResource(R.string.favourites),
                        tint = if (isFavorite) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
        }
        if (bottomBar != null) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            bottomBar()
        }
        }
        }
    }
}

/** The "Shown as: Google Play / Omnify" pill under the action buttons: the install source this app is
 *  recorded with, and a tap to switch it. Written out in words rather than drawn as an icon alone, since
 *  an icon read as if the app were going through the Play Store. */
@Composable
private fun InstallSourceRow(playStore: Boolean, onToggle: () -> Unit) {
    val name = stringResource(if (playStore) R.string.google_play_name else R.string.installer_self_name)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(CircleShape)
            // TV only: a soft accent fill behind the focused pill (no-op on touch).
            .tvFocusFill(CircleShape, debugLabel = "hero-install-source")
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .toggleable(value = playStore, role = Role.Switch, onValueChange = { onToggle() })
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_tabler_rubber_stamp),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.install_source_shown_as, name),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** The version / size / source-code stats row inside [HeroCard], each pair separated by a thin divider.
 *  Any of the three can be absent (external sources have no size figure, some repos have no source-code
 *  link); only the present ones are shown, with dividers only between two actually-shown neighbours. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HeroStatsRow(
    version: String?,
    size: String?,
    onSourceCodeClick: (() -> Unit)?,
) {
    val dividerColor = MaterialTheme.colorScheme.outlineVariant
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        version?.let {
            HeroStatItem(
                label = stringResource(R.string.version),
                value = it,
                modifier = Modifier.weight(1f),
            )
        }
        if (version != null && (size != null || onSourceCodeClick != null)) {
            VerticalDivider(modifier = Modifier.height(28.dp), color = dividerColor)
        }
        size?.let {
            HeroStatItem(label = stringResource(R.string.size), value = it, modifier = Modifier.weight(1f))
        }
        if (size != null && onSourceCodeClick != null) {
            VerticalDivider(modifier = Modifier.height(28.dp), color = dividerColor)
        }
        onSourceCodeClick?.let { onClick ->
            HeroSourceCodeStatItem(onClick = onClick, modifier = Modifier.weight(1f))
        }
    }
}

/** A row of [HeroStatItem]s, label over value, each pair separated by a thin divider, as [HeroStatsRow]
 *  lays out an app's: the figures of a page that has no version or size to give, a repository's say. */
@Composable
fun HeroLabelledStatsRow(stats: List<Pair<String, String>>) {
    val dividerColor = MaterialTheme.colorScheme.outlineVariant
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        stats.forEachIndexed { index, (label, value) ->
            if (index > 0) VerticalDivider(modifier = Modifier.height(28.dp), color = dividerColor)
            HeroStatItem(label = label, value = value, modifier = Modifier.weight(1f))
        }
    }
}

/** The "Source code" stat: same label-over-value rhythm as [HeroStatItem] (an icon standing in for the
 *  label), coloured and clickable instead of boxed in a chip — reads as one of the three stats rather
 *  than a separate button bolted onto the row. */
@Composable
fun HeroSourceCodeStatItem(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        // TV only: a soft accent fill behind the focused stat (no-op on touch).
        modifier = modifier.tvFocusFill(RoundedCornerShape(8.dp), debugLabel = "hero-source-code-stat")
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_source_code),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = stringResource(R.string.source_code),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            autoSize = shrinkToFit(MaterialTheme.typography.titleSmall.fontSize),
        )
    }
}

/**
 * The [HeroCard] footer shared by both detail screens: what is on the device and where its updates come
 * from, one line each behind its own mark, in a tinted box under the buttons. Null (no footer) when there
 * is nothing to say.
 */
fun heroStatus(
    // The installed version and where it came from.
    installed: String?,
    // True when [installed] is a warning (the app installed under this package name is signed by someone
    // else), in the theme's error colour.
    isWarning: Boolean = false,
    // Where the updates come from, when more than one source offers the app.
    updates: String? = null,
    // The file a tracked source is kept on.
    note: String? = null,
): (@Composable () -> Unit)? {
    if (installed == null && updates == null && note == null) return null
    return {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            installed?.let { text ->
                if (isWarning) {
                    StatusLine(text, Icons.Rounded.Warning, MaterialTheme.colorScheme.error, MaterialTheme.colorScheme.error)
                } else {
                    StatusLine(text, Icons.Rounded.Check, MaterialTheme.colorScheme.primary)
                }
            }
            updates?.let { StatusLine(it, Icons.Rounded.Star, AccentPillBadgeColor) }
            note?.let { StatusLine(it, Icons.Rounded.Info, MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

/** A line of [heroStatus]: its mark, then its text. */
@Composable
private fun StatusLine(
    text: String,
    icon: ImageVector,
    tint: Color,
    textColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Text(text = text, style = MaterialTheme.typography.bodySmall, color = textColor)
    }
}

/** Another source offering the app, listed by [heroBottomBar]: its [name], its newest [version], and
 *  where tapping it leads. */
@Immutable
class HeroOtherSource(val name: String, val version: String?, val onClick: () -> Unit)

/**
 * The [HeroCard] bottom bar shared by both detail screens: the other sources offering the app on one side,
 * the jump to the version list on the other. A single other source is a link to it; several open their
 * list under the bar. While the version list is still being fetched (a network round trip for an external
 * source), a loading bar stands where its link will be, so a slow source doesn't read as one without
 * versions. Null (no bar) when there is nothing to show.
 */
fun heroBottomBar(
    otherSources: List<HeroOtherSource>,
    onViewVersionsClick: (() -> Unit)?,
    isLoadingVersions: Boolean = false,
): (@Composable () -> Unit)? {
    if (otherSources.isEmpty() && onViewVersionsClick == null && !isLoadingVersions) return null
    return {
        var expanded by remember(otherSources.size) { mutableStateOf(false) }
        val dividerColor = MaterialTheme.colorScheme.outlineVariant
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                if (otherSources.isNotEmpty()) {
                    val single = otherSources.singleOrNull()
                    val turn by animateFloatAsState(if (expanded) 180f else 0f, label = "also-on-chevron")
                    BarLink(
                        text = if (single != null) {
                            stringResource(R.string.also_on_FORMAT, single.name)
                        } else {
                            pluralStringResource(R.plurals.also_on_sources_COUNT, otherSources.size, otherSources.size)
                        },
                        icon = if (single != null) Icons.AutoMirrored.Rounded.KeyboardArrowRight else Icons.Rounded.KeyboardArrowDown,
                        iconRotation = if (single != null) 0f else turn,
                        color = if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        onClick = single?.onClick ?: { expanded = !expanded },
                        debugLabel = "hero-also-on",
                        modifier = Modifier.weight(1f),
                    )
                }
                if (otherSources.isNotEmpty() && (isLoadingVersions || onViewVersionsClick != null)) {
                    VerticalDivider(color = dividerColor)
                }
                if (isLoadingVersions) {
                    Box(modifier = Modifier.weight(1f).height(BarHeight), contentAlignment = Alignment.Center) {
                        LoadingBar(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp))
                    }
                } else if (onViewVersionsClick != null) {
                    BarLink(
                        text = stringResource(R.string.view_all_versions),
                        icon = Icons.Rounded.KeyboardArrowDown,
                        color = MaterialTheme.colorScheme.primary,
                        onClick = onViewVersionsClick,
                        debugLabel = "hero-see-all-versions",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            AnimatedVisibility(visible = expanded && otherSources.size > 1) {
                Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow)) {
                    otherSources.forEach { source ->
                        HorizontalDivider(color = dividerColor)
                        OtherSourceRow(source)
                    }
                }
            }
        }
    }
}

private val BarHeight = 48.dp

/** One half of [heroBottomBar]: its text and chevron, centred. */
@Composable
private fun BarLink(
    text: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit,
    debugLabel: String,
    modifier: Modifier = Modifier,
    iconRotation: Float = 0f,
) {
    Row(
        modifier = modifier
            .heightIn(min = BarHeight)
            // TV only: a soft accent fill behind the focused half (no-op on touch).
            .tvFocusFill(RectangleShape, debugLabel = debugLabel)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = color,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(20.dp).rotate(iconRotation),
        )
    }
}

/** A source in [heroBottomBar]'s opened list: its name over its version, and the way to it. */
@Composable
private fun OtherSourceRow(source: HeroOtherSource) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusFill(RectangleShape, debugLabel = "hero-other-source")
            .clickable(onClick = source.onClick)
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = source.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            source.version?.let { version ->
                Text(
                    text = stringResource(R.string.version_FORMAT, version),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
    }
}

/** One label-over-value stat, e.g. "Version" / "1.18_beta". */
@Composable
fun HeroStatItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    labelColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    // A touch of side padding so a wrapped two-line value (a long version string, say) doesn't butt
    // right up against the divider to its neighbour.
    Column(modifier = modifier.padding(horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = labelColor,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            // A long version string (some apps' versionName runs on for 20+ characters) wrapped to a
            // second line instead of being truncated with "…" — the whole point of this stat is
            // showing the real version, so ellipsizing it away defeats the purpose.
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
