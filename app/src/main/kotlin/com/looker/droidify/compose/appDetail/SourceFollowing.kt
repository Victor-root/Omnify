package com.looker.droidify.compose.appDetail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.os.bundleOf
import androidx.hilt.lifecycle.viewmodel.HiltViewModelFactory
import androidx.lifecycle.DEFAULT_ARGS_KEY
import androidx.lifecycle.HasDefaultViewModelProviderFactory
import androidx.lifecycle.viewmodel.MutableCreationExtras
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.looker.droidify.R
import com.looker.droidify.compose.components.AccentAlertDialog
import com.looker.droidify.compose.components.PageIndicator
import com.looker.droidify.compose.components.VersionsCardHeaderPadding
import com.looker.droidify.compose.components.tvFocusScale
import com.looker.droidify.compose.externalApps.ExternalAppsViewModel
import com.looker.droidify.data.FollowedSource
import com.looker.droidify.data.catalogueBuildIsOlder
import com.looker.droidify.data.model.Package
import com.looker.droidify.data.model.Repo
import com.looker.droidify.data.model.selectForDevice
import com.looker.droidify.data.preferringInstalledKey
import com.looker.droidify.data.signerMismatch
import com.looker.droidify.external.ExternalApp
import com.looker.droidify.external.releaseVersionLabel
import com.looker.droidify.network.DataSize
import com.looker.droidify.compose.components.AccentPillFace
import com.looker.droidify.compose.components.AccentPillTab
import com.looker.droidify.compose.components.shrinkToFit
import com.looker.droidify.compose.components.AccentPillBadgeColor
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.material3.LocalContentColor
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.RowScope

/**
 * One tab of an app's version list: a repository offering the app, or a tracked external source of the
 * same package ([external]). [version] is the newest one it offers this device.
 */
internal data class SourceTab(
    val source: FollowedSource,
    val name: String,
    val version: String?,
    val external: ExternalApp? = null,
)

/**
 * The build an update of the app takes among [this], every repository's: the followed repository's own
 * when [followed] is one, which stays true even when another repository has a newer one, else Omnify's
 * own choice ([automaticBuild]).
 */
internal fun List<Pair<Package, Repo>>.updateBuild(
    followed: FollowedSource?,
    suggested: Long,
    installedSigner: String?,
): Pair<Package, Repo>? {
    val repoId = (followed as? FollowedSource.Repository)?.repoId ?: return automaticBuild(suggested, installedSigner)
    return filter { it.second.id == repoId }.selectForDevice(suggested)
}

/**
 * The build Omnify picks among [this], every repository's, no source being followed: the newest this
 * device runs, among the ones signed with the key of the copy on it ([installedSigner]) when any is (see
 * [preferringInstalledKey]).
 */
internal fun List<Pair<Package, Repo>>.automaticBuild(suggested: Long, installedSigner: String?): Pair<Package, Repo>? =
    preferringInstalledKey(installedSigner).selectForDevice(suggested)

/**
 * The tabs of an app's version list: each repository offering it ([packages], newest build this device
 * runs as its version), then each tracked external source of the same package ([external]).
 */
internal fun sourceTabs(packages: List<Pair<Package, Repo>>, external: List<ExternalApp>): List<SourceTab> =
    packages.map { it.second }.distinctBy { it.id }.map { repo ->
        SourceTab(
            source = FollowedSource.Repository(repo.id),
            name = repo.name,
            version = packages.filter { it.second.id == repo.id }
                .selectForDevice(Long.MAX_VALUE)
                ?.first?.manifest?.versionName,
        )
    } + external.map { app ->
        SourceTab(
            source = FollowedSource.External(app.key),
            name = app.sourceLabel,
            version = releaseVersionLabel(app.latestApkName, app.latestTag).ifEmpty { null },
            external = app,
        )
    }

/**
 * The source the updates of the copy on the device come from, whose tab gets the star: the one followed,
 * else the one Omnify picks, a tracked source that takes them ([updater]) or the repository with the
 * build it would install ([installableRepo]). Null while the app isn't installed.
 */
