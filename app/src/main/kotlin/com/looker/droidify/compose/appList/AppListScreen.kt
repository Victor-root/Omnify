package com.looker.droidify.compose.appList

import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults.IconButtonWidthOption.Companion.Narrow
import androidx.compose.material3.IconButtonDefaults.smallContainerSize
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.looker.droidify.BuildConfig
import com.looker.droidify.R
import com.looker.droidify.compose.components.AccentPillFace
import com.looker.droidify.compose.components.AccentPillLabel
import com.looker.droidify.compose.components.AccentPillTab
import com.looker.droidify.compose.components.AccentPillTabRow
import com.looker.droidify.compose.components.SyncPercent
import com.looker.droidify.compose.components.accentFill
import com.looker.droidify.compose.components.rememberTvTyping
import com.looker.droidify.compose.components.shrinkToFit
import com.looker.droidify.compose.components.tvTypeOnOk
import com.looker.droidify.compose.components.Departing
import com.looker.droidify.compose.components.EMPTY_STATE_EXIT_MS
import com.looker.droidify.compose.components.rememberDepartures
import com.looker.droidify.compose.components.rememberEmptyStateExit
import com.looker.droidify.compose.components.updateDeparture
import com.looker.droidify.compose.theme.EmphasizedAccelerate
import com.looker.droidify.compose.theme.EmphasizedDecelerate
import com.looker.droidify.compose.theme.LocalAccentBarColor
import com.looker.droidify.compose.trailUpdatesNav
import com.looker.droidify.compose.externalApps.ExternalAppTile
import com.looker.droidify.compose.externalApps.ExternalAppsViewModel
import com.looker.droidify.compose.externalApps.WebViewWarmUp
import com.looker.droidify.compose.settings.components.ActionSettingItem
import com.looker.droidify.compose.settings.components.InfoBanner
import com.looker.droidify.compose.settings.components.WarningBanner
import com.looker.droidify.data.model.CatalogCategory
import com.looker.droidify.data.model.AppMinimal
import com.looker.droidify.compose.components.AccentTabRow
import com.looker.droidify.compose.components.CatalogOfflineState
import com.looker.droidify.compose.components.DiagnosticLogDialog
import com.looker.droidify.compose.components.NoSourcesState
import com.looker.droidify.compose.components.rememberCollapsibleHeader
import com.looker.droidify.compose.components.FloatingAppCardsBackground
import com.looker.droidify.compose.components.forFloatingBackground
import com.looker.droidify.compose.components.ScrollToTopFab
import com.looker.droidify.compose.components.TvOverscan
import com.looker.droidify.compose.components.tvDpadDownTo
import com.looker.droidify.compose.components.tvFocusOutline
import com.looker.droidify.compose.components.tvFocusScale
import com.looker.droidify.compose.deviceApp.DeviceAppsHeading
import com.looker.droidify.compose.theme.AccentBarHeight
import com.looker.droidify.compose.theme.LocalIsTelevision
import com.looker.droidify.compose.theme.LocalOnAccentBarColor
import com.looker.droidify.compose.theme.accentTopAppBarColors
import com.looker.droidify.datastore.model.HomeTabsStyle
import com.looker.droidify.external.ExternalApp
import com.looker.droidify.external.shownOnExternalTab
import com.looker.droidify.compose.welcome.backgroundActivityHint
import com.looker.droidify.utility.common.hasOwnBackgroundControls
import com.looker.droidify.utility.common.isIgnoreBatteryEnabled
import com.looker.droidify.utility.common.openBackgroundActivitySettings
import com.looker.droidify.work.BatchUpdateProgress
import kotlin.math.abs
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.drop

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppListScreen(
    viewModel: AppListViewModel,
    onAppClick: (String) -> Unit,
    onExternalAppClick: (String) -> Unit,
    onDeviceAppClick: (String) -> Unit,
    onNavigateToRepos: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToExploreCarousels: () -> Unit,
    onFixGithubToken: () -> Unit,
) {
    // Each tab's own catalogue list: the pages sit side by side, so the neighbour a swipe reveals
    // already has its apps rather than the selected tab's.
    val availableApps by viewModel.appsState.collectAsStateWithLifecycle()
    val updatableCatalogueApps by viewModel.updatableApps.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val syncFraction by viewModel.syncFraction.collectAsStateWithLifecycle()
    val isSyncScheduled by viewModel.isSyncScheduled.collectAsStateWithLifecycle()
    val isOffline by viewModel.isOffline.collectAsStateWithLifecycle()
    val backgroundChecksStalled by viewModel.backgroundChecksStalled.collectAsStateWithLifecycle()
    val backgroundActivityMissing by viewModel.backgroundActivityMissing.collectAsStateWithLifecycle()
    val lastUpdateCheck by viewModel.lastUpdateCheck.collectAsStateWithLifecycle()
    val updateCheckInterval by viewModel.updateCheckInterval.collectAsStateWithLifecycle()
    val installedCatalogueApps by viewModel.installedApps.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshBackgroundChecks() }
    val catalogEmpty by viewModel.catalogEmpty.collectAsStateWithLifecycle()
    val noRepositoryEnabled by viewModel.noRepositoryEnabled.collectAsStateWithLifecycle()
    val updatesLoaded by viewModel.updatesLoaded.collectAsStateWithLifecycle()
    // From the same answer as the catalogue half and the notification: see AppListViewModel.updates.
    val externalUpdates by viewModel.externalUpdates.collectAsStateWithLifecycle()
    val newApps by viewModel.newApps.collectAsStateWithLifecycle()
    val recentlyUpdatedApps by viewModel.recentlyUpdatedApps.collectAsStateWithLifecycle()
    val mostDownloadedApps by viewModel.mostDownloadedApps.collectAsStateWithLifecycle()
    val shizukuApps by viewModel.shizukuApps.collectAsStateWithLifecycle()
    val rootApps by viewModel.rootApps.collectAsStateWithLifecycle()
    val tvApps by viewModel.tvApps.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val recommendedByVictorApps by viewModel.recommendedByVictorApps.collectAsStateWithLifecycle()
    val favouriteApps by viewModel.favouriteApps.collectAsStateWithLifecycle()
    val favouritedAt by viewModel.favouritedAt.collectAsStateWithLifecycle()
    val favouriteInstallDates by viewModel.favouriteInstallDates.collectAsStateWithLifecycle()
    val favouritesSortOrder by viewModel.favouritesSortOrder.collectAsStateWithLifecycle()
    val exploreCarousels by viewModel.exploreCarousels.collectAsStateWithLifecycle()
    val categoryCarousels by viewModel.categoryCarousels.collectAsStateWithLifecycle()
    val showDiagnosticsButton by viewModel.showDiagnosticsButton.collectAsStateWithLifecycle()
    val tvOnly by viewModel.tvOnly.collectAsStateWithLifecycle()
    val expandedSections by viewModel.expandedSections.collectAsStateWithLifecycle()
    val expandedSectionApps by viewModel.expandedSectionApps.collectAsStateWithLifecycle()
    val openedSection by viewModel.openedSection.collectAsStateWithLifecycle()
    val openedSectionApps by viewModel.openedSectionApps.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val updatesCount by viewModel.updatesCount.collectAsStateWithLifecycle()
    val isUpdatingAll by viewModel.isUpdatingAll.collectAsStateWithLifecycle()
    val updatingPackages by viewModel.updatingPackages.collectAsStateWithLifecycle()
    val batchUpdate by viewModel.batchUpdate.collectAsStateWithLifecycle()
    val installingPackages by viewModel.installingPackages.collectAsStateWithLifecycle()
    val installedVersionNames by viewModel.installedVersionNames.collectAsStateWithLifecycle()
    val externallyInstalled by viewModel.externallyInstalledPackages.collectAsStateWithLifecycle()
    val homeScreenSwiping by viewModel.homeScreenSwiping.collectAsStateWithLifecycle()
    val homeTabsStyle by viewModel.homeTabsStyle.collectAsStateWithLifecycle()
    val activeSearch by viewModel.activeSearch.collectAsStateWithLifecycle()
    // One grid per tab, each keeping its own scroll position across swipes.
    val exploreGridState = rememberLazyGridState()
    val installedGridState = rememberLazyGridState()
    val updatesGridState = rememberLazyGridState()
    val externalGridState = rememberLazyGridState()
    val gridStateOf: (AppTab) -> LazyGridState = { tab ->
        when (tab) {
            AppTab.AVAILABLE -> exploreGridState
            AppTab.INSTALLED -> installedGridState
            AppTab.UPDATES -> updatesGridState
            AppTab.EXTERNAL -> externalGridState
        }
    }
    // The whole header (toolbar + tabs + banner) collapses on scroll. A carousel's
    // "see all" page has no tabs under its title bar. A tab with nothing to scroll (everything up to
    // date, for one) keeps it in place rather than sliding it away under the finger.
    val header = rememberCollapsibleHeader(endsWithTabs = openedSection == null) {
        gridStateOf(selectedTab).run { canScrollForward || canScrollBackward }
    }
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    // The Explore tab shows the Discover home (3 curated carousels + the categories list) by default;
    // once the user is searching or has opened a category, it shows a flat list of apps instead. Derived
    // so a keystroke only recomposes the screen when this flips, not on every character.
    val isSearching = remember(viewModel.searchQuery) {
        derivedStateOf { viewModel.searchQuery.text.isNotBlank() }
    }.value
    // A curated carousel's "see all" opens it as its own page (a flat list of the whole section);
    // null means we're on the Discover home. Categories, by contrast, expand inline in the accordion.
    val sectionView = openedSection != null
    // Collapse the in-header search on system back (folds it back into the magnifier).
    BackHandler(enabled = searchExpanded) {
        searchExpanded = false
        viewModel.searchQuery.clearText()
    }
    // System back leaves a carousel "see all" page and returns to the Discover home.
    BackHandler(enabled = sectionView && !searchExpanded) {
        viewModel.closeSection()
    }
    // Same for the TV-only filter (Android TV only — the toggle itself is never reachable off TV, so
    // tvOnly is always false there and this is a no-op).
    BackHandler(enabled = tvOnly && !searchExpanded && !sectionView) {
        viewModel.toggleTvOnly()
    }
    // Entering or leaving a section page swaps the whole list, so start it at the top. Compare against
    // the last section we handled (saveable) rather than firing on every composition: returning from an
    // app detail re-enters composition with the same section, and we must not snap the restored scroll
    // position back to the top then.
    var lastHandledSection by rememberSaveable { mutableStateOf(openedSection) }
    LaunchedEffect(openedSection) {
        if (openedSection != lastHandledSection) {
            lastHandledSection = openedSection
            exploreGridState.scrollToItem(0)
            header.reveal()
        }
    }
    // Switching tab or opening search must reveal the collapsed header again — otherwise a short
    // tab (e.g. a near-empty Installed list) could leave it stuck hidden with no room to scroll up.
    header.RevealOnChange(selectedTab, searchExpanded)
    // An intent asking for a particular tab (the "updates available" notification), read once and
    // cleared. Goes through selectTab exactly as tapping that tab does, so it lands in the same state.
    val requestedTab by PendingAppListTab.pending.collectAsStateWithLifecycle()
    LaunchedEffect(requestedTab) {
        trailUpdatesNav { "AppListScreen composed, requestedTab=$requestedTab" }
        val tab = requestedTab ?: return@LaunchedEffect
        viewModel.selectTab(tab)
        PendingAppListTab.clear()
    }

    // The tabs are pages side by side. A swipe moves them with the finger (when page swiping is on), and
    // the page it settles on becomes the selected tab. A tab picked any other way (its title, a
    // notification) fades through instead, as the system apps do: the pages fade out, the picked one
    // is put in place at once and fades in, while the tab pill glides over to it. A whole screen width
    // slid in a fraction of a second jumps visibly between frames, where a finger's drag does not.
    val pagerState = rememberPagerState(initialPage = selectedTab.ordinal) { AppTab.entries.size }
    val pagesAlpha = remember { Animatable(1f) }
    // Where the tab pill stands while the pages fade through, the pager's own position jumping.
    val pillPosition = remember { Animatable(selectedTab.ordinal.toFloat()) }
    var pillGliding by remember { mutableStateOf(false) }
    // Set while the pages go to a tab picked some other way, so that the page they settle on is not
    // taken for a choice of the user's.
    val steering = remember { mutableStateOf(false) }
    LaunchedEffect(pagerState) {
        // The first page read is the one the pager started on, nobody's choice: taken for one, it put
        // the home back on Explore over the Updates tab the notification had just asked for.
        snapshotFlow { pagerState.settledPage }.drop(1).collect { page ->
            if (!steering.value) viewModel.selectTab(AppTab.entries[page])
        }
    }
    LaunchedEffect(selectedTab) {
        val target = selectedTab.ordinal
        if (pagerState.currentPage != target) {
            steering.value = true
            try {
                pillPosition.snapTo(pagerState.currentPage + pagerState.currentPageOffsetFraction)
                pillGliding = true
                launch {
                    try {
                        pillPosition.animateTo(target.toFloat(), tween(TAB_PILL_MS, easing = EmphasizedDecelerate))
                    } finally {
                        pillGliding = false
                    }
                }
                pagesAlpha.animateTo(0f, tween(TAB_FADE_OUT_MS, easing = EmphasizedAccelerate))
                pagerState.scrollToPage(target)
            } finally {
                steering.value = false
            }
        }
        // Also brings the pages back from a fade cut short by a tab picked again before it ended.
        pagesAlpha.animateTo(1f, tween(TAB_FADE_IN_MS, easing = EmphasizedDecelerate))
    }

    // Cold/warm start: the Discover carousels are fed by independent flows that emit in a race, and
    // LazyGrid anchors on its first visible item — so a carousel that finishes loading *above* the
    // current anchor (e.g. "New apps" arriving after "Most downloaded") shoves the top off-screen and
    // the Explore tab opens already scrolled down. Pin it to the top while the sections stream in,
    // and stop the moment the user actually scrolls (a real drag/fling sets isScrollInProgress; the
    // programmatic scrollToItem below does not, so this never fights the user).
    // Saveable so it survives navigating to an app and back: otherwise it reset to false on return and
    // this effect re-fired, snapping the restored scroll position back to the top.
    var userScrolled by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(exploreGridState) {
        snapshotFlow { exploreGridState.isScrollInProgress }
            .collect { scrolling -> if (scrolling) userScrolled = true }
    }
    LaunchedEffect(
        favouriteApps.size,
        newApps.size,
        recentlyUpdatedApps.size,
        mostDownloadedApps.size,
        categories.size,
    ) {
        if (selectedTab == AppTab.AVAILABLE && !isSearching && !sectionView && !userScrolled) {
            exploreGridState.scrollToItem(0)
        }
    }

    // The External tab is backed by its own ViewModel (Obtainium-style sources: GitHub/GitLab/
    // Codeberg). It shows the same 2-column card grid as the F-Droid tabs; tapping a card opens the
    // external detail screen, where the install lifecycle lives — exactly like the other tabs.
    val externalViewModel: ExternalAppsViewModel = hiltViewModel()
    val externalApps by externalViewModel.apps.collectAsStateWithLifecycle()
    val externalInstallStates by externalViewModel.installStates.collectAsStateWithLifecycle()
    val updating = remember(updatingPackages, batchUpdate, installingPackages, externalInstallStates) {
        UpdatingApps(updatingPackages, batchUpdate, installingPackages, externalInstallStates)
    }
    val hiddenExternalApps by externalViewModel.hidden.collectAsStateWithLifecycle()
    val recentlyUpdatedExternalApps by externalViewModel.recentlyUpdatedApps.collectAsStateWithLifecycle()
    val favouriteExternalApps by externalViewModel.favouriteApps.collectAsStateWithLifecycle()
    val favouriteExternalInstallDates by externalViewModel.favouriteInstallDates.collectAsStateWithLifecycle()
    val externalInstalledKeys by externalViewModel.installedKeys.collectAsStateWithLifecycle()
    val installedExternalApps by externalViewModel.installedApps.collectAsStateWithLifecycle()
    val showDeviceApps by viewModel.showDeviceApps.collectAsStateWithLifecycle()
    val showSystemApps by viewModel.showSystemApps.collectAsStateWithLifecycle()
    val deviceApps by viewModel.deviceApps.collectAsStateWithLifecycle()
    val githubTokenInvalid by externalViewModel.githubTokenInvalid.collectAsStateWithLifecycle()
    val hasGithubToken by externalViewModel.hasGithubToken.collectAsStateWithLifecycle()
    val githubRateLimitRemaining by externalViewModel.githubRateLimitRemaining.collectAsStateWithLifecycle()
    // Kept apart from isSyncing rather than folded into it: that one drives the catalogue's own
    // first-load state (catalogLoading below), which is about the repository index specifically and
    // would misread an external refresh as the catalogue still being empty. Only the thin progress
    // line, which stands for "a refresh is running", takes both.
    val isRefreshingExternal by externalViewModel.isRefreshing.collectAsStateWithLifecycle()
    // External-repo updates surface in the Updates tab too (no difference from F-Droid repos), so we
    // refresh release tags on screen entry — not only when the External tab is open.
    LaunchedEffect(Unit) {
        externalViewModel.refresh()
        externalViewModel.refreshInstalled()
    }
    // What the header's sync button and the Updates tab's "Check now" both do: both halves of the
    // catalogue, since neither says which it means and an external source's update lands in the Updates
    // tab like a repository's. Forced, so pressing it inside the external refresh's throttle window
    // still does something: see ExternalAppsViewModel.refresh.
    val syncEverything = remember(viewModel, externalViewModel) {
        {
            viewModel.sync()
            externalViewModel.refresh(force = true)
        }
    }
    // Replace stored repo names with the real installed app names (e.g. "GlassKeep"). Keyed on the
    // count so it runs once apps load and converges (label-only changes don't change the count).
    LaunchedEffect(externalApps.size) {
        externalViewModel.reconcileInstalledLabels()
    }
    // Disabled sources are hidden from the catalogue and updates, exactly like a disabled F-Droid repo.
    // Apps the user hid individually are excluded here too, so every list derived below (the grid, the
    // TV row, the Updates tab) never has to check hiddenExternalApps itself.
    val enabledExternalApps = remember(externalApps, hiddenExternalApps) {
        externalApps.shownOnExternalTab(hiddenExternalApps)
    }
    // External sources whose repo manifest declares Android TV support — shown in the "Made for TV" row
    // alongside the F-Droid TV apps (TV only).
    val tvExternalApps = remember(enabledExternalApps) {
        enabledExternalApps.filter { it.supportsTelevision }
    }
    // The External tab's own grid: narrowed to tvExternalApps while the header's TV-only toggle is on,
    // reusing the exact same list the "Made for TV" carousel/section already computes above instead of
    // filtering twice.
    val gridExternalApps = if (tvOnly) tvExternalApps else enabledExternalApps
    // The external sources live outside the database the search runs in, so the same search is applied
    // to them here: on the Explore tab's results, the External tab and the Updates tab alike, the way
    // their catalogue halves already are. They were left out entirely, so an app followed from GitHub
    // could not be found by name.
    val searchedExternalApps = remember(gridExternalApps, activeSearch) {
        gridExternalApps.filter { it.matchesSearch(activeSearch) }
    }
    val searchedExternalUpdates = remember(externalUpdates, activeSearch) {
        externalUpdates.filter { it.matchesSearch(activeSearch) }
    }
    // The Updates tab's two halves as its grid shows them: an app whose update is done shrinks away
    // in its place before the others close the gap (see rememberDepartures).
    val appTiles = rememberDepartures(updatableCatalogueApps, key = { it.appId }, enabled = true)
    val externalUpdateTiles = rememberDepartures(searchedExternalUpdates, key = { it.key }, enabled = true)
    // Whether the Updates tab has listed something since its up-to-date state last showed, so that state
    // makes an entrance when the last update has just left (see UpToDateState's animateIn), and simply
    // stands there when the tab is merely opened with nothing to update.
    val hasUpdateTiles = appTiles.isNotEmpty() || externalUpdateTiles.isNotEmpty()
    val upToDateEntrance = rememberUpToDateEntrance(hasUpdateTiles)
    // When "Everything is up to date" (or the spinner) began fading out for the first tiles, which wait
    // for it to be gone.
    val updatesEmptyStateExit = rememberEmptyStateExit(hasUpdateTiles)
    // The Installed tab's catalogue half, as tiles that never leave.
    val installedTiles = remember(installedCatalogueApps) {
        installedCatalogueApps.map { Departing(it, leaving = false) }
    }
    // The Installed tab's external half. A package the catalogue half already lists stays its tile
    // alone, which opens the source's page when the source is what installed it (openInstalledApp).
    val followedApps = remember(installedCatalogueApps, installedExternalApps) {
        followedApps(installedCatalogueApps, installedExternalApps)
    }
    // The room the grid leaves for its content, which the up-to-date state fits itself in.
    val gridContentHeight by remember(updatesGridState) {
        derivedStateOf {
            updatesGridState.layoutInfo.run { viewportSize.height - beforeContentPadding - afterContentPadding }
        }
    }
    val searchedInstalledExternal = remember(installedExternalApps, installedCatalogueApps, activeSearch) {
        val listed = installedCatalogueApps.mapTo(HashSet()) { it.packageName.name }
        installedExternalApps.filter { it.packageName !in listed && it.matchesSearch(activeSearch) }
    }
    // The favourites full page's own order, independent of the carousel above it: catalogue and
    // external favourites merged into one list and sorted by whatever favouritesSortOrder currently
    // is. Just a re-sort of data already resolved elsewhere (including the PackageManager lookups
    // behind favouriteInstallDates/favouriteExternalInstallDates), so a plain remember is enough:
    // nothing here needs its own background dispatch.
    val sortedFavourites = remember(
        favouriteApps,
        favouriteExternalApps,
        favouritesSortOrder,
        favouritedAt,
        favouriteInstallDates,
        favouriteExternalInstallDates,
    ) {
        val combined: List<FavouriteApp> = favouriteApps.map { FavouriteApp.Catalogue(it) } +
            favouriteExternalApps.map { FavouriteApp.External(it) }
        when (favouritesSortOrder) {
            FavouritesSortOrder.NAME -> combined.sortedBy { it.name.lowercase() }
            FavouritesSortOrder.FAVOURITED_AT -> combined.sortedByDescending { favouritedAt[it.key] ?: 0L }
            FavouritesSortOrder.INSTALLED_AT -> {
                val installDates = favouriteInstallDates + favouriteExternalInstallDates
                // Never installed sinks to the end rather than floating to the top as if it were the
                // most recent install, since it categorically isn't one at all.
                combined.sortedByDescending { installDates[it.key] ?: Long.MIN_VALUE }
            }
        }
    }

    // Android TV / D-pad: Material3's TabRow doesn't release focus downward on its own, so pressing
    // "down" on a tab leaves the user stuck in the header. This requester points at the content grid;
    // a key handler on the header moves focus into it. No effect with touch (no D-pad key events).
    val contentFocusRequester = remember { FocusRequester() }
    val isTelevision = LocalIsTelevision.current
    // Android TV: some remotes (e.g. the Nvidia Shield's) have a distinct "menu" key, the same one the
    // system launcher uses to open quick settings from the home screen — mirrored here on Omnify's own
    // main screen to open its own overflow menu (Favourites/Repositories/Settings), regardless of which
    // tile currently has focus. Hoisted up from AppListMainTopBar so the key handler (attached to the
    // whole screen, not just the top bar) can reach it.
    var overflowExpanded by remember { mutableStateOf(false) }

    // First launch: show a full-screen "fetching" state (like F-Droid) instead of an empty grid.
    // [catalogEmpty] answers whether the catalogue holds anything, and is null until the database has
    // said: a list not read yet is not an empty catalogue, and treating it as one made every launch
    // flash a first-launch state for as long as the read took. The External tab has its own content,
    // so it's excluded.
    //
    // Touch keeps the original progressive behaviour: the loader shows only until the first apps trickle
    // in, then the grid fills as the sync continues.
    //
    // TV keeps the loader up for the *entire* first sync (not just until the first apps trickle in), so
    // the heavy grid + carousels compose once, at the end, instead of recomposing several times a second
    // as the sync floods the catalogue with inserts. That keeps the first launch smoother on slow TV
    // hardware. [catalogReady] latches the moment that first sync finishes (apps present, no longer
    // syncing); on a later launch the catalogue already has apps, so it latches immediately and the
    // loader never shows. [firstSyncFromEmpty] distinguishes the genuine cold start (catalogue empty when
    // the sync began) from a background sync running on a later launch: the latter must show the
    // populated catalogue, not the loader.
    var catalogReady by rememberSaveable { mutableStateOf(false) }
    var firstSyncFromEmpty by rememberSaveable { mutableStateOf(false) }
    if (isTelevision) {
        LaunchedEffect(isSyncing, catalogEmpty) {
            if (catalogReady) return@LaunchedEffect
            if (isSyncing && catalogEmpty == true) firstSyncFromEmpty = true
            if (firstSyncFromEmpty) {
                // Genuine first sync: stay on the loader until it has apps AND the sync has finished.
                if (!isSyncing && catalogEmpty == false) catalogReady = true
            } else if (catalogEmpty == false) {
                // Later launch (or background sync): the catalogue already has apps, show it now.
                catalogReady = true
            }
        }
    }
    // The catalogue is known to have nothing to show on a tab that comes from it. The External tab has
    // content of its own and is never part of this.
    val catalogTabEmpty = catalogEmpty == true && selectedTab != AppTab.EXTERNAL
    val catalogLoading = if (isTelevision) {
        !catalogReady && selectedTab != AppTab.EXTERNAL
    } else {
        // A sync still to run counts as much as one already running: on a first launch most of the
        // wait is spent held back by the network constraint or on a retry delay, and reading only
        // "running" is what left the screen blank and silent for the whole of it.
        (isSyncing || isSyncScheduled) && catalogTabEmpty
    }
    // Once the home has its content, so it doesn't compete with the first screen of the run.
    val context = LocalContext.current
    LaunchedEffect(catalogLoading) {
        if (!catalogLoading) WebViewWarmUp.run(context.applicationContext)
    }
    // Nothing to list and no connection to fetch it with. Shown ahead of the loader: a sync that
    // cannot run yet is not a wait to watch a spinner over, it is one to explain.
    val catalogOffline = isOffline && catalogTabEmpty
    val headerSyncing = (isSyncing || isRefreshingExternal) && !catalogLoading
    // TEMP DEBUG, remove once the header title flicker is diagnosed: logs every change to the three
    // signals headerSyncing is built from, to catch it dropping true mid-sync and see which one did it.
    // Debug builds only, never beta or release.
    if (BuildConfig.TRACES) {
        LaunchedEffect(isSyncing, isRefreshingExternal, catalogLoading, headerSyncing) {
            Log.d(
                "HeaderSyncDebug",
                "isSyncing=$isSyncing isRefreshingExternal=$isRefreshingExternal " +
                    "catalogLoading=$catalogLoading newAppsSize=${newApps.size} -> headerSyncing=$headerSyncing",
            )
        }
    }

    // Android TV must always have a focused element on screen: if a remote key is pressed while nothing
    // holds focus, input dispatch times out and the system kills the app (an ANR, "does not have a
    // focused window"). The tab row is present from the very first frame (even during the initial sync),
    // so it's the natural cold-start landing point. A no-op on touch.
    val tabsFocusRequester = remember { FocusRequester() }
    // Returning from a detail screen recreates this whole screen, so focus would otherwise snap back to
    // the tabs. We remember the tile the user last opened (the id survives navigation via rememberSaveable)
    // and attach [restoreRequester] to whichever visible grid tile matches, so the remote lands back where
    // it was — including a Discover carousel tile (see [DiscoverCarousel]'s own restoreFocusId param),
    // since those are just as reachable a starting point as the flat grid. Anything not currently visible
    // at all (e.g. the tile scrolled off-screen, or a section was just entered/left) falls back to the
    // top of the content grid, then the tabs. Only ever written on TV: touch has no focus to restore, and
    // each write recomposes every visible tile that reads it, right as navigation starts.
    var restoreFocusId by rememberSaveable { mutableStateOf<String?>(null) }
    val restoreRequester = remember { FocusRequester() }
    val openApp: (String) -> Unit = { packageName ->
        if (isTelevision) restoreFocusId = "app:$packageName"
        onAppClick(packageName)
    }
    val openExternalApp: (String) -> Unit = { key ->
        if (isTelevision) restoreFocusId = "ext:$key"
        onExternalAppClick(key)
    }
    // The Installed tab lists what is on the device, so a package installed from a tracked source
    // rather than from the catalogue opens that source's page (see externallyInstalledPackages).
    // Only here: elsewhere a catalogue tile is the catalogue's own entry, and tapping it should open
    // exactly that.
    val openInstalledApp: (String) -> Unit = { packageName ->
        // The tile that was opened is this tab's own catalogue tile whichever page it leads to, so that
        // is what focus comes back to (TV).
        if (isTelevision) restoreFocusId = "app:$packageName"
        val externalKey = externallyInstalled[packageName]
        if (externalKey != null) onExternalAppClick(externalKey) else onAppClick(packageName)
    }
    if (isTelevision) {
        // Land focus on (re)entry, retrying briefly because the target isn't attached until the
        // grid/header is laid out. Preference: the exact last-opened tile, then the content grid (its
        // first tile), then the tabs — so there is always a focused element, whatever the screen state.
        // Also keyed on [sectionView]: opening or closing a carousel "see all" page swaps the whole
        // header and grid content without changing [restoreFocusId], destroying whatever held focus
        // (the carousel header row, or the section's back arrow/tile) with nothing re-requested to take
        // its place. A remote key pressed with no focused node times out input dispatch and kills the
        // app (an ANR) — so this must always land somewhere on that transition too.
        LaunchedEffect(restoreFocusId, sectionView) {
            if (restoreFocusId != null) {
                repeat(20) {
                    if (runCatching { restoreRequester.requestFocus() }.isSuccess) return@LaunchedEffect
                    delay(50)
                }
            }
            // The remembered tile isn't in the current list (e.g. opened from a carousel, or a section
            // was just entered/left): land on the content grid, falling back to the tabs (absent while a
            // section page is open), so a remote press always has somewhere to go.
            repeat(20) {
                val fallback = runCatching { contentFocusRequester.requestFocus() }.isSuccess ||
                    runCatching { tabsFocusRequester.requestFocus() }.isSuccess
                if (fallback) return@LaunchedEffect
                delay(50)
            }
        }
    }

    // The banners of a tab of its own, at the top of its page under the header. Part of the page rather
    // than of the header, so they slide in and out with it: a banner coming or going with the selected
    // tab resized the header, and every page under it, in the middle of a tapped tab's slide.
    val tabBanner: @Composable (AppTab) -> Unit = { tab ->
        when (tab) {
            // One at a time: not being allowed in the background already explains the checks having
            // stopped, and says what to do about it.
            AppTab.UPDATES -> when {
                backgroundActivityMissing -> BackgroundActivityBanner(
                    onDismiss = viewModel::dismissBackgroundActivityWarning,
                )
                backgroundChecksStalled -> BackgroundChecksBanner(
                    onOpenSettings = onNavigateToSettings,
                    onDismiss = viewModel::dismissBackgroundChecksWarning,
                )
            }
            // A token GitHub is actively rejecting silently stops every GitHub-backed source from
            // refreshing (see ExternalAppsViewModel.refresh), with nothing else on this tab otherwise
            // showing anything is wrong. Priority over the no-token hint below: a rejected token is the
            // more actionable problem, and the two states can't both be true anyway (rejection requires
            // a token to be set).
            AppTab.EXTERNAL -> when {
                githubTokenInvalid -> WarningBanner(
                    title = stringResource(R.string.external_token_invalid_title),
                    description = stringResource(R.string.external_token_invalid_DESC),
                    onClick = onFixGithubToken,
                )
                // No token configured: a routine heads-up, not a problem. Explains why a source might
                // silently be missing its latest release (the anonymous 60-requests/hour limit), which
                // otherwise looks identical to the source genuinely having nothing new.
                !hasGithubToken -> InfoBanner(
                    title = stringResource(R.string.external_no_token_title),
                    description = githubRateLimitRemaining?.let { remaining ->
                        stringResource(R.string.external_no_token_description_remaining, remaining)
                    } ?: stringResource(R.string.external_no_token_description),
                    onClick = onFixGithubToken,
                )
            }
            AppTab.AVAILABLE, AppTab.INSTALLED -> Unit
        }
    }

    // The overflow menu's sheet unrolls from the top of the screen, over the header and the page.
    Box {
        Scaffold(
            modifier = header.scaffoldModifier.then(
                if (isTelevision) {
                    // Attached at the screen root (not just the top bar) so it fires no matter which tile
                    // currently has focus — the top bar and the content grid are siblings under Scaffold,
                    // not ancestor/descendant, so a handler placed only on the former would never see a key
                    // event routed to the latter.
                    Modifier.onPreviewKeyEvent { event ->
                        if (!sectionView && !searchExpanded &&
                            event.type == KeyEventType.KeyDown && event.key == Key.Menu
                        ) {
                            overflowExpanded = true
                            true
                        } else {
                            false
                        }
                    }
                } else {
                    Modifier
                },
            ),
            floatingActionButton = { ScrollToTopFab(gridStateOf(selectedTab), header) },
            topBar = {
                Column(
                    modifier = header.headerModifier,
                ) {
                    // A carousel "see all" page takes over the whole header: a back arrow + the section
                    // title, with no tabs, so it reads as its own screen.
                    if (sectionView) {
                        SectionTopBar(
                            title = sectionTitle(openedSection, categories),
                            onBack = { viewModel.closeSection() },
                            contentFocusRequester = contentFocusRequester,
                            actions = {
                                // Only the favourites page can be sorted several ways; every other
                                // section (New apps, Recently updated, …) has one fixed, curated order.
                                if (openedSection == SECTION_FAVOURITES) {
                                    FavouritesSortMenu(
                                        sortOrder = favouritesSortOrder,
                                        onSortOrderChange = viewModel::setFavouritesSortOrder,
                                    )
                                }
                            },
                        )
                    } else {
                        AppListTopBar(
                            onSync = syncEverything,
                            contentFocusRequester = contentFocusRequester,
                            overflowExpanded = { overflowExpanded },
                            onOverflowExpandedChange = { overflowExpanded = it },
                            searchExpanded = searchExpanded,
                            onToggleSearch = {
                                searchExpanded = !searchExpanded
                                if (!searchExpanded) viewModel.searchQuery.clearText()
                            },
                            searchState = viewModel.searchQuery,
                                title = {
                                // fillMaxWidth so the second child's weight(1f) below has the bar's true
                                // available width (up to the action buttons) to divide, on any screen size.
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    OmnifyLogoBadge()
                                    Spacer(Modifier.width(12.dp))
                                    // While a sync runs, this same spot hands itself over to a status bar
                                    // instead of a second strip elsewhere competing with the app list for
                                    // space (see TitleOrSyncIndicator). The wordmark isn't needed to orient
                                    // once the app is already open, so it's the one thing in the bar spare
                                    // enough to lend out. weight(1f), not a fixed width, so the bar reaches
                                    // to (almost) the action buttons on any screen size, phone or tablet.
                                    TitleOrSyncIndicator(
                                        syncing = headerSyncing,
                                        syncFraction = syncFraction,
                                        onCancel = {
                                            viewModel.cancelSync()
                                            externalViewModel.cancelRefresh()
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            },
                            tvOnly = tvOnly,
                            onToggleTvOnly = viewModel::toggleTvOnly,
                            showDiagnosticsButton = showDiagnosticsButton,
                        )
                        val tabsPosition = {
                            if (pillGliding) {
                                pillPosition.value
                            } else {
                                pagerState.currentPage + pagerState.currentPageOffsetFraction
                            }
                        }
                        if (isTelevision) {
                            AppTabRow(
                                selectedTab = selectedTab,
                                updatesCount = updatesCount,
                                onSelectTab = viewModel::selectTab,
                                position = tabsPosition,
                                // The tab row is the startup focus target (see tabsFocusRequester), and a
                                // focus group so requesting focus here lands on a tab. "Down" from a tab
                                // drops into the content grid (the tab row won't release focus down on its
                                // own).
                                modifier = Modifier
                                    .focusRequester(tabsFocusRequester)
                                    .focusGroup()
                                    .tvDpadDownTo(contentFocusRequester),
                            )
                        } else {
                            HomeTabRow(
                                selectedTab = selectedTab,
                                updatesCount = updatesCount,
                                style = homeTabsStyle,
                                onSelectTab = viewModel::selectTab,
                                position = tabsPosition,
                            )
                        }
                        // Banners are glued directly under the tabs (not inside the grid below, whose own
                        // content padding leaves a small gap meant for tile breathing room, wrong for a
                        // banner that should read as part of the header).
                        //
                        // Offline with a catalogue already on the device: the lists work, so there is no
                        // empty page to explain (CatalogOfflineState covers that), but nothing else would
                        // say why syncing or installing is about to get nowhere. Every tab, since none of
                        // them can fetch anything.
                        if (isOffline && !catalogOffline) {
                            InfoBanner(
                                title = stringResource(R.string.no_connection_title),
                                description = stringResource(R.string.no_connection_DESC),
                            )
                        }
                    }
                }
            },
        ) { contentPadding ->
            FloatingAppCardsBackground(Modifier.padding(contentPadding.forFloatingBackground()))
            // Each page starts under the header, its tab's own banner first (see tabBanner), so its sides
            // and bottom are all it has left to keep clear of.
            val direction = LocalLayoutDirection.current
            val pagePadding = PaddingValues(
                start = contentPadding.calculateStartPadding(direction),
                end = contentPadding.calculateEndPadding(direction),
                bottom = contentPadding.calculateBottomPadding(),
            )
            // On TV, inset the grid content from the screen edges (overscan safe area) and so the focused
            // tile's scaled-up highlight near an edge isn't clipped, with an extra top gap so a focused
            // first row's highlight doesn't tuck under the pinned header. Touch: a small top gap, the
            // tiles otherwise look cramped against the header.
            val gridContentPadding = if (isTelevision) {
                PaddingValues(
                    start = pagePadding.calculateStartPadding(direction) + TvOverscan,
                    top = TvOverscan,
                    end = pagePadding.calculateEndPadding(direction) + TvOverscan,
                    bottom = pagePadding.calculateBottomPadding() + TvOverscan,
                )
            } else {
                PaddingValues(
                    start = pagePadding.calculateStartPadding(direction),
                    top = 8.dp,
                    end = pagePadding.calculateEndPadding(direction),
                    bottom = pagePadding.calculateBottomPadding(),
                )
            }
            // "Page swiping" (user setting): the pages follow a horizontal drag. Only on touch, and only on
            // the plain tab lists (not while searching or on a carousel "see all" page, where a horizontal
            // drag means something else). A Discover carousel scrolls itself first and hands the drag over
            // at its end, so the two never fight.
            val canSwipeTabs = homeScreenSwiping && !isTelevision &&
                !isSearching && !sectionView && !searchExpanded
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = canSwipeTabs,
                // Every page is kept once built (see below).
                beyondViewportPageCount = AppTab.entries.size,
                key = { AppTab.entries[it] },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = pagesAlpha.value },
            ) { page ->
            // Built once it comes within a page of the shown one, then kept: building a page again each
            // time it came back cost a whole tab's work in one frame, the Explore one with all its
            // carousels above all.
            val inReach by remember(page) {
                derivedStateOf { kotlin.math.abs(pagerState.currentPage - page) <= 1 }
            }
            var built by remember(page) { mutableStateOf(false) }
            LaunchedEffect(inReach) { if (inReach) built = true }
            if (!inReach && !built) return@HorizontalPager
            val tab = AppTab.entries[page]
            val tabApps = when (tab) {
                AppTab.AVAILABLE -> availableApps
                AppTab.INSTALLED -> installedCatalogueApps
                AppTab.UPDATES -> updatableCatalogueApps
                AppTab.EXTERNAL -> emptyList()
            }
            // The catalogue is known to have nothing to show on a tab that comes from it. The External tab
            // has content of its own and is never part of this.
            val pageCatalogEmpty = catalogEmpty == true && tab != AppTab.EXTERNAL
            Column(Modifier.fillMaxSize()) {
                Column(Modifier.padding(top = contentPadding.calculateTopPadding())) { tabBanner(tab) }
                Box(Modifier.weight(1f)) {
            when {
                pageCatalogEmpty && noRepositoryEnabled ->
                    NoSourcesState(onOpenRepositories = onNavigateToRepos, modifier = Modifier.padding(pagePadding))
                isOffline && pageCatalogEmpty -> CatalogOfflineState(modifier = Modifier.padding(pagePadding))
                if (isTelevision) !catalogReady && tab != AppTab.EXTERNAL else (isSyncing || isSyncScheduled) && pageCatalogEmpty ->
                    RepoFetchingState(modifier = Modifier.padding(pagePadding))
                else ->
            LazyVerticalGrid(
                // A tile grid (icon + name), the same density as the Discover carousels, shared by every
                // tab so the apps look identical everywhere. Bigger cells on TV (larger icons, fewer columns)
                // to use the screen and stay legible from the couch.
                columns = GridCells.Adaptive(minSize = if (isTelevision) 150.dp else 100.dp),
                state = gridStateOf(tab),
                contentPadding = gridContentPadding,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                // Focus target for the header's D-pad "down": as a focus group, requesting focus here
                // lands on the first focusable tile, so TV users can move from the tabs into the apps.
                modifier = Modifier
                    // Fill the whole content area so the swipe gesture below covers the full screen even on
                    // an empty tab. A lazy grid otherwise only takes its content's height, so on an empty
                    // tab (e.g. "Updates" with nothing to update) the swipeable area shrank to the little
                    // centred message and the rest of the screen no longer responded to the page swipe.
                    .fillMaxSize()
                    .then(if (page == pagerState.currentPage) Modifier.focusRequester(contentFocusRequester) else Modifier)
                    .focusGroup(),
            ) {
                // Installed package names, used to badge every tile that's already installed.
                val installedPackages = installedVersionNames.keys
                if (tab == AppTab.EXTERNAL) {
                    if (gridExternalApps.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "external-empty") {
                            ExternalTabEmpty()
                        }
                    } else if (searchedExternalApps.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "no-search-results") {
                            NoSearchResults(query = activeSearch)
                        }
                    }
                    // Install happens on the detail screen; the grid mirrors the catalogue tabs exactly.
                    items(items = searchedExternalApps, key = { it.key }, contentType = { "ext-tile" }) { app ->
                        ExternalAppTile(
                            app = app,
                            isInstalled = app.key in externalInstalledKeys,
                            onClick = { openExternalApp(app.key) },
                            modifier = Modifier.restoreFocusTarget(
                                isTelevision && restoreFocusId == "ext:${app.key}",
                                restoreRequester,
                            ),
                        )
                    }
                    return@LazyVerticalGrid
                }
                // Discover home (Explore tab, not searching, not on a "see all" page): the 3 curated
                // carousels then the categories accordion. A carousel arrow opens that section as its own
                // page; a category chevron expands its apps inline. When searching or on a section page,
                // this is skipped and the apps render as a flat list below.
                if (tab == AppTab.AVAILABLE && !isSearching && !sectionView) {
                    // Breathing room below the header: the first carousel's round "see all" button
                    // otherwise sits glued to the tabs.
                    item(span = { GridItemSpan(maxLineSpan) }, key = "discover-top-gap") {
                        Spacer(Modifier.height(12.dp))
                    }
                    // TV only: lead with apps actually built for the television (leanback launcher), both
                    // from the F-Droid catalogue and from tracked external sources. Hidden on touch and when
                    // none are present.
                    if (isTelevision && (tvApps.isNotEmpty() || tvExternalApps.isNotEmpty())) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "carousel-tv", contentType = "carousel") {
                            DiscoverCarousel(
                                title = stringResource(R.string.discover_tv_apps),
                                apps = tvApps,
                                installedPackages = installedPackages,
                                onAppClick = openApp,
                                onSeeAll = { viewModel.openSection(SECTION_TV) },
                                modifier = Modifier.padding(bottom = 8.dp),
                                externalApps = tvExternalApps,
                                externalInstalledKeys = externalInstalledKeys,
                                onExternalAppClick = openExternalApp,
                                restoreFocusId = restoreFocusId,
                                restoreRequester = restoreRequester,
                            )
                        }
                    }
                    // The carousels the user arranged (see AppListViewModel.exploreCarousels), each one
                    // showing once it has apps. Favourites are the user's own, catalogue and external
                    // interleaved in their sort order; a category's are its first apps.
                    exploreCarousels.forEach { key ->
                        when (key) {
                            SECTION_FAVOURITES -> if (favouriteApps.isNotEmpty() || favouriteExternalApps.isNotEmpty()) {
                                item(span = { GridItemSpan(maxLineSpan) }, key = "carousel-favourites", contentType = "carousel") {
                                    DiscoverCarousel(
                                        title = stringResource(R.string.favourites),
                                        installedPackages = installedPackages,
                                        onAppClick = openApp,
                                        onSeeAll = { viewModel.openSection(SECTION_FAVOURITES) },
                                        modifier = Modifier.padding(bottom = 8.dp),
                                        externalInstalledKeys = externalInstalledKeys,
                                        onExternalAppClick = openExternalApp,
                                        restoreFocusId = restoreFocusId,
                                        restoreRequester = restoreRequester,
                                        unifiedOrder = sortedFavourites,
                                    )
                                }
                            }
                            SECTION_WHATS_NEW -> if (newApps.isNotEmpty()) {
                                item(span = { GridItemSpan(maxLineSpan) }, key = "carousel-new", contentType = "carousel") {
                                    DiscoverCarousel(
                                        title = stringResource(R.string.discover_new_apps),
                                        apps = newApps,
                                        installedPackages = installedPackages,
                                        onAppClick = openApp,
                                        onSeeAll = { viewModel.openSection(SECTION_WHATS_NEW) },
                                        modifier = Modifier.padding(bottom = 8.dp),
                                        restoreFocusId = restoreFocusId,
                                        restoreRequester = restoreRequester,
                                    )
                                }
                            }
                            // External sources' recently released apps join the row after the
                            // catalogue's: Omnify makes no distinction between the two.
                            SECTION_RECENTLY_UPDATED -> if (recentlyUpdatedApps.isNotEmpty() || recentlyUpdatedExternalApps.isNotEmpty()) {
                                item(span = { GridItemSpan(maxLineSpan) }, key = "carousel-updated", contentType = "carousel") {
                                    DiscoverCarousel(
                                        title = stringResource(R.string.discover_recently_updated),
                                        apps = recentlyUpdatedApps,
                                        installedPackages = installedPackages,
                                        onAppClick = openApp,
                                        onSeeAll = { viewModel.openSection(SECTION_RECENTLY_UPDATED) },
                                        modifier = Modifier.padding(bottom = 8.dp),
                                        externalApps = recentlyUpdatedExternalApps,
                                        externalInstalledKeys = externalInstalledKeys,
                                        onExternalAppClick = openExternalApp,
                                        restoreFocusId = restoreFocusId,
                                        restoreRequester = restoreRequester,
                                    )
                                }
                            }
                            // Empty until the download-stats worker has fetched its data.
                            SECTION_MOST_DOWNLOADED -> if (mostDownloadedApps.isNotEmpty()) {
                                item(span = { GridItemSpan(maxLineSpan) }, key = "carousel-downloaded", contentType = "carousel") {
                                    DiscoverCarousel(
                                        title = stringResource(R.string.discover_most_downloaded),
                                        apps = mostDownloadedApps,
                                        installedPackages = installedPackages,
                                        onAppClick = openApp,
                                        onSeeAll = { viewModel.openSection(SECTION_MOST_DOWNLOADED) },
                                        modifier = Modifier.padding(bottom = 8.dp),
                                        restoreFocusId = restoreFocusId,
                                        restoreRequester = restoreRequester,
                                    )
                                }
                            }
                            SECTION_SHIZUKU -> if (shizukuApps.isNotEmpty()) {
                                item(span = { GridItemSpan(maxLineSpan) }, key = "carousel-shizuku", contentType = "carousel") {
                                    DiscoverCarousel(
                                        title = stringResource(R.string.discover_shizuku),
                                        apps = shizukuApps,
                                        installedPackages = installedPackages,
                                        onAppClick = openApp,
                                        onSeeAll = { viewModel.openSection(SECTION_SHIZUKU) },
                                        modifier = Modifier.padding(bottom = 8.dp),
                                        restoreFocusId = restoreFocusId,
                                        restoreRequester = restoreRequester,
                                    )
                                }
                            }
                            SECTION_ROOT -> if (rootApps.isNotEmpty()) {
                                item(span = { GridItemSpan(maxLineSpan) }, key = "carousel-root", contentType = "carousel") {
                                    DiscoverCarousel(
                                        title = stringResource(R.string.discover_root),
                                        apps = rootApps,
                                        installedPackages = installedPackages,
                                        onAppClick = openApp,
                                        onSeeAll = { viewModel.openSection(SECTION_ROOT) },
                                        modifier = Modifier.padding(bottom = 8.dp),
                                        restoreFocusId = restoreFocusId,
                                        restoreRequester = restoreRequester,
                                    )
                                }
                            }
                            else -> categoryCarousels[key]?.takeIf { it.isNotEmpty() }?.let { apps ->
                                item(span = { GridItemSpan(maxLineSpan) }, key = "carousel-category-$key", contentType = "carousel") {
                                    DiscoverCarousel(
                                        title = sectionTitle(key, categories),
                                        apps = apps,
                                        installedPackages = installedPackages,
                                        onAppClick = openApp,
                                        onSeeAll = { viewModel.openSection(key) },
                                        modifier = Modifier.padding(bottom = 8.dp),
                                        restoreFocusId = restoreFocusId,
                                        restoreRequester = restoreRequester,
                                    )
                                }
                            }
                        }
                    }
                    // The categories accordion. The chevron expands a category's apps inline; tapping
                    // again collapses it. "Recommended by Victor-root" leads the list as a hand-picked
                    // pseudo-category, expanding and collapsing exactly the same way as a real one.
                    if (categories.isNotEmpty() || recommendedByVictorApps.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "categories-title", contentType = "categories-title") {
                            CategoriesTitle()
                        }
                        if (recommendedByVictorApps.isNotEmpty()) {
                            item(
                                span = { GridItemSpan(maxLineSpan) },
                                key = "category-recommended-victor",
                                contentType = "category",
                            ) {
                                CategoryRow(
                                    name = stringResource(R.string.discover_recommended_victor),
                                    defaultName = RECOMMENDED_VICTOR_KEY,
                                    expanded = RECOMMENDED_VICTOR_KEY in expandedSections,
                                    onClick = { viewModel.toggleSection(RECOMMENDED_VICTOR_KEY) },
                                )
                            }
                            recommendedVictorAppItems(
                                expandedSections = expandedSections,
                                apps = recommendedByVictorApps,
                                installedPackages = installedPackages,
                                externalInstalledKeys = externalInstalledKeys,
                                onAppClick = openApp,
                                onExternalAppClick = openExternalApp,
                                restoreFocusId = restoreFocusId.takeIf { isTelevision },
                                restoreRequester = restoreRequester,
                            )
                        }
                        categories.forEach { category ->
                            item(
                                span = { GridItemSpan(maxLineSpan) },
                                key = "category-${category.defaultName}",
                                contentType = "category",
                            ) {
                                CategoryRow(
                                    name = category.name,
                                    defaultName = category.defaultName,
                                    expanded = category.defaultName in expandedSections,
                                    ownRepo = category.ownRepo,
                                    onClick = { viewModel.toggleSection(category.defaultName) },
                                )
                            }
                            expandedAppItems(
                                category.defaultName,
                                expandedSections,
                                expandedSectionApps,
                                installedPackages,
                                openApp,
                                { viewModel.openSection(category.defaultName) },
                                restoreFocusId.takeIf { isTelevision },
                                restoreRequester,
                            )
                        }
                    }
                }
                // Both halves of the Updates tab (updatableApps, externalUpdates) are empty until the one
                // answer behind them has been worked out, see AppListViewModel.updates. While it has not, a
                // spinner shows instead of "Everything is up to date", which would claim there is nothing
                // when updates are only still being found.
                val updatesStillLoading = tab == AppTab.UPDATES && !updatesLoaded
                if (updatesStillLoading) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "updates-loading") {
                        Box(
                            modifier = Modifier
                                .animateItem(
                                    fadeInSpec = null,
                                    placementSpec = null,
                                    fadeOutSpec = tween(EMPTY_STATE_EXIT_MS),
                                )
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularWavyProgressIndicator()
                        }
                    }
                }
                val showEmpty = when (tab) {
                    AppTab.AVAILABLE ->
                        isSearching && !sectionView && activeSearch.isNotEmpty() &&
                            tabApps.isEmpty() && searchedExternalApps.isEmpty()
                    AppTab.INSTALLED -> tabApps.isEmpty() && searchedInstalledExternal.isEmpty() && deviceApps.isEmpty()
                    // The tiles rather than the lists: the last updated app shrinks away before anything
                    // takes its place.
                    AppTab.UPDATES -> !updatesStillLoading && !hasUpdateTiles
                    AppTab.EXTERNAL -> false
                }
                if (showEmpty) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "empty-tab") {
                        // Fades out as the first tiles turn up, before they make their entrance.
                        Box(
                            Modifier.animateItem(
                                fadeInSpec = null,
                                placementSpec = null,
                                fadeOutSpec = tween(EMPTY_STATE_EXIT_MS),
                            ),
                        ) {
                            // A search that emptied the list says so, rather than the tab's own empty message
                            // ("Everything is up to date") claiming something the search only hid.
                            if (activeSearch.isNotEmpty()) {
                                NoSearchResults(query = activeSearch)
                            } else if (tab == AppTab.UPDATES) {
                                UpToDateState(
                                    entrance = upToDateEntrance,
                                    maxHeight = with(LocalDensity.current) {
                                        gridContentHeight.takeIf { it > 0 }?.toDp()
                                    },
                                    followedApps = followedApps,
                                    lastCheck = lastUpdateCheck,
                                    checkInterval = updateCheckInterval,
                                    isChecking = isSyncing || isRefreshingExternal,
                                    onCheckNow = syncEverything,
                                    onOpenApp = { app ->
                                        when (app) {
                                            is FollowedApp.Catalogue -> openInstalledApp(app.packageName)
                                            is FollowedApp.External -> openExternalApp(app.app.key)
                                        }
                                    },
                                )
                            } else {
                                EmptyTabMessage(tab = tab)
                            }
                        }
                    }
                }
                // "Update all" on the Updates tab: one tap to download and install everything listed
                // below it, instead of opening each app. Both halves of the list, catalogue and external
                // sources, so the count on the button is the count on the tab and the button does what it
                // says. It counted and updated only the catalogue half before, which showed up as a
                // "(3)" sitting above four apps.
                if (tab == AppTab.UPDATES && (tabApps.isNotEmpty() || searchedExternalUpdates.isNotEmpty())) {
                    // Read here, not in the item, so the button fading out with the last update keeps the
                    // state it had then: read inside, it took up the batch's end while still showing the
                    // count from before it, a "Update all (1)" for a moment on a list already up to date.
                    val updating = isUpdatingAll
                    val batch = batchUpdate
                    item(span = { GridItemSpan(maxLineSpan) }, key = "update-all") {
                        // Fades out with the last update rather than vanishing ahead of its tile, and comes in
                        // with the first one once the state standing in for an empty list has faded out.
                        Box(
                            Modifier.animateItem(
                                fadeInSpec = tween(UPDATE_ALL_FADE_MS, delayMillis = EMPTY_STATE_EXIT_MS),
                                placementSpec = null,
                                fadeOutSpec = tween(UPDATE_ALL_FADE_MS),
                            ),
                        ) {
                            UpdateAllButton(
                                count = tabApps.size + searchedExternalUpdates.size,
                                isUpdating = updating,
                                batch = batch,
                                onClick = { viewModel.updateAll(searchedExternalUpdates.map { it.key }) },
                                onCancel = viewModel::cancelUpdateAll,
                            )
                        }
                    }
                }
                // The Explore tab ends at the categories accordion — no flat grid under the Discover home.
                // A flat list of app tiles appears when searching (search results) or on a carousel "see
                // all" page (the whole section). The Installed/Updates tabs use the same tiles.
                if (tab == AppTab.AVAILABLE) {
                    // The favourites carousel's own "see all" reuses the exact list already backing it
                    // ([favouriteApps]/[favouriteExternalApps]) rather than a fresh query, so the row and
                    // this page can never disagree.
                    val flatList = when {
                        sectionView -> openedSectionApps
                        isSearching -> tabApps
                        else -> emptyList()
                    }
                    // A "see all" page runs its query after opening, so on a slow device it's briefly empty.
                    // These sections always have apps (the carousel only appears when non-empty), so an empty
                    // list here means "still loading" — show a spinner so the page never looks blank/broken.
                    // The favourites page is exempt outright: it never runs a fresh query on open, it just
                    // re-sorts data the carousel already resolved, so there's nothing to wait on.
                    val sectionLoading = sectionView && flatList.isEmpty() &&
                        !(isTelevision && openedSection == SECTION_TV && tvExternalApps.isNotEmpty()) &&
                        openedSection != SECTION_FAVOURITES
                    if (sectionLoading) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "section-loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularWavyProgressIndicator()
                            }
                        }
                    }
                    // The "Made for TV" see-all page also lists the tracked external TV apps (TV only).
                    if (isTelevision && openedSection == SECTION_TV) {
                        items(items = tvExternalApps, key = { "tv-ext-${it.key}" }, contentType = { "ext-tile" }) { app ->
                            ExternalAppTile(
                                app = app,
                                isInstalled = app.key in externalInstalledKeys,
                                onClick = { openExternalApp(app.key) },
                                modifier = Modifier.restoreFocusTarget(
                                    isTelevision && restoreFocusId == "ext:${app.key}",
                                    restoreRequester,
                                ),
                            )
                        }
                    }
                    // The favourites page renders catalogue and external favourites as one list, in
                    // whatever order favouritesSortOrder currently picks (see sortedFavourites above).
                    // Unlike every other section, which is catalogue apps then external apps as two
                    // separate groups, because only this one lets the user reorder them at all.
                    if (openedSection == SECTION_FAVOURITES) {
                        items(items = sortedFavourites, key = { it.key }, contentType = { "fav-tile" }) { item ->
                            when (item) {
                                is FavouriteApp.Catalogue -> CatalogAppTile(
                                    app = item.app,
                                    isInstalled = item.app.packageName.name in installedPackages,
                                    onClick = { openApp(item.app.packageName.name) },
                                    modifier = Modifier.restoreFocusTarget(
                                        isTelevision && restoreFocusId == "app:${item.app.packageName.name}",
                                        restoreRequester,
                                    ),
                                )
                                is FavouriteApp.External -> ExternalAppTile(
                                    app = item.app,
                                    isInstalled = item.app.key in externalInstalledKeys,
                                    onClick = { openExternalApp(item.app.key) },
                                    modifier = Modifier.restoreFocusTarget(
                                        isTelevision && restoreFocusId == "ext:${item.app.key}",
                                        restoreRequester,
                                    ),
                                )
                            }
                        }
                    } else {
                        items(
                            items = flatList,
                            key = { it.appId },
                            contentType = { "app-tile" },
                        ) { app ->
                            CatalogAppTile(
                                app = app,
                                isInstalled = app.packageName.name in installedPackages,
                                onClick = { openApp(app.packageName.name) },
                                modifier = Modifier.restoreFocusTarget(
                                    isTelevision && restoreFocusId == "app:${app.packageName.name}",
                                    restoreRequester,
                                ),
                            )
                        }
                    }
                    // Search results: the matching external sources after the catalogue ones, the same
                    // order every carousel mixing the two uses.
                    if (isSearching && !sectionView) {
                        items(
                            items = searchedExternalApps,
                            key = { "search-ext-${it.key}" },
                            contentType = { "ext-tile" },
                        ) { app ->
                            ExternalAppTile(
                                app = app,
                                isInstalled = app.key in externalInstalledKeys,
                                onClick = { openExternalApp(app.key) },
                                modifier = Modifier.restoreFocusTarget(
                                    isTelevision && restoreFocusId == "ext:${app.key}",
                                    restoreRequester,
                                ),
                            )
                        }
                    }
                } else {
                    items(
                        items = if (tab == AppTab.UPDATES) appTiles else installedTiles,
                        key = { it.item.appId },
                        contentType = { "app-tile" },
                    ) { tile ->
                        val app = tile.item
                        CatalogAppTile(
                            app = app,
                            isInstalled = app.packageName.name in installedPackages,
                            // On the Updates tab, ring the tile of the app the "update all" batch is
                            // downloading right now, so progress is visible in real time, and of every app
                            // still waiting to be installed or being installed.
                            isUpdating = tab == AppTab.UPDATES && updating.isUpdating(app.packageName.name),
                            updateFraction = updating.fraction(app.packageName.name),
                            onClick = {
                                if (tab == AppTab.INSTALLED) {
                                    openInstalledApp(app.packageName.name)
                                } else {
                                    openApp(app.packageName.name)
                                }
                            },
                            // On the Updates tab, an app with an update grows in as it turns up, an updated
                            // one's tile fades out, and the others make room or close the gap.
                            modifier = (
                                if (tab == AppTab.UPDATES) {
                                    updateDeparture(tile.leaving, tile.arriving, updatesEmptyStateExit)
                                } else {
                                    Modifier
                                }
                                )
                                .restoreFocusTarget(
                                    isTelevision && restoreFocusId == "app:${app.packageName.name}",
                                    restoreRequester,
                                ),
                        )
                    }
                }
                // Tracked sources installed on the device, after the catalogue's own on the Installed tab.
                if (tab == AppTab.INSTALLED) {
                    items(
                        items = searchedInstalledExternal,
                        key = { "ext-${it.key}" },
                        contentType = { "ext-tile" },
                    ) { app ->
                        ExternalAppTile(
                            app = app,
                            isInstalled = true,
                            onClick = { openExternalApp(app.key) },
                            modifier = Modifier.restoreFocusTarget(
                                isTelevision && restoreFocusId == "ext:${app.key}",
                                restoreRequester,
                            ),
                        )
                    }
                }
                // The device's other apps, once Settings asks for them, under a heading of their own.
                if (tab == AppTab.INSTALLED && showDeviceApps) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "device-apps", contentType = "device-apps") {
                        DeviceAppsHeading(
                            showSystem = showSystemApps,
                            onShowSystemChange = viewModel::setShowSystemApps,
                            modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 16.dp, bottom = 8.dp),
                        )
                    }
                    items(items = deviceApps, key = { "device-${it.packageName}" }, contentType = { "device-tile" }) { app ->
                        DeviceAppTile(
                            app = app,
                            onClick = {
                                if (isTelevision) restoreFocusId = "device:${app.packageName}"
                                onDeviceAppClick(app.packageName)
                            },
                            modifier = Modifier.restoreFocusTarget(
                                isTelevision && restoreFocusId == "device:${app.packageName}",
                                restoreRequester,
                            ),
                        )
                    }
                }
                // External-repo updates, shown alongside the F-Droid ones on the Updates tab.
                if (tab == AppTab.UPDATES) {
                    items(
                        items = externalUpdateTiles,
                        key = { "ext-${it.item.key}" },
                        contentType = { "ext-tile" },
                    ) { tile ->
                        val app = tile.item
                        ExternalAppTile(
                            app = app,
                            isInstalled = app.key in externalInstalledKeys,
                            // The same live ring a catalogue tile gets, now that a batch covers these
                            // too. A batch names an external source by its own key, never by the package
                            // it installs under (see UpdateAllWorker).
                            isUpdating = updating.isUpdating(app.key),
                            updateFraction = updating.fraction(app.key),
                            onClick = { openExternalApp(app.key) },
                            modifier = updateDeparture(
                                tile.leaving,
                                tile.arriving,
                                updatesEmptyStateExit,
                            ).restoreFocusTarget(
                                isTelevision && restoreFocusId == "ext:${app.key}",
                                restoreRequester,
                            ),
                        )
                    }
                }
            }
            }
                }
            }
            }
        }
        HomeTopSheet(
            open = overflowExpanded && !sectionView,
            onClose = { overflowExpanded = false },
        ) {
            HomeMenuSheet(
                onCustomiseExplore = onNavigateToExploreCarousels,
                onNavigateToRepos = onNavigateToRepos,
                onNavigateToSettings = onNavigateToSettings,
                onClose = { overflowExpanded = false },
            )
        }
    }
}

