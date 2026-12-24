package com.looker.droidify.compose.appList

import android.content.Context
import android.os.SystemClock
import android.util.Log
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.looker.droidify.BuildConfig
import com.looker.droidify.R
import com.looker.droidify.compose.deviceApp.DeviceApp
import com.looker.droidify.compose.deviceApp.deviceApps
import com.looker.droidify.compose.deviceApp.matchesSearch
import com.looker.droidify.data.AppRepository
import com.looker.droidify.data.CATALOG_REFRESH_MS
import com.looker.droidify.data.FollowedSource
import com.looker.droidify.data.FollowedSources
import com.looker.droidify.data.InstalledIdentityRepository
import com.looker.droidify.data.InstalledRepository
import com.looker.droidify.data.PendingUpdates
import com.looker.droidify.data.RepoRepository
import com.looker.droidify.data.SuggestedVersion
import com.looker.droidify.data.externalSourceOwns
import com.looker.droidify.data.takesUpdates
import com.looker.droidify.data.model.AppMinimal
import com.looker.droidify.data.model.CatalogCategory
import com.looker.droidify.data.model.MadeForTv
import com.looker.droidify.data.model.PackageName
import com.looker.droidify.data.model.Repo
import com.looker.droidify.data.model.excludingHidden
import com.looker.droidify.datastore.model.HomeTabsStyle
import com.looker.droidify.model.Repository
import com.looker.droidify.datastore.SettingsRepository
import com.looker.droidify.datastore.get
import com.looker.droidify.datastore.model.AutoSync
import com.looker.droidify.datastore.model.SortOrder
import com.looker.droidify.external.ExternalAccount
import com.looker.droidify.external.ExternalApp
import com.looker.droidify.external.ExternalAppRepository
import com.looker.droidify.installer.InstallManager
import com.looker.droidify.installer.model.isInProgress
import com.looker.droidify.network.NetworkMonitor
import com.looker.droidify.sync.SyncProgress
import com.looker.droidify.sync.v2.model.DefaultName
import com.looker.droidify.utility.common.device.isTelevision
import com.looker.droidify.utility.diagnostics.DiagnosticLog
import com.looker.droidify.utility.common.extension.asStateFlow
import com.looker.droidify.utility.common.extension.getPackageInfoCompat
import com.looker.droidify.utility.common.extension.tvLauncherPackages
import com.looker.droidify.utility.common.isIgnoreBatteryEnabled
import com.looker.droidify.work.BatchUpdateProgress
import com.looker.droidify.work.SyncWorker
import com.looker.droidify.work.UpdateAllWorker
import com.looker.droidify.work.UpdateCheckHistory
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectIndexed
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.transform
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.time.Duration

/** One entry in the favourites full page: a catalogue app or an external one, unified so the page can
 *  sort and render either the same way (same shape as HiddenAppsViewModel's own HiddenApp). */
sealed interface FavouriteApp {
    val key: String
    val name: String

    data class Catalogue(val app: AppMinimal) : FavouriteApp {
        override val key get() = app.packageName.name
        override val name get() = app.name
    }

    data class External(val app: ExternalApp) : FavouriteApp {
        override val key get() = app.key
        override val name get() = app.label
    }
}

/** How the favourites full page orders [FavouriteApp] entries. The Discover home's own favourites
 *  carousel follows the same choice (see AppListScreen's sortedFavourites), so picking an order on
 *  the full page is reflected there too instead of the carousel keeping some order of its own. */
enum class FavouritesSortOrder { NAME, FAVOURITED_AT, INSTALLED_AT }

/**
 * What the Updates tab lists: the catalogue rows (narrowed by search and the TV filter, like every other
 * list), the external sources, and [count], how many apps are waiting whatever that narrowing leaves
 * on screen (the tab badge).
 */
data class UpdatesState(
    val catalogue: List<AppMinimal>,
    val external: List<ExternalApp>,
    val count: Int,
    /** The installed version code each listed catalogue app was found behind with. */
    val installedVersionCodes: Map<String, Long> = emptyMap(),
) {
    /**
     * Whether this was worked out before Android installed some of what a batch [installed]: a list
     * still offering an app at a version below the one now installed, or a source at a tag other than
     * the one now installed. It catches up a moment after the batch ends, once the installs have gone
     * through the installed apps, the updates waiting and the rows to show.
     */
    fun isBehind(installed: BatchUpdateProgress.Installed): Boolean =
        installedVersionCodes.any { (packageName, versionCode) ->
            installed.versionCodes[packageName]?.let { versionCode < it } == true
        } || external.any { app -> app.key in installed.tags && app.installedTag != installed.tags[app.key] }
}

/**
 * One entry of [RECOMMENDED_BY_VICTOR]. [externalKey] is tried first: an app tracked as an external
 * (GitHub) source, identified by its [ExternalApp.key] (owner/repo aren't always the developer's own:
 * Magisk is tracked as topjohnwu/Magisk, a standalone source, not part of any account). [packageName]
 * is the fallback, an F-Droid catalogue package, found only if one of the user's enabled repos
 * actually carries it. External wins when both are set and both are present: someone who went to the
 * trouble of adding a direct external source over the catalogue almost always did it to track the
 * project's own releases and get updates faster than a catalogue rebuild (F-Droid, IzzyOnDroid…) can
 * publish them, so that is the one meant to be shown, e.g. Magisk here: on F-Droid and IzzyOnDroid,
 * but tracked directly as topjohnwu/Magisk instead. At least one of the two must be set.
 */
private data class RecommendedEntry(val packageName: String? = null, val externalKey: String? = null)

private fun catalogue(packageName: String) = RecommendedEntry(packageName = packageName)

/** A [RecommendedEntry] for a public GitHub source (see [ExternalApp.key]). */
private fun githubExternal(owner: String, repo: String) = RecommendedEntry(externalKey = "GITHUB/$owner/$repo")

/**
 * The developer's own hand-picked list for the Discover home's "Recommended by Victor-root" row, in
 * the order it's shown. Hardcoded on purpose: this is a personal recommendation list, not something
 * derived from any catalogue data.
 */
private val RECOMMENDED_BY_VICTOR: List<RecommendedEntry> = listOf(
    catalogue("net.thunderbird.android"), // Thunderbird
    catalogue("org.videolan.vlc"), // VLC
    catalogue("helium314.keyboard"), // HeliBoard
    githubExternal("Victor-root", "OpenMessages"),
    catalogue("com.gitlab.mudlej.MjPdfReader"), // mjpdf
    RecommendedEntry(packageName = "com.topjohnwu.magisk", externalKey = "GITHUB/topjohnwu/Magisk"),
    catalogue("org.localsend.localsend_app"), // LocalSend
    catalogue("com.brave.browser"), // Brave
    catalogue("com.cbouvat.android.saracroche"), // Saracroche
    catalogue("de.markusfisch.android.binaryeye"), // Binary Eye
    catalogue("org.breezyweather"), // Breezy Weather
    catalogue("com.aurora.store"), // Aurora Store
    catalogue("org.fossify.phone"), // Fossify Phone
    catalogue("org.fossify.contacts"), // Fossify Contacts
    catalogue("org.fossify.gallery"), // Fossify Gallery
    githubExternal("Victor-root", "AdAway-Community"),
    githubExternal("Victor-root", "VFiles"),
)

private val RECOMMENDED_CATALOGUE_PACKAGES: List<String> =
    RECOMMENDED_BY_VICTOR.mapNotNull { it.packageName }

