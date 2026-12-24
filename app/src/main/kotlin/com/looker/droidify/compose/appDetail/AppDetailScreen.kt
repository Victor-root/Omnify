package com.looker.droidify.compose.appDetail

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.Stable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.size.Dimension
import com.looker.droidify.BuildConfig
import com.looker.droidify.R
import com.looker.droidify.compose.appDetail.components.CustomButtonsRow
import com.looker.droidify.compose.appDetail.components.PackageItem
import com.looker.droidify.compose.appList.AppMinimalIcon
import com.looker.droidify.compose.components.BackButton
import com.looker.droidify.compose.components.CertificateSection
import com.looker.droidify.compose.components.LocalScrollAnchor
import com.looker.droidify.compose.components.keepsScrollPlace
import com.looker.droidify.compose.components.MutedButton
import com.looker.droidify.compose.components.CountBadge
import com.looker.droidify.compose.components.DescriptionTranslation
import com.looker.droidify.compose.components.ActionStage
import com.looker.droidify.compose.components.ActionStages
import com.looker.droidify.compose.components.DownloadProgressRow
import com.looker.droidify.compose.components.ExpandableText
import com.looker.droidify.compose.components.rememberScrollAnchor
import com.looker.droidify.compose.components.scrollAnchoring
import com.looker.droidify.compose.components.ScrollAnchor
import com.looker.droidify.compose.components.SectionHeading
import com.looker.droidify.compose.components.FloatingAppCardsBackground
import com.looker.droidify.compose.components.rememberCollapsibleHeader
import com.looker.droidify.compose.components.forFloatingBackground
import com.looker.droidify.compose.components.HeroCard
import com.looker.droidify.compose.components.HeroStatsRow
import com.looker.droidify.compose.components.HideAppAction
import com.looker.droidify.compose.components.InstallConflictDialog
import com.looker.droidify.compose.externalApps.ChangelogDialog
import com.looker.droidify.compose.externalApps.PrereleaseInCard
import com.looker.droidify.compose.externalApps.offersPrereleaseChoice
import com.looker.droidify.compose.theme.SOURCE_SWITCH_MS
import com.looker.droidify.compose.externalApps.ExternalAppsViewModel
import com.looker.droidify.compose.externalApps.ExternalSourceReleases
import com.looker.droidify.compose.components.InstallVersionDialog
import com.looker.droidify.compose.components.InstallingRow
import com.looker.droidify.compose.components.actionStage
import com.looker.droidify.compose.components.LinkRow
import com.looker.droidify.compose.components.LoadingSpinner
import com.looker.droidify.compose.components.premiumCardBorder
import com.looker.droidify.compose.components.CapabilityBadges
import com.looker.droidify.compose.components.ScrollToTopFab
import com.looker.droidify.compose.components.Unfolding
import com.looker.droidify.compose.components.rememberBelowTheFoldStage
import com.looker.droidify.compose.components.SectionSeparator
import com.looker.droidify.compose.components.SectionTitle
import com.looker.droidify.compose.components.ShowMoreRow
import com.looker.droidify.compose.components.Skeleton
import com.looker.droidify.compose.components.SplitViewToggleAction
import com.looker.droidify.compose.components.SupportedLanguages
import com.looker.droidify.compose.components.SupportedLanguagesSection
import com.looker.droidify.compose.components.TranslateAction
import com.looker.droidify.compose.components.rememberInstalledCodeCapabilities
import com.looker.droidify.compose.components.summaryOr
import com.looker.droidify.compose.components.HeroSource
import com.looker.droidify.compose.components.heroBottomBar
import com.looker.droidify.compose.components.heroStatus
import com.looker.droidify.compose.components.tvBringIntoViewOnFocus
import com.looker.droidify.compose.components.tvDpadDownTo
import com.looker.droidify.compose.components.tvDpadKeyLog
import com.looker.droidify.compose.components.tvFocusDebugLog
import com.looker.droidify.compose.components.tvFocusFill
import com.looker.droidify.compose.components.tvFocusFollowsSwap
import com.looker.droidify.compose.components.tvFocusOutline
import com.looker.droidify.compose.components.tvActionFocusScale
import com.looker.droidify.compose.components.tvFocusScale
import com.looker.droidify.compose.components.tvReadable
import com.looker.droidify.compose.components.aroundScroll
import com.looker.droidify.compose.theme.LocalIsTelevision
import com.looker.droidify.compose.theme.EmphasizedAccelerate
import com.looker.droidify.compose.theme.EmphasizedDecelerate
import com.looker.droidify.compose.theme.VERSION_LIST_SWAP_MS
import com.looker.droidify.data.FollowedSource
import com.looker.droidify.data.catalogueBuildIsOlder
import com.looker.droidify.data.model.App
import com.looker.droidify.data.model.minimal
import com.looker.droidify.data.model.FilePath
import com.looker.droidify.data.model.Html
import com.looker.droidify.data.model.Metadata
import com.looker.droidify.data.model.Package
import com.looker.droidify.data.model.Permission
import com.looker.droidify.data.model.Repo
import com.looker.droidify.data.model.isInstallableOnDevice
import com.looker.droidify.data.model.selectForDevice
import com.looker.droidify.external.ExternalApp
import com.looker.droidify.datastore.model.CustomButton
import com.looker.droidify.external.LinkedChangelog
import com.looker.droidify.external.PrereleaseMode
import com.looker.droidify.external.linkedChangelog
import com.looker.droidify.model.TestRepository
import com.looker.droidify.installer.model.InstallState
import com.looker.droidify.utility.common.AppCapabilities
import com.looker.droidify.utility.common.rememberIconAccent
import com.looker.droidify.utility.common.extension.openAppInfo
import com.looker.droidify.utility.common.extension.toSafeBitmap
import com.looker.droidify.utility.common.repoShareUrl
import com.looker.droidify.utility.text.StyledHtml
import com.looker.droidify.utility.text.toAnnotatedString
import com.looker.droidify.utility.text.withLinks
import com.looker.droidify.utility.text.accentLinkStyle
import com.looker.droidify.compose.theme.AccentBarHeight
import com.looker.droidify.compose.theme.accentTopAppBarColors
import com.looker.droidify.compose.theme.ScopedAccentColor
import com.looker.droidify.compose.theme.rememberScreenAppeared
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import com.looker.droidify.compose.components.VersionsCard
import com.looker.droidify.compose.components.StagedRows
import com.looker.droidify.compose.components.VersionsCardDivider
import com.looker.droidify.compose.components.rememberStagedRows
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.runtime.key
import com.looker.droidify.compose.components.scrollToVersions
import com.looker.droidify.compose.components.versionsJumpTopPx
import com.looker.droidify.compose.components.CollapsibleHeader

/**
 * Maximum number of version rows rendered on the detail screen. The screen is a single
 * (non-lazy) scroll column, so every row composes eagerly; a handful of apps ship hundreds
 * of historical releases, which froze the UI. The list is sorted newest-first, so the cap
 * keeps the releases users actually care about.
 */
internal const val MAX_VERSIONS_SHOWN = 50

/** Pixel size the hero icon is sampled at for the "match accent to app icon" setting, independent of
 *  its 88.dp display size. */
private const val ICON_ACCENT_SAMPLE_PX = 256

/** Versions shown before the "show more" toggle, so an app with a long history doesn't turn the whole
 *  page into an endless scroll by default. */
