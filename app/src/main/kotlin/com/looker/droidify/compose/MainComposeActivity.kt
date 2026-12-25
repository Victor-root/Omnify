package com.looker.droidify.compose

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.core.util.Consumer
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavController
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.google.android.material.color.DynamicColors
import com.google.android.material.color.DynamicColorsOptions
import com.looker.droidify.BuildConfig
import com.looker.droidify.R
import com.looker.droidify.compose.appDetail.navigation.appDetail
import com.looker.droidify.compose.appDetail.navigation.navigateToAppDetail
import com.looker.droidify.compose.appList.AppTab
import com.looker.droidify.compose.appList.PendingAppListTab
import com.looker.droidify.compose.appList.navigation.AppList
import com.looker.droidify.compose.appList.navigation.HomeActions
import com.looker.droidify.compose.appList.navigation.HomeLayer
import com.looker.droidify.compose.appList.navigation.appList
import com.looker.droidify.compose.appList.navigation.navigateToAppList
import com.looker.droidify.compose.easterEgg.navigation.easterEgg
import com.looker.droidify.compose.easterEgg.navigation.navigateToEasterEgg
import com.looker.droidify.compose.categoryApps.navigation.categoryApps
import com.looker.droidify.compose.categoryApps.navigation.navigateToCategoryApps
import com.looker.droidify.compose.repoDetail.navigation.navigateToRepoDetail
import com.looker.droidify.compose.repoDetail.navigation.repoDetail
import com.looker.droidify.compose.repoEdit.PendingRepoLink
import com.looker.droidify.compose.repoEdit.navigation.navigateToRepoEdit
import com.looker.droidify.compose.repoEdit.navigation.repoEdit
import com.looker.droidify.compose.deviceApp.navigation.deviceAppDetail
import com.looker.droidify.compose.deviceApp.navigation.navigateToDeviceAppDetail
import com.looker.droidify.compose.externalApps.navigation.externalAccountDetail
import com.looker.droidify.compose.externalApps.navigation.externalAppDetail
import com.looker.droidify.compose.externalApps.navigation.navigateToExternalAccountDetail
import com.looker.droidify.compose.externalApps.navigation.navigateToExternalAppDetail
import com.looker.droidify.compose.repoList.PendingAddSourceChooser
import com.looker.droidify.compose.repoList.navigation.navigateToRepoList
import com.looker.droidify.compose.qrScan.navigation.navigateToQrScan
import com.looker.droidify.compose.qrScan.navigation.qrScan
import com.looker.droidify.compose.shortcuts.updateLauncherShortcuts
import com.looker.droidify.compose.repoList.navigation.repoList
import com.looker.droidify.compose.settings.exploreCarousels.navigation.exploreCarousels
import com.looker.droidify.compose.settings.exploreCarousels.navigation.navigateToExploreCarousels
import com.looker.droidify.compose.settings.hiddenApps.navigation.hiddenApps
import com.looker.droidify.compose.settings.hiddenApps.navigation.navigateToHiddenApps
import com.looker.droidify.compose.settings.navigation.navigateToSettings
import com.looker.droidify.compose.settings.transfer.PendingPairingCode
import com.looker.droidify.compose.settings.transfer.PendingTransferCode
import com.looker.droidify.compose.settings.transfer.TransferRequest
import com.looker.droidify.compose.settings.navigation.settings
import com.looker.droidify.compose.theme.DroidifyTheme
import com.looker.droidify.compose.theme.LocalIsTelevision
import com.looker.droidify.compose.welcome.FirstRun
import com.looker.droidify.compose.welcome.navigation.Welcome
import com.looker.droidify.compose.welcome.navigation.navigateFromWelcomeToAppList
import com.looker.droidify.compose.welcome.navigation.welcome
import com.looker.droidify.migration.MigrationPrompt
import com.looker.droidify.compose.quickshare.QuickShareInbox
import com.looker.droidify.data.AppRepository
import com.looker.droidify.data.RepoRepository
import com.looker.droidify.data.backup.BackupRepository
import com.looker.droidify.datastore.SettingsRepository
import com.looker.droidify.external.ExternalAccount
import com.looker.droidify.external.ExternalApi
import com.looker.droidify.external.ExternalApp
import com.looker.droidify.external.ExternalAppRepository
import com.looker.droidify.external.ExternalIconCache
import com.looker.droidify.external.ExternalRefresher
import com.looker.droidify.external.SourceDraft
import com.looker.droidify.external.SourceProvider
import com.looker.droidify.compose.externalApps.PendingSharedSource
import com.looker.droidify.compose.theme.SCREEN_TRANSITION_MS
import com.looker.droidify.external.parseAccountSource
import com.looker.droidify.external.parseExternalSource
import com.looker.droidify.datastore.extension.getThemeRes
import com.looker.droidify.datastore.get
import com.looker.droidify.datastore.model.AutoSync
import com.looker.droidify.datastore.model.BackgroundStyle
import com.looker.droidify.datastore.model.Theme
import com.looker.droidify.model.Repository
import com.looker.droidify.model.TestRepository
import com.looker.droidify.utility.diagnostics.DiagnosticLog
import com.looker.droidify.utility.diagnostics.LanguageReport
import com.looker.droidify.utility.common.DeeplinkType
import com.looker.droidify.utility.common.SdkCheck
import com.looker.droidify.utility.common.sdkAbove
import com.looker.droidify.utility.common.deeplinkType
import com.looker.droidify.utility.common.sharedSource
import com.looker.droidify.utility.common.wallpaperAccentColor
import com.looker.droidify.work.SyncWorker
import com.looker.droidify.work.OPENING_CHECK_AGE
import com.looker.droidify.work.UpdateCheckHistory
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

@AndroidEntryPoint
class MainComposeActivity : ComponentActivity() {

    @Inject
    lateinit var repository: RepoRepository

    @Inject
    lateinit var appRepository: AppRepository

    @Inject
    lateinit var externalAppRepository: ExternalAppRepository

    @Inject
    lateinit var externalApi: ExternalApi

    @Inject
    lateinit var externalRefresher: ExternalRefresher

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var updateCheckHistory: UpdateCheckHistory