@HiltViewModel
@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class AppListViewModel @Inject constructor(
    private val appRepository: AppRepository,
    repoRepository: RepoRepository,
    private val installedRepository: InstalledRepository,
    installedIdentityRepository: InstalledIdentityRepository,
    externalAppRepository: ExternalAppRepository,
    private val settingsRepository: SettingsRepository,
    private val batchProgress: BatchUpdateProgress,
    syncProgress: SyncProgress,
    private val installManager: InstallManager,
    private val networkMonitor: NetworkMonitor,
    private val pendingUpdates: PendingUpdates,
    private val updateCheckHistory: UpdateCheckHistory,
    followedSources: FollowedSources,
    @param:ApplicationContext private val context: Context,
) : ViewModel() {

    // Resolved once: the "Made for TV" carousel only queries/show on a television.
    private val isTelevisionDevice = context.isTelevision()

    /**
     * Kept running for as long as this ViewModel lives, rather than only while the home is on screen.
     * The home is what every app page goes back to: stopped five seconds into a page, as asStateFlow
     * does by default, every catalogue list here was queried again on the way back, and an app page
     * opened right after waited behind those queries (measured: 5.5 s to read one app on a SHIELD TV,
     * against 60 to 140 ms otherwise). They still only recompute when what they read changes.
     */
    private fun <T> Flow<T>.asHomeState(initialValue: T): StateFlow<T> =
        asStateFlow(initialValue, started = SharingStarted.Lazily)

    val searchQuery = TextFieldState("")

    /** Debounced so typing doesn't run a fresh query per keystroke, except the very first read
     *  (almost always an empty, untyped query): debouncing that one too meant every screen open,
     *  notably the Updates tab opened from the "updates available" notification, sat on the
     *  empty-tab message for [SEARCH_DEBOUNCE_MS] before the real list could even start loading, on
     *  top of however long the rest of the chain (a Room query, then the combine below it) then
     *  took.
     *
     *  Trimmed: picking a keyboard's suggestion leaves a space after the word, and a search for
     *  "signal " then only matched a name with something after "signal". */
    private val searchQueryStream = snapshotFlow { searchQuery.text.toString().trim() }
        .debounce { if (it.isEmpty()) 0L else SEARCH_DEBOUNCE_MS }

    /** The search every list here is filtered by, exactly as they see it (trimmed and debounced), or
     *  empty while not searching. For the screen to filter the external sources the same way, and to
     *  name what was searched when nothing matched. */
    val activeSearch: StateFlow<String> = searchQueryStream.asHomeState("")

    val categories: StateFlow<List<CatalogCategory>> =
        appRepository.categories.asHomeState(emptyList())

    private val _selectedCategories = MutableStateFlow<Set<DefaultName>>(emptySet())
    val selectedCategories: StateFlow<Set<DefaultName>> = _selectedCategories

    // Keys (a catalogue app's package name, or an external app's ExternalApp.key) the user has
    // favourited: the heart on any app's own detail screen, catalogue or external, writes here.
    private val favouriteKeys: Flow<Set<String>> = settingsRepository.get { favouriteApps }.distinctUntilChanged()

    /** Epoch millis each favourite (catalogue or external, same keys as [favouriteKeys]) was added,
     *  straight from the store [toggleFavourites][com.looker.droidify.datastore.SettingsRepository.toggleFavourites]
     *  writes. Drives [favouriteApps]'s own order below, and, combined with the external half from
     *  ExternalAppsViewModel, the "date favourited" option on the favourites full page. */
    val favouritedAt: StateFlow<Map<String, Long>> =
        settingsRepository.get { favouritedAt }.asHomeState(emptyMap())

    // Apps hidden from every listing on this screen (Available/Installed/Updates, every Discover
    // carousel). See AppMinimal.excludingHidden, applied at each list-producing flow below.
    private val hiddenApps: Flow<Set<String>> = settingsRepository.get { hiddenApps }.distinctUntilChanged()

    // TV-only filter (Android TV only, see AppListScreen's header toggle). Kept across launches, and on
    // by default on a television (see DatastoreModule).
    val tvOnly: StateFlow<Boolean> = settingsRepository.get { tvOnly }.asHomeState(false)

    /** Whether a left/right swipe on the home grid switches tab (user setting, off by default). */
    val homeScreenSwiping = settingsRepository.get { homeScreenSwiping }.asHomeState(false)

    /** How the home tabs show which is which (user setting, see [HomeTabsStyle]). */
    val homeTabsStyle = settingsRepository.get { homeTabsStyle }.asHomeState(HomeTabsStyle.ICONS_AND_TEXT)

    /** The Explore tab's carousels in the order they show: the user's own arrangement, else Omnify's
     *  ([CURATED_CAROUSELS]). Empty until the settings have answered, rather than Omnify's arrangement
     *  flashing by before the user's. A carousel still shows only once it has apps. */
    val exploreCarousels: StateFlow<List<String>> =
        settingsRepository.get { exploreCarousels ?: CURATED_CAROUSELS }.asHomeState(emptyList())

    /** Whether the header shows the diagnostic log button: always in the test build, as chosen in
     *  the debug build, never in the others. */
    val showDiagnosticsButton: StateFlow<Boolean> = settingsRepository
        .get { BuildConfig.DIAGNOSTICS && (!BuildConfig.TRACES || showDiagnosticsButton) }
        .asHomeState(BuildConfig.DIAGNOSTICS)

    // Emits whenever the catalogue (apps/versions) changes — e.g. after a sync — so every list
    // below re-queries automatically instead of waiting for the user to change a filter. Throttled
    // during a sync, see AppRepository.throttledCatalogChanges.
    // Null until the database has answered: a placeholder value would start every list below once for
    // nothing, and a Room query cannot be cancelled, so the real one would wait for that first run.
    private val catalogChanges: Flow<Long> = appRepository.throttledCatalogChanges
        .distinctUntilChanged<Long?>()
        .asHomeState(null)
        .filterNotNull()

    // Throttled trigger for the download-stats table — the stats worker inserts roughly one batch per
    // month, so this mirrors catalogChanges to refresh the "Most downloaded" carousel when stats land
    // without flooding the UI.
    private val statsChanges: StateFlow<Int> = merge(
        appRepository.downloadStatsChanges.take(1),
        appRepository.downloadStatsChanges.drop(1).sample(CATALOG_REFRESH_MS),
    ).distinctUntilChanged().asHomeState(0)

    // A single snapshot of the installed apps (versionCode and signing fingerprint), reactive to
    // install/uninstall, derived from one package-table subscription.
    private val installedInfo: StateFlow<InstalledInfo> = installedRepository
        .getAllStream()
        .map { items ->
            InstalledInfo(
                versions = items.associate { it.packageName to it.versionCode },
                signatures = items.associate { it.packageName to it.signature },
            )
        }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .asHomeState(InstalledInfo())

    /** The [MadeForTv] filter, with the installed apps that have a TV launcher entry: refreshed on every
     *  install and removal, and only looked up on a television. */
    private val madeForTv: StateFlow<MadeForTv> = installedInfo
        .map { it.versions.keys }
        .distinctUntilChanged()
        .map { MadeForTv(if (isTelevisionDevice) context.packageManager.tvLauncherPackages() else emptySet()) }
        .distinctUntilChanged()
        .flowOn(Dispatchers.IO)
        .asHomeState(MadeForTv(emptySet()))

    /** Package names of apps genuinely made for TV — refreshed once per catalogue change, not on every
     *  keystroke/filter change, since [appsState] below intersects it in on every recompute while [tvOnly]
     *  is on. Deliberately stricter than [tvApps]'s own carousel query: that carousel also folds in the
     *  loose [TV_RELEVANT_CATEGORIES] list ("Local Media Player", "Cast", etc.), which is a fine discovery
     *  heuristic when capped to a handful of results, but turned out far too broad ("openbar") once used
     *  uncapped as a strict hide-everything-else filter. Here we only trust the technical signals of
     *  [MadeForTv]. */
    private val tvPackageNames: StateFlow<Set<String>> = combine(catalogChanges, madeForTv, tvOnly) { _, tv, only ->
        tv.takeIf { isTelevisionDevice || only }
    }
        .mapLatest { tv ->
            if (tv == null) return@mapLatest emptySet()
            appRepository.apps(
                // Order is irrelevant here — only used to build a membership set, never shown directly.
                sortOrder = SortOrder.UPDATED,
                madeForTv = tv,
            ).mapTo(mutableSetOf()) { it.packageName.name }
        }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .asHomeState(emptySet())

    /** The catalogue as searched and picked by category, hidden apps left out: what [appsState] shows
     *  before the TV filter, and what the Installed tab lists, which that filter never narrows. */
    private val queriedApps: StateFlow<List<AppMinimal>> = combine(
        searchQueryStream,
        selectedCategories,
    ) { searchQuery, categories -> searchQuery to categories }
        .combine(catalogChanges) { query, _ -> query }
        .combine(hiddenApps) { query, hidden -> query to hidden }
        .mapLatest { (query, hidden) ->
            val (search, categories) = query
            appRepository.apps(
                // The sort picker was removed; the main list always shows the freshest apps first.
                sortOrder = SortOrder.UPDATED,
                searchQuery = search,
                categoriesToInclude = categories.toList(),
            ).excludingHidden(hidden)
        }
        // Off the main thread, and skip re-emitting an identical list (the catalogue flow fires
        // repeatedly during a sync) so the grid doesn't needlessly re-diff and re-animate.
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .asHomeState(emptyList())

    // Applied to the queried list rather than being part of what triggers the query: tvPackageNames
    // only changes after a catalogue change that already re-ran it, notably filling in at cold start.
    val appsState: StateFlow<List<AppMinimal>> = combine(
        queriedApps,
        tvOnly,
        tvPackageNames,
    ) { items, tvOnlyValue, tvNames ->
        if (tvOnlyValue) items.filter { it.packageName.name in tvNames } else items
    }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .asHomeState(emptyList())

    // ---- Tabs: Available / Installed / Updates ----

    private val _selectedTab = MutableStateFlow(AppTab.AVAILABLE)
    val selectedTab: StateFlow<AppTab> = _selectedTab

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    // The source each app's updates come from where the user chose one, and packageName -> the catalogue
    // version we'd install on this device (versionCode + signer fingerprints), from that repo or else the
    // newest across all repos, among the ones its pre-release choice offers and signed with the installed
    // copy's key when any is, re-queried whenever the catalogue, the tracked sources, a choice or what is
    // installed changes.
    private val suggestedVersions: StateFlow<FollowedVersions> = combine(
        catalogChanges,
        externalAppRepository.apps,
        followedSources.stored,
        settingsRepository.get { defaultPrereleases to cataloguePrereleases },
        installedInfo.map { it.signatures }.distinctUntilChanged(),
    ) { _, _, _, _, signatures -> signatures }
        .mapLatest { signatures ->
            val followed = followedSources.current()
            FollowedVersions(followed, appRepository.suggestedVersions(followed, signatures))
        }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .asHomeState(FollowedVersions(emptyMap(), emptyMap()))

    /**
     * Installed packageName -> the real on-device versionName (e.g. "6.5.5-c"), for installed catalogue
     * apps — matched by package name via [InstalledIdentityRepository], the one shared source every
     * catalogue screen reads for its "installed" signal, so every tile/badge fed from here always
     * agrees. Deliberately not signer-verified: a differently-signed build (installed from a different
     * source than this repo) still counts as installed rather than looking uninstalled — see
     * [InstalledIdentityRepository]'s own doc comment for why, and the detail screens' own signer check
     * for where that distinction is actually surfaced (a warning, not an exclusion).
     */
    val installedVersionNames: StateFlow<Map<String, String>> = installedIdentityRepository
        .verifiedInstalled
        .map { verified -> verified.mapValues { (_, item) -> item.version } }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .asHomeState(emptyMap())

    /**
     * Installed packages a tracked external source, not the catalogue, is responsible for, mapped to
     * that source's [ExternalApp.key]. The rule is [externalSourceOwns], and it is that function's own
     * doc comment that explains what settles it.
     *
     * A package name is not an identity: a fork keeps the name of the app it forked, so a fork followed
     * as an external source and the original in the F-Droid catalogue are, to this app, the same
     * package. Two things read this, for that one reason. The Installed tab lists what is on the device,
     * and it built that list from the catalogue alone, so a fork installed from its own source opened
     * the original's page: the wrong version, the wrong changelog, and an update button offering a build
     * that isn't a newer version of what is actually installed (reported for an AdAway fork against
     * F-Droid's own AdAway). And the catalogue stands aside from updating such a package
     * ([com.looker.droidify.data.hasCatalogueUpdate]), since its entry describes a different build, made
     * somewhere else, numbered on its own terms.
     *
     * A copy that matches the catalogue and that no source claims is left alone, even when a source
     * happens to track the same package, since the catalogue entry then genuinely describes what is
     * installed.
     */
    val externallyInstalledPackages: StateFlow<Map<String, String>> = combine(
        externalAppRepository.apps,
        installedInfo,
        installedVersionNames,
        suggestedVersions,
    ) { externalApps, installed, installedNames, suggested ->
        externalApps.mapNotNull { app ->
            val pkg = app.packageName ?: return@mapNotNull null
            if (pkg !in installed.versions) return@mapNotNull null
            // The source the user follows for it, when they chose one, is the page it opens on.
            val owns = app.takesUpdates(suggested.followed[pkg]) {
                // Another build holding the package name (a modified app published under the
                // original's) is not what this source installs.
                !app.isForeignCopy(installed.signatures[pkg]) &&
                    externalSourceOwns(
                        ownsInstalled = app.ownsInstalled(installedNames[pkg]),
                        installedSigner = installed.signatures[pkg],
                        catalogueSigners = suggested.versions[pkg]?.signers.orEmpty(),
                    )
            }
            if (!owns) return@mapNotNull null
            pkg to app.key
        }.toMap()
    }.distinctUntilChanged().flowOn(Dispatchers.Default).asHomeState(emptyMap())

    /**
     * The Installed tab's list, kept precomputed in the background (recomputed only when the catalogue
     * or the installed set changes, NOT when the tab is selected). Switching to the tab then just reads
     * this — no filtering happens on the switch, so it's instant instead of lagging while it filters.
     * Membership comes from the same verified set as [installedVersionNames], so the tab and the tile
     * badges can never disagree.
     */
    val installedApps: StateFlow<List<AppMinimal>> = combine(
        queriedApps,
        installedVersionNames,
    ) { apps, installed ->
        apps.filter { it.packageName.name in installed }
    }.distinctUntilChanged().flowOn(Dispatchers.Default).asHomeState(emptyList())

    /** Whether the Installed tab also lists the device's other apps ([deviceApps]), as Settings asks. */
    val showDeviceApps: StateFlow<Boolean> = settingsRepository.get { showDeviceApps }.asHomeState(false)

    /** Whether [deviceApps] takes in the system's own apps too: the Installed tab's own filter. */
    val showSystemApps: StateFlow<Boolean> = settingsRepository.get { showSystemApps }.asHomeState(false)

    fun setShowSystemApps(show: Boolean) {
        viewModelScope.launch { settingsRepository.setShowSystemApps(show) }
    }

    /** The apps on the device while [showDeviceApps], the system's own only while [showSystemApps]: read
     *  again on every install, update and removal, and only then, their names being slow to read. */
    private val installedDeviceApps: Flow<List<DeviceApp>> = combine(
        settingsRepository.get { showDeviceApps to showSystemApps }.distinctUntilChanged(),
        installedInfo.map { it.versions }.distinctUntilChanged(),
    ) { (show, system), _ ->
        if (!show) return@combine emptyList()
        context.packageManager.deviceApps(context.packageName).filter { system || !it.isSystem }
    }.flowOn(Dispatchers.IO)

    /**
     * The Installed tab's other apps: those of [installedDeviceApps] that Omnify has nothing to do with,
     * no entry in the catalogue and no enabled source following them, narrowed by the search. Not hidden
     * either, like every other app on this screen.
     */
    val deviceApps: StateFlow<List<DeviceApp>> = combine(
        installedDeviceApps,
        catalogChanges,
        externalAppRepository.apps
            .map { apps -> apps.filter { it.enabled }.mapNotNullTo(HashSet()) { it.packageName } }
            .distinctUntilChanged(),
        hiddenApps,
    ) { apps, _, followed, hidden -> apps.filter { it.packageName !in followed && it.packageName !in hidden } }
        .mapLatest { apps ->
            val inCatalogue = apps.map { it.packageName }
                .chunked(MAX_QUERY_PACKAGES)
                .flatMapTo(HashSet()) { appRepository.repoIdsOffering(it).keys }
            apps.filter { it.packageName !in inCatalogue }
        }
        .combine(searchQueryStream) { apps, search -> apps.filter { it.matchesSearch(search) } }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .asHomeState(emptyList())

    /**
     * Everything the Updates tab shows, or null while it is not known yet.
     *
     * What counts as an update is not decided here: [PendingUpdates] answers it, for this tab and for the
     * "updates available" notification alike, so the two can only differ by when each last looked. This
     * only reads the catalogue rows of those packages, narrowed by search but never by the TV filter: an
     * update is one whatever the app was made for. It used to filter [appsState] through four flows that
     * each began on an empty placeholder, so the tab spent the first seconds of a cold start showing an
     * empty list that looked exactly like "everything is up to date", just after a notification had named
     * real updates.
     *
     * Null really means "not known yet" (see [catalogEmpty] for why that is a state of its own): the
     * first value only arrives once [PendingUpdates.stream] and the read of those rows have both
     * produced an answer.
     */
    val updates: StateFlow<UpdatesState?> = combine(
        pendingUpdates.stream,
        searchQueryStream,
    ) { pending, search -> pending to search }
        .mapLatest { (pending, search) ->
            // An empty package list matches nothing, but there is no point asking the database.
            val rows = if (pending.cataloguePackages.isEmpty()) {
                emptyList()
            } else {
                appRepository.apps(
                    sortOrder = SortOrder.UPDATED,
                    searchQuery = search,
                    packageNames = pending.cataloguePackages.toList(),
                )
            }
            UpdatesState(
                catalogue = rows,
                external = pending.external,
                count = pending.count,
                installedVersionCodes = pending.catalogue,
            )
        }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .asHomeState(null)

    /** The Updates tab's catalogue list — installed apps with an available update. Precomputed like
     *  [installedApps], so switching to the tab is a cheap selection. */
    val updatableApps: StateFlow<List<AppMinimal>> = updates
        .map { it?.catalogue.orEmpty() }
        .distinctUntilChanged()
        .asHomeState(emptyList())

    /** The Updates tab's external sources, from the same answer as [updatableApps]. */
    val externalUpdates: StateFlow<List<ExternalApp>> = updates
        .map { it?.external.orEmpty() }
        .distinctUntilChanged()
        .asHomeState(emptyList())

    /** False until [updates] has a real answer; see there. */
    val updatesLoaded: StateFlow<Boolean> = updates
        .map { it != null }
        .distinctUntilChanged()
        .asHomeState(false)

    /**
     * Apps shown for the current tab. Search / sort / category / favourites filters are already applied
     * by [appsState]; this only picks the precomputed list for the selected tab, so a tab switch is a
     * cheap selection rather than a fresh filter pass. The TV home's; the phone's pages each read their
     * own tab's list.
     */
    val displayedApps: StateFlow<List<AppMinimal>> = combine(
        _selectedTab,
        appsState,
        installedApps,
        updatableApps,
    ) { tab, available, installed, updatable ->
        when (tab) {
            AppTab.AVAILABLE -> available
            AppTab.INSTALLED -> installed
            AppTab.UPDATES -> updatable
            // The External tab renders its own (non-F-Droid) list, so the catalogue list is empty.
            AppTab.EXTERNAL -> emptyList()
        }
    }.distinctUntilChanged().flowOn(Dispatchers.Default).asHomeState(emptyList())

    /** Number of apps with an available, installable update, catalogue and external sources together
     *  (shown on the Updates tab), the same count the notification gives. */
    val updatesCount: StateFlow<Int> = updates
        .map { it?.count ?: 0 }
        .distinctUntilChanged()
        .asHomeState(0)

    // A curated carousel ("New apps" / "Recently updated" / "Most downloaded") opened as its own full
    // page via its "see all" arrow, or a category by its defaultName, opened through the "see all" at
    // the end of its inline list (see [expandedSections]); null = the Discover home.
    private val _openedSection = MutableStateFlow<String?>(null)
    val openedSection: StateFlow<String?> = _openedSection

    /** Opens a curated carousel, or a category, as its own full page. */
    fun openSection(key: String) {
        _openedSection.value = key
    }

    /** Returns from a carousel's "see all" page to the Discover home. */
    fun closeSection() {
        _openedSection.value = null
    }

    fun toggleTvOnly() {
        viewModelScope.launch { settingsRepository.setTvOnly(!tvOnly.value) }
    }

    // How the favourites full page is sorted right now. Session-only and scoped to
    // that one page: it never touches favouriteApps' own order, so leaving the page resets nothing and
    // affects nothing else.
    private val _favouritesSortOrder = MutableStateFlow(FavouritesSortOrder.FAVOURITED_AT)
    val favouritesSortOrder: StateFlow<FavouritesSortOrder> = _favouritesSortOrder

    fun setFavouritesSortOrder(order: FavouritesSortOrder) {
        _favouritesSortOrder.value = order
    }

    /** True while any sync runs (first launch, manual, repo-enable, periodic) — drives the bar. */
    val isSyncing: StateFlow<Boolean> = SyncWorker.isSyncing(context).asHomeState(false)

    /** How far a synchronisation has come, repositories and external sources together (SyncProgress). */
    val syncFraction: StateFlow<Float?> = syncProgress.fraction

    /** True while the sync the user is waiting on is running or still to run (see
     *  [SyncWorker.isSyncScheduled]): tells a catalogue that is still on its way apart from one that
     *  has nothing coming. */
    val isSyncScheduled: StateFlow<Boolean> = SyncWorker.isSyncScheduled(context).asHomeState(false)

    /**
     * True while the device has no connection that reaches the internet, so a screen with nothing on
     * it can say why instead of looking broken.
     *
     * Watched from the moment this view model exists rather than only while something is on screen:
     * [resumeFirstSyncWhenBackOnline] below has to hear the connection come back while the app is in
     * the background, which is exactly where the user is when they go and turn Wi-Fi on.
     */
    val isOffline: StateFlow<Boolean> = networkMonitor.online
        .map { !it }
        .asStateFlow(false, started = SharingStarted.Eagerly)

    init {
        resumeFirstSyncWhenBackOnline()
    }

    /**
     * Starts the catalogue's first sync the moment the connection comes back.
     *
     * Launching with no network leaves that sync waiting on WorkManager, which on a device that has
     * just joined a Wi-Fi can take minutes to notice, and minutes longer again if the attempt that ran
     * without a connection is serving out its retry delay. The user meanwhile is looking at an app that
     * appears to be doing nothing at all.
     *
     * Only on a real change (never the first reading, which is the connection the app started with),
     * only while the catalogue is still empty, and only when nothing is syncing already: a sync in
     * flight is filling that catalogue and must not be replaced by this one.
     */
    private fun resumeFirstSyncWhenBackOnline() {
        viewModelScope.launch {
            isOffline.collectIndexed { index, offline ->
                if (index == 0 || offline) return@collectIndexed
                if (appRepository.appCount() > 0) return@collectIndexed
                if (SyncWorker.isSyncing(context).first()) return@collectIndexed
                SyncWorker.restartUserSync(context)
            }
        }
    }

    /** When updates were last checked for, for the Updates tab once there is nothing to update. */
    val lastUpdateCheck: StateFlow<Long?> = updateCheckHistory.lastCheck.asHomeState(null)

    /** How often updates are checked for in the background, or null when that is switched off. */
    val updateCheckInterval: StateFlow<Duration?> =
        settingsRepository.get { syncInterval.takeIf { autoSync != AutoSync.NEVER } }.asHomeState(null)

    private val _backgroundChecksStalled = MutableStateFlow(false)

    /** Whether to say that background checks seem to have stopped, which a TV has nothing to do about:
     *  it has no such setting. Read by [refreshBackgroundChecks], as time alone can make it true. */
    val backgroundChecksStalled: StateFlow<Boolean> = _backgroundChecksStalled

    private val _backgroundActivityMissing = MutableStateFlow(false)

    /** Whether to say that background activity isn't allowed. Read by [refreshBackgroundChecks], as it
     *  is changed outside the app. */
    val backgroundActivityMissing: StateFlow<Boolean> = _backgroundActivityMissing

    fun refreshBackgroundChecks() {
        viewModelScope.launch {
            val settings = settingsRepository.getInitial()
            val checksInBackground = !isTelevisionDevice && settings.autoSync != AutoSync.NEVER
            _backgroundActivityMissing.value = checksInBackground &&
                updateCheckHistory.isActivityWarningDue(context.isIgnoreBatteryEnabled())
            _backgroundChecksStalled.value = checksInBackground &&
                updateCheckHistory.isBackgroundStalled(settings.syncInterval)
        }
    }

    fun dismissBackgroundChecksWarning() {
        updateCheckHistory.dismissBackgroundWarning()
        _backgroundChecksStalled.value = false
    }

    fun dismissBackgroundActivityWarning() {
        updateCheckHistory.dismissActivityWarning()
        _backgroundActivityMissing.value = false
    }

    /**
     * True while a batch "update all" runs, which locks the button and shows its progress, and still
     * for the moment the Updates tab takes to catch up with its last installs: until then the list still
     * offers the app last installed, and the button, back to "Update all (1)", offered it again. And
     * while Omnify installs itself, which the batch hands over last and doesn't wait for.
     */
    val isUpdatingAll: StateFlow<Boolean> = combine(
        UpdateAllWorker.isUpdating(context),
        updates,
        batchProgress.installed,
        installManager.state.map { states -> states[PackageName(context.packageName)]?.isInProgress == true },
    ) { running, updates, installed, updatingItself ->
        running || updates?.isBehind(installed) == true || updatingItself
    }
        .distinctUntilChanged()
        .asHomeState(false)

    /** The packages a running "update all" batch is updating right now (empty when idle), so the
     *  Updates tab shows a live spinner on those apps and moves on in real time. */
    val updatingPackages: StateFlow<Set<String>> = UpdateAllWorker.currentPackages(context).asHomeState(emptySet())

    /**
     * The same batch, with its byte counts and its place in the run, so the tile being updated can
     * show how far along it actually is and the "update all" button how far the whole batch has come.
     * Distinct from [updatingPackages], which comes from WorkManager and so survives the app's process
     * being restarted: this one is in memory (see [BatchUpdateProgress]) and is simply null in that
     * case, which leaves the tile on its plain spinner rather than showing nothing.
     *
     * Each download reports several times a second and several run at once, so what is shown takes the
     * latest every [BATCH_SHOWN_EVERY_MS] rather than all of it.
     */
    val batchUpdate: StateFlow<BatchUpdateProgress.State?> = batchProgress.state
        .transform { state ->
            emit(state)
            delay(BATCH_SHOWN_EVERY_MS)
        }
        .asHomeState(batchProgress.state.value)

    /**
     * Catalogue packages handed to the installer and not installed yet, from a batch or from their own
     * page, so a tile shows its app being installed rather than a list slow to drop it.
     */
    val installingPackages: StateFlow<Set<String>> = installManager.state
        .map { states -> states.filterValues { it.isInProgress }.keys.mapTo(HashSet()) { it.name } }
        .distinctUntilChanged()
        .asHomeState(emptySet())

    /**
     * Downloads and installs every app currently listed on the Updates tab. The catalogue half is
     * [updatableApps], already filtered to installable updates; [externalKeys] is the external half,
     * which the screen resolves (it owns that list) and hands in so the button covers the whole list
     * it sits above rather than only the part this view model happens to hold. The worker resolves and
     * installs each in turn, skipping any that can't update in place (a different signer). No-op when
     * nothing is pending or a batch is already running.
     */
    fun updateAll(externalKeys: List<String>) {
        if (isUpdatingAll.value) return
        val packages = updatableApps.value.map { it.packageName.name }
        // The last batch's figures stay until a new one starts (see BatchUpdateProgress.state): gone
        // now, or the button showed them for the moment before this one does.
        batchProgress.reset()
        UpdateAllWorker.updateAll(context, packages, externalKeys)
    }

    /**
     * Stops a running batch update: the downloads, and the installs already handed to the queue.
     *
     * Both halves matter. Cancelling the worker alone leaves whatever it already queued still going,
     * and an install waiting on a system confirmation the user never answered (they left the prompt,
     * so Android reports nothing back) holds every install behind it until the queue's own ten-minute
     * safety timeout. That is a batch that looks frozen with nothing on screen able to end it, which
     * is exactly what this offers a way out of.
     */
    fun cancelUpdateAll() {
        UpdateAllWorker.cancel(context, batchProgress)
        installManager.cancelAll()
    }

    /** Every catalogue app the user has favourited (the heart on its own detail screen), feeding both
     *  the favourites full page and, after AppListScreen re-sorts it by [FavouritesSortOrder], the
     *  Discover home's own favourites carousel. Unlike a curated discovery row this is a list the user
     *  built on purpose, so it isn't capped to [DISCOVER_ROW_COUNT]: nothing they favourited should
     *  hide behind a "see all" tap. Empty until a favourite exists, which is also what keeps the
     *  carousel itself off the Discover home until then (see AppListScreen). This flow's own
     *  most-recently-favourited-first order is only ever the tie-break base for that re-sort now (e.g.
     *  two favourites added the very same millisecond), not what either place actually displays. */
    val favouriteApps: StateFlow<List<AppMinimal>> = catalogChanges.combine(hiddenApps) { _, hidden -> hidden }
        .combine(favouriteKeys) { hidden, favourites -> hidden to favourites }
        .combine(favouritedAt) { (hidden, favourites), timestamps -> Triple(hidden, favourites, timestamps) }
        .mapLatest { (hidden, favourites, timestamps) ->
            if (favourites.isEmpty()) {
                emptyList()
            } else {
                // NAME is just a stable base order for apps with no recorded timestamp (favourited
                // before this was tracked, or two favourited the same millisecond) to tie-break on,
                // rather than the arbitrary order the catalogue query happens to return.
                favourites.chunked(MAX_QUERY_PACKAGES)
                    .flatMap { appRepository.apps(sortOrder = SortOrder.NAME, packageNames = it) }
                    .excludingHidden(hidden)
                    .sortedByDescending { timestamps[it.packageName.name] ?: 0L }
            }
        }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .asHomeState(emptyList())

    /** Catalogue favourites' on-device install date (epoch millis), read live from PackageManager:
     *  purely an ordering signal for the favourites full page's "date installed" sort. A favourite
     *  that was never installed simply has no entry here rather than a fabricated date. */
    val favouriteInstallDates: StateFlow<Map<String, Long>> = favouriteApps
        .map { apps ->
            apps.mapNotNull { app ->
                val pkg = app.packageName.name
                val installedAt = context.packageManager.getPackageInfoCompat(pkg, 0)?.firstInstallTime
                installedAt?.let { pkg to it }
            }.toMap()
        }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .asHomeState(emptyMap())

    /**
     * Whether the catalogue holds no app at all, or null while the database has yet to answer.
     *
     * A list that has not been read yet and one that is genuinely empty look identical (both empty),
     * so a screen that says something about being empty said it for the second or two every launch
     * spends reading the catalogue: a full catalogue opened with the network off flashed "no
     * connection" before the apps appeared. Nothing is claimed while this is null.
     */
    val catalogEmpty: StateFlow<Boolean?> = appRepository.catalogSize
        .map { it == 0 }
        .distinctUntilChanged()
        .asHomeState(null)

    /**
     * True while no repository is switched on at all. With the catalogue empty on top of that, there is
     * nothing to wait for: no synchronisation is running or about to, so a screen waiting on one would
     * wait for ever. False until the settings have answered, so nothing is claimed in the meantime.
     */
    val noRepositoryEnabled: StateFlow<Boolean> = settingsRepository.get { enabledRepoIds }
        .map { it.isEmpty() }
        .distinctUntilChanged()
        .asHomeState(false)

    /** "What's new" carousel on the Discover home — the most recently added apps. */
    val newApps: StateFlow<List<AppMinimal>> = catalogChanges.combine(hiddenApps) { _, hidden -> hidden }
        .mapLatest { hidden ->
            appRepository.latestApps(SortOrder.ADDED, DISCOVER_ROW_COUNT + hidden.size)
                .excludingHidden(hidden)
                .take(DISCOVER_ROW_COUNT)
        }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .asHomeState(emptyList())

    /** The first apps of each category the user made a carousel of on the Explore tab, by its default
     *  name, the user's own repositories' first like a category expanded in place. */
    val categoryCarousels: StateFlow<Map<String, List<AppMinimal>>> =
        combine(catalogChanges, exploreCarousels, hiddenApps) { _, keys, hidden ->
            keys.filterNot { it in CURATED_CAROUSELS } to hidden
        }
            .mapLatest { (keys, hidden) ->
                keys.associateWith { category ->
                    appRepository.apps(
                        sortOrder = SortOrder.UPDATED,
                        categoriesToInclude = listOf(category),
                        ownReposFirst = true,
                    ).excludingHidden(hidden).take(DISCOVER_ROW_COUNT)
                }
            }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)
            .asHomeState(emptyMap())

    /** "Recently updated" carousel on the Discover home. Restricted to apps that have actually been
     *  updated since they were added, so it isn't a duplicate of the "New apps" carousel (a brand-new
     *  app has lastUpdated == added and would otherwise head both lists identically). */
    val recentlyUpdatedApps: StateFlow<List<AppMinimal>> = catalogChanges.combine(hiddenApps) { _, hidden -> hidden }
        .mapLatest { hidden ->
            appRepository.latestApps(SortOrder.UPDATED, DISCOVER_ROW_COUNT + hidden.size, updatedOnly = true)
                .excludingHidden(hidden)
                .take(DISCOVER_ROW_COUNT)
        }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .asHomeState(emptyList())

    /** "Most downloaded" carousel on the Discover home (F-Droid v2's third curated row). Re-queries
     *  when either the catalogue or the download-stats table changes; empty until the stats worker has
     *  fetched data, so the carousel stays hidden until then. */
    val mostDownloadedApps: StateFlow<List<AppMinimal>> =
        combine(catalogChanges, statsChanges, hiddenApps) { _, _, hidden -> hidden }
            .mapLatest { hidden -> appRepository.mostDownloadedApps(DISCOVER_ROW_COUNT).excludingHidden(hidden) }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)
            .asHomeState(emptyList())

    /** "Shizuku" carousel on the Discover home — apps that declare the Shizuku permission, i.e. apps
     *  that can use Shizuku for elevated actions without root. Empty (row hidden) when none are found. */
    val shizukuApps: StateFlow<List<AppMinimal>> = catalogChanges.combine(hiddenApps) { _, hidden -> hidden }
        .mapLatest { hidden ->
            val apps = appRepository.apps(
                sortOrder = SortOrder.UPDATED,
                permissionsToInclude = listOf(SHIZUKU_PERMISSION),
            )
            shizukuFirst(apps).excludingHidden(hidden).take(DISCOVER_ROW_COUNT)
        }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .asHomeState(emptyList())

    /** "Root" carousel on the Discover home — apps that need or use root (the superuser permission or
     *  strong root phrasing in their text; see AppDao.rootApps). Empty (row hidden) when none found. */
    val rootApps: StateFlow<List<AppMinimal>> = catalogChanges.combine(hiddenApps) { _, hidden -> hidden }
        .mapLatest { hidden -> appRepository.rootApps(DISCOVER_ROW_COUNT).excludingHidden(hidden) }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .asHomeState(emptyList())

    /**
     * "Recommended by Victor-root": a plain vertical list (not a carousel) on the Discover home, of
     * apps the developer personally recommends. A fixed, hand-picked list rather than one built from
     * catalogue filters, mixing regular F-Droid catalogue apps with a few tracked external (GitHub)
     * sources: three of the developer's own apps under his "Victor-root" account (see
     * MainComposeActivity's victorAccount and ExternalAccount.OMNIFY_KEY), plus Magisk, which some
     * users get from a catalogue repo (it's on F-Droid and IzzyOnDroid) and others, like this app,
     * track directly as its own external source (topjohnwu/Magisk) instead (see [RecommendedEntry]).
     *
     * The whole list is an opt-in: it is empty until the user switches on the Victor-root account in
     * the repositories screen (it ships disabled, see MainComposeActivity's victorAccount), and goes
     * away again when they switch it off. Past that, a catalogue entry disappears on its own once its repo is
     * disabled (a disabled repo's rows are deleted, see AppRepository.appsByPackageNames /
     * AppDao.deleteByRepoId), and an external entry once its source is disabled, like every other
     * repository/source in Omnify.
     */
    val recommendedByVictorApps: StateFlow<List<FavouriteApp>> =
        combine(
            catalogChanges,
            hiddenApps,
            externalAppRepository.apps,
            externalAppRepository.accounts,
        ) { _, hidden, externalApps, accounts ->
            Triple(
                hidden,
                externalApps,
                accounts.any { it.key == ExternalAccount.OMNIFY_KEY && it.enabled },
            )
        }
            .mapLatest { (hidden, externalApps, accountEnabled) ->
                if (!accountEnabled) return@mapLatest emptyList()
                val catalogueApps = appRepository.appsByPackageNames(RECOMMENDED_CATALOGUE_PACKAGES)
                    .excludingHidden(hidden)
                    .associateBy { it.packageName.name }
                val externalByKey = externalApps.filter { it.enabled }.associateBy { it.key }
                RECOMMENDED_BY_VICTOR.mapNotNull { entry ->
                    entry.externalKey?.let(externalByKey::get)?.let(FavouriteApp::External)
                        ?: entry.packageName?.let(catalogueApps::get)?.let(FavouriteApp::Catalogue)
                }
            }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)
            .asHomeState(emptyList())

    /** Puts the Shizuku app itself at the head of its own "Works with Shizuku" list, so the section
     *  reads coherently. Shizuku defines the permission rather than requesting it, so it may not match
     *  the filter — fetch it by package when it's missing, then prepend (deduping if already present). */
    private suspend fun shizukuFirst(apps: List<AppMinimal>): List<AppMinimal> {
        val shizuku = apps.firstOrNull { it.packageName.name == SHIZUKU_PACKAGE }
            ?: appRepository.appsByPackageNames(listOf(SHIZUKU_PACKAGE)).firstOrNull()
            ?: return apps
        return listOf(shizuku) + apps.filter { it.packageName.name != SHIZUKU_PACKAGE }
    }

    /** The enabled repositories the user added, rather than one Omnify ships. Read from the repository
     *  table as it changes, so a repository just added takes its own name and logo once synced rather than
     *  keeping its address. */
    private val ownRepos: StateFlow<List<Repo>> = repoRepository.repos
        .map { repos -> repos.filter { it.enabled && it.address.trimEnd('/') !in Repository.defaultAddresses } }
        .distinctUntilChanged()
        .asHomeState(emptyList())

    /** "Made for TV" carousel — apps made for TV by [MadeForTv]'s signals, OR tagged with a genuinely
     *  TV-relevant category (see [TV_RELEVANT_CATEGORIES]). The manifest feature alone is nearly unused
     *  across the whole F-Droid catalogue (checked against the live index: 3 packages total, main +
     *  archive + IzzyOnDroid combined) — most apps that work great on TV (VLC,
     *  Kodi, Jellyfin, mpv, …) simply never declare it, since F-Droid doesn't require Play Store TV
     *  compliance. The category union surfaces those real, already-catalogued apps instead of leaving the
     *  carousel almost empty. Shown only on the TV build (the caller gates the UI too), so couch users
     *  get a row of apps that actually work with a remote. The query is skipped entirely off TV to spare
     *  the work. This is the whole list, capped like the "see all" page ([SECTION_PAGE_LIMIT]); the
     *  carousel shows the first few of it ([tvApps]), and the TV-only grid all of it. */
    val allTvApps: StateFlow<List<AppMinimal>> = combine(
        catalogChanges,
        hiddenApps,
        ownRepos,
        madeForTv,
    ) { _, hidden, own, tv -> Triple(hidden, own, tv) }
        .mapLatest { (hidden, own, tv) ->
            if (!isTelevisionDevice) {
                emptyList()
            } else {
                // The user's own repositories' TV apps first: ordered by update date among the whole
                // catalogue's, one not updated lately sank out of sight.
                val fromOwnRepos = own.flatMap { repo ->
                    appRepository.apps(
                        sortOrder = SortOrder.UPDATED,
                        repoId = repo.id,
                        madeForTv = tv,
                    )
                }
                if (BuildConfig.TRACES) {
                    Log.d(TAG, "TV apps of own repositories: ${fromOwnRepos.map { it.packageName.name }}")
                }
                val catalogue = appRepository.apps(
                    sortOrder = SortOrder.UPDATED,
                    madeForTv = tv,
                    categoriesToInclude = TV_RELEVANT_CATEGORIES,
                    madeForTvOrCategories = true,
                )
                (fromOwnRepos + catalogue).distinctBy { it.packageName }
                    .excludingHidden(hidden).withoutPhoneVersionsOfTvApps().take(SECTION_PAGE_LIMIT)
            }
        }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .asHomeState(emptyList())

    /**
     * Each of [ownRepos] with its apps, newest first: a carousel of its own on TV, whose Explore has no
     * categories to reach them through, and the head of the phone's categories. A private repository's
     * apps otherwise only ever showed by chance among the whole catalogue's newest, or filed under
     * whatever categories it declares, the repository itself appearing nowhere. With the TV filter on,
     * only its apps made for TV, like everywhere else.
     */
    val ownRepositoryApps: StateFlow<List<RepoApps>> =
        combine(catalogChanges, hiddenApps, ownRepos, tvOnly, tvPackageNames) { _, hidden, own, only, tvNames ->
            OwnReposInput(hidden, own, tvNames.takeIf { only })
        }
        .mapLatest { (hidden, own, tvNames) ->
            own.mapNotNull { repo ->
                appRepository.apps(sortOrder = SortOrder.UPDATED, repoId = repo.id)
                    .excludingHidden(hidden)
                    .filter { tvNames == null || it.packageName.name in tvNames }
                    .takeIf { it.isNotEmpty() }
                    ?.let { RepoApps(repo, it.take(SECTION_PAGE_LIMIT)) }
            }
        }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .asHomeState(emptyList())

    /** The category rows of the last complete [tvAppRows] build, shown during the next one. */
    @Volatile
    private var tvCategoryRows: List<AppRow> = emptyList()

    /** The rows of the last build kept on disk, shown at once on the next cold start ([tvAppRows]). */
    private val tvRowsSnapshot = TvRowsSnapshot(context)

    /** Set once the rows of the last build are on screen: the rebuild behind them then waits a moment
     *  ([TV_REBUILD_DELAY_MS]) so the icons of those rows are not left behind its queries. */
    @Volatile
    private var tvSnapshotShown = false

    /**
     * The TV-only home, in rows like the full catalogue's rather than one grid of everything: favourites,
     * each repository the user added ([ownRepositoryApps], all its apps), the newest and the recently updated, then a row per category, the
     * most populated first. A category with fewer than [MIN_CATEGORY_ROW] apps for TV goes into a last
     * "Other" row instead of a row of its own. Apps made for TV are, as for [allTvApps], those of
     * [MadeForTv], plus every app of a category that is about TV in itself
     * ([TV_RELEVANT_CATEGORIES]).
     *
     * Null until first built. The leading rows come first, the category ones (a query each) after them:
     * waiting for all of it showed the old grid in their place at every start, and the inputs arriving
     * one by one restarted the whole build each time. While a rebuild runs, the category rows already
     * built stay in place rather than vanishing until it ends. A start begins with the rows of the last
     * build, read from disk ([TvRowsSnapshot]), so a slow television shows them instead of its loader.
     */
    val tvAppRows: StateFlow<List<AppRow>?> =
        combine(
            allTvApps,
            favouriteApps,
            ownRepositoryApps,
            categories,
            hiddenApps,
        ) { tv, favourites, own, cats, hidden -> TvRowsInput(tv, favourites, own, cats, hidden) }
            .combine(madeForTv) { input, tv -> input to tv }
            .transformLatest { (input, tv) ->
                if (!isTelevisionDevice) {
                    emit(emptyList())
                    return@transformLatest
                }
                if (tvSnapshotShown) {
                    delay(TV_REBUILD_DELAY_MS)
                    tvSnapshotShown = false
                }
                val startedAt = if (BuildConfig.DIAGNOSTICS) SystemClock.elapsedRealtime() else 0L
                val tvPackages = input.tvApps.mapTo(HashSet()) { it.packageName }
                val tvOnlyQuery: suspend (SortOrder, Boolean) -> List<AppMinimal> = { order, updatedOnly ->
                    appRepository.apps(
                        sortOrder = order,
                        madeForTv = tv,
                        categoriesToInclude = TV_RELEVANT_CATEGORIES,
                        madeForTvOrCategories = true,
                        updatedOnly = updatedOnly,
                    ).excludingHidden(input.hidden).withoutPhoneVersionsOfTvApps().take(DISCOVER_ROW_COUNT)
                }
                val leading = buildList {
                    input.favourites.filter { it.packageName in tvPackages }.takeIf { it.isNotEmpty() }
                        ?.let { add(AppRow(context.getString(R.string.favourites), it)) }
                    input.ownRepositories.forEach { add(AppRow(it.repo.name, it.apps)) }
                    add(AppRow(context.getString(R.string.discover_new_apps), tvOnlyQuery(SortOrder.ADDED, false)))
                    add(
                        AppRow(
                            context.getString(R.string.discover_recently_updated),
                            tvOnlyQuery(SortOrder.UPDATED, true),
                        ),
                    )
                }.filter { it.apps.isNotEmpty() }
                emit(leading + tvCategoryRows)
                if (BuildConfig.DIAGNOSTICS) {
                    DiagnosticLog.log("TV rows: leading ones built in ${SystemClock.elapsedRealtime() - startedAt} ms")
                }
                // Three reads for every category rather than a query each: 123 categories took 24.6 s on a
                // SHIELD TV, slowing down whatever ran beside them. A category about TV in itself lists all
                // its apps; any other, only those made for TV.
                val candidates = appRepository.apps(
                    sortOrder = SortOrder.UPDATED,
                    madeForTv = tv,
                    categoriesToInclude = TV_RELEVANT_CATEGORIES,
                    madeForTvOrCategories = true,
                ).excludingHidden(input.hidden).withoutPhoneVersionsOfTvApps()
                val madeForTvNames = appRepository.apps(sortOrder = SortOrder.UPDATED, madeForTv = tv)
                    .mapTo(HashSet()) { it.packageName.name }
                val categoriesOf = appRepository.packageCategories()
                val categoryRows = input.categories.map { category ->
                    val tvCategory = category.defaultName in TV_RELEVANT_CATEGORIES
                    category.name to candidates.filter { app ->
                        category.defaultName in categoriesOf[app.packageName.name].orEmpty() &&
                            (tvCategory || app.packageName.name in madeForTvNames)
                    }
                }.filter { it.second.isNotEmpty() }
                val (full, small) = categoryRows.partition { it.second.size >= MIN_CATEGORY_ROW }
                tvCategoryRows = buildList {
                    full.sortedByDescending { it.second.size }.forEach { (name, apps) -> add(AppRow(name, apps)) }
                    small.flatMap { it.second }.distinctBy { it.packageName }.takeIf { it.isNotEmpty() }
                        ?.let { add(AppRow(context.getString(R.string.other), it)) }
                }
                val built = leading + tvCategoryRows
                emit(built)
                viewModelScope.launch { tvRowsSnapshot.save(built, tvCategoryRows) }
                if (BuildConfig.DIAGNOSTICS) {
                    DiagnosticLog.log(
                        "TV rows: ${input.categories.size} categories built in " +
                            "${SystemClock.elapsedRealtime() - startedAt} ms",
                    )
                }
            }
            .distinctUntilChanged()
            .onStart {
                if (!isTelevisionDevice) return@onStart
                tvRowsSnapshot.load()?.let { snapshot ->
                    tvCategoryRows = snapshot.categoryRows
                    tvSnapshotShown = true
                    emit(snapshot.rows)
                }
            }
            .flowOn(Dispatchers.Default)
            .asHomeState(null)


    /** The first [DISCOVER_ROW_COUNT] of [allTvApps]: the carousel's row. */
    val tvApps: StateFlow<List<AppMinimal>> = allTvApps
        .map { it.take(DISCOVER_ROW_COUNT) }
        .distinctUntilChanged()
        .asHomeState(emptyList())

    /** Full app list for the carousel page the user opened via "see all" (empty when none is open).
     *  Unlike the carousels above, this isn't capped to a row — it's the whole section. */
    val openedSectionApps: StateFlow<List<AppMinimal>> =
        combine(
            catalogChanges,
            statsChanges,
            _openedSection,
            hiddenApps,
            madeForTv,
        ) { _, _, section, hidden, tv -> Triple(section, hidden, tv) }
            .mapLatest { (section, hidden, tv) ->
                when (section) {
                    SECTION_WHATS_NEW ->
                        appRepository.latestApps(SortOrder.ADDED, SECTION_PAGE_LIMIT + hidden.size)
                            .excludingHidden(hidden)
                            .take(SECTION_PAGE_LIMIT)
                    SECTION_RECENTLY_UPDATED ->
                        appRepository.latestApps(SortOrder.UPDATED, SECTION_PAGE_LIMIT + hidden.size, updatedOnly = true)
                            .excludingHidden(hidden)
                            .take(SECTION_PAGE_LIMIT)
                    SECTION_MOST_DOWNLOADED ->
                        appRepository.mostDownloadedApps(SECTION_PAGE_LIMIT).excludingHidden(hidden)
                    SECTION_TV -> appRepository.apps(
                        sortOrder = SortOrder.UPDATED,
                        madeForTv = tv,
                        categoriesToInclude = TV_RELEVANT_CATEGORIES,
                        madeForTvOrCategories = true,
                    ).excludingHidden(hidden).withoutPhoneVersionsOfTvApps().take(SECTION_PAGE_LIMIT)
                    SECTION_SHIZUKU -> shizukuFirst(
                        appRepository.apps(
                            sortOrder = SortOrder.UPDATED,
                            permissionsToInclude = listOf(SHIZUKU_PERMISSION),
                        ),
                    ).excludingHidden(hidden).take(SECTION_PAGE_LIMIT)
                    SECTION_ROOT -> appRepository.rootApps(SECTION_PAGE_LIMIT).excludingHidden(hidden)
                    null, SECTION_FAVOURITES -> emptyList()
                    // A category's own "see all": all of it, so that none of its apps is out of reach.
                    else -> appRepository.apps(
                        sortOrder = SortOrder.UPDATED,
                        categoriesToInclude = listOf(section),
                        ownReposFirst = true,
                    ).excludingHidden(hidden)
                }
            }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)
            .asHomeState(emptyList())

    // Categories the user expanded inline in the accordion (keyed by category name). Their app lists
    // load on demand and collapse when the chevron is toggled off.
    private val _expandedSections = MutableStateFlow<Set<String>>(emptySet())
    val expandedSections: StateFlow<Set<String>> = _expandedSections

    fun toggleSection(key: String) {
        _expandedSections.value = _expandedSections.value.let {
            if (key in it) it - key else it + key
        }
    }

    /** The first apps of each currently-expanded category, the user's own repositories' first,
     *  re-loaded when the catalogue changes. */
    val expandedSectionApps: StateFlow<Map<String, CategoryPreview>> =
        combine(catalogChanges, _expandedSections, hiddenApps) { _, sections, hidden -> sections to hidden }
            .mapLatest { (sections, hidden) ->
                val result = mutableMapOf<String, CategoryPreview>()
                // The "::" keys are pseudo-categories with apps of their own (see RECOMMENDED_VICTOR_KEY).
                for (category in sections.filterNot { it.startsWith(PSEUDO_SECTION_PREFIX) }) {
                    val apps = appRepository.apps(
                        sortOrder = SortOrder.UPDATED,
                        categoriesToInclude = listOf(category),
                        ownReposFirst = true,
                    ).excludingHidden(hidden)
                    result[category] = CategoryPreview(
                        apps = apps.take(SECTION_EXPAND_LIMIT),
                        hasMore = apps.size > SECTION_EXPAND_LIMIT,
                    )
                }
                result.toMap()
            }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)
            .asHomeState(emptyMap())

    /**
     * Manually re-syncs all enabled repositories through the same worker as every other sync, so the
     * in-app bar and the notification both show. Lists refresh automatically afterwards.
     */
    /** Stops the sync running now (the header's sync bar, tapped twice). A scheduled run stopped this
     *  way goes back on the schedule. */
    fun cancelSync() {
        viewModelScope.launch { SyncWorker.cancelRunning(context, settingsRepository) }
    }

    fun sync() {
        SyncWorker.enqueueUserSync(context)
    }
}