/** The home tabs on a television: the accent header's own tab row, its pill following the pages. */
@Composable
private fun AppTabRow(
    selectedTab: AppTab,
    updatesCount: Int,
    onSelectTab: (AppTab) -> Unit,
    // Where the pages stand, for the pill to follow a drag (see AccentTabRow).
    position: () -> Float,
    modifier: Modifier = Modifier,
) {
    AccentTabRow(selectedTabIndex = selectedTab.ordinal, modifier = modifier, position = position) {
        AppTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            Tab(
                selected = selected,
                onClick = { onSelectTab(tab) },
                // The focused tab scales up.
                modifier = Modifier.tvFocusScale(),
                selectedContentColor = LocalOnAccentBarColor.current,
                unselectedContentColor = LocalOnAccentBarColor.current.copy(alpha = 0.7f),
                text = {
                    val label = if (tab == AppTab.UPDATES && updatesCount > 0) {
                        "${tabName(tab)} ($updatesCount)"
                    } else {
                        tabName(tab)
                    }
                    // Never wrap: one line keeps every tab — and the bar — the same height. Shrunk to fit
                    // rather than cut where large text left "Expl…".
                    Text(
                        label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        autoSize = shrinkToFit(LocalTextStyle.current.fontSize),
                    )
                },
            )
        }
    }
}

