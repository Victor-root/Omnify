package com.looker.droidify.compose.externalApps

import android.content.Intent
import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onFirstVisible
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.looker.droidify.BuildConfig
import com.looker.droidify.R
import com.looker.droidify.compose.components.LocalScrollAnchor
import com.looker.droidify.compose.theme.EmphasizedDecelerate
import com.looker.droidify.compose.theme.VERSION_LIST_SWAP_MS
import com.looker.droidify.data.FollowedSource
import com.looker.droidify.compose.appDetail.catalogueSourceNote
import com.looker.droidify.compose.appDetail.catalogueSourceTabs
import com.looker.droidify.compose.appDetail.heroSources
import com.looker.droidify.compose.appDetail.catalogueViewModel
import com.looker.droidify.compose.appDetail.AppSourcesVersions
import com.looker.droidify.compose.components.BackButton
import com.looker.droidify.compose.appDetail.DownloadStatus
import com.looker.droidify.compose.appDetail.GoogleServiceDependency
import com.looker.droidify.compose.appDetail.GoogleServicesCard
import com.looker.droidify.compose.appDetail.isGoogleServicesProviderPackage
import com.looker.droidify.compose.components.CertificateSection
import com.looker.droidify.compose.components.DescriptionTranslation
import com.looker.droidify.compose.components.FloatingAppCardsBackground
import com.looker.droidify.compose.components.ScrollAnchor
import com.looker.droidify.compose.components.keepsScrollPlace
import com.looker.droidify.compose.components.rememberCollapsibleHeader
import com.looker.droidify.compose.components.aroundScroll
import com.looker.droidify.compose.components.forFloatingBackground
import com.looker.droidify.compose.components.HeroCard
import com.looker.droidify.compose.components.HeroStatsRow
import com.looker.droidify.compose.components.HideAppAction
import com.looker.droidify.compose.components.InstallConflictDialog
import com.looker.droidify.compose.components.rememberInstalledCodeCapabilities
import com.looker.droidify.migration.ChannelSwitchBanner
import com.looker.droidify.compose.components.InstallVersionDialog
import com.looker.droidify.compose.components.LinkRow
import com.looker.droidify.compose.components.LoadingBar
import com.looker.droidify.compose.components.LoadingSpinner
import com.looker.droidify.compose.components.CapabilityBadges
import com.looker.droidify.compose.components.rememberScrollAnchor
import com.looker.droidify.compose.components.rememberStagedRows
import com.looker.droidify.compose.components.scrollAnchoring
import com.looker.droidify.compose.components.ScrollToTopFab
import com.looker.droidify.compose.components.unfoldingHeight
import com.looker.droidify.compose.components.rememberBelowTheFoldStage
import com.looker.droidify.compose.components.SectionSeparator
import com.looker.droidify.compose.components.ShowMoreRow
import com.looker.droidify.compose.components.SplitViewToggleAction
import com.looker.droidify.compose.components.SupportedLanguages
import com.looker.droidify.compose.components.SupportedLanguagesSection
import com.looker.droidify.compose.components.TranslateAction
import com.looker.droidify.compose.components.heroBottomBar
import com.looker.droidify.compose.components.heroStatus
import com.looker.droidify.compose.components.VersionsCardDivider
import com.looker.droidify.compose.components.VersionsCard
import com.looker.droidify.compose.components.tvDpadDownTo
import com.looker.droidify.compose.components.tvDpadKeyLog
import com.looker.droidify.compose.components.tvFocusDebugLog
import com.looker.droidify.compose.components.tvPageScroll
import com.looker.droidify.compose.components.tvReadable
import com.looker.droidify.compose.settings.components.WarningBanner
import com.looker.droidify.compose.theme.AccentBarHeight
import com.looker.droidify.compose.theme.LocalIsTelevision
import com.looker.droidify.compose.theme.ScopedAccentColor
import com.looker.droidify.compose.theme.accentTopAppBarColors
import com.looker.droidify.compose.theme.rememberScreenAppeared
import com.looker.droidify.external.ExternalApp
import com.looker.droidify.external.PrereleaseMode
import com.looker.droidify.external.RELEASE_HISTORY_TARGET
import com.looker.droidify.external.Release
import com.looker.droidify.external.ReleaseAsset
import com.looker.droidify.external.apkVariants
import com.looker.droidify.external.releaseVersionLabel
import com.looker.droidify.external.selectApkAsset
import com.looker.droidify.installer.model.InstallState
import com.looker.droidify.network.DataSize
import com.looker.droidify.utility.apk.ApkBinaryManifest
import com.looker.droidify.utility.common.AppCapabilities
import com.looker.droidify.utility.common.rememberIconAccent
import com.looker.droidify.utility.common.extension.calculateHash
import com.looker.droidify.utility.common.extension.getPackageInfoCompat
import com.looker.droidify.utility.common.extension.isInstalledFromGooglePlay
import com.looker.droidify.utility.common.extension.openAppInfo
import com.looker.droidify.utility.common.extension.singleSignature
import com.looker.droidify.utility.text.PlainLinkStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material3.LocalContentColor
import com.looker.droidify.compose.components.scrollToVersions
import com.looker.droidify.compose.components.versionsJumpTopPx

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalFoundationApi::class,
)
@Composable
fun ExternalAppDetailScreen(
    appKey: String,
    viewModel: ExternalAppsViewModel,
    onBackClick: () -> Unit,
    onFixGithubToken: () -> Unit,
) {
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val downloadTargetTag by viewModel.downloadTargetTag.collectAsStateWithLifecycle()
    val installStates by viewModel.installStates.collectAsStateWithLifecycle()
    val installedVersions by viewModel.installedVersions.collectAsStateWithLifecycle()
    val deviceVersions by viewModel.deviceVersions.collectAsStateWithLifecycle()
    val signatureMismatches by viewModel.signatureMismatches.collectAsStateWithLifecycle()
    val installConflict by viewModel.installConflict.collectAsStateWithLifecycle()
    val readme by viewModel.readme.collectAsStateWithLifecycle()
    val readmeError by viewModel.readmeError.collectAsStateWithLifecycle()
    val readmeTranslation by viewModel.readmeTranslation.collectAsStateWithLifecycle()
    val translationEnabled by viewModel.translationEnabled.collectAsStateWithLifecycle()
    val readmeJavaScriptEnabled by viewModel.readmeJavaScriptEnabled.collectAsStateWithLifecycle()
    val releaseHistory by viewModel.releaseHistory.collectAsStateWithLifecycle()
    val hasPrereleaseChoice by viewModel.hasPrereleaseChoice.collectAsStateWithLifecycle()
    val releaseHistoryReloading by viewModel.releaseHistoryReloading.collectAsStateWithLifecycle()
    val sdkInfoByApkUrl by viewModel.sdkInfoByApkUrl.collectAsStateWithLifecycle()
    val googleServicesByApkUrl by viewModel.googleServicesByApkUrl.collectAsStateWithLifecycle()
    val declaredCapabilitiesByApkUrl by viewModel.declaredCapabilitiesByApkUrl.collectAsStateWithLifecycle()
    val expectedSignersByApkUrl by viewModel.expectedSignersByApkUrl.collectAsStateWithLifecycle()
    val issueTrackerLink by viewModel.issueTrackerLink.collectAsStateWithLifecycle()
    val changelogLink by viewModel.changelogLink.collectAsStateWithLifecycle()
    val websiteLink by viewModel.websiteLink.collectAsStateWithLifecycle()
    var showChangelog by remember { mutableStateOf(false) }
    val supportedLanguages by viewModel.supportedLanguages.collectAsStateWithLifecycle()
    val splitViewSettingEnabled by viewModel.splitViewEnabled.collectAsStateWithLifecycle()
    val favourites by viewModel.favourites.collectAsStateWithLifecycle()
    val hiddenApps by viewModel.hidden.collectAsStateWithLifecycle()
    val omnifyInstallSourceApps by viewModel.omnifyInstallSourceApps.collectAsStateWithLifecycle()
    val githubTokenInvalid by viewModel.githubTokenInvalid.collectAsStateWithLifecycle()
    val accentMatchesAppIcon by viewModel.accentMatchesAppIcon.collectAsStateWithLifecycle()
    // Set as the hero icon loads (see the ExternalAppIcon call below); reset per screen
    // instance, i.e. per app, since a different app's detail page is a fresh composition of this screen.
    // Follows the picture on screen: the app's own icon read off the device replaces the one shown before
    // it, and the accent has to follow it.
    val iconAccent = rememberIconAccent(
        cacheKey = "ext:$appKey",
        followsPicture = true,
        enabled = accentMatchesAppIcon,
    )

    LaunchedEffect(Unit) {
        viewModel.refresh()
        viewModel.reconcileInstalledLabels(appKey)
    }
    // Re-query install state on every resume — in particular when returning from the system uninstall
    // dialog — so the buttons switch from Open/Uninstall back to Install without having to leave and
    // re-open the screen (installManager.state alone doesn't report a system uninstall).
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshInstalled()
    }

    val app = remember(apps, appKey) { apps.firstOrNull { it.key == appKey } }
    // The repositories offering the same app too.
    val catalogueRepoNames by remember(app?.packageName) { viewModel.catalogueRepoNames(app?.packageName) }
        .collectAsStateWithLifecycle(emptyList())
    // The catalogue's side of the same app, when a repository offers it: its versions are tabs of this
    // page's version list, and where its updates come from is said under the installed version.
    val catalogue = app?.packageName?.takeIf { catalogueRepoNames.isNotEmpty() }?.let { catalogueViewModel(it) }

    // Make sure the app knows the package id it installs under, so a copy already on the device (installed
    // from any channel) is recognised as installed instead of showing "Install". Keyed on the resolved app
    // (not the raw key) so it runs once the app record has actually loaded. No-op once the id is known.
    LaunchedEffect(app?.key) { app?.let { viewModel.ensurePackageId(it.key) } }

    // Google-services detection and the capability badges need the latest release's own compiled
    // manifest, fetched lazily, once per app (see ExternalAppsViewModel.loadManifestInfo).
    LaunchedEffect(app?.key, app?.latestApkUrl) {
        val latestApkUrl = app?.latestApkUrl
        if (app != null && latestApkUrl != null) viewModel.loadManifestInfo(app, latestApkUrl)
    }
    val googleServicesDependencies = app?.latestApkUrl?.let { googleServicesByApkUrl[it] }.orEmpty()

    // Expected certificate: read from the release APK itself, the only source available before the app
    // is ever installed (there's no F-Droid-style index declaring it ahead of time here), same lazy,
    // once-per-APK pattern as the Google-services check above.
    val certificateApkUrl = app?.certificateApkUrl(releaseHistory, deviceVersions[appKey])
    LaunchedEffect(certificateApkUrl) {
        certificateApkUrl?.let(viewModel::loadExpectedSigners)
    }
    val expectedSigners = certificateApkUrl?.let { expectedSignersByApkUrl[it] }

    installConflict?.let { conflict ->
        InstallConflictDialog(
            conflict = conflict,
            appName = app?.label ?: appKey,
            onUninstall = viewModel::confirmInstallConflictUninstall,
            onDismiss = viewModel::dismissInstallConflict,
        )
    }

    val installedVersion = installedVersions[appKey]
    // True when whatever's actually installed under this package name isn't a build of this tracked
    // source at all (see viewModel.signatureMismatches): another app shares the package name (a modified
    // app published under the original's, or the same app from a different distribution channel). This
    // source's app then isn't installed (installedVersions leaves it out), and the footer says what holds
    // the package instead, and that installing this one means uninstalling it first.
    val signatureMismatch = appKey in signatureMismatches
    // Read straight off installedVersions (not the separately-collected installedKeys StateFlow) so the
    // button and the footer's "Installé : …" text always agree within the same composition — two
    // independently-collected StateFlows can otherwise land on different frames for a moment.
    val isInstalled = installedVersion != null
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    // The installed APK's actual signing certificate (lowercase hex; not anything the source repo itself
    // could claim, this reads the real, on-device signature), so it can be shown, compared, and copied,
    // e.g. against a build the user just compiled themselves. Null when not installed, the package id
    // isn't known yet, or on the rare PackageManager read failure.
    val installedSignerRaw = rememberInstalledSigner(app?.packageName.takeIf { isInstalled || signatureMismatch })
    // Hoisted above the Scaffold (not inside its content lambda) so both the content column and the
    // scroll-to-top FAB can read/drive the same scroll position.
    val scrollState = rememberScrollState()
    // TV D-pad diagnostics: logs every scroll-position change regardless of which focus transition (if
    // any) caused it — the tvFocus* modifiers' own logs only fire on a focus change, so a scroll jump
    // that happens WITHOUT one (e.g. a stray BringIntoView call, or something scrolling as a side effect
    // rather than a direct consequence of a logged focus move) would otherwise be invisible. Temporary,
    // see TvFocus.kt's own debug-logging doc comment.
    if (BuildConfig.TRACES) {
        LaunchedEffect(Unit) {
            snapshotFlow { scrollState.value }.collect { value ->
                tvFocusDebugLog {
                    "ExternalAppDetailScreen scrollState -> $value at ${System.currentTimeMillis()}"
                }
            }
        }
    }
    val coroutineScope = rememberCoroutineScope()
    val versionsTopPx = versionsJumpTopPx()
    // Where the versions section actually lands once composed (in the scrolling Column's own
    // coordinate space), so the hero card's "see all versions" link can jump straight to it.
    var versionsAnchor by remember { mutableStateOf<LayoutCoordinates?>(null) }

    // Play Store-style two-pane layout: only on a tablet-width screen in landscape (never on phones, TV,
    // or portrait), and only when the user hasn't turned the feature off entirely in Settings. A small
    // top-bar button (see splitViewManuallyOff below) additionally lets the user switch back to the
    // normal single-column layout without touching Settings, for this viewing only. Mirrors the F-Droid
    // catalogue detail screen's own check (see AppDetailScreen) so both behave identically.
    val configuration = LocalConfiguration.current
    val splitViewAvailable = !LocalIsTelevision.current &&
        configuration.screenWidthDp >= 600 &&
        configuration.orientation == Configuration.ORIENTATION_LANDSCAPE &&
        splitViewSettingEnabled
    var splitViewManuallyOff by remember { mutableStateOf(false) }
    val useSplitView = splitViewAvailable && !splitViewManuallyOff

    // Download the project README (as HTML) once the app is known, to fill out the detail screen.
    LaunchedEffect(app?.key) {
        app?.let { viewModel.loadReadme(it) }
    }
    // Recent releases, for the "choose a version to install" list at the bottom of the screen. Asks
    // for one more than the collapsed row count rather than exactly it, so ExternalVersionsSection can
    // still tell there's more to reveal (VERSIONS_COLLAPSED_COUNT + 1 releases back means there is;
    // VERSIONS_COLLAPSED_COUNT or fewer means that's genuinely everything) without fetching the full
    // ceiling before "show more" is ever tapped.
    // Again when the pre-release choice changes, since it decides which releases the list holds.
    LaunchedEffect(app?.key, app?.prereleases) {
        app?.let { viewModel.loadReleaseHistory(it, limit = VERSIONS_COLLAPSED_COUNT + 1) }
    }
    // The Links section's "Issue tracker" and "Changelog" rows.
    LaunchedEffect(app?.key) {
        app?.let { viewModel.loadIssueTrackerAndChangelog(it) }
    }
    // The "supported languages" section — re-checked when the install state changes too, so it
    // switches from the remote-verified check to the installed APK's own locales right after install.
    LaunchedEffect(app?.key, isInstalled) {
        app?.let { viewModel.loadSupportedLanguages(it, isInstalled) }
    }

    // TV / D-pad: the top bar doesn't release focus downward on its own, and startup focus was never
    // requested at all — mirroring the F-Droid catalogue detail screen so both screens behave
    // identically. No effect on touch.
    val isTelevision = LocalIsTelevision.current
    // Startup focus (and the top bar's down-escape) lands on the primary action button (Install / Update
    // / Launch). It used to target the favourite heart instead, because the heart sits at the very top
    // of the hero card and landing there could never trigger Compose's own scroll-into-view — unlike the
    // primary button further down, whose relocation could overshoot while the page's layout was still
    // settling. That scroll bug is now fixed at the scroll level itself, so it no longer needs the heart
    // as a workaround.
    val primaryActionFocusRequester = remember { FocusRequester() }
    val header = rememberCollapsibleHeader()
    // TV: whether the user has pressed any key on this screen yet. Once true, focus is entirely theirs —
    // nothing below may redirect it again. Set from the screen-root key handler (see the Scaffold
    // modifier below), which sees every key press regardless of what currently has focus.
    var userInteracted by remember { mutableStateOf(false) }
    // TV: true for a short window right after each "down" press — read by the BringIntoViewSpec override
    // further down, so its own doc comment explains why this exists.
    var suppressBringIntoView by remember { mutableStateOf(false) }
    if (isTelevision) {
        LaunchedEffect(app?.key) {
            repeat(20) {
                val result = runCatching { primaryActionFocusRequester.requestFocus() }
                tvFocusDebugLog {
                    "ExternalAppDetailScreen startup retry #$it: primaryActionFocusRequester.requestFocus() " +
                        "success=${result.isSuccess} at ${System.currentTimeMillis()}"
                }
                if (result.isSuccess) return@LaunchedEffect
                delay(50)
            }
        }
    }

    // Scoped to just this screen: when the setting is on and a colour has been sampled from the app's own
    // icon (see the ExternalAppIcon call below), it overrides the accent for the top bar and every
    // MaterialTheme.colorScheme.primary use inside, without touching the app-wide theme.
    ScopedAccentColor(if (accentMatchesAppIcon) iconAccent.accent else null) {
    Scaffold(
        // TV only: the remote's alternate "menu" key (e.g. the Nvidia Shield's, which opens Android TV's
        // own quick settings from the home screen) opens this app's Android "App info" management page —
        // the same target as the gear on the hero card — when the app is installed. Attached at the
        // screen root (not just the top bar) so it fires no matter which element currently has focus; see
        // the equivalent choice on AppListScreen's Scaffold for why (topBar/content are siblings, not
        // ancestor/descendant).
        modifier = if (isTelevision) {
            Modifier
                .tvDpadKeyLog("ExternalAppDetailScreen-root")
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown) {
                        // Marks startup focus as "settled" — see userInteracted and the TopAppBar's own
                        // onFocusChanged below, which stop correcting focus the moment this is true.
                        if (!userInteracted) {
                            tvFocusDebugLog {
                                "ExternalAppDetailScreen-root: userInteracted set true by ${event.key} at " +
                                    "${System.currentTimeMillis()}"
                            }
                        }
                        userInteracted = true
                    }
                    // TV: suppress scroll-into-view for a short window after "down". Compose's own "bring
                    // the newly focused item into view" reflex fires on every plain focus change, not just
                    // the README's own explicit page-scroll hand-off — confirmed via real logcat moving
                    // between the short rows below the README (links, languages, versions): each one nudges
                    // scrollState back by tens to ~100px even though the previous position was already
                    // fully valid, reading as the screen sliding backward right after the user pressed
                    // down. Read by the BringIntoViewSpec override further down (see its own doc comment).
                    if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown) {
                        suppressBringIntoView = true
                        coroutineScope.launch {
                            delay(320)
                            suppressBringIntoView = false
                        }
                    }
                    val packageName = app?.packageName
                    if (isInstalled && packageName != null &&
                        event.type == KeyEventType.KeyDown && event.key == Key.Menu
                    ) {
                        context.openAppInfo(packageName)
                        true
                    } else {
                        false
                    }
                }
        } else {
            header.scaffoldModifier
        },
        topBar = {
            TopAppBar(
                colors = accentTopAppBarColors(),
                expandedHeight = AccentBarHeight,
                modifier = if (isTelevision) {
                    Modifier
                        .tvDpadDownTo(primaryActionFocusRequester, debugLabel = "external-topappbar")
                        // TV: self-healing net for startup focus (userInteracted still false) AND for a
                        // second, distinct case confirmed by a real device log: pressing "up" deep in the
                        // scrolled content (e.g. from the last version row, or from the README once it
                        // releases D-pad paging) can make Compose's own directional focus search jump
                        // straight to this top bar instead of the actually-adjacent element — its default
                        // 2D search picks whatever candidate is geometrically closest across the *whole*
                        // screen when nothing qualifies nearby, and the fixed (non-scrolling) top bar
                        // apparently wins that comparison from deep inside the scrolling content in a way
                        // an off-screen sibling doesn't. scrollState.value stays large in that case (a
                        // genuine, deliberate walk back up through the content would have already scrolled
                        // back toward the top by the time focus reaches here) — that's what distinguishes
                        // it from someone actually meaning to reach the header. Bounces to the primary
                        // action button either way, since that is at least a real, expected landing spot
                        // instead of a random teleport.
                        .onFocusChanged { focusState ->
                            val stuckAtStartup = !userInteracted
                            val teleportedFromDeepContent = userInteracted && scrollState.value > 0
                            if (focusState.hasFocus) {
                                tvFocusDebugLog {
                                    "ExternalAppDetailScreen TopAppBar: hasFocus=true, userInteracted=" +
                                        "$userInteracted, scrollState=${scrollState.value} at " +
                                        "${System.currentTimeMillis()}" +
                                        if (stuckAtStartup || teleportedFromDeepContent) {
                                            " -> self-healing back to primary action"
                                        } else {
                                            ""
                                        }
                                }
                            }
                            if (focusState.hasFocus && (stuckAtStartup || teleportedFromDeepContent)) {
                                runCatching { primaryActionFocusRequester.requestFocus() }
                            }
                        }
                } else {
                    header.headerModifier
                },
                title = {
                    Text(
                        text = app?.label.orEmpty(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = { BackButton(onBackClick) },
                actions = {
                    if (splitViewAvailable) {
                        SplitViewToggleAction(
                            splitView = useSplitView,
                            onToggle = { splitViewManuallyOff = !splitViewManuallyOff },
                        )
                    }
                    if (app != null) {
                        IconButton(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    putExtra(Intent.EXTRA_TEXT, app.webUrl)
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(sendIntent, null))
                            },
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_share),
                                contentDescription = stringResource(R.string.share),
                            )
                        }
                        HideAppAction(
                            isHidden = app.key in hiddenApps,
                            onToggle = { viewModel.toggleHidden(app) },
                        )
                    }
                    // Only offer translation once there's a README to translate and an engine is set.
                    if (translationEnabled && readme != null) {
                        TranslateAction(
                            translation = readmeTranslation,
                            onTranslate = { readme?.html?.let(viewModel::translateReadme) },
                            onShowOriginal = viewModel::showOriginalReadme,
                        )
                    }
                },
            )
        },
        floatingActionButton = { ScrollToTopFab(scrollState, header) },
    ) { contentPadding ->
        FloatingAppCardsBackground(Modifier.padding(contentPadding.forFloatingBackground()))
        if (app == null) {
            // The source was removed (or not loaded yet); nothing to show.
            Spacer(Modifier.padding(contentPadding))
            return@Scaffold
        }
        // Mirrors ExternalLifecycleActions' own installing check — whether the version list should show
        // progress on a row at all (combined with downloadTargetTag to know which one).
        val installing = installStates[appKey] == InstallState.Pending ||
            installStates[appKey] == InstallState.Installing
        val activeDownloadTag = downloadTargetTag[appKey]
        // A release, or one of its files, the user tapped in the version list (null = no dialog).
        var releasePick by remember { mutableStateOf<ReleasePick?>(null) }
        releasePick?.let { pick ->
            PickedReleaseDialog(pick = pick, app = app, viewModel = viewModel, onDismiss = { releasePick = null })
        }
        if (showChangelog) {
            ChangelogDialog(
                page = viewModel.changelog,
                translationEnabled = translationEnabled,
                baseUrl = app.readmeWebBaseUrl,
                javaScriptEnabled = readmeJavaScriptEnabled,
                webUrl = app.webUrl,
                onDismiss = {
                    showChangelog = false
                    viewModel.dismissChangelog()
                },
            )
        }
        // Everything (the icon/name/versions/actions block AND the README) scrolls as one — only the
        // top bar stays fixed, except in the tablet-landscape two-pane layout below, where the hero card
        // moves to its own fixed left pane. The WebView reports its content height (in
        // ExternalAppDetailBody) so it can be sized exactly instead of owning a second, separate scroll.
        // Show the translated HTML when present, otherwise the original. Both render in the WebView so a
        // translation keeps the README's images, headings, lists and links.
        val readmeHtml = (readmeTranslation as? DescriptionTranslation.Translated)?.description ?: readme?.html
        // scrollState is hoisted above the Scaffold (used by the page-scroll TV modifier below and by
        // the scroll-to-top FAB). viewportPx drives the page step for TV D-pad paging.
        var viewportPx by remember { mutableStateOf(0) }
        // The viewport as it stands with the header shown. A collapsing header grows the viewport by
        // however much of it has slid away, and the README's collapsed height and rendering mode are
        // both sized from this, so they must not change in the middle of a scroll.
        val onViewportSized: (IntSize) -> Unit = {
            viewportPx = it.height - header.collapsedPx
        }

        // The repo's release tag (e.g. "v2.5.0") often doesn't match the APK's own version — the file
        // name usually does (e.g. "GlassKeep-1.4.6.apk" for a "v2.5.0" release) — but some projects ship
        // the same fixed file name on every release (confirmed real: RivoPhoneApp's "app-release.apk")
        // and only the tag actually carries a version; releaseVersionLabel tries both in that order.
        val cardVersion = app.cardVersion(releaseHistory)
        val onPrereleaseModeChange: ((PrereleaseMode) -> Unit)? =
            if (offersPrereleaseChoice(app.prereleases, hasPrereleaseChoice)) {
                { viewModel.setPrereleaseMode(app, it) }
            } else {
                null
            }
        // This source's own versions, and with a repository offering the same app, every source's as
        // tabs, opened on this one. Shared by the split view's left pane and the single column.
        val ownVersions: @Composable (onAnchorPositioned: (LayoutCoordinates) -> Unit) -> Unit = { onAnchorPositioned ->
            ExternalVersionsSection(
                app = app,
                releaseHistory = releaseHistory,
                reloading = releaseHistoryReloading,
                installedVersion = installedVersion,
                onVersionClick = { releasePick = ReleasePick.Version(it) },
                onPickFile = { release, asset -> releasePick = ReleasePick.File(release, asset) },
                onExpandVersions = { viewModel.loadReleaseHistory(app, limit = RELEASE_HISTORY_TARGET) },
                onPrereleaseModeChange = onPrereleaseModeChange,
                onAnchorPositioned = onAnchorPositioned,
                downloadStatus = downloads[appKey],
                installing = installing,
                activeDownloadTag = activeDownloadTag,
                onCancel = { viewModel.cancel(app) },
                sdkInfoByApkUrl = sdkInfoByApkUrl,
                onRequestSdkInfo = viewModel::loadSdkInfo,
            )
        }
        // The source the version card shows, picked there or from the hero card's list.
        val pickedSource = remember { mutableStateOf<FollowedSource?>(null) }
        val versions: @Composable (onAnchorPositioned: (LayoutCoordinates) -> Unit) -> Unit = { onAnchorPositioned ->
            if (catalogue == null) {
                ownVersions(onAnchorPositioned)
            } else {
                Spacer(Modifier.height(20.dp))
                SectionSeparator()
                Spacer(Modifier.height(20.dp))
                AppSourcesVersions(
                    catalogue = catalogue,
                    external = viewModel,
                    openOn = FollowedSource.External(app.key),
                    picked = pickedSource,
                    onAnchorPositioned = onAnchorPositioned,
                    titleAction = onPrereleaseModeChange?.takeIf { releaseHistory != null }?.let { onModeChange ->
                        { PrereleaseInCard(mode = app.prereleases, onModeChange = onModeChange) }
                    },
                    fallback = { ownVersions(onAnchorPositioned) },
                )
            }
        }
        val heroVersion = cardVersion.label
        // Mirrors the F-Droid catalogue's "Taille" stat; null (hidden) when the provider's release
        // API doesn't expose a file size (GitLab's release link assets carry none).
        val heroSize = cardVersion.size?.let { DataSize(it).toString() }
        // The version shown is a pre-release: said on the card, next to it, as in the version list.
        val offersPrerelease = cardVersion.isPrerelease
        val declaredCapabilities = app.latestApkUrl?.let { declaredCapabilitiesByApkUrl[it] }
        val capabilities = app.rememberCapabilities(readmeHtml, declaredCapabilities) or
            rememberInstalledCodeCapabilities(app.packageName.takeIf { isInstalled }, installedVersion)

        val footerText = externalInstalledStatus(app, viewModel)
        val followedNote = followedVariantNote(app, releaseHistory)

        // Split view only: the left pane (hero card + links + versions) scrolls on its own, separately
        // from the right pane, so a long version list there doesn't overflow the pane uncontrolled. Its
        // own "see all versions" anchor, parallel to versionsAnchor above.
        val leftPaneScrollState = rememberScrollState()
        var leftPaneVersionsAnchor by remember { mutableStateOf<LayoutCoordinates?>(null) }
        // The hero card's actions change height as an install goes (buttons, a download bar, then
        // "Open"), which moved the whole page while its version list was on screen.
        val scrollAnchor = rememberScrollAnchor(scrollState)
        val leftPaneScrollAnchor = rememberScrollAnchor(leftPaneScrollState)

        // The hero card content is identical in both layouts below (nothing moved out of it) — kept as
        // one lambda so the single-column and split-view branches can never drift apart on it.
        val jumpToVersions: () -> Unit = {
            coroutineScope.launch {
                if (useSplitView) {
                    leftPaneScrollState.scrollToVersions(leftPaneVersionsAnchor, versionsTopPx, header)
                } else {
                    scrollState.scrollToVersions(versionsAnchor, versionsTopPx, header)
                }
            }
        }
        val heroSources = catalogue?.let { catalogueSourceTabs(it) }.orEmpty().heroSources { source ->
            pickedSource.value = source
            jumpToVersions()
        }
        val headerCard: @Composable () -> Unit = {
            HeroCard(
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp),
                icon = {
                    ExternalAppIcon(
                        app = app,
                        isInstalled = isInstalled,
                        size = 88.dp,
                        onIconBitmap = iconAccent.onIconBitmap,
                    )
                },
                name = app.label,
                subtitle = stringResource(R.string.by_author_FORMAT, app.owner),
                isFavorite = app.key in favourites,
                onToggleFavorite = { viewModel.toggleFavourite(app) },
                // "App info" as a gear on the hero card itself, same as the F-Droid catalogue detail
                // screen — frees the action row below for the primary/uninstall buttons alone.
                onManageClick = if (isInstalled) {
                    app.packageName?.let { packageName -> { context.openAppInfo(packageName) } }
                } else {
                    null
                },
                // Needs the package id: the install source is set per package, and it can still be unknown
                // for a source that was never installed (see ensurePackageId above).
                playStoreSource = app.packageName?.let { packageName ->
                    omnifyInstallSourceApps?.let { packageName !in it }
                },
                onToggleInstallSource = app.packageName?.let { packageName ->
                    { viewModel.toggleInstallSource(packageName) }
                },
                badge = if (capabilities.any || offersPrerelease) {
                    {
                        CapabilityBadges(capabilities, centred = true) {
                            if (offersPrerelease) PrereleaseBadge(onCard = true)
                        }
                    }
                } else {
                    null
                },
                stats = {
                    HeroStatsRow(
                        version = heroVersion,
                        size = heroSize,
                        onSourceCodeClick = { runCatching { uriHandler.openUri(app.webUrl) } },
                    )
                },
                actions = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // The built-in Omnify source offering the other release channel: an install,
                        // not an update, and the button below deliberately no longer offers it.
                        if (app.offersStableSwitch) {
                            ChannelSwitchBanner(
                                onInstallStable = { viewModel.installOrUpdate(app) },
                            )
                        }
                        ExternalLifecycleActions(
                            app = app,
                            downloadStatus = downloads[appKey],
                            installState = installStates[appKey],
                            isInstalled = isInstalled,
                            onInstallOrUpdate = { viewModel.installOrUpdate(app) },
                            onLaunch = { viewModel.launch(app) },
                            onUninstall = { viewModel.uninstall(app) },
                            onCancel = { viewModel.cancel(app) },
                            installedVersionName = installedVersion,
                            primaryActionFocusRequester = primaryActionFocusRequester,
                        )
                    }
                },
                footer = heroStatus(
                    installed = footerText,
                    isWarning = signatureMismatch,
                    updates = catalogue?.let { catalogueSourceNote(it) },
                    note = followedNote,
                ),
                bottomBar = heroBottomBar(
                    sources = heroSources,
                    onViewVersionsClick = jumpToVersions.takeIf { !releaseHistory.isNullOrEmpty() },
                    // Null means the release list is still being fetched (empty means there is
                    // genuinely none), the same distinction the version section further down draws.
                    isLoadingVersions = releaseHistory == null,
                ),
            )
        }

        if (useSplitView) {
            // Tablet landscape only (see useSplitView): a Play Store-style two-pane layout. The hero
            // card, links and versions sit in the left pane (scrolling on its own if that content runs
            // long), while the README and everything else scrolls independently in the right pane.
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding.aroundScroll()),
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.4f)
                        .fillMaxHeight()
                        // No WebView in this pane, so no crash risk here — but the right pane next to
                        // it has its overscroll disabled (see below), and one pane stretching while
                        // its neighbour doesn't reads as a glitch, so both go without.
                        .scrollAnchoring(leftPaneScrollAnchor)
                        .verticalScroll(leftPaneScrollState, overscrollEffect = null)
                        .padding(bottom = contentPadding.calculateBottomPadding()),
                ) {
                    // A token GitHub is actively rejecting silently stops this very source from
                    // refreshing (see ExternalAppsViewModel.refresh), with nothing else on this page
                    // otherwise showing anything is wrong.
                    if (githubTokenInvalid) {
                        WarningBanner(
                            title = stringResource(R.string.external_token_invalid_title),
                            description = stringResource(R.string.external_token_invalid_DESC),
                            onClick = onFixGithubToken,
                        )
                    }
                    Box(Modifier.keepsScrollPlace(leftPaneScrollAnchor)) { headerCard() }
                    ExternalLinksSection(
                        websiteLink = websiteLink,
                        issueTrackerLink = issueTrackerLink,
                        changelogLink = changelogLink,
                        onChangelogClick = {
                            showChangelog = true
                            viewModel.loadChangelogHtml(app)
                        },
                    )
                    if (googleServicesDependencies.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        GoogleServicesCard(
                            dependencies = googleServicesDependencies,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                    }
                    supportedLanguages?.let { languages ->
                        Spacer(Modifier.height(8.dp))
                        SupportedLanguagesSection(languages = languages)
                    }
                    if (installedSignerRaw != null || !expectedSigners.isNullOrEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        CertificateSection(
                            installedSigner = installedSignerRaw,
                            expectedSigners = expectedSigners,
                        )
                    }
                    // The version list opens with its own SectionSeparator (matching the catalogue's own
                    // spacing): no second one needed here.
                    versions { leftPaneVersionsAnchor = it }
                }
                VerticalDivider()
                Column(
                    modifier = Modifier
                        .weight(0.6f)
                        .fillMaxHeight()
                        .onSizeChanged(onViewportSized)
                        // No stretch overscroll: this pane hosts the README WebView — see the same
                        // parameter on the single-column layout below for the full native-crash story.
                        .verticalScroll(scrollState, overscrollEffect = null)
                        // So the last version card isn't glued to the bottom of the screen.
                        .padding(bottom = contentPadding.calculateBottomPadding() + 24.dp),
                ) {
                    ExternalAppDetailBody(
                        app = app,
                        scrollAnchor = null,
                        isInstalled = isInstalled,
                        readmeHtml = readmeHtml,
                        readmeOfRepository = readme?.ofRepository == true,
                        readmeError = readmeError,
                        readmeJavaScriptEnabled = readmeJavaScriptEnabled,
                        viewportPx = viewportPx,
                        scrollState = scrollState,
                        websiteLink = websiteLink,
                        issueTrackerLink = issueTrackerLink,
                        changelogLink = changelogLink,
                        onChangelogClick = {
                            showChangelog = true
                            viewModel.loadChangelogHtml(app)
                        },
                        supportedLanguages = supportedLanguages,
                        versions = { versions { versionsAnchor = it } },
                        showSidebarSections = false,
                        showLeadingSeparator = false,
                        googleServicesDependencies = googleServicesDependencies,
                        installedSignerRaw = installedSignerRaw,
                        expectedSigners = expectedSigners,
                    )
                }
            }
        } else {
            // Android TV: the hero card (icon, name, stats, action buttons, "see all versions" link) is
            // guaranteed to already fit in the initial viewport, so navigating the D-pad within it should
            // never scroll the page — only leaving it, into the README below, should. Compose's own
            // "scroll the newly focused element into view" behaviour doesn't reliably respect that (it can
            // still nudge the scroll position even for an element that's already fully visible). A first
            // attempt corrected the drift after the fact (snapping back to 0 once it happened) but that
            // was visibly janky — the unwanted scroll still rendered a frame or two before the correction
            // landed. This suppresses it before it ever happens instead: a BringIntoViewSpec that's a
            // no-op while focus is still inside the card, and defers to the real (default) one everywhere
            // else, so scrolling the README into view still works normally once focus reaches it.
            //
            // The same reflex resurfaces further down the page too: moving focus between the short rows
            // right after the README (links, languages, the first few version rows) nudges scrollState
            // back by tens to ~100px on every single step, even though the position reached by paging
            // through the README already shows all of them — confirmed via real logcat. suppressBringIntoView
            // (set for a short window after every "down" press — see the screen root's own key handler)
            // covers that case the same way: no-op the reflex right when it would otherwise fire, rather
            // than fight the resulting scroll after the fact (confirmed janky the same way).
            var heroCardHasFocus by remember { mutableStateOf(true) }
            val defaultBringIntoViewSpec = LocalBringIntoViewSpec.current
            val bringIntoViewSpec = remember(isTelevision, defaultBringIntoViewSpec) {
                if (!isTelevision) {
                    defaultBringIntoViewSpec
                } else {
                    object : BringIntoViewSpec {
                        override fun calculateScrollDistance(
                            offset: Float,
                            size: Float,
                            containerSize: Float,
                        ): Float = if ((heroCardHasFocus && scrollState.value == 0) || suppressBringIntoView) {
                            // Only suppress the hero-card case while we're already sitting at the very
                            // top: that's the one case where the whole card is guaranteed to already fit.
                            // Coming back UP from the README with the card scrolled out of view still
                            // needs the normal behaviour, or focus moving further up within the card (say,
                            // from the "see all versions" link back toward the icon) would get stuck
                            // exactly where it re-entered instead of continuing to reveal the rest of the
                            // card above it.
                            0f
                        } else {
                            defaultBringIntoViewSpec.calculateScrollDistance(offset, size, containerSize)
                        }
                    }
                }
            }
            CompositionLocalProvider(LocalBringIntoViewSpec provides bringIntoViewSpec) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(contentPadding.aroundScroll())
                        .onSizeChanged(onViewportSized)
                        // overscrollEffect = null: NO stretch overscroll on this container — it hosts
                        // a hardware-accelerated WebView (the README), and Android 12+'s stretch effect
                        // redraws that WebView's GL draw functor through an unclipped-saveLayer path in
                        // libhwui whose clip bounds go degenerate right at the scroll boundary, where
                        // GLFunctorDrawable::onDraw null-derefs an unallocated SkSurface — a native
                        // SIGSEGV (fault addr 0x20, RenderThread) that fires DETERMINISTICALLY the
                        // moment the user hits the very bottom of any tall-README page. Confirmed in
                        // AOSP source (never fixed there, Android 12 through current) and the exact
                        // same crash react-native-webview hit at scale (their issue #2364 / PR #2874).
                        // Losing the stretch visual on this one screen is the documented tradeoff.
                        .scrollAnchoring(scrollAnchor)
                        .verticalScroll(scrollState, overscrollEffect = null)
                        // So the last version card isn't glued to the bottom of the screen.
                        .padding(bottom = contentPadding.calculateBottomPadding() + 24.dp),
                ) {
                    // A token GitHub is actively rejecting silently stops this very source from
                    // refreshing (see ExternalAppsViewModel.refresh), with nothing else on this page
                    // otherwise showing anything is wrong.
                    if (githubTokenInvalid) {
                        WarningBanner(
                            title = stringResource(R.string.external_token_invalid_title),
                            description = stringResource(R.string.external_token_invalid_DESC),
                            onClick = onFixGithubToken,
                        )
                    }
                    Column(
                        modifier = Modifier.keepsScrollPlace(scrollAnchor) then if (isTelevision) {
                            Modifier.focusGroup().onFocusChanged {
                                if (it.hasFocus != heroCardHasFocus) {
                                    tvFocusDebugLog {
                                        "ExternalAppDetailScreen heroCardHasFocus: $heroCardHasFocus -> " +
                                            "${it.hasFocus}, scrollState=${scrollState.value} at " +
                                            "${System.currentTimeMillis()}"
                                    }
                                }
                                heroCardHasFocus = it.hasFocus
                            }
                        } else {
                            Modifier
                        },
                    ) {
                        headerCard()
                    }
                    CompositionLocalProvider(LocalScrollAnchor provides scrollAnchor) {
                        ExternalAppDetailBody(
                            app = app,
                            scrollAnchor = scrollAnchor,
                            isInstalled = isInstalled,
                            readmeHtml = readmeHtml,
                            readmeOfRepository = readme?.ofRepository == true,
                            readmeError = readmeError,
                            readmeJavaScriptEnabled = readmeJavaScriptEnabled,
                            viewportPx = viewportPx,
                            scrollState = scrollState,
                            websiteLink = websiteLink,
                            issueTrackerLink = issueTrackerLink,
                            changelogLink = changelogLink,
                            onChangelogClick = {
                                showChangelog = true
                                viewModel.loadChangelogHtml(app)
                            },
                            supportedLanguages = supportedLanguages,
                            versions = { versions { versionsAnchor = it } },
                            showSidebarSections = true,
                            showLeadingSeparator = true,
                            googleServicesDependencies = googleServicesDependencies,
                            installedSignerRaw = installedSignerRaw,
                            expectedSigners = expectedSigners,
                        )
                    }
                }
            }
        }
    }
    }
}

