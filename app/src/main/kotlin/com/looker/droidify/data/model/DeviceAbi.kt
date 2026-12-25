package com.looker.droidify.data.model

import android.os.Build

/** ABIs this device can execute (native bridges included), as reported by the platform. */
private val deviceAbis: Set<String> = Build.SUPPORTED_ABIS.toSet()

/** This device's preferred ABI: its first 64-bit ABI, falling back to the first 32-bit one. */
private val devicePrimaryAbi: String? = Build.SUPPORTED_64_BIT_ABIS?.firstOrNull()
    ?: Build.SUPPORTED_32_BIT_ABIS?.firstOrNull()

/**
 * Whether this device can install [this] release: the running SDK must be at least the release's
 * minSdk and, when it carries native code, it must ship a library for one of the device's ABIs.
 *
 * We deliberately do NOT reject on maxSdkVersion: Android has ignored maxSdkVersion at install and
 * runtime since API 21, so an app declaring e.g. maxSdkVersion=30 still installs and runs on Android
 * 15. Rejecting it here made apps whose maxSdkVersion was below the device's SDK look "up to date"
 * (only a Launch button) even when a newer version existed — they appeared in the Updates tab but
 * couldn't actually be updated.
 */
fun Package.isInstallableOnDevice(sdk: Int = Build.VERSION.SDK_INT): Boolean {
    val min = manifest.usesSDKs.min
    if (min > 0 && sdk < min) return false
    return runsOnDeviceProcessor()
}

private fun Package.runsOnDeviceProcessor(): Boolean {
    val abis = platforms.value
    return abis.isEmpty() || abis.any { it in deviceAbis }
}

/**
 * Of releases none of which [isInstallableOnDevice], the lowest Android version (API level) one would run
 * from: null when it is the processor they aren't built for, whatever the Android version.
 */
fun List<Package>.androidRequired(): Int? =
    filter { it.runsOnDeviceProcessor() }.minOfOrNull { it.manifest.usesSDKs.min }

/**
 * Picks the best release to install on *this* device, or `null` when none is compatible.
 *
 * Multi-ABI apps such as VLC publish one APK per ABI under *different* version codes (…04 arm64-v8a,
 * …03 x86_64, …02 x86), and the repo's [suggested] code is merely the highest of them (arm64).
 * Taking the highest blindly would push the arm64 APK onto an x86 device and fail the install with
 * `INSTALL_FAILED_NO_MATCHING_ABIS`, so we filter to device-compatible releases first, then take the
 * newest at or below [suggested], breaking ties toward the primary (64-bit) ABI and then the most
 * specific APK. This mirrors the legacy engine's release selection.
 */
fun <T> List<Pair<Package, T>>.selectForDevice(suggested: Long): Pair<Package, T>? =
    selectForDevice(suggested, preferred = { false })

/**
 * [selectForDevice] among the builds of several repositories: between builds of the same version for
 * this device, F-Droid's official repository's, rather than whichever repository the catalogue happens
 * to list first.
 */
@JvmName("selectForDeviceAcrossRepos")
fun List<Pair<Package, Repo>>.selectForDevice(suggested: Long): Pair<Package, Repo>? =
    selectForDevice(suggested, preferred = { it.isOfficialFdroid })

/** [selectForDevice], ties between builds broken towards the ones whose source is [preferred]. */
private fun <T> List<Pair<Package, T>>.selectForDevice(suggested: Long, preferred: (T) -> Boolean): Pair<Package, T>? {
    val compatible = filter { (pkg, _) -> pkg.isInstallableOnDevice() }
    return compatible
        .filter { (pkg, _) -> suggested <= 0 || pkg.manifest.versionCode <= suggested }
        .ifEmpty { compatible }
        .maxWithOrNull(
            compareBy<Pair<Package, T>> { (pkg, _) -> pkg.manifest.versionCode }
                .thenBy { (pkg, _) ->
                    if (devicePrimaryAbi != null && devicePrimaryAbi in pkg.platforms.value) 1 else 0
                }
                .thenBy { (_, source) -> preferred(source) }
                .thenByDescending { (pkg, _) -> pkg.platforms.value.size },
        )
}
