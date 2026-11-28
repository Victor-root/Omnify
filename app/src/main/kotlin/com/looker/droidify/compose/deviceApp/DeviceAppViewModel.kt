package com.looker.droidify.compose.deviceApp

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.looker.droidify.compose.deviceApp.navigation.DeviceAppDetail
import com.looker.droidify.data.InstalledRepository
import com.looker.droidify.data.model.PackageName
import com.looker.droidify.external.ExternalApi
import com.looker.droidify.external.GithubProject
import com.looker.droidify.installer.InstallManager
import com.looker.droidify.utility.common.SdkCheck
import com.looker.droidify.utility.common.extension.asStateFlow
import com.looker.droidify.utility.common.extension.getPackageInfoCompat
import com.looker.droidify.utility.common.extension.installerSourceLabel
import com.looker.droidify.utility.common.extension.versionCodeCompat
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** What the device says about an app it has installed, for its page. */
@Immutable
data class DeviceAppDetails(
    val packageName: String,
    val label: String,
    val versionName: String?,
    val versionCode: Long,
    val isSystem: Boolean,
    /** Who installed it, written out (Google Play, F-Droid, another app's name, "unknown"). */
    val installer: String,
    val installedAt: Long,
    val updatedAt: Long,
    /** Its APK files together, split ones included. */
    val size: Long,
    val targetSdk: Int,
    /** Null where Android doesn't say, before 7.0. */
    val minSdk: Int?,
    val permissions: List<String>,
    val canLaunch: Boolean,
)

/** The page of an app being looked at: shown once read, or gone once uninstalled. */
sealed interface DeviceAppState {
    data object Loading : DeviceAppState
    data object Gone : DeviceAppState
    data class Shown(val details: DeviceAppDetails) : DeviceAppState
}

/** Where looking for a source of the app on GitHub stands. */
sealed interface SourceSearch {
    data object Idle : SourceSearch
    data object Searching : SourceSearch
    /** GitHub couldn't be asked (no network, its rate limit). */
    data object Failed : SourceSearch
    data class Found(val projects: List<GithubProject>) : SourceSearch
}

/** The page of an app on the device Omnify has nothing to do with ([DeviceApp]). */
@HiltViewModel
class DeviceAppViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    installedRepository: InstalledRepository,
    private val installManager: InstallManager,
    private val externalApi: ExternalApi,
    @param:ApplicationContext private val context: Context,
) : ViewModel() {

    val packageName: String = savedStateHandle.toRoute<DeviceAppDetail>().packageName

    /** Read again on every update of the app, and [DeviceAppState.Gone] once it is uninstalled. */
    val state: StateFlow<DeviceAppState> = installedRepository.getStream(packageName)
        .map { installed -> installed?.let { readDetails() }?.let(DeviceAppState::Shown) ?: DeviceAppState.Gone }
        .distinctUntilChanged()
        .flowOn(Dispatchers.IO)
        .asStateFlow(DeviceAppState.Loading)

    private val _sourceSearch = MutableStateFlow<SourceSearch>(SourceSearch.Idle)
    val sourceSearch: StateFlow<SourceSearch> = _sourceSearch.asStateFlow()

    /** Looks on GitHub for projects that may publish this app, by its [label]. */
    fun searchSources(label: String) {
        if (_sourceSearch.value == SourceSearch.Searching) return
        _sourceSearch.value = SourceSearch.Searching
        viewModelScope.launch {
            _sourceSearch.value = externalApi.searchGithubProjects(label)
                ?.let(SourceSearch::Found)
                ?: SourceSearch.Failed
        }
    }

    fun launch() {
        val intent = context.packageManager.getLaunchIntentForPackage(packageName) ?: return
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun uninstall() {
        viewModelScope.launch { installManager.uninstall(PackageName(packageName)) }
    }

    private fun readDetails(): DeviceAppDetails? {
        val pm = context.packageManager
        val info = pm.getPackageInfoCompat(packageName, flags = PackageManager.GET_PERMISSIONS) ?: return null
        val app = info.applicationInfo ?: return null
        val files = listOf(app.sourceDir) + app.splitSourceDirs.orEmpty()
        return DeviceAppDetails(
            packageName = packageName,
            label = runCatching { app.loadLabel(pm).toString() }.getOrNull()?.takeIf { it.isNotBlank() } ?: packageName,
            versionName = info.versionName,
            versionCode = info.versionCodeCompat,
            isSystem = app.flags and ApplicationInfo.FLAG_SYSTEM != 0,
            installer = context.installerSourceLabel(packageName),
            installedAt = info.firstInstallTime,
            updatedAt = info.lastUpdateTime,
            size = files.sumOf { File(it).length() },
            targetSdk = app.targetSdkVersion,
            minSdk = if (SdkCheck.isNougat) app.minSdkVersion else null,
            permissions = info.requestedPermissions.orEmpty().toList(),
            canLaunch = pm.getLaunchIntentForPackage(packageName) != null,
        )
    }
}