/** A home tab's name. The updates one is short ("MàJ") so it still fits one line beside its count. */
@Composable
private fun tabName(tab: AppTab): String = stringResource(
    when (tab) {
        AppTab.AVAILABLE -> R.string.available
        AppTab.INSTALLED -> R.string.installed
        AppTab.UPDATES -> R.string.tab_updates_short
        AppTab.EXTERNAL -> R.string.tab_external
    },
)

private val AppTab.icon: Int
    get() = when (this) {
        AppTab.AVAILABLE -> R.drawable.ic_home_tab_explore
        AppTab.INSTALLED -> R.drawable.ic_home_tab_installed
        AppTab.UPDATES -> R.drawable.ic_home_tab_updates
        AppTab.EXTERNAL -> R.drawable.ic_home_tab_external
    }

/** The updates count on its tab: amber, so it stands out on any accent and on a picked tab's white. */
private val TabCountColor = Color(0xFFF59E0B)
private val OnTabCountColor = Color(0xFF1F1300)

/**
 * The home tabs on a touch screen, as pills (see [AccentPillTabRow]), each showing its name, its icon or
 * both, as the user chose ([HomeTabsStyle]). While the pages are dragged, the two tabs they lie between
 * trade colours as far as the drag has come.
 */
@Composable
private fun HomeTabRow(
    selectedTab: AppTab,
    updatesCount: Int,
    style: HomeTabsStyle,
    onSelectTab: (AppTab) -> Unit,
    // Where the pages stand (see AccentTabRow). Read only while drawing, so a drag recolours the tabs
    // without recomposing them.
    position: () -> Float,
) {
    val accent = LocalAccentBarColor.current
    val onAccent = LocalOnAccentBarColor.current
    AccentPillTabRow {
        AppTab.entries.forEach { tab ->
            val name = tabName(tab)
            val count = if (tab == AppTab.UPDATES) updatesCount else 0
            AccentPillTab(
                selected = tab == selectedTab,
                onClick = { onSelectTab(tab) },
                description = if (count > 0) "$name ($count)" else name,
                shown = { (1f - abs(position() - tab.ordinal)).coerceIn(0f, 1f) },
                height = when (style) {
                    HomeTabsStyle.TEXT -> 44.dp
                    HomeTabsStyle.ICONS -> 48.dp
                    HomeTabsStyle.ICONS_AND_TEXT -> 62.dp
                },
                shape = if (style == HomeTabsStyle.ICONS_AND_TEXT) RoundedCornerShape(20.dp) else CircleShape,
            ) { shown ->
                if (style == HomeTabsStyle.TEXT) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 6.dp)) {
                        Box(Modifier.weight(1f, fill = false)) {
                            AccentPillFace(shown) { color, modifier -> AccentPillLabel(name, color, modifier) }
                        }
                        if (count > 0) {
                            Spacer(Modifier.width(6.dp))
                            TabCount(count)
                        }
                    }
                } else {
                    AccentPillFace(shown) { color, modifier -> TabFace(tab, name, style, color, modifier) }
                    if (count > 0) {
                        TabCount(
                            count = count,
                            ring = { lerp(accent, onAccent, shown()) },
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .offset(x = 15.dp, y = if (style == HomeTabsStyle.ICONS) 5.dp else 4.dp),
                        )
                    }
                }
            }
        }
    }
}

