package com.looker.droidify.sync.v2

import android.content.Context
import android.util.Log
import com.looker.droidify.BuildConfig
import com.looker.droidify.data.encryption.sha256Hex
import com.looker.droidify.data.model.Repo
import com.looker.droidify.network.Downloader
import com.looker.droidify.network.ProgressListener
import com.looker.droidify.network.percentBy
import com.looker.droidify.network.validation.invalid
import com.looker.droidify.sync.JsonParser
import com.looker.droidify.sync.SyncState
import com.looker.droidify.sync.Syncable
import com.looker.droidify.sync.common.ENTRY_V2_NAME
import com.looker.droidify.sync.common.INDEX_V2_NAME
import com.looker.droidify.sync.common.downloadIndex
import com.looker.droidify.sync.toJarScope
import com.looker.droidify.sync.v2.model.Entry
import com.looker.droidify.sync.v2.model.EntryFile
import com.looker.droidify.sync.v2.model.IndexV2
import com.looker.droidify.sync.v2.model.IndexV2Merger
import com.looker.droidify.utility.common.cache.Cache
import com.looker.droidify.utility.common.extension.exceptCancellation
import com.looker.droidify.utility.diagnostics.DiagnosticLog
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.decodeFromStream
import java.io.File
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream

class EntrySyncable(
    private val context: Context,
    private val downloader: Downloader,
    private val dispatcher: CoroutineDispatcher,
) : Syncable<Entry> {
    @OptIn(ExperimentalSerializationApi::class)
    override suspend fun sync(
        repo: Repo,
        beforeReading: suspend () -> Unit,
        block: (SyncState) -> Unit,
    ) = withContext(dispatcher) {
        try {
            val jar = downloader.downloadIndex(
                context = context,
                repo = repo,
                url = repo.address.removeSuffix("/") + "/$ENTRY_V2_NAME",
                fileName = ENTRY_V2_NAME,
                // Always from an empty file: a jar left by a sync that was cut short is never worth
                // resuming, and writing over it in place would shrink a file that may still be open.
                // No progress for a file of a few KB: a full bar for it would only fall back to nothing
                // as the index itself starts.
                clean = true,
            )
            if (jar.length() == 0L) {
                block(
                    SyncState.IndexDownload.Failure(
                        repo.id,
                        IllegalStateException("Empty entry v2 jar"),
                    ),
                )
                return@withContext
            } else {
                block(SyncState.IndexDownload.Success(repo.id))
            }
            val (fingerprint, entry) = try {
                jar.toJarScope<Entry>().use { scope ->
                    val output = scope.json()
                    val jarFingerprint = scope.fingerprint
                        ?: invalid("Jar entry does not contain a fingerprint")

                    if (repo.fingerprint != null && !repo.fingerprint.assert(jarFingerprint)) {
                        invalid("Expected fingerprint: ${repo.fingerprint}, Actual fingerprint: $jarFingerprint")
                    }

                    (repo.fingerprint ?: jarFingerprint) to output
                }
            } catch (t: Throwable) {
                block(SyncState.JarParsing.Failure(repo.id, t))
                return@withContext
            } finally {
                jar.delete()
            }
            block(SyncState.JarParsing.Success(repo.id, fingerprint))
            val diffRef = entry.getDiff(repo.versionInfo?.timestamp)
            if (diffRef == null) {
                block(SyncState.JsonParsing.Success(repo.id, fingerprint, null))
                return@withContext
            }
            val indexPath = repo.address.removeSuffix("/") + diffRef.name
            val indexFile = Cache.getIndexFile(context, "repo_${repo.id}_$INDEX_V2_NAME")
            val reading = { percent: Int -> block(SyncState.JsonParsing.Progress(repo.id, percent)) }
            // A diff that fails to arrive or to merge leaves the full index to download instead: the
            // index left in the cache is only ever a base for the next diff, never the answer itself.
            val merged = if (diffRef != entry.index && indexFile.exists()) {
                try {
                    block(SyncState.IndexDownload.Size(repo.id, bytes = diffRef.size, indexBytes = entry.index.size))
                    val diffFile = downloader.downloadIndex(
                        context = context,
                        repo = repo,
                        url = indexPath,
                        fileName = "diff_${repo.versionInfo?.timestamp}.json",
                        diff = true,
                        // Fetch the diff into a clean file too, so a re-download never appends onto a
                        // partial/stale diff and corrupts it.
                        clean = true,
                        onProgress = { bytes, total ->
                            val percent = (bytes percentBy total)
                            block(SyncState.IndexDownload.Progress(repo.id, percent))
                        },
                    )
                    beforeReading()
                    indexFile
                        .takeIf { it.exists() && it.length() > 0 }
                        ?.let { indexFile ->
                            IndexV2Merger(indexFile).use { merger ->
                                merger.processDiff(
                                    diffStream = diffFile.inputStream(),
                                    diffBaseTimestamp = repo.versionInfo?.timestamp,
                                ).let {
                                    if (BuildConfig.TRACES) {
                                        Log.d(
                                            "EntrySyncable",
                                            "merged diff file $diffFile, success = $it, indexFile = $indexFile.",
                                        )
                                    }
                                }
                            }
                            // Streamed for the same reason as the full index below: the merged index
                            // is just as large.
                            indexFile.inputStreamReporting(reading).buffered().use { stream ->
                                JsonParser.decodeFromStream<IndexV2>(stream)
                            }
                        }
                } catch (t: Throwable) {
                    t.exceptCancellation()
                    DiagnosticLog.log(
                        "sync repo #${repo.id}: diff unusable (${t.javaClass.simpleName}), downloading the full index",
                    )
                    null
                }
            } else {
                null
            }
            val indexV2 = merged ?: run {
                block(SyncState.IndexDownload.Size(repo.id, bytes = entry.index.size, indexBytes = entry.index.size))
                val newIndexFile = downloadFullIndex(repo, entry.index, indexFile) { bytes, total ->
                    val percent = (bytes percentBy total)
                    block(SyncState.IndexDownload.Progress(repo.id, percent))
                }
                beforeReading()
                try {
                    // Parse straight from the file. The full index is tens of MB; reading it into a
                    // ByteArray and then a String first (readBytes().decodeToString()) roughly triples
                    // the peak memory and can OOM on low-heap devices during a fresh full sync.
                    newIndexFile.inputStreamReporting(reading).buffered().use { stream ->
                        JsonParser.decodeFromStream<IndexV2>(stream)
                    }
                } catch (t: Throwable) {
                    block(SyncState.JsonParsing.Failure(repo.id, t))
                    return@withContext
                }
            }
            block(SyncState.JsonParsing.Success(repo.id, fingerprint, indexV2))
        } catch (t: Throwable) {
            block(SyncState.IndexDownload.Failure(repo.id, t))
        }
    }

    /**
     * The full index [index] describes, at [indexFile], checked against the size and SHA-256 the entry
     * publishes for it. It is fetched into a file of its own and moved into place only once complete, so
     * that a download cut short (the app left, the server stalling) is taken up where it stopped by the
     * next sync rather than started over: tens of MB on a slow server never got through otherwise. A
     * partial file left by another version of the index fails the check and is fetched again whole.
     */
    private suspend fun downloadFullIndex(
        repo: Repo,
        index: EntryFile,
        indexFile: File,
        onProgress: ProgressListener,
    ): File {
        val partName = "$INDEX_V2_NAME.part"
        val part = Cache.getIndexFile(context, "repo_${repo.id}_$partName")
        suspend fun fetch(clean: Boolean): File = downloader.downloadIndex(
            context = context,
            repo = repo,
            url = repo.address.removeSuffix("/") + index.name,
            fileName = partName,
            clean = clean,
            onProgress = onProgress,
        )
        // Already whole, or too long to be the start of this index: asking for the bytes after its end
        // would be answered with an error.
        val alreadyWhole = part.matches(index)
        if (!alreadyWhole && part.length() >= index.size) part.delete()
        val downloaded = if (alreadyWhole) part else fetch(clean = false).takeIf { it.matches(index) }
            ?: fetch(clean = true).takeIf { it.matches(index) }
            ?: throw IOException("The index does not match the checksum its entry publishes")
        indexFile.delete()
        if (!downloaded.renameTo(indexFile)) {
            throw IOException("The downloaded index could not be moved into place")
        }
        return indexFile
    }

    /** This file's stream, telling [onPercent] how much of it has been read. */
    private fun File.inputStreamReporting(onPercent: (Int) -> Unit): InputStream {
        val total = length()
        return object : FilterInputStream(inputStream()) {
            private var read = 0L
            private var percent = 0

            override fun read(): Int = super.read().also { if (it >= 0) count(1) }

            override fun read(b: ByteArray, off: Int, len: Int): Int =
                super.read(b, off, len).also { if (it > 0) count(it) }

            private fun count(bytes: Int) {
                read += bytes
                val now = read percentBy total
                if (now != percent) {
                    percent = now
                    onPercent(now)
                }
            }
        }
    }

    private fun File.matches(index: EntryFile): Boolean =
        length() == index.size && sha256Hex().equals(index.sha256, ignoreCase = true)
}
