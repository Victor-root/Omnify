package com.looker.droidify.external

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.SystemClock
import android.util.DisplayMetrics
import android.util.Log
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.drawable.toBitmap
import com.looker.droidify.BuildConfig
import com.looker.droidify.datastore.SettingsRepository
import com.looker.droidify.network.Downloader
import com.looker.droidify.sync.SyncProgress
import com.looker.droidify.utility.apk.ApkBinaryManifest
import com.looker.droidify.utility.apk.ApkSigningBlockReader
import com.looker.droidify.utility.apk.RemoteApkIconReader
import com.looker.droidify.utility.apk.RemoteApkIconReader.IconArchive
import com.looker.droidify.utility.common.extension.archiveApplicationInfo
import com.looker.droidify.utility.common.extension.installedSignerHash
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Checks tracked external sources for new releases and reconciles each one against what is actually on
 * the device, the way [com.looker.droidify.work.SyncWorker] does for catalogue repositories.
 *
 * This deliberately lives outside any ViewModel. It used to be a method on
 * [com.looker.droidify.compose.externalApps.ExternalAppsViewModel], which meant it could only ever run
 * while a screen was open: external sources had no background update check at all, and an app whose
 * source published a new release only learned about it the next time the user happened to open Omnify.
 * A ViewModel needs a ViewModelStoreOwner, which a headless worker has none of, so the work had to move
 * here to be schedulable. The ViewModel now delegates to this, so the foreground and background paths
 * are the same code rather than two implementations that can drift apart.
 */
