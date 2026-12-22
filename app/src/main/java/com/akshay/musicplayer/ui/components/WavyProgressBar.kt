package com.akshay.musicplayer.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.akshay.musicplayer.ui.theme.ExpressiveMotion
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin

private const val TWO_PI = (2.0 * PI).toFloat()
private const val WAVE_SPEED_RAD_PER_SEC = 3.2f

private fun smoothstep(edgeFraction: Float): Float {
    val t = edgeFraction.coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/**
 * Signature Material 3 Expressive wavy progress bar.
 *
 * - Draws a travelling sine wave on the active segment while [isPlaying] is true and smoothly
 *   flattens to a straight rounded line when paused.
 * - Stops its frame ticker completely when `!isPlaying` so idle CPU/battery usage stays at 0%.
 * - Provides a vertical rounded pill thumb with a clean gap around it when [showThumb] is true.
 * - Ensures a `48.dp` minimum touch height when [interactive] is true and compact height otherwise.
 */
@Composable
fun WavyProgressBar(
    progress: Float,
    isPlaying: Boolean,
    activeColor: Color,
    trackColor: Color,
    onSeek: (Float) -> Unit,
    onSeekFinished: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    thumbColor: Color = activeColor,
    waveAmplitude: Dp = 3.5.dp,
    wavelength: Dp = 26.dp,
    strokeWidth: Dp = 3.5.dp,
    showThumb: Boolean = true,
    interactive: Boolean = true
) {
    val safeProgress = if (progress.isFinite()) progress.coerceIn(0f, 1f) else 0f
    val safeAmplitude = if (waveAmplitude.value.isFinite() && waveAmplitude > 0.dp) waveAmplitude else 0.dp
    val safeWavelength = if (wavelength.value.isFinite() && wavelength > 0.dp) wavelength else 26.dp
    val safeStrokeWidth = if (strokeWidth.value.isFinite() && strokeWidth > 0.dp) strokeWidth else 3.5.dp

    val density = LocalDensity.current
    val currentOnSeek by rememberUpdatedState(onSeek)
    val currentOnSeekFinished by rememberUpdatedState(onSeekFinished)
    val currentShowThumb by rememberUpdatedState(showThumb)
    val currentStrokeWidth by rememberUpdatedState(safeStrokeWidth)

    var isDragging by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf(safeProgress) }
    var widthPx by remember { mutableFloatStateOf(0f) }
    var phase by remember { mutableFloatStateOf(0f) }

    val safeDragProgress = if (dragProgress.isFinite()) dragProgress.coerceIn(0f, 1f) else 0f
    val effectiveProgress = (if (isDragging) safeDragProgress else safeProgress).coerceIn(0f, 1f)

    val animatedAmplitudeFraction by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "wavyProgressAmplitude"
    )

    val thumbScale by animateFloatAsState(
        targetValue = if (isDragging) 1.28f else 1f,
        animationSpec = ExpressiveMotion.pressSpring(),
        label = "wavyProgressThumbScale"
    )

    // Frame clock runs strictly while playing; zero ticks when paused.
    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        var lastFrameNanos = withFrameNanos { it }
        while (true) {
            val frameNanos = withFrameNanos { it }
            val dt = ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastFrameNanos = frameNanos
            phase = (phase + dt * WAVE_SPEED_RAD_PER_SEC) % TWO_PI
        }
    }

    val wavePath = remember { Path() }

    fun trackEdgeInsetPx(strokePx: Float, thumbOn: Boolean): Float {
        val halfStroke = strokePx * 0.5f
        return if (thumbOn) {
            val baseThumbW = max(strokePx * 1.15f, with(density) { 4.dp.toPx() })
            max(halfStroke, baseThumbW * 0.64f)
        } else {
            halfStroke
        }
    }

    fun xToProgress(x: Float): Float {
        if (!x.isFinite() || widthPx <= 0f) return 0f
        val strokePx = with(density) { currentStrokeWidth.toPx() }
        val inset = trackEdgeInsetPx(strokePx, currentShowThumb)
        val span = (widthPx - inset * 2f).coerceAtLeast(1f)
        return ((x - inset) / span).coerceIn(0f, 1f)
    }

    // Canvas wraps Spacer, which collapses to 0px height with defaultMinSize alone;
    // always apply a concrete height so constraints.hasFixedHeight is true.
    val resolvedHeight = if (interactive) {
        48.dp
    } else {
        val naturalHeight = safeStrokeWidth + safeAmplitude * 2f + 4.dp
        if (naturalHeight > 12.dp) naturalHeight else 12.dp
    }

    val interactionModifier = if (interactive) {
        Modifier
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(effectiveProgress, 0f..1f)
                setProgress { target ->
                    val clamped = target.coerceIn(0f, 1f)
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

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(resolvedHeight)
            .onSizeChanged { widthPx = it.width.toFloat() }
            .then(interactionModifier)
    ) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas

        val strokePx = safeStrokeWidth.toPx().coerceAtLeast(1f)
        val centerY = size.height * 0.5f

        val baseThumbWidthPx = max(strokePx * 1.15f, 4.dp.toPx())
        val baseThumbHeightPx = max(16.dp.toPx(), strokePx * 4f)
        val thumbWidthPx = baseThumbWidthPx * thumbScale
        val thumbHeightPx = baseThumbHeightPx * (1f + (thumbScale - 1f) * 0.45f)

        val inset = trackEdgeInsetPx(strokePx, showThumb)
        val startX = inset
        val endX = (size.width - inset).coerceAtLeast(startX)
        val trackSpan = (endX - startX).coerceAtLeast(0f)
        val thumbX = startX + trackSpan * effectiveProgress

        val gapPx = if (showThumb) baseThumbWidthPx * 0.5f + 5.dp.toPx() else 0f
        val activeEndX = if (showThumb) {
            (thumbX - gapPx).coerceAtLeast(startX)
        } else {
            thumbX
        }
        val inactiveStartX = if (showThumb) {
            (thumbX + gapPx).coerceAtMost(endX)
        } else {
            thumbX
        }

        // Inactive flat track
        if (endX > inactiveStartX) {
            drawLine(
                color = trackColor,
                start = Offset(inactiveStartX, centerY),
                end = Offset(endX, centerY),
                strokeWidth = strokePx,
                cap = StrokeCap.Round
            )
        }

        // Active wavy (or flattened when paused) segment
        if (activeEndX > startX) {
            val amplitudePx = safeAmplitude.toPx() * animatedAmplitudeFraction.coerceIn(0f, 1.25f)
            val wavelengthPx = safeWavelength.toPx().coerceAtLeast(4f)

            if (amplitudePx < 0.15f) {
                drawLine(
                    color = activeColor,
                    start = Offset(startX, centerY),
                    end = Offset(activeEndX, centerY),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round
                )
            } else {
                val frequency = TWO_PI / wavelengthPx
                val stepPx = 2.dp.toPx().coerceAtLeast(2f)
                val endTaperSpan = wavelengthPx * 0.30f
                val startTaperSpan = wavelengthPx * 0.18f

                wavePath.reset()
                var x = startX
                var isFirst = true

                while (true) {
                    val clampedX = if (x >= activeEndX) activeEndX else x
                    val startTaper = smoothstep((clampedX - startX) / startTaperSpan)
                    val endTaper = smoothstep((activeEndX - clampedX) / endTaperSpan)
                    val localAmp = amplitudePx * startTaper * endTaper
                    val y = centerY + sin((clampedX - startX) * frequency - phase) * localAmp

                    if (isFirst) {
                        wavePath.moveTo(clampedX, y)
                        isFirst = false
                    } else {
                        wavePath.lineTo(clampedX, y)
                    }

                    if (clampedX >= activeEndX) break
                    x += stepPx
                }

                drawPath(
                    path = wavePath,
                    color = activeColor,
                    style = Stroke(
                        width = strokePx,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }

        // Vertical rounded pill thumb
        if (showThumb) {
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
