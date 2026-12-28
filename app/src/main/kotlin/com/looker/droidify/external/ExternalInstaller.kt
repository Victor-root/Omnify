package com.looker.droidify.external

import android.content.Context
import android.util.Log
import com.looker.droidify.BuildConfig
import com.looker.droidify.data.model.PackageName
import com.looker.droidify.di.ApplicationScope
import com.looker.droidify.installer.InstallManager
import com.looker.droidify.installer.model.InstallItem
import com.looker.droidify.installer.model.InstallState
import com.looker.droidify.network.ApkFileDownloader
import com.looker.droidify.network.NetworkResponse
import com.looker.droidify.network.ProgressListener
import com.looker.droidify.utility.apk.ApkBinaryManifest
import com.looker.droidify.utility.apk.androidTooOldFor
import com.looker.droidify.utility.common.cache.Cache
import com.looker.droidify.utility.common.extension.installedWithDifferentSignature
import com.looker.droidify.utility.common.extension.isVersionDowngrade
import com.looker.droidify.utility.diagnostics.DiagnosticLog
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/** What became of an attempt to install an external app's latest release without a user present. */
enum class ExternalInstallOutcome {
    /** Handed to the installer. Whether Android then asks the user to confirm depends on the chosen
     *  install method, not on us: Shizuku and root install silently, and the default session installer
     *  asks Android to as well, which it grants for a same-signer update on recent versions. */
    STARTED,

    /** The source has no release APK recorded to install. */
    NO_RELEASE,

    /** The download or the APK itself was unusable. */
    FAILED,

    /**
     * The latest release installs under a different package id than the copy on the device. A real
     * case, not a theoretical one: brave/brave-browser publishes Stable and Beta from the same repo,
     * under com.brave.browser and com.brave.browser_beta. Updating on its own would mean silently
     * installing a *different app* alongside the one the user has, so it is left for them to decide.
     */
    DIFFERENT_PACKAGE,

    /** Nothing is installed under this release's package id, so there is no update to carry out. An
     *  automatic pass updates what is on the device; it never installs something new by itself. */
    NOT_INSTALLED,

    /**
     * Android can't carry this out in place: the release is signed by another key, or is older than
     * what's installed. Both are resolvable by uninstalling first, which needs the user to confirm, so
     * the app's own page keeps offering it and the automatic pass leaves it alone.
     */
    NEEDS_USER,

    /** The release needs a newer Android than the device runs. */
    ANDROID_TOO_OLD,

    /** By the time the release was downloaded, it was no longer wanted: the app had been updated
     *  meanwhile, by hand from its own page say (see [ExternalInstaller.install]'s stillWanted). */
    UP_TO_DATE,
}

/** What [ExternalInstaller.downloadLatest] left: an APK to install, or why there is none. */
sealed interface ExternalDownload {
    class Ready(val app: ExternalApp, val packageName: String, val cacheFileName: String) : ExternalDownload
    class Skipped(val outcome: ExternalInstallOutcome) : ExternalDownload
}

/**
 * Installing an external app's release APK, and recording what that install left on the device.
 *
 * The record-keeping half is shared with [com.looker.droidify.compose.externalApps.ExternalAppsViewModel]'s
 * own install flow rather than written twice: which release a source is now on is what every later update
 * check compares against, and two copies of that rule drifting apart is exactly how an app ends up stuck
 * offering an update it has already installed (or, worse, losing track of the copy on the device).
 */
