package com.looker.droidify.compose.appList

import android.content.Context
import android.text.format.DateUtils
import androidx.compose.animation.core.EaseOutBack
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.looker.droidify.R
import com.looker.droidify.compose.components.HeroStatItem
import com.looker.droidify.compose.components.SpinnerOrDots
import com.looker.droidify.compose.components.accentFill
import com.looker.droidify.compose.components.SectionHeading
import com.looker.droidify.compose.components.premiumCardBorder
import com.looker.droidify.compose.components.tvFocusFill
import com.looker.droidify.compose.components.tvActionFocusScale
import com.looker.droidify.compose.components.tvFocusScale
import com.looker.droidify.compose.externalApps.ExternalAppIcon
import com.looker.droidify.data.model.AppMinimal
import com.looker.droidify.external.ExternalApp
import com.looker.droidify.compose.theme.LocalIsTelevision
import com.looker.droidify.utility.common.extension.getPackageInfoCompat
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** An installed app Omnify keeps up to date: from the catalogue, or from a source the user follows. */
@Immutable
sealed interface FollowedApp {
    val packageName: String

    data class Catalogue(val app: AppMinimal) : FollowedApp {
        override val packageName: String get() = app.packageName.name
    }

    data class External(val app: ExternalApp, override val packageName: String) : FollowedApp
}

/** A [FollowedApp] with the version it was last updated to, and when. */
@Immutable
private data class RecentUpdate(val app: FollowedApp, val version: String?, val updatedAt: Long)

/**
 * Whether the up-to-date state is to make its entrance: updates were listed since it last showed, so
 * the last of them has just left. Opened with nothing to update, it simply stands there.
 */
@Stable
internal class UpToDateEntrance {
    var due by mutableStateOf(false)
}

/** The [UpToDateEntrance] of a list of updates, due once [hasUpdates] has been true. */
@Composable
internal fun rememberUpToDateEntrance(hasUpdates: Boolean): UpToDateEntrance {
    val entrance = remember { UpToDateEntrance() }
    LaunchedEffect(hasUpdates) { if (hasUpdates) entrance.due = true }
    return entrance
}

/** Every installed app Omnify updates, each once: a package in the catalogue and followed from a source
 *  too counts as the catalogue's. */
internal fun followedApps(catalogue: List<AppMinimal>, external: List<ExternalApp>): List<FollowedApp> {
    val catalogueApps = catalogue.map { FollowedApp.Catalogue(it) }
    val cataloguePackages = catalogueApps.mapTo(HashSet()) { it.packageName }
    return catalogueApps + external.mapNotNull { app ->
        app.packageName?.takeIf { it !in cataloguePackages }?.let { FollowedApp.External(app, it) }
    }
}

/**
 * The Updates tab once there is nothing to update: says so, how many apps that covers, when updates
 * were last checked for and how often they are, and which apps were updated lately, so an empty tab
 * reads as everything being looked after rather than as nothing happening.
 *
 * Fits in [maxHeight], the room the tab has: the latest updates fill it down to the bottom with as many
 * as fit whole, so a taller screen shows more and nothing needs a scroll to be reached. They wait for
 * that height to be known.
 *
 * When [entrance] is due, it makes one: the card rises into place, its refresh button pops in just after
 * and the latest updates follow, for the moment the last update has just been installed. Read in layer blocks,
 * so the entrance redraws the card without recomposing it.
 */
