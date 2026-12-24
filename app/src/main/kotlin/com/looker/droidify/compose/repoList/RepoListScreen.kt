package com.looker.droidify.compose.repoList

import android.content.Context
import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.drawable.toBitmap
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.looker.droidify.R
import com.looker.droidify.compose.components.AccentAlertDialog
import com.looker.droidify.compose.components.AccentTabs
import com.looker.droidify.compose.components.BackButton
import com.looker.droidify.compose.components.BarOrDots
import com.looker.droidify.compose.components.FloatingAppCardsBackground
import com.looker.droidify.compose.components.HeaderBadge
import com.looker.droidify.compose.components.HeaderTitleOrSync
import com.looker.droidify.compose.components.LazySectionCardScope
import com.looker.droidify.compose.components.SpinnerOrDots
import com.looker.droidify.compose.components.accentDialogBackground
import com.looker.droidify.compose.components.forFloatingBackground
import com.looker.droidify.compose.components.lazySectionCard
import com.looker.droidify.compose.components.rememberCollapsibleHeader
import com.looker.droidify.compose.components.TabPager
import com.looker.droidify.compose.components.rememberBuildStage
import com.looker.droidify.compose.components.rememberTabPages
import com.looker.droidify.compose.components.rememberTvTyping
import com.looker.droidify.compose.components.tvDpadDownTo
import com.looker.droidify.compose.components.tvFocusFill
import com.looker.droidify.compose.components.tvFocusScale
import com.looker.droidify.compose.components.tvTypeOnOk
import com.looker.droidify.compose.components.accentSheetColor
import com.looker.droidify.compose.components.DialogBackdropBlur
import com.looker.droidify.compose.components.DialogNavigationBarShowsContent
import com.looker.droidify.compose.externalApps.AddSourceState
import com.looker.droidify.compose.externalApps.AppFamilyChoice
import com.looker.droidify.compose.externalApps.ExternalAppIcon
import com.looker.droidify.compose.externalApps.ExternalAppsViewModel
import com.looker.droidify.compose.externalApps.PendingSharedSource
import com.looker.droidify.compose.externalApps.rememberObtainiumImportPicker
import com.looker.droidify.compose.quickshare.QuickShareSendDialog
import com.looker.droidify.data.model.Repo
import com.looker.droidify.data.trailRepoIcon
import com.looker.droidify.external.ExternalAccount
import com.looker.droidify.external.ExternalApp
import com.looker.droidify.external.SourceDraft
import com.looker.droidify.external.PrereleaseMode
import com.looker.droidify.external.ReleaseFamily
import com.looker.droidify.external.apkFileName
import com.looker.droidify.model.Repository
import com.looker.droidify.model.TestRepository
import com.looker.droidify.compose.settings.components.ActionSettingItem
import com.looker.droidify.compose.theme.AccentBarHeight
import com.looker.droidify.compose.theme.LocalIsTelevision
import com.looker.droidify.compose.theme.accentTopAppBarColors
import com.looker.droidify.compose.shortcuts.canScanQrCodes
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun RepoListScreen(
    viewModel: RepoListViewModel,
    onRepoClick: (Int) -> Unit,
    onBackClick: () -> Unit,
    onAddRepo: () -> Unit,
    onScanQr: () -> Unit,
    onAccountClick: (String) -> Unit,
    onSourceClick: (String) -> Unit,
) {
    val repos by viewModel.stream.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val syncFraction by viewModel.syncFraction.collectAsStateWithLifecycle()
    val syncingRepoIds by viewModel.syncingRepoIds.collectAsStateWithLifecycle()
    val homeTabsStyle by viewModel.homeTabsStyle.collectAsStateWithLifecycle()
    val pageSwiping by viewModel.pageSwiping.collectAsStateWithLifecycle()

    // The External sources live alongside the F-Droid repos here: this screen is source management
    // (enable / disable / add / remove). The apps themselves (install, launch…) are on the External
    // tab. Both are backed by the same singleton repositories, so the lists stay in sync everywhere.
    val externalViewModel: ExternalAppsViewModel = hiltViewModel()
    val externalApps by externalViewModel.apps.collectAsStateWithLifecycle()
    val externalAccounts by externalViewModel.accounts.collectAsStateWithLifecycle()
    val scanningAccounts by externalViewModel.scanningAccounts.collectAsStateWithLifecycle()
    val externalInstalledKeys by externalViewModel.installedKeys.collectAsStateWithLifecycle()
    val isRefreshingExternal by externalViewModel.isRefreshing.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        externalViewModel.refreshInstalled()
        externalViewModel.reconcileInstalledLabels()
    }

    var showAddChooser by rememberSaveable { mutableStateOf(false) }
    // The launcher's "Add a source" shortcut, read once.
    val addChooserRequested by PendingAddSourceChooser.pending.collectAsStateWithLifecycle()
    LaunchedEffect(addChooserRequested) {
        if (!addChooserRequested) return@LaunchedEffect
        showAddChooser = true
        PendingAddSourceChooser.clear()
    }
    val importObtainium = rememberObtainiumImportPicker(externalViewModel)
    var showAddExternal by rememberSaveable { mutableStateOf(false) }
    var showAddAccount by rememberSaveable { mutableStateOf(false) }
    var editingExternal by remember { mutableStateOf<ExternalApp?>(null) }
    var sendingExternal by remember { mutableStateOf<ExternalApp?>(null) }

    // What the add dialog starts out filled with when the screen was opened from a shared link: the
    // address, and an Obtainium link's settings too. Held here so it can seed whichever dialog we open.
    var prefill by rememberSaveable { mutableStateOf(SourceDraft()) }
    // A link shared into the app (system "Share" sheet, a "Get it on Omnify" badge, Obtainium) waiting to be
    // added. It's a one-shot: reading it acts on it once, then we clear it so it can't act again. The
    // screen is rebuilt several times around the add, and anything persistent (a nav arg) would
    // re-trigger every time.
    val confirmBadgeAdd by viewModel.confirmBadgeAdd.collectAsStateWithLifecycle()
    val pendingShare by PendingSharedSource.pending.collectAsStateWithLifecycle()
    LaunchedEffect(pendingShare) {
        val share = pendingShare ?: return@LaunchedEffect
        // A whole-account link (owner only) opens the account dialog; a single repo link the source
        // dialog. The chooser is skipped: we already know which one from the URL shape.
        prefill = share.draft
        if (share.isAccount) showAddAccount = true else showAddExternal = true
        // Confirming leaves the dialog as an empty form for the user to fill in and submit, same as
        // opening it by hand. Off (the default): the add starts right here with the dialog's own
        // defaults, so the dialog the two lines above just opened has nothing to show yet but its own
        // loading state, and closes itself the moment that finishes, same as it would after a manual
        // submit. The form itself is only ever seen if the add needs the user's attention: a failure
        // leaves the dialog on that same pre-filled form instead of just a toast, so there's still
        // something to act on.
        if (!confirmBadgeAdd) {
            if (share.isAccount) {
                externalViewModel.addAccount(
                    url = share.draft.url,
                    customName = "",
                    includeForks = false,
                    muteUpdates = false,
                    apkFilter = "",
                    versionIncludeFilter = "",
                    versionExcludeFilter = "",
                )
            } else {
                externalViewModel.addSource(
                    url = share.draft.url,
                    prereleases = share.draft.prereleases,
                    customName = share.draft.name,
                    apkFilter = share.draft.apkFilter,
                    versionIncludeFilter = share.draft.versionIncludeFilter,
                )
            }
        }
        PendingSharedSource.clear()
    }

    // Each tab lists its sources one after another, sorted alphabetically by display name. Now that
    // every repo has a real logo (or a letter monogram), the icons make scanning easy without grouping.
    // Account sources show as one row each; the apps they discovered are folded into that account, so the
    // flat list shows only standalone (single-repo) sources, with the accounts listed above them.
    val sortedAccounts = remember(externalAccounts) {
        externalAccounts.sortedBy { it.label.trim().lowercase() }
    }
    val accountAppCounts = remember(externalApps) {
        externalApps.mapNotNull { it.accountKey }.groupingBy { it }.eachCount()
    }
    val sortedExternalApps = remember(externalApps) {
        externalApps.filter { it.accountKey == null }.sortedBy { it.label.trim().lowercase() }
    }
    // Omnify's own suggestions (see ExternalApp.curated/ExternalAccount.curated) get their own
    // tab, separate from whatever the user added themselves.
    val regularAccounts = remember(sortedAccounts) {
        sortedAccounts.filter { !it.curated }
    }
    val curatedAccounts = remember(sortedAccounts) {
        sortedAccounts.filter { it.curated }
    }
    val regularExternalApps = remember(sortedExternalApps) {
        sortedExternalApps.filter { !it.curated }
    }
    // Omnify's own repo is pinned first (its brand icon anchors the section), everything else
    // alphabetical — now that the curated pack has grown past a single entry (see MainComposeActivity's
    // curatedTvPack), plain alphabetical sorting would otherwise scatter Omnify's own entry among the
    // rest. The TV pack itself (curatedTv) is left out: on a phone it only lists apps that don't run
    // there.
    val curatedExternalApps = remember(sortedExternalApps) {
        sortedExternalApps.filter { it.curated && !it.curatedTv }
            .sortedBy { if (it.key == ExternalApp.OMNIFY_REPO_KEY) "" else it.label.trim().lowercase() }
    }
    // A repository the user added themselves comes first: it's the one they went looking for and the
    // one they'll come back to, and sorted purely by name it would sit lost among the several dozen
    // Omnify already ships with. Everything else stays alphabetical below it.
    val sortedRepos = remember(repos) {
        repos.sortedWith(
            compareBy<Repo> { it.address.trimEnd('/') in Repository.defaultAddresses }
                .thenBy { it.name.trim().lowercase() },
        )
    }

    // Saved, so that coming back from a repository or a source opened from a tab lands on that tab again.
    var selectedTab by rememberSaveable { mutableStateOf(RepoTab.EXTERNAL) }
    // Each tab keeps where it was scrolled to.
    val listStates = RepoTab.entries.map { rememberLazyListState() }
    // The tabs' pages, swiped as the home's are or faded through to a tab picked (see TabPages).
    val tabPages = rememberTabPages(selectedTab.ordinal, RepoTab.entries.size) { page ->
        selectedTab = RepoTab.entries[page]
    }

    // TV / D-pad: the header doesn't release focus downward on its own; this lets "down" drop from the
    // header into the list. No effect on touch.
    val contentFocusRequester = remember { FocusRequester() }
    val isTelevision = LocalIsTelevision.current
    val header = rememberCollapsibleHeader(endsWithTabs = true)
    // A tab too short to scroll would otherwise leave a hidden header no way back.
    header.RevealOnChange(selectedTab)
    // Android TV must always land the D-pad focus somewhere on entry, or a remote press with nothing
    // focused times out input dispatch and kills the app. Retried briefly because the list isn't laid
    // out on the very first frame. No-op on touch.
    if (isTelevision) {
        LaunchedEffect(Unit) {
            repeat(20) {
                if (runCatching { contentFocusRequester.requestFocus() }.isSuccess) return@LaunchedEffect
                delay(50)
            }
        }
    }

    Scaffold(
        modifier = header.scaffoldModifier,
        topBar = {
            Column(modifier = header.headerModifier.tvDpadDownTo(contentFocusRequester)) {
                TopAppBar(
                    colors = accentTopAppBarColors(),
                    expandedHeight = AccentBarHeight,
                    title = {
                        // As on the home: the page's name hands its place to the sync bar while a sync runs.
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            RepositoriesBadge()
                            Spacer(Modifier.width(12.dp))
                            HeaderTitleOrSync(
                                syncing = isSyncing || isRefreshingExternal,
                                syncFraction = syncFraction,
                                onCancel = {
                                    viewModel.cancelSync()
                                    externalViewModel.cancelRefresh()
                                },
                                modifier = Modifier.weight(1f),
                            ) { clip ->
                                Text(text = stringResource(R.string.repositories), modifier = clip)
                            }
                        }
                    },
                    navigationIcon = { BackButton(onBackClick) },
                    actions = {
                        IconButton(onClick = { showAddChooser = true }) {
                            Icon(
                                painterResource(R.drawable.ic_tabler_plus),
                                contentDescription = stringResource(R.string.add_source_title),
                            )
                        }
                    },
                )
                AccentTabs(
                    labels = RepoTab.entries.map { stringResource(it.label) },
                    selectedIndex = selectedTab.ordinal,
                    onSelect = { selectedTab = RepoTab.entries[it] },
                    icons = RepoTab.entries.map { it.icon },
                    style = homeTabsStyle,
                    position = { tabPages.position },
                )
            }
        },
    ) { contentPadding ->
        FloatingAppCardsBackground(Modifier.padding(contentPadding.forFloatingBackground()))
        val direction = LocalLayoutDirection.current
        TabPager(
            pages = tabPages,
            swipeable = pageSwiping && !isTelevision,
            key = { RepoTab.entries[it] },
            isIdle = { !listStates[selectedTab.ordinal].isScrollInProgress },
        ) { page ->
            val tab = RepoTab.entries[page]
            val buildStage = rememberBuildStage(listStates[page])
            LazyColumn(
                state = listStates[page],
                contentPadding = PaddingValues(
                    start = contentPadding.calculateStartPadding(direction),
                    top = contentPadding.calculateTopPadding(),
                    end = contentPadding.calculateEndPadding(direction),
                    // The card's end kept clear of the navigation bar, as its top is of the header.
                    bottom = contentPadding.calculateBottomPadding() + 16.dp,
                ),
                // Filling the page, so a swipe is caught over all of it, a short list's empty end too.
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (tab == selectedTab) Modifier.focusRequester(contentFocusRequester) else Modifier)
                    .focusGroup(),
            ) {
                when (tab) {
                    RepoTab.EXTERNAL -> repoTab(
                        tab = RepoTab.EXTERNAL,
                        total = regularAccounts.size + regularExternalApps.size,
                        enabled = regularAccounts.count { it.enabled } + regularExternalApps.count { it.enabled },
                        buildStage = buildStage,
                    ) {
                        if (regularAccounts.isEmpty() && regularExternalApps.isEmpty()) {
                            row("external-empty") {
                                Text(
                                    text = stringResource(R.string.external_empty_hint),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp),
                                )
                            }
                        }
                        regularAccounts.forEach { account ->
                            row("acc-${account.key}") {
                                ExternalAccountItem(
                                    account = account,
                                    appCount = accountAppCounts[account.key] ?: 0,
                                    isScanning = account.key in scanningAccounts,
                                    onOpen = { onAccountClick(account.key) },
                                    onToggle = { externalViewModel.setAccountEnabled(account, !account.enabled) },
                                    onRescan = { externalViewModel.rescanAccount(account) },
                                    onRemove = { externalViewModel.removeAccount(account) },
                                )
                            }
                        }
                        regularExternalApps.forEach { app ->
                            row("ext-${app.key}") {
                                ExternalSourceItem(
                                    app = app,
                                    isInstalled = app.key in externalInstalledKeys,
                                    onOpen = { onSourceClick(app.key) },
                                    onToggle = { externalViewModel.setSourceEnabled(app, !app.enabled) },
                                    onEdit = { editingExternal = app },
                                    onSend = { sendingExternal = app },
                                    onRemove = { externalViewModel.remove(app.key) },
                                )
                            }
                        }
                    }

                    RepoTab.FDROID -> repoTab(
                        tab = RepoTab.FDROID,
                        total = sortedRepos.size,
                        enabled = sortedRepos.count { it.enabled },
                        buildStage = buildStage,
                    ) {
                        sortedRepos.forEach { repo ->
                            row("repo-${repo.id}") {
                                RepoItem(
                                    onClick = { onRepoClick(repo.id) }.takeUnless { TestRepository.hides(repo.address) },
                                    onToggle = { viewModel.toggleRepo(repo) },
                                    repo = repo,
                                    isSyncing = repo.id in syncingRepoIds,
                                )
                            }
                        }
                    }

                    // A hand-picked, growing set of sources Omnify itself suggests (starting with its own
                    // repo), separate from anything the user added themselves, disabled by default (aside
                    // from Omnify's own update channel, seeded active), left entirely to the user to opt
                    // into. The Omnify repo itself leads the tab, with the Victor-root account (every other
                    // app of its own author) right below it. Both are curated, but the repo is the one
                    // people actually want first (it's Omnify's own update channel).
                    RepoTab.OMNIFY -> repoTab(
                        tab = RepoTab.OMNIFY,
                        total = curatedExternalApps.size + curatedAccounts.size,
                        enabled = curatedExternalApps.count { it.enabled } + curatedAccounts.count { it.enabled },
                        buildStage = buildStage,
                    ) {
                        curatedExternalApps.forEach { app ->
                            row("ext-${app.key}") {
                                ExternalSourceItem(
                                    app = app,
                                    isInstalled = app.key in externalInstalledKeys,
                                    onOpen = { onSourceClick(app.key) },
                                    onToggle = { externalViewModel.setSourceEnabled(app, !app.enabled) },
                                    onEdit = null,
                                    onSend = null,
                                    onRemove = null,
                                )
                            }
                        }
                        curatedAccounts.forEach { account ->
                            row("acc-${account.key}") {
                                ExternalAccountItem(
                                    account = account,
                                    appCount = accountAppCounts[account.key] ?: 0,
                                    isScanning = account.key in scanningAccounts,
                                    onOpen = { onAccountClick(account.key) },
                                    onToggle = { externalViewModel.setAccountEnabled(account, !account.enabled) },
                                    onRescan = { externalViewModel.rescanAccount(account) },
                                    onRemove = { externalViewModel.removeAccount(account) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddChooser) {
        AddSourceChooserDialog(
            onDismiss = { showAddChooser = false },
            onChooseFdroid = {
                showAddChooser = false
                onAddRepo()
            },
            onChooseExternal = {
                showAddChooser = false
                showAddExternal = true
            },
            onChooseAccount = {
                showAddChooser = false
                showAddAccount = true
            },
            onChooseObtainium = {
                showAddChooser = false
                selectedTab = RepoTab.EXTERNAL
                importObtainium()
            },
            onChooseScan = if (LocalContext.current.canScanQrCodes()) {
                {
                    showAddChooser = false
                    onScanQr()
                }
            } else {
                null
            },
        )
    }
    if (showAddAccount) {
        val addState by externalViewModel.addState.collectAsStateWithLifecycle()
        val hasGithubToken by externalViewModel.hasGithubToken.collectAsStateWithLifecycle()
        val githubRemaining by externalViewModel.githubRateLimitRemaining.collectAsStateWithLifecycle()
        LaunchedEffect(addState) {
            if (addState == AddSourceState.SUCCESS) {
                showAddAccount = false
                // Where what was just added shows.
                selectedTab = RepoTab.EXTERNAL
                prefill = SourceDraft()
                externalViewModel.consumeAddState()
            }
        }
        AddExternalAccountDialog(
            // Treat SUCCESS as still loading, so the dialog doesn't flip back to the form for one frame
            // before closing (see the source dialog above).
            isLoading = addState != AddSourceState.IDLE,
            hasGithubToken = hasGithubToken,
            githubRemaining = githubRemaining,
            initialUrl = prefill.url,
            onDismiss = {
                showAddAccount = false
                prefill = SourceDraft()
                externalViewModel.consumeAddState()
            },
            onAdd = { url, customName, includeForks, muteUpdates, apkFilter, versionIncludeFilter,
                versionExcludeFilter ->
                externalViewModel.addAccount(
                    url = url,
                    customName = customName,
                    includeForks = includeForks,
                    muteUpdates = muteUpdates,
                    apkFilter = apkFilter,
                    versionIncludeFilter = versionIncludeFilter,
                    versionExcludeFilter = versionExcludeFilter,
                )
            },
        )
    }
    if (showAddExternal) {
        val addState by externalViewModel.addState.collectAsStateWithLifecycle()
        val addError by externalViewModel.addError.collectAsStateWithLifecycle()
        val appFamilies by externalViewModel.appFamilies.collectAsStateWithLifecycle()
        val hasGithubToken by externalViewModel.hasGithubToken.collectAsStateWithLifecycle()
        val githubRemaining by externalViewModel.githubRateLimitRemaining.collectAsStateWithLifecycle()
        // Keep the dialog up (with a spinner) until the add actually finishes, then close on success —
        // so a slow GitHub response can't make it look like nothing happened.
        LaunchedEffect(addState) {
            if (addState == AddSourceState.SUCCESS) {
                showAddExternal = false
                selectedTab = RepoTab.EXTERNAL
                prefill = SourceDraft()
                externalViewModel.consumeAddState()
            }
        }
        AddExternalSourceDialog(
            // Treat SUCCESS as still loading: the close runs a frame later (in the effect above), and
            // without this the dialog would flip back from the spinner to the full form for that one
            // frame before closing — a visible flash, most obvious with a pre-filled shared URL.
            isLoading = addState != AddSourceState.IDLE,
            errorMessage = addError,
            appFamilies = appFamilies,
            hasGithubToken = hasGithubToken,
            githubRemaining = githubRemaining,
            initial = prefill,
            onDismiss = {
                showAddExternal = false
                prefill = SourceDraft()
                externalViewModel.consumeAddState()
            },
            onAdd = externalViewModel::addSource,
            onAddFamilies = externalViewModel::addFamilies,
        )
    }
    sendingExternal?.let { app ->
        QuickShareSendDialog(app = app, onDismiss = { sendingExternal = null })
    }
    editingExternal?.let { app ->
        // Launcher icons found in the repo, for the picker. null = still loading, empty = none found.
        val iconCandidates by produceState<List<String>?>(initialValue = null, app.key) {
            value = externalViewModel.loadIconCandidates(app)
        }
        EditExternalSourceDialog(
            app = app,
            iconCandidates = iconCandidates,
            onDismiss = { editingExternal = null },
            onSave = { customName, muteUpdates, apkFilter, versionIncludeFilter, versionExcludeFilter,
                iconUrl ->
                externalViewModel.updateSource(
                    app = app,
                    customName = customName,
                    muteUpdates = muteUpdates,
                    apkFilter = apkFilter,
                    versionIncludeFilter = versionIncludeFilter,
                    versionExcludeFilter = versionExcludeFilter,
                    iconUrl = iconUrl,
                )
                editingExternal = null
            },
        )
    }
}

/** The uppercase first letter (or digit) of a name for the monogram avatar; non-alphanumeric starts
 *  (and anything past Z) fold to '#'. */
private fun letterOf(name: String): Char {
    val first = name.trim().firstOrNull { it.isLetterOrDigit() }?.uppercaseChar() ?: return '#'
    return if (first in 'A'..'Z') first else '#'
}

/** A repo's icon: a bundled glyph ([fallbackRes]) when set, else the synced repo icon when it loads,
 *  else the themed letter monogram, so every repo has a distinct, recognizable avatar even when its
 *  index ships no icon. */
@Composable
internal fun RepoIcon(
    iconUrl: String?,
    fallbackUrl: String?,
    name: String,
    modifier: Modifier = Modifier,
    fallbackRes: Int? = null,
    version: Long? = null,
) {
    val shape = MaterialTheme.shapes.large
    // Prefer our curated logo when we have one: those default repos were hand-picked precisely because
    // their own declared icon is unusable (the generic F-Droid placeholder or a QR code), so a synced
    // icon must not override it once the repo is enabled and synced. Repos with no curated logo just use
    // their synced icon. Only the letter monogram remains if neither is available or the image fails to
    // load. Logos are always shown in full colour (no greyscale/dim): the toggle already signals the
    // on/off state, and most default repos are disabled, so dimming them all made the list look faded.
    val url = fallbackUrl?.takeIf { it.isNotBlank() } ?: iconUrl
    var failed by remember(url) { mutableStateOf(false) }
    // Cached under the repository's index timestamp as well as its URL, when there is one. A logo
    // replaced on the server keeps its file name, so nothing about the address changes and the copy
    // already on disk went on being served: the old picture stayed on screen for as long as that copy
    // survived, with nothing anywhere saying why. A new index means a new key, so the logo is fetched
    // again and follows the repository it belongs to.
    val context = LocalContext.current
    val request = remember(url, version, context) { repoIconRequest(context, url, version) }
    Box(
        modifier = modifier.clip(shape),
        contentAlignment = Alignment.Center,
    ) {
        when {
            // A bundled glyph (the "multiple apps" icon for collection repos) wins over the synced icon,
            // which for those repos is only a QR code. Drawn as a tinted glyph on a themed tile.
            fallbackRes != null -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(fallbackRes),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp),
                )
            }

            !url.isNullOrBlank() && !failed -> AsyncImage(
                model = request,
                contentDescription = null,
                // What was drawn, not what was asked for: an image that failed is quietly swapped for
                // the icon.png beside it (see FallbackIconInterceptor), so the two can differ and only
                // the second one is on screen.
                onSuccess = {
                    trailRepoIcon {
                        "load: $name asked [$url] and drew [${it.result.request.data}] " +
                            "from ${it.result.dataSource}"
                    }
                },
                onError = {
                    failed = true
                    trailRepoIcon { "load: $name failed on [$url]: ${it.result.throwable}" }
                },
                modifier = Modifier.fillMaxSize(),
            )

            else -> MonogramAvatar(name = name)
        }
    }
}

/** The request [RepoIcon] makes for a repository's logo, kept in one place so that a logo fetched ahead
 *  of time (see the welcome page) is the very one the icon then finds in the cache. */
internal fun repoIconRequest(context: Context, url: String?, version: Long?): ImageRequest =
    ImageRequest.Builder(context)
        .data(url)
        .apply {
            version?.let {
                memoryCacheKey("$url@$it")
                diskCacheKey("$url@$it")
            }
        }
        .build()

/** The fallback avatar: the name's first letter on a theme container colour, picked deterministically
 *  from the letter so a given repo keeps a stable colour. The caller handles any disabled dimming. */
@Composable
private fun MonogramAvatar(name: String) {
    val letter = letterOf(name)
    val palette = listOf(
        MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer,
        MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer,
        MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer,
    )
    val (background, foreground) = palette[letter.code % palette.size]
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = letter.toString(),
            style = MaterialTheme.typography.titleLarge,
            color = foreground,
        )
    }
}

