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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.Morph
import com.akshay.musicplayer.ui.state.PlaybackState
import com.akshay.musicplayer.ui.theme.ExpressiveMotion
import com.akshay.musicplayer.ui.theme.ExpressivePillShape
import com.akshay.musicplayer.ui.theme.ExpressiveSquircleShape
import com.akshay.musicplayer.ui.theme.MorphPolygonShape
import com.akshay.musicplayer.ui.theme.ActiveAppFontFamily
import com.akshay.musicplayer.ui.theme.expressivePressScale
import com.akshay.musicplayer.ui.theme.tabularTextStyle

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PlayerControls(
    playbackState: PlaybackState,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit = {},
    onPreviousClick: () -> Unit = {},
    onSeek: (Long) -> Unit,
    isResolvingTrack: Boolean = false,
    playButtonPosition: String = "Left",
    modifier: Modifier = Modifier
) {
    var isSeeking by remember { mutableStateOf(false) }
    var userSeekFraction by remember { mutableFloatStateOf(0f) }
    var pendingSeekPosition by remember { mutableStateOf<Long?>(null) }
    var showRemainingTime by remember { mutableStateOf(false) }

    val playInteractionSource = remember { MutableInteractionSource() }
    val isPlayPressed by playInteractionSource.collectIsPressedAsState()

    LaunchedEffect(playbackState.currentPositionMs) {
        if (pendingSeekPosition != null && kotlin.math.abs(playbackState.currentPositionMs - pendingSeekPosition!!) <= 1500L) {
            pendingSeekPosition = null
        }
    }
    LaunchedEffect(playbackState.currentTrackId) {
        pendingSeekPosition = null
    }

    val durationMs = playbackState.durationMs.coerceAtLeast(1L)
    val effectivePositionMs = if (isSeeking) {
        (userSeekFraction * durationMs).toLong()
    } else {
        pendingSeekPosition ?: playbackState.currentPositionMs
    }
    val currentProgress = (effectivePositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)

    val showLoading = isSeeking || isResolvingTrack || (playbackState.isBuffering && playbackState.isPlaying)
    val colorScheme = MaterialTheme.colorScheme
    val accentColor = colorScheme.primary
    val onAccent = colorScheme.onPrimary

    val playMorph = remember {
        Morph(MaterialShapes.Square.normalized(), MaterialShapes.Circle.normalized())
    }
    val morphFraction by animateFloatAsState(
        targetValue = if (playbackState.isPlaying) 0f else 1f,
        animationSpec = ExpressiveMotion.spatialSpring(),
        label = "playerControlsPlayMorph"
    )
    val playContainerColor by animateColorAsState(
        targetValue = if (playbackState.isPlaying) accentColor else Color.White.copy(alpha = 0.20f),
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "playerControlsPlayBg"
    )
    val playIconTint by animateColorAsState(
        targetValue = if (playbackState.isPlaying) onAccent else Color.White,
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "playerControlsPlayTint"
    )

    val playButton: @Composable () -> Unit = {
        val playShape = remember(morphFraction) {
            MorphPolygonShape(morph = playMorph, percentage = morphFraction, fitSquare = true)
        }
        Box(
            modifier = Modifier
                .expressivePressScale(pressed = isPlayPressed, pressedScale = 0.90f)
                .size(56.dp)
                .clip(playShape)
                .background(playContainerColor)
                .clickable(
                    interactionSource = playInteractionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onPlayPauseClick
                ),
            contentAlignment = Alignment.Center
        ) {
            if (showLoading) {
                ExpressiveLoadingIndicator(
                    size = 28.dp,
                    color = playIconTint
                )
            } else {
                AnimatedContent(
                    targetState = playbackState.isPlaying,
                    transitionSpec = {
                        (scaleIn(initialScale = 0.65f, animationSpec = ExpressiveMotion.spatialSpring()) + fadeIn(tween(120)))
                            .togetherWith(scaleOut(targetScale = 0.65f, animationSpec = tween(110)) + fadeOut(tween(90)))
                    },
                    label = "PlayPauseAnimatedContent"
                ) { isPlaying ->
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        modifier = Modifier.size(30.dp),
                        tint = playIconTint
                    )
                }
            }
        }
    }

    val skipButton: @Composable (ImageVector, String, () -> Unit) -> Unit = { icon, desc, onClick ->
        val interaction = remember { MutableInteractionSource() }
        val pressed by interaction.collectIsPressedAsState()
        Box(
            modifier = Modifier
                .expressivePressScale(pressed = pressed, pressedScale = 0.90f)
                .size(48.dp)
                .clip(ExpressiveSquircleShape)
                .background(Color.White.copy(alpha = 0.14f))
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = desc,
                modifier = Modifier.size(24.dp),
                tint = Color.White
            )
        }
    }

    val transportRow: @Composable (Arrangement.Horizontal) -> Unit = { arrangement ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = arrangement,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                skipButton(Icons.Default.SkipPrevious, "Previous", onPreviousClick)
                playButton()
                skipButton(Icons.Default.SkipNext, "Next", onNextClick)
            }
        }
    }

    val timeStyle = tabularTextStyle(
        MaterialTheme.typography.labelMedium.copy(
            fontFamily = ActiveAppFontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    )

    val timeRow: @Composable (Modifier) -> Unit = { timeModifier ->
        Row(
            modifier = timeModifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatTime(effectivePositionMs),
                style = timeStyle,
                color = Color.White.copy(alpha = 0.84f),
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            val remainingMs = (playbackState.durationMs - effectivePositionMs).coerceAtLeast(0L)
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(ExpressivePillShape)
                    .clickable { showRemainingTime = !showRemainingTime }
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Text(
                    text = if (showRemainingTime) "-${formatTime(remainingMs)}" else formatTime(playbackState.durationMs),
                    style = timeStyle,
                    color = Color.White.copy(alpha = 0.84f)
                )
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        ExpressiveWavyScrubber(
            progress = currentProgress,
            isPlaying = playbackState.isPlaying && !isSeeking,
            onSeek = { fraction ->
                isSeeking = true
                userSeekFraction = fraction
            },
            onSeekFinished = {
                val target = (userSeekFraction * durationMs).toLong()
                pendingSeekPosition = target
                onSeek(target)
                isSeeking = false
            },
            modifier = Modifier.fillMaxWidth(),
            color = accentColor,
            trackColor = Color.White.copy(alpha = 0.24f),
            thumbColor = Color.White,
            showThumb = true,
            interactive = true
        )
        timeRow(Modifier.padding(horizontal = 4.dp))
        Spacer(modifier = Modifier.height(6.dp))
        when (playButtonPosition) {
            "Right" -> transportRow(Arrangement.End)
            "Center" -> transportRow(Arrangement.Center)
            else -> transportRow(Arrangement.Start)
        }
    }
}

private fun formatTime(durationMs: Long): String {
    val totalSeconds = (durationMs / 1000).coerceAtLeast(0)
    val seconds = totalSeconds % 60
    val minutes = (totalSeconds / 60) % 60
    val hours = totalSeconds / 3600
    return if (hours > 0) {
        String.format(java.util.Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(java.util.Locale.US, "%02d:%02d", minutes, seconds)
    }
}
