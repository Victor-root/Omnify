package com.looker.droidify.compose.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * A request MainComposeActivity makes of a screen that may not exist yet when the intent arrives (a
 * launcher shortcut's "open the search"), read once by that screen and cleared. A process singleton per
 * request, like [com.looker.droidify.compose.appList.PendingAppListTab] and
 * [com.looker.droidify.compose.externalApps.PendingSharedSource] but with nothing to carry: clearing it
 * on read is what keeps it a request rather than a setting, so coming back to the screen later never
 * does it again.
 */
class OneShotRequest {

    private val _pending = MutableStateFlow(false)
    val pending: StateFlow<Boolean> = _pending.asStateFlow()

    fun request() {
        _pending.value = true
    }

    /** Called once the screen has acted, so the request can't fire a second time. */
    fun clear() {
        _pending.value = false
    }
}

/** Runs [act] once for each time [request] is made, whether before or while the screen shows. */
@Composable
fun OnRequest(request: OneShotRequest, act: () -> Unit) {
    val pending by request.pending.collectAsStateWithLifecycle()
    LaunchedEffect(pending) {
        if (!pending) return@LaunchedEffect
        act()
        request.clear()
    }
}
