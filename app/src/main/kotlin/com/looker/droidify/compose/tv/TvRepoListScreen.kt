package com.looker.droidify.compose.tv

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.looker.droidify.R
import com.looker.droidify.compose.components.BarOrDots
import com.looker.droidify.compose.components.OnRequest
import com.looker.droidify.compose.components.SpinnerOrDots
import com.looker.droidify.compose.components.TvInitialFocus
import com.looker.droidify.compose.components.TvOverscan
import com.looker.droidify.compose.components.lazySectionCard
import com.looker.droidify.compose.components.rememberTvEnterContent
import com.looker.droidify.compose.components.tvFocusFill
import com.looker.droidify.compose.components.tvFocusScale
import com.looker.droidify.compose.externalApps.AddSourceState
import com.looker.droidify.compose.externalApps.ExternalAppIcon
import com.looker.droidify.compose.externalApps.ExternalAppsViewModel
import com.looker.droidify.compose.externalApps.PendingSharedSource
import com.looker.droidify.compose.externalApps.rememberObtainiumImportPicker
import com.looker.droidify.compose.quickshare.QuickShareSendDialog
import com.looker.droidify.compose.repoList.PendingAddSourceChooser
import com.looker.droidify.compose.repoList.RepoDescriptions
import com.looker.droidify.compose.repoList.AddExternalAccountDialog
import com.looker.droidify.compose.repoList.AddExternalSourceDialog
import com.looker.droidify.compose.repoList.AddSourceChooserDialog
import com.looker.droidify.compose.repoList.EditExternalSourceDialog
import com.looker.droidify.compose.repoList.OmnifyLogoIcon
import com.looker.droidify.compose.repoList.RepoIcon
import com.looker.droidify.compose.repoList.RepoListViewModel
import com.looker.droidify.compose.repoList.RepoTab
import com.looker.droidify.compose.repoList.defaultRepoIcon
import com.looker.droidify.compose.repoList.defaultRepoIconRes
import com.looker.droidify.compose.repoList.repoTab
import com.looker.droidify.compose.settings.transfer.DeviceTransferReceiveDialog
import com.looker.droidify.data.backup.BackupCategory
import com.looker.droidify.data.model.Repo
import com.looker.droidify.external.ExternalAccount
import com.looker.droidify.external.ExternalApp
import com.looker.droidify.external.SourceDraft
import com.looker.droidify.model.TestRepository
import com.looker.droidify.utility.common.extension.hasFilePicker
import kotlinx.coroutines.delay

