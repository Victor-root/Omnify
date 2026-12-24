package com.looker.droidify.compose.appList.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalFocusManager
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.LocalOwnersProvider
import com.looker.droidify.compose.appList.AppListScreen
import com.looker.droidify.compose.components.KeptBuilt

/**
 * The home screen of a phone, under the NavHost rather than in it. It is the heaviest screen to build, and
 * the NavHost threw it away each time another came over it, to build it again in the first frame of the way
 * back: a tenth to a fifth of a second standing still on a mid-range phone. Here it stays built. The home's
 * own destination is empty, and the other screens, which each fill the window, come over the real one.
 *
 * While another screen covers it, the home takes no touch, is not read out and is not drawn. Its owners are
 * its navigation entry's, so its view models, its saved state and everything that follows its lifecycle
 * work as they would inside the NavHost.
 */
@Composable
internal fun HomeLayer(navController: NavHostController, actions: HomeActions) {
    val backStack by navController.currentBackStack.collectAsState()
    val home = backStack.lastOrNull { it.destination.hasRoute<AppList>() } ?: return
    val savedState = rememberSaveableStateHolder()
    key(home.id) {
        home.LocalOwnersProvider(savedState) {
            HomeContent(home, isOnTop = home.id == backStack.last().id, navController, actions)
        }
    }
}

@Composable
private fun HomeContent(
    home: NavBackStackEntry,
    isOnTop: Boolean,
    navController: NavHostController,
    actions: HomeActions,
) {
    // Kept built, the home would also keep the keyboard of its search open over the screen that comes.
    val focusManager = LocalFocusManager.current
    LaunchedEffect(isOnTop) { if (!isOnTop) focusManager.clearFocus() }

    // The NavHost lists the home as visible while a screen comes over it or leaves it, but not during a back
    // gesture, when it only raises the entry it uncovers to STARTED.
    val visibleEntries = navController.visibleEntries.collectAsState()
    val state = home.lifecycle.currentStateFlow.collectAsState()
    val covered = remember(home) {
        derivedStateOf {
            visibleEntries.value.none { it.id == home.id } && !state.value.isAtLeast(Lifecycle.State.STARTED)
        }
    }
    // Not built under a screen it was never seen beneath, as when the activity is recreated on another one.
    var seen by remember { mutableStateOf(false) }
    if (!seen) {
        if (covered.value) return
        seen = true
    }
    KeptBuilt(isCovered = { covered.value }, isOnTop = isOnTop) {
        AppListScreen(
            viewModel = hiltViewModel(),
            onAppClick = actions.onAppClick,
            onExternalAppClick = actions.onExternalAppClick,
            onDeviceAppClick = actions.onDeviceAppClick,
            onNavigateToRepos = actions.onNavigateToRepos,
            onNavigateToSettings = actions.onNavigateToSettings,
            onNavigateToExploreCarousels = actions.onNavigateToExploreCarousels,
            onScanQr = actions.onScanQr,
            onFixGithubToken = actions.onFixGithubToken,
        )
    }
}
