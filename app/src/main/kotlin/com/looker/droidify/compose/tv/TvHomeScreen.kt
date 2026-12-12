package com.looker.droidify.compose.tv

import android.app.Activity
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Arrangement.spacedBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.looker.droidify.BuildConfig
import com.looker.droidify.R
import com.looker.droidify.compose.appList.AppListViewModel
import com.looker.droidify.compose.appList.AppRow
import com.looker.droidify.compose.appList.AppMinimalIcon
import com.looker.droidify.compose.appList.AppTab
import com.looker.droidify.compose.appList.FollowedApp
import com.looker.droidify.compose.appList.InstalledAppIcon
import com.looker.droidify.compose.appList.PendingAppListTab
import com.looker.droidify.compose.appList.RepoApps
import com.looker.droidify.compose.appList.SECTION_FAVOURITES
import com.looker.droidify.compose.appList.SECTION_MOST_DOWNLOADED
import com.looker.droidify.compose.appList.SECTION_RECENTLY_UPDATED
import com.looker.droidify.compose.appList.SECTION_ROOT
import com.looker.droidify.compose.appList.SECTION_SHIZUKU
import com.looker.droidify.compose.appList.SECTION_WHATS_NEW
import com.looker.droidify.compose.appList.UPDATE_ALL_FADE_MS
import com.looker.droidify.compose.appList.UpToDateState
import com.looker.droidify.compose.appList.UpdateAllButton
import com.looker.droidify.compose.appList.UpdatingApps
import com.looker.droidify.compose.appList.followedApps
import com.looker.droidify.compose.appList.rememberCarouselState
import com.looker.droidify.compose.appList.rememberUpToDateEntrance
import com.looker.droidify.compose.appList.restoreFocusTarget
import com.looker.droidify.compose.components.CatalogOfflineState
import com.looker.droidify.compose.components.InstalledCheck
import com.looker.droidify.compose.components.NoSourcesState
import com.looker.droidify.compose.components.Skeleton
import com.looker.droidify.compose.components.TvOverscan
import com.looker.droidify.compose.components.UpdateRingIcon
import com.looker.droidify.compose.components.animatedBackground
import com.looker.droidify.compose.components.rememberTvTyping
import com.looker.droidify.compose.components.tvActionFocusScale
import com.looker.droidify.compose.components.tvBringIntoViewOnFocus
import com.looker.droidify.compose.components.tvFocusScale
import com.looker.droidify.compose.components.tvTypeOnOk
import com.looker.droidify.compose.components.EMPTY_STATE_EXIT_MS
import com.looker.droidify.compose.components.rememberDepartures
import com.looker.droidify.compose.components.rememberEmptyStateExit
import com.looker.droidify.compose.components.updateDeparture
import com.looker.droidify.compose.deviceApp.DeviceApp
import com.looker.droidify.compose.deviceApp.DeviceAppsHeading
import com.looker.droidify.compose.externalApps.ExternalAppIcon
import com.looker.droidify.compose.externalApps.ExternalAppsViewModel
import com.looker.droidify.compose.externalApps.WebViewWarmUp
import com.looker.droidify.compose.settings.components.InfoBanner
import com.looker.droidify.compose.settings.components.WarningBanner
import com.looker.droidify.data.model.AppMinimal
import com.looker.droidify.data.model.CatalogCategory
import com.looker.droidify.external.ExternalApp
import com.looker.droidify.external.shownOnExternalTab
import com.looker.droidify.utility.diagnostics.DiagnosticLog
import com.looker.droidify.work.BatchUpdateProgress
import kotlin.time.Duration
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type

/** Which content the couch/remote home is showing. Driven entirely by the left rail; unlike the phone
 *  build these aren't swipeable tabs but discrete destinations, one D-pad move apart. */
private enum class TvSection { EXPLORE, INSTALLED, UPDATES, EXTERNAL, SEARCH }

/**
 * The Android TV home — a completely separate presentation from the phone [com.looker.droidify.compose
 * .appList.AppListScreen], built for a 10-foot screen and a D-pad: a slim left navigation rail and a
 * content area of Google-Play-TV-style carousels (Explore) and grids (Installed / Updates / External /
 * Search). Reuses the existing [AppListViewModel] / [ExternalAppsViewModel] verbatim — this is pure
 * presentation, no new business logic — and the shared icon loaders so apps look identical to the phone
 * build. Never composed off TV (the navigation layer picks the phone screen there), so it carries no
 * `isTelevision` guards of its own.
 */