/** The last [AppLauncherIcon] rendered and the configuration it was rendered under, shared by every
 *  row and screen showing it so the same picture isn't read and drawn again on the main thread each
 *  time one composes. Only touched from composition, i.e. the main thread. */
private var appLauncherIconCache: Pair<Configuration, ImageBitmap>? = null

/** The app's own launcher icon, rendered from the package manager (always present and correct across
 *  Android versions), test or beta mark included: the running build's, for the welcome page. */
@Composable
internal fun AppLauncherIcon(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val shape = MaterialTheme.shapes.large
    val icon = remember {
        appLauncherIconCache?.takeIf { it.first == configuration }?.second
            ?: runCatching {
                context.packageManager.getApplicationIcon(context.packageName)
                    .toBitmap(width = 192, height = 192)
                    .asImageBitmap()
            }.getOrNull()?.also { appLauncherIconCache = Configuration(configuration) to it }
    }
    Box(modifier = modifier.clip(shape), contentAlignment = Alignment.Center) {
        if (icon != null) {
            Image(bitmap = icon, contentDescription = null, modifier = Modifier.fillMaxSize())
        } else {
            MonogramAvatar(name = "Omnify")
        }
    }
}

/** Omnify's logo as its regular build shows it, for the rows standing for its public releases and for
 *  the account they come from: those are the same whatever build is running, so unlike
 *  [AppLauncherIcon] they never carry a test or beta mark. */
