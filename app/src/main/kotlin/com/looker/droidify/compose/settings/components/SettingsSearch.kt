package com.looker.droidify.compose.settings.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.looker.droidify.R
import com.looker.droidify.compose.theme.AccentBarHeight
import com.looker.droidify.compose.theme.LocalAccentBarColor
import com.looker.droidify.compose.theme.LocalOnAccentBarColor
import java.text.Normalizer

private val SearchActionSize = 44.dp
private const val SEARCH_REVEAL_MS = 300

/** The settings' search: whether its field is open over the title bar, and what is typed in it. */
@Stable
class SettingsSearchState(expanded: Boolean = false, query: String = "") {
    var expanded by mutableStateOf(expanded)
        private set
    var query by mutableStateOf(query)

    fun open() {
        query = ""
        expanded = true
    }

    // The query stays until the next opening: the results fading out keep showing what was found.
    fun close() {
        expanded = false
    }

    companion object {
        val Saver: Saver<SettingsSearchState, Any> = listSaver(
            save = { listOf(it.expanded, it.query) },
            restore = { SettingsSearchState(it[0] as Boolean, it[1] as String) },
        )
    }
}

@Composable
fun rememberSettingsSearchState(): SettingsSearchState =
    rememberSaveable(saver = SettingsSearchState.Saver) { SettingsSearchState() }

/** The magnifier of the title bar, which unrolls the search field over it. */
@Composable
fun SettingsSearchButton(search: SettingsSearchState) {
    SearchBarAction(Icons.Default.Search, stringResource(R.string.settings_search_placeholder), search::open)
}

/**
 * The search field, unrolled over the title bar from its right edge while [search] is open and rolled
 * back the same way, on the bar's own colour so it covers the row it comes over.
 */
@Composable
fun SettingsSearchField(search: SettingsSearchState, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = search.expanded,
        modifier = modifier,
        enter = expandHorizontally(tween(SEARCH_REVEAL_MS), expandFrom = Alignment.End),
        exit = shrinkHorizontally(tween(SEARCH_REVEAL_MS), shrinkTowards = Alignment.End),
    ) {
        val onBar = LocalOnAccentBarColor.current
        val focusRequester = remember { FocusRequester() }
        val focusManager = LocalFocusManager.current
        // A fresh search opens the keyboard; coming back to one that already holds a query does not.
        LaunchedEffect(Unit) { if (search.query.isEmpty()) focusRequester.requestFocus() }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(AccentBarHeight)
                .background(LocalAccentBarColor.current)
                .padding(horizontal = 6.dp),
        ) {
            SearchBarAction(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.close_search)) {
                focusManager.clearFocus()
                search.close()
            }
            BasicTextField(
                value = search.query,
                onValueChange = { search.query = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = onBar),
                cursorBrush = SolidColor(onBar),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                // Results follow the typing already: the keyboard's search key only puts it away.
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester),
                decorationBox = { field ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (search.query.isEmpty()) {
                            Text(
                                text = stringResource(R.string.settings_search_placeholder),
                                style = MaterialTheme.typography.bodyLarge,
                                color = onBar.copy(alpha = 0.7f),
                                maxLines = 1,
                            )
                        }
                        field()
                    }
                },
            )
            if (search.query.isNotEmpty()) {
                SearchBarAction(Icons.Default.Close, stringResource(R.string.clear_search)) { search.query = "" }
            } else {
                Spacer(Modifier.size(SearchActionSize))
            }
        }
    }
}

/** A button of the title bar, sized directly: an IconButton's own touch target made the row taller. */
@Composable
private fun SearchBarAction(icon: ImageVector, contentDescription: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.size(SearchActionSize),
        shape = CircleShape,
        color = Color.Transparent,
        contentColor = LocalOnAccentBarColor.current,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(imageVector = icon, contentDescription = contentDescription)
        }
    }
}

/**
 * A setting as the search finds it: the row titled [title] in [section], or the [section] itself
 * ([isSection]). A row that only shows once another is set names that one in [shownBy], which then
 * stands in for it.
 */
private class SettingEntry(
    @param:StringRes val title: Int,
    @param:StringRes val supporting: Int?,
    val section: SettingsSection,
    @param:DrawableRes val iconRes: Int? = null,
    val iconVector: ImageVector? = null,
    val isSection: Boolean = false,
    @param:StringRes val shownBy: Int? = null,
    val tabletOnly: Boolean = false,
)

