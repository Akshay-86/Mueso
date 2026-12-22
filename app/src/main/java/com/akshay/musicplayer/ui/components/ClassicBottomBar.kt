package com.akshay.musicplayer.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akshay.musicplayer.ui.theme.ExpressiveMotion
import com.akshay.musicplayer.ui.theme.ExpressivePillShape
import com.akshay.musicplayer.ui.theme.LocalAccentColor
import com.akshay.musicplayer.ui.theme.LocalIsPureBlack
import com.akshay.musicplayer.ui.theme.expressivePressScale

enum class ClassicNavTab(val title: String, val icon: ImageVector) {
    LIBRARY("Library", Icons.Default.LibraryMusic),
    EXPLORE("Explore", Icons.Default.Explore),
    SETTINGS("Settings", Icons.Default.Settings)
}

@Composable
fun ClassicBottomBar(
    currentTab: ClassicNavTab,
    isDarkMode: Boolean = true,
    onTabSelected: (ClassicNavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentColor.current
    val isPureBlack = LocalIsPureBlack.current
    val bgColor = when {
        isPureBlack -> Color(0xFF151519)
        isDarkMode -> Color(0xFF1E1E26)
        else -> Color(0xFFF2F1F7)
    }
    val onAccent = if (accent.luminance() > 0.45f) Color(0xFF101014) else Color.White
    val activeLabelColor = if (isDarkMode) Color.White else Color(0xFF121218)
    val inactiveColor = if (isDarkMode) Color.White.copy(alpha = 0.62f) else Color(0xFF5A5A6A)
    val shadowColor = if (isDarkMode) Color.Black.copy(alpha = 0.55f) else Color.Black.copy(alpha = 0.14f)
    val pillShape = RoundedCornerShape(32.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = if (isDarkMode) 14.dp else 10.dp,
                    shape = pillShape,
                    ambientColor = shadowColor,
                    spotColor = shadowColor
                )
                .clip(pillShape)
                .background(bgColor)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ClassicNavTab.entries.forEach { tab ->
                val isSelected = tab == currentTab
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()

                val indicatorWidth by animateDpAsState(
                    targetValue = if (isSelected) 62.dp else 32.dp,
                    animationSpec = ExpressiveMotion.spatialSpring(),
                    label = "tabIndicatorWidth"
                )
                val indicatorColor by animateColorAsState(
                    targetValue = if (isSelected) accent else Color.Transparent,
                    animationSpec = ExpressiveMotion.effectsSpring(),
                    label = "tabIndicatorColor"
                )
                val iconColor by animateColorAsState(
                    targetValue = if (isSelected) onAccent else inactiveColor,
                    animationSpec = ExpressiveMotion.effectsSpring(),
                    label = "tabIconColor"
                )
                val labelColor by animateColorAsState(
                    targetValue = if (isSelected) activeLabelColor else inactiveColor,
                    animationSpec = ExpressiveMotion.effectsSpring(),
                    label = "tabLabelColor"
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .expressivePressScale(isPressed, pressedScale = 0.92f)
                        .clip(ExpressivePillShape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = { onTabSelected(tab) }
                        )
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(indicatorWidth)
                            .height(32.dp)
                            .clip(ExpressivePillShape)
                            .background(indicatorColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.title,
                            tint = iconColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    Text(
                        text = tab.title,
                        color = labelColor,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                        letterSpacing = if (isSelected) (-0.1).sp else 0.sp
                    )
                }
            }
        }
    }
}
