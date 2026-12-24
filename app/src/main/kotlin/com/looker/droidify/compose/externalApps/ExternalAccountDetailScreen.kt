package com.looker.droidify.compose.externalApps

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.looker.droidify.R
import com.looker.droidify.compose.components.rememberBuildStage
import com.looker.droidify.compose.components.SpinnerOrDots
import com.looker.droidify.compose.repoDetail.InfoAndAppsTabs
import com.looker.droidify.compose.repoDetail.SourceInfoTab
import com.looker.droidify.compose.components.BackButton
import com.looker.droidify.compose.components.DescriptionTranslation
import com.looker.droidify.compose.components.TranslateAction
import com.looker.droidify.compose.components.TabPager
import com.looker.droidify.compose.components.rememberTabPages
import com.looker.droidify.compose.components.htmlPlainText
import com.looker.droidify.compose.components.FloatingAppCardsBackground
import com.looker.droidify.compose.components.forFloatingBackground
import com.looker.droidify.compose.components.TvOverscan
import com.looker.droidify.compose.components.rememberCollapsibleHeader
import com.looker.droidify.compose.components.tvDpadDownTo
import com.looker.droidify.compose.components.aroundScroll
import com.looker.droidify.compose.repoList.OmnifyLogoIcon
import com.looker.droidify.compose.repoList.RepoIcon
import com.looker.droidify.compose.theme.AccentBarHeight
import com.looker.droidify.compose.theme.LocalIsTelevision
import com.looker.droidify.compose.theme.accentTopAppBarColors
import com.looker.droidify.external.ExternalAccount
import com.looker.droidify.external.ExternalApp