/**
 * The Android TV source-management screen: F-Droid repositories and external sources / accounts, laid
 * out in the TV visual language (overscan padding, a large title, roomy focus-scaled rows). It's a pure
 * reskin — every action (enable / disable / add / edit / remove / rescan) calls the exact same
 * [RepoListViewModel] / [ExternalAppsViewModel] methods as the phone screen, and the add / edit dialogs
 * are the very same composables, so the engine is identical to mobile. Never composed off TV.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TvRepoListScreen(
    viewModel: RepoListViewModel,
    onRepoClick: (Int) -> Unit,
    onBackClick: () -> Unit,
    onAddRepo: () -> Unit,
    onAccountClick: (String) -> Unit,
    onSourceClick: (String) -> Unit,
) {
    val repos by viewModel.stream.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val syncingRepoIds by viewModel.syncingRepoIds.collectAsStateWithLifecycle()

    // The External sources share this screen with the F-Droid repos: it's source management (enable /
    // disable / add / remove). The apps themselves live on the External tab. Same singleton repositories
    // back both, so the lists stay in sync everywhere — exactly as on the phone screen.
    val externalViewModel: ExternalAppsViewModel = hiltViewModel()
    val importObtainium = rememberObtainiumImportPicker(externalViewModel)
    val context = LocalContext.current
    val canPickFiles = remember(context) { context.hasFilePicker() }
    val externalApps by externalViewModel.apps.collectAsStateWithLifecycle()
    val externalAccounts by externalViewModel.accounts.collectAsStateWithLifecycle()
    val scanningAccounts by externalViewModel.scanningAccounts.collectAsStateWithLifecycle()
    val externalInstalledKeys by externalViewModel.installedKeys.collectAsStateWithLifecycle()
    val isRefreshingExternal by externalViewModel.isRefreshing.collectAsStateWithLifecycle()
    val syncFraction by viewModel.syncFraction.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        externalViewModel.refreshInstalled()
        externalViewModel.reconcileInstalledLabels()
    }

    var showAddChooser by rememberSaveable { mutableStateOf(false) }
    // The launcher's "Add a source" shortcut.
    OnRequest(PendingAddSourceChooser) { showAddChooser = true }
    var showReceive by rememberSaveable { mutableStateOf(false) }
    var showAddExternal by rememberSaveable { mutableStateOf(false) }
    var showAddAccount by rememberSaveable { mutableStateOf(false) }
    var editingExternal by remember { mutableStateOf<ExternalApp?>(null) }
    var sendingExternal by remember { mutableStateOf<ExternalApp?>(null) }
    var prefill by rememberSaveable { mutableStateOf(SourceDraft()) }

    // A link shared into the app (system "Share" sheet, or a "Get it on Omnify" badge) waiting to be
    // added, one-shot, same handling as the phone screen: reading it acts on it once, then we clear it.
    val confirmBadgeAdd by viewModel.confirmBadgeAdd.collectAsStateWithLifecycle()
    val pendingShare by PendingSharedSource.pending.collectAsStateWithLifecycle()
    LaunchedEffect(pendingShare) {
        val share = pendingShare ?: return@LaunchedEffect
        prefill = share.draft
        if (share.isAccount) showAddAccount = true else showAddExternal = true
        // See RepoListScreen: confirming leaves the dialog open as an empty form; off (the default)
        // starts the add right here, so the dialog just opened has nothing to show yet but its own
        // loading state, and closes itself the moment that finishes.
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

    // Same grouping as the phone screen (see RepoListScreen): accounts fold their discovered apps in, so
    // the flat source list shows only standalone (single-repo) sources; Omnify's own curated picks get
    // their own section, with the TV pack as a light sub-group inside it.
    val sortedAccounts = remember(externalAccounts) {
        externalAccounts.sortedBy { it.label.trim().lowercase() }
    }
    val accountAppCounts = remember(externalApps) {
        externalApps.mapNotNull { it.accountKey }.groupingBy { it }.eachCount()
    }
    val sortedExternalApps = remember(externalApps) {
        externalApps.filter { it.accountKey == null }.sortedBy { it.label.trim().lowercase() }
    }
    val regularAccounts = remember(sortedAccounts) { sortedAccounts.filter { !it.curated } }
    val curatedAccounts = remember(sortedAccounts) { sortedAccounts.filter { it.curated } }
    val regularExternalApps = remember(sortedExternalApps) { sortedExternalApps.filter { !it.curated } }
    val curatedExternalApps = remember(sortedExternalApps) {
        sortedExternalApps.filter { it.curated && !it.curatedTv }
            .sortedBy { if (it.key == ExternalApp.OMNIFY_REPO_KEY) "" else it.label.trim().lowercase() }
    }
    val curatedTvApps = remember(sortedExternalApps) {
        sortedExternalApps.filter { it.curated && it.curatedTv }
            .sortedBy { it.label.trim().lowercase() }
    }
    val sortedRepos = remember(repos) { repos.sortedBy { it.name.trim().lowercase() } }

    BackHandler { onBackClick() }

    // Laid out as the phone's page, its tabs down a sidebar like the home's: saved, so that coming back
    // from a repository or a source opened from one lands on it again.
    var selectedTab by rememberSaveable { mutableStateOf(RepoTab.EXTERNAL) }
    val listStates = RepoTab.entries.map { rememberLazyListState() }
    val tabFocus = remember { FocusRequester() }
    // Removing a source takes its row, and the focus with it: the row after it (the one before, for the
    // last) takes the focus over once the removed one is gone, so the remote stays in the list.
    val externalRowKeys = regularAccounts.map { "acc-${it.key}" } + regularExternalApps.map { "ext-${it.key}" }
    var focusHandover by remember { mutableStateOf<FocusHandover?>(null) }
    val removeKeepingFocus: (String, () -> Unit) -> Unit = { rowKey, remove ->
        val index = externalRowKeys.indexOf(rowKey)
        focusHandover = FocusHandover(
            removed = rowKey,
            next = externalRowKeys.getOrNull(index + 1) ?: externalRowKeys.getOrNull(index - 1),
        )
        remove()
    }
    val takesFocus: (String) -> Boolean = { rowKey ->
        focusHandover?.let { it.next == rowKey && it.removed !in externalRowKeys } == true
    }
    // A handover whose row never came (it is out of the list's window) must not catch a later one.
    LaunchedEffect(focusHandover) {
        if (focusHandover == null) return@LaunchedEffect
        delay(FOCUS_HANDOVER_MS)
        focusHandover = null
    }
    // One of Omnify's own picks: opened and turned on or off, never edited, sent or removed.
    val curatedSourceRow: @Composable (ExternalApp) -> Unit = { app ->
        TvSourceRow(
            app = app,
            isInstalled = app.key in externalInstalledKeys,
            onOpen = { onSourceClick(app.key) },
            onToggle = { externalViewModel.setSourceEnabled(app, !app.enabled) },
            onEdit = null,
            onSend = null,
            onRemove = null,
        )
    }

    // Opens on the sidebar, on the tab shown, as the home does.
    TvInitialFocus(tabFocus)
    val contentFocus = remember { FocusRequester() }
    val enterContent = rememberTvEnterContent(contentFocus)

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TvAccentBackground()
        Row(modifier = Modifier.fillMaxSize()) {
            val railWidth = rememberTvRailWidth(
                RepoTab.entries.map { stringResource(it.label) } + listOf(
                    stringResource(R.string.sync),
                    stringResource(R.string.sync_cancelled),
                    stringResource(R.string.external_add),
                    stringResource(R.string.transfer_receive_short),
                ),
            )
            TvRail(sectionFocus = tabFocus, width = railWidth) {
                TvRailTitle(painterResource(R.drawable.ic_tabler_box), stringResource(R.string.repositories))
                RepoTab.entries.forEach { tab ->
                    TvRailButton(
                        icon = painterResource(tab.icon),
                        label = stringResource(tab.label),
                        selected = tab == selectedTab,
                        modifier = if (tab == selectedTab) Modifier.focusRequester(tabFocus) else Modifier,
                    ) { selectedTab = tab; enterContent() }
                }
                Spacer(Modifier.weight(1f))
                TvRailSyncButton(
                    syncing = isSyncing || isRefreshingExternal,
                    syncFraction = syncFraction,
                    onClick = {
                        viewModel.sync()
                        externalViewModel.refresh(force = true)
                    },
                    onCancel = {
                        viewModel.cancelSync()
                        externalViewModel.cancelRefresh()
                    },
                )
                // The rail's width holds a word: "Add a source" was cut short there.
                TvRailButton(
                    icon = painterResource(R.drawable.ic_tabler_plus),
                    label = stringResource(R.string.external_add),
                    selected = false,
                ) { showAddChooser = true }
                // Typing a repository's address with a remote is slow: a phone that already has it
                // sends it instead.
                TvRailButton(
                    icon = painterResource(R.drawable.ic_tabler_home_down),
                    label = stringResource(R.string.transfer_receive_short),
                    selected = false,
                ) { showReceive = true }
            }
            key(selectedTab) {
                LazyColumn(
                    state = listStates[selectedTab.ordinal],
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .tvEntersAtTop(contentFocus) { !listStates[selectedTab.ordinal].canScrollBackward }
                        .focusRequester(contentFocus)
                        .focusGroup(),
                    // The count above the card, centred in the room it leaves over it (see RepoTabCaption).
                    contentPadding = PaddingValues(start = 24.dp, end = TvOverscan, bottom = TvOverscan),
                ) {
                    when (selectedTab) {
                        RepoTab.EXTERNAL -> repoTab(
                            tab = RepoTab.EXTERNAL,
                            total = regularAccounts.size + regularExternalApps.size,
                            enabled = regularAccounts.count { it.enabled } + regularExternalApps.count { it.enabled },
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
                                    TvAccountRow(
                                        account = account,
                                        appCount = accountAppCounts[account.key] ?: 0,
                                        isScanning = account.key in scanningAccounts,
                                        onOpen = { onAccountClick(account.key) },
                                        onToggle = { externalViewModel.setAccountEnabled(account, !account.enabled) },
                                        onRescan = { externalViewModel.rescanAccount(account) },
                                        onRemove = {
                                            removeKeepingFocus("acc-${account.key}") { externalViewModel.removeAccount(account) }
                                        },
                                        takeFocus = takesFocus("acc-${account.key}"),
                                        onFocusTaken = { focusHandover = null },
                                    )
                                }
                            }
                            regularExternalApps.forEach { app ->
                                row("ext-${app.key}") {
                                    TvSourceRow(
                                        app = app,
                                        isInstalled = app.key in externalInstalledKeys,
                                        onOpen = { onSourceClick(app.key) },
                                        onToggle = { externalViewModel.setSourceEnabled(app, !app.enabled) },
                                        onEdit = { editingExternal = app },
                                        onSend = { sendingExternal = app },
                                        onRemove = { removeKeepingFocus("ext-${app.key}") { externalViewModel.remove(app.key) } },
                                        takeFocus = takesFocus("ext-${app.key}"),
                                        onFocusTaken = { focusHandover = null },
                                    )
                                }
                            }
                        }

                        RepoTab.FDROID -> repoTab(
                            tab = RepoTab.FDROID,
                            total = sortedRepos.size,
                            enabled = sortedRepos.count { it.enabled },
                        ) {
                            sortedRepos.forEach { repo ->
                                row("repo-${repo.id}") {
                                    TvRepoRow(
                                        repo = repo,
                                        isSyncing = repo.id in syncingRepoIds,
                                        onOpen = { onRepoClick(repo.id) }.takeUnless { TestRepository.hides(repo.address) },
                                        onToggle = { viewModel.toggleRepo(repo) },
                                    )
                                }
                            }
                        }

                        // Omnify's own picks: its repository, the Victor-root account, then the Made-for-TV
                        // pack in a card of its own.
                        RepoTab.OMNIFY -> {
                            repoTab(
                                tab = RepoTab.OMNIFY,
                                total = curatedExternalApps.size + curatedAccounts.size + curatedTvApps.size,
                                enabled = curatedExternalApps.count { it.enabled } +
                                    curatedAccounts.count { it.enabled } + curatedTvApps.count { it.enabled },
                            ) {
                                curatedExternalApps.forEach { app ->
                                    row("cur-ext-${app.key}") { curatedSourceRow(app) }
                                }
                                curatedAccounts.forEach { account ->
                                    row("cur-acc-${account.key}") {
                                        TvAccountRow(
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
                            if (curatedTvApps.isNotEmpty()) {
                                item(key = "omnify-picks-tv-subheader", contentType = "subheader") { TvAppsSubheader() }
                                lazySectionCard {
                                    curatedTvApps.forEach { app ->
                                        row("cur-tv-${app.key}") { curatedSourceRow(app) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showReceive) {
        DeviceTransferReceiveDialog(
            onDismiss = { showReceive = false },
            title = stringResource(R.string.transfer_receive_repositories_title),
            wanted = setOf(BackupCategory.REPOSITORIES, BackupCategory.EXTERNAL_SOURCES),
        )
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
            onChooseObtainium = if (canPickFiles) {
                {
                    showAddChooser = false
                    importObtainium()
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
                prefill = SourceDraft()
                externalViewModel.consumeAddState()
            }
        }
        AddExternalAccountDialog(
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
        LaunchedEffect(addState) {
            if (addState == AddSourceState.SUCCESS) {
                showAddExternal = false
                prefill = SourceDraft()
                externalViewModel.consumeAddState()
            }
        }
        AddExternalSourceDialog(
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

/** Heads the Made-for-TV picks, under Omnify's own. */
@Composable
private fun TvAppsSubheader() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(start = 12.dp, top = 20.dp, bottom = 4.dp),
    ) {
        Icon(
            imageVector = Icons.Default.Tv,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.discover_tv_apps),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Shared shell for a management row. On TV the whole row (icon, text AND the switch) is a single focus
 * target: clicking anywhere flips the enable switch — the simplest interaction on a remote. The switch is
 * display-only, and the secondary actions (open/details, edit, remove, rescan) live in the overflow menu
 * beside it, which is the only other focus target.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TvManagementRow(
    // Null for a row whose page would show what must stay hidden (see TestRepository).
    onOpen: (() -> Unit)?,
    enabled: Boolean,
    onToggle: () -> Unit,
    icon: @Composable () -> Unit,
    title: String,
    subtitle: @Composable () -> Unit,
    extraMenuItems: (@Composable (dismiss: () -> Unit) -> Unit)? = null,
    progress: (@Composable () -> Unit)? = null,
    // The row after a removed one: it takes the focus the removed row held (see TvRepoListScreen).
    takeFocus: Boolean = false,
    onFocusTaken: () -> Unit = {},
) {
    val contentAlpha = if (enabled) 1f else 0.4f
    val toggleFocus = remember { FocusRequester() }
    LaunchedEffect(takeFocus) {
        if (takeFocus && runCatching { toggleFocus.requestFocus() }.isSuccess) onFocusTaken()
    }
    Column(
        // A focusGroup (never itself focused) so the row-toggle target and the overflow menu are true
        // siblings the remote moves between — a focusable parent containing focusable children breaks
        // D-pad descent (see the phone screen's RepoItem for the same reasoning). Moving up or down into
        // the row lands on its switch: the info or overflow button at its end sits under the "+" of the
        // header, so going down from there used to land on it instead.
        modifier = Modifier
            .fillMaxWidth()
            .focusProperties {
                onEnter = {
                    val vertical = requestedFocusDirection == FocusDirection.Up ||
                        requestedFocusDirection == FocusDirection.Down
                    if (vertical) toggleFocus.requestFocus()
                }
            }
            .focusGroup(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(toggleFocus)
                    .tvFocusFill(RoundedCornerShape(16.dp))
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
            ) {
                Box(modifier = Modifier.size(56.dp).alpha(contentAlpha)) { icon() }
                Spacer(Modifier.size(16.dp))
                Column(modifier = Modifier.weight(1f).alpha(contentAlpha)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    subtitle()
                }
                Spacer(Modifier.size(12.dp))
                // Display-only (onCheckedChange = null) — it isn't a second focus target; the row toggles
                // it. Accent-coloured when on, like the settings rows.
                Switch(checked = enabled, onCheckedChange = null)
            }
            Spacer(Modifier.size(8.dp))
            if (extraMenuItems == null) {
                // Only "details" would be in the menu, so skip the kebab and offer a direct info button.
                if (onOpen != null) {
                    IconButton(onClick = onOpen, modifier = Modifier.tvFocusScale()) {
                        Icon(
                            painter = painterResource(R.drawable.ic_tv_info),
                            contentDescription = stringResource(R.string.details),
                        )
                    }
                }
            } else {
                TvOverflowMenu { dismiss ->
                    if (onOpen != null) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.details)) },
                            onClick = { dismiss(); onOpen() },
                        )
                    }
                    extraMenuItems.invoke(dismiss)
                }
            }
        }
        progress?.invoke()
    }
}