private const val VERSIONS_COLLAPSED_COUNT = 5

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppDetailScreen(
    onBackClick: () -> Unit,
    onCategoryClick: (String) -> Unit,
    viewModel: AppDetailViewModel,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val categoryNames by viewModel.categoryNames.collectAsStateWithLifecycle()
    val customButtons by viewModel.customButtons.collectAsStateWithLifecycle()
    val installState by viewModel.installState.collectAsStateWithLifecycle()
    val downloadStatus by viewModel.downloadStatus.collectAsStateWithLifecycle()
    val downloadTargetVersionCode by viewModel.downloadTargetVersionCode.collectAsStateWithLifecycle()
    val isFavourite by viewModel.isFavourite.collectAsStateWithLifecycle()
    val isHidden by viewModel.isHidden.collectAsStateWithLifecycle()
    val playStoreInstallSource by viewModel.playStoreInstallSource.collectAsStateWithLifecycle()
    val installedInfo by viewModel.installedInfo.collectAsStateWithLifecycle()
    val externalSources by viewModel.externalSources.collectAsStateWithLifecycle()
    val updateSource by viewModel.updateSource.collectAsStateWithLifecycle()
    val externalUpdater by viewModel.externalUpdater.collectAsStateWithLifecycle()
    // Only for an app a tracked source also offers: that source's tab in the version list, and its
    // updates when it is the one they come from.
    val externalViewModel: ExternalAppsViewModel? =
        if (externalSources.isNotEmpty() || externalUpdater != null) hiltViewModel() else null
    val externalDownloads = externalViewModel?.downloads?.collectAsStateWithLifecycle()?.value.orEmpty()
    val remoteIcon by viewModel.remoteIcon.collectAsStateWithLifecycle()
    val pushCapabilityConfirmedAbsent by viewModel.pushCapabilityConfirmedAbsent.collectAsStateWithLifecycle()
    val descriptionTranslation by viewModel.descriptionTranslation.collectAsStateWithLifecycle()
    val translationEnabled by viewModel.translationEnabled.collectAsStateWithLifecycle()
    // The changelog read in the app (null = closed).
    var showChangelog by remember { mutableStateOf<LinkedChangelog?>(null) }
    val supportedLanguages by viewModel.supportedLanguages.collectAsStateWithLifecycle()
    val splitViewSettingEnabled by viewModel.splitViewEnabled.collectAsStateWithLifecycle()
    val accentMatchesAppIcon by viewModel.accentMatchesAppIcon.collectAsStateWithLifecycle()
    val showIncompatibleVersions by viewModel.showIncompatibleVersions.collectAsStateWithLifecycle()
    // Set once the hero icon actually loads (see AppHeaderCard's onIconBitmap); reset per screen instance,
    // i.e. per app, since a different app's detail page is a fresh composition of this whole screen.
    val iconAccent = rememberIconAccent(
        cacheKey = "pkg:${viewModel.packageName}",
        followsPicture = false,
        enabled = accentMatchesAppIcon,
    )
    val successState = state as? AppDetailState.Success
    // The what's-new shown is the device-suitable release's text (falling back to the first package).
    // Translate the same text so the toggle covers the whole description area, not just summary + body.
    val suggestedWhatsNew = remember(successState) {
        successState?.let { s ->
            (
                s.packages.selectForDevice(s.app.metadata.suggestedVersionCode)?.first
                    ?: s.packages.firstOrNull()?.first
            )?.whatsNew
        }.orEmpty()
    }
    // Auto-translate on open when the setting is on (the ViewModel decides if it's actually needed).
    LaunchedEffect(successState?.app?.metadata?.packageName?.name) {
        successState?.app?.let {
            viewModel.maybeAutoTranslate(
                it.metadata.summary,
                it.metadata.description.raw,
                suggestedWhatsNew,
            )
        }
    }
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val signatureConflict by viewModel.signatureConflict.collectAsStateWithLifecycle()
    // Hoisted above the Scaffold (not inside AppDetail) so both the content column and the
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
                tvFocusDebugLog { "AppDetailScreen scrollState -> $value at ${System.currentTimeMillis()}" }
            }
        }
    }

    // Play Store-style two-pane layout: only on a tablet-width screen in landscape (never on phones, TV,
    // or portrait), and only when the user hasn't turned the feature off entirely in Settings. A small
    // top-bar button (see splitViewManuallyOff below) additionally lets the user switch back to the
    // normal single-column layout without touching Settings, for this viewing only.
    val configuration = LocalConfiguration.current
    val splitViewAvailable = !LocalIsTelevision.current &&
        configuration.screenWidthDp >= 600 &&
        configuration.orientation == Configuration.ORIENTATION_LANDSCAPE &&
        splitViewSettingEnabled
    var splitViewManuallyOff by remember { mutableStateOf(false) }
    val useSplitView = splitViewAvailable && !splitViewManuallyOff

    // Re-read the installed state on resume — in particular when returning from the system uninstall
    // dialog — since installManager.state alone doesn't report a system uninstall. This is what lets the
    // post-downgrade auto-install fire once the old version is actually gone.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshInstalled()
    }

    signatureConflict?.let { conflict ->
        InstallConflictDialog(
            conflict = conflict,
            appName = (state as? AppDetailState.Success)?.app?.metadata?.name
                ?: viewModel.packageName,
            onUninstall = viewModel::confirmSignatureConflictUninstall,
            onDismiss = viewModel::dismissSignatureConflict,
        )
    }
    externalViewModel?.let { external ->
        val externalConflict by external.installConflict.collectAsStateWithLifecycle()
        externalConflict?.let { conflict ->
            InstallConflictDialog(
                conflict = conflict,
                appName = (state as? AppDetailState.Success)?.app?.metadata?.name
                    ?: viewModel.packageName,
                onUninstall = external::confirmInstallConflictUninstall,
                onDismiss = external::dismissInstallConflict,
            )
        }
    }

    // TV / D-pad: this requester points at the main action button (Install / Update / Launch). The
    // TopAppBar doesn't release focus downward on its own, so "down" on the back arrow would otherwise
    // leave the user stuck in the header; it now drops onto that button. No effect with touch. Also the
    // startup focus target: the earlier "opens already scrolled" bug that made focusing this directly
    // risky (its own relocation could overshoot while the page's layout was still settling) is now fixed
    // properly at the scroll level (see the BringIntoViewSpec below), so it no longer needs the
    // always-visible favourite heart as a workaround.
    val primaryActionFocusRequester = remember { FocusRequester() }
    val isTelevision = LocalIsTelevision.current
    val header = rememberCollapsibleHeader()
    // TV: whether the user has pressed any key on this screen yet. Once true, focus is entirely theirs —
    // nothing below may redirect it again. Set from the screen-root key handler (see the Scaffold
    // modifier below), which sees every key press regardless of what currently has focus.
    var userInteracted by remember { mutableStateOf(false) }
    // TV: open the detail with focus already on the primary action button instead of the back arrow,
    // retrying briefly until it's laid out. Keyed on the loaded app AND on installedInfo: the app's
    // metadata (successState) and its real installed state (installedInfo) resolve from two independent
    // flows, the latter via a package-manager read on a background dispatcher — it can genuinely land
    // after the metadata does, which flips PrimaryActions from Install to Launch and recomposes a brand
    // new button node the first retry burst never saw. Re-running the burst whenever installedInfo
    // changes catches that. No-op on touch.
    val successPackageName = successState?.app?.metadata?.packageName?.name
    if (isTelevision) {
        LaunchedEffect(successPackageName, installedInfo) {
            if (successPackageName != null) {
                repeat(20) {
                    val result = runCatching { primaryActionFocusRequester.requestFocus() }
                    tvFocusDebugLog {
                        "AppDetailScreen startup retry #$it: primaryActionFocusRequester.requestFocus() " +
                            "success=${result.isSuccess} at ${System.currentTimeMillis()}"
                    }
                    if (result.isSuccess) return@LaunchedEffect
                    delay(50)
                }
            }
        }
    }

    // Scoped to just this screen: when the setting is on and a colour has been sampled from the app's own
    // icon (see AppHeaderCard's onIconBitmap below), it overrides the accent for the top bar and every
    // MaterialTheme.colorScheme.primary use inside, without touching the app-wide theme.
    ScopedAccentColor(if (accentMatchesAppIcon) iconAccent.accent else null) {
    showChangelog?.let { linked ->
        val changelogUrl = (state as? AppDetailState.Success)?.app?.links?.changelog.orEmpty()
        ChangelogDialog(
            page = viewModel.changelog,
            translationEnabled = translationEnabled,
            baseUrl = linked.baseUrl,
            javaScriptEnabled = false,
            webUrl = changelogUrl,
            fallbackUrl = changelogUrl,
            onDismiss = {
                showChangelog = null
                viewModel.changelog.dismiss()
            },
        )
    }
    Scaffold(
        // TV only: the remote's alternate "menu" key (e.g. the Nvidia Shield's, which opens Android TV's
        // own quick settings from the home screen) opens this app's Android "App info" management page —
        // the same target as the gear on the hero card — when the app is installed. Attached at the
        // screen root (not just the top bar) so it fires no matter which element currently has focus; see
        // the equivalent choice on AppListScreen's Scaffold for why (topBar/content are siblings, not
        // ancestor/descendant).
        modifier = if (isTelevision) {
            Modifier
                .tvDpadKeyLog("AppDetailScreen-root")
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown) {
                        // Marks startup focus as "settled" — see userInteracted and the TopAppBar's own
                        // onFocusChanged below, which stop correcting focus the moment this is true.
                        if (!userInteracted) {
                            tvFocusDebugLog {
                                "AppDetailScreen-root: userInteracted set true by ${event.key} at " +
                                    "${System.currentTimeMillis()}"
                            }
                        }
                        userInteracted = true
                    }
                    if (installedInfo != null && successPackageName != null &&
                        event.type == KeyEventType.KeyDown && event.key == Key.Menu
                    ) {
                        context.openAppInfo(successPackageName)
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
                modifier = header.headerModifier
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown) {
                            val result = runCatching { primaryActionFocusRequester.requestFocus() }
                            tvFocusDebugLog {
                                "TopAppBar: DOWN bridges to primaryActionFocusRequester, success=" +
                                    "${result.isSuccess} at ${System.currentTimeMillis()}"
                            }
                            result.isSuccess
                        } else {
                            false
                        }
                    }
                    // TV: self-healing net for startup focus (userInteracted still false) AND for a
                    // second, distinct case confirmed by a real device log: pressing "up" or "left" deep
                    // in the scrolled content (well past the header, e.g. from the last version row, or
                    // from the README) can make Compose's own directional focus search jump straight to
                    // this top bar instead of the actually-adjacent element — its default 2D search picks
                    // whatever candidate is geometrically closest across the *whole* screen when nothing
                    // qualifies nearby, and the fixed (non-scrolling) top bar apparently wins that
                    // comparison from deep inside the scrolling content in a way an off-screen sibling
                    // doesn't. scrollState.value stays large in that case (a genuine, deliberate walk back
                    // up through the content would have already scrolled back toward the top by the time
                    // focus reaches here) — that's what distinguishes it from someone actually meaning to
                    // reach the header. Bounces to the primary action button either way, same as the
                    // startup case, since that is at least a real, expected landing spot instead of a
                    // random teleport.
                    .onFocusChanged { focusState ->
                        val stuckAtStartup = !userInteracted
                        val teleportedFromDeepContent = userInteracted && scrollState.value > 0
                        if (isTelevision && focusState.hasFocus) {
                            tvFocusDebugLog {
                                "TopAppBar: hasFocus=true, userInteracted=$userInteracted, scrollState=" +
                                    "${scrollState.value} at ${System.currentTimeMillis()}" +
                                    if (stuckAtStartup || teleportedFromDeepContent) {
                                        " -> self-healing back to primary action"
                                    } else {
                                        ""
                                    }
                            }
                        }
                        if (isTelevision && focusState.hasFocus && (stuckAtStartup || teleportedFromDeepContent)) {
                            runCatching { primaryActionFocusRequester.requestFocus() }
                        }
                    },
                title = {
                    when (state) {
                        AppDetailState.Loading -> Text(stringResource(R.string.application))
                        is AppDetailState.NotFound -> {}
                        is AppDetailState.Success -> {
                            val app = (state as AppDetailState.Success).app
                            // Ellipsise so a long app name can't run under the translate action.
                            Text(
                                text = app.metadata.name,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                },
                navigationIcon = { BackButton(onBackClick) },
                actions = {
                    if (splitViewAvailable) {
                        SplitViewToggleAction(
                            splitView = useSplitView,
                            onToggle = { splitViewManuallyOff = !splitViewManuallyOff },
                        )
                    }
                    // `successState?.let` (not a `successApp != null` check): a plain null check on the
                    // derived `successApp` doesn't smart-cast the separate `successState` variable, and
                    // the share action needs both.
                    successState?.let { success ->
                        // Never from a repository whose address must stay hidden (see TestRepository).
                        val shareRepo = remember(success) {
                            (
                                success.packages.selectForDevice(success.app.metadata.suggestedVersionCode)?.second
                                    ?: success.packages.firstOrNull()?.second
                                )?.takeUnless { TestRepository.hides(it.address) }
                        }
                        if (shareRepo != null) {
                            IconButton(
                                onClick = { shareApp(context, success.app.metadata, shareRepo) },
                                modifier = Modifier.tvFocusScale(debugLabel = "topbar-share"),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_share),
                                    contentDescription = stringResource(R.string.share),
                                )
                            }
                        }
                        HideAppAction(isHidden = isHidden, onToggle = viewModel::toggleHidden)
                    }
                    val successApp = successState?.app
                    if (translationEnabled && successApp != null &&
                        (successApp.metadata.description.isNotBlank() || suggestedWhatsNew.isNotBlank())
                    ) {
                        TranslateAction(
                            translation = descriptionTranslation,
                            onTranslate = {
                                viewModel.translateDescription(
                                    successApp.metadata.summary,
                                    successApp.metadata.description.raw,
                                    suggestedWhatsNew,
                                )
                            },
                            onShowOriginal = viewModel::showOriginalDescription,
                        )
                    }
                },
            )
        },
        floatingActionButton = { ScrollToTopFab(scrollState, header) },
    ) { padding ->
        FloatingAppCardsBackground(Modifier.padding(padding.forFloatingBackground()))
        when (state) {
            AppDetailState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    LoadingSpinner()
                }
            }

            is AppDetailState.NotFound -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    val packageName = (state as AppDetailState.NotFound).packageName
                    Text(text = stringResource(R.string.app_not_found_FORMAT, packageName))
                }
            }

            is AppDetailState.Success -> {
                AppDetail(
                    app = (state as AppDetailState.Success).app,
                    packages = (state as AppDetailState.Success).packages,
                    customButtons = customButtons,
                    categoryNames = categoryNames,
                    onCategoryClick = onCategoryClick,
                    installState = installState,
                    downloadStatus = downloadStatus,
                    downloadTargetVersionCode = downloadTargetVersionCode,
                    installedInfo = installedInfo,
                    sources = VersionSources(
                        external = externalSources,
                        externalViewModel = externalViewModel,
                        choice = updateSource,
                        updater = externalUpdater,
                        onFollow = viewModel::follow,
                        prereleases = (state as AppDetailState.Success).prereleaseChoice(viewModel::setPrereleases),
                    ),
                    externalDownloads = externalDownloads,
                    remoteIcon = remoteIcon,
                    pushCapabilityConfirmedAbsent = pushCapabilityConfirmedAbsent,
                    isFavourite = isFavourite,
                    onToggleFavourite = viewModel::toggleFavourite,
                    playStoreInstallSource = playStoreInstallSource,
                    onToggleInstallSource = viewModel::toggleInstallSource,
                    onSelectRepo = viewModel::setPreferredRepo,
                    onInstallOrUpdate = viewModel::installOrUpdate,
                    onInstallVersion = viewModel::installVersion,
                    onLaunch = viewModel::launch,
                    onUninstall = viewModel::uninstall,
                    onCancel = viewModel::cancel,
                    onCustomButtonClick = { url ->
                        try {
                            uriHandler.openUri(url)
                        } catch (_: Exception) {
                        }
                    },
                    onChangelogClick = { linked ->
                        showChangelog = linked
                        viewModel.openChangelog(linked)
                    },
                    description = (state as AppDetailState.Success).description,
                    descriptionTranslation = descriptionTranslation,
                    supportedLanguages = supportedLanguages,
                    primaryActionFocusRequester = primaryActionFocusRequester,
                    scrollState = scrollState,
                    header = header,
                    useSplitView = useSplitView,
                    showIncompatibleVersions = showIncompatibleVersions,
                    contentPadding = padding,
                    onIconBitmap = iconAccent.onIconBitmap,
                )
            }
        }
    }
    }
}

/**
 * Shares the app via the system share sheet: F-Droid's or IzzyOnDroid's page for it when [repo] is (or
 * mirrors) one of those, else its name with a link adding [repo] to Omnify, where the app is found.
 */
private fun shareApp(context: Context, metadata: Metadata, repo: Repo) {
    val packageName = metadata.packageName.name
    val address = when {
        "https://f-droid.org/repo" in repo.mirrors ->
            "https://f-droid.org/packages/$packageName/"
        "https://f-droid.org/archive/repo" in repo.mirrors ->
            "https://f-droid.org/packages/$packageName/"
        "https://apt.izzysoft.de/fdroid/repo" in repo.mirrors ->
            "https://apt.izzysoft.de/fdroid/index/apk/$packageName"
        else -> "${metadata.name}\n${repoShareUrl(repo.address, repo.fingerprint?.value)}"
    }
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        putExtra(Intent.EXTRA_TEXT, address)
        type = "text/plain"
    }
    context.startActivity(Intent.createChooser(sendIntent, null))
}

