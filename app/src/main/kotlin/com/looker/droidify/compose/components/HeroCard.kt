package com.looker.droidify.compose.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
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
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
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
                    Spacer(modifier = Modifier.height(8.dp))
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
 * The [HeroCard] footer content shared by both detail screens: an optional info line (installed
 * version / latest APK details) plus an optional "see all versions" link that jumps to the version
 * list further down the page — kept in one place so the F-Droid and external pages can't drift apart
 * on this. Returns null (no footer at all) when there's nothing to show, so the caller can pass it
 * straight through to [HeroCard]'s `footer` slot.
 */
fun heroFooter(
    infoText: String?,
    onViewVersionsClick: (() -> Unit)?,
    // True when infoText is actually a warning (e.g. the installed app under this package name doesn't
    // match this catalogue entry's own signer) rather than routine info — shown in the theme's error
    // colour instead of the usual muted one so it doesn't read as an ordinary detail.
    isWarning: Boolean = false,
    // True while the version list is still being fetched, which for an external source is a network
    // round trip and can take a moment. The link takes its place when the list arrives. Without this
    // the footer simply had nothing there, at the top of the page, while the list loaded far below:
    // indistinguishable from a source that has no versions at all, so a slow repository read as a
    // broken one.
    isLoadingVersions: Boolean = false,
    // A second line of routine detail under [infoText] (an external source's followed file, say).
    note: String? = null,
    // The catalogue's repositories offering the same app, by name, and opening its catalogue page: an
    // external source's page links to it.
    alsoOn: String? = null,
    onAlsoOnClick: (() -> Unit)? = null,
): (@Composable () -> Unit)? {
    if (infoText == null && note == null && alsoOn == null && onViewVersionsClick == null && !isLoadingVersions) {
        return null
    }
    return {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            infoText?.let { text ->
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isWarning) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    textAlign = TextAlign.Center,
                )
            }
            note?.let { text ->
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            if (alsoOn != null && onAlsoOnClick != null) {
                FooterLink(
                    text = stringResource(R.string.also_on_FORMAT, alsoOn),
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    onClick = onAlsoOnClick,
                    debugLabel = "hero-also-on",
                )
            }
            // The bar stands exactly where the link will appear, so the footer says "still working"
            // in the same spot rather than staying empty until the list lands. Drawn across the full
            // width rather than as a small circle: this is the card's own closing line, and a bar
            // spanning it reads as the card still filling in, which is what is actually happening.
            if (isLoadingVersions) {
                if (infoText != null || note != null) Spacer(modifier = Modifier.height(6.dp))
                LoadingBar(modifier = Modifier.fillMaxWidth().padding(4.dp))
            } else if (onViewVersionsClick != null) {
                if (infoText != null || note != null) Spacer(modifier = Modifier.height(6.dp))
                FooterLink(
                    text = stringResource(R.string.view_all_versions),
                    icon = Icons.Filled.KeyboardArrowDown,
                    onClick = onViewVersionsClick,
                    debugLabel = "hero-see-all-versions",
                )
            }
        }
    }
}

/** A link of [heroFooter]: accent text and its arrow. */
@Composable
private fun FooterLink(text: String, icon: ImageVector, onClick: () -> Unit, debugLabel: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(MaterialTheme.shapes.small)
            // TV only: a soft accent fill behind the focused link (no-op on touch).
            .tvFocusFill(MaterialTheme.shapes.small, debugLabel = debugLabel)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 2.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
        )
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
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
