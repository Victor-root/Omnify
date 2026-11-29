package com.looker.droidify.work

import com.looker.droidify.compose.appDetail.DownloadStatus
import com.looker.droidify.installer.DownloadMeter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Where a running "update all" says what it is doing, so the rest of the app can show it.
 *
 * [UpdateAllWorker] downloads on its own, outside any screen, and used to report nothing but which
 * package it had reached (through WorkManager's own progress). So opening an app's page while the
 * batch was downloading that very app showed an idle screen: the page only ever knew about downloads
 * its own view model had started. From the user's side the app looked like it was doing nothing, on
 * the one operation that takes the longest.
 *
 * One shared holder fixes that for every screen at once. The batch works on several packages at a
 * time, so it holds one [Item] per package in flight, keyed the way the batch names them.
 *
 * Deliberately in memory only, unlike the WorkManager progress that survives the process. This is
 * live byte counts for something on screen right now; if the process was restarted there is no
 * screen left that was waiting for them, and the coarse "which packages" from WorkManager still
 * carries the Updates tab through.
 */
@Singleton
class BatchUpdateProgress @Inject constructor() {

    /**
     * @param download null while the package is being installed rather than downloaded, and before
     *   its first byte arrives.
     * @param versionCode versionCode of the release being fetched, known only once the batch has
     *   resolved which one this device can take, so an app's version list can mark the row actually
     *   being downloaded rather than only showing progress at the top of the page.
     * @param downloaded its download is over, its install next.
     */
    data class Item(
        val download: DownloadStatus? = null,
        val versionCode: Long? = null,
        val downloaded: Boolean = false,
    ) {
        /** How far this package has come, 0f..1f of its share of the batch: its download makes up
         *  [DOWNLOAD_SHARE] of it, and the install the rest, which only counts once it is over. */
        val progress: Float
            get() = if (downloaded) DOWNLOAD_SHARE else (download?.fraction ?: 0f) * DOWNLOAD_SHARE
    }

    /**
     * @param count packages in the whole batch.
     * @param finished packages already done with, updated or skipped.
     * @param items the packages in flight right now.
     */
    data class State(
        val count: Int,
        val finished: Int = 0,
        val items: Map<String, Item> = emptyMap(),
    ) {
        /** The package the run is on, counted the way the button reads: the next one to finish. */
        val position: Int get() = (finished + 1).coerceAtMost(count)

        /**
         * How far the whole batch has come, 0f..1f: the packages already finished, plus how far the
         * ones in flight have come. Counting the downloads in makes the bar move continuously instead
         * of standing still through a large APK and then jumping a whole step; counting a finished
         * download until its install is over keeps it from going back, as it did to the share of the
         * packages finished while the last one installed.
         */
        val overallFraction: Float
            get() {
                if (count <= 0) return 0f
                val inFlight = items.values.sumOf { it.progress.toDouble() }.toFloat()
                return ((finished + inFlight) / count).coerceIn(0f, 1f)
            }

        val overallPercent: Int get() = (overallFraction * 100).toInt()
    }

    /**
     * What the last batch installed: each catalogue package's version code and each external source's
     * tag, keyed as [State.items] is. Kept once the batch is over, until the next one starts, so the
     * Updates tab can tell a list not yet worked out again since (see UpdatesState.isBehind).
     */
    data class Installed(
        val versionCodes: Map<String, Long> = emptyMap(),
        val tags: Map<String, String?> = emptyMap(),
    )

    private val _installed = MutableStateFlow(Installed())

    /** See [Installed]. */
    val installed: StateFlow<Installed> = _installed.asStateFlow()

    private val _state = MutableStateFlow<State?>(null)

    /**
     * The packages being updated right now and how far along they are: null until a batch starts, and
     * once it is over, how far it came with nothing left in flight, for the "update all" button to keep
     * showing for the moment it stays on the batch after it (see AppListViewModel.isUpdatingAll).
     */
    val state: StateFlow<State?> = _state.asStateFlow()

    private val meters = mutableMapOf<String, DownloadMeter>()

    /** The batches started so far, and the last one of them stopped: a batch is named by its turn. */
    private var started = 0

    @Volatile
    private var stoppedThrough = 0

    /** A new batch of [count] packages, named by the number returned (see [isStopped]). */
    fun start(count: Int): Int {
        synchronized(meters) { meters.clear() }
        _installed.value = Installed()
        _state.value = State(count)
        return synchronized(this) { ++started }
    }

    /**
     * Stops every batch started so far, at once: WorkManager only stops the work a moment after it is
     * asked to, and an APK that finished downloading meanwhile went on to install, after "Cancel".
     */
    fun stop() {
        stoppedThrough = synchronized(this) { started }
    }

    /** Whether [batch] was stopped, so nothing more of it may be installed. */
    fun isStopped(batch: Int): Boolean = batch <= stoppedThrough

    /** Android installed [versionCode] of the catalogue package [key]. */
    fun installed(key: String, versionCode: Long) {
        _installed.update { it.copy(versionCodes = it.versionCodes + (key to versionCode)) }
    }

    /** Android installed the release tagged [tag] of the external source [key]. */
    fun installedTag(key: String, tag: String?) {
        _installed.update { it.copy(tags = it.tags + (key to tag)) }
    }

    fun startPackage(key: String) {
        synchronized(meters) { meters[key] = DownloadMeter() }
        _state.update { current -> current?.copy(items = current.items + (key to Item())) }
    }

    /** Publishes download progress for [key], as its [DownloadMeter] paces it. */
    fun reportDownload(key: String, read: Long, total: Long?) {
        val status = synchronized(meters) { meters[key]?.sample(read, total) } ?: return
        updateItem(key) { it.copy(download = status) }
    }

    /** Names the release the batch settled on for [key], once it has resolved which one this device
     *  can actually take. */
    fun setTargetVersion(key: String, versionCode: Long) {
        updateItem(key) { it.copy(versionCode = versionCode) }
    }

    /** [key]'s download is done and its install is next: keep it on screen, drop the byte counts. */
    fun finishDownload(key: String) {
        updateItem(key) { it.copy(download = null, downloaded = true) }
    }

    fun finishPackage(key: String) {
        synchronized(meters) { meters.remove(key) }
        _state.update { current -> current?.copy(finished = current.finished + 1, items = current.items - key) }
    }

    /** The batch is over: nothing is in flight any more, whatever was left of it. */
    fun end() {
        synchronized(meters) { meters.clear() }
        _state.update { it?.copy(items = emptyMap()) }
    }

    /** Forgets the last batch, for a new one about to start. */
    fun reset() {
        synchronized(meters) { meters.clear() }
        _installed.value = Installed()
        _state.value = null
    }

    private fun updateItem(key: String, change: (Item) -> Item) {
        _state.update { current ->
            val item = current?.items?.get(key) ?: return@update current
            current.copy(items = current.items + (key to change(item)))
        }
    }
}

/** The share of a package of the batch its download makes up, the install being the rest. */
private const val DOWNLOAD_SHARE = 0.9f
