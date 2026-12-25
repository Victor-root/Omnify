package com.looker.droidify.utility.apk

import com.looker.droidify.utility.common.SdkCheck
import java.io.File
import java.util.zip.ZipFile

/** The compiled manifest of the APK at [apk], for [ApkBinaryManifest] to read. Null when the file isn't a
 *  readable ZIP or carries none. */
fun readApkManifest(apk: File): ByteArray? = runCatching {
    ZipFile(apk).use { zip ->
        val entry = zip.getEntry("AndroidManifest.xml") ?: return@use null
        zip.getInputStream(entry).use { it.readBytes() }
    }
}.getOrNull()

/**
 * The lowest Android version (API level) this app runs on, when the device's own is older; null when the
 * device is recent enough or the manifest doesn't say. Android won't even parse such an APK
 * (getPackageArchiveInfo returns null for it, as for a corrupt file), so this is what tells the two apart.
 */
fun ApkBinaryManifest.UsesSdk.androidTooOldFor(deviceSdk: Int = SdkCheck.sdk): Int? =
    minSdkVersion?.takeIf { it > deviceSdk }