@Composable
internal fun PrimaryActions(
    packageName: String,
    isInstalled: Boolean,
    updateAvailable: Boolean,
    installState: InstallState?,
    downloadStatus: DownloadStatus?,
    // Whether the install Room/PackageManager confirm is actually the one just pushed. The OS reports
    // InstallState.Installed the moment the install session succeeds, but [isInstalled]/[updateAvailable]
    // above only flip once the app's own installed-packages table (updated by a separate system
    // broadcast) catches up — a real, if usually brief, propagation gap. Without this, that gap showed
    // as a one-frame flash of the old Install/Update button right before the real Launch button appeared
    // once the catalogue-side data caught up.
    installConfirmed: Boolean,
    onInstallOrUpdate: () -> Unit,
    onLaunch: () -> Unit,
    // Null when what is installed under this package id can't be uninstalled from here (see
    // InstalledInfo.canBeUninstalled): the button is left out.
    onUninstall: (() -> Unit)?,
    onCancel: () -> Unit,
    primaryActionFocusRequester: FocusRequester,
    modifier: Modifier = Modifier,
    // TV only: the buttons share the width they are given instead of keeping their wide minimum, for a
    // narrow pane.
    fillWidth: Boolean = false,
) {
    val installing = installState == InstallState.Pending ||
        installState == InstallState.Installing ||
        (installState == InstallState.Installed && !installConfirmed)
    val isTelevision = LocalIsTelevision.current
    // A phone-width button stretched to fill a tablet's much wider screen looked like an oversized
    // stray bar; capped to a comfortable reading width instead, matching the tablet breakpoint Material
    // itself uses (600dp) — phones (the vast majority of devices) are completely untouched.
    val isTablet = !isTelevision && LocalConfiguration.current.screenWidthDp >= 600
    // TV focus for the action buttons: the button simply scales up (no drawn ring, which floated off a
    // Material button's elevated, larger-than-visible bounds). On TV the buttons are big and centred (not
    // stretched full-width), small enough that the focus zoom stays on screen; touch keeps the full-width
    // buttons. The zoom is kept modest and the gap wide so a focused button doesn't grow into its
    // neighbour. A no-op on touch.
    val shown = listOf(downloadStatus != null, installing, isInstalled, updateAvailable)
    Box(Modifier.tvFocusFollowsSwap(shown, primaryActionFocusRequester)) {
    ActionStages(actionStage(downloadStatus, installing)) { stage ->
    when (stage) {
        is ActionStage.Downloading -> DownloadProgressRow(
            status = stage.status,
            onCancel = onCancel,
            modifier = modifier.fillMaxWidth(),
            cancelFocusRequester = primaryActionFocusRequester,
        )

        ActionStage.Installing -> InstallingRow(
            onCancel = onCancel,
            modifier = modifier.fillMaxWidth(),
            cancelFocusRequester = primaryActionFocusRequester,
        )

        ActionStage.Ready -> Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(
                if (isTelevision && !fillWidth) 24.dp else if (fillWidth) 16.dp else 8.dp,
                if ((isTelevision && !fillWidth) || isTablet) Alignment.CenterHorizontally else Alignment.Start,
            ),
        ) {
            // Big and centred on TV; capped to a reading width on tablet (see isTablet); full-width
            // (weight) on phones. The primary action also holds the startup focus (see
            // primaryActionFocusRequester).
            val tvPrimaryButton = when {
                isTelevision && fillWidth -> Modifier.height(60.dp).weight(1f)
                isTelevision -> Modifier.height(60.dp).widthIn(min = 340.dp)
                isTablet -> Modifier.widthIn(min = 220.dp, max = 360.dp)
                else -> Modifier.weight(1f)
            }.focusRequester(primaryActionFocusRequester)
            val tvSecondaryButton = when {
                isTelevision && fillWidth -> Modifier.height(60.dp).weight(1f)
                isTelevision -> Modifier.height(60.dp).widthIn(min = 200.dp)
                else -> Modifier
            }
            when {
                !isInstalled -> Button(
                    onClick = onInstallOrUpdate,
                    modifier = tvPrimaryButton.tvActionFocusScale(fillWidth, "primary-install-button"),
                    // Slimmer than the default (which reserves generous side margins for text-only
                    // buttons): with an icon and a longer localised label (e.g. "Mettre à jour"), the
                    // default padding pushed the label onto two lines on a normal-width button.
                    contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.install), maxLines = 1)
                }

                updateAvailable -> Button(
                    onClick = onInstallOrUpdate,
                    modifier = tvPrimaryButton.tvActionFocusScale(fillWidth, "primary-update-button"),
                    contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.update), maxLines = 1)
                }

                else -> Button(
                    onClick = onLaunch,
                    modifier = tvPrimaryButton.tvActionFocusScale(fillWidth, "primary-launch-button"),
                ) { Text(stringResource(R.string.launch)) }
            }
            if (isInstalled && onUninstall != null) {
                MutedButton(
                    onClick = onUninstall,
                    modifier = tvSecondaryButton.tvActionFocusScale(fillWidth, "secondary-uninstall-button"),
                ) {
                    Text(stringResource(R.string.uninstall), maxLines = 1)
                }
                // "App info" now lives as a gear on the hero card itself (top-start, mirroring the
                // favourite heart) — see HeroCard's onManageClick — freeing this row for the primary/
                // uninstall buttons alone, since a long localised label (e.g. French "Mettre à jour")
                // was getting squeezed and truncated when a third button shared the row on phones.
            }
        }
    }
    }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun AppDetail(
    app: App,
    packages: List<Pair<Package, Repo>>,
    customButtons: List<CustomButton>,
    categoryNames: Map<String, String>,
    onCategoryClick: (String) -> Unit,
    installState: InstallState?,
    downloadStatus: DownloadStatus?,
    downloadTargetVersionCode: Long?,
    installedInfo: InstalledInfo?,
    sources: VersionSources,
    // The tracked sources' own downloads, by key: one of them may be the update this page runs.
    externalDownloads: Map<String, DownloadStatus>,
    remoteIcon: File?,
    pushCapabilityConfirmedAbsent: Boolean,
    isFavourite: Boolean,
    onToggleFavourite: () -> Unit,
    playStoreInstallSource: Boolean?,
    onToggleInstallSource: () -> Unit,
    onSelectRepo: (Int) -> Unit,
    onInstallOrUpdate: () -> Unit,
    onInstallVersion: (Package, Repo) -> Unit,
    onLaunch: () -> Unit,
    onUninstall: () -> Unit,
    onCancel: () -> Unit,
    onCustomButtonClick: (url: String) -> Unit,
    // Opens the changelog in the app, for a link that allows it (see linkedChangelog).
    onChangelogClick: (LinkedChangelog) -> Unit,
    description: StyledHtml?,
    descriptionTranslation: DescriptionTranslation,
    supportedLanguages: SupportedLanguages,
    primaryActionFocusRequester: FocusRequester,
    scrollState: ScrollState,
    // The page's header, slid away when the card's link jumps to the version list.
    header: CollapsibleHeader,
    useSplitView: Boolean,
    showIncompatibleVersions: Boolean,
    // The Scaffold's, kept clear of inside the scrolling content (see aroundScroll).
    contentPadding: PaddingValues,
    onIconBitmap: ((source: String, bitmap: () -> Bitmap?) -> Unit)? = null,
) {
    // Not app.packages: that's only the single repo apps.first() picked as "the" app (see the ViewModel's
    // state builder), so when the installed version is offered by a *different* repo than that one (e.g.
    // installed from IzzyOnDroid while F-Droid's own build became the primary app), it wouldn't be found
    // and the button would wrongly offer "Install" even though a version is plainly marked installed
    // further down in the (correctly cross-repo) version list below. Search across every repo instead.
    val installedPackage = remember(packages) { packages.map { it.first }.firstOrNull { it.installed } }
    val installing = isInstalling(installState, downloadTargetVersionCode, installedPackage)
    val versionInstall = rememberVersionInstallState()
    VersionInstallDialogs(
        state = versionInstall,
        installedInfo = installedInfo,
        onInstallVersion = onInstallVersion,
        onUninstall = onUninstall,
    )
    // The newest release this device can actually install (device-aware; see [selectForDevice]).
    // Comparing against the raw suggested code would keep flagging an update on, say, an x86 device,
    // because VLC's suggested code belongs to its (un-installable) arm64 build.
    // Signed with the installed copy's key when any repository publishes one (see automaticBuild).
    val installable = remember(packages, app.metadata.suggestedVersionCode, installedInfo?.signer) {
        packages.automaticBuild(app.metadata.suggestedVersionCode, installedInfo?.signer)
    }
    val installablePackage = installable?.first
    val installableRepo = installable?.second
    val updateTarget = remember(
        packages,
        sources.choice.followed,
        app.metadata.suggestedVersionCode,
        installedInfo?.signer,
    ) {
        packages.updateBuild(sources.choice.followed, app.metadata.suggestedVersionCode, installedInfo?.signer)
    }?.first
    // Compared against installedInfo (the real installed versionCode), not installedPackage: an app
    // installed from a different channel that's ahead of this repo, Google Play shipping a build newer
    // than the repo's own top release, say, has no matching entry in [packages] at all, which used to
    // make this (and isInstalled below) wrongly report "not installed".
    // sources.updater: a copy a tracked external source takes the updates of is not this catalogue
    // entry's to update, and the two number their builds on unrelated terms, so the comparison below
    // says nothing at all about which is newer. That source's own update is offered instead. See the
    // ViewModel's own property for the whole story.
    // catalogueBuildIsOlder is the backstop for a copy nothing here can account for at all, installed
    // from a shop Omnify knows nothing about: it refuses a plain step backwards on the version each
    // publisher wrote, since that is the one number both sides are counting the same thing with.
    val externalUpdate = sources.updater?.takeIf { it.isUpdatePending(installedInfo?.version) }
    val updateAvailable = externalUpdate != null || (
        sources.updater == null && installedInfo != null && updateTarget != null &&
            !catalogueBuildIsOlder(installedInfo.version, updateTarget.manifest.versionName) &&
            installedInfo.versionCode < updateTarget.manifest.versionCode
        )
    // A tracked source's download of this app, when its update is the one this page runs.
    val updater = sources.updater
    val externalViewModel = sources.externalViewModel
    val externalDownload = updater?.let { externalDownloads[it.key] }
    val updatingSource = updatingSourceOf(installedInfo != null, updater, sources.choice.followed, installableRepo)
    val updatingName = sourceNameOf(updatingSource, packages, sources.external + listOfNotNull(updater))
    val sourceCount = remember(packages, sources.external) {
        packages.distinctBy { it.second.id }.size + sources.external.size
    }
    val sourceNote = updateSourceNote(installedInfo != null, sources.choice, updatingName, sourceCount)
    val followState = rememberSourceFollowState()
    SourceFollowDialogs(
        state = followState,
        appName = app.metadata.name,
        installedInfo = installedInfo,
        packages = packages,
        externalViewModel = externalViewModel,
        onFollow = sources.onFollow,
        onInstallVersion = onInstallVersion,
        onUninstall = onUninstall,
    )
    // The source the version card shows, picked there or from the hero card's list.
    val pickedSource = remember { mutableStateOf<FollowedSource?>(null) }
    val listSources = sources.copy(
        updating = updatingSource,
        onFollowTab = followState.followTab(installedInfo, packages, updatingName),
        picked = pickedSource,
    )
    val isTelevision = LocalIsTelevision.current
    val coroutineScope = rememberCoroutineScope()
    val versionsTopPx = versionsJumpTopPx()
    // Where the versions section actually lands once composed (in the scrolling Column's own
    // coordinate space), so the hero card's "see all versions" link can jump straight to it.
    var versionsAnchor by remember { mutableStateOf<LayoutCoordinates?>(null) }
    // TV: "see all versions" only scrolls the page, it never moves focus — so the D-pad selection stays
    // on the (now off-screen) link, and pressing "up" immediately snaps the scroll straight back there
    // instead of stepping up through the version list one row at a time. Landing focus on the LAST
    // visible version row after the jump fixes that: from there "up" walks back through the list
    // normally, exactly as if the user had scrolled there themselves.
    val lastVersionFocusRequester = remember { FocusRequester() }
    // Split view only: the left pane (hero card + links + versions) scrolls on its own, separately from
    // the right pane, so a long version list there doesn't overflow the pane uncontrolled. Its own
    // "see all versions" anchor, parallel to versionsAnchor above.
    val leftPaneScrollState = rememberScrollState()
    var leftPaneVersionsAnchor by remember { mutableStateOf<LayoutCoordinates?>(null) }
    // The hero card's actions change height as an install goes (buttons, a download bar, then "Open"),
    // which moved the whole page while its version list was on screen.
    val scrollAnchor = rememberScrollAnchor(scrollState)
    val leftPaneScrollAnchor = rememberScrollAnchor(leftPaneScrollState)
    // The visible height of whichever column the description sits in, so the description can collapse
    // to fill exactly the space left below it down to the bottom of the screen (see AppDetailBody).
    var viewportPx by remember { mutableStateOf(0) }
    // The installed APK's actual signing certificate (lowercase hex): not the catalogue entry's own
    // claim (just whatever the index says), but the real, on-device signature, so it can be shown,
    // compared, and copied, e.g. against a build the user just compiled themselves. Null when not
    // installed, or on the rare PackageManager read failure. Read off the main thread along with the
    // rest of installedInfo (see InstalledInfo.signer).
    val installedSignerRaw = installedInfo?.signer
    // The certificate(s) the repository index declares for the version we'd actually install/update to,
    // known the moment the catalogue is synced, whether or not the app is installed yet, unlike
    // [installedSignerRaw]. Lets a never-installed app still be checked before installing.
    val expectedSigners = installablePackage?.manifest?.signer
    val jumpToVersions: () -> Unit = {
        coroutineScope.launch {
            if (useSplitView) {
                leftPaneScrollState.scrollToVersions(leftPaneVersionsAnchor, versionsTopPx, header)
            } else {
                scrollState.scrollToVersions(versionsAnchor, versionsTopPx, header)
                if (isTelevision) {
                    repeat(20) {
                        if (runCatching { lastVersionFocusRequester.requestFocus() }.isSuccess) {
                            return@launch
                        }
                        delay(50)
                    }
                }
            }
        }
    }
    val heroSources = remember(packages, sources.external) { sourceTabs(packages, sources.external) }
        .heroSources { source ->
            pickedSource.value = source
            jumpToVersions()
        }
    // The hero card content is identical in both layouts below (nothing moved out of it) — kept as one
    // lambda so the single-column and split-view branches can never drift apart on it.
    val headerCard: @Composable () -> Unit = {
        AppHeaderCard(
            app = app,
            packageName = app.metadata.packageName.name,
            // Translated together with the description, so it switches too.
            summary = descriptionTranslation.summaryOr(app.metadata.summary).nonBlank(),
            installedPackage = installedPackage,
            installablePackage = installablePackage,
            installedInfo = installedInfo,
            // installedInfo (real PackageManager state), not installedPackage: see updateAvailable's own
            // comment above for why the catalogue-relative match under-reports "installed".
            isInstalled = installedInfo != null,
            remoteIcon = remoteIcon,
            isFavorite = isFavourite,
            onToggleFavorite = onToggleFavourite,
            playStoreInstallSource = playStoreInstallSource,
            onToggleInstallSource = onToggleInstallSource,
            updateAvailable = updateAvailable,
            installState = installState,
            downloadStatus = downloadStatus ?: externalDownload,
            downloadTargetVersionCode = downloadTargetVersionCode,
            onInstallOrUpdate = if (externalUpdate != null && externalViewModel != null) {
                { externalViewModel.installOrUpdate(externalUpdate) }
            } else {
                onInstallOrUpdate
            },
            onLaunch = onLaunch,
            onUninstall = onUninstall,
            onCancel = if (downloadStatus == null && externalDownload != null && externalViewModel != null) {
                { if (updater != null) externalViewModel.cancel(updater) }
            } else {
                onCancel
            },
            sourceNote = sourceNote,
            primaryActionFocusRequester = primaryActionFocusRequester,
            sources = heroSources,
            onViewVersionsClick = jumpToVersions.takeIf { packages.isNotEmpty() },
            modifier = Modifier.padding(horizontal = 16.dp),
            onIconBitmap = onIconBitmap,
        )
    }
    // Shared with AppDetailBody's own copy of this lookup: cheap, and lets the left pane below render
    // permissions without threading a second parameter through just for this.
    val suggestedPackage = installablePackage ?: packages.firstOrNull()?.first
    val permissions = remember(suggestedPackage) { suggestedPackage?.manifest?.permissions.orEmpty() }
    if (useSplitView) {
        // Tablet landscape only (see useSplitView): a Play Store-style two-pane layout. The hero card,
        // links, permissions, supported languages and versions sit in the left pane (scrolling on its
        // own if that content runs long), while everything else scrolls independently in the right pane.
        Row(modifier = Modifier.fillMaxSize().padding(contentPadding.aroundScroll())) {
            Column(
                modifier = Modifier
                    .weight(0.4f)
                    .fillMaxHeight()
                    .scrollAnchoring(leftPaneScrollAnchor)
                    .verticalScroll(leftPaneScrollState)
                    .padding(top = 16.dp, bottom = contentPadding.calculateBottomPadding()),
            ) {
                Box(Modifier.keepsScrollPlace(leftPaneScrollAnchor)) { headerCard() }
                if (app.hasLinks()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    LinksSection(app = app, onChangelogClick = onChangelogClick)
                }
                if (permissions.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    PermissionsSection(permissions = permissions)
                }
                if (supportedLanguages.codes.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    SupportedLanguagesSection(languages = supportedLanguages)
                }
                if (installedSignerRaw != null || !expectedSigners.isNullOrEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    CertificateSection(
                        installedSigner = installedSignerRaw,
                        expectedSigners = expectedSigners,
                    )
                }
                if (packages.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(16.dp))
                    SectionSeparator()
                    Spacer(modifier = Modifier.height(16.dp))
                    VersionsSection(
                        packages = packages,
                        sources = listSources,
                        installableRepo = installableRepo,
                        onSelectRepo = onSelectRepo,
                        app = app,
                        onVersionClick = { pkg, repo -> versionInstall.version = pkg to repo },
                        onAnchorPositioned = { leftPaneVersionsAnchor = it },
                        downloadStatus = downloadStatus,
                        installing = installing,
                        downloadTargetVersionCode = downloadTargetVersionCode,
                        onCancel = onCancel,
                        showIncompatibleVersions = showIncompatibleVersions,
                    )
                }
            }
            VerticalDivider()
            Column(
                modifier = Modifier
                    .weight(0.6f)
                    .fillMaxHeight()
                    .onSizeChanged { viewportPx = it.height }
                    .verticalScroll(scrollState)
                    .focusGroup()
                    .padding(top = 16.dp, bottom = contentPadding.calculateBottomPadding() + 24.dp),
            ) {
                AppDetailBody(
                    app = app,
                    scrollAnchor = null,
                    installablePackage = installablePackage,
                    packages = packages,
                    customButtons = customButtons,
                    pushCapabilityConfirmedAbsent = pushCapabilityConfirmedAbsent,
                    onCustomButtonClick = onCustomButtonClick,
                    onChangelogClick = onChangelogClick,
                    description = description,
                    descriptionTranslation = descriptionTranslation,
                    supportedLanguages = supportedLanguages,
                    sources = listSources,
                    installableRepo = installableRepo,
                    onSelectRepo = onSelectRepo,
                    onVersionClick = { pkg, repo -> versionInstall.version = pkg to repo },
                    categoryNames = categoryNames,
                    onCategoryClick = onCategoryClick,
                    onAnchorPositioned = { versionsAnchor = it },
                    viewportPx = viewportPx,
                    showSidebarSections = false,
                    downloadStatus = downloadStatus,
                    installing = installing,
                    downloadTargetVersionCode = downloadTargetVersionCode,
                    onCancel = onCancel,
                    showIncompatibleVersions = showIncompatibleVersions,
                    installedSignerRaw = installedSignerRaw,
                    expectedSigners = expectedSigners,
                )
            }
        }
    } else {
        // Android TV: the hero card (icon, name, stats, action buttons, "see all versions" link) is
        // guaranteed to already fit in the initial viewport, so navigating the D-pad within it should
        // never scroll the page — only leaving it, into the description/README below, should. Compose's
        // own "scroll the newly focused element into view" behaviour doesn't reliably respect that (it
        // can still nudge the scroll position even for an element that's already fully visible). A first
        // attempt corrected the drift after the fact (snapping back to 0 once it happened) but that was
        // visibly janky — the unwanted scroll still rendered a frame or two before the correction landed.
        // This suppresses it before it ever happens instead: a BringIntoViewSpec that's a no-op while
        // focus is still inside the card, and defers to the real (default) one everywhere else, so
        // scrolling the description/README into view still works normally once focus reaches it.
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
                    ): Float = if (heroCardHasFocus && scrollState.value == 0) {
                        // Only suppress while we're already sitting at the very top: that's the one case
                        // where the whole card is guaranteed to already fit. Coming back UP from the
                        // description with the card scrolled out of view still needs the normal
                        // behaviour, or focus moving further up within the card (say, from the "see all
                        // versions" link back toward the icon) would get stuck exactly where it re-entered
                        // instead of continuing to reveal the rest of the card above it.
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
                    .onSizeChanged { viewportPx = it.height }
                    .scrollAnchoring(scrollAnchor)
                    .verticalScroll(scrollState)
                    // A focus group so D-pad navigation stays scoped to the content (the action button itself is
                    // the explicit focus target, see primaryActionFocusRequester).
                    .focusGroup()
                    .padding(contentPadding)
                    // Breathing room so the header section isn't glued under the top bar, and the
                    // last version card isn't glued to the bottom of the screen either.
                    .padding(top = 16.dp, bottom = 24.dp),
            ) {
                Column(
                    modifier = Modifier.keepsScrollPlace(scrollAnchor) then if (isTelevision) {
                        Modifier.focusGroup().onFocusChanged {
                            if (it.hasFocus != heroCardHasFocus) {
                                tvFocusDebugLog {
                                    "heroCardHasFocus: $heroCardHasFocus -> ${it.hasFocus}, " +
                                        "scrollState=${scrollState.value} at ${System.currentTimeMillis()}"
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
                    AppDetailBody(
                        app = app,
                        scrollAnchor = scrollAnchor,
                        installablePackage = installablePackage,
                        packages = packages,
                        customButtons = customButtons,
                        pushCapabilityConfirmedAbsent = pushCapabilityConfirmedAbsent,
                        onCustomButtonClick = onCustomButtonClick,
                        onChangelogClick = onChangelogClick,
                        description = description,
                        descriptionTranslation = descriptionTranslation,
                        supportedLanguages = supportedLanguages,
                        sources = listSources,
                        installableRepo = installableRepo,
                        onSelectRepo = onSelectRepo,
                        onVersionClick = { pkg, repo -> versionInstall.version = pkg to repo },
                        categoryNames = categoryNames,
                        onCategoryClick = onCategoryClick,
                        onAnchorPositioned = { versionsAnchor = it },
                        viewportPx = viewportPx,
                        showSidebarSections = true,
                        downloadStatus = downloadStatus,
                        installing = installing,
                        downloadTargetVersionCode = downloadTargetVersionCode,
                        onCancel = onCancel,
                        showIncompatibleVersions = showIncompatibleVersions,
                        lastVersionFocusRequester = lastVersionFocusRequester,
                        installedSignerRaw = installedSignerRaw,
                        expectedSigners = expectedSigners,
                    )
                }
            }
        }
    }
}

/**
 * Everything on the detail screen after the hero card: the Google-services notice, custom buttons,
 * screenshots, categories, summary/description, what's-new, links, anti-features, permissions,
 * supported languages, certificates, and the version list. Extracted so the single-column and tablet-landscape
 * two-pane layouts in [AppDetail] call the exact same content instead of two copies that could drift
 * apart. Deliberately emits its composables directly with no wrapping Column of its own, so they land
 * as direct children of whichever scrolling Column calls it — keeping the version list's scroll anchor
 * (see [onAnchorPositioned]) correct in both layouts.
 */
@Composable
private fun AppDetailBody(
    app: App,
    // The page's, for the description, which fills the screen below the hero card and so changes
    // height with it; null in the split view's right pane, where it is never collapsed.
    scrollAnchor: ScrollAnchor?,
    installablePackage: Package?,
    packages: List<Pair<Package, Repo>>,
    customButtons: List<CustomButton>,
    pushCapabilityConfirmedAbsent: Boolean,
    onCustomButtonClick: (url: String) -> Unit,
    // Opens the changelog in the app, for a link that allows it (see linkedChangelog).
    onChangelogClick: (LinkedChangelog) -> Unit,
    description: StyledHtml?,
    descriptionTranslation: DescriptionTranslation,
    supportedLanguages: SupportedLanguages,
    sources: VersionSources,
    installableRepo: Repo?,
    onSelectRepo: (Int) -> Unit,
    onVersionClick: (Package, Repo) -> Unit,
    categoryNames: Map<String, String>,
    onCategoryClick: (String) -> Unit,
    onAnchorPositioned: (LayoutCoordinates) -> Unit,
    // The height of the scrolling column this body sits in, so the description can collapse to fill
    // exactly the space left below it down to the bottom of the screen.
    viewportPx: Int,
    // False in split view: the tablet-landscape left pane shows links, permissions, supported languages
    // and versions itself (see AppDetail), so this body must not repeat them.
    showSidebarSections: Boolean,
    // Download/install progress, and which version it applies to — so the version list can show it on
    // the specific row the user tapped instead of only in the hero card. See PackageItem.
    downloadStatus: DownloadStatus?,
    installing: Boolean,
    downloadTargetVersionCode: Long?,
    onCancel: () -> Unit,
    installedSignerRaw: String?,
    expectedSigners: Set<String>?,
    showIncompatibleVersions: Boolean,
    // TV only: focus target for the hero card's "see all versions" link, attached to the last visible
    // version row (see VersionsSection). Null in split view, where the versions list lives in the left
    // pane's own direct VersionsSection call instead of through this body.
    lastVersionFocusRequester: FocusRequester? = null,
) {
    // The description comes first, right after the hero card, before anything else.
    Spacer(modifier = Modifier.height(8.dp))
    if (description != null) {
        SectionHeading(
            title = stringResource(R.string.description),
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
        )
        val handler = LocalUriHandler.current
        // Read off the main thread with the page's data (see AppDetailState.Success.description): only its
        // links are made clickable here, once per description.
        val openUrl: (String) -> Unit = { runCatching { handler.openUri(it) } }
        val linkStyle = accentLinkStyle()
        val linkedDescription = remember(description, linkStyle) { description.withLinks(linkStyle, onUrlClick = openUrl) }
        // Show the translation when one is ready (the toggle lives in the top bar); otherwise the
        // original formatted text.
        val translated = descriptionTranslation as? DescriptionTranslation.Translated
        val translatedDescription = remember(translated, linkStyle) {
            translated?.description?.takeIf { it.isNotBlank() }
                ?.let { Html(it).toAnnotatedString(linkStyle = linkStyle, onUrlClick = openUrl) }
        }
        val shownDescription = translatedDescription ?: linkedDescription
        // How much room is left below the description down to the bottom of the visible screen, so it
        // can collapse to fill exactly that instead of an arbitrary fixed line count.
        var descriptionTopY by remember { mutableStateOf(0) }
        // Collapsed with a real "Show more" button for long descriptions, instead of always rendering
        // the whole thing (some descriptions run for dozens of lines).
        ExpandableText(
            text = shownDescription,
            style = MaterialTheme.typography.bodyMedium,
            availableHeightPx = if (viewportPx > 0 && descriptionTopY > 0) {
                (viewportPx - descriptionTopY).coerceAtLeast(0)
            } else {
                null
            },
            // Split view: the right pane is dedicated space for this body content, so the description
            // is never worth collapsing there (showSidebarSections is false only in that pane).
            alwaysExpanded = !showSidebarSections,
            // TV: a D-pad focus stop so the remote can land on the description and scroll it into
            // view instead of jumping over it to the buttons below. No-op on touch.
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .onGloballyPositioned { descriptionTopY = it.positionInParent().y.toInt() }
                .keepsScrollPlace(scrollAnchor)
                .tvReadable(debugLabel = "description"),
        )
    }

    // The description fills the screen down to its bottom (see ExpandableText's availableHeightPx):
    // everything after it comes over the next frames, a few sections at a time.
    val belowTheFold = rememberBelowTheFoldStage(stages = 3)
    if (belowTheFold < 1) return

    // Detect exactly which Google Play services capabilities this build depends on (push, maps,
    // billing, ...) from its manifest, so we can say precisely what may not work on a de-Googled
    // device and whether microG covers it. Package-name aware, so a services *provider* like microG
    // (com.google.android.gms) never warns about needing itself.
    val gmsPackage = installablePackage ?: packages.firstOrNull()?.first
    val gmsDependencies = remember(gmsPackage, app.metadata.packageName.name, pushCapabilityConfirmedAbsent) {
        if (gmsPackage == null) {
            emptyList()
        } else {
            val detected = detectGoogleServicesDependencies(
                packageName = app.metadata.packageName.name,
                permissionNames = gmsPackage.manifest.permissions.mapTo(HashSet()) { it.name },
                featureNames = gmsPackage.features.toHashSet(),
            )
            // The index only sees the declared permission, not whether a live component still uses it
            // (see AppDetailViewModel.pushCapabilityConfirmedAbsent's own doc comment) — once that's been
            // actively confirmed absent from the real manifest, drop the row instead of warning about a
            // capability this build genuinely no longer has.
            if (pushCapabilityConfirmedAbsent) {
                detected.filterNot { it.labelRes == R.string.gms_cap_push }
            } else {
                detected
            }
        }
    }
    if (gmsDependencies.isNotEmpty()) {
        Spacer(modifier = Modifier.height(8.dp))
        GoogleServicesCard(
            dependencies = gmsDependencies,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }

    if (customButtons.isNotEmpty()) {
        Spacer(modifier = Modifier.height(12.dp))
        CustomButtonsRow(
            buttons = customButtons,
            packageName = app.metadata.packageName.name,
            appName = app.metadata.name,
            authorName = app.author?.name,
            onButtonClick = onCustomButtonClick,
        )
    }

    val screenshots: List<FilePath> = remember(app.screenshots) {
        buildList {
            app.screenshots?.phone?.let { addAll(it) }
            app.screenshots?.sevenInch?.let { addAll(it) }
            app.screenshots?.tenInch?.let { addAll(it) }
            app.screenshots?.tv?.let { addAll(it) }
            app.screenshots?.wear?.let { addAll(it) }
        }
    }
    if (screenshots.isNotEmpty()) {
        Spacer(modifier = Modifier.height(16.dp))
        ScreenshotsRow(screenshots = screenshots)
    }

    if (app.categories.isNotEmpty()) {
        Spacer(modifier = Modifier.height(8.dp))
        CategoriesRow(categories = app.categories, names = categoryNames, onCategoryClick = onCategoryClick)
    }

    val suggestedPackage = installablePackage ?: packages.firstOrNull()?.first

    suggestedPackage?.whatsNew?.takeIf { it.isNotBlank() }?.let { whatsNew ->
        Spacer(modifier = Modifier.height(16.dp))
        val translatedWhatsNew = (descriptionTranslation as? DescriptionTranslation.Translated)
            ?.whatsNew?.takeIf { it.isNotBlank() }
        WhatsNewSection(whatsNew = translatedWhatsNew ?: whatsNew)
    }

    if (belowTheFold < 2) return

    if (showSidebarSections && app.hasLinks()) {
        Spacer(modifier = Modifier.height(8.dp))
        LinksSection(app = app, onChangelogClick = onChangelogClick)
    }

    val antiFeatures = suggestedPackage?.antiFeatures.orEmpty()
    if (antiFeatures.isNotEmpty()) {
        Spacer(modifier = Modifier.height(8.dp))
        AntiFeaturesSection(antiFeatures = antiFeatures)
    }

    val permissions = suggestedPackage?.manifest?.permissions.orEmpty()
    if (showSidebarSections && permissions.isNotEmpty()) {
        Spacer(modifier = Modifier.height(8.dp))
        PermissionsSection(permissions = permissions)
    }

    if (showSidebarSections && supportedLanguages.codes.isNotEmpty()) {
        Spacer(modifier = Modifier.height(8.dp))
        SupportedLanguagesSection(languages = supportedLanguages)
    }

    if (showSidebarSections && (installedSignerRaw != null || !expectedSigners.isNullOrEmpty())) {
        Spacer(modifier = Modifier.height(8.dp))
        CertificateSection(
            installedSigner = installedSignerRaw,
            expectedSigners = expectedSigners,
        )
    }

    // The heaviest section, at the very end of the page: not while the page is still fading in.
    if (belowTheFold < 3 || !rememberScreenAppeared()) return

    if (showSidebarSections) {
        Spacer(modifier = Modifier.height(16.dp))

        VersionsSection(
            packages = packages,
            sources = sources,
            installableRepo = installableRepo,
            onSelectRepo = onSelectRepo,
            app = app,
            onVersionClick = onVersionClick,
            onAnchorPositioned = onAnchorPositioned,
            downloadStatus = downloadStatus,
            installing = installing,
            downloadTargetVersionCode = downloadTargetVersionCode,
            onCancel = onCancel,
            showIncompatibleVersions = showIncompatibleVersions,
            lastVersionFocusRequester = lastVersionFocusRequester,
        )
    }
}

/**
 * Whether the version list should show progress on a row at all (combined with the download target to
 * know which one). Mirrors PrimaryActions' own installing check, including its Installed-but-not-yet-
 * confirmed extension: see that function's own doc comment.
 */
internal fun isInstalling(
    installState: InstallState?,
    downloadTargetVersionCode: Long?,
    installedPackage: Package?,
): Boolean = installState == InstallState.Pending ||
    installState == InstallState.Installing ||
    (
        installState == InstallState.Installed &&
            downloadTargetVersionCode != null &&
            installedPackage?.manifest?.versionCode != downloadTargetVersionCode
        )

/**
 * A catalogue version the user tapped in a list, awaiting confirmation to install ([version]), and a
 * downgrade the user confirmed ([pendingDowngrade]): kept while the current app uninstalls, then
 * installed automatically once it's gone, so they don't have to tap the version again after the
 * uninstall.
 */
@Stable
internal class VersionInstallState {
    var version by mutableStateOf<Pair<Package, Repo>?>(null)
    var pendingDowngrade by mutableStateOf<Pair<Package, Repo>?>(null)
}

@Composable
internal fun rememberVersionInstallState(): VersionInstallState = remember { VersionInstallState() }

/** [state]'s confirmation, and the install after an uninstall it asked for. */
@Composable
internal fun VersionInstallDialogs(
    state: VersionInstallState,
    installedInfo: InstalledInfo?,
    onInstallVersion: (Package, Repo) -> Unit,
    onUninstall: () -> Unit,
) {
    LaunchedEffect(installedInfo, state.pendingDowngrade) {
        val pending = state.pendingDowngrade ?: return@LaunchedEffect
        // installedInfo is re-read on every install/uninstall; null means the app is now gone.
        if (installedInfo == null) {
            onInstallVersion(pending.first, pending.second)
            state.pendingDowngrade = null
        }
    }
    state.version?.let { (pkg, repo) ->
        InstallVersionDialog(
            versionName = pkg.manifest.versionName,
            // A downgrade (older than what's installed) can't be applied in place: Android blocks it,
            // so the app must be uninstalled first. Compared against installedInfo (the real installed
            // versionCode), not an installed catalogue package, so this still warns correctly when the
            // installed build isn't one this catalogue entry's own version history lists (installed from
            // a different channel that's ahead of the tracked repo, say).
            isDowngrade = installedInfo != null &&
                pkg.manifest.versionCode < installedInfo.versionCode,
            onInstall = {
                onInstallVersion(pkg, repo)
                state.version = null
            },
            onUninstall = {
                // Remember what to install, uninstall the current version, and the effect above installs
                // it once the app is gone.
                state.pendingDowngrade = pkg to repo
                onUninstall()
                state.version = null
            },
            onDismiss = { state.version = null },
        )
    }
}

/**
 * Everything besides its repositories the version list shows an app's sources with: the tracked
 * external sources of the same package ([external], read through [externalViewModel]), the source the
 * user follows ([choice]) and the tracked source taking the updates ([updater]). [updating] and
 * [onFollowTab] are the page's own reading of those against what is installed: the tab with the star,
 * and following another tab, null while the app isn't installed. [prereleases] is what the app's betas
 * do in the catalogue, offered on its repositories' tabs.
 */
internal data class VersionSources(
    val external: List<ExternalApp>,
    val externalViewModel: ExternalAppsViewModel?,
    val choice: UpdateSourceChoice,
    val updater: ExternalApp?,
    val onFollow: (FollowedSource) -> Unit,
    val updating: FollowedSource? = null,
    val onFollowTab: ((SourceTab) -> Unit)? = null,
    val prereleases: CataloguePrereleaseChoice? = null,
    // The source the card shows, when the page picks it too (the hero card's other sources).
    val picked: MutableState<FollowedSource?>? = null,
)

/** A catalogue app's pre-release choice ([mode]), changed through [onModeChange]. */
internal data class CataloguePrereleaseChoice(
    val mode: PrereleaseMode,
    val onModeChange: (PrereleaseMode) -> Unit,
)

/** The app's pre-release choice, offered only while it publishes betas and stable releases both. */
internal fun AppDetailState.Success.prereleaseChoice(
    onModeChange: (PrereleaseMode) -> Unit,
): CataloguePrereleaseChoice? = if (hasPrereleaseChoice) CataloguePrereleaseChoice(prereleases, onModeChange) else null

/**
 * The version list, as one card ([VersionsCard]), wrapped in a single [onGloballyPositioned] anchor for
 * the hero card's "see all versions" link.
 *
 * When more than one source offers the app, the card's header picks among them ([SourcePicker]): each
 * repository offering it, and each tracked external source of the same package, whose releases it lists
 * the way that source's own page does. Under it, which one the updates come from ([SourceStatusRow]).
 * Switching keeps the header in place: the white piece goes to the source picked while the list leaves
 * toward the side it came from and the new one arrives from the other, so moving to another source
 * reads as turning a page of the same list rather than opening another screen.
 */
@Composable
private fun VersionsSection(
    packages: List<Pair<Package, Repo>>,
    sources: VersionSources,
    installableRepo: Repo?,
    onSelectRepo: (Int) -> Unit,
    app: App,
    onVersionClick: (Package, Repo) -> Unit,
    onAnchorPositioned: (LayoutCoordinates) -> Unit,
    downloadStatus: DownloadStatus?,
    installing: Boolean,
    downloadTargetVersionCode: Long?,
    onCancel: () -> Unit,
    showIncompatibleVersions: Boolean,
    lastVersionFocusRequester: FocusRequester? = null,
    // The source it opens on, when it is not the catalogue page's: a tracked source's own page opens on
    // that source.
    openOn: FollowedSource? = null,
    // Beside the title, on [openOn]'s tab: a tracked source's own page offers its pre-release choice there.
    titleAction: (@Composable () -> Unit)? = null,
) {
    val tabs = remember(packages, sources.external) { sourceTabs(packages, sources.external) }
    // Opens on [openOn], else the source the updates come from, else the repo that provides the
    // device-suggested version. A source the user picks stays picked for as long as it is there.
    val ownPick = remember { mutableStateOf<FollowedSource?>(null) }
    var pickedSource by (sources.picked ?: ownPick)
    val selectedSource = pickedSource?.takeIf { picked -> tabs.any { it.source == picked } }
        ?: openOn?.takeIf { open -> tabs.any { it.source == open } }
        ?: sources.updating?.takeIf { updating -> tabs.any { it.source == updating } }
        ?: installableRepo?.let { FollowedSource.Repository(it.id) }
        ?: tabs.firstOrNull()?.source
    // The Install button follows the repository on screen, unless one is followed for updates.
    LaunchedEffect(selectedSource) {
        (selectedSource as? FollowedSource.Repository)?.let { onSelectRepo(it.repoId) }
    }
    // The card keeps the height it shows when another source is picked, the room left below it rather
    // than in it. A shorter list in its place pulled the end of the page up, and the page with it under
    // the reader, header and all, at the very moment the header is meant to stay put.
    var cardHeightPx by remember { mutableIntStateOf(0) }
    var heldHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val onFollowTab = sources.onFollowTab
    val sourcesShown = tabs.size > 1
    val shownTab = tabs.firstOrNull { it.source == selectedSource }
    val shownExternal = shownTab?.external
    val externalViewModel = sources.externalViewModel
    // The section's rather than each list's: another source picked shows its list whole, as it slides in.
    val stagedRows = rememberStagedRows()
    val prereleaseChoices = externalViewModel?.prereleaseChoices?.collectAsStateWithLifecycle()?.value.orEmpty()
    Box(
        modifier = Modifier
            .onGloballyPositioned { coordinates ->
                onAnchorPositioned(coordinates)
                // The room held only ever reaches the bottom of the screen, and shrinks as the reader
                // scrolls back up: kept whole, a long list's room left a screenful of nothing to scroll
                // through below a short one.
                if (heldHeightPx > cardHeightPx) {
                    val toScreenBottom = coordinates.boundsInWindow().bottom - coordinates.positionInWindow().y
                    heldHeightPx = minOf(heldHeightPx, toScreenBottom.roundToInt()).coerceAtLeast(0)
                }
            }
            .heightIn(min = with(density) { heldHeightPx.toDp() }),
    ) {
        VersionsCard(
            modifier = Modifier.onSizeChanged { cardHeightPx = it.height },
            // The pre-release choice of the source on screen: the app's own on a repository's tab.
            titleAction = when (selectedSource) {
                is FollowedSource.Repository -> sources.prereleases?.let { choice ->
                    { PrereleaseInCard(mode = choice.mode, onModeChange = choice.onModeChange) }
                }
                else -> titleAction.takeIf { selectedSource == openOn }
                    ?: if (shownExternal != null && externalViewModel != null &&
                        offersPrereleaseChoice(shownExternal.prereleases, prereleaseChoices[shownExternal.key] == true)
                    ) {
                        {
                            PrereleaseInCard(
                                mode = shownExternal.prereleases,
                                onModeChange = { externalViewModel.setPrereleaseMode(shownExternal, it) },
                            )
                        }
                    } else {
                        null
                    }
            },
            tabs = if (sourcesShown) {
                {
                    SourcePicker(
                        tabs = tabs,
                        selected = selectedSource,
                        updating = sources.updating,
                        onSelect = { picked ->
                            heldHeightPx = maxOf(heldHeightPx, cardHeightPx)
                            pickedSource = picked.source
                        },
                    )
                }
            } else {
                null
            },
            header = if (sourcesShown && shownTab != null) {
                {
                    SourceStatusRow(
                        updating = shownTab.source == sources.updating,
                        pinned = sources.choice.followed != null,
                        updatingName = tabs.firstOrNull { it.source == sources.updating }?.name,
                        onFollow = onFollowTab?.let { follow -> { follow(shownTab) } },
                    )
                }
            } else {
                null
            },
        ) {
            SourcePanels(tabs = tabs, selected = selectedSource) { tab ->
                val external = tab.external
                if (external != null) {
                    sources.externalViewModel?.let { ExternalSourceReleases(app = external, viewModel = it) }
                } else {
                    RepositoryVersions(
                        packages = packages,
                        repoId = (tab.source as? FollowedSource.Repository)?.repoId,
                        app = app,
                        onVersionClick = onVersionClick,
                        downloadStatus = downloadStatus,
                        installing = installing,
                        downloadTargetVersionCode = downloadTargetVersionCode,
                        onCancel = onCancel,
                        showIncompatibleVersions = showIncompatibleVersions,
                        stagedRows = stagedRows,
                        lastVersionFocusRequester = lastVersionFocusRequester,
                    )
                }
            }
        }
    }
}

/** One of a version row's chips ("suggested", "installed"...), [text] on [container]. */
@Composable
private fun VersionRowChip(text: String, container: Color, content: Color) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = content,
        modifier = Modifier
            .background(container, shape = CircleShape)
            .padding(horizontal = 8.dp, vertical = 6.dp),
    )
}

