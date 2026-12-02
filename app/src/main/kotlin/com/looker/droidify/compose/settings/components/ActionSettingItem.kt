package com.looker.droidify.compose.settings.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter

@Composable
fun ActionSettingItem(
    title: String,
    // Null for a row with its title alone.
    description: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
    enabled: Boolean = true,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    descriptionColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .settingRowFocusFill()
            .settingRowClick(enabled, onClick)
            .padding(settingRowPadding),
    ) {
        SettingLeadingIcon(icon, enabled)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = settingTitleStyle,
                color = if (enabled) titleColor else titleColor.copy(alpha = 0.38f),
            )
            description?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (enabled) descriptionColor else descriptionColor.copy(alpha = 0.38f),
                )
            }
        }
    }
}
