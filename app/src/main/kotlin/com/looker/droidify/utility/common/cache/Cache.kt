package com.looker.droidify.utility.common.cache

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.system.Os
import com.looker.droidify.utility.common.extension.getPackageInfoCompat
import java.io.File
import java.util.UUID
import kotlin.concurrent.thread
import kotlin.math.min
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

object Cache {

    private const val RELEASE_DIR = "releases"
    private const val PARTIAL_DIR = "partial"
    private const val IMAGES_DIR = "images"
    private const val INDEX_DIR = "index"
    private const val TEMP_DIR = "temporary"

    /** What the downloaded and half-downloaded APKs may hold together, on a television that has a few GB. */
    private const val INDEX_MAX_BYTES = 1L shl 30
    private const val RELEASE_MAX_BYTES = 1L shl 30
    private const val PARTIAL_MAX_BYTES = 1L shl 29
    private const val TEMP_MAX_BYTES = 1L shl 28

    /** A file of the cache that belongs to no directory above is left alone until it is this old. */
    private val UNKNOWN_MIN_AGE = 1.hours

    private fun ensureCacheDir(context: Context, name: String): File {
        val dir = File(context.cacheDir, name)
        // mkdirs() returns false when a concurrent caller already created the directory, so the old
        // `isDirectory || mkdirs() || throw` raced: two coroutines (e.g. the stats worker's parallel
        // downloads) both saw it missing, one won mkdirs(), the other threw spuriously. Trust the
        // final isDirectory check instead of mkdirs()'s return value.
        if (!dir.isDirectory) {
            dir.mkdirs()
            if (!dir.isDirectory) throw RuntimeException("Failed to create cache dir: ${dir.path}")
        }
        return dir
    }

    /**
     * Resolves [name] inside [dir], rejecting anything that isn't a plain file name. A name carrying
     * a path separator or a `..` segment would resolve *outside* the cache directory, which turns any
     * caller that merely passes a name through (an install request, an index download) into an
     * arbitrary-path read or write. Every legitimate name (an APK hash, a sanitized source/tag pair,
     * an index constant) is already a plain file name, so this only ever rejects a malformed one.
     */
    private fun resolveInDir(dir: File, name: String): File {
        require(
            name.isNotEmpty() &&
                name != "." &&
                name != ".." &&
                !name.contains('/') &&
                !name.contains('\\'),
        ) { "Invalid cache file name: $name" }
        return File(dir, name)
    }

    fun getEmptySpace(context: Context): Long {
        val dir = context.cacheDir
        return min(dir.usableSpace, dir.freeSpace)
    }

    fun getImagesDir(context: Context): File {
        return ensureCacheDir(context, IMAGES_DIR)
    }

    fun getIndexFile(context: Context, indexName: String): File {
        return resolveInDir(ensureCacheDir(context, INDEX_DIR), indexName)
    }

    fun getPartialReleaseFile(context: Context, cacheFileName: String): File {
        return resolveInDir(ensureCacheDir(context, PARTIAL_DIR), cacheFileName)
    }

    /**
     * The downloaded APK for [cacheFileName], inside the app's own cache and readable by nothing else.
     *
     * This used to add world-read to the APK and world-execute to every directory above it, up to and
     * including the app's own data directory, "to make it readable for the package installer". That
     * was only ever true of the pre-Nougat installer, which is handed a `file://` URI and reads the
     * path itself, and the widening was gated to Nougat *and above*, so it ran on exactly the
     * versions that don't need it: [getReleaseUri] hands out a `content://` URI backed by [Provider]
     * with a per-URI read grant instead, and the session, root and Shizuku installers all read the
     * file through this app. What it did do is let any other app on the device read every APK sitting
     * in the cache on Android 7 and 8, where the platform doesn't separate app data directories by
     * SELinux category the way it has since Android 9.
     */
    fun getReleaseFile(context: Context, cacheFileName: String): File {
        return resolveInDir(ensureCacheDir(context, RELEASE_DIR), cacheFileName)
    }

    fun getReleaseUri(context: Context, cacheFileName: String): Uri {
        val file = getReleaseFile(context, cacheFileName)
        val packageInfo = context.packageManager.getPackageInfoCompat(
            packageName = context.packageName,
            flags = PackageManager.GET_PROVIDERS,
        )
        val authority =
            packageInfo?.providers?.find { it.name == Provider::class.java.name }!!.authority
        return Uri.Builder()
            .scheme("content")
            .authority(authority)
            .encodedPath(file.path.drop(context.cacheDir.path.length))
            .build()
    }

    fun getTemporaryFile(context: Context): File {
        return File(ensureCacheDir(context, TEMP_DIR), UUID.randomUUID().toString())
    }

    /** What a cache directory keeps: files untouched for [maxAge] go, and so does the oldest of the rest
     *  once the directory holds more than [maxBytes]. */
    private class Limit(val name: String, val maxAge: Duration, val maxBytes: Long = Long.MAX_VALUE)

    fun cleanup(context: Context) {
        thread {
            cleanup(
                context,
                Limit(IMAGES_DIR, 7.days),
                // The indexes stay: each is the base of the next diff. Stale ones are RepoCatalogue's to
                // remove, which knows which repositories are still there. Past the size, a repository
                // whose index goes is only downloaded whole again at its next sync.
                Limit(INDEX_DIR, Duration.INFINITE, INDEX_MAX_BYTES),
                Limit(PARTIAL_DIR, 1.days, PARTIAL_MAX_BYTES),
                Limit(RELEASE_DIR, 1.days, RELEASE_MAX_BYTES),
                Limit(TEMP_DIR, 1.hours, TEMP_MAX_BYTES),
            )
        }
    }