/** A kebab (⋮) overflow button opening a dropdown of row actions, focus-scaled for the remote. */
@Composable
private fun TvOverflowMenu(content: @Composable (dismiss: () -> Unit) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }, modifier = Modifier.tvFocusScale()) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = stringResource(R.string.more_options),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            content { expanded = false }
        }
    }
}

/** An F-Droid repository management row. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TvRepoRow(
    repo: Repo,
    isSyncing: Boolean,
    onOpen: (() -> Unit)?,
    onToggle: () -> Unit,
) {
    TvManagementRow(
        onOpen = onOpen,
        enabled = repo.enabled,
        onToggle = onToggle,
        icon = {
            RepoIcon(
                iconUrl = repo.icon?.path,
                fallbackUrl = defaultRepoIcon(repo.address),
                name = repo.name,
                modifier = Modifier.size(56.dp),
                fallbackRes = defaultRepoIconRes(repo.address),
            )
        },
        title = repo.name,
        subtitle = {
            if (repo.description.isNotEmpty()) {
                Text(
                    text = remember(repo.description) { RepoDescriptions.of(repo.description) },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        progress = if (isSyncing) {
            {
                // Its own layer, so its every frame doesn't draw again what it sits in (see LoadingBar).
                BarOrDots(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(top = 2.dp, bottom = 8.dp)
                        .graphicsLayer(),
                ) { LinearWavyProgressIndicator(it) }
            }
        } else {
            null
        },
    )
}

/** A single external source (single-repo) management row. */
@Composable
private fun TvSourceRow(
    app: ExternalApp,
    isInstalled: Boolean,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    onEdit: (() -> Unit)?,
    onSend: (() -> Unit)?,
    onRemove: (() -> Unit)?,
    takeFocus: Boolean = false,
    onFocusTaken: () -> Unit = {},
) {
    TvManagementRow(
        onOpen = onOpen,
        takeFocus = takeFocus,
        onFocusTaken = onFocusTaken,
        enabled = app.enabled,
        onToggle = onToggle,
        icon = { ExternalAppIcon(app = app, isInstalled = isInstalled, size = 56.dp) },
        title = app.label,
        subtitle = {
            Text(
                text = "${app.sourceLabel} · ${app.path}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        extraMenuItems = if (onEdit != null || onSend != null || onRemove != null) {
            { dismiss ->
                if (onEdit != null) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.external_edit_source)) },
                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                        onClick = { dismiss(); onEdit() },
                    )
                }
                if (onSend != null) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.quick_share_title)) },
                        leadingIcon = { Icon(painterResource(R.drawable.ic_tv_device), contentDescription = null) },
                        onClick = { dismiss(); onSend() },
                    )
                }
                if (onRemove != null) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.external_remove)) },
                        leadingIcon = {
                            Icon(painterResource(R.drawable.ic_tabler_trash), contentDescription = null)
                        },
                        onClick = { dismiss(); onRemove() },
                    )
                }
            }
        } else {
            null
        },
    )
}

