@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class
)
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
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.Morph
import com.akshay.musicplayer.domain.models.ActiveAudioFormat
import com.akshay.musicplayer.domain.models.TrackEntity
import com.akshay.musicplayer.ui.state.PlaybackState
import com.akshay.musicplayer.ui.theme.ExpressiveSquircleShape
import com.akshay.musicplayer.ui.theme.MorphPolygonShape
import com.akshay.musicplayer.ui.theme.ActiveAppFontFamily
import com.akshay.musicplayer.ui.theme.expressivePressScale
import com.akshay.musicplayer.ui.theme.tabularTextStyle
import kotlin.math.abs

@Composable
fun DockedMiniPlayer(
    track: TrackEntity?,
    playbackState: PlaybackState,
    audioFormat: ActiveAudioFormat? = null,
    @Suppress("UNUSED_PARAMETER") isDarkMode: Boolean = true,
    onExpandClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onPreviousClick: () -> Unit = {},
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier,
    sharedArtworkModifier: Modifier = Modifier
) {
    if (track == null) return

    val colorScheme = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme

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
                val absX = abs(dragOffsetX)
                val absY = abs(dragOffsetY)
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

    val playPauseMorph = remember { Morph(MaterialShapes.Circle, MaterialShapes.Square) }
    val morphProgress by animateFloatAsState(
        targetValue = if (playbackState.isPlaying) 1f else 0f,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "MiniPlayPauseMorph"
    )
    val playContainerColor by animateColorAsState(
        targetValue = if (playbackState.isPlaying) colorScheme.primary else colorScheme.primaryContainer,
        animationSpec = motionScheme.defaultEffectsSpec(),
        label = "MiniPlayBg"
    )
    val playContentColor by animateColorAsState(
        targetValue = if (playbackState.isPlaying) colorScheme.onPrimary else colorScheme.onPrimaryContainer,
        animationSpec = motionScheme.defaultEffectsSpec(),
        label = "MiniPlayInk"
    )

    val miniPlayerShape = RoundedCornerShape(28.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        shape = miniPlayerShape,
        color = colorScheme.surfaceContainerHighest,
        contentColor = colorScheme.onSurface,
        tonalElevation = 0.dp,
        shadowElevation = 6.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 2.dp),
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
                        modifier = sharedArtworkModifier
                            .size(48.dp)
                            .clip(ExpressiveSquircleShape)
                            .background(colorScheme.primaryContainer)
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    // Track Title, Artist, and Tonal Quality Badge
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = track.title,
                            color = colorScheme.onSurface,
                            fontFamily = ActiveAppFontFamily,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.2).sp,
                            maxLines = 1,
                            modifier = Modifier.basicMarquee()
                        )
                        Spacer(modifier = Modifier.height(1.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = track.artist,
                                color = colorScheme.onSurfaceVariant,
                                fontFamily = ActiveAppFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )

                            if (audioFormat != null) {
                                val codecLabel = audioFormat.codec.trim().uppercase()
                                val qualityText = when {
                                    audioFormat.isHiRes -> if (codecLabel.isNotBlank()) "Hi-Res $codecLabel" else "Hi-Res"
                                    audioFormat.isLossless -> codecLabel.ifBlank { "FLAC" }
                                    audioFormat.bitrateKbps > 0 && codecLabel.isNotBlank() -> "$codecLabel ${audioFormat.bitrateKbps}k"
                                    audioFormat.bitrateKbps > 0 -> "${audioFormat.bitrateKbps}k"
                                    else -> codecLabel
                                }
                                if (qualityText.isNotBlank()) {
                                    Text(
                                        text = " • $qualityText",
                                        style = tabularTextStyle(MaterialTheme.typography.labelSmall).copy(
                                            fontFamily = ActiveAppFontFamily,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (audioFormat.isHiRes || audioFormat.isLossless) {
                                                colorScheme.primary
                                            } else {
                                                colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                                            }
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(4.dp))

                // Playback Control Buttons (Previous, morphing Circle <-> Square Play/Pause, Next)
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
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    val playInteractionSource = remember { MutableInteractionSource() }
                    val isPlayPressed by playInteractionSource.collectIsPressedAsState()
                    val playShape = MorphPolygonShape(
                        morph = playPauseMorph,
                        percentage = morphProgress,
                        fitSquare = true
                    )

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .expressivePressScale(isPlayPressed, pressedScale = 0.90f)
                            .clip(playShape)
                            .background(playContainerColor)
                            .clickable(
                                interactionSource = playInteractionSource,
                                indication = null,
                                onClick = onPlayPauseClick
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (playbackState.isBuffering && playbackState.isPlaying) {
                            ExpressiveLoadingIndicator(
                                color = playContentColor,
                                size = 24.dp
                            )
                        } else {
                            AnimatedContent(
                                targetState = playbackState.isPlaying,
                                transitionSpec = {
                                    (scaleIn(initialScale = 0.65f, animationSpec = tween(180)) + fadeIn(tween(140)))
                                        .togetherWith(scaleOut(targetScale = 0.65f, animationSpec = tween(140)) + fadeOut(tween(100)))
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
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Official M3E wavy linear progress indicator strip (non-interactive, no thumb)
            ExpressiveWavyScrubber(
                progress = progress,
                isPlaying = playbackState.isPlaying,
                onSeek = {},
                showThumb = false,
                interactive = false,
                color = colorScheme.primary,
                trackColor = colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 6.dp)
            )
        }
    }
}
