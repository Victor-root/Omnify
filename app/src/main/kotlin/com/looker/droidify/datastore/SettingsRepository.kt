package com.looker.droidify.datastore

import com.looker.droidify.datastore.model.AutoSync
import com.looker.droidify.datastore.model.BackgroundStyle
import com.looker.droidify.datastore.model.HomeTabsStyle
import com.looker.droidify.datastore.model.InstallerType
import com.looker.droidify.datastore.model.LegacyInstallerComponent
import com.looker.droidify.datastore.model.ProxyType
import com.looker.droidify.datastore.model.SortOrder
import com.looker.droidify.datastore.model.Theme
import com.looker.droidify.datastore.model.TranslationEngine
import com.looker.droidify.external.PrereleaseMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.*
import kotlin.time.Duration

interface SettingsRepository {

    val data: Flow<Settings>

    suspend fun getInitial(): Settings

    /** Overwrites every backed-up-and-restorable field of the current settings with [settings] in one
     *  atomic edit. Used exclusively by [com.looker.droidify.data.backup.BackupRepository] during a
     *  restore; the caller decides which fields of [settings] were actually selected for restore before
     *  calling this (e.g. by copying over an already-current favourites/enabledRepoIds if those
     *  categories were left unchecked). */
    suspend fun applySettings(settings: Settings)

    suspend fun setLanguage(language: String)

    suspend fun enableIncompatibleVersion(enable: Boolean)

    suspend fun enableNotifyUpdates(enable: Boolean)

    suspend fun setTheme(theme: Theme)

    suspend fun setDynamicTheme(enable: Boolean)

    suspend fun setThemeColor(color: Int)

    suspend fun setEdgeToEdge(enable: Boolean)

    suspend fun setBackgroundStyle(style: BackgroundStyle)

    suspend fun setInstallerType(installerType: InstallerType)

    suspend fun setLegacyInstallerComponent(component: LegacyInstallerComponent?)

    suspend fun setAutoUpdate(allow: Boolean)

    suspend fun setAutoSync(autoSync: AutoSync)

    suspend fun setSyncInterval(interval: Duration)

    suspend fun setSortOrder(sortOrder: SortOrder)

    suspend fun setProxyType(proxyType: ProxyType)

    suspend fun setProxyHost(proxyHost: String)

    suspend fun setProxyPort(proxyPort: Int)

    suspend fun setCleanUpInterval(interval: Duration)

    suspend fun setRbLogLastModified(date: Date)

    suspend fun updateLastModifiedDownloadStats(date: Date)

    suspend fun setHomeScreenSwiping(value: Boolean)

    suspend fun setShowDeviceApps(value: Boolean)

    suspend fun setShowSystemApps(value: Boolean)

    suspend fun setHomeTabsStyle(style: HomeTabsStyle)

    /** Null goes back to Omnify's own arrangement. */
    suspend fun setExploreCarousels(keys: List<String>?)

    suspend fun setTvOnly(value: Boolean)

    suspend fun toggleFavourites(packageName: String)

    suspend fun toggleHidden(packageName: String)

    suspend fun toggleRepoSectionCollapsed(sectionKey: String)

    suspend fun setRepoEnabled(repoId: Int, enabled: Boolean)

    fun getEnabledRepoIds(): Flow<Set<Int>>

    suspend fun isRepoEnabled(repoId: Int): Boolean

    suspend fun setDeleteApkOnInstall(enable: Boolean)

    suspend fun setShowDiagnosticsButton(show: Boolean)

    suspend fun setPlayStoreInstallSource(enable: Boolean)

    suspend fun toggleOmnifyInstallSource(packageName: String)

    suspend fun setDownloadStatisticsEnabled(enabled: Boolean)

    suspend fun clearDownloadStatsLastModified()

    suspend fun setRBLogsEnabled(enabled: Boolean)

    suspend fun clearRbLogLastModified()

    suspend fun setGithubToken(token: String)

    suspend fun setTranslationEngine(engine: TranslationEngine)

    suspend fun setLibreTranslateUrl(url: String)

    suspend fun setLibreTranslateApiKey(key: String)

    suspend fun setAutoTranslate(enable: Boolean)

    suspend fun setReadmeJavaScriptEnabled(enable: Boolean)

    suspend fun setSplitViewEnabled(enable: Boolean)

    suspend fun setAccentMatchesAppIcon(enable: Boolean)

    suspend fun setConfirmBadgeAdd(enable: Boolean)

    /** Follows [source] for [packageName]'s updates (see [Settings.followedSources]). */
    suspend fun setFollowedSource(packageName: String, source: String)

    /** Sets what an app's pre-releases do when it has no choice of its own (see [Settings.defaultPrereleases]). */
    suspend fun setDefaultPrereleases(mode: PrereleaseMode)

    /** Sets [packageName]'s own pre-release choice in the catalogue (see [Settings.cataloguePrereleases]). */
    suspend fun setCataloguePrereleases(packageName: String, mode: PrereleaseMode)

    /** Drops every catalogue app's own pre-release choice, so that all of them follow the default one. */
    suspend fun clearCataloguePrereleases()
}

inline fun <T> SettingsRepository.get(crossinline block: suspend Settings.() -> T): Flow<T> {
    return data.map(block).distinctUntilChanged()
}

/**
 * The packages kept on Omnify as their install source, or null when no per-app choice is offered, which
 * is whenever the installer in use can't set an install source or Google Play isn't the default one.
 */
fun SettingsRepository.installSourceChoice(): Flow<Set<String>?> = get {
    if (installerType.canSetInstallSource && playStoreInstallSource) omnifyInstallSourceApps else null
}

/** Picks a fixed accent colour, which also ends the wallpaper-following one if that was in use. */
suspend fun SettingsRepository.chooseAccentColor(color: Int) {
    if (data.first().dynamicTheme) setDynamicTheme(false)
    setThemeColor(color)
}