@Composable
internal fun OmnifyLogoIcon(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .background(colorResource(R.color.ic_launcher_background)),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_omnify_logo),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(0.62f),
        )
    }
}

/** The page's tabs, named and drawn as the home's ([label], [icon]), each counting above its list its
 *  sources or repositories ([count]) and how many are on ([enabledCount]). */
internal enum class RepoTab(
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int,
    @param:PluralsRes val count: Int,
    @param:PluralsRes val enabledCount: Int,
) {
    EXTERNAL(
        label = R.string.tab_external,
        icon = R.drawable.ic_home_tab_external,
        count = R.plurals.repo_tab_sources_COUNT,
        enabledCount = R.plurals.repo_tab_enabled_sources_COUNT,
    ),
    FDROID(
        label = R.string.fdroid_name,
        icon = R.drawable.ic_fdroid,
        count = R.plurals.repo_tab_repositories_COUNT,
        enabledCount = R.plurals.repo_tab_enabled_repositories_COUNT,
    ),
    OMNIFY(
        label = R.string.installer_self_name,
        icon = R.drawable.ic_omnify_logo,
        count = R.plurals.repo_tab_sources_COUNT,
        enabledCount = R.plurals.repo_tab_enabled_sources_COUNT,
    ),
}

/** The header's square beside the page's name, a repository's box in it: a reminder of the home's own. */
@Composable
private fun RepositoriesBadge() {
    HeaderBadge {
        Icon(
            painter = painterResource(R.drawable.ic_tabler_box),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(26.dp),
        )
    }
}

