@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
package com.akshay.musicplayer.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akshay.musicplayer.domain.models.ActiveAudioFormat
import com.akshay.musicplayer.domain.models.TrackEntity
import com.akshay.musicplayer.ui.state.PlaybackState
import com.akshay.musicplayer.ui.theme.ExpressiveMotion
import com.akshay.musicplayer.ui.theme.ExpressivePillShape
import com.akshay.musicplayer.ui.theme.ExpressiveSquircleShape
import com.akshay.musicplayer.ui.theme.LocalAccentColor
import com.akshay.musicplayer.ui.theme.LocalIsPureBlack
import com.akshay.musicplayer.ui.theme.expressivePressScale

@Composable
fun DockedMiniPlayer(
    track: TrackEntity?,
    playbackState: PlaybackState,
    audioFormat: ActiveAudioFormat? = null,
    isDarkMode: Boolean = true,
    onExpandClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onPreviousClick: () -> Unit = {},
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (track == null) return

    val accent = LocalAccentColor.current
    val isPureBlack = LocalIsPureBlack.current
    val bgColor = when {
        isPureBlack -> Color(0xFF151519)
        isDarkMode -> Color(0xFF202028)
        else -> Color(0xFFF2F1F7)
    }
    val textPrimary = if (isDarkMode) Color.White else Color(0xFF121218)
    val textSecondary = if (isDarkMode) Color.White.copy(alpha = 0.68f) else Color(0xFF5A5A66)
    val trackColor = if (isDarkMode) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.16f)
    val shadowColor = if (isDarkMode) Color.Black.copy(alpha = 0.55f) else Color.Black.copy(alpha = 0.14f)
    val onAccent = if (accent.luminance() > 0.45f) Color(0xFF101014) else Color.White
    val pausedPlayBg = if (isDarkMode) accent.copy(alpha = 0.22f) else accent.copy(alpha = 0.16f)
    val pausedPlayInk = if (!isDarkMode && accent.luminance() > 0.6f) Color(0xFF121218) else accent

    val rawProgress = if (playbackState.durationMs > 0L) {
        playbackState.currentPositionMs.toFloat() / playbackState.durationMs.toFloat()
    } else 0f
    val progress = if (rawProgress.isFinite()) rawProgress.coerceIn(0f, 1f) else 0f

    val haptic = LocalHapticFeedback.current
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    val gestureModifier = Modifier.pointerInput(track.id) {
        detectDragGestures(
            onDragStart = {
                dragOffsetX = 0f
                dragOffsetY = 0f
            },
            onDrag = { change, dragAmount ->
                change.consume()
                dragOffsetX += dragAmount.x
                dragOffsetY += dragAmount.y
            },
            onDragEnd = {
                val absX = kotlin.math.abs(dragOffsetX)
                val absY = kotlin.math.abs(dragOffsetY)
                if (absX < 20f && absY < 20f) {
                    onExpandClick()
                } else if (dragOffsetY < -45f && absY > absX) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onExpandClick()
                } else if (dragOffsetX > 55f && absX > absY) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onPreviousClick()
                } else if (dragOffsetX < -55f && absX > absY) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onNextClick()
                }
                dragOffsetX = 0f
                dragOffsetY = 0f
            },
            onDragCancel = {
                dragOffsetX = 0f
                dragOffsetY = 0f
            }
        )
    }

    val miniPlayerShape = RoundedCornerShape(26.dp)
    val boxModifier = modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 4.dp)
        .shadow(
            elevation = if (isDarkMode) 12.dp else 8.dp,
            shape = miniPlayerShape,
            ambientColor = shadowColor,
            spotColor = shadowColor
        )
        .clip(miniPlayerShape)
        .background(bgColor)

    Box(
        modifier = boxModifier
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Artwork thumbnail & Track Info with Swipe Gesture
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .then(gestureModifier),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Artwork thumbnail
                    val miniArtUri = remember(track.id, track.artworkUrl, track.albumId, track.filePath) {
                        when {
                            !track.artworkUrl.isNullOrBlank() -> track.artworkUrl
                            track.id > 0L && !track.filePath.startsWith("online:") && !track.filePath.startsWith("http") ->
                                "content://media/external/audio/media/${track.id}"
                            track.filePath.isNotBlank() && !track.filePath.startsWith("online:") -> track.filePath
                            track.albumId > 0L -> "content://media/external/audio/albumart/${track.albumId}"
                            else -> null
                        }
                    }
                    SmartArtworkImage(
                        artworkUrl = miniArtUri,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        thumbnailQuality = "Medium (480p)",
                        modifier = Modifier
                            .size(46.dp)
                            .clip(ExpressiveSquircleShape)
                            .background(if (isDarkMode) Color(0xFF2B2B36) else Color(0xFFDCDCE6))
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    // Track Title, Artist, and Mini Quality Badge
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = track.title,
                            color = textPrimary,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.2).sp,
                            maxLines = 1,
                            modifier = Modifier.basicMarquee()
                        )
                        Spacer(modifier = Modifier.height(1.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = track.artist,
                                color = textSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                modifier = Modifier.weight(1f, fill = false)
                            )

                            // Quality badge
                            if (audioFormat != null) {
                                val badgeColor = when {
                                    audioFormat.isHiRes -> Color(0xFFFFB300)
                                    audioFormat.isLossless -> Color(0xFF00B8D4)
                                    else -> accent
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(ExpressivePillShape)
                                        .background(badgeColor.copy(alpha = if (isDarkMode) 0.20f else 0.14f))
                                        .padding(horizontal = 6.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = if (audioFormat.isLossless) "FLAC" else "HQ",
                                        color = if (!isDarkMode && badgeColor.luminance() > 0.55f) Color(0xFF1A1A20) else badgeColor,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(4.dp))

                // Playback Control Buttons (Previous, morphing Play/Pause, Next)
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val prevInteraction = remember { MutableInteractionSource() }
                    val isPrevPressed by prevInteraction.collectIsPressedAsState()

                    IconButton(
                        onClick = onPreviousClick,
                        interactionSource = prevInteraction,
                        modifier = Modifier
                            .size(48.dp)
                            .expressivePressScale(isPrevPressed, pressedScale = 0.88f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipPrevious,
                            contentDescription = "Previous",
                            tint = textPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    val playInteractionSource = remember { MutableInteractionSource() }
                    val isPlayPressed by playInteractionSource.collectIsPressedAsState()
                    val playCorner by animateDpAsState(
                        targetValue = if (playbackState.isPlaying) 14.dp else 24.dp,
                        animationSpec = ExpressiveMotion.spatialSpring(),
                        label = "MiniPlayCorner"
                    )
                    val playContainerColor by animateColorAsState(
                        targetValue = if (playbackState.isPlaying) accent else pausedPlayBg,
                        animationSpec = ExpressiveMotion.effectsSpring(),
                        label = "MiniPlayBg"
                    )
                    val playContentColor by animateColorAsState(
                        targetValue = if (playbackState.isPlaying) onAccent else pausedPlayInk,
                        animationSpec = ExpressiveMotion.effectsSpring(),
                        label = "MiniPlayInk"
                    )

                    IconButton(
                        onClick = onPlayPauseClick,
                        interactionSource = playInteractionSource,
                        modifier = Modifier
                            .size(48.dp)
                            .expressivePressScale(isPlayPressed, pressedScale = 0.90f)
                            .clip(RoundedCornerShape(playCorner))
                            .background(playContainerColor)
                    ) {
                        if (playbackState.isBuffering && playbackState.isPlaying) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = playContentColor,
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            AnimatedContent(
                                targetState = playbackState.isPlaying,
                                transitionSpec = {
                                    (scaleIn(initialScale = 0.65f, animationSpec = tween(180, easing = FastOutSlowInEasing)) + fadeIn(tween(140)))
                                        .togetherWith(scaleOut(targetScale = 0.65f, animationSpec = tween(140, easing = FastOutSlowInEasing)) + fadeOut(tween(100)))
                                },
                                label = "MiniPlayPauseAnim"
                            ) { isPlaying ->
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause" else "Play",
                                    tint = playContentColor,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }

                    val nextInteraction = remember { MutableInteractionSource() }
                    val isNextPressed by nextInteraction.collectIsPressedAsState()

                    IconButton(
                        onClick = onNextClick,
                        interactionSource = nextInteraction,
                        modifier = Modifier
                            .size(48.dp)
                            .expressivePressScale(isNextPressed, pressedScale = 0.88f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = "Next",
                            tint = textPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Compact live wavy progress strip at the bottom of the mini player (explicit height prevents 0dp collapse)
            WavyProgressBar(
                progress = progress,
                isPlaying = playbackState.isPlaying,
                activeColor = accent,
                trackColor = trackColor,
                onSeek = {},
                showThumb = false,
                interactive = false,
                waveAmplitude = 2.dp,
                wavelength = 20.dp,
                strokeWidth = 2.5.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(top = 2.dp, bottom = 7.dp)
                    .height(12.dp)
            )
        }
    }
}