/**
 * Everything on the external-app detail screen after the hero card: the pre-install notice, README,
 * links, supported languages, certificates, and the version list. Extracted so the single-column and
 * tablet-landscape two-pane layouts in [ExternalAppDetailScreen] call the exact same content instead of
 * two copies that could drift apart. Deliberately emits its composables directly with no wrapping Column
 * of its own, so they land as direct children of whichever scrolling Column calls it, keeping the
 * version list's scroll anchor (see [onAnchorPositioned]) correct in both layouts.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
/**
 * What [this] source's app can use, shown as badges on its page, read the same way as a catalogue
 * app's (see AppDetailScreen's capabilities): the permissions its latest APK declares ([declared], once
 * read, see ExternalAppsViewModel.loadManifestInfo) or its own name and [readme] (once loaded).
 */
internal fun ExternalApp.capabilities(readme: String?, declared: AppCapabilities?): AppCapabilities {
    // What the README says, not its markup. Every "Get it on Obtainium" button links to a long address
    // holding the setting shizukuPretendToBeGooglePlay, which read as a project mentioning Shizuku, and
    // an inlined image is long enough to spell "root" by chance.
    val text = readme.orEmpty().replace(HTML_TAG, " ")
    return AppCapabilities.describedBy("$label $text") or (declared ?: AppCapabilities.NONE)
}