/** [tab]'s list: its counts ([total], [enabled] of them on), then its rows ([build]) in a card like the
 *  settings' ([lazySectionCard]). */
internal fun LazyListScope.repoTab(
    tab: RepoTab,
    total: Int,
    enabled: Int,
    // How many rows may be built yet (see rememberBuildStage).
    buildStage: Int = Int.MAX_VALUE,
    build: LazySectionCardScope.() -> Unit,
) {
    item(key = "caption", contentType = "caption") { RepoTabCaption(tab, total, enabled) }
    lazySectionCard(buildStage, build)
}

/** How many sources or repositories a tab holds and how many are on, above its list. On a television,
 *  where nothing stands above it, centred between the screen's top and the card's. */
@Composable
private fun RepoTabCaption(tab: RepoTab, total: Int, enabled: Int) {
    Text(
        text = pluralStringResource(tab.count, total, total) + " · " +
            pluralStringResource(tab.enabledCount, enabled, enabled),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        maxLines = 1,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = if (LocalIsTelevision.current) 16.dp else 8.dp),
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RepoItem(
    // Null for a repository whose page would show what must stay hidden (see TestRepository).
    onClick: (() -> Unit)?,
    onToggle: () -> Unit,
    repo: Repo,
    // Whether this specific repo's own sync is currently enqueued/running (see
    // RepoListViewModel.syncingRepoIds) — shown as a ring around the repo's own icon instead of only
    // the screen-wide banner, so enabling several repos in quick succession shows each one's own status
    // without the row changing size (which would risk mistapping the next one).
    isSyncing: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            // Not directly focusable/clickable itself: it used to be, with the toggle further down also
            // independently focusable inside it, and a parent that's focusable AND contains focusable
            // children breaks D-pad navigation (the children become unreachable — Compose's directional
            // focus search won't descend into the currently-focused node's own subtree) and could show
            // two focus highlights competing at once. A focusGroup instead: itself never gets focus, so
            // the row-open target below and the toggle are true siblings the remote can move between.
            .focusGroup()
            .then(modifier),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = if (isSyncing) 4.dp else 12.dp,
            ),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    // TV only: a soft accent fill behind the focused row (no-op on touch).
                    .tvFocusFill(RoundedCornerShape(12.dp))
                    .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                    .padding(vertical = 4.dp),
            ) {
                RepoIcon(
                    iconUrl = repo.icon?.path,
                    fallbackUrl = defaultRepoIcon(repo.address),
                    name = repo.name,
                    modifier = Modifier.size(48.dp),
                    fallbackRes = defaultRepoIconRes(repo.address),
                    version = repo.versionInfo?.timestamp,
                )
                Spacer(modifier = Modifier.size(16.dp))
                Column(modifier = Modifier.weight(1F)) {
                    Text(
                        text = repo.name,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (repo.description.isNotEmpty()) {
                        Text(
                            text = remember(repo.description) { RepoDescriptions.of(repo.description) },
                            overflow = TextOverflow.Ellipsis,
                            maxLines = 4,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.size(8.dp))
            Switch(
                checked = repo.enabled,
                onCheckedChange = { onToggle() },
                modifier = Modifier.tvFocusScale(),
            )
        }
        // This repo's own sync progress — shown right on its row instead of only the screen-wide
        // banner, so enabling several repos in quick succession shows each one's own status.
        if (isSyncing) {
            // Its own layer, so its every frame doesn't draw again what it sits in (see LoadingBar).
            BarOrDots(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 4.dp, bottom = 12.dp)
                    .graphicsLayer(),
            ) { LinearWavyProgressIndicator(it) }
        }
    }
}

