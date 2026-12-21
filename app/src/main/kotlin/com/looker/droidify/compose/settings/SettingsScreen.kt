package com.looker.droidify.compose.settings

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.SystemClock
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.ui.unit.IntOffset
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.focusGroup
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.looker.droidify.BuildConfig
import com.looker.droidify.R
import com.looker.droidify.compose.shortcuts.canScanQrCodes
import com.looker.droidify.compose.components.AccentAlertDialog
import com.looker.droidify.compose.components.BackButton
import com.looker.droidify.compose.components.FloatingAppCardsBackground
import com.looker.droidify.compose.components.TvInitialFocus
import com.looker.droidify.compose.components.TvOverscan
import com.looker.droidify.compose.components.aroundScroll
import com.looker.droidify.compose.components.forFloatingBackground
import com.looker.droidify.compose.components.rememberCollapsibleHeader
import com.looker.droidify.compose.components.rememberTvEnterContent
import com.looker.droidify.compose.components.tvBringIntoViewOnFocus
import com.looker.droidify.compose.components.tvDpadDownTo
import com.looker.droidify.compose.components.tvFocusFill
import com.looker.droidify.compose.externalApps.prereleaseModeDescription
import com.looker.droidify.compose.externalApps.prereleaseModeName
import com.looker.droidify.compose.settings.SettingsViewModel.Companion.batteryHungrySyncIntervals
import com.looker.droidify.compose.settings.SettingsViewModel.Companion.cleanUpIntervals
import com.looker.droidify.compose.settings.SettingsViewModel.Companion.localeCodesList
import com.looker.droidify.compose.settings.SettingsViewModel.Companion.syncIntervals
import com.looker.droidify.compose.settings.components.ActionSettingItem
import com.looker.droidify.compose.settings.components.BackupCategoryDialog
import com.looker.droidify.compose.settings.components.CustomButtonsSettingItem
import com.looker.droidify.compose.settings.components.GoToSettingsTarget
import com.looker.droidify.compose.settings.components.LocalSettingsTarget
import com.looker.droidify.compose.settings.components.RestoreCategoriesDialog
import com.looker.droidify.compose.settings.components.SelectionSettingItem
import com.looker.droidify.compose.settings.components.SettingIconGap
import com.looker.droidify.compose.settings.components.SettingIconTile
import com.looker.droidify.compose.settings.components.SettingLeadingIcon
import com.looker.droidify.compose.settings.components.SettingsSearchButton
import com.looker.droidify.compose.settings.components.SettingsSearchField
import com.looker.droidify.compose.settings.components.SettingsSearchResults
import com.looker.droidify.compose.settings.components.SettingsSection
import com.looker.droidify.compose.settings.components.SettingsTarget
import com.looker.droidify.compose.settings.components.SwitchSettingItem
import com.looker.droidify.compose.settings.components.TextInputSettingItem
import com.looker.droidify.compose.settings.components.ThemeColorPickerDialog
import com.looker.droidify.compose.settings.components.WarningBanner
import com.looker.droidify.compose.settings.components.rememberRestoreFilePicker
import com.looker.droidify.compose.settings.components.rememberSettingsSearchState
import com.looker.droidify.compose.settings.components.settingRowClick
import com.looker.droidify.compose.settings.components.settingRowPadding
import com.looker.droidify.compose.settings.components.settingTitleStyle
import com.looker.droidify.compose.settings.components.settingsCard
import com.looker.droidify.compose.settings.components.settingsIndex
import com.looker.droidify.compose.settings.components.settingsTarget
import com.looker.droidify.compose.settings.components.shownSettingsSections
import com.looker.droidify.compose.settings.transfer.DeviceTransferReceiveDialog
import com.looker.droidify.compose.settings.transfer.DeviceTransferSendDialog
import com.looker.droidify.compose.settings.transfer.PairedDevicesDialog
import com.looker.droidify.compose.settings.transfer.PendingPairingCode
import com.looker.droidify.compose.settings.transfer.PendingTransferCode
import com.looker.droidify.compose.settings.transfer.TransferRequest
import com.looker.droidify.compose.theme.AccentBarHeight
import com.looker.droidify.compose.theme.LocalIsTelevision
import com.looker.droidify.compose.theme.accentTopAppBarColors
import com.looker.droidify.compose.tv.TvAccentBackground
import com.looker.droidify.compose.tv.TvRail
import com.looker.droidify.compose.tv.TvRailButton
import com.looker.droidify.compose.tv.TvRailTitle
import com.looker.droidify.compose.tv.rememberTvRailWidth
import com.looker.droidify.compose.tv.tvEntersAtTop
import com.looker.droidify.data.backup.BackupCategory
import com.looker.droidify.datastore.model.AutoSync
import com.looker.droidify.datastore.model.BackgroundStyle
import com.looker.droidify.datastore.model.HomeTabsStyle
import com.looker.droidify.datastore.model.InstallerType
import com.looker.droidify.datastore.model.LegacyInstallerComponent
import com.looker.droidify.datastore.model.ProxyType
import com.looker.droidify.datastore.model.Theme
import com.looker.droidify.datastore.model.TranslationEngine
import com.looker.droidify.external.PrereleaseMode
import com.looker.droidify.translation.ModelPreparation
import com.looker.droidify.translation.bergamot.bergamotSupported
import com.looker.droidify.utility.common.SYSTEM_LANGUAGE
import com.looker.droidify.utility.common.SdkCheck
import com.looker.droidify.utility.common.applicationLocale
import com.looker.droidify.utility.common.extension.hasFilePicker
import com.looker.droidify.utility.common.extension.openLink
import com.looker.droidify.utility.common.hasOwnBackgroundControls
import com.looker.droidify.utility.common.isIgnoreBatteryEnabled
import com.looker.droidify.utility.common.localeOfCode
import com.looker.droidify.utility.common.openBackgroundActivitySettings
import java.text.SimpleDateFormat
import java.util.*
import kotlin.time.Duration

private const val BACKUP_MIME_TYPE = "application/zip"

private fun defaultBackupFileName(): String =
    "omnify-backup-" + SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) + ".zip"

/** Localised label for a background style choice in the dropdown. */
@Composable
private fun backgroundStyleLabel(style: BackgroundStyle): String = stringResource(
    when (style) {
        BackgroundStyle.NONE -> R.string.background_style_none
        BackgroundStyle.HALO -> R.string.background_style_halo
        BackgroundStyle.CONTOUR -> R.string.background_style_contour
        BackgroundStyle.SILK -> R.string.background_style_silk
        BackgroundStyle.AURORA -> R.string.background_style_aurora
        BackgroundStyle.DUNES -> R.string.background_style_dunes
        BackgroundStyle.BOKEH -> R.string.background_style_bokeh
        BackgroundStyle.FACETS -> R.string.background_style_facets
        BackgroundStyle.DOTS -> R.string.background_style_dots
        BackgroundStyle.RIPPLES -> R.string.background_style_ripples
        BackgroundStyle.FLOW -> R.string.background_style_flow
    },
)