/**
 * Each source's version list ([panel]), the one [selected] shown. A list once built stays built, and the
 * others are built once the page has settled, so switching sources only moves and fades lists already
 * there: building one at the moment it was picked made the first switch to each source stutter (25 ms
 * frames on the emulator against 16 once built, 53 ms for a tracked source's releases).
 *
 * Switching, the list leaving fades out toward the side it came from before the new one arrives from the
 * other, so the two never sit on each other, and the card's height follows the new list.
 */
@Composable
private fun SourcePanels(
    tabs: List<SourceTab>,
    selected: FollowedSource?,
    panel: @Composable (SourceTab) -> Unit,
) {
    var built by remember { mutableStateOf(setOfNotNull(selected)) }
    LaunchedEffect(selected) { selected?.let { built = built + it } }
    LaunchedEffect(tabs) {
        delay(SOURCE_WARM_UP_DELAY_MS)
        built = built + tabs.map { it.source }
    }
    // The list leaving while another arrives, and how far along that is.
    var leaving by remember { mutableStateOf<FollowedSource?>(null) }
    var shown by remember { mutableStateOf(selected) }
    val progress = remember { Animatable(1f) }
    LaunchedEffect(selected) {
        if (selected == shown) return@LaunchedEffect
        leaving = shown
        shown = selected
        progress.snapTo(0f)
        progress.animateTo(1f, tween(SOURCE_SWITCH_MS, easing = LinearEasing))
        leaving = null
    }
    val forward = tabs.indexOfFirst { it.source == shown } >= tabs.indexOfFirst { it.source == leaving }
    Layout(
        content = {
            tabs.forEach { tab ->
                if (tab.source in built) {
                    key(tab.source) {
                        Column(
                            modifier = Modifier
                                .layoutId(tab.source)
                                .graphicsLayer {
                                    sourcePanelMotion(
                                        arriving = tab.source == shown,
                                        progress = progress.value,
                                        forward = forward,
                                    )
                                },
                        ) {
                            panel(tab)
                        }
                    }
                }
            }
        },
        modifier = Modifier
            .clipToBounds()
            .animateContentSize(tween(SOURCE_SWITCH_MS, easing = EmphasizedDecelerate)),
    ) { measurables, constraints ->
        val childConstraints = constraints.copy(minHeight = 0)
        val shownPlaceable = measurables.firstOrNull { it.layoutId == shown }?.measure(childConstraints)
        val leavingPlaceable = measurables.firstOrNull { it.layoutId == leaving }?.measure(childConstraints)
        layout(constraints.maxWidth, shownPlaceable?.height ?: 0) {
            // Placed last, the list arriving is the one a touch reaches. A list that is neither is left
            // out of the layout: built, but not drawn or touchable.
            leavingPlaceable?.placeRelative(0, 0)
            shownPlaceable?.placeRelative(0, 0)
        }
    }
}

