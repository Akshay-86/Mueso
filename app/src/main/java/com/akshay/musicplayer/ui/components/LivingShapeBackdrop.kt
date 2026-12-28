package com.akshay.musicplayer.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.akshay.musicplayer.ui.theme.ExpressiveBoomShape
import com.akshay.musicplayer.ui.theme.ExpressiveClover4Shape
import com.akshay.musicplayer.ui.theme.ExpressiveCookie12Shape
import com.akshay.musicplayer.ui.theme.ExpressiveCookie9Shape
import com.akshay.musicplayer.ui.theme.ExpressiveFlowerShape
import com.akshay.musicplayer.ui.theme.ExpressiveGemShape
import com.akshay.musicplayer.ui.theme.ExpressiveGhostishShape
import com.akshay.musicplayer.ui.theme.ExpressivePuffyShape
import com.akshay.musicplayer.ui.theme.ExpressiveSoftBurstShape
import com.akshay.musicplayer.ui.theme.ExpressiveVerySunnyShape
import com.akshay.musicplayer.ui.theme.LocalReduceMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private val LivingShapePool: List<Shape> = listOf(
    ExpressiveSoftBurstShape,
    ExpressiveFlowerShape,
    ExpressiveCookie9Shape,
    ExpressiveCookie12Shape,
    ExpressiveClover4Shape,
    ExpressiveVerySunnyShape,
    ExpressivePuffyShape,
    ExpressiveGemShape,
    ExpressiveBoomShape,
    ExpressiveGhostishShape
)

@Immutable
private data class LivingShapeSpec(
    val shape: Shape,
    val colorIndex: Int,
    val anchorXFraction: Float,
    val anchorYFraction: Float,
    val sizeFraction: Float,
    val initialAngleDeg: Float,
    val rotationDirection: Float,
    val rotationDurationMs: Int,
    val driftDurationMs: Int,
    val driftRadiusFraction: Float,
    val driftPhaseRad: Float,
    val scaleDurationMs: Int,
    val scaleMin: Float,
    val scaleMax: Float
)

/**
 * Ambient Material 3 Expressive backdrop of randomized organic shapes that gently rotate,
 * breathe, and orbit in draw-phase [graphicsLayer] transforms with zero per-frame allocations.
 */
@Composable
fun LivingShapeBackdrop(
    modifier: Modifier = Modifier,
    seedKey: Any? = Unit,
    colors: List<Color> = listOf(
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.36f),
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.30f)
    ),
    shapeCount: Int = 3,
    motionIntensity: Float = 1f
) {
    val count = shapeCount.coerceIn(0, LivingShapePool.size)
    if (count == 0 || colors.isEmpty()) {
        Box(modifier = modifier.fillMaxSize())
        return
    }

    val safeIntensity = if (motionIntensity.isFinite()) motionIntensity.coerceAtLeast(0f) else 1f
    val specs = remember(seedKey, count) {
        val random = Random(System.nanoTime() xor (seedKey?.hashCode()?.toLong() ?: 0L))
        val selectedShapes = LivingShapePool.shuffled(random).take(count)
        List(count) { index ->
            LivingShapeSpec(
                shape = selectedShapes[index],
                colorIndex = index,
                anchorXFraction = 0.12f + random.nextFloat() * 0.76f,
                anchorYFraction = 0.12f + random.nextFloat() * 0.76f,
                sizeFraction = 0.36f + random.nextFloat() * 0.24f,
                initialAngleDeg = random.nextFloat() * 360f,
                rotationDirection = if (random.nextBoolean()) 1f else -1f,
                rotationDurationMs = 18_000 + random.nextInt(16_000),
                driftDurationMs = 12_000 + random.nextInt(10_000),
                driftRadiusFraction = 0.06f + random.nextFloat() * 0.07f,
                driftPhaseRad = random.nextFloat() * (2f * PI.toFloat()),
                scaleDurationMs = 7_500 + random.nextInt(5_500),
                scaleMin = 0.90f,
                scaleMax = 1.12f
            )
        }
    }

    val reduceMotion = LocalReduceMotion.current
    val transition = if (!reduceMotion) {
        rememberInfiniteTransition(label = "livingShapeBackdrop")
    } else {
        null
    }
    val density = LocalDensity.current
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    val minDimPx = min(containerSize.width, containerSize.height).toFloat()

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = it }
    ) {
        if (containerSize.width > 0 && containerSize.height > 0 && minDimPx > 0f) {
            specs.forEachIndexed { index, spec ->
                val shapeSizePx = (minDimPx * spec.sizeFraction).coerceAtLeast(1f)
                val shapeSizeDp = with(density) { shapeSizePx.toDp() }.coerceAtLeast(1.dp)
                val baseX = containerSize.width * spec.anchorXFraction - shapeSizePx * 0.5f
                val baseY = containerSize.height * spec.anchorYFraction - shapeSizePx * 0.5f
                val shapeColor = colors[spec.colorIndex % colors.size]

                val motionModifier = if (transition != null) {
                    val rotationProgress by transition.animateFloat(
                        initialValue = 0f,
                        targetValue = 360f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(
                                durationMillis = spec.rotationDurationMs,
                                easing = LinearEasing
                            ),
                            repeatMode = RepeatMode.Restart
                        ),
                        label = "livingRotation_$index"
                    )
                    val orbitAngle by transition.animateFloat(
                        initialValue = spec.driftPhaseRad,
                        targetValue = spec.driftPhaseRad + (2f * PI.toFloat()),
                        animationSpec = infiniteRepeatable(
                            animation = tween(
                                durationMillis = spec.driftDurationMs,
                                easing = LinearEasing
                            ),
                            repeatMode = RepeatMode.Restart
                        ),
                        label = "livingOrbit_$index"
                    )
                    val breathingScale by transition.animateFloat(
                        initialValue = spec.scaleMin,
                        targetValue = spec.scaleMax,
                        animationSpec = infiniteRepeatable(
                            animation = tween(
                                durationMillis = spec.scaleDurationMs,
                                easing = FastOutSlowInEasing
                            ),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "livingScale_$index"
                    )
                    val driftRadiusPx = minDimPx * spec.driftRadiusFraction * safeIntensity

                    Modifier.graphicsLayer {
                        translationX = baseX + cos(orbitAngle) * driftRadiusPx
                        translationY = baseY + sin(orbitAngle) * driftRadiusPx
                        rotationZ = spec.initialAngleDeg +
                            rotationProgress * spec.rotationDirection * safeIntensity
                        val s = 1f + (breathingScale - 1f) * safeIntensity
                        scaleX = s
                        scaleY = s
                    }
                } else {
                    Modifier.graphicsLayer {
                        translationX = baseX
                        translationY = baseY
                        rotationZ = 0f
                        scaleX = 1f
                        scaleY = 1f
                    }
                }

                Box(
                    modifier = Modifier
                        .size(shapeSizeDp)
                        .then(motionModifier)
                        .clip(spec.shape)
                        .background(shapeColor)
                )
            }
        }
    }
}