private const val DISCOVER_ROW_COUNT = 16

/** The most package names one query binds: older Android builds of SQLite refuse more than 999. */
private const val MAX_QUERY_PACKAGES = 900

private const val TAG = "AppListViewModel"

/** How long a typed search query is debounced before it re-queries; see [AppListViewModel]'s
 *  searchQueryStream, which skips this for the untyped/empty query. */
private const val SEARCH_DEBOUNCE_MS = 300L

/** A category expanded in place: its first apps, and whether it holds more than those, which its
 *  "see all" page then shows. */
data class CategoryPreview(val apps: List<AppMinimal>, val hasMore: Boolean)

/** A repository's apps, for the rows of the repositories the user added. */
data class RepoApps(val repo: Repo, val apps: List<AppMinimal>)

/** What the keys below start with: a category's defaultName never does. */
private const val PSEUDO_SECTION_PREFIX = "::"

/** Section keys for the inline-expandable Discover sections (the "::" prefix can't collide with a
 *  category name). */
const val SECTION_FAVOURITES = "::favourites"
const val SECTION_WHATS_NEW = "::whats_new"
const val SECTION_RECENTLY_UPDATED = "::recently_updated"
const val SECTION_MOST_DOWNLOADED = "::most_downloaded"
const val SECTION_TV = "::tv_apps"
const val SECTION_SHIZUKU = "::shizuku"
const val SECTION_ROOT = "::root"

