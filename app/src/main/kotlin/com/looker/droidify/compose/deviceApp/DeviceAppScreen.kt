package com.looker.droidify.compose.deviceApp

import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.looker.droidify.compose.components.tvFocusFill
import com.looker.droidify.compose.components.tvFocusScale
import com.looker.droidify.compose.theme.AccentBarHeight
import com.looker.droidify.compose.theme.accentTopAppBarColors
import com.looker.droidify.data.model.Permission
import com.looker.droidify.data.model.SDKs
import com.looker.droidify.external.GithubProject
import com.looker.droidify.external.SourceDraft
import com.looker.droidify.network.DataSize
import com.looker.droidify.utility.common.extension.openAppInfo
import com.looker.droidify.utility.common.sdkLabel
import java.util.Date

/**
 * The page of an app on the device Omnify has nothing to do with: what Android says about it, the means
 * to open, uninstall or manage it, and a way to find a project publishing it, so that Omnify can follow it
 * from then on ([onAddSource] opens the add-a-source form, filled in).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceAppScreen(
    viewModel: DeviceAppViewModel,
    onBackClick: () -> Unit,
    onAddSource: (SourceDraft) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sourceSearch by viewModel.sourceSearch.collectAsStateWithLifecycle()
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
        floatingActionButton = { ScrollToTopFab(scrollState) },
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
                        PermissionsSection(
                            permissions = remember(details.permissions) {
                                details.permissions.map { Permission(it, SDKs()) }
                            },
                        )
                    }
                }
                FindSource(
                    search = sourceSearch,
                    onSearch = { viewModel.searchSources(details.label) },
                    onPick = { project -> onAddSource(SourceDraft(url = project.url, name = details.label)) },
                    onAddManually = { onAddSource(SourceDraft(name = details.label)) },
                )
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

/**
 * Looking for a project that publishes the app: GitHub's answers once asked ([onSearch]), each picked
 * through [onPick], or a link typed by hand ([onAddManually]).
 */
@Composable
private fun FindSource(
    search: SourceSearch,
    onSearch: () -> Unit,
    onPick: (GithubProject) -> Unit,
    onAddManually: () -> Unit,
) {
    PremiumCard {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp),
        ) {
            SectionHeading(title = stringResource(R.string.device_app_source_title))
            Text(
                text = stringResource(R.string.device_app_source_DESC),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            when (search) {
                SourceSearch.Idle -> Unit
                SourceSearch.Searching -> CircularProgressIndicator(
                    modifier = Modifier.size(32.dp).align(Alignment.CenterHorizontally),
                )
                SourceSearch.Failed -> SearchNote(stringResource(R.string.device_app_source_failed))
                is SourceSearch.Found -> if (search.projects.isEmpty()) {
                    SearchNote(stringResource(R.string.device_app_source_none))
                } else {
                    Column {
                        search.projects.forEachIndexed { index, project ->
                            if (index > 0) HorizontalDivider()
                            ProjectRow(project = project, onClick = { onPick(project) })
                        }
                    }
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (search !is SourceSearch.Found && search != SourceSearch.Searching) {
                    Button(onClick = onSearch, modifier = Modifier.weight(1f).tvActionFocusScale(true, "device-search")) {
                        Text(stringResource(R.string.device_app_source_search), maxLines = 1)
                    }
                } else {
                    Spacer(Modifier.weight(1f))
                }
                TextButton(onClick = onAddManually, modifier = Modifier.tvFocusScale()) {
                    Text(stringResource(R.string.device_app_source_manual), maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun SearchNote(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.Center,
    )
}

/** A project GitHub found: its name, what it says it is, and how many starred it. */
@Composable
private fun ProjectRow(project: GithubProject, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusFill(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = project.fullName,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            project.description?.takeIf { it.isNotBlank() }?.let { description ->
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = project.stars.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