    companion object {
        const val ACTION_UPDATES = "${BuildConfig.APPLICATION_ID}.intent.action.UPDATES"

        /** The launcher shortcuts': straight to the QR code scanner, to the "Add a source" choice. */
        const val ACTION_SCAN_QR = "${BuildConfig.APPLICATION_ID}.intent.action.SCAN_QR"
        const val ACTION_ADD_SOURCE = "${BuildConfig.APPLICATION_ID}.intent.action.ADD_SOURCE"

        // Seeded once on first run: Omnify's own repo as the active update channel, plus the developer's
        // whole GitHub account as a separate, opt-in (disabled) source.
        private const val OMNIFY_SOURCE_OWNER = "Victor-root"
        private const val OMNIFY_SOURCE_REPO = "Omnify"
        private const val KEY_OMNIFY_SEED = "omnify_seed_v6"
        private const val KEY_TEST_REPO_ID = "test_repo_id"
        private const val KEY_OMNIFY_CURATED_MIGRATED = "omnify_curated_migrated_v1"
        private const val KEY_OMNIFY_LABEL_MIGRATED = "omnify_label_migrated_v1"
        private const val KEY_TV_PACK_SEEDED_V1 = "tv_pack_seeded_v1"
        private const val KEY_TV_PACK_SEEDED_V2 = "tv_pack_seeded_v2"
        private const val KEY_TV_PACK_ICONS_BACKFILLED_V1 = "tv_pack_icons_backfilled_v1"
        private const val KEY_TV_PACK_CURATEDTV_BACKFILLED_V1 = "tv_pack_curatedtv_backfilled_v1"
        private const val KEY_ADAPTIVE_ICON_RESCAN_V1 = "adaptive_icon_rescan_v1"
        private const val KEY_ADAPTIVE_ICON_DRAWABLE_RESCAN_V1 = "adaptive_icon_drawable_rescan_v1"
        private const val KEY_ADAPTIVE_ICON_COLOR_RESCAN_V1 = "adaptive_icon_color_rescan_v1"
        private const val KEY_ADAPTIVE_ICON_COLOUR_ALIAS_RESCAN_V1 = "adaptive_icon_colour_alias_rescan_v1"
        private const val KEY_ADAPTIVE_ICON_RETRY_V1 = "adaptive_icon_retry_v1"
    }

    /** Omnify's own repo (github.com/Victor-root/Omnify) as the built-in update channel, active by
     *  default. [packageName] is the *running* build's applicationId (BuildConfig.APPLICATION_ID), so the
     *  source reports the version actually installed — a debug build shows its own version instead of a
     *  stale seeded value or an unrelated stable install. [installedTag] tracks the release channel for
     *  update detection. */
    private fun omnifyUpdateSource(): ExternalApp = ExternalApp(
        provider = SourceProvider.GITHUB,
        owner = OMNIFY_SOURCE_OWNER,
        repo = OMNIFY_SOURCE_REPO,
        // Named after Omnify's public releases it follows, never after the running build ("Omnify Test",
        // "Omnify Beta"), and kept so: the installed app's own name would otherwise replace it.
        label = OMNIFY_SOURCE_REPO,
        nameOverridden = true,
        packageName = BuildConfig.APPLICATION_ID,
        installedTag = BuildConfig.VERSION_NAME,
        enabled = true,
        curated = true,
    )

    /** The developer's whole GitHub account as a second, opt-in source: disabled by default (the user
     *  enables it to get every app of the account), forks included (the apps are published as forks),
     *  labelled with the account name but shown with Omnify's logo (see [ExternalAccount.OMNIFY_KEY]).
     *  The Omnify repo above is tracked separately, so the account won't absorb it. */
    private fun victorAccount(): ExternalAccount = ExternalAccount(
        provider = SourceProvider.GITHUB,
        owner = OMNIFY_SOURCE_OWNER,
        label = OMNIFY_SOURCE_OWNER,
        description = getString(R.string.external_account_omnify_description),
        enabled = false,
        includeForks = true,
        curated = true,
    )

    /**
     * A hand-picked set of FOSS Android TV apps, seeded once as disabled "Omnify's picks" entries (see
     * [KEY_TV_PACK_SEEDED_V1]). F-Droid's catalogue turned out to have almost nothing genuinely tagged
     * for TV (the `android.software.leanback` manifest feature is nearly unused catalogue-wide — checked
     * against the live index: 3 packages total across the main, archive and IzzyOnDroid repos combined),
     * so this pack exists to give couch/remote users real, actively-maintained, ad-free options beyond
     * that. Each was checked individually for license, whether it actually ships an installable APK on
     * its own GitHub/GitLab releases (required for Omnify's external tracking to work), and recent
     * activity — apps with unclear FOSS status, no direct release APK, or a history of shipping malware
     * were deliberately left out even when otherwise popular.
     */
    private fun curatedTvPackV1(): List<ExternalApp> = listOf(
        ExternalApp(
            provider = SourceProvider.GITHUB,
            owner = "theothernt",
            repo = "AerialViews",
            label = "Aerial Views",
            enabled = false,
            curated = true,
            curatedTv = true,
        ),
        ExternalApp(
            provider = SourceProvider.GITHUB,
            owner = "mlm-games",
            repo = "Fluffy",
            label = "Fluffy",
            enabled = false,
            curated = true,
            curatedTv = true,
        ),
        ExternalApp(
            provider = SourceProvider.GITLAB,
            owner = "flauncher",
            repo = "flauncher",
            label = "FLauncher",
            enabled = false,
            curated = true,
            curatedTv = true,
        ),
        ExternalApp(
            provider = SourceProvider.GITLAB,
            owner = "Atharok",
            repo = "BtRemote",
            label = "BtRemote",
            enabled = false,
            curated = true,
            curatedTv = true,
        ),
        ExternalApp(
            provider = SourceProvider.GITHUB,
            owner = "GhostenEditor",
            repo = "Ghosten-Player",
            label = "Ghosten Player",
            enabled = false,
            curated = true,
            curatedTv = true,
        ),
        ExternalApp(
            provider = SourceProvider.GITHUB,
            owner = "Laskco",
            repo = "mpvNova",
            label = "mpv Nova",
            enabled = false,
            curated = true,
            curatedTv = true,
        ),
        ExternalApp(
            provider = SourceProvider.GITHUB,
            owner = "fgl27",
            repo = "smarttwitchtv",
            label = "Smart Twitch TV",
            enabled = false,
            curated = true,
            curatedTv = true,
        ),
        ExternalApp(
            provider = SourceProvider.GITHUB,
            owner = "futo-org",
            repo = "fcast",
            label = "FCast Receiver",
            enabled = false,
            curated = true,
            curatedTv = true,
        ),
    )

