package com.akshay.musicplayer.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Material 3 Expressive spring tokens tuned for tactile spatial movement and calm effect transitions.
 */
object ExpressiveMotion {
    fun <T> spatialSpring(): SpringSpec<T> = spring(
        dampingRatio = 0.68f,
        stiffness = Spring.StiffnessMediumLow
    )

    fun <T> effectsSpring(): SpringSpec<T> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium
    )

    fun <T> pressSpring(): SpringSpec<T> = spring(
        dampingRatio = 0.55f,
        stiffness = Spring.StiffnessMedium
    )
}

/**
 * Scales the element with a bouncy expressive press spring using a draw-phase graphicsLayer transform.
 */
fun Modifier.expressivePressScale(
    pressed: Boolean,
    pressedScale: Float = 0.93f
): Modifier = composed {
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = ExpressiveMotion.pressSpring(),
        label = "expressivePressScale"
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
