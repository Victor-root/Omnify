package com.looker.droidify.compose.appDetail

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.SystemClock
import android.util.Log
import android.widget.Toast
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.looker.droidify.compose.components.PageTranslation
import com.looker.droidify.compose.components.htmlPlainText
import com.looker.droidify.compose.externalApps.ChangelogPage
import com.looker.droidify.data.encryption.sha256Hex
import com.looker.droidify.BuildConfig
import com.looker.droidify.R
import com.looker.droidify.data.AppRepository
import com.looker.droidify.data.FollowedSource
import com.looker.droidify.data.InstalledRepository
import com.looker.droidify.data.RepoRepository
import com.looker.droidify.data.externalSourceOwns
import com.looker.droidify.data.followedSourceOf
import com.looker.droidify.data.listedUnder
import com.looker.droidify.data.mixesPrereleases
import com.looker.droidify.data.offeredUnder
import com.looker.droidify.data.preferringInstalledKey
import com.looker.droidify.data.presentingRepository
import com.looker.droidify.data.takesUpdates
import com.looker.droidify.data.model.androidRequired
import com.looker.droidify.data.model.App
import com.looker.droidify.data.model.Html
import com.looker.droidify.data.signerMismatch
import com.looker.droidify.compose.components.DescriptionTranslation
import com.looker.droidify.compose.components.SupportedLanguages
import com.looker.droidify.compose.components.languageNames
import com.looker.droidify.data.model.Package
import com.looker.droidify.data.model.PackageName
import com.looker.droidify.data.model.Repo
import com.looker.droidify.data.model.selectForDevice
import com.looker.droidify.datastore.CustomButtonRepository
import com.looker.droidify.datastore.SettingsRepository
import com.looker.droidify.datastore.get
import com.looker.droidify.datastore.installSourceChoice
import com.looker.droidify.datastore.model.CustomButton
import com.looker.droidify.external.LinkedChangelog
import com.looker.droidify.external.PrereleaseMode
import com.looker.droidify.installer.ApkDownloads
import com.looker.droidify.installer.InstallManager
import com.looker.droidify.installer.installers.shizuku.ShizukuState
import com.looker.droidify.installer.model.InstallState
import com.looker.droidify.installer.model.installFrom
import com.looker.droidify.network.DataSize
import com.looker.droidify.network.ApkFileDownloader
import com.looker.droidify.network.Downloader
import com.looker.droidify.network.NetworkResponse
import com.looker.droidify.network.ProgressListener
import com.looker.droidify.network.downloadPercentBy
import com.looker.droidify.datastore.model.TranslationEngine
import com.looker.droidify.external.ExternalApi
import com.looker.droidify.external.ExternalApp
import com.looker.droidify.external.ExternalAppRepository
import com.looker.droidify.translation.TranslationManager
import com.looker.droidify.translation.translateHtml
import com.looker.droidify.utility.diagnostics.DiagnosticLog
import com.looker.droidify.utility.apk.InstalledApkLocaleReader
import com.looker.droidify.utility.apk.RangeCapableMirrors
import com.looker.droidify.utility.apk.RemoteApkIconReader
import com.looker.droidify.utility.apk.RemoteApkLocaleReader
import com.looker.droidify.utility.apk.RemoteApkManifestReader
import com.looker.droidify.utility.apk.readApkManifest
import com.looker.droidify.utility.common.androidTooOldMessage
import com.looker.droidify.utility.common.cache.Cache
import com.looker.droidify.utility.common.extension.asStateFlow
import com.looker.droidify.utility.common.extension.calculateHash
import com.looker.droidify.utility.common.extension.getPackageInfoCompat
import com.looker.droidify.utility.common.extension.installedWithDifferentSignature
import com.looker.droidify.utility.common.extension.installerSourceLabel
import com.looker.droidify.utility.common.extension.isInstalledFromGooglePlay
import com.looker.droidify.utility.common.extension.singleSignature
import com.looker.droidify.utility.common.extension.versionCodeCompat
import com.looker.droidify.utility.text.StyledHtml
import com.looker.droidify.utility.text.toStyledHtml
import com.looker.droidify.work.BatchUpdateProgress
import com.looker.droidify.work.UpdateAllWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

