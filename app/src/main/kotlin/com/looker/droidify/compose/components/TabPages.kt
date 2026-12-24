package com.looker.droidify.compose.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import com.looker.droidify.compose.theme.EmphasizedAccelerate
import com.looker.droidify.compose.theme.EmphasizedDecelerate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * The pages of a row of tabs, side by side ([pager]): a swipe moves them with the finger, where the
 * screen lets it, and the page it settles on becomes the selected tab. A tab picked any other way (its
 * pill, a notification) fades through instead, as the system apps do: the pages fade out ([alpha]), the
 * picked one is put in place at once and fades in, while the tab pill glides over to it ([position]). A
 * whole screen width slid in a fraction of a second jumps visibly between frames, where a finger's drag
 * does not.
 */
@Stable
class TabPages internal constructor(
    val pager: PagerState,
    private val fade: Animatable<Float, *>,
    private val pill: Animatable<Float, *>,
) {
    internal var pillGliding by mutableStateOf(false)

    /** How opaque the pages are, for a layer over them: read it only while drawing. */
    val alpha: Float get() = fade.value

    /** Where the pages stand, from 0 for the first, for the tab pills to trade colours as they move (see
     *  [AccentPillTab]): read it only while drawing, so a drag recolours the tabs without recomposing. */
    val position: Float
        get() = if (pillGliding) pill.value else pager.currentPage + pager.currentPageOffsetFraction

    /** Fades the pages through to [page], the pill gliding over to it in [scope] meanwhile. */
    internal suspend fun fadeTo(page: Int, scope: CoroutineScope) {
        if (pager.currentPage == page) return
        pill.snapTo(pager.currentPage + pager.currentPageOffsetFraction)
        pillGliding = true
        scope.launch {
            try {
                pill.animateTo(page.toFloat(), tween(TAB_PILL_MS, easing = EmphasizedDecelerate))
            } finally {
                pillGliding = false
            }
        }
        fade.animateTo(0f, tween(TAB_FADE_OUT_MS, easing = EmphasizedAccelerate))
        pager.scrollToPage(page)
    }

    internal suspend fun fadeIn() {
        fade.animateTo(1f, tween(TAB_FADE_IN_MS, easing = EmphasizedDecelerate))
    }
}

/**
 * [TabPages] of [pageCount] pages, on [selected]: picked by the caller, it fades through to it, and
 * [onSettle] hears of each page a swipe settles on.
 */
@Composable
fun rememberTabPages(selected: Int, pageCount: Int, onSettle: (Int) -> Unit): TabPages {
    val pager = rememberPagerState(initialPage = selected) { pageCount }
    val pages = remember(pager) { TabPages(pager, Animatable(1f), Animatable(selected.toFloat())) }
    // Set while the pages go to a tab picked some other way, so that the page they settle on is not
    // taken for a choice of the user's.
    val steering = remember { mutableStateOf(false) }
    val settle by rememberUpdatedState(onSettle)
    LaunchedEffect(pages) {
        // The first page read is the one the pager started on, nobody's choice: taken for one, it put
        // the home back on Explore over the Updates tab the notification had just asked for.
        snapshotFlow { pager.settledPage }.drop(1).collect { page ->
            if (!steering.value) settle(page)
        }
    }
    LaunchedEffect(pages, selected) {
        steering.value = true
        try {
            pages.fadeTo(selected, this)
        } finally {
            steering.value = false
        }
        // Also brings the pages back from a fade cut short by a tab picked again before it ended.
        pages.fadeIn()
    }
    return pages
}

/**
 * The [pages] themselves, each of [content]. One is built as it is first shown or swiped to, or else ahead of
 * time: some time after the pages show, one after another, while [isIdle] and nobody is elsewhere. It is
 * then kept: building a page on the tap that picks it, or again each time it came back, stopped the screen
 * for a tenth to a fifth of a second. Out of sight, a page is not told what changes until it shows again.
 */
@Composable
fun TabPager(
    pages: TabPages,
    swipeable: Boolean,
    key: (page: Int) -> Any,
    modifier: Modifier = Modifier,
    isIdle: () -> Boolean = { true },
    content: @Composable (page: Int) -> Unit,
) {
    HorizontalPager(
        state = pages.pager,
        userScrollEnabled = swipeable,
        beyondViewportPageCount = pages.pager.pageCount,
        key = key,
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = pages.alpha },
    ) { page ->
        val showing = pages.isShowing(page)
        val built = pages.isBuilt(page, showing, isIdle)
        if (showing || built) {
            HeldWhileHidden(isHidden = !showing) { content(page) }
        }
    }
}

/** Whether [page] is on screen, or about to be under a finger's drag. */
@Composable
private fun TabPages.isShowing(page: Int): Boolean = remember(page) {
    derivedStateOf {
        page == pager.currentPage ||
            pager.isScrollInProgress && !pillGliding && abs(page - pager.currentPage) == 1
    }
}.value

/** Whether [page] has shown already, or its time to be built ahead has come. */
@Composable
private fun TabPages.isBuilt(page: Int, showing: Boolean, isIdle: () -> Boolean): Boolean {
    val isCovered = LocalScreenCovered.current
    val currentIsIdle by rememberUpdatedState(isIdle)
    var built by remember(page) { mutableStateOf(false) }
    if (!built) {
        LaunchedEffect(showing) {
            if (!showing) {
                delay(BUILD_AHEAD_MS * abs(page - pager.currentPage))
                snapshotFlow { currentIsIdle() && !isCovered() && !pager.isScrollInProgress }.first { it }
            }
            built = true
        }
    }
    return built
}

/** How long after the shown page the next one is built, and each further one after that. */
private const val BUILD_AHEAD_MS = 1200L

/** A tab picked rather than swiped to: how long the pages take to fade out, then in, and how long the
 *  tab pill takes to glide over. */
private const val TAB_FADE_OUT_MS = 100
private const val TAB_FADE_IN_MS = 200
private const val TAB_PILL_MS = 300
