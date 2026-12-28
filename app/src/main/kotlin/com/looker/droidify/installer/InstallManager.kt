package com.looker.droidify.installer

import android.content.Context
import android.util.Log
import com.looker.droidify.data.InstalledRepository
import com.looker.droidify.data.model.PackageName
import com.looker.droidify.datastore.SettingsRepository
import com.looker.droidify.datastore.get
import com.looker.droidify.datastore.model.InstallerType
import com.looker.droidify.installer.installers.Installer
import com.looker.droidify.installer.installers.LegacyInstaller
import com.looker.droidify.installer.installers.root.RootInstaller
import com.looker.droidify.installer.installers.session.SessionInstaller
import com.looker.droidify.installer.installers.shizuku.ShizukuInstaller
import com.looker.droidify.installer.model.InstallItem
import com.looker.droidify.installer.model.InstallState
import com.looker.droidify.installer.model.isInProgress
import com.looker.droidify.utility.common.Constants
import com.looker.droidify.utility.common.cache.Cache
import com.looker.droidify.utility.common.extension.addAndCompute
import com.looker.droidify.utility.common.extension.filter
import com.looker.droidify.utility.common.extension.getPackageInfoCompat
import com.looker.droidify.utility.common.extension.notificationManager
import com.looker.droidify.utility.common.extension.updateAsMutable
import com.looker.droidify.utility.common.log
import com.looker.droidify.utility.extension.syncInstalled
import com.looker.droidify.utility.notifications.createInstallNotification
import com.looker.droidify.utility.notifications.installNotification
import com.looker.droidify.utility.notifications.removeInstallNotification
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.consumeEach
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

