package com.akshay.musicplayer.ui.theme

import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

private const val TWO_PI = 2.0 * PI

/**
 * Precomputed normalized polygon points in `[-1f, 1f]` interleaved as `[x0, y0, x1, y1, ...]`.
 * Caching unit vertices avoids trigonometry allocations during layout or animation frames.
 */
private fun sampleSuperellipse(
    exponent: Double,
    sampleCount: Int = 120
): FloatArray {
    val points = FloatArray(sampleCount * 2)
    val power = 2.0 / exponent
    for (i in 0 until sampleCount) {
        val angle = (i.toDouble() / sampleCount) * TWO_PI
        val cosA = cos(angle)
        val sinA = sin(angle)
        val x = sign(cosA) * abs(cosA).pow(power)
        val y = sign(sinA) * abs(sinA).pow(power)
        points[i * 2] = x.toFloat()
        points[i * 2 + 1] = y.toFloat()
    }
    return points
}

private fun sampleScallopedPolar(
    lobes: Int,
    amplitude: Double,
    lobePower: Double,
    startAngleRad: Double = -PI / 2.0,
    samplesPerLobe: Int = 14,
    normalizeToBox: Boolean = false
): FloatArray {
    val sampleCount = lobes * samplesPerLobe
    val raw = FloatArray(sampleCount * 2)
    val baseRadius = 1.0 - amplitude
    var maxAbsX = 0f
    var maxAbsY = 0f

    for (i in 0 until sampleCount) {
        val theta = (i.toDouble() / sampleCount) * TWO_PI
        val wave = (cos(lobes * theta) + 1.0) * 0.5
        val r = baseRadius + amplitude * wave.pow(lobePower)
        val angle = startAngleRad + theta
        val x = (r * cos(angle)).toFloat()
        val y = (r * sin(angle)).toFloat()
        raw[i * 2] = x
        raw[i * 2 + 1] = y
        maxAbsX = max(maxAbsX, abs(x))
        maxAbsY = max(maxAbsY, abs(y))
    }

    if (normalizeToBox) {
        val extent = max(maxAbsX, maxAbsY)
        if (extent > 0f) {
            val scale = 1f / extent
            for (i in raw.indices) {
                raw[i] *= scale
            }
        }
    }

    return raw
}

/**
 * Emits a closed C1-smooth path through precomputed normalized vertices using midpoint
 * quadratic Bézier curves.
 */
private fun Path.addSmoothClosedPolygon(
    points: FloatArray,
    centerX: Float,
    centerY: Float,
    radiusX: Float,
    radiusY: Float
) {
    val count = points.size / 2
    if (count < 3 || radiusX <= 0f || radiusY <= 0f) return

    val lastIdx = (count - 1) * 2
    val firstX = centerX + points[0] * radiusX
    val firstY = centerY + points[1] * radiusY
    val lastX = centerX + points[lastIdx] * radiusX
    val lastY = centerY + points[lastIdx + 1] * radiusY

    moveTo((lastX + firstX) * 0.5f, (lastY + firstY) * 0.5f)
    for (i in 0 until count) {
        val idx = i * 2
        val nextIdx = ((i + 1) % count) * 2
        val px = centerX + points[idx] * radiusX
        val py = centerY + points[idx + 1] * radiusY
        val nx = centerX + points[nextIdx] * radiusX
        val ny = centerY + points[nextIdx + 1] * radiusY
        quadraticTo(px, py, (px + nx) * 0.5f, (py + ny) * 0.5f)
    }
    close()
}

private fun polarShape(
    points: FloatArray,
    inscribedSquare: Boolean = true
): Shape = GenericShape { size, _ ->
    if (size.width <= 0f || size.height <= 0f) return@GenericShape
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val rx = if (inscribedSquare) min(cx, cy) else cx
    val ry = if (inscribedSquare) min(cx, cy) else cy
    addSmoothClosedPolygon(points, cx, cy, rx, ry)
}

private val SquirclePoints = sampleSuperellipse(exponent = 3.6, sampleCount = 120)
private val Cookie9Points = sampleScallopedPolar(
    lobes = 9,
    amplitude = 0.125,
    lobePower = 0.75,
    samplesPerLobe = 14
)
private val Cookie12Points = sampleScallopedPolar(
    lobes = 12,
    amplitude = 0.095,
    lobePower = 0.78,
    samplesPerLobe = 12
)
private val SoftBurstPoints = sampleScallopedPolar(
    lobes = 10,
    amplitude = 0.175,
    lobePower = 1.15,
    samplesPerLobe = 14
)
private val Clover4Points = sampleScallopedPolar(
    lobes = 4,
    amplitude = 0.28,
    lobePower = 0.68,
    startAngleRad = -PI / 4.0,
    samplesPerLobe = 24,
    normalizeToBox = true
)
private val VerySunnyPoints = sampleScallopedPolar(
    lobes = 12,
    amplitude = 0.155,
    lobePower = 1.48,
    samplesPerLobe = 14
)

/**
 * Continuous superellipse/squircle (~0.30–0.34 rounded feel) that scales cleanly to rectangles.
 */
val ExpressiveSquircleShape: Shape = polarShape(SquirclePoints, inscribedSquare = false)

/**
 * 9-lobed soft scalloped Material 3 Expressive cookie badge (inscribed for safe rotation).
 */
val ExpressiveCookie9Shape: Shape = polarShape(Cookie9Points, inscribedSquare = true)

/**
 * 12-lobed soft scalloped badge (inscribed for safe rotation).
 */
val ExpressiveCookie12Shape: Shape = polarShape(Cookie12Points, inscribedSquare = true)

/**
 * 10-point soft rounded starburst halo (inscribed for safe rotation).
 */
val ExpressiveSoftBurstShape: Shape = polarShape(SoftBurstPoints, inscribedSquare = true)

/**
 * 4-leaf rounded clover filling its square bounds cleanly.
 */
val ExpressiveClover4Shape: Shape = polarShape(Clover4Points, inscribedSquare = true)

/**
 * 12-point slightly sharper rounded sun (inscribed for safe rotation).
 */
val ExpressiveVerySunnyShape: Shape = polarShape(VerySunnyPoints, inscribedSquare = true)

/**
 * Full capsule pill shape.
 */
val ExpressivePillShape: Shape = RoundedCornerShape(50)

/**
 * Returns the corner radius fraction for smooth morphing buttons (e.g. Play/Pause squircle <-> circle).
 */
fun expressiveMorphRadius(
    isActive: Boolean,
    activeFraction: Float = 0.50f,
    inactiveFraction: Float = 0.28f
): Float = if (isActive) activeFraction else inactiveFraction
