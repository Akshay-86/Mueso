package com.akshay.musicplayer.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akshay.musicplayer.ui.state.PlaybackState
import com.akshay.musicplayer.ui.theme.ExpressiveMotion
import com.akshay.musicplayer.ui.theme.ExpressivePillShape
import com.akshay.musicplayer.ui.theme.ExpressiveSquircleShape
import com.akshay.musicplayer.ui.theme.LocalAccentColor
import com.akshay.musicplayer.ui.theme.expressivePressScale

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
    var userSeekPosition by remember { mutableFloatStateOf(0f) }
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

    val currentSliderPosition = if (isSeeking) userSeekPosition else pendingSeekPosition?.toFloat() ?: playbackState.currentPositionMs.toFloat()

    val showLoading = isSeeking || isResolvingTrack || (playbackState.isBuffering && playbackState.isPlaying)
    val accentColor = LocalAccentColor.current
    val onAccent = if (accentColor.luminance() > 0.45f) Color(0xFF101014) else Color.White

    val playCorner by animateDpAsState(
        targetValue = if (playbackState.isPlaying) 16.dp else 28.dp,
        animationSpec = ExpressiveMotion.spatialSpring(),
        label = "playerControlsPlayCorner"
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
        Box(
            modifier = Modifier
                .expressivePressScale(pressed = isPlayPressed, pressedScale = 0.90f)
                .size(56.dp)
                .clip(RoundedCornerShape(playCorner))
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
                CircularProgressIndicator(
                    modifier = Modifier.size(26.dp),
                    color = playIconTint,
                    strokeWidth = 3.dp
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

    val slider: @Composable (Modifier) -> Unit = { sliderModifier ->
        Slider(
            value = currentSliderPosition,
            onValueChange = {
                isSeeking = true
                userSeekPosition = it
            },
            onValueChangeFinished = {
                val target = userSeekPosition.toLong()
                pendingSeekPosition = target
                onSeek(target)
                isSeeking = false
            },
            valueRange = 0f..playbackState.durationMs.toFloat().coerceAtLeast(1f),
            modifier = sliderModifier,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = accentColor,
                inactiveTrackColor = Color.White.copy(alpha = 0.22f)
            )
        )
    }

    val timeRow: @Composable (Modifier) -> Unit = { timeModifier ->
        Row(
            modifier = timeModifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatTime(playbackState.currentPositionMs),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontFeatureSettings = "tnum"
                ),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White.copy(alpha = 0.80f),
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            val remainingMs = (playbackState.durationMs - playbackState.currentPositionMs).coerceAtLeast(0L)
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 32.dp)
                    .clip(ExpressivePillShape)
                    .clickable { showRemainingTime = !showRemainingTime }
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Text(
                    text = if (showRemainingTime) "-${formatTime(remainingMs)}" else formatTime(playbackState.durationMs),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.80f)
                )
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        slider(Modifier.fillMaxWidth())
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