@Singleton
class ExternalInstaller @Inject constructor(
    private val repository: ExternalAppRepository,
    private val refresher: ExternalRefresher,
    private val apkFileDownloader: ApkFileDownloader,
    private val installManager: InstallManager,
    private val remoteApk: RemoteApkCache,
    @param:ApplicationContext private val context: Context,
    @param:ApplicationScope private val scope: CoroutineScope,
) {

    private val _pendingInstalls = MutableStateFlow<Map<String, String>>(emptyMap())

    /**
     * Package id of each source whose install is waiting on [awaitAndRecordInstall], by source key. A
     * first install has no [ExternalApp.packageName] until it is confirmed, so without this its install
     * state reached nothing on screen: the button went back to Install mid-install, and a second tap
     * downloaded the whole APK again.
     */
    val pendingInstalls: StateFlow<Map<String, String>> = _pendingInstalls.asStateFlow()

    /** [downloadLatest], then [install] straight away. */
    suspend fun installLatest(app: ExternalApp): ExternalInstallOutcome =
        when (val download = downloadLatest(app)) {
            is ExternalDownload.Ready -> install(download)
            is ExternalDownload.Skipped -> download.outcome
        }

    /**
     * Downloads [app]'s latest recorded release, with no UI and no prompting, and checks that it can
     * update the copy on the device. Apart from [install] so a batch can go on to its next download while
     * this one waits for its turn to install.
     *
     * Deliberately uses the `latest*` fields the refresher already resolved instead of asking the
     * provider again: the pass that decided this app has an update has just run, and re-fetching would
     * spend another API call to learn the same thing.
     *
     * [onDownload] is how a caller with something on screen follows the bytes, since this downloads
     * outside any screen of its own. Left out by a caller with nothing to show.
     */
    suspend fun downloadLatest(app: ExternalApp, onDownload: ProgressListener? = null): ExternalDownload {
        val url = app.latestApkUrl ?: return ExternalDownload.Skipped(ExternalInstallOutcome.NO_RELEASE)
        // Asked before downloading: such a release stays the latest, so every pass would fetch it whole
        // again for nothing.
        if (remoteApk.manifest(url)?.let(ApkBinaryManifest::usesSdk)?.androidTooOldFor() != null) {
            return ExternalDownload.Skipped(ExternalInstallOutcome.ANDROID_TOO_OLD)
        }
        val cacheFileName = releaseCacheFileName(app, app.latestTag)
        val releaseFile = Cache.getReleaseFile(context, cacheFileName)
        // Download to a partial file and promote it on success. Started fresh, then resumed across
        // retries, for the reasons given on ExternalAppsViewModel's own download.
        val partial = Cache.getPartialReleaseFile(context, cacheFileName)
        partial.delete()
        val response = apkFileDownloader.download(url = url, target = partial, block = onDownload)
        if (response !is NetworkResponse.Success) {
            partial.delete()
            Log.w(TAG, "Download failed for ${app.key}")
            return ExternalDownload.Skipped(ExternalInstallOutcome.FAILED)
        }
        partial.copyTo(releaseFile, overwrite = true)
        partial.delete()

        // External APKs aren't pre-registered like F-Droid ones, so the package id comes from the file
        // we just downloaded.
        val packageName = context.packageManager
            .getPackageArchiveInfo(releaseFile.absolutePath, 0)
            ?.packageName
        if (packageName == null) {
            Log.w(TAG, "Unreadable APK for ${app.key}")
            return ExternalDownload.Skipped(ExternalInstallOutcome.FAILED)
        }
        val tracked = app.packageName
        if (tracked != null && tracked != packageName) {
            Log.i(TAG, "Skipping ${app.key}: release is $packageName, tracked copy is $tracked")
            return ExternalDownload.Skipped(ExternalInstallOutcome.DIFFERENT_PACKAGE)
        }
        if (!refresher.isInstalled(packageName)) {
            return ExternalDownload.Skipped(ExternalInstallOutcome.NOT_INSTALLED)
        }
        if (context.packageManager.installedWithDifferentSignature(packageName, releaseFile) ||
            context.packageManager.isVersionDowngrade(packageName, releaseFile)
        ) {
            return ExternalDownload.Skipped(ExternalInstallOutcome.NEEDS_USER)
        }
        return ExternalDownload.Ready(app, packageName, cacheFileName)
    }

    /**
     * Installs what [downloadLatest] left, waits for it to end and records it on its source.
     *
     * [stillWanted] is asked right before: a download takes a while, and an app updated by hand during it
     * was otherwise installed a second time.
     */
    suspend fun install(
        download: ExternalDownload.Ready,
        stillWanted: suspend () -> Boolean = { true },
    ): ExternalInstallOutcome {
        if (!stillWanted()) return ExternalInstallOutcome.UP_TO_DATE
        val app = download.app
        installManager.install(InstallItem(PackageName(download.packageName), download.cacheFileName))
        // Bounded, unlike the screen's own wait: that one is tied to the screen's lifetime and simply
        // dies with it, while here nothing would ever cancel it. An install method that asks the user to
        // confirm leaves this pending for as long as the notification goes unanswered, which on a worker
        // with a fixed execution budget would spend the whole batch's time on one app. Giving up only
        // costs the record write below; the next update check reads the device's real version anyway and
        // reconciles it (see ExternalApp.hasUpdateGiven).
        val recorded = installManager.awaitUnattended {
            awaitAndRecordInstall(
                key = app.key,
                packageName = download.packageName,
                tag = app.latestTag,
                token = app.latestApkToken,
            )
        }
        if (recorded == null) {
            Log.i(TAG, "Install of ${app.key} not confirmed in time, moving on")
        }
        return ExternalInstallOutcome.STARTED
    }

    /**
     * Waits for the system to actually finish installing [packageName], then records on the source
     * [key] which release now sits on the device.
     *
     * Everything here is written only once the install is confirmed, never right after enqueueing it.
     * Writing optimistically used to leave a stale "installed" record (and so a wrongly-hidden update,
     * or a permanently wrong [ExternalApp.packageName]) whenever an install silently failed after the
     * caller had already returned: a signature conflict, or a cancelled system install dialog.
     */
    suspend fun awaitAndRecordInstall(
        key: String,
        packageName: String,
        tag: String?,
        token: String?,
    ) {
        _pendingInstalls.update { it + (key to packageName) }
        DiagnosticLog.log("External install: waiting for Android to finish, ${_pendingInstalls.value.size} waiting")
        try {
            recordInstall(key, packageName, tag, token)
        } finally {
            _pendingInstalls.update { it - key }
        }
    }

    /**
     * [awaitAndRecordInstall] in the application's scope, for a caller that may be gone before the
     * install ends: an app's page, closed while Android installs. Marked pending before this returns.
     */
    fun recordInstallWhenDone(key: String, packageName: String, tag: String?, token: String?) {
        scope.launch(start = CoroutineStart.UNDISPATCHED) { awaitAndRecordInstall(key, packageName, tag, token) }
    }

    private suspend fun recordInstall(
        key: String,
        packageName: String,
        tag: String?,
        token: String?,
    ) {
        val terminal = installManager.awaitInstall(PackageName(packageName))
        DiagnosticLog.log("External install: Android reports $terminal")
        if (terminal != InstallState.Installed) return
        val current = repository.getApps().firstOrNull { it.key == key } ?: return
        val versionName = refresher.installedVersionName(packageName)
        // What this install leaves on record. An update wrongly offered straight after one is these
        // three not lining up with the latest* half logged by the refresher, and the absence of this
        // line means the record was never written at all.
        if (BuildConfig.TRACES) {
            Log.d(TAG, "installed $key: tag=$tag token=$token version=$versionName")
        }
        repository.upsertApp(
            current.copy(
                packageName = packageName,
                installedTag = tag,
                installedApkToken = token,
                installedVersionName = versionName,
            ),
        )
    }
}

private const val TAG = "ExternalInstaller"

private val UNSAFE_FILE_CHARS = Regex("[^A-Za-z0-9._-]")

/** Cache file name for a source's release APK. One definition, so the foreground and background install
 *  paths address the same file instead of each downloading its own copy under a slightly different name.
 *  Carries the [ExternalApp.variant]: two apps followed in one repository can share a release (nullcpy/rvb
 *  publishes a dozen in each), and one must never be installed from the file downloaded for the other. */
internal fun releaseCacheFileName(app: ExternalApp, tag: String?): String {
    val variant = app.variant.takeIf { it.isNotEmpty() }?.let { "_$it" }.orEmpty()
    return "${app.provider.name}_${app.owner}_${app.repo}${variant}_${tag.orEmpty()}.apk"
        .replace(UNSAFE_FILE_CHARS, "_")
}