/**
 * A source list's place in a switch: [arriving] in from the side it moves toward once the one leaving is
 * gone, or leaving toward the other side, [progress] along the whole switch.
 */
private fun GraphicsLayerScope.sourcePanelMotion(arriving: Boolean, progress: Float, forward: Boolean) {
    val shift = size.width / 10f
    val leaveShare = SOURCE_LEAVE_MS.toFloat() / SOURCE_SWITCH_MS
    if (arriving) {
        val fade = ((progress - leaveShare) / (1f - leaveShare)).coerceIn(0f, 1f)
        alpha = EmphasizedDecelerate.transform(fade)
        translationX = (if (forward) shift else -shift) * (1f - EmphasizedDecelerate.transform(progress))
    } else {
        val out = EmphasizedAccelerate.transform((progress / leaveShare).coerceIn(0f, 1f))
        alpha = 1f - out
        translationX = (if (forward) -shift else shift) * out
    }
}

/** How long after the page opens the other sources' lists are built, out of the way of its opening. */
private const val SOURCE_WARM_UP_DELAY_MS = 600L

/**
 * An app's version list with a tab per source offering it, for a page that is not the app's catalogue
 * page: a tracked source's own page, opened on that source ([openOn]). [catalogue] reads the catalogue's
 * side of the same app (see [catalogueViewModel]) and installs its versions, [external] runs the tracked
 * sources'. [fallback] stands in until the catalogue's side is read.
 */
