package com.looker.droidify.utility.diagnostics

import android.content.Context
import com.looker.droidify.BuildConfig
import java.io.File

/**
 * What the app holds on the device's storage, by folder, written to the [DiagnosticLog]: to tell where
 * the space of an installed build went, and how fast it grows from one report to the next. Nothing
 * happens outside the builds that keep that log.
 */
object StorageReport {

    fun log(context: Context, reason: String) {
        if (!BuildConfig.DIAGNOSTICS) return
        val folders = buildList {
            context.cacheDir.listFiles().orEmpty().forEach { add("cache/${it.name}" to it) }
            context.filesDir.listFiles().orEmpty().forEach { add("files/${it.name}" to it) }
            context.getDatabasePath("x").parentFile?.listFiles().orEmpty().forEach { add("databases/${it.name}" to it) }
            context.noBackupFilesDir.listFiles().orEmpty().forEach { add("no_backup/${it.name}" to it) }
            File(context.cacheDir.parentFile, "app_webview").takeIf { it.exists() }?.let { add("app_webview" to it) }
            context.externalCacheDir?.let { add("external cache" to it) }
            context.getExternalFilesDir(null)?.let { add("external files" to it) }
        }.map { (name, file) -> name to file.sizeInBytes() }
        val total = folders.sumOf { it.second }
        val biggest = folders.sortedByDescending { it.second }.take(BIGGEST).joinToString { (name, bytes) ->
            "$name ${bytes.inMegabytes()}"
        }
        val free = context.cacheDir.usableSpace
        DiagnosticLog.log("Storage $reason: ${total.inMegabytes()} used, ${free.inMegabytes()} free. $biggest")
    }

    private fun File.sizeInBytes(): Long = if (isFile) length() else walkTopDown().filter { it.isFile }.sumOf { it.length() }

    private fun Long.inMegabytes() = "${this / (1024 * 1024)} MB"

    private const val BIGGEST = 8
}
