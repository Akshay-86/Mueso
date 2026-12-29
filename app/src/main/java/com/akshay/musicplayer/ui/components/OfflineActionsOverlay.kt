package com.akshay.musicplayer.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.AvTimer
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akshay.musicplayer.ui.theme.ExpressiveMotion
import com.akshay.musicplayer.ui.theme.ExpressivePillShape
import com.akshay.musicplayer.ui.theme.ExpressiveSquircleShape
import com.akshay.musicplayer.ui.theme.ActiveAppFontFamily
import com.akshay.musicplayer.ui.theme.expressivePressScale
import com.akshay.musicplayer.ui.theme.tabularTextStyle

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OfflineActionsOverlay(
    modifier: Modifier = Modifier,
    isShuffleEnabled: Boolean = false,
    repeatMode: Int = 0, // 0 = OFF, 1 = ALL, 2 = ONE
    sleepTimerStatus: String? = null,
    queueSize: Int = 0,
    isOnlineSong: Boolean = false,
    isDownloading: Boolean = false,
    downloadProgress: Float = 0f,
    isDownloaded: Boolean = false,
    isSleepTimerActive: Boolean = false,
    sleepTimerLabel: String? = null,
    onSleepTimerClick: () -> Unit = {},
    onShuffleClick: () -> Unit = {},
    onRepeatClick: () -> Unit = {},
    onQueueClick: () -> Unit = {},
    onDownloadClick: () -> Unit = {},
    onDownloadLongClick: () -> Unit = {},
    onCancelDownloadClick: () -> Unit = {},
    onAddToPlaylistClick: () -> Unit = {}
) {
    val colorScheme = MaterialTheme.colorScheme
    val accentColor = colorScheme.primary
    val completedColor = colorScheme.tertiary
    val tabularLabelStyle = tabularTextStyle(
        MaterialTheme.typography.labelSmall.copy(
            fontFamily = ActiveAppFontFamily,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = 10.sp
        )
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Full-width tonal pill marquee status bar
        if (sleepTimerStatus != null) {
            Box(
                modifier = Modifier
                    .padding(horizontal = 32.dp, vertical = 4.dp)
                    .clip(ExpressivePillShape)
                    .background(accentColor.copy(alpha = 0.16f))
                    .padding(horizontal = 14.dp, vertical = 5.dp)
            ) {
                Text(
                    text = sleepTimerStatus,
                    style = tabularLabelStyle.copy(fontSize = 12.sp, lineHeight = 14.sp),
                    color = accentColor,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.basicMarquee(
                        iterations = Int.MAX_VALUE,
                        repeatDelayMillis = 1500,
                        initialDelayMillis = 800,
                        velocity = 40.dp
                    )
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.Bottom
        ) {
            // Download Button with Progress Indicator & Completed Checkmark
            if (isOnlineSong) {
                val dlInteraction = remember { MutableInteractionSource() }
                val isDlPressed by dlInteraction.collectIsPressedAsState()
                val dlBg by animateColorAsState(
                    targetValue = when {
                        isDownloaded -> completedColor.copy(alpha = 0.22f)
                        isDownloading -> accentColor.copy(alpha = 0.20f)
                        else -> Color.White.copy(alpha = 0.10f)
                    },
                    animationSpec = ExpressiveMotion.effectsSpring(),
                    label = "dlBg"
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    val labelText = when {
                        isDownloaded -> "Saved"
                        isDownloading -> if (downloadProgress > 0f) "${(downloadProgress * 100).toInt()}%" else "Saving..."
                        else -> null
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedContent(
                            targetState = labelText,
                            transitionSpec = {
                                (fadeIn(tween(140)) + scaleIn(initialScale = 0.8f, animationSpec = ExpressiveMotion.spatialSpring()))
                                    .togetherWith(fadeOut(tween(100)) + scaleOut(targetScale = 0.8f, animationSpec = tween(100)))
                            },
                            label = "DlLabelAnim"
                        ) { text ->
                            if (text != null) {
                                Text(
                                    text = text,
                                    style = tabularLabelStyle,
                                    color = if (isDownloaded) completedColor else accentColor,
                                    maxLines = 1,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .combinedClickable(
                                interactionSource = dlInteraction,
                                indication = null,
                                enabled = !isDownloaded,
                                onClick = {
                                    if (isDownloading) {
                                        onCancelDownloadClick()
                                    } else if (!isDownloaded) {
                                        onDownloadClick()
                                    }
                                },
                                onLongClick = {
                                    if (!isDownloading && !isDownloaded) {
                                        onDownloadLongClick()
                                    }
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .expressivePressScale(pressed = isDlPressed, pressedScale = 0.88f)
                                .clip(ExpressiveSquircleShape)
                                .background(dlBg),
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                isDownloading -> {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        if (downloadProgress > 0f) {
                                            ExpressiveCircularWavyProgress(
                                                progress = { downloadProgress },
                                                size = 26.dp,
                                                color = accentColor,
                                                trackColor = Color.White.copy(alpha = 0.24f)
                                            )
                                        } else {
                                            ExpressiveLoadingIndicator(
                                                size = 26.dp,
                                                color = accentColor
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Cancel Download",
                                            tint = accentColor,
                                            modifier = Modifier.size(11.dp)
                                        )
                                    }
                                }
                                isDownloaded -> {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Downloaded",
                                        tint = completedColor,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                else -> {
                                    Icon(
                                        imageVector = Icons.Default.Download,
                                        contentDescription = "Download Song",
                                        tint = Color.White.copy(alpha = 0.88f),
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Add to Online Playlist Button (for Online Songs)
            if (isOnlineSong) {
                val playlistInteraction = remember { MutableInteractionSource() }
                val isPlaylistPressed by playlistInteraction.collectIsPressedAsState()
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(modifier = Modifier.fillMaxWidth().height(16.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .combinedClickable(
                                interactionSource = playlistInteraction,
                                indication = null,
                                onClick = onAddToPlaylistClick
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .expressivePressScale(pressed = isPlaylistPressed, pressedScale = 0.88f)
                                .clip(ExpressiveSquircleShape)
                                .background(Color.White.copy(alpha = 0.08f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.PlaylistPlay,
                                contentDescription = "Add to Online Playlist",
                                tint = Color.White.copy(alpha = 0.88f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            // Sleep Timer
            val sleepInteraction = remember { MutableInteractionSource() }
            val isSleepPressed by sleepInteraction.collectIsPressedAsState()
            val sleepTint by animateColorAsState(
                if (isSleepTimerActive) accentColor else Color.White.copy(alpha = 0.90f),
                animationSpec = ExpressiveMotion.effectsSpring(),
                label = "sleepTint"
            )
            val sleepBg by animateColorAsState(
                if (isSleepTimerActive) accentColor.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.08f),
                animationSpec = ExpressiveMotion.effectsSpring(),
                label = "sleepBg"
            )
            val sleepScale by animateFloatAsState(
                targetValue = if (isSleepTimerActive) 1.06f else 1f,
                animationSpec = ExpressiveMotion.spatialSpring(),
                label = "sleepScale"
            )
            val sleepRotation by animateFloatAsState(
                targetValue = if (isSleepTimerActive) 20f else 0f,
                animationSpec = ExpressiveMotion.spatialSpring(),
                label = "sleepRotation"
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = sleepTimerLabel,
                        transitionSpec = {
                            (fadeIn(tween(140)) + scaleIn(initialScale = 0.8f, animationSpec = ExpressiveMotion.spatialSpring()))
                                .togetherWith(fadeOut(tween(100)) + scaleOut(targetScale = 0.8f, animationSpec = tween(100)))
                        },
                        label = "SleepLabelAnim"
                    ) { label ->
                        if (label != null) {
                            Text(
                                text = label,
                                style = tabularLabelStyle,
                                color = accentColor,
                                maxLines = 1,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .combinedClickable(
                            interactionSource = sleepInteraction,
                            indication = null,
                            onClick = onSleepTimerClick
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .expressivePressScale(pressed = isSleepPressed, pressedScale = 0.88f)
                            .graphicsLayer {
                                scaleX = sleepScale
                                scaleY = sleepScale
                            }
                            .clip(ExpressiveSquircleShape)
                            .background(sleepBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AvTimer,
                            contentDescription = "Sleep Timer",
                            tint = sleepTint,
                            modifier = Modifier
                                .size(22.dp)
                                .graphicsLayer { rotationZ = sleepRotation }
                        )
                    }
                }
            }

            // Shuffle Mode Toggle
            val shuffleInteraction = remember { MutableInteractionSource() }
            val isShufflePressed by shuffleInteraction.collectIsPressedAsState()
            val shuffleTint by animateColorAsState(
                if (isShuffleEnabled) accentColor else Color.White.copy(alpha = 0.90f),
                animationSpec = ExpressiveMotion.effectsSpring(),
                label = "shuffleTint"
            )
            val shuffleBg by animateColorAsState(
                if (isShuffleEnabled) accentColor.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.08f),
                animationSpec = ExpressiveMotion.effectsSpring(),
                label = "shuffleBg"
            )
            val shuffleScale by animateFloatAsState(
                targetValue = if (isShuffleEnabled) 1.06f else 1f,
                animationSpec = ExpressiveMotion.spatialSpring(),
                label = "shuffleScale"
            )
            val shuffleRotation by animateFloatAsState(
                targetValue = if (isShuffleEnabled) 180f else 0f,
                animationSpec = ExpressiveMotion.spatialSpring(),
                label = "shuffleRotation"
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = if (isShuffleEnabled) "ON" else null,
                        transitionSpec = {
                            (fadeIn(tween(140)) + scaleIn(initialScale = 0.8f, animationSpec = ExpressiveMotion.spatialSpring()))
                                .togetherWith(fadeOut(tween(100)) + scaleOut(targetScale = 0.8f, animationSpec = tween(100)))
                        },
                        label = "ShuffleLabelAnim"
                    ) { label ->
                        if (label != null) {
                            Text(
                                text = label,
                                style = tabularLabelStyle,
                                color = accentColor,
                                maxLines = 1,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .combinedClickable(
                            interactionSource = shuffleInteraction,
                            indication = null,
                            onClick = onShuffleClick
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .expressivePressScale(pressed = isShufflePressed, pressedScale = 0.88f)
                            .graphicsLayer {
                                scaleX = shuffleScale
                                scaleY = shuffleScale
                            }
                            .clip(ExpressiveSquircleShape)
                            .background(shuffleBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shuffle,
                            contentDescription = if (isShuffleEnabled) "Shuffle On" else "Shuffle Off",
                            tint = shuffleTint,
                            modifier = Modifier
                                .size(22.dp)
                                .graphicsLayer { rotationZ = shuffleRotation }
                        )
                    }
                }
            }

            // Repeat Mode (0 = OFF, 1 = ONE, 2 = ALL)
            val isRepeatOne = repeatMode == androidx.media3.common.Player.REPEAT_MODE_ONE
            val isRepeatAll = repeatMode == androidx.media3.common.Player.REPEAT_MODE_ALL
            val isRepeatActive = repeatMode != androidx.media3.common.Player.REPEAT_MODE_OFF
            val repeatIcon = if (isRepeatOne) Icons.Default.RepeatOne else Icons.Default.Repeat
            val repeatInteraction = remember { MutableInteractionSource() }
            val isRepeatPressed by repeatInteraction.collectIsPressedAsState()
            val repeatTint by animateColorAsState(
                if (isRepeatActive) accentColor else Color.White.copy(alpha = 0.90f),
                animationSpec = ExpressiveMotion.effectsSpring(),
                label = "repeatTint"
            )
            val repeatBg by animateColorAsState(
                if (isRepeatActive) accentColor.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.08f),
                animationSpec = ExpressiveMotion.effectsSpring(),
                label = "repeatBg"
            )
            val repeatScale by animateFloatAsState(
                targetValue = if (isRepeatActive) 1.06f else 1f,
                animationSpec = ExpressiveMotion.spatialSpring(),
                label = "repeatScale"
            )
            val repeatRotation by animateFloatAsState(
                targetValue = if (isRepeatOne) 360f else if (isRepeatAll) 180f else 0f,
                animationSpec = ExpressiveMotion.spatialSpring(),
                label = "repeatRotation"
            )
            val repeatLabel = when (repeatMode) {
                androidx.media3.common.Player.REPEAT_MODE_ALL -> "ALL"
                androidx.media3.common.Player.REPEAT_MODE_ONE -> "ONE"
                else -> null
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = repeatLabel,
                        transitionSpec = {
                            (fadeIn(tween(140)) + scaleIn(initialScale = 0.8f, animationSpec = ExpressiveMotion.spatialSpring()))
                                .togetherWith(fadeOut(tween(100)) + scaleOut(targetScale = 0.8f, animationSpec = tween(100)))
                        },
                        label = "RepeatLabelAnim"
                    ) { label ->
                        if (label != null) {
                            Text(
                                text = label,
                                style = tabularLabelStyle,
                                color = accentColor,
                                maxLines = 1,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .combinedClickable(
                            interactionSource = repeatInteraction,
                            indication = null,
                            onClick = onRepeatClick
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .expressivePressScale(pressed = isRepeatPressed, pressedScale = 0.88f)
                            .graphicsLayer {
                                scaleX = repeatScale
                                scaleY = repeatScale
                            }
                            .clip(ExpressiveSquircleShape)
                            .background(repeatBg),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedContent(
                            targetState = repeatIcon,
                            transitionSpec = {
                                (scaleIn(initialScale = 0.7f, animationSpec = ExpressiveMotion.spatialSpring()) + fadeIn(tween(140)))
                                    .togetherWith(scaleOut(targetScale = 0.7f, animationSpec = tween(110)) + fadeOut(tween(110)))
                            },
                            label = "RepeatIconAnim"
                        ) { icon ->
                            Icon(
                                imageVector = icon,
                                contentDescription = "Repeat",
                                tint = repeatTint,
                                modifier = Modifier
                                    .size(22.dp)
                                    .graphicsLayer { rotationZ = repeatRotation }
                            )
                        }
                    }
                }
            }

            // Queue
            val queueInteraction = remember { MutableInteractionSource() }
            val isQueuePressed by queueInteraction.collectIsPressedAsState()
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(16.dp)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .combinedClickable(
                            interactionSource = queueInteraction,
                            indication = null,
                            onClick = onQueueClick
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .expressivePressScale(pressed = isQueuePressed, pressedScale = 0.88f),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(ExpressiveSquircleShape)
                                .background(Color.White.copy(alpha = 0.08f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                                contentDescription = "Queue",
                                tint = Color.White.copy(alpha = 0.92f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        AnimatedContent(
                            targetState = if (queueSize > 0) "$queueSize" else null,
                            transitionSpec = {
                                (fadeIn(tween(140)) + scaleIn(initialScale = 0.7f, animationSpec = ExpressiveMotion.spatialSpring()))
                                    .togetherWith(fadeOut(tween(100)) + scaleOut(targetScale = 0.7f, animationSpec = tween(100)))
                            },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(y = (-2).dp),
                            label = "QueueBadgeAnim"
                        ) { label ->
                            if (label != null) {
                                Box(
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 18.dp, minHeight = 16.dp)
                                        .clip(ExpressivePillShape)
                                        .background(colorScheme.secondaryContainer)
                                        .padding(horizontal = 5.dp, vertical = 2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = tabularLabelStyle.copy(
                                            fontSize = 10.sp,
                                            lineHeight = 10.sp
                                        ),
                                        color = colorScheme.onSecondaryContainer,
                                        maxLines = 1,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