@OptIn(FlowPreview::class)
@Composable
fun TvHomeScreen(
    viewModel: AppListViewModel,
    onAppClick: (String) -> Unit,
    onExternalAppClick: (String) -> Unit,
    onDeviceAppClick: (String) -> Unit,
    onNavigateToRepos: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onFixGithubToken: () -> Unit,
) {
    val externalViewModel: ExternalAppsViewModel = hiltViewModel()

    val newApps by viewModel.newApps.collectAsStateWithLifecycle()
    val favouriteApps by viewModel.favouriteApps.collectAsStateWithLifecycle()
    val recentlyUpdatedApps by viewModel.recentlyUpdatedApps.collectAsStateWithLifecycle()
    val mostDownloadedApps by viewModel.mostDownloadedApps.collectAsStateWithLifecycle()
    val tvApps by viewModel.tvApps.collectAsStateWithLifecycle()
    val allTvApps by viewModel.allTvApps.collectAsStateWithLifecycle()
    val ownRepositoryApps by viewModel.ownRepositoryApps.collectAsStateWithLifecycle()
    val tvAppRows by viewModel.tvAppRows.collectAsStateWithLifecycle()
    val shizukuApps by viewModel.shizukuApps.collectAsStateWithLifecycle()
    val rootApps by viewModel.rootApps.collectAsStateWithLifecycle()
    val exploreCarousels by viewModel.exploreCarousels.collectAsStateWithLifecycle()
    val categoryCarousels by viewModel.categoryCarousels.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val updatableApps by viewModel.updatableApps.collectAsStateWithLifecycle()
    val updatesCount by viewModel.updatesCount.collectAsStateWithLifecycle()
    // The same answer as the catalogue half and the notification: see AppListViewModel.updates.
    val externalUpdates by viewModel.externalUpdates.collectAsStateWithLifecycle()
    val isUpdatingAll by viewModel.isUpdatingAll.collectAsStateWithLifecycle()
    val updatingPackages by viewModel.updatingPackages.collectAsStateWithLifecycle()
    val batchUpdate by viewModel.batchUpdate.collectAsStateWithLifecycle()
    val installingPackages by viewModel.installingPackages.collectAsStateWithLifecycle()
    val externalInstallStates by externalViewModel.installStates.collectAsStateWithLifecycle()
    val updating = remember(updatingPackages, batchUpdate, installingPackages, externalInstallStates) {
        UpdatingApps(updatingPackages, batchUpdate, installingPackages, externalInstallStates)
    }
    val displayedApps by viewModel.displayedApps.collectAsStateWithLifecycle()
    val installedVersionNames by viewModel.installedVersionNames.collectAsStateWithLifecycle()
    val externallyInstalled by viewModel.externallyInstalledPackages.collectAsStateWithLifecycle()

    val favouriteExternalApps by externalViewModel.favouriteApps.collectAsStateWithLifecycle()
    val recentlyUpdatedExternalApps by externalViewModel.recentlyUpdatedApps.collectAsStateWithLifecycle()
    val isRefreshingExternal by externalViewModel.isRefreshing.collectAsStateWithLifecycle()
    val externalInstalledKeys by externalViewModel.installedKeys.collectAsStateWithLifecycle()
    val installedExternalApps by externalViewModel.installedApps.collectAsStateWithLifecycle()
    val showDeviceApps by viewModel.showDeviceApps.collectAsStateWithLifecycle()
    val showSystemApps by viewModel.showSystemApps.collectAsStateWithLifecycle()
    val deviceApps by viewModel.deviceApps.collectAsStateWithLifecycle()
    // The Installed grid's external half. A package the catalogue half already lists stays its tile
    // alone, which opens the source's page when the source is what installed it (openInstalled).
    val installedExternalOnly = remember(installedExternalApps, installedApps) {
        val listed = installedApps.mapTo(HashSet()) { it.packageName.name }
        installedExternalApps.filter { it.packageName !in listed }
    }
    // Kept here rather than in TvExternalSection: it reads false until its first emission, so collecting
    // it only on entering the section would flash the no-token banner each time.
    val hasGithubToken by externalViewModel.hasGithubToken.collectAsStateWithLifecycle()
    // The TV-only filter (shared engine with the phone: viewModel.tvOnly / toggleTvOnly). It already
    // narrows the catalogue lists — Installed / Updates / Search all derive from the same filtered
    // appsState — so here it only additionally gates Explore (to the TV carousel) and the External grid.
    val tvOnly by viewModel.tvOnly.collectAsStateWithLifecycle()

    // Cold-start loader. On a fresh install the catalogue is empty and a first sync runs in the
    // background; without this the home just sat black (empty carousels), looking crashed. [catalogReady]
    // latches once the first sync has finished with apps present — on later launches the catalogue is
    // already populated so it latches immediately and the loader never shows. [firstSyncFromEmpty] tells a
    // genuine cold start (empty when the sync began) apart from a routine background sync on a later
    // launch, which must show the populated catalogue rather than the loader. Mirrors the phone screen,
    // [catalogEmpty] included: it is null until the database has answered, so a catalogue merely not
    // read yet is never mistaken for an empty one.
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val syncFraction by viewModel.syncFraction.collectAsStateWithLifecycle()
    val catalogEmpty by viewModel.catalogEmpty.collectAsStateWithLifecycle()
    val noRepositoryEnabled by viewModel.noRepositoryEnabled.collectAsStateWithLifecycle()
    // Remembered across launches: the catalogue was ready once, so a later cold start goes straight to the
    // home instead of waiting on the database to say it isn't empty, which on a slow television is long
    // enough to show the loader at every start.
    val launchPrefs = LocalContext.current.getSharedPreferences(TV_HOME_PREFS, Context.MODE_PRIVATE)
    var catalogReady by rememberSaveable { mutableStateOf(launchPrefs.getBoolean(KEY_CATALOG_READY, false)) }
    var firstSyncFromEmpty by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(isSyncing, catalogEmpty) {
        if (catalogReady) return@LaunchedEffect
        if (isSyncing && catalogEmpty == true) firstSyncFromEmpty = true
        if (firstSyncFromEmpty) {
            if (!isSyncing && catalogEmpty == false) catalogReady = true
        } else if (catalogEmpty == false) {
            catalogReady = true
        }
        if (catalogReady) launchPrefs.edit().putBoolean(KEY_CATALOG_READY, true).apply()
    }
    // The External tab loads its own data (not the F-Droid catalogue), so it's never behind this loader.
    // No repository switched on and nothing in the catalogue: no first sync is coming, so the loader
    // below would spin for ever. A state of its own says what to do instead.
    val noSources = noRepositoryEnabled && catalogEmpty == true
    val catalogLoading = !catalogReady && catalogEmpty != false && !noSources
    // Nothing to list and no connection to fetch it with: the loader above would otherwise spin for as
    // long as the network stayed off, promising something that cannot arrive. Same answer as the phone.
    val isOffline by viewModel.isOffline.collectAsStateWithLifecycle()
    val catalogOffline = isOffline && catalogEmpty == true
    // Drives the sync rail button's own text-or-progress-bar swap (see TvRailButton's labelContent
    // below), same signal and same suppression during the cold-start loader as the phone header's.
    val tvSyncing = (isSyncing || isRefreshingExternal) && !catalogLoading

    LaunchedEffect(Unit) {
        externalViewModel.refresh()
        externalViewModel.refreshInstalled()
    }
    val context = LocalContext.current

    val installedPackages = remember(installedVersionNames) { installedVersionNames.keys }

    // rememberSaveable (not remember) so the section survives leaving the composition — navigating into
    // a detail screen and back would otherwise reset the home to Explore instead of the tab you left.
    var section by rememberSaveable(
        stateSaver = Saver(save = { it.name }, restore = { TvSection.valueOf(it) }),
    ) { mutableStateOf(TvSection.EXPLORE) }
    val contentFocus = remember { FocusRequester() }

    // Focus restoration: the id ("app:pkg" / "ext:key") of the card the user last opened, saved so that
    // returning from its detail screen lands the remote back on that exact card instead of the first one.
    // Cleared when switching tabs (a card from another section shouldn't be restored).
    var restoreFocusId by rememberSaveable { mutableStateOf<String?>(null) }
    val restoreRequester = remember { FocusRequester() }
    val openApp: (String) -> Unit = { pkg -> restoreFocusId = "app:$pkg"; onAppClick(pkg) }
    val openExternal: (String) -> Unit = { key -> restoreFocusId = "ext:$key"; onExternalAppClick(key) }
    val openDevice: (String) -> Unit = { pkg -> restoreFocusId = "device:$pkg"; onDeviceAppClick(pkg) }
    // A carousel's card also names its row: one app is often in several rows, and focus went back to
    // its card in the first of them rather than in the row it was opened from.
    val openAppInRow: (String, String) -> Unit = { row, pkg ->
        restoreFocusId = rowFocusId(row, "app:$pkg")
        onAppClick(pkg)
    }
    val openExternalInRow: (String, String) -> Unit = { row, key ->
        restoreFocusId = rowFocusId(row, "ext:$key")
        onExternalAppClick(key)
    }
    // The Installed section lists what is on the device, so a package installed from a tracked source
    // rather than from the catalogue opens that source's page (see externallyInstalledPackages). Only
    // there: everywhere else a catalogue tile is the catalogue's own entry, and opens exactly that.
    val openInstalled: (String) -> Unit = { pkg ->
        // The tile that was opened is this section's own catalogue tile whichever page it leads to, so
        // that is what focus comes back to.
        restoreFocusId = "app:$pkg"
        val externalKey = externallyInstalled[pkg]
        if (externalKey != null) onExternalAppClick(externalKey) else onAppClick(pkg)
    }

    // Same "sync everything" as the phone's sync button and "Check now": the catalogue's own worker
    // plus a forced external-sources refresh.
    val syncEverything = remember(viewModel, externalViewModel) {
        {
            viewModel.sync()
            externalViewModel.refresh(force = true)
        }
    }
    val lastUpdateCheck by viewModel.lastUpdateCheck.collectAsStateWithLifecycle()
    val updateCheckInterval by viewModel.updateCheckInterval.collectAsStateWithLifecycle()
    val followedApps = remember(installedApps, installedExternalApps) {
        followedApps(installedApps, installedExternalApps)
    }

    val railFocus = remember { FocusRequester() }
    var railFocused by remember { mutableStateOf(false) }
    // A cold start puts the focus on the rail's Search button, and keeps it there until the remote is first
    // used (any key), so the home finishing its content does not move it to a card under the user's thumb.
    val searchFocus = remember { FocusRequester() }
    var landOnSearch by rememberSaveable { mutableStateOf(true) }
    // Whether Explore currently leads with the favourites carousel (see TvExplore) instead of "Made for
    // TV"/whatever else is first. Comes from a different source (settingsRepository's favourites store)
    // than catalogLoading (the catalogue sync) below, so it can still be a beat behind even once
    // catalogLoading is already ready. Most visible on a warm reopen, where catalogLoading is true from
    // the previous launch and the effect below fires immediately. Read via snapshotFlow just below
    // (not a plain captured val) specifically so that wait can observe it actually settle rather than
    // the single stale snapshot a suspended coroutine would otherwise see for the rest of its run.
    val hasFavourites = favouriteApps.isNotEmpty() || favouriteExternalApps.isNotEmpty()
    // An intent asking for a particular tab (the "updates available" notification), read once and
    // cleared, same as the phone screen does. Clears the focus-restore target for the same reason the
    // rail does when it switches section: the card being restored belongs to the section being left.
    val requestedTab by PendingAppListTab.pending.collectAsStateWithLifecycle()
    LaunchedEffect(requestedTab) {
        val tab = requestedTab ?: return@LaunchedEffect
        restoreFocusId = null
        section = when (tab) {
            AppTab.AVAILABLE -> TvSection.EXPLORE
            AppTab.INSTALLED -> TvSection.INSTALLED
            AppTab.UPDATES -> TvSection.UPDATES
            AppTab.EXTERNAL -> TvSection.EXTERNAL
        }
        PendingAppListTab.clear()
    }
    // Focus on the rail stays there when a section is chosen or its content has finished loading: the
    // remote goes into the content when its user does, not when the content happens to be ready. When it
    // sits anywhere else (a section asked for by a notification, the search field) it is handed to the
    // content, so the remote lands on a card instead of nowhere. During the cold-start loader the content
    // has nothing focusable, so focus is parked on the rail instead — Android TV must always have a focused element
    // or the first remote press ANRs the app. On return from a detail screen we first try to restore the
    // exact card that was opened (restoreRequester is attached to it), falling back to the section content.
    // Explore shows placeholder rows, as focusless as the loader, while what goes in them is read: the
    // TV-only rows until their first ones are built, the plain carousels until one has something. Only for
    // a catalogue known to hold apps (catalogEmpty), so an empty one is not left on placeholders for ever.
    val exploreLoading = section == TvSection.EXPLORE && !catalogLoading && catalogEmpty != true && if (tvOnly) {
        tvAppRows == null
    } else {
        newApps.isEmpty() && recentlyUpdatedApps.isEmpty() && favouriteApps.isEmpty() &&
            ownRepositoryApps.isEmpty() && tvApps.isEmpty() && mostDownloadedApps.isEmpty()
    }
    // Once the home has its content and its icons have had their turn, so it doesn't compete with the first
    // screen of the run: loading the WebView engine is heavy for a slow television's processor.
    LaunchedEffect(catalogLoading, exploreLoading) {
        if (catalogLoading || exploreLoading) return@LaunchedEffect
        delay(WEBVIEW_WARM_UP_DELAY_MS)
        WebViewWarmUp.run(context.applicationContext)
    }
    LaunchedEffect(section, catalogLoading, exploreLoading) {
        if (landOnSearch && restoreFocusId == null) {
            runCatching { searchFocus.requestFocus() }
            return@LaunchedEffect
        }
        if (catalogLoading && section != TvSection.EXTERNAL || exploreLoading) {
            runCatching { railFocus.requestFocus() }
            return@LaunchedEffect
        }
        if (restoreFocusId != null) {
            repeat(10) { attempt ->
                // Done only when the card actually took the focus: a request it refused used to count as
                // done too, and left the focus nowhere.
                if (runCatching { restoreRequester.requestFocus() }.getOrDefault(false)) {
                    if (BuildConfig.DIAGNOSTICS) {
                        DiagnosticLog.log("TV home: focus back on the opened card (try ${attempt + 1})")
                    }
                    return@LaunchedEffect
                }
                delay(50)
            }
            if (BuildConfig.DIAGNOSTICS) DiagnosticLog.log("TV home: the opened card could not take the focus back")
        }
        if (restoreFocusId == null && railFocused && section != TvSection.SEARCH) return@LaunchedEffect
        // Give hasFavourites a short quiet window to settle before ever requesting focus, instead of
        // requesting it against whatever's first right now and correcting visibly a beat later once
        // favourites actually appears above it. Capped at 200ms total so a stuck flow still leaves the
        // screen with a focused element rather than none at all.
        withTimeoutOrNull(200) { snapshotFlow { hasFavourites }.debounce(32).first() }
        runCatching { contentFocus.requestFocus() }
    }

    // Back handling on the TV home. Whenever focus sits in the content area (a card, a grid, the search
    // field), Back returns it to the sidebar rail instead of leaving the app — so the remote never falls
    // out of the app in one press. Only once focus is already on the rail does Back start the
    // double-press-to-exit flow: the first press toasts a hint, a second within the window closes the app.
    val scope = rememberCoroutineScope()
    val railSectionFocus = remember { FocusRequester() }
    var armedToExit by remember { mutableStateOf(false) }
    val exitHint = stringResource(R.string.tv_press_back_again)
    BackHandler {
        if (!railFocused) {
            armedToExit = false
            // On the section shown, as moving left to the rail does.
            runCatching { railSectionFocus.requestFocus() }
        } else if (armedToExit) {
            (context as? Activity)?.finish()
        } else {
            armedToExit = true
            Toast.makeText(context, exitHint, Toast.LENGTH_SHORT).show()
            scope.launch {
                delay(2500)
                armedToExit = false
            }
        }
    }

    // No fill of its own: the opaque rail and the content's TvAccentBackground cover every pixel of it.
    Row(
        modifier = Modifier.fillMaxSize().onPreviewKeyEvent {
            landOnSearch = false
            false
        },
    ) {
        TvNavRail(
            section = section,
            // Both halves of the Updates grid, so the badge counts what that grid lists.
            updatesCount = updatesCount,
            syncing = tvSyncing,
            syncFraction = syncFraction,
            tvOnly = tvOnly,
            onToggleTvOnly = viewModel::toggleTvOnly,
            restoreFocusId = restoreFocusId,
            restoreRequester = restoreRequester,
            sectionFocus = railSectionFocus,
            searchFocus = searchFocus,
            modifier = Modifier
                .focusRequester(railFocus)
                .onFocusChanged { railFocused = it.hasFocus },
            onSelect = { restoreFocusId = null; landOnSearch = false; section = it },
            onSearch = {
                restoreFocusId = null
                landOnSearch = false
                viewModel.selectTab(AppTab.AVAILABLE)
                section = TvSection.SEARCH
            },
            onSync = syncEverything,
            onCancelSync = {
                viewModel.cancelSync()
                externalViewModel.cancelRefresh()
            },
            // Repositories and Settings are separate NavHost destinations, not a TvSection, so their
            // own screen leaving the composition on the way there and this one re-entering it on Back
            // is what needs restoreFocusId (see its own doc comment) to land focus back on the button
            // that opened them, the same way it already restores a card after a detail screen.
            onRepos = { restoreFocusId = "rail:repos"; onNavigateToRepos() },
            onSettings = { restoreFocusId = "rail:settings"; onNavigateToSettings() },
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .focusRequester(contentFocus)
                .focusGroup(),
        ) {
            // The TV accent wash behind the content (light & dark).
            TvAccentBackground()
            when {
                // Nothing switched on, so nothing to load: point at the repositories (see NoSourcesState).
                noSources && section != TvSection.EXTERNAL -> NoSourcesState(
                    onOpenRepositories = onNavigateToRepos,
                    modifier = Modifier.padding(horizontal = TvOverscan),
                )

                // Cold start with no network: say so rather than spin (see CatalogOfflineState).
                catalogOffline && section != TvSection.EXTERNAL ->
                    CatalogOfflineState(Modifier.padding(horizontal = TvOverscan))

                // Cold start: show a loader instead of empty carousels while the first sync runs.
                catalogLoading && section != TvSection.EXTERNAL -> TvLoading()

                // Explore while its rows are still being read: their placeholders, at once, rather than
                // an empty screen (see exploreLoading).
                exploreLoading -> TvSkeletonRows()

                // TV-only mode: the apps made for TV in rows, like the full catalogue's (see
                // AppListViewModel.tvAppRows).

                section == TvSection.EXPLORE && tvOnly && !tvAppRows.isNullOrEmpty() -> TvAppRows(
                    rows = tvAppRows.orEmpty(),
                    installedPackages = installedPackages,
                    onAppClick = openAppInRow,
                    restoreFocusId = restoreFocusId,
                    restoreRequester = restoreRequester,
                )

                // Nothing for TV at all: the plain grid, with its own empty state.
                section == TvSection.EXPLORE && tvOnly -> TvAppGrid(
                    title = stringResource(R.string.discover_tv_apps),
                    apps = allTvApps,
                    installedPackages = installedPackages,
                    onAppClick = openApp,
                    restoreFocusId = restoreFocusId,
                    restoreRequester = restoreRequester,
                )

                else -> when (section) {
                TvSection.EXPLORE -> TvExplore(
                    carousels = exploreCarousels,
                    categoryCarousels = categoryCarousels,
                    categories = categories,
                    favouriteApps = favouriteApps,
                    favouriteExternalApps = favouriteExternalApps,
                    ownRepositoryApps = ownRepositoryApps,
                    newApps = newApps,
                    recentlyUpdatedApps = recentlyUpdatedApps,
                    mostDownloadedApps = mostDownloadedApps,
                    tvApps = tvApps,
                    shizukuApps = shizukuApps,
                    rootApps = rootApps,
                    recentlyUpdatedExternalApps = recentlyUpdatedExternalApps,
                    externalInstalledKeys = externalInstalledKeys,
                    installedPackages = installedPackages,
                    onAppClick = openAppInRow,
                    onExternalAppClick = openExternalInRow,
                    restoreFocusId = restoreFocusId,
                    restoreRequester = restoreRequester,
                )

                TvSection.INSTALLED -> TvAppGrid(
                    title = stringResource(R.string.installed),
                    apps = installedApps,
                    installedPackages = installedPackages,
                    onAppClick = openInstalled,
                    externalApps = installedExternalOnly,
                    externalInstalledKeys = externalInstalledKeys,
                    onExternalAppClick = openExternal,
                    trailing = if (showDeviceApps) {
                        {
                            tvDeviceApps(
                                apps = deviceApps,
                                showSystem = showSystemApps,
                                onShowSystemChange = viewModel::setShowSystemApps,
                                onClick = openDevice,
                                restoreFocusId = restoreFocusId,
                                restoreRequester = restoreRequester,
                            )
                        }
                    } else {
                        null
                    },
                    restoreFocusId = restoreFocusId,
                    restoreRequester = restoreRequester,
                )

                TvSection.UPDATES -> TvUpdates(
                    apps = updatableApps,
                    installedPackages = installedPackages,
                    externalApps = externalUpdates,
                    externalInstalledKeys = externalInstalledKeys,
                    onExternalAppClick = openExternal,
                    isUpdatingAll = isUpdatingAll,
                    batch = batchUpdate,
                    updating = updating,
                    onUpdateAll = { viewModel.updateAll(externalUpdates.map { it.key }) },
                    onCancelUpdateAll = viewModel::cancelUpdateAll,
                    onAppClick = openApp,
                    followedApps = followedApps,
                    lastCheck = lastUpdateCheck,
                    checkInterval = updateCheckInterval,
                    isChecking = isSyncing || isRefreshingExternal,
                    onCheckNow = syncEverything,
                    onOpenFollowedApp = { app ->
                        when (app) {
                            is FollowedApp.Catalogue -> openInstalled(app.packageName)
                            is FollowedApp.External -> openExternal(app.app.key)
                        }
                    },
                    restoreFocusId = restoreFocusId,
                    restoreRequester = restoreRequester,
                )

                TvSection.EXTERNAL -> TvExternalSection(
                    externalViewModel = externalViewModel,
                    tvOnly = tvOnly,
                    installedKeys = externalInstalledKeys,
                    onAppClick = openExternal,
                    hasGithubToken = hasGithubToken,
                    onFixToken = onFixGithubToken,
                    restoreFocusId = restoreFocusId,
                    restoreRequester = restoreRequester,
                )

                TvSection.SEARCH -> TvSearch(
                    query = viewModel.searchQuery,
                    results = displayedApps,
                    installedPackages = installedPackages,
                    onAppClick = openApp,
                    restoreFocusId = restoreFocusId,
                    restoreRequester = restoreRequester,
                )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------------
// Navigation rail
// ---------------------------------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TvNavRail(
    section: TvSection,
    updatesCount: Int,
    // Drives the sync button's own label: the wordmark "Synchroniser" swaps for a wavy progress bar
    // while true (see the TvRailButton call below), the icon is untouched either way.
    syncing: Boolean,
    // How far the whole synchronisation has come, shown beside the bar and with it only.
    syncFraction: Float?,
    tvOnly: Boolean,
    onToggleTvOnly: () -> Unit,
    // Restores focus to the Repositories/Settings button on return from either screen, the same
    // restoreFocusId/restoreRequester pair the content grids use to restore a card (see TvHomeScreen's
    // own doc comment on restoreFocusId): section/catalogLoading alone can't tell "just came back from
    // Repositories" apart from "switching tabs normally", since neither screen is a TvSection at all.
    restoreFocusId: String?,
    restoreRequester: FocusRequester,
    // The button of the section shown, where the focus comes back to the rail.
    sectionFocus: FocusRequester,
    // The Search button, where a cold start puts the focus.
    searchFocus: FocusRequester,
    modifier: Modifier = Modifier,
    onSelect: (TvSection) -> Unit,
    onSearch: () -> Unit,
    onSync: () -> Unit,
    onCancelSync: () -> Unit,
    onRepos: () -> Unit,
    onSettings: () -> Unit,
) {
    // Coming back to the rail from the content lands on the section shown rather than on whichever button
    // happens to be level with where the focus was. Only by the D-pad: a button asked for by name (the
    // one that opened Repositories or Settings, on the way back from them) keeps the focus.
    fun sectionTarget(of: TvSection): Modifier = if (section == of) Modifier.focusRequester(sectionFocus) else Modifier
    val railWidth = rememberTvRailWidth(
        listOf(
            R.string.search, R.string.available, R.string.installed, R.string.updates, R.string.sync,
            R.string.sync_cancelled, R.string.tab_external, R.string.tv_filter_tv_only, R.string.tv_filter_all,
            R.string.repositories, R.string.settings,
        ).map { stringResource(it) },
    )
    TvRail(sectionFocus = sectionFocus, width = railWidth, modifier = modifier) {
        // The Omnify brand mark + wordmark anchor the rail. The launcher art keeps its own colours, so
        // it's an untinted Image, not a tinted Icon. The launcher PNG carries a chunk of transparent
        // safe-zone padding at the bottom, so the wordmark is pulled up (negative spacing, scaled down
        // together with the mark below so it stays snug under it at this smaller size too) instead of a
        // frame-height away. Kept compact (was 156dp) so the two button groups below (destinations, then
        // the settings-ish group past the flexible spacer) have room to actually separate on a real TV's
        // shorter effective height, not just on a tall desktop preview window.
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = spacedBy((-29).dp),
            modifier = Modifier.padding(bottom = 8.dp),
        ) {
            androidx.compose.foundation.Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = null,
                modifier = Modifier.size(108.dp),
            )
            Text(
                text = stringResource(R.string.application_name),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = RailNeutralStrong,
            )
        }
        // A single, consistent Tabler icon set (tabler.io) for the whole rail.
        TvRailButton(
            painterResource(R.drawable.ic_tv_search),
            stringResource(R.string.search),
            false,
            modifier = sectionTarget(TvSection.SEARCH).focusRequester(searchFocus),
        ) { onSearch() }
        TvRailButton(
            painterResource(R.drawable.ic_tv_explore),
            stringResource(R.string.available),
            section == TvSection.EXPLORE,
            modifier = sectionTarget(TvSection.EXPLORE),
        ) { onSelect(TvSection.EXPLORE) }
        TvRailButton(
            painterResource(R.drawable.ic_tv_installed),
            stringResource(R.string.installed),
            section == TvSection.INSTALLED,
            modifier = sectionTarget(TvSection.INSTALLED),
        ) { onSelect(TvSection.INSTALLED) }
        TvRailButton(
            icon = painterResource(R.drawable.ic_tv_updates),
            label = stringResource(R.string.updates),
            selected = section == TvSection.UPDATES,
            badge = updatesCount.takeIf { it > 0 },
            modifier = sectionTarget(TvSection.UPDATES),
        ) { onSelect(TvSection.UPDATES) }
        // Not a section (nothing to select, mirrors Repositories/Settings below): fires the same
        // catalogue-plus-external sync the phone header's own button does. TV never had a way to
        // trigger a sync by hand before, only ever the periodic background one.
        TvRailSyncButton(syncing = syncing, syncFraction = syncFraction, onClick = onSync, onCancel = onCancelSync)
        // External sources are GitHub/GitLab repos: the Git mark of the phone's External tab, in the
        // orange of the Omnify logo's own — a small visual rhyme with the app's own icon.
        TvRailButton(
            painterResource(R.drawable.ic_home_tab_external),
            stringResource(R.string.tab_external),
            selected = section == TvSection.EXTERNAL,
            iconColor = OmnifyLogoOrange,
            modifier = sectionTarget(TvSection.EXTERNAL),
        ) { onSelect(TvSection.EXTERNAL) }
        Spacer(Modifier.weight(1f))
        // The app-scope filter: flips every list between TV-made apps and the whole catalogue. Its label
        // reflects the current scope; the accent (selected) style shows when the TV-only filter is active.
        TvRailButton(
            icon = painterResource(R.drawable.ic_tv_device),
            label = stringResource(if (tvOnly) R.string.tv_filter_tv_only else R.string.tv_filter_all),
            selected = tvOnly,
        ) { onToggleTvOnly() }
        // Repositories uses the same box glyph as the phone's Repositories entry.
        TvRailButton(
            painterResource(R.drawable.ic_tabler_box),
            stringResource(R.string.repositories),
            false,
            modifier = Modifier.restoreFocusTarget(restoreFocusId == "rail:repos", restoreRequester),
        ) { onRepos() }
        TvRailButton(
            painterResource(R.drawable.ic_tv_settings),
            stringResource(R.string.settings),
            false,
            modifier = Modifier.restoreFocusTarget(restoreFocusId == "rail:settings", restoreRequester),
        ) { onSettings() }
    }
}


// ---------------------------------------------------------------------------------------------------
// Explore: carousels
// ---------------------------------------------------------------------------------------------------

@Composable
private fun TvExplore(
    carousels: List<String>,
    categoryCarousels: Map<String, List<AppMinimal>>,
    categories: List<CatalogCategory>,
    favouriteApps: List<AppMinimal>,
    favouriteExternalApps: List<ExternalApp>,
    ownRepositoryApps: List<RepoApps>,
    newApps: List<AppMinimal>,
    recentlyUpdatedApps: List<AppMinimal>,
    mostDownloadedApps: List<AppMinimal>,
    tvApps: List<AppMinimal>,
    shizukuApps: List<AppMinimal>,
    rootApps: List<AppMinimal>,
    recentlyUpdatedExternalApps: List<ExternalApp>,
    externalInstalledKeys: Set<String>,
    installedPackages: Set<String>,
    onAppClick: (row: String, packageName: String) -> Unit,
    onExternalAppClick: (row: String, key: String) -> Unit,
    restoreFocusId: String?,
    restoreRequester: FocusRequester,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = TvOverscan + 12.dp, bottom = TvOverscan),
        verticalArrangement = spacedBy(28.dp),
    ) {
        // A row per repository the user added, the only way to come across their apps here, TV's
        // Explore having no categories to browse them through, then the apps made for TV. Right after
        // the favourites, or first without them.
        val tvRows: @Composable () -> Unit = {
            ownRepositoryApps.forEach { repository ->
                TvCarousel(repository.repo.name, repository.apps, installedPackages, onAppClick, restoreFocusId = restoreFocusId, restoreRequester = restoreRequester)
            }
            if (tvApps.isNotEmpty()) {
                TvCarousel(stringResource(R.string.discover_tv_apps), tvApps, installedPackages, onAppClick, restoreFocusId = restoreFocusId, restoreRequester = restoreRequester)
            }
        }
        if (SECTION_FAVOURITES !in carousels) tvRows()
        // The carousels the user arranged, the phone's own (see AppListViewModel.exploreCarousels).
        carousels.forEach { key ->
            when (key) {
                SECTION_FAVOURITES -> {
                    if (favouriteApps.isNotEmpty() || favouriteExternalApps.isNotEmpty()) {
                        TvCarousel(
                            title = stringResource(R.string.favourites),
                            apps = favouriteApps,
                            installedPackages = installedPackages,
                            onAppClick = onAppClick,
                            externalApps = favouriteExternalApps,
                            externalInstalledKeys = externalInstalledKeys,
                            onExternalAppClick = onExternalAppClick,
                            restoreFocusId = restoreFocusId,
                            restoreRequester = restoreRequester,
                        )
                    }
                    tvRows()
                }
                SECTION_WHATS_NEW -> if (newApps.isNotEmpty()) {
                    TvCarousel(stringResource(R.string.discover_new_apps), newApps, installedPackages, onAppClick, restoreFocusId = restoreFocusId, restoreRequester = restoreRequester)
                }
                SECTION_RECENTLY_UPDATED -> if (recentlyUpdatedApps.isNotEmpty() || recentlyUpdatedExternalApps.isNotEmpty()) {
                    TvCarousel(
                        title = stringResource(R.string.discover_recently_updated),
                        apps = recentlyUpdatedApps,
                        installedPackages = installedPackages,
                        onAppClick = onAppClick,
                        externalApps = recentlyUpdatedExternalApps,
                        externalInstalledKeys = externalInstalledKeys,
                        onExternalAppClick = onExternalAppClick,
                        restoreFocusId = restoreFocusId,
                        restoreRequester = restoreRequester,
                    )
                }
                SECTION_MOST_DOWNLOADED -> if (mostDownloadedApps.isNotEmpty()) {
                    TvCarousel(stringResource(R.string.discover_most_downloaded), mostDownloadedApps, installedPackages, onAppClick, restoreFocusId = restoreFocusId, restoreRequester = restoreRequester)
                }
                SECTION_SHIZUKU -> if (shizukuApps.isNotEmpty()) {
                    TvCarousel(stringResource(R.string.discover_shizuku), shizukuApps, installedPackages, onAppClick, restoreFocusId = restoreFocusId, restoreRequester = restoreRequester)
                }
                SECTION_ROOT -> if (rootApps.isNotEmpty()) {
                    TvCarousel(stringResource(R.string.discover_root), rootApps, installedPackages, onAppClick, restoreFocusId = restoreFocusId, restoreRequester = restoreRequester)
                }
                else -> categoryCarousels[key]?.takeIf { it.isNotEmpty() }?.let { apps ->
                    val title = categories.firstOrNull { it.defaultName == key }?.name ?: key
                    TvCarousel(title, apps, installedPackages, onAppClick, restoreFocusId = restoreFocusId, restoreRequester = restoreRequester)
                }
            }
        }
    }
}