@Composable
internal fun UpToDateState(
    entrance: UpToDateEntrance,
    maxHeight: Dp?,
    followedApps: List<FollowedApp>,
    lastCheck: Long?,
    checkInterval: Duration?,
    isChecking: Boolean,
    onCheckNow: () -> Unit,
    onOpenApp: (FollowedApp) -> Unit,
) {
    val context = LocalContext.current
    // Ticks once a minute, so "12 min ago" doesn't stand still while the tab is open.
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            delay(1.minutes)
            value = System.currentTimeMillis()
        }
    }
    val recentUpdates by produceState(emptyList(), followedApps) {
        value = withContext(Dispatchers.IO) { context.recentUpdates(followedApps) }
    }
    val entering = remember { MutableTransitionState(!entrance.due).apply { targetState = true } }
    LaunchedEffect(Unit) { entrance.due = false }
    val shown = rememberTransition(entering, label = "upToDateEntrance")
    val card = shown.animateFloat(
        transitionSpec = { tween(ENTRANCE_MS, easing = FastOutSlowInEasing) },
        label = "card",
    ) { if (it) 1f else 0f }
    val badge = shown.animateFloat(
        transitionSpec = { tween(ENTRANCE_MS, delayMillis = BADGE_DELAY_MS, easing = EaseOutBack) },
        label = "badge",
    ) { if (it) 1f else 0f }
    val recent = shown.animateFloat(
        transitionSpec = { tween(ENTRANCE_MS, delayMillis = RECENT_DELAY_MS, easing = FastOutSlowInEasing) },
        label = "recent",
    ) { if (it) 1f else 0f }
    // TV: coming in from the sidebar lands on "Check now", the one thing to do here, whatever row of the
    // page is level with the sidebar button left.
    val checkNowFocus = remember { FocusRequester() }
    val isTelevision = LocalIsTelevision.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (maxHeight != null) Modifier.heightIn(max = maxHeight) else Modifier)
            .then(
                if (isTelevision) {
                    Modifier
                        .focusProperties {
                            onEnter = {
                                if (requestedFocusDirection == FocusDirection.Right) checkNowFocus.requestFocus()
                            }
                        }
                        .focusGroup()
                } else {
                    Modifier
                },
            )
            .padding(16.dp),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.widthIn(max = 560.dp),
        ) {
            // A card in the accent, carrying on from the header: the state and its refresh at the top, its
            // figures on a darker strip below.
            UpToDateCard(
                followedCount = followedApps.size,
                checked = lastCheck?.let { relativeTime(it, now) }
                    ?: stringResource(R.string.up_to_date_not_checked_yet),
                frequency = checkInterval?.let { checkFrequency(it) } ?: stringResource(R.string.up_to_date_auto_off),
                isChecking = isChecking,
                onCheckNow = onCheckNow,
                checkNowFocus = checkNowFocus,
                refreshModifier = Modifier.graphicsLayer {
                    alpha = badge.value.coerceIn(0f, 1f)
                    scaleX = BADGE_START_SCALE + (1f - BADGE_START_SCALE) * badge.value
                    scaleY = scaleX
                },
                modifier = Modifier.rise(card),
            )
            if (maxHeight != null && recentUpdates.isNotEmpty()) {
                RecentUpdates(
                    updates = recentUpdates,
                    now = now,
                    onOpenApp = onOpenApp,
                    modifier = Modifier.weight(1f, fill = false).rise(recent),
                )
            }
        }
    }
}

/** Fades [progress] in while rising the last few dp into place. */
private fun Modifier.rise(progress: State<Float>): Modifier = graphicsLayer {
    alpha = progress.value
    translationY = (1f - progress.value) * RISE.toPx()
}

@Composable
private fun UpToDateCard(
    followedCount: Int,
    checked: String,
    frequency: String,
    isChecking: Boolean,
    onCheckNow: () -> Unit,
    checkNowFocus: FocusRequester,
    refreshModifier: Modifier,
    modifier: Modifier = Modifier,
) {
    val onAccent = MaterialTheme.colorScheme.onPrimary
    val shape = MaterialTheme.shapes.large
    // A TV gets a wide, worded button instead of the small one in the corner: seen across a room and
    // the first thing the remote reaches coming from the sidebar.
    val isTelevision = LocalIsTelevision.current
    CompositionLocalProvider(LocalContentColor provides onAccent) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .background(accentFill(), shape)
                .padding(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.everything_up_to_date),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    if (followedCount > 0) {
                        Text(
                            text = pluralStringResource(R.plurals.up_to_date_apps, followedCount, followedCount),
                            style = MaterialTheme.typography.bodyMedium,
                            color = onAccent.copy(alpha = SECONDARY_ALPHA),
                        )
                    }
                }
                if (!isTelevision) {
                    Spacer(Modifier.width(12.dp))
                    RefreshButton(isChecking = isChecking, onClick = onCheckNow, modifier = refreshModifier)
                }
            }
            if (isTelevision) {
                Spacer(Modifier.height(16.dp))
                TvCheckNowButton(
                    isChecking = isChecking,
                    onClick = onCheckNow,
                    modifier = refreshModifier.focusRequester(checkNowFocus),
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = STRIP_ALPHA), RoundedCornerShape(14.dp))
                    .padding(vertical = 10.dp),
            ) {
                val labelColor = onAccent.copy(alpha = SECONDARY_ALPHA)
                HeroStatItem(
                    label = stringResource(R.string.up_to_date_checked),
                    value = checked,
                    labelColor = labelColor,
                    modifier = Modifier.weight(1f),
                )
                VerticalDivider(modifier = Modifier.height(28.dp), color = onAccent.copy(alpha = DIVIDER_ALPHA))
                HeroStatItem(
                    label = stringResource(R.string.up_to_date_auto_check),
                    value = frequency,
                    labelColor = labelColor,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** How far the refresh arrows have turned, while a check runs; null otherwise, so an idle tab draws no
 *  frames for them. */
@Composable
private fun refreshAngle(isChecking: Boolean): State<Float>? = if (isChecking) {
    rememberInfiniteTransition(label = "refresh").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(REFRESH_TURN_MS, easing = LinearEasing)),
        label = "angle",
    )
} else {
    null
}

