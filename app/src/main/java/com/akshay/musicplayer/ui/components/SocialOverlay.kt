package com.akshay.musicplayer.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.akshay.musicplayer.domain.models.SocialMetrics
import com.akshay.musicplayer.ui.theme.ExpressiveClover4Shape
import com.akshay.musicplayer.ui.theme.ExpressiveCookie9Shape
import com.akshay.musicplayer.ui.theme.ExpressiveMotion
import com.akshay.musicplayer.ui.theme.ExpressiveSoftBurstShape
import com.akshay.musicplayer.ui.theme.ExpressiveSquircleShape
import com.akshay.musicplayer.ui.theme.expressivePressScale

@Composable
fun SocialOverlay(
    metrics: SocialMetrics?,
    onLikeClick: (Boolean) -> Unit = {},
    onShareClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isLiked = remember { mutableStateOf(false) }
    val liked = isLiked.value
    val tonalContainer = MaterialTheme.colorScheme.surfaceContainerHigh
    val tonalContent = MaterialTheme.colorScheme.onSurface
    val likedContainerColor = MaterialTheme.colorScheme.error
    val likedContentColor = if (likedContainerColor.luminance() > 0.45f) Color(0xFF101014) else Color.White

    val heartScale by animateFloatAsState(
        targetValue = if (liked) 1.18f else 1f,
        animationSpec = ExpressiveMotion.pressSpring(),
        label = "HeartScale"
    )
    val likeBadgeColor by animateColorAsState(
        targetValue = if (liked) likedContainerColor else tonalContainer,
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "LikeBadgeColor"
    )
    val likeIconColor by animateColorAsState(
        targetValue = if (liked) likedContentColor else tonalContent,
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "LikeIconColor"
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Like — Expressive Cookie9 badge with animated morph & spring bounce
            val likeInteraction = remember { MutableInteractionSource() }
            val likePressed by likeInteraction.collectIsPressedAsState()

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .expressivePressScale(pressed = likePressed)
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clickable(
                            interactionSource = likeInteraction,
                            indication = null,
                            role = Role.Button
                        ) {
                            isLiked.value = !isLiked.value
                            onLikeClick(isLiked.value)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(ExpressiveCookie9Shape)
                            .background(likeBadgeColor)
                            .indication(likeInteraction, ripple(bounded = true)),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedContent(
                            targetState = liked,
                            transitionSpec = {
                                (scaleIn(
                                    initialScale = 0.65f,
                                    animationSpec = ExpressiveMotion.spatialSpring()
                                ) + fadeIn(ExpressiveMotion.effectsSpring()))
                                    .togetherWith(
                                        scaleOut(
                                            targetScale = 0.65f,
                                            animationSpec = ExpressiveMotion.effectsSpring()
                                        ) + fadeOut(ExpressiveMotion.effectsSpring())
                                    )
                            },
                            label = "LikeHeartAnim"
                        ) { isNowLiked ->
                            Icon(
                                imageVector = if (isNowLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = if (isNowLiked) "Unlike" else "Like",
                                tint = likeIconColor,
                                modifier = Modifier
                                    .size(21.dp)
                                    .graphicsLayer {
                                        scaleX = heartScale
                                        scaleY = heartScale
                                    }
                            )
                        }
                    }
                }
                Text(
                    text = metrics?.likeCount ?: "-",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = tonalContent.copy(alpha = 0.72f)
                )
            }

            SocialIconWithLabel(
                icon = Icons.Default.ChatBubbleOutline,
                contentDescription = "Comments",
                label = metrics?.commentCount ?: "-",
                shape = ExpressiveSquircleShape,
                containerColor = tonalContainer,
                contentColor = tonalContent,
                onClick = { /* TODO */ }
            )

            SocialIconWithLabel(
                icon = Icons.Default.Share,
                contentDescription = "Share",
                label = metrics?.shareCount ?: "-",
                shape = ExpressiveClover4Shape,
                containerColor = tonalContainer,
                contentColor = tonalContent,
                onClick = onShareClick
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ExpressiveIconBadge(
                imageVector = Icons.Default.FileDownload,
                contentDescription = "Download",
                containerColor = tonalContainer,
                contentColor = tonalContent,
                shape = ExpressiveSquircleShape,
                size = 44.dp,
                iconSize = 20.dp,
                onClick = { /* TODO */ }
            )

            ExpressiveIconBadge(
                imageVector = Icons.Default.Repeat,
                contentDescription = "Repeat",
                containerColor = tonalContainer,
                contentColor = tonalContent,
                shape = ExpressiveSoftBurstShape,
                size = 44.dp,
                iconSize = 20.dp,
                onClick = { /* TODO */ }
            )
        }
    }
}

@Composable
private fun SocialIconWithLabel(
    icon: ImageVector,
    contentDescription: String?,
    label: String,
    shape: Shape,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        ExpressiveIconBadge(
            imageVector = icon,
            contentDescription = contentDescription,
            containerColor = containerColor,
            contentColor = contentColor,
            shape = shape,
            size = 44.dp,
            iconSize = 20.dp,
            onClick = onClick
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = contentColor.copy(alpha = 0.72f)
        )
    }
}