private val HTML_TAG = Regex("<[^>]*>")

/** [capabilities], worked out off the main thread: a README can run to hundreds of kilobytes, scanned
 *  several times over. Keeps its last answer while a new one is on its way. */
@Composable
internal fun ExternalApp.rememberCapabilities(readme: String?, declared: AppCapabilities?): AppCapabilities =
    produceState(declared ?: AppCapabilities.NONE, key, readme, declared) {
        value = withContext(Dispatchers.Default) { capabilities(readme, declared) }
    }.value

/** The signing certificate of the copy of [packageName] on this device, null while it is being read and
 *  when there is none or [packageName] is null. Off the main thread: a package lookup, then a hash. */
@Composable
internal fun rememberInstalledSigner(packageName: String?): String? {
    val context = LocalContext.current
    return produceState<String?>(null, packageName) {
        value = packageName?.let {
            withContext(Dispatchers.Default) {
                context.packageManager.getPackageInfoCompat(it)?.singleSignature?.calculateHash()
            }
        }
    }.value
}

@Composable
private fun ExternalAppDetailBody(
    app: ExternalApp,
    // The page's, for everything above the version list, null in the split view's right pane (see below).
    scrollAnchor: ScrollAnchor?,
    isInstalled: Boolean,
    readmeHtml: String?,
    // The README shown presents the repository this app is one of several in, not the app itself.
    readmeOfRepository: Boolean,
    readmeError: String?,
    readmeJavaScriptEnabled: Boolean,
    viewportPx: Int,
    scrollState: ScrollState,
    websiteLink: LinkCheckState?,
    issueTrackerLink: LinkCheckState?,
    changelogLink: LinkCheckState?,
    onChangelogClick: () -> Unit,
    supportedLanguages: SupportedLanguages?,
    // The version list, shown at the end unless the split view's left pane shows it.
    versions: @Composable () -> Unit,
    // False in split view: the tablet-landscape left pane shows links, supported languages and
    // versions itself (see ExternalAppDetailScreen), so this body must not repeat them.
    showSidebarSections: Boolean,
    // False in split view: the hero card (which this separator normally sits right below) is in the
    // other, left pane there, so a separator at the very top of this one would float with nothing
    // above it.
    showLeadingSeparator: Boolean,
    // Lazily-fetched Google-services dependencies for the app's latest release (see
    // ExternalAppsViewModel.loadManifestInfo): empty while unresolved or when none are detected.
    googleServicesDependencies: List<GoogleServiceDependency>,
    installedSignerRaw: String?,
    expectedSigners: Set<String>?,
) {
    val density = LocalDensity.current
    val uriHandler = LocalUriHandler.current
    // Keyed on app.key (stable for this screen), not on the html: the WebView re-reports its height
    // every time the document reloads, so translating or reverting resizes correctly on its own.
    var readmeHeightPx by remember(app.key) { mutableStateOf(0) }
    // True once the WebView's own renderer process has died (see ReadmeWebView's onRendererGone) — shows
    // a link to read the README on its own host instead of a permanently blank gap.
    var readmeRendererGone by remember(app.key) { mutableStateOf(false) }
    // TV: explicit hand-off target for the README's page-scroll once it reaches its bottom bound — see
    // tvPageScroll's own doc comment for why this is passed explicitly rather than left to Compose's
    // default focus search.
    val firstLinkFocusRequester = remember(app.key) { FocusRequester() }

    // The README (or its spinner) reaches down past the bottom of the screen: everything after it comes
    // over the next frames, the version list last.
    val belowTheFold = rememberBelowTheFoldStage(stages = 2)
    val hasAppeared = rememberScreenAppeared()

    // Everything above the version list in one part of the page, kept in place as a whole while the list
    // is on screen: installing a version from it removes the notice below, which moves the README up,
    // which then may no longer need its "Show more", and each of those, gone from above the screen at
    // once, pulled the whole page up under the reader.
    Column(Modifier.fillMaxWidth().keepsScrollPlace(scrollAnchor)) {
        if (!isInstalled) {
            PreInstallNotice(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }

        if (showLeadingSeparator) {
            Spacer(Modifier.height(20.dp))
            SectionSeparator()
            Spacer(Modifier.height(4.dp))
        }

        // README — sized to its content (it doesn't scroll itself) so it scrolls with the rest.
        // GitHub leaves repo-relative image paths un-rewritten, so the WebView resolves them
        // against the raw content host. While it loads, show a spinner instead of empty space.
        // Not while the page is still fading in: building the WebView took a frame of its own there, and the
        // first of a run started the whole web engine. The spinner below stands in for it meanwhile.
        if (readmeHtml != null && readmeOfRepository && hasAppeared) {
            RepositoryReadmeNote(
                repoPath = app.path,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
        }
        if (readmeHtml != null && !readmeRendererGone && hasAppeared) {
            // Collapsed to a multiple of the space left below it down to the bottom of the screen (see
            // README_COLLAPSED_VIEWPORTS), so the preview scales with the device the way the F-Droid
            // catalogue's description does. A WebView has no line count to cap, so a pixel height is
            // capped instead; Compose coerces the WebView's own (larger) requested height down to it, so
            // the extra content is simply clipped rather than scrolled internally. The "Show more" button
            // is a real button, shown once and never again once tapped (no collapsing back). Split view: the
            // right pane is dedicated space for this content, so it's never collapsed there
            // (showSidebarSections is false only in that pane).
            var readmeExpanded by remember(app.key) { mutableStateOf(!showSidebarSections) }
            var readmeTopY by remember(app.key) { mutableStateOf(0) }
            val fullReadmeHeight = if (readmeHeightPx > 0) with(density) { readmeHeightPx.toDp() } else 600.dp
            val collapsedReadmeHeight = if (viewportPx > 0 && readmeTopY > 0) {
                // Never less than the fallback: a README starting below the fold (a tall hero card at a
                // large font size) had no space left at all, and a README zero pixels tall is no preview.
                with(density) { maxOf((viewportPx - readmeTopY).toDp(), README_COLLAPSED_HEIGHT) } *
                    README_COLLAPSED_VIEWPORTS
            } else {
                README_COLLAPSED_HEIGHT * README_COLLAPSED_VIEWPORTS
            }
            val readmeCanCollapse = showSidebarSections && fullReadmeHeight > collapsedReadmeHeight
            // On TV this Box is the single focus stop for the whole README: landing here, the D-pad
            // pages the screen up/down through it (the WebView itself is non-focusable on TV, so the
            // remote no longer steps over its links and images). A plain wrapper on touch.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    // Where it stands in the page, past the part above the version list it is in.
                    .onGloballyPositioned {
                        val part = it.parentLayoutCoordinates?.positionInParent()?.y ?: 0f
                        readmeTopY = (part + it.positionInParent().y).toInt()
                    }
                    // Unfolds on "Show more" rather than jumping to its full height.
                    .unfoldingHeight(readmeExpanded && showSidebarSections)
                    .heightIn(max = if (readmeExpanded || !readmeCanCollapse) fullReadmeHeight else collapsedReadmeHeight)
                    .clipToBounds()
                    .tvPageScroll(
                        scrollState,
                        (viewportPx * 0.85f).toInt(),
                        debugLabel = "readme",
                        downTarget = if (showSidebarSections) firstLinkFocusRequester else null,
                    ),
            ) {
                ReadmeWebView(
                    html = readmeHtml,
                    baseUrl = app.readmeWebBaseUrl,
                    javaScriptEnabled = readmeJavaScriptEnabled,
                    translucentBackground = true,
                    onContentHeight = {
                        if (it != readmeHeightPx) {
                            tvFocusDebugLog {
                                "ExternalAppDetailScreen readmeHeightPx: $readmeHeightPx -> $it, " +
                                    "scrollState=${scrollState.value}/${scrollState.maxValue} at " +
                                    "${System.currentTimeMillis()}"
                            }
                        }
                        readmeHeightPx = it
                    },
                    scrollState = scrollState,
                    onRendererGone = { readmeRendererGone = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        // Until the content height is known, give it a sensible height so it can render
                        // and measure; then snap to the exact height.
                        .height(fullReadmeHeight),
                )
            }
            if (!readmeExpanded && readmeCanCollapse) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Button(
                        onClick = { readmeExpanded = true },
                        modifier = Modifier.padding(top = 12.dp),
                    ) {
                        Text(stringResource(R.string.show_more))
                    }
                }
            }
        } else if (readmeRendererGone) {
            // The WebView's renderer process died mid-render (see ReadmeWebView's onRenderProcessGone) —
            // rare, but leaving the space blank with no explanation or way forward would be worse than this.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(40.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.readme_render_failed),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))
                Button(onClick = { runCatching { uriHandler.openUri(app.webUrl) } }) {
                    Text(stringResource(R.string.source_code))
                }
            }
        } else if (readmeError != null) {
            // The fetch already failed (most often the anonymous GitHub rate limit) — say so instead
            // of leaving the spinner running forever with no way to tell it apart from "still loading".
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(40.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = readmeError.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(40.dp),
                contentAlignment = Alignment.Center,
            ) {
                LoadingSpinner(modifier = Modifier.size(36.dp))
            }
        }

        if (belowTheFold >= 1) {
            if (showSidebarSections) {
                Spacer(Modifier.height(16.dp))
                ExternalLinksSection(
                    websiteLink = websiteLink,
                    issueTrackerLink = issueTrackerLink,
                    changelogLink = changelogLink,
                    onChangelogClick = onChangelogClick,
                    firstRowFocusRequester = firstLinkFocusRequester,
                )
            }

            if (showSidebarSections && googleServicesDependencies.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                GoogleServicesCard(
                    dependencies = googleServicesDependencies,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            // Same reliable, real-UI-language check as the F-Droid catalogue's — but with no store-
            // listing metadata to fall back to for an external source, this section only shows once
            // there's a confirmed answer, instead of ever showing a guess.
            if (showSidebarSections) {
                supportedLanguages?.let { languages ->
                    Spacer(Modifier.height(8.dp))
                    SupportedLanguagesSection(languages = languages)
                }
            }

            if (showSidebarSections && (installedSignerRaw != null || !expectedSigners.isNullOrEmpty())) {
                Spacer(Modifier.height(8.dp))
                CertificateSection(
                    installedSigner = installedSignerRaw,
                    expectedSigners = expectedSigners,
                )
            }
        }
    }

    // The heaviest section, at the very end of the page: not while the page is still fading in.
    if (belowTheFold < 2 || !hasAppeared) return

    if (showSidebarSections) versions()
}

/** How tall the collapsed README preview is before a "Show more" tap reveals the rest, for the brief
 *  moment before the screen has been measured, and the least it is once measured. Multiplied by
 *  [README_COLLAPSED_VIEWPORTS] like the measured height it stands in for, so both paths preview the
 *  same amount. */
private val README_COLLAPSED_HEIGHT = 320.dp

/**
 * How many screenfuls the collapsed README preview shows.
 *
 * One (the space left between the README's top edge and the bottom of the screen) placed the "Show
 * more" button exactly at the fold, which looks tidy but previews far too little of the README to
 * judge an app by. Two keeps that same measurement, and with it the property that the preview is
 * proportional to the device rather than a fixed number of pixels, but shows twice as much. The
 * trade is that the button now sits below the fold and has to be scrolled to.
 */
private const val README_COLLAPSED_VIEWPORTS = 2

/**
 * "Project website", "Issue tracker" and "Changelog": an external source has no index metadata for
 * these like the F-Droid catalogue does, so they're resolved live from the provider. Always shown (not
 * hidden while resolving/absent) so the page doesn't jump around as the checks complete; a
 * still-loading or genuinely absent link reads as a plain "…" / explanatory row instead. Extracted so
 * both the single-column body and the tablet-landscape split view's left pane render the exact same
 * content.
 */
@Composable
private fun ExternalLinksSection(
    websiteLink: LinkCheckState?,
    issueTrackerLink: LinkCheckState?,
    changelogLink: LinkCheckState?,
    onChangelogClick: () -> Unit,
    // TV: the README's page-scroll hands D-pad focus straight here once it reaches its bottom bound.
    // Null in the split-view left pane, where this section isn't right below a page-scrolling README.
    firstRowFocusRequester: FocusRequester? = null,
) {
    val uriHandler = LocalUriHandler.current
    Column(modifier = Modifier.fillMaxWidth()) {
        LinkRow(
            iconRes = R.drawable.ic_public,
            title = stringResource(R.string.website),
            url = websiteLink?.url,
            unavailableText = stringResource(
                if (websiteLink == null) R.string.loading else R.string.external_no_website,
            ),
            onClick = websiteLink?.url?.let { url -> { runCatching { uriHandler.openUri(url) } } },
            focusRequester = firstRowFocusRequester,
        )
        LinkRow(
            iconRes = R.drawable.ic_bug_report,
            title = stringResource(R.string.issue_tracker),
            url = issueTrackerLink?.url,
            unavailableText = stringResource(
                if (issueTrackerLink == null) R.string.loading else R.string.external_no_issue_tracker,
            ),
            onClick = issueTrackerLink?.url?.let { url -> { runCatching { uriHandler.openUri(url) } } },
        )
        LinkRow(
            iconRes = R.drawable.ic_history,
            title = stringResource(R.string.changelog),
            url = changelogLink?.url,
            unavailableText = stringResource(
                if (changelogLink == null) R.string.loading else R.string.external_no_changelog,
            ),
            // Opened in-app (see ChangelogDialog), same as the README, instead of sending
            // the user to the browser to read what's new.
            onClick = changelogLink?.url?.let { { onChangelogClick() } },
        )
    }
}

/**
 * Recent releases the user can pick a specific version to install from — same idea as the F-Droid
 * catalogue's version list. Position-tracked so the hero card's "see all versions" link can scroll
 * straight to it. Extracted so both the single-column body and the tablet-landscape split view's left
 * pane render the exact same content.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ExternalVersionsSection(
    app: ExternalApp,
    releaseHistory: List<Release>?,
    // The list being fetched again, its pre-release choice just changed: kept in view, faded, under a
    // loading bar, until the new one fades in in its place.
    reloading: Boolean,
    // The real on-device versionName (from the package manager) — NOT app.installedTag. That field is
    // only ever written once a tracked install genuinely reaches InstallState.Installed, but Android can
    // still report a false success on a silently-failed install (most commonly a signing-key conflict
    // with a copy installed by another client — see ExternalApp.hasUpdateGiven's own doc comment on this
    // exact class of bug), leaving installedTag pointing at a release that was never actually applied.
    // hasUpdateGiven already self-heals from that by falling back to this same live version whenever it
    // disagrees with the stored one; this row-level "installed" badge needs the identical fallback, or it
    // keeps confidently marking the wrong release "installed" even after the update banner (correctly,
    // via that same live check) says otherwise.
    installedVersion: String?,
    onVersionClick: (Release) -> Unit,
    // A file picked among a release's APKs, other than the one Omnify installs for it (see
    // ReleaseVersionItem's file list).
    onPickFile: (Release, ReleaseAsset) -> Unit,
    // Fetches the full version list (see ExternalApi.RELEASE_HISTORY_TARGET), called once when the
    // user actually taps "show more" rather than eagerly on every screen open. See this section's own
    // "show more" branch below for why one more than the collapsed count is fetched upfront regardless.
    onExpandVersions: () -> Unit,
    // Null when the version list has no pre-release choice to offer (offersPrereleaseChoice).
    onPrereleaseModeChange: ((PrereleaseMode) -> Unit)?,
    onAnchorPositioned: (LayoutCoordinates) -> Unit,
    downloadStatus: DownloadStatus?,
    installing: Boolean,
    activeDownloadTag: String?,
    onCancel: () -> Unit,
    sdkInfoByApkUrl: Map<String, ApkBinaryManifest.UsesSdk?>,
    onRequestSdkInfo: (String) -> Unit,
) {
    // Skip only once genuinely confirmed empty (releaseHistory != null). While still loading
    // (releaseHistory == null) the section stays in composition with a loading row below instead of
    // vanishing — on TV, tvPageScroll's D-pad paging (see the README Box above) releases focus once it
    // reaches whatever is currently the bottom of the scrollable content; if this whole section doesn't
    // exist yet because the release fetch is still in flight, that "bottom" is reached and D-pad focus
    // released *before* the real versions ever land, with nothing further down to land on. Keeping a
    // real (focusable) row here the whole time means the page's scrollable height already accounts for
    // this space from the first frame, and there's always something to page down to instead of the
    // remote silently hitting a dead end mid-load.
    if (releaseHistory != null && releaseHistory.isEmpty()) return
    Column {
        Spacer(Modifier.height(20.dp))
        SectionSeparator()
        Spacer(Modifier.height(20.dp))
        VersionsCard(
            // The card itself, not the separator above it, is where "see all versions" brings the page.
            modifier = Modifier.onGloballyPositioned(onAnchorPositioned),
            titleAction = if (releaseHistory != null && onPrereleaseModeChange != null) {
                { PrereleaseInCard(mode = app.prereleases, onModeChange = onPrereleaseModeChange) }
            } else {
                null
            },
        ) {
            if (releaseHistory == null) {
                VersionsCardDivider()
                ReleasesLoadingRow()
            } else {
                AnimatedVisibility(
                    visible = reloading,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    LoadingBar(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp))
                }
                val shown = animateFloatAsState(
                    targetValue = if (reloading) RELOADING_ALPHA else 1f,
                    animationSpec = tween(durationMillis = VERSION_LIST_SWAP_MS),
                    label = "releasesReloading",
                )
                Crossfade(
                    targetState = releaseHistory,
                    animationSpec = tween(durationMillis = VERSION_LIST_SWAP_MS),
                    label = "releasesSwap",
                    modifier = Modifier
                        .graphicsLayer { alpha = shown.value }
                        .animateContentSize(
                            tween(durationMillis = VERSION_LIST_SWAP_MS, easing = EmphasizedDecelerate),
                        ),
                ) { releases ->
                    // A Column of its own: Crossfade stacks what it holds, and the list is several rows.
                    Column {
                        ExternalReleaseList(
                            app = app,
                            releaseHistory = releases,
                            installedVersion = installedVersion,
                            onVersionClick = onVersionClick,
                            onPickFile = onPickFile,
                            onExpandVersions = onExpandVersions,
                            downloadStatus = downloadStatus,
                            installing = installing,
                            activeDownloadTag = activeDownloadTag,
                            onCancel = onCancel,
                            sdkInfoByApkUrl = sdkInfoByApkUrl,
                            onRequestSdkInfo = onRequestSdkInfo,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

/** How visible the version list stays while it is fetched again. */
private const val RELOADING_ALPHA = 0.4f

/** The pre-release choice, at the end of a [VersionsCard]'s title, on its band in the header's accent. */
@Composable
internal fun PrereleaseInCard(mode: PrereleaseMode, onModeChange: (PrereleaseMode) -> Unit) {
    PrereleaseModeChooser(
        mode = mode,
        onModeChange = onModeChange,
        textStyle = MaterialTheme.typography.labelLarge.copy(textAlign = TextAlign.End),
        color = LocalContentColor.current,
        highlight = SpanStyle(fontWeight = FontWeight.ExtraBold, textDecoration = TextDecoration.Underline),
    )
}

/** A release, or one of its files, picked in a version list, awaiting confirmation to install. */
internal sealed interface ReleasePick {
    data class Version(val release: Release) : ReleasePick
    data class File(val release: Release, val asset: ReleaseAsset) : ReleasePick
}

/**
 * Confirms installing [pick] from [app]. Unlike the F-Droid catalogue's version dialog, this can't flag
 * a downgrade upfront: a release carries no version code ahead of the download, so there's nothing to
 * compare against the installed one before the user confirms. A genuine downgrade is instead caught
 * right after downloading (see ExternalAppsViewModel.downloadAndInstall's installConflict check).
 */
@Composable
internal fun PickedReleaseDialog(
    pick: ReleasePick,
    app: ExternalApp,
    viewModel: ExternalAppsViewModel,
    onDismiss: () -> Unit,
) {
    when (pick) {
        is ReleasePick.File -> {
            val (release, asset) = pick
            val variants = remember(release) { apkVariants(release.assets) }
            val variant = variants.firstOrNull { it.asset == asset } ?: return
            InstallVariantDialog(
                label = apkVariantLabel(variant, anyAbi = variants.any { it.abi != null }),
                asset = asset,
                version = releaseVersionLabel(asset.name, release.tag),
                backToAuto = remember(release, asset) {
                    selectApkAsset(release.assets, filter = null, releaseTag = release.tag) == asset
                },
                onInstall = {
                    viewModel.installVariant(app, release, asset)
                    onDismiss()
                },
                onDismiss = onDismiss,
            )
        }
        is ReleasePick.Version -> InstallVersionDialog(
            versionName = pick.release.tag,
            isDowngrade = false,
            onInstall = {
                viewModel.installVersion(app, pick.release)
                onDismiss()
            },
            onUninstall = {},
            onDismiss = onDismiss,
        )
    }
}

/**
 * [app]'s releases, read from [viewModel], for a page that is not [app]'s own: the tab an app's
 * catalogue page gives each tracked source of the same package. The same list, and the same picks, as
 * on the source's own page.
 */
@Composable
internal fun ExternalSourceReleases(app: ExternalApp, viewModel: ExternalAppsViewModel) {
    val releaseHistory by remember(app.key) { viewModel.releaseHistoryOf(app.key) }.collectAsStateWithLifecycle(null)
    val installedVersions by viewModel.installedVersions.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val downloadTargetTag by viewModel.downloadTargetTag.collectAsStateWithLifecycle()
    val installStates by viewModel.installStates.collectAsStateWithLifecycle()
    val sdkInfoByApkUrl by viewModel.sdkInfoByApkUrl.collectAsStateWithLifecycle()
    LaunchedEffect(app.key, app.prereleases) {
        viewModel.loadReleaseHistoryOf(app, limit = VERSIONS_COLLAPSED_COUNT + 1)
    }
    var releasePick by remember { mutableStateOf<ReleasePick?>(null) }
    releasePick?.let { pick ->
        PickedReleaseDialog(pick = pick, app = app, viewModel = viewModel, onDismiss = { releasePick = null })
    }
    val history = releaseHistory
    if (history == null) {
        VersionsCardDivider()
        ReleasesLoadingRow()
    } else if (history.isEmpty()) {
        VersionsCardDivider()
        Text(
            text = stringResource(R.string.external_no_release, app.path),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
    } else {
        ExternalReleaseList(
            app = app,
            releaseHistory = history,
            installedVersion = installedVersions[app.key],
            onVersionClick = { releasePick = ReleasePick.Version(it) },
            onPickFile = { release, asset -> releasePick = ReleasePick.File(release, asset) },
            onExpandVersions = { viewModel.loadReleaseHistoryOf(app, limit = RELEASE_HISTORY_TARGET) },
            downloadStatus = downloads[app.key],
            installing = installStates[app.key] == InstallState.Pending ||
                installStates[app.key] == InstallState.Installing,
            activeDownloadTag = downloadTargetTag[app.key],
            onCancel = { viewModel.cancel(app) },
            sdkInfoByApkUrl = sdkInfoByApkUrl,
            onRequestSdkInfo = viewModel::loadSdkInfo,
        )
    }
}

/** Shown while a version list is still being fetched. */
@Composable
private fun ReleasesLoadingRow() {
    // Label over a full-width bar, the shape every other wait in the app uses (sync,
    // supported languages) and the same bar the card at the top of this page now shows for
    // this very fetch, so both ends of the page say the same thing about it.
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .tvReadable(debugLabel = "versions-loading-row")
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(
            text = stringResource(R.string.loading),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        LoadingBar(modifier = Modifier.fillMaxWidth())
    }
}

/** The rows of [releaseHistory], newest first, collapsed to the newest few until "show more". */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ExternalReleaseList(
    app: ExternalApp,
    releaseHistory: List<Release>,
    installedVersion: String?,
    onVersionClick: (Release) -> Unit,
    onPickFile: (Release, ReleaseAsset) -> Unit,
    onExpandVersions: () -> Unit,
    downloadStatus: DownloadStatus?,
    installing: Boolean,
    activeDownloadTag: String?,
    onCancel: () -> Unit,
    sdkInfoByApkUrl: Map<String, ApkBinaryManifest.UsesSdk?>,
    onRequestSdkInfo: (String) -> Unit,
) {
    // Collapsed to the newest few by default, same as the F-Droid catalogue's version
    // list, so a long history doesn't turn the whole page into an endless scroll.
    var versionsExpanded by remember(app.key) { mutableStateOf(false) }
    // The releases whose files are unfolded, by tag.
    var filesExpanded by remember(app.key) { mutableStateOf(emptySet<String>()) }
    val visibleCount = if (versionsExpanded) releaseHistory.size else VERSIONS_COLLAPSED_COUNT
    // Remembered so a progress tick only redoes the cheap per-row lookups below. Rows match
    // the real live on-device version, see installedVersion's own doc comment.
    val installedTag = app.ownInstalledTag(installedVersion)
    val rows = remember(releaseHistory, visibleCount, app.apkFilter, installedVersion, installedTag) {
        releaseVersionRows(releaseHistory.take(visibleCount), app.apkFilter, installedVersion, installedTag)
    }
    // Keyed on the file too: a release whose file changes (another one picked) reads the new
    // one's manifest, see onFirstVisible below.
    val stagedRows = rememberStagedRows()
    rows.take(stagedRows.of(rows.size)).forEach { row -> key(row.release.tag, row.apkUrl) {
        val release = row.release
        val isThisRowDownloading = activeDownloadTag == release.tag &&
            (downloadStatus != null || installing)
        val apkUrl = row.apkUrl
        VersionsCardDivider()
        ReleaseVersionItem(
            release = release,
            inList = true,
            apkName = row.apkName,
            apkSize = row.apkSize,
            apkDate = row.apkDate,
            sdkInfo = apkUrl?.let { sdkInfoByApkUrl[it] },
            sdkPending = apkUrl != null && apkUrl !in sdkInfoByApkUrl,
            isSuggested = release.tag == app.latestTag,
            isInstalled = row.isInstalled,
            onClick = { onVersionClick(release) },
            variants = row.variants,
            autoApkName = row.autoApkName,
            filesExpanded = release.tag in filesExpanded,
            onToggleFiles = {
                filesExpanded = if (release.tag in filesExpanded) {
                    filesExpanded - release.tag
                } else {
                    filesExpanded + release.tag
                }
            },
            // The file already installed for this release is the version itself.
            onPickFile = { asset ->
                if (asset.name == row.apkName) onVersionClick(release) else onPickFile(release, asset)
            },
            downloadStatus = if (isThisRowDownloading) downloadStatus else null,
            installing = isThisRowDownloading && downloadStatus == null,
            onCancel = if (isThisRowDownloading) onCancel else null,
            modifier = Modifier
                .onFocusChanged {
                    if (it.isFocused) {
                        tvFocusDebugLog {
                            "FOCUS -> external-version-row (${release.tag}) at " +
                                "${System.currentTimeMillis()}"
                        }
                    }
                }
                // Each row reads its APK's manifest over the network, for a line of text at the
                // far end of a long page, so only once the row is scrolled to.
                .then(
                    if (apkUrl != null) {
                        Modifier.onFirstVisible(minFractionVisible = 0f) { onRequestSdkInfo(apkUrl) }
                    } else {
                        Modifier
                    },
                ),
        )
    } }
    if (releaseHistory.size > VERSIONS_COLLAPSED_COUNT) {
        VersionsCardDivider()
        ShowMoreRow(
            // Null rather than the true remaining count: the screen only ever asked for enough
            // to know there's at least one more hidden (see the LaunchedEffect that starts
            // this off), not the true total, so a number here would risk understating what
            // tapping this actually reveals.
            hiddenCount = null,
            expanded = versionsExpanded,
            onToggle = {
                val expanding = !versionsExpanded
                versionsExpanded = expanding
                if (expanding) onExpandVersions() else stagedRows.foldTo(VERSIONS_COLLAPSED_COUNT)
            },
            modifier = Modifier.onFocusChanged {
                if (it.isFocused) {
                    tvFocusDebugLog {
                        "FOCUS -> external-versions-show-more at ${System.currentTimeMillis()}"
                    }
                }
            },
        )
    }
}

/**
 * What an app page says of the copy on the device for the tracked [app], shared by the phone's and the
 * TV's: its version and where it came from, mirroring the catalogue's. When what holds its package name
 * isn't a build of this source (signed by someone else, see [ExternalAppsViewModel.signatureMismatches]),
 * it says so, rather than passing that version off as this app's; real Google Play Services under a
 * microG-like package gets its own words, and a system app isn't told to uninstall itself. Null while
 * nothing is installed under the package.
 */
@Composable
internal fun externalInstalledStatus(app: ExternalApp, viewModel: ExternalAppsViewModel): String? {
    val installedVersions by viewModel.installedVersions.collectAsStateWithLifecycle()
    val deviceVersions by viewModel.deviceVersions.collectAsStateWithLifecycle()
    val signatureMismatches by viewModel.signatureMismatches.collectAsStateWithLifecycle()
    val installSources by viewModel.installSources.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val mismatch = app.key in signatureMismatches
    val version = (if (mismatch) deviceVersions[app.key] else installedVersions[app.key]) ?: return null
    val source = installSources[app.key] ?: stringResource(R.string.installer_unknown)
    val genuineGoogleServices = mismatch && app.packageName?.let { pkg ->
        isGoogleServicesProviderPackage(pkg) && context.isInstalledFromGooglePlay(pkg)
    } == true
    return when {
        genuineGoogleServices -> stringResource(R.string.installed_signature_mismatch_google_services, version)
        mismatch && signatureMismatches[app.key] == true ->
            stringResource(R.string.installed_signature_mismatch_system, version, source)
        mismatch -> stringResource(R.string.installed_signature_mismatch, version, source)
        installSources[app.key] != null -> stringResource(R.string.installed_version_source, version, source)
        else -> stringResource(R.string.external_installed_version, version)
    }
}

/** The file [app] is kept on, when one was picked among its release's APKs (or its APK filter picks
 *  one), by what it is ("Universal · freenet"), out of [releases]: said under the installed version. */
@Composable
internal fun followedVariantNote(app: ExternalApp, releases: List<Release>?): String? {
    val followed = remember(releases, app.apkFilter, app.latestTag) {
        if (app.apkFilter.isNullOrBlank()) return@remember null
        val release = releases?.firstOrNull { it.tag == app.latestTag } ?: return@remember null
        val variants = apkVariants(release.assets).takeIf { it.size > 1 } ?: return@remember null
        val picked = selectApkAsset(release.assets, filter = app.apkFilter, releaseTag = release.tag)
        variants.firstOrNull { it.asset == picked }?.let { it to variants.any { variant -> variant.abi != null } }
    } ?: return null
    return stringResource(R.string.followed_variant_FORMAT, apkVariantLabel(followed.first, followed.second))
}

/** Versions shown before the "show more" toggle, matching the F-Droid catalogue's version list. */
private const val VERSIONS_COLLAPSED_COUNT = 5

/** The external_preinstall_notice string is split into 3 parts around this marker: the text
 *  before the link, the link's own label, and the text after it. Never shown to the user, so it
 *  isn't translated; picked short and implausible in normal prose so a split always yields exactly
 *  those 3 parts. */
private const val PREINSTALL_NOTICE_LINK_MARKER = "##"

/** Where [PreInstallNotice]'s link opens: Omnify's own "Bug Report" issue form
 *  (.github/ISSUE_TEMPLATE/bug_report.yml), skipping the template chooser GitHub would otherwise
 *  show first (blank issues are disabled repo-wide, see ISSUE_TEMPLATE/config.yml). */
private const val PREINSTALL_NOTICE_ISSUE_URL =
    "https://github.com/Victor-root/Omnify/issues/new?template=bug_report.yml"

/** Tells the user that the name/icon/version shown are the repository's until the app is installed
 *  (a release carries no app metadata, so the real ones are only known once the APK is on-device),
 *  and links to opening a GitHub issue for when one of them looks wrong, so a detection gap gets
 *  reported instead of just worked around by installing. Built directly as an [AnnotatedString]
 *  (not via Html/HtmlCompat like every other in-app link): a `<a href>` written escaped into a
 *  string resource, as that path needs, came back from resource compilation as plain, unstyled text
 *  with no working link at all, rather than a parsed anchor. */
@Composable
private fun PreInstallNotice(modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    val rawNotice = stringResource(R.string.external_preinstall_notice)
    val notice = remember(rawNotice) {
        val parts = rawNotice.split(PREINSTALL_NOTICE_LINK_MARKER)
        if (parts.size != 3) {
            AnnotatedString(rawNotice)
        } else {
            buildAnnotatedString {
                append(parts[0])
                val linkStart = length
                append(parts[1])
                val linkEnd = length
                append(parts[2])
                addLink(
                    url = LinkAnnotation.Url(
                        url = PREINSTALL_NOTICE_ISSUE_URL,
                        // The notice's own text colour, bolder: it sits on an accent-coloured ground,
                        // where a link in a colour of its own can vanish.
                        styles = TextLinkStyles(style = PlainLinkStyle.copy(fontWeight = FontWeight.SemiBold)),
                        linkInteractionListener = {
                            runCatching { uriHandler.openUri(PREINSTALL_NOTICE_ISSUE_URL) }
                        },
                    ),
                    start = linkStart,
                    end = linkEnd,
                )
            }
        }
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        shape = MaterialTheme.shapes.medium,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(imageVector = Icons.Outlined.Info, contentDescription = null)
            Spacer(Modifier.width(12.dp))
            Text(
                text = notice,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

/** Says that the README below presents the repository [repoPath], one app of which this source
 *  follows, rather than the app itself: see [com.looker.droidify.external.ExternalReadme.ofRepository]. */
@Composable
internal fun RepositoryReadmeNote(repoPath: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(R.string.external_repository_readme_title, repoPath),
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = stringResource(R.string.external_repository_readme_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
