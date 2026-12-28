package com.akshay.musicplayer.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.dp
import com.akshay.musicplayer.ui.theme.ExpressiveMotion
import com.akshay.musicplayer.ui.theme.LocalReduceMotion

private val ScrubberStrokeWidth = 4.dp
private val ScrubberWavelength = 28.dp
private val ScrubberWaveSpeed = 24.dp
private val ScrubberThumbWidth = 4.dp
private val ScrubberThumbHeight = 18.dp
private val ScrubberThumbGap = 10.dp
private val ScrubberEdgeInset = 4.dp

/**
 * Interactive Material 3 Expressive playback scrubber built directly on Google's official
 * [LinearWavyProgressIndicator].
 *
 * - Waves smoothly while [isPlaying] is true and flattens smoothly to a straight track when paused.
 * - Uses an explicit touch target height (`48.dp` when [interactive], `14.dp` otherwise).
 * - Supports tap and horizontal drag seeking with accessibility range semantics.
 */
@Composable
fun ExpressiveWavyScrubber(
    progress: Float,
    isPlaying: Boolean,
    onSeek: (Float) -> Unit,
    onSeekFinished: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    thumbColor: Color = color,
    showThumb: Boolean = true,
    interactive: Boolean = true
) {
    val safeProgress = if (progress.isFinite()) progress.coerceIn(0f, 1f) else 0f

    val density = LocalDensity.current
    val currentOnSeek by rememberUpdatedState(onSeek)
    val currentOnSeekFinished by rememberUpdatedState(onSeekFinished)
    val currentShowThumb by rememberUpdatedState(showThumb)

    var isDragging by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf(safeProgress) }
    var widthPx by remember { mutableFloatStateOf(0f) }

    val safeDragProgress = if (dragProgress.isFinite()) dragProgress.coerceIn(0f, 1f) else 0f
    val displayProgress = (if (isDragging) safeDragProgress else safeProgress).coerceIn(0f, 1f)

    val reduceMotion = LocalReduceMotion.current
    val animatedAmplitude by animateFloatAsState(
        targetValue = if (isPlaying && !reduceMotion) 1f else 0f,
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "expressiveScrubberAmplitude"
    )

    val thumbScale by animateFloatAsState(
        targetValue = if (isDragging) 1.25f else 1f,
        animationSpec = ExpressiveMotion.pressSpring(),
        label = "expressiveScrubberThumbScale"
    )

    val activeStroke = remember(density) {
        Stroke(
            width = with(density) { ScrubberStrokeWidth.toPx() },
            cap = StrokeCap.Round
        )
    }

    val trackStroke = remember(density) {
        Stroke(
            width = with(density) { ScrubberStrokeWidth.toPx() },
            cap = StrokeCap.Round
        )
    }

    val edgeInsetDp = if (showThumb) ScrubberEdgeInset else 0.dp
    val containerHeight = if (interactive) 48.dp else 14.dp

    fun xToProgress(x: Float): Float {
        if (!x.isFinite() || widthPx <= 0f) return 0f
        val insetPx = if (currentShowThumb) with(density) { ScrubberEdgeInset.toPx() } else 0f
        val span = (widthPx - insetPx * 2f).coerceAtLeast(1f)
        return ((x - insetPx) / span).coerceIn(0f, 1f)
    }

    val interactionModifier = if (interactive) {
        Modifier
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(displayProgress, 0f..1f)
                setProgress { target ->
                    val clamped = if (target.isFinite()) target.coerceIn(0f, 1f) else 0f
                    dragProgress = clamped
                    currentOnSeek(clamped)
                    currentOnSeekFinished?.invoke()
                    true
                }
            }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val target = xToProgress(offset.x)
                    dragProgress = target
                    currentOnSeek(target)
                    currentOnSeekFinished?.invoke()
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        val target = xToProgress(offset.x)
                        dragProgress = target
                        currentOnSeek(target)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val target = xToProgress(change.position.x)
                        dragProgress = target
                        currentOnSeek(target)
                    },
                    onDragEnd = {
                        isDragging = false
                        currentOnSeekFinished?.invoke()
                    },
                    onDragCancel = {
                        isDragging = false
                        currentOnSeekFinished?.invoke()
                    }
                )
            }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(containerHeight)
            .onSizeChanged { widthPx = it.width.toFloat() }
            .then(interactionModifier),
        contentAlignment = Alignment.Center
    ) {
        LinearWavyProgressIndicator(
            progress = { displayProgress },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = edgeInsetDp),
            color = color,
            trackColor = trackColor,
            stroke = activeStroke,
            trackStroke = trackStroke,
            gapSize = if (showThumb) ScrubberThumbGap else WavyProgressIndicatorDefaults.LinearIndicatorTrackGapSize,
            stopSize = if (showThumb) 0.dp else WavyProgressIndicatorDefaults.LinearTrackStopIndicatorSize,
            amplitude = { p ->
                if (reduceMotion || p <= 0.001f || p >= 0.999f) 0f else animatedAmplitude
            },
            wavelength = ScrubberWavelength,
            waveSpeed = if (!reduceMotion && animatedAmplitude > 0.01f) ScrubberWaveSpeed else 0.dp
        )

        if (showThumb) {
            Canvas(modifier = Modifier.matchParentSize()) {
                if (size.width <= 0f || size.height <= 0f) return@Canvas
                val insetPx = ScrubberEdgeInset.toPx()
                val startX = insetPx
                val endX = (size.width - insetPx).coerceAtLeast(startX)
                val thumbX = startX + (endX - startX) * displayProgress
                val centerY = size.height * 0.5f

                val thumbWidthPx = ScrubberThumbWidth.toPx() * thumbScale
                val thumbHeightPx = ScrubberThumbHeight.toPx() * (1f + (thumbScale - 1f) * 0.45f)

                drawRoundRect(
                    color = thumbColor,
                    topLeft = Offset(
                        x = thumbX - thumbWidthPx * 0.5f,
                        y = centerY - thumbHeightPx * 0.5f
                    ),
                    size = Size(width = thumbWidthPx, height = thumbHeightPx),
                    cornerRadius = CornerRadius(thumbWidthPx * 0.5f, thumbWidthPx * 0.5f)
                )
            }
        }
    }
}
