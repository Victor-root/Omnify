package com.looker.droidify.compose.deviceApp.navigation

import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.looker.droidify.compose.deviceApp.DeviceAppScreen
import com.looker.droidify.compose.theme.AccentScreen
import com.looker.droidify.external.SourceDraft
import kotlinx.serialization.Serializable

/** The page of an app on the device Omnify has nothing to do with (see DeviceApp). */
@Serializable
data class DeviceAppDetail(val packageName: String)

fun NavController.navigateToDeviceAppDetail(packageName: String) {
    navigate(DeviceAppDetail(packageName))
}

fun NavGraphBuilder.deviceAppDetail(
    onBackClick: () -> Unit,
    onAddSource: (SourceDraft) -> Unit,
) {
    composable<DeviceAppDetail> {
        AccentScreen {
            DeviceAppScreen(
                viewModel = hiltViewModel(),
                onBackClick = onBackClick,
                onAddSource = onAddSource,
            )
        }
    }
}