/** A tracked external source as a management row: logo, name, owner/repo, an enable/disable toggle
 *  (like a repo) and edit/remove buttons. App actions (install, launch…) intentionally live elsewhere,
 *  on the External tab; this row only manages the source, and sends it to a paired device ([onSend]).
 *  [onEdit]/[onSend]/[onRemove] are null for a pinned built-in source (the Omnify repo), which can
 *  only be toggled. */
@Composable
private fun ExternalSourceItem(
    app: ExternalApp,
    isInstalled: Boolean,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    onEdit: (() -> Unit)?,
    onSend: (() -> Unit)?,
    onRemove: (() -> Unit)?,
) {
    val contentAlpha = if (app.enabled) 1f else 0.4f
    // Not directly focusable/clickable itself — see RepoItem's identical focusGroup comment: a row that's
    // both focusable AND contains focusable children (the toggle, the overflow menu) breaks D-pad
    // navigation between them and can show two competing focus highlights at once. The icon/name area
    // below carries its own dedicated click target instead, as a true sibling of the toggle and menu.
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .focusGroup()
            .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
    ) {
        // Tapping this opens the source's single app directly: a single-repo source maps to exactly one
        // app, so there's no separate app list to show (only accounts get that).
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                // TV only: a soft accent fill behind the focused row (no-op on touch).
                .tvFocusFill(RoundedCornerShape(12.dp))
                .clickable(onClick = onOpen)
                .padding(vertical = 4.dp),
        ) {
            ExternalAppIcon(
                app = app,
                isInstalled = isInstalled,
                size = 48.dp,
                modifier = Modifier.alpha(contentAlpha),
            )
            Spacer(modifier = Modifier.size(16.dp))
            Column(
                modifier = Modifier
                    .weight(1F)
                    .alpha(contentAlpha),
            ) {
                Text(
                    text = app.label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${app.sourceLabel} · ${app.path}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(modifier = Modifier.size(8.dp))
        // Edit / remove live in an overflow menu so the row stays narrow and the source name has room
        // (three trailing buttons truncated it). It sits before the toggle so every toggle lines up at
        // the far right. The pinned Omnify source has neither action, so no menu.
        if (onEdit != null || onSend != null || onRemove != null) {
            OverflowMenu(title = app.label) { run ->
                if (onEdit != null) {
                    ActionSettingItem(
                        title = stringResource(R.string.external_edit_source),
                        description = null,
                        onClick = { run(onEdit) },
                        icon = rememberVectorPainter(Icons.Default.Edit),
                    )
                }
                if (onSend != null) {
                    ActionSettingItem(
                        title = stringResource(R.string.quick_share_title),
                        description = null,
                        onClick = { run(onSend) },
                        icon = painterResource(R.drawable.ic_tv_device),
                    )
                }
                if (onRemove != null) {
                    ActionSettingItem(
                        title = stringResource(R.string.external_remove),
                        description = null,
                        onClick = { run(onRemove) },
                        icon = painterResource(R.drawable.ic_tabler_trash),
                    )
                }
            }
        }
        Switch(
            checked = app.enabled,
            onCheckedChange = { onToggle() },
            modifier = Modifier.tvFocusScale(),
        )
    }
}

/**
 * A kebab (⋮) button opening a bottom sheet of a row's actions under the row's [title], keeping the row
 * compact. [content] lays out the actions; each runs its own through `run`, which lets the sheet slide
 * away before the action opens anything of its own.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OverflowMenu(title: String, content: @Composable ColumnScope.(run: (() -> Unit) -> Unit) -> Unit) {
    var open by remember { mutableStateOf(false) }
    IconButton(onClick = { open = true }, modifier = Modifier.tvFocusScale()) {
        Icon(
            imageVector = Icons.Default.MoreVert,
            contentDescription = stringResource(R.string.more_options),
        )
    }
    if (!open) return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val sheetColor = accentSheetColor()
    ModalBottomSheet(
        onDismissRequest = { open = false },
        sheetState = sheetState,
        containerColor = sheetColor,
    ) {
        // The sheet runs on under the navigation bar.
        DialogNavigationBarShowsContent(lightContent = sheetColor.luminance() > 0.5f)
        Column(modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 16.dp)) {
            // Lined up with the actions' tiles below.
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
            )
            content { action ->
                scope.launch { sheetState.hide() }.invokeOnCompletion {
                    open = false
                    action()
                }
            }
        }
    }
}

/** A whole-account source as a management row: the account avatar, its name, "provider · N apps", an
 *  enable/disable toggle (which cascades to its apps), a rescan button (look for newly published apps)
 *  and a remove button. The account's individual apps appear on the External tab. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ExternalAccountItem(
    account: ExternalAccount,
    appCount: Int,
    isScanning: Boolean,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    onRescan: () -> Unit,
    onRemove: () -> Unit,
) {
    val contentAlpha = if (account.enabled) 1f else 0.4f
    // Not directly focusable/clickable itself — see RepoItem's identical focusGroup comment: a row that's
    // both focusable AND contains focusable children (the toggle, the overflow menu) breaks D-pad
    // navigation between them and can show two competing focus highlights at once. The icon/name area
    // below carries its own dedicated click target instead, as a true sibling of the toggle and menu.
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .focusGroup()
            .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
    ) {
        // Tapping this opens the account's detail screen (its list of apps), like tapping an F-Droid repo.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                // TV only: a soft accent fill behind the focused row (no-op on touch).
                .tvFocusFill(RoundedCornerShape(12.dp))
                .clickable(onClick = onOpen)
                .padding(vertical = 4.dp),
        ) {
            if (account.key == ExternalAccount.OMNIFY_KEY) {
                // The built-in Omnify source is branded with the app's own logo so it's recognisable.
                OmnifyLogoIcon(
                    modifier = Modifier
                        .size(48.dp)
                        .alpha(contentAlpha),
                )
            } else {
                RepoIcon(
                    iconUrl = account.iconUrl,
                    fallbackUrl = null,
                    name = account.label,
                    modifier = Modifier
                        .size(48.dp)
                        .alpha(contentAlpha),
                )
            }
            Spacer(modifier = Modifier.size(16.dp))
            Column(
                modifier = Modifier
                    .weight(1F)
                    .alpha(contentAlpha),
            ) {
                Text(text = account.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                // Subtitle: the app count once known; "disabled" while off (it isn't scanned until
                // enabled); a spinner + "searching…" during the first scan of a freshly-enabled account
                // (isFirstScan); a spinner alone, count untouched, during a later manual rescan of an
                // already-populated account (the isScanning param, see ExternalAppsViewModel.rescanAccount).
                val isFirstScan = account.enabled && appCount == 0 && account.lastScan == 0L
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isFirstScan || isScanning) {
                        SpinnerOrDots(Modifier.size(12.dp).graphicsLayer()) { CircularWavyProgressIndicator(it) }
                        Spacer(modifier = Modifier.size(6.dp))
                    }
                    val status = when {
                        appCount > 0 -> stringResource(R.string.external_account_apps, appCount)
                        !account.enabled -> stringResource(R.string.external_account_disabled)
                        isFirstScan -> stringResource(R.string.external_account_scanning)
                        else -> stringResource(R.string.external_account_apps, 0)
                    }
                    Text(
                        text = "${account.sourceLabel} · $status",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.size(8.dp))
        // Rescan / remove in an overflow menu, before the toggle so every toggle lines up at the far
        // right (as for sources).
        OverflowMenu(title = account.label) { run ->
            ActionSettingItem(
                title = stringResource(R.string.external_account_rescan),
                description = null,
                onClick = { run(onRescan) },
                icon = painterResource(R.drawable.ic_tabler_refresh),
            )
            ActionSettingItem(
                title = stringResource(R.string.external_remove),
                description = null,
                onClick = { run(onRemove) },
                icon = painterResource(R.drawable.ic_tabler_trash),
            )
        }
        Switch(
            checked = account.enabled,
            onCheckedChange = { onToggle() },
            modifier = Modifier.tvFocusScale(),
        )
    }
}

/** Asks which kind of source to add: an F-Droid repository, a single external repo/app, a whole
 *  external account (all of its apps), an Obtainium export or a QR code, explaining each, then routes
 *  to the matching add flow. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AddSourceChooserDialog(
    onDismiss: () -> Unit,
    onChooseFdroid: () -> Unit,
    onChooseExternal: () -> Unit,
    onChooseAccount: () -> Unit,
    // Null where no file picker can reach the export (see hasFilePicker): the option is left out.
    onChooseObtainium: (() -> Unit)?,
    // Null where no QR code can be scanned (see canScanQrCodes): the option is left out.
    onChooseScan: (() -> Unit)? = null,
) {
    val options = buildList {
        add(
            AddSourceChoice(R.drawable.ic_tabler_box, R.string.add_source_fdroid, R.string.add_source_fdroid_desc, onChooseFdroid),
        )
        add(
            AddSourceChoice(
                R.drawable.ic_apk_install,
                R.string.add_source_external,
                R.string.add_source_external_desc,
                onChooseExternal,
            ),
        )
        add(
            AddSourceChoice(R.drawable.ic_person, R.string.add_source_account, R.string.add_source_account_desc, onChooseAccount),
        )
        if (onChooseObtainium != null) {
            add(
                AddSourceChoice(
                    R.drawable.ic_download,
                    R.string.add_source_obtainium,
                    R.string.add_source_obtainium_desc,
                    onChooseObtainium,
                ),
            )
        }
        if (onChooseScan != null) {
            add(AddSourceChoice(R.drawable.ic_tabler_qrcode, R.string.scan_qr, R.string.add_source_scan_desc, onChooseScan))
        }
    }
    val isTelevision = LocalIsTelevision.current
    // Laid out here rather than by AlertDialog, whose fixed margins around its buttons left a wide band
    // between the scrolling options and Cancel, cutting the list off well above the dialog's bottom. A
    // television lays the choices side by side, as tiles across a wider dialog, all of them in sight
    // where a list ran past the bottom of the screen.
    BasicAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = !isTelevision),
        modifier = if (isTelevision) Modifier.fillMaxWidth(0.82f) else Modifier,
    ) {
        DialogBackdropBlur()
        Surface(
            modifier = accentDialogBackground(),
            shape = AlertDialogDefaults.shape,
            color = Color.Transparent,
        ) {
            Column(modifier = Modifier.padding(top = 24.dp, bottom = 8.dp)) {
                Text(
                    text = stringResource(R.string.add_source_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = AlertDialogDefaults.titleContentColor,
                    modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
                )
                if (isTelevision) {
                    // The first tile takes the focus, so the remote starts on a choice.
                    val firstTile = remember { FocusRequester() }
                    LaunchedEffect(Unit) { runCatching { firstTile.requestFocus() } }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier
                            .height(IntrinsicSize.Max)
                            .padding(horizontal = 24.dp, vertical = 8.dp),
                    ) {
                        options.forEachIndexed { index, option ->
                            AddSourceTile(
                                option = option,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .then(if (index == 0) Modifier.focusRequester(firstTile) else Modifier),
                            )
                        }
                    }
                } else {
                    // Scrolls: the dialog caps its height, and on a small or large-font screen the last
                    // options would otherwise be squeezed out of sight.
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp),
                    ) {
                        options.forEach { option ->
                            ActionSettingItem(
                                title = stringResource(option.title),
                                description = stringResource(option.description),
                                onClick = option.onClick,
                                icon = painterResource(option.icon),
                            )
                        }
                    }
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(top = 4.dp, end = 16.dp)
                        .tvFocusScale(),
                ) {
                    Text(stringResource(R.string.cancel))
                }
            }
        }
    }
}

/** One choice of the add-source chooser: its icon, name and explanation, and what picking it does. */
private class AddSourceChoice(
    @param:DrawableRes val icon: Int,
    @param:StringRes val title: Int,
    @param:StringRes val description: Int,
    val onClick: () -> Unit,
)

/** A television's choice of the add-source chooser: its icon on a tile in the accent above its name and explanation,
 *  growing a little and filling with the accent while the remote is on it. */
@Composable
private fun AddSourceTile(option: AddSourceChoice, modifier: Modifier = Modifier) {
    Surface(
        onClick = option.onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
            .tvFocusScale(focusedScale = 1.05f)
            .tvFocusFill(MaterialTheme.shapes.large),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(20.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(52.dp)
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp)),
            ) {
                Icon(
                    painter = painterResource(option.icon),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(28.dp),
                )
            }
            Text(text = stringResource(option.title), style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(option.description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Subtle hint shown in the add-source/add-account dialogs while no GitHub token is configured: the
 * anonymous limit (60/hour) is easy to exhaust, especially discovering a whole account, and the failure
 * that follows gives no warning ahead of time. [remaining] fills in the live count once GitHub has
 * actually reported one this session; until then the generic 60/hour figure is shown.
 */
@Composable
private fun GithubLimitHint(remaining: Int?) {
    Text(
        text = if (remaining != null) {
            stringResource(R.string.external_github_limit_hint_remaining, remaining)
        } else {
            stringResource(R.string.external_github_limit_hint)
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun AddExternalSourceDialog(
    isLoading: Boolean,
    errorMessage: String?,
    appFamilies: List<AppFamilyChoice>,
    hasGithubToken: Boolean,
    githubRemaining: Int?,
    onDismiss: () -> Unit,
    onAdd: (
        url: String,
        prereleases: PrereleaseMode?,
        customName: String,
        muteUpdates: Boolean,
        apkFilter: String,
        versionIncludeFilter: String,
        versionExcludeFilter: String,
    ) -> Unit,
    onAddFamilies: (
        url: String,
        families: List<ReleaseFamily>,
        prereleases: PrereleaseMode?,
        customName: String,
        muteUpdates: Boolean,
        apkFilter: String,
        versionIncludeFilter: String,
        versionExcludeFilter: String,
    ) -> Unit,
    // What the form starts out filled with: a shared link's address, and an Obtainium link's settings.
    initial: SourceDraft = SourceDraft(),
) {
    var url by rememberSaveable(initial) { mutableStateOf(initial.url) }
    var name by rememberSaveable(initial) { mutableStateOf(initial.name) }
    var muteUpdates by rememberSaveable { mutableStateOf(false) }
    var apkFilter by rememberSaveable(initial) { mutableStateOf(initial.apkFilter) }
    var versionIncludeFilter by rememberSaveable(initial) { mutableStateOf(initial.versionIncludeFilter) }
    var versionExcludeFilter by rememberSaveable { mutableStateOf("") }
    val submit = {
        onAdd(
            url,
            // Chosen on the app's page once added; only a shared Obtainium link brings one along, the
            // default one in Settings otherwise.
            initial.prereleases,
            name,
            muteUpdates,
            apkFilter,
            versionIncludeFilter,
            versionExcludeFilter,
        )
    }
    val pickingFamily = !isLoading && appFamilies.isNotEmpty()
    // The apps ticked in the picker, by variant. Reset whenever a new repository's apps come in.
    val picked = remember(appFamilies) { mutableStateListOf<String>() }
    val submitFamilies = {
        onAddFamilies(
            url,
            appFamilies.map { it.family }.filter { it.variant in picked },
            initial.prereleases,
            name,
            muteUpdates,
            apkFilter,
            versionIncludeFilter,
            versionExcludeFilter,
        )
    }
    AccentAlertDialog(
        // Stay cancellable even while loading, so a slow/stuck request can't trap the user.
        onDismissRequest = onDismiss,
        modifier = SourceDialogMargin,
        blurBehind = true,
        title = { Text(stringResource(R.string.external_add_source)) },
        text = {
            if (isLoading) {
                // While the add runs (release lookup + repo metadata), show a clear "working" state so
                // a slow network never looks like a no-op.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    SpinnerOrDots { CircularWavyProgressIndicator(it) }
                    Text(
                        text = stringResource(R.string.external_adding),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else if (pickingFamily) {
                AppFamilyPicker(
                    choices = appFamilies,
                    picked = picked,
                    errorMessage = errorMessage,
                    onToggle = { variant -> if (!picked.remove(variant)) picked += variant },
                )
            } else {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    val urlTyping = rememberTvTyping()
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        label = { Text(stringResource(R.string.external_source_url_label)) },
                        singleLine = true,
                        isError = errorMessage != null,
                        keyboardActions = KeyboardActions(onAny = { urlTyping.stop() }),
                        readOnly = urlTyping.readOnly,
                        modifier = Modifier.tvTypeOnOk(urlTyping).fillMaxWidth(),
                    )
                    // The failure reason shown inline (a snackbar would sit behind the dialog scrim).
                    if (errorMessage != null) {
                        Spacer(Modifier.size(8.dp))
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    if (!hasGithubToken) {
                        Spacer(Modifier.size(8.dp))
                        GithubLimitHint(remaining = githubRemaining)
                    }
                    Spacer(Modifier.size(8.dp))
                    SourceOptionFields(
                        name = name,
                        onNameChange = { name = it },
                        nameHint = null,
                        muteUpdates = muteUpdates,
                        onMuteChange = { muteUpdates = it },
                        apkFilter = apkFilter,
                        onApkFilterChange = { apkFilter = it },
                        versionIncludeFilter = versionIncludeFilter,
                        onVersionIncludeFilterChange = { versionIncludeFilter = it },
                        versionExcludeFilter = versionExcludeFilter,
                        onVersionExcludeFilterChange = { versionExcludeFilter = it },
                    )
                }
            }
        },
        confirmButton = {
            if (!isLoading) {
                TextButton(
                    onClick = if (pickingFamily) submitFamilies else submit,
                    enabled = if (pickingFamily) picked.isNotEmpty() else url.isNotBlank(),
                ) {
                    Text(stringResource(R.string.external_add))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

/**
 * Asks which apps to follow in a repository publishing several: one row per app, ticked or not, with its
 * newest release's tag and APK so it can be told apart even when its name is cryptic. An app a source
 * already follows stays ticked and can't be picked again.
 */
@Composable
private fun AppFamilyPicker(
    choices: List<AppFamilyChoice>,
    picked: List<String>,
    errorMessage: String?,
    onToggle: (variant: String) -> Unit,
) {
    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
        Text(
            text = stringResource(R.string.external_pick_app_families),
            style = MaterialTheme.typography.bodyMedium,
        )
        // A failure for one of the picked apps, shown here since the picker stays up for another try.
        if (errorMessage != null) {
            Spacer(Modifier.size(8.dp))
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        Spacer(Modifier.size(8.dp))
        choices.forEach { (family, followed) ->
            val variant = family.variant
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    // TV only: a soft accent fill behind the focused option (no-op on touch).
                    .tvFocusFill(RoundedCornerShape(8.dp))
                    .toggleable(
                        value = followed || variant in picked,
                        enabled = !followed,
                        role = Role.Checkbox,
                        onValueChange = { onToggle(variant) },
                    )
                    .padding(horizontal = 4.dp, vertical = 6.dp),
            ) {
                Checkbox(checked = followed || variant in picked, onCheckedChange = null, enabled = !followed)
                Column(modifier = Modifier.padding(start = 8.dp)) {
                    Text(text = family.name, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = if (followed) {
                            stringResource(R.string.external_family_followed)
                        } else {
                            val apkName = family.latest.apkFileName(filter = family.apkFilter)
                            listOfNotNull(family.latest.tag, apkName).joinToString(" · ")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Adds a whole-account source: an account URL plus the same per-source options (applied to every
 *  discovered app) and an "include forks" toggle (some accounts publish their apps as forks). */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun AddExternalAccountDialog(
    isLoading: Boolean,
    hasGithubToken: Boolean,
    githubRemaining: Int?,
    onDismiss: () -> Unit,
    onAdd: (
        url: String,
        customName: String,
        includeForks: Boolean,
        muteUpdates: Boolean,
        apkFilter: String,
        versionIncludeFilter: String,
        versionExcludeFilter: String,
    ) -> Unit,
    initialUrl: String = "",
) {
    var url by rememberSaveable(initialUrl) { mutableStateOf(initialUrl) }
    var name by rememberSaveable { mutableStateOf("") }
    var includeForks by rememberSaveable { mutableStateOf(false) }
    var muteUpdates by rememberSaveable { mutableStateOf(false) }
    var apkFilter by rememberSaveable { mutableStateOf("") }
    var versionIncludeFilter by rememberSaveable { mutableStateOf("") }
    var versionExcludeFilter by rememberSaveable { mutableStateOf("") }
    AccentAlertDialog(
        onDismissRequest = onDismiss,
        modifier = SourceDialogMargin,
        blurBehind = true,
        title = { Text(stringResource(R.string.external_add_account)) },
        text = {
            if (isLoading) {
                // Discovery lists the account's repos and checks each for a release, which can take a
                // while, so show a clear "working" state.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    SpinnerOrDots { CircularWavyProgressIndicator(it) }
                    Text(
                        text = stringResource(R.string.external_account_adding),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    val urlTyping = rememberTvTyping()
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it },
                        label = { Text(stringResource(R.string.external_account_url_label)) },
                        singleLine = true,
                        keyboardActions = KeyboardActions(onAny = { urlTyping.stop() }),
                        readOnly = urlTyping.readOnly,
                        modifier = Modifier.tvTypeOnOk(urlTyping).fillMaxWidth(),
                    )
                    // Discovering a whole account is the single heaviest external-source action (one
                    // call per repo just to check for a release), so this is exactly where running low
                    // on the anonymous budget bites hardest — worth flagging before it does.
                    if (!hasGithubToken) {
                        Spacer(Modifier.size(8.dp))
                        GithubLimitHint(remaining = githubRemaining)
                    }
                    Spacer(Modifier.size(8.dp))
                    SourceOptionFields(
                        name = name,
                        onNameChange = { name = it },
                        nameHint = null,
                        muteUpdates = muteUpdates,
                        onMuteChange = { muteUpdates = it },
                        apkFilter = apkFilter,
                        onApkFilterChange = { apkFilter = it },
                        versionIncludeFilter = versionIncludeFilter,
                        onVersionIncludeFilterChange = { versionIncludeFilter = it },
                        versionExcludeFilter = versionExcludeFilter,
                        onVersionExcludeFilterChange = { versionExcludeFilter = it },
                        extraOptions = {
                            CheckboxRow(
                                checked = includeForks,
                                onCheckedChange = { includeForks = it },
                                label = stringResource(R.string.external_include_forks),
                            )
                        },
                    )
                }
            }
        },
        confirmButton = {
            if (!isLoading) {
                TextButton(
                    onClick = {
                        onAdd(
                            url,
                            name,
                            includeForks,
                            muteUpdates,
                            apkFilter,
                            versionIncludeFilter,
                            versionExcludeFilter,
                        )
                    },
                    enabled = url.isNotBlank(),
                ) {
                    Text(stringResource(R.string.external_add))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

/** Edits an existing external source's settings (the URL is fixed, so it isn't shown). */
@Composable
internal fun EditExternalSourceDialog(
    app: ExternalApp,
    iconCandidates: List<String>?,
    onDismiss: () -> Unit,
    onSave: (
        customName: String,
        muteUpdates: Boolean,
        apkFilter: String,
        versionIncludeFilter: String,
        versionExcludeFilter: String,
        iconUrl: String?,
    ) -> Unit,
) {
    var name by rememberSaveable(app.key) {
        mutableStateOf(if (app.nameOverridden) app.label else "")
    }
    var muteUpdates by rememberSaveable(app.key) { mutableStateOf(app.muteUpdates) }
    var apkFilter by rememberSaveable(app.key) { mutableStateOf(app.apkFilter ?: "") }
    var versionIncludeFilter by rememberSaveable(app.key) {
        mutableStateOf(app.versionIncludeFilter ?: "")
    }
    var versionExcludeFilter by rememberSaveable(app.key) {
        mutableStateOf(app.versionExcludeFilter ?: "")
    }
    // The chosen icon URL; null means "use the account avatar / automatic".
    var selectedIcon by rememberSaveable(app.key) { mutableStateOf(app.repoIconUrl) }
    AccentAlertDialog(
        onDismissRequest = onDismiss,
        modifier = SourceDialogMargin,
        blurBehind = true,
        title = { Text(stringResource(R.string.external_edit_source)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    text = "${app.sourceLabel} · ${app.path}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.size(12.dp))
                IconPickerSection(
                    candidates = iconCandidates,
                    avatarUrl = app.iconUrl,
                    selected = selectedIcon,
                    onSelect = { selectedIcon = it },
                )
                Spacer(Modifier.size(8.dp))
                SourceOptionFields(
                    name = name,
                    onNameChange = { name = it },
                    nameHint = app.label,
                    muteUpdates = muteUpdates,
                    onMuteChange = { muteUpdates = it },
                    apkFilter = apkFilter,
                    onApkFilterChange = { apkFilter = it },
                    versionIncludeFilter = versionIncludeFilter,
                    onVersionIncludeFilterChange = { versionIncludeFilter = it },
                    versionExcludeFilter = versionExcludeFilter,
                    onVersionExcludeFilterChange = { versionExcludeFilter = it },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        name,
                        muteUpdates,
                        apkFilter,
                        versionIncludeFilter,
                        versionExcludeFilter,
                        selectedIcon,
                    )
                },
            ) {
                Text(stringResource(R.string.external_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

/**
 * The icon picker shown in the edit dialog: the launcher icons found in the source repo, plus the
 * account avatar, as selectable thumbnails. Selecting the avatar means "automatic". While the repo is
 * being scanned a small spinner shows; when nothing is found the section is hidden and the card simply
 * falls back to the avatar.
 */
@Composable
private fun IconPickerSection(
    candidates: List<String>?,
    avatarUrl: String?,
    selected: String?,
    onSelect: (String?) -> Unit,
) {
    when {
        candidates == null -> Row(verticalAlignment = Alignment.CenterVertically) {
            SpinnerOrDots(Modifier.size(18.dp)) { CircularProgressIndicator(it, strokeWidth = 2.dp) }
            Spacer(Modifier.size(8.dp))
            Text(
                text = stringResource(R.string.external_icon_searching),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        candidates.isEmpty() -> Unit

        else -> {
            Text(
                text = stringResource(R.string.external_icon_label),
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.size(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                candidates.forEach { url ->
                    IconChoice(url = url, selected = selected == url, onClick = { onSelect(url) })
                }
                if (avatarUrl != null) {
                    IconChoice(
                        url = avatarUrl,
                        selected = selected == null,
                        onClick = { onSelect(null) },
                    )
                }
            }
        }
    }
}

/** A single selectable icon thumbnail, ringed in the accent colour when chosen. */
@Composable
private fun IconChoice(url: String, selected: Boolean, onClick: () -> Unit) {
    val shape = MaterialTheme.shapes.large
    AsyncImage(
        model = url,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(56.dp)
            // TV only: the focused thumbnail grows, so focus reads distinctly from the selection ring
            // (no-op on touch).
            .tvFocusScale()
            .clip(shape)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
                shape = shape,
            )
            .clickable(onClick = onClick),
    )
}

/** Keeps the source dialogs off the top and bottom of the screen when their content is tall. */
private val SourceDialogMargin = Modifier.padding(vertical = 24.dp)

/**
 * Per-source option fields shared by the add and edit dialogs. The everyday ones stay in view; the
 * filters, only needed for an unusual repository, sit under a collapsed "Advanced options" row so the
 * dialog stays short. That row starts open when one of them is already set, so a filter shaping the
 * source is never hidden from the person editing it. [extraOptions] adds a dialog's own checkboxes
 * next to the everyday ones.
 */
@Composable
private fun SourceOptionFields(
    name: String,
    onNameChange: (String) -> Unit,
    nameHint: String?,
    muteUpdates: Boolean,
    onMuteChange: (Boolean) -> Unit,
    apkFilter: String,
    onApkFilterChange: (String) -> Unit,
    versionIncludeFilter: String,
    onVersionIncludeFilterChange: (String) -> Unit,
    versionExcludeFilter: String,
    onVersionExcludeFilterChange: (String) -> Unit,
    extraOptions: @Composable () -> Unit = {},
) {
    var showAdvanced by rememberSaveable {
        mutableStateOf(
            apkFilter.isNotBlank() || versionIncludeFilter.isNotBlank() || versionExcludeFilter.isNotBlank(),
        )
    }
    val nameTyping = rememberTvTyping()
    OutlinedTextField(
        value = name,
        onValueChange = onNameChange,
        label = { Text(stringResource(R.string.external_custom_name)) },
        placeholder = if (nameHint != null) {
            { Text(nameHint) }
        } else {
            null
        },
        singleLine = true,
        keyboardActions = KeyboardActions(onAny = { nameTyping.stop() }),
        readOnly = nameTyping.readOnly,
        modifier = Modifier.tvTypeOnOk(nameTyping).fillMaxWidth(),
    )
    Spacer(Modifier.size(4.dp))
    CheckboxRow(
        checked = muteUpdates,
        onCheckedChange = onMuteChange,
        label = stringResource(R.string.external_mute_updates),
    )
    extraOptions()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusFill(RoundedCornerShape(12.dp))
            .clickable { showAdvanced = !showAdvanced }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.external_advanced_options),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = if (showAdvanced) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
    }
    if (showAdvanced) {
        FilterField(
            value = apkFilter,
            onValueChange = onApkFilterChange,
            label = R.string.external_apk_filter,
            hint = R.string.external_apk_filter_hint,
        )
        FilterField(
            value = versionIncludeFilter,
            onValueChange = onVersionIncludeFilterChange,
            label = R.string.external_version_include_filter,
            hint = R.string.external_version_include_filter_hint,
        )
        FilterField(
            value = versionExcludeFilter,
            onValueChange = onVersionExcludeFilterChange,
            label = R.string.external_version_exclude_filter,
            hint = R.string.external_version_exclude_filter_hint,
        )
    }
}

/** One of the advanced filter fields, with its short explanation underneath. */
@Composable
private fun FilterField(
    value: String,
    onValueChange: (String) -> Unit,
    @StringRes label: Int,
    @StringRes hint: Int,
) {
    val typing = rememberTvTyping()
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(stringResource(label)) },
        supportingText = { Text(stringResource(hint)) },
        singleLine = true,
        keyboardActions = KeyboardActions(onAny = { typing.stop() }),
        readOnly = typing.readOnly,
        modifier = Modifier.tvTypeOnOk(typing)
            .fillMaxWidth()
            .padding(bottom = 4.dp),
    )
}

@Composable
private fun CheckboxRow(checked: Boolean, onCheckedChange: (Boolean) -> Unit, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
    }
}