@Composable
internal fun AppSourcesVersions(
    catalogue: AppDetailViewModel,
    external: ExternalAppsViewModel,
    openOn: FollowedSource,
    // The source the card shows, shared with the page's hero card.
    picked: MutableState<FollowedSource?>,
    onAnchorPositioned: (LayoutCoordinates) -> Unit,
    titleAction: (@Composable () -> Unit)?,
    fallback: @Composable () -> Unit,
) {
    val state by catalogue.state.collectAsStateWithLifecycle()
    val success = state as? AppDetailState.Success
    if (success == null) {
        fallback()
        return
    }
    val packages = success.packages
    val app = success.app
    val installedInfo by catalogue.installedInfo.collectAsStateWithLifecycle()
    val installState by catalogue.installState.collectAsStateWithLifecycle()
    val downloadStatus by catalogue.downloadStatus.collectAsStateWithLifecycle()
    val downloadTargetVersionCode by catalogue.downloadTargetVersionCode.collectAsStateWithLifecycle()
    val showIncompatibleVersions by catalogue.showIncompatibleVersions.collectAsStateWithLifecycle()
    val externalSources by catalogue.externalSources.collectAsStateWithLifecycle()
    val updateSource by catalogue.updateSource.collectAsStateWithLifecycle()
    val updater by catalogue.externalUpdater.collectAsStateWithLifecycle()
    CatalogueInstallConflictDialog(catalogue, app.metadata.name)
    val installableRepo = remember(packages, app.metadata.suggestedVersionCode, installedInfo?.signer) {
        packages.automaticBuild(app.metadata.suggestedVersionCode, installedInfo?.signer)?.second
    }
    val installedPackage = remember(packages) { packages.map { it.first }.firstOrNull { it.installed } }
    val versionInstall = rememberVersionInstallState()
    VersionInstallDialogs(
        state = versionInstall,
        installedInfo = installedInfo,
        onInstallVersion = catalogue::installVersion,
        onUninstall = catalogue::uninstall,
    )
    val updatingSource = updatingSourceOf(installedInfo != null, updater, updateSource.followed, installableRepo)
    val updatingName = sourceNameOf(updatingSource, packages, externalSources + listOfNotNull(updater))
    val followState = rememberSourceFollowState()
    SourceFollowDialogs(
        state = followState,
        appName = app.metadata.name,
        installedInfo = installedInfo,
        packages = packages,
        externalViewModel = external,
        onFollow = catalogue::follow,
        onInstallVersion = catalogue::installVersion,
        onUninstall = catalogue::uninstall,
    )
    VersionsSection(
        packages = packages,
        sources = VersionSources(
            external = externalSources,
            externalViewModel = external,
            choice = updateSource,
            updater = updater,
            onFollow = catalogue::follow,
            updating = updatingSource,
            onFollowTab = followState.followTab(installedInfo, packages, updatingName),
            prereleases = success.prereleaseChoice(catalogue::setPrereleases),
            picked = picked,
        ),
        installableRepo = installableRepo,
        onSelectRepo = catalogue::setPreferredRepo,
        app = app,
        onVersionClick = { pkg, repo -> versionInstall.version = pkg to repo },
        onAnchorPositioned = onAnchorPositioned,
        downloadStatus = downloadStatus,
        installing = isInstalling(installState, downloadTargetVersionCode, installedPackage),
        downloadTargetVersionCode = downloadTargetVersionCode,
        onCancel = catalogue::cancel,
        showIncompatibleVersions = showIncompatibleVersions,
        openOn = openOn,
        titleAction = titleAction,
    )
}

/** Every source offering the app [catalogue] reads, as its version card lists them. */
@Composable
internal fun catalogueSourceTabs(catalogue: AppDetailViewModel): List<SourceTab> {
    val state by catalogue.state.collectAsStateWithLifecycle()
    val externalSources by catalogue.externalSources.collectAsStateWithLifecycle()
    val packages = (state as? AppDetailState.Success)?.packages ?: return emptyList()
    return remember(packages, externalSources) { sourceTabs(packages, externalSources) }
}

/** [this] as the hero card lists them, a tap on one handing its source to [onPick]: none for a single
 *  source, which has nothing to choose between. */
@Composable
internal fun List<SourceTab>.heroSources(onPick: (FollowedSource) -> Unit): List<HeroSource> {
    val currentOnPick by rememberUpdatedState(onPick)
    return remember(this) {
        takeIf { it.size > 1 }.orEmpty().map { tab ->
            HeroSource(name = tab.name, version = tab.version) { currentOnPick(tab.source) }
        }
    }
}

/** [catalogue]'s install conflict, for a page installing its versions that is not its own. */
@Composable
internal fun CatalogueInstallConflictDialog(catalogue: AppDetailViewModel, appName: String) {
    val signatureConflict by catalogue.signatureConflict.collectAsStateWithLifecycle()
    signatureConflict?.let { conflict ->
        InstallConflictDialog(
            conflict = conflict,
            appName = appName,
            onUninstall = catalogue::confirmSignatureConflictUninstall,
            onDismiss = catalogue::dismissSignatureConflict,
        )
    }
}

/**
 * The line saying where the app's updates come from, read from its catalogue side ([catalogue]), for a
 * page that is not its catalogue page. Null when only one source offers it, or it isn't installed.
 */
@Composable
internal fun catalogueSourceNote(catalogue: AppDetailViewModel): String? {
    val state by catalogue.state.collectAsStateWithLifecycle()
    val installedInfo by catalogue.installedInfo.collectAsStateWithLifecycle()
    val externalSources by catalogue.externalSources.collectAsStateWithLifecycle()
    val updateSource by catalogue.updateSource.collectAsStateWithLifecycle()
    val updater by catalogue.externalUpdater.collectAsStateWithLifecycle()
    val success = state as? AppDetailState.Success ?: return null
    val installableRepo = remember(success, installedInfo?.signer) {
        success.packages.automaticBuild(success.app.metadata.suggestedVersionCode, installedInfo?.signer)?.second
    }
    val updatingSource = updatingSourceOf(installedInfo != null, updater, updateSource.followed, installableRepo)
    val sourceCount = success.packages.distinctBy { it.second.id }.size + externalSources.size
    return updateSourceNote(
        installed = installedInfo != null,
        choice = updateSource,
        updatingName = sourceNameOf(updatingSource, success.packages, externalSources + listOfNotNull(updater)),
        sourceCount = sourceCount,
    )
}

/** How long a source's version list takes to leave before another one comes in. */
private const val SOURCE_LEAVE_MS = 90