@Singleton
class ExternalRefresher @Inject constructor(
    private val externalApi: ExternalApi,
    private val repository: ExternalAppRepository,
    private val downloader: Downloader,
    private val remoteApk: RemoteApkCache,
    @param:ApplicationContext private val context: Context,
    private val syncProgress: SyncProgress,
    private val settingsRepository: SettingsRepository,
) {

    /** Serialises refreshes: the screen-entry one and the scheduled one can otherwise overlap, and two
     *  passes writing the same records would each re-read a snapshot the other has already superseded. */
    private val mutex = Mutex()

    /** When the last refresh ran (elapsedRealtime), throttling the per-screen-entry ones. Process-wide,
     *  because this object is: the ViewModel is obtained with `hiltViewModel()` inside each navigation
     *  destination, so the app list and every detail screen get their own instance, and a per-instance
     *  timer would start back at zero on every single screen open. */
    private var lastRefreshAt = 0L

    /**
     * Re-checks every tracked source for a new release, and backfills one-time metadata (package id,
     * repo icon, real app name, TV support) for sources added before those existed.
     *
     * The release check is enabled-only, like a disabled repository: each one costs a provider API call,
     * so a source nobody's opted into yet shouldn't burn the anonymous 60-requests/hour budget on updates
     * nobody's watching for. The metadata backfill runs for every tracked app regardless of enabled
     * state, though: it's what the pre-install browsing UI (the sources list, "Choix d'Omnify") shows
     * *before* the user ever opts in, so a still-disabled source deserves its real icon too. It's
     * genuinely one-time per repo either way (the `*Checked` flags below), so it adds no ongoing cost.
     *
     * [force] is the user having asked, through the app list's refresh button. The throttle exists to
     * stop merely walking into a screen from spending the provider's rate limit, not to refuse someone
     * who pressed the button: without bypassing it, that button did visibly nothing for external sources
     * within ten minutes of the last screen entry, which is most of the time.
     *
     * The list is read straight from the repository, never from a shared state flow: those start on an
     * `emptyList()` placeholder, so at the moment this runs from a screen that has just composed it
     * hasn't emitted yet and the loop below would iterate nothing, silently skipping every source while
     * arming the throttle all the same.
     */
    suspend fun refresh(force: Boolean = false) {
        // Throttle checked under the lock, not before it: the screen-entry pass and the scheduled one can
        // arrive together, and testing outside would let both pass while neither had run yet, so the
        // second would go on to repeat the whole scan the moment the first released the lock.
        mutex.withLock {
            val now = SystemClock.elapsedRealtime()
            if (!force && now - lastRefreshAt < REFRESH_THROTTLE_MS) return
            lastRefreshAt = now
            val tracked = repository.getApps()
            // No sources yet, so nothing was requested: give the throttle window back instead of sitting
            // it out over a pass that cost nothing. This is a real first-launch case, since the seeded
            // sources are still being written by MainComposeActivity while the first screen composes.
            if (tracked.isEmpty()) {
                lastRefreshAt = 0L
                return
            }
            ExternalIconCache.markPending(tracked.filter(::iconStillToFind).map { it.key })
            syncProgress.startSources(tracked.size)
            try {
                tracked.forEach { app ->
                    try {
                        refreshOne(app)
                    } finally {
                        ExternalIconCache.clearPending(app.key)
                        syncProgress.sourceChecked()
                    }
                }
            } finally {
                syncProgress.finishSources()
            }
            // Once a day, re-scan each enabled account for newly published apps (the apps it already
            // found are refreshed by the loop above). Disabled accounts and never-scanned ones (handled
            // by the ViewModel's init watcher) are skipped, so this barely adds to the API cost.
            repository.getAccounts()
                .filter {
                    it.enabled &&
                        it.lastScan != 0L &&
                        System.currentTimeMillis() - it.lastScan > ACCOUNT_RESCAN_INTERVAL_MS
                }
                .forEach { rescanAccountNow(it) }
        }
    }

    /**
     * Whether a refresh would check anything for new releases: only switched-on sources are, as
     * [refresh] explains. With none, a refresh is just the one-time housekeeping on sources nobody has
     * switched on, which is no synchronisation worth showing a progress bar for.
     */
    suspend fun hasSourcesToCheck(): Boolean =
        repository.getApps().any { it.enabled } || repository.getAccounts().any { it.enabled }

    private suspend fun refreshOne(tracked: ExternalApp) {
        val app = withApkSigners(tracked)
        // A release may not exist yet (e.g. the seeded Omnify source has no published release), or the
        // source may simply not be enabled yet. Either way we still scan the repo below for its icon /
        // name / TV support, which don't depend on a downloadable APK, and simply keep the existing
        // release fields when there's none.
        val release = if (app.enabled) externalApi.latestReleaseFor(app) else null
        // Track the APK file's identity, not just the tag, so updates are detected from the actual APK
        // (see ExternalApp.hasUpdate); keep its file name for the "latest APK" line.
        val tag = release?.tag ?: app.latestTag
        val token = release?.apkVersionToken(filter = app.apkFilter) ?: app.latestApkToken
        val apkName = release?.apkFileName(filter = app.apkFilter) ?: app.latestApkName
        val apkSize = release?.apkFileSize(filter = app.apkFilter) ?: app.latestApkSize
        val apkUrl = release?.apkDownloadUrl(filter = app.apkFilter) ?: app.latestApkUrl
        val releaseAt = release?.apkUpdatedAtMillis(filter = app.apkFilter) ?: app.latestReleaseAt
        // Every field the update decision reads, on one line, plus the answer it produces: whether a
        // source offers an update comes down to comparing these two halves (see hasUpdateGiven), and
        // without them a wrongly-offered update is guesswork from outside. Logged whether or not the
        // lookup succeeded, since a source keeping its previous values because the provider couldn't be
        // reached is itself worth seeing.
        val onDevice = app.packageName?.let(::installedVersionName)
        if (BuildConfig.TRACES) {
            Log.d(
                TAG,
                "refresh ${app.key}: fetched=${release != null} | " +
                    "latest tag=$tag apk=$apkName token=$token | " +
                    "pkg=${app.packageName} isInstalled=${app.packageName?.let(::isInstalled)} | " +
                    "installed tag=${app.installedTag} token=${app.installedApkToken} " +
                    "version=${app.installedVersionName} onDevice=$onDevice | " +
                    "update=${app.copy(
                        latestTag = tag,
                        latestApkToken = token,
                        latestApkName = apkName,
                    ).hasUpdateGiven(onDevice)}",
            )
        }
        // Backfill the package id (source build.gradle, else the release APK's own manifest) for sources
        // added before this existed, so an installed app starts showing its real name + icon and is
        // matched as installed even when it arrived via another channel; the existing label reconcile
        // then fills in the on-device name. Never overwrites an id already learned.
        val packageId = resolvePackageId(app, apkUrl)
        // One-time backfill of the repo icon + real app name + TV support for sources added before these
        // existed. Gated by the *Checked flags so a repo is scanned at most once (spares the API rate
        // limit), and never overrides a user-picked icon or name.
        val needsIcon = !app.iconChecked && !app.iconOverridden && app.repoIconUrl == null
        val needsTv = !app.tvChecked
        // Asked separately from needsIcon: a source scanned before adaptive icons were composed at all
        // settled on a flat raster and marked itself checked, so gating on that flag would leave it on
        // the wrong picture forever. Skipped once the user has picked their own icon.
        val needsAdaptiveIcon = !app.adaptiveIconChecked && !app.iconOverridden
        // The name read from the repository, in the language Omnify now runs in: read again for a source
        // whose name was read in another one, or before translated names were read at all. Not for a
        // name the user picked, nor while the app is installed (its own name is shown then), nor for one
        // app among several, whose repository's name is not its own.
        val installedNow = hasOwnCopyInstalled(app)
        val language = externalApi.nameLanguage()
        val needsName = app.variant.isEmpty() && !app.nameOverridden && !installedNow &&
            app.nameLanguage != language
        val needsMeta = needsIcon || needsTv || needsAdaptiveIcon || needsName
        val meta = if (needsMeta) {
            externalApi.fetchRepoMetadata(app, includeAdaptiveIcon = needsAdaptiveIcon)
        } else {
            null
        }
        // meta == null means the scan failed (couldn't read the tree); don't mark anything "checked"
        // then, so it retries on a later refresh.
        val scanned = meta != null
        // Only adopt a repo icon when we were actually looking for one, so as not to clobber a set or
        // user-picked icon just because we re-scanned for TV support.
        val repoIcon = if (needsIcon) meta?.iconCandidates?.firstOrNull() ?: app.repoIconUrl else app.repoIconUrl
        // The composed adaptive icon, when the repo has one, is what Android itself will draw once the
        // app is installed, so it becomes this source's cached icon and takes precedence over the flat
        // raster above (see ExternalIconCache). Not written while the app is installed: the cache then
        // already holds the icon read straight out of its APK, which is the same picture from a more
        // direct source and must not be replaced by a re-drawing of it.
        if (needsAdaptiveIcon && meta?.adaptiveIcon != null && !installedNow) {
            if (BuildConfig.TRACES) Log.d(TAG, "caching composed adaptive icon for ${app.key}")
            ExternalIconCache.save(context, app.key, meta.adaptiveIcon)
        }
        val supportsTv = if (needsTv) meta?.supportsTelevision ?: app.supportsTelevision else app.supportsTelevision
        // Only replace the label while it's still an automatic default (never a user/on-device one):
        // either the bare repo name from before prettifying it existed, or the prettified version of it.
        val stillDefaultLabel = !app.nameOverridden &&
            !hasOwnCopyInstalled(app) &&
            (app.label == app.repo || app.label == prettifyRepoName(app.repo))
        val resolvedLabel = when {
            !stillDefaultLabel -> app.label
            // The real, manifest-read name when one was found (e.g. on a repo backfilled before this
            // scan ever ran). Otherwise, a repo that ships no Android source at all to read a name from
            // (brave/brave-browser, which openly says as much in its own README) never gets past this,
            // however many times it is rescanned. The prettified repo name is what it settles on
            // instead of the raw slug.
            meta?.appName != null -> meta.appName
            else -> prettifyRepoName(app.repo)
        }.let { label -> if (needsName) meta?.appName ?: label else label }
        if (tag != app.latestTag ||
            token != app.latestApkToken ||
            apkName != app.latestApkName ||
            apkSize != app.latestApkSize ||
            apkUrl != app.latestApkUrl ||
            packageId != app.packageName ||
            repoIcon != app.repoIconUrl ||
            resolvedLabel != app.label ||
            supportsTv != app.supportsTelevision ||
            app.apkSignersFrom != tracked.apkSignersFrom ||
            (needsMeta && scanned)
        ) {
            // Re-read the current record instead of copying from `app` (a snapshot taken before this
            // function's network calls, which can take several seconds): if the user installed or
            // updated this very app while the refresh was still running, `app`'s installedTag/
            // installedApkToken/packageName/label are already stale, and copying from it here would
            // silently overwrite that fresh install state with the old pre-install values, flashing the
            // Update button back on right after it correctly switched to Launch.
            val current = repository.getApps().firstOrNull { it.key == app.key } ?: app
            repository.upsertApp(
                current.copy(
                    packageName = current.packageName ?: packageId,
                    label = if (resolvedLabel != app.label) resolvedLabel else current.label,
                    latestTag = tag,
                    latestApkToken = token,
                    latestApkName = apkName,
                    latestApkSize = apkSize,
                    latestApkUrl = apkUrl,
                    latestReleaseAt = releaseAt,
                    repoIconUrl = repoIcon,
                    iconChecked = current.iconChecked || (needsIcon && scanned),
                    adaptiveIconChecked = current.adaptiveIconChecked ||
                        (needsAdaptiveIcon && meta?.adaptiveIconSettled == true),
                    supportsTelevision = supportsTv,
                    tvChecked = current.tvChecked || (needsTv && scanned),
                    nameLanguage = if (needsName && scanned) language else current.nameLanguage,
                    latestApkSigners = app.latestApkSigners,
                    apkSignersFrom = app.apkSignersFrom,
                ),
            )
        }
        repository.getApps().firstOrNull { it.key == app.key }?.let { readApkIconAndName(it) }
    }

    /**
     * [app] with the signers of its latest APK ([ExternalApp.latestApkSigners]) read from its signing
     * block, a small range request, when something is installed under its package name to compare them
     * with and that APK hasn't been read yet. Nothing is stored here: the caller saves the answer with
     * the rest of the record. A failed read keeps the signers known from the previous APK, which a new
     * release almost always shares.
     */
    suspend fun withApkSigners(app: ExternalApp): ExternalApp {
        val apkUrl = app.latestApkUrl ?: return app
        val pkg = app.packageName ?: return app
        if (app.apkSignersFrom == apkUrl || !isInstalled(pkg)) return app
        val signers = ApkSigningBlockReader.fetchSignerHashes(downloader, apkUrl)
        if (BuildConfig.TRACES) Log.d(TAG, "signers of the APK of ${app.key}: $signers")
        return app.copy(
            latestApkSigners = signers?.map { it.lowercase() }?.sorted() ?: app.latestApkSigners,
            apkSignersFrom = apkUrl,
        )
    }

    /** The lower-case SHA-256 of the certificate [packageName] is installed with, null when it isn't. */
    fun installedSigner(packageName: String): String? = context.packageManager.installedSignerHash(packageName)

    /** Whether [app]'s own build is what's installed under its package name: something is, and it isn't
     *  another build of the same package ([ExternalApp.isForeignCopy]). */
    fun hasOwnCopyInstalled(app: ExternalApp): Boolean {
        val pkg = app.packageName ?: return false
        return isInstalled(pkg) && !app.isForeignCopy(installedSigner(pkg))
    }

    /** The versionName of [app]'s own build on the device, null when it isn't there: nothing installed
     *  under its package name, or another build of it ([hasOwnCopyInstalled]). */
    fun installedVersionOf(app: ExternalApp): String? =
        app.packageName?.takeIf { hasOwnCopyInstalled(app) }?.let(::installedVersionName)

    /** The on-device name of [app]'s own build, null when it isn't installed ([hasOwnCopyInstalled]):
     *  another build's name is that other app's. */
    fun installedLabelOf(app: ExternalApp): String? =
        app.packageName?.takeIf { hasOwnCopyInstalled(app) }?.let(::installedLabel)

    /**
     * Reads [app]'s launcher icon and name out of its latest APK ([readApk], a few range requests rather
     * than the whole file), for want of anything better before it is installed, then names the apps
     * followed in its repository after their APKs where that tells them apart
     * ([ExternalApp.uninstalledLabel]). A repository holding no app source at all, such as nullcpy/rvb
     * which only publishes built APKs, otherwise shows the account's avatar for every app in it, under a
     * name read off its file names.
     *
     * The icon is read into [ExternalIconCache] when there is none found in the repository, picked by
     * the user, composed or read already; the name ([ExternalApp.apkLabel]) once, while the label is
     * still Omnify's own pick. Neither while the app is installed: its own icon and name are used then.
     * Each APK is read once ([ExternalApp.apkReadFrom]), whatever came of it.
     */
    suspend fun readApkIconAndName(app: ExternalApp) {
        if (iconStillToFind(app)) ExternalIconCache.markPending(listOf(app.key))
        try {
            readApk(app)
        } finally {
            ExternalIconCache.clearPending(app.key)
        }
        applyApkLabels(app.repoKey)
    }

    /** Whether [app] has no icon of its own yet that a refresh may still find: in its repository, not
     *  scanned yet, or in an APK not read yet, including the one of a release not looked up yet. */
    private fun iconStillToFind(app: ExternalApp): Boolean =
        app.repoIconUrl == null && !app.iconOverridden &&
            !ExternalIconCache.iconFile(context, app.key).exists() &&
            (!app.iconChecked || app.apkReadFrom != app.latestApkUrl || (app.latestApkUrl == null && app.enabled))

    private suspend fun readApk(app: ExternalApp) {
        val apkUrl = app.latestApkUrl ?: return
        if (app.apkReadFrom == apkUrl || hasOwnCopyInstalled(app)) return
        val needsIcon = app.repoIconUrl == null && !app.iconOverridden &&
            !ExternalIconCache.iconFile(context, app.key).exists()
        val needsName = app.apkLabel == null && app.hasAutomaticLabel
        if (!needsIcon && !needsName) return
        val read = fetchApkIconAndName(apkUrl)
        if (BuildConfig.TRACES) {
            Log.d(
                TAG,
                "read from the APK of ${app.key}: retry=${read == null} icon=${read?.icon != null} name=${read?.label}",
            )
        }
        // A download failed: not marked as read, so the next refresh tries again rather than settling on
        // the avatar for good over a dropped connection.
        if (read == null) return
        if (needsIcon) read.icon?.let { ExternalIconCache.save(context, app.key, it) }
        val current = repository.getApps().firstOrNull { it.key == app.key } ?: return
        repository.upsertApp(
            current.copy(
                apkReadFrom = apkUrl,
                apkLabel = read.label ?: current.apkLabel,
            ),
        )
    }

    /** Names each app followed in [repoKey] whose label is still Omnify's own pick after its APK, or
     *  back after its files when another one now goes by the same name ([ExternalApp.uninstalledLabel]). */
    private suspend fun applyApkLabels(repoKey: String) {
        val followed = repository.getApps()
        val relabelled = followed
            .filter { it.repoKey == repoKey && it.hasAutomaticLabel && !hasOwnCopyInstalled(it) }
            .mapNotNull { app ->
                app.uninstalledLabel(followed).takeIf { it != app.label }?.let { app.copy(label = it) }
            }
        repository.upsertApps(relabelled)
    }

    /** What [fetchApkIconAndName] found in an APK; either may be missing, both for an APK it couldn't
     *  read at all. */
    private class ApkIconAndName(val icon: Bitmap?, val label: String?)

    /**
     * [apkUrl]'s launcher icon and name, or null when a download failed and it's worth asking again,
     * drawn and read by Android itself from a copy of the APK holding
     * only what the icon is made of ([RemoteApkIconReader.fetchIconArchive]) and the resource table the
     * name comes from: an adaptive icon comes out composed and shaped as the device's launcher draws it,
     * which is also the only way to show an app shipping no plain image of its icon at all, such as the
     * Google Maps builds of nullcpy/rvb; the name comes in the device's language.
     */
    private suspend fun fetchApkIconAndName(apkUrl: String): ApkIconAndName? = withContext(Dispatchers.IO) {
        val archive = runCatching { File.createTempFile("apk_icon", ".apk", context.cacheDir) }.getOrNull()
            ?: return@withContext null
        try {
            when (RemoteApkIconReader.fetchIconArchive(downloader, apkUrl, archive)) {
                IconArchive.WRITTEN -> Unit
                IconArchive.UNAVAILABLE -> return@withContext ApkIconAndName(icon = null, label = null)
                IconArchive.FAILED -> return@withContext null
            }
            val pm = context.packageManager
            val info = pm.archiveApplicationInfo(archive.path)
            val resources = info?.let { runCatching { pm.getResourcesForApplication(it) }.getOrNull() }
            if (info == null || resources == null) {
                if (BuildConfig.TRACES) Log.d(TAG, "icon copy of $apkUrl not readable by Android")
                return@withContext ApkIconAndName(icon = null, label = null)
            }
            val icon = runCatching {
                ResourcesCompat.getDrawableForDensity(resources, info.icon, DisplayMetrics.DENSITY_XXXHIGH, null)
                    ?.toBitmap(ICON_SIZE_PX, ICON_SIZE_PX, Bitmap.Config.ARGB_8888)
            }.onFailure {
                if (BuildConfig.TRACES) Log.d(TAG, "icon of $apkUrl not drawable", it)
            }.getOrNull()
            // Not loadLabel(), which answers the package name when there is no name to read.
            val label = runCatching {
                info.nonLocalizedLabel?.toString() ?: resources.getString(info.labelRes)
            }.getOrNull()?.trim()?.takeIf { it.isNotEmpty() }
            ApkIconAndName(icon, label)
        } finally {
            archive.delete()
        }
    }

    /**
     * Re-scans [account]'s repos to pick up newly published apps (existing ones are left untouched; the
     * per-app loop refreshes those). Returns how many new apps were discovered, so a manual rescan can
     * report it; the automatic callers ignore it.
     */
    suspend fun rescanAccountNow(account: ExternalAccount): Int {
        val repos = externalApi.listAccountRepos(
            account.provider,
            account.effectiveHost,
            account.owner,
            account.includeForks,
        )
        // Bump the last-scan time even when the listing fails/empties, so a transient failure doesn't
        // make every refresh hammer the API; a real new app shows up at the next daily scan.
        var discoveredCount = 0
        if (repos.isNotEmpty()) {
            // Skip repos already tracked: this account's existing apps, plus any standalone single-repo
            // source or app of one (so the account never absorbs e.g. the built-in Omnify repo).
            val skipKeys = repository.getApps()
                .filter { it.accountKey == null || it.accountKey == account.key }
                .map { it.repoKey }
                .toSet()
            val discovered = discoverAccountApps(
                account = account,
                repos = repos,
                skipKeys = skipKeys,
                muteUpdates = false,
                apkFilter = "",
                versionIncludeFilter = "",
                versionExcludeFilter = "",
            )
            if (discovered.isNotEmpty()) {
                repository.upsertApps(discovered)
                discoveredCount = discovered.size
            }
        }
        repository.upsertAccount(account.copy(lastScan = System.currentTimeMillis()))
        return discoveredCount
    }

    /**
     * For each repo of [account] not already tracked ([skipKeys], as [ExternalApp.repoKey]s), keeps those
     * that ship an installable APK release and builds an [ExternalApp] for them (with package id, icon,
     * name and TV support read from the repo, like a single-repo source). Sequential to pace the
     * provider's rate limit.
     */
    suspend fun discoverAccountApps(
        account: ExternalAccount,
        repos: List<RepoRef>,
        skipKeys: Set<String>,
        muteUpdates: Boolean,
        apkFilter: String,
        versionIncludeFilter: String,
        versionExcludeFilter: String,
    ): List<ExternalApp> {
        val filter = apkFilter.trim().ifEmpty { null }
        val includeFilter = versionIncludeFilter.trim().ifEmpty { null }
        val excludeFilter = versionExcludeFilter.trim().ifEmpty { null }
        val result = mutableListOf<ExternalApp>()
        // Found apps are new sources, which take the default pre-release choice.
        val prereleases = settingsRepository.getInitial().defaultPrereleases
        for (ref in repos) {
            val candidate = ExternalApp(
                provider = account.provider,
                host = account.host,
                owner = ref.owner,
                repo = ref.repo,
                muteUpdates = muteUpdates,
                apkFilter = filter,
                versionIncludeFilter = includeFilter,
                versionExcludeFilter = excludeFilter,
                enabled = account.enabled,
                accountKey = account.key,
                label = prettifyRepoName(ref.repo),
                prereleases = prereleases,
            )
            if (candidate.key in skipKeys) continue
            val release = externalApi.latestReleaseFor(candidate) ?: continue
            val packageId =
                resolvePackageId(candidate, release.apkDownloadUrl(filter = candidate.apkFilter))
            val meta = externalApi.fetchRepoMetadata(candidate)
            // Same as the per-source refresh above: the composed adaptive icon is what the device will
            // really draw, so a newly discovered account app gets it straight away rather than showing
            // the stale flat raster until something else happens to refresh it.
            meta?.adaptiveIcon?.let { ExternalIconCache.save(context, candidate.key, it) }
            val apkUrl = release.apkDownloadUrl(filter = candidate.apkFilter)
            val found = withApkSigners(candidate.copy(packageName = packageId, latestApkUrl = apkUrl))
            result += found.copy(
                label = installedLabelOf(found) ?: meta?.appName ?: candidate.label,
                nameLanguage = externalApi.nameLanguage().takeIf { meta != null },
                repoIconUrl = meta?.iconCandidates?.firstOrNull(),
                iconChecked = meta != null,
                adaptiveIconChecked = meta?.adaptiveIconSettled == true,
                supportsTelevision = meta?.supportsTelevision ?: false,
                tvChecked = meta != null,
                latestTag = release.tag,
                latestApkToken = release.apkVersionToken(filter = candidate.apkFilter),
                latestApkName = release.apkFileName(filter = candidate.apkFilter),
                latestApkSize = release.apkFileSize(filter = candidate.apkFilter),
                latestReleaseAt = release.apkUpdatedAtMillis(filter = candidate.apkFilter),
            )
        }
        return result
    }

    /**
     * The package id [app] installs under. Already-known [ExternalApp.packageName] wins outright. Otherwise
     * two independent sources are consulted, the source's `build.gradle` (cheap, a raw-file read) and the
     * latest release APK's own `<manifest package>` (a range download, but the authoritative id the app
     * really installs under), and the winner is whichever one is actually installed on the device, so an
     * app already present (from any channel) is matched even when `build.gradle` yields a wrong-but-plausible
     * id (a `namespace`/test id) or nothing at all (a monorepo/Flutter layout the fixed paths don't cover).
     * When neither candidate is installed, the APK's real id is preferred over the gradle guess. The APK read
     * is skipped only when the gradle id already matches an installed package. Null when nothing yields an
     * id. Never throws.
     */
    suspend fun resolvePackageId(
        app: ExternalApp,
        apkUrl: String? = app.latestApkUrl,
    ): String? {
        app.packageName?.let { return it }
        // One app among several in a repository: the repository's build file, if any, is another app's
        // as likely as this one's, so only the APK itself is asked.
        val gradleId = if (app.variant.isEmpty()) externalApi.fetchPackageId(app) else null
        // Fast path: the source-tree id is already the installed one, no need to touch the APK.
        if (gradleId != null && isInstalled(gradleId)) return gradleId
        val apkId = apkUrl?.let { readApkPackageId(it) }
        // Prefer whichever candidate is actually installed; else the APK's authoritative id; else the gradle
        // guess as a last resort (it may be the right id for an app that simply isn't installed yet).
        return listOfNotNull(apkId, gradleId).firstOrNull { isInstalled(it) }
            ?: apkId
            ?: gradleId
    }

    /** The package id declared by the APK at [apkUrl], read from its own binary manifest via a range
     *  request rather than downloading the whole file. Null when it can't be read. */
    suspend fun readApkPackageId(apkUrl: String): String? = runCatching {
        remoteApk.manifest(apkUrl)?.let(ApkBinaryManifest::packageName)
    }.getOrNull()

    fun isInstalled(packageName: String): Boolean = try {
        context.packageManager.getPackageInfo(packageName, 0)
        true
    } catch (e: PackageManager.NameNotFoundException) {
        false
    }

    fun installedVersionName(packageName: String): String? = runCatching {
        context.packageManager.getPackageInfo(packageName, 0).versionName
    }.getOrNull()

    fun installedLabel(packageName: String): String? = runCatching {
        val pm = context.packageManager
        pm.getApplicationInfo(packageName, 0).loadLabel(pm).toString()
    }.getOrNull()?.takeIf { it.isNotBlank() }
}

private const val TAG = "ExternalRefresher"

/** Minimum gap between automatic network refreshes of external sources (they fire on every screen entry
 *  and each enabled source is one provider API call, so this protects the rate-limit budget). */
private const val REFRESH_THROTTLE_MS = 10 * 60 * 1000L

/** How often an account source is re-scanned for newly published apps. Listing a whole account is
 *  several API calls, so it runs at most once a day rather than on every refresh. */
private const val ACCOUNT_RESCAN_INTERVAL_MS = 24 * 60 * 60 * 1000L
