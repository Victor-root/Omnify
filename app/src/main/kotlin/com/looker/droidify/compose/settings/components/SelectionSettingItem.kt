package com.looker.droidify.compose.settings.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import com.looker.droidify.compose.components.SelectionDialog

@Composable
fun <T> SelectionSettingItem(
    title: String,
    selectedValue: T,
    values: List<T>,
    onValueSelected: (T) -> Unit,
    valueToString: @Composable (T) -> String,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
    dialogTitle: String = title,
    dialogIcon: ImageVector? = null,
    enabled: Boolean = true,
    supportingText: String? = null,
    // The choice to point people to, marked "Recommended" in the list; none when null.
    recommended: T? = null,
    // Under each choice in the list, what it does; and above the list, what they all are about.
    valueDescription: @Composable (T) -> String? = { null },
    dialogMessage: String? = null,
) {
    var showDialog by rememberSaveable { mutableStateOf(false) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .settingsTarget(title)
            .fillMaxWidth()
            .settingRowFocusFill()
            .settingRowClick(enabled) { showDialog = true }
            .padding(settingRowPadding),
    ) {
        SettingLeadingIcon(icon, enabled)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = settingTitleStyle,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                },
            )
            Text(
                text = valueToString(selectedValue),
                style = MaterialTheme.typography.bodyMedium,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                },
            )
            supportingText?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (showDialog) {
        SelectionDialog(
            title = dialogTitle,
            icon = dialogIcon,
            selectedValue = selectedValue,
            values = values,
            valueToString = valueToString,
            recommended = recommended,
            message = dialogMessage,
            valueDescription = valueDescription,
            onValueSelected = {
                onValueSelected(it)
                showDialog = false
            },
            onDismiss = { showDialog = false },
        )
    }
}