/** The versions [repoId] offers, newest first, collapsed to the newest few until "show more". */
@Composable
private fun RepositoryVersions(
    packages: List<Pair<Package, Repo>>,
    repoId: Int?,
    app: App,
    onVersionClick: (Package, Repo) -> Unit,
    downloadStatus: DownloadStatus?,
    installing: Boolean,
    downloadTargetVersionCode: Long?,
    onCancel: () -> Unit,
    showIncompatibleVersions: Boolean,
    stagedRows: StagedRows,
    lastVersionFocusRequester: FocusRequester?,
) {
    // Versions offered by the selected repo. Multi-ABI apps (Brave, VLC, …) ship one APK per
    // architecture under the SAME versionName but DIFFERENT version codes, so the raw list showed
    // the same "version" several times, including builds this device can't even install. Collapse
    // to one row per versionName, keeping the build the device can actually install (primary ABI
    // first); versions with no compatible build are dropped. This screen is a single (non-lazy)
    // scroll column, so every row composes eagerly; cap to the newest releases (sorted below).
    val shownPackages = remember(packages, repoId, showIncompatibleVersions) {
        packages
            .filter { it.second.id == repoId }
            .groupBy { it.first.manifest.versionName }
            .values
            .mapNotNull { variants ->
                variants.selectForDevice(Long.MAX_VALUE)
                // With the setting on, a version whose every build needs a newer Android or another
                // architecture is still listed, marked as such, instead of silently missing. That is
                // all the setting ever meant, and until now it meant nothing at all: it is for
                // seeing what a repository really publishes, not for installing it.
                    ?: variants.takeIf { showIncompatibleVersions }
                        ?.maxByOrNull { it.first.manifest.versionCode }
            }
            .sortedByDescending { it.first.manifest.versionCode }
    }
    // The release the Install button would pull from the selected repo gets the "suggested" badge,
    // so the badge always matches what tapping Install actually does for this repo.
    val suggestedVersion = remember(shownPackages, app.metadata.suggestedVersionCode) {
        shownPackages.selectForDevice(app.metadata.suggestedVersionCode)?.first?.manifest?.versionCode
    }
    // Collapsed to the newest few by default: an app with a long version history shouldn't make the
    // whole page an endless scroll. Collapses back on switching repo tabs, since that's a new list.
    var versionsExpanded by remember(repoId) { mutableStateOf(false) }
    val visibleCount = if (versionsExpanded) MAX_VERSIONS_SHOWN else VERSIONS_COLLAPSED_COUNT
    // A pre-release choice changing which versions are listed, and which one is suggested, fades the new
    // list in rather than swapping it in one frame. Only then: a version becoming the installed one
    // updates its row in place, where fading in a whole new list dropped the page by the height the old
    // one's chip took once it was gone.
    AnimatedContent(
        targetState = shownPackages to suggestedVersion,
        transitionSpec = {
            fadeIn(tween(durationMillis = VERSION_LIST_SWAP_MS)) togetherWith
                fadeOut(tween(durationMillis = VERSION_LIST_SWAP_MS)) using SizeTransform(clip = false)
        },
        contentKey = { (rows, suggested) -> rows.map { (pkg, _) -> pkg.manifest.versionCode } to suggested },
        label = "versionsSwap",
    ) { (rows, suggested) ->
        Column {
            // Where "see all versions" (see the hero card link) lands focus, so D-pad "up" from there walks
            // back up through the list normally instead of jumping straight back to that now off-screen link.
            val lastVisibleIndex = minOf(visibleCount, rows.size) - 1
            rows.take(stagedRows.of(lastVisibleIndex + 1)).forEachIndexed { index, (pkg, repo) ->
                val isSuggested = suggested != null && pkg.manifest.versionCode == suggested
                val isThisRowDownloading = downloadTargetVersionCode == pkg.manifest.versionCode &&
                    (downloadStatus != null || installing)
                VersionsCardDivider()
                PackageItem(
                    item = pkg,
                    repo = repo,
                    onClick = { onVersionClick(pkg, repo) },
                    onLongClick = {},
                    inList = true,
                    modifier = Modifier
                        .then(
                            if (index == lastVisibleIndex && lastVersionFocusRequester != null) {
                                Modifier.focusRequester(lastVersionFocusRequester)
                            } else {
                                Modifier
                            },
                        )
                        .tvBringIntoViewOnFocus()
                        .onFocusChanged {
                            if (it.isFocused) {
                                tvFocusDebugLog {
                                    "FOCUS -> version-row[$index] (${pkg.manifest.versionName}) at " +
                                        "${System.currentTimeMillis()}"
                                }
                            }
                        },
                    highlighted = isSuggested,
                    downloadStatus = if (isThisRowDownloading) downloadStatus else null,
                    installing = isThisRowDownloading && downloadStatus == null,
                    onCancel = if (isThisRowDownloading) onCancel else null,
                    // Several chips can apply at once (the installed version is also the suggested one), so
                    // they show side by side instead of one excluding the other.
                    label = if (isSuggested || pkg.installed || pkg.isPrerelease || !pkg.isInstallableOnDevice()) {
                        {
                            if (isSuggested) {
                                VersionRowChip(
                                    text = stringResource(R.string.suggested),
                                    container = MaterialTheme.colorScheme.tertiaryContainer,
                                    content = MaterialTheme.colorScheme.onTertiaryContainer,
                                )
                            }
                            if (pkg.installed) {
                                VersionRowChip(
                                    text = stringResource(R.string.installed),
                                    container = MaterialTheme.colorScheme.secondaryContainer,
                                    content = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                            // A beta of its repository, listed because the app's pre-release choice shows them.
                            if (pkg.isPrerelease) {
                                VersionRowChip(
                                    text = stringResource(R.string.external_prerelease_label),
                                    container = MaterialTheme.colorScheme.errorContainer,
                                    content = MaterialTheme.colorScheme.onErrorContainer,
                                )
                            }
                            // Only ever reachable with the setting on, since such a row is otherwise absent.
                            // Saying so matters: tapping it would hand Android a build it will refuse.
                            if (!pkg.isInstallableOnDevice()) {
                                VersionRowChip(
                                    text = stringResource(R.string.incompatible_version),
                                    container = MaterialTheme.colorScheme.errorContainer,
                                    content = MaterialTheme.colorScheme.onErrorContainer,
                                )
                            }
                        }
                    } else {
                        null
                    },
                )
            }
            if (rows.size > VERSIONS_COLLAPSED_COUNT) {
                VersionsCardDivider()
                ShowMoreRow(
                    hiddenCount = minOf(rows.size, MAX_VERSIONS_SHOWN) - VERSIONS_COLLAPSED_COUNT,
                    expanded = versionsExpanded,
                    onToggle = {
                        if (versionsExpanded) stagedRows.foldTo(VERSIONS_COLLAPSED_COUNT)
                        versionsExpanded = !versionsExpanded
                    },
                )
            }
        }
    }
}

/** "Description" in the accent colour, then a line across: says the text below is the description,
 *  set apart from the hero card above it. */
/**
 * The app's data resolved into the shared [HeroCard] shell: icon, name, author, a favourite toggle, a
 * version/size/source-code stats row, and the primary install/update/launch action — the F-Droid
 * catalogue's flavour of the same card the external-source detail screen uses, so the two read as the
 * same app page rather than two different designs.
 */
@Composable
private fun AppHeaderCard(
    app: App?,
    packageName: String,
    summary: String?,
    installedPackage: Package?,
    installablePackage: Package?,
    installedInfo: InstalledInfo?,
    isInstalled: Boolean,
    remoteIcon: File?,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    playStoreInstallSource: Boolean?,
    onToggleInstallSource: () -> Unit,
    updateAvailable: Boolean,
    installState: InstallState?,
    downloadStatus: DownloadStatus?,
    downloadTargetVersionCode: Long?,
    onInstallOrUpdate: () -> Unit,
    onLaunch: () -> Unit,
    onUninstall: () -> Unit,
    onCancel: () -> Unit,
    // Where the app's updates come from, when more than one source offers it.
    sourceNote: String?,
    primaryActionFocusRequester: FocusRequester,
    // The sources offering the app, listed at the card's bottom when there are several.
    sources: List<HeroSource>,
    onViewVersionsClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    onIconBitmap: ((source: String, bitmap: () -> Bitmap?) -> Unit)? = null,
) {
    // Reuse the list tile's icon logic so the header falls back the same way: repo icon, then the
    // repo's generic icon.png, then the installed app's own launcher icon, then a placeholder. Repos
    // like TwinHelix ship no icon in their index, so without the launcher-icon fallback the header
    // showed a blank placeholder even though the list (which has this fallback) showed the real logo.
    val minimal = remember(app) { app?.minimal() }
    // The version the size beside it is of: the build Omnify would install, which for an installed app
    // keeps to its own key and need not be the newest anywhere.
    val version = (installablePackage?.manifest?.versionName ?: app?.metadata?.suggestedVersionName)?.nonBlank()
    val size = installablePackage?.apk?.size?.toString()
    val heroContext = LocalContext.current
    // Hardware bitmaps (Coil's own default) can't be redrawn into the safe bitmap onIconBitmap needs
    // for colour extraction, not even into another software config: some devices (seen on a Pixel 8
    // emulator) refuse to draw a hardware source at all outside GPU-accelerated on-screen rendering,
    // throwing "Software rendering doesn't support hardware bitmaps" instead of just being slow.
    // Requesting a non-hardware decode up front avoids that outright, only paid when a caller actually
    // wants the bitmap back.
    val remoteIconModel = remember(remoteIcon, onIconBitmap != null) {
        remoteIcon?.let { file ->
            ImageRequest.Builder(heroContext).data(file).allowHardware(onIconBitmap == null).build()
        }
    }
    val author = app?.author?.name?.nonBlank()
    val uriHandler = LocalUriHandler.current
    val sourceCodeUrl = app?.links?.sourceCode?.nonBlank()
    val onSourceCodeClick: (() -> Unit)? = sourceCodeUrl?.let { url ->
        { runCatching { uriHandler.openUri(url) } }
    }
    val codeCapabilities = rememberInstalledCodeCapabilities(
        packageName.takeIf { installedInfo != null && !installedInfo.signatureMismatch },
        installedInfo?.versionCode,
    )
    val capabilities = remember(app, installablePackage, installedPackage, codeCapabilities) {
        (app?.capabilities(installablePackage ?: installedPackage) ?: AppCapabilities.NONE) or codeCapabilities
    }

    HeroCard(
        modifier = modifier,
        icon = {
            if (minimal != null && minimal.icon == null && remoteIcon != null) {
                // The repo declares no icon at all AND the app isn't installed (see [remoteIcon]'s own
                // doc comment on the ViewModel): the only real icon left to show is the one extracted
                // straight out of its release APK, so it's rendered directly rather than routed through
                // AppMinimalIcon's repo/launcher/placeholder chain, none of which would find anything.
                AsyncImage(
                    model = remoteIconModel,
                    onSuccess = onIconBitmap?.let { callback ->
                        { state: AsyncImagePainter.State.Success ->
                            callback("remote:${remoteIcon.path}") { state.toSafeBitmap(ICON_ACCENT_SAMPLE_PX) }
                        }
                    },
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(88.dp)
                        .clip(RoundedCornerShape(20.dp)),
                )
            } else if (minimal != null) {
                AppMinimalIcon(
                    app = minimal,
                    isInstalled = isInstalled,
                    modifier = Modifier
                        .size(88.dp)
                        .clip(RoundedCornerShape(20.dp)),
                    onIconBitmap = onIconBitmap,
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.ic_cannot_load),
                    contentDescription = null,
                    modifier = Modifier
                        .size(88.dp)
                        .clip(RoundedCornerShape(20.dp)),
                )
            }
        },
        name = app?.metadata?.name ?: packageName,
        subtitle = author?.let { stringResource(R.string.by_author_FORMAT, it) },
        tagline = summary,
        isFavorite = isFavorite,
        onToggleFavorite = onToggleFavorite,
        onManageClick = if (isInstalled) {
            { heroContext.openAppInfo(packageName) }
        } else {
            null
        },
        playStoreSource = playStoreInstallSource,
        onToggleInstallSource = onToggleInstallSource,
        badge = if (capabilities.any) {
            { CapabilityBadges(capabilities, centred = true) }
        } else {
            null
        },
        stats = if (version != null || size != null || onSourceCodeClick != null) {
            { HeroStatsRow(version = version, size = size, onSourceCodeClick = onSourceCodeClick) }
        } else {
            null
        },
        actions = {
            PrimaryActions(
                packageName = packageName,
                isInstalled = isInstalled,
                updateAvailable = updateAvailable,
                installState = installState,
                downloadStatus = downloadStatus,
                // True once the version Room/PackageManager confirm as installed actually matches what
                // was just pushed — see PrimaryActions' own doc comment on why this matters.
                installConfirmed = downloadTargetVersionCode == null ||
                    installedPackage?.manifest?.versionCode == downloadTargetVersionCode,
                onInstallOrUpdate = onInstallOrUpdate,
                onLaunch = onLaunch,
                onUninstall = onUninstall.takeIf { installedInfo?.canBeUninstalled != false },
                onCancel = onCancel,
                primaryActionFocusRequester = primaryActionFocusRequester,
            )
        },
        // The real installed version + its source (e.g. a fork installed over the upstream package
        // keeps its own version), folded into the card instead of sitting orphaned below it. A signer
        // mismatch (see InstalledInfo.signatureMismatch) means whatever that is belongs to a different
        // app that happens to share this package name, not to this catalogue entry — say so instead of
        // implying the version/source shown is this app's own state.
        footer = heroStatus(
            installed = installedInfo?.let { installedStatus(it) },
            isWarning = installedInfo?.signatureMismatch == true,
            updates = sourceNote,
        ),
        bottomBar = heroBottomBar(sources = sources, onViewVersionsClick = onViewVersionsClick),
    )
}

/**
 * What an app page says of the copy on the device ([info]), shared by the phone's and the TV's: its real
 * version and where it came from (a fork installed over the upstream package keeps its own version). A
 * signer mismatch (see [InstalledInfo.signatureMismatch]) means it belongs to a different app sharing this
 * package name, which it says instead of passing that off as this entry's own state.
 */
@Composable
internal fun installedStatus(info: InstalledInfo): String = when {
    // A catalogue entry like microG shares its package id with real Google Play Services (see
    // isGoogleServicesProviderPackage). An installer of Google Play plus a signer mismatch means Google's
    // own build is what's actually installed, not a microG catalogue entry that merely looks like it.
    info.signatureMismatch && info.looksLikeGenuineGoogleServices ->
        stringResource(R.string.installed_signature_mismatch_google_services, info.version)
    // A system app can't be uninstalled, so don't tell the user to do it (see the signatureConflict
    // dialog, which already makes the same distinction).
    info.signatureMismatch && info.isSystemApp ->
        stringResource(R.string.installed_signature_mismatch_system, info.version, info.source)
    info.signatureMismatch -> stringResource(R.string.installed_signature_mismatch, info.version, info.source)
    else -> stringResource(R.string.installed_version_source, info.version, info.source)
}

@Composable
private fun WhatsNewSection(whatsNew: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionTitle(stringResource(R.string.whats_new))
        Text(
            text = whatsNew,
            style = MaterialTheme.typography.bodyMedium,
            // TV: a D-pad focus stop so the remote can land here and scroll it into view. No-op on touch.
            modifier = Modifier.padding(horizontal = 16.dp).tvReadable(debugLabel = "whats-new"),
        )
    }
}

