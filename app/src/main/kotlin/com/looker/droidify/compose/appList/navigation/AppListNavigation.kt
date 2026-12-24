package com.looker.droidify.compose.appList.navigation

import androidx.compose.runtime.Immutable
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.navOptions
import com.looker.droidify.compose.theme.LocalIsTelevision
import com.looker.droidify.compose.theme.screen
import com.looker.droidify.compose.tv.TvHomeScreen
import kotlinx.serialization.Serializable

@Serializable
object AppList

fun NavController.navigateToAppList() {
    this.navigate(
        AppList,
        navOptions {
            launchSingleTop = true
            restoreState = true
        },
    )
}

/** Where the home screen, a phone's or a television's, leads to. */
@Immutable
class HomeActions(
    val onAppClick: (String) -> Unit,
    val onExternalAppClick: (String) -> Unit,
    val onDeviceAppClick: (String) -> Unit,
    val onNavigateToRepos: () -> Unit,
    val onNavigateToSettings: () -> Unit,
    val onNavigateToExploreCarousels: () -> Unit,
    val onScanQr: () -> Unit,
    val onFixGithubToken: () -> Unit,
)

/**
 * The home's destination. A phone's home lives under the NavHost (see [HomeLayer]), which leaves it empty
 * here. Android TV's, an entirely separate, Google-Play-TV-style one built for a D-pad, is composed in place:
 * TV screens are see-through, so one kept under the others would show through them.
 */
fun NavGraphBuilder.appList(actions: HomeActions) {
    screen<AppList> {
        if (LocalIsTelevision.current) {
            TvHomeScreen(
                viewModel = hiltViewModel(),
                onAppClick = actions.onAppClick,
                onExternalAppClick = actions.onExternalAppClick,
                onDeviceAppClick = actions.onDeviceAppClick,
                onNavigateToRepos = actions.onNavigateToRepos,
                onNavigateToSettings = actions.onNavigateToSettings,
                onFixGithubToken = actions.onFixGithubToken,
            )
        }
    }
}
