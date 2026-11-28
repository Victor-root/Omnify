package com.looker.droidify.datastore

import androidx.datastore.core.Serializer
import com.looker.droidify.BuildConfig
import com.looker.droidify.datastore.model.AutoSync
import com.looker.droidify.datastore.model.BackgroundStyle
import com.looker.droidify.datastore.model.HomeTabsStyle
import com.looker.droidify.datastore.model.InstallerType
import com.looker.droidify.datastore.model.LegacyInstallerComponent
import com.looker.droidify.datastore.model.ProxyPreference
import com.looker.droidify.datastore.model.SortOrder
import com.looker.droidify.datastore.model.Theme
import com.looker.droidify.datastore.model.TranslationEngine
import com.looker.droidify.external.PrereleaseMode
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream
import kotlinx.serialization.json.encodeToStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

/**
 * Default accent colour: Material Green #4CAF50 — Android's colour, and a good match for the logo.
 * Applied raw (vivid) as the primary/accent; the surface roles are generated from it. The test
 * build uses grey instead, so it's visually distinct from the real app at a glance.
 */
val DEFAULT_THEME_COLOR: Int =
    if (BuildConfig.APPLICATION_ID.endsWith(".test")) {
        0xFF9E9E9E.toInt()
    } else {
        0xFF4CAF50.toInt()
    }

/** The red accent, VFiles' own deeper red. */
const val ACCENT_RED: Int = 0xFFBC111F.toInt()

/** The red accent until it became [ACCENT_RED], still stored for whoever picked it then. */
const val FORMER_ACCENT_RED: Int = 0xFFD32F2F.toInt()