@HiltViewModel
class AppDetailViewModel @Inject constructor(
    private val appRepository: AppRepository,
    private val repoRepository: RepoRepository,
    private val customButtonRepository: CustomButtonRepository,
    private val settingsRepository: SettingsRepository,
    private val installManager: InstallManager,
    private val installedRepository: InstalledRepository,
    private val downloader: Downloader,
    private val apkFileDownloader: ApkFileDownloader,
    private val translationManager: TranslationManager,
    private val externalApi: ExternalApi,
    private val externalAppRepository: ExternalAppRepository,
    private val batchProgress: BatchUpdateProgress,
    private val apkDownloads: ApkDownloads,
    @param:ApplicationContext private val context: Context,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    /** State of the description "Translate" toggle. */
    private val _descriptionTranslation =
        MutableStateFlow<DescriptionTranslation>(DescriptionTranslation.Original)
    val descriptionTranslation: StateFlow<DescriptionTranslation> = _descriptionTranslation

    /** Whether the user picked a translation engine. The Translate button is hidden when off. */
    val translationEnabled: StateFlow<Boolean> = settingsRepository.data
        .map { it.translationEngine != TranslationEngine.NONE }
        .asStateFlow(false)

    /** Translates the summary + description (HTML) + what's-new into the device language. Never throws. */
    fun translateDescription(summary: String, descriptionHtml: String, whatsNew: String) {
        if (summary.isBlank() && descriptionHtml.isBlank() && whatsNew.isBlank()) return
        viewModelScope.launch { translateBoth(summary, descriptionHtml, whatsNew, notifyError = true) }
    }

    /** When the auto-translate setting is on, translates on screen entry — but only if the description
     *  is actually in another language (detected on-device), so a description already in the user's
     *  language is left alone. */
    fun maybeAutoTranslate(summary: String, descriptionHtml: String, whatsNew: String) {
        if (_descriptionTranslation.value != DescriptionTranslation.Original) return
        if (descriptionHtml.isBlank()) return
        viewModelScope.launch {
            val settings = settingsRepository.getInitial()
            if (settings.translationEngine == TranslationEngine.NONE) return@launch
            if (!settings.autoTranslate) return@launch
            val target = java.util.Locale.getDefault().language
            val detected = runCatching {
                translationManager.detectLanguage(htmlPlainText(descriptionHtml))
            }.getOrNull()
            if (detected != null && detected != "und" && detected != target) {
                translateBoth(summary, descriptionHtml, whatsNew, notifyError = false, source = detected)
            }
        }
    }

    /** [source] is the description's language when the caller has already worked it out. */
    private suspend fun translateBoth(
        summary: String,
        descriptionHtml: String,
        whatsNew: String,
        notifyError: Boolean,
        source: String? = null,
    ) {
        _descriptionTranslation.value = DescriptionTranslation.Loading
        val target = java.util.Locale.getDefault().language
        val description = htmlPlainText(descriptionHtml)
        // One language for all three, read off the description since it is by far the longest of them.
        // A summary of a few words, or a what's-new line that is just a version number, gets identified
        // as almost anything on its own, and an on-device engine would then load a different language
        // model for each of the three (see TranslationManager.translate).
        val detectedSource = source ?: runCatching {
            translationManager.detectLanguage(description.ifBlank { summary })
        }.getOrNull()?.takeIf { it != "und" }
        val result = runCatching {
            coroutineScope {
                val translatedSummary = async {
                    if (summary.isBlank()) "" else translationManager.translate(summary, target, detectedSource)
                }
                // As HTML, so the translation keeps the description's paragraphs, lists and links.
                val translatedDescription = async {
                    if (description.isBlank()) {
                        ""
                    } else {
                        translationManager.translateHtml(descriptionHtml, target, detectedSource)
                    }
                }
                val translatedWhatsNew = async {
                    if (whatsNew.isBlank()) "" else translationManager.translate(whatsNew, target, detectedSource)
                }
                DescriptionTranslation.Translated(
                    summary = translatedSummary.await(),
                    description = translatedDescription.await(),
                    whatsNew = translatedWhatsNew.await(),
                )
            }
        }
        _descriptionTranslation.value = result.getOrElse { error ->
            // The message the user gets can only ever say "it didn't work", so the reason has to go
            // somewhere: without this a failing engine, a missing model or a language it doesn't
            // support all look identical from outside.
            Log.w(TAG, "Translation failed ($detectedSource -> $target)", error)
            if (notifyError) {
                Toast.makeText(context, R.string.translation_failed, Toast.LENGTH_SHORT).show()
            }
            DescriptionTranslation.Failed
        }
    }

    fun showOriginalDescription() {
        _descriptionTranslation.value = DescriptionTranslation.Original
    }

    /** The changelog page, read in the app when the app's changelog link allows it ([linkedChangelog]). */
    val changelog = ChangelogPage(
        viewModelScope,
        PageTranslation(viewModelScope, translationManager, settingsRepository, context, "Changelog", newestFirst = true),
    )

    fun openChangelog(linked: LinkedChangelog) = changelog.load { externalApi.fetchLinkedChangelogHtml(linked) }

    val packageName: String = requireNotNull(savedStateHandle[CATALOGUE_PACKAGE_ARG]) {
        "Required argument '$CATALOGUE_PACKAGE_ARG' was not found in SavedStateHandle"
    }

    val customButtons: StateFlow<List<CustomButton>> = customButtonRepository.buttons
        .asStateFlow(emptyList())

    /** The catalogue's category names in the app's language, by their defaultName: what the page's category
     *  tags show, where the app's own data only carries the English key. */
    val categoryNames: StateFlow<Map<String, String>> = appRepository.categories
        .map { categories -> categories.associate { it.defaultName to it.name } }
        .asStateFlow(emptyMap())

    /** Current install state of this package (null when nothing is in progress). */
    val installState: StateFlow<InstallState?> = installManager.state
        .map { it[PackageName(packageName)] }
        .asStateFlow(null)

    /** Bumped to force [installedInfo] to re-read the package manager — notably on screen resume, since
     *  a system uninstall isn't always reported through [installManager]'s state alone. */
    private val installedRefresh = MutableStateFlow(0)

    fun refreshInstalled() {
        installedRefresh.value++
    }

    // Declared here, ahead of installedInfo below (which reads it inside a combine()), rather than in
    // its original position further down the file: a property initializer reading another val that's
    // still declared later in the class body sees that val's pre-initialization JVM default (null for
    // a StateFlow) rather than its real value, since class properties initialize top-to-bottom in
    // source order — the same "leaking this" hazard the trackSourceLocaleCrossCheck/init-block comment
    // below already documents for baseSupportedLanguages, hit again here for the same reason.
    // Diagnostics only: when the page was asked for, to time each step of opening it.
    private val openedAt = if (BuildConfig.DIAGNOSTICS) SystemClock.elapsedRealtime() else 0L

    /** The last description read by [styledDescription], with what it read: a sync emits the same app
     *  again and again, and reading it costs tens of milliseconds on a slow phone. */
    private var lastDescription: Pair<Html, StyledHtml?>? = null

    /** [description] read into styled text, here on the flow's thread rather than on the main thread
     *  while the page is first drawn, where it took the best part of that frame. */
    private fun styledDescription(description: Html): StyledHtml? {
        lastDescription?.let { (html, styled) -> if (html == description) return styled }
        return description.takeIf { it.isNotBlank() }?.toStyledHtml().also { lastDescription = description to it }
    }

    val state: StateFlow<AppDetailState> = combine(
        appRepository.getApp(PackageName(packageName)),
        settingsRepository.get { cataloguePrereleasesOf(packageName) }.distinctUntilChanged(),
        settingsRepository.get { followedSources[packageName] }.distinctUntilChanged(),
        installedRepository.getStream(packageName).map { it?.signature }.distinctUntilChanged(),
    ) { apps, prereleases, followed, installedSigner ->
            if (BuildConfig.DIAGNOSTICS) {
                DiagnosticLog.log(
                    "App detail: catalogue read ${SystemClock.elapsedRealtime() - openedAt} ms after opening " +
                        "(${apps.size} repositories, ${apps.sumOf { it.packages?.size ?: 0 }} versions)",
                )
            }
            when {
                apps.isEmpty() -> AppDetailState.NotFound(packageName)
                else -> {
                    val allPackages = apps.flatMap {
                        val repo = repoRepository.getRepo(it.repoId.toInt())
                        if (repo != null && it.packages != null) {
                            it.packages.map { pkg -> pkg to repo }
                        } else {
                            emptyList()
                        }
                    }.sortedByDescending { (pkg, _) -> pkg.manifest.versionCode }
                    // The same app can come from several repos (e.g. F-Droid + IzzyOnDroid) that ship
                    // different newest versions. apps.first() is just one of them, and its suggested code
                    // is only that repo's own max — so if the older repo wins, Install/Update would cap
                    // there and ignore a newer build elsewhere. Use the newest version across all repos as
                    // the suggested version, so the whole screen offers the most recent build wherever it
                    // lives (device-compatibility is still applied later by selectForDevice), among the
                    // builds the app's pre-release choice offers: a beta above it is not one to install.
                    // The page wears the look of the repository the app is taken from, the same one its rows
                    // in the lists wear (see presentingRepository), else that of the first one.
                    val presenting = presentingRepository(
                        followed = followed?.let(FollowedSource::parse),
                        installedSigner = installedSigner,
                        packages = allPackages,
                    )
                    val base = apps.firstOrNull { it.repoId.toInt() == presenting } ?: apps.first()
                    val newest = allPackages.offeredUnder(prereleases).firstOrNull()?.first?.manifest
                    val app = if (newest != null) {
                        base.copy(
                            metadata = base.metadata.copy(
                                suggestedVersionCode = newest.versionCode,
                                suggestedVersionName = newest.versionName,
                            ),
                        )
                    } else {
                        base
                    }
                    AppDetailState.Success(
                        app = app,
                        description = styledDescription(app.metadata.description),
                        // The versions the pre-release choice shows: betas hidden leave the list too.
                        packages = allPackages.listedUnder(prereleases),
                        prereleases = prereleases,
                        hasPrereleaseChoice = allPackages.mixesPrereleases(),
                    )
                }
            }.also {
                if (BuildConfig.DIAGNOSTICS) {
                    DiagnosticLog.log(
                        "App detail: page data ready ${SystemClock.elapsedRealtime() - openedAt} ms after opening",
                    )
                }
            }
        }
        .onStart { emit(AppDetailState.Loading) }
        // The map above resolves each repo and rebuilds the package list; keep that off the main
        // thread so opening a detail page (and the Room re-emissions during a sync) never ANRs.
        .flowOn(Dispatchers.Default)
        .asStateFlow(AppDetailState.Loading)

    /**
     * The real installed version + where it was installed from, or null when not installed. Read
     * from the package manager (re-read on any install/uninstall, and on resume via [installedRefresh])
     * so the detail screen shows what's actually on the device — e.g. a fork installed over the upstream
     * package keeps its own version.
     */
    val installedInfo: StateFlow<InstalledInfo?> =
        combine(
            installManager.state,
            installedRefresh,
            // Authoritative package-change signal for this package (kept up to date by
            // InstalledAppReceiver), so an uninstall from this screen flips the button to Install
            // without waiting for a resume or hitting a resume-timing race.
            installedRepository.getStream(packageName),
            // The catalogue's own declared signer(s) for this app, needed to tell whether whatever is
            // installed under this package name is actually a build of this catalogue entry — see
            // readInstalledInfo's signatureMismatch.
            state,
        ) { _, _, _, currentState -> currentState }
            .map { readInstalledInfo(it) }
            .flowOn(Dispatchers.Default)
            .asStateFlow(null)

    /** The tracked external sources of this same app, switched on: the version list shows each one
     *  as a tab of its own, next to the repositories. */
    val externalSources: StateFlow<List<ExternalApp>> = externalAppRepository.apps
        .map { apps -> apps.filter { it.packageName == packageName && it.enabled } }
        .distinctUntilChanged()
        .flowOn(Dispatchers.Default)
        .asStateFlow(emptyList())

    /** The source the user follows for this app's updates, see [UpdateSourceChoice]. */
    val updateSource: StateFlow<UpdateSourceChoice> = combine(
        state,
        externalAppRepository.apps,
        settingsRepository.get { followedSources[packageName] },
    ) { currentState, externalApps, stored ->
        val success = currentState as? AppDetailState.Success ?: return@combine UpdateSourceChoice()
        val followed = followedSourceOf(stored, packageName, success.packages.map { it.second.id }, externalApps)
        UpdateSourceChoice(followed = followed, fellBack = stored != null && followed == null)
    }.distinctUntilChanged().flowOn(Dispatchers.Default).asStateFlow(UpdateSourceChoice())

    /** Follows [source] for this app's updates. */
    fun follow(source: FollowedSource) {
        viewModelScope.launch { settingsRepository.setFollowedSource(packageName, source.stored) }
    }

    /** Sets what this app's betas do in the catalogue (see Settings.cataloguePrereleases). */
    fun setPrereleases(mode: PrereleaseMode) {
        viewModelScope.launch { settingsRepository.setCataloguePrereleases(packageName, mode) }
    }

    /**
     * The tracked external source, rather than this catalogue entry, that takes this app's updates: the
     * one the user follows, else whichever is responsible for the copy on the device. That second rule
     * is [externalSourceOwns], shared with the Updates tab and the automatic installer, and its own doc
     * comment explains what settles it. The signature half is [InstalledInfo.signatureMismatch], which
     * this screen already computes against every version this entry has ever declared rather than just
     * the one it would install.
     *
     * The catalogue's build is then not an update, whatever the version codes say: they belong to two
     * numberings that were never meant to be compared. F-Droid rebuilds Every Door with its own
     * per-architecture recipe, so its 6.0.0 carries a higher code than the developer's own 7.1.0, and
     * this page offered it as one.
     *
     * Only the page's headline action changes, to that source's own update. The version list below is
     * untouched, so installing the catalogue's build on purpose is still there for whoever wants it,
     * next to following another source, which is where a deliberate change of source belongs.
     */
    val externalUpdater: StateFlow<ExternalApp?> = combine(
        externalAppRepository.apps,
        installedInfo,
        updateSource,
    ) { externalApps, installed, choice ->
        if (installed == null) return@combine null
        externalApps.firstOrNull { app ->
            app.packageName == packageName &&
                app.takesUpdates(choice.followed) {
                    !app.isForeignCopy(installed.signer) &&
                        externalSourceOwns(
                            ownsInstalled = app.ownsInstalled(installed.version),
                            catalogueDidNotSignIt = installed.signatureMismatch,
                        )
                }
        }
    }.flowOn(Dispatchers.Default).asStateFlow(null)

    /** Whether [externalUpdater] has one: the catalogue's build is then no update. */
    val externallySourced: StateFlow<Boolean> = externalUpdater
        .map { it != null }
        .asStateFlow(false)

    /** Whether this app is in the user's favourites. */
    val isFavourite: StateFlow<Boolean> = settingsRepository.get { favouriteApps }
        .map { packageName in it }
        .asStateFlow(false)

    /** Whether this app is hidden from every app listing. */
    val isHidden: StateFlow<Boolean> = settingsRepository.get { hiddenApps }
        .map { packageName in it }
        .asStateFlow(false)

    /** Whether this app installs with Google Play as its install source, or null when no choice is
     *  offered (see [installSourceChoice]). */
    val playStoreInstallSource: StateFlow<Boolean?> = settingsRepository.installSourceChoice()
        .map { omnifyApps -> omnifyApps?.let { packageName !in it } }
        .asStateFlow(null)

    /** Whether the tablet-landscape two-pane detail layout is allowed at all (the Settings toggle) — a
     *  screen still only actually shows it when it's also tablet-width and landscape. */
    val splitViewEnabled: StateFlow<Boolean> = settingsRepository.get { splitViewEnabled }
        .asStateFlow(true)

    /** Whether this page's accent colour should follow the app's own icon instead of the app-wide theme
     *  colour (the Settings toggle). */
    val accentMatchesAppIcon: StateFlow<Boolean> = settingsRepository.get { accentMatchesAppIcon }
        .asStateFlow(false)

    /** Whether the version list should also list releases this device can't install (the Settings
     *  toggle). Off, they are simply absent, which is right for nearly everyone but hides why an app
     *  offers fewer versions here than its repository actually publishes. */
    val showIncompatibleVersions: StateFlow<Boolean> = settingsRepository.get { incompatibleVersions }
        .asStateFlow(false)

    /** Adds or removes this app from the user's favourites. */
    fun toggleFavourite() {
        viewModelScope.launch { appRepository.addToFavourite(PackageName(packageName)) }
    }

    /** Hides or unhides this app from every app listing. */
    fun toggleHidden() {
        viewModelScope.launch { settingsRepository.toggleHidden(packageName) }
    }

    /** Switches this app between Google Play and Omnify as its install source. */
    fun toggleInstallSource() {
        viewModelScope.launch { settingsRepository.toggleOmnifyInstallSource(packageName) }
    }

    /**
     * Live download progress (bytes received, total, speed), or null when no download is
     * running. Drives the progress bar shown before the system install starts.
     *
     * Two sources, because a download of this app can be started from two places: this app's page
     * ([ApkDownloads], which outlives the page, so coming back to it finds the download still going),
     * and a batch "update all" running in the background ([BatchUpdateProgress]). Opening an app's page
     * while the batch was downloading that very app used to show an idle screen, since only the
     * first source existed here, and the batch is exactly when the wait is longest. The page's own
     * download wins when both somehow apply, being the one the user is watching.
     */
    val downloadStatus: StateFlow<DownloadStatus?> =
        combine(apkDownloads.active, batchProgress.state) { own, batch ->
            own[packageName]?.status ?: batch?.items?.get(packageName)?.download
        }.asStateFlow(null)

    private val _downloadTargetVersionCode = MutableStateFlow<Long?>(null)

    /**
     * versionCode of whichever release [downloadStatus]/[installState] currently applies to — set the
     * moment a download starts and dropped once that release is installed (see
     * [forgetTargetOnceInstalled]). Lets the version list show progress on
     * the specific row the user tapped instead of only in the hero card, which stays out of view once
     * the user has scrolled down to the list.
     *
     * Same two sources as [downloadStatus], and for the same reason: a batch "update all" downloading
     * this app is shown on this page, so the version list has to be able to mark the row it is
     * fetching too, instead of leaving the progress visible only in the hero card at the top.
     */
    val downloadTargetVersionCode: StateFlow<Long?> =
        combine(_downloadTargetVersionCode, batchProgress.state) { own, batch ->
            own ?: batch?.items?.get(packageName)?.versionCode
        }.asStateFlow(null)

    /**
     * Set when the freshly-downloaded APK is signed by a different key than the copy already
     * installed on the device. Android can't update across signers, so the UI shows a dialog asking
     * the user to uninstall the existing app first, instead of firing a doomed system install.
     */
    private val _signatureConflict = MutableStateFlow<InstallConflict?>(null)
    val signatureConflict: StateFlow<InstallConflict?> = _signatureConflict

    fun dismissSignatureConflict() {
        _signatureConflict.value = null
    }

    /**
     * Confirms the signature-conflict dialog: uninstalls the differently-signed copy and, once it's
     * actually gone, automatically installs the new APK that was already downloaded and verified for
     * this update (see [InstallManager.reinstall]) — rather than just uninstalling and stopping there,
     * which used to leave the app not installed at all until the user noticed and tapped Install again
     * by hand. [InstallConflict.cacheFileName] is only null for the system-app case, which never shows
     * this confirm action in the first place (see [AppDetailScreen]'s dialog).
     */
    fun confirmSignatureConflictUninstall() {
        val conflict = _signatureConflict.value
        _signatureConflict.value = null
        viewModelScope.launch {
            if (conflict?.packageName != null && conflict.cacheFileName != null) {
                installManager.reinstall(PackageName(conflict.packageName), conflict.cacheFileName)
            } else {
                installManager.uninstall(PackageName(packageName))
            }
        }
    }

    /** Repo the user picked to install from via the version tabs, or null to auto-pick across every
     *  repo that offers this app. The repository followed for its updates comes first, see
     *  [installOrUpdate]. */
    private val _preferredRepoId = MutableStateFlow<Int?>(null)

    /** Choose which repo the install/update action pulls from when several offer this app. */
    fun setPreferredRepo(repoId: Int) {
        _preferredRepoId.value = repoId
    }

    /**
     * The not-yet-installed app's real supported languages, read directly from its APK's compiled
     * resources (see [RemoteApkLocaleReader]) instead of the F-Droid store-listing approximation —
     * null until resolved (or if the app is installed, since tier 1 below wins then and this is never
     * needed). Kept updated by [trackRemoteApkLocales], started once in [init].
     */
    private val _remoteApkLocales = MutableStateFlow<List<String>?>(null)

    /** True while [trackRemoteApkLocales] has an actual fetch in flight — distinct from
     *  [_remoteApkLocales] staying null forever once that fetch gives up, which is *not* loading. */
    private val _remoteApkPending = MutableStateFlow(false)

    /**
     * The app's real icon, extracted straight from its release APK ([RemoteApkIconReader]) and cached
     * locally ([CatalogRemoteIconCache]) — only ever populated when the repo's own index declares no
     * icon at all (confirmed real: F-Droid's official repo, for PPSSPP) AND the app isn't installed
     * (which would otherwise fall back to its on-device launcher icon instead — see
     * [com.looker.droidify.compose.appDetail.AppDetailScreen]'s header, which tries that first). Null
     * until resolved, or if it never applies/the extraction fails — the header then falls back to its
     * existing chain exactly as before this existed. Kept updated by [trackRemoteIcon], started once in
     * [init].
     */
    private val _remoteIcon = MutableStateFlow<File?>(null)
    val remoteIcon: StateFlow<File?> = _remoteIcon

    /**
     * True once a check has actively CONFIRMED that the app's real compiled manifest carries no
     * component reachable via a push (FCM/GCM) intent action, despite [declaresPushCapability] flagging
     * the permission from the index alone — i.e. the permission is a vestigial declaration for this
     * specific build, not a real dependency (see [RemoteApkManifestReader]'s own doc comment for a real
     * example: a de-Googled Signal fork whose push-receiving services are entirely removed from its
     * manifest while the permission itself was left declared). False is the safe default: nothing
     * checked yet, the app doesn't even declare the permission, or the check couldn't complete — the
     * Google-services card keeps showing the index-only signal until this actively contradicts it, never
     * the other way around. Kept updated by [trackPushComponentVerification], started once in [init].
     */
    private val _pushCapabilityConfirmedAbsent = MutableStateFlow(false)
    val pushCapabilityConfirmedAbsent: StateFlow<Boolean> = _pushCapabilityConfirmedAbsent

    /**
     * Result of cross-checking a default-English-only [baseSupportedLanguages] against the app's own
     * published source code — see [trackSourceLocaleCrossCheck]. Null until that check has run (or if
     * it never applies/can't run); a list once it has, "en" alone meaning it agrees nothing further
     * exists, anything more meaning it found a language the compiled-resource check above missed.
     */
    private val _sourceCrossCheck = MutableStateFlow<List<String>?>(null)

    /** True while [trackSourceLocaleCrossCheck] has an actual check in flight — same distinction as
     *  [_remoteApkPending], for the same reason. */
    private val _sourceCrossCheckPending = MutableStateFlow(false)

    /** The base language detected from the app's own source strings (see [ExternalApi.detectBaseLanguage]),
     *  set only for the default-English-only case — a non-null value other than "en" is the real single
     *  language of a monolingual app the unqualified default was merely assumed to be English. Null when
     *  not applicable, not resolved, or undetermined. */
    private val _detectedBaseLanguage = MutableStateFlow<String?>(null)

    /**
     * Locale codes the app is translated into (its supported languages), for the detail screen's
     * "supported languages" section, most reliable first:
     * 1. Installed via a normal (non-split) APK: the real UI languages read from it (the truth — what
     *    the user actually sees in the app).
     * 1b. Installed via Android App Bundle language splits (confirmed real: Brave — split_config.en.apk/
     *    split_config.fr.apk present, ~85 real UI languages absent): the base APK alone can only ever
     *    answer "which languages happen to be installed on THIS device," never "which does this app
     *    support" — the OS only fetches the splits matching the device's own configured languages. Still
     *    unioned with tier 2 below rather than trusted alone, exactly because it's known incomplete here.
     * 2. Not installed (or a split install still being cross-checked): the real UI languages read
     *    directly from the not-yet-downloaded release APK's own compiled resources
     *    ([_remoteApkLocales]) — typically distributed as one universal, non-split build even for an app
     *    that also ships as a Bundle, so this sees the complete picture a split install's own base APK
     *    can't. Resolved in the background (see [trackRemoteApkLocales]); this section shows tier 3
     *    until it resolves.
     * 3. The F-Droid store-listing translations from the index — an approximation, since an app can
     *    ship a translated UI without a translated store listing (and vice versa). Only actually shown
     *    while tier 2 is still resolving, or if it fails (network error, a repo host that doesn't
     *    support range requests, ...).
     */
    private val baseSupportedLanguages: StateFlow<SupportedLanguages> = combine(
        state.map { (it as? AppDetailState.Success)?.app?.appId }.distinctUntilChanged(),
        installedInfo,
        _remoteApkLocales,
        _remoteApkPending,
    ) { appId, installed, remoteLocales, remotePending ->
        // A signature mismatch means the package name is occupied by a DIFFERENT app (a different
        // signer) that merely shares the id — reading its on-disk APK would report that foreign app's
        // languages as this catalogue entry's. Treat that as not-installed for the locale read, exactly
        // as the sibling push-capability check does (see trackPushComponentVerification), so the real
        // release is fetched instead (trackRemoteApkLocales makes the same exception).
        val trustInstalled = installed != null && !installed.signatureMismatch
        val apkLocales = if (trustInstalled) installedApkLocales() else emptyList()
        when {
            // Installed, and either a normal (non-split) install where that's already the complete
            // picture, or a split install whose remote cross-check (tier 1b above) already ran and found
            // nothing to add -> trust the installed read outright.
            apkLocales.isNotEmpty() && remoteLocales.isNullOrEmpty() && !remotePending ->
                SupportedLanguages(apkLocales, reliable = true)
            // Not installed, or installed via splits and still (or now) cross-checked against the real
            // release -> equally reliable, unioned with whatever the installed splits already confirmed
            // rather than replacing it (either side can legitimately see a locale the other one misses).
            // An empty *result* from the remote check alone is excluded here on purpose: unlike a local
            // file read (essentially never fails the way a remote fetch can), a download coming back with
            // zero locale-specific resource configs can just as easily mean the fetch/parse silently
            // missed something as it can mean a genuinely unlocalized app — a false "not translated" is
            // worse than falling back to the approximation below, so it's treated as inconclusive.
            !remoteLocales.isNullOrEmpty() ->
                SupportedLanguages((apkLocales + remoteLocales).distinct().sorted(), reliable = true)
            // Not installed (or split-installed) and not yet confirmed: only the store-listing
            // translations, which may differ from the app's UI -> present as approximate so we never
            // wrongly claim a language isn't translated.
            appId != null -> SupportedLanguages(appRepository.supportedLocales(appId), reliable = false)
            else -> SupportedLanguages(emptyList(), reliable = false)
        }
    }.distinctUntilChanged().flowOn(Dispatchers.Default).asStateFlow(SupportedLanguages())

    init {
        // Both read state (declared above) directly; trackSourceLocaleCrossCheck also reads
        // baseSupportedLanguages, just declared above this block — a property is only assigned once its
        // own initializer line runs, so this init block must come after it, not before (a launch{} body
        // can start right away and hit that gap: a real NullPointerException from combine() reading
        // baseSupportedLanguages while it was still null, confirmed via a real crash log, when this init
        // block was placed above it instead).
        // On Dispatchers.Default: each of them resumes after its network reads to scan ZIP central
        // directories, inflate and parse APK entries, query the package manager and read or write local
        // files, none of which belongs on the main thread. They only write MutableStateFlows.
        viewModelScope.launch(Dispatchers.Default) { trackRemoteApkLocales() }
        viewModelScope.launch(Dispatchers.Default) { trackSourceLocaleCrossCheck() }
        viewModelScope.launch(Dispatchers.Default) { trackPushComponentVerification() }
        viewModelScope.launch(Dispatchers.Default) { trackRemoteIcon() }
        viewModelScope.launch { forgetTargetOnceInstalled() }
    }

    /**
     * Drops the version just installed as the target once the device has it. [installState] stays on
     * Installed from then on, so a target kept any longer would read as an install still to come as soon
     * as that version is gone: uninstalled, or replaced by another one, from outside this page.
     */
    private suspend fun forgetTargetOnceInstalled() {
        installState.collectLatest { installState ->
            if (installState != InstallState.Installed) return@collectLatest
            val target = _downloadTargetVersionCode.value ?: return@collectLatest
            installedInfo.first { it?.versionCode == target }
            _downloadTargetVersionCode.compareAndSet(target, null)
        }
    }

    /**
     * [baseSupportedLanguages], cross-checked against the app's own published source code (see
     * [trackSourceLocaleCrossCheck]) whenever that compiled-resource-based check either never became
     * reliable at all (tier 3, the store-listing approximation) or found only the default English and
     * nothing else — the two cases it's known to sometimes fall short (see
     * [com.looker.droidify.compose.components.SupportedLanguagesSection]'s own doc comment on the
     * latter; a real example of the former — a Codeberg-hosted app whose compiled-resource check never
     * resolved at all — is what surfaced the need to also cover it here). A tier-3 result that the
     * cross-check actually resolves is replaced outright (a real source-code answer beats a guess,
     * whatever it finds); the English-only case behaves as before — a second, disagreeing opinion is
     * folded straight in as an additional language, a second, *agreeing* opinion upgrades the existing
     * caveat to an actual confirmation ([SupportedLanguages.sourceCrossChecked]) instead of just
     * repeating the same single-method answer a second time. Deliberately does not otherwise touch or
     * reorder the tiers above: this is a second opinion for the cases they're least sure of, not a
     * replacement for the whole system.
     */
    val supportedLanguages: StateFlow<SupportedLanguages> = combine(
        baseSupportedLanguages,
        _sourceCrossCheck,
        _detectedBaseLanguage,
        _remoteApkPending,
        _sourceCrossCheckPending,
    ) { base, sourceLocales, detectedBase, remoteApkPending, sourceCrossCheckPending ->
        val onlyDefaultEnglish = base.reliable && base.codes.size == 1 &&
            base.codes.single().equals("en", ignoreCase = true)
        val withoutDetection = when {
            sourceLocales == null -> base
            !base.reliable -> SupportedLanguages(codes = sourceLocales, reliable = true)
            onlyDefaultEnglish && sourceLocales.any { !it.equals("en", ignoreCase = true) } ->
                base.copy(codes = (base.codes + sourceLocales).distinct())
            onlyDefaultEnglish -> base.copy(sourceCrossChecked = true)
            else -> base
        }
        // A monolingual app whose single "language" is only the unqualified default the resource table
        // assumes is English: when its base strings were actually detected to be some OTHER language,
        // that's the real (and only) language — replace the mislabelled lone "en" outright. This catches
        // both the reliable default-English-only result AND the unreliable tier-3 result a monolingual
        // app falls into (empty remote read), since either can leave the answer a bare "en". English
        // needs no correction, so a detected "en" (or an undetermined null) leaves the answer untouched.
        // The store listing's languages are only a guess too, and what a monolingual app is really
        // written in beats it: a Russian-only Flutter app often has an English listing beside its own.
        val resolvedToLoneEnglish = withoutDetection.codes.size == 1 &&
            withoutDetection.codes.single().equals("en", ignoreCase = true)
        val merged = if (
            (resolvedToLoneEnglish || !withoutDetection.reliable) &&
            detectedBase != null &&
            !detectedBase.equals("en", ignoreCase = true)
        ) {
            SupportedLanguages(codes = listOf(detectedBase), reliable = true)
        } else {
            withoutDetection
        }
        merged.copy(
            isLoading = remoteApkPending || sourceCrossCheckPending,
            names = languageNames(merged.codes),
        )
    }.distinctUntilChanged().flowOn(Dispatchers.Default).asStateFlow(SupportedLanguages())

    /**
     * Runs the source-code cross-check (see [supportedLanguages]'s own doc comment) whenever
     * [baseSupportedLanguages] either never became reliable at all (tier 3, the store-listing
     * approximation — regardless of what it happens to show) or settled on the default-English-only
     * result, using the app's own `sourceCode` link from the F-Droid index — the same field the
     * "Source code" row links to. Skipped entirely (leaving [_sourceCrossCheck] at null, i.e. no change
     * to what's shown) when there's no such link, it doesn't parse as a supported host, or the repo
     * tree can't be read at all (private repo, network failure, self-hosted instance that turns out not
     * to be Gitea/Forgejo, …) — this is strictly a bonus second opinion, never a reason to block or
     * worsen what's already shown.
     */
    private suspend fun trackSourceLocaleCrossCheck() {
        combine(state, baseSupportedLanguages) { s, base -> s to base }
            .distinctUntilChanged()
            .collectLatest { (currentState, base) ->
                _sourceCrossCheck.value = null
                _detectedBaseLanguage.value = null
                _sourceCrossCheckPending.value = false
                val onlyDefaultEnglish = base.reliable && base.codes.size == 1 &&
                    base.codes.single().equals("en", ignoreCase = true)
                if (base.reliable && !onlyDefaultEnglish) return@collectLatest
                _sourceCrossCheckPending.value = true
                try {
                    val success = currentState as? AppDetailState.Success ?: return@collectLatest
                    val sourceUrl = success.app.links?.sourceCode?.takeIf { it.isNotBlank() }
                        ?: return@collectLatest
                    val ref = externalApi.resolveSource(sourceUrl) ?: return@collectLatest
                    val provider = ref.provider ?: return@collectLatest
                    val probe =
                        ExternalApp(provider = provider, host = ref.host, owner = ref.owner, repo = ref.repo)
                    // Whenever the app could end up labelled English-only — the reliable
                    // default-English-only case, but ALSO the unreliable tier-3 case a monolingual app
                    // falls into (its APK carries no locale-specific config at all, so the remote read
                    // comes back empty and never becomes reliable) — the "en" is only the unqualified
                    // default convention. Detect the app's real base language from its own source strings
                    // so a monolingual non-English app (e.g. a French-only app) is named correctly instead
                    // of shown as English. Only actually applied by [supportedLanguages] when the answer
                    // would otherwise be a lone "en"; harmless (ignored) for a genuinely multilingual app.
                    // Set before fetchSourceLocales' own early-returns below so it applies even when the
                    // source scan finds nothing beyond that same default. We only reach here when the base
                    // is unreliable or default-English-only (see the guard above), i.e. exactly the cases
                    // where an English-only mislabel is possible.
                    _detectedBaseLanguage.value = externalApi.detectBaseLanguage(probe)
                    val sourceLocales = externalApi.fetchSourceLocales(probe)?.takeIf { it.isNotEmpty() }
                        ?: return@collectLatest
                    _sourceCrossCheck.value = sourceLocales
                } finally {
                    // Runs on every exit path (including the early returns above), so isLoading never
                    // gets stuck true when the check is skipped or fails partway through.
                    _sourceCrossCheckPending.value = false
                }
            }
    }

    /**
     * Keeps [pushCapabilityConfirmedAbsent] current. Runs only once the app's declared permissions
     * already match [declaresPushCapability] — nothing to verify otherwise. Installed: asks the OS
     * which components resolve the push intent actions in this exact package
     * ([hasAppOwnedPushComponent] — live, authoritative, and free, no network call at all). Not
     * installed: reads the real compiled manifest of the release this screen would install — from an
     * already-downloaded local copy when one exists, else via [RemoteApkManifestReader] — and runs the
     * same component-level analysis ([pushCapabilityIsVestigial]) on it. Either way, the question is
     * NOT "does any push component exist" but "does any component OUTSIDE a bundled Google library's
     * own namespace exist" — see [isGoogleLibraryComponent] for why, confirmed against a real
     * de-Googled fork whose merged manifest still carries the Firebase library's own generic push
     * components while every app-authored one is gone. Only an *absence* of app-authored components is
     * trusted (see [pushCapabilityConfirmedAbsent]'s "never act on uncertainty" rule) — presence
     * changes nothing, since the index-only signal already shows the warning either way.
     *
     * [downloadStatus] is part of the trigger (its non-null -> null transition at the end of a
     * download re-fires the collector) so that a download that just landed in the cache — e.g. an
     * install attempt a signature conflict then blocked — is re-checked immediately: the state/
     * installedInfo pair alone doesn't change in that case, so nothing else would re-run this.
     */
    private suspend fun trackPushComponentVerification() {
        combine(state, installedInfo, downloadStatus) { s, installed, download ->
            Triple(s, installed, download != null)
        }
            .distinctUntilChanged()
            .collectLatest { (currentState, installed, downloadActive) ->
                if (downloadActive) return@collectLatest
                _pushCapabilityConfirmedAbsent.value = false
                val success = currentState as? AppDetailState.Success ?: return@collectLatest
                val permissionNames = success.packages
                    .flatMap { (pkg, _) -> pkg.manifest.permissions }
                    .mapTo(hashSetOf()) { it.name }
                if (!declaresPushCapability(permissionNames)) return@collectLatest
                // A signer mismatch means whatever's installed under this package name isn't actually a
                // build of this app (see InstalledInfo.signatureMismatch) — querying the OS here would
                // check that *other* app's components, not this one's, so this falls through to the
                // manifest-based path exactly as if nothing were installed at all.
                val confirmedAbsent = if (installed != null && !installed.signatureMismatch) {
                    !hasAppOwnedPushComponent()
                } else {
                    val installable = success.packages
                        .selectForDevice(success.app.metadata.suggestedVersionCode)
                        ?: return@collectLatest
                    val (pkg, repo) = installable
                    // A local, already-downloaded copy (e.g. left over from an install attempt that a
                    // signature conflict blocked) beats any remote read: no network cost at all. Then
                    // the repo's own address; and if THAT host doesn't support range requests
                    // (confirmed against a real one: a GitLab Pages-hosted repo that ignores the Range
                    // header entirely and returns the full, 100+MB file every time), derived mirrors of
                    // the same file on its backing forge (see RangeCapableMirrors) — identity-checked
                    // against the index's declared byte size, and never sent the repo's own
                    // credentials, which belong to the origin host alone. The whole file is never
                    // silently downloaded just to check a warning label.
                    val directUrl = repo.address.removeSuffix("/") + "/" + pkg.apk.name.removePrefix("/")
                    val manifestBytes = cachedManifestBytes(pkg)
                        ?: RemoteApkManifestReader.fetchManifestBytes(downloader, directUrl) {
                            repo.authentication?.let { authentication(it.username, it.password) }
                        }
                        ?: RangeCapableMirrors.candidates(directUrl).firstNotNullOfOrNull { mirrorUrl ->
                            RemoteApkManifestReader.fetchManifestBytes(
                                downloader,
                                mirrorUrl,
                                expectedTotalSize = pkg.apk.size.value,
                            )
                        }
                        ?: return@collectLatest
                    pushCapabilityIsVestigial(manifestBytes) ?: return@collectLatest
                }
                _pushCapabilityConfirmedAbsent.value = confirmedAbsent
            }
    }

    /**
     * The compiled manifest bytes from a fully downloaded, hash-verified local copy of [pkg]'s APK
     * (see [downloadAndInstall]'s own cache, keyed the same way) — null when there's no such cached
     * copy, or it can't be read as a ZIP; the caller then falls back to a remote read. A plain local
     * file read, so unlike [RemoteApkManifestReader] it works regardless of whether the host supports
     * HTTP range requests.
     */
    private fun cachedManifestBytes(pkg: Package): ByteArray? {
        val cacheFileName = pkg.apk.hash.replace('/', '-') + ".apk"
        val file = Cache.getReleaseFile(context, cacheFileName)
        return if (file.exists()) readApkManifest(file) else null
    }

    /**
     * True when the OS resolves a push intent action to a component of this exact installed package
     * whose class is the app's own — not a bundled Google library's (see [isGoogleLibraryComponent]:
     * the Firebase library's own generic components are declared in every app that merely bundles it,
     * so their presence proves nothing about whether the app's own code can receive a push). The live,
     * on-device equivalent of [pushCapabilityIsVestigial]'s manifest analysis, for an app that's
     * already installed, where the real answer is available for free instead of needing a network read.
     */
    @Suppress("DEPRECATION")
    private fun hasAppOwnedPushComponent(): Boolean = PUSH_INTENT_ACTIONS.any { action ->
        val intent = Intent(action).setPackage(packageName)
        val resolved = context.packageManager.queryIntentServices(intent, 0) +
            context.packageManager.queryBroadcastReceivers(intent, 0)
        resolved.any { info ->
            val className = info.serviceInfo?.name ?: info.activityInfo?.name
            className != null && !isGoogleLibraryComponent(className)
        }
    }

    /** The locale codes the installed APK actually ships resources for (its real, boilerplate-filtered
     *  UI languages — see [InstalledApkLocaleReader]). Empty if it can't be read. */
    private fun installedApkLocales(): List<String> =
        InstalledApkLocaleReader.fetchLocales(context.packageManager, packageName).orEmpty()

    /** True when [packageName] was installed from an Android App Bundle's language/density/ABI splits
     *  rather than one monolithic APK — the OS then only ever fetches the splits matching THIS device's
     *  own configuration (confirmed real: an installed Brave carrying split_config.en.apk and
     *  split_config.fr.apk only, out of ~85 languages it actually ships), so [installedApkLocales] alone
     *  can answer "which languages are on this device," never "which does this app support." Used by
     *  [trackRemoteApkLocales] to still cross-check such an app against its real release even though
     *  it's installed. False (and the base APK trusted alone) on any read failure. */
    private fun isInstalledViaSplitApks(): Boolean =
        runCatching { context.packageManager.getApplicationInfo(packageName, 0).splitPublicSourceDirs }
            .getOrNull()?.isNotEmpty() == true

    /**
     * Whenever the app isn't installed at all, or is installed only via App Bundle language splits (see
     * [isInstalledViaSplitApks]) whose base APK can't answer the question alone, and a device-installable
     * package is known, resolves its real supported languages by inspecting the actual (not-yet-
     * downloaded, typically non-split) release APK — cached by APK hash ([AppRepository.cachedApkLocales]/
     * [AppRepository.cacheApkLocales]) so the same build is only ever fetched once, even across app
     * restarts. Runs for the lifetime of the ViewModel; each new distinct (state, installed) pair
     * supersedes whatever fetch was in flight for the previous one.
     */
    private suspend fun trackRemoteApkLocales() {
        combine(state, installedInfo) { s, installed -> s to installed }
            .distinctUntilChanged()
            .collectLatest { (currentState, installed) ->
                _remoteApkLocales.value = null
                _remoteApkPending.value = false
                // Skip the remote fetch only when a GENUINE build of this app is installed (matching
                // signer) as a normal, non-split APK — that on-disk read is already complete. A signer
                // mismatch (a different app under the same package name) or a language-split install
                // both need the real release fetched instead, since the installed base APK either isn't
                // this app at all or can't list the languages the device didn't install.
                val genuinelyInstalled = installed != null && !installed.signatureMismatch
                if (genuinelyInstalled && !isInstalledViaSplitApks()) return@collectLatest
                val success = currentState as? AppDetailState.Success ?: return@collectLatest
                val installable = success.packages
                    .selectForDevice(success.app.metadata.suggestedVersionCode)
                    ?: return@collectLatest
                _remoteApkPending.value = true
                try {
                    val (pkg, repo) = installable
                    val cached = appRepository.cachedApkLocales(pkg.apk.hash)
                    if (!cached.isNullOrEmpty()) {
                        _remoteApkLocales.value = cached
                        return@collectLatest
                    }
                    val url = repo.address.removeSuffix("/") + "/" + pkg.apk.name.removePrefix("/")
                    val locales = RemoteApkLocaleReader.fetchLocales(downloader, url) {
                        repo.authentication?.let { authentication(it.username, it.password) }
                    }
                        // If the origin host ignores Range requests (confirmed real: a GitLab/GitHub
                        // Pages-hosted repo that returns the whole file for every Range), retry against
                        // derived range-capable mirrors of the same file on its backing forge — identity-
                        // checked against the index's declared byte size, and never sent the repo's own
                        // credentials (they belong to the origin host alone). Same fallback the sibling
                        // push-capability read already uses; without it the section was stuck on the
                        // store-listing approximation for every Pages-hosted repo.
                        ?: RangeCapableMirrors.candidates(url).firstNotNullOfOrNull { mirrorUrl ->
                            RemoteApkLocaleReader.fetchLocales(
                                downloader,
                                mirrorUrl,
                                expectedTotalSize = pkg.apk.size.value,
                            )
                        }
                        ?: return@collectLatest
                    // See the comment on the empty-check in supportedLanguages above: a genuinely empty
                    // result from a *download* isn't trusted enough to assert or cache — it falls through
                    // to the store-listing approximation instead of a possibly-wrong "not translated".
                    if (locales.isEmpty()) return@collectLatest
                    appRepository.cacheApkLocales(pkg.apk.hash, locales)
                    _remoteApkLocales.value = locales
                } finally {
                    // Runs on every exit path (including the early returns above), so isLoading never
                    // gets stuck true when the fetch fails or comes back empty.
                    _remoteApkPending.value = false
                }
            }
    }

    /**
     * Extracts the app's real icon straight out of its release APK ([RemoteApkIconReader]) when the
     * repo's own index declares none at all AND the app isn't installed on this device (which would
     * otherwise be the header's own launcher-icon fallback — see [AppDetailScreen], no network read
     * needed for that case). Cached locally by APK hash ([CatalogRemoteIconCache]) so the same build's
     * icon is only ever fetched once, even across app restarts — same caching shape as
     * [trackRemoteApkLocales]'s locale cache. Runs for the lifetime of the ViewModel; each new distinct
     * (state, installed) pair supersedes whatever fetch was in flight for the previous one.
     */
    private suspend fun trackRemoteIcon() {
        combine(state, installedInfo) { s, installed -> s to installed }
            .distinctUntilChanged()
            .collectLatest { (currentState, installed) ->
                _remoteIcon.value = null
                if (installed != null) return@collectLatest
                val success = currentState as? AppDetailState.Success ?: return@collectLatest
                if (success.app.metadata.icon != null) return@collectLatest
                val installable = success.packages
                    .selectForDevice(success.app.metadata.suggestedVersionCode)
                    ?: return@collectLatest
                val (pkg, repo) = installable
                val cached = CatalogRemoteIconCache.iconFile(context, pkg.apk.hash)
                if (cached.exists()) {
                    _remoteIcon.value = cached
                    return@collectLatest
                }
                val url = repo.address.removeSuffix("/") + "/" + pkg.apk.name.removePrefix("/")
                val iconBytes = RemoteApkIconReader.fetchIconBytes(downloader, url) {
                    repo.authentication?.let { authentication(it.username, it.password) }
                }
                    // Same Pages-hosted-repo fallback trackRemoteApkLocales relies on — see its own
                    // comment on this exact retry for why.
                    ?: RangeCapableMirrors.candidates(url).firstNotNullOfOrNull { mirrorUrl ->
                        RemoteApkIconReader.fetchIconBytes(
                            downloader,
                            mirrorUrl,
                            expectedTotalSize = pkg.apk.size.value,
                        )
                    }
                    ?: return@collectLatest
                _remoteIcon.value = CatalogRemoteIconCache.save(context, pkg.apk.hash, iconBytes)
            }
    }

    /** Launches the installed app, if it exposes a launcher activity. */
    fun launch() {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    /** Uninstalls the app. */
    fun uninstall() {
        viewModelScope.launch {
            installManager.uninstall(PackageName(packageName))
        }
    }

    /** Cancels an in-progress download or install. */
    fun cancel() {
        when {
            apkDownloads.cancel(packageName) -> Unit
            // The progress on screen belongs to a running "update all", which owns the download this
            // screen is only showing: there is no local job to cancel, and cancelling the install
            // queue does nothing for a download that hasn't reached it. Stopping the batch is what
            // makes the button do what it says. It stops the whole run, not just this app: see
            // UpdateAllWorker.cancel.
            batchProgress.state.value?.items?.containsKey(packageName) == true ->
                UpdateAllWorker.cancel(context, batchProgress)

            else -> installManager.cancel(PackageName(packageName))
        }
    }

    /** Downloads the best release for *this* device (verifying its hash) and installs it. */
    fun installOrUpdate() {
        if (apkDownloads.isRunning(packageName)) return
        val current = state.value as? AppDetailState.Success ?: return
        // When several repos offer this app, install the best release of the one followed for its
        // updates, or of the one the user picked via the version tabs; otherwise pick across all repos.
        // Either way, [selectForDevice] picks the release that actually runs on this device's CPU/SDK
        // (installing e.g. the arm64 VLC APK on an x86 device fails with NO_MATCHING_ABIS). Fall back to
        // the full set if the chosen repo has nothing installable here.
        val preferredRepoId = (updateSource.value.followed as? FollowedSource.Repository)?.repoId
            ?: _preferredRepoId.value
        val pool = if (preferredRepoId == null) {
            // Signed with the installed copy's key when any repository publishes one (see automaticBuild).
            current.packages.preferringInstalledKey(installedInfo.value?.signer)
        } else {
            current.packages.filter { it.second.id == preferredRepoId }
        }
        val target = pool.selectForDevice(current.app.metadata.suggestedVersionCode)
            ?: current.packages.selectForDevice(current.app.metadata.suggestedVersionCode)
        if (target == null) {
            val required = current.packages.map { it.first }.androidRequired()
            toast(
                message = required?.let(context::androidTooOldMessage)
                    ?: context.getString(R.string.app_not_for_processor),
                long = true,
            )
            return
        }
        startDownload(target.first, target.second, label = current.app.metadata.name)
    }

    /** Downloads and installs a specific release the user picked from the versions list (verifying its
     *  hash), instead of the auto-selected best one. */
    fun installVersion(pkg: Package, repo: Repo) {
        val label = (state.value as? AppDetailState.Success)?.app?.metadata?.name ?: packageName
        startDownload(pkg, repo, label)
    }

    /** Hands [downloadAndInstall] to [ApkDownloads], so leaving this page doesn't stop it. */
    private fun startDownload(pkg: Package, repo: Repo, label: String) {
        if (apkDownloads.isRunning(packageName)) return
        installManager.forgetResult(PackageName(packageName))
        _downloadTargetVersionCode.value = pkg.manifest.versionCode
        apkDownloads.start(packageName, label) { onProgress -> downloadAndInstall(pkg, repo, label, onProgress) }
    }

    private suspend fun downloadAndInstall(
        pkg: Package,
        repo: Repo,
        label: String,
        onProgress: ProgressListener,
    ) {
        // Fail fast before downloading: if the Shizuku installer is selected but not usable, tell the
        // user why instead of downloading an APK that could never be installed.
        ShizukuState.installBlockReason(context, settingsRepository.getInitial().installerType)?.let {
            toast(context.getString(it))
            return
        }
        try {
            val cacheFileName = pkg.apk.hash.replace('/', '-') + ".apk"
            // V2 index file names already start with a slash, e.g. "/An.stop_10.apk".
            // Build the URL the same way the sync layer does (see EntrySyncable): join the
            // repo address (without a trailing slash) to the file name. Using
            // Uri.appendPath() here would percent-encode that leading slash to "%2F" and
            // the server would return an error instead of the APK.
            val url = repo.address.removeSuffix("/") + "/" + pkg.apk.name.removePrefix("/")
            val result = withContext(Dispatchers.IO) {
                // Reuse an already-downloaded, hash-verified APK instead of fetching it again — e.g.
                // after the user uninstalled a differently-signed copy and tapped install a second
                // time. The cache file is keyed by the APK hash, so a different version can't be
                // mistaken for this one.
                val cachedRelease = Cache.getReleaseFile(context, cacheFileName)
                if (cachedRelease.exists() &&
                    cachedRelease.sha256Hex().equals(pkg.apk.hash, ignoreCase = true)
                ) {
                    return@withContext DownloadResult.Ready
                }
                val partialFile = Cache.getPartialReleaseFile(context, cacheFileName)
                val response = apkFileDownloader.download(
                    url = url,
                    target = partialFile,
                    headers = {
                        repo.authentication?.let { authentication(it.username, it.password) }
                    },
                    block = onProgress,
                )
                if (response !is NetworkResponse.Success) {
                    partialFile.delete()
                    return@withContext DownloadResult.Failed(
                        message = context.getString(R.string.external_download_failed, label),
                        cause = response.describe(),
                    )
                }
                // Integrity gate: the index is fetched + signature-verified during sync, so its
                // hash is trusted. Only install if the downloaded APK matches it — this alone
                // guarantees the APK is exactly the one the (signed) index vouches for.
                //
                // We deliberately do NOT additionally check the APK's signing cert against the index's
                // declared signer. The index sometimes records a signer that no hash of the actual APK
                // certificate reproduces (e.g. microG's GmsCore on repo.microg.org), so that check
                // rejects legitimate, hash-verified apps that F-Droid itself installs fine. The hash
                // match above already ties the APK to the trusted index; the separate cross-signer
                // update guard below still prevents installing over an app signed with a different key.
                if (!partialFile.sha256Hex().equals(pkg.apk.hash, ignoreCase = true)) {
                    partialFile.delete()
                    return@withContext DownloadResult.Failed(
                        message = context.getString(R.string.download_mismatch),
                        cause = "hash mismatch",
                    )
                }
                partialFile.copyTo(Cache.getReleaseFile(context, cacheFileName), overwrite = true)
                partialFile.delete()
                DownloadResult.Ready
            }
            when (result) {
                DownloadResult.Ready -> {
                    val releaseFile = Cache.getReleaseFile(context, cacheFileName)
                    // Off the main thread: reading the archive's signing certificates verifies the
                    // whole APK's signature.
                    val differentSigner = withContext(Dispatchers.IO) {
                        context.packageManager.installedWithDifferentSignature(packageName, releaseFile)
                    }
                    if (differentSigner) {
                        // Different signer: Android can't update across keys. The detail screen shows a
                        // dialog — offering to uninstall the existing copy first, unless it's a system
                        // app, which can't be removed (so there's nothing the user can do, and we must
                        // not keep telling them to uninstall in a loop).
                        _signatureConflict.value = InstallConflict(
                            isSystemApp = withContext(Dispatchers.IO) { isSystemApp(packageName) },
                            packageName = packageName,
                            cacheFileName = cacheFileName,
                        )
                    } else {
                        installManager.install(packageName installFrom cacheFileName)
                    }
                }
                is DownloadResult.Failed -> {
                    Log.w(TAG, "Download failed: ${result.cause} (url=$url)")
                    toast(result.message)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Install failed for $packageName", e)
            toast(context.getString(R.string.external_download_failed, label))
        }
    }

    /** True when [packageName] is a system app (or an update to one). Those can't be uninstalled, so a
     *  differently-signed catalogue version can never replace them — there's no point offering it. */
    private fun isSystemApp(packageName: String): Boolean = runCatching {
        val flags = context.packageManager.getApplicationInfo(packageName, 0).flags
        (flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0
    }.getOrDefault(false)

    private suspend fun readInstalledInfo(currentState: AppDetailState): InstalledInfo? {
        val info = runCatching {
            context.packageManager.getPackageInfo(packageName, 0)
        }.getOrNull() ?: return null
        val versionCode = info.versionCodeCompat
        // Android's own installer-of-record can go blank for a package Omnify genuinely installed, once
        // Omnify itself is later uninstalled and reinstalled, even though the package itself was never
        // touched. installedRepository's confirmed-install record is Omnify's own memory of exactly this,
        // used as a fallback only when it's still the version actually on the device right now, so a
        // package later reinstalled by something else still shows its real source.
        val knownInstalledByOmnify = installedRepository.confirmedInstallVersionCode(packageName) == versionCode
        val signer = context.packageManager
            .getPackageInfoCompat(packageName)
            ?.singleSignature
            ?.calculateHash()
        return InstalledInfo(
            version = info.versionName.orEmpty(),
            versionCode = versionCode,
            source = context.installerSourceLabel(packageName, knownInstalledByOmnify),
            signer = signer,
            signatureMismatch = isSignatureMismatch(currentState, signer),
            isSystemApp = isSystemApp(packageName),
            looksLikeGenuineGoogleServices = isGoogleServicesProviderPackage(packageName) &&
                context.isInstalledFromGooglePlay(packageName),
        )
    }

    /**
     * True when whatever is installed under [packageName] is signed by a key none of this catalogue
     * entry's known releases declare — i.e. a *different* app happens to share this package name (a
     * de-Googled Signal fork sharing Signal's real org.thoughtcrime.securesms, say), not an actual build
     * of this app. [signerMismatch] is the one shared definition of the comparison (see
     * [com.looker.droidify.data.InstalledIdentityRepository]); this call site only differs from the
     * shared verified-installed flow in scope — it compares against EVERY known version's signers (not
     * just the suggested one), since being a build of any version of this entry counts here.
     * [installedSigner] is that installed copy's certificate, as [readInstalledInfo] read it.
     */
    private fun isSignatureMismatch(currentState: AppDetailState, installedSigner: String?): Boolean {
        val success = currentState as? AppDetailState.Success ?: return false
        val expectedSigners = success.packages.flatMapTo(mutableSetOf()) { (pkg, _) -> pkg.manifest.signer }
        return signerMismatch(installedSigner, expectedSigners)
    }

    private fun toast(message: String, long: Boolean = false) {
        Toast.makeText(context, message, if (long) Toast.LENGTH_LONG else Toast.LENGTH_SHORT).show()
    }
}

/** The version of this app currently installed on the device, and where it was installed from. Read
 *  straight from the PackageManager, so it's correct even when [version]/[versionCode] belong to a
 *  release this catalogue entry's own version history doesn't list (installed from a different
 *  channel that's ahead of, or otherwise not covered by, the tracked repo), unlike matching against
 *  a specific catalogue [com.looker.droidify.data.model.Package] by exact versionCode, which misses
 *  that case entirely. [signer] is the installed APK's own signing certificate (lowercase hex), the
 *  real on-device signature rather than anything the index claims; null on the rare PackageManager
 *  read failure. [signatureMismatch] true means this isn't actually a build of the catalogue
 *  entry showing it, see [AppDetailViewModel.isSignatureMismatch]. [isSystemApp] tells the mismatch
 *  message whether to offer uninstalling at all, see [AppDetailViewModel.isSystemApp].
 *  [looksLikeGenuineGoogleServices] narrows that message further, for a catalogue entry like microG
 *  whose package id real Google Play Services also uses: see [isGoogleServicesProviderPackage] and
 *  [com.looker.droidify.utility.common.extension.isInstalledFromGooglePlay]. */
data class InstalledInfo(
    val version: String,
    val versionCode: Long,
    val source: String,
    val signer: String? = null,
    val signatureMismatch: Boolean = false,
    val isSystemApp: Boolean = false,
    val looksLikeGenuineGoogleServices: Boolean = false,
) {
    /** False for another app sharing this one's package id that is part of the system: it can't be
     *  uninstalled, and Android would only take its updates away, from an app that isn't this one. */
    val canBeUninstalled: Boolean get() = !(signatureMismatch && isSystemApp)
}

/**
 * Where this app's updates come from: [followed], the source the user chose on this page, or null for
 * the automatic choice. [fellBack] says a source was chosen that can no longer be followed (its
 * repository switched off, its tracked source removed or switched off), so the page tells the user
 * the automatic choice is back in charge rather than quietly pretending nothing was ever chosen.
 */
data class UpdateSourceChoice(
    val followed: FollowedSource? = null,
    val fellBack: Boolean = false,
)

/** Why an in-place update was blocked and the dialog is offering to uninstall first instead of it. */
enum class InstallConflictReason { SIGNATURE, VERSION_DOWNGRADE }

/** A blocked update: either the installed app is signed by a different key, or the new APK's version
 *  code is lower than what's installed (e.g. picking an older release from a version-history list) —
 *  Android refuses both in place. [isSystemApp] means it can't be uninstalled, so the update can never
 *  be applied — the dialog says so instead of looping. [packageName] and [cacheFileName] are the
 *  already-downloaded, hash-verified new APK waiting in the cache — confirming the dialog uninstalls
 *  the old copy under [packageName] and, once it's actually gone, installs this file automatically
 *  (see [InstallManager.reinstall]) instead of just uninstalling and leaving the user to tap Install
 *  again by hand. Carried on the conflict itself (not read back off whatever screen state happens to be
 *  displayed when the dialog is confirmed) so the confirm action is reliable even if that state changed
 *  or reloaded meanwhile. Both null only for the system-app case, where there is no confirm action at
 *  all. */
data class InstallConflict(
    val isSystemApp: Boolean,
    val reason: InstallConflictReason = InstallConflictReason.SIGNATURE,
    val packageName: String? = null,
    val cacheFileName: String? = null,
)

private const val TAG = "AppDetailViewModel"

/** The argument naming the app an [AppDetailViewModel] is for: the app page route's own field
 *  ([com.looker.droidify.compose.appDetail.navigation.AppDetail.packageName]). */
internal const val CATALOGUE_PACKAGE_ARG = "packageName"

/** Outcome of [AppDetailViewModel.downloadAndInstall]'s download + verification step. */
private sealed interface DownloadResult {
    object Ready : DownloadResult
    /** [message] is shown, [cause] only logged. */
    data class Failed(val message: String, val cause: String) : DownloadResult
}

/** Short summary of a network response for the logs. */
private fun NetworkResponse.describe(): String = when (this) {
    is NetworkResponse.Success -> "HTTP $statusCode"
    is NetworkResponse.Error.Http -> "HTTP $statusCode"
    is NetworkResponse.Error.ConnectionTimeout -> "connection timeout"
    is NetworkResponse.Error.SocketTimeout -> "socket timeout"
    is NetworkResponse.Error.IO -> "IO error: ${exception.message}"
    is NetworkResponse.Error.Unknown -> "unknown error: ${exception.message}"
}

/**
 * Snapshot of an in-progress APK download.
 *
 * @param read bytes downloaded so far
 * @param total total size in bytes, or -1 when the server didn't report one
 * @param bytesPerSecond current download speed estimate (0 until the first measurement)
 */
data class DownloadStatus(
    val read: Long,
    val total: Long,
    val bytesPerSecond: Long,
) {
    /** Whether the total size is known (determinate vs indeterminate progress bar). */
    val hasTotal: Boolean get() = total > 0

    /** Progress as 0f..1f, or null when the total size is unknown. */
    val fraction: Float? get() = if (total > 0) (read.toFloat() / total).coerceIn(0f, 1f) else null

    /** Downloaded amount, e.g. "12.3 MB". */
    val readLabel: String get() = DataSize(read).toString()

    /** Total amount, e.g. "45.6 MB". */
    val totalLabel: String get() = DataSize(total).toString()

    /** Speed, e.g. "2.3 MB/s", or null before the first measurement. */
    val speedLabel: String? get() = if (bytesPerSecond > 0) "${DataSize(bytesPerSecond)}/s" else null

    /** Percentage 0..100, or -1 when the total size is unknown. */
    val percent: Int get() = read downloadPercentBy total.takeIf { it > 0 }
}

sealed interface AppDetailState {
    object Loading : AppDetailState

    /** No repository in the catalogue carries [packageName]. */
    data class NotFound(val packageName: String) : AppDetailState
    data class Success(
        val app: App,
        // The app's description read off the main thread (see StyledHtml), null when it has none.
        val description: StyledHtml?,
        val packages: List<Pair<Package, Repo>>,
        // What the app's betas do (see Settings.cataloguePrereleases), and whether it publishes betas
        // and stable releases both, the only case where that choice changes anything.
        val prereleases: PrereleaseMode,
        val hasPrereleaseChoice: Boolean,
    ) : AppDetailState
}