/** A home tab's icon, alone or above its name. */
@Composable
private fun TabFace(tab: AppTab, name: String, style: HomeTabsStyle, color: Color, modifier: Modifier) {
    if (style == HomeTabsStyle.ICONS) {
        Icon(
            painter = painterResource(tab.icon),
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
                painter = painterResource(tab.icon),
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(22.dp),
            )
            AccentPillLabel(name, color, size = 12.5.sp)
        }
    }
}

/** The updates count on its tab, ringed in the tab's own colour ([ring]) when it sits on the icon. */
@Composable
private fun TabCount(count: Int, modifier: Modifier = Modifier, ring: (() -> Color)? = null) {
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
            .background(TabCountColor, CircleShape)
            .padding(horizontal = 5.dp),
    ) {
        Text(
            text = if (count > 99) "99+" else count.toString(),
            color = OnTabCountColor,
            fontSize = 11.sp,
            lineHeight = 11.sp,
            fontWeight = FontWeight.ExtraBold,
        )
    }
}

/** Omnify's own logo in full colour on its launcher icon's dark ground, so it reads the same on any accent,
 *  in a rounded square matching the home tabs below it. */
@Composable
private fun OmnifyLogoBadge() {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(42.dp)
            .background(LocalOnAccentBarColor.current.copy(alpha = 0.22f), RoundedCornerShape(14.dp))
            .padding(2.dp)
            .background(colorResource(R.color.ic_launcher_background), RoundedCornerShape(12.dp)),
    ) {
        Image(
            painter = painterResource(R.drawable.ic_omnify_logo),
            contentDescription = null,
            modifier = Modifier.size(33.dp),
        )
    }
}