internal fun updatingSourceOf(
    installed: Boolean,
    updater: ExternalApp?,
    followed: FollowedSource?,
    installableRepo: Repo?,
): FollowedSource? = when {
    !installed -> null
    updater != null -> FollowedSource.External(updater.key)
    followed is FollowedSource.Repository -> followed
    else -> installableRepo?.let { FollowedSource.Repository(it.id) }
}

/** [source]'s name, from the repositories offering the app ([packages]) or its tracked sources. */
internal fun sourceNameOf(
    source: FollowedSource?,
    packages: List<Pair<Package, Repo>>,
    external: List<ExternalApp>,
): String? = when (source) {
    is FollowedSource.External -> external.firstOrNull { it.key == source.key }?.sourceLabel
    is FollowedSource.Repository -> packages.firstOrNull { it.second.id == source.repoId }?.second?.name
    null -> null
}

/**
 * The line saying where an installed app's updates come from, when more than one source offers it
 * ([sourceCount]): [updatingName], picked by the user or by Omnify, or that the followed source is gone.
 */
@Composable
internal fun updateSourceNote(
    installed: Boolean,
    choice: UpdateSourceChoice,
    updatingName: String?,
    sourceCount: Int,
): String? = when {
    !installed -> null
    choice.fellBack -> stringResource(R.string.followed_source_gone)
    sourceCount < 2 || updatingName == null -> null
    choice.followed != null -> stringResource(R.string.updates_from_FORMAT, updatingName)
    else -> stringResource(R.string.updates_from_auto_FORMAT, updatingName)
}

/**
 * Following another source: [request] waiting for the user to confirm, then, for one signing with
 * another key, [pendingSwitch], the source to install from once the copy on the device is gone.
 */
@Stable
internal class SourceFollowState {
    var request by mutableStateOf<FollowRequest?>(null)
    var pendingSwitch by mutableStateOf<SourceTab?>(null)

    /** Asks to follow a tab, for an app whose copy on the device is [installed]; null while it isn't. */
    fun followTab(
        installed: InstalledInfo?,
        packages: List<Pair<Package, Repo>>,
        currentSource: String?,
    ): ((SourceTab) -> Unit)? = installed?.let { info ->
        { tab -> request = followRequestOf(tab, info, packages, currentSource ?: info.source) }
    }
}

@Composable
internal fun rememberSourceFollowState(): SourceFollowState = remember { SourceFollowState() }

/**
 * [state]'s confirmation dialog, and what confirming it does: following the source, installing its newer
 * build over the copy on the device, or, for a source signing with another key, uninstalling that copy
 * and, once it is gone, following the source and installing from it. An uninstall the user turns down
 * leaves everything as it was.
 */
@Composable
internal fun SourceFollowDialogs(
    state: SourceFollowState,
    appName: String,
    installedInfo: InstalledInfo?,
    packages: List<Pair<Package, Repo>>,
    externalViewModel: ExternalAppsViewModel?,
    onFollow: (FollowedSource) -> Unit,
    onInstallVersion: (Package, Repo) -> Unit,
    onUninstall: () -> Unit,
) {
    val installFrom: (SourceTab) -> Unit = { tab ->
        when (val source = tab.source) {
            is FollowedSource.Repository -> packages.filter { it.second.id == source.repoId }
                .selectForDevice(Long.MAX_VALUE)
                ?.let { (pkg, repo) -> onInstallVersion(pkg, repo) }
            is FollowedSource.External -> tab.external?.let { externalViewModel?.installOrUpdate(it) }
        }
    }
    // installedInfo is re-read on every install/uninstall; null means the app is now gone.
    LaunchedEffect(installedInfo, state.pendingSwitch) {
        val pending = state.pendingSwitch ?: return@LaunchedEffect
        if (installedInfo == null) {
            onFollow(pending.source)
            installFrom(pending)
            state.pendingSwitch = null
        }
    }
    state.request?.let { request ->
        FollowSourceDialog(
            request = request,
            appName = appName,
            onFollow = {
                onFollow(request.tab.source)
                if (request.installsNow) installFrom(request.tab)
                state.request = null
            },
            onReplace = {
                state.pendingSwitch = request.tab
                onUninstall()
                state.request = null
            },
            onDismiss = { state.request = null },
        )
    }
}