/** [expandedSections] key for the "Recommended by Victor-root" pseudo-category (see
 *  [AppListViewModel.recommendedByVictorApps]): expands inline exactly like a real F-Droid category,
 *  in the same accordion, but isn't one. Same "::" trick as the SECTION_* keys above, so it can't
 *  collide with a real category's defaultName either, even though it feeds a different mechanism
 *  (expandedSections/toggleSection, not openedSection/openSection). */
const val RECOMMENDED_VICTOR_KEY = "::recommended_victor"

/** [expandedSections] key for a repository the user added, expanding into its apps like a category. */
fun ownRepoSectionKey(repoId: Int): String = "${PSEUDO_SECTION_PREFIX}own_repo:$repoId"

/** F-Droid category defaultNames that are a reliable "this is genuinely useful on TV" signal even for
 *  apps that show none of [MadeForTv]'s signals (see tvApps' doc comment) — media playback,
 *  emulation and remote-control apps are used on a couch with a D-pad far more than any other category. */
private val TV_RELEVANT_CATEGORIES = listOf(
    "Local Media Player",
    "Online Media Player",
    "Cast",
    "Emulator",
    "Remote Controller",
)

/** What [AppListViewModel.tvAppRows] is built from. */
private data class OwnReposInput(
    val hidden: Set<String>,
    val own: List<Repo>,
    val tvNames: Set<String>?,
)