/** Localised label for a translation engine choice in the dropdown. */
@Composable
private fun translationEngineLabel(engine: TranslationEngine): String = stringResource(
    when (engine) {
        TranslationEngine.NONE -> R.string.translation_engine_none
        TranslationEngine.GOOGLE -> R.string.translation_engine_google
        TranslationEngine.LIBRETRANSLATE -> R.string.translation_engine_libretranslate
        TranslationEngine.MLKIT -> R.string.translation_engine_mlkit
        TranslationEngine.BERGAMOT -> R.string.translation_engine_bergamot
    },
)

private const val FOXY_DROID_TITLE = "FoxyDroid"
private const val FOXY_DROID_AUTHOR = "kitsunyan"
private const val FOXY_DROID_URL = "https://github.com/kitsunyan/foxy-droid"
private const val DROID_IFY_ORIGINAL = "Original Droid-ify"
private const val DROID_IFY_URL = "https://github.com/Droid-ify/client"
private const val DROID_IFY_AUTHOR = "LooKeR"
private const val AUTHOR_NAME = "Victor-root"
private const val AUTHOR_REPO_URL = "https://github.com/Victor-root/Omnify"
private const val AUTHOR_GITHUB_URL = "https://github.com/Victor-root"
private const val GITHUB_TOKENS_URL = "https://github.com/settings/tokens"

/** Taps on [VersionFooter] required to reach the hidden easter egg, mirroring Android's own
 *  well-known "tap the build number" secret. */
private const val EASTER_EGG_REQUIRED_TAPS = 7

/** A gap longer than this between two taps on [VersionFooter] restarts the count at 1 instead of
 *  incrementing, so idly scrolling past the row over a long session can't ever add up to the full
 *  count by accident. Long enough that a curious user reading each countdown toast (~2s) before
 *  tapping again is never reset mid-attempt. */
private const val EASTER_EGG_TAP_TIMEOUT_MS = 1500L

/** How long a phone's settings section takes to slide in or out. */
private const val SECTION_SLIDE_MS = 500

