package com.looker.droidify.compose.externalApps

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.util.Log
import android.widget.Toast
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.looker.droidify.BuildConfig
import com.looker.droidify.R
import com.looker.droidify.compose.appDetail.DownloadStatus
import com.looker.droidify.compose.appDetail.GoogleServiceDependency
import com.looker.droidify.compose.appDetail.InstallConflict
import com.looker.droidify.compose.appDetail.InstallConflictReason
import com.looker.droidify.compose.appDetail.detectGoogleServicesDependencies
import com.looker.droidify.compose.appDetail.pushCapabilityIsVestigial
import com.looker.droidify.compose.components.DescriptionTranslation
import com.looker.droidify.compose.components.PageTranslation
import com.looker.droidify.compose.components.SupportedLanguages
import com.looker.droidify.compose.components.languageNames
import com.looker.droidify.data.AppRepository
import com.looker.droidify.data.RepoRepository
import com.looker.droidify.data.model.PackageName
import com.looker.droidify.external.ExternalAccount
import com.looker.droidify.external.ExternalApi
import com.looker.droidify.external.ExternalApp
import com.looker.droidify.external.ExternalAppRepository
import com.looker.droidify.external.ExternalIconCache
import com.looker.droidify.external.ExternalInstalledState
import com.looker.droidify.external.ExternalInstaller
import com.looker.droidify.external.followsSameAppAs
import com.looker.droidify.external.ExternalReadme
import com.looker.droidify.external.ExternalRefresher
import com.looker.droidify.external.ExternalAccountRef
import com.looker.droidify.external.Release
import com.looker.droidify.external.ReleaseAsset
import com.looker.droidify.external.ReleaseFamily
import com.looker.droidify.external.ReleaseHistory
import com.looker.droidify.external.filtersFor
import com.looker.droidify.external.isFollowedBy
import com.looker.droidify.external.PrereleaseMode
import com.looker.droidify.external.ReleaseLookup
import com.looker.droidify.external.RemoteApkCache
import com.looker.droidify.external.RepoRef
import com.looker.droidify.external.apkDownloadUrl
import com.looker.droidify.external.apkFileName
import com.looker.droidify.external.apkUpdatedAtMillis
import com.looker.droidify.external.apkFileSize
import com.looker.droidify.external.apkVersionToken
import com.looker.droidify.external.SourceProvider
import com.looker.droidify.external.parseAccountSource
import com.looker.droidify.external.parseExternalSource
import com.looker.droidify.external.parseObtainiumExport
import com.looker.droidify.external.parseObtainiumLink
import com.looker.droidify.external.prettifyRepoName
import com.looker.droidify.external.publicHost
import com.looker.droidify.external.releaseCacheFileName
import com.looker.droidify.external.selectApkAsset
import com.looker.droidify.external.variantFilter
import com.looker.droidify.external.withVariantNamed
import com.looker.droidify.installer.ApkDownloads
import com.looker.droidify.installer.InstallManager
import com.looker.droidify.installer.installers.shizuku.ShizukuState
import com.looker.droidify.installer.model.InstallItem
import com.looker.droidify.installer.model.InstallState
import com.looker.droidify.datastore.SettingsRepository
import com.looker.droidify.datastore.get
import com.looker.droidify.datastore.installSourceChoice
import com.looker.droidify.datastore.model.HomeTabsStyle
import com.looker.droidify.datastore.model.TranslationEngine
import com.looker.droidify.network.ApkFileDownloader
import com.looker.droidify.network.Downloader
import com.looker.droidify.network.NetworkResponse
import com.looker.droidify.network.ProgressListener
import com.looker.droidify.translation.TranslationManager
import com.looker.droidify.utility.apk.ApkBinaryManifest
import com.looker.droidify.utility.apk.InstalledApkLocaleReader
import com.looker.droidify.utility.apk.RemoteApkLocaleReader
import com.looker.droidify.utility.apk.androidTooOldFor
import com.looker.droidify.utility.apk.readApkManifest
import com.looker.droidify.utility.common.AppCapabilities
import com.looker.droidify.utility.common.SdkCheck
import com.looker.droidify.utility.common.cache.Cache
import com.looker.droidify.utility.common.extension.archiveApplicationInfo
import com.looker.droidify.utility.common.extension.asStateFlow
import com.looker.droidify.utility.common.extension.getPackageInfoCompat
import com.looker.droidify.utility.common.extension.installedWithDifferentSignature
import com.looker.droidify.utility.common.extension.isVersionDowngrade
import com.looker.droidify.utility.common.sdkLabel
import com.looker.droidify.utility.diagnostics.LanguageReport
import com.looker.droidify.work.BatchUpdateProgress
import com.looker.droidify.work.UpdateAllWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@HiltViewModel
class ExternalAppsViewModel @Inject constructor(
    private val externalApi: ExternalApi,
    private val repository: ExternalAppRepository,
    private val externalRefresher: ExternalRefresher,
    private val externalInstaller: ExternalInstaller,
    private val downloader: Downloader,
    private val apkFileDownloader: ApkFileDownloader,
    private val installManager: InstallManager,
    private val translationManager: TranslationManager,
    private val settingsRepository: SettingsRepository,
    // The F-Droid catalogue's repository, reused here for its generic (provider-agnostic) APK-locale
    // cache (see loadSupportedLanguages()) and to name the repositories offering the same app (see
    // catalogueRepoNames()).
    private val appRepository: AppRepository,
    private val repoRepository: RepoRepository,
    // Where a running "update all" reports what it is downloading, so a source's own page shows
    // that download too rather than offering to start it again.
    private val batchProgress: BatchUpdateProgress,
    private val apkDownloads: ApkDownloads,
    private val installedState: ExternalInstalledState,
    private val remoteApk: RemoteApkCache,
    @param:ApplicationContext private val context: Context,
) : ViewModel() {

    // Starts from what the repository already holds, so a source's page opens with its app rather than
    // blank for its first frame.
    val apps: StateFlow<List<ExternalApp>> = repository.apps.asStateFlow(repository.loadedApps)

    /** Keys of tracked apps the user has hidden from every app listing: the same store the F-Droid
     *  catalogue's own hidden apps use ([SettingsRepository.toggleHidden]/`hiddenApps`), keyed by
     *  [ExternalApp.key] for the same reason [favourites] is. */
    val hidden: StateFlow<Set<String>> = settingsRepository.get { hiddenApps }.asStateFlow(emptySet())

    /** How the home tabs show which is which (see [HomeTabsStyle]), an account's page's tabs looking the same. */
    val homeTabsStyle: StateFlow<HomeTabsStyle> =
        settingsRepository.get { homeTabsStyle }.asStateFlow(HomeTabsStyle.ICONS_AND_TEXT)

    /** Whether an account page's tabs follow a horizontal swipe, as the home's do (see Settings' page swiping). */
    val pageSwiping: StateFlow<Boolean> = settingsRepository.get { homeScreenSwiping }.asStateFlow(false)

    /** Enabled external apps whose latest release is recent (last [RECENT_WINDOW_DAYS] days), newest
     *  first — so they can join the catalogue's "recently updated" discovery row (same on phone and TV).
     *  Apps added before release dates were captured (null [ExternalApp.latestReleaseAt]) simply don't
     *  appear until a refresh backfills the date. */
    val recentlyUpdatedApps: StateFlow<List<ExternalApp>> = apps
        .combine(hidden) { list, hiddenKeys -> list to hiddenKeys }
        .map { (list, hiddenKeys) ->
            val cutoff = System.currentTimeMillis() - RECENT_WINDOW_DAYS * 24L * 60 * 60 * 1000
            list.asSequence()
                .filter { it.enabled && it.key !in hiddenKeys && (it.latestReleaseAt ?: 0L) >= cutoff }
                .sortedByDescending { it.latestReleaseAt }
                .take(RECENT_MAX)
                .toList()
        }
        .distinctUntilChanged()
        .asStateFlow(emptyList())

    /** Whether the user picked a translation engine. The Translate button is hidden when off. */
    val translationEnabled: StateFlow<Boolean> = settingsRepository.data
        .map { it.translationEngine != TranslationEngine.NONE }
        .asStateFlow(false)

    /** Whether a GitHub token is configured. When false, the add-source/add-account dialogs show a hint
     *  that the anonymous 60-requests/hour limit applies (see [githubRateLimitRemaining]); a token
     *  raises it to 5000, so the hint is unnecessary once one is set. */
    val hasGithubToken: StateFlow<Boolean> = settingsRepository.data
        .map { it.githubToken.trim().isNotEmpty() }
        .asStateFlow(false)

    /** Remaining anonymous GitHub API quota for the current hour, once known (see
     *  [com.looker.droidify.external.ExternalApi.rateLimitRemaining]). Lets the add dialogs' hint become
     *  concrete ("N requests left") instead of only ever repeating the generic "60/hour" figure. */
    val githubRateLimitRemaining: StateFlow<Int?> = externalApi.rateLimitRemaining

    /** True while the configured GitHub token is being rejected outright (see
     *  [com.looker.droidify.external.ExternalApi.githubTokenInvalid]) — every GitHub-backed source or
     *  account then silently stops refreshing otherwise, with no other visible sign anything is wrong.
     *  Drives a persistent banner on the External tab and in Settings, since the background refresh this
     *  most commonly surfaces during (see [refresh]) has no other error-reporting path of its own. */
    val githubTokenInvalid: StateFlow<Boolean> = externalApi.githubTokenInvalid

    /** Whether the README WebView on the external detail screen may run embedded JavaScript. On by
     *  default; the Settings › External sources toggle lets a user turn it off. */
    val readmeJavaScriptEnabled: StateFlow<Boolean> = settingsRepository.data
        .map { it.readmeJavaScriptEnabled }
        .asStateFlow(true)

    /** Whether the tablet-landscape two-pane detail layout is allowed at all (the Settings toggle) — a
     *  screen still only actually shows it when it's also tablet-width and landscape. */
    val splitViewEnabled: StateFlow<Boolean> = settingsRepository.data
        .map { it.splitViewEnabled }
        .asStateFlow(true)

    /** Whether this page's accent colour should follow the app's own icon instead of the app-wide theme
     *  colour (the Settings toggle). */
    val accentMatchesAppIcon: StateFlow<Boolean> = settingsRepository.data
        .map { it.accentMatchesAppIcon }
        .asStateFlow(false)

    /** Tracked whole-account sources (each expands to several entries in [apps]). */
    val accounts: StateFlow<List<ExternalAccount>> = repository.accounts.asStateFlow(emptyList())

    /** Account keys whose discovery is currently running (an automatic first scan or a manual rescan),
     *  so callers never launch a second scan for the same account and the repositories list can show a
     *  spinner on the account row while one is in flight. */
    private val _scanningAccounts = MutableStateFlow<Set<String>>(emptySet())
    val scanningAccounts: StateFlow<Set<String>> = _scanningAccounts

    init {
        // Discover the apps of any enabled account that has never been scanned (lastScan == 0) as soon
        // as it appears (one added/enabled by the user) without waiting for the throttled refresh, so
        // its apps show up promptly. A manually added account is already scanned at add time; a disabled
        // account (e.g. the opt-in account seeded on first run) is left inert until the user enables it.
        viewModelScope.launch {
            repository.accounts.collect { list ->
                list.forEach { account ->
                    if (!account.enabled ||
                        account.lastScan != 0L ||
                        account.key in _scanningAccounts.value
                    ) {
                        return@forEach
                    }
                    _scanningAccounts.update { it + account.key }
                    launch {
                        try {
                            externalRefresher.rescanAccountNow(account)
                        } finally {
                            _scanningAccounts.update { it - account.key }
                        }
                    }
                }
            }
        }
    }

    /**
     * The catalogue's repositories offering [packageName] too, by name: a source's page shows their
     * versions as tabs and links to the app's catalogue page. Empty when the package is unknown or in no
     * repository.
     */
    fun catalogueRepoNames(packageName: String?): Flow<List<String>> =
        if (packageName == null) {
            flowOf(emptyList())
        } else {
            appRepository.getApp(PackageName(packageName))
                .map { apps -> apps.mapNotNull { repoRepository.getRepo(it.repoId.toInt())?.name }.distinct() }
                .distinctUntilChanged()
                .flowOn(Dispatchers.Default)
        }

    /** See [ExternalInstalledState.deviceVersions]. */
    val deviceVersions: StateFlow<Map<String, String>> = installedState.deviceVersions

    /** See [ExternalInstalledState.signatureMismatches]. */
    val signatureMismatches: StateFlow<Map<String, Boolean>> = installedState.signatureMismatches

    /** See [ExternalInstalledState.installedVersions]. */
    val installedVersions: StateFlow<Map<String, String>> = installedState.installedVersions

    /** See [ExternalInstalledState.installSources]. */
    val installSources: StateFlow<Map<String, String>> = installedState.installSources

    /** Keys of tracked apps whose own build is installed on the device ([installedVersions]), matching
     *  the detail screen's own [ExternalAppDetailScreen] `isInstalled`. Drives the Explorer/account grid
     *  tiles' "installed" badge, so it always agrees with the detail screen for the same app. */
    val installedKeys: StateFlow<Set<String>> = installedVersions
        .map { it.keys }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .asStateFlow(emptySet())

    /** Tracked apps whose own build is on the device ([installedKeys]), for the Installed tab: switched
     *  on and not hidden, like every other listing of them, by name. */
    val installedApps: StateFlow<List<ExternalApp>> = combine(
        apps,
        hidden,
        installedKeys,
    ) { list, hiddenKeys, installed ->
        list.filter { it.enabled && it.key !in hiddenKeys && it.key in installed }
            .sortedBy { it.label.lowercase() }
    }.distinctUntilChanged().flowOn(Dispatchers.Default).asStateFlow(emptyList())

    /** Keys of tracked apps the user has favourited — the same store the F-Droid catalogue's own
     *  favourites use ([SettingsRepository.toggleFavourites]/`favouriteApps`), keyed by [ExternalApp.key]
     *  instead of a package name so a source can be favourited before it's even installed (unlike a
     *  package name, [ExternalApp.key] never collides with a real Android package id). */
    val favourites: StateFlow<Set<String>> = settingsRepository.get { favouriteApps }.asStateFlow(emptySet())

    /** Favourited external apps, resolved to the real app objects: the external half of the Discover
     *  home's favourites carousel, shown in the same row as the catalogue's own [favourites]. Same
     *  enabled/not-hidden rule as [recentlyUpdatedApps], so a disabled or hidden source doesn't linger in
     *  a carousel it's excluded from everywhere else. */
    val favouriteApps: StateFlow<List<ExternalApp>> = apps
        .combine(hidden) { list, hiddenKeys -> list to hiddenKeys }
        .combine(favourites) { (list, hiddenKeys), favouriteKeys ->
            list.filter { it.enabled && it.key !in hiddenKeys && it.key in favouriteKeys }
        }
        .distinctUntilChanged()
        .asStateFlow(emptyList())

    /** Favourited external apps' on-device install date (epoch millis), read live from PackageManager
     *  once [ExternalApp.packageName] is resolved: purely an ordering signal for the favourites full
     *  page's "date installed" sort. Never installed (or not yet resolved) means no entry, same as the
     *  catalogue half in AppListViewModel.favouriteInstallDates. */
    val favouriteInstallDates: StateFlow<Map<String, Long>> = favouriteApps
        .map { apps ->
            apps.mapNotNull { app ->
                val pkg = app.packageName ?: return@mapNotNull null
                val installedAt = context.packageManager.getPackageInfoCompat(pkg, 0)?.firstInstallTime
                installedAt?.let { app.key to it }
            }.toMap()
        }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .asStateFlow(emptyMap())

    /** Adds or removes [app] from the user's favourites. */
    fun toggleFavourite(app: ExternalApp) {
        viewModelScope.launch { settingsRepository.toggleFavourites(app.key) }
    }

    /** Hides or unhides [app] from every app listing. */
    fun toggleHidden(app: ExternalApp) {
        viewModelScope.launch { settingsRepository.toggleHidden(app.key) }
    }

    /** Package names kept on Omnify as their install source, or null when no per-app choice is offered
     *  (see [installSourceChoice]). */
    val omnifyInstallSourceApps: StateFlow<Set<String>?> =
        settingsRepository.installSourceChoice().asStateFlow(null)

    /** Switches [packageName] between Google Play and Omnify as its install source. */
    fun toggleInstallSource(packageName: String) {
        viewModelScope.launch { settingsRepository.toggleOmnifyInstallSource(packageName) }
    }

    /** Per-app system install state (Pending/Installing/…), keyed by [ExternalApp.key]. A first
     *  install is found through [ExternalInstaller.pendingInstalls], having no package id on record yet. */
    val installStates: StateFlow<Map<String, InstallState>> = combine(
        repository.apps,
        installManager.state,
        externalInstaller.pendingInstalls,
    ) { apps, states, pending ->
        apps.mapNotNull { app ->
            val pkg = app.packageName ?: pending[app.key] ?: return@mapNotNull null
            val state = states[PackageName(pkg)] ?: return@mapNotNull null
            app.key to state
        }.toMap()
    }.distinctUntilChanged().flowOn(Dispatchers.Default).asStateFlow(emptyMap())

    /**
     * The tracked sources a running "update all" is working on, none when no batch is running: the
     * batch names a source by its key (see UpdateAllWorker) and a catalogue app by its package name,
     * which is no source's key.
     */
    private fun List<ExternalApp>.inBatch(batch: BatchUpdateProgress.State?): List<ExternalApp> =
        batch?.let { state -> filter { it.key in state.items } }.orEmpty()

    /**
     * Live download progress per app (drives the per-card progress bar).
     *
     * Two sources, because a download of a source can be started from two places: a source's page
     * ([ApkDownloads], which outlives the page), and a batch "update all" running in the background
     * ([BatchUpdateProgress]). Starting an update
     * from the Updates tab and then opening that source's own page showed an idle screen, offering to
     * update an app that was already downloading, since only the first source was read here. The
     * catalogue's own detail screen was given both a while ago; this is its external counterpart.
     *
     * Downloads started here win, being the ones the user is watching.
     */
    val downloads: StateFlow<Map<String, DownloadStatus>> =
        combine(apkDownloads.active, batchProgress.state, apps) { active, batch, tracked ->
            val fromBatch = tracked.inBatch(batch).mapNotNull { source ->
                batch?.items?.get(source.key)?.download?.let { source.key to it }
            }.toMap()
            fromBatch + active.mapValues { it.value.status }
        }.asStateFlow(emptyMap())

    /**
     * Release tag (app.key -> tag) that [downloads]/[installStates] currently applies to for that app —
     * set the moment a download starts and left alone afterwards (there's always at most one
     * download/install per app in flight, guarded below, so a stale entry is harmless: it's only ever
     * read together with that app's download/install actually being active). Lets the version list show
     * progress on the specific row the user tapped instead of only in the hero card, which stays out of
     * view once the user has scrolled down to the list.
     *
     * Same two sources as [downloads], for the same reason: the batch always fetches a source's newest
     * release, so its row is the one to mark while the batch works on that source.
     */
    private val _downloadTargetTag = MutableStateFlow<Map<String, String>>(emptyMap())
    val downloadTargetTag: StateFlow<Map<String, String>> =
        combine(_downloadTargetTag, batchProgress.state, apps) { own, batch, tracked ->
            val fromBatch = tracked.inBatch(batch).mapNotNull { source ->
                source.latestTag?.let { source.key to it }
            }.toMap()
            fromBatch + own
        }.asStateFlow(emptyMap())

    /** Keys with a non-download network op in flight (add / update check). */
    private val _busy = MutableStateFlow<Set<String>>(emptySet())
    val busy: StateFlow<Set<String>> = _busy

    /** Set when the freshly-downloaded APK is signed by a different key than the copy already
     *  installed on the device, or the picked release's version code is lower than what's installed
     *  (e.g. installing an older entry from the version list) — same conflicts, same dialog, as the
     *  F-Droid catalogue's own [com.looker.droidify.compose.appDetail.AppDetailViewModel.signatureConflict].
     *  Android allows neither in place, so the UI asks the user to uninstall the existing app first
     *  instead of firing a doomed system install (which would otherwise leave the tracked record
     *  silently claiming a version that was never actually applied). */
    private val _installConflict = MutableStateFlow<InstallConflict?>(null)
    val installConflict: StateFlow<InstallConflict?> = _installConflict

    fun dismissInstallConflict() {
        _installConflict.value = null
    }

    /**
     * Confirms the install-conflict dialog: uninstalls the blocking copy and, once it's actually gone,
     * automatically installs the new APK that was already downloaded for this update (see
     * [InstallManager.reinstall]) — rather than just uninstalling and stopping there, which used to
     * leave the app not installed at all until the user noticed and tapped Install again by hand. Reads
     * the package/file to reinstall off the conflict itself (see [InstallConflict]), not off whatever
     * [ExternalApp] is currently displayed, so it stays correct even if that screen state changed.
     */
    fun confirmInstallConflictUninstall() {
        val conflict = _installConflict.value
        _installConflict.value = null
        val pkg = conflict?.packageName ?: return
        viewModelScope.launch {
            if (conflict.cacheFileName != null) {
                installManager.reinstall(PackageName(pkg), conflict.cacheFileName)
            } else {
                installManager.uninstall(PackageName(pkg))
            }
        }
    }

    /** Drives the Add-source dialog: it stays open with a spinner while the (network) add runs, then
     *  closes itself on success. */
    private val _addState = MutableStateFlow(AddSourceState.IDLE)
    val addState: StateFlow<AddSourceState> = _addState

    /** Error from the last add attempt, shown *inside* the Add dialog (a snackbar would be hidden behind
     *  the dialog's scrim). Null when there's nothing to show. */
    private val _addError = MutableStateFlow<String?>(null)
    val addError: StateFlow<String?> = _addError

    /** The apps the repository being added publishes (see [ExternalApi.appFamiliesFor]), for the Add
     *  dialog to ask which ones to follow. Empty unless the last add stopped on exactly that question. */
    private val _appFamilies = MutableStateFlow<List<AppFamilyChoice>>(emptyList())
    val appFamilies: StateFlow<List<AppFamilyChoice>> = _appFamilies

    /** Acknowledge a finished add so the dialog state resets (called once the dialog has closed). If the
     *  dialog was dismissed while still adding, cancel the in-flight work so a late success can't leave a
     *  stale state that would auto-close the next dialog. */
    fun consumeAddState() {
        if (_addState.value == AddSourceState.LOADING) addJob?.cancel()
        _addState.value = AddSourceState.IDLE
        _addError.value = null
        _appFamilies.value = emptyList()
    }

    /** The in-flight "add source" coroutine, so it can be cancelled if the dialog is dismissed mid-add. */
    private var addJob: Job? = null

    /** README of the app shown on the detail screen, or null while loading / when none. */
    private val _readme = MutableStateFlow<ExternalReadme?>(null)
    val readme: StateFlow<ExternalReadme?> = _readme

    /** Set once loading the README has genuinely failed (nothing cached, nothing fresh), so the screen
     *  can explain why instead of spinning forever — most often the GitHub anonymous rate limit, which a
     *  token in Settings lifts. Null while still loading or once a README is showing. */
    private val _readmeError = MutableStateFlow<String?>(null)
    val readmeError: StateFlow<String?> = _readmeError

    /** The README "Translate" toggle on the external detail screen. */
    private val readmeTranslator = pageTranslation("README")
    val readmeTranslation: StateFlow<DescriptionTranslation> = readmeTranslator.state

    /** The "Translate" toggle of an account's description, on its page. */
    private val accountDescriptionTranslator = pageTranslation("Account description")
    val accountDescriptionTranslation: StateFlow<DescriptionTranslation> = accountDescriptionTranslator.state

    /** The account whose description [accountDescriptionTranslation] is about. */
    private var accountDescriptionKey: String? = null

    /** An account's page opening on [key]'s [description]: a translation left on another account's is
     *  dropped, and with "Translate automatically" on, this one is translated when it isn't in the
     *  device's language. */
    fun openAccountDescription(key: String, description: String) {
        if (key != accountDescriptionKey) {
            accountDescriptionKey = key
            accountDescriptionTranslator.showOriginal()
        }
        accountDescriptionTranslator.autoTranslate(description)
    }

    fun translateAccountDescription(description: String) = accountDescriptionTranslator.translate(description)

    fun showOriginalAccountDescription() = accountDescriptionTranslator.showOriginal()

    private fun pageTranslation(label: String, newestFirst: Boolean = false) =
        PageTranslation(viewModelScope, translationManager, settingsRepository, context, label, newestFirst)

    /** Recent releases of the app shown on the detail screen, for the "choose a version to install"
     *  list — the external-app equivalent of the F-Droid catalogue's version list. Null while loading;
     *  empty once loaded if the source has no installable release. */
    private val _releaseHistory = MutableStateFlow<List<Release>?>(null)
    val releaseHistory: StateFlow<List<Release>?> = _releaseHistory

    /** Whether the version list offers its pre-release choice ([ReleaseHistory.hasPrereleaseChoice]). */
    private val _hasPrereleaseChoice = MutableStateFlow(false)
    val hasPrereleaseChoice: StateFlow<Boolean> = _hasPrereleaseChoice

    /** Whose list [releaseHistory] holds, so a reload of that same list can keep it on screen. */
    private var releaseHistoryKey: String? = null

    /** Whether the list on screen is being fetched again (its pre-release choice changed, or it is
     *  being shown in full), kept in view until the new one replaces it. */
    private val _releaseHistoryReloading = MutableStateFlow(false)
    val releaseHistoryReloading: StateFlow<Boolean> = _releaseHistoryReloading

    /** One [releaseHistoryCache] entry: when it was fetched, the [limit] it was fetched with, and what
     *  came back. [limit] is what lets a later call tell whether the cache already answers it, or is
     *  too small a fetch to trust for a bigger ask (see [loadReleaseHistory]). */
    private data class ReleaseHistoryCacheEntry(val fetchedAt: Long, val limit: Int, val history: ReleaseHistory)

    /** Per-app cache so re-opening the same app's detail screen, or toggling "show more" back and
     *  forth, doesn't burn a fresh GitHub API call every time (mirrors [ReadmeCache]'s freshness
     *  window, just kept in memory since a stale version list is harmless to lose on process death). */
    private val releaseHistoryCache = mutableMapOf<String, ReleaseHistoryCacheEntry>()

    /**
     * Fetches up to [limit] releases for the version list, e.g. just enough for the collapsed row
     * count before "show more" is ever tapped, or the full ceiling once it is.
     *
     * A repo with an active release cadence can have far more releases than the handful the collapsed
     * list actually shows, so this caller-supplied [limit] is what keeps opening the screen from
     * fetching (and holding) a whole page of releases nobody may ever scroll to. A cache entry
     * fetched for a smaller [limit] than requested is trusted anyway once it already came back short
     * of what it was originally asked for: that means the repo genuinely has no more, and asking again
     * with a bigger number would only repeat the same request for the same answer.
     */
    fun loadReleaseHistory(app: ExternalApp, limit: Int) {
        val cached = releaseHistoryCache[app.key]
        // The list on screen reloaded under new settings (its pre-release choice) stays until the new one
        // arrives: emptied, the section shrank to a loading row and the page jumped under the reader.
        val keptOnScreen = cached == null && releaseHistoryKey == app.key && _releaseHistory.value != null
        if (cached != null || releaseHistoryKey != app.key) showReleaseHistory(cached?.history)
        releaseHistoryKey = app.key
        val fetching = fetchReleaseHistory(app, limit) { history ->
            showReleaseHistory(history)
            _releaseHistoryReloading.value = false
        }
        _releaseHistoryReloading.value = fetching && keptOnScreen
    }

    /** Every source's releases fetched so far, by key: see [releaseHistoryOf]. */
    private val releaseHistories = MutableStateFlow<Map<String, List<Release>>>(emptyMap())

    private val _prereleaseChoices = MutableStateFlow<Map<String, Boolean>>(emptyMap())

    /** Which of those sources offer a pre-release choice ([ReleaseHistory.hasPrereleaseChoice]), by key. */
    val prereleaseChoices: StateFlow<Map<String, Boolean>> = _prereleaseChoices

    /**
     * [appKey]'s releases, for a list other than the page's own: the tab an app's version list gives each
     * tracked source of the same package, where several can be built at once. Null until fetched (see
     * [loadReleaseHistoryOf]). [releaseHistory] holds one source at a time, the page's.
     */
    fun releaseHistoryOf(appKey: String): Flow<List<Release>?> =
        releaseHistories.map { it[appKey] }.distinctUntilChanged()

    /** Fetches up to [limit] of [app]'s releases into [releaseHistoryOf], the cache answering it when it can. */
    fun loadReleaseHistoryOf(app: ExternalApp, limit: Int) {
        fetchReleaseHistory(app, limit, onFetched = {})
    }

    /** The fetch behind [loadReleaseHistory] and [loadReleaseHistoryOf], skipped when the cache answers:
     *  whether it went to the provider. */
    private fun fetchReleaseHistory(app: ExternalApp, limit: Int, onFetched: (ReleaseHistory) -> Unit): Boolean {
        val cached = releaseHistoryCache[app.key]
        cached?.let { entry -> publishHistory(app.key, entry.history) }
        val fresh = cached != null && SystemClock.elapsedRealtime() - cached.fetchedAt < README_FRESHNESS_MS
        val cacheAnswersThis = cached != null &&
            (cached.limit >= limit || cached.history.releases.size < cached.limit)
        if (fresh && cacheAnswersThis) return false
        viewModelScope.launch {
            val history = externalApi.releaseHistory(app, limit)
            releaseHistoryCache[app.key] = ReleaseHistoryCacheEntry(SystemClock.elapsedRealtime(), limit, history)
            publishHistory(app.key, history)
            onFetched(history)
        }
        return true
    }

    private fun publishHistory(appKey: String, history: ReleaseHistory) {
        releaseHistories.update { it + (appKey to history.releases) }
        _prereleaseChoices.update { it + (appKey to history.hasPrereleaseChoice) }
    }

    private fun showReleaseHistory(history: ReleaseHistory?) {
        _releaseHistory.value = history?.releases
        _hasPrereleaseChoice.value = history?.hasPrereleaseChoice ?: false
    }

    /** [ApkBinaryManifest.usesSdk] results, keyed by APK download URL — populated lazily as version rows
     *  become visible (see [loadSdkInfo]), not eagerly for the whole release history at once: unlike a
     *  release's own date/size (already part of the release API response — see [Release.apkFileSize]),
     *  min/target SDK lives inside the APK's own manifest, so getting it costs a dedicated range-request
     *  fetch. A key present with a null value means the fetch genuinely found nothing (GitLab exposes no
     *  size either — see [Release.apkFileSize] — an unsupported host, or an unparseable manifest); a key
     *  absent means it hasn't been requested yet. */
    private val _sdkInfoByApkUrl = MutableStateFlow<Map<String, ApkBinaryManifest.UsesSdk?>>(emptyMap())
    val sdkInfoByApkUrl: StateFlow<Map<String, ApkBinaryManifest.UsesSdk?>> = _sdkInfoByApkUrl

    /** URLs already requested (in flight or done) — checked synchronously before launching a fetch so a
     *  row recomposing while its own fetch is still in flight never starts a second one. */
    private val sdkInfoRequested = mutableSetOf<String>()

    /** Fetches and caches [apkUrl]'s declared min/target SDK; a no-op if already requested (or done).
     *  Called from the version list as each row is shown, one fetch per distinct APK ever. */
    fun loadSdkInfo(apkUrl: String) {
        if (!sdkInfoRequested.add(apkUrl)) return
        viewModelScope.launch {
            // Off the main thread: the reader inflates the manifest and this parses it.
            val sdk = withContext(Dispatchers.Default) {
                remoteApk.manifest(apkUrl)?.let(ApkBinaryManifest::usesSdk)
            }
            _sdkInfoByApkUrl.update { it + (apkUrl to sdk) }
        }
    }

    /** [detectGoogleServicesDependencies] results (with the same component-level push verification the
     *  F-Droid catalogue's detail screen runs — see [pushCapabilityIsVestigial]), keyed by APK download
     *  URL, populated lazily like [sdkInfoByApkUrl]. Unreachable before this for a tracked external
     *  source, which carries no F-Droid-index manifest metadata of its own to feed the check from — read
     *  here straight from the release APK's own compiled manifest instead ([ApkBinaryManifest.
     *  permissionsAndFeatures]). A key present with an empty list means the check completed and found
     *  nothing detected; a key absent means it hasn't been requested yet. */
    private val _googleServicesByApkUrl =
        MutableStateFlow<Map<String, List<GoogleServiceDependency>>>(emptyMap())
    val googleServicesByApkUrl: StateFlow<Map<String, List<GoogleServiceDependency>>> =
        _googleServicesByApkUrl

    /** What the release APK at each URL declares it can use (see [AppCapabilities.declaredBy]), read from
     *  the same manifest as [googleServicesByApkUrl] and populated with it: an external source has no
     *  F-Droid index declaring its permissions, so its own APK is the only place to read them from. A key
     *  absent means it hasn't been read yet, or couldn't be. */
    private val _declaredCapabilitiesByApkUrl = MutableStateFlow<Map<String, AppCapabilities>>(emptyMap())
    val declaredCapabilitiesByApkUrl: StateFlow<Map<String, AppCapabilities>> = _declaredCapabilitiesByApkUrl

    private val manifestRequested = mutableSetOf<String>()

    /** Reads [apkUrl]'s manifest once for [app], into [googleServicesByApkUrl] and
     *  [declaredCapabilitiesByApkUrl]; a no-op if already requested (or done). Called once per app's latest
     *  APK, from the detail screen. */
    fun loadManifestInfo(app: ExternalApp, apkUrl: String) {
        if (!manifestRequested.add(apkUrl)) return
        viewModelScope.launch {
            // Off the main thread: the reader inflates the manifest and the checks below parse it.
            val (declared, dependencies) = withContext(Dispatchers.Default) {
                val manifest = remoteApk.manifest(apkUrl)
                val parsed = manifest?.let(ApkBinaryManifest::permissionsAndFeatures)
                val packageId = app.packageName ?: manifest?.let(ApkBinaryManifest::packageName)
                val detected = if (manifest != null && parsed != null && packageId != null) {
                    val found = detectGoogleServicesDependencies(packageId, parsed.permissionNames, parsed.featureNames)
                    // Same precision refinement the catalogue applies: a merged manifest can still declare
                    // the push permission purely as a bundled Firebase/GCM library's own residue, with every
                    // app-authored component that would let it actually reach the app removed (see
                    // pushCapabilityIsVestigial's own doc comment).
                    if (pushCapabilityIsVestigial(manifest) == true) {
                        found.filterNot { it.labelRes == R.string.gms_cap_push }
                    } else {
                        found
                    }
                } else {
                    emptyList()
                }
                parsed?.let { AppCapabilities.declaredBy(it.permissionNames) } to detected
            }
            if (declared != null) _declaredCapabilitiesByApkUrl.update { it + (apkUrl to declared) }
            _googleServicesByApkUrl.update { it + (apkUrl to dependencies) }
        }
    }

    /** The detail screen's "expected certificate" card: the release APK's own declared signer(s), read
     *  via [ApkSigningBlockReader] straight from [apkUrl], the only source available for an app that
     *  isn't installed yet (there's no F-Droid-style index declaring it ahead of time here), keyed by APK
     *  download URL and populated lazily like [sdkInfoByApkUrl]. A key present with a null value means
     *  the block couldn't be read (see the reader's own doc comment); a key absent means it hasn't been
     *  requested yet. Kept as
     *  the raw signer set (not narrowed to a single displayed fingerprint) so the detail screen's
     *  [com.looker.droidify.compose.components.CertificateSection] can run the real
     *  [com.looker.droidify.data.signerMismatch] check against every declared signer, not just the first. */
    private val _expectedSignersByApkUrl = MutableStateFlow<Map<String, Set<String>?>>(emptyMap())
    val expectedSignersByApkUrl: StateFlow<Map<String, Set<String>?>> = _expectedSignersByApkUrl

    private val expectedCertificateRequested = mutableSetOf<String>()

    /** Fetches and caches [apkUrl]'s expected signer(s); a no-op if already requested (or done). Called
     *  once per app's latest APK, from the detail screen. */
    fun loadExpectedSigners(apkUrl: String) {
        if (!expectedCertificateRequested.add(apkUrl)) return
        viewModelScope.launch {
            // On Dispatchers.Default: the signing block is parsed after each range request.
            val hashes = withContext(Dispatchers.Default) { remoteApk.signers(apkUrl) }
            _expectedSignersByApkUrl.update { it + (apkUrl to hashes) }
        }
    }

    /** The detail screen's "Issue tracker", "Changelog" and "Project website" links, resolved from the
     *  provider itself (an external source has no index metadata to read these from, unlike the
     *  F-Droid catalogue). Null while still checking; once checked, [LinkCheckState.url] is null when
     *  the repo genuinely has no issue tracker / no changelog file / no declared website, so the screen
     *  can say so instead of hiding the row. */
    private val _issueTrackerLink = MutableStateFlow<LinkCheckState?>(null)
    val issueTrackerLink: StateFlow<LinkCheckState?> = _issueTrackerLink
    private val _changelogLink = MutableStateFlow<LinkCheckState?>(null)
    val changelogLink: StateFlow<LinkCheckState?> = _changelogLink
    private val _websiteLink = MutableStateFlow<LinkCheckState?>(null)
    val websiteLink: StateFlow<LinkCheckState?> = _websiteLink

    private val issueTrackerCache = mutableMapOf<String, Pair<Long, String?>>()
    private val changelogCache = mutableMapOf<String, Pair<Long, String?>>()
    private val websiteCache = mutableMapOf<String, Pair<Long, String?>>()

    fun loadIssueTrackerAndChangelog(app: ExternalApp) {
        val now = SystemClock.elapsedRealtime()
        val cachedIssues = issueTrackerCache[app.key]
        _issueTrackerLink.value = cachedIssues?.let { LinkCheckState(it.second) }
        if (cachedIssues == null || now - cachedIssues.first >= README_FRESHNESS_MS) {
            viewModelScope.launch {
                val url = externalApi.fetchIssueTrackerUrl(app)
                issueTrackerCache[app.key] = SystemClock.elapsedRealtime() to url
                _issueTrackerLink.value = LinkCheckState(url)
            }
        }
        loadChangelogLink(app)
        val cachedWebsite = websiteCache[app.key]
        _websiteLink.value = cachedWebsite?.let { LinkCheckState(it.second) }
        if (cachedWebsite == null || now - cachedWebsite.first >= README_FRESHNESS_MS) {
            viewModelScope.launch {
                val url = externalApi.fetchWebsiteUrl(app)
                websiteCache[app.key] = SystemClock.elapsedRealtime() to url
                _websiteLink.value = LinkCheckState(url)
            }
        }
    }

    /** Only the "Changelog" link of [loadIssueTrackerAndChangelog], for the TV page, which has no other link. */
    fun loadChangelogLink(app: ExternalApp) {
        val cached = changelogCache[app.key]
        _changelogLink.value = cached?.let { LinkCheckState(it.second) }
        if (cached == null || SystemClock.elapsedRealtime() - cached.first >= README_FRESHNESS_MS) {
            viewModelScope.launch {
                val url = externalApi.fetchChangelogUrl(app)
                changelogCache[app.key] = SystemClock.elapsedRealtime() to url
                _changelogLink.value = LinkCheckState(url)
            }
        }
    }

    /** The changelog dialog's content and its translation. Reset by [dismissChangelog]. */
    val changelog = ChangelogPage(viewModelScope, pageTranslation("Changelog", newestFirst = true))

    private val changelogHtmlCache = mutableMapOf<String, Pair<Long, String?>>()

    /** Opens the changelog dialog and loads its content — rendered in-app exactly like the README,
     *  instead of sending the user to the browser and out of the app to read what's new. */
    fun loadChangelogHtml(app: ExternalApp) = changelog.load {
        val cached = changelogHtmlCache[app.key]
            ?.takeIf { SystemClock.elapsedRealtime() - it.first < README_FRESHNESS_MS }
        if (cached != null) {
            cached.second
        } else {
            externalApi.fetchChangelogHtml(app).also {
                changelogHtmlCache[app.key] = SystemClock.elapsedRealtime() to it
            }
        }
    }

    /** Closes the changelog dialog. */
    fun dismissChangelog() = changelog.dismiss()

    /**
     * The detail screen's "supported languages" section — the same reliable, real-UI-language check
     * as the F-Droid catalogue's (see [com.looker.droidify.compose.appDetail.AppDetailViewModel]),
     * including the same source-code cross-check for the one case the compiled-resource check is known
     * to sometimes get wrong (a default-English-only result — see the `onlyDefaultEnglish` handling
     * below). An external source has no store-listing metadata to fall back to when the compiled check
     * can't run at all, so this is null while unresolved or if nothing could be determined (no
     * installable release, the source's host doesn't support range requests, ...), in which case the
     * screen simply doesn't show the section rather than showing an unreliable guess.
     */
    private val _supportedLanguages = MutableStateFlow<SupportedLanguages?>(null)
    val supportedLanguages: StateFlow<SupportedLanguages?> = _supportedLanguages

    /** The check running for this page, replaced when the install state it was asked with changes. */
    private var supportedLanguagesJob: Job? = null

    fun loadSupportedLanguages(app: ExternalApp, isInstalled: Boolean) {
        _supportedLanguages.value = null
        supportedLanguagesJob?.cancel()
        supportedLanguagesJob = viewModelScope.launch {
            // The installed APK's own real locales win outright when readable — the ground truth, no
            // network needed. Falls through to the remote release check below when it comes back empty
            // (unlike a real read, that can plausibly mean the read itself silently missed something)
            // or the app isn't installed at all, exactly as before — but either source now feeds the
            // SAME cross-check below, since a default-English-only result from an *installed* APK has
            // the identical known weakness as one read remotely (see ApkResourceLocales' own doc comment
            // on saf_stream) and was previously returned outright here, never reaching it.
            // Both APK reads below run on Dispatchers.Default (opening and scanning the installed APK,
            // inflating and parsing the release's resources.arsc).
            val installedLocales = if (isInstalled) {
                withContext(Dispatchers.Default) { installedApkLocales(app.packageName) }
            } else {
                emptyList()
            }
            // What was already read from the APK of the latest release spares looking that release up.
            val knownLocales = app.latestApkToken?.let { appRepository.cachedApkLocales(it) }
            val apkLocales = if (installedLocales.isNotEmpty()) {
                installedLocales
            } else if (knownLocales != null) {
                knownLocales
            } else {
                val release = externalApi.latestReleaseFor(app)
                val asset = release?.let {
                    selectApkAsset(it.assets, filter = app.apkFilter, releaseTag = it.tag)
                }
                if (release != null && asset != null) {
                    // The asset's own update timestamp/id (already used to detect updates — see
                    // ExternalApp.hasUpdate) doubles as a stable cache key for this specific build; falls
                    // back to the download URL for providers that expose neither.
                    val cacheKey = release.apkVersionToken(filter = app.apkFilter) ?: asset.downloadUrl
                    appRepository.cachedApkLocales(cacheKey)
                        ?: withContext(Dispatchers.Default) {
                            RemoteApkLocaleReader.fetchLocales(downloader, asset.downloadUrl)
                        }?.also {
                            // An empty result is the one answer this check can't fully trust: unlike a
                            // real installed APK, a *download* coming back with zero locale-specific
                            // resource configs can just as easily mean the fetch/parse silently missed
                            // something (a CDN that mishandles range requests, …) as it can mean a
                            // genuinely unlocalized app — so it's cached (and treated as a real answer)
                            // only when non-empty.
                            if (it.isNotEmpty()) appRepository.cacheApkLocales(cacheKey, it)
                        }
                } else {
                    null
                }
            }

            // The unqualified default resource config always decodes as "en" (see ApkResourceLocales'
            // own doc comment), so a reliable result of exactly ["en"] is never a genuine "definitely
            // just English" answer — it's "nothing beyond the fallback baseline was found," the one case
            // this check is known to sometimes get wrong (confirmed real: a Flutter dependency's own few
            // bundled strings, translated into just one or two languages, can otherwise pass as the
            // app's real UI languages once its actual translations are excluded as boilerplate — see
            // ApkResourceLocales' own doc comment on saf_stream). Worth a second, independent opinion.
            val onlyDefaultEnglish = apkLocales != null && apkLocales.size == 1 &&
                apkLocales.single().equals("en", ignoreCase = true)
            // The source repo's own res/values-xx/ folders — only fetched when actually needed (the APK
            // check found nothing to trust at all, or only the default-English baseline), since walking
            // a large repo's tree can cost dozens of requests (see ExternalApi.fetchGithubTreePaths) and
            // most apps never need this second opinion at all.
            val sourceLocales = if (apkLocales.isNullOrEmpty() || onlyDefaultEnglish) {
                externalApi.fetchSourceLocales(app)
            } else {
                null
            }

            // The real shipped release wins outright over the source-tree scan whenever it found more
            // than just the default-English baseline, rather than intersecting the two: sourceLocales
            // only ever scans for STANDARD Android resource conventions (res/values-xx/, moko-resources,
            // a generic i18n-dir hint — see ExternalApi.fetchSourceLocales), which several real, common
            // frameworks don't use for their actual translations at all — confirmed real on Brave
            // (Chromium-based: locales live in assets/locales/*.pak, RemoteApkLocaleReader's own
            // dedicated detector for exactly this) and on Flutter apps using easy_localization
            // (assets/flutter_assets/.../*.json, also its own dedicated detector). For those, the
            // source-tree scan legitimately finds only the base module's own literal "en" string and
            // nothing else — not because the shipped build is missing 84 real, correctly-detected
            // languages, but because the scan's own convention list was never meant to see them at all.
            // Intersecting against that incomplete signal would silently throw away every locale
            // RemoteApkLocaleReader had already verified straight from the real APK. The source-tree
            // scan is only ever consulted for the default-English-only/unreliable cases above, and even
            // then a disagreeing answer is unioned in rather than replacing the APK-based one.
            // Nothing but a default config to go on: what the app's source is written in, as the catalogue
            // screen does, since that default is only English by convention. See
            // ExternalApi.detectBaseLanguage.
            val writtenIn = if (apkLocales.isNullOrEmpty() || onlyDefaultEnglish) {
                externalApi.detectBaseLanguage(app)
                    ?.takeUnless { it.equals("en", ignoreCase = true) }
                    ?.takeIf { sourceLocales.orEmpty().all { locale -> locale.equals("en", ignoreCase = true) } }
            } else {
                null
            }
            val languages: List<String>?
            val sourceCrossChecked: Boolean
            when {
                writtenIn != null -> {
                    languages = listOf(writtenIn)
                    sourceCrossChecked = false
                }
                apkLocales.isNullOrEmpty() -> {
                    languages = sourceLocales
                    sourceCrossChecked = false
                }
                onlyDefaultEnglish && sourceLocales != null &&
                    sourceLocales.any { !it.equals("en", ignoreCase = true) } -> {
                    // apkLocales can't actually be null/empty here (onlyDefaultEnglish requires a
                    // single-element list), but it isn't smart-cast this far from where that was
                    // checked — orEmpty() sidesteps that without a redundant explicit null check.
                    languages = (apkLocales.orEmpty() + sourceLocales).distinct()
                    sourceCrossChecked = false
                }
                onlyDefaultEnglish && sourceLocales != null -> {
                    // A second, independent method agrees no further language exists — upgrade the
                    // experimental caveat to an actual confirmation instead of repeating the same
                    // single-method answer (see SupportedLanguages' own doc comment).
                    languages = apkLocales
                    sourceCrossChecked = true
                }
                else -> {
                    languages = apkLocales
                    sourceCrossChecked = false
                }
            }
            if (!languages.isNullOrEmpty()) {
                _supportedLanguages.value = SupportedLanguages(
                    codes = languages,
                    reliable = true,
                    sourceCrossChecked = sourceCrossChecked,
                    names = withContext(Dispatchers.Default) { languageNames(languages) },
                )
            }
        }
    }

    /** The locale codes the installed APK actually ships resources for (its real, boilerplate-filtered
     *  UI languages — see [InstalledApkLocaleReader]). Empty if [packageName] is null or it can't be
     *  read. */
    private fun installedApkLocales(packageName: String?): List<String> {
        if (packageName == null) return emptyList()
        return InstalledApkLocaleReader.fetchLocales(context.packageManager, packageName).orEmpty()
    }

    /** Most specific available explanation for a failed GitHub-backed call, in priority order: the
     *  configured token being outright rejected ([ExternalApi.githubTokenInvalid]) is more actionable
     *  than a generic rate limit ([ExternalApi.shouldSuggestGithubToken]), which in turn beats
     *  [fallback] — a failure this feature couldn't otherwise tell apart from the repo genuinely having
     *  nothing to offer. The second value is true for either GitHub-specific case, worth a longer
     *  snackbar than [fallback] gets. */
    private suspend fun githubFailureMessage(fallback: String): Pair<String, Boolean> = when {
        externalApi.githubTokenInvalid.value -> context.getString(R.string.external_token_rejected) to true
        externalApi.shouldSuggestGithubToken() -> context.getString(R.string.external_rate_limited) to true
        else -> fallback to false
    }

    fun loadReadme(app: ExternalApp) {
        // A different app's README is about to load, so drop any translation left on the previous one.
        readmeTranslator.showOriginal()
        _readmeError.value = null
        viewModelScope.launch {
            // Show the cached README instantly (if any) so a re-open isn't blocked on the network.
            val cached = withContext(Dispatchers.IO) { ReadmeCache.load(context, app.key) }
            _readme.value = cached
            // A README changes far less often than its detail screen gets opened: once the cache is
            // reasonably fresh, skip the network call entirely instead of refetching identical content
            // on every re-open (this used to burn a request — and, before the GitHub README fetch moved
            // off api.github.com, quota — every single time).
            val isFresh = cached != null &&
                withContext(Dispatchers.IO) { ReadmeCache.isFresh(context, app.key, README_FRESHNESS_MS) }
            if (isFresh) return@launch
            val fresh = externalApi.readme(app)
            if (fresh != null) {
                _readme.value = fresh
                withContext(Dispatchers.IO) { ReadmeCache.save(context, app.key, fresh) }
            } else if (cached == null) {
                // Nothing to show at all: without this, the screen would spin forever with no hint that
                // the fetch already failed — this is what a rate-limited anonymous GitHub call looks like.
                // Deliberately not githubFailureMessage's token-rejected case: that's already covered by
                // the persistent banner on the External tab and in Settings, and repeating the same full
                // "update your token" sentence inside a single app's README area (as if it were specific
                // to that one app) read as a confusing duplicate rather than a helpful explanation.
                _readmeError.value = if (externalApi.shouldSuggestGithubToken()) {
                    context.getString(R.string.external_rate_limited)
                } else {
                    context.getString(R.string.external_readme_unavailable)
                }
            }
        }
    }

    fun translateReadme(html: String) = readmeTranslator.translate(html)

    fun showOriginalReadme() = readmeTranslator.showOriginal()

    /** Launcher-icon candidates found in the source repo, for the icon picker (best first). Empty when
     *  none were found or the provider isn't supported (then the card uses the account avatar). */
    suspend fun loadIconCandidates(app: ExternalApp): List<String> =
        externalApi.fetchIconCandidates(app)

    /** Adds a project from a GitHub, GitLab, Codeberg or self-hosted Gitea/Forgejo URL after
     *  confirming it has a release. A repository publishing several apps stops on the question of which
     *  to follow ([appFamilies]), answered through [addFamilies]. Its pre-release choice is [prereleases],
     *  else the default one in Settings. */
    fun addSource(
        url: String,
        prereleases: PrereleaseMode?,
        customName: String = "",
        muteUpdates: Boolean = false,
        apkFilter: String = "",
        versionIncludeFilter: String = "",
        versionExcludeFilter: String = "",
    ) {
        // An Obtainium link pasted in as the address brings the settings it is followed with there, for
        // whatever the form left blank.
        parseObtainiumLink(url)?.let { link ->
            return addSource(
                url = link.url,
                prereleases = prereleases ?: link.prereleases,
                customName = customName.ifBlank { link.name },
                muteUpdates = muteUpdates,
                apkFilter = apkFilter.ifBlank { link.apkFilter },
                versionIncludeFilter = versionIncludeFilter.ifBlank { link.versionIncludeFilter },
                versionExcludeFilter = versionExcludeFilter,
            )
        }
        _addError.value = null
        _appFamilies.value = emptyList()
        val trimmedName = customName.trim()
        launchAdd(url) { base ->
            val app = base.copy(
                prereleases = prereleases ?: settingsRepository.getInitial().defaultPrereleases,
                muteUpdates = muteUpdates,
                apkFilter = apkFilter.trim().ifEmpty { null },
                versionIncludeFilter = versionIncludeFilter.trim().ifEmpty { null },
                versionExcludeFilter = versionExcludeFilter.trim().ifEmpty { null },
                label = trimmedName.ifEmpty { prettifyRepoName(base.repo) },
                nameOverridden = trimmedName.isNotEmpty(),
            )
            // Asked of the repository rather than of [apps]. That flow holds a real list only while
            // a screen is collecting it and starts out empty, so an add arriving from a badge link,
            // before any list has been on screen, was checked against nothing at all and no
            // duplicate was ever found.
            val followed = repository.getApps().filter { it.repoKey == app.repoKey }
            var added: String? = null
            withBusy(app.key) {
                // An APK filter typed in picks one app of the repository by hand, so it is that app which
                // is either followed already or not, whatever else of the repository is. A further app
                // of a followed repository becomes a variant of it, as the Obtainium import makes them.
                val filter = app.apkFilter
                if (filter != null) {
                    if (followed.any(app::followsSameAppAs)) {
                        failAdd(context.getString(R.string.external_already_added, app.path))
                    } else {
                        val taken = followed.mapTo(HashSet()) { it.key }
                        val source = if (followed.isEmpty()) {
                            app
                        } else {
                            app.withVariantNamed(trimmedName.ifEmpty { filter }, taken)
                        }
                        added = addResolved(source)
                    }
                    return@withBusy
                }
                // A repository publishing several apps (ente-io/ente, or nullcpy/rvb with a dozen in
                // every release) would otherwise be added as whichever of them released last. The
                // dialog asks which ones to follow and submits them through addFamilies.
                val families = externalApi.appFamiliesFor(app)
                if (families.size > 1) {
                    val choices = families.map { AppFamilyChoice(it, followed.any(it::isFollowedBy)) }
                    if (choices.all { it.followed }) {
                        failAdd(context.getString(R.string.external_already_added, app.path))
                    } else {
                        _appFamilies.value = choices
                    }
                    return@withBusy
                }
                if (followed.isNotEmpty()) {
                    failAdd(context.getString(R.string.external_already_added, app.path))
                    return@withBusy
                }
                added = addResolved(app)
            }
            listOfNotNull(added)
        }
    }

    /**
     * Adds the apps picked among [AppFamilyChoice]s the last [addSource] stopped on, each as a source of
     * its own ([ExternalApp.variant]) pinned to its app by the filters [filtersFor] gives, on top of the
     * options typed in the dialog. A name typed there is only taken when a single app is picked: two
     * apps can't both bear it.
     */
    fun addFamilies(
        url: String,
        families: List<ReleaseFamily>,
        prereleases: PrereleaseMode?,
        customName: String,
        muteUpdates: Boolean,
        apkFilter: String,
        versionIncludeFilter: String,
        versionExcludeFilter: String,
    ) {
        val all = _appFamilies.value.map { it.family }
        _addError.value = null
        val trimmedName = customName.trim().takeIf { families.size == 1 }.orEmpty()
        // The form still holds an Obtainium link pasted in as the address (see addSource).
        launchAdd(parseObtainiumLink(url)?.url ?: url) { base ->
            val chosen = prereleases ?: settingsRepository.getInitial().defaultPrereleases
            families.mapNotNull { family ->
                val (apk, include, exclude) =
                    all.filtersFor(family, apkFilter, versionIncludeFilter, versionExcludeFilter)
                val app = base.copy(
                    variant = family.variant,
                    prereleases = chosen,
                    muteUpdates = muteUpdates,
                    apkFilter = apk.trim().ifEmpty { null },
                    versionIncludeFilter = include.trim().ifEmpty { null },
                    versionExcludeFilter = exclude.trim().ifEmpty { null },
                    label = trimmedName.ifEmpty { family.name },
                    nameOverridden = trimmedName.isNotEmpty(),
                )
                var added: String? = null
                withBusy(app.key) { added = addResolved(app) }
                added
            }.also { if (it.isNotEmpty()) _appFamilies.value = emptyList() }
        }
    }

    /**
     * Runs an add for [url] with the dialog's spinner up: [block] gets the repository as a bare source
     * and answers with the names of the apps it added. Closes the dialog when it added any, says which,
     * and leaves it open on whatever [failAdd] reported otherwise.
     */
    private fun launchAdd(url: String, block: suspend (base: ExternalApp) -> List<String>) {
        if (parseExternalSource(url) == null) {
            failAdd(context.getString(R.string.external_invalid_url))
            return
        }
        addJob = viewModelScope.launch {
            _addState.value = AddSourceState.LOADING
            var added = emptyList<String>()
            try {
                val ref = externalApi.resolveSource(url)
                val provider = ref?.provider
                if (provider == null) {
                    failAdd(context.getString(R.string.external_unsupported_host))
                    return@launch
                }
                val base = ExternalApp(provider = provider, host = ref.host, owner = ref.owner, repo = ref.repo)
                added = block(base)
                if (added.isNotEmpty()) toast(context.getString(R.string.external_added, added.joinToString()))
            } finally {
                // Success closes the dialog; any failure leaves it open (with the error shown in it).
                _addState.value = if (added.isNotEmpty()) AddSourceState.SUCCESS else AddSourceState.IDLE
            }
        }
    }

    /** Shown inline by the Add dialog, and toasted too: an add is also reachable with no dialog open (a
     *  "Get it on Omnify" badge tap with the confirmation prompt turned off in Settings), and that path
     *  has nothing else to surface a failure with. */
    private fun failAdd(message: String, long: Boolean = false) {
        _addError.value = message
        toast(message, long)
    }

    /**
     * Looks up [app]'s release, package id, icon and name, and stores it. Answers with the name it was
     * stored under, or null after reporting why it wasn't ([failAdd]).
     */
    private suspend fun addResolved(app: ExternalApp): String? {
        // A plain null release here used to collapse every failure (the GitHub rate limit, a source
        // following pre-releases only where none is published, or genuinely nothing installable) into
        // one misleading "no release" message. latestReleaseLookup reports which one
        // it actually was.
        val release = when (val lookup = externalApi.latestReleaseLookup(app)) {
            is ReleaseLookup.Found -> lookup.release
            ReleaseLookup.FetchFailed -> {
                val (message, urgent) = githubFailureMessage(
                    context.getString(R.string.external_no_release, app.path),
                )
                failAdd(message, urgent)
                return null
            }
            ReleaseLookup.AllExcludedByFilter -> {
                failAdd(context.getString(R.string.external_all_excluded_by_filter, app.path))
                return null
            }
            ReleaseLookup.NoneMatchIncludeFilter -> {
                failAdd(context.getString(R.string.external_none_match_include_filter, app.path))
                return null
            }
            ReleaseLookup.NoneMatchApkFilter -> {
                failAdd(context.getString(R.string.external_none_match_apk_filter, app.path))
                return null
            }
            ReleaseLookup.NoCompatibleApk -> {
                failAdd(context.getString(R.string.external_no_release, app.path))
                return null
            }
        }
        // Resolve the package id (repo build.gradle, else the release APK's own manifest) so an app
        // that's already installed is matched and shows its real on-device name + icon right away,
        // before the user installs it through us.
        val apkUrl = release.apkDownloadUrl(filter = app.apkFilter)
        val packageId = externalRefresher.resolvePackageId(app, apkUrl)
        // With the APK's signers when a copy is already installed, so another build of that package (a
        // modified app published under the original's name) isn't taken for this one.
        val resolved = externalRefresher.withApkSigners(app.copy(packageName = packageId, latestApkUrl = apkUrl))
        // Pull the app's real launcher icon AND its real name from the repo (Obtainium-style), so the
        // card shows both before anything is installed.
        val meta = externalApi.fetchRepoMetadata(app)
        // When the repo ships an adaptive icon, that composed image is what Android itself will draw once
        // installed, so it becomes this source's icon from the moment it is added (see
        // ExternalIconCache) rather than the flat pre-Android-8 raster.
        meta?.adaptiveIcon?.let { ExternalIconCache.save(context, app.key, it) }
        // Name priority: a name the user typed, else the on-device name if this app is already installed,
        // else the real name read from the repo manifest, else the repo name. The manifest is skipped for
        // one app among several: the repository's name is not this app's.
        val resolvedLabel = when {
            app.nameOverridden -> app.label
            else -> externalRefresher.installedLabelOf(resolved)
                ?: meta?.appName?.takeIf { app.variant.isEmpty() }
                ?: app.label
        }
        val addApkSize = release.apkFileSize(filter = app.apkFilter)
        if (BuildConfig.TRACES) {
            Log.d(
                TAG,
                "addApp ${app.key}: asset=" +
                    "${selectApkAsset(release.assets, filter = app.apkFilter, releaseTag = release.tag)?.name} " +
                    "size=$addApkSize rawAssetSizes=${release.assets.map { it.name to it.size }}",
            )
        }
        val added = resolved.copy(
            label = resolvedLabel,
            repoIconUrl = meta?.iconCandidates?.firstOrNull(),
            // Only mark scanned when the repo was actually read, so a transient failure re-scans on
            // a later refresh instead of caching an empty / non-TV result.
            iconChecked = meta != null,
            adaptiveIconChecked = meta?.adaptiveIconSettled == true,
            supportsTelevision = meta?.supportsTelevision ?: false,
            tvChecked = meta != null,
            nameLanguage = externalApi.nameLanguage().takeIf { meta != null },
            latestTag = release.tag,
            latestApkToken = release.apkVersionToken(filter = app.apkFilter),
            latestApkName = release.apkFileName(filter = app.apkFilter),
            latestApkSize = addApkSize,
            latestReleaseAt = release.apkUpdatedAtMillis(filter = app.apkFilter),
        )
        val stored = repository.addApp(added)
        // The list can gain this key while the lookups above are running: an account scan finishing,
        // another add, a restore. Saying "Added" on a write that did not happen is worse than saying it
        // was already there, which it now is either way.
        if (!stored) {
            failAdd(context.getString(R.string.external_already_added, app.path))
            return null
        }
        // In the background: the dialog doesn't wait on it, and the icon shows up once read.
        viewModelScope.launch { externalRefresher.readApkIconAndName(added) }
        return resolvedLabel
    }

    /**
     * Adds a whole-account source from a pasted account URL (owner only). See [addAccountSource].
     */
    fun addAccount(
        url: String,
        customName: String,
        includeForks: Boolean,
        muteUpdates: Boolean,
        apkFilter: String,
        versionIncludeFilter: String,
        versionExcludeFilter: String,
    ) {
        val ref = parseAccountSource(url)
        if (ref == null) {
            toast(context.getString(R.string.external_invalid_url))
            return
        }
        addAccountSource(
            ref,
            customName,
            includeForks,
            muteUpdates,
            apkFilter,
            versionIncludeFilter,
            versionExcludeFilter,
        )
    }

    /**
     * Adds a whole-account source: discovers the account's repos that ship an installable APK release
     * and tracks each as its own [ExternalApp] tagged with the account, while the account itself is one
     * row in the sources list. The dialog options ([includeForks]/[muteUpdates]/
     * [apkFilter]) drive the discovery and become the defaults applied to every discovered app;
     * [label] (if any) names the account.
     */
    private fun addAccountSource(
        ref: ExternalAccountRef,
        label: String,
        includeForks: Boolean,
        muteUpdates: Boolean,
        apkFilter: String,
        versionIncludeFilter: String,
        versionExcludeFilter: String,
    ) {
        val trimmedName = label.trim()
        addJob = viewModelScope.launch {
            _addState.value = AddSourceState.LOADING
            var added = false
            try {
                // Known public hosts carry their provider; for an unknown self-hosted host we don't have
                // a repo to probe, so we try the Gitea/Forgejo then the GitLab account API and keep
                // whichever lists repos.
                val candidates = ref.provider?.let { listOf(it) }
                    ?: listOf(SourceProvider.CODEBERG, SourceProvider.GITLAB)
                var provider: SourceProvider? = null
                var repos: List<RepoRef> = emptyList()
                for (candidate in candidates) {
                    val host = ref.host.ifEmpty { publicHost(candidate) }
                    val listed = externalApi.listAccountRepos(candidate, host, ref.owner, includeForks)
                    if (listed.isNotEmpty()) {
                        provider = candidate
                        repos = listed
                        break
                    }
                }
                if (provider == null) {
                    val (message, urgent) = githubFailureMessage(
                        context.getString(R.string.external_account_no_repos, ref.owner),
                    )
                    toast(message = message, long = urgent)
                    return@launch
                }
                val account = ExternalAccount(
                    provider = provider,
                    owner = ref.owner,
                    host = ref.host,
                    label = trimmedName.ifEmpty { ref.owner },
                    enabled = true,
                    includeForks = includeForks,
                    lastScan = System.currentTimeMillis(),
                )
                // Both lists asked of the repository rather than of [accounts]/[apps], for the reason
                // the single-source add above gives: those flows are empty until a screen collects
                // them, so an add arriving from a link compared against nothing.
                if (repository.getAccounts().any { it.key == account.key }) {
                    toast(context.getString(R.string.external_account_already_added, account.label))
                    return@launch
                }
                // Don't absorb a repo the user already tracks as its own single-repo source (e.g. the
                // built-in Omnify repo), or one app of it: leave it standalone.
                val standaloneKeys = repository.getApps()
                    .filter { it.accountKey == null }
                    .map { it.repoKey }
                    .toSet()
                val discovered = externalRefresher.discoverAccountApps(
                    account = account,
                    repos = repos,
                    skipKeys = standaloneKeys,
                    muteUpdates = muteUpdates,
                    apkFilter = apkFilter,
                    versionIncludeFilter = versionIncludeFilter,
                    versionExcludeFilter = versionExcludeFilter,
                )
                if (discovered.isEmpty()) {
                    // Distinguish "really nothing to install" from "the API rate limit cut the per-repo
                    // release checks short" or "the token itself was rejected" (either would also yield
                    // nothing), so the user knows what to actually do instead of thinking their account
                    // has no apps.
                    val (message, _) = githubFailureMessage(
                        context.getString(R.string.external_account_no_apps, ref.owner),
                    )
                    toast(message = message, long = true)
                    return@launch
                }
                repository.upsertApps(discovered)
                repository.upsertAccount(account)
                toast(context.getString(R.string.external_account_added, account.label, discovered.size))
                added = true
            } finally {
                _addState.value = if (added) AddSourceState.SUCCESS else AddSourceState.IDLE
            }
        }
    }

    /** Re-scans [account]'s repos to pick up newly published apps (existing ones are left untouched;
     *  the normal [refresh] keeps their releases current). Updates the account's last-scan time. This is
     *  the only way to look for new apps sooner than the once-a-day automatic pass (see [refresh]), so
     *  unlike that silent background pass, this one is guarded against overlapping with another scan of
     *  the same account, shows a spinner on the account row for as long as it runs (see
     *  [scanningAccounts]), and reports what it found once done, the same way other user-triggered
     *  actions do. */
    fun rescanAccount(account: ExternalAccount) {
        if (account.key in _scanningAccounts.value) return
        _scanningAccounts.update { it + account.key }
        viewModelScope.launch {
            try {
                val found = externalRefresher.rescanAccountNow(account)
                // A big account (many repos) can burn through the anonymous 60-requests/hour GitHub quota
                // partway through, silently: every repo checked after that point looks exactly like one
                // that genuinely has nothing installable (see ExternalApi.getText), so found == 0 alone
                // can't tell "nothing new" apart from "gave up partway through". shouldSuggestGithubToken
                // can, and it's the same signal the add-source dialogs already warn with.
                toast(
                    when {
                        found > 0 -> context.resources.getQuantityString(
                            R.plurals.external_account_rescan_found_FORMAT,
                            found,
                            found,
                        )
                        externalApi.shouldSuggestGithubToken() ->
                            context.getString(R.string.external_account_rescan_rate_limited)
                        else -> context.getString(R.string.external_account_rescan_none_found)
                    },
                )
            } finally {
                _scanningAccounts.update { it - account.key }
            }
        }
    }

    /** Enables/disables a whole account, cascading to all of its discovered apps. */
    fun setAccountEnabled(account: ExternalAccount, enabled: Boolean) {
        viewModelScope.launch {
            repository.upsertAccount(account.copy(enabled = enabled))
            repository.setAccountAppsEnabled(account.key, enabled)
        }
    }

    /** Removes an account source and every app it discovered. */
    fun removeAccount(account: ExternalAccount) {
        viewModelScope.launch {
            repository.removeAppsByAccount(account.key)
            repository.removeAccount(account.key)
        }
    }

    /** Downloads the latest release's APK (with live progress) and installs it. */
    fun installOrUpdate(app: ExternalApp) {
        startDownload(app, releaseOverride = null)
    }

    /** Downloads and installs a specific release the user picked from the version list, instead of
     *  whatever [installOrUpdate] would offer. */
    fun installVersion(app: ExternalApp, release: Release) {
        if (apkDownloads.isRunning(app.key)) return
        _downloadTargetTag.value = _downloadTargetTag.value + (app.key to release.tag)
        startDownload(app, release)
    }

    /**
     * Installs [asset], one of [release]'s APKs picked in the version list, and keeps the source on it:
     * its APK filter becomes the one picking that file ([variantFilter]), so its updates take the same
     * file, and the release it offers is worked out again under it. Omnify's own pick clears the filter.
     */
    fun installVariant(app: ExternalApp, release: Release, asset: ReleaseAsset) {
        if (apkDownloads.isRunning(app.key)) return
        viewModelScope.launch {
            val filter = variantFilter(release.assets, asset, releaseTag = release.tag)
            val following = if (filter != app.apkFilter) {
                withOfferedRelease(app.copy(apkFilter = filter)).also { repository.upsertApp(it) }
            } else {
                app
            }
            installVersion(following, release)
        }
    }

    /** Hands [downloadAndInstall] to [ApkDownloads], so leaving this page doesn't stop it. */
    private fun startDownload(app: ExternalApp, releaseOverride: Release?) {
        apkDownloads.start(app.key, app.label) { onProgress -> downloadAndInstall(app, releaseOverride, onProgress) }
    }

    /** Launches the installed app, if it exposes a launcher activity. */
    fun launch(app: ExternalApp) {
        val pkg = app.packageName ?: return
        val intent = context.packageManager.getLaunchIntentForPackage(pkg)
        if (intent == null) {
            toast(context.getString(R.string.external_cant_launch, app.label))
            return
        }
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /** Uninstalls the app via the system installer. */
    fun uninstall(app: ExternalApp) {
        val pkg = app.packageName ?: return
        viewModelScope.launch { installManager.uninstall(PackageName(pkg)) }
    }

    /** Cancels an in-progress download or system install for [app]. */
    fun cancel(app: ExternalApp) {
        when {
            apkDownloads.cancel(app.key) -> Unit
            // The progress on screen belongs to a running "update all", which owns that download: there
            // is no local job to cancel, and cancelling the install queue does nothing for a download
            // that hasn't reached it. Stopping the batch is what makes the button do what it says. It
            // stops the whole run, not just this source: see UpdateAllWorker.cancel.
            batchProgress.state.value?.items?.containsKey(app.key) == true -> UpdateAllWorker.cancel(context, batchProgress)
            else -> (app.packageName ?: externalInstaller.pendingInstalls.value[app.key])
                ?.let { installManager.cancel(PackageName(it)) }
        }
    }

    private val _isRefreshing = MutableStateFlow(false)

    /** True while a [refresh] pass is querying the providers. The app list's sync strip reads this
     *  alongside the repository sync, so one press of the toolbar's refresh shows one progress line that
     *  lasts until both halves are done instead of ending when the faster of the two does. */
    val isRefreshing: StateFlow<Boolean> = _isRefreshing

    /** The in-flight [refresh] pass, so a forced one can't start a second concurrent scan of every
     *  source: that would double the API cost and let whichever pass finished first clear
     *  [isRefreshing] while the other was still running. */
    private var refreshJob: Job? = null

    /** Screen-entry (and refresh-button) trigger for [ExternalRefresher.refresh], which is where the
     *  actual work and its throttle live so the scheduled background check can run the very same pass.
     *  This only adds what the UI needs on top: [isRefreshing], which stays off while there is no
     *  switched-on source to check (see [ExternalRefresher.hasSourcesToCheck]), and a guard against a
     *  forced pass starting while one is already in flight. */
    fun refresh(force: Boolean = false) {
        if (refreshJob?.isActive == true) return
        val job = viewModelScope.launch {
            _isRefreshing.value = externalRefresher.hasSourcesToCheck()
            externalRefresher.refresh(force)
        }
        refreshJob = job
        job.invokeOnCompletion { _isRefreshing.value = false }
    }

    /** Stops the [refresh] pass in flight, if any (the header's sync bar, tapped twice). */
    fun cancelRefresh() {
        refreshJob?.cancel()
    }

    /** Enables or disables a source — like toggling an F-Droid repo. Disabled sources are hidden
     *  from the External tab and the Updates tab, and skipped when checking for new releases. */
    fun setSourceEnabled(app: ExternalApp, enabled: Boolean) {
        viewModelScope.launch { repository.upsertApp(app.copy(enabled = enabled)) }
    }

    /** Adds every source an Obtainium export follows that Omnify can follow too (see
     *  [parseObtainiumExport]), leaving alone the ones already here, then checks the new ones for their
     *  release, icon and name, and says how it went. */
    fun importObtainium(uri: Uri) {
        viewModelScope.launch {
            val import = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() }
                        ?.let(::parseObtainiumExport)
                }.getOrNull()
            }
            if (import == null) {
                toast(context.getString(R.string.file_format_error_DESC))
                return@launch
            }
            val known = repository.getApps().mapTo(mutableSetOf()) { it.key }
            val added = import.apps.filter { it.key !in known }
            repository.upsertApps(added)
            toast(
                context.getString(
                    R.string.obtainium_import_result,
                    added.size,
                    import.apps.size - added.size,
                    import.unsupported.size,
                ),
                long = true,
            )
            if (added.isNotEmpty()) refresh(force = true)
        }
    }

    /** Applies edited per-source settings. Re-fetches the latest release when the pre-release setting,
     *  the APK filter or a keyword filter changed (all of them affect which release/APK is picked). A
     *  blank name reverts to the auto-detected one; a blank filter reverts to automatic by-architecture
     *  selection. */
    fun updateSource(
        app: ExternalApp,
        customName: String,
        muteUpdates: Boolean,
        apkFilter: String,
        versionIncludeFilter: String,
        versionExcludeFilter: String,
        iconUrl: String?,
    ) {
        viewModelScope.launch {
            val trimmedName = customName.trim()
            val overridden = trimmedName.isNotEmpty()
            val label = when {
                overridden -> trimmedName
                else -> externalRefresher.installedLabelOf(app) ?: app.uninstalledLabel(apps.value)
            }
            val trimmedFilter = apkFilter.trim().ifEmpty { null }
            val trimmedIncludeFilter = versionIncludeFilter.trim().ifEmpty { null }
            val trimmedExcludeFilter = versionExcludeFilter.trim().ifEmpty { null }
            // A different icon than the stored one means the user picked it; mark it overridden so the
            // refresh backfill won't replace their choice. The edit dialog has already scanned the repo,
            // so mark it checked regardless (a vector-only repo won't be re-scanned on refresh).
            val iconChanged = iconUrl != app.repoIconUrl
            var updated = app.copy(
                label = label,
                nameOverridden = overridden,
                muteUpdates = muteUpdates,
                apkFilter = trimmedFilter,
                versionIncludeFilter = trimmedIncludeFilter,
                versionExcludeFilter = trimmedExcludeFilter,
                repoIconUrl = iconUrl,
                iconOverridden = iconChanged || app.iconOverridden,
                iconChecked = true,
            )
            // The release to offer (and its APK) can change when the APK filter or a keyword filter
            // changes, so re-resolve it in that case.
            if (trimmedFilter != app.apkFilter ||
                trimmedIncludeFilter != app.versionIncludeFilter ||
                trimmedExcludeFilter != app.versionExcludeFilter
            ) {
                updated = withOfferedRelease(updated)
            }
            repository.upsertApp(updated)
        }
    }

    /**
     * Sets what [app] does with its repository's pre-releases (see [PrereleaseMode]), chosen on its page,
     * then re-resolves the release it offers under it. Saved before that lookup, so the choice and the
     * version list reloading under it follow the tap rather than a round trip to the provider later.
     */
    fun setPrereleaseMode(app: ExternalApp, mode: PrereleaseMode) {
        if (mode == app.prereleases) return
        viewModelScope.launch {
            val chosen = app.copy(prereleases = mode)
            releaseHistoryCache.remove(app.key)
            repository.upsertApp(chosen)
            val release = externalApi.latestReleaseFor(chosen)
            // Onto the source as it now stands, unless another choice was made meanwhile.
            repository.updateApp(app.key) { current ->
                if (current.prereleases == mode) current.offering(release) else current
            }
        }
    }

    /**
     * [app] with the release its settings now offer, after a setting that decides it has changed. The
     * version list forgets its cached fetch too (releaseHistory() filters by these same settings), or
     * reopening the page within the cache's freshness window would keep showing the list as it looked
     * under the old ones. Stale latest* fields are cleared, not left alone, when the settings no longer
     * resolve to any release: otherwise the hero card kept showing the old "latest" version and offering
     * Update against a release that isn't offered any more.
     */
    private suspend fun withOfferedRelease(app: ExternalApp): ExternalApp {
        releaseHistoryCache.remove(app.key)
        return app.offering(externalApi.latestReleaseFor(app))
    }

    /** This source with [release] as the one it offers, or none when null. */
    private fun ExternalApp.offering(release: Release?): ExternalApp = copy(
        latestTag = release?.tag,
        latestApkToken = release?.apkVersionToken(filter = apkFilter),
        latestApkName = release?.apkFileName(filter = apkFilter),
        latestApkSize = release?.apkFileSize(filter = apkFilter),
        latestApkUrl = release?.apkDownloadUrl(filter = apkFilter),
        latestReleaseAt = release?.apkUpdatedAtMillis(filter = apkFilter),
    )

    /** Forces a re-query of which tracked apps are installed (e.g. after returning to the screen). */
    fun refreshInstalled() {
        installedState.refresh()
    }

    /**
     * Replaces each installed app's stored label with the real on-device app name (e.g. "GlassKeep"
     * instead of the repo name "glasskeep-enhanced"). Reads the package manager off the main thread;
     * one upsert per changed label, so it converges and is safe to call on every screen open. A source's
     * own page passes [onlyKey], having only that app to look at.
     */
    fun reconcileInstalledLabels(onlyKey: String? = null) {
        viewModelScope.launch {
            val updated = withContext(Dispatchers.Default) {
                apps.value.filter { onlyKey == null || it.key == onlyKey }.mapNotNull { app ->
                    if (app.nameOverridden) return@mapNotNull null
                    val realLabel = externalRefresher.installedLabelOf(app) ?: return@mapNotNull null
                    if (realLabel != app.label) app.copy(label = realLabel) else null
                }
            }
            updated.forEach { repository.upsertApp(it) }
        }
    }

    // Apps whose package id we've already tried to resolve this session, so [ensurePackageId] doesn't
    // re-hit the network for the same app every time its detail screen opens.
    private val packageIdResolved = mutableSetOf<String>()

    /**
     * Makes sure [key]'s app knows the package id it installs under, so an app already on the device — no
     * matter which channel put it there — is matched as installed. Called from the detail screen on open,
     * directly (not via the throttled [refresh]), so it always runs the first time a source is viewed.
     *
     * Runs at most once per app per session. It runs when the stored id is missing OR when the stored id
     * isn't actually installed — the latter matters because an earlier build.gradle guess can persist a
     * wrong-but-non-null id (a `namespace`/test id, or nothing usable for a monorepo/Flutter layout), and
     * that wrong id would otherwise short-circuit every re-resolution forever. It reads the release APK's
     * own `<manifest package>` (the authoritative id the app really installs under) and adopts it only when
     * that id is the one actually on the device, so a correct id for an app that simply isn't installed
     * yet is never overwritten.
     */
    fun ensurePackageId(key: String) {
        val app = apps.value.firstOrNull { it.key == key } ?: return
        val stored = app.packageName
        // Already correct (stored id is on the device), or already attempted this session — nothing to do.
        if (stored != null && externalRefresher.isInstalled(stored)) return
        if (!packageIdResolved.add(key)) return
        viewModelScope.launch {
            val apkUrl = app.latestApkUrl
                ?: (if (app.enabled) externalApi.latestReleaseFor(app) else null)
                    ?.apkDownloadUrl(filter = app.apkFilter)
            val apkId = apkUrl?.let { externalRefresher.readApkPackageId(it) }
            if (apkId == null) {
                // Couldn't read the APK (transient network error, no release yet): let a later open retry.
                packageIdResolved.remove(key)
                return@launch
            }
            // Adopt the APK's id when it's the installed one (fixes a wrong/missing stored id); also fill a
            // null stored id with it so a not-yet-installed app still gets its real id. Never overwrite an
            // existing non-null stored id with a different not-installed value.
            val resolved = when {
                externalRefresher.isInstalled(apkId) -> apkId
                stored == null -> apkId
                else -> return@launch
            }
            if (resolved == stored) return@launch
            // Re-read the current record: the user may have installed this app while we were resolving,
            // which fills packageName itself — don't clobber that with a copy of the stale snapshot.
            val current = apps.value.firstOrNull { it.key == key } ?: return@launch
            if (current.packageName != resolved) {
                repository.upsertApp(current.copy(packageName = resolved))
            }
        }
    }

    fun remove(key: String) {
        viewModelScope.launch { repository.removeApp(key) }
    }

    /** [releaseOverride] installs a specific release picked from the version list instead of resolving
     *  the latest one — see [installVersion]. */
    private suspend fun downloadAndInstall(
        app: ExternalApp,
        releaseOverride: Release?,
        onProgress: ProgressListener,
    ) {
        // Fail fast before downloading: if the Shizuku installer is selected but not usable, tell the
        // user why instead of downloading an APK that could never be installed.
        ShizukuState.installBlockReason(context, settingsRepository.getInitial().installerType)?.let {
            toast(context.getString(it))
            return
        }
        try {
            val release = releaseOverride ?: when (val lookup = externalApi.latestReleaseLookup(app)) {
                is ReleaseLookup.Found -> lookup.release
                ReleaseLookup.FetchFailed -> {
                    val (message, urgent) = githubFailureMessage(
                        context.getString(R.string.external_unreachable, app.sourceLabel),
                    )
                    toast(message = message, long = urgent)
                    return
                }
                ReleaseLookup.AllExcludedByFilter -> {
                    toast(context.getString(R.string.external_all_excluded_by_filter, app.path))
                    return
                }
                ReleaseLookup.NoneMatchIncludeFilter -> {
                    toast(context.getString(R.string.external_none_match_include_filter, app.path))
                    return
                }
                ReleaseLookup.NoneMatchApkFilter -> {
                    toast(context.getString(R.string.external_none_match_apk_filter, app.path))
                    return
                }
                ReleaseLookup.NoCompatibleApk -> {
                    toast(context.getString(R.string.external_no_apk, app.repo))
                    return
                }
            }
            val asset = selectApkAsset(release.assets, filter = app.apkFilter, releaseTag = release.tag)
            if (asset == null) {
                toast(context.getString(R.string.external_no_apk, app.repo))
                return
            }
            // Known before downloading once the version's row has been shown, else read from the file below.
            _sdkInfoByApkUrl.value[asset.downloadUrl]?.androidTooOldFor()?.let { required ->
                toastAndroidTooOld(required)
                return
            }
            val cacheFileName = releaseCacheFileName(app, release.tag)
            val releaseFile = Cache.getReleaseFile(context, cacheFileName)
            val response = withContext(Dispatchers.IO) {
                // Download to a partial file and promote it on success. Each download starts fresh, then
                // resumes within itself across retries: a leftover from an earlier one could be a whole
                // file (a Range past its end answers 416) or bytes of an asset re-uploaded since under
                // the same tag, and nothing here has a hash to catch that.
                val partial = Cache.getPartialReleaseFile(context, cacheFileName)
                partial.delete()
                val result = apkFileDownloader.download(
                    url = asset.downloadUrl,
                    target = partial,
                    block = onProgress,
                )
                if (result is NetworkResponse.Success) {
                    partial.copyTo(releaseFile, overwrite = true)
                    partial.delete()
                }
                result
            }
            if (response !is NetworkResponse.Success) {
                toast(context.getString(R.string.external_download_failed, app.repo))
                return
            }
            // External APKs aren't pre-registered like F-Droid ones, so read the package name from
            // the downloaded file to drive the installer and detect future updates. Every read of the
            // APK below parses the archive (the signer check verifies the whole file), so it runs off
            // the main thread.
            val packageName = withContext(Dispatchers.IO) {
                context.packageManager
                    .getPackageArchiveInfo(releaseFile.absolutePath, 0)
                    ?.packageName
            }
            if (packageName == null) {
                val required = withContext(Dispatchers.IO) {
                    readApkManifest(releaseFile)?.let(ApkBinaryManifest::usesSdk)?.androidTooOldFor()
                }
                if (required != null) {
                    toastAndroidTooOld(required)
                } else {
                    toast(context.getString(R.string.external_invalid_apk))
                }
                return
            }
            val (realLabel, conflict) = withContext(Dispatchers.IO) {
                // Read the real icon + app name from the APK we just downloaded (releases carry neither).
                val label = cacheIconAndReadLabel(releaseFile.absolutePath, app.key)
                val pm = context.packageManager
                val reason = when {
                    // Different signer: Android can't update across keys. Ask the user to uninstall the
                    // existing copy first, same as the F-Droid catalogue's own dialog.
                    pm.installedWithDifferentSignature(packageName, releaseFile) -> InstallConflictReason.SIGNATURE
                    // Picking an older release from the version list (or a source whose latest briefly
                    // pointed at a lower version code) hits Android's own downgrade guard. Same
                    // uninstall-then-reinstall offer as the signature conflict, just for a different reason.
                    pm.isVersionDowngrade(packageName, releaseFile) -> InstallConflictReason.VERSION_DOWNGRADE
                    else -> null
                }
                label to reason?.let {
                    InstallConflict(
                        isSystemApp = installedState.isSystemApp(packageName),
                        reason = it,
                        packageName = packageName,
                        cacheFileName = cacheFileName,
                    )
                }
            }
            if (conflict != null) {
                // Either conflict leaves the tracked record untouched, so it keeps correctly pointing at
                // whatever's really installed.
                _installConflict.value = conflict
                return
            }
            installManager.install(InstallItem(PackageName(packageName), cacheFileName))
            // Record which APK file this release would install (its identity), so future update checks
            // compare the APK, not the tag — and what the latest release now is. Deliberately installing
            // an older pick from the version list (releaseOverride) isn't a signal that it's now the
            // latest — leave latestTag/latestApkToken/latestApkName/latestApkSize as they were, so
            // hasUpdate still correctly flags that a newer release exists. Installing via the normal
            // Install/Update button (no override) installs exactly the release those fields already
            // point at, so adopting them here is a no-op for that case and just keeps the values in sync.
            //
            // packageName is deliberately NOT written here, even though it is already known: it is what
            // decides whether this source is ever recognised as installed again (see installedVersions),
            // and this download's own manifest read is the only thing that has actually happened so far,
            // not a real install. A source whose latest release temporarily belongs to a different build
            // of the same app under its own package id (confirmed real: brave/brave-browser's releases
            // are not all the same channel, some tagged builds are Beta under com.brave.browser_beta
            // rather than the Stable com.brave.browser) would otherwise have this field overwritten the
            // moment such a release is merely attempted, orphaning whatever was genuinely installed
            // before, permanently, whether or not the install that follows actually succeeds. It is
            // written below alongside installedTag/installedApkToken/installedVersionName instead, once
            // the system install is confirmed to have actually reached the device under this exact id.
            val token = release.apkVersionToken(filter = app.apkFilter)
            repository.upsertApp(
                app.copy(
                    label = realLabel ?: app.label,
                    latestTag = if (releaseOverride == null) release.tag else app.latestTag,
                    latestApkToken = if (releaseOverride == null) token else app.latestApkToken,
                    latestApkName = if (releaseOverride == null) {
                        release.apkFileName(filter = app.apkFilter)
                    } else {
                        app.latestApkName
                    },
                    latestApkSize = if (releaseOverride == null) {
                        release.apkFileSize(filter = app.apkFilter)
                    } else {
                        app.latestApkSize
                    },
                    latestApkUrl = if (releaseOverride == null) {
                        release.apkDownloadUrl(filter = app.apkFilter)
                    } else {
                        app.latestApkUrl
                    },
                ),
            )
            // packageName and installedTag/installedApkToken/installedVersionName are only recorded once
            // the system install actually reaches Installed, not right after merely enqueueing it above
            // (see ExternalInstaller.awaitAndRecordInstall, which is also what the automatic update
            // pass records through, so the two can't write a source's install state differently. In
            // the application's scope, so neither this download ending nor its page closing cuts it short.
            externalInstaller.recordInstallWhenDone(
                key = app.key,
                packageName = packageName,
                tag = release.tag,
                token = token,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            toast(context.getString(R.string.external_download_failed, app.repo))
        }
    }

    /** Reads the APK at [apkPath]: caches its real launcher icon (best-effort) and returns its real
     *  app label (e.g. "GlassKeep"), so the UI isn't stuck with the repo name. Null on failure. */
    private fun cacheIconAndReadLabel(apkPath: String, key: String): String? {
        val pm = context.packageManager
        val appInfo = pm.archiveApplicationInfo(apkPath) ?: return null
        runCatching { appInfo.loadIcon(pm).toBitmap() }.getOrNull()?.let {
            ExternalIconCache.save(context, key, it)
        }
        return runCatching { appInfo.loadLabel(pm).toString() }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
    }

    private fun setBusy(key: String, busy: Boolean) {
        _busy.value = if (busy) _busy.value + key else _busy.value - key
    }

    private suspend inline fun withBusy(key: String, block: () -> Unit) {
        setBusy(key, true)
        try {
            block()
        } finally {
            setBusy(key, false)
        }
    }

    private fun toastAndroidTooOld(requiredSdk: Int) = toast(
        message = context.getString(
            R.string.external_android_too_old_FORMAT,
            sdkLabel(requiredSdk),
            sdkLabel(SdkCheck.sdk),
        ),
        long = true,
    )

    /** Reports [message] the same way the catalogue's own detail screen does. */
    private fun toast(message: String, long: Boolean = false) {
        LanguageReport.log(context, "message shown")
        Toast.makeText(context, message, if (long) Toast.LENGTH_LONG else Toast.LENGTH_SHORT).show()
    }
}

/** State of an in-progress "add external source" action, driving the dialog's loading UI. */
enum class AddSourceState { IDLE, LOADING, SUCCESS }

/** One app the Add dialog offers in a repository publishing several, and whether a source already
 *  follows it (then shown ticked and not offered again). */
data class AppFamilyChoice(val family: ReleaseFamily, val followed: Boolean)

/** Max characters per translation request (keeps the Google endpoint's URL within limits). */
private const val TAG = "ExternalAppsViewModel"

/** "Recently updated" window and cap for external apps joining the discovery row. */
private const val RECENT_WINDOW_DAYS = 30
private const val RECENT_MAX = 20

/** How long a cached README is considered fresh enough to skip a network refetch on re-open. A README
 *  changes on the order of days/weeks, so re-opening the same app's detail screen repeatedly within
 *  this window shows the cached copy as-is instead of hitting the network again for identical content. */
private const val README_FRESHNESS_MS = 15 * 60 * 1000L

/** A resolved link check: the instance itself being null means "still checking"; once present,
 *  [url] is null when the thing genuinely doesn't exist (e.g. no issue tracker), distinguishing that
 *  from not having looked yet — a plain nullable String can't tell those two states apart. */
data class LinkCheckState(val url: String?)