/**
 * Full-screen state shown on first launch while the catalogue is being fetched — mirrors F-Droid: a
 * centred label above the Material 3 expressive wavy loading indicator (themed with the app's accent),
 * instead of an empty grid.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RepoFetchingState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.fetching_repositories),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        // Reassure first-time users: the initial catalogue download is slow, so make it clear nothing
        // is frozen and they shouldn't force-close the app thinking it crashed.
        Text(
            text = stringResource(R.string.first_sync_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(28.dp))
        CircularWavyProgressIndicator(
            modifier = Modifier.size(64.dp),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        )
    }
}

/**
 * The header wordmark's stand-in while a sync runs: two independently shown/hidden pieces overlaid
 * in a [Box].
 *
 * The wordmark is revealed and erased with a hand-drawn horizontal mask ([drawWithContent] +
 * [clipRect]) bound to its own [AnimatedVisibility] transition, not [expandHorizontally]/
 * [shrinkHorizontally] or any other [Alignment]-driven transition: those resize the composable's own
 * layout width over the course of the animation, which is fine for the wavy bar below (nothing to
 * misalign) but would make the wordmark's text reflow/re-measure mid-reveal. Its AnimatedVisibility
 * instead uses [EnterTransition.None]/[ExitTransition.None], so the Text is measured and placed at
 * its final size for the transition's whole duration; only the pixels the mask lets through change,
 * so it never slides, resizes, or affects the action buttons in the TopAppBar's separate slot.
 * Entering, the clip's right edge runs 0 -> size.width, revealing left to right (the leftmost glyph
 * first). Leaving, the clip's LEFT edge runs 0 -> size.width, erasing left to right too, not the
 * mirror image a size-based shrink would give it. Both progresses come from `transition.animateFloat`
 * (this AnimatedVisibility's own transition), not an independent `animateFloatAsState`, so they're
 * torn down the moment the Text itself is, same as the wavy bar's still-built-in transitions below,
 * and are always in absolute local pixels, never `Alignment.Start`/`End`, so the sweep direction is
 * identical whatever the layout direction resolves to.
 *
 * The wavy bar keeps its original matched expandHorizontally(Start)/shrinkHorizontally(End) pair
 * (mirrors the search field reveal above), which already reads correctly and isn't part of this.
 *
 * Two separate [AnimatedVisibility]s rather than one [AnimatedContent], since the latter's own
 * container-size reconciliation between a short wordmark and a bar filling the whole row fought the
 * per-content transitions instead of leaving them alone, and it also stops the wavy bar's own
 * animation the moment it finishes leaving instead of running it forever off-screen. Replaces the old
 * strip that used to sit under the tabs and cost the app list real height for every sync; the action
 * buttons beside the title live in a separate TopAppBar slot, so they never move.
 *
 * No visible label: "syncing" runs long in several locales (German, French, ...) and would crowd the
 * action buttons on a phone-width bar, unlike the old full-width strip that had room to spare. Spoken
 * to accessibility services only.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TitleOrSyncIndicator(
    syncing: Boolean,
    // How far the whole synchronisation has come, repositories and external sources together; shown
    // beside the bar, and with it only.
    syncFraction: Float?,
    // Stops the sync: the bar, tapped twice, says so for a moment before it gives way to the name.
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val syncingLabel = stringResource(R.string.syncing)
    val cancelLabel = stringResource(R.string.sync_cancel_action)
    val haptics = LocalHapticFeedback.current
    var cancelled by remember { mutableStateOf(false) }
    LaunchedEffect(cancelled) {
        if (cancelled) {
            delay(CANCELLED_SHOWN_MS)
            cancelled = false
        }
    }
    val cancel = {
        if (!cancelled) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            cancelled = true
            onCancel()
        }
    }
    // Shown on past the sync's end while the cancellation is said, so the bar leaves only after that.
    val shown = syncing || cancelled
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
        AnimatedVisibility(
            visible = !shown,
            enter = EnterTransition.None,
            exit = ExitTransition.None,
        ) {
            // 0 while this Text is entering (both PreEnter and Visible map to it), animating 0 -> 1
            // only across PreEnter -> Visible. Drives the clip's right edge.
            val enterProgress by transition.animateFloat(
                transitionSpec = { tween(260) },
                label = "titleEnter",
            ) { state -> if (state == EnterExitState.PreEnter) 0f else 1f }
            // Mirror image of enterProgress: 0 while this Text is still fully shown (PreEnter and
            // Visible both map to it), animating 0 -> 1 only across Visible -> PostExit. Drives the
            // clip's left edge, so leaving erases left to right instead of mirroring the reveal.
            val exitProgress by transition.animateFloat(
                transitionSpec = { tween(260) },
                label = "titleExit",
            ) { state -> if (state == EnterExitState.PostExit) 1f else 0f }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.header_title),
                    modifier = Modifier.drawWithContent {
                        // Visible span is [size.width * exitProgress, size.width * enterProgress]. Entering,
                        // exitProgress is pinned at 0 and the right edge alone sweeps 0 -> size.width.
                        // Leaving, enterProgress is pinned at 1 and the left edge alone sweeps the same
                        // 0 -> size.width, eating the text away left to right rather than right to left.
                        clipRect(left = size.width * exitProgress, right = size.width * enterProgress) {
                            this@drawWithContent.drawContent()
                        }
                    },
                )
                if (BuildConfig.APPLICATION_ID.endsWith(".test")) TestBuildChip()
            }
        }
        AnimatedVisibility(
            visible = shown,
            enter = expandHorizontally(tween(260), expandFrom = Alignment.Start) + fadeIn(tween(260)),
            exit = shrinkHorizontally(tween(260), shrinkTowards = Alignment.End) + fadeOut(tween(260)),
            modifier = Modifier
                .pointerInput(Unit) { detectTapGestures(onDoubleTap = { cancel() }) }
                .semantics { onClick(label = cancelLabel) { cancel(); true } },
        ) {
            AnimatedContent(
                targetState = cancelled,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                label = "syncCancelled",
            ) { isCancelled ->
                if (isCancelled) {
                    SyncCancelled()
                } else {
                    // The same wavy bar shown while an app installs, so the two read as the same kind of
                    // work. Fills the width the caller's weight(1f) hands this composable (see the title
                    // block above), so it reaches to (almost) the action buttons on any screen size
                    // instead of a fixed dp guess that undershoots a wide bar and risks overflowing a
                    // narrow one.
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LinearWavyProgressIndicator(
                            // Its own layer: its every frame drew the whole header again (see LoadingBar).
                            modifier = Modifier
                                .weight(1f)
                                .graphicsLayer()
                                .semantics { contentDescription = syncingLabel },
                            color = LocalOnAccentBarColor.current,
                            trackColor = LocalOnAccentBarColor.current.copy(alpha = 0.24f),
                        )
                        if (syncFraction != null) {
                            Spacer(Modifier.width(8.dp))
                            SyncPercent(fraction = syncFraction, color = LocalOnAccentBarColor.current)
                        }
                    }
                }
            }
        }
    }
}

/** How long the header says a sync was cancelled before the name comes back. */
private const val CANCELLED_SHOWN_MS = 1400L

