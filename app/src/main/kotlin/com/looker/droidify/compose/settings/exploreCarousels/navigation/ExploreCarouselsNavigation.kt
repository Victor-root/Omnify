package com.looker.droidify.compose.settings.exploreCarousels.navigation

import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.navOptions
import com.looker.droidify.compose.settings.exploreCarousels.ExploreCarouselsScreen
import com.looker.droidify.compose.theme.screen
import kotlinx.serialization.Serializable

@Serializable
object ExploreCarousels

fun NavController.navigateToExploreCarousels() {
    this.navigate(
        ExploreCarousels,
        navOptions {
            launchSingleTop = true
            restoreState = true
        },
    )
}

fun NavGraphBuilder.exploreCarousels(onBackClick: () -> Unit) {
    screen<ExploreCarousels> {
        ExploreCarouselsScreen(
            viewModel = hiltViewModel(),
            onBackClick = onBackClick,
        )
    }
}
