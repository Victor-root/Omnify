package com.looker.droidify.compose.deviceApp

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.compose.runtime.Immutable
import com.looker.droidify.utility.common.extension.getInstalledPackagesCompat

/**
 * An app installed on the device, as the Installed tab lists those Omnify neither has in its catalogue
 * nor follows from a source (see Settings.showDeviceApps).
 */
@Immutable
data class DeviceApp(val packageName: String, val label: String, val isSystem: Boolean)

/**
 * Every app installed on the device but [ownPackage] (Omnify itself), by name. Not the packages carrying
 * no code, which are no apps: the system's overlays restyling another package (a navigation bar mode, a
 * device's own colours).
 */
fun PackageManager.deviceApps(ownPackage: String): List<DeviceApp> =
    getInstalledPackagesCompat(signatureFlag = 0).orEmpty()
        .mapNotNull { info ->
            val app = info.applicationInfo ?: return@mapNotNull null
            if (info.packageName == ownPackage || app.flags and ApplicationInfo.FLAG_HAS_CODE == 0) return@mapNotNull null
            DeviceApp(
                packageName = info.packageName,
                label = runCatching { app.loadLabel(this).toString() }.getOrNull()?.takeIf { it.isNotBlank() }
                    ?: info.packageName,
                isSystem = app.flags and ApplicationInfo.FLAG_SYSTEM != 0,
            )
        }
        .sortedBy { it.label.lowercase() }

/** Whether [query] names this app, by its name or its package name. */
fun DeviceApp.matchesSearch(query: String): Boolean =
    query.isEmpty() || label.contains(query, ignoreCase = true) || packageName.contains(query, ignoreCase = true)
