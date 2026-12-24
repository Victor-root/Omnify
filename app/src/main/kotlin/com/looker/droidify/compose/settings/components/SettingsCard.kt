package com.looker.droidify.compose.settings.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.looker.droidify.BuildConfig
import com.looker.droidify.compose.theme.LocalIsTelevision
import com.looker.droidify.compose.components.SectionCard
import androidx.compose.ui.unit.dp
import com.looker.droidify.R

/** The rows of one settings card, the key its lazy item takes given with one of them. */
class SettingsCardScope internal constructor() {
    internal var key: Any? = null
    internal val rows = mutableListOf<@Composable () -> Unit>()

    fun row(key: Any? = null, content: @Composable () -> Unit) {
        if (key != null) this.key = key
        rows += content
    }
}

/** A card of setting rows. */
fun LazyListScope.settingsCard(build: SettingsCardScope.() -> Unit) {
    val card = SettingsCardScope().apply(build)
    item(key = card.key) { SettingsCard(title = null, icon = null, rows = card.rows) }
}

/** [section]'s card, built only when it is the one [shown]: the settings show one section at a time,
 *  picked in a TV's sidebar or in a phone's list of sections. */
fun LazyListScope.settingsCard(
    section: SettingsSection,
    shown: SettingsSection?,
    build: SettingsCardScope.() -> Unit,
) {
    if (shown != section) return
    val card = SettingsCardScope().apply(build)
    item(key = card.key) { SettingsCard(title = section.title, icon = section.icon, rows = card.rows) }
}

/** On a television, a [SectionCard] named on a band in the accent across its top, with [icon]; on a touch
 *  screen a [SettingsGroupCard], the title bar naming the section. */
@Composable
private fun SettingsCard(
    @StringRes title: Int?,
    @DrawableRes icon: Int?,
    rows: List<@Composable () -> Unit>,
) {
    if (LocalIsTelevision.current) {
        SectionCard(title = title?.let { stringResource(it) }, icon = icon) { rows.forEach { it() } }
    } else {
        SettingsGroupCard { rows.forEach { it() } }
    }
}

/** How far a [SettingsGroupCard] keeps its rows in from its sides. */
internal val SettingsCardSidePadding = 8.dp

private val SettingsCardShape = RoundedCornerShape(28.dp)

/** What a [SettingsGroupCard] leaves above its first row and below its last. */
private val SettingsCardEndPadding = 16.dp

/** What a [SettingsGroupCard] leaves between two rows. */
private val SettingsCardRowGap = 12.dp

/**
 * A card of setting rows on a touch screen, drawn as AukDialer's: standing out from the page by its own
 * shade alone, with no edge, its rows a little apart.
 */
@Composable
internal fun SettingsGroupCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(SettingsCardRowGap),
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow, SettingsCardShape)
            .padding(horizontal = SettingsCardSidePadding, vertical = SettingsCardEndPadding),
        content = content,
    )
}

/**
 * The [index]th of [count] rows of a [SettingsGroupCard] that is a lazy list's items, one a row, for a card
 * too long to be built whole at once: its own slice of the card, the slices looking like the one card.
 */
@Composable
internal fun SettingsGroupCardRow(index: Int, count: Int, content: @Composable () -> Unit) {
    val first = index == 0
    val last = index == count - 1
    val square = CornerSize(0)
    Box(
        Modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.surfaceContainerLow,
                SettingsCardShape.copy(
                    topStart = if (first) SettingsCardShape.topStart else square,
                    topEnd = if (first) SettingsCardShape.topEnd else square,
                    bottomStart = if (last) SettingsCardShape.bottomStart else square,
                    bottomEnd = if (last) SettingsCardShape.bottomEnd else square,
                ),
            )
            .padding(
                start = SettingsCardSidePadding,
                end = SettingsCardSidePadding,
                top = if (first) SettingsCardEndPadding else 0.dp,
                bottom = if (last) SettingsCardEndPadding else SettingsCardRowGap,
            ),
    ) {
        content()
    }
}

/** The sections of the settings, in the order the page runs through them, by name, icon and a line on
 *  what each holds. */
enum class SettingsSection(
    @param:StringRes val title: Int,
    @param:DrawableRes val icon: Int,
    @param:StringRes val summary: Int,
) {
    PERSONALIZATION(R.string.prefs_personalization, R.drawable.ic_tabler_palette, R.string.settings_personalization_summary),
    UPDATES(R.string.updates, R.drawable.ic_home_tab_updates, R.string.settings_updates_summary),
    SYNC(R.string.sync_repositories, R.drawable.ic_tabler_refresh, R.string.settings_sync_summary),
    INSTALL(R.string.install_types, R.drawable.ic_apk_install, R.string.settings_install_summary),
    PROXY(R.string.proxy, R.drawable.ic_public, R.string.settings_proxy_summary),
    EXTERNAL_SOURCES(R.string.external_sources_title, R.drawable.ic_home_tab_external, R.string.settings_external_sources_summary),
    TRANSLATION(R.string.translation_section, R.drawable.ic_language, R.string.settings_translation_summary),
    DEBUG(R.string.debug_section, R.drawable.ic_bug_report, R.string.settings_debug_summary),
    IMPORT_EXPORT(R.string.import_export, R.drawable.ic_save, R.string.settings_import_export_summary),
    CUSTOM_BUTTONS(R.string.custom_buttons_section, R.drawable.ic_tabler_link, R.string.settings_custom_buttons_summary),
    AUTHOR(R.string.author, R.drawable.ic_person, R.string.settings_author_summary),
    CREDITS(R.string.special_credits, R.drawable.ic_github, R.string.settings_credits_summary),
}

/** The sections offered: Debug only in a build that has it. */
val shownSettingsSections: List<SettingsSection> =
    SettingsSection.entries.filter { it != SettingsSection.DEBUG || BuildConfig.TRACES }

/** How a phone's settings page groups its sections, one card each. */
private val SettingsIndexGroups = listOf(
    listOf(
        SettingsSection.PERSONALIZATION,
        SettingsSection.UPDATES,
        SettingsSection.SYNC,
        SettingsSection.INSTALL,
        SettingsSection.PROXY,
    ),
    listOf(SettingsSection.EXTERNAL_SOURCES, SettingsSection.TRANSLATION, SettingsSection.CUSTOM_BUTTONS),
    listOf(SettingsSection.IMPORT_EXPORT, SettingsSection.DEBUG),
    listOf(SettingsSection.AUTHOR, SettingsSection.CREDITS),
)

/** A phone's settings page: every section named in a row, opened on a page of its own by [onOpen]. */
fun LazyListScope.settingsIndex(onOpen: (SettingsSection) -> Unit) {
    SettingsIndexGroups.forEachIndexed { index, group ->
        val sections = group.filter { it in shownSettingsSections }
        settingsCard {
            sections.forEachIndexed { position, section ->
                row(key = if (position == 0) "index-$index" else null) {
                    ActionSettingItem(
                        title = stringResource(section.title),
                        description = stringResource(section.summary),
                        icon = painterResource(section.icon),
                        onClick = { onOpen(section) },
                    )
                }
            }
        }
    }
}
