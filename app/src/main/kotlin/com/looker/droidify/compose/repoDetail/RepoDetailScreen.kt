package com.looker.droidify.compose.repoDetail

import android.net.Uri
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.looker.droidify.R
import com.looker.droidify.compose.appList.CatalogAppTile
import com.looker.droidify.compose.components.rememberBuildStage
import com.looker.droidify.compose.components.AccentAlertDialog
import com.looker.droidify.compose.components.AccentTabs
import com.looker.droidify.compose.components.DescriptionTranslation
import com.looker.droidify.compose.components.SpinnerOrDots
import com.looker.droidify.compose.components.TranslateAction
import com.looker.droidify.compose.components.TabPager
import com.looker.droidify.compose.components.rememberTabPages
import com.looker.droidify.datastore.model.HomeTabsStyle
import com.looker.droidify.compose.components.BackButton
import com.looker.droidify.compose.components.errorButtonColors
import com.looker.droidify.compose.components.FloatingAppCardsBackground
import com.looker.droidify.compose.components.HeroCard
import com.looker.droidify.compose.components.HeroLabelledStatsRow
import com.looker.droidify.compose.components.LinkRow
import com.looker.droidify.compose.components.SectionHeading
import com.looker.droidify.compose.components.forFloatingBackground
import com.looker.droidify.compose.components.rememberCollapsibleHeader
import com.looker.droidify.compose.components.tvDpadDownTo
import com.looker.droidify.compose.components.TvOverscan
import com.looker.droidify.compose.components.tvFocusScale
import com.looker.droidify.compose.components.tvReadable
import com.looker.droidify.compose.components.aroundScroll
import com.looker.droidify.compose.repoDetail.components.UnsyncedRepoState
import com.looker.droidify.compose.appDetail.components.formatDate
import com.looker.droidify.compose.repoList.RepoIcon
import com.looker.droidify.compose.repoList.defaultRepoIcon
import com.looker.droidify.compose.repoList.defaultRepoIconRes
import com.looker.droidify.compose.settings.components.SwitchSettingItem
import com.looker.droidify.compose.theme.AccentBarHeight
import com.looker.droidify.compose.theme.LocalIsTelevision
import com.looker.droidify.compose.theme.accentTopAppBarColors
import com.looker.droidify.compose.theme.tvTopAppBarColors
import com.looker.droidify.compose.tv.TvAccentBackground
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.text.font.FontWeight
import com.looker.droidify.data.model.AppMinimal
import com.looker.droidify.data.model.Html
import com.looker.droidify.data.model.Repo
import com.looker.droidify.data.trailRepoIcon
import com.looker.droidify.utility.text.toAnnotatedString
import com.looker.droidify.utility.text.accentLinkStyle
import kotlinx.coroutines.delay
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepoDetailScreen(
    onBackClick: () -> Unit,
    onEditClick: (Int) -> Unit,
    onAppClick: (String) -> Unit,
    viewModel: RepoDetailViewModel = hiltViewModel(),
) {
    val repo by viewModel.repo.collectAsState()
    val homeTabsStyle by viewModel.homeTabsStyle.collectAsState()
    val pageSwiping by viewModel.pageSwiping.collectAsState()
    val translationEnabled by viewModel.translationEnabled.collectAsState()
    val descriptionTranslation by viewModel.descriptionTranslation.collectAsState()
    val description = repo?.description?.raw.orEmpty()
    LaunchedEffect(description) { viewModel.autoTranslateDescription(description) }
    val apps by viewModel.apps.collectAsState()
    val installedPackages by viewModel.installedPackages.collectAsState()
    val notInstalledCount by viewModel.notInstalledCount.collectAsState()
    val isInstallingAll by viewModel.isInstallingAll.collectAsState()
    val isSyncing by viewModel.isSyncing.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    var showDeleteDialog by remember { mutableStateOf(false) }
    // Saved, so that coming back from an app opened from the Apps tab lands on that tab again.
    var selectedTab by rememberSaveable { mutableStateOf(RepoDetailTab.INFO) }
    // The tabs' pages, swiped as the home's are or faded through to a tab picked (see TabPages).
    val tabPages = rememberTabPages(selectedTab.ordinal, RepoDetailTab.entries.size) { page ->
        selectedTab = RepoDetailTab.entries[page]
    }

    if (showDeleteDialog) {
        DeleteRepositoryDialog(
            onConfirm = {
                viewModel.deleteRepository {
                    onBackClick()
                }
                showDeleteDialog = false
            },
            onDismiss = { showDeleteDialog = false },
        )
    }

    // TV / D-pad: the top bar drops focus down to the tab row first (not straight past it to the
    // content), then the tab row drops down to the content — so "down" from the header always lands on
    // the nearest thing below it instead of skipping the tabs entirely.
    val tabsFocusRequester = remember { FocusRequester() }
    val contentFocusRequester = remember { FocusRequester() }
    val header = rememberCollapsibleHeader(endsWithTabs = true)
    // A tab too short to scroll would otherwise leave a hidden header no way back.
    header.RevealOnChange(selectedTab)
    val isTelevision = LocalIsTelevision.current
    // Android TV must always land the D-pad focus somewhere on entry, or a remote press with nothing
    // focused times out input dispatch and kills the app. Prefer the tab row (present as soon as the
    // repo loads), falling back to the content. No-op on touch.
    if (isTelevision) {
        LaunchedEffect(repo != null) {
            val primary = if (repo != null) tabsFocusRequester else contentFocusRequester
            repeat(20) {
                if (runCatching { primary.requestFocus() }.isSuccess) return@LaunchedEffect
                delay(50)
            }
            repeat(20) {
                if (runCatching { contentFocusRequester.requestFocus() }.isSuccess) return@LaunchedEffect
                delay(50)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    if (isTelevision) TvAccentBackground()
    Scaffold(
        modifier = header.scaffoldModifier,
        containerColor = if (isTelevision) Color.Transparent else MaterialTheme.colorScheme.background,
        topBar = {
            Column(modifier = header.headerModifier) {
                TopAppBar(
                    colors = if (isTelevision) tvTopAppBarColors() else accentTopAppBarColors(),
                    expandedHeight = if (isTelevision) TopAppBarDefaults.TopAppBarExpandedHeight else AccentBarHeight,
                    modifier = Modifier.tvDpadDownTo(if (repo != null) tabsFocusRequester else contentFocusRequester),
                    title = {
                        Text(
                            stringResource(R.string.repository),
                            fontWeight = if (isTelevision) FontWeight.Bold else null,
                        )
                    },
                    navigationIcon = { BackButton(onBackClick) },
                    actions = {
                        // On the Info tab, where the description is, once there is one and an engine is set.
                        if (translationEnabled && description.isNotEmpty() && selectedTab == RepoDetailTab.INFO) {
                            TranslateAction(
                                translation = descriptionTranslation,
                                onTranslate = { viewModel.translateDescription(description) },
                                onShowOriginal = viewModel::showOriginalDescription,
                            )
                        }
                        IconButton(
                            onClick = { onEditClick(viewModel.repoId) },
                            modifier = Modifier.tvFocusScale(),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = stringResource(R.string.edit),
                            )
                        }
                        IconButton(
                            onClick = { showDeleteDialog = true },
                            modifier = Modifier.tvFocusScale(),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = stringResource(R.string.delete),
                            )
                        }
                    },
                )
                if (repo != null) {
                    InfoAndAppsTabs(
                        selectedIndex = selectedTab.ordinal,
                        appCount = apps.size,
                        style = homeTabsStyle,
                        onSelect = { selectedTab = RepoDetailTab.entries[it] },
                        position = { tabPages.position },
                        modifier = if (isTelevision) {
                            Modifier
                                .focusRequester(tabsFocusRequester)
                                .focusGroup()
                                .tvDpadDownTo(contentFocusRequester)
                        } else {
                            Modifier
                        },
                    )
                }
            }
        },
    ) { paddingValues ->
        if (!isTelevision) FloatingAppCardsBackground(
            Modifier.padding(paddingValues.forFloatingBackground()),
        )
        val currentRepo = repo
        when {
            currentRepo == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(R.string.repository_not_found))
                }
            }

            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues.aroundScroll())
                        .focusRequester(contentFocusRequester)
                        .focusGroup(),
                ) {
                    // Inside each tab's scrolling content, so it runs on under the navigation bar.
                    val bottomInset = paddingValues.calculateBottomPadding()
                    // A logo the repository declares itself is kept, whatever else it holds: someone
                    // chose it, and standing its single app's icon in front of it overrules them. Same
                    // for a curated logo (e.g. Cromite): some of those are curated precisely because
                    // the repo is unreachable to a non-browser client for anything under its /repo
                    // path, including its own app's icon, so an override there would replace a working
                    // logo with a URL that fails to load. What is left is a repository with no logo at
                    // all, where its one app's icon beats a blank. Same rule as the repositories list.
                    // Only affects the Info tab's display, not the repo object used elsewhere here.
                    val keepsOwnIcon = currentRepo.icon != null ||
                        defaultRepoIcon(currentRepo.address) != null ||
                        defaultRepoIconRes(currentRepo.address) != null
                    val singleAppIcon = if (keepsOwnIcon) null else apps.singleOrNull()?.icon
                    val infoRepo = remember(currentRepo, singleAppIcon) {
                        singleAppIcon?.let { currentRepo.copy(icon = it) } ?: currentRepo
                    }
                    LaunchedEffect(infoRepo, apps.size) {
                        trailRepoIcon {
                            "screen: repo ${currentRepo.id} declares=[${currentRepo.icon?.path}] " +
                                "keepsOwn=$keepsOwnIcon apps=${apps.size} " +
                                "itsOneApp=[${apps.singleOrNull()?.icon?.path}] " +
                                "showing=[${infoRepo.icon?.path}]"
                        }
                    }
                    TabPager(
                        pages = tabPages,
                        swipeable = pageSwiping && !isTelevision,
                        key = { RepoDetailTab.entries[it] },
                    ) { page ->
                        when (RepoDetailTab.entries[page]) {
                            RepoDetailTab.INFO -> RepoInfoTab(
                                repo = infoRepo,
                                translation = descriptionTranslation,
                                appCount = apps.size,
                                onToggle = viewModel::enableRepository,
                                bottomInset = bottomInset,
                            )

                            RepoDetailTab.APPS -> RepoAppsTab(
                                repo = currentRepo,
                                apps = apps,
                                installedPackages = installedPackages,
                                notInstalledCount = notInstalledCount,
                                isInstallingAll = isInstallingAll,
                                isSyncing = isSyncing,
                                isRefreshing = isRefreshing,
                                onRefresh = viewModel::refresh,
                                onAppClick = onAppClick,
                                onEnableRepo = { viewModel.enableRepository(true) },
                                onInstallAll = viewModel::installAll,
                                bottomInset = bottomInset,
                            )
                        }
                    }
                }
            }
        }
    }
    }
}

