package com.looker.droidify.compose.deviceApp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.looker.droidify.R
import com.looker.droidify.compose.components.SectionHeading
import com.looker.droidify.compose.components.tvFocusScale

/** The heading of the Installed tab's other apps ([DeviceApp]), with the filter bringing in the system's. */
@Composable
fun DeviceAppsHeading(showSystem: Boolean, onShowSystemChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier,
    ) {
        SectionHeading(title = stringResource(R.string.device_apps), modifier = Modifier.weight(1f))
        FilterChip(
            selected = showSystem,
            onClick = { onShowSystemChange(!showSystem) },
            label = { Text(stringResource(R.string.device_apps_system)) },
            leadingIcon = if (showSystem) {
                { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(FilterChipDefaults.IconSize)) }
            } else {
                null
            },
            modifier = Modifier.tvFocusScale(),
        )
    }
}
