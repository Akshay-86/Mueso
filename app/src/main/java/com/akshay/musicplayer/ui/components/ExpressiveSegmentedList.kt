package com.akshay.musicplayer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.akshay.musicplayer.ui.theme.expressivePressScale

/**
 * Returns Material 3 Expressive segmented-list corner geometry for an item at [index] within [count].
 * - Single item: all corners [outerRadius]
 * - First item: top corners [outerRadius], bottom corners [innerRadius]
 * - Middle item: all corners [innerRadius]
 * - Last item: top corners [innerRadius], bottom corners [outerRadius]
 */
fun expressiveSegmentedShape(
    index: Int,
    count: Int,
    outerRadius: Dp = 24.dp,
    innerRadius: Dp = 4.dp
): Shape = when {
    count <= 1 -> RoundedCornerShape(outerRadius)
    index <= 0 -> RoundedCornerShape(
        topStart = outerRadius,
        topEnd = outerRadius,
        bottomEnd = innerRadius,
        bottomStart = innerRadius
    )
    index >= count - 1 -> RoundedCornerShape(
        topStart = innerRadius,
        topEnd = innerRadius,
        bottomEnd = outerRadius,
        bottomStart = outerRadius
    )
    else -> RoundedCornerShape(innerRadius)
}

/**
 * Vertical container for grouped Material 3 Expressive segmented list items.
 */
@Composable
fun ExpressiveSegmentedGroup(
    modifier: Modifier = Modifier,
    verticalSpacing: Dp = 2.5.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(verticalSpacing),
        content = content
    )
}

/**
 * Single row/card within an [ExpressiveSegmentedGroup], clipped to position-aware corners with
 * optional tactile tonal ripple and expressive press scale.
 */
@Composable
fun ExpressiveSegmentedItem(
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = expressiveSegmentedShape(index = index, count = count)

    val itemModifier = if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        val pressed by interactionSource.collectIsPressedAsState()
        modifier
            .fillMaxWidth()
            .expressivePressScale(pressed = pressed, pressedScale = 0.985f)
            .clip(shape)
            .background(containerColor)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick
            )
            .heightIn(min = 48.dp)
    } else {
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(containerColor)
    }

    Box(
        modifier = itemModifier,
        contentAlignment = Alignment.CenterStart,
        content = content
    )
}