    /** Added to the pack after [KEY_TV_PACK_SEEDED_V1] had already run on existing installs, so it has a
     *  flag of its own ([KEY_TV_PACK_SEEDED_V2]): re-seeding the whole pack would bring back what a
     *  person had removed from it. Jellyfin's TV app is on F-Droid, but only shows in the TV list when
     *  the catalogue marks it as made for TV, which it does not always do. */
    private fun curatedTvPackV2(): List<ExternalApp> = listOf(
        ExternalApp(
            provider = SourceProvider.GITHUB,
            owner = "jellyfin",
            repo = "jellyfin-androidtv",
            label = "Jellyfin",
            enabled = false,
            curated = true,
            curatedTv = true,
        ),
    )

    private fun curatedTvPack(): List<ExternalApp> = curatedTvPackV1() + curatedTvPackV2()

    /** Stores [pack] as disabled entries, each with its real repo icon and TV support resolved first, in
     *  parallel, so none sits on the owner-avatar fallback while waiting for a later refresh. */
    private suspend fun seedCuratedTv(pack: List<ExternalApp>) {
        val seededApps = coroutineScope {
            pack.map { app ->
                async(Dispatchers.IO) {
                    val meta = runCatching { externalApi.fetchRepoMetadata(app) }.getOrNull()
                    app.copy(
                        repoIconUrl = meta?.iconCandidates?.firstOrNull(),
                        iconChecked = meta != null,
                        supportsTelevision = meta?.supportsTelevision ?: false,
                        tvChecked = meta != null,
                    )
                }
            }.awaitAll()
        }
        seededApps.forEach { externalAppRepository.addApp(it) }
    }

    /** True when [repoIconUrl] looks like an adaptive-icon layer fragment rather than a real composed
     *  icon — the abbreviated ("_fore"/"_back"/"_fg"/"_bg") adaptive-layer suffixes that
     *  [com.looker.droidify.external.ExternalApi]'s icon ranking now excludes, kept in sync with that
     *  same suffix list so a rescan finds exactly what a fresh scan would no longer pick. */
    private fun isAdaptiveIconLayerFragment(repoIconUrl: String): Boolean {
        val stem = repoIconUrl.substringAfterLast('/').substringBeforeLast('.').lowercase()
        return stem.endsWith("_fore") || stem.endsWith("_fg") ||
            stem.endsWith("_back") || stem.endsWith("_bg")
    }

    private val firstRunPrefs by lazy { FirstRun.prefs(this) }

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface SettingsEntryPoint {
        fun settingsRepository(): SettingsRepository
        fun backupRepository(): BackupRepository
    }

    private data class ThemeState(
        val theme: Theme,
        val dynamicTheme: Boolean,
        val themeColor: Int,
        val edgeToEdge: Boolean,
        val backgroundStyle: BackgroundStyle,
    )

    /**
     * Reads the current theme/accent settings, applies the matching XML theme, and re-creates the
     * activity whenever they change. Uses an entry point (not field injection) because the value is
     * needed before super.onCreate().
     */
    private fun collectThemeChanges(): ThemeState {
        val entryPoint = EntryPointAccessors.fromApplication(this, SettingsEntryPoint::class.java)
        val themeFlow = entryPoint.settingsRepository()
            .get { ThemeState(theme, dynamicTheme, themeColor, edgeToEdge, backgroundStyle) }
        val backupRepository = entryPoint.backupRepository()
        val initial = runBlocking { themeFlow.first() }
        setTheme(
            resources.configuration.getThemeRes(
                theme = initial.theme,
                dynamicTheme = initial.dynamicTheme,
            ),
        )
        lifecycleScope.launch {
            themeFlow.drop(1).collect {
                // A restore can rewrite these same fields as one step among several (repositories,
                // external sources, …) still left to apply. Recreating right away would tear down (and,
                // since the restoring ViewModel's state survives via the retained ViewModelStore, briefly
                // re-show) whatever dialog is on screen mid-restore, so wait for the whole restore to
                // finish and recreate once, after it settles.
                backupRepository.restoreInProgress.first { restoring -> !restoring }
                recreate()
            }
        }
        return initial
    }

    /**
     * Generates an MD3 palette from the chosen accent color and applies it to this activity, so the
     * Compose screens follow the user's color.
     *
     * When Material You is on (S+), this activity's theme (see Theme.Main.DynamicLight/Dark in
     * values-v31/styles.xml) points colorPrimaryContainer and friends at the system's own
     * system_accentN_NNN resources instead, expecting those to already track the wallpaper. That holds
     * on stock/Pixel builds, but not on every OEM skin (see [wallpaperAccentColor]'s own doc comment):
     * exactly the gap DroidifyTheme's own colour scheme already works around for `primary` via
     * [wallpaperAccentColor], but this activity-theme half of it was still trusting the unreliable system
     * colours, which is why a wallpaper-coloured screen could still show default-toned containers (e.g.
     * the scroll-to-top FAB) on those skins. Seeding with the same wallpaper colour DroidifyTheme uses
     * keeps both halves consistent. Only skipped when that read genuinely fails (no usable wallpaper
     * colours), the one case where DroidifyTheme itself falls back to the system-dynamic scheme, so the
     * activity theme's system-colour containers are the correct thing to keep.
     */
    private fun applyAccentColor(state: ThemeState) {
        val seedColor = if (state.dynamicTheme && SdkCheck.isSnowCake) {
            wallpaperAccentColor() ?: return
        } else {
            state.themeColor
        }
        val options = DynamicColorsOptions.Builder()
            .setContentBasedSource(seedColor)
            .build()
        DynamicColors.applyToActivityIfAvailable(this, options)
    }

    /**
     * Belt-and-braces: [enableEdgeToEdge]'s own transparency can in principle lose to the theme's
     * static android:navigationBarColor/statusBarColor (styles.xml) on some OEM skins that re-apply
     * the themed window background after the activity's window is created. Setting both explicitly,
     * after enableEdgeToEdge(), wins regardless of the theme's own static value or any OEM
     * re-application order — confirmed via Logcat to already read back as transparent even before
     * this call, so it isn't the cause of a real device's navigation bar staying opaque (that turned
     * out not to be fixable from any of these window-level APIs — see the doc comment on
     * DroidifyTheme's edge-to-edge Box in Theme.kt).
     *
     * The three properties used here have no replacement that covers every Android version this app
     * supports (minSdk 23): WindowInsetsControllerCompat only manages icon appearance/visibility,
     * never an explicit bar background colour, so setting the colour itself still has to go through
     * these deprecated [Window] properties directly.
     *
     * Also stops the system tinting the bars: under edge-to-edge it enforces a translucent contrast
     * scrim on 3-button navigation, which darkened our accent navigation-bar overlay so it no longer
     * matched the header. We colour the bars ourselves, so opt out and keep the exact accent.
     */
    @Suppress("DEPRECATION")
    private fun applyTransparentSystemBars() {
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        sdkAbove(Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }
    }