/**
 * The sources of an app's version list, on its [VersionsCard][com.looker.droidify.compose.components.VersionsCard]'s
 * band, as the home's tabs: each a rectangle with its name and the version it offers, the one on screen
 * picked out as the home's tab shown is, and an amber star before the version of the one the updates come
 * from. Four to a page, in a grid of two rows of two across the card's width.
 *
 * Past four sources, the others wait on further pages, swiped to, with dots under them saying how many
 * pages there are and which one is shown; the page of the source picked comes into view by itself. A
 * name too long for its rectangle goes on two lines, and shrinks a little if it must, rather than being
 * cut, which is no way to tell sources apart; every rectangle takes the height of the tallest so no page
 * stands taller than another.
 */
@Composable
internal fun SourcePicker(
    tabs: List<SourceTab>,
    selected: FollowedSource?,
    updating: FollowedSource?,
    onSelect: (SourceTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pages = remember(tabs) { tabs.chunked(SOURCES_PER_PAGE) }
    val selectedPage = tabs.indexOfFirst { it.source == selected }.coerceAtLeast(0) / SOURCES_PER_PAGE
    val pagerState = rememberPagerState(initialPage = selectedPage) { pages.size }
    LaunchedEffect(selectedPage) {
        if (pagerState.currentPage != selectedPage) pagerState.animateScrollToPage(selectedPage)
    }
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val textMeasurer = rememberTextMeasurer()
        val density = LocalDensity.current
        // A rectangle's width in a row holding one, the narrowest it gets once its gaps and a page's side
        // margins are taken out: measured on this, a name never wraps more than it was measured to.
        val pillWidth = (maxWidth - VersionsCardHeaderPadding * 2 - SourcePillGap * SOURCES_PER_ROW) / SOURCES_PER_ROW
        // As many rows on every page as on the fullest one.
        val rows = ((pages.maxOfOrNull { it.size } ?: 0) + SOURCES_PER_ROW - 1) / SOURCES_PER_ROW
        val pillHeight = remember(tabs, pillWidth, density) {
            with(density) {
                val room = (pillWidth - SourcePillPadding * 2).roundToPx().coerceAtLeast(0)
                val tallest = tabs.maxOfOrNull { tab ->
                    val name = textMeasurer.measure(
                        text = tab.name,
                        style = SourceNameStyle,
                        maxLines = 2,
                        constraints = Constraints(maxWidth = room),
                    ).size.height
                    val version = tab.version?.let {
                        textMeasurer.measure(it, SourceVersionStyle, maxLines = 1).size.height
                    }
                    name + (version ?: 0)
                } ?: 0
                maxOf(tallest.toDp() + SourcePillVerticalPadding * 2, SourcePillMinHeight)
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            HorizontalPager(
                state = pagerState,
                // Swiping right to the card's edges, the pills resting clear of them.
                contentPadding = PaddingValues(horizontal = VersionsCardHeaderPadding),
                pageSpacing = VersionsCardHeaderPadding,
                modifier = Modifier.fillMaxWidth(),
            ) { page ->
                SourcePage(
                    tabs = pages[page],
                    rows = rows,
                    selected = selected,
                    updating = updating,
                    pillHeight = pillHeight,
                    onSelect = onSelect,
                )
            }
            if (pages.size > 1) {
                val onBand = LocalContentColor.current
                PageIndicator(
                    pageCount = pages.size,
                    currentPage = pagerState.currentPage,
                    color = onBand,
                    idleColor = onBand.copy(alpha = 0.4f),
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
        }
    }
}

/**
 * One page of [SourcePicker]: its sources two to a row, a row holding one keeping it centred, and as many
 * rows as the fullest page ([rows]), so swiping from one page to another never changes the card's height.
 */
@Composable
private fun SourcePage(
    tabs: List<SourceTab>,
    rows: Int,
    selected: FollowedSource?,
    updating: FollowedSource?,
    pillHeight: Dp,
    onSelect: (SourceTab) -> Unit,
) {
    val pageRows = tabs.chunked(SOURCES_PER_ROW)
    Column(
        verticalArrangement = Arrangement.spacedBy(SourcePillGap),
        modifier = Modifier.fillMaxWidth().selectableGroup(),
    ) {
        pageRows.forEach { row ->
            // In shares of a rectangle's width, the room left on each side of a row holding fewer sources.
            val margin = (SOURCES_PER_ROW - row.size) / 2f
            Row(horizontalArrangement = Arrangement.spacedBy(SourcePillGap), modifier = Modifier.fillMaxWidth()) {
                if (margin > 0f) Spacer(modifier = Modifier.weight(margin))
                row.forEach { tab ->
                    SourcePill(
                        tab = tab,
                        selected = tab.source == selected,
                        updating = tab.source == updating,
                        height = pillHeight,
                        onClick = { onSelect(tab) },
                    )
                }
                if (margin > 0f) Spacer(modifier = Modifier.weight(margin))
            }
        }
        repeat(rows - pageRows.size) { Spacer(modifier = Modifier.height(pillHeight)) }
    }
}

/** One source of [SourcePage], [height] tall: its name, on up to two lines, over the version it offers,
 *  an amber star before it when the updates come from it ([updating]). */
@Composable
private fun RowScope.SourcePill(
    tab: SourceTab,
    selected: Boolean,
    updating: Boolean,
    height: Dp,
    onClick: () -> Unit,
) {
    val followedLabel = stringResource(R.string.source_followed)
    AccentPillTab(
        selected = selected,
        onClick = onClick,
        description = listOfNotNull(tab.name, tab.version, followedLabel.takeIf { updating }).joinToString(", "),
        height = height,
        shape = SourcePillShape,
    ) { shown ->
        AccentPillFace(shown) { color, faceModifier ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = faceModifier.padding(horizontal = SourcePillPadding),
            ) {
                Text(
                    text = tab.name,
                    style = SourceNameStyle,
                    color = color,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    autoSize = shrinkToFit(SourceNameStyle.fontSize),
                )
                if (tab.version != null || updating) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (updating) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = AccentPillBadgeColor,
                                modifier = Modifier.size(12.dp),
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                        }
                        tab.version?.let { version ->
                            Text(
                                text = version,
                                style = SourceVersionStyle,
                                color = color.copy(alpha = SOURCE_VERSION_ALPHA),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

private const val SOURCES_PER_PAGE = 4
private const val SOURCES_PER_ROW = 2
private const val SOURCE_VERSION_ALPHA = 0.8f
private val SourcePillShape = RoundedCornerShape(10.dp)
private val SourcePillGap = 6.dp
private val SourcePillPadding = 4.dp
private val SourcePillVerticalPadding = 8.dp
private val SourcePillMinHeight = 52.dp
private val SourceNameStyle = TextStyle(fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold)
private val SourceVersionStyle = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium)

/**
 * Under [SourcePicker], the same height on every source so nothing moves when another is picked: on
 * the one the updates come from ([updating]), saying so, and that Omnify picked it when it did
 * ([pinned] false); on any other, where they come from instead ([updatingName]) and the button that
 * follows this one ([onFollow]). Before the app is installed ([onFollow] null), that its updates will
 * come from the source on screen, the one it installs from: there already, so the card doesn't grow
 * by a line the moment the install ends.
 */
@Composable
internal fun SourceStatusRow(
    updating: Boolean,
    pinned: Boolean,
    updatingName: String?,
    onFollow: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .padding(horizontal = VersionsCardHeaderPadding + 6.dp),
    ) {
        if (onFollow == null) {
            Icon(
                imageVector = Icons.Outlined.StarOutline,
                contentDescription = null,
                tint = colors.outline,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = stringResource(R.string.source_will_follow),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
        } else if (updating) {
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(16.dp),
            )
            val followed = stringResource(R.string.source_followed)
            val automatic = stringResource(R.string.source_followed_automatic)
            Text(
                text = buildAnnotatedString {
                    append(followed)
                    if (!pinned) withStyle(SpanStyle(color = colors.outline)) { append(" · $automatic") }
                },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.StarOutline,
                contentDescription = null,
                tint = colors.outline,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = updatingName?.let { stringResource(R.string.updates_come_from_FORMAT, it) }
                    ?: stringResource(R.string.source_follow),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onFollow) {
                Text(stringResource(R.string.follow_source))
            }
        }
    }
}

/**
 * Under the tabs: on the source the app's updates come from, a chip saying so ([pinned] false when
 * Omnify picked it rather than the user); on any other, the button that follows it instead.
 */
@Composable
internal fun FollowSourceRow(
    updating: Boolean,
    pinned: Boolean,
    onFollow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (updating) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = modifier
                .heightIn(min = 36.dp)
                .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape)
                .padding(start = 12.dp, end = 16.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = stringResource(if (pinned) R.string.source_followed else R.string.source_followed_auto),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    } else {
        OutlinedButton(
            onClick = onFollow,
            contentPadding = PaddingValues(start = 12.dp, end = 16.dp),
            modifier = modifier.tvFocusScale(),
        ) {
            Icon(imageVector = Icons.Outlined.StarOutline, contentDescription = null, modifier = Modifier.size(18.dp))
            Text(text = stringResource(R.string.source_follow), modifier = Modifier.padding(start = 8.dp))
        }
    }
}

/** Whether a source signs the app with the key of the copy on the device. */
internal enum class SigningMatch { SAME, OTHER, UNKNOWN }

/** [signers] against [installedSigner], by the one shared rule ([signerMismatch]). */
internal fun signingMatch(installedSigner: String?, signers: Collection<String>): SigningMatch = when {
    installedSigner.isNullOrBlank() || signers.isEmpty() -> SigningMatch.UNKNOWN
    signerMismatch(installedSigner, signers) -> SigningMatch.OTHER
    else -> SigningMatch.SAME
}

/**
 * Following [tab] for the app's updates, waiting for the user to confirm. [version] and [size] are what
 * it would install, [installsNow] whether that is newer than the copy on the device, [currentSource] the
 * source the updates come from today, [systemApp] whether that copy is part of the system.
 */
internal data class FollowRequest(
    val tab: SourceTab,
    val version: String?,
    val size: String?,
    val signing: SigningMatch,
    val installsNow: Boolean,
    val currentSource: String,
    val systemApp: Boolean,
)

/**
 * Following [tab] for an app whose copy on the device is [installed], among every repository's builds
 * of it ([packages]), with the updates coming from [currentSource] today: what it would install, and
 * whether that can go over the copy on the device.
 */
internal fun followRequestOf(
    tab: SourceTab,
    installed: InstalledInfo,
    packages: List<Pair<Package, Repo>>,
    currentSource: String,
): FollowRequest = when (val source = tab.source) {
    is FollowedSource.Repository -> {
        val target = packages.filter { it.second.id == source.repoId }.selectForDevice(Long.MAX_VALUE)?.first
        FollowRequest(
            tab = tab,
            version = target?.manifest?.versionName,
            size = target?.apk?.size?.toString(),
            signing = signingMatch(installed.signer, target?.manifest?.signer.orEmpty()),
            installsNow = target != null &&
                !catalogueBuildIsOlder(installed.version, target.manifest.versionName) &&
                target.manifest.versionCode > installed.versionCode,
            currentSource = currentSource,
            systemApp = installed.isSystemApp,
        )
    }
    is FollowedSource.External -> FollowRequest(
        tab = tab,
        version = tab.version,
        size = tab.external?.latestApkSize?.let { DataSize(it).toString() },
        signing = signingMatch(installed.signer, tab.external?.latestApkSigners.orEmpty()),
        installsNow = tab.external?.hasUpdateGiven(installed.version) == true,
        currentSource = currentSource,
        systemApp = installed.isSystemApp,
    )
}

/**
 * Confirms following [request]'s source. Same key: updates simply come from there from now on, and its
 * newer build installs right away over the copy on the device. Another key: Android refuses that, so
 * following it means uninstalling first ([onReplace]), which loses the app's data, said plainly along
 * with how to keep it; a system app can't be uninstalled at all, which it says instead.
 */
@Composable
internal fun FollowSourceDialog(
    request: FollowRequest,
    appName: String,
    onFollow: () -> Unit,
    onReplace: () -> Unit,
    onDismiss: () -> Unit,
) {
    val name = request.tab.name
    if (request.signing == SigningMatch.OTHER) {
        AccentAlertDialog(
            onDismissRequest = onDismiss,
            icon = {
                Icon(
                    painter = painterResource(R.drawable.ic_tabler_alert_triangle),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                )
            },
            title = {
                Text(stringResource(R.string.follow_source_other_key_FORMAT, name), textAlign = TextAlign.Center)
            },
            text = {
                if (request.systemApp) {
                    Text(stringResource(R.string.follow_source_system_DESC, appName))
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text(
                            stringResource(R.string.follow_source_other_key_DESC, request.currentSource, name, appName),
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.errorContainer, MaterialTheme.shapes.medium)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(R.string.follow_source_export_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                if (request.systemApp) {
                    TextButton(onClick = onDismiss, modifier = Modifier.tvFocusScale()) {
                        Text(stringResource(R.string.ok))
                    }
                } else {
                    TextButton(
                        onClick = onReplace,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.tvFocusScale(),
                    ) {
                        Text(stringResource(R.string.follow_source_reinstall_FORMAT, name))
                    }
                }
            },
            dismissButton = if (request.systemApp) {
                null
            } else {
                {
                    TextButton(onClick = onDismiss, modifier = Modifier.tvFocusScale()) {
                        Text(stringResource(R.string.follow_source_keep_FORMAT, request.currentSource))
                    }
                }
            },
        )
        return
    }
    AccentAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.follow_source_FORMAT, name)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.shapes.medium)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Text(text = name, style = MaterialTheme.typography.titleSmall)
                    request.version?.let { version ->
                        Text(
                            text = if (request.size != null) {
                                stringResource(R.string.install_variant_file_FORMAT, version, request.size)
                            } else {
                                stringResource(R.string.version_FORMAT, version)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (request.signing == SigningMatch.SAME) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.follow_source_same_key),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                Text(
                    if (request.installsNow && request.version != null) {
                        stringResource(R.string.follow_source_installs_FORMAT, request.version, name)
                    } else {
                        stringResource(R.string.follow_source_next_FORMAT, name)
                    },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onFollow, modifier = Modifier.tvFocusScale()) {
                Text(
                    stringResource(
                        if (request.installsNow) R.string.follow_source_and_update else R.string.follow_source,
                    ),
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.tvFocusScale()) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

/**
 * The catalogue page's ViewModel for [packageName], for a page that is not that app's catalogue page: a
 * tracked source's own page shows the catalogue's side of the same app as tabs of its version list.
 * Given the argument its own page would give it, and kept under a key of its own in the current
 * destination, next to that page's own ViewModel.
 */
@Composable
internal fun catalogueViewModel(packageName: String): AppDetailViewModel {
    val owner = LocalViewModelStoreOwner.current
    // A navigation destination, which is both.
    check(owner is HasDefaultViewModelProviderFactory) { "No destination to keep it in" }
    return viewModel(
        viewModelStoreOwner = owner,
        key = "catalogue:$packageName",
        factory = HiltViewModelFactory(LocalContext.current, owner.defaultViewModelProviderFactory),
        extras = MutableCreationExtras(owner.defaultViewModelCreationExtras).apply {
            set(DEFAULT_ARGS_KEY, bundleOf(CATALOGUE_PACKAGE_ARG to packageName))
        },
    )
}
