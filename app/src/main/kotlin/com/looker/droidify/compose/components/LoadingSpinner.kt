package com.looker.droidify.compose.components

import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer

/**
 * [CircularWavyProgressIndicator] with an explicit, neutral track colour instead of the default
 * container role: that role reads the same raw-vivid colour as the indicator itself when
 * ScopedAccentColor's icon-matching mode is on (see Theme.kt's withVividAccent), making the track and
 * the indicator indistinguishable. A plain surface tone keeps the track visible in every mode and
 * scope, the same fix already applied to the download/install progress bars (see
 * DownloadWavyProgressIndicator in InstallProgress.kt) and the supported-languages one.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LoadingSpinner(modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.primary) {
    // A layer of its own, see LoadingBar.
    SpinnerOrDots(modifier.graphicsLayer(), color) {
        CircularWavyProgressIndicator(
            modifier = it,
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
    }
}

/**
 * The straight-line counterpart of [LoadingSpinner], with the same track-colour fix, for waits that
 * span a row rather than sit inside one: a bar drawn across the available width reads as "this whole
 * strip is busy" where a small circle reads as one detail loading.
 *
 * Pass a width-constraining modifier ([androidx.compose.foundation.layout.fillMaxWidth] and any
 * padding); the indicator's own height is left to Material so it matches every other wavy bar in the
 * app (download and install progress, sync, supported languages).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LoadingBar(modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.primary) {
    // A layer of its own: its wave moves on every frame, and without one, each frame drew again the
    // whole of whatever it sits in, the whole of an app page's column for the spinner under its card.
    BarOrDots(modifier.graphicsLayer(), color) {
        LinearWavyProgressIndicator(
            modifier = it,
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
    }
}

/**
 * A synchronisation's bar, beside its percentage: always moving, as part of what it waits for reports
 * nothing. Where nothing moves, it fills up to [fraction] instead.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SyncBar(fraction: Float?, color: Color, modifier: Modifier = Modifier) {
    // A layer of its own, see LoadingBar.
    val layered = modifier.graphicsLayer()
    val trackColor = color.copy(alpha = 0.24f)
    if (fraction == null || animationsEnabled()) {
        BarOrDots(layered, color) { LinearWavyProgressIndicator(it, color, trackColor) }
    } else {
        LinearWavyProgressIndicator(
            progress = { fraction },
            modifier = layered,
            color = color,
            trackColor = trackColor,
            amplitude = NoWave,
        )
    }
}