/** The TV-only home: one carousel per row of [AppListViewModel.tvAppRows]. */
@Composable
private fun TvAppRows(
    rows: List<AppRow>,
    installedPackages: Set<String>,
    onAppClick: (row: String, packageName: String) -> Unit,
    restoreFocusId: String?,
    restoreRequester: FocusRequester,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = TvOverscan + 12.dp, bottom = TvOverscan),
        verticalArrangement = spacedBy(28.dp),
    ) {
        rows.forEach { row ->
            TvCarousel(row.name, row.apps, installedPackages, onAppClick, restoreFocusId = restoreFocusId, restoreRequester = restoreRequester)
        }
    }
}

/** Placeholder rows for Explore while its content is read, laid out like [TvAppRows]' carousels so the
 *  real ones take their place without anything moving. */
@Composable
private fun TvSkeletonRows() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = TvOverscan + 12.dp, bottom = TvOverscan),
        verticalArrangement = spacedBy(28.dp),
    ) {
        repeat(SKELETON_ROWS) {
            Column(verticalArrangement = spacedBy(10.dp)) {
                Skeleton(
                    Modifier
                        .padding(start = TvOverscan + 8.dp)
                        .size(width = 180.dp, height = 22.dp)
                        .clip(RoundedCornerShape(6.dp)),
                )
                Row(
                    modifier = Modifier.padding(horizontal = TvOverscan + 8.dp, vertical = 6.dp),
                    horizontalArrangement = spacedBy(18.dp),
                ) {
                    repeat(SKELETON_CARDS) {
                        Column(
                            modifier = Modifier.width(CardWidth),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = spacedBy(8.dp),
                        ) {
                            Skeleton(Modifier.size(TileSize).clip(RoundedCornerShape(24.dp)))
                            Skeleton(Modifier.size(width = 84.dp, height = 14.dp).clip(RoundedCornerShape(5.dp)))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TvCarousel(
    title: String,
    apps: List<AppMinimal>,
    installedPackages: Set<String>,
    // Both called with this row's [title] first, which the card's focus id carries (see rowFocusId).
    onAppClick: (row: String, packageName: String) -> Unit,
    // Optional external (GitHub/GitLab) apps appended after the catalogue ones in the same row — used by
    // the "recently updated" carousel so recently-released external apps show alongside the F-Droid ones.
    externalApps: List<ExternalApp> = emptyList(),
    externalInstalledKeys: Set<String> = emptySet(),
    onExternalAppClick: (row: String, key: String) -> Unit = { _, _ -> },
    restoreFocusId: String? = null,
    restoreRequester: FocusRequester = remember { FocusRequester() },
) {
    val rowState = rememberCarouselState(apps.firstOrNull()?.appId ?: externalApps.firstOrNull()?.key)
    // The opened card can be out of the row's laid-out part when the home comes back (the row sent back
    // to its start by an app arriving at its head, say), and a card not laid out cannot take the focus:
    // scrolled to first, so the home's restore finds it.
    LaunchedEffect(restoreFocusId) {
        val id = restoreFocusId ?: return@LaunchedEffect
        val index = apps.indexOfFirst { rowFocusId(title, "app:${it.packageName.name}") == id }.takeIf { it >= 0 }
            ?: externalApps.indexOfFirst { rowFocusId(title, "ext:${it.key}") == id }.takeIf { it >= 0 }
                ?.plus(apps.size)
            ?: return@LaunchedEffect
        if (rowState.layoutInfo.visibleItemsInfo.none { it.index == index }) {
            if (BuildConfig.DIAGNOSTICS) DiagnosticLog.log("TV home: opened card scrolled back into its row")
            rowState.scrollToItem(index)
        }
    }
    Column(verticalArrangement = spacedBy(10.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            modifier = Modifier.padding(start = TvOverscan + 8.dp),
        )
        val defaultSpec = LocalBringIntoViewSpec.current
        val scrollSpec = remember(defaultSpec) { CarouselScrollSpec(defaultSpec) }
        var rowHasFocus by remember { mutableStateOf(false) }
        CompositionLocalProvider(LocalBringIntoViewSpec provides scrollSpec) {
            LazyRow(
                state = rowState,
                // A little vertical padding so a focused card's scale-up isn't clipped at the row edges.
                contentPadding = PaddingValues(horizontal = TvOverscan + 8.dp, vertical = 6.dp),
                horizontalArrangement = spacedBy(18.dp),
                modifier = Modifier
                    .onFocusChanged {
                        if (it.hasFocus && !rowHasFocus) scrollSpec.entered = true
                        rowHasFocus = it.hasFocus
                    }
                    .onPreviewKeyEvent {
                        if (it.type == KeyEventType.KeyDown && (it.key == Key.DirectionLeft || it.key == Key.DirectionRight)) {
                            scrollSpec.entered = false
                        }
                        false
                    },
            ) {
                items(apps, key = { it.appId }, contentType = { "tv-app" }) { app ->
                    TvAppCard(
                        name = app.name,
                        onClick = { onAppClick(title, app.packageName.name) },
                        modifier = Modifier.restoreFocusTarget(
                            restoreFocusId == rowFocusId(title, "app:${app.packageName.name}"),
                            restoreRequester,
                        ),
                        isInstalled = app.packageName.name in installedPackages,
                    ) {
                        AppMinimalIcon(
                            app = app,
                            isInstalled = app.packageName.name in installedPackages,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                items(externalApps, key = { "ext-${it.key}" }, contentType = { "tv-ext" }) { app ->
                    TvAppCard(
                        name = app.label,
                        onClick = { onExternalAppClick(title, app.key) },
                        modifier = Modifier.restoreFocusTarget(
                            restoreFocusId == rowFocusId(title, "ext:${app.key}"),
                            restoreRequester,
                        ),
                        isInstalled = app.key in externalInstalledKeys,
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            ExternalAppIcon(app = app, isInstalled = app.key in externalInstalledKeys, size = TileSize - 20.dp)
                        }
                    }
                }
            }
        }
    }
}

/**
 * How a carousel scrolls to its focused card. Along the row (left, right) as the platform does, which
 * on a TV keeps the focused card at a fixed place. Coming into the row from another one ([entered]), only
 * as far as the card needs to be seen, and not at all when it already is: the platform's rule moved the
 * row under the card just landed on, lining it up with the row above instead of simply going down to the
 * card under the one that was focused.
 */
@OptIn(ExperimentalFoundationApi::class)
private class CarouselScrollSpec(private val default: BringIntoViewSpec) : BringIntoViewSpec {
    var entered = false

    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float = when {
        !entered -> default.calculateScrollDistance(offset, size, containerSize)
        offset < 0f -> offset
        offset + size > containerSize -> offset + size - containerSize
        else -> 0f
    }
}

/** The focus id of a carousel's card: the card's own id ("app:pkg" / "ext:key") within [row]. */
private fun rowFocusId(row: String, cardId: String): String = "row:$row|$cardId"

// ---------------------------------------------------------------------------------------------------
// Grids (Installed / Updates / External / Search results)
// ---------------------------------------------------------------------------------------------------

/** Where the home keeps what it remembers from one launch to the next. */
private const val TV_HOME_PREFS = "tv_home"
private const val KEY_CATALOG_READY = "catalog_ready"

private const val WEBVIEW_WARM_UP_DELAY_MS = 3_000L

/** How long the Updates grid waits for "Update all" to come in and take the focus: this many tries, this far apart. */
private const val UPDATE_ALL_FOCUS_TRIES = 20
private const val UPDATE_ALL_FOCUS_RETRY_MS = 100L
private const val SKELETON_ROWS = 3
private const val SKELETON_CARDS = 6

private val CardWidth = 132.dp
private val TileSize = 116.dp

@Composable
private fun TvAppGrid(
    title: String,
    apps: List<AppMinimal>,
    installedPackages: Set<String>,
    onAppClick: (String) -> Unit,
    header: (@Composable () -> Unit)? = null,
    // Optional external (GitHub/GitLab) apps laid out after the catalogue ones in the same grid, the
    // way [TvCarousel] already appends them to a row. Used by the Installed and Updates grids, whose two
    // halves are one list to the user.
    externalApps: List<ExternalApp> = emptyList(),
    externalInstalledKeys: Set<String> = emptySet(),
    onExternalAppClick: (String) -> Unit = {},
    // The Updates grid only: what a batch is downloading or the installer is installing, as on the phone.
    updating: UpdatingApps = UpdatingApps.None,
    // The Updates grid only: each updated app's tile shrinks away and the others close the gap.
    animateDepartures: Boolean = false,
    // What shows once there is nothing to list, after the last tile has left; a plain message without.
    empty: (@Composable () -> Unit)? = null,
    // More of the grid after its tiles, keeping it on screen even with no tile to show: the Installed
    // grid's other apps, whose heading holds a filter.
    trailing: (LazyGridScope.() -> Unit)? = null,
    // The grid's first rows, before its tiles: the Updates grid's full-width "Update all" button.
    leading: (LazyGridScope.() -> Unit)? = null,
    restoreFocusId: String? = null,
    restoreRequester: FocusRequester = remember { FocusRequester() },
) {
    val appTiles = rememberDepartures(apps, key = { it.appId }, enabled = animateDepartures)
    val externalTiles = rememberDepartures(externalApps, key = { it.key }, enabled = animateDepartures)
    Column(modifier = Modifier.fillMaxSize().padding(top = TvOverscan + 12.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = TvOverscan + 8.dp, end = TvOverscan, bottom = 12.dp),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            header?.invoke()
        }
        val hasTiles = appTiles.isNotEmpty() || externalTiles.isNotEmpty() || trailing != null
        val emptyStateExit = rememberEmptyStateExit(hasTiles)
        // The state standing in for an empty list fades out before the first tiles come in; once the last
        // one has shrunk away, that state makes its own entrance.
        AnimatedContent(
            targetState = hasTiles,
            transitionSpec = {
                if (targetState) {
                    fadeIn(tween(EMPTY_STATE_EXIT_MS, delayMillis = EMPTY_STATE_EXIT_MS)) togetherWith
                        fadeOut(tween(EMPTY_STATE_EXIT_MS))
                } else {
                    EnterTransition.None togetherWith ExitTransition.None
                }
            },
            label = "tvGridEmptyState",
            modifier = Modifier.fillMaxSize(),
        ) { showsTiles ->
            if (!showsTiles) {
                if (empty != null) empty() else TvEmpty(stringResource(R.string.no_applications_available))
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(CardWidth + 18.dp),
                    contentPadding = PaddingValues(start = TvOverscan + 8.dp, end = TvOverscan, top = 24.dp, bottom = TvOverscan),
                    horizontalArrangement = spacedBy(18.dp),
                    verticalArrangement = spacedBy(18.dp),
                ) {
                    leading?.invoke(this)
                    gridItems(appTiles, key = { it.item.appId }, contentType = { "tv-app" }) { tile ->
                        val app = tile.item
                        TvAppCard(
                            name = app.name,
                            onClick = { onAppClick(app.packageName.name) },
                            modifier = (
                                if (animateDepartures) {
                                    updateDeparture(tile.leaving, tile.arriving, emptyStateExit)
                                } else {
                                    Modifier
                                }
                                )
                                .restoreFocusTarget(restoreFocusId == "app:${app.packageName.name}", restoreRequester),
                            isUpdating = updating.isUpdating(app.packageName.name),
                            updateFraction = updating.fraction(app.packageName.name),
                            isInstalled = app.packageName.name in installedPackages,
                        ) {
                            AppMinimalIcon(
                                app = app,
                                isInstalled = app.packageName.name in installedPackages,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                    gridItems(externalTiles, key = { "ext-${it.item.key}" }, contentType = { "tv-ext" }) { tile ->
                        val app = tile.item
                        TvAppCard(
                            name = app.label,
                            onClick = { onExternalAppClick(app.key) },
                            modifier = (
                                if (animateDepartures) {
                                    updateDeparture(tile.leaving, tile.arriving, emptyStateExit)
                                } else {
                                    Modifier
                                }
                                )
                                .restoreFocusTarget(restoreFocusId == "ext:${app.key}", restoreRequester),
                            // A batch names a source by its own key (see UpdateAllWorker).
                            isUpdating = updating.isUpdating(app.key),
                            updateFraction = updating.fraction(app.key),
                            isInstalled = app.key in externalInstalledKeys,
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                                ExternalAppIcon(
                                    app = app,
                                    isInstalled = app.key in externalInstalledKeys,
                                    size = TileSize - 20.dp,
                                )
                            }
                        }
                    }
                    trailing?.invoke(this)
                }
            }
        }
    }
}

/** The Installed grid's other apps ([DeviceApp]), under the heading holding their filter. */
private fun LazyGridScope.tvDeviceApps(
    apps: List<DeviceApp>,
    showSystem: Boolean,
    onShowSystemChange: (Boolean) -> Unit,
    onClick: (String) -> Unit,
    restoreFocusId: String?,
    restoreRequester: FocusRequester,
) {
    item(span = { GridItemSpan(maxLineSpan) }, key = "device-apps", contentType = "device-apps") {
        DeviceAppsHeading(
            showSystem = showSystem,
            onShowSystemChange = onShowSystemChange,
            modifier = Modifier.tvBringIntoViewOnFocus(),
        )
    }
    gridItems(apps, key = { "device-${it.packageName}" }, contentType = { "tv-device" }) { app ->
        TvAppCard(
            name = app.label,
            onClick = { onClick(app.packageName) },
            modifier = Modifier.restoreFocusTarget(restoreFocusId == "device:${app.packageName}", restoreRequester),
            isInstalled = true,
        ) {
            InstalledAppIcon(app.packageName, Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun TvUpdates(
    apps: List<AppMinimal>,
    installedPackages: Set<String>,
    // Tracked sources with an update, listed after the catalogue ones exactly as the phone's Updates
    // tab does. Left out, an app followed from a project simply never announced its update here: not
    // in this grid, not on the rail's badge, and the only place left to notice it was the source's own
    // page in the External section.
    externalApps: List<ExternalApp>,
    externalInstalledKeys: Set<String>,
    onExternalAppClick: (String) -> Unit,
    isUpdatingAll: Boolean,
    // Live state of the running batch, for the button's progress (see UpdateAllButton).
    batch: BatchUpdateProgress.State?,
    updating: UpdatingApps,
    onUpdateAll: () -> Unit,
    onCancelUpdateAll: () -> Unit,
    onAppClick: (String) -> Unit,
    // For the up-to-date state, as on the phone's Updates tab (see UpToDateState).
    followedApps: List<FollowedApp>,
    lastCheck: Long?,
    checkInterval: Duration?,
    isChecking: Boolean,
    onCheckNow: () -> Unit,
    onOpenFollowedApp: (FollowedApp) -> Unit,
    restoreFocusId: String? = null,
    restoreRequester: FocusRequester = remember { FocusRequester() },
) {
    val hasUpdates = apps.isNotEmpty() || externalApps.isNotEmpty()
    val upToDateEntrance = rememberUpToDateEntrance(hasUpdates)
    // "Check now" is the focused thing of the up-to-date card, and the card gives way to the grid when it
    // finds an update: "Update all" takes the focus over, rather than leaving it to fall back on the rail.
    val updateAllFocus = remember { FocusRequester() }
    var upToDateFocused by remember { mutableStateOf(false) }
    val updatesFound by rememberUpdatedState(hasUpdates)
    LaunchedEffect(hasUpdates) {
        if (!hasUpdates || !upToDateFocused) return@LaunchedEffect
        // The button comes in after the card has faded out.
        repeat(UPDATE_ALL_FOCUS_TRIES) {
            if (runCatching { updateAllFocus.requestFocus() }.isSuccess) {
                upToDateFocused = false
                return@LaunchedEffect
            }
            delay(UPDATE_ALL_FOCUS_RETRY_MS)
        }
    }
    TvAppGrid(
        title = stringResource(R.string.updates),
        apps = apps,
        installedPackages = installedPackages,
        onAppClick = onAppClick,
        externalApps = externalApps,
        externalInstalledKeys = externalInstalledKeys,
        onExternalAppClick = onExternalAppClick,
        updating = updating,
        animateDepartures = true,
        empty = {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = TvOverscan)
                    // Not once the updates are in: the card leaving takes its focus with it.
                    .onFocusChanged { if (!updatesFound) upToDateFocused = it.hasFocus },
            ) {
                UpToDateState(
                    entrance = upToDateEntrance,
                    maxHeight = maxHeight,
                    followedApps = followedApps,
                    lastCheck = lastCheck,
                    checkInterval = checkInterval,
                    isChecking = isChecking,
                    onCheckNow = onCheckNow,
                    onOpenApp = onOpenFollowedApp,
                )
            }
        },
        restoreFocusId = restoreFocusId,
        restoreRequester = restoreRequester,
        // The phone's Updates tab, on a television: "Update all" as one full-width button above the tiles,
        // with the count, and while a batch runs how far it has come and the way to stop it (see
        // UpdateAllButton). It fades with the first update and the last, as on the phone.
        leading = {
            item(span = { GridItemSpan(maxLineSpan) }, key = "update-all") {
                Box(
                    Modifier.animateItem(
                        fadeInSpec = tween(UPDATE_ALL_FADE_MS, delayMillis = EMPTY_STATE_EXIT_MS),
                        placementSpec = null,
                        fadeOutSpec = tween(UPDATE_ALL_FADE_MS),
                    ),
                ) {
                    UpdateAllButton(
                        modifier = Modifier.focusRequester(updateAllFocus),
                        count = apps.size + externalApps.size,
                        isUpdating = isUpdatingAll,
                        batch = batch,
                        onClick = onUpdateAll,
                        onCancel = onCancelUpdateAll,
                    )
                }
            }
        },
    )
}

/** Collects what only the External section reads, so a refresh's per-response updates (the rate-limit
 *  count, the app list) recompose this section instead of the whole home. [ExternalAppsViewModel.apps]
 *  and [ExternalAppsViewModel.hidden] stay subscribed through the home's favourites and recently updated
 *  rows, so their first value here is already current. */
@Composable
private fun TvExternalSection(
    externalViewModel: ExternalAppsViewModel,
    tvOnly: Boolean,
    installedKeys: Set<String>,
    onAppClick: (String) -> Unit,
    hasGithubToken: Boolean,
    onFixToken: () -> Unit,
    restoreFocusId: String?,
    restoreRequester: FocusRequester,
) {
    val externalApps by externalViewModel.apps.collectAsStateWithLifecycle()
    val hiddenExternalApps by externalViewModel.hidden.collectAsStateWithLifecycle()
    val githubTokenInvalid by externalViewModel.githubTokenInvalid.collectAsStateWithLifecycle()
    val githubRateLimitRemaining by externalViewModel.githubRateLimitRemaining.collectAsStateWithLifecycle()
    // Same filter as the phone's External grid: only the sources switched on, minus the apps the user hid
    // individually, narrowed to TV-capable sources when that toggle is on.
    val apps = remember(externalApps, hiddenExternalApps, tvOnly) {
        externalApps.shownOnExternalTab(hiddenExternalApps).filter { !tvOnly || it.supportsTelevision }
    }
    TvExternalGrid(
        apps = apps,
        installedKeys = installedKeys,
        onAppClick = onAppClick,
        githubTokenInvalid = githubTokenInvalid,
        hasGithubToken = hasGithubToken,
        githubRateLimitRemaining = githubRateLimitRemaining,
        onFixToken = onFixToken,
        restoreFocusId = restoreFocusId,
        restoreRequester = restoreRequester,
    )
}

@Composable
private fun TvExternalGrid(
    apps: List<ExternalApp>,
    installedKeys: Set<String>,
    onAppClick: (String) -> Unit,
    githubTokenInvalid: Boolean = false,
    hasGithubToken: Boolean = true,
    githubRateLimitRemaining: Int? = null,
    onFixToken: () -> Unit = {},
    restoreFocusId: String? = null,
    restoreRequester: FocusRequester = remember { FocusRequester() },
) {
    Column(modifier = Modifier.fillMaxSize().padding(top = TvOverscan + 12.dp)) {
        Text(
            text = stringResource(R.string.tab_external),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = TvOverscan + 8.dp, bottom = 12.dp),
        )
        // A token GitHub is actively rejecting silently stops every GitHub-backed source from
        // refreshing (see ExternalAppsViewModel.refresh), with nothing else on this screen otherwise
        // showing anything is wrong, shown regardless of whether the grid itself is empty. Priority
        // over the no-token hint below: a rejected token is the more actionable problem, and the two
        // states can't both be true anyway (rejection requires a token to be set).
        when {
            githubTokenInvalid -> WarningBanner(
                title = stringResource(R.string.external_token_invalid_title),
                description = stringResource(R.string.external_token_invalid_DESC),
                onClick = onFixToken,
                modifier = Modifier.padding(horizontal = TvOverscan),
            )
            // No token configured: a routine heads-up, not a problem. Explains why a source might
            // silently be missing its latest release (the anonymous 60-requests/hour limit), which
            // otherwise looks identical to the source genuinely having nothing new.
            !hasGithubToken -> InfoBanner(
                title = stringResource(R.string.external_no_token_title),
                description = githubRateLimitRemaining?.let { remaining ->
                    stringResource(R.string.external_no_token_description_remaining, remaining)
                } ?: stringResource(R.string.external_no_token_description),
                onClick = onFixToken,
                modifier = Modifier.padding(horizontal = TvOverscan),
            )
        }
        if (apps.isEmpty()) {
            TvEmpty(stringResource(R.string.no_applications_available))
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(CardWidth + 18.dp),
                contentPadding = PaddingValues(start = TvOverscan + 8.dp, end = TvOverscan, top = 24.dp, bottom = TvOverscan),
                horizontalArrangement = spacedBy(18.dp),
                verticalArrangement = spacedBy(18.dp),
            ) {
                gridItems(apps, key = { it.key }, contentType = { "tv-ext" }) { app ->
                    TvAppCard(
                        name = app.label,
                        onClick = { onAppClick(app.key) },
                        modifier = Modifier.restoreFocusTarget(restoreFocusId == "ext:${app.key}", restoreRequester),
                        isInstalled = app.key in installedKeys,
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            ExternalAppIcon(app = app, isInstalled = app.key in installedKeys, size = TileSize - 20.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TvSearch(
    query: TextFieldState,
    results: List<AppMinimal>,
    installedPackages: Set<String>,
    onAppClick: (String) -> Unit,
    restoreFocusId: String? = null,
    restoreRequester: FocusRequester = remember { FocusRequester() },
) {
    // Derived so a keystroke only recomposes this screen when the field turns empty or non-empty.
    val queryEmpty by remember(query) { derivedStateOf { query.text.isEmpty() } }
    Column(modifier = Modifier.fillMaxSize().padding(top = TvOverscan)) {
        TvSearchField(query, queryEmpty)
        Spacer(Modifier.height(16.dp))
        if (queryEmpty) {
            TvEmpty(stringResource(R.string.search))
        } else if (results.isEmpty()) {
            TvEmpty(stringResource(R.string.no_applications_available))
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(CardWidth + 18.dp),
                contentPadding = PaddingValues(start = TvOverscan + 8.dp, end = TvOverscan, top = 24.dp, bottom = TvOverscan),
                horizontalArrangement = spacedBy(18.dp),
                verticalArrangement = spacedBy(18.dp),
            ) {
                gridItems(results, key = { it.appId }, contentType = { "tv-app" }) { app ->
                    TvAppCard(
                        name = app.name,
                        onClick = { onAppClick(app.packageName.name) },
                        modifier = Modifier.restoreFocusTarget(restoreFocusId == "app:${app.packageName.name}", restoreRequester),
                        isInstalled = app.packageName.name in installedPackages,
                    ) {
                        AppMinimalIcon(
                            app = app,
                            isInstalled = app.packageName.name in installedPackages,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TvSearchField(query: TextFieldState, queryEmpty: Boolean) {
    var focused by remember { mutableStateOf(false) }
    val border = if (focused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = spacedBy(12.dp),
        modifier = Modifier
            .padding(start = TvOverscan + 8.dp, end = TvOverscan)
            .fillMaxWidth(0.6f)
            .clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(2.dp, border, RoundedCornerShape(28.dp))
            .padding(horizontal = 20.dp, vertical = 14.dp),
    ) {
        Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Box(modifier = Modifier.weight(1f)) {
            if (queryEmpty) {
                Text(
                    text = stringResource(R.string.search),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            val queryTyping = rememberTvTyping()
            androidx.compose.foundation.text.BasicTextField(
                state = query,
                textStyle = MaterialTheme.typography.titleMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary),
                lineLimits = androidx.compose.foundation.text.input.TextFieldLineLimits.SingleLine,
                onKeyboardAction = { queryTyping.stop() },
                readOnly = queryTyping.readOnly,
                modifier = Modifier.tvTypeOnOk(queryTyping)
                    .fillMaxWidth()
                    .tvBringIntoViewOnFocus()
                    .onFocusChanged { focused = it.isFocused },
            )
        }
        if (!queryEmpty) {
            // Laid out as the search icon's size, so the field keeps its height as the first letter is typed.
            Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                IconButton(onClick = query::clearText, modifier = Modifier.requiredSize(40.dp).tvFocusScale()) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.clear_search))
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------------
// Card + shared bits
// ---------------------------------------------------------------------------------------------------

/**
 * A Google-Play-TV-style app card: a rounded icon tile with the name beneath. On D-pad focus it lifts
 * and scales, the tile gains an accent ring, the name brightens, and it scrolls itself into view. The
 * whole card is the single focus target so the remote lands once per app, not once per element.
 */
@Composable
internal fun TvAppCard(
    name: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    // The installed check, and the update ring over the icon, as the phone's tiles show them (see
    // UpdateRingIcon).
    isInstalled: Boolean = false,
    isUpdating: Boolean = false,
    updateFraction: Float? = null,
    icon: @Composable () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.12f else 1f, label = "tvCardScale")
    // The focus cue is a soft accent panel behind the whole card (icon + label) plus the lift/scale —
    // no outline ring, no grey Material state layer. The panel colour is the theme accent, faded in.
    val fillAlpha by animateFloatAsState(if (focused) 0.45f else 0f, label = "tvCardFill")
    val shape = MaterialTheme.shapes.large
    val accent = MaterialTheme.colorScheme.primary
    // The OUTER node is the focus/layout target: fixed CardWidth, never scaled. The framework's built-in
    // "bring the focused child into view" measures THIS node, so its rect is stable — the scale below is
    // a draw-only transform on an inner wrapper and can't feed the scroll a moving target (that was the
    // up/down jitter on the lower carousels). No explicit bring-into-view: the LazyRow + verticalScroll
    // handle both axes natively from these stable bounds.
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .width(CardWidth)
            .onFocusChanged { focused = it.isFocused }
            .zIndex(if (focused) 1f else 0f)
            // No default indication: the accent panel below replaces Material's grey focus/hover layer.
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = spacedBy(8.dp),
            modifier = Modifier
                // Draw-only scale on the inner wrapper — visual lift with no effect on layout or on the
                // outer node's bounds that the scroll uses.
                .graphicsLayer { scaleX = scale; scaleY = scale }
                // A rounded accent panel drawn behind everything (not clipped, so the label's corners are
                // never shaved — that was clipping the first letter of long names). The 8dp padding frames
                // the icon and label inside it while keeping the card's footprint at CardWidth.
                .animatedBackground(shape) { accent.copy(alpha = fillAlpha) }
                .padding(8.dp),
        ) {
            // The ring sits outside the clip, so its stroke isn't shaved off at the corners.
            UpdateRingIcon(
                isUpdating = isUpdating,
                updateFraction = updateFraction,
                modifier = Modifier.size(TileSize),
                idleBadge = { if (isInstalled) InstalledCheck(size = 28.dp) },
            ) {
                Box(modifier = Modifier.size(TileSize).clip(shape)) {
                    icon()
                }
            }
            Text(
                text = name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (focused) FontWeight.SemiBold else FontWeight.Normal,
                color = if (focused) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Cold-start loader shown on the home while the very first catalogue sync runs (fresh install), so the
 *  screen never just sits black as if the app had crashed. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TvLoading() {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = TvOverscan),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularWavyProgressIndicator(
            color = MaterialTheme.colorScheme.primary,
            // Track (the not-yet-filled arc) follows the same accent hue, just faded, instead of the
            // default green so it matches the filled part whatever the accent colour is.
            trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
        )
        Spacer(Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.fetching_repositories),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.tv_first_sync_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

@Composable
private fun TvEmpty(message: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text = message, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