private enum class RepoDetailTab { INFO, APPS }

/** The Info and Apps tabs of a repository's page, or an account's, drawn as the home's ([style]), with
 *  [appCount] beside Apps when there are any. */
@Composable
internal fun InfoAndAppsTabs(
    selectedIndex: Int,
    appCount: Int,
    style: HomeTabsStyle,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    // Where the pages stand, for the tab pills to follow a swipe (see AccentTabs).
    position: (() -> Float)? = null,
) {
    val apps = stringResource(R.string.repo_tab_apps)
    AccentTabs(
        labels = listOf(stringResource(R.string.repo_tab_info), if (appCount > 0) "$apps ($appCount)" else apps),
        selectedIndex = selectedIndex,
        onSelect = onSelect,
        modifier = modifier,
        icons = listOf(R.drawable.ic_tv_info, R.drawable.ic_tabler_apps),
        style = style,
        position = position,
    )
}

@Composable
private fun RepoInfoTab(
    repo: Repo,
    translation: DescriptionTranslation,
    appCount: Int,
    onToggle: (Boolean) -> Unit,
    bottomInset: Dp,
) {
    val context = LocalContext.current
    val handler = LocalUriHandler.current
    // The translation while there is one. Parsing the HTML description is expensive; do it once per
    // description instead of on every recomposition.
    val html = (translation as? DescriptionTranslation.Translated)?.description?.let(::Html) ?: repo.description
    val linkStyle = accentLinkStyle()
    val description = remember(html, linkStyle) {
        html.takeIf { it.isNotEmpty() }
            ?.toAnnotatedString(linkStyle = linkStyle, onUrlClick = { runCatching { handler.openUri(it) } })
    }
    // Only while on and synced: a repository never synced has no date, and one turned off lists no apps, its
    // count reading 0.
    val updated = repo.versionInfo?.timestamp?.takeIf { repo.enabled }?.let { formatDate(context, it) }
    SourceInfoTab(
        icon = { modifier ->
            RepoIcon(
                iconUrl = repo.icon?.path,
                fallbackUrl = defaultRepoIcon(repo.address),
                name = repo.name,
                modifier = modifier,
                fallbackRes = defaultRepoIconRes(repo.address),
                version = repo.versionInfo?.timestamp,
            )
        },
        name = repo.name,
        subtitle = remember(repo.address) { Uri.parse(repo.address).host },
        stats = if (updated != null) {
            listOf(
                stringResource(R.string.repo_tab_apps) to appCount.toString(),
                stringResource(R.string.updated) to updated,
            )
        } else {
            emptyList()
        },
        enabled = repo.enabled,
        onToggle = onToggle,
        description = description,
        address = repo.address,
        bottomInset = bottomInset,
    ) {
        SectionHeading(
            title = stringResource(R.string.fingerprint),
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp),
        )
        Text(
            text = formatFingerprint(repo),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            // TV only: a D-pad focus stop so the fingerprint can be reached and read (no-op on touch).
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .tvReadable(),
        )
    }
}

