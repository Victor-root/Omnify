package com.looker.droidify.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import com.looker.droidify.data.local.model.AntiFeatureAppRelation
import com.looker.droidify.data.local.model.AntiFeatureEntity
import com.looker.droidify.data.local.model.AntiFeatureRepoRelation
import com.looker.droidify.data.local.model.AppEntity
import com.looker.droidify.data.local.model.AuthorEntity
import com.looker.droidify.data.local.model.CategoryAppRelation
import com.looker.droidify.data.local.model.CategoryEntity
import com.looker.droidify.data.local.model.CategoryRepoRelation
import com.looker.droidify.data.local.model.DonateEntity
import com.looker.droidify.data.local.model.GraphicEntity
import com.looker.droidify.data.local.model.LinksEntity
import com.looker.droidify.data.local.model.LocalizedAppDescriptionEntity
import com.looker.droidify.data.local.model.LocalizedAppIconEntity
import com.looker.droidify.data.local.model.LocalizedAppNameEntity
import com.looker.droidify.data.local.model.LocalizedAppSummaryEntity
import com.looker.droidify.data.local.model.LocalizedRepoDescriptionEntity
import com.looker.droidify.data.local.model.LocalizedRepoIconEntity
import com.looker.droidify.data.local.model.LocalizedRepoNameEntity
import com.looker.droidify.data.local.model.MirrorEntity
import com.looker.droidify.data.local.model.RepoEntity
import com.looker.droidify.data.local.model.ScreenshotEntity
import com.looker.droidify.data.local.model.VersionEntity
import com.looker.droidify.data.local.model.antiFeatureEntity
import com.looker.droidify.data.local.model.appEntity
import com.looker.droidify.data.local.model.authorEntity
import com.looker.droidify.data.local.model.categoryEntity
import com.looker.droidify.data.local.model.donateEntity
import com.looker.droidify.data.local.model.linkEntity
import com.looker.droidify.data.local.model.localizedGraphics
import com.looker.droidify.data.local.model.localizedScreenshots
import com.looker.droidify.data.local.model.mirrorEntity
import com.looker.droidify.data.local.model.repoEntity
import com.looker.droidify.data.local.model.versionEntities
import com.looker.droidify.data.model.Fingerprint
import com.looker.droidify.sync.v2.model.IndexV2
import com.looker.droidify.sync.v2.model.LocalizedIcon
import com.looker.droidify.sync.v2.model.LocalizedString

/** Max package names per IN(...) lookup. SQLite allows 999 host parameters per statement on older
 *  Android (pre-3.32); one slot is taken by repoId, so stay safely below that. */
private const val MAX_IN_CLAUSE_VARIABLES = 900

/** Rows written between two progress reports. */
private const val ROWS_PER_STEP = 2000

/** How far saving an index has come once its authors, then its apps are in, then once the rest is ready to
 *  be written, row by row: the shares of the time each takes (measured on a Galaxy A32). */
private const val AUTHORS_SAVED = 0.1f
private const val APPS_SAVED = 0.23f
private const val DATA_READY = 0.31f

@Dao
interface IndexDao {

