package com.looker.droidify.compose.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.looker.droidify.network.DOWNLOAD_PERCENT_MAX
import java.text.NumberFormat
import kotlin.math.roundToInt

/** Where a corner of the icon is probed, as a share of its side: deep enough to sit inside a rounded
 *  square's corner arc, yet still outside a circle's edge. */
private const val CornerProbe = 0.1f

/** At or below this alpha a probed pixel counts as empty. */
private const val EmptyAlpha = 16

/** Room left around the widest percentage (100 %) inside the pill that rides the ring. */
private val PercentPillPaddingX = 6.dp
private val PercentPillPaddingY = 2.dp

/** How the ring's progress catches up with each new reading of the download: smoothly, so the ring and
 *  the pill glide instead of stepping. */
private val ProgressSpring = spring<Float>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow)

/** Whether this rendered icon is a round logo: something is drawn at its centre, but all four corners
 *  are empty. A full square icon, or the card every icon sits on on Android TV, fills its corners. */
private fun ImageBitmap.isRoundLogo(): Boolean {
    val pixel = IntArray(1)
    fun alphaAt(x: Float, y: Float): Int {
        val startX = (x * (width - 1)).toInt()
        val startY = (y * (height - 1)).toInt()
        readPixels(pixel, startX = startX, startY = startY, width = 1, height = 1)
        return pixel[0] ushr 24
    }
    val ends = listOf(CornerProbe, 1f - CornerProbe)
    return alphaAt(0.5f, 0.5f) > EmptyAlpha && ends.all { x -> ends.all { y -> alphaAt(x, y) <= EmptyAlpha } }
}

/**
 * An app's [icon] as an update shows it: while [isUpdating] (downloaded or installed by "update all",
 * or installed from the app's page), a wavy ring runs all the way around it, filling with
 * [updateFraction] and spinning while a download's size is unknown. While it is known, a pill with the
 * percentage rides the ring's leading end, so the icon itself stays fully visible. [idleBadge] (the
 * installed check) is drawn over it the rest of the time. Shared by the phone's tiles and the TV's
 * cards, so an update reads the same on both.
 */
@Composable
fun UpdateRingIcon(
    isUpdating: Boolean,
    updateFraction: () -> Float?,
    modifier: Modifier = Modifier,
    idleBadge: @Composable BoxScope.() -> Unit = {},
    icon: @Composable () -> Unit,
) {
    // The ring follows the icon's outline: a rounded square, or a circle for a round logo. The icon is a
    // caller-supplied slot with no shape to read, so it is recorded here and its corners are looked at
    // when the update starts, and only then: a layer for every tile of every list was a tenth of what a
    // tile costs to build.
    var roundIcon by remember { mutableStateOf(false) }
    val iconLayer = if (isUpdating) rememberGraphicsLayer() else null
    if (iconLayer != null) {
        LaunchedEffect(iconLayer) {
            // Not drawn into the layer yet: wait for that first frame.
            withFrameNanos { }
            roundIcon = iconLayer.size != IntSize.Zero && iconLayer.toImageBitmap().isRoundLogo()
        }
    }
    Box(contentAlignment = Alignment.Center, modifier = modifier) {
        Box(
            modifier = if (iconLayer == null) {
                Modifier
            } else {
                Modifier.drawWithContent {
                    iconLayer.record { this@drawWithContent.drawContent() }
                    drawLayer(iconLayer)
                }
            },
        ) {
            icon()
        }
        if (isUpdating) {
            UpdateRing(
                cornerSize = if (roundIcon) CornerSize(50) else MaterialTheme.shapes.large.topStart,
                updateFraction = updateFraction,
                modifier = Modifier.matchParentSize(),
            )
        } else {
            idleBadge()
        }
    }
}

/** The ring and its pill, apart from the icon so that a new reading of [updateFraction] composes them alone. */
@Composable
private fun UpdateRing(cornerSize: CornerSize, updateFraction: () -> Float?, modifier: Modifier = Modifier) {
    val fraction = updateFraction()
    // Read only where it is drawn or placed.
    val shown = animateFloatAsState(fraction ?: 0f, ProgressSpring, label = "updateFraction")
    val shownFraction = remember(shown) { { shown.value } }
    Box(modifier = modifier) {
        OutlineWavyProgressIndicator(cornerSize = cornerSize, progress = shownFraction.takeIf { fraction != null })
        if (fraction != null) RingPercentPill(cornerSize = cornerSize, fraction = shownFraction)
    }
}

/** The percentage of [fraction] in a pill centred on the ring's leading end around its box. */
@Composable
private fun RingPercentPill(cornerSize: CornerSize, fraction: () -> Float) {
    // A locale change recreates the activity, so one instance per icon is enough.
    val percent = remember { NumberFormat.getPercentInstance() }
    val style = MaterialTheme.typography.labelSmall
    val textMeasurer = rememberTextMeasurer()
    // Sized once for the widest reading (100 %), so it keeps the same size as the number climbs.
    val widest = remember(percent, style) { textMeasurer.measure(percent.format(1.0), style).size }
    val density = LocalDensity.current
    val pillSize = with(density) {
        DpSize(
            width = widest.width.toDp() + PercentPillPaddingX * 2,
            height = widest.height.toDp() + PercentPillPaddingY * 2,
        )
    }
    // Held at 99 % like every download's percentage (see downloadPercentBy). Only a change of the whole
    // percent redraws the text, not every frame of the glide.
    val shownPercent by remember(fraction) {
        derivedStateOf { (fraction() * 100).toInt().coerceAtMost(DOWNLOAD_PERCENT_MAX) }
    }
    val outline = remember { RingOutline() }
    Layout(
        modifier = Modifier.fillMaxSize(),
        content = {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(pillSize)
                    .background(MaterialTheme.colorScheme.primary, CircleShape),
            ) {
                Text(
                    text = percent.format(shownPercent / 100.0),
                    style = style,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
        },
    ) { measurables, constraints ->
        val pill = measurables.single().measure(Constraints())
        layout(constraints.maxWidth, constraints.maxHeight) {
            val size = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
            val tip = outline.positionAt(this@Layout, size, cornerSize, fraction())
            pill.place(
                (tip.x - pill.width / 2f).roundToInt(),
                (tip.y - pill.height / 2f).roundToInt(),
            )
        }
    }
}

/** Where along the ring around a box of a given size and corners a share of its length falls. */
private class RingOutline {
    private val measure = PathMeasure()
    private var size = Size.Zero
    private var radius = -1f

    fun positionAt(density: Density, size: Size, cornerSize: CornerSize, fraction: Float): Offset {
        val radius = cornerSize.toPx(size, density)
        if (size != this.size || radius != this.radius) {
            this.size = size
            this.radius = radius
            measure.setPath(density.outlineOf(size, cornerSize), true)
        }
        return measure.getPosition(fraction.coerceIn(0f, 1f) * measure.length)
    }
}

/** The check in an installed app's icon corner, phone tile and TV card alike. */
@Composable
fun BoxScope.InstalledCheck(size: Dp = 22.dp) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .align(Alignment.TopEnd)
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary),
    ) {
        Icon(
            imageVector = Icons.Filled.Check,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(size * 14 / 22),
        )
    }
}