/** How much the list of sections fades as a section's page is pushed over it. */
private const val PUSHED_BACK_ALPHA = 0.4f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBackClick: () -> Unit,
    onOpenEasterEgg: () -> Unit,
    onNavigateToHiddenApps: () -> Unit,
    onNavigateToExploreCarousels: () -> Unit,
    onScanQr: () -> Unit,
    highlightGithubToken: Boolean = false,
) {
    val context = LocalContext.current
    val isTelevision = LocalIsTelevision.current
    // The two-pane detail view only ever applies on a tablet-width screen (see AppDetailScreen's own
    // isTablet check, the same 600dp breakpoint) — offering the toggle on a phone would do nothing
    // visible there, so the setting itself is hidden instead.
    val isTablet = !isTelevision && LocalConfiguration.current.screenWidthDp >= 600
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val customButtons by viewModel.customButtons.collectAsStateWithLifecycle()
    val isBackgroundAllowed by viewModel.isBackgroundAllowed.collectAsStateWithLifecycle()
    val githubTokenInvalid by viewModel.githubTokenInvalid.collectAsStateWithLifecycle()
    val translationModelPreparation by viewModel.translationModelPreparation.collectAsStateWithLifecycle()
    // A new default pre-release choice: whether the apps and sources with one of their own take it too.
    val prereleasesToApply by viewModel.prereleasesToApply.collectAsStateWithLifecycle()
    prereleasesToApply?.let { mode ->
        AccentAlertDialog(
            onDismissRequest = viewModel::keepOwnPrereleases,
            title = { Text(stringResource(R.string.prereleases_apply_all_title)) },
            text = { Text(stringResource(R.string.prereleases_apply_all_FORMAT, prereleaseModeName(mode))) },
            confirmButton = {
                TextButton(onClick = viewModel::applyPrereleasesToAll) {
                    Text(stringResource(R.string.prereleases_apply_all))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::keepOwnPrereleases) {
                    Text(stringResource(R.string.prereleases_apply_new_only))
                }
            },
        )
    }

    val settingsListState = rememberLazyListState()
    // Where a search result, or the GitHub token's warning, leads: the row it names lights up.
    val settingsTarget = remember { SettingsTarget() }
    val githubTokenTitle = stringResource(R.string.github_token)
    LaunchedEffect(highlightGithubToken) {
        if (highlightGithubToken) settingsTarget.set(SettingsSection.EXTERNAL_SOURCES, githubTokenTitle)
    }

    // Re-check on every resume — in particular when returning from the system battery-optimisation
    // dialog — so the warning banner clears as soon as the user grants access, not only after a
    // second tap (startActivity is async, so checking right after requesting it sees the old state).
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.updateBackgroundAccessState(context.isIgnoreBatteryEnabled())
    }

    // The category checkboxes are confirmed before the file even exists (CreateDocument creates it),
    // so the selection has to be held here until that picker returns a Uri to actually write to.
    var pendingBackupCategories by remember { mutableStateOf<Set<BackupCategory>?>(null) }

    val backupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(BACKUP_MIME_TYPE),
    ) { uri ->
        val categories = pendingBackupCategories
        if (uri != null && categories != null) {
            viewModel.backup(uri, categories)
        }
        pendingBackupCategories = null
    }

    val pickRestoreFile = rememberRestoreFilePicker(viewModel.restore)
    // A backup is written to a file and a restore read from one: with no picker to reach a file (an
    // Android TV), both point to sending the data over the network instead.
    val canPickFiles = remember(context) { context.hasFilePicker() }

    var showBackupDialog by remember { mutableStateOf(false) }
    var showColorPicker by remember { mutableStateOf(false) }
    // The two halves of a device-to-device transfer: sending types the code the receiving device
    // shows.
    var showTransferSend by remember { mutableStateOf(false) }
    // A receiving device's QR code, scanned: the send dialog opens with its code already typed.
    var scannedTransfer by remember { mutableStateOf<TransferRequest?>(null) }
    val pendingTransfer by PendingTransferCode.pending.collectAsStateWithLifecycle()
    LaunchedEffect(pendingTransfer) {
        val request = pendingTransfer ?: return@LaunchedEffect
        scannedTransfer = request
        showTransferSend = true
        PendingTransferCode.clear()
    }
    var showTransferReceive by remember { mutableStateOf(false) }
    // Where the phone can read a QR code: the other device's, in place of typing the code it shows. What
    // it names comes back here and opens the same dialog with the code filled in.
    val scanQr = onScanQr.takeIf { !isTelevision && context.canScanQrCodes() }
    var showPairedDevices by remember { mutableStateOf(false) }
    // The code of a device waiting to be paired, scanned: the pairing starts with it.
    var scannedPairingCode by remember { mutableStateOf<String?>(null) }
    val pendingPairingCode by PendingPairingCode.pending.collectAsStateWithLifecycle()
    LaunchedEffect(pendingPairingCode) {
        val code = pendingPairingCode ?: return@LaunchedEffect
        scannedPairingCode = code
        showPairedDevices = true
        PendingPairingCode.clear()
    }

    // TV / D-pad: the way from the header (the top bar won't on its own) and the sidebar into the list.
    val contentFocusRequester = remember { FocusRequester() }
    // A television opens on its sidebar, on the section shown, as the home does.
    val sectionFocus = remember { FocusRequester() }
    TvInitialFocus(sectionFocus)
    val enterContent = rememberTvEnterContent(contentFocusRequester)
    // A television shows one section at a time, picked in a sidebar like the home's. A phone lists the
    // sections (null) and opens each on a page of its own. Opened to fix the GitHub token, both start on
    // that token's section.
    var tvSection by rememberSaveable {
        mutableStateOf(if (highlightGithubToken) SettingsSection.EXTERNAL_SOURCES else SettingsSection.PERSONALIZATION)
    }
    var phoneSection by rememberSaveable {
        mutableStateOf(if (highlightGithubToken) SettingsSection.EXTERNAL_SOURCES else null)
    }
    val openSection = if (isTelevision) tvSection else phoneSection
    // A section opens at its top, unless a search result leads further down it.
    LaunchedEffect(openSection) {
        if (openSection != null && settingsTarget.section == null) settingsListState.scrollToItem(0)
    }
    GoToSettingsTarget(settingsTarget, openSection, settingsListState)
    BackHandler(enabled = !isTelevision && phoneSection != null) { phoneSection = null }
    // The list of sections keeps its place while one of them is open.
    val indexListState = rememberLazyListState()
    // Its search, over the list of sections, finds any setting and opens its section on it.
    val search = rememberSettingsSearchState()
    BackHandler(enabled = search.expanded) { search.close() }

    // Everything the settings list shows for [shownSection]: on a phone, the list of sections for null.
    val settingsItems: LazyListScope.(SettingsSection?) -> Unit = { shownSection ->
        // Battery-optimisation exemption is a phone/handheld concern; Android TV has no such
        // setting, so never nag about it there.
        if (
            !isTelevision && !isBackgroundAllowed && settings.autoSync != AutoSync.NEVER &&
            (shownSection == null || shownSection == SettingsSection.SYNC)
        ) {
            item {
                WarningBanner(
                    title = stringResource(R.string.require_background_access),
                    description = stringResource(
                        if (hasOwnBackgroundControls()) {
                            R.string.welcome_background_hint_app_page
                        } else {
                            R.string.require_background_access_DESC
                        },
                    ),
                    // The state refreshes on resume (see LifecycleEventEffect above) once the user
                    // returns from the system dialog, so the banner clears on its own.
                    onClick = { context.openBackgroundActivitySettings() },
                )
            }
        }

        if (shownSection == null) settingsIndex { phoneSection = it }

        settingsCard(SettingsSection.PERSONALIZATION, shownSection) {
            row {
                LanguageSetting(
                    icon = painterResource(R.drawable.ic_language),
                    selectedLanguage = settings.language,
                    onLanguageSelected = viewModel::setLanguage,
                )
            }

            row {
                ThemeSetting(
                    icon = painterResource(R.drawable.ic_tabler_paint),
                    selectedTheme = settings.theme,
                    onThemeSelected = viewModel::setTheme,
                )
            }

            row {
                ActionSettingItem(
                    title = stringResource(R.string.theme_color),
                    description = stringResource(R.string.theme_color_DESC),
                    icon = painterResource(R.drawable.ic_tabler_palette),
                    onClick = { showColorPicker = true },
                )
            }

            row {
                BackgroundStyleSetting(
                    selectedStyle = settings.backgroundStyle,
                    onStyleSelected = viewModel::setBackgroundStyle,
                )
            }

            row {
                SwitchSettingItem(
                    title = stringResource(R.string.accent_matches_app_icon_title),
                    description = stringResource(R.string.accent_matches_app_icon_DESC),
                    icon = painterResource(R.drawable.ic_tabler_palette),
                    checked = settings.accentMatchesAppIcon,
                    onCheckedChange = viewModel::setAccentMatchesAppIcon,
                )
            }

            // Page-swiping and edge-to-edge are phone/tablet concerns — neither applies to a D-pad TV,
            // so they're hidden there.
            if (!isTelevision) {
                row {
                    SwitchSettingItem(
                        title = stringResource(R.string.home_screen_swiping),
                        description = stringResource(R.string.home_screen_swiping_DESC),
                        icon = painterResource(R.drawable.ic_tabler_arrows_horizontal),
                        checked = settings.homeScreenSwiping,
                        onCheckedChange = viewModel::setHomeScreenSwiping,
                    )
                }

                row {
                    SelectionSettingItem(
                        title = stringResource(R.string.home_tabs_style),
                        icon = painterResource(R.drawable.ic_home_tab_installed),
                        selectedValue = settings.homeTabsStyle,
                        values = HomeTabsStyle.entries,
                        onValueSelected = viewModel::setHomeTabsStyle,
                        valueToString = { style ->
                            when (style) {
                                HomeTabsStyle.TEXT -> stringResource(R.string.home_tabs_style_text)
                                HomeTabsStyle.ICONS -> stringResource(R.string.home_tabs_style_icons)
                                HomeTabsStyle.ICONS_AND_TEXT -> stringResource(R.string.home_tabs_style_icons_and_text)
                            }
                        },
                    )
                }

                row {
                    SwitchSettingItem(
                        title = stringResource(R.string.edge_to_edge),
                        description = stringResource(R.string.edge_to_edge_summary),
                        icon = painterResource(R.drawable.ic_tabler_maximize),
                        checked = settings.edgeToEdge,
                        onCheckedChange = viewModel::setEdgeToEdge,
                    )
                }
            }

            if (isTablet) {
                row {
                    SwitchSettingItem(
                        title = stringResource(R.string.split_view_title),
                        description = stringResource(R.string.split_view_DESC),
                        icon = rememberVectorPainter(Icons.Filled.ViewColumn),
                        checked = settings.splitViewEnabled,
                        onCheckedChange = viewModel::setSplitViewEnabled,
                    )
                }
            }

            row {
                SwitchSettingItem(
                    title = stringResource(R.string.show_device_apps_title),
                    description = stringResource(R.string.show_device_apps_DESC),
                    icon = painterResource(R.drawable.ic_tabler_apps),
                    checked = settings.showDeviceApps,
                    onCheckedChange = viewModel::setShowDeviceApps,
                )
            }

            row {
                ActionSettingItem(
                    title = stringResource(R.string.hidden_apps_title),
                    description = stringResource(R.string.hidden_apps_DESC),
                    icon = rememberVectorPainter(Icons.Filled.VisibilityOff),
                    onClick = onNavigateToHiddenApps,
                )
            }

            row {
                ActionSettingItem(
                    title = stringResource(R.string.explore_carousels_title),
                    description = stringResource(R.string.explore_carousels_DESC),
                    icon = rememberVectorPainter(Icons.Filled.ViewCarousel),
                    onClick = onNavigateToExploreCarousels,
                )
            }
        }

        settingsCard(SettingsSection.UPDATES, shownSection) {
            row {
                SwitchSettingItem(
                    title = stringResource(R.string.auto_update),
                    description = stringResource(R.string.auto_update_apps),
                    icon = painterResource(R.drawable.ic_tabler_refresh),
                    checked = settings.autoUpdate,
                    onCheckedChange = viewModel::setAutoUpdate,
                )
            }

            row {
                SwitchSettingItem(
                    title = stringResource(R.string.notify_about_updates),
                    description = stringResource(R.string.notify_about_updates_summary),
                    icon = painterResource(R.drawable.ic_tabler_bell),
                    checked = settings.notifyUpdate,
                    onCheckedChange = viewModel::setNotifyUpdates,
                )
            }

            row {
                SelectionSettingItem(
                    title = stringResource(R.string.default_prereleases),
                    icon = painterResource(R.drawable.ic_bug_report),
                    selectedValue = settings.defaultPrereleases,
                    values = PrereleaseMode.entries,
                    onValueSelected = viewModel::setDefaultPrereleases,
                    valueToString = { prereleaseModeName(it) },
                    supportingText = stringResource(R.string.default_prereleases_summary),
                    dialogTitle = stringResource(R.string.prereleases_title),
                    valueDescription = { prereleaseModeDescription(it) },
                    dialogMessage = stringResource(R.string.prereleases_warning),
                )
            }

            row {
                SwitchSettingItem(
                    title = stringResource(R.string.incompatible_versions),
                    description = stringResource(R.string.incompatible_versions_summary),
                    icon = painterResource(R.drawable.ic_tabler_alert_triangle),
                    checked = settings.incompatibleVersions,
                    onCheckedChange = viewModel::setIncompatibleUpdates,
                )
            }
        }

        settingsCard(SettingsSection.SYNC, shownSection) {
            row {
                AutoSyncSetting(
                    icon = painterResource(R.drawable.ic_sync),
                    selectedAutoSync = settings.autoSync,
                    onAutoSyncSelected = viewModel::setAutoSync,
                )
            }

            if (settings.autoSync != AutoSync.NEVER) {
                row {
                    SyncIntervalSetting(
                        icon = painterResource(R.drawable.ic_time),
                        selectedInterval = settings.syncInterval,
                        onIntervalSelected = viewModel::setSyncInterval,
                    )
                }
            }

            row {
                CleanUpIntervalSetting(
                    icon = painterResource(R.drawable.ic_time),
                    selectedInterval = settings.cleanUpInterval,
                    onIntervalSelected = viewModel::setCleanUpInterval,
                )
            }

            if (settings.cleanUpInterval == Duration.INFINITE) {
                row {
                    ActionSettingItem(
                        title = stringResource(R.string.force_clean_up),
                        description = stringResource(R.string.force_clean_up_DESC),
                        icon = painterResource(R.drawable.ic_tabler_trash),
                        onClick = { viewModel.forceCleanup(context) },
                    )
                }
            }

            row {
                SwitchSettingItem(
                    title = stringResource(R.string.download_stats),
                    description = stringResource(R.string.download_statistics_summary),
                    icon = painterResource(R.drawable.ic_download),
                    checked = settings.dlStatsEnabled,
                    onCheckedChange = viewModel::setDownloadStatisticsEnabled,
                )
            }

            row {
                SwitchSettingItem(
                    title = stringResource(R.string.reproducibility_logs),
                    description = stringResource(R.string.reproducibility_logs_summary),
                    icon = painterResource(R.drawable.ic_code),
                    checked = settings.rbLogsEnabled,
                    onCheckedChange = viewModel::setReproducibilityLogsEnabled,
                )
            }
        }

        settingsCard(SettingsSection.INSTALL, shownSection) {
            row {
                InstallerTypeSetting(
                    icon = painterResource(R.drawable.ic_apk_install),
                    selectedInstaller = settings.installerType,
                    onInstallerSelected = viewModel::setInstaller,
                )
            }

            if (settings.installerType.canSetInstallSource) {
                row {
                    SwitchSettingItem(
                        title = stringResource(R.string.play_store_install_source),
                        description = stringResource(R.string.play_store_install_source_summary),
                        icon = painterResource(R.drawable.ic_tabler_rubber_stamp),
                        checked = settings.playStoreInstallSource,
                        onCheckedChange = viewModel::setPlayStoreInstallSource,
                    )
                }
            }

            if (settings.installerType == InstallerType.LEGACY) {
                row {
                    LegacyInstallerComponentSetting(
                        icon = painterResource(R.drawable.ic_tabler_package),
                        selectedComponent = settings.legacyInstallerComponent,
                        onComponentSelected = viewModel::setLegacyInstallerComponent,
                    )
                }
            }

            if (settings.installerType != InstallerType.LEGACY) {
                row {
                    SwitchSettingItem(
                        title = stringResource(R.string.delete_apk_on_install),
                        description = stringResource(R.string.delete_apk_on_install_summary),
                        icon = painterResource(R.drawable.ic_delete),
                        checked = settings.deleteApkOnInstall,
                        onCheckedChange = viewModel::setDeleteApkOnInstall,
                    )
                }
            }
        }

        settingsCard(SettingsSection.PROXY, shownSection) {
            row {
                ProxyTypeSetting(
                    icon = painterResource(R.drawable.ic_proxy),
                    selectedProxyType = settings.proxy.type,
                    onProxyTypeSelected = viewModel::setProxyType,
                )
            }

            if (settings.proxy.type != ProxyType.DIRECT) {
                row {
                    TextInputSettingItem(
                        title = stringResource(R.string.proxy_host),
                        value = settings.proxy.host,
                        icon = painterResource(R.drawable.ic_public),
                        onValueChange = viewModel::setProxyHost,
                    )
                }

                row {
                    TextInputSettingItem(
                        title = stringResource(R.string.proxy_port),
                        value = settings.proxy.port.toString(),
                        icon = painterResource(R.drawable.ic_public),
                        onValueChange = viewModel::setProxyPort,
                    )
                }
            }
        }

        // A token GitHub is actively rejecting silently stops every GitHub-backed source from
        // refreshing otherwise (no other error surfaces from a background refresh), so it's called
        // out right here, next to the field that fixes it, not just on the External tab where the
        // symptom shows up.
        if (githubTokenInvalid && (shownSection == null || shownSection == SettingsSection.EXTERNAL_SOURCES)) {
            item {
                WarningBanner(
                    title = stringResource(R.string.external_token_invalid_title),
                    description = stringResource(R.string.external_token_invalid_DESC),
                    onClick = { context.openLink(GITHUB_TOKENS_URL) },
                )
            }
        }

        settingsCard(SettingsSection.EXTERNAL_SOURCES, shownSection) {
            row {
                TextInputSettingItem(
                    title = stringResource(R.string.github_token),
                    value = settings.githubToken,
                    valueDisplay = when {
                        settings.githubToken.isBlank() -> stringResource(R.string.github_token_unset)
                        githubTokenInvalid -> stringResource(R.string.github_token_invalid)
                        else -> stringResource(R.string.github_token_verified)
                    },
                    valueDisplayIsError = githubTokenInvalid && settings.githubToken.isNotBlank(),
                    valueDisplayIsVerified = !githubTokenInvalid && settings.githubToken.isNotBlank(),
                    icon = painterResource(R.drawable.ic_github),
                    dialogTitle = stringResource(R.string.github_token),
                    helpText = stringResource(R.string.github_token_help),
                    onValueChange = viewModel::setGithubToken,
                )
            }

            row {
                SwitchSettingItem(
                    title = stringResource(R.string.readme_javascript_title),
                    description = stringResource(R.string.readme_javascript_DESC),
                    icon = painterResource(R.drawable.ic_source_code),
                    checked = settings.readmeJavaScriptEnabled,
                    onCheckedChange = viewModel::setReadmeJavaScriptEnabled,
                )
            }

            row {
                SwitchSettingItem(
                    title = stringResource(R.string.confirm_badge_add_title),
                    description = stringResource(R.string.confirm_badge_add_DESC),
                    icon = painterResource(R.drawable.ic_tabler_link),
                    checked = settings.confirmBadgeAdd,
                    onCheckedChange = viewModel::setConfirmBadgeAdd,
                )
            }
        }

        settingsCard(SettingsSection.TRANSLATION, shownSection) {
            row {
                SelectionSettingItem(
                    title = stringResource(R.string.translation_engine),
                    icon = painterResource(R.drawable.ic_language),
                    selectedValue = settings.translationEngine,
                    // Mozilla's engine only where it runs (see bergamotSupported).
                    values = TranslationEngine.entries.filter {
                        it != TranslationEngine.BERGAMOT || bergamotSupported()
                    },
                    onValueSelected = viewModel::setTranslationEngine,
                    valueToString = { translationEngineLabel(it) },
                    recommended = TranslationEngine.BERGAMOT,
                    supportingText = translationModelPreparation?.let { preparation ->
                        stringResource(
                            when (preparation) {
                                ModelPreparation.DOWNLOADING -> R.string.translation_model_downloading
                                ModelPreparation.READY -> R.string.translation_model_ready
                                ModelPreparation.FAILED -> R.string.translation_model_failed
                            },
                        )
                    },
                )
            }

            row {
                SwitchSettingItem(
                    title = stringResource(R.string.auto_translate),
                    description = stringResource(R.string.auto_translate_DESC),
                    icon = painterResource(R.drawable.ic_language),
                    checked = settings.autoTranslate,
                    onCheckedChange = viewModel::setAutoTranslate,
                    // No point auto-translating when no engine is selected.
                    enabled = settings.translationEngine != TranslationEngine.NONE,
                )
            }

            if (settings.translationEngine == TranslationEngine.LIBRETRANSLATE) {
                row {
                    TextInputSettingItem(
                        title = stringResource(R.string.libretranslate_url),
                        value = settings.libreTranslateUrl,
                        valueDisplay = settings.libreTranslateUrl.ifBlank {
                            stringResource(R.string.libretranslate_url_unset)
                        },
                        icon = painterResource(R.drawable.ic_public),
                        helpText = stringResource(R.string.libretranslate_url_help),
                        onValueChange = viewModel::setLibreTranslateUrl,
                    )
                }
                row {
                    TextInputSettingItem(
                        title = stringResource(R.string.libretranslate_api_key),
                        value = settings.libreTranslateApiKey,
                        valueDisplay = if (settings.libreTranslateApiKey.isBlank()) {
                            stringResource(R.string.unspecified)
                        } else {
                            stringResource(R.string.github_token_set)
                        },
                        icon = painterResource(R.drawable.ic_public),
                        onValueChange = viewModel::setLibreTranslateApiKey,
                    )
                }
            }
        }

        if (BuildConfig.TRACES) {
            settingsCard(SettingsSection.DEBUG, shownSection) {
                row {
                    SwitchSettingItem(
                        title = stringResource(R.string.show_diagnostics_button),
                        description = stringResource(R.string.show_diagnostics_button_summary),
                        icon = painterResource(R.drawable.ic_bug_report),
                        checked = settings.showDiagnosticsButton,
                        onCheckedChange = viewModel::setShowDiagnosticsButton,
                    )
                }
            }
        }

        settingsCard(SettingsSection.IMPORT_EXPORT, shownSection) {
            row {
                ActionSettingItem(
                    title = stringResource(R.string.backup_title),
                    description = stringResource(
                        if (canPickFiles) R.string.backup_row_DESC else R.string.backup_no_file_picker_DESC,
                    ),
                    icon = painterResource(R.drawable.ic_save),
                    onClick = { showBackupDialog = true },
                    enabled = canPickFiles,
                )
            }

            row {
                ActionSettingItem(
                    title = stringResource(R.string.restore_title),
                    description = stringResource(
                        if (canPickFiles) R.string.restore_row_DESC else R.string.restore_no_file_picker_DESC,
                    ),
                    icon = painterResource(R.drawable.ic_download),
                    onClick = pickRestoreFile,
                    enabled = canPickFiles,
                )
            }

            row {
                ActionSettingItem(
                    title = stringResource(R.string.transfer_send_title),
                    description = stringResource(R.string.transfer_send_row_DESC),
                    icon = painterResource(R.drawable.ic_tabler_home_up),
                    onClick = { showTransferSend = true },
                )
            }

            row {
                ActionSettingItem(
                    title = stringResource(R.string.transfer_receive_title),
                    description = stringResource(R.string.transfer_receive_row_DESC),
                    icon = painterResource(R.drawable.ic_tabler_home_down),
                    onClick = { showTransferReceive = true },
                )
            }

            row {
                ActionSettingItem(
                    title = stringResource(R.string.paired_devices_title),
                    description = stringResource(R.string.paired_devices_row_DESC),
                    icon = painterResource(R.drawable.ic_share),
                    onClick = { showPairedDevices = true },
                )
            }
        }

        settingsCard(SettingsSection.CUSTOM_BUTTONS, shownSection) {
            row {
                CustomButtonsSettingItem(
                    buttons = customButtons,
                    onAddButton = viewModel::addCustomButton,
                    onUpdateButton = viewModel::updateCustomButton,
                    onRemoveButton = viewModel::removeCustomButton,
                )
            }
        }

        settingsCard(SettingsSection.AUTHOR, shownSection) {
            row {
                AuthorRow(
                    icon = painterResource(R.drawable.ic_person),
                    title = AUTHOR_NAME,
                    subtitle = stringResource(R.string.author_repo_subtitle),
                    onClick = { context.openLink(AUTHOR_REPO_URL) },
                )
            }

            row {
                AuthorRow(
                    icon = painterResource(R.drawable.ic_github),
                    title = stringResource(R.string.follow_on_github),
                    subtitle = null,
                    onClick = { context.openLink(AUTHOR_GITHUB_URL) },
                )
            }
        }

        settingsCard(SettingsSection.CREDITS, shownSection) {
            row {
                ActionSettingItem(
                    title = FOXY_DROID_TITLE,
                    description = FOXY_DROID_AUTHOR,
                    icon = painterResource(R.drawable.ic_github),
                    onClick = { context.openLink(FOXY_DROID_URL) },
                )
            }

            row {
                ActionSettingItem(
                    title = DROID_IFY_AUTHOR,
                    description = DROID_IFY_ORIGINAL,
                    icon = painterResource(R.drawable.ic_github),
                    onClick = { context.openLink(DROID_IFY_URL) },
                )
            }
        }

        // The version on a card of its own, without a band.
        if (shownSection == null || shownSection == SettingsSection.CREDITS) {
            settingsCard {
                row { VersionFooter(onEasterEgg = onOpenEasterEgg) }
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }

    val listModifier = Modifier
        .tvEntersAtTop(contentFocusRequester) { !settingsListState.canScrollBackward }
        .focusRequester(contentFocusRequester)
        .focusGroup()
    if (isTelevision) {
        // The accent wash spans the whole screen, behind the sidebar too, so there's no seam: the
        // Scaffold is transparent and the wash is drawn behind it.
        Box(modifier = Modifier.fillMaxSize()) {
            TvAccentBackground()
            Scaffold(containerColor = Color.Transparent) {
                Row(modifier = Modifier.fillMaxSize()) {
                    val railWidth = rememberTvRailWidth(shownSettingsSections.map { stringResource(it.title) })
                    TvRail(sectionFocus = sectionFocus, width = railWidth) {
                        TvRailTitle(painterResource(R.drawable.ic_tv_settings), stringResource(R.string.settings))
                        shownSettingsSections.forEach { section ->
                            TvRailButton(
                                icon = painterResource(section.icon),
                                label = stringResource(section.title),
                                selected = section == tvSection,
                                labelLines = 2,
                                modifier = if (section == tvSection) Modifier.focusRequester(sectionFocus) else Modifier,
                            ) { tvSection = section; enterContent() }
                        }
                    }
                    CompositionLocalProvider(LocalSettingsTarget provides settingsTarget) {
                        LazyColumn(
                            state = settingsListState,
                            contentPadding = PaddingValues(start = 24.dp, end = TvOverscan, top = TvOverscan, bottom = TvOverscan),
                            modifier = Modifier.weight(1f).fillMaxHeight().then(listModifier),
                        ) { settingsItems(tvSection) }
                    }
                }
            }
        }
    } else {
        // Each section is a page of its own, title bar included, pushed over the list of sections from
        // the right as another screen is, the list drawing back a little behind it, and the other way on
        // the way back. The page coming in starts with its title bar showing, whatever the last one did.
        AnimatedContent(
            targetState = phoneSection,
            transitionSpec = {
                val forward = targetState != null
                val spec = tween<IntOffset>(SECTION_SLIDE_MS)
                if (forward) {
                    ContentTransform(
                        targetContentEnter = slideInHorizontally(spec) { it },
                        initialContentExit = slideOutHorizontally(spec) { -it / 10 } +
                            fadeOut(tween(SECTION_SLIDE_MS), targetAlpha = PUSHED_BACK_ALPHA),
                        targetContentZIndex = 1f,
                    )
                } else {
                    ContentTransform(
                        targetContentEnter = slideInHorizontally(spec) { -it / 10 } +
                            fadeIn(tween(SECTION_SLIDE_MS), initialAlpha = PUSHED_BACK_ALPHA),
                        initialContentExit = slideOutHorizontally(spec) { it },
                        targetContentZIndex = -1f,
                    )
                }
            },
            label = "settingsSection",
        ) { section ->
            val header = rememberCollapsibleHeader()
            Scaffold(
                modifier = header.scaffoldModifier,
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    Box(modifier = header.headerModifier.tvDpadDownTo(contentFocusRequester)) {
                        TopAppBar(
                            colors = accentTopAppBarColors(),
                            expandedHeight = AccentBarHeight,
                            title = { Text(text = stringResource(section?.title ?: R.string.settings)) },
                            navigationIcon = {
                                BackButton(onClick = { if (section != null) phoneSection = null else onBackClick() })
                            },
                            actions = { if (section == null) SettingsSearchButton(search) },
                        )
                        if (section == null) {
                            SettingsSearchField(
                                search = search,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .windowInsetsPadding(TopAppBarDefaults.windowInsets),
                            )
                        }
                    }
                },
            ) { contentPadding ->
                FloatingAppCardsBackground(Modifier.padding(contentPadding.forFloatingBackground()))
                val list: @Composable () -> Unit = {
                    CompositionLocalProvider(LocalSettingsTarget provides settingsTarget) {
                        LazyColumn(
                            state = if (section == null) indexListState else settingsListState,
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 16.dp,
                                bottom = 16.dp + contentPadding.calculateBottomPadding(),
                            ),
                            verticalArrangement = Arrangement.spacedBy(20.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(contentPadding.aroundScroll())
                                .then(listModifier),
                        ) { settingsItems(section) }
                    }
                }
                if (section != null) {
                    list()
                } else {
                    // The search's results take the list's place while it is open.
                    Crossfade(targetState = search.expanded, label = "settingsSearch") { searching ->
                        if (searching) {
                            Box(modifier = Modifier.fillMaxSize().padding(contentPadding.aroundScroll())) {
                                SettingsSearchResults(search = search, isTablet = isTablet, bottomPadding = contentPadding) { target, title, fallback ->
                                    if (title != null) settingsTarget.set(target, title, fallback)
                                    search.close()
                                    phoneSection = target
                                }
                            }
                        } else {
                            list()
                        }
                    }
                }
            }
        }
    }

    if (showColorPicker) {
        ThemeColorPickerDialog(
            selectedColor = settings.themeColor,
            dynamicEnabled = settings.dynamicTheme,
            showWallpaperOption = SdkCheck.isSnowCake,
            onColorSelected = { color ->
                viewModel.chooseAccentColor(color)
                showColorPicker = false
            },
            onWallpaperSelected = {
                viewModel.setDynamicTheme(true)
                showColorPicker = false
            },
            onDismiss = { showColorPicker = false },
        )
    }

    if (showBackupDialog) {
        BackupCategoryDialog(
            title = stringResource(R.string.backup_dialog_title),
            confirmLabel = stringResource(R.string.backup_title),
            availableCategories = BackupCategory.entries.toSet(),
            onConfirm = { categories ->
                pendingBackupCategories = categories
                showBackupDialog = false
                backupLauncher.launch(defaultBackupFileName())
            },
            onDismiss = { showBackupDialog = false },
        )
    }

    // Unlike a restored file, a transfer applies what arrives without a second dialog: the user
    // chose to receive another device's data, and asking them to confirm the same thing again in
    // different words is what made this hard to follow.
    if (showTransferSend) {
        DeviceTransferSendDialog(
            initialCode = scannedTransfer?.code,
            wanted = scannedTransfer?.wanted.orEmpty(),
            onScan = scanQr,
            onDismiss = {
                showTransferSend = false
                scannedTransfer = null
            },
        )
    }

    if (showPairedDevices) {
        PairedDevicesDialog(
            initialCode = scannedPairingCode,
            onScan = scanQr,
            onDismiss = {
                showPairedDevices = false
                scannedPairingCode = null
            },
        )
    }

    if (showTransferReceive) {
        DeviceTransferReceiveDialog(onDismiss = { showTransferReceive = false })
    }

    RestoreCategoriesDialog(viewModel.restore)
}