@Composable
private fun LinksSection(app: App, onChangelogClick: (LinkedChangelog) -> Unit) {
    val uriHandler = LocalUriHandler.current
    val open: (String) -> Unit = { url ->
        try {
            uriHandler.openUri(url)
        } catch (_: Exception) {
        }
    }
    val links = app.links
    val author = app.author
    val donateUrl = app.donation?.regularUrl?.firstOrNull()
    Column(modifier = Modifier.fillMaxWidth()) {
        links?.webSite?.nonBlank()?.let { url ->
            LinkRow(R.drawable.ic_public, stringResource(R.string.website), url) { open(url) }
        }
        links?.sourceCode?.nonBlank()?.let { url ->
            LinkRow(R.drawable.ic_source_code, stringResource(R.string.source_code), url) { open(url) }
        }
        links?.issueTracker?.nonBlank()?.let { url ->
            LinkRow(R.drawable.ic_bug_report, stringResource(R.string.issue_tracker), url) { open(url) }
        }
        links?.changelog?.nonBlank()?.let { url ->
            val linked = remember(url) { linkedChangelog(url) }
            LinkRow(R.drawable.ic_history, stringResource(R.string.changelog), url) {
                if (linked != null) onChangelogClick(linked) else open(url)
            }
        }
        links?.translation?.nonBlank()?.let { url ->
            LinkRow(R.drawable.ic_language, stringResource(R.string.translation), url) { open(url) }
        }
        author?.web?.nonBlank()?.let { url ->
            LinkRow(
                R.drawable.ic_person,
                author.name?.nonBlank() ?: stringResource(R.string.author_website),
                url,
            ) { open(url) }
        }
        donateUrl?.nonBlank()?.let { url ->
            LinkRow(R.drawable.ic_donate, stringResource(R.string.donate), url) { open(url) }
        }
    }
}


/**
 * Detailed notice that the app depends on specific Google Play services, shown before install so it's
 * clear what may not work on a de-Googled device and whether microG covers it.
 *
 * Two tiers, driven by the detected [dependencies]: if any capability is entirely uncovered by microG
 * (a "hard" gap like billing or Maps v1) the header is firmer; otherwise it's a soft, informative note.
 * Below the header, one row per detected capability lists what it's for and a microG-coverage chip, so
 * the user knows precisely whether installing microG would fix it.
 *
 * Not file-private: reused as-is by the external-source detail screen
 * ([com.looker.droidify.compose.externalApps.ExternalAppDetailScreen]), so a tracked GitHub/GitLab/
 * Codeberg app gets the identical warning a catalogue app does, instead of a second, drifting copy.
 */
@Composable
fun GoogleServicesCard(
    dependencies: List<GoogleServiceDependency>,
    modifier: Modifier = Modifier,
) {
    val hasHardGap = dependencies.any { it.coverage == MicrogCoverage.NONE }
    val shape = MaterialTheme.shapes.medium
    // See the doc comment on premiumCardBorder's HeroCard usage: the border must live on this
    // outer Box, not inside Surface's own modifier, or its own background paints over it.
    Box(modifier = modifier.fillMaxWidth().then(premiumCardBorder(shape))) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            // White instead of a flat grey card — the gradient border above is what ties it to
            // the theme, not a flat colour fill.
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shape = shape,
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_tabler_brand_google),
                        contentDescription = null,
                        tint = if (hasHardGap) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(22.dp),
                    )
                    Column {
                        Text(
                            text = stringResource(
                                if (hasHardGap) {
                                    R.string.google_services_hard_title
                                } else {
                                    R.string.google_services_soft_title
                                },
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = stringResource(
                                if (hasHardGap) {
                                    R.string.google_services_hard_summary
                                } else {
                                    R.string.google_services_soft_summary
                                },
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                dependencies.forEach { dependency ->
                    GoogleServiceDependencyRow(dependency)
                }
                // See detectGoogleServicesDependencies' own doc comment: this reads declared manifest
                // permissions from the index, not which components actually still use them — a de-Googled
                // fork built by patching an app's source (rather than rebuilding its manifest) can disable
                // the code behind a permission while leaving the permission itself declared, which this
                // card can't tell apart from a genuine dependency. Said plainly instead of presenting each
                // row as a verified fact, so a legitimately de-Googled build the patcher forgot to fully
                // clean up isn't read as the maintainer having misrepresented it.
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.google_services_detection_caveat),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** One detected capability: its name, what breaks without it, and a microG-coverage chip. */
@Composable
private fun GoogleServiceDependencyRow(dependency: GoogleServiceDependency) {
    Spacer(modifier = Modifier.height(12.dp))
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(dependency.labelRes),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
            MicrogCoverageChip(dependency.coverage)
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = stringResource(dependency.descriptionRes),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Small pill telling the user whether microG restores this capability. */
@Composable
private fun MicrogCoverageChip(coverage: MicrogCoverage) {
    val (labelRes, container, content) = when (coverage) {
        MicrogCoverage.FULL -> Triple(
            R.string.google_services_microg_full,
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
        )
        MicrogCoverage.PARTIAL -> Triple(
            R.string.google_services_microg_partial,
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
        )
        MicrogCoverage.NONE -> Triple(
            R.string.google_services_microg_none,
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
        )
    }
    Surface(color = container, contentColor = content, shape = MaterialTheme.shapes.small) {
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun AntiFeaturesSection(antiFeatures: List<String>) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionTitle(stringResource(R.string.anti_features), R.drawable.ic_tabler_alert_triangle)
        antiFeatures.forEach { tag ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = antiFeatureLabel(tag),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Localised description for an F-Droid anti-feature tag; unknown tags fall back to the raw tag. */
@Composable
private fun antiFeatureLabel(tag: String): String = when (tag) {
    "Ads" -> stringResource(R.string.has_advertising)
    "ApplicationDebuggable" -> stringResource(R.string.compiled_for_debugging)
    "DisabledAlgorithm" -> stringResource(R.string.signed_using_unsafe_algorithm)
    "KnownVuln" -> stringResource(R.string.has_security_vulnerabilities)
    "NoSourceSince" -> stringResource(R.string.source_code_no_longer_available)
    "NonFreeAdd" -> stringResource(R.string.promotes_non_free_software)
    "NonFreeAssets" -> stringResource(R.string.contains_non_free_media)
    "NonFreeDep" -> stringResource(R.string.has_non_free_dependencies)
    "NonFreeNet" -> stringResource(R.string.promotes_non_free_network_services)
    "NSFW" -> stringResource(R.string.contains_nsfw)
    "Tracking" -> stringResource(R.string.tracks_or_reports_your_activity)
    "UpstreamNonFree" -> stringResource(R.string.upstream_source_code_is_not_free)
    "NonFreeComp" -> stringResource(R.string.has_non_free_components)
    "TetheredNet" -> stringResource(R.string.has_tethered_network)
    else -> tag
}

/**
 * What [this] app can use, shown as badges on its page (see [CapabilityBadges]): the permissions [pkg]
 * declares, or its own name/summary/description in the user's language or in English. Root is read the
 * same way as the Discover home's "For rooted devices" carousel (see RootDetection), so the two agree.
 */
internal fun App.capabilities(pkg: Package?): AppCapabilities =
    metadata.describedCapabilities or
        AppCapabilities.declaredBy(pkg?.manifest?.permissions.orEmpty().map { it.name })

@Composable
internal fun PermissionsSection(permissions: List<Permission>, initiallyExpanded: Boolean = false) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                // TV only: a soft green fill behind the focused row (no-op on touch).
                .tvFocusFill(RoundedCornerShape(12.dp), debugLabel = "permissions-row")
                .clickable { expanded = !expanded }
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_perm_device_information),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp),
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = stringResource(R.string.permissions),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            CountBadge(permissions.size)
            Icon(
                imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp),
            )
        }
        Unfolding(expanded) {
            val labels = rememberPermissionLabels(permissions)
            permissions.forEach { permission ->
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    labels[permission.name]?.let { label ->
                        Text(text = label, style = MaterialTheme.typography.bodyMedium)
                    }
                    Text(
                        text = permission.name,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** What the system calls each of [permissions] in the user's language ("full network access"), read off
 *  the main thread: one package manager call each. One the system doesn't know, an app's own, has none,
 *  and so does one whose label is only its name again. */
@Composable
private fun rememberPermissionLabels(permissions: List<Permission>): Map<String, String> {
    val packageManager = LocalContext.current.packageManager
    return produceState(emptyMap(), permissions) {
        value = withContext(Dispatchers.Default) {
            permissions.mapNotNull { permission ->
                val label = runCatching {
                    packageManager.getPermissionInfo(permission.name, 0).loadLabel(packageManager).toString()
                }.getOrNull()?.takeIf { it.isNotBlank() && it != permission.name } ?: return@mapNotNull null
                permission.name to label.replaceFirstChar { it.titlecase() }
            }.toMap()
        }
    }.value
}

private fun String.nonBlank(): String? = takeIf { it.isNotBlank() }

private fun App.hasLinks(): Boolean = listOfNotNull(
    links?.webSite,
    links?.sourceCode,
    links?.issueTracker,
    links?.changelog,
    links?.translation,
    author?.web,
    donation?.regularUrl?.firstOrNull(),
).any { it.isNotBlank() }

@Composable
internal fun ScreenshotsRow(
    screenshots: List<FilePath>,
    // What the screenshots most likely are, for the room kept for each while it loads: TV ones are
    // landscape, the rest mostly portrait. A screenshot that turns out otherwise resizes its own slot.
    landscape: Boolean = false,
) {
    var fullscreenIndex by remember { mutableStateOf<Int?>(null) }
    // Decoded at the thumbnail's height: without a size, the painter loads the original, and a phone
    // screenshot (often 1080 x 2400) was decoded whole for each of these, a real cost on a TV.
    val context = LocalContext.current
    val thumbnailHeightPx = with(LocalDensity.current) { ThumbnailHeight.roundToPx() }
    val placeholderWidth = if (landscape) ThumbnailSlotHeight * 16 / 9 else 90.dp
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        itemsIndexed(screenshots, key = { _, file -> file.path }) { index, file ->
            val request = remember(file.path, thumbnailHeightPx) {
                ImageRequest.Builder(context)
                    .data(file.path)
                    .size(Dimension.Undefined, Dimension(thumbnailHeightPx))
                    .build()
            }
            val painter = rememberAsyncImagePainter(request)
            val imageState by painter.state.collectAsStateWithLifecycle()
            val loaded = imageState is AsyncImagePainter.State.Success
            // Fades in over its skeleton rather than popping in.
            val imageAlpha by animateFloatAsState(
                targetValue = if (loaded) 1f else 0f,
                animationSpec = tween(durationMillis = 250),
                label = "screenshotFade",
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .height(ThumbnailSlotHeight)
                    .widthIn(min = if (loaded) 90.dp else placeholderWidth)
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    // TV only: visible focus ring on the screenshot (no-op on touch).
                    .tvFocusOutline(MaterialTheme.shapes.small)
                    .clickable { fullscreenIndex = index },
            ) {
                when (imageState) {
                    is AsyncImagePainter.State.Error -> {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = null,
                        )
                    }

                    is AsyncImagePainter.State.Success -> {
                        Image(
                            painter = painter,
                            contentDescription = stringResource(R.string.screenshot),
                            modifier = Modifier.height(ThumbnailHeight).graphicsLayer { alpha = imageAlpha },
                            contentScale = ContentScale.FillHeight,
                        )
                    }

                    else -> Skeleton(Modifier.matchParentSize())
                }
            }
        }
    }
    val startIndex = fullscreenIndex
    if (startIndex != null) {
        ScreenshotViewer(
            screenshots = screenshots,
            startIndex = startIndex,
            onDismiss = { fullscreenIndex = null },
        )
    }
}

private val ThumbnailHeight = 200.dp
private val ThumbnailSlotHeight = 180.dp

/** Full-screen, swipeable screenshot viewer shown when a thumbnail is tapped. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ScreenshotViewer(
    screenshots: List<FilePath>,
    startIndex: Int,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val pagerState = rememberPagerState(initialPage = startIndex) { screenshots.size }
        val isTelevision = LocalIsTelevision.current
        val coroutineScope = rememberCoroutineScope()
        // Android TV must always have a focused element: this dialog opens no other focusable node, so
        // the close button is it. Also lets left/right page through the screenshots, since the pager
        // otherwise relies on a swipe gesture the remote can't produce. No effect on touch.
        val closeFocusRequester = remember { FocusRequester() }
        if (isTelevision) {
            LaunchedEffect(Unit) {
                repeat(20) {
                    if (runCatching { closeFocusRequester.requestFocus() }.isSuccess) return@LaunchedEffect
                    delay(50)
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.96f))
                .then(
                    if (isTelevision) {
                        Modifier.onPreviewKeyEvent { event ->
                            if (event.type != KeyEventType.KeyDown) {
                                false
                            } else if (event.key == Key.DirectionRight &&
                                pagerState.currentPage < screenshots.lastIndex
                            ) {
                                coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                true
                            } else if (event.key == Key.DirectionLeft && pagerState.currentPage > 0) {
                                coroutineScope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                                true
                            } else {
                                false
                            }
                        }
                    } else {
                        Modifier
                    },
                ),
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                userScrollEnabled = !isTelevision,
            ) { page ->
                AsyncImage(
                    model = screenshots[page].path,
                    contentDescription = stringResource(R.string.screenshot),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .focusRequester(closeFocusRequester)
                    .tvFocusScale(debugLabel = "screenshot-dialog-close"),
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.close),
                    tint = Color.White,
                )
            }
        }
    }
}

/** The app's categories, in the app's language ([names], by their defaultName), each opening a page of
 *  every app in it. A soft accent fill, the one the Explore tab's category tiles wear. */
@Composable
private fun CategoriesRow(
    categories: List<String>,
    names: Map<String, String>,
    onCategoryClick: (String) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        items(categories) { category ->
            Text(
                text = names[category] ?: category,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .tvFocusScale()
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                    .clickable { onCategoryClick(category) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
    }
}