/** The refresh arrows, turning while a check runs. */
@Composable
private fun RefreshIcon(isChecking: Boolean, contentDescription: String?) {
    val arrows: @Composable (Modifier) -> Unit = { modifier ->
        val angle = refreshAngle(isChecking)
        Icon(
            painter = painterResource(R.drawable.ic_sync),
            contentDescription = contentDescription,
            modifier = modifier.graphicsLayer { rotationZ = angle?.value ?: 0f },
        )
    }
    val size = Modifier.size(22.dp)
    if (isChecking) SpinnerOrDots(size, LocalContentColor.current, arrows) else arrows(size)
}

/** Checks for updates now, its arrows turning while a check runs. */
@Composable
private fun RefreshButton(isChecking: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    // Brighter while focused, so the D-pad landing on it shows on the accent.
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val container = LocalContentColor.current.copy(alpha = if (focused) BUTTON_FOCUSED_ALPHA else BUTTON_ALPHA)
    FilledIconButton(
        onClick = onClick,
        enabled = !isChecking,
        shape = RoundedCornerShape(14.dp),
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = container,
            contentColor = LocalContentColor.current,
            disabledContainerColor = container,
            disabledContentColor = LocalContentColor.current,
        ),
        interactionSource = interaction,
        modifier = modifier.size(48.dp).tvFocusScale(),
    ) {
        RefreshIcon(isChecking, contentDescription = stringResource(R.string.up_to_date_check_now))
    }
}

/** [RefreshButton] on a TV: the card's width, filled with its contrasting colour, the accent on it, and
 *  worded. */
@Composable
private fun TvCheckNowButton(isChecking: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val container = LocalContentColor.current
    val content = MaterialTheme.colorScheme.primary
    // Never disabled while a check runs, only deaf to presses: a disabled button can't hold the focus, which
    // went back to the sidebar the moment it was pressed.
    Button(
        onClick = { if (!isChecking) onClick() },
        colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = content),
        // Rests a little smaller and grows back to the card's width on focus: grown past it, it spilled out.
        modifier = modifier.fillMaxWidth().height(56.dp).tvActionFocusScale(fillWidth = true, debugLabel = "tv-check-now"),
    ) {
        RefreshIcon(isChecking, contentDescription = null)
        Spacer(Modifier.width(10.dp))
        Text(
            text = stringResource(R.string.up_to_date_check_now),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )
    }
}

/** The latest updates under their heading, as many as fit whole: none fitting, the heading goes too. */
@Composable
private fun RecentUpdates(
    updates: List<RecentUpdate>,
    now: Long,
    onOpenApp: (FollowedApp) -> Unit,
    modifier: Modifier = Modifier,
) {
    WholeRowsOnly(
        items = updates,
        modifier = modifier.fillMaxWidth(),
        card = {
            // The same frame as PremiumCard, drawn behind the rows that fit.
            val shape = MaterialTheme.shapes.large
            Box(
                Modifier
                    .then(premiumCardBorder(shape))
                    .background(MaterialTheme.colorScheme.surface, shape),
            )
        },
        heading = {
            SectionHeading(
                title = stringResource(R.string.up_to_date_recent),
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            )
        },
    ) { index, update ->
        Column {
            if (index > 0) HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
            RecentUpdateRow(update = update, now = now, onClick = { onOpenApp(update.app) })
        }
    }
}