    private fun cleanup(context: Context, vararg limits: Limit) {
        val knownNames = limits.asSequence().map { it.name }.toSet()
        val now = System.currentTimeMillis()
        val files = context.cacheDir.listFiles().orEmpty()
        // Not what was touched a moment ago: a merge of an index or the reading of an icon in progress
        // keeps its temporary file here.
        files.asSequence()
            .filter { it.name !in knownNames && now - it.lastModified() > UNKNOWN_MIN_AGE.inWholeMilliseconds }
            .forEach {
                if (it.isDirectory) {
                    cleanupDir(it, Duration.ZERO)
                    it.delete()
                } else {
                    it.delete()
                }
            }
        limits.forEach { limit ->
            val file = File(context.cacheDir, limit.name)
            if (file.exists()) {
                if (file.isDirectory) {
                    cleanupDir(file, limit.maxAge)
                    trimToSize(file, limit.maxBytes)
                } else {
                    file.delete()
                }
            }
        }
    }

    /**
     * Deletes the oldest files under [dir], by last change, until what is left fits in [maxBytes]. The
     * newest file always stays: it is the one being worked on, an APK about to be installed.
     */
    internal fun trimToSize(dir: File, maxBytes: Long) {
        val files = dir.walkTopDown().filter { it.isFile }.sortedBy { it.lastModified() }.toList()
        var total = files.sumOf { it.length() }
        for (file in files.dropLast(1)) {
            if (total <= maxBytes) return
            val size = file.length()
            if (file.delete()) total -= size
        }
    }

    private fun cleanupDir(dir: File, duration: Duration) {
        dir.listFiles()?.forEach {
            val older = duration <= Duration.ZERO || run {
                val olderThan = System.currentTimeMillis() / 1000L - duration.inWholeSeconds
                try {
                    val stat = Os.lstat(it.path)
                    stat.st_atime < olderThan
                } catch (e: Exception) {
                    false
                }
            }
            if (older) {
                if (it.isDirectory) {
                    cleanupDir(it, duration)
                    if (it.isDirectory) {
                        it.delete()
                    }
                } else {
                    it.delete()
                }
            }
        }
    }

    class Provider : ContentProvider() {
        companion object {
            private val defaultColumns = arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)
        }

        /**
         * The release file [uri] points at. The path is resolved and then checked to really sit
         * directly inside the releases directory: a `..` segment in the URI would otherwise walk out
         * of the cache and hand out (or overwrite) any file the app itself can reach, which is worth
         * refusing even though this provider isn't exported: a granted URI permission is per-URI, and
         * the receiving app should never be able to widen it by editing the path.
         */
        private fun getFileAndTypeForUri(uri: Uri): Pair<File, String> {
            if (uri.pathSegments?.firstOrNull() != RELEASE_DIR) throw SecurityException()
            val cacheDir = context?.cacheDir ?: throw SecurityException()
            val path = uri.encodedPath ?: throw SecurityException()
            val file = runCatching { File(cacheDir, path).canonicalFile }.getOrNull()
                ?: throw SecurityException()
            val releasesDir = runCatching { File(cacheDir, RELEASE_DIR).canonicalFile }.getOrNull()
                ?: throw SecurityException()
            if (file.parentFile != releasesDir) throw SecurityException()
            return Pair(file, "application/vnd.android.package-archive")
        }

        override fun onCreate(): Boolean = true

        override fun query(
            uri: Uri,
            projection: Array<String>?,
            selection: String?,
            selectionArgs: Array<out String>?,
            sortOrder: String?,
        ): Cursor {
            val file = getFileAndTypeForUri(uri).first
            val columns = (projection ?: defaultColumns).mapNotNull {
                when (it) {
                    OpenableColumns.DISPLAY_NAME -> Pair(it, file.name)
                    OpenableColumns.SIZE -> Pair(it, file.length())
                    else -> null
                }
            }.unzip()
            return MatrixCursor(columns.first.toTypedArray()).apply {
                addRow(
                    columns.second.toTypedArray(),
                )
            }
        }

        override fun getType(uri: Uri): String = getFileAndTypeForUri(uri).second

        private val unsupported: Nothing
            get() = throw UnsupportedOperationException()

        override fun insert(uri: Uri, contentValues: ContentValues?): Uri = unsupported
        override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int =
            unsupported

        override fun update(
            uri: Uri,
            contentValues: ContentValues?,
            selection: String?,
            selectionArgs: Array<out String>?,
        ): Int = unsupported

        override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor? {
            val openMode = when (mode) {
                "r" -> ParcelFileDescriptor.MODE_READ_ONLY
                "w", "wt" ->
                    ParcelFileDescriptor.MODE_WRITE_ONLY or ParcelFileDescriptor.MODE_CREATE or
                        ParcelFileDescriptor.MODE_TRUNCATE

                "wa" ->
                    ParcelFileDescriptor.MODE_WRITE_ONLY or ParcelFileDescriptor.MODE_CREATE or
                        ParcelFileDescriptor.MODE_APPEND

                "rw" -> ParcelFileDescriptor.MODE_READ_WRITE or ParcelFileDescriptor.MODE_CREATE
                "rwt" ->
                    ParcelFileDescriptor.MODE_READ_WRITE or ParcelFileDescriptor.MODE_CREATE or
                        ParcelFileDescriptor.MODE_TRUNCATE

                else -> throw IllegalArgumentException()
            }
            val file = getFileAndTypeForUri(uri).first
            return ParcelFileDescriptor.open(file, openMode)
        }
    }
}
