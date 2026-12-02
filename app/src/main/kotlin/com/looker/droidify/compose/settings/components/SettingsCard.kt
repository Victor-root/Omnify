package com.looker.droidify.compose.settings.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.looker.droidify.compose.components.SectionCard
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

/**
 * A section of settings named [title]: one [SectionCard], its name on a band in the accent across its
 * top, with [icon], on a television as on a touch screen (there its focus fill marks the row the remote
 * is on).
 */
fun LazyListScope.settingsCard(
    @StringRes title: Int? = null,
    @DrawableRes icon: Int? = null,
    build: SettingsCardScope.() -> Unit,
) {
    val card = SettingsCardScope().apply(build)
    item(key = card.key) {
        SectionCard(title = title?.let { stringResource(it) }, icon = icon) {
            card.rows.forEach { it() }
        }
    }
}

/** [section]'s card, built only when it is [shown] or every section is (null), as on a phone: a TV shows
 *  one at a time, picked in its sidebar. */
fun LazyListScope.settingsCard(
    section: SettingsSection,
    shown: SettingsSection?,
    build: SettingsCardScope.() -> Unit,
) {
    if (shown == null || shown == section) settingsCard(section.title, section.icon, build)
}

/** The sections of the settings, in the order the page runs through them, by name and icon. */
enum class SettingsSection(@param:StringRes val title: Int, @param:DrawableRes val icon: Int) {
    PERSONALIZATION(R.string.prefs_personalization, R.drawable.ic_tabler_palette),
    UPDATES(R.string.updates, R.drawable.ic_home_tab_updates),
    SYNC(R.string.sync_repositories, R.drawable.ic_tabler_refresh),
    INSTALL(R.string.install_types, R.drawable.ic_apk_install),
    PROXY(R.string.proxy, R.drawable.ic_public),
    EXTERNAL_SOURCES(R.string.external_sources_title, R.drawable.ic_home_tab_external),
    TRANSLATION(R.string.translation_section, R.drawable.ic_language),
    DEBUG(R.string.debug_section, R.drawable.ic_bug_report),
    IMPORT_EXPORT(R.string.import_export, R.drawable.ic_save),
    CUSTOM_BUTTONS(R.string.custom_buttons_section, R.drawable.ic_tabler_link),
    AUTHOR(R.string.author, R.drawable.ic_person),
    CREDITS(R.string.special_credits, R.drawable.ic_github),
}