/** Every row of the settings a phone shows, section by section. */
private val SettingsEntries: List<SettingEntry> by lazy {
    buildList {
        fun section(section: SettingsSection) =
            add(SettingEntry(section.title, section.summary, section, iconRes = section.icon, isSection = true))

        fun row(
            section: SettingsSection,
            title: Int,
            supporting: Int?,
            icon: Int,
            shownBy: Int? = null,
        ) = add(SettingEntry(title, supporting, section, iconRes = icon, shownBy = shownBy))

        with(SettingsSection.PERSONALIZATION) {
            section(this)
            row(this, R.string.prefs_language_title, null, R.drawable.ic_language)
            row(this, R.string.theme, null, R.drawable.ic_tabler_paint)
            row(this, R.string.theme_color, R.string.theme_color_DESC, R.drawable.ic_tabler_palette)
            row(this, R.string.background_style, null, R.drawable.ic_tabler_background)
            row(this, R.string.accent_matches_app_icon_title, R.string.accent_matches_app_icon_DESC, R.drawable.ic_tabler_palette)
            row(this, R.string.home_screen_swiping, R.string.home_screen_swiping_DESC, R.drawable.ic_tabler_arrows_horizontal)
            row(this, R.string.home_tabs_style, null, R.drawable.ic_home_tab_installed)
            row(this, R.string.edge_to_edge, R.string.edge_to_edge_summary, R.drawable.ic_tabler_maximize)
            add(SettingEntry(R.string.split_view_title, R.string.split_view_DESC, this, iconVector = Icons.Filled.ViewColumn, tabletOnly = true))
            row(this, R.string.show_device_apps_title, R.string.show_device_apps_DESC, R.drawable.ic_tabler_apps)
            add(SettingEntry(R.string.hidden_apps_title, R.string.hidden_apps_DESC, this, iconVector = Icons.Filled.VisibilityOff))
            add(SettingEntry(R.string.explore_carousels_title, R.string.explore_carousels_DESC, this, iconVector = Icons.Filled.ViewCarousel))
        }
        with(SettingsSection.UPDATES) {
            section(this)
            row(this, R.string.auto_update, R.string.auto_update_apps, R.drawable.ic_tabler_refresh)
            row(this, R.string.notify_about_updates, R.string.notify_about_updates_summary, R.drawable.ic_tabler_bell)
            row(this, R.string.default_prereleases, null, R.drawable.ic_bug_report)
            row(this, R.string.incompatible_versions, R.string.incompatible_versions_summary, R.drawable.ic_tabler_alert_triangle)
        }
        with(SettingsSection.SYNC) {
            section(this)
            row(this, R.string.sync_repositories_automatically, null, R.drawable.ic_sync)
            row(this, R.string.sync_interval_title, null, R.drawable.ic_time, shownBy = R.string.sync_repositories_automatically)
            row(this, R.string.cleanup_title, null, R.drawable.ic_time)
            row(this, R.string.force_clean_up, R.string.force_clean_up_DESC, R.drawable.ic_tabler_trash, shownBy = R.string.cleanup_title)
            row(this, R.string.download_stats, R.string.download_statistics_summary, R.drawable.ic_download)
            row(this, R.string.reproducibility_logs, R.string.reproducibility_logs_summary, R.drawable.ic_code)
        }
        with(SettingsSection.INSTALL) {
            section(this)
            row(this, R.string.installer, null, R.drawable.ic_apk_install)
            row(this, R.string.play_store_install_source, R.string.play_store_install_source_summary, R.drawable.ic_tabler_rubber_stamp, shownBy = R.string.installer)
            row(this, R.string.legacyInstallerComponent, null, R.drawable.ic_tabler_package, shownBy = R.string.installer)
            row(this, R.string.delete_apk_on_install, R.string.delete_apk_on_install_summary, R.drawable.ic_delete, shownBy = R.string.installer)
        }
        with(SettingsSection.PROXY) {
            section(this)
            row(this, R.string.proxy_type, null, R.drawable.ic_proxy)
            row(this, R.string.proxy_host, null, R.drawable.ic_public, shownBy = R.string.proxy_type)
            row(this, R.string.proxy_port, null, R.drawable.ic_public, shownBy = R.string.proxy_type)
        }
        with(SettingsSection.EXTERNAL_SOURCES) {
            section(this)
            row(this, R.string.github_token, null, R.drawable.ic_github)
            row(this, R.string.readme_javascript_title, R.string.readme_javascript_DESC, R.drawable.ic_source_code)
            row(this, R.string.confirm_badge_add_title, R.string.confirm_badge_add_DESC, R.drawable.ic_tabler_link)
        }
        with(SettingsSection.TRANSLATION) {
            section(this)
            row(this, R.string.translation_engine, null, R.drawable.ic_language)
            row(this, R.string.auto_translate, R.string.auto_translate_DESC, R.drawable.ic_language)
            row(this, R.string.libretranslate_url, null, R.drawable.ic_public, shownBy = R.string.translation_engine)
            row(this, R.string.libretranslate_api_key, null, R.drawable.ic_public, shownBy = R.string.translation_engine)
        }
        with(SettingsSection.DEBUG) {
            section(this)
            row(this, R.string.show_diagnostics_button, R.string.show_diagnostics_button_summary, R.drawable.ic_bug_report)
        }
        with(SettingsSection.IMPORT_EXPORT) {
            section(this)
            row(this, R.string.backup_title, R.string.backup_row_DESC, R.drawable.ic_save)
            row(this, R.string.restore_title, R.string.restore_row_DESC, R.drawable.ic_download)
            row(this, R.string.transfer_send_title, R.string.transfer_send_row_DESC, R.drawable.ic_tabler_home_up)
            row(this, R.string.transfer_receive_title, R.string.transfer_receive_row_DESC, R.drawable.ic_tabler_home_down)
            row(this, R.string.paired_devices_title, R.string.paired_devices_row_DESC, R.drawable.ic_share)
        }
        section(SettingsSection.CUSTOM_BUTTONS)
        with(SettingsSection.AUTHOR) {
            section(this)
            row(this, R.string.follow_on_github, null, R.drawable.ic_github)
        }
        section(SettingsSection.CREDITS)
    }
}