    @Transaction
    suspend fun insertIndex(
        fingerprint: Fingerprint,
        index: IndexV2,
        expectedRepoId: Int = 0,
        onProgress: (Float) -> Unit = {},
    ) {
        // The index's own "repo.address" field is the repo author's self-declared canonical URL, which
        // often differs harmlessly from the address the user actually configured (e.g. NanoDroid's index
        // declares "www.nanolx.org" while the repo is set up as plain "nanolx.org"). Blindly adopting it
        // here used to silently rewrite the stored address on every sync, which broke anything keyed on
        // it — in particular the curated repo icon lookup, which stopped matching the moment the address
        // changed and fell back to whatever generic icon the index happens to ship. The configured
        // address (and the URL we actually fetch from) must stay exactly what the user set up; the
        // index's own address is already preserved separately as the primary mirror.
        val existingAddress = existingRepoAddress(expectedRepoId)
        val repo = index.repo.repoEntity(id = expectedRepoId, fingerprint = fingerprint).let { entity ->
            if (existingAddress != null) {
                entity.copy(address = existingAddress, webBaseUrl = existingAddress)
            } else {
                entity
            }
        }
        val repoId = upsertRepo(repo)
        insertRepoScopeData(repoId, index)

        val packageEntries = index.packages.entries.toList()

        val authorIdsByAuthor = mutableMapOf<AuthorEntity, Int>()
        packageEntries.asSequence()
            .map { it.value.metadata.authorEntity() }
            .distinct()
            .forEach { author ->
                val id = upsertAuthor(author)
                authorIdsByAuthor[author] = id
            }

        onProgress(AUTHORS_SAVED)

        val appEntities = packageEntries.map { (packageName, packages) ->
            val authorId = authorIdsByAuthor[packages.metadata.authorEntity()]!!
            packages.metadata.appEntity(
                packageName = packageName,
                repoId = repoId,
                authorId = authorId,
            )
        }

        val packageNames = packageEntries.map { it.key }
        // SQLite caps host parameters per statement at 999 on older Android (pre-3.32, e.g. Android 11).
        // A large repo (F-Droid ships thousands of apps) would blow past that in a single IN(...) lookup
        // and the whole sync would fail, so resolve the existing ids in chunks.
        val existing = packageNames.chunked(MAX_IN_CLAUSE_VARIABLES).flatMap { chunk ->
            appIdsByPackageNames(repoId, chunk)
        }
        val existingIdByPackage = mutableMapOf<String, Int>().apply {
            existing.forEach { put(it.packageName, it.id) }
        }

        // Carry over each existing app's real id before upserting it. Without it, the entity's id
        // stays at the AppEntity default (0), so the INSERT half of @Upsert conflicts on the
        // (packageName, repoId) unique index rather than the primary key — a constraint @Upsert's
        // generated fallback doesn't recognize, so it throws instead of falling back to an UPDATE,
        // aborting this whole @Transaction (repo metadata, other apps, everything) on EVERY resync of
        // an app that was already in the catalogue. Only a repo's very first sync (nothing to update
        // yet) was ever unaffected.
        val toUpdate = appEntities.mapNotNull { entity ->
            existingIdByPackage[entity.packageName]?.let { id -> entity.copy(id = id) }
        }
        val toInsert = appEntities.filter { !existingIdByPackage.containsKey(it.packageName) }

        if (toUpdate.isNotEmpty()) upsertApps(toUpdate)
        val insertedIds: Map<String, Int> = if (toInsert.isNotEmpty()) {
            val result = insertApps(toInsert)
            toInsert.mapIndexed { idx, entity -> entity.packageName to result[idx].toInt() }.toMap()
        } else {
            emptyMap()
        }

        val appIdByPackage: Map<String, Int> = existingIdByPackage + insertedIds

        onProgress(APPS_SAVED)

        // The index is the repository's whole catalogue, so what it no longer lists goes: an app it
        // dropped, and whatever an app it still lists has lost (a category, a version, a screenshot...).
        // Each app's data used to be only ever added to, so a category taken off an app kept it listed
        // there for good.
        val kept = appIdByPackage.values.toHashSet()
        appIdsOfRepo(repoId).filter { it !in kept }
            .chunked(MAX_IN_CLAUSE_VARIABLES)
            .forEach { deleteApps(it) }
        clearAppData(repoId)

        val allVersions = mutableListOf<VersionEntity>()
        val allAntiFeatureAppRelations = mutableListOf<AntiFeatureAppRelation>()
        val allCategoryAppRelations = mutableListOf<CategoryAppRelation>()

        val allAppNames = mutableListOf<LocalizedAppNameEntity>()
        val allAppSummaries = mutableListOf<LocalizedAppSummaryEntity>()
        val allAppDescriptions = mutableListOf<LocalizedAppDescriptionEntity>()
        val allAppIcons = mutableListOf<LocalizedAppIconEntity>()

        val allLinks = mutableListOf<LinksEntity>()
        val allScreenshots = mutableListOf<ScreenshotEntity>()
        val allGraphics = mutableListOf<GraphicEntity>()
        val allDonations = mutableListOf<DonateEntity>()

        packageEntries.forEach { (packageName, packages) ->
            val appId = appIdByPackage.getValue(packageName)
            val metadata = packages.metadata

            val versionsMap = packages.versionEntities(appId)
            allVersions += versionsMap.keys
            allAntiFeatureAppRelations += versionsMap.values.flatten()

            allCategoryAppRelations += metadata.categories.map { CategoryAppRelation(appId, it) }

            // metadata.name is a non-null empty map (not null) whenever an index entry declares no
            // name anywhere, so the old `?:` fallback (only triggers on null) never caught that case
            // and left the app with zero rows in localized_app_name — crashing every query that reads
            // it (its "name" column is declared non-null). ifEmpty catches null-mapped-to-emptyList too.
            allAppNames += metadata.name?.localizedAppName(appId).orEmpty()
                .ifEmpty { listOf(LocalizedAppNameEntity(appId, locale = "en-US", name = packageName)) }
            metadata.summary?.localizedAppSummary(appId)?.let { allAppSummaries += it }
            metadata.description?.localizedAppDescription(appId)?.let { allAppDescriptions += it }
            metadata.icon?.localizedAppIcon(appId)?.let { allAppIcons += it }

            metadata.linkEntity(appId)?.let { allLinks += it }
            metadata.screenshots?.localizedScreenshots(appId)?.let { allScreenshots += it }
            metadata.localizedGraphics(appId)?.let { allGraphics += it }
            metadata.donateEntity(appId)?.let { allDonations += it }
        }

        val rows = listOf(
            allVersions, allAntiFeatureAppRelations, allCategoryAppRelations, allAppNames, allAppSummaries,
            allAppDescriptions, allAppIcons, allLinks, allScreenshots, allGraphics, allDonations,
        ).sumOf { it.size }
        var saved = 0
        // A part at a time, for the progress only: all of it is written in this one transaction.
        suspend fun <T> List<T>.save(insert: suspend (List<T>) -> Unit) = chunked(ROWS_PER_STEP).forEach { part ->
            onProgress(DATA_READY + (1f - DATA_READY) * saved / rows)
            insert(part)
            saved += part.size
        }

        allVersions.save(::insertVersions)
        allAntiFeatureAppRelations.save(::insertAntiFeatureAppRelation)
        allCategoryAppRelations.save(::insertCategoryAppRelation)
        allAppNames.save(::insertLocalizedAppNames)
        allAppSummaries.save(::insertLocalizedAppSummaries)
        allAppDescriptions.save(::insertLocalizedAppDescriptions)
        allAppIcons.save(::insertLocalizedAppIcons)
        allLinks.save(::insertLinks)
        allScreenshots.save(::insertScreenshots)
        allGraphics.save(::insertGraphics)
        allDonations.save(::insertDonate)
    }