class InstallManager(
    private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val installedRepository: InstalledRepository,
    private val installPrompt: InstallPrompt,
) {

    private val installItems = Channel<InstallItem>()
    private val uninstallItems = Channel<PackageName>()

    /**
     * Installs waiting for their currently-installed (differently-signed) copy to be uninstalled
     * first, keyed by package name -> release cache file. Android can't update across signers in
     * place, so [reinstall] uninstalls the old copy and parks the new APK here; [reinstaller] installs
     * it once the package actually disappears. Concurrent: written by callers, read by the watcher.
     */
    private val pendingReinstalls = ConcurrentHashMap<String, String>()

    /**
     * Jobs of installs that are currently being processed, keyed by package name. Used so that
     * [cancel] can interrupt an in-flight install (not just a pending one). Accessed from both the
     * install loop and arbitrary callers (UI/receiver), hence concurrent.
     */
    private val installJobs = ConcurrentHashMap<String, Job>()

    val state = MutableStateFlow<Map<PackageName, InstallState>>(emptyMap())

    private var _installer: Installer? = null
        set(value) {
            field?.close()
            field = value
        }
    private val installer: Installer get() = _installer!!

    private val lock = Mutex()
    private val installerPreference = settingsRepository.get { installerType }
    private val deleteApkPreference = settingsRepository.get { deleteApkOnInstall }
    private val notificationManager by lazy { context.notificationManager }

    suspend operator fun invoke() = coroutineScope {
        setupInstaller()
        installer()
        uninstaller()
        reinstaller()
    }

    fun close() {
        _installer = null
        uninstallItems.close()
        installItems.close()
    }

    suspend infix fun install(installItem: InstallItem) {
        installItems.send(installItem)
    }

    /**
     * Waits for the install of [packageName] just handed over to end, and says how it ended. A result
     * already in [state] from an earlier, unrelated attempt on the same package is passed over until
     * this one is seen to start, or it would be taken for this one's the instant this subscribes.
     */
    suspend fun awaitInstall(packageName: PackageName): InstallState =
        state.mapNotNull { it[packageName] }
            .dropWhile { !it.isInProgress }
            .first { !it.isInProgress }

    /** Installs [installItem] and waits for it to end, as [awaitInstall] does, watching from before it is
     *  handed over so that even one ending at once is seen to. */
    suspend fun installAndAwait(installItem: InstallItem): InstallState = coroutineScope {
        val ended = async(start = CoroutineStart.UNDISPATCHED) { awaitInstall(installItem.packageName) }
        install(installItem)
        ended.await()
    }

    /**
     * Runs [wait], which waits for installs handed over with nobody there to follow them, and gives up
     * (null) once the queue has stood on one same install for [UNATTENDED_INSTALL_TIMEOUT_MS]. Counted
     * from the queue's last move and not from the handover: installs run one at a time, and the last of a
     * long queue may wait its turn far longer than that with nothing wrong.
     */
    suspend fun <T : Any> awaitUnattended(wait: suspend () -> T): T? = unlessStalled(
        moves = state.map { states -> states.entries.firstOrNull { it.value == InstallState.Installing }?.key },
        timeoutMs = UNATTENDED_INSTALL_TIMEOUT_MS,
        block = wait,
    )

    suspend infix fun uninstall(packageName: PackageName) {
        uninstallItems.send(packageName)
    }

    /**
     * Updates [packageName] across a signing-key change: Android can't replace a differently-signed
     * app in place, so this uninstalls the installed copy and, once it's gone, installs [installFileName]
     * (the already-downloaded, verified new APK). This is the same uninstall-then-reinstall the app
     * page offers, but driven from code so a batch "update all" can carry it out without a per-app
     * dialog of its own — the only prompt is the system's own uninstall confirmation.
     */
    suspend fun reinstall(packageName: PackageName, installFileName: String) {
        pendingReinstalls[packageName.name] = installFileName
        uninstall(packageName)
    }

    infix fun remove(packageName: PackageName) {
        updateState { remove(packageName) }
        releaseInFlight(packageName, "removed")
    }

    /** Forgets how an earlier install of [packageName] ended, now that another is asked for: until that one
     *  reaches the queue, if it ever does, the earlier result would be taken for its own. */
    fun forgetResult(packageName: PackageName) {
        updateState { if (this[packageName]?.isInProgress == false) remove(packageName) }
    }

    /**
     * Cancels an install for [packageName]. If the install is already running it cancels the
     * underlying job/session; if it is only pending it is marked as failed so it is skipped when it
     * reaches the head of the queue. Either way the task always lands in a visible, terminal state
     * instead of being silently stuck.
     */
    infix fun cancel(packageName: PackageName) {
        log("Cancel requested: ${packageName.name}", LIFECYCLE_TAG, Log.INFO)
        val runningJob = installJobs[packageName.name]
        if (runningJob != null) {
            runningJob.cancel(CancellationException("Install cancelled by user"))
        } else if (state.value.containsKey(packageName)) {
            updateState { put(packageName, InstallState.Failed) }
        }
    }

    infix fun setFailed(packageName: PackageName) {
        updateState { put(packageName, InstallState.Failed) }
        releaseInFlight(packageName, "reported failed")
    }

    /**
     * Cancels every install this manager is holding, running or merely queued. The escape hatch behind
     * stopping a batch update (see UpdateAllWorker.cancel, which stops the downloads but has no reach
     * into the queue those downloads feed): stopping the batch has to actually stop, including the
     * install it already handed over.
     */
    fun cancelAll() {
        log("Cancel all requested", LIFECYCLE_TAG, Log.INFO)
        installJobs.values.toList().forEach {
            it.cancel(CancellationException("All installs cancelled"))
        }
        // Only what hasn't finished: an install that already succeeded stays Installed, and one still
        // sitting in the queue is marked here so it is skipped rather than started when its turn comes
        // (see processItem, which only proceeds on a package still Pending).
        updateState {
            val unfinished = filterValues { it.isInProgress }.keys.toList()
            unfinished.forEach { put(it, InstallState.Failed) }
        }
    }

    /**
     * Lets go of [packageName]'s install if one is still running.
     *
     * The system's own install result (see SessionInstallerReceiver) is the definitive word on an
     * install, and it arrives by broadcast rather than through the installer backend that started it.
     * The backend may still be waiting on a session callback that will now never come, and since
     * installs run strictly one after another, waiting on it holds every other install behind it for
     * the whole of [INSTALL_TIMEOUT]. Knowing the outcome and sitting on it for ten more minutes is
     * what left a batch update looking permanently frozen after a system prompt went unanswered.
     *
     * The cancellation is what actually ends the wait; the terminal state itself has already been set
     * by the caller, and processItem's own cleanup respects it (it only writes a result for a package
     * still being tracked).
     */
    private fun releaseInFlight(packageName: PackageName, reason: String) {
        val runningJob = installJobs[packageName.name] ?: return
        log("Release in-flight ($reason): ${packageName.name}", LIFECYCLE_TAG, Log.INFO)
        runningJob.cancel(CancellationException("Install $reason"))
    }

    private fun CoroutineScope.setupInstaller() = launch {
        installerPreference.collectLatest(::setInstaller)
    }

    private fun CoroutineScope.installer() = launch {
        val installScope = this
        val currentQueue = mutableSetOf<String>()
        installItems.filter { item ->
            currentQueue.addAndCompute(item.packageName.name) { isAdded ->
                if (isAdded) {
                    log("Enqueue: ${item.packageName.name}", LIFECYCLE_TAG, Log.INFO)
                    updateState { put(item.packageName, InstallState.Pending) }
                }
            }
        }.consumeEach { item ->
            val name = item.packageName.name
            // Each install runs in its own child job so it can be cancelled individually without
            // tearing down the whole queue, and is joined so installs stay strictly sequential.
            val job = installScope.launch { processItem(item) }
            installJobs[name] = job
            try {
                job.join()
            } finally {
                installJobs.remove(name)
                // Always free the dedup slot, even on cancellation/failure, otherwise re-enqueuing
                // the same package would be silently dropped forever.
                currentQueue.remove(name)
            }
        }
    }

    /**
     * Installs a single item. This function is hardened so that the install loop can never get
     * stuck: every exit path (success, failure, timeout, cancellation, unexpected exception) ends
     * with the package in a terminal [InstallState] and its install notification cleared.
     */
    private suspend fun processItem(item: InstallItem) {
        val name = item.packageName.name
        // The package may have been cancelled/removed while it was still pending.
        if (state.value[item.packageName] != InstallState.Pending) {
            log("Skip (no longer pending): $name", LIFECYCLE_TAG, Log.INFO)
            return
        }
        var result = InstallState.Failed
        try {
            updateState { put(item.packageName, InstallState.Installing) }
            runCatching {
                notificationManager?.installNotification(
                    packageName = name,
                    notification = context.createInstallNotification(
                        appName = name,
                        state = InstallState.Installing,
                        // Read before the installer runs, which is the only moment this is knowable
                        // here: once it has run, the package is present either way.
                        isUpdate = context.packageManager.getPackageInfoCompat(name) != null,
                    ),
                )
            }
            log("Start install: $name", LIFECYCLE_TAG, Log.INFO)
            // safeInstall converts every backend failure/timeout into Failed and only re-throws
            // cancellation, so an install can never silently hang the queue.
            result = safeInstall(INSTALL_TIMEOUT) { installer.use { it.install(item) } }
            log("Installer result: $name -> $result", LIFECYCLE_TAG, Log.INFO)
            if (result == InstallState.Installed) {
                // Post-install bookkeeping must never break the queue. A failure here (e.g. a
                // CursorWindow NO_MEMORY while loading the updates list) used to kill the whole
                // consumer; now it is isolated and logged.
                runCatching { onInstallSucceeded(item) }.onFailure {
                    log("Post-install handling failed: $name -> ${it.message}", LIFECYCLE_TAG, Log.ERROR)
                }
            }
        } catch (e: CancellationException) {
            log("Cancel completed: $name", LIFECYCLE_TAG, Log.WARN)
            throw e
        } finally {
            // Run under NonCancellable so the terminal state is always recorded, even when this
            // install was cancelled mid-flight.
            withContext(NonCancellable) {
                // Whatever ended this install ends any confirmation still waiting on it: the session
                // it belonged to is gone, so the screen it offers no longer leads anywhere.
                installPrompt.clear(name)
                notificationManager?.removeInstallNotification(name)
                // Only update if the package is still tracked, so an explicit remove() is respected.
                updateState { if (containsKey(item.packageName)) put(item.packageName, result) }
                log("Cleanup: $name -> $result", LIFECYCLE_TAG, Log.INFO)
            }
        }
    }

    private suspend fun onInstallSucceeded(item: InstallItem) {
        // LegacyInstaller resumes as soon as the system's install dialog has been launched, so for it
        // nothing below is true yet: the APK is still needed and the device still holds the old
        // version. Its install is only ever learned about through the package broadcast, like one this
        // app didn't perform itself. Every other installer resumes on the real result.
        if (installer is LegacyInstaller) return
        if (deleteApkPreference.first()) {
            val apkFile = Cache.getReleaseFile(context, item.installFileName)
            apkFile.delete()
        }
        // Record the new version straight away rather than waiting for the system's package broadcast
        // to tell us what we already know. Waiting for it is what left a freshly updated app sitting
        // in the Updates tab, whose condition reads this table.
        val installed = installedRepository.syncInstalled(context.packageManager, item.packageName.name)
        // Separately, remember that this exact version was Omnify's own doing (see
        // ConfirmedInstallEntity's doc comment), fed into installerSourceLabel's fallback for when
        // Android's own installer-of-record for the package goes blank, which has been observed to
        // happen for a package Omnify genuinely installed once Omnify itself is later uninstalled and
        // reinstalled.
        if (installed != null) {
            installedRepository.recordConfirmedInstall(installed.packageName, installed.versionCode)
        }
    }

    private fun CoroutineScope.uninstaller() = launch {
        uninstallItems.consumeEach {
            installer.uninstall(it)
        }
    }

    /**
     * Watches the installed-apps table and, when a package parked in [pendingReinstalls] disappears
     * (its old copy finished uninstalling), installs the new APK that was waiting for it. Removing the
     * entry before enqueuing means a duplicate table emission can't install it twice.
     */
    private fun CoroutineScope.reinstaller() = launch {
        installedRepository.getAllStream().collect { installed ->
            if (pendingReinstalls.isEmpty()) return@collect
            val installedNames = installed.mapTo(HashSet()) { it.packageName }
            for (name in pendingReinstalls.keys.toList()) {
                if (name in installedNames) continue
                val fileName = pendingReinstalls.remove(name) ?: continue
                log("Reinstall after uninstall: $name", LIFECYCLE_TAG, Log.INFO)
                install(InstallItem(PackageName(name), fileName))
            }
        }
    }

    private suspend fun setInstaller(installerType: InstallerType) {
        lock.withLock {
            _installer = when (installerType) {
                InstallerType.LEGACY -> LegacyInstaller(context, settingsRepository)
                InstallerType.SESSION -> SessionInstaller(context)
                InstallerType.SHIZUKU -> ShizukuInstaller(context, settingsRepository)
                InstallerType.ROOT -> RootInstaller(context, settingsRepository)
            }
        }
    }

    private inline fun updateState(block: MutableMap<PackageName, InstallState>.() -> Unit) {
        state.update { it.updateAsMutable(block) }
    }

    companion object {
        private const val LIFECYCLE_TAG = "InstallManager"

        /**
         * Upper bound for a single install. Installs normally finish in seconds; this only acts as a
         * safety net for backends that never report a result (e.g. a lost PackageInstaller callback
         * on some OEM ROMs, or a Shizuku session hanging) so the queue can always make progress.
         */
        private val INSTALL_TIMEOUT: Duration = 10.minutes
    }
}

/** How long the installs no screen is waiting on (a batch update's) may stand on one same app before they
 *  are no longer waited for. Ample for one that installs on its own; short enough that a batch isn't spent
 *  waiting on a confirmation dialog nobody is there to answer. */
private const val UNATTENDED_INSTALL_TIMEOUT_MS = 90_000L

/** What [block] returns, or null once [moves] has gone [timeoutMs] without a new value. */
internal suspend fun <T : Any> unlessStalled(moves: Flow<*>, timeoutMs: Long, block: suspend () -> T): T? =
    coroutineScope {
        val result = async(start = CoroutineStart.UNDISPATCHED) { block() }
        val watch = launch {
            moves.distinctUntilChanged().collectLatest {
                delay(timeoutMs)
                result.cancel()
            }
        }
        try {
            result.await()
        } catch (_: CancellationException) {
            ensureActive()
            null
        } finally {
            watch.cancel()
        }
    }