    /** Routes an incoming deeplink/intent to the matching Compose destination. */
    private fun handleDeeplink(intent: Intent, navController: NavController) {
        trailUpdatesNav { "handleDeeplink action=${intent.action}" }
        try {
            when (intent.action) {
                // The "updates available" notification. Naming the tab as well as the screen: the
                // notification is about the updates specifically, so landing on Explore (the home
                // screen's own default tab) leaves the reader to go and find what they were just
                // told about.
                ACTION_UPDATES -> {
                    PendingAppListTab.request(AppTab.UPDATES)
                    trailUpdatesNav { "ACTION_UPDATES: requested UPDATES tab, navigating to app list" }
                    navController.navigateToAppList()
                    trailUpdatesNav {
                        "ACTION_UPDATES: back stack now ${
                            navController.currentBackStack.value.map { it.destination.route }
                        }"
                    }
                    // Consume the launching intent, so an activity recreation (a theme change, say)
                    // can't pull the reader back to Updates long after they moved on.
                    intent.action = null
                    setIntent(intent)
                }

                ACTION_SCAN_QR -> {
                    navController.navigateToQrScan()
                    intent.action = null
                    setIntent(intent)
                }

                ACTION_ADD_SOURCE -> {
                    PendingAddSourceChooser.request()
                    navController.navigateToRepoList()
                    intent.action = null
                    setIntent(intent)
                }

                Intent.ACTION_VIEW -> when (val deeplink = intent.deeplinkType()) {
                    is DeeplinkType.AppDetail -> navController.navigateToAppDetail(deeplink.packageName)
                    is DeeplinkType.AppSearch -> navController.navigateToAppList()
                    // A repository someone was sent, as an fdroidrepo:// link or an fdroid.link page.
                    // The address is handed over whole rather than picked apart here: what a link
                    // carries beyond the address (a fingerprint, a login) is the add screen's own
                    // business, and it fills in whichever of those the link happens to hold.
                    is DeeplinkType.AddRepository -> {
                        PendingRepoLink.set(deeplink.address)
                        navController.navigateToRepoEdit()
                        // Consume the launching intent so an activity recreation can't re-open this.
                        intent.action = null
                        setIntent(intent)
                    }
                    // A project's "Get it on Omnify" badge, through the site's add page.
                    is DeeplinkType.AddExternalSource -> {
                        openAddExternalSource(deeplink.draft, navController)
                        // Consume the launching intent so an activity recreation can't re-open the dialog.
                        intent.action = null
                        setIntent(intent)
                    }
                    // The QR code of a device waiting to receive this one's data: the send dialog opens
                    // with its code typed, in Settings where that dialog lives.
                    is DeeplinkType.SendData -> {
                        PendingTransferCode.set(TransferRequest(deeplink.code, deeplink.wanted))
                        navController.navigateToSettings()
                        intent.action = null
                        setIntent(intent)
                    }
                    is DeeplinkType.PairDevice -> {
                        PendingPairingCode.set(deeplink.code)
                        navController.navigateToSettings()
                        intent.action = null
                        setIntent(intent)
                    }
                    null -> Unit
                }

                Intent.ACTION_SHOW_APP_INFO -> {
                    val packageName = intent.getStringExtra(Intent.EXTRA_PACKAGE_NAME)
                    if (!packageName.isNullOrEmpty()) navController.navigateToAppDetail(packageName)
                }

                // A link shared from another app (e.g. a browser's "Share" on a GitHub/GitLab page).
                Intent.ACTION_SEND -> {
                    intent.sharedSource()?.let { openAddExternalSource(it, navController) }
                    // Consume the launching intent so an activity recreation can't re-run this branch.
                    intent.action = null
                    setIntent(intent)
                }
            }
        } catch (e: Exception) {
            // Malformed deeplink or nav graph not ready yet — ignore rather than crash.
            trailUpdatesNav { "handleDeeplink threw for action=${intent.action}: $e" }
        }
    }

    /**
     * Opens the sources screen with the "Add external source" (or "Add account") dialog pre-filled with
     * [draft], deciding which from the URL shape: owner/repo gives a single repo source, an owner on its
     * own gives a whole account.
     *
     * Shared by the ways a project link reaches the app from outside it: the system share sheet, a
     * "Get it on Omnify" badge through `omnify://add`, and an app shared from Obtainium. All of them
     * therefore accept exactly the same shapes and land on the same dialog, rather than a link working
     * from one entry point and being turned away by another.
     */
    private fun openAddExternalSource(draft: SourceDraft, navController: NavController) {
        val isAccount = parseExternalSource(draft.url) == null && parseAccountSource(draft.url) != null
        // A one-shot, consumed by the sources screen on read, so it can't re-open on recomposition.
        PendingSharedSource.set(draft, isAccount)
        navController.navigateToRepoList()
    }

    /**
     * Checks for updates when the app comes back to the front, every time rather than once per process,
     * as one left in the recents can stay alive for days: so what the app shows is fresh, and a
     * background check the phone held back is made up for. Not when the last full check is under
     * [OPENING_CHECK_AGE] old, nor before the welcome page is through, since nothing syncs until then.
     */
    override fun onStart() {
        super.onStart()
        LanguageReport.log(this, "screen shown")
        lifecycleScope.launch {
            if (FirstRun.isWelcomePending(this@MainComposeActivity)) return@launch
            val settings = settingsRepository.getInitial()
            if (settings.autoSync != AutoSync.NEVER && updateCheckHistory.isCheckDue(OPENING_CHECK_AGE)) {
                SyncWorker.enqueueCatchUp(this@MainComposeActivity)
            }
        }
    }

    /**
     * Keeps the newest intent as the activity's own, on top of what ComponentActivity already does.
     *
     * ComponentActivity only hands a new intent to the listeners registered at that moment, and the
     * one registered in [onCreate]'s content only exists once the first frame has composed. When the
     * system rebuilds this activity for a tap (the process was killed while the task stayed in the
     * recents, the usual state hours after the periodic sync posted the "updates available"
     * notification), it delivers that tap's intent before the first frame: no listener is there yet,
     * the intent is dropped, and the app reopens on whatever screen was left on top. Making it the
     * activity's intent lets the launch handling below find it when the content does start.
     */
    override fun onNewIntent(intent: Intent) {
        trailUpdatesNav { "Activity.onNewIntent action=${intent.action}" }
        setIntent(intent)
        super.onNewIntent(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val themeState = collectThemeChanges()
        super.onCreate(savedInstanceState)
        applyAccentColor(themeState)
        updateLauncherShortcuts()
        // Always draw edge-to-edge at the window level (reliable on every version, including the
        // Android 15+ forced enforcement). The "Edge-to-edge" setting is honoured purely in Compose:
        // when off, DroidifyTheme paints an opaque accent bar over the navigation bar so it looks like
        // a solid coloured bar; when on, the app shows through the transparent bars.
        enableEdgeToEdge()
        // Belt-and-braces: enableEdgeToEdge()'s own transparency can in principle lose to the theme's
        // static android:navigationBarColor/statusBarColor (styles.xml) on some OEM skins that re-apply
        // the themed window background after the activity's window is created. Setting both explicitly,
        // after enableEdgeToEdge(), wins regardless of the theme's own static value or any OEM
        // re-application order — confirmed via Logcat to already read back as transparent even before
        // this call, so it isn't the cause of a real device's navigation bar staying opaque (that
        // turned out not to be fixable from any of these window-level APIs — see the doc comment on
        // DroidifyTheme's edge-to-edge Box in Theme.kt).
        applyTransparentSystemBars()
        // Before anything below writes its own flag into the first-run preferences: see FirstRun.
        FirstRun.markIfFreshInstall(this)
        val welcomePending = FirstRun.isWelcomePending(this)
        // Off the main thread: this seeds repos and queries the catalog/installed state, and the
        // start-up frame is already busy — doing DB work here would jank the UI (and starve the
        // WorkManager scheduler that has to dispatch the sync).
        lifecycleScope.launch(Dispatchers.Default) {
            // Seeding the default repos does not switch any of them on: whether a repo is enabled lives
            // in the settings, not in the repo table. A fresh install leaves that choice to the welcome
            // page, which switches on whatever is ticked there and so starts the first synchronisation.
            // Anything else that finds the list empty (a database reset, every repository removed) gets
            // the ones meant to be on out of the box enabled (and therefore synced) right here, where
            // they are created, so the catalog fills instead of showing an empty list.
            //
            // Both halves belong to that empty list only. Enabling on every start, which is what this
            // used to do, silently turned a default repo the user had disabled back on at the next cold
            // start: once the repos exist, "disabled by the user" and "not switched on yet" are the same
            // state, and nothing here could tell them apart.
            if (!repository.hasRepos()) {
                Repository.defaultRepositories.forEach {
                    repository.insertRepo(it.address, it.fingerprint, null, null, it.name, it.description)
                }
                if (!welcomePending) {
                    val enabledByDefault = Repository.defaultRepositories
                        .filter { it.enabled }
                        .map { it.address }
                        .toSet()
                    repository.repos.first()
                        .filter { it.address in enabledByDefault }
                        .forEach { repository.enableRepository(it, enable = true) }
                }
            }

            // The test build only: the repository it updates itself from (see TestRepository), added and
            // switched on once, then followed to whatever address or key the running build carries, so a
            // test build that moves the repository takes the installs it reaches along with it.
            TestRepository.address?.let { address ->
                val current = repository.getRepo(firstRunPrefs.getInt(KEY_TEST_REPO_ID, -1))
                val fingerprint = TestRepository.fingerprint.ifEmpty { current?.fingerprint?.value.orEmpty() }
                if (current == null) {
                    val id = repository.insertRepo(
                        address = address,
                        fingerprint = fingerprint,
                        username = null,
                        password = null,
                        name = getString(R.string.test_repository_name),
                    )
                    firstRunPrefs.edit().putInt(KEY_TEST_REPO_ID, id).apply()
                    repository.getRepo(id)?.let { repository.enableRepository(it, enable = true) }
                } else if (
                    !TestRepository.hides(current.address) ||
                    !current.fingerprint?.value.orEmpty().equals(fingerprint, ignoreCase = true)
                ) {
                    repository.updateRepo(current.id, address, fingerprint, username = null, password = null)
                    if (current.enabled) repository.enableRepository(current, enable = true)
                }
            }

            // One-time: seed Omnify's own repo as the active update channel, plus the developer's whole
            // GitHub account as a separate, opt-in (disabled) source. Guarded by a flag (not by "is the
            // list empty"), so if the user removes either it stays removed. Clean up the previous
            // whole-account-enabled seed shape (its discovered apps) before re-seeding. On a fresh
            // install the update channel starts switched off like the repositories, and the welcome page
            // switches it on if it is still ticked there.
            if (!firstRunPrefs.getBoolean(KEY_OMNIFY_SEED, false)) {
                externalAppRepository.removeAppsByAccount(ExternalAccount.OMNIFY_KEY)
                // upsert (not add): the Omnify source already exists from an earlier seed, and addApp is
                // insert-only, so it would keep the stale packageName/version. Replace it so the corrected
                // fields (running build's package) actually take effect.
                externalAppRepository.upsertApp(omnifyUpdateSource().copy(enabled = !welcomePending))
                externalAppRepository.upsertAccount(victorAccount())
                firstRunPrefs.edit().putBoolean(KEY_OMNIFY_SEED, true).apply()
            }

            // One-time: backfill curated = true onto the already-seeded Omnify source and account, for
            // an install that seeded them before the "Omnify's picks" section existed — the
            // KEY_OMNIFY_SEED guard above only re-runs the full seed once, so an existing entry would
            // otherwise keep the old default (curated = false) forever. Only touches that one field, so
            // any other customization (e.g. the user disabling it) survives untouched, unlike re-running
            // the full seed above.
            if (!firstRunPrefs.getBoolean(KEY_OMNIFY_CURATED_MIGRATED, false)) {
                externalAppRepository.getApps()
                    .firstOrNull { it.key == ExternalApp.OMNIFY_REPO_KEY && !it.curated }
                    ?.let { externalAppRepository.upsertApp(it.copy(curated = true)) }
                externalAppRepository.getAccounts()
                    .firstOrNull { it.key == ExternalAccount.OMNIFY_KEY && !it.curated }
                    ?.let { externalAppRepository.upsertAccount(it.copy(curated = true)) }
                firstRunPrefs.edit().putBoolean(KEY_OMNIFY_CURATED_MIGRATED, true).apply()
            }

            // One-time: the same name for an Omnify source seeded before it was fixed (see
            // omnifyUpdateSource), which had taken the running build's.
            if (!firstRunPrefs.getBoolean(KEY_OMNIFY_LABEL_MIGRATED, false)) {
                externalAppRepository.getApps()
                    .firstOrNull { it.key == ExternalApp.OMNIFY_REPO_KEY && !it.nameOverridden }
                    ?.let { app ->
                        externalAppRepository.upsertApp(app.copy(label = OMNIFY_SOURCE_REPO, nameOverridden = true))
                    }
                firstRunPrefs.edit().putBoolean(KEY_OMNIFY_LABEL_MIGRATED, true).apply()
            }

            // One-time: seed the curated Android TV app pack (see curatedTvPack's doc comment), disabled
            // by default like every other curated entry. addApp (not upsertApp): skips silently if a key
            // already exists — e.g. the user had already added one of these repos themselves before this
            // ran — so it can never clobber an existing customisation. A future addition to the pack needs
            // its own new flag (mirroring KEY_OMNIFY_CURATED_MIGRATED above), since this one only ever
            // fires once per install.
            //
            // Each entry's real repo icon / TV support is resolved right here, in parallel, before it's
            // ever persisted — mirroring what adding an external source manually already does (see
            // ExternalAppsViewModel.addSource) — instead of leaving it to a later ExternalAppsViewModel
            // .refresh() call. Relying on refresh() alone hit a real startup race: refresh() snapshots
            // the tracked-apps list the moment it's called (from AppListScreen's own one-shot
            // LaunchedEffect), which can run before this seeding block below has finished inserting these
            // entries — silently skipping them for that pass — and since refresh() throttles its release
            // check to once every 10 minutes, they'd then sit on the owner-avatar fallback for a while
            // after every fresh install, exactly as reported.
            if (!firstRunPrefs.getBoolean(KEY_TV_PACK_SEEDED_V1, false)) {
                seedCuratedTv(curatedTvPackV1())
                firstRunPrefs.edit().putBoolean(KEY_TV_PACK_SEEDED_V1, true).apply()
            }
            if (!firstRunPrefs.getBoolean(KEY_TV_PACK_SEEDED_V2, false)) {
                seedCuratedTv(curatedTvPackV2())
                firstRunPrefs.edit().putBoolean(KEY_TV_PACK_SEEDED_V2, true).apply()
            }

            // One-time: backfill the real repo icon onto curated pack entries seeded by an earlier build
            // before the icon was resolved at seed time above — otherwise those installs would be stuck
            // showing the owner-avatar fallback indefinitely (the same startup race described above,
            // just for a version of Omnify that always hit it). Only touches entries that are still on
            // the fallback (repoIconUrl null, iconChecked false) and never overrides a user-picked icon.
            if (!firstRunPrefs.getBoolean(KEY_TV_PACK_ICONS_BACKFILLED_V1, false)) {
                val staleCuratedApps = externalAppRepository.getApps()
                    .filter { it.curated && !it.iconChecked && !it.iconOverridden && it.repoIconUrl == null }
                if (staleCuratedApps.isNotEmpty()) {
                    val backfilledApps = coroutineScope {
                        staleCuratedApps.map { app ->
                            async(Dispatchers.IO) {
                                val meta = runCatching { externalApi.fetchRepoMetadata(app) }.getOrNull()
                                app.copy(
                                    repoIconUrl = meta?.iconCandidates?.firstOrNull(),
                                    iconChecked = meta != null,
                                    supportsTelevision = if (!app.tvChecked) {
                                        meta?.supportsTelevision ?: app.supportsTelevision
                                    } else {
                                        app.supportsTelevision
                                    },
                                    tvChecked = app.tvChecked || meta != null,
                                )
                            }
                        }.awaitAll()
                    }
                    backfilledApps.forEach { externalAppRepository.upsertApp(it) }
                }
                firstRunPrefs.edit().putBoolean(KEY_TV_PACK_ICONS_BACKFILLED_V1, true).apply()
            }

            // One-time: re-scan any tracked app whose icon was already resolved to an adaptive-icon
            // layer fragment rather than the real composed icon — a rankIconPaths bug (fixed) that
            // mis-scored abbreviated adaptive layer names ("_fore"/"_back" instead of the full
            // "_foreground"/"_background") as if they were the composed square icon, confirmed on
            // fgl27/smarttwitchtv (Smart Twitch TV): its foreground-only layer, near-blank on its own,
            // outranked the repo's real icon and rendered solid white. Detects the same pattern generically
            // (not hardcoded to that one repo) so any other source hit by it self-heals too.
            if (!firstRunPrefs.getBoolean(KEY_ADAPTIVE_ICON_RESCAN_V1, false)) {
                val misIdentifiedApps = externalAppRepository.getApps()
                    .filter { it.repoIconUrl != null && !it.iconOverridden && isAdaptiveIconLayerFragment(it.repoIconUrl) }
                if (misIdentifiedApps.isNotEmpty()) {
                    val rescannedApps = coroutineScope {
                        misIdentifiedApps.map { app ->
                            async(Dispatchers.IO) {
                                val meta = runCatching { externalApi.fetchRepoMetadata(app) }.getOrNull()
                                app.copy(
                                    repoIconUrl = meta?.iconCandidates?.firstOrNull(),
                                    iconChecked = meta != null,
                                )
                            }
                        }.awaitAll()
                    }
                    rescannedApps.forEach { externalAppRepository.upsertApp(it) }
                }
                firstRunPrefs.edit().putBoolean(KEY_ADAPTIVE_ICON_RESCAN_V1, true).apply()
            }

            // One-time: give every already-tracked source with no cached icon yet one more adaptive-icon
            // scan, now that AdaptiveIconComposer's findAdaptiveIconPath also checks drawable-* folders,
            // not just mipmap-* (fixed): confirmed on topjohnwu/Magisk, whose adaptive icon lives
            // entirely under res/drawable/res/drawable-v26 and was invisible to the old mipmap-only
            // search, leaving the source stuck showing the maintainer's GitHub avatar forever
            // (adaptiveIconChecked was already true from that failed scan, so a normal refresh never
            // retries it on its own). Detected generically (any tracked source with no cached icon file,
            // not hardcoded to Magisk) so every other source hit by the same gap self-heals too. Skips an
            // already-installed app exactly like ExternalRefresher.refreshOne does: its real launcher
            // icon already wins over any composed one, so composing here would be wasted network use.
            if (!firstRunPrefs.getBoolean(KEY_ADAPTIVE_ICON_DRAWABLE_RESCAN_V1, false)) {
                val uncachedApps = externalAppRepository.getApps().filter { app ->
                    app.adaptiveIconChecked && !app.iconOverridden &&
                        !ExternalIconCache.iconFile(this@MainComposeActivity, app.key).exists() &&
                        app.packageName?.let(externalRefresher::isInstalled) != true
                }
                if (uncachedApps.isNotEmpty()) {
                    coroutineScope {
                        uncachedApps.map { app ->
                            async(Dispatchers.IO) {
                                val meta = runCatching { externalApi.fetchRepoMetadata(app) }.getOrNull()
                                meta?.adaptiveIcon?.let {
                                    ExternalIconCache.save(this@MainComposeActivity, app.key, it)
                                }
                            }
                        }.awaitAll()
                    }
                }
                firstRunPrefs.edit().putBoolean(KEY_ADAPTIVE_ICON_DRAWABLE_RESCAN_V1, true).apply()
            }

            // One-time: recompose every already-tracked source's adaptive icon once more, regardless of
            // whether one is already cached for it, now that resolveColour (fixed) prioritises a real
            // colors.xml before the MAX_COLOUR_FILES cap instead of taking the tree listing's raw
            // order, and follows a colour that names another colour. A monorepo with several modules, each
            // contributing its own res/values/ folder of mostly unrelated files (attrs, dimens, styles…),
            // can crowd the one file that actually declares the background colour past that cap:
            // confirmed on topjohnwu/Magisk, whose background stayed transparent (the app's own dark
            // surface showing through) instead of the repo's real teal. A background written as
            // <color name="color_primary_light">@color/google_blue_600</color> was read as nothing, which
            // drew Victor-root/VFiles' blue icon on black. Not gated on "no cached icon" like the migration
            // above: a wrong-but-present icon wouldn't be caught by that check at all. One pass for both
            // fixes, whichever of them this install has not had yet.
            if (!firstRunPrefs.getBoolean(KEY_ADAPTIVE_ICON_COLOR_RESCAN_V1, false) ||
                !firstRunPrefs.getBoolean(KEY_ADAPTIVE_ICON_COLOUR_ALIAS_RESCAN_V1, false)
            ) {
                val trackedApps = externalAppRepository.getApps().filter { app ->
                    app.adaptiveIconChecked && !app.iconOverridden &&
                        app.packageName?.let(externalRefresher::isInstalled) != true
                }
                if (trackedApps.isNotEmpty()) {
                    coroutineScope {
                        trackedApps.map { app ->
                            async(Dispatchers.IO) {
                                val meta = runCatching { externalApi.fetchRepoMetadata(app) }.getOrNull()
                                meta?.adaptiveIcon?.let {
                                    ExternalIconCache.save(this@MainComposeActivity, app.key, it)
                                }
                            }
                        }.awaitAll()
                    }
                }
                firstRunPrefs.edit()
                    .putBoolean(KEY_ADAPTIVE_ICON_COLOR_RESCAN_V1, true)
                    .putBoolean(KEY_ADAPTIVE_ICON_COLOUR_ALIAS_RESCAN_V1, true)
                    .apply()
            }

            // One-time: hand every source still without a composed icon back to the regular refresh, which
            // composes it again. Until the composer told a failed download apart from a repository with no
            // adaptive icon, a single file that didn't come through (or a restored backup, whose sources
            // arrive without their icon files) marked the source as checked for good and left it on the
            // maintainer's avatar: seen on topjohnwu/Magisk on a fresh install. Only the flag is reset
            // here; the network work stays in ExternalRefresher.refreshOne.
            if (!firstRunPrefs.getBoolean(KEY_ADAPTIVE_ICON_RETRY_V1, false)) {
                externalAppRepository.getApps()
                    .filter { app ->
                        app.adaptiveIconChecked && !app.iconOverridden &&
                            !ExternalIconCache.iconFile(this@MainComposeActivity, app.key).exists() &&
                            app.packageName?.let(externalRefresher::isInstalled) != true
                    }
                    .forEach { externalAppRepository.upsertApp(it.copy(adaptiveIconChecked = false)) }
                firstRunPrefs.edit().putBoolean(KEY_ADAPTIVE_ICON_RETRY_V1, true).apply()
            }

            // One-time: mark already-seeded TV pack entries with curatedTv, so an install seeded before
            // that field existed still gets its own "Made for TV" grouping on TV's repositories screen
            // (see TvRepoListScreen), and stays off the phone's, instead of staying mixed in
            // alphabetically among general curated picks forever. Purely local (matching against curatedTvPack()'s own keys) — no network involved,
            // unlike the icon/TV-support backfills above.
            if (!firstRunPrefs.getBoolean(KEY_TV_PACK_CURATEDTV_BACKFILLED_V1, false)) {
                val tvPackKeys = curatedTvPack().map { it.key }.toSet()
                externalAppRepository.getApps()
                    .filter { it.curated && !it.curatedTv && it.key in tvPackKeys }
                    .forEach { externalAppRepository.upsertApp(it.copy(curatedTv = true)) }
                firstRunPrefs.edit().putBoolean(KEY_TV_PACK_CURATEDTV_BACKFILLED_V1, true).apply()
            }

            // Self-heal an empty catalog. A schema migration recreates the database: the repo rows
            // are re-seeded but the catalog isn't, and because a repo's enabled flag lives in
            // DataStore (which survives the reset) the re-seeded repos can look "already enabled" —
            // so the filter above syncs nothing and the list would stay blank until the next 12 h
            // periodic sync. When there are enabled repos but no apps, kick one full sync now.
            if (appRepository.appCount() == 0 && repository.getEnabledRepos().first().isNotEmpty()) {
                SyncWorker.enqueueUserSync(this@MainComposeActivity)
            }
        }
        setContent {
            val darkTheme = when (themeState.theme) {
                Theme.DARK, Theme.AMOLED -> true
                Theme.LIGHT -> false
                Theme.SYSTEM, Theme.SYSTEM_BLACK -> isSystemInDarkTheme()
            }
            // Only the Black theme (or System Black while the system is actually dark) asks for true
            // OLED-black surfaces; plain Dark uses the standard dark grey. Without this, Dark and Black
            // rendered identically once Compose forced every dark surface to pure black regardless.
            val amoled = when (themeState.theme) {
                Theme.AMOLED -> true
                Theme.SYSTEM_BLACK -> darkTheme
                Theme.SYSTEM, Theme.LIGHT, Theme.DARK -> false
            }
            DroidifyTheme(
                darkTheme = darkTheme,
                amoled = amoled,
                dynamicColor = themeState.dynamicTheme,
                accentColor = themeState.themeColor,
                edgeToEdge = themeState.edgeToEdge,
                backgroundStyle = themeState.backgroundStyle,
            ) {
                val navController = rememberNavController()
                val homeActions = remember(navController) {
                    HomeActions(
                        onAppClick = { packageName ->
                            if (BuildConfig.DIAGNOSTICS) DiagnosticLog.log("App list: app page asked for")
                            navController.navigateToAppDetail(packageName)
                        },
                        onExternalAppClick = { appKey ->
                            if (BuildConfig.DIAGNOSTICS) DiagnosticLog.log("App list: source page asked for")
                            navController.navigateToExternalAppDetail(appKey)
                        },
                        onDeviceAppClick = { packageName -> navController.navigateToDeviceAppDetail(packageName) },
                        onNavigateToRepos = { navController.navigateToRepoList() },
                        onNavigateToSettings = { navController.navigateToSettings() },
                        onNavigateToExploreCarousels = { navController.navigateToExploreCarousels() },
                        onScanQr = { navController.navigateToQrScan() },
                        onFixGithubToken = { navController.navigateToSettings(highlightGithubToken = true) },
                    )
                }
                // Handle the launching deeplink, then any that arrive while we're running.
                LaunchedEffect(navController) {
                    trailUpdatesNav { "onCreate/recomposition path" }
                    handleDeeplink(intent, navController)
                }
                DisposableEffect(navController) {
                    val listener = Consumer<Intent> { newIntent ->
                        trailUpdatesNav { "onNewIntent path" }
                        handleDeeplink(newIntent, navController)
                    }
                    addOnNewIntentListener(listener)
                    onDispose { removeOnNewIntentListener(listener) }
                }
                // Above every screen, since it is about the app itself having moved channels rather
                // than about anything on screen. Shows at most once per install, and only during the
                // switch from the beta build to the stable one (see MigrationViewModel).
                MigrationPrompt()
                // Above every screen too: what a paired device sends can arrive whatever is on screen.
                QuickShareInbox()
                // Each destination has its own Scaffold + TopAppBar that handle system-bar
                // insets, so this outer Scaffold must NOT add its own (it would double the
                // top inset and leave a large empty gap above every screen's title).
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                ) { innerPadding ->
                    val isTelevision = LocalIsTelevision.current
                    if (!isTelevision) HomeLayer(navController, homeActions)
                    NavHost(
                        modifier = Modifier.padding(innerPadding),
                        navController = navController,
                        startDestination = if (welcomePending) Welcome else AppList,
                        // Navigation's own fade and timing, spelled out for the system bars to follow the
                        // same (see PublishAccentToSystemBar). A phone screen paints its whole window, so
                        // only the one on top fades: the new one in over the one it replaces, and going
                        // back, the one left (NavHost lays a popped screen on top) out over the one
                        // returned to. It looks the same as both fading, without the dip to the window's
                        // own colour halfway, and spares drawing the screen underneath through a layer of
                        // its own for every frame of the fade. A phone's home lies under the NavHost (see
                        // HomeLayer), so what gives way to it always fades out. TV screens are see-through,
                        // their background lying under the NavHost, so both still fade there.
                        enterTransition = { fadeIn(tween(SCREEN_TRANSITION_MS)) },
                        exitTransition = {
                            if (isTelevision || targetState.destination.hasRoute<AppList>()) {
                                fadeOut(tween(SCREEN_TRANSITION_MS))
                            } else {
                                ExitTransition.KeepUntilTransitionsFinished
                            }
                        },
                        popEnterTransition = {
                            if (isTelevision) fadeIn(tween(SCREEN_TRANSITION_MS)) else EnterTransition.None
                        },
                        popExitTransition = { fadeOut(tween(SCREEN_TRANSITION_MS)) },
                    ) {
                        welcome(onDone = { navController.navigateFromWelcomeToAppList() })

                        appList(homeActions)

                        repoList(
                            onRepoClick = { repoId -> navController.navigateToRepoDetail(repoId) },
                            onBackClick = { navController.popBackStack() },
                            onAddRepo = { navController.navigateToRepoEdit() },
                            onScanQr = { navController.navigateToQrScan() },
                            onAccountClick = { accountKey ->
                                navController.navigateToExternalAccountDetail(accountKey)
                            },
                            onSourceClick = { appKey ->
                                navController.navigateToExternalAppDetail(appKey)
                            },
                        )

                        externalAppDetail(
                            onBackClick = { navController.popBackStack() },
                            onFixGithubToken = {
                                navController.navigateToSettings(highlightGithubToken = true)
                            },
                            onOpenCatalogueApp = { packageName -> navController.navigateToAppDetail(packageName) },
                        )

                        externalAccountDetail(
                            onBackClick = { navController.popBackStack() },
                            onAppClick = { appKey ->
                                navController.navigateToExternalAppDetail(appKey)
                            },
                        )

                        appDetail(
                            onBackClick = { navController.popBackStack() },
                            onCategoryClick = { navController.navigateToCategoryApps(it) },
                        )

                        deviceAppDetail(onBackClick = { navController.popBackStack() })

                        categoryApps(
                            onBackClick = { navController.popBackStack() },
                            onAppClick = { navController.navigateToAppDetail(it) },
                        )

                        repoDetail(
                            onBackClick = { navController.popBackStack() },
                            onEditClick = { repoId ->
                                navController.navigateToRepoEdit(repoId)
                            },
                            onAppClick = { packageName ->
                                navController.navigateToAppDetail(packageName)
                            },
                        )

                        repoEdit(onBackClick = { navController.popBackStack() })

                        // What a code names goes where the same link shared to the app would.
                        qrScan(
                            onBackClick = { navController.popBackStack() },
                            onScanned = { scanned ->
                                navController.popBackStack()
                                handleDeeplink(scanned, navController)
                            },
                        )

                        settings(
                            onBackClick = { navController.popBackStack() },
                            onOpenEasterEgg = { navController.navigateToEasterEgg() },
                            onNavigateToHiddenApps = { navController.navigateToHiddenApps() },
                            onNavigateToExploreCarousels = { navController.navigateToExploreCarousels() },
                            onScanQr = { navController.navigateToQrScan() },
                        )

                        hiddenApps(onBackClick = { navController.popBackStack() })

                        exploreCarousels(onBackClick = { navController.popBackStack() })

                        easterEgg(onBackClick = { navController.popBackStack() })
                    }
                }
            }
        }
    }
}
