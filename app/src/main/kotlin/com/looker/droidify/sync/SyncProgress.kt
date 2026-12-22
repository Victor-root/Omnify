package com.looker.droidify.sync

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * How far a synchronisation has come, catalogue repositories and external sources together, so every
 * screen can say it in one figure. A repository weighs what it has to download, then to read and save, so
 * F-Droid's tens of MB count for more than a small repository's few KB; a source weighs a fixed
 * [SOURCE_BYTES].
 *
 * What has finished keeps counting, done, until everything has: the repositories are often through
 * before the sources, and dropping them would make the figure fall back.
 *
 * The figure never goes back either when more work turns up on the way (a repository larger than
 * expected, one switched on meanwhile): from there, what is left of it stands for what is left to do.
 */
@Singleton
class SyncProgress @Inject constructor() {

    private val lock = Any()

    /** Each repository of the current synchronisation. */
    private var repositories = emptyMap<Int, RepositoryProgress>()
    private var runningRepositories = emptySet<Int>()

    /** Those whose own sync waits for the ones running to end. */
    private var waitingRepositories = emptySet<Int>()

    /** The external sources checked, and how many the refresh checks; null when none ran. */
    private var sources: Pair<Int, Int>? = null
    private var sourcesRunning = false

    /** The share of the work last done, and the figure shown for it. */
    private var done = 0f
    private var shown = 0f

    /** [done] and [shown] when the work last grew: the figure runs from there to the end. */
    private var doneAtGrowth = 0f
    private var shownAtGrowth = 0f

    private val _fraction = MutableStateFlow<Float?>(null)

    /** How far everything running has come, 0f..1f, or null when nothing is. */
    val fraction: StateFlow<Float?> = _fraction.asStateFlow()

    /** Counts the repositories of [expectedBytes] in at nothing done, each weighing what it is expected to
     *  download until [sizeKnown], those already running keeping where they are. Returns the ones this
     *  added, for [finishRepositories]. */
    fun expectRepositories(expectedBytes: Map<Int, Long>): Set<Int> = synchronized(lock) {
        val added = expectedBytes - runningRepositories
        repositories = repositories + added.mapValues { (_, bytes) -> RepositoryProgress(bytes) }
        runningRepositories = runningRepositories + added.keys
        waitingRepositories = waitingRepositories - added.keys
        publish()
        added.keys
    }

    /** The repositories next in line, in place of the ones named before: they are part of the same wait,
     *  and the figure would otherwise start over with each. Empty once none is coming any more. */
    fun waitFor(expectedBytes: Map<Int, Long>) = synchronized(lock) {
        val next = expectedBytes - runningRepositories
        val gone = waitingRepositories - next.keys
        val added = next - waitingRepositories
        repositories = repositories - gone + added.mapValues { (_, bytes) -> RepositoryProgress(bytes) }
        waitingRepositories = next.keys
        publish()
    }

    /** What [repoId] really has to download, for an index of [indexBytes] to read and save. */
    fun sizeKnown(repoId: Int, bytes: Long, indexBytes: Long) =
        update(repoId) { it.copy(downloadBytes = bytes, indexBytes = indexBytes) }

    fun reportDownload(repoId: Int, fraction: Float) = update(repoId) { it.copy(downloaded = fraction.coerceIn(0f, 1f)) }

    fun reportRead(repoId: Int, fraction: Float) = reportPrepared(repoId, READ_SHARE * fraction)

    fun reportSaved(repoId: Int, fraction: Float) = reportPrepared(repoId, READ_SHARE + (1f - READ_SHARE) * fraction)

    private fun reportPrepared(repoId: Int, fraction: Float) =
        update(repoId) { it.copy(downloaded = 1f, prepared = fraction.coerceIn(0f, 1f)) }

    fun repositoryDone(repoId: Int) = update(repoId) { it.done() }

    fun finishRepositories(repoIds: Collection<Int>) = synchronized(lock) {
        runningRepositories = runningRepositories - repoIds.toSet()
        repositories = repositories.mapValues { (id, progress) -> if (id in repoIds) progress.done() else progress }
        publish()
    }

    fun startSources(count: Int) = synchronized(lock) {
        sources = 0 to count
        sourcesRunning = true
        publish()
    }

    fun sourceChecked() = synchronized(lock) {
        sources = sources?.let { (done, total) -> (done + 1).coerceAtMost(total) to total }
        publish()
    }

    fun finishSources() = synchronized(lock) {
        sources = sources?.let { (_, total) -> total to total }
        sourcesRunning = false
        publish()
    }

    private fun update(repoId: Int, change: (RepositoryProgress) -> RepositoryProgress) = synchronized(lock) {
        val current = repositories[repoId]
        if (current != null && repoId in runningRepositories) {
            repositories = repositories + (repoId to change(current))
            publish()
        }
    }

    private fun publish() {
        if (runningRepositories.isEmpty() && waitingRepositories.isEmpty() && !sourcesRunning) {
            repositories = emptyMap()
            sources = null
            done = 0f
            shown = 0f
            doneAtGrowth = 0f
            shownAtGrowth = 0f
            _fraction.value = null
            return
        }
        val now = syncFraction(repositories.values, sources)
        if (now != null) {
            if (now < done) {
                doneAtGrowth = now
                shownAtGrowth = shown
            }
            done = now
            val sinceGrowth = if (doneAtGrowth < 1f) (now - doneAtGrowth) / (1f - doneAtGrowth) else 1f
            shown = shownAtGrowth + (1f - shownAtGrowth) * sinceGrowth
        }
        _fraction.value = now?.let { shown }
    }

    companion object {
        /** What a repository never read before is expected to download, until it says: a lot, so that a
         *  small one finishing first does not count for half of everything. */
        const val NEW_REPOSITORY_BYTES = 20_000_000L

        /** The same for one already read, which most often has little or nothing new. */
        const val KNOWN_REPOSITORY_BYTES = 2_000_000L
    }
}

/** One repository's part: what it has to download, then the index to read and save ([indexBytes], as large
 *  as a first download but not as the few changes of the next ones), and how far each has come, 0f..1f. */
internal data class RepositoryProgress(
    val downloadBytes: Long,
    val indexBytes: Long = 0L,
    val downloaded: Float = 0f,
    val prepared: Float = 0f,
) {
    val bytes: Double get() = (downloadBytes + indexBytes).coerceAtLeast(1L).toDouble()

    val fraction: Double
        get() = if (prepared == 1f) 1.0 else (downloaded * downloadBytes + prepared * indexBytes.toDouble()) / bytes

    fun done() = copy(downloaded = 1f, prepared = 1f)
}

/** [repositories]' own progress and [sources]' (checked, total), as one fraction of all there is to do;
 *  null when there is nothing to count. */
internal fun syncFraction(repositories: Collection<RepositoryProgress>, sources: Pair<Int, Int>?): Float? {
    val (checked, total) = sources ?: (0 to 0)
    if (repositories.isEmpty() && total == 0) return null
    val all = repositories.sumOf { it.bytes } + total * SOURCE_BYTES
    val done = repositories.sumOf { it.bytes * it.fraction } + checked * SOURCE_BYTES
    return (done / all).toFloat().coerceIn(0f, 1f)
}

/** What checking one external source weighs: a request or two, about as long as downloading this much. */
internal const val SOURCE_BYTES = 2_000_000L

/** Of the time an index takes once it has arrived, the part spent reading it, the rest being spent saving
 *  it (measured on a Galaxy A32: 3.4 s and 12.6 s for F-Droid's). */
private const val READ_SHARE = 0.2f