private data class TvRowsInput(
    val tvApps: List<AppMinimal>,
    val favourites: List<AppMinimal>,
    val ownRepositories: List<RepoApps>,
    val categories: List<CatalogCategory>,
    val hidden: Set<String>,
)

/** A category with fewer apps for TV than this goes into the TV home's "Other" row. */
private const val MIN_CATEGORY_ROW = 3

/** How long the TV rows' rebuild waits behind the rows of the last build already shown. */
private const val TV_REBUILD_DELAY_MS = 1_500L

/** Apps shown as a row under its [name]: a repository's, a category's… */
data class AppRow(val name: String, val apps: List<AppMinimal>)

/** Phone apps whose project also publishes an app made for TV: their category passes the TV list's
 *  filter ([TV_RELEVANT_CATEGORIES]), but the TV one is the right pick on a remote. */
private val PHONE_APPS_WITH_A_TV_VERSION = setOf(
    "org.jellyfin.mobile",
)

private fun List<AppMinimal>.withoutPhoneVersionsOfTvApps(): List<AppMinimal> =
    filter { it.packageName.name !in PHONE_APPS_WITH_A_TV_VERSION }

/** The manifest <uses-permission> an app declares to talk to Shizuku — our marker for "uses Shizuku". */
private const val SHIZUKU_PERMISSION = "moe.shizuku.manager.permission.API_V23"

