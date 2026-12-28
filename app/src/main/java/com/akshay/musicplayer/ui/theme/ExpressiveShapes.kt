package com.akshay.musicplayer.ui.theme

import android.graphics.Matrix
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.toPath
import kotlin.math.min

private fun fitUnitPathToSize(
    androidPath: AndroidPath,
    size: Size,
    rotationDegrees: Float,
    fitSquare: Boolean
): Outline {
    val matrix = Matrix()
    if (rotationDegrees != 0f) {
        matrix.postRotate(rotationDegrees, 0.5f, 0.5f)
    }
    if (fitSquare) {
        val side = min(size.width, size.height)
        val dx = (size.width - side) * 0.5f
        val dy = (size.height - side) * 0.5f
        matrix.postScale(side, side)
        matrix.postTranslate(dx, dy)
    } else {
        matrix.postScale(size.width, size.height)
    }
    androidPath.transform(matrix)
    return Outline.Generic(androidPath.asComposePath())
}

/**
 * Non-composable [Shape] wrapper around an androidx.graphics.shapes [RoundedPolygon] normalized
 * to `[0, 1] x [0, 1]`, safe for top-level reusable shape constants.
 */
@Immutable
class RoundedPolygonShape(
    private val polygon: RoundedPolygon,
    private val rotationDegrees: Float = 0f,
    private val fitSquare: Boolean = true
) : Shape {
    private val normalizedPolygon: RoundedPolygon = polygon.normalized()

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = AndroidPath()
        normalizedPolygon.toPath(path)
        return fitUnitPathToSize(path, size, rotationDegrees, fitSquare)
    }
}

/**
 * Smoothly morphs between two [RoundedPolygon] shapes using [Morph] at [percentage] in `[0f, 1f]`.
 */
@Immutable
class MorphPolygonShape(
    private val morph: Morph,
    private val percentage: Float,
    private val rotationDegrees: Float = 0f,
    private val fitSquare: Boolean = true
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = AndroidPath()
        morph.toPath(progress = percentage.coerceIn(0f, 1f), path = path)
        return fitUnitPathToSize(path, size, rotationDegrees, fitSquare)
    }
}

/**
 * Official Material 3 Expressive rounded square/squircle that scales cleanly to rectangles.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
val ExpressiveSquircleShape: Shape = RoundedPolygonShape(
    polygon = MaterialShapes.Square,
    fitSquare = false
)

/**
 * 9-lobed Material 3 Expressive cookie badge (inscribed for safe rotation).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
val ExpressiveCookie9Shape: Shape = RoundedPolygonShape(MaterialShapes.Cookie9Sided)

/**
 * 12-lobed Material 3 Expressive cookie badge (inscribed for safe rotation).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
val ExpressiveCookie12Shape: Shape = RoundedPolygonShape(MaterialShapes.Cookie12Sided)

/**
 * Soft rounded starburst halo (inscribed for safe rotation).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
val ExpressiveSoftBurstShape: Shape = RoundedPolygonShape(MaterialShapes.SoftBurst)

/**
 * 4-leaf rounded clover filling its square bounds cleanly.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
val ExpressiveClover4Shape: Shape = RoundedPolygonShape(MaterialShapes.Clover4Leaf)

/**
 * Slightly sharper rounded sun badge (inscribed for safe rotation).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
val ExpressiveVerySunnyShape: Shape = RoundedPolygonShape(MaterialShapes.VerySunny)

/**
 * Full capsule pill shape.
 */
val ExpressivePillShape: Shape = RoundedCornerShape(50)

// Additional official Material 3 Expressive shapes for Stage 3 surfaces & accents
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
val ExpressiveFlowerShape: Shape = RoundedPolygonShape(MaterialShapes.Flower)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
val ExpressiveHeartShape: Shape = RoundedPolygonShape(MaterialShapes.Heart)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
val ExpressiveGemShape: Shape = RoundedPolygonShape(MaterialShapes.Gem)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
val ExpressiveBunShape: Shape = RoundedPolygonShape(MaterialShapes.Bun)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
val ExpressivePuffyShape: Shape = RoundedPolygonShape(MaterialShapes.Puffy)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
val ExpressiveGhostishShape: Shape = RoundedPolygonShape(MaterialShapes.Ghostish)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
val ExpressiveBoomShape: Shape = RoundedPolygonShape(MaterialShapes.Boom)

/**
 * Returns the corner radius fraction for smooth morphing buttons (e.g. Play/Pause squircle <-> circle).
 */
fun expressiveMorphRadius(
    isActive: Boolean,
    activeFraction: Float = 0.50f,
    inactiveFraction: Float = 0.28f
): Float = if (isActive) activeFraction else inactiveFraction