@Serializable
data class Settings(
    val language: String = "system",
    val incompatibleVersions: Boolean = false,
    val notifyUpdate: Boolean = true,
    val theme: Theme = Theme.SYSTEM,
    val dynamicTheme: Boolean = false,
    val themeColor: Int = DEFAULT_THEME_COLOR,
    val edgeToEdge: Boolean = true,
    /** The abstract backdrop behind the app's screens. */
    val backgroundStyle: BackgroundStyle = BackgroundStyle.DUNES,
    val installerType: InstallerType = InstallerType.Default,
    val legacyInstallerComponent: LegacyInstallerComponent? = null,
    val autoUpdate: Boolean = false,
    val autoSync: AutoSync = AutoSync.WIFI_ONLY,
    /** How often updates are checked for in the background, as long as [autoSync] allows it at all. */
    val syncInterval: Duration = 12.hours,
    val sortOrder: SortOrder = SortOrder.UPDATED,
    val proxy: ProxyPreference = ProxyPreference(),
    val cleanUpInterval: Duration = 12.hours,
    val lastRbLogFetch: Long? = null,
    val lastModifiedDownloadStats: Long? = null,
    val favouriteApps: Set<String> = emptySet(),
    /** Epoch millis each entry in [favouriteApps] was added, same keys. Purely an ordering signal
     *  (the favourites carousel's fixed order, and the "date favourited" option on its full page);
     *  a key present in [favouriteApps] but missing here (restored from a backup written before this
     *  existed) just sorts as if favourited at the start of time. Excluded from the generic settings
     *  backup/restore, same as [favouriteApps] itself, since it means nothing without it. */
    val favouritedAt: Map<String, Long> = emptyMap(),
    /** Keys of apps hidden from every listing (Discover, Installed, Updates, …): a catalogue app's
     *  package name, or an external app's [com.looker.droidify.external.ExternalApp.key], same scheme
     *  as [favouriteApps]. */
    val hiddenApps: Set<String> = emptySet(),
    val homeScreenSwiping: Boolean = false,
    /** The Installed tab also lists the apps on the device Omnify neither has in its catalogue nor
     *  follows from a source, each with a page of its own. */
    val showDeviceApps: Boolean = false,
    /** Among [showDeviceApps]'s apps, those that came with the system too. */
    val showSystemApps: Boolean = false,
    val homeTabsStyle: HomeTabsStyle = HomeTabsStyle.ICONS_AND_TEXT,
    /** The Explore tab's carousels in the order the user arranged them, or null for Omnify's own
     *  arrangement. Each key is a curated carousel's or a category's (see ExploreCarousels). */
    val exploreCarousels: List<String>? = null,
    /** Android TV: the home lists only apps made for TV. On by default on a television. */
    val tvOnly: Boolean = false,
    val enabledRepoIds: Set<Int> = emptySet(),
    val deleteApkOnInstall: Boolean = false,
    /** Debug build: whether the home header shows the diagnostic log button. */
    val showDiagnosticsButton: Boolean = true,
    /** Shizuku and root installs record Google Play, instead of Omnify, as the app's installer. */
    val playStoreInstallSource: Boolean = false,
    /** Packages kept on Omnify as their install source even while [playStoreInstallSource] is on. */
    val omnifyInstallSourceApps: Set<String> = emptySet(),
    val dlStatsEnabled: Boolean = true,
    val rbLogsEnabled: Boolean = true,
    /** Optional GitHub personal access token (no scopes needed). When set, external-source requests to
     *  api.github.com are authenticated, raising the rate limit from 60 to 5000 requests/hour. */
    val githubToken: String = "",
    /** Backend for the "Translate" button on app descriptions. */
    val translationEngine: TranslationEngine = TranslationEngine.NONE,
    /** Base URL of the user's LibreTranslate instance (used only when [translationEngine] is
     *  LIBRETRANSLATE), e.g. "https://translate.example.org". */
    val libreTranslateUrl: String = "",
    /** Optional API key for the LibreTranslate instance (some require one). */
    val libreTranslateApiKey: String = "",
    /** Automatically translate an app's description on open when it isn't already in the device
     *  language. */
    val autoTranslate: Boolean = false,
    /** Whether the README WebView on external-source detail pages may run embedded JavaScript (e.g. a
     *  dynamic star-history chart or badge some projects embed). Off by default (most READMEs render
     *  identically either way); on only helps the rare README whose dynamic content needs it. Never
     *  affects the app's own UI. */
    val readmeJavaScriptEnabled: Boolean = false,
    /** Tablet-landscape-only two-pane app detail layout (hero card fixed on the left, the rest of the
     *  page scrolling on the right). On by default on eligible screens; off hides the feature entirely
     *  for users who don't want it, regardless of the per-screen toggle button. */
    val splitViewEnabled: Boolean = true,
    /** Repositories screen sections the user has collapsed, by a fixed key ("external", "fdroid",
     *  "omnify_picks" — see [com.looker.droidify.compose.repoList.RepoListScreen]'s section list), not
     *  the (localized, so unstable across a language change) header title. Sections start expanded;
     *  collapsing one is remembered across app restarts, same as any other setting. */
    val collapsedRepoSections: Set<String> = emptySet(),
    /** On an app's detail page (catalogue or external), derive the accent color from that app's own icon
     *  instead of [themeColor], reverting everywhere else. The colour is read from the icon's pixels, so it works on every Android
     *  version. */
    val accentMatchesAppIcon: Boolean = false,
    /** Whether a project handed to Omnify from outside it (a "Get it on Omnify" badge, or a link
     *  shared into the app) opens the add dialog for a last look before adding, rather than being
     *  added straight away. Off by default: tapping a badge already said what it does. */
    val confirmBadgeAdd: Boolean = false,
    /** The source each app's updates come from, chosen on its page, by package name (see
     *  [com.looker.droidify.data.FollowedSource]); an app missing here is on the automatic choice.
     *  Excluded from the generic settings entry of a backup, since a repository is named by its id on
     *  this device: backed up on its own, by repository address (see FollowedSourcesBackup). */
    val followedSources: Map<String, String> = emptyMap(),
    /** What an app's pre-releases do when it has no choice of its own: a catalogue app follows it as it
     *  changes, an external source takes it when it is added (see [PrereleaseMode]). */
    val defaultPrereleases: PrereleaseMode = PrereleaseMode.HIDDEN,
    /** The pre-release choice made on a catalogue app's own page, by package name; an app missing here
     *  follows [defaultPrereleases]. */
    val cataloguePrereleases: Map<String, PrereleaseMode> = emptyMap(),
) {
    /** What [packageName]'s pre-releases do in the catalogue: its own choice, else the default one. */
    fun cataloguePrereleasesOf(packageName: String): PrereleaseMode =
        cataloguePrereleases[packageName] ?: defaultPrereleases

    /** Whether [packageName] is installed with Google Play recorded as its installer. */
    fun installsAsPlayStore(packageName: String): Boolean =
        playStoreInstallSource && packageName !in omnifyInstallSourceApps
}

@OptIn(ExperimentalSerializationApi::class)
object SettingsSerializer : Serializer<Settings> {

    // A setting since removed is still in a file written before, and must not make the rest unreadable.
    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    override val defaultValue: Settings = Settings()

    override suspend fun readFrom(input: InputStream): Settings {
        return try {
            json.decodeFromStream(input)
        } catch (e: SerializationException) {
            e.printStackTrace()
            defaultValue
        }
    }

    override suspend fun writeTo(t: Settings, output: OutputStream) {
        try {
            json.encodeToStream(t, output)
        } catch (e: SerializationException) {
            e.printStackTrace()
        } catch (e: IOException) {
            e.printStackTrace()
        }
    }
}
