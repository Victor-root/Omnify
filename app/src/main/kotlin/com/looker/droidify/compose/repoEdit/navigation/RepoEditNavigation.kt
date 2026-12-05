package com.looker.droidify.compose.repoEdit.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.navOptions
import androidx.navigation.toRoute
import com.looker.droidify.compose.repoEdit.RepoEditScreen
import com.looker.droidify.compose.theme.screen
import kotlinx.serialization.Serializable

@Serializable
data class RepoEdit(val repoId: Int? = null)

fun NavController.navigateToRepoEdit(repoId: Int? = null) {
    this.navigate(
        RepoEdit(repoId),
        navOptions {
            launchSingleTop = true
        },
    )
}

fun NavGraphBuilder.repoEdit(
    onBackClick: () -> Unit,
) {
    screen<RepoEdit> { backStackEntry ->
        val repoEdit = backStackEntry.toRoute<RepoEdit>()
        RepoEditScreen(
            repoId = repoEdit.repoId,
            onBackClick = onBackClick,
        )
    }
}