/** A setting with its texts in the language on screen, and those texts as the search compares them. */
private class SearchableSetting(
    val entry: SettingEntry,
    val title: String,
    val supporting: String?,
    val path: String,
) {
    private val plainTitle = title.plain()
    private val plainText = listOfNotNull(title, supporting, path).joinToString(" ").plain()

    /** How well this answers [words], lower being better, or null when one of them is nowhere in it. */
    fun rank(words: List<String>): Int? = when {
        !words.all { it in plainText } -> null
        plainTitle.startsWith(words.first()) -> 0
        words.all { it in plainTitle } -> 1
        words.any { it in plainTitle } -> 2
        else -> 3
    }
}

private val Accents = Regex("\\p{Mn}+")

private fun String.plain(): String =
    Accents.replace(Normalizer.normalize(this, Normalizer.Form.NFD), "").lowercase().replace('’', '\'')

/**
 * The settings matching what [search] holds, in place of the settings' own list, each with where it is
 * found. [onOpen] gets the [SettingsSection] to show and, for a row, its title and the one standing in
 * for it while it is hidden.
 */
@Composable
fun SettingsSearchResults(
    search: SettingsSearchState,
    isTablet: Boolean,
    bottomPadding: PaddingValues,
    onOpen: (section: SettingsSection, title: String?, fallback: String?) -> Unit,
) {
    val resources = LocalResources.current
    val focusManager = LocalFocusManager.current
    val settings = remember(resources, isTablet) {
        val settingsTitle = resources.getString(R.string.settings)
        SettingsEntries
            .filter { it.section in shownSettingsSections && (isTablet || !it.tabletOnly) }
            .map { entry ->
                SearchableSetting(
                    entry = entry,
                    title = resources.getString(entry.title),
                    supporting = entry.supporting?.let(resources::getString),
                    // A section is found in the settings, a row in its section.
                    path = if (entry.isSection) settingsTitle else resources.getString(entry.section.title),
                )
            }
    }
    val query = search.query
    val results = remember(settings, query) {
        val words = query.plain().split(' ').filter { it.isNotEmpty() }
        if (words.isEmpty()) {
            emptyList()
        } else {
            settings.mapNotNull { setting -> setting.rank(words)?.let { it to setting } }
                .sortedBy { it.first }
                .map { it.second }
        }
    }

    when {
        query.isBlank() -> SearchMessage(
            title = stringResource(R.string.settings_search_placeholder),
            hint = stringResource(R.string.settings_search_hint),
            showIcon = true,
        )
        results.isEmpty() -> SearchMessage(
            title = stringResource(R.string.settings_search_no_results),
            hint = stringResource(R.string.settings_search_no_results_hint),
            showIcon = false,
        )
        else -> LazyColumn(
            modifier = Modifier.fillMaxSize().imePadding(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = 16.dp + bottomPadding.calculateBottomPadding(),
            ),
        ) {
            item {
                Text(
                    text = stringResource(R.string.settings_search_results),
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 12.dp),
                )
            }
            itemsIndexed(results, contentType = { _, _ -> "result" }) { index, setting ->
                SettingsGroupCardRow(index, results.size) {
                    ActionSettingItem(
                        title = setting.title,
                        description = setting.supporting,
                        note = setting.path,
                        icon = setting.entry.painter(),
                        onClick = {
                            // Left up, the keyboard would cover the section that opens.
                            focusManager.clearFocus()
                            val entry = setting.entry
                            onOpen(
                                entry.section,
                                setting.title.takeUnless { entry.isSection },
                                entry.shownBy?.let(resources::getString),
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingEntry.painter(): Painter =
    iconVector?.let { rememberVectorPainter(it) } ?: painterResource(iconRes ?: section.icon)

/** What the search shows before anything is typed ([showIcon]), or when nothing matches. */
@Composable
private fun SearchMessage(title: String, hint: String, showIcon: Boolean) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(32.dp),
    ) {
        if (showIcon) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(120.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(28.dp)),
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp),
                )
            }
            Spacer(Modifier.height(24.dp))
        }
        Text(
            text = title,
            style = if (showIcon) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Text(
            text = hint,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
