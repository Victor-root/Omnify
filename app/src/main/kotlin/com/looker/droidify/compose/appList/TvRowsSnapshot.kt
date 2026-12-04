package com.looker.droidify.compose.appList

import android.content.Context
import com.looker.droidify.data.model.AppMinimal
import com.looker.droidify.data.model.FilePath
import com.looker.droidify.data.model.PackageName
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * The TV home's rows as they were last built, kept on disk so the next cold start shows them at once
 * and rebuilds them behind: on a slow television the build is a series of queries that takes long
 * enough for the home to sit on its loader at every start, though the catalogue was there all along.
 * What was shown is only a stand-in until the rebuilt rows replace it, so a change since (a repository
 * switched off, an app hidden) is out of date for the length of that build and no longer.
 */
internal class TvRowsSnapshot(context: Context) {
    private val file = File(context.filesDir, FILE_NAME)

    /** The [rows] shown and, among them, the [categoryRows] the rebuild keeps in place while it runs. */
    class Rows(val rows: List<AppRow>, val categoryRows: List<AppRow>)

    suspend fun load(): Rows? = withContext(Dispatchers.IO) {
        runCatching {
            val stored = json.decodeFromString<StoredRows>(file.readText())
            Rows(stored.rows.map { it.toRow() }, stored.categoryRows.map { it.toRow() })
        }.getOrNull()
    }

    suspend fun save(rows: List<AppRow>, categoryRows: List<AppRow>) = withContext(Dispatchers.IO) {
        runCatching {
            val text = json.encodeToString(StoredRows(rows.map(::StoredRow), categoryRows.map(::StoredRow)))
            // Written beside and renamed over, so a start cut short never leaves half a file to read.
            val pending = File(file.path + ".tmp")
            pending.writeText(text)
            pending.renameTo(file)
        }
    }

    @Serializable
    private class StoredRows(val rows: List<StoredRow>, val categoryRows: List<StoredRow>)

    @Serializable
    private class StoredRow(val name: String, val apps: List<StoredApp>) {
        constructor(row: AppRow) : this(row.name, row.apps.map(::StoredApp))

        fun toRow() = AppRow(name, apps.map { it.toApp() })
    }

    @Serializable
    private class StoredApp(
        val appId: Long,
        val packageName: String,
        val name: String,
        val summary: String?,
        val icon: String?,
        val suggestedVersion: String,
    ) {
        constructor(app: AppMinimal) : this(
            app.appId,
            app.packageName.name,
            app.name,
            app.summary,
            app.icon?.path,
            app.suggestedVersion,
        )

        fun toApp() = AppMinimal(
            appId = appId,
            packageName = PackageName(packageName),
            name = name,
            summary = summary,
            icon = icon?.let { FilePath(it) },
            suggestedVersion = suggestedVersion,
        )
    }

    private companion object {
        const val FILE_NAME = "tv_home_rows.json"
        val json = Json { ignoreUnknownKeys = true }
    }
}