/** A whole-account external source management row. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TvAccountRow(
    account: ExternalAccount,
    appCount: Int,
    isScanning: Boolean,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    onRescan: () -> Unit,
    onRemove: () -> Unit,
    takeFocus: Boolean = false,
    onFocusTaken: () -> Unit = {},
) {
    TvManagementRow(
        onOpen = onOpen,
        takeFocus = takeFocus,
        onFocusTaken = onFocusTaken,
        enabled = account.enabled,
        onToggle = onToggle,
        icon = {
            if (account.key == ExternalAccount.OMNIFY_KEY) {
                OmnifyLogoIcon(modifier = Modifier.size(56.dp))
            } else {
                RepoIcon(
                    iconUrl = account.iconUrl,
                    fallbackUrl = null,
                    name = account.label,
                    modifier = Modifier.size(56.dp),
                )
            }
        },
        title = account.label,
        subtitle = {
            // A spinner + "searching…" during the first scan of a freshly-enabled account (isFirstScan);
            // a spinner alone, count untouched, during a later manual rescan of an already-populated
            // account (the isScanning param, see ExternalAppsViewModel.rescanAccount).
            val isFirstScan = account.enabled && appCount == 0 && account.lastScan == 0L
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isFirstScan || isScanning) {
                    SpinnerOrDots(Modifier.size(12.dp).graphicsLayer()) { CircularWavyProgressIndicator(it) }
                    Spacer(Modifier.size(6.dp))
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
        },
        extraMenuItems = { dismiss ->
            DropdownMenuItem(
                text = { Text(stringResource(R.string.external_account_rescan)) },
                leadingIcon = {
                    Icon(painterResource(R.drawable.ic_tabler_refresh), contentDescription = null)
                },
                onClick = { dismiss(); onRescan() },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.external_remove)) },
                leadingIcon = {
                    Icon(painterResource(R.drawable.ic_tabler_trash), contentDescription = null)
                },
                onClick = { dismiss(); onRemove() },
            )
        },
    )
}

/** A removed row of the sources list ([removed]) and the one that takes over its focus ([next]), by row key. */
private class FocusHandover(val removed: String, val next: String?)

/** How long a focus handover waits for its row before it is dropped. */
private const val FOCUS_HANDOVER_MS = 1_500L
