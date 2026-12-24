package com.looker.droidify.compose.settings.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.dp
import com.looker.droidify.compose.theme.LocalIsTelevision
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

/**
 * The setting a search result (or a warning elsewhere) leads to: the [section] it is in and the [title]
 * of its row, or of the row titled [fallback] while that one is not shown. The section's list scrolls
 * to the row, which lights up.
 */
@Stable
class SettingsTarget {
    var section by mutableStateOf<SettingsSection?>(null)
        private set
    var title by mutableStateOf<String?>(null)
        private set
    private var fallback: String? = null
    internal var row: LayoutCoordinates? = null

    fun set(section: SettingsSection, title: String, fallback: String? = null) {
        row = null
        this.fallback = fallback
        this.title = title
        this.section = section
    }

    internal fun useFallback(): Boolean {
        title = fallback ?: return false
        fallback = null
        return true
    }

    internal fun clear() {
        section = null
        title = null
        fallback = null
        row = null
    }
}

/** Given to the settings' list only: rows elsewhere have nothing to look for. */
val LocalSettingsTarget = staticCompositionLocalOf<SettingsTarget?> { null }

private const val FLASH_MS = 350
private const val FLASH_HOLD_MS = 500L
private const val FLASH_ALPHA = 0.22f

// The section is still sliding in: lit at once, the row would be dark again by the time it is there.
private const val ARRIVAL_MS = 350L

/** Where on the screen the row is set: in its upper part. */
private const val TARGET_POSITION = 0.35f

/** Takes [listState], the list of [section], to the row [target] asks for, once that is its section. */
@Composable
fun GoToSettingsTarget(target: SettingsTarget, section: SettingsSection?, listState: LazyListState) {
    LaunchedEffect(target.section, section) {
        if (section == null || target.section != section) return@LaunchedEffect
        // The list may come a few frames after its state, on a section still being built.
        snapshotFlow { listState.layoutInfo.totalItemsCount }.first { it > 0 }
        if (!listState.findRow(target) && !(target.useFallback() && listState.findRow(target))) {
            listState.scrollToItem(0)
            target.clear()
        }
    }
}

/** Goes down the list until the row is laid out, then sets it in the upper part of the screen. */
private suspend fun LazyListState.findRow(target: SettingsTarget): Boolean {
    var index = 0
    while (target.row?.isAttached != true) {
        if (index >= layoutInfo.totalItemsCount) return false
        // Everything on screen has been looked at: on to what comes below it.
        if (index > 0) index = maxOf(index, (layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0) + 1)
        scrollToItem(index++)
        // One frame to compose the item, the next to have its place.
        withFrameNanos {}
        withFrameNanos {}
    }
    val row = target.row ?: return false
    scrollBy(row.positionInRoot().y - row.findRootCoordinates().size.height * TARGET_POSITION)
    return true
}

/** On the row titled [title]: tells where it is while a search result leads to it, and lights it up. */
@Composable
internal fun Modifier.settingsTarget(title: String): Modifier {
    val target = LocalSettingsTarget.current ?: return this
    if (target.title != title) return this
    val flash = remember { Animatable(0f) }
    val color = MaterialTheme.colorScheme.primary
    // Across the whole card on a touch screen, whose own padding keeps the row in from its edges.
    val edge = if (LocalIsTelevision.current) 0.dp else SettingsCardSidePadding
    LaunchedEffect(Unit) {
        delay(ARRIVAL_MS)
        flash.animateTo(FLASH_ALPHA, tween(FLASH_MS))
        delay(FLASH_HOLD_MS)
        flash.animateTo(0f, tween(FLASH_MS * 2))
        target.clear()
    }
    return onGloballyPositioned { target.row = it }
        .drawBehind {
            val side = edge.toPx()
            drawRoundRect(
                color = color,
                topLeft = Offset(-side, 0f),
                size = Size(size.width + side * 2, size.height),
                cornerRadius = CornerRadius(20.dp.toPx()),
                alpha = flash.value,
            )
        }
}
