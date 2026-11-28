package com.looker.droidify.datastore

import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.looker.droidify.datastore.model.AutoSync
import com.looker.droidify.datastore.model.BackgroundStyle
import com.looker.droidify.datastore.model.HomeTabsStyle
import com.looker.droidify.datastore.model.InstallerType
import com.looker.droidify.datastore.model.LegacyInstallerComponent
import com.looker.droidify.datastore.model.ProxyPreference
import com.looker.droidify.datastore.model.ProxyType
import com.looker.droidify.datastore.model.SortOrder
import com.looker.droidify.datastore.model.Theme
import com.looker.droidify.datastore.model.TranslationEngine
import com.looker.droidify.external.PrereleaseMode
import com.looker.droidify.utility.common.extension.updateAsMutable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.*
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalTime::class)
class PreferenceSettingsRepository(
    private val dataStore: DataStore<Preferences>,
    /** The backdrop until the person picks one: it differs by device (see DatastoreModule). */
    private val defaultBackgroundStyle: BackgroundStyle = BackgroundStyle.DUNES,
    /** Whether the home starts on apps made for TV until the person says otherwise: on a television. */
    private val defaultTvOnly: Boolean = false,
) : SettingsRepository {

    override val data: Flow<Settings> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                Log.e("PreferencesSettingsRepository", "Error reading preferences.", exception)
            } else {
                throw exception
            }
        }.map(::sharedSettings)

    /**
     * The last [mapSettings] result, with the [Preferences] instance it was read from. Every collector of
     * [data] receives that same instance for one DataStore emission (it can no longer change once
     * emitted), so they all share one mapping instead of each re-reading every key and re-decoding
     * [FAVOURITED_AT]. Two threads racing here at worst map the same emission twice.
     */
    @Volatile
    private var lastMapped: Pair<Preferences, Settings>? = null

    private fun sharedSettings(preferences: Preferences): Settings {
        lastMapped?.let { (source, settings) -> if (source === preferences) return settings }
        return mapSettings(preferences).also { lastMapped = preferences to it }
    }

    override suspend fun getInitial(): Settings {
        return data.first()
    }

    override suspend fun applySettings(settings: Settings) {
        dataStore.edit {
            it.setting(settings)
        }
    }

    override suspend fun setLanguage(language: String) =
        LANGUAGE.update(language)

    override suspend fun enableIncompatibleVersion(enable: Boolean) =
        INCOMPATIBLE_VERSIONS.update(enable)

    override suspend fun enableNotifyUpdates(enable: Boolean) =
        NOTIFY_UPDATES.update(enable)

    override suspend fun setTheme(theme: Theme) =
        THEME.update(theme.name)

    override suspend fun setDynamicTheme(enable: Boolean) =
        DYNAMIC_THEME.update(enable)

    override suspend fun setThemeColor(color: Int) =
        THEME_COLOR.update(color)

    override suspend fun setEdgeToEdge(enable: Boolean) =
        EDGE_TO_EDGE.update(enable)

    override suspend fun setBackgroundStyle(style: BackgroundStyle) =
        BACKGROUND_STYLE.update(style.name)

    override suspend fun setInstallerType(installerType: InstallerType) =
        INSTALLER_TYPE.update(installerType.name)

    override suspend fun setLegacyInstallerComponent(component: LegacyInstallerComponent?) {
        when (component) {
            null -> {
                LEGACY_INSTALLER_COMPONENT_TYPE.update("")
                LEGACY_INSTALLER_COMPONENT_CLASS.update("")
                LEGACY_INSTALLER_COMPONENT_ACTIVITY.update("")
            }

            is LegacyInstallerComponent.Component -> {
                LEGACY_INSTALLER_COMPONENT_TYPE.update("component")
                LEGACY_INSTALLER_COMPONENT_CLASS.update(component.clazz)
                LEGACY_INSTALLER_COMPONENT_ACTIVITY.update(component.activity)
            }

            LegacyInstallerComponent.Unspecified -> {
                LEGACY_INSTALLER_COMPONENT_TYPE.update("unspecified")
                LEGACY_INSTALLER_COMPONENT_CLASS.update("")
                LEGACY_INSTALLER_COMPONENT_ACTIVITY.update("")
            }

            LegacyInstallerComponent.AlwaysChoose -> {
                LEGACY_INSTALLER_COMPONENT_TYPE.update("always_choose")
                LEGACY_INSTALLER_COMPONENT_CLASS.update("")
                LEGACY_INSTALLER_COMPONENT_ACTIVITY.update("")
            }
        }
    }

    override suspend fun setAutoUpdate(allow: Boolean) =
        AUTO_UPDATE.update(allow)

    override suspend fun setAutoSync(autoSync: AutoSync) =
        AUTO_SYNC.update(autoSync.name)

    override suspend fun setSyncInterval(interval: Duration) =
        SYNC_INTERVAL.update(interval.inWholeHours)

    override suspend fun setSortOrder(sortOrder: SortOrder) =
        SORT_ORDER.update(sortOrder.name)

    override suspend fun setProxyType(proxyType: ProxyType) =
        PROXY_TYPE.update(proxyType.name)

    override suspend fun setProxyHost(proxyHost: String) =
        PROXY_HOST.update(proxyHost)

    override suspend fun setProxyPort(proxyPort: Int) =
        PROXY_PORT.update(proxyPort)

    override suspend fun setCleanUpInterval(interval: Duration) =
        CLEAN_UP_INTERVAL.update(interval.inWholeHours)

    override suspend fun setRbLogLastModified(date: Date) =
        LAST_RB_FETCH.update(date.time)

    override suspend fun updateLastModifiedDownloadStats(date: Date) {
        dataStore.edit { pref ->
            val currentValue = pref[LAST_MODIFIED_DS] ?: 0
            if (date.time > currentValue) pref[LAST_MODIFIED_DS] = date.time
        }
    }

    override suspend fun setHomeScreenSwiping(value: Boolean) =
        HOME_SCREEN_SWIPING.update(value)

    override suspend fun setShowDeviceApps(value: Boolean) =
        SHOW_DEVICE_APPS.update(value)

    override suspend fun setShowSystemApps(value: Boolean) =
        SHOW_SYSTEM_APPS.update(value)

    override suspend fun setHomeTabsStyle(style: HomeTabsStyle) =
        HOME_TABS_STYLE.update(style.name)

    override suspend fun setExploreCarousels(keys: List<String>?) {
        dataStore.edit { preferences ->
            if (keys == null) {
                preferences.remove(EXPLORE_CAROUSELS)
            } else {
                preferences[EXPLORE_CAROUSELS] = Json.encodeToString(keys)
            }
        }
    }

    override suspend fun setTvOnly(value: Boolean) =
        TV_ONLY.update(value)

    override suspend fun toggleFavourites(packageName: String) {
        dataStore.edit { preference ->
            val currentSet = preference[FAVOURITE_APPS] ?: emptySet()
            val adding = packageName !in currentSet
            val newSet = currentSet.updateAsMutable {
                if (!add(packageName)) remove(packageName)
            }
            preference[FAVOURITE_APPS] = newSet
            val currentTimestamps = preference[FAVOURITED_AT]?.let {
                runCatching { Json.decodeFromString<Map<String, Long>>(it) }.getOrNull()
            }.orEmpty()
            val newTimestamps = if (adding) {
                currentTimestamps + (packageName to Clock.System.now().toEpochMilliseconds())
            } else {
                currentTimestamps - packageName
            }
            preference[FAVOURITED_AT] = Json.encodeToString(newTimestamps)
        }
    }

    override suspend fun toggleHidden(packageName: String) {
        dataStore.edit { preference ->
            val currentSet = preference[HIDDEN_APPS] ?: emptySet()
            val newSet = currentSet.updateAsMutable {
                if (!add(packageName)) remove(packageName)
            }
            preference[HIDDEN_APPS] = newSet
        }
    }

    override suspend fun toggleRepoSectionCollapsed(sectionKey: String) {
        dataStore.edit { preference ->
            val currentSet = preference[COLLAPSED_REPO_SECTIONS] ?: emptySet()
            val newSet = currentSet.updateAsMutable {
                if (!add(sectionKey)) remove(sectionKey)
            }
            preference[COLLAPSED_REPO_SECTIONS] = newSet
        }
    }

    override suspend fun setRepoEnabled(repoId: Int, enabled: Boolean) {
        dataStore.edit { preference ->
            val currentSet = preference[ENABLED_REPO_IDS] ?: emptySet()
            val newSet = currentSet.updateAsMutable {
                if (enabled) add(repoId.toString()) else remove(repoId.toString())
            }
            preference[ENABLED_REPO_IDS] = newSet
        }
    }

    override fun getEnabledRepoIds(): Flow<Set<Int>> {
        return data.map { it.enabledRepoIds }
    }

    override suspend fun isRepoEnabled(repoId: Int): Boolean {
        return repoId in data.first().enabledRepoIds
    }

    override suspend fun setFollowedSource(packageName: String, source: String) {
        dataStore.edit { preference ->
            preference[FOLLOWED_SOURCES] = Json.encodeToString(preference.followedSources() + (packageName to source))
        }
    }

    override suspend fun setDefaultPrereleases(mode: PrereleaseMode) =
        DEFAULT_PRERELEASES.update(mode.name)

    override suspend fun setCataloguePrereleases(packageName: String, mode: PrereleaseMode) {
        dataStore.edit { preference ->
            preference[CATALOGUE_PRERELEASES] =
                Json.encodeToString(preference.cataloguePrereleases() + (packageName to mode))
        }
    }

    override suspend fun clearCataloguePrereleases() {
        dataStore.edit { preference -> preference.remove(CATALOGUE_PRERELEASES) }
    }

    override suspend fun setDeleteApkOnInstall(enable: Boolean) =
        DELETE_APK_ON_INSTALL.update(enable)

    override suspend fun setShowDiagnosticsButton(show: Boolean) =
        SHOW_DIAGNOSTICS_BUTTON.update(show)

    override suspend fun setPlayStoreInstallSource(enable: Boolean) =
        PLAY_STORE_INSTALL_SOURCE.update(enable)

    override suspend fun toggleOmnifyInstallSource(packageName: String) {
        dataStore.edit { preference ->
            val currentSet = preference[OMNIFY_INSTALL_SOURCE_APPS] ?: emptySet()
            preference[OMNIFY_INSTALL_SOURCE_APPS] = currentSet.updateAsMutable {
                if (!add(packageName)) remove(packageName)
            }
        }
    }

    override suspend fun setDownloadStatisticsEnabled(enabled: Boolean) =
        DOWNLOAD_STATISTICS_ENABLED.update(enabled)

    override suspend fun clearDownloadStatsLastModified() {
        dataStore.edit { pref ->
            pref.remove(LAST_MODIFIED_DS)
        }
    }

    override suspend fun setRBLogsEnabled(enabled: Boolean) =
        REPRODUCIBILITY_LOGS_ENABLED.update(enabled)

    override suspend fun clearRbLogLastModified() {
        dataStore.edit { pref ->
            pref.remove(LAST_RB_FETCH)
        }
    }

    override suspend fun setGithubToken(token: String) =
        GITHUB_TOKEN.update(token)

    override suspend fun setTranslationEngine(engine: TranslationEngine) =
        TRANSLATION_ENGINE.update(engine.name)

    override suspend fun setLibreTranslateUrl(url: String) =
        LIBRETRANSLATE_URL.update(url)

    override suspend fun setLibreTranslateApiKey(key: String) =
        LIBRETRANSLATE_API_KEY.update(key)

    override suspend fun setAutoTranslate(enable: Boolean) =
        AUTO_TRANSLATE.update(enable)

    override suspend fun setReadmeJavaScriptEnabled(enable: Boolean) =
        README_JAVASCRIPT_ENABLED.update(enable)

    override suspend fun setSplitViewEnabled(enable: Boolean) =
        SPLIT_VIEW_ENABLED.update(enable)

    override suspend fun setAccentMatchesAppIcon(enable: Boolean) =
        ACCENT_MATCHES_APP_ICON.update(enable)

    override suspend fun setConfirmBadgeAdd(enable: Boolean) =
        CONFIRM_BADGE_ADD.update(enable)

    private fun mapSettings(preferences: Preferences): Settings {
        val installerType =
            InstallerType.valueOf(preferences[INSTALLER_TYPE] ?: InstallerType.Default.name)
        val legacyInstallerComponent = when (preferences[LEGACY_INSTALLER_COMPONENT_TYPE]) {
            "component" -> {
                preferences[LEGACY_INSTALLER_COMPONENT_CLASS]?.takeIf { it.isNotBlank() }
                    ?.let { cls ->
                        preferences[LEGACY_INSTALLER_COMPONENT_ACTIVITY]?.takeIf { it.isNotBlank() }
                            ?.let { act ->
                                LegacyInstallerComponent.Component(cls, act)
                            }
                    }
            }

            "unspecified" -> LegacyInstallerComponent.Unspecified
            "always_choose" -> LegacyInstallerComponent.AlwaysChoose
            else -> null
        }

        val language = preferences[LANGUAGE] ?: "system"
        val incompatibleVersions = preferences[INCOMPATIBLE_VERSIONS] ?: false
        val notifyUpdate = preferences[NOTIFY_UPDATES] ?: true
        val theme = Theme.valueOf(preferences[THEME] ?: Theme.SYSTEM.name)
        val dynamicTheme = preferences[DYNAMIC_THEME] ?: false
        val themeColor = preferences[THEME_COLOR]
            ?.let { if (it == FORMER_ACCENT_RED) ACCENT_RED else it }
            ?: DEFAULT_THEME_COLOR
        val edgeToEdge = preferences[EDGE_TO_EDGE] ?: true
        val backgroundStyle = runCatching {
            BackgroundStyle.valueOf(preferences[BACKGROUND_STYLE] ?: defaultBackgroundStyle.name)
        }.getOrDefault(defaultBackgroundStyle)
        val autoUpdate = preferences[AUTO_UPDATE] ?: false
        val autoSync = AutoSync.valueOf(preferences[AUTO_SYNC] ?: AutoSync.WIFI_ONLY.name)
        val syncInterval = preferences[SYNC_INTERVAL]?.hours ?: 12L.hours
        val sortOrder = SortOrder.valueOf(preferences[SORT_ORDER] ?: SortOrder.UPDATED.name)
        val type = ProxyType.valueOf(preferences[PROXY_TYPE] ?: ProxyType.DIRECT.name)
        val host = preferences[PROXY_HOST] ?: "localhost"
        val port = preferences[PROXY_PORT] ?: 9050
        val proxy = ProxyPreference(type = type, host = host, port = port)
        val cleanUpInterval = preferences[CLEAN_UP_INTERVAL]?.hours ?: 12L.hours
        val lastRbLogFetch = preferences[LAST_RB_FETCH]
        val lastModifiedDownloadStats = preferences[LAST_MODIFIED_DS]?.takeIf { it > 0L }
        val favouriteApps = preferences[FAVOURITE_APPS] ?: emptySet()
        val favouritedAt = preferences[FAVOURITED_AT]?.let {
            runCatching { Json.decodeFromString<Map<String, Long>>(it) }.getOrNull()
        }.orEmpty()
        val hiddenApps = preferences[HIDDEN_APPS] ?: emptySet()
        val followedSources = preferences.followedSources()
        val defaultPrereleases = runCatching {
            PrereleaseMode.valueOf(preferences[DEFAULT_PRERELEASES] ?: PrereleaseMode.HIDDEN.name)
        }.getOrDefault(PrereleaseMode.HIDDEN)
        val cataloguePrereleases = preferences.cataloguePrereleases()
        val homeScreenSwiping = preferences[HOME_SCREEN_SWIPING] ?: false
        val showDeviceApps = preferences[SHOW_DEVICE_APPS] ?: false
        val showSystemApps = preferences[SHOW_SYSTEM_APPS] ?: false
        val homeTabsStyle = runCatching {
            HomeTabsStyle.valueOf(preferences[HOME_TABS_STYLE] ?: HomeTabsStyle.ICONS_AND_TEXT.name)
        }.getOrDefault(HomeTabsStyle.ICONS_AND_TEXT)
        val exploreCarousels = preferences[EXPLORE_CAROUSELS]?.let {
            runCatching { Json.decodeFromString<List<String>>(it) }.getOrNull()
        }
        val tvOnly = preferences[TV_ONLY] ?: defaultTvOnly
        val enabledRepoIds =
            preferences[ENABLED_REPO_IDS]?.mapNotNull { it.toIntOrNull() }?.toSet() ?: emptySet()
        val deleteApkOnInstall = preferences[DELETE_APK_ON_INSTALL] ?: false
        val showDiagnosticsButton = preferences[SHOW_DIAGNOSTICS_BUTTON] ?: true
        val playStoreInstallSource = preferences[PLAY_STORE_INSTALL_SOURCE] ?: false
        val omnifyInstallSourceApps = preferences[OMNIFY_INSTALL_SOURCE_APPS] ?: emptySet()
        val downloadStatisticsEnabled = preferences[DOWNLOAD_STATISTICS_ENABLED] ?: true
        val reproducibilityLogsEnabled = preferences[REPRODUCIBILITY_LOGS_ENABLED] ?: true
        val githubToken = preferences[GITHUB_TOKEN] ?: ""
        val translationEngine = runCatching {
            TranslationEngine.valueOf(preferences[TRANSLATION_ENGINE] ?: TranslationEngine.NONE.name)
        }.getOrDefault(TranslationEngine.NONE)
        val libreTranslateUrl = preferences[LIBRETRANSLATE_URL] ?: ""
        val libreTranslateApiKey = preferences[LIBRETRANSLATE_API_KEY] ?: ""
        val autoTranslate = preferences[AUTO_TRANSLATE] ?: false
        val readmeJavaScriptEnabled = preferences[README_JAVASCRIPT_ENABLED] ?: false
        val splitViewEnabled = preferences[SPLIT_VIEW_ENABLED] ?: true
        val collapsedRepoSections = preferences[COLLAPSED_REPO_SECTIONS] ?: emptySet()
        val accentMatchesAppIcon = preferences[ACCENT_MATCHES_APP_ICON] ?: false
        val confirmBadgeAdd = preferences[CONFIRM_BADGE_ADD] ?: false

        return Settings(
            language = language,
            incompatibleVersions = incompatibleVersions,
            notifyUpdate = notifyUpdate,
            theme = theme,
            dynamicTheme = dynamicTheme,
            themeColor = themeColor,
            edgeToEdge = edgeToEdge,
            backgroundStyle = backgroundStyle,
            installerType = installerType,
            legacyInstallerComponent = legacyInstallerComponent,
            autoUpdate = autoUpdate,
            autoSync = autoSync,
            syncInterval = syncInterval,
            sortOrder = sortOrder,
            proxy = proxy,
            cleanUpInterval = cleanUpInterval,
            lastRbLogFetch = lastRbLogFetch,
            lastModifiedDownloadStats = lastModifiedDownloadStats,
            favouriteApps = favouriteApps,
            favouritedAt = favouritedAt,
            hiddenApps = hiddenApps,
            followedSources = followedSources,
            homeScreenSwiping = homeScreenSwiping,
            showDeviceApps = showDeviceApps,
            showSystemApps = showSystemApps,
            homeTabsStyle = homeTabsStyle,
            exploreCarousels = exploreCarousels,
            tvOnly = tvOnly,
            enabledRepoIds = enabledRepoIds,
            deleteApkOnInstall = deleteApkOnInstall,
            showDiagnosticsButton = showDiagnosticsButton,
            playStoreInstallSource = playStoreInstallSource,
            omnifyInstallSourceApps = omnifyInstallSourceApps,
            dlStatsEnabled = downloadStatisticsEnabled,
            rbLogsEnabled = reproducibilityLogsEnabled,
            githubToken = githubToken,
            translationEngine = translationEngine,
            libreTranslateUrl = libreTranslateUrl,
            libreTranslateApiKey = libreTranslateApiKey,
            autoTranslate = autoTranslate,
            readmeJavaScriptEnabled = readmeJavaScriptEnabled,
            splitViewEnabled = splitViewEnabled,
            collapsedRepoSections = collapsedRepoSections,
            accentMatchesAppIcon = accentMatchesAppIcon,
            confirmBadgeAdd = confirmBadgeAdd,
            defaultPrereleases = defaultPrereleases,
            cataloguePrereleases = cataloguePrereleases,
        )
    }

    private suspend inline fun <T> Preferences.Key<T>.update(newValue: T) {
        dataStore.edit { preferences ->
            preferences[this] = newValue
        }
    }

    companion object PreferencesKeys {
        val LANGUAGE = stringPreferencesKey("key_language")
        val INCOMPATIBLE_VERSIONS = booleanPreferencesKey("key_incompatible_versions")
        val NOTIFY_UPDATES = booleanPreferencesKey("key_notify_updates")
        val DYNAMIC_THEME = booleanPreferencesKey("key_dynamic_theme")
        val THEME_COLOR = intPreferencesKey("key_theme_color")
        val EDGE_TO_EDGE = booleanPreferencesKey("key_edge_to_edge")
        val AUTO_UPDATE = booleanPreferencesKey("key_auto_updates")
        val PROXY_HOST = stringPreferencesKey("key_proxy_host")
        val PROXY_PORT = intPreferencesKey("key_proxy_port")
        val CLEAN_UP_INTERVAL = longPreferencesKey("key_clean_up_interval")
        val LAST_RB_FETCH = longPreferencesKey("key_last_rb_logs_fetch_time")
        val LAST_MODIFIED_DS = longPreferencesKey("key_last_modified_download_stats")
        val FAVOURITE_APPS = stringSetPreferencesKey("key_favourite_apps")
        val FAVOURITED_AT = stringPreferencesKey("key_favourited_at")
        val HIDDEN_APPS = stringSetPreferencesKey("key_hidden_apps")
        val FOLLOWED_SOURCES = stringPreferencesKey("key_followed_sources")
        val HOME_SCREEN_SWIPING = booleanPreferencesKey("key_home_swiping")
        val SHOW_DEVICE_APPS = booleanPreferencesKey("key_show_device_apps")
        val SHOW_SYSTEM_APPS = booleanPreferencesKey("key_show_system_apps")
        val HOME_TABS_STYLE = stringPreferencesKey("key_home_tabs_style")
        val EXPLORE_CAROUSELS = stringPreferencesKey("key_explore_carousels")
        val TV_ONLY = booleanPreferencesKey("key_tv_only")
        val DELETE_APK_ON_INSTALL = booleanPreferencesKey("key_delete_apk_on_install")
        val SHOW_DIAGNOSTICS_BUTTON = booleanPreferencesKey("key_show_diagnostics_button")
        val PLAY_STORE_INSTALL_SOURCE = booleanPreferencesKey("key_play_store_install_source")
        val OMNIFY_INSTALL_SOURCE_APPS = stringSetPreferencesKey("key_omnify_install_source_apps")
        val DOWNLOAD_STATISTICS_ENABLED = booleanPreferencesKey("key_download_statistics_enabled")
        val REPRODUCIBILITY_LOGS_ENABLED = booleanPreferencesKey("key_reproducibility_logs_enabled")
        val LEGACY_INSTALLER_COMPONENT_CLASS =
            stringPreferencesKey("key_legacy_installer_component_class")
        val LEGACY_INSTALLER_COMPONENT_ACTIVITY =
            stringPreferencesKey("key_legacy_installer_component_activity")
        val LEGACY_INSTALLER_COMPONENT_TYPE =
            stringPreferencesKey("key_legacy_installer_component_type")
        val ENABLED_REPO_IDS = stringSetPreferencesKey("key_enabled_repo_ids")
        val GITHUB_TOKEN = stringPreferencesKey("key_github_token")
        val TRANSLATION_ENGINE = stringPreferencesKey("key_translation_engine")
        val LIBRETRANSLATE_URL = stringPreferencesKey("key_libretranslate_url")
        val LIBRETRANSLATE_API_KEY = stringPreferencesKey("key_libretranslate_api_key")
        val AUTO_TRANSLATE = booleanPreferencesKey("key_auto_translate")
        val README_JAVASCRIPT_ENABLED = booleanPreferencesKey("key_readme_javascript_enabled")
        val SPLIT_VIEW_ENABLED = booleanPreferencesKey("key_split_view_enabled")
        val COLLAPSED_REPO_SECTIONS = stringSetPreferencesKey("key_collapsed_repo_sections")
        val ACCENT_MATCHES_APP_ICON = booleanPreferencesKey("key_accent_matches_app_icon")
        val CONFIRM_BADGE_ADD = booleanPreferencesKey("key_confirm_badge_add")
        val DEFAULT_PRERELEASES = stringPreferencesKey("key_default_prereleases")
        val CATALOGUE_PRERELEASES = stringPreferencesKey("key_catalogue_prereleases")

        // Enums
        val THEME = stringPreferencesKey("key_theme")
        val INSTALLER_TYPE = stringPreferencesKey("key_installer_type")
        val AUTO_SYNC = stringPreferencesKey("key_auto_sync")
        val SYNC_INTERVAL = longPreferencesKey("key_sync_interval")
        val SORT_ORDER = stringPreferencesKey("key_sort_order")
        val PROXY_TYPE = stringPreferencesKey("key_proxy_type")
        val BACKGROUND_STYLE = stringPreferencesKey("key_background_style")

        fun MutablePreferences.setting(settings: Settings): Preferences {
            set(LANGUAGE, settings.language)
            set(INCOMPATIBLE_VERSIONS, settings.incompatibleVersions)
            set(NOTIFY_UPDATES, settings.notifyUpdate)
            set(THEME, settings.theme.name)
            set(DYNAMIC_THEME, settings.dynamicTheme)
            set(THEME_COLOR, settings.themeColor)
            set(EDGE_TO_EDGE, settings.edgeToEdge)
            set(BACKGROUND_STYLE, settings.backgroundStyle.name)
            when (settings.legacyInstallerComponent) {
                is LegacyInstallerComponent.Component -> {
                    set(LEGACY_INSTALLER_COMPONENT_TYPE, "component")
                    set(LEGACY_INSTALLER_COMPONENT_CLASS, settings.legacyInstallerComponent.clazz)
                    set(
                        LEGACY_INSTALLER_COMPONENT_ACTIVITY,
                        settings.legacyInstallerComponent.activity,
                    )
                }

                LegacyInstallerComponent.Unspecified -> {
                    set(LEGACY_INSTALLER_COMPONENT_TYPE, "unspecified")
                    set(LEGACY_INSTALLER_COMPONENT_CLASS, "")
                    set(LEGACY_INSTALLER_COMPONENT_ACTIVITY, "")
                }

                LegacyInstallerComponent.AlwaysChoose -> {
                    set(LEGACY_INSTALLER_COMPONENT_TYPE, "always_choose")
                    set(LEGACY_INSTALLER_COMPONENT_CLASS, "")
                    set(LEGACY_INSTALLER_COMPONENT_ACTIVITY, "")
                }

                null -> {}
            }
            set(INSTALLER_TYPE, settings.installerType.name)
            set(AUTO_UPDATE, settings.autoUpdate)
            set(AUTO_SYNC, settings.autoSync.name)
            set(SYNC_INTERVAL, settings.syncInterval.inWholeHours)
            set(SORT_ORDER, settings.sortOrder.name)
            set(PROXY_TYPE, settings.proxy.type.name)
            set(PROXY_HOST, settings.proxy.host)
            set(PROXY_PORT, settings.proxy.port)
            set(CLEAN_UP_INTERVAL, settings.cleanUpInterval.inWholeHours)
            settings.lastRbLogFetch?.let { set(LAST_RB_FETCH, it) }
            settings.lastModifiedDownloadStats?.let { set(LAST_MODIFIED_DS, it) }
            set(FAVOURITE_APPS, settings.favouriteApps)
            set(FAVOURITED_AT, Json.encodeToString(settings.favouritedAt))
            set(HIDDEN_APPS, settings.hiddenApps)
            set(FOLLOWED_SOURCES, Json.encodeToString(settings.followedSources))
            set(HOME_SCREEN_SWIPING, settings.homeScreenSwiping)
            set(SHOW_DEVICE_APPS, settings.showDeviceApps)
            set(SHOW_SYSTEM_APPS, settings.showSystemApps)
            set(HOME_TABS_STYLE, settings.homeTabsStyle.name)
            if (settings.exploreCarousels == null) {
                remove(EXPLORE_CAROUSELS)
            } else {
                set(EXPLORE_CAROUSELS, Json.encodeToString(settings.exploreCarousels))
            }
            set(TV_ONLY, settings.tvOnly)
            set(ENABLED_REPO_IDS, settings.enabledRepoIds.map { it.toString() }.toSet())
            set(DELETE_APK_ON_INSTALL, settings.deleteApkOnInstall)
            set(PLAY_STORE_INSTALL_SOURCE, settings.playStoreInstallSource)
            set(OMNIFY_INSTALL_SOURCE_APPS, settings.omnifyInstallSourceApps)
            set(DOWNLOAD_STATISTICS_ENABLED, settings.dlStatsEnabled)
            set(REPRODUCIBILITY_LOGS_ENABLED, settings.rbLogsEnabled)
            set(GITHUB_TOKEN, settings.githubToken)
            set(TRANSLATION_ENGINE, settings.translationEngine.name)
            set(LIBRETRANSLATE_URL, settings.libreTranslateUrl)
            set(LIBRETRANSLATE_API_KEY, settings.libreTranslateApiKey)
            set(AUTO_TRANSLATE, settings.autoTranslate)
            set(README_JAVASCRIPT_ENABLED, settings.readmeJavaScriptEnabled)
            set(SPLIT_VIEW_ENABLED, settings.splitViewEnabled)
            set(COLLAPSED_REPO_SECTIONS, settings.collapsedRepoSections)
            set(ACCENT_MATCHES_APP_ICON, settings.accentMatchesAppIcon)
            set(CONFIRM_BADGE_ADD, settings.confirmBadgeAdd)
            set(DEFAULT_PRERELEASES, settings.defaultPrereleases.name)
            set(CATALOGUE_PRERELEASES, Json.encodeToString(settings.cataloguePrereleases))
            return this.toPreferences()
        }

        private fun Preferences.followedSources(): Map<String, String> = this[FOLLOWED_SOURCES]?.let {
            runCatching { Json.decodeFromString<Map<String, String>>(it) }.getOrNull()
        }.orEmpty()

        private fun Preferences.cataloguePrereleases(): Map<String, PrereleaseMode> =
            this[CATALOGUE_PRERELEASES]?.let {
                runCatching { Json.decodeFromString<Map<String, PrereleaseMode>>(it) }.getOrNull()
            }.orEmpty()
    }
}