/**
 * What the sync bar turns into once cancelled: the line, gone flat, draws back into its middle while
 * a cross and "Cancelled" grow in its place.
 */
@Composable
private fun SyncCancelled() {
    val onAccent = LocalOnAccentBarColor.current
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(650, easing = EmphasizedDecelerate)) }
    Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.fillMaxWidth().height(24.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .graphicsLayer {
                    scaleX = 1f - progress.value
                    alpha = 1f - progress.value
                }
                .background(onAccent.copy(alpha = 0.8f), CircleShape),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.graphicsLayer {
                alpha = progress.value
                val scale = 0.85f + 0.15f * progress.value
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0f, 0.5f)
            },
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = null,
                tint = onAccent,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = stringResource(R.string.sync_cancelled),
                color = onAccent,
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

/** Marks the test build beside the name in the header, drawn in its own colour (not tinted like the logo),
 *  so a screenshot of that build can never be mistaken for the real app. */
@Composable
private fun TestBuildChip() {
    Text(
        text = stringResource(R.string.test_badge),
        color = Color.White,
        fontSize = 10.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 0.8.sp,
        modifier = Modifier
            .padding(start = 8.dp)
            .background(Color(0xFFFF8C00), RoundedCornerShape(9.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp),
    )
}

/** Whether [query] appears in this source's name, its project (owner/repo) or its package name,
 *  ignoring case, the way the catalogue's own search matches an app. An empty query matches all. */
private fun ExternalApp.matchesSearch(query: String): Boolean =
    query.isEmpty() ||
        label.contains(query, ignoreCase = true) ||
        path.contains(query, ignoreCase = true) ||
        packageName?.contains(query, ignoreCase = true) == true

/** Shown where a search left nothing to list: says plainly that nothing matched, and what was searched,
 *  so an empty grid never reads as the app having broken. */
@Composable
private fun NoSearchResults(query: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_tabler_search_off),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(48.dp),
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.search_no_results, query),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.search_no_results_DESC),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun EmptyTabMessage(tab: AppTab) {
    val message = when (tab) {
        AppTab.INSTALLED -> stringResource(R.string.no_installed_apps)
        AppTab.UPDATES, AppTab.AVAILABLE -> ""
        AppTab.EXTERNAL -> ""
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Full-width "Update all" button at the top of the Updates tab. Downloads and installs every listed
 * catalogue update in one tap.
 *
 * While a batch is running it shows its progress and becomes the way to stop it, rather than sitting
 * disabled. A run can genuinely get stuck with nothing else on screen able to end it: an install
 * waiting on a system confirmation the user walked away from is never answered, so it holds the queue
 * behind it until a ten-minute safety timeout, with this button greyed out for the whole of it. A
 * second tap meaning "stop" is both the obvious reading of a progress button and the only way out.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun UpdateAllButton(
    count: Int,
    isUpdating: Boolean,
    // Live state of the running batch, so the button says how far the whole run has come instead of
    // spinning identically from the first app to the last. Null when no batch is running, and also
    // when one is running in a process that outlived the screen (see AppListViewModel.batchUpdate),
    // which is why isUpdating stays the separate source of truth for "a batch is happening".
    batch: BatchUpdateProgress.State?,
    onClick: () -> Unit,
    onCancel: () -> Unit,
) {
    // Filled like the "Everything is up to date" card it takes over from, in the header's colour.
    val shape = MaterialTheme.shapes.large
    val onAccent = MaterialTheme.colorScheme.onPrimary
    Button(
        onClick = if (isUpdating) onCancel else onClick,
        shape = shape,
        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = onAccent),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
        modifier = Modifier
            .fillMaxWidth()
            // TV only: an accent outline around the focused button (no-op on touch); a full-width row
            // can't scale without overflowing the screen.
            .tvFocusOutline(shape)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .background(accentFill(), shape),
    ) {
        if (isUpdating) {
            // Determinate as soon as the batch reports where it is, so the ring fills across the whole
            // run; indeterminate otherwise, which is what it always was.
            val trackColor = onAccent.copy(alpha = PROGRESS_TRACK_ALPHA)
            if (batch != null) {
                CircularWavyProgressIndicator(
                    progress = { batch.overallFraction },
                    color = onAccent,
                    trackColor = trackColor,
                    // Its own layer, so its every frame doesn't draw the button again (see LoadingBar).
                    modifier = Modifier.size(20.dp).graphicsLayer(),
                )
            } else {
                CircularWavyProgressIndicator(
                    color = onAccent,
                    trackColor = trackColor,
                    modifier = Modifier.size(20.dp).graphicsLayer(),
                )
            }
        } else {
            Icon(imageVector = Icons.Filled.Download, contentDescription = null)
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = when {
                // "Updating 2/7 · 34 % · Cancel": how many apps are done of how many, how far the whole
                // batch has come, and that tapping stops it. Done rather than the one it is on: several
                // download at once, and "1/3 · 89 %" read as going nowhere. Built from labels already
                // translated for these states plus plain numbers, so no new string has to be written for
                // every locale.
                isUpdating && batch != null ->
                    "${stringResource(R.string.updating_all)}  " +
                        "${batch.finished}/${batch.count}  ·  ${batch.overallPercent} %  ·  " +
                        stringResource(R.string.cancel)

                isUpdating ->
                    "${stringResource(R.string.updating_all)}  ·  ${stringResource(R.string.cancel)}"

                else -> stringResource(R.string.update_all_FORMAT, count)
            },
            // On one line whatever the counts reach, shrunk rather than wrapped, its figures all as wide
            // so the label doesn't shift sideways as they tick up.
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            autoSize = shrinkToFit(MaterialTheme.typography.titleMedium.fontSize),
        )
    }
}

@Composable
fun SearchBar(
    state: TextFieldState,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressedTransition = updateTransition(isPressed)
    val pressedScale by pressedTransition.animateFloat(label = "pressedScale") { isPressed ->
        if (isPressed) 0.97F else 1F
    }
    val pressedShape by pressedTransition.animateDp(label = "pressedShape") { isPressed ->
        if (isPressed) 20.dp else 32.dp
    }
    val searchTyping = rememberTvTyping()
    BasicTextField(
        state = state,
        lineLimits = TextFieldLineLimits.SingleLine,
        textStyle = LocalTextStyle.current,
        interactionSource = interactionSource,
        onKeyboardAction = { searchTyping.stop() },
        readOnly = searchTyping.readOnly,
        modifier = Modifier.tvTypeOnOk(searchTyping)
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .graphicsLayer {
                clip = true
                shape = RoundedCornerShape(pressedShape)
                scaleX = pressedScale
                scaleY = pressedScale
            }
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .then(modifier),
        decorator = {
            Box(
                modifier = Modifier.padding(vertical = 16.dp, horizontal = 24.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                val isFocused by interactionSource.collectIsFocusedAsState()
                if (state.text.isEmpty()) {
                    val colors = TextFieldDefaults.colors()
                    val color by animateColorAsState(
                        if (!isFocused) {
                            colors.focusedPlaceholderColor
                        } else {
                            colors.unfocusedPlaceholderColor
                        },
                    )
                    Text(
                        text = stringResource(R.string.search),
                        color = color,
                    )
                }
                it()
            }
        },
    )
}

/**
 * The header turned into a search field: a back arrow (folds it away) + a full-width input that
 * auto-focuses so the keyboard opens immediately.
 */
/** The home bars (main + search) are a little taller than the other screens' compact [AccentBarHeight]
 *  so the home logo + wordmark have room to be prominent. Shared by both so toggling search doesn't
 *  change the bar height. */
private val HomeBarHeight = 64.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SearchTopBar(
    state: TextFieldState,
    onClose: () -> Unit,
    contentFocusRequester: FocusRequester,
) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    // Auto-focus (open the keyboard) only for a fresh search, i.e. when there's no query yet. Coming
    // back to results that already hold a query leaves the field inactive, so reopening the screen (e.g.
    // returning from an app) doesn't pop the keyboard up again — the typed text stays visible and the
    // user taps the field to edit it.
    LaunchedEffect(Unit) { if (state.text.isEmpty()) focusRequester.requestFocus() }
    TopAppBar(
        colors = accentTopAppBarColors(),
        expandedHeight = HomeBarHeight,
        // "Down" from the search field drops into the results below (no tabs while searching).
        modifier = Modifier.tvDpadDownTo(contentFocusRequester),
        navigationIcon = {
            IconButton(
                onClick = onClose,
                modifier = if (LocalIsTelevision.current) {
                    Modifier.size(48.dp).tvFocusScale()
                } else {
                    Modifier
                },
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cancel),
                )
            }
        },
        title = {
            val searchTyping = rememberTvTyping()
            BasicTextField(
                state = state,
                lineLimits = TextFieldLineLimits.SingleLine,
                // On the accent-coloured bar the text/cursor must contrast with it, not use on-surface.
                textStyle = LocalTextStyle.current.copy(color = LocalOnAccentBarColor.current),
                cursorBrush = SolidColor(LocalOnAccentBarColor.current),
                // The keyboard's "search" key just dismisses the keyboard (results already filter live);
                // the query stays so the user sees what they searched.
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                onKeyboardAction = {
                    searchTyping.stop()
                    focusManager.clearFocus()
                },
                readOnly = searchTyping.readOnly,
                modifier = Modifier.tvTypeOnOk(searchTyping)
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                decorator = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (state.text.isEmpty()) {
                            Text(
                                text = stringResource(R.string.search),
                                color = LocalOnAccentBarColor.current.copy(alpha = 0.7f),
                            )
                        }
                        inner()
                    }
                },
            )
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AppListTopBar(
    onSync: () -> Unit,
    contentFocusRequester: FocusRequester,
    // Read only by the menu itself, so opening it recomposes the menu and not the whole header.
    overflowExpanded: () -> Boolean,
    onOverflowExpandedChange: (Boolean) -> Unit,
    searchExpanded: Boolean,
    onToggleSearch: () -> Unit,
    searchState: TextFieldState,
    tvOnly: Boolean,
    onToggleTvOnly: () -> Unit,
    showDiagnosticsButton: Boolean,
    title: @Composable () -> Unit,
) {
    // QKSMS-style reveal: the main bar stays put and, on tapping the magnifier, the search field
    // unrolls over it from the right edge (width growing leftward), and rolls back the same way. The
    // main bar underneath stays fully opaque, so the header never flashes the white background the way
    // a cross-fade did.
    Box {
        AppListMainTopBar(
            onSync = onSync,
            onToggleSearch = onToggleSearch,
            tvOnly = tvOnly,
            onToggleTvOnly = onToggleTvOnly,
            showDiagnosticsButton = showDiagnosticsButton,
            overflowExpanded = overflowExpanded,
            onOverflowExpandedChange = onOverflowExpandedChange,
            title = title,
        )
        AnimatedVisibility(
            visible = searchExpanded,
            modifier = Modifier.align(Alignment.TopEnd),
            enter = expandHorizontally(animationSpec = tween(300), expandFrom = Alignment.End),
            exit = shrinkHorizontally(animationSpec = tween(300), shrinkTowards = Alignment.End),
        ) {
            SearchTopBar(
                state = searchState,
                onClose = onToggleSearch,
                contentFocusRequester = contentFocusRequester,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AppListMainTopBar(
    onSync: () -> Unit,
    onToggleSearch: () -> Unit,
    tvOnly: Boolean,
    onToggleTvOnly: () -> Unit,
    showDiagnosticsButton: Boolean,
    overflowExpanded: () -> Boolean,
    onOverflowExpandedChange: (Boolean) -> Unit,
    title: @Composable () -> Unit,
) {
    // The three action buttons sat edge-to-edge on a tablet's much wider bar, and the overflow menu
    // looked tiny against all that width — both made mis-taps easy. Phones (the vast majority of
    // devices) are completely untouched.
    val isTablet = !LocalIsTelevision.current && LocalConfiguration.current.screenWidthDp >= 600
    val buttonSpacing = if (isTablet) 16.dp else 4.dp
    TopAppBar(
        colors = accentTopAppBarColors(),
        expandedHeight = HomeBarHeight,
        title = title,
        actions = {
            // The test and debug builds only: the log a person reproducing a bug sends back.
            if (showDiagnosticsButton) {
                var showDiagnostics by remember { mutableStateOf(false) }
                IconButton(
                    onClick = { showDiagnostics = true },
                    modifier = Modifier
                        .then(
                            if (LocalIsTelevision.current) {
                                Modifier.size(48.dp)
                            } else {
                                Modifier.size(smallContainerSize(Narrow))
                            },
                        )
                        .tvFocusScale(),
                ) {
                    Icon(
                        painterResource(R.drawable.ic_bug_report),
                        contentDescription = stringResource(R.string.diagnostics_title),
                    )
                }
                if (showDiagnostics) DiagnosticLogDialog(onDismiss = { showDiagnostics = false })
                Spacer(Modifier.width(buttonSpacing))
            }
            IconButton(
                onClick = onToggleSearch,
                modifier = Modifier
                    // TV: a square button so the focus halo is a clean circle (the narrow expressive
                    // size makes it an oval); the focused icon also scales up. Unchanged on touch.
                    .then(
                        if (LocalIsTelevision.current) {
                            Modifier.size(48.dp)
                        } else {
                            Modifier.size(smallContainerSize(Narrow))
                        },
                    )
                    .tvFocusScale(),
            ) {
                Icon(
                    painterResource(R.drawable.ic_tabler_search),
                    contentDescription = stringResource(R.string.search),
                )
            }
            Spacer(Modifier.width(buttonSpacing))
            IconButton(
                onClick = onSync,
                modifier = Modifier
                    // TV: a square button so the focus halo is a clean circle (the narrow expressive
                    // size makes it an oval); the focused icon also scales up. Unchanged on touch.
                    .then(
                        if (LocalIsTelevision.current) {
                            Modifier.size(48.dp)
                        } else {
                            Modifier.size(smallContainerSize(Narrow))
                        },
                    )
                    .tvFocusScale(),
            ) {
                Icon(
                    painterResource(R.drawable.ic_tabler_refresh),
                    contentDescription = stringResource(R.string.sync),
                )
            }
            // TV only: narrow every list (Available/Installed/Updates/External) down to apps actually
            // made for TV (see AppListViewModel's tvOnly/tvPackageNames) — a real toggle, not a one-way
            // filter, so the couch user can flip back to the full catalogue just as easily. A
            // FilledIconToggleButton (not a plain IconButton) so the "on" state reads at a glance from
            // across the room, the same way the tab row's own selection does. Never shown off TV: touch
            // already has the favourites filter for narrowing the list, and TV-compatibility isn't a
            // remotely useful axis to filter by with a mouse/finger.
            if (LocalIsTelevision.current) {
                Spacer(Modifier.width(buttonSpacing))
                FilledIconToggleButton(
                    checked = tvOnly,
                    onCheckedChange = { onToggleTvOnly() },
                    modifier = Modifier.size(48.dp).tvFocusScale(),
                ) {
                    Icon(
                        imageVector = Icons.Default.Tv,
                        contentDescription = stringResource(R.string.tv_apps_only),
                    )
                }
            }
            Spacer(Modifier.width(buttonSpacing))
            // Overflow: the less-used destinations (favourites, repositories, settings) live in the
            // top sheet it opens, so the header stays uncluttered.
            HomeMenuButton(
                expanded = overflowExpanded,
                onExpandedChange = onOverflowExpandedChange,
            )
            Spacer(Modifier.width(buttonSpacing))
        },
    )
}

/** The home screen's overflow button, opening and closing [HomeMenuSheet]: [expanded] is read on a tap only. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HomeMenuButton(
    expanded: () -> Boolean,
    onExpandedChange: (Boolean) -> Unit,
) {
    IconButton(
        onClick = { onExpandedChange(!expanded()) },
        modifier = Modifier
            // TV: a square button so the focus halo is a clean circle (the narrow expressive
            // size makes it an oval); the focused icon also scales up. Unchanged on touch.
            .then(
                if (LocalIsTelevision.current) {
                    Modifier.size(48.dp)
                } else {
                    Modifier.size(smallContainerSize(Narrow))
                },
            )
            .tvFocusScale(),
    ) {
        Icon(
            Icons.Filled.MoreVert,
            contentDescription = stringResource(R.string.more_options),
        )
    }
}

/** What the overflow button opens: the less-used destinations, each closing the sheet on its way. */
@Composable
private fun ColumnScope.HomeMenuSheet(
    onCustomiseExplore: () -> Unit,
    onNavigateToRepos: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onClose: () -> Unit,
) {
    ActionSettingItem(
        title = stringResource(R.string.explore_carousels_title),
        description = stringResource(R.string.explore_carousels_DESC),
        onClick = {
            onClose()
            onCustomiseExplore()
        },
        icon = rememberVectorPainter(Icons.Filled.ViewCarousel),
    )
    ActionSettingItem(
        title = stringResource(R.string.repositories),
        description = stringResource(R.string.home_menu_repositories_summary),
        onClick = {
            onClose()
            onNavigateToRepos()
        },
        icon = painterResource(R.drawable.ic_tabler_box),
    )
    ActionSettingItem(
        title = stringResource(R.string.settings),
        description = stringResource(R.string.home_menu_settings_summary),
        onClick = {
            onClose()
            onNavigateToSettings()
        },
        icon = painterResource(R.drawable.ic_tabler_settings),
    )
}

@Composable
private fun ExternalTabEmpty() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.external_empty_tab),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** Emits the inline-expanded app tiles for a Discover category, lazily, when it's expanded — the same
 *  tiles as everywhere else, flowing into the grid below the category header — then, when the category
 *  holds more than those, a "see all" opening the whole of it ([onSeeAll]). */
private fun LazyGridScope.expandedAppItems(
    key: String,
    expandedSections: Set<String>,
    expandedSectionApps: Map<String, CategoryPreview>,
    installedPackages: Set<String>,
    onAppClick: (String) -> Unit,
    onSeeAll: () -> Unit,
    restoreFocusId: String?,
    restoreRequester: FocusRequester,
) {
    if (key !in expandedSections) return
    val preview = expandedSectionApps[key]
    items(
        items = preview?.apps.orEmpty(),
        key = { "exp-$key-${it.appId}" },
        contentType = { "app-tile" },
    ) { app ->
        CatalogAppTile(
            app = app,
            isInstalled = app.packageName.name in installedPackages,
            onClick = { onAppClick(app.packageName.name) },
            modifier = Modifier.restoreFocusTarget(
                restoreFocusId == "app:${app.packageName.name}",
                restoreRequester,
            ),
        )
    }
    if (preview?.hasMore == true) {
        item(span = { GridItemSpan(maxLineSpan) }, key = "exp-$key-see-all", contentType = "see-all") {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                TextButton(onClick = onSeeAll, modifier = Modifier.tvFocusScale()) {
                    Text(stringResource(R.string.discover_see_all))
                }
            }
        }
    }
}

/** Emits the inline-expanded tiles for the "Recommended by Victor-root" pseudo-category, lazily,
 *  when it's expanded: mirrors [expandedAppItems], but for [FavouriteApp] (catalogue or external)
 *  instead of [AppMinimal] alone, since three of the recommended apps are external sources. */
private fun LazyGridScope.recommendedVictorAppItems(
    expandedSections: Set<String>,
    apps: List<FavouriteApp>,
    installedPackages: Set<String>,
    externalInstalledKeys: Set<String>,
    onAppClick: (String) -> Unit,
    onExternalAppClick: (String) -> Unit,
    restoreFocusId: String?,
    restoreRequester: FocusRequester,
) {
    if (RECOMMENDED_VICTOR_KEY !in expandedSections) return
    items(
        items = apps,
        key = { "exp-recommended-${it.key}" },
        contentType = { if (it is FavouriteApp.Catalogue) "app-tile" else "ext-tile" },
    ) { entry ->
        when (entry) {
            is FavouriteApp.Catalogue -> CatalogAppTile(
                app = entry.app,
                isInstalled = entry.app.packageName.name in installedPackages,
                onClick = { onAppClick(entry.app.packageName.name) },
                modifier = Modifier.restoreFocusTarget(
                    restoreFocusId == "app:${entry.app.packageName.name}",
                    restoreRequester,
                ),
            )
            is FavouriteApp.External -> ExternalAppTile(
                app = entry.app,
                isInstalled = entry.app.key in externalInstalledKeys,
                onClick = { onExternalAppClick(entry.app.key) },
                modifier = Modifier.restoreFocusTarget(
                    restoreFocusId == "ext:${entry.app.key}",
                    restoreRequester,
                ),
            )
        }
    }
}

/** Attaches [requester] to this element only when [matches] (the tile the user last opened, so focus
 *  returns to it). A plain `this` otherwise. Not private: also used by [DiscoverCarousel] in
 *  DiscoverHome.kt, so a carousel tile can be re-targeted on return from its detail screen too. */
fun Modifier.restoreFocusTarget(matches: Boolean, requester: FocusRequester): Modifier =
    if (matches) focusRequester(requester) else this

/** "Categories" heading above the categories list. */
@Composable
private fun CategoriesTitle() {
    Text(
        text = stringResource(R.string.categories),
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

/** The localized title for a "see all" page: a curated carousel's, or a category's own name. */
@Composable
private fun sectionTitle(key: String?, categories: List<CatalogCategory>): String =
    key?.let { curatedCarouselTitle(it) } ?: categories.firstOrNull { it.defaultName == key }?.name.orEmpty()

/** Header for a carousel "see all" page: a back arrow that returns to the Discover home + the title. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SectionTopBar(
    title: String,
    onBack: () -> Unit,
    contentFocusRequester: FocusRequester,
    actions: @Composable RowScope.() -> Unit = {},
) {
    TopAppBar(
        colors = accentTopAppBarColors(),
        expandedHeight = AccentBarHeight,
        // No tabs on a section page, so "down" from the back arrow drops straight into the content.
        modifier = Modifier.tvDpadDownTo(contentFocusRequester),
        navigationIcon = {
            IconButton(
                onClick = onBack,
                modifier = if (LocalIsTelevision.current) {
                    Modifier.size(48.dp).tvFocusScale()
                } else {
                    Modifier
                },
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cancel),
                )
            }
        },
        title = { Text(title) },
        actions = actions,
    )
}

/** The favourites full page's sort control: an icon button that opens a menu of [FavouritesSortOrder]
 *  options, the current one checked. Selecting one applies immediately and closes the menu, and never
 *  affects the carousel, only this page (see AppListViewModel.favouritesSortOrder). */
@Composable
private fun FavouritesSortMenu(
    sortOrder: FavouritesSortOrder,
    onSortOrderChange: (FavouritesSortOrder) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(
            onClick = { expanded = true },
            modifier = if (LocalIsTelevision.current) Modifier.size(48.dp).tvFocusScale() else Modifier,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_tabler_sort),
                contentDescription = stringResource(R.string.sort),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            FavouritesSortOrder.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(stringResource(option.labelRes)) },
                    onClick = {
                        onSortOrderChange(option)
                        expanded = false
                    },
                    trailingIcon = if (option == sortOrder) {
                        { Icon(Icons.Filled.Check, contentDescription = null) }
                    } else {
                        null
                    },
                )
            }
        }
    }
}