/**
 * Detail screen for a whole-account external source, mirroring the F-Droid [RepoDetailScreen]: an Info
 * tab (avatar, name, link, enable toggle) and an Apps tab that lists every app discovered from the
 * account as the usual tile grid. Single-repo sources don't get this screen (they map to exactly one
 * app, so tapping them opens that app directly) — the app list is only useful for an account.
 *
 * Reuses the shared [ExternalAppsViewModel]: the account and its apps are read from the same singleton
 * repository the sources list and the External tab use, so everything stays in sync.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExternalAccountDetailScreen(
    accountKey: String,
    viewModel: ExternalAppsViewModel,
    onBackClick: () -> Unit,
    onAppClick: (String) -> Unit,
) {
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val hiddenApps by viewModel.hidden.collectAsStateWithLifecycle()
    val homeTabsStyle by viewModel.homeTabsStyle.collectAsStateWithLifecycle()
    val pageSwiping by viewModel.pageSwiping.collectAsStateWithLifecycle()
    val translationEnabled by viewModel.translationEnabled.collectAsStateWithLifecycle()
    val descriptionTranslation by viewModel.accountDescriptionTranslation.collectAsStateWithLifecycle()
    val installedKeys by viewModel.installedKeys.collectAsStateWithLifecycle()

    // Keep release tags / install state current on entry, exactly like the app detail screen.
    LaunchedEffect(Unit) {
        viewModel.refresh()
        viewModel.refreshInstalled()
    }

    val account = accounts.firstOrNull { it.key == accountKey }
    val description = account?.description.orEmpty()
    LaunchedEffect(accountKey, description) { viewModel.openAccountDescription(accountKey, description) }
    val accountApps = remember(apps, accountKey, hiddenApps) {
        apps.filter { it.accountKey == accountKey && it.key !in hiddenApps }
            .sortedBy { it.label.trim().lowercase() }
    }
    // Saved, so that coming back from an app opened from the Apps tab lands on that tab again.
    var selectedTab by rememberSaveable { mutableStateOf(AccountDetailTab.INFO) }
    // The tabs' pages, swiped as the home's are or faded through to a tab picked (see TabPages).
    val tabPages = rememberTabPages(selectedTab.ordinal, AccountDetailTab.entries.size) { page ->
        selectedTab = AccountDetailTab.entries[page]
    }
    val isTelevision = LocalIsTelevision.current

    // TV / D-pad: drop focus from the header (top bar or tab row) into the content below.
    val contentFocusRequester = remember { FocusRequester() }
    val header = rememberCollapsibleHeader(endsWithTabs = true)
    // A tab too short to scroll would otherwise leave a hidden header no way back.
    header.RevealOnChange(selectedTab)

    Scaffold(
        modifier = header.scaffoldModifier,
        topBar = {
            Column(
                modifier = header.headerModifier
                    .tvDpadDownTo(contentFocusRequester, debugLabel = "account-topappbar"),
            ) {
                TopAppBar(
                    colors = accentTopAppBarColors(),
                    expandedHeight = AccentBarHeight,
                    title = {
                        Text(
                            text = account?.label.orEmpty(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    navigationIcon = { BackButton(onBackClick) },
                    actions = {
                        // On the Info tab, where the description is, once there is one and an engine is set.
                        if (translationEnabled && description.isNotEmpty() && selectedTab == AccountDetailTab.INFO) {
                            TranslateAction(
                                translation = descriptionTranslation,
                                onTranslate = { viewModel.translateAccountDescription(description) },
                                onShowOriginal = viewModel::showOriginalAccountDescription,
                            )
                        }
                    },
                )
                if (account != null) {
                    InfoAndAppsTabs(
                        selectedIndex = selectedTab.ordinal,
                        appCount = accountApps.size,
                        style = homeTabsStyle,
                        onSelect = { selectedTab = AccountDetailTab.entries[it] },
                        position = { tabPages.position },
                    )
                }
            }
        },
    ) { paddingValues ->
        FloatingAppCardsBackground(Modifier.padding(paddingValues.forFloatingBackground()))
        val currentAccount = account
        when {
            currentAccount == null -> {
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
                    TabPager(
                        pages = tabPages,
                        swipeable = pageSwiping && !isTelevision,
                        key = { AccountDetailTab.entries[it] },
                    ) { page ->
                        when (AccountDetailTab.entries[page]) {
                            AccountDetailTab.INFO -> AccountInfoTab(
                                account = currentAccount,
                                translation = descriptionTranslation,
                                appCount = accountApps.size,
                                onToggle = { enabled ->
                                    viewModel.setAccountEnabled(currentAccount, enabled)
                                },
                                bottomInset = bottomInset,
                            )

                            AccountDetailTab.APPS -> AccountAppsTab(
                                account = currentAccount,
                                apps = accountApps,
                                installedKeys = installedKeys,
                                onAppClick = onAppClick,
                                bottomInset = bottomInset,
                            )
                        }
                    }
                }
            }
        }
    }
}

private enum class AccountDetailTab { INFO, APPS }

@Composable
private fun AccountInfoTab(
    account: ExternalAccount,
    translation: DescriptionTranslation,
    appCount: Int,
    onToggle: (Boolean) -> Unit,
    bottomInset: Dp,
) {
    SourceInfoTab(
        icon = { modifier ->
            // The built-in Omnify account is branded with Omnify's logo; every other account uses its
            // avatar (GitHub) or the letter monogram.
            if (account.key == ExternalAccount.OMNIFY_KEY) {
                OmnifyLogoIcon(modifier = modifier)
            } else {
                RepoIcon(iconUrl = account.iconUrl, fallbackUrl = null, name = account.label, modifier = modifier)
            }
        },
        name = account.label,
        subtitle = account.sourceLabel,
        // Only while on: an account turned off lists no apps, its count reading 0.
        stats = if (account.enabled) {
            listOf(stringResource(R.string.repo_tab_apps) to appCount.toString())
        } else {
            emptyList()
        },
        enabled = account.enabled,
        onToggle = onToggle,
        // The translation while there is one: a translation comes back as HTML, the original is plain.
        description = remember(translation, account.description) {
            ((translation as? DescriptionTranslation.Translated)?.description?.let(::htmlPlainText) ?: account.description)
                .takeIf { it.isNotEmpty() }?.let(::AnnotatedString)
        },
        address = account.webUrl,
        bottomInset = bottomInset,
    )
}

/**
 * The account's discovered apps as the usual tile grid (same [ExternalAppTile] as the External tab), so
 * it reads exactly like every other app list. The empty states mirror the F-Droid repo apps tab: a
 * spinner while a freshly-enabled account is still being scanned, otherwise a neutral "no apps" message.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AccountAppsTab(
    account: ExternalAccount,
    apps: List<ExternalApp>,
    installedKeys: Set<String>,
    onAppClick: (String) -> Unit,
    bottomInset: Dp,
) {
    val isTelevision = LocalIsTelevision.current
    when {
        // Enabled but not scanned yet (e.g. the opt-in Omnify account the moment it's turned on): show a
        // spinner rather than a misleading "no apps".
        apps.isEmpty() && account.enabled && account.lastScan == 0L -> {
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

        apps.isEmpty() -> {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.no_applications_available),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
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
                items(apps.take(buildStage), key = { it.key }) { app ->
                    ExternalAppTile(
                        app = app,
                        isInstalled = app.key in installedKeys,
                        onClick = { onAppClick(app.key) },
                    )
                }
            }
        }
    }
}
