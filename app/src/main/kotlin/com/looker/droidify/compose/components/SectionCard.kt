package com.looker.droidify.compose.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.ZeroCornerSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.looker.droidify.compose.theme.LocalAccentBarColor
import com.looker.droidify.compose.theme.LocalOnAccentBarColor

/**
 * A section of a page as one card like the app page's own ([PremiumCard]), its [title], when it has one,
 * on a band in the accent across its top, with [icon]: the settings' sections, and the repositories'. A
 * tap on the band runs [onBandClick] when given, [bandEnd] closing the band (a chevron folding the
 * section away, say).
 */
@Composable
fun SectionCard(
    title: String?,
    @DrawableRes icon: Int?,
    modifier: Modifier = Modifier,
    onBandClick: (() -> Unit)? = null,
    bandEnd: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    PremiumCard(modifier = modifier.padding(start = 8.dp, end = 8.dp, top = 14.dp)) {
        Column {
            if (title != null) SectionCardBand(title, icon, onBandClick, bandEnd)
            Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp), content = content)
        }
    }
}

/** A section card's name, on a band in the accent across its top. */
@Composable
private fun SectionCardBand(
    title: String,
    @DrawableRes icon: Int?,
    onClick: (() -> Unit)?,
    end: (@Composable RowScope.() -> Unit)?,
) {
    val onAccent = LocalOnAccentBarColor.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(LocalAccentBarColor.current)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        if (icon != null) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = onAccent,
                modifier = Modifier.size(18.dp),
            )
        }
        Text(
            text = title,
            color = onAccent,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.weight(1f),
        )
        end?.invoke(this)
    }
}

/** The rows of a [lazySectionCard], each with the key its lazy item takes. */
class LazySectionCardScope {
    internal val rows = mutableListOf<Pair<Any, @Composable () -> Unit>>()

    fun row(key: Any, content: @Composable () -> Unit) {
        rows += key to content
    }
}

/**
 * A [SectionCard] whose rows are items of the list it is in, only built as they come on screen: a card
 * of many rows built in one go held a page's opening for a third of a second on a modest phone. Drawn
 * piece by piece, its band, each row and its end, the frame's colours carried from each piece to the
 * next as they run down the card. The band folds the rows away and back ([collapsed], [onToggle]).
 */
fun LazyListScope.lazySectionCard(
    key: String,
    title: @Composable () -> String,
    @DrawableRes icon: Int?,
    collapsed: Boolean,
    onToggle: () -> Unit,
    build: LazySectionCardScope.() -> Unit,
) {
    val rows = if (collapsed) emptyList() else LazySectionCardScope().apply(build).rows
    // The band, then each row, the last of them ending the card: a piece of its own for the end was
    // shorter than the card's rounded corners, which then came out notched.
    val pieces = rows.size + 1
    item(key = "$key-band", contentType = "section-band") {
        SectionCardPiece(index = 0, pieces = pieces, modifier = Modifier.padding(top = 14.dp)) {
            SectionCardBand(
                title = title(),
                icon = icon,
                onClick = onToggle,
                end = {
                    Icon(
                        imageVector = if (collapsed) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                        contentDescription = null,
                        tint = LocalOnAccentBarColor.current,
                    )
                },
            )
            Spacer(Modifier.height(if (rows.isEmpty()) 16.dp else 8.dp))
        }
    }
    rows.forEachIndexed { index, (rowKey, content) ->
        item(key = rowKey, contentType = "section-row") {
            SectionCardPiece(index = index + 1, pieces = pieces, modifier = Modifier.animateItem()) {
                Column(Modifier.padding(horizontal = 4.dp)) { content() }
                if (index == rows.lastIndex) Spacer(Modifier.height(8.dp))
            }
        }
    }
}

/**
 * Piece [index] of [pieces] of a [lazySectionCard]: white, in the card's frame, rounded at the top for
 * the first and at the bottom for the last, its sides in the colours the frame has that far down.
 */
@Composable
private fun SectionCardPiece(
    index: Int,
    pieces: Int,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val card = MaterialTheme.shapes.large
    val first = index == 0
    val last = index == pieces - 1
    val colors = premiumBorderColors(MaterialTheme.colorScheme.primary)
    val surface = MaterialTheme.colorScheme.surface
    Column(
        modifier = modifier
            .padding(horizontal = 8.dp)
            .fillMaxWidth()
            .drawWithCache {
                val width = 1.dp.toPx()
                val radius = CornerRadius(card.topStart.toPx(size, this))
                // The card drawn past this piece's open ends and cut there, so only its sides show: round
                // rectangles, which the GPU draws as they are, where a path of the same outline took a
                // modest phone's frames.
                val top = if (first) 0f else -2 * radius.x
                val bottom = if (last) size.height else size.height + 2 * radius.x
                val brush = Brush.verticalGradient(
                    listOf(colors.at(index.toFloat() / pieces), colors.at((index + 1f) / pieces)),
                )
                onDrawBehind {
                    clipRect {
                        drawRoundRect(surface, Offset(0f, top), Size(size.width, bottom - top), radius)
                        drawRoundRect(
                            brush = brush,
                            topLeft = Offset(width / 2, top + width / 2),
                            size = Size(size.width - width, bottom - top - width),
                            cornerRadius = CornerRadius(radius.x - width / 2),
                            style = Stroke(width),
                        )
                    }
                }
            }
            // The band's accent kept within the card's rounded top.
            .then(if (first) Modifier.clip(card.copy(bottomStart = ZeroCornerSize, bottomEnd = ZeroCornerSize)) else Modifier),
        content = content,
    )
}

/** The colour [fraction] of the way along colours evenly spread from the first to the last. */
private fun List<Color>.at(fraction: Float): Color {
    val position = fraction.coerceIn(0f, 1f) * (size - 1)
    val from = position.toInt().coerceAtMost(size - 2)
    return lerp(this[from], this[from + 1], position - from)
}
