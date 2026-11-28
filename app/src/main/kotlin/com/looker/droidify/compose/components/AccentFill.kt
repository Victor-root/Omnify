package com.looker.droidify.compose.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * The accent fading to a darker tone of itself: the fill of the surfaces carrying on from the header in
 * its colour, such as the Updates tab's "Everything is up to date" card and "Update all" button. Content
 * on it takes the theme's onPrimary.
 */
@Composable
fun accentFill(): Brush {
    val accent = MaterialTheme.colorScheme.primary
    return remember(accent) { Brush.linearGradient(listOf(accent, lerp(accent, Color.Black, DARKENING))) }
}

/** How far towards black the fill's far end goes. */
private const val DARKENING = 0.28f
