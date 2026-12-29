package com.akshay.musicplayer.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akshay.musicplayer.domain.models.ActiveAudioFormat
import com.akshay.musicplayer.ui.theme.ExpressiveMotion
import com.akshay.musicplayer.ui.theme.ExpressivePillShape
import com.akshay.musicplayer.ui.theme.ActiveAppFontFamily
import com.akshay.musicplayer.ui.theme.expressivePressScale
import com.akshay.musicplayer.ui.theme.tabularTextStyle

/**
 * Audiophile quality capsule pill displayed in player screens and miniplayers.
 * Displays real-time audio format quality (FLAC, Hi-Res, MP3, etc.) using HCT tonal roles.
 */
@Composable
fun AudioQualityCapsule(
    audioFormat: ActiveAudioFormat,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val colorScheme = MaterialTheme.colorScheme
    val isHiRes = audioFormat.isHiRes
    val isLossless = audioFormat.isLossless

    val targetBadgeColor = when {
        isHiRes -> colorScheme.onTertiaryContainer
        isLossless -> colorScheme.onPrimaryContainer
        else -> colorScheme.onSurfaceVariant
    }

    val targetContainerBg = when {
        isHiRes -> colorScheme.tertiaryContainer.copy(alpha = 0.92f)
        isLossless -> colorScheme.primaryContainer.copy(alpha = 0.90f)
        else -> colorScheme.surfaceContainerHigh.copy(alpha = 0.78f)
    }

    val badgeColor by animateColorAsState(
        targetValue = targetBadgeColor,
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "audioQualityInk"
    )
    val containerBg by animateColorAsState(
        targetValue = targetContainerBg,
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "audioQualityBg"
    )

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    Surface(
        modifier = modifier
            .then(if (onClick != null) Modifier.expressivePressScale(pressed = isPressed) else Modifier)
            .clip(ExpressivePillShape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                } else Modifier
            ),
        shape = ExpressivePillShape,
        color = containerBg,
        tonalElevation = if (isHiRes || isLossless) 2.dp else 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(badgeColor)
            )

            Text(
                text = audioFormat.pillLabel,
                style = tabularTextStyle(
                    MaterialTheme.typography.labelSmall.copy(
                        fontFamily = ActiveAppFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.35.sp
                    )
                ),
                color = badgeColor
            )
        }
    }
}