@Composable
private fun RecentUpdateRow(update: RecentUpdate, now: Long, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            // TV only: a soft accent fill behind the focused row (no-op on touch).
            .tvFocusFill(MaterialTheme.shapes.large)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        when (val app = update.app) {
            is FollowedApp.Catalogue -> AppMinimalIcon(
                app = app.app,
                isInstalled = true,
                modifier = Modifier.size(36.dp),
            )
            is FollowedApp.External -> ExternalAppIcon(app = app.app, isInstalled = true, size = 36.dp)
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = when (val app = update.app) {
                    is FollowedApp.Catalogue -> app.app.name
                    is FollowedApp.External -> app.app.label
                },
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
            )
            Text(
                // Lower case, as it follows the version mid-sentence ("1.2, 3 days ago"), unless Android
                // gave a date, past a week, whose month keeps its capital in English ("Nov 11").
                text = listOfNotNull(
                    update.version,
                    relativeTime(update.updatedAt, now).let { time ->
                        val relative = now - update.updatedAt < DateUtils.WEEK_IN_MILLIS
                        if (relative) time.replaceFirstChar { it.lowercase() } else time
                    },
                ).joinToString(", "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun checkFrequency(interval: Duration): String =
    if (interval >= 1.days) {
        stringResource(R.string.up_to_date_once_a_day)
    } else {
        val hours = interval.inWholeHours.toInt()
        pluralStringResource(R.plurals.up_to_date_every_hours, hours, hours)
    }

/**
 * [heading], then a [row] for each of [items] top to bottom over a [card] of their size, as many as fit
 * whole in its height. Rows are composed only as far as they fit. With none fitting, nothing shows.
 */
@Composable
private fun <T> WholeRowsOnly(
    items: List<T>,
    card: @Composable () -> Unit,
    heading: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    row: @Composable (index: Int, item: T) -> Unit,
) {
    SubcomposeLayout(modifier) { constraints ->
        val loose = constraints.copy(minHeight = 0)
        val headingPlaceables = subcompose(WholeRowsSlot.Heading, heading).map { it.measure(loose) }
        val headingHeight = headingPlaceables.sumOf { it.height }
        var rowsHeight = 0
        val shown = ArrayList<Placeable>()
        for ((index, item) in items.withIndex()) {
            val placeables = subcompose(index) { row(index, item) }.map { it.measure(loose) }
            val height = placeables.sumOf { it.height }
            if (headingHeight + rowsHeight + height > constraints.maxHeight) break
            shown += placeables
            rowsHeight += height
        }
        if (shown.isEmpty()) return@SubcomposeLayout layout(constraints.minWidth, constraints.minHeight) {}
        val cardPlaceables = subcompose(WholeRowsSlot.Card, card).map {
            it.measure(Constraints.fixed(constraints.maxWidth, rowsHeight))
        }
        layout(constraints.maxWidth, headingHeight + rowsHeight) {
            var y = 0
            headingPlaceables.forEach { placeable ->
                placeable.place(0, y)
                y += placeable.height
            }
            cardPlaceables.forEach { it.place(0, y) }
            shown.forEach { placeable ->
                placeable.place(0, y)
                y += placeable.height
            }
        }
    }
}

private enum class WholeRowsSlot { Heading, Card }

/** "3 minutes ago", or "Just now" under a minute, where Android would say "0 minutes ago". */
@Composable
private fun relativeTime(time: Long, now: Long): String =
    if (now - time < DateUtils.MINUTE_IN_MILLIS) {
        stringResource(R.string.up_to_date_just_now)
    } else {
        DateUtils.getRelativeTimeSpanString(time, now, DateUtils.MINUTE_IN_MILLIS).toString()
    }

/** The [apps] updated in the last [RECENT_WINDOW], most recent first. */
private fun Context.recentUpdates(apps: List<FollowedApp>): List<RecentUpdate> {
    val since = System.currentTimeMillis() - RECENT_WINDOW.inWholeMilliseconds
    return apps.mapNotNull { app ->
        val info = packageManager.getPackageInfoCompat(app.packageName, flags = 0) ?: return@mapNotNull null
        // The first install is no update.
        if (info.lastUpdateTime <= info.firstInstallTime || info.lastUpdateTime < since) return@mapNotNull null
        RecentUpdate(app = app, version = info.versionName, updatedAt = info.lastUpdateTime)
    }.sortedByDescending { it.updatedAt }
}

private const val ENTRANCE_MS = 420
private const val BADGE_DELAY_MS = 140
private const val RECENT_DELAY_MS = 240
private const val BADGE_START_SCALE = 0.4f
private const val REFRESH_TURN_MS = 1000
private const val SECONDARY_ALPHA = 0.85f
private const val STRIP_ALPHA = 0.16f
private const val DIVIDER_ALPHA = 0.3f
private const val BUTTON_ALPHA = 0.18f
private const val BUTTON_FOCUSED_ALPHA = 0.4f
private val RISE = 24.dp

private val RECENT_WINDOW = 30.days