/** The app version at the very bottom of the settings, as a normal settings row (icon + title +
 *  subtitle) so it matches the rest. The subtitle carries the version and the build type
 *  (debug/release/alpha) so it's clear which build is installed.
 *
 *  Also the hidden trigger for [onEasterEgg]: tapping this row [EASTER_EGG_REQUIRED_TAPS] times in a
 *  row (see [EASTER_EGG_TAP_TIMEOUT_MS]) opens it, mirroring Android's own "tap the build number"
 *  secret. The row otherwise looks and behaves like a normal settings row (same ripple, no highlight
 *  of any kind) until the countdown toast starts, on purpose. */
@Composable
private fun VersionFooter(onEasterEgg: () -> Unit) {
    val context = LocalContext.current
    var tapCount by remember { mutableStateOf(0) }
    var lastTapAt by remember { mutableStateOf(0L) }
    var activeToast by remember { mutableStateOf<Toast?>(null) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            // TV: soft accent fill when focused, and scroll this row into view on D-pad focus (it can
            // sit at the very bottom of a long list). Both no-op on touch.
            .tvFocusFill(RoundedCornerShape(12.dp))
            .tvBringIntoViewOnFocus()
            .settingRowClick {
                val now = SystemClock.elapsedRealtime()
                tapCount = if (now - lastTapAt > EASTER_EGG_TAP_TIMEOUT_MS) 1 else tapCount + 1
                lastTapAt = now
                when {
                    tapCount >= EASTER_EGG_REQUIRED_TAPS -> {
                        tapCount = 0
                        activeToast?.cancel()
                        onEasterEgg()
                    }
                    tapCount >= EASTER_EGG_REQUIRED_TAPS - 4 -> {
                        val remaining = EASTER_EGG_REQUIRED_TAPS - tapCount
                        activeToast?.cancel()
                        activeToast = Toast.makeText(
                            context,
                            context.resources.getQuantityString(
                                R.plurals.easter_egg_taps_remaining,
                                remaining,
                                remaining,
                            ),
                            Toast.LENGTH_SHORT,
                        ).also { it.show() }
                    }
                }
            }
            .padding(settingRowPadding),
    ) {
        // The app's own launcher icon (its colour foreground layer), shown as an Image so the footer
        // reads as "this is Omnify". We use the foreground drawable, not R.mipmap.ic_launcher: the
        // latter resolves to the adaptive-icon XML on API 26+, which painterResource can't load (it
        // only supports vector drawables and bitmaps), and that crashed the screen.
        //
        // The box is sized and spaced exactly like every other row's leading icon (SettingLeadingIcon:
        // 24dp + a 20dp gap) so this row stays aligned with the rest. But an adaptive-icon foreground
        // layer reserves a large transparent safe zone around the glyph (so it survives being cropped
        // to a circle/square/etc. on the home screen) — drawn at 1:1 in a 24dp box, the actual glyph
        // came out tiny. Scale the image up around its centre and clip it to the 24dp box, cropping
        // away that safe-zone padding so the glyph itself fills the row icon like the others do.
        if (LocalIsTelevision.current) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = null,
                modifier = Modifier
                    .size(24.dp)
                    .graphicsLayer {
                        scaleX = 2.3f
                        scaleY = 2.3f
                        clip = true
                    },
            )
            Spacer(Modifier.width(20.dp))
        } else {
            // On touch, the logo itself on its launcher icon's dark ground, as in the home header.
            SettingIconTile(colorResource(R.color.ic_launcher_background)) {
                Image(
                    painter = painterResource(R.drawable.ic_omnify_logo),
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                )
            }
            Spacer(Modifier.width(SettingIconGap))
        }
        Column {
            Text(
                text = stringResource(R.string.application_name),
                style = settingTitleStyle,
            )
            Text(
                text = stringResource(R.string.version_FORMAT, BuildConfig.VERSION_NAME) +
                    // The version name already ends in "-beta.N" here, so the build type would just
                    // repeat it right after. The test build's own type name is an internal one: Gradle
                    // forbids calling a build type "test", so it says what it is here instead.
                    when (BuildConfig.BUILD_TYPE) {
                        "beta" -> ""
                        "trial" -> " · test"
                        else -> " · ${BuildConfig.BUILD_TYPE}"
                    },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** A credits/author row with a leading icon, a title and an optional subtitle (e.g. the maintainer's
 *  name with "original version by …", or a "Follow on GitHub" link). */
@Composable
private fun AuthorRow(
    icon: Painter,
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .settingsTarget(title)
            .fillMaxWidth()
            // TV only: a soft accent fill behind the focused row (no-op on touch).
            .tvFocusFill(RoundedCornerShape(12.dp))
            .settingRowClick(onClick = onClick)
            .padding(settingRowPadding),
    ) {
        SettingLeadingIcon(icon, enabled = true)
        Column {
            Text(text = title, style = settingTitleStyle)
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun LanguageSetting(
    icon: Painter,
    selectedLanguage: String,
    onLanguageSelected: (String) -> Unit,
) {
    val context = LocalContext.current
    // Android 13+ has a per-app language screen in the system settings; the app's locale is managed via
    // AppCompat, which is backed by the framework there, so the two are the same. Open that screen
    // instead of the in-app picker. Older versions have no such screen, so they keep the in-app picker.
    if (SdkCheck.isTiramisu) {
        ActionSettingItem(
            title = stringResource(R.string.prefs_language_title),
            // Read from Android, not from the stored setting. This row opens the system's own per-app
            // language screen, and a choice made there comes back through no picker of ours, so the
            // setting could still read "system" while the app was plainly running in English. A locale
            // change recreates the activity, so this is re-read the moment one happens.
            description = context.translateLocale(context.applicationLocale()),
            icon = icon,
            onClick = {
                val uri = "package:${context.packageName}".toUri()
                val opened = runCatching {
                    context.startActivity(Intent(Settings.ACTION_APP_LOCALE_SETTINGS, uri))
                }.isSuccess
                // Fall back to the app's system settings page if the locale screen isn't available.
                if (!opened) {
                    runCatching {
                        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri))
                    }
                }
            },
        )
    } else {
        SelectionSettingItem(
            title = stringResource(R.string.prefs_language_title),
            icon = icon,
            selectedValue = selectedLanguage,
            values = localeCodesList,
            onValueSelected = onLanguageSelected,
            valueToString = { code ->
                context.translateLocale(context.getLocaleOfCode(code))
            },
        )
    }
}

/** The background choice, as a row opening the list of backgrounds. Also on the welcome page. */
@Composable
internal fun BackgroundStyleSetting(
    selectedStyle: BackgroundStyle,
    onStyleSelected: (BackgroundStyle) -> Unit,
) {
    SelectionSettingItem(
        title = stringResource(R.string.background_style),
        icon = painterResource(R.drawable.ic_tabler_background),
        selectedValue = selectedStyle,
        values = BackgroundStyle.entries.toList(),
        onValueSelected = onStyleSelected,
        valueToString = { backgroundStyleLabel(it) },
    )
}

/** The theme choice, as a row opening the list of themes. Also on the welcome page. */
@Composable
internal fun ThemeSetting(
    icon: Painter,
    selectedTheme: Theme,
    onThemeSelected: (Theme) -> Unit,
) {
    SelectionSettingItem(
        title = stringResource(R.string.theme),
        icon = icon,
        dialogTitle = stringResource(R.string.themes),
        selectedValue = selectedTheme,
        values = Theme.entries,
        onValueSelected = onThemeSelected,
        valueToString = { theme ->
            when (theme) {
                Theme.SYSTEM -> stringResource(R.string.system)
                Theme.SYSTEM_BLACK -> "${stringResource(R.string.system)} ${stringResource(R.string.amoled)}"
                Theme.LIGHT -> stringResource(R.string.light)
                Theme.DARK -> stringResource(R.string.dark)
                Theme.AMOLED -> stringResource(R.string.amoled)
            }
        },
    )
}

@Composable
private fun AutoSyncSetting(
    icon: Painter,
    selectedAutoSync: AutoSync,
    onAutoSyncSelected: (AutoSync) -> Unit,
) {
    SelectionSettingItem(
        title = stringResource(R.string.sync_repositories_automatically),
        icon = icon,
        selectedValue = selectedAutoSync,
        values = AutoSync.entries,
        onValueSelected = onAutoSyncSelected,
        valueToString = { autoSync ->
            when (autoSync) {
                AutoSync.NEVER -> stringResource(R.string.never)
                AutoSync.WIFI_ONLY -> stringResource(R.string.only_on_wifi)
                AutoSync.WIFI_PLUGGED_IN -> stringResource(R.string.only_on_wifi_with_charging)
                AutoSync.ALWAYS -> stringResource(R.string.always)
            }
        },
    )
}

@Composable
private fun SyncIntervalSetting(
    icon: Painter,
    selectedInterval: Duration,
    onIntervalSelected: (Duration) -> Unit,
) {
    SelectionSettingItem(
        title = stringResource(R.string.sync_interval_title),
        icon = icon,
        selectedValue = selectedInterval,
        values = syncIntervals,
        onValueSelected = onIntervalSelected,
        valueToString = { duration ->
            val label = duration.toDisplayString()
            if (duration in batteryHungrySyncIntervals) {
                stringResource(R.string.sync_interval_battery_FORMAT, label)
            } else {
                label
            }
        },
    )
}

@Composable
private fun CleanUpIntervalSetting(
    icon: Painter,
    selectedInterval: Duration,
    onIntervalSelected: (Duration) -> Unit,
) {
    SelectionSettingItem(
        title = stringResource(R.string.cleanup_title),
        icon = icon,
        selectedValue = selectedInterval,
        values = cleanUpIntervals,
        onValueSelected = onIntervalSelected,
        valueToString = { duration -> duration.toDisplayString() },
    )
}

/** The installer choice, as a row opening the list of installers. Also on the welcome page, where [supportingText] says which to pick. */
@Composable
internal fun InstallerTypeSetting(
    icon: Painter,
    selectedInstaller: InstallerType,
    onInstallerSelected: (InstallerType) -> Unit,
    supportingText: String? = null,
) {
    SelectionSettingItem(
        title = stringResource(R.string.installer),
        icon = icon,
        selectedValue = selectedInstaller,
        values = InstallerType.entries,
        onValueSelected = onInstallerSelected,
        supportingText = supportingText,
        valueToString = { installer ->
            when (installer) {
                InstallerType.LEGACY -> stringResource(R.string.legacy_installer)
                InstallerType.SESSION -> stringResource(R.string.session_installer)
                InstallerType.SHIZUKU -> stringResource(R.string.shizuku_installer)
                InstallerType.ROOT -> stringResource(R.string.root_installer)
            }
        },
    )
}

@Composable
private fun LegacyInstallerComponentSetting(
    icon: Painter,
    selectedComponent: LegacyInstallerComponent?,
    onComponentSelected: (LegacyInstallerComponent?) -> Unit,
) {
    val context = LocalContext.current
    val installerOptions = remember { context.getInstallerOptions() }

    SelectionSettingItem(
        title = stringResource(R.string.legacyInstallerComponent),
        icon = icon,
        selectedValue = selectedComponent ?: LegacyInstallerComponent.Unspecified,
        values = installerOptions,
        onValueSelected = onComponentSelected,
        valueToString = { component ->
            when (component) {
                is LegacyInstallerComponent.Component -> {
                    val appLabel = runCatching {
                        val info = context.packageManager.getApplicationInfo(component.clazz, 0)
                        context.packageManager.getApplicationLabel(info).toString()
                    }.getOrElse { component.clazz }
                    "$appLabel (${component.activity})"
                }

                LegacyInstallerComponent.Unspecified -> stringResource(R.string.unspecified)
                LegacyInstallerComponent.AlwaysChoose -> stringResource(R.string.always_choose)
            }
        },
    )
}

@Composable
private fun ProxyTypeSetting(
    icon: Painter,
    selectedProxyType: ProxyType,
    onProxyTypeSelected: (ProxyType) -> Unit,
) {
    SelectionSettingItem(
        title = stringResource(R.string.proxy_type),
        icon = icon,
        selectedValue = selectedProxyType,
        values = ProxyType.entries,
        onValueSelected = onProxyTypeSelected,
        valueToString = { proxyType ->
            when (proxyType) {
                ProxyType.DIRECT -> stringResource(R.string.no_proxy)
                ProxyType.HTTP -> stringResource(R.string.http_proxy)
                ProxyType.SOCKS -> stringResource(R.string.socks_proxy)
            }
        },
    )
}

@Composable
private fun Duration.toDisplayString(): String {
    if (this == Duration.INFINITE) return stringResource(R.string.never)
    val hours = inWholeHours.toInt()
    val days = inWholeDays.toInt()
    return if (hours >= 24) {
        "$days " + pluralStringResource(R.plurals.days, days)
    } else {
        "$hours " + pluralStringResource(R.plurals.hours, hours)
    }
}

@Suppress("DEPRECATION")
private fun Context.getInstallerOptions(): List<LegacyInstallerComponent> {
    val intent = Intent(Intent.ACTION_INSTALL_PACKAGE).apply {
        setDataAndType("content://".toUri(), "application/vnd.android.package-archive")
    }
    val activities = packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
    return listOf(
        LegacyInstallerComponent.Unspecified,
        LegacyInstallerComponent.AlwaysChoose,
    ) + activities.map {
        LegacyInstallerComponent.Component(
            clazz = it.activityInfo.packageName,
            activity = it.activityInfo.name,
        )
    }
}

/** A stored language code as the locale to name on screen: null for "system", which [translateLocale]
 *  renders as the word rather than a language, and the device's own when the code is missing. */
@Suppress("DEPRECATION")
private fun Context.getLocaleOfCode(localeCode: String): Locale? = when {
    localeCode.isEmpty() -> if (SdkCheck.isNougat) {
        resources.configuration.locales[0]
    } else {
        resources.configuration.locale
    }

    localeCode == SYSTEM_LANGUAGE -> null
    else -> localeOfCode(localeCode)
}

private fun Context.translateLocale(locale: Locale?): String {
    val country = locale?.getDisplayCountry(locale)
    val language = locale?.getDisplayLanguage(locale)
    return if (locale != null) {
        val capitalizedLanguage = language?.replaceFirstChar { it.uppercase(Locale.getDefault()) }
        val countrySuffix = if (country?.isNotEmpty() == true && country.compareTo(
                language.toString(),
                ignoreCase = true,
            ) != 0
        ) {
            "($country)"
        } else {
            ""
        }
        "$capitalizedLanguage$countrySuffix"
    } else {
        getString(R.string.system)
    }
}