/**
 * A repository's or an account's Info tab, laid out as an app's page: its [icon], [name] and [subtitle]
 * in a hero card with its [stats], label over value, and the switch turning it on ([enabled],
 * [onToggle]); below it, its [description] and its [address], then whatever else it has ([more]).
 */
@Composable
internal fun SourceInfoTab(
    icon: @Composable (Modifier) -> Unit,
    name: String,
    subtitle: String?,
    stats: List<Pair<String, String>>,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    description: AnnotatedString?,
    address: String,
    bottomInset: Dp,
    more: @Composable ColumnScope.() -> Unit = {},
) {
    val handler = LocalUriHandler.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 12.dp, bottom = 16.dp + bottomInset),
    ) {
        HeroCard(
            icon = { icon(Modifier.size(88.dp).clip(RoundedCornerShape(20.dp))) },
            name = name,
            subtitle = subtitle,
            stats = if (stats.isNotEmpty()) {
                { HeroLabelledStatsRow(stats) }
            } else {
                null
            },
            actions = {
                SwitchSettingItem(
                    title = stringResource(R.string.repo_enabled_title),
                    description = stringResource(
                        if (enabled) R.string.repo_enabled_desc_on else R.string.repo_enabled_desc_off,
                    ),
                    checked = enabled,
                    onCheckedChange = onToggle,
                )
            },
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        if (description != null) {
            SectionHeading(
                title = stringResource(R.string.description),
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp),
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                // TV only: a D-pad focus stop so the description can be reached and read (no-op on
                // touch).
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .tvReadable(),
            )
        }
        SectionHeading(
            title = stringResource(R.string.links),
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 4.dp),
        )
        LinkRow(R.drawable.ic_public, stringResource(R.string.address), address) {
            runCatching { handler.openUri(address) }
        }
        more()
    }
}

