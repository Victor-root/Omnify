package com.looker.droidify.compose.easterEgg.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.navOptions
import com.looker.droidify.compose.easterEgg.EasterEggScreen
import com.looker.droidify.compose.theme.screen
import kotlinx.serialization.Serializable

@Serializable
object EasterEgg

fun NavController.navigateToEasterEgg() {
    navigate(
        EasterEgg,
        navOptions {
            launchSingleTop = true
        },
    )
}

fun NavGraphBuilder.easterEgg(onBackClick: () -> Unit) {
    screen<EasterEgg> {
        EasterEggScreen(onBackClick = onBackClick)
    }
}