/** Shizuku's own package, pinned to the front of the "Works with Shizuku" section. */
private const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"

/** Cap on apps shown when a category is expanded inline (a quick "see more", not the whole list). */
private const val SECTION_EXPAND_LIMIT = 40

/** How often the progress of a batch update moves on screen. */
private const val BATCH_SHOWN_EVERY_MS = 150L

/** Cap on a carousel's full "see all" page — plenty to browse, while keeping the list small enough
 *  that opening/closing the page stays smooth (the whole catalogue would be thousands of rows). */
private const val SECTION_PAGE_LIMIT = 200

/**
 * A snapshot of the installed apps, all derived from one package-table subscription:
 *  - [versions]   packageName -> installed versionCode (compared against the catalogue)
 *  - [signatures] packageName -> installed signing-cert fingerprint (lowercase hex SHA-256)
 */
private data class InstalledInfo(
    val versions: Map<String, Long> = emptyMap(),
    val signatures: Map<String, String> = emptyMap(),
)

enum class AppTab { AVAILABLE, INSTALLED, UPDATES, EXTERNAL }

/** [AppRepository.suggestedVersions] together with the [FollowedSource]s it was worked out for. */
private data class FollowedVersions(
    val followed: Map<String, FollowedSource>,
    val versions: Map<String, SuggestedVersion>,
)
