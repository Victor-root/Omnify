package com.looker.droidify.compose.settings.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.looker.droidify.compose.components.SectionCard
import com.looker.droidify.compose.theme.LocalIsTelevision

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
 * A section of settings named [title]: on a touch screen, one [SectionCard], its name on a band in the
 * accent across its top, with [icon]. A television keeps the name as a plain heading above plain rows,
 * its focus fill marking the row the remote is on.
 */
fun LazyListScope.settingsCard(
    @StringRes title: Int? = null,
    @DrawableRes icon: Int? = null,
    build: SettingsCardScope.() -> Unit,
) {
    val card = SettingsCardScope().apply(build)
    item(key = card.key) {
        if (LocalIsTelevision.current) {
            Column {
                if (title != null) SettingHeader(stringResource(title))
                card.rows.forEach { it() }
            }
        } else {
            SectionCard(title = title?.let { stringResource(it) }, icon = icon) {
                card.rows.forEach { it() }
            }
        }
    }
}
