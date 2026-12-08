package com.looker.droidify.compose.shortcuts

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Color
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.content.ContextCompat
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.DrawableCompat
import androidx.core.graphics.drawable.IconCompat
import com.looker.droidify.R
import com.looker.droidify.compose.MainComposeActivity
import com.looker.droidify.utility.common.device.isTelevision
import kotlin.math.roundToInt

/** Whether scanning a QR code is offered here: there is a camera, and it isn't a TV. */
fun Context.canScanQrCodes(): Boolean =
    packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) && !isTelevision()

private class LauncherShortcut(
    val id: String,
    val action: String,
    @param:StringRes val shortLabel: Int,
    @param:StringRes val longLabel: Int,
    @param:DrawableRes val glyph: Int,
)

private val SCAN_QR = LauncherShortcut(
    "scan_qr",
    MainComposeActivity.ACTION_SCAN_QR,
    R.string.scan_qr_short,
    R.string.scan_qr,
    R.drawable.ic_tabler_qrcode,
)

private val SEARCH = LauncherShortcut(
    "search",
    MainComposeActivity.ACTION_SEARCH,
    R.string.search,
    R.string.search,
    R.drawable.ic_tabler_search,
)

private val ADD_SOURCE = LauncherShortcut(
    "add_source",
    MainComposeActivity.ACTION_ADD_SOURCE,
    R.string.add_source_short,
    R.string.add_source_title,
    R.drawable.ic_tabler_plus,
)

private val UPDATES = LauncherShortcut(
    "updates",
    MainComposeActivity.ACTION_UPDATES,
    R.string.updates,
    R.string.updates,
    R.drawable.ic_home_tab_updates,
)

/**
 * The shortcuts a long press on the app's icon shows: scanning a QR code, searching, adding a source and
 * the updates. Published on every start rather than declared once, so that each opens the build it
 * belongs to (debug, beta and test have their own package) and its labels follow the app's language.
 * None on a TV, whose launcher shows no shortcuts, and no scanning where there is no camera.
 */
fun Context.updateLauncherShortcuts() {
    runCatching {
        if (isTelevision()) {
            ShortcutManagerCompat.removeAllDynamicShortcuts(this)
            return
        }
        val shortcuts = listOfNotNull(SCAN_QR.takeIf { canScanQrCodes() }, SEARCH, ADD_SOURCE, UPDATES)
        ShortcutManagerCompat.setDynamicShortcuts(
            this,
            shortcuts.mapIndexed { rank, shortcut ->
                ShortcutInfoCompat.Builder(this, shortcut.id)
                    .setShortLabel(getString(shortcut.shortLabel))
                    .setLongLabel(getString(shortcut.longLabel))
                    .setIcon(shortcutIcon(shortcut.glyph))
                    .setIntent(Intent(this, MainComposeActivity::class.java).setAction(shortcut.action))
                    .setRank(rank)
                    .build()
            },
        )
    }
}

/**
 * [glyph] in white on the dark ground of the app's own icon, drawn as an adaptive icon would be so the
 * launcher cuts it to its shape: one glyph of the app's, rather than a set of icon files per shortcut.
 */
private fun Context.shortcutIcon(@DrawableRes glyph: Int): IconCompat {
    val size = (ADAPTIVE_ICON_DP * resources.displayMetrics.density * ICON_SUPERSAMPLE).roundToInt()
    val bitmap = createBitmap(size, size)
    val canvas = Canvas(bitmap)
    canvas.drawColor(ContextCompat.getColor(this, R.color.ic_launcher_background))
    val drawable = DrawableCompat.wrap(checkNotNull(AppCompatResources.getDrawable(this, glyph)).mutate())
    DrawableCompat.setTint(drawable, Color.WHITE)
    val side = (size * GLYPH_SHARE).roundToInt()
    val start = (size - side) / 2
    drawable.setBounds(start, start, start + side, start + side)
    drawable.draw(canvas)
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        IconCompat.createWithAdaptiveBitmap(bitmap)
    } else {
        IconCompat.createWithBitmap(bitmap)
    }
}

/** An adaptive icon's canvas, of which only the middle two thirds always show. */
private const val ADAPTIVE_ICON_DP = 108

private const val ICON_SUPERSAMPLE = 2

/** How much of that canvas the glyph takes: inside the part no launcher shape cuts. */
private const val GLYPH_SHARE = 0.44
