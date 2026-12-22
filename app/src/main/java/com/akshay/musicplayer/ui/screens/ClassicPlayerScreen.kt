@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.akshay.musicplayer.ui.screens

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.AvTimer
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akshay.musicplayer.domain.models.TrackEntity
import com.akshay.musicplayer.ui.components.AddToPlaylistBottomSheet
import com.akshay.musicplayer.ui.components.AudioQualityCapsule
import com.akshay.musicplayer.ui.components.ClassicFullScreenLyricsView
import com.akshay.musicplayer.ui.components.EqualizerBottomSheet
import com.akshay.musicplayer.ui.components.QueueBottomSheet
import com.akshay.musicplayer.ui.components.SleepTimerBottomSheet
import com.akshay.musicplayer.ui.components.SleepTimerMode
import com.akshay.musicplayer.ui.components.SmartArtworkImage
import com.akshay.musicplayer.ui.components.TrackMenuBottomSheet
import com.akshay.musicplayer.ui.components.WavyProgressBar
import com.akshay.musicplayer.ui.theme.ExpressiveClover4Shape
import com.akshay.musicplayer.ui.theme.ExpressiveCookie9Shape
import com.akshay.musicplayer.ui.theme.ExpressiveMotion
import com.akshay.musicplayer.ui.theme.ExpressivePillShape
import com.akshay.musicplayer.ui.theme.ExpressiveSoftBurstShape
import com.akshay.musicplayer.ui.theme.ExpressiveSquircleShape
import com.akshay.musicplayer.ui.theme.LocalAccentColor
import com.akshay.musicplayer.ui.theme.LocalAccentGradient
import com.akshay.musicplayer.ui.theme.LocalIsPureBlack
import com.akshay.musicplayer.ui.theme.expressivePressScale
import com.akshay.musicplayer.ui.viewmodel.PlayerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClassicPlayerScreen(
    track: TrackEntity,
    viewModel: PlayerViewModel,
    onCollapseClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isLyricsVisible by remember { mutableStateOf(false) }

    BackHandler(enabled = isLyricsVisible) {
        isLyricsVisible = false
    }
    BackHandler(enabled = !isLyricsVisible, onBack = onCollapseClick)

    val context = LocalContext.current
    val accent = LocalAccentColor.current
    val accentGradient = LocalAccentGradient.current
    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val isPureBlack = LocalIsPureBlack.current
    val bgColor = if (isPureBlack) Color(0xFF000000) else if (isDarkMode) Color(0xFF0E0E15) else Color(0xFFF5F4FA)
    val tonalSurface = when {
        isPureBlack -> Color(0xFF14141A)
        isDarkMode -> Color(0xFF1B1B25)
        else -> Color(0xFFFFFFFF)
    }
    val tonalDeck = when {
        isPureBlack -> Color(0xFF16161D)
        isDarkMode -> Color(0xFF1E1E29)
        else -> Color(0xFFECEAF5)
    }
    val tonalControl = when {
        isPureBlack -> Color(0xFF21212B)
        isDarkMode -> Color.White.copy(alpha = 0.10f)
        else -> Color(0xFFE0DDED)
    }
    val progressTrackColor = if (isDarkMode) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.16f)
    val textPrimary = if (isDarkMode) Color.White else Color(0xFF121218)
    val textSecondary = if (isDarkMode) Color.White.copy(alpha = 0.68f) else Color(0xFF555565)
    val onAccent = if (accent.luminance() > 0.45f) Color(0xFF101014) else Color.White
    val activeTonalBg = accent.copy(alpha = if (isDarkMode) 0.22f else 0.16f)
    val activeTonalInk = if (!isDarkMode && accent.luminance() > 0.6f) Color(0xFF121218) else accent

    val playbackState by viewModel.playbackState.collectAsState()
    val activeAudioFormat by viewModel.activeAudioFormat.collectAsState()
    val isClarityActive by viewModel.isStudioMasterClarityEnabled.collectAsState()
    val isBitPerfectActive by viewModel.isBitPerfectEnabled.collectAsState()
    val isEqActive by viewModel.audioEffectsController.isEnabled.collectAsState()

    val isShuffleEnabled by viewModel.isShuffleModeEnabled.collectAsState()
    val repeatMode by viewModel.repeatMode.collectAsState()
    val enableLyrics by viewModel.enableLyrics.collectAsState()
    val lyricsFetchStatusMap by viewModel.lyricsFetchStatus.collectAsState()
    val trackLyricsStatus = lyricsFetchStatusMap[track.id] ?: com.akshay.musicplayer.ui.viewmodel.LyricsFetchStatus.IDLE
    val lyricsOffsetMs by viewModel.lyricsOffsetMs.collectAsState()

    val downloadStates by viewModel.downloadStates.collectAsState()
    val trackDlState = downloadStates[track.id]
    val isDownloading = trackDlState?.isDownloading == true
    val isDownloaded = trackDlState?.isDownloaded == true
    val downloadProgress = trackDlState?.progress ?: 0f

    val activeQueue by viewModel.activeQueue.collectAsState()
    val isPlaylistContext by viewModel.isPlaylistContext.collectAsState()
    val playlistTrackCount by viewModel.playlistTrackCount.collectAsState()
    val activePlaylistInfo by viewModel.currentPlayingPlaylist.collectAsState()

    val activeSleepMode by viewModel.activeSleepMode.collectAsState()
    val sleepTimerMinutesLeft by viewModel.sleepTimerMinutesLeft.collectAsState()
    val sleepAfterSongId by viewModel.sleepAfterSongId.collectAsState()

    val sleepTimerBadgeText = when (activeSleepMode) {
        SleepTimerMode.TIMER -> {
            val mins = sleepTimerMinutesLeft ?: 0
            val h = mins / 60
            val m = mins % 60
            when {
                h > 0 && m > 0 -> "Stops in ${h}h ${m}m"
                h > 0 -> "Stops in ${h}h"
                else -> "Stops in ${m}m"
            }
        }
        SleepTimerMode.AFTER_SONG -> "Stops after song"
        SleepTimerMode.END_OF_PLAYLIST -> "Stops at end of playlist"
        null -> null
    }

    var showTrackMenuSheet by remember { mutableStateOf(false) }
    var showEqualizerSheet by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showSleepTimerSheet by remember { mutableStateOf(false) }
    var showAddToPlaylistSheet by remember { mutableStateOf(false) }

    // Seekbar state
    var isDraggingSlider by remember { mutableStateOf(false) }
    var dragSliderValue by remember { mutableFloatStateOf(0f) }
    var pendingSeekPosition by remember { mutableStateOf<Long?>(null) }
    var showRemainingTime by remember { mutableStateOf(false) }

    androidx.compose.runtime.LaunchedEffect(playbackState.currentPositionMs) {
        if (pendingSeekPosition != null && kotlin.math.abs(playbackState.currentPositionMs - pendingSeekPosition!!) <= 1500L) {
            pendingSeekPosition = null
        }
    }
    androidx.compose.runtime.LaunchedEffect(playbackState.currentTrackId) {
        pendingSeekPosition = null
    }

    val currentPosMs = if (isDraggingSlider) dragSliderValue.toLong() else pendingSeekPosition ?: playbackState.currentPositionMs
    val durationMs = playbackState.durationMs.coerceAtLeast(1L)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .pointerInput(isLyricsVisible) {
                if (!isLyricsVisible) {
                    var totalDragY = 0f
                    detectVerticalDragGestures(
                        onDragStart = { totalDragY = 0f },
                        onDragEnd = { totalDragY = 0f },
                        onDragCancel = { totalDragY = 0f },
                        onVerticalDrag = { change, dragAmount ->
                            totalDragY += dragAmount
                            if (totalDragY > 120f && dragAmount > 0f) {
                                change.consume()
                                onCollapseClick()
                            }
                        }
                    )
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { /* Intercept and consume unhandled taps so they never leak through */ }
            )
    ) {
        // Subtle ambient top wash tied to album accent (keeps AMOLED black at bottom)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(
                            accent.copy(alpha = if (isPureBlack) 0.13f else if (isDarkMode) 0.16f else 0.10f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
        ) {
            // ─── 1. Top Navigation Bar ───
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val collapseInteraction = remember { MutableInteractionSource() }
                val isCollapsePressed by collapseInteraction.collectIsPressedAsState()

                IconButton(
                    onClick = onCollapseClick,
                    interactionSource = collapseInteraction,
                    modifier = Modifier
                        .size(48.dp)
                        .expressivePressScale(isCollapsePressed, pressedScale = 0.88f)
                        .clip(ExpressiveSquircleShape)
                        .background(tonalControl)
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Collapse",
                        tint = textPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(horizontal = 10.dp)
                ) {
                    Text(
                        text = "NOW PLAYING",
                        color = textSecondary,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp
                    )
                    Text(
                        text = track.album.ifBlank { "Mueso Master" },
                        color = textPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val eqTint by animateColorAsState(
                        targetValue = if (isEqActive) activeTonalInk else textSecondary,
                        animationSpec = ExpressiveMotion.effectsSpring(),
                        label = "EqTint"
                    )
                    val eqBg by animateColorAsState(
                        targetValue = if (isEqActive) activeTonalBg else tonalControl,
                        animationSpec = ExpressiveMotion.effectsSpring(),
                        label = "EqBg"
                    )
                    val eqScale by animateFloatAsState(
                        targetValue = if (isEqActive) 1.06f else 1f,
                        animationSpec = ExpressiveMotion.spatialSpring(),
                        label = "EqScale"
                    )
                    val eqRotation by animateFloatAsState(
                        targetValue = if (isEqActive) 12f else 0f,
                        animationSpec = ExpressiveMotion.spatialSpring(),
                        label = "EqRotation"
                    )
                    val eqInteraction = remember { MutableInteractionSource() }
                    val isEqPressed by eqInteraction.collectIsPressedAsState()

                    IconButton(
                        onClick = { showEqualizerSheet = true },
                        interactionSource = eqInteraction,
                        modifier = Modifier
                            .size(48.dp)
                            .expressivePressScale(isEqPressed, pressedScale = 0.88f)
                            .graphicsLayer {
                                scaleX = eqScale
                                scaleY = eqScale
                                rotationZ = eqRotation
                            }
                            .clip(if (isEqActive) ExpressiveCookie9Shape else ExpressiveSquircleShape)
                            .background(eqBg)
                    ) {
                        AnimatedContent(
                            targetState = isEqActive,
                            transitionSpec = {
                                (scaleIn(initialScale = 0.7f, animationSpec = ExpressiveMotion.spatialSpring()) + fadeIn(tween(140)))
                                    .togetherWith(scaleOut(targetScale = 0.7f, animationSpec = tween(120)) + fadeOut(tween(100)))
                            },
                            label = "EqAnim"
                        ) { active ->
                            Icon(
                                imageVector = Icons.Default.GraphicEq,
                                contentDescription = if (active) "Equalizer Active" else "Equalizer",
                                tint = eqTint,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }

                    val menuInteraction = remember { MutableInteractionSource() }
                    val isMenuPressed by menuInteraction.collectIsPressedAsState()
                    IconButton(
                        onClick = { showTrackMenuSheet = true },
                        interactionSource = menuInteraction,
                        modifier = Modifier
                            .size(48.dp)
                            .expressivePressScale(isMenuPressed, pressedScale = 0.88f)
                            .clip(ExpressiveSquircleShape)
                            .background(tonalControl)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Track Menu",
                            tint = textPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // ─── Sleep Timer Countdown Badge ───
            AnimatedVisibility(
                visible = activeSleepMode != null && sleepTimerBadgeText != null,
                enter = fadeIn(tween(250)) + expandVertically(animationSpec = ExpressiveMotion.spatialSpring()),
                exit = fadeOut(tween(200)) + shrinkVertically(animationSpec = tween(200)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    val sleepBadgeInteraction = remember { MutableInteractionSource() }
                    val isSleepBadgePressed by sleepBadgeInteraction.collectIsPressedAsState()

                    Surface(
                        onClick = { showSleepTimerSheet = true },
                        interactionSource = sleepBadgeInteraction,
                        shape = ExpressivePillShape,
                        color = activeTonalBg,
                        modifier = Modifier.expressivePressScale(isSleepBadgePressed, pressedScale = 0.93f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AvTimer,
                                contentDescription = "Active Sleep Timer",
                                tint = activeTonalInk,
                                modifier = Modifier.size(15.dp)
                            )
                            AnimatedContent(
                                targetState = sleepTimerBadgeText ?: "",
                                transitionSpec = {
                                    (fadeIn(tween(140)) + scaleIn(initialScale = 0.85f)).togetherWith(fadeOut(tween(100)) + scaleOut(targetScale = 0.85f))
                                },
                                label = "SleepBadgeTextAnim"
                            ) { badgeText ->
                                Text(
                                    text = badgeText,
                                    color = activeTonalInk,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.1.sp
                                )
                            }
                        }
                    }
                }
            }

            // ─── 2. Center: Living Breathing Album Artwork Deck with Sculpted M3E Halo ───
            val artScale by animateFloatAsState(
                targetValue = if (playbackState.isPlaying) 1.0f else 0.92f,
                animationSpec = ExpressiveMotion.spatialSpring(),
                label = "ArtworkScale"
            )
            val haloScale by animateFloatAsState(
                targetValue = if (playbackState.isPlaying) 1.11f else 0.96f,
                animationSpec = ExpressiveMotion.spatialSpring(),
                label = "ArtworkHaloScale"
            )
            val artShadowElevation by animateDpAsState(
                targetValue = if (playbackState.isPlaying) 20.dp else 8.dp,
                animationSpec = ExpressiveMotion.spatialSpring(),
                label = "ArtworkShadow"
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                val artCorner = 28.dp
                val albumArtUri = remember(track.id, track.artworkUrl, track.albumId, track.filePath) {
                    when {
                        !track.artworkUrl.isNullOrBlank() -> track.artworkUrl
                        track.id > 0L && !track.filePath.startsWith("online:") && !track.filePath.startsWith("http") ->
                            "content://media/external/audio/media/${track.id}"
                        track.filePath.isNotBlank() && !track.filePath.startsWith("online:") -> track.filePath
                        track.albumId > 0L -> "content://media/external/audio/albumart/${track.albumId}"
                        else -> null
                    }
                }

                // Sculpted M3 Expressive SoftBurst organic halo behind artwork
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .aspectRatio(1f)
                        .graphicsLayer {
                            scaleX = haloScale
                            scaleY = haloScale
                            rotationZ = if (playbackState.isPlaying) 8f else 0f
                            alpha = if (playbackState.isPlaying) 0.16f else 0.08f
                        }
                        .clip(ExpressiveSoftBurstShape)
                        .background(accent)
                )

                // Playful secondary Cookie9 accent peeking from top-right
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .align(Alignment.TopEnd)
                        .offset(x = (-10).dp, y = 4.dp)
                        .graphicsLayer {
                            alpha = if (playbackState.isPlaying) 0.16f else 0.08f
                            scaleX = if (playbackState.isPlaying) 1f else 0.85f
                            scaleY = if (playbackState.isPlaying) 1f else 0.85f
                        }
                        .clip(ExpressiveCookie9Shape)
                        .background(accent)
                )

                // Main Album Cover
                SmartArtworkImage(
                    artworkUrl = albumArtUri,
                    contentDescription = "Album Artwork",
                    contentScale = ContentScale.Crop,
                    thumbnailQuality = "Highest (1080p Maxres)",
                    modifier = Modifier
                        .fillMaxWidth(0.82f)
                        .aspectRatio(1f)
                        .graphicsLayer {
                            scaleX = artScale
                            scaleY = artScale
                        }
                        .shadow(
                            elevation = artShadowElevation,
                            shape = RoundedCornerShape(artCorner),
                            ambientColor = accent.copy(alpha = 0.28f),
                            spotColor = accent.copy(alpha = 0.35f)
                        )
                        .clip(RoundedCornerShape(artCorner))
                        .background(if (isDarkMode) Color(0xFF1E1E28) else Color(0xFFDEDCE8))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { isLyricsVisible = !isLyricsVisible }
                        )
                )
            }

            // ─── 3. Song Info + Tonal Control Deck + Utility Dock ───
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Song Info Header Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = track.title,
                            color = textPrimary,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.5).sp,
                            maxLines = 1,
                            modifier = Modifier.basicMarquee()
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .clip(ExpressivePillShape)
                                    .background(tonalControl)
                                    .clickable {
                                        viewModel.openArtistByName(track.artist)
                                        onCollapseClick()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = track.artist,
                                    color = textPrimary.copy(alpha = 0.88f),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            AudioQualityCapsule(
                                audioFormat = activeAudioFormat,
                                onClick = { showEqualizerSheet = true }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    var isFavorite by remember(track.id) { mutableStateOf(false) }
                    val favoriteTint by animateColorAsState(
                        targetValue = if (isFavorite) Color.White else textSecondary,
                        animationSpec = ExpressiveMotion.effectsSpring(),
                        label = "FavoriteTint"
                    )
                    val favoriteBg by animateColorAsState(
                        targetValue = if (isFavorite) Color(0xFFE91E63) else tonalControl,
                        animationSpec = ExpressiveMotion.effectsSpring(),
                        label = "FavoriteBg"
                    )
                    val favoriteScale by animateFloatAsState(
                        targetValue = if (isFavorite) 1.08f else 1f,
                        animationSpec = ExpressiveMotion.spatialSpring(),
                        label = "FavoriteScale"
                    )
                    val favInteraction = remember { MutableInteractionSource() }
                    val isFavPressed by favInteraction.collectIsPressedAsState()

                    IconButton(
                        onClick = { isFavorite = !isFavorite },
                        interactionSource = favInteraction,
                        modifier = Modifier
                            .size(48.dp)
                            .expressivePressScale(isFavPressed, pressedScale = 0.88f)
                            .graphicsLayer {
                                scaleX = favoriteScale
                                scaleY = favoriteScale
                            }
                            .clip(ExpressiveCookie9Shape)
                            .background(favoriteBg)
                    ) {
                        AnimatedContent(
                            targetState = isFavorite,
                            transitionSpec = {
                                (scaleIn(initialScale = 0.6f, animationSpec = ExpressiveMotion.spatialSpring()) + fadeIn(tween(150)))
                                    .togetherWith(scaleOut(targetScale = 0.6f, animationSpec = tween(120)) + fadeOut(tween(100)))
                            },
                            label = "FavoriteAnim"
                        ) { fav ->
                            Icon(
                                imageVector = if (fav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = if (fav) "Remove from Favorites" else "Add to Favorites",
                                tint = favoriteTint,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // Signature M3 Expressive Borderless Tonal Playback Deck (Progress + Refined Transport)
                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = tonalDeck,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Compact Scrub Delta Tooltip when dragging
                        AnimatedVisibility(
                            visible = isDraggingSlider,
                            enter = fadeIn(tween(120)) + expandVertically(ExpressiveMotion.spatialSpring()),
                            exit = fadeOut(tween(100)) + shrinkVertically(tween(100))
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                val scrubPos = dragSliderValue.toLong()
                                val deltaMs = scrubPos - playbackState.currentPositionMs
                                val deltaPrefix = if (deltaMs >= 0) "+" else "-"
                                val deltaFormatted = "$deltaPrefix${formatTime(kotlin.math.abs(deltaMs))}"

                                Surface(
                                    shape = ExpressivePillShape,
                                    color = accent
                                ) {
                                    Text(
                                        text = "${formatTime(scrubPos)} ($deltaFormatted)",
                                        color = onAccent,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        style = TextStyle(fontFeatureSettings = "tnum"),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        // Explicit height guarantees Canvas never collapses inside Column!
                        val rawProgress = if (durationMs > 0L) currentPosMs.toFloat() / durationMs.toFloat() else 0f
                        val normalizedProgress = if (rawProgress.isFinite()) rawProgress.coerceIn(0f, 1f) else 0f
                        WavyProgressBar(
                            progress = normalizedProgress,
                            isPlaying = playbackState.isPlaying,
                            activeColor = accent,
                            trackColor = progressTrackColor,
                            thumbColor = accent,
                            waveAmplitude = 4.dp,
                            wavelength = 26.dp,
                            strokeWidth = 4.dp,
                            showThumb = true,
                            interactive = true,
                            onSeek = { fraction ->
                                isDraggingSlider = true
                                dragSliderValue = (fraction.coerceIn(0f, 1f) * durationMs.toFloat())
                            },
                            onSeekFinished = {
                                val target = dragSliderValue.toLong().coerceIn(0L, durationMs)
                                pendingSeekPosition = target
                                isDraggingSlider = false
                                viewModel.seekTo(target)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = formatTime(currentPosMs),
                                color = textPrimary.copy(alpha = 0.88f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                            val remainingMs = (durationMs - currentPosMs).coerceAtLeast(0L)
                            Text(
                                text = if (showRemainingTime) "-${formatTime(remainingMs)}" else formatTime(durationMs),
                                color = textSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                modifier = Modifier
                                    .clip(ExpressivePillShape)
                                    .clickable { showRemainingTime = !showRemainingTime }
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        // Sleek, Sculptural Balanced Transport Row (NOT 3 bulky blocks!)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val shuffleTint by animateColorAsState(if (isShuffleEnabled) activeTonalInk else textSecondary, ExpressiveMotion.effectsSpring(), label = "ShuffleColor")
                            val shuffleBg by animateColorAsState(if (isShuffleEnabled) activeTonalBg else Color.Transparent, ExpressiveMotion.effectsSpring(), label = "ShuffleBg")
                            val shuffleRotation by animateFloatAsState(if (isShuffleEnabled) 180f else 0f, ExpressiveMotion.spatialSpring(), label = "ShuffleRotation")
                            val shuffleInteraction = remember { MutableInteractionSource() }
                            val isShufflePressed by shuffleInteraction.collectIsPressedAsState()

                            IconButton(
                                onClick = { viewModel.toggleShuffleMode() },
                                interactionSource = shuffleInteraction,
                                modifier = Modifier
                                    .size(48.dp)
                                    .expressivePressScale(isShufflePressed, pressedScale = 0.88f)
                                    .graphicsLayer { rotationZ = shuffleRotation }
                                    .clip(ExpressiveSquircleShape)
                                    .background(shuffleBg)
                            ) {
                                AnimatedContent(
                                    targetState = isShuffleEnabled,
                                    transitionSpec = {
                                        (scaleIn(initialScale = 0.7f, animationSpec = ExpressiveMotion.spatialSpring()) + fadeIn(tween(140)))
                                            .togetherWith(scaleOut(targetScale = 0.7f, animationSpec = tween(120)) + fadeOut(tween(100)))
                                    },
                                    label = "ShuffleAnim"
                                ) { enabled ->
                                    Icon(
                                        imageVector = Icons.Default.Shuffle,
                                        contentDescription = if (enabled) "Shuffle On" else "Shuffle Off",
                                        tint = shuffleTint,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }

                            val prevInteraction = remember { MutableInteractionSource() }
                            val isPrevPressed by prevInteraction.collectIsPressedAsState()

                            IconButton(
                                onClick = { viewModel.playPreviousTrack() },
                                interactionSource = prevInteraction,
                                modifier = Modifier
                                    .size(48.dp)
                                    .expressivePressScale(isPrevPressed, pressedScale = 0.88f)
                                    .clip(ExpressiveSquircleShape)
                                    .background(tonalControl)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SkipPrevious,
                                    contentDescription = "Previous",
                                    tint = textPrimary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }

                            // Refined Hero Morphing Play/Pause Button (68dp squircle <-> circle)
                            val heroPlayInteraction = remember { MutableInteractionSource() }
                            val isHeroPressed by heroPlayInteraction.collectIsPressedAsState()
                            val heroCorner by animateDpAsState(
                                targetValue = if (playbackState.isPlaying) 18.dp else 34.dp,
                                animationSpec = ExpressiveMotion.spatialSpring(),
                                label = "HeroPlayCorner"
                            )
                            val heroShape = RoundedCornerShape(heroCorner)

                            Box(
                                modifier = Modifier
                                    .size(68.dp)
                                    .expressivePressScale(isHeroPressed, pressedScale = 0.90f)
                                    .shadow(10.dp, heroShape, spotColor = accent.copy(alpha = 0.40f))
                                    .clip(heroShape)
                                    .background(accentGradient),
                                contentAlignment = Alignment.Center
                            ) {
                                IconButton(
                                    onClick = { viewModel.togglePlayPause() },
                                    interactionSource = heroPlayInteraction,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    if (playbackState.isBuffering && playbackState.isPlaying) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(28.dp),
                                            color = onAccent,
                                            strokeWidth = 3.dp
                                        )
                                    } else {
                                        AnimatedContent(
                                            targetState = playbackState.isPlaying,
                                            transitionSpec = {
                                                (scaleIn(initialScale = 0.65f, animationSpec = tween(180, easing = FastOutSlowInEasing)) + fadeIn(tween(140)))
                                                    .togetherWith(scaleOut(targetScale = 0.65f, animationSpec = tween(140, easing = FastOutSlowInEasing)) + fadeOut(tween(100)))
                                            },
                                            label = "HeroPlayPauseAnim"
                                        ) { isPlaying ->
                                            Icon(
                                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                contentDescription = if (isPlaying) "Pause" else "Play",
                                                tint = onAccent,
                                                modifier = Modifier.size(34.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            val nextInteraction = remember { MutableInteractionSource() }
                            val isNextPressed by nextInteraction.collectIsPressedAsState()

                            IconButton(
                                onClick = { viewModel.playNextTrack() },
                                interactionSource = nextInteraction,
                                modifier = Modifier
                                    .size(48.dp)
                                    .expressivePressScale(isNextPressed, pressedScale = 0.88f)
                                    .clip(ExpressiveSquircleShape)
                                    .background(tonalControl)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SkipNext,
                                    contentDescription = "Next",
                                    tint = textPrimary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }

                            val isRepeatOne = repeatMode == androidx.media3.common.Player.REPEAT_MODE_ONE
                            val isRepeatAll = repeatMode == androidx.media3.common.Player.REPEAT_MODE_ALL
                            val isRepeatActive = isRepeatOne || isRepeatAll
                            val repeatTint by animateColorAsState(if (isRepeatActive) activeTonalInk else textSecondary, ExpressiveMotion.effectsSpring(), label = "RepeatColor")
                            val repeatBg by animateColorAsState(if (isRepeatActive) activeTonalBg else Color.Transparent, ExpressiveMotion.effectsSpring(), label = "RepeatBg")
                            val repeatRotation by animateFloatAsState(
                                targetValue = when (repeatMode) {
                                    androidx.media3.common.Player.REPEAT_MODE_ONE -> 360f
                                    androidx.media3.common.Player.REPEAT_MODE_ALL -> 180f
                                    else -> 0f
                                },
                                animationSpec = ExpressiveMotion.spatialSpring(),
                                label = "RepeatRotation"
                            )
                            val repeatInteraction = remember { MutableInteractionSource() }
                            val isRepeatPressed by repeatInteraction.collectIsPressedAsState()

                            IconButton(
                                onClick = { viewModel.cycleRepeatMode(context) },
                                interactionSource = repeatInteraction,
                                modifier = Modifier
                                    .size(48.dp)
                                    .expressivePressScale(isRepeatPressed, pressedScale = 0.88f)
                                    .graphicsLayer { rotationZ = repeatRotation }
                                    .clip(ExpressiveSquircleShape)
                                    .background(repeatBg)
                            ) {
                                AnimatedContent(
                                    targetState = repeatMode,
                                    transitionSpec = {
                                        (scaleIn(initialScale = 0.65f, animationSpec = ExpressiveMotion.spatialSpring()) + fadeIn(tween(140)))
                                            .togetherWith(scaleOut(targetScale = 0.65f, animationSpec = tween(120)) + fadeOut(tween(100)))
                                    },
                                    label = "RepeatModeAnim"
                                ) { mode ->
                                    Icon(
                                        imageVector = if (mode == androidx.media3.common.Player.REPEAT_MODE_ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                                        contentDescription = when (mode) {
                                            androidx.media3.common.Player.REPEAT_MODE_ONE -> "Repeat One"
                                            androidx.media3.common.Player.REPEAT_MODE_ALL -> "Repeat All"
                                            else -> "Repeat Off"
                                        },
                                        tint = repeatTint,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Rich Labeled Floating Utility Action Dock (ii tools style, >= 48dp targets)
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = tonalSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Lyrics
                        val lyricsTint by animateColorAsState(if (isLyricsVisible) onAccent else textSecondary, ExpressiveMotion.effectsSpring(), label = "LyricsTint")
                        val lyricsBg by animateColorAsState(if (isLyricsVisible) accent else Color.Transparent, ExpressiveMotion.effectsSpring(), label = "LyricsBg")
                        val lyricsInteraction = remember { MutableInteractionSource() }
                        val isLyricsPressed by lyricsInteraction.collectIsPressedAsState()

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .expressivePressScale(isLyricsPressed, pressedScale = 0.90f)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable(
                                    interactionSource = lyricsInteraction,
                                    indication = null,
                                    onClick = { isLyricsVisible = !isLyricsVisible }
                                )
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(ExpressiveCookie9Shape)
                                    .background(lyricsBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lyrics,
                                    contentDescription = "Lyrics",
                                    tint = lyricsTint,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Lyrics",
                                color = if (isLyricsVisible) textPrimary else textSecondary,
                                fontSize = 10.sp,
                                fontWeight = if (isLyricsVisible) FontWeight.ExtraBold else FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }

                        // Sleep Timer
                        val isSleepActive = activeSleepMode != null
                        val sleepTimerTint by animateColorAsState(
                            targetValue = if (isSleepActive) onAccent else textSecondary,
                            animationSpec = ExpressiveMotion.effectsSpring(),
                            label = "SleepTimerTint"
                        )
                        val sleepTimerBg by animateColorAsState(
                            targetValue = if (isSleepActive) accent else Color.Transparent,
                            animationSpec = ExpressiveMotion.effectsSpring(),
                            label = "SleepTimerBg"
                        )
                        val sleepInteraction = remember { MutableInteractionSource() }
                        val isSleepPressed by sleepInteraction.collectIsPressedAsState()

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .expressivePressScale(isSleepPressed, pressedScale = 0.90f)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable(
                                    interactionSource = sleepInteraction,
                                    indication = null,
                                    onClick = { showSleepTimerSheet = true }
                                )
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(ExpressiveSoftBurstShape)
                                    .background(sleepTimerBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AvTimer,
                                    contentDescription = "Sleep Timer",
                                    tint = sleepTimerTint,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Timer",
                                color = if (isSleepActive) textPrimary else textSecondary,
                                fontSize = 10.sp,
                                fontWeight = if (isSleepActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }

                        // Queue
                        val queueInteraction = remember { MutableInteractionSource() }
                        val isQueuePressed by queueInteraction.collectIsPressedAsState()

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .expressivePressScale(isQueuePressed, pressedScale = 0.90f)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable(
                                    interactionSource = queueInteraction,
                                    indication = null,
                                    onClick = { showQueueSheet = true }
                                )
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(ExpressiveSquircleShape)
                                    .background(tonalControl.copy(alpha = 0.65f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                                    contentDescription = "Queue",
                                    tint = textPrimary.copy(alpha = 0.85f),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Queue",
                                color = textSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }

                        // Download
                        val dlInteraction = remember { MutableInteractionSource() }
                        val isDlPressed by dlInteraction.collectIsPressedAsState()

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .expressivePressScale(isDlPressed, pressedScale = 0.90f)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable(
                                    interactionSource = dlInteraction,
                                    indication = null,
                                    onClick = {
                                        if (isDownloading) {
                                            viewModel.cancelDownload(track.id)
                                        } else if (!isDownloaded) {
                                            viewModel.downloadOnlineTrack(context, track)
                                        }
                                    }
                                )
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(ExpressiveSquircleShape)
                                    .background(
                                        when {
                                            isDownloaded -> Color(0xFF4CAF50).copy(alpha = if (isDarkMode) 0.22f else 0.16f)
                                            isDownloading -> activeTonalBg
                                            else -> tonalControl.copy(alpha = 0.65f)
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                when {
                                    isDownloading -> {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.size(20.dp)
                                        ) {
                                            CircularProgressIndicator(
                                                progress = { if (downloadProgress > 0f) downloadProgress else 0.5f },
                                                modifier = Modifier.size(18.dp),
                                                color = accent,
                                                strokeWidth = 2.dp
                                            )
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Cancel Download",
                                                tint = accent,
                                                modifier = Modifier.size(10.dp)
                                            )
                                        }
                                    }
                                    isDownloaded -> {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Downloaded",
                                            tint = Color(0xFF4CAF50),
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    else -> {
                                        Icon(
                                            imageVector = Icons.Default.Download,
                                            contentDescription = "Download Song",
                                            tint = textPrimary.copy(alpha = 0.85f),
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = when {
                                    isDownloading -> "Stop"
                                    isDownloaded -> "Saved"
                                    else -> "Save"
                                },
                                color = if (isDownloaded) Color(0xFF4CAF50) else textSecondary,
                                fontSize = 10.sp,
                                fontWeight = if (isDownloaded || isDownloading) FontWeight.ExtraBold else FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }

                        // Add to Playlist
                        val addPlInteraction = remember { MutableInteractionSource() }
                        val isAddPlPressed by addPlInteraction.collectIsPressedAsState()

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .expressivePressScale(isAddPlPressed, pressedScale = 0.90f)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable(
                                    interactionSource = addPlInteraction,
                                    indication = null,
                                    onClick = { showAddToPlaylistSheet = true }
                                )
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(ExpressiveClover4Shape)
                                    .background(tonalControl.copy(alpha = 0.65f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                                    contentDescription = "Add to Playlist",
                                    tint = textPrimary.copy(alpha = 0.85f),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Add",
                                color = textSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // ─── Full-Screen Synced Lyrics Overlay ───
        androidx.compose.animation.AnimatedVisibility(
            visible = isLyricsVisible,
            enter = androidx.compose.animation.slideInVertically(
                initialOffsetY = { it },
                animationSpec = androidx.compose.animation.core.tween(300)
            ) + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(250)),
            exit = androidx.compose.animation.slideOutVertically(
                targetOffsetY = { it },
                animationSpec = androidx.compose.animation.core.tween(250)
            ) + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(200)),
            modifier = Modifier.fillMaxSize()
        ) {
            ClassicFullScreenLyricsView(
                track = track,
                playbackState = playbackState,
                viewModel = viewModel,
                onClose = { isLyricsVisible = false }
            )
        }
    }

    // Sheets & Dialogs
    if (showTrackMenuSheet) {
        TrackMenuBottomSheet(
            track = track,
            isDarkMode = isDarkMode,
            activePlaylistInfo = activePlaylistInfo,
            isPlaylistContext = isPlaylistContext,
            onGoToArtist = {
                viewModel.openArtistByName(track.artist)
                onCollapseClick()
            },
            onGoToAlbum = {
                viewModel.openAlbumForCurrentTrack(track) {
                    onCollapseClick()
                }
            },
            onShowEqualizer = { showEqualizerSheet = true },
            onAddToPlaylist = { showAddToPlaylistSheet = true },
            onDismiss = { showTrackMenuSheet = false }
        )
    }

    if (showEqualizerSheet) {
        EqualizerBottomSheet(
            effectsController = viewModel.audioEffectsController,
            isDarkMode = isDarkMode,
            onDismiss = { showEqualizerSheet = false }
        )
    }

    if (showQueueSheet) {
        QueueBottomSheet(
            tracks = activeQueue,
            currentTrackId = playbackState.currentTrackId,
            isPlaylistContext = isPlaylistContext,
            playlistTrackCount = playlistTrackCount,
            isDarkMode = isDarkMode,
            onTrackClick = { index ->
                viewModel.playTrackAtIndex(index)
                showQueueSheet = false
            },
            onMove = { from, to -> viewModel.moveInQueue(from, to) },
            onRemove = { globalIndex, track -> viewModel.removeFromQueue(track.id, globalIndex) },
            onClearQueue = { viewModel.clearUpcomingQueue() },
            onDismiss = { showQueueSheet = false }
        )
    }

    if (showSleepTimerSheet) {
        SleepTimerBottomSheet(
            tracks = activeQueue,
            currentTrackId = playbackState.currentTrackId,
            isPlaylistContext = isPlaylistContext,
            activeSleepMode = activeSleepMode,
            activeTimerMinutes = sleepTimerMinutesLeft,
            activeSleepSongId = sleepAfterSongId,
            isDarkMode = isDarkMode,
            onSetTimer = {
                viewModel.setSleepTimer(it)
                showSleepTimerSheet = false
            },
            onSetAfterSong = {
                viewModel.setSleepAfterSong(it)
                showSleepTimerSheet = false
            },
            onSetEndOfPlaylist = {
                viewModel.setSleepEndOfPlaylist()
                showSleepTimerSheet = false
            },
            onCancelTimer = {
                viewModel.clearSleepTimer()
                showSleepTimerSheet = false
            },
            onDismiss = { showSleepTimerSheet = false }
        )
    }

    if (showAddToPlaylistSheet) {
        AddToPlaylistBottomSheet(
            track = track,
            viewModel = viewModel,
            isDarkMode = isDarkMode,
            onDismiss = { showAddToPlaylistSheet = false }
        )
    }
}

private fun formatTime(millis: Long): String {
    val totalSeconds = (millis / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(java.util.Locale.US, "%d:%02d", minutes, seconds)
}
