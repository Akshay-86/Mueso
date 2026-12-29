@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.akshay.musicplayer.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.AvTimer
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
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
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.Morph
import androidx.media3.common.Player
import com.akshay.musicplayer.domain.models.TrackEntity
import com.akshay.musicplayer.ui.components.AddToPlaylistBottomSheet
import com.akshay.musicplayer.ui.components.AudioQualityCapsule
import com.akshay.musicplayer.ui.components.ClassicFullScreenLyricsView
import com.akshay.musicplayer.ui.components.EqualizerBottomSheet
import com.akshay.musicplayer.ui.components.ExpressiveCircularWavyProgress
import com.akshay.musicplayer.ui.components.ExpressiveLoadingIndicator
import com.akshay.musicplayer.ui.components.ExpressiveWavyScrubber
import com.akshay.musicplayer.ui.components.LivingShapeBackdrop
import com.akshay.musicplayer.ui.components.QueueBottomSheet
import com.akshay.musicplayer.ui.components.SleepTimerBottomSheet
import com.akshay.musicplayer.ui.components.SleepTimerMode
import com.akshay.musicplayer.ui.components.SmartArtworkImage
import com.akshay.musicplayer.ui.components.TrackMenuBottomSheet
import com.akshay.musicplayer.ui.theme.ExpressiveCookie9Shape
import com.akshay.musicplayer.ui.theme.ExpressivePillShape
import com.akshay.musicplayer.ui.theme.ExpressiveSquircleShape
import com.akshay.musicplayer.ui.theme.LocalIsPureBlack
import com.akshay.musicplayer.ui.theme.MorphPolygonShape
import com.akshay.musicplayer.ui.theme.ActiveAppFontFamily
import com.akshay.musicplayer.ui.theme.ActiveAppItalicFontFamily
import com.akshay.musicplayer.ui.theme.expressivePressScale
import com.akshay.musicplayer.ui.theme.tabularTextStyle
import com.akshay.musicplayer.ui.viewmodel.PlayerViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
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
    val colorScheme = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme
    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val isPureBlack = LocalIsPureBlack.current

    // Pure HCT surface hierarchy — AMOLED pure black preserved when LocalIsPureBlack.current is true
    val bgColor = if (isPureBlack) Color.Black else colorScheme.background
    val tonalSurface = if (isPureBlack) colorScheme.surfaceContainerLow else colorScheme.surfaceContainer
    val tonalDeck = if (isPureBlack) colorScheme.surfaceContainerLow else colorScheme.surfaceContainer
    val tonalControl = colorScheme.surfaceContainerHigh
    val progressTrackColor = colorScheme.surfaceContainerHighest
    val textPrimary = colorScheme.onSurface
    val textSecondary = colorScheme.onSurfaceVariant

    val playPauseMorph = remember {
        Morph(MaterialShapes.Square.normalized(), MaterialShapes.Circle.normalized())
    }

    val playbackState by viewModel.playbackState.collectAsState()
    val activeAudioFormat by viewModel.activeAudioFormat.collectAsState()
    val isEqActive by viewModel.audioEffectsController.isEnabled.collectAsState()

    val isShuffleEnabled by viewModel.isShuffleModeEnabled.collectAsState()
    val repeatMode by viewModel.repeatMode.collectAsState()

    val isYouTubeLoggedIn by viewModel.isYouTubeLoggedIn.collectAsState()
    val youtubeLikedSongs by viewModel.youtubeLikedSongs.collectAsState()
    val trackYouTubeVideoId = remember(track.filePath, track.artworkUrl) {
        when {
            track.filePath.startsWith("online:") ->
                track.filePath.removePrefix("online:").substringBefore("?").substringBefore("&")
            !track.artworkUrl.isNullOrBlank() && track.artworkUrl.contains("/vi/") ->
                track.artworkUrl.substringAfter("/vi/").substringBefore("/")
            else -> ""
        }
    }
    val canLikeOnYouTube = isYouTubeLoggedIn && trackYouTubeVideoId.isNotBlank() && !trackYouTubeVideoId.contains(" ")
    val isFavorite = remember(youtubeLikedSongs, track.id, trackYouTubeVideoId) {
        youtubeLikedSongs.any { liked ->
            liked.id == track.id || (
                trackYouTubeVideoId.isNotBlank() && (
                    (liked.filePath.startsWith("online:") &&
                        liked.filePath.removePrefix("online:").substringBefore("?").substringBefore("&") == trackYouTubeVideoId) ||
                    (liked.artworkUrl?.contains("/vi/") == true &&
                        liked.artworkUrl.substringAfter("/vi/").substringBefore("/") == trackYouTubeVideoId)
                )
            )
        }
    }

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

    LaunchedEffect(playbackState.currentPositionMs) {
        if (pendingSeekPosition != null && kotlin.math.abs(playbackState.currentPositionMs - pendingSeekPosition!!) <= 1500L) {
            pendingSeekPosition = null
        }
    }
    LaunchedEffect(playbackState.currentTrackId) {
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
        // Soft HCT primaryContainer / tertiaryContainer tonal wash fading cleanly into surface/background
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(380.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            colorScheme.primaryContainer.copy(alpha = if (isPureBlack) 0.28f else if (isDarkMode) 0.42f else 0.56f),
                            colorScheme.tertiaryContainer.copy(alpha = if (isPureBlack) 0.12f else if (isDarkMode) 0.18f else 0.24f),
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
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = ActiveAppFontFamily,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp
                        ),
                        color = textSecondary
                    )
                    Text(
                        text = track.album.ifBlank { "Mueso Master" },
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = ActiveAppFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val eqTint by animateColorAsState(
                        targetValue = if (isEqActive) colorScheme.onPrimaryContainer else textSecondary,
                        animationSpec = motionScheme.defaultEffectsSpec(),
                        label = "EqTint"
                    )
                    val eqBg by animateColorAsState(
                        targetValue = if (isEqActive) colorScheme.primaryContainer else tonalControl,
                        animationSpec = motionScheme.defaultEffectsSpec(),
                        label = "EqBg"
                    )
                    val eqScale by animateFloatAsState(
                        targetValue = if (isEqActive) 1.06f else 1f,
                        animationSpec = motionScheme.defaultSpatialSpec(),
                        label = "EqScale"
                    )
                    val eqRotation by animateFloatAsState(
                        targetValue = if (isEqActive) 12f else 0f,
                        animationSpec = motionScheme.defaultSpatialSpec(),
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
                                (scaleIn(initialScale = 0.7f, animationSpec = motionScheme.defaultSpatialSpec()) + fadeIn(motionScheme.defaultEffectsSpec()))
                                    .togetherWith(scaleOut(targetScale = 0.7f, animationSpec = motionScheme.defaultEffectsSpec()) + fadeOut(motionScheme.defaultEffectsSpec()))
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
                enter = fadeIn(motionScheme.defaultEffectsSpec()) + expandVertically(animationSpec = motionScheme.defaultSpatialSpec()),
                exit = fadeOut(motionScheme.defaultEffectsSpec()) + shrinkVertically(animationSpec = motionScheme.defaultEffectsSpec()),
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
                        color = colorScheme.tertiaryContainer,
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
                                tint = colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(15.dp)
                            )
                            AnimatedContent(
                                targetState = sleepTimerBadgeText ?: "",
                                transitionSpec = {
                                    (fadeIn(motionScheme.defaultEffectsSpec()) + scaleIn(initialScale = 0.85f))
                                        .togetherWith(fadeOut(motionScheme.defaultEffectsSpec()) + scaleOut(targetScale = 0.85f))
                                },
                                label = "SleepBadgeTextAnim"
                            ) { badgeText ->
                                Text(
                                    text = badgeText,
                                    style = tabularTextStyle(
                                        MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = ActiveAppFontFamily,
                                            fontWeight = FontWeight.Bold
                                        )
                                    ),
                                    color = colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                }
            }

            // ─── 2. Center: Living Breathing Album Artwork with Randomized LivingShapeBackdrop ───
            val artScale by animateFloatAsState(
                targetValue = if (playbackState.isPlaying) 1.0f else 0.92f,
                animationSpec = motionScheme.defaultSpatialSpec(),
                label = "ArtworkScale"
            )
            val artShadowElevation by animateDpAsState(
                targetValue = if (playbackState.isPlaying) 20.dp else 8.dp,
                animationSpec = motionScheme.defaultSpatialSpec(),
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

                // Randomized, gently orbiting & rotating M3E organic shapes behind the album art
                LivingShapeBackdrop(
                    seedKey = track.id,
                    colors = listOf(
                        colorScheme.primaryContainer.copy(alpha = if (playbackState.isPlaying) 0.56f else 0.30f),
                        colorScheme.tertiaryContainer.copy(alpha = if (playbackState.isPlaying) 0.50f else 0.26f),
                        colorScheme.secondaryContainer.copy(alpha = if (playbackState.isPlaying) 0.44f else 0.24f)
                    ),
                    shapeCount = 4,
                    motionIntensity = if (playbackState.isPlaying) 1.0f else 0.45f,
                    modifier = Modifier.fillMaxSize()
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
                            ambientColor = colorScheme.primary.copy(alpha = 0.25f),
                            spotColor = colorScheme.primary.copy(alpha = 0.32f)
                        )
                        .clip(RoundedCornerShape(artCorner))
                        .background(colorScheme.surfaceContainerHighest)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { isLyricsVisible = !isLyricsVisible }
                        )
                )
            }

            // ─── 3. Song Info + Tonal Playback Deck + HorizontalFloatingToolbar ───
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
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = ActiveAppFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.6).sp
                            ),
                            color = textPrimary,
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
                                    .background(colorScheme.secondaryContainer)
                                    .clickable {
                                        viewModel.openArtistByName(track.artist)
                                        onCollapseClick()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = track.artist,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = ActiveAppItalicFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = colorScheme.onSecondaryContainer,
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

                    if (canLikeOnYouTube) {
                        Spacer(modifier = Modifier.width(10.dp))

                        val favoriteTint by animateColorAsState(
                            targetValue = if (isFavorite) colorScheme.onErrorContainer else textSecondary,
                            animationSpec = motionScheme.defaultEffectsSpec(),
                            label = "FavoriteTint"
                        )
                        val favoriteBg by animateColorAsState(
                            targetValue = if (isFavorite) colorScheme.errorContainer else tonalControl,
                            animationSpec = motionScheme.defaultEffectsSpec(),
                            label = "FavoriteBg"
                        )
                        val favoriteScale by animateFloatAsState(
                            targetValue = if (isFavorite) 1.08f else 1f,
                            animationSpec = motionScheme.defaultSpatialSpec(),
                            label = "FavoriteScale"
                        )
                        val favInteraction = remember { MutableInteractionSource() }
                        val isFavPressed by favInteraction.collectIsPressedAsState()

                        IconButton(
                            onClick = { viewModel.toggleYouTubeLike(track, !isFavorite) },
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
                                    (scaleIn(initialScale = 0.6f, animationSpec = motionScheme.defaultSpatialSpec()) + fadeIn(motionScheme.defaultEffectsSpec()))
                                        .togetherWith(scaleOut(targetScale = 0.6f, animationSpec = motionScheme.defaultEffectsSpec()) + fadeOut(motionScheme.defaultEffectsSpec()))
                                },
                                label = "FavoriteAnim"
                            ) { fav ->
                                Icon(
                                    imageVector = if (fav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = if (fav) "Remove from YouTube Liked Songs" else "Add to YouTube Liked Songs",
                                    tint = favoriteTint,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                // Borderless M3E surfaceContainer Playback Deck (30dp corners)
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
                            enter = fadeIn(motionScheme.defaultEffectsSpec()) + expandVertically(motionScheme.defaultSpatialSpec()),
                            exit = fadeOut(motionScheme.defaultEffectsSpec()) + shrinkVertically(motionScheme.defaultEffectsSpec())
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
                                    color = colorScheme.primary
                                ) {
                                    Text(
                                        text = "${formatTime(scrubPos)} ($deltaFormatted)",
                                        style = tabularTextStyle(
                                            MaterialTheme.typography.labelMedium.copy(
                                                fontFamily = ActiveAppFontFamily,
                                                fontWeight = FontWeight.Bold
                                            )
                                        ),
                                        color = colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        // Official M3E LinearWavyProgressIndicator scrubber
                        val rawProgress = if (durationMs > 0L) currentPosMs.toFloat() / durationMs.toFloat() else 0f
                        val normalizedProgress = if (rawProgress.isFinite()) rawProgress.coerceIn(0f, 1f) else 0f
                        ExpressiveWavyScrubber(
                            progress = normalizedProgress,
                            isPlaying = playbackState.isPlaying,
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
                            color = colorScheme.primary,
                            trackColor = progressTrackColor,
                            thumbColor = colorScheme.primary,
                            showThumb = true,
                            interactive = true,
                            modifier = Modifier.fillMaxWidth()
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
                                style = tabularTextStyle(
                                    MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = ActiveAppFontFamily,
                                        fontWeight = FontWeight.Bold
                                    )
                                ),
                                color = textPrimary
                            )
                            val remainingMs = (durationMs - currentPosMs).coerceAtLeast(0L)
                            Text(
                                text = if (showRemainingTime) "-${formatTime(remainingMs)}" else formatTime(durationMs),
                                style = tabularTextStyle(
                                    MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = ActiveAppFontFamily,
                                        fontWeight = FontWeight.Bold
                                    )
                                ),
                                color = textSecondary,
                                modifier = Modifier
                                    .clip(ExpressivePillShape)
                                    .clickable { showRemainingTime = !showRemainingTime }
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        // Balanced Sculptural Transport Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val shuffleTint by animateColorAsState(
                                targetValue = if (isShuffleEnabled) colorScheme.onSecondaryContainer else textSecondary,
                                animationSpec = motionScheme.defaultEffectsSpec(),
                                label = "ShuffleColor"
                            )
                            val shuffleBg by animateColorAsState(
                                targetValue = if (isShuffleEnabled) colorScheme.secondaryContainer else Color.Transparent,
                                animationSpec = motionScheme.defaultEffectsSpec(),
                                label = "ShuffleBg"
                            )
                            val shuffleRotation by animateFloatAsState(
                                targetValue = if (isShuffleEnabled) 180f else 0f,
                                animationSpec = motionScheme.defaultSpatialSpec(),
                                label = "ShuffleRotation"
                            )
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
                                Icon(
                                    imageVector = Icons.Default.Shuffle,
                                    contentDescription = if (isShuffleEnabled) "Shuffle On" else "Shuffle Off",
                                    tint = shuffleTint,
                                    modifier = Modifier.size(21.dp)
                                )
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

                            // 68dp Morphing Square <-> Circle Play/Pause Hero Button
                            val heroPlayInteraction = remember { MutableInteractionSource() }
                            val isHeroPressed by heroPlayInteraction.collectIsPressedAsState()
                            val morphProgress by animateFloatAsState(
                                targetValue = if (playbackState.isPlaying) 0f else 1f,
                                animationSpec = motionScheme.defaultSpatialSpec(),
                                label = "HeroPlayMorph"
                            )
                            val heroShape = MorphPolygonShape(
                                morph = playPauseMorph,
                                percentage = morphProgress,
                                fitSquare = true
                            )

                            Box(
                                modifier = Modifier
                                    .size(68.dp)
                                    .expressivePressScale(isHeroPressed, pressedScale = 0.90f)
                                    .shadow(
                                        elevation = 10.dp,
                                        shape = heroShape,
                                        ambientColor = colorScheme.primary.copy(alpha = 0.28f),
                                        spotColor = colorScheme.primary.copy(alpha = 0.42f)
                                    )
                                    .clip(heroShape)
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(colorScheme.primary, colorScheme.tertiary)
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                IconButton(
                                    onClick = { viewModel.togglePlayPause() },
                                    interactionSource = heroPlayInteraction,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    if (playbackState.isBuffering && playbackState.isPlaying) {
                                        ExpressiveLoadingIndicator(
                                            color = colorScheme.onPrimary,
                                            size = 38.dp
                                        )
                                    } else {
                                        AnimatedContent(
                                            targetState = playbackState.isPlaying,
                                            transitionSpec = {
                                                (scaleIn(initialScale = 0.65f, animationSpec = motionScheme.defaultSpatialSpec()) + fadeIn(motionScheme.defaultEffectsSpec()))
                                                    .togetherWith(scaleOut(targetScale = 0.65f, animationSpec = motionScheme.defaultEffectsSpec()) + fadeOut(motionScheme.defaultEffectsSpec()))
                                            },
                                            label = "HeroPlayPauseAnim"
                                        ) { isPlaying ->
                                            Icon(
                                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                contentDescription = if (isPlaying) "Pause" else "Play",
                                                tint = colorScheme.onPrimary,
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

                            val isRepeatOne = repeatMode == Player.REPEAT_MODE_ONE
                            val isRepeatAll = repeatMode == Player.REPEAT_MODE_ALL
                            val isRepeatActive = isRepeatOne || isRepeatAll
                            val repeatTint by animateColorAsState(
                                targetValue = if (isRepeatActive) colorScheme.onSecondaryContainer else textSecondary,
                                animationSpec = motionScheme.defaultEffectsSpec(),
                                label = "RepeatColor"
                            )
                            val repeatBg by animateColorAsState(
                                targetValue = if (isRepeatActive) colorScheme.secondaryContainer else Color.Transparent,
                                animationSpec = motionScheme.defaultEffectsSpec(),
                                label = "RepeatBg"
                            )
                            val repeatRotation by animateFloatAsState(
                                targetValue = when (repeatMode) {
                                    Player.REPEAT_MODE_ONE -> 360f
                                    Player.REPEAT_MODE_ALL -> 180f
                                    else -> 0f
                                },
                                animationSpec = motionScheme.defaultSpatialSpec(),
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
                                        (scaleIn(initialScale = 0.65f, animationSpec = motionScheme.defaultSpatialSpec()) + fadeIn(motionScheme.defaultEffectsSpec()))
                                            .togetherWith(scaleOut(targetScale = 0.65f, animationSpec = motionScheme.defaultEffectsSpec()) + fadeOut(motionScheme.defaultEffectsSpec()))
                                    },
                                    label = "RepeatModeAnim"
                                ) { mode ->
                                    Icon(
                                        imageVector = if (mode == Player.REPEAT_MODE_ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                                        contentDescription = when (mode) {
                                            Player.REPEAT_MODE_ONE -> "Repeat One"
                                            Player.REPEAT_MODE_ALL -> "Repeat All"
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

                // Official Material 3 Expressive HorizontalFloatingToolbar Bottom Utility Dock
                HorizontalFloatingToolbar(
                    expanded = true,
                    colors = FloatingToolbarDefaults.standardFloatingToolbarColors(
                        toolbarContainerColor = tonalSurface,
                        toolbarContentColor = textSecondary
                    ),
                    shape = RoundedCornerShape(28.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val idleDockContainer = colorScheme.surfaceContainerHighest
                    val idleDockIcon = colorScheme.onSurface
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ToolbarDockItem(
                            label = "Lyrics",
                            icon = Icons.Default.Lyrics,
                            isActive = isLyricsVisible,
                            activeContainerColor = colorScheme.primaryContainer,
                            activeContentColor = colorScheme.onPrimaryContainer,
                            inactiveContainerColor = idleDockContainer,
                            inactiveContentColor = idleDockIcon,
                            badgeShape = ExpressiveSquircleShape,
                            modifier = Modifier.weight(1f),
                            onClick = { isLyricsVisible = !isLyricsVisible }
                        )

                        ToolbarDockItem(
                            label = "Timer",
                            icon = Icons.Default.AvTimer,
                            isActive = activeSleepMode != null,
                            activeContainerColor = colorScheme.tertiaryContainer,
                            activeContentColor = colorScheme.onTertiaryContainer,
                            inactiveContainerColor = idleDockContainer,
                            inactiveContentColor = idleDockIcon,
                            badgeShape = ExpressiveSquircleShape,
                            modifier = Modifier.weight(1f),
                            onClick = { showSleepTimerSheet = true }
                        )

                        ToolbarDockItem(
                            label = "Queue",
                            icon = Icons.AutoMirrored.Filled.QueueMusic,
                            isActive = false,
                            activeContainerColor = colorScheme.primaryContainer,
                            activeContentColor = colorScheme.onPrimaryContainer,
                            inactiveContainerColor = idleDockContainer,
                            inactiveContentColor = idleDockIcon,
                            badgeShape = ExpressiveSquircleShape,
                            badgeCount = activeQueue.size,
                            modifier = Modifier.weight(1f),
                            onClick = { showQueueSheet = true }
                        )

                        // Save / Download item with official ExpressiveCircularWavyProgress
                        val dlInteraction = remember { MutableInteractionSource() }
                        val isDlPressed by dlInteraction.collectIsPressedAsState()
                        val dlContainerColor by animateColorAsState(
                            targetValue = when {
                                isDownloaded -> colorScheme.tertiaryContainer
                                isDownloading -> colorScheme.primaryContainer
                                else -> idleDockContainer
                            },
                            animationSpec = motionScheme.defaultEffectsSpec(),
                            label = "DlContainer"
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 56.dp)
                                .expressivePressScale(isDlPressed, pressedScale = 0.90f)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable(
                                    interactionSource = dlInteraction,
                                    indication = null,
                                    role = Role.Button,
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
                                    .size(36.dp)
                                    .clip(ExpressiveSquircleShape)
                                    .background(dlContainerColor),
                                contentAlignment = Alignment.Center
                            ) {
                                when {
                                    isDownloading -> {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            ExpressiveCircularWavyProgress(
                                                progress = { if (downloadProgress > 0f) downloadProgress else 0.15f },
                                                color = colorScheme.onPrimaryContainer,
                                                trackColor = colorScheme.primary.copy(alpha = 0.24f),
                                                size = 26.dp
                                            )
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Cancel Download",
                                                tint = colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                    }
                                    isDownloaded -> {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Downloaded",
                                            tint = colorScheme.onTertiaryContainer,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    else -> {
                                        Icon(
                                            imageVector = Icons.Default.Download,
                                            contentDescription = "Download Song",
                                            tint = idleDockIcon,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = when {
                                    isDownloading -> "Stop"
                                    isDownloaded -> "Saved"
                                    else -> "Save"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = ActiveAppFontFamily,
                                    fontWeight = if (isDownloaded || isDownloading) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    fontSize = 10.sp
                                ),
                                color = if (isDownloaded) colorScheme.tertiary else colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }

                        ToolbarDockItem(
                            label = "Add",
                            icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                            isActive = false,
                            activeContainerColor = colorScheme.primaryContainer,
                            activeContentColor = colorScheme.onPrimaryContainer,
                            inactiveContainerColor = idleDockContainer,
                            inactiveContentColor = idleDockIcon,
                            badgeShape = ExpressiveSquircleShape,
                            modifier = Modifier.weight(1f),
                            onClick = { showAddToPlaylistSheet = true }
                        )
                    }
                }
            }
        }

        // ─── Full-Screen Synced Lyrics Overlay ───
        AnimatedVisibility(
            visible = isLyricsVisible,
            enter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = motionScheme.defaultSpatialSpec()
            ) + fadeIn(motionScheme.defaultEffectsSpec()),
            exit = slideOutVertically(
                targetOffsetY = { it },
                animationSpec = motionScheme.defaultEffectsSpec()
            ) + fadeOut(motionScheme.defaultEffectsSpec()),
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
            onRemove = { globalIndex, trackItem -> viewModel.removeFromQueue(trackItem.id, globalIndex) },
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

@Composable
private fun ToolbarDockItem(
    label: String,
    icon: ImageVector,
    isActive: Boolean,
    activeContainerColor: Color,
    activeContentColor: Color,
    inactiveContainerColor: Color,
    inactiveContentColor: Color,
    badgeShape: androidx.compose.ui.graphics.Shape,
    modifier: Modifier = Modifier,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    val motionScheme = MaterialTheme.motionScheme
    val colorScheme = MaterialTheme.colorScheme
    val tint by animateColorAsState(
        targetValue = if (isActive) activeContentColor else inactiveContentColor,
        animationSpec = motionScheme.defaultEffectsSpec(),
        label = "${label}Tint"
    )
    val bg by animateColorAsState(
        targetValue = if (isActive) activeContainerColor else inactiveContainerColor,
        animationSpec = motionScheme.defaultEffectsSpec(),
        label = "${label}Bg"
    )
    val interaction = remember { MutableInteractionSource() }
    val isPressed by interaction.collectIsPressedAsState()

    Column(
        modifier = modifier
            .heightIn(min = 56.dp)
            .expressivePressScale(isPressed, pressedScale = 0.90f)
            .clip(RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(badgeShape)
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(19.dp)
                )
            }
            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 4.dp, y = (-4).dp)
                        .clip(ExpressivePillShape)
                        .background(colorScheme.secondaryContainer)
                        .padding(horizontal = 5.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                        style = tabularTextStyle(
                            MaterialTheme.typography.labelSmall.copy(
                                fontFamily = ActiveAppFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 9.5.sp,
                                lineHeight = 11.sp
                            )
                        ),
                        color = colorScheme.onSecondaryContainer,
                        maxLines = 1
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = ActiveAppFontFamily,
                fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                fontSize = 10.sp
            ),
            color = if (isActive) colorScheme.onSurface else colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

private fun formatTime(millis: Long): String {
    val totalSeconds = (millis / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.US, "%d:%02d", minutes, seconds)
}
