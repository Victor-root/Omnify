package com.looker.droidify.compose.qrScan.navigation

import android.content.Intent
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.navOptions
import com.looker.droidify.compose.qrScan.QrScanScreen
import com.looker.droidify.compose.theme.screen
import kotlinx.serialization.Serializable

@Serializable
object QrScan

fun NavController.navigateToQrScan() {
    this.navigate(
        QrScan,
        navOptions {
            launchSingleTop = true
        },
    )
}

fun NavGraphBuilder.qrScan(
    onBackClick: () -> Unit,
    onScanned: (Intent) -> Unit,
) {
    screen<QrScan> {
        QrScanScreen(onBackClick = onBackClick, onScanned = onScanned)
    }
}