/**
 * The repository's own apps as the usual catalogue tile grid, so it reads exactly like every other
 * app list in Omnify.
 *
 * The empty states are deliberately precise, so an enabled repo is never wrongly labelled "not
 * synced": only a genuinely *disabled* repo shows the enable prompt. An enabled repo with no apps yet
 * shows a spinner while a sync runs, or a neutral "no apps" message once it has settled (some repos
 * legitimately serve nothing this device can install).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RepoAppsTab(
    repo: Repo,
    apps: List<AppMinimal>,
    installedPackages: Set<String>,
    notInstalledCount: Int,
    isInstallingAll: Boolean,
    isSyncing: Boolean,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onAppClick: (String) -> Unit,
    onEnableRepo: () -> Unit,
    onInstallAll: () -> Unit,
    bottomInset: Dp,
) {
    // Genuinely off: offer to enable it. This is the ONLY case that claims "not enabled".
    if (!repo.enabled) {
        UnsyncedRepoState(
            onEnableClick = onEnableRepo,
            address = repo.address,
            modifier = Modifier.fillMaxSize(),
        )
        return
    }
    // Pulling down syncs this repository again, mostly for a private one whose new builds should show
    // without waiting for the periodic sync. With no apps on screen yet, the sync's own spinner below
    // already says it, so the pull indicator stays out of the way.
    PullToRefreshBox(
        isRefreshing = isRefreshing && apps.isNotEmpty(),
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        RepoAppsContent(
            apps = apps,
            installedPackages = installedPackages,
            notInstalledCount = notInstalledCount,
            isInstallingAll = isInstallingAll,
            isSyncing = isSyncing,
            onAppClick = onAppClick,
            onInstallAll = onInstallAll,
            bottomInset = bottomInset,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RepoAppsContent(
    apps: List<AppMinimal>,
    installedPackages: Set<String>,
    notInstalledCount: Int,
    isInstallingAll: Boolean,
    isSyncing: Boolean,
    onAppClick: (String) -> Unit,
    onInstallAll: () -> Unit,
    bottomInset: Dp,
) {
    val isTelevision = LocalIsTelevision.current
    when {
        // Enabled but nothing to show yet while a sync is in flight: a spinner, not a "no apps" claim.
        apps.isEmpty() && isSyncing -> {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                SpinnerOrDots { CircularWavyProgressIndicator(it) }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.syncing),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Enabled, sync settled, still nothing: the repo simply serves no apps for this device. Scrollable
        // so it can still be pulled down, a private repository's first build being exactly what one
        // waits for here.
        apps.isEmpty() -> {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .fillMaxWidth()
                        .height(maxHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.no_applications_available),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        else -> {
            val gridState = rememberLazyGridState()
            val buildStage = rememberBuildStage(gridState)
            LazyVerticalGrid(
                state = gridState,
                columns = GridCells.Adaptive(minSize = if (isTelevision) 150.dp else 100.dp),
                // On TV, inset from the screen edges (overscan safe area) so a focused tile's scaled-up
                // highlight near an edge isn't clipped — same inset the main app list uses.
                contentPadding = (if (isTelevision) 12.dp + TvOverscan else 12.dp).let { edge ->
                    PaddingValues(start = edge, top = edge, end = edge, bottom = edge + bottomInset)
                },
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                // One tap to download and install every app of this repo not already installed,
                // instead of opening each app. Shown only when there's at least one to fetch.
                if (notInstalledCount > 0) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "install-all") {
                        InstallAllButton(
                            count = notInstalledCount,
                            isInstalling = isInstallingAll,
                            onClick = onInstallAll,
                        )
                    }
                }
                items(apps.take(buildStage), key = { it.appId }) { app ->
                    CatalogAppTile(
                        app = app,
                        isInstalled = app.packageName.name in installedPackages,
                        onClick = { onAppClick(app.packageName.name) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun InstallAllButton(
    count: Int,
    isInstalling: Boolean,
    onClick: () -> Unit,
) {
    // Asked first: a repository can hold thousands of apps (F-Droid's), one stray tap or OK away.
    var confirming by rememberSaveable { mutableStateOf(false) }
    if (confirming) {
        AccentAlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text(stringResource(R.string.install_all_confirm_title)) },
            text = { Text(pluralStringResource(R.plurals.install_all_confirm_DESC, count, count)) },
            confirmButton = {
                Button(
                    onClick = {
                        confirming = false
                        onClick()
                    },
                ) {
                    Text(stringResource(R.string.install))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirming = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
    val content: @Composable RowScope.() -> Unit = {
        if (isInstalling) {
            SpinnerOrDots(Modifier.size(20.dp), LocalContentColor.current) { CircularWavyProgressIndicator(it) }
        } else {
            Icon(imageVector = Icons.Filled.Download, contentDescription = null)
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = if (isInstalling) {
                stringResource(R.string.installing_all)
            } else {
                stringResource(R.string.install_all_FORMAT, count)
            },
        )
    }
    if (LocalIsTelevision.current) {
        // TV: content-sized and centred, and it lifts/scales on focus (no accent outline) — the same
        // treatment as the app-detail action buttons.
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            FilledTonalButton(
                onClick = { confirming = true },
                enabled = !isInstalling,
                modifier = Modifier.height(60.dp).widthIn(min = 340.dp).tvFocusScale(1.10f),
                content = content,
            )
        }
    } else {
        FilledTonalButton(
            onClick = { confirming = true },
            enabled = !isInstalling,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
            content = content,
        )
    }
}

@Composable
internal fun DeleteRepositoryDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AccentAlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                painter = painterResource(R.drawable.ic_delete),
                contentDescription = null,
                modifier = Modifier
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                        shape = CircleShape,
                    )
                    .padding(12.dp),
            )
        },
        title = { Text(stringResource(R.string.delete_repository)) },
        text = { Text(stringResource(R.string.delete_repository_confirm)) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.errorButtonColors(),
            ) {
                Text(stringResource(R.string.delete))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@Composable
internal fun formatFingerprint(repo: Repo): AnnotatedString {
    return repo.fingerprint?.let { fingerprint ->
        buildAnnotatedString {
            withStyle(SpanStyle(fontFamily = FontFamily.Monospace)) {
                append(
                    fingerprint.value.windowed(2, 2, false)
                        .take(32).joinToString(separator = " ") { it.uppercase(Locale.US) },
                )
            }
        }
    } ?: buildAnnotatedString {
        withStyle(SpanStyle(color = MaterialTheme.colorScheme.error)) {
            append(stringResource(R.string.repository_unsigned_DESC))
        }
    }
}
