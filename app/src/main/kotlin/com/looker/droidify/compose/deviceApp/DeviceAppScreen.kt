package com.looker.droidify.compose.deviceApp

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.looker.droidify.R
import com.looker.droidify.compose.appDetail.PermissionsSection
import com.looker.droidify.compose.appList.InstalledAppIcon
import com.looker.droidify.compose.components.BackButton
import com.looker.droidify.compose.components.FloatingAppCardsBackground
import com.looker.droidify.compose.components.HeroCard
import com.looker.droidify.compose.components.HeroStatsRow
import com.looker.droidify.compose.components.MutedButton
import com.looker.droidify.compose.components.PremiumCard
import com.looker.droidify.compose.components.ScrollToTopFab
import com.looker.droidify.compose.components.SectionHeading
import com.looker.droidify.compose.components.aroundScroll
import com.looker.droidify.compose.components.forFloatingBackground
import com.looker.droidify.compose.components.rememberCollapsibleHeader
import com.looker.droidify.compose.components.tvActionFocusScale
import com.looker.droidify.compose.theme.AccentBarHeight
import com.looker.droidify.compose.theme.accentTopAppBarColors
import com.looker.droidify.data.model.Permission
import com.looker.droidify.data.model.SDKs
import com.looker.droidify.network.DataSize
import com.looker.droidify.utility.common.extension.openAppInfo
import com.looker.droidify.utility.common.sdkLabel
import java.util.Date

/**
 * The page of an app on the device Omnify has nothing to do with: what Android says about it, and the
 * means to open, uninstall or manage it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceAppScreen(
    viewModel: DeviceAppViewModel,
    onBackClick: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Uninstalled from here or elsewhere: nothing is left to show.
    LaunchedEffect(state) { if (state == DeviceAppState.Gone) onBackClick() }
    val details = (state as? DeviceAppState.Shown)?.details
    val header = rememberCollapsibleHeader()
    val scrollState = rememberScrollState()
    Scaffold(
        modifier = header.scaffoldModifier,
        topBar = {
            TopAppBar(
                colors = accentTopAppBarColors(),
                expandedHeight = AccentBarHeight,
                modifier = header.headerModifier,
                title = { Text(details?.label.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { BackButton(onBackClick) },
            )
        },
        floatingActionButton = { ScrollToTopFab(scrollState, header) },
    ) { contentPadding ->
        FloatingAppCardsBackground(Modifier.padding(contentPadding.forFloatingBackground()))
        if (details == null) return@Scaffold
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding.aroundScroll())
                .verticalScroll(scrollState)
                .padding(start = 16.dp, end = 16.dp, top = 16.dp)
                .padding(bottom = contentPadding.calculateBottomPadding() + 24.dp),
        ) {
            // A page of short lines: spread over a television or a tablet held sideways, each label sat
            // far from its value.
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.widthIn(max = MaxPageWidth),
            ) {
                DeviceAppHero(
                    details = details,
                    onLaunch = viewModel::launch,
                    onUninstall = viewModel::uninstall,
                )
                DeviceAppInfo(details)
                if (details.permissions.isNotEmpty()) {
                    PremiumCard {
                        // Unfolded: what the app may do is one of the few things this page has to say.
                        PermissionsSection(
                            permissions = remember(details.permissions) {
                                details.permissions.map { Permission(it, SDKs()) }
                            },
                            initiallyExpanded = true,
                        )
                    }
                }
            }
        }
    }
}

private val MaxPageWidth = 720.dp

@Composable
private fun DeviceAppHero(details: DeviceAppDetails, onLaunch: () -> Unit, onUninstall: () -> Unit) {
    val context = LocalContext.current
    HeroCard(
        icon = { InstalledAppIcon(details.packageName, Modifier.size(88.dp)) },
        name = details.label,
        subtitle = details.packageName,
        onManageClick = { context.openAppInfo(details.packageName) },
        stats = {
            HeroStatsRow(
                version = details.versionName,
                size = DataSize(details.size).toString(),
                onSourceCodeClick = null,
            )
        },
        actions = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (details.canLaunch) {
                    Button(onClick = onLaunch, modifier = Modifier.weight(1f).tvActionFocusScale(true, "device-launch")) {
                        Text(stringResource(R.string.launch))
                    }
                }
                // A system app can't be uninstalled, only disabled from Android's own page (the gear).
                if (!details.isSystem) {
                    MutedButton(
                        onClick = onUninstall,
                        modifier = Modifier.weight(1f).tvActionFocusScale(true, "device-uninstall"),
                    ) {
                        Text(stringResource(R.string.uninstall), maxLines = 1)
                    }
                }
            }
        },
        footer = if (details.isSystem) {
            {
                Text(
                    text = stringResource(R.string.device_app_system_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        } else {
            null
        },
    )
}

/** Where the app came from, when, and which Android versions it is made for. */
@Composable
private fun DeviceAppInfo(details: DeviceAppDetails) {
    val context = LocalContext.current
    val dateFormat = remember(context) { DateFormat.getDateFormat(context) }
    PremiumCard {
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
            SectionHeading(
                title = stringResource(R.string.device_app_details),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            InfoRow(stringResource(R.string.device_app_installed_by), details.installer)
            InfoRow(stringResource(R.string.device_app_installed_on), dateFormat.format(Date(details.installedAt)))
            if (details.updatedAt > details.installedAt) {
                InfoRow(stringResource(R.string.device_app_updated_on), dateFormat.format(Date(details.updatedAt)))
            }
            InfoRow(
                stringResource(R.string.device_app_target),
                stringResource(R.string.device_app_android_FORMAT, sdkLabel(details.targetSdk)),
            )
            details.minSdk?.let { min ->
                InfoRow(
                    stringResource(R.string.device_app_minimum),
                    stringResource(R.string.device_app_android_FORMAT, sdkLabel(min)),
                )
            }
            InfoRow(stringResource(R.string.device_app_version_code), details.versionCode.toString())
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}
