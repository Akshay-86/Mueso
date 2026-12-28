package com.akshay.musicplayer.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Official Material 3 Expressive morphing-polygon indeterminate loading indicator.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveLoadingIndicator(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    size: Dp = 44.dp
) {
    LoadingIndicator(
        modifier = modifier.size(size),
        color = color
    )
}

/**
 * Official Material 3 Expressive morphing-polygon loading indicator inside a tonal container.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveContainedLoadingIndicator(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    indicatorColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    size: Dp = 56.dp
) {
    ContainedLoadingIndicator(
        modifier = modifier.size(size),
        containerColor = containerColor,
        indicatorColor = indicatorColor
    )
}

/**
 * Official Material 3 Expressive determinate circular wavy progress indicator.
 */
@Composable
fun ExpressiveCircularWavyProgress(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    size: Dp = 40.dp
) {
    val density = LocalDensity.current
    val strokeWidthDp = (size.value * 0.085f).coerceIn(2.5f, 4.5f).dp
    val stroke = remember(density, strokeWidthDp) {
        Stroke(
            width = with(density) { strokeWidthDp.toPx() },
            cap = StrokeCap.Round
        )
    }

    CircularWavyProgressIndicator(
        progress = {
            val raw = progress()
            if (raw.isFinite()) raw.coerceIn(0f, 1f) else 0f
        },
        modifier = modifier.size(size),
        color = color,
        trackColor = trackColor,
        stroke = stroke,
        trackStroke = stroke
    )
}