private val FavouritesSortOrder.labelRes: Int
    get() = when (this) {
        FavouritesSortOrder.NAME -> R.string.name
        FavouritesSortOrder.FAVOURITED_AT -> R.string.date_favourited
        FavouritesSortOrder.INSTALLED_AT -> R.string.date_installed
    }

/** Says that background activity isn't allowed, and takes the user to where it is. */
@Composable
private fun BackgroundActivityBanner(onDismiss: () -> Unit) {
    val context = LocalContext.current
    InfoBanner(
        title = stringResource(R.string.background_activity_missing_title),
        description = stringResource(backgroundActivityHint()),
        onClick = context::openBackgroundActivitySettings,
        onDismiss = onDismiss,
    )
}

/**
 * Says that background checks seem to have stopped, and offers what can be done: allowing background
 * activity, or, once that is done on a phone where it can be read, the conditions chosen in Settings,
 * since a phone that never meets them looks just the same from here.
 */
@Composable
private fun BackgroundChecksBanner(onOpenSettings: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(context.isIgnoreBatteryEnabled()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { allowed = context.isIgnoreBatteryEnabled() }
    val ownControls = hasOwnBackgroundControls()
    InfoBanner(
        title = stringResource(R.string.background_checks_stalled_title),
        description = stringResource(
            when {
                ownControls -> R.string.welcome_background_hint_app_page
                allowed -> R.string.background_checks_stalled_conditions
                else -> R.string.background_checks_stalled_allow
            },
        ),
        onClick = if (allowed && !ownControls) onOpenSettings else context::openBackgroundActivitySettings,
        onDismiss = onDismiss,
    )
}

/** A tab picked rather than swiped to: how long the pages take to fade out, then in, and how long the
 *  tab pill takes to glide over. */
private const val TAB_FADE_OUT_MS = 100
private const val TAB_FADE_IN_MS = 200
private const val TAB_PILL_MS = 300

/** How long the Updates tab's "Update all" button takes to fade out with the last update, or in with the first. */
private const val UPDATE_ALL_FADE_MS = 250

/** The share of the button's content colour its progress ring's track takes, on the accent. */
private const val PROGRESS_TRACK_ALPHA = 0.3f
