package com.looker.droidify.compose.qrScan

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.looker.droidify.R
import com.looker.droidify.utility.common.device.isTelevision

/** Whether scanning a QR code is offered here: there is a camera, and it isn't a TV. */
fun Context.canScanQrCodes(): Boolean =
    packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) && !isTelevision()

/**
 * Puts "Scan a QR code" among the shortcuts a long press on the app's icon shows, opening [intent], or
 * takes it away where scanning isn't offered. Pushed on every start rather than declared once, so that
 * it names the build it opens (debug, beta, test each have their own package) and follows the app's
 * language.
 */
fun Context.updateScanShortcut(intent: Intent) {
    runCatching {
        if (!canScanQrCodes()) {
            ShortcutManagerCompat.removeDynamicShortcuts(this, listOf(SCAN_SHORTCUT_ID))
            return
        }
        val shortcut = ShortcutInfoCompat.Builder(this, SCAN_SHORTCUT_ID)
            .setShortLabel(getString(R.string.scan_qr_short))
            .setLongLabel(getString(R.string.scan_qr))
            .setIcon(IconCompat.createWithResource(this, R.drawable.ic_shortcut_scan_qr))
            .setIntent(intent)
            .build()
        ShortcutManagerCompat.pushDynamicShortcut(this, shortcut)
    }
}

private const val SCAN_SHORTCUT_ID = "scan_qr"
