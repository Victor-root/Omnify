package com.looker.droidify.compose.appList

import androidx.compose.runtime.Immutable
import com.looker.droidify.installer.model.InstallState
import com.looker.droidify.installer.model.isInProgress
import com.looker.droidify.work.BatchUpdateProgress

/**
 * What the Updates tab rings, on the phone and on TV: the apps "update all" is working on
 * ([batchPackages], with how far [batch] says each got), and every app the installer holds, queued or
 * installing. Catalogue apps are named by package name and external sources by their key, the way the
 * batch itself names them; the two never collide.
 *
 * [batch] is read by the rings alone, as they show it: it moves on several times a second for each app in
 * flight, and read any higher up, the whole screen was composed again each time.
 */
@Immutable
class UpdatingApps(
    private val batchPackages: Set<String>,
    private val batch: () -> BatchUpdateProgress.State?,
    private val installingPackages: Set<String>,
    private val externalInstallStates: Map<String, InstallState>,
) {
    fun isUpdating(key: String): Boolean =
        key in batchPackages || key in installingPackages || externalInstallStates[key]?.isInProgress == true

    private val fractions = mutableMapOf<String, () -> Float?>()

    /** How far [key]'s download has come, while the batch downloads it and its size is known: the same
     *  function each time, for its tile not to compose again. */
    fun fraction(key: String): () -> Float? =
        fractions.getOrPut(key) { { batch()?.items?.get(key)?.download?.fraction } }

    companion object {
        val None = UpdatingApps(emptySet(), { null }, emptySet(), emptyMap())
    }
}