    /** The address currently stored for [repoId] (before this sync's upsert), or null when the repo
     *  doesn't exist yet. Used to keep the user-configured address stable across resyncs. */
    @Query("SELECT address FROM repository WHERE id = :repoId")
    suspend fun existingRepoAddress(repoId: Int): String?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertRepo(repoEntity: RepoEntity): Long

    @Update(onConflict = OnConflictStrategy.REPLACE)
    suspend fun updateRepo(repoEntity: RepoEntity)

    @Transaction
    suspend fun upsertRepo(repoEntity: RepoEntity): Int {
        val id = insertRepo(repoEntity)
        return if (id == -1L) {
            repoEntity.also { updateRepo(it) }.id
        } else {
            id.toInt()
        }
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMirror(mirrors: List<MirrorEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAntiFeatures(antiFeatures: List<AntiFeatureEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAntiFeatureRepoRelation(crossRef: List<AntiFeatureRepoRelation>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategoryRepoRelation(crossRef: List<CategoryRepoRelation>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertApp(appEntity: AppEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertApps(apps: List<AppEntity>): List<Long>

    @Upsert
    suspend fun upsertApp(appEntity: AppEntity)

    @Upsert
    suspend fun upsertApps(apps: List<AppEntity>)

    @Query("SELECT id FROM app WHERE packageName = :packageName AND repoId = :repoId LIMIT 1")
    suspend fun appIdByPackageName(repoId: Int, packageName: String): Int?

    @Query("SELECT id, packageName FROM app WHERE repoId = :repoId AND packageName IN (:packageNames)")
    suspend fun appIdsByPackageNames(repoId: Int, packageNames: List<String>): List<AppIdPackage>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAuthor(authorEntity: AuthorEntity): Long

    @Query(
        """
        SELECT id FROM author
        WHERE
            (:email IS NULL AND email IS NULL OR email = :email) AND
            (:name IS NULL AND name IS NULL OR name = :name COLLATE NOCASE) AND
            (:website IS NULL AND website IS NULL OR website = :website COLLATE NOCASE)
        LIMIT 1
        """,
    )
    suspend fun authorId(
        email: String?,
        name: String?,
        website: String?,
    ): Int?

    @Transaction
    suspend fun upsertAuthor(authorEntity: AuthorEntity): Int {
        val id = insertAuthor(authorEntity)
        return if (id == -1L) {
            authorId(
                email = authorEntity.email,
                name = authorEntity.name,
                website = authorEntity.website,
            )!!
        } else {
            id.toInt()
        }
    }

    @Query("SELECT id FROM app WHERE repoId = :repoId")
    suspend fun appIdsOfRepo(repoId: Int): List<Int>

    @Query("DELETE FROM app WHERE id IN (:ids)")
    suspend fun deleteApps(ids: List<Int>)

    /** Empties what each app of [repoId] holds besides its own row, for the index to write it afresh. */
    @Transaction
    suspend fun clearAppData(repoId: Int) {
        clearCategoryAppRelations(repoId)
        clearAntiFeatureAppRelations(repoId)
        clearVersions(repoId)
        clearAppNames(repoId)
        clearAppSummaries(repoId)
        clearAppDescriptions(repoId)
        clearAppIcons(repoId)
        clearLinks(repoId)
        clearScreenshots(repoId)
        clearGraphics(repoId)
        clearDonations(repoId)
    }

    @Query("DELETE FROM category_app_relation WHERE id IN (SELECT id FROM app WHERE repoId = :repoId)")
    suspend fun clearCategoryAppRelations(repoId: Int)

    @Query("DELETE FROM anti_features_app_relation WHERE appId IN (SELECT id FROM app WHERE repoId = :repoId)")
    suspend fun clearAntiFeatureAppRelations(repoId: Int)

    @Query("DELETE FROM version WHERE appId IN (SELECT id FROM app WHERE repoId = :repoId)")
    suspend fun clearVersions(repoId: Int)

    @Query("DELETE FROM localized_app_name WHERE appId IN (SELECT id FROM app WHERE repoId = :repoId)")
    suspend fun clearAppNames(repoId: Int)

    @Query("DELETE FROM localized_app_summary WHERE appId IN (SELECT id FROM app WHERE repoId = :repoId)")
    suspend fun clearAppSummaries(repoId: Int)

    @Query("DELETE FROM localized_app_description WHERE appId IN (SELECT id FROM app WHERE repoId = :repoId)")
    suspend fun clearAppDescriptions(repoId: Int)

    @Query("DELETE FROM localized_app_icon WHERE appId IN (SELECT id FROM app WHERE repoId = :repoId)")
    suspend fun clearAppIcons(repoId: Int)

    @Query("DELETE FROM link WHERE appId IN (SELECT id FROM app WHERE repoId = :repoId)")
    suspend fun clearLinks(repoId: Int)

    @Query("DELETE FROM screenshot WHERE appId IN (SELECT id FROM app WHERE repoId = :repoId)")
    suspend fun clearScreenshots(repoId: Int)

    @Query("DELETE FROM graphic WHERE appId IN (SELECT id FROM app WHERE repoId = :repoId)")
    suspend fun clearGraphics(repoId: Int)

    @Query("DELETE FROM donate WHERE appId IN (SELECT id FROM app WHERE repoId = :repoId)")
    suspend fun clearDonations(repoId: Int)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertScreenshots(screenshotEntity: List<ScreenshotEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLink(linksEntity: LinksEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGraphics(graphicEntity: List<GraphicEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDonate(donateEntity: List<DonateEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVersions(versions: List<VersionEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategoryAppRelation(crossRef: List<CategoryAppRelation>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAntiFeatureAppRelation(crossRef: List<AntiFeatureAppRelation>)

    @Transaction
    suspend fun insertLocalizedRepoData(
        names: List<LocalizedRepoNameEntity>,
        descriptions: List<LocalizedRepoDescriptionEntity>,
        icons: List<LocalizedRepoIconEntity>?,
    ) {
        if (names.isNotEmpty()) insertLocalizedRepoNames(names)
        if (descriptions.isNotEmpty()) insertLocalizedRepoDescription(descriptions)
        if (!icons.isNullOrEmpty()) insertLocalizedRepoIcons(icons)
    }

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLocalizedRepoNames(names: List<LocalizedRepoNameEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLocalizedRepoDescription(descriptions: List<LocalizedRepoDescriptionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLocalizedRepoIcons(icons: List<LocalizedRepoIconEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLocalizedAppNames(names: List<LocalizedAppNameEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLocalizedAppSummaries(summaries: List<LocalizedAppSummaryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLocalizedAppDescriptions(descriptions: List<LocalizedAppDescriptionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLocalizedAppIcons(icons: List<LocalizedAppIconEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLinks(links: List<LinksEntity>)

    @Transaction
    suspend fun insertRepoScopeData(repoId: Int, index: IndexV2) {
        val antiFeatures = index.repo.antiFeatures.flatMap { (tag, feature) ->
            feature.antiFeatureEntity(tag)
        }
        val antiFeatureRepoRelations = antiFeatures.map { AntiFeatureRepoRelation(repoId, it.tag) }
        if (antiFeatures.isNotEmpty()) insertAntiFeatures(antiFeatures)
        if (antiFeatureRepoRelations.isNotEmpty()) {
            insertAntiFeatureRepoRelation(
                antiFeatureRepoRelations,
            )
        }

        val categories = index.repo.categories.flatMap { (defaultName, category) ->
            category.categoryEntity(defaultName)
        }
        val categoryRepoRelations = categories.map { CategoryRepoRelation(repoId, it.defaultName) }
        if (categories.isNotEmpty()) insertCategories(categories)
        if (categoryRepoRelations.isNotEmpty()) insertCategoryRepoRelation(categoryRepoRelations)

        val mirrors = index.repo.mirrors.map { it.mirrorEntity(repoId) }
        if (mirrors.isNotEmpty()) insertMirror(mirrors)

        insertLocalizedRepoData(
            names = index.repo.name.localizedRepoName(repoId),
            descriptions = index.repo.description.localizedRepoDescription(repoId),
            icons = index.repo.icon?.localizedRepoIcon(repoId),
        )
    }
}

fun LocalizedString.localizedRepoName(repoId: Int) =
    map { LocalizedRepoNameEntity(repoId, it.key, it.value) }

fun LocalizedString.localizedRepoDescription(repoId: Int) =
    map { LocalizedRepoDescriptionEntity(repoId, it.key, it.value.replace("\n", "<br/>")) }

fun LocalizedIcon.localizedRepoIcon(repoId: Int) =
    map { LocalizedRepoIconEntity(repoId, it.key, it.value) }

fun LocalizedString.localizedAppName(appId: Int) =
    map { LocalizedAppNameEntity(appId, it.key, it.value) }

fun LocalizedString.localizedAppSummary(appId: Int) =
    map { LocalizedAppSummaryEntity(appId, it.key, it.value) }

fun LocalizedString.localizedAppDescription(appId: Int) =
    map { LocalizedAppDescriptionEntity(appId, it.key, it.value.replace("\n", "<br/>")) }

fun LocalizedIcon.localizedAppIcon(appId: Int) =
    map { LocalizedAppIconEntity(appId, it.key, it.value) }

data class AppIdPackage(
    val id: Int,
    val packageName: String,
)
