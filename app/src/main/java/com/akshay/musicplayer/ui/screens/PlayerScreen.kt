package com.akshay.musicplayer.ui.screens

import android.util.Log
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.Morph
import com.akshay.musicplayer.domain.models.TrackEntity
import com.akshay.musicplayer.ui.components.AlbumArtBackground
import com.akshay.musicplayer.ui.components.AudioQualityCapsule
import com.akshay.musicplayer.ui.components.ExpressiveContainedLoadingIndicator
import com.akshay.musicplayer.ui.components.ExpressiveIconBadge
import com.akshay.musicplayer.ui.components.ExpressiveWavyScrubber
import com.akshay.musicplayer.ui.components.LivingShapeBackdrop
import com.akshay.musicplayer.ui.components.LyricsView
import com.akshay.musicplayer.ui.components.OfflineActionsOverlay
import com.akshay.musicplayer.ui.components.QueueBottomSheet
import com.akshay.musicplayer.ui.components.SleepTimerBottomSheet
import com.akshay.musicplayer.ui.components.SleepTimerMode
import com.akshay.musicplayer.ui.state.PlaybackState
import com.akshay.musicplayer.ui.theme.ExpressiveCookie9Shape
import com.akshay.musicplayer.ui.theme.ExpressivePillShape
import com.akshay.musicplayer.ui.theme.ExpressiveSquircleShape
import com.akshay.musicplayer.ui.theme.MorphPolygonShape
import com.akshay.musicplayer.ui.theme.ActiveAppFontFamily
import com.akshay.musicplayer.ui.theme.ActiveAppItalicFontFamily
import com.akshay.musicplayer.ui.theme.expressivePressScale
import com.akshay.musicplayer.ui.theme.tabularTextStyle
import com.akshay.musicplayer.ui.viewmodel.PlayerViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlayerScreen(
    viewModel: PlayerViewModel,
    modifier: Modifier = Modifier,
    isOfflineRealm: Boolean? = null
) {
    val activeQueue by viewModel.activeQueue.collectAsState()
    val offlineQueue by viewModel.offlineQueue.collectAsState()
    val onlineQueue by viewModel.onlineQueue.collectAsState()
    val allLocalTracks by viewModel.allLocalTracks.collectAsState()
    val colorScheme = MaterialTheme.colorScheme

    val tracks = when (isOfflineRealm) {
        true -> if (offlineQueue.isNotEmpty()) offlineQueue else allLocalTracks
        false -> onlineQueue
        null -> activeQueue
    }

    if (tracks.isNotEmpty()) {
        VerticalPagerScreen(
            tracks = tracks,
            viewModel = viewModel,
            modifier = modifier,
            isOfflineRealm = isOfflineRealm
        )
    } else {
        val emptyTitle = when (isOfflineRealm) {
            true -> "No Local Music"
            false -> "No Online Music"
            null -> "No track playing"
        }
        val emptySubtitle = when (isOfflineRealm) {
            true -> "Add MP3s or downloaded tracks to your device to play offline"
            false -> "Search or select songs from Online Playlists to start streaming"
            null -> "Search or select a song to start playing"
        }
        val emptyIcon = when (isOfflineRealm) {
            true -> Icons.Default.LibraryMusic
            false -> Icons.Default.CloudQueue
            null -> Icons.Default.MusicNote
        }
        val emptyShape = when (isOfflineRealm) {
            true -> ExpressiveSquircleShape
            false -> ExpressiveCookie9Shape
            null -> ExpressiveCookie9Shape
        }

        Box(
            modifier = modifier
                .fillMaxSize()
                .background(colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    LivingShapeBackdrop(
                        seedKey = isOfflineRealm ?: "empty",
                        colors = listOf(
                            colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                            colorScheme.secondaryContainer.copy(alpha = 0.45f)
                        ),
                        shapeCount = 3,
                        modifier = Modifier.size(164.dp)
                    )
                    ExpressiveIconBadge(
                        imageVector = emptyIcon,
                        contentDescription = null,
                        containerColor = colorScheme.primaryContainer,
                        contentColor = colorScheme.onPrimaryContainer,
                        shape = emptyShape,
                        size = 82.dp,
                        iconSize = 38.dp
                    )
                }
                Spacer(modifier = Modifier.height(22.dp))
                Text(
                    text = emptyTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = ActiveAppFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp
                    ),
                    color = colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = emptySubtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = ActiveAppFontFamily),
                    color = colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 280.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, kotlinx.coroutines.FlowPreview::class)
@Composable
fun VerticalPagerScreen(
    tracks: List<TrackEntity>,
    viewModel: PlayerViewModel,
    modifier: Modifier = Modifier,
    isOfflineRealm: Boolean? = null
) {
    val activeRealm by viewModel.activeRealm.collectAsState()
    val isRealmActive = when (isOfflineRealm) {
        true -> activeRealm == PlayerViewModel.PlayerRealm.OFFLINE
        false -> activeRealm == PlayerViewModel.PlayerRealm.ONLINE
        null -> true
    }

    val currentTrackIndex by viewModel.currentTrackIndexState.collectAsState()

    val initialIndex = remember(tracks) {
        if (isRealmActive) {
            val requestedId = viewModel.lastRequestedTrackId
            if (requestedId != null) {
                val idx = tracks.indexOfFirst { it.id == requestedId }
                if (idx >= 0) return@remember idx
            }
            currentTrackIndex.coerceIn(0, (tracks.size - 1).coerceAtLeast(0))
        } else {
            val savedId = if (isOfflineRealm == true) viewModel.savedOfflineTrackId else viewModel.savedOnlineTrackId
            if (savedId != null) {
                val idx = tracks.indexOfFirst { it.id == savedId }
                if (idx >= 0) return@remember idx
            }
            0
        }
    }

    val pagerState = rememberPagerState(
        initialPage = initialIndex,
        pageCount = { tracks.size }
    )

    // Keep latest tracks for LaunchedEffect
    val currentTracksList by rememberUpdatedState(tracks)
    var isFirstSync by remember { mutableStateOf(true) }

    // Sync Pager with ViewModel (when track changes externally in active realm)
    LaunchedEffect(currentTrackIndex, isRealmActive) {
        if (isRealmActive && currentTrackIndex in currentTracksList.indices) {
            val isCurrentOrSettled = pagerState.currentPage == currentTrackIndex || pagerState.settledPage == currentTrackIndex
            if (!isCurrentOrSettled && !pagerState.isScrollInProgress) {
                if (isFirstSync) {
                    isFirstSync = false
                    Log.d("MUESO_SYNC", "PlayerScreen UI: initial instant scrollToPage to $currentTrackIndex")
                    pagerState.scrollToPage(currentTrackIndex)
                } else {
                    Log.d("MUESO_SYNC", "PlayerScreen UI: external track change -> animating pager to $currentTrackIndex")
                    pagerState.animateScrollToPage(currentTrackIndex)
                }
            } else {
                isFirstSync = false
            }
        }
    }

    // Detect user dragging to avoid triggering realm switch on initial composition or horizontal swipes
    val isDragged by pagerState.interactionSource.collectIsDraggedAsState()
    var userInteracted by remember { mutableStateOf(false) }
    LaunchedEffect(isDragged) {
        if (isDragged) {
            userInteracted = true
        }
    }

    // Sync ViewModel with Pager (only when user finishes scrolling and settles on a new page)
    LaunchedEffect(pagerState, isRealmActive) {
        snapshotFlow {
            val isScrolling = pagerState.isScrollInProgress
            val settled = pagerState.settledPage
            val current = pagerState.currentPage
            if (!isScrolling && settled == current) settled else null
        }
            .filterNotNull()
            .distinctUntilChanged()
            .collect { settledPage ->
                if (settledPage in currentTracksList.indices) {
                    val track = currentTracksList[settledPage]
                    if (isOfflineRealm != null) {
                        if (!isRealmActive && userInteracted) {
                            val target = if (isOfflineRealm) PlayerViewModel.PlayerRealm.OFFLINE else PlayerViewModel.PlayerRealm.ONLINE
                            Log.d("MUESO_SYNC", "PlayerScreen UI: user scrolled in dormant realm -> switching to $target for '${track.title}'")
                            viewModel.switchToRealmAndPlay(target, track = track)
                        } else if (isRealmActive && settledPage != currentTrackIndex) {
                            Log.d("MUESO_SYNC", "PlayerScreen UI: user settled on page $settledPage -> playTrackIfChanged for ${track.id}")
                            viewModel.playTrackIfChanged(track)
                        }
                    } else {
                        if (settledPage != currentTrackIndex) {
                            Log.d("MUESO_SYNC", "PlayerScreen UI: user settled on page $settledPage -> playTrackIfChanged for ${track.id}")
                            viewModel.playTrackIfChanged(track)
                        }
                    }
                }
            }
    }

    // Sheet states
    val showQueueSheet by viewModel.showQueueSheet.collectAsState()
    val showSleepTimerSheet by viewModel.showSleepTimerSheet.collectAsState()
    val playbackState by viewModel.playbackState.collectAsState()
    val activeSleepMode by viewModel.activeSleepMode.collectAsState()
    val sleepTimerMinutesLeft by viewModel.sleepTimerMinutesLeft.collectAsState()
    val sleepAfterSongId by viewModel.sleepAfterSongId.collectAsState()

    val isPlaylistContext by viewModel.isPlaylistContext.collectAsState()
    val playlistTrackCount by viewModel.playlistTrackCount.collectAsState()
    val isDarkMode by viewModel.isDarkMode.collectAsState()

    Box(modifier = modifier.fillMaxSize()) {
        if (tracks.isNotEmpty()) {
            VerticalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                key = { page -> if (page in tracks.indices) "${tracks[page].id}_$page" else page }
            ) { page ->
                if (page < tracks.size) {
                    val track = tracks[page]
                    PlayerPageContent(
                        track = track,
                        viewModel = viewModel,
                        modifier = Modifier.fillMaxSize(),
                        isOfflineRealm = isOfflineRealm
                    )
                }
            }
        } else {
            PlayerEmptyStateView()
        }

        // Queue bottom sheet
        if (showQueueSheet) {
            QueueBottomSheet(
                tracks = tracks,
                currentTrackId = playbackState.currentTrackId,
                isPlaylistContext = isPlaylistContext,
                playlistTrackCount = playlistTrackCount,
                isDarkMode = isDarkMode,
                onTrackClick = { index ->
                    if (isOfflineRealm == true) {
                        viewModel.switchToRealmAndPlay(PlayerViewModel.PlayerRealm.OFFLINE, tracks.getOrNull(index), index)
                    } else if (isOfflineRealm == false) {
                        viewModel.switchToRealmAndPlay(PlayerViewModel.PlayerRealm.ONLINE, tracks.getOrNull(index), index)
                    } else {
                        viewModel.playTrackAtIndex(index)
                    }
                    viewModel.dismissQueueSheet()
                },
                onMove = { from, to -> viewModel.moveInQueue(from, to) },
                onRemove = { globalIndex, track -> viewModel.removeFromQueue(track.id, globalIndex) },
                onClearQueue = { viewModel.clearUpcomingQueue() },
                onDismiss = { viewModel.dismissQueueSheet() }
            )
        }

        // Sleep timer bottom sheet
        if (showSleepTimerSheet) {
            SleepTimerBottomSheet(
                tracks = tracks,
                currentTrackId = playbackState.currentTrackId,
                activeSleepMode = activeSleepMode,
                activeTimerMinutes = sleepTimerMinutesLeft,
                activeSleepSongId = sleepAfterSongId,
                isPlaylistContext = isPlaylistContext,
                isDarkMode = isDarkMode,
                onSetTimer = { minutes ->
                    viewModel.setSleepTimer(minutes)
                    viewModel.dismissSleepTimerSheet()
                },
                onSetAfterSong = { trackId ->
                    viewModel.setSleepAfterSong(trackId)
                    viewModel.dismissSleepTimerSheet()
                },
                onSetEndOfPlaylist = {
                    viewModel.setSleepEndOfPlaylist()
                    viewModel.dismissSleepTimerSheet()
                },
                onCancelTimer = {
                    viewModel.clearSleepTimer()
                    viewModel.dismissSleepTimerSheet()
                },
                onDismiss = { viewModel.dismissSleepTimerSheet() }
            )
        }
    }
}

@Composable
fun PlayerPageContent(
    track: TrackEntity,
    viewModel: PlayerViewModel,
    modifier: Modifier = Modifier,
    isOfflineRealm: Boolean? = null
) {
    val rawPlaybackState by viewModel.playbackState.collectAsState()
    val activeRealm by viewModel.activeRealm.collectAsState()

    val isCurrentRealmActive = when (isOfflineRealm) {
        true -> activeRealm == PlayerViewModel.PlayerRealm.OFFLINE
        false -> activeRealm == PlayerViewModel.PlayerRealm.ONLINE
        null -> true
    }

    val playbackState = if (isCurrentRealmActive && rawPlaybackState.currentTrackId == track.id) {
        rawPlaybackState
    } else {
        val savedPos = when (isOfflineRealm) {
            true -> if (track.id == viewModel.savedOfflineTrackId) viewModel.savedOfflinePositionMs else 0L
            false -> if (track.id == viewModel.savedOnlineTrackId) viewModel.savedOnlinePositionMs else 0L
            null -> 0L
        }
        PlaybackState(
            isPlaying = false,
            isBuffering = false,
            currentTrackId = track.id,
            currentPositionMs = savedPos,
            durationMs = track.duration.coerceAtLeast(0L)
        )
    }
    val repeatMode by viewModel.repeatMode.collectAsState()
    val activeSleepMode by viewModel.activeSleepMode.collectAsState()
    val sleepTimerMinutesLeft by viewModel.sleepTimerMinutesLeft.collectAsState()
    val sleepAfterSongId by viewModel.sleepAfterSongId.collectAsState()
    val isResolvingTrack by viewModel.isResolvingTrack.collectAsState()
    val albumArtUri = when {
        !track.artworkUrl.isNullOrBlank() -> track.artworkUrl
        track.id > 0L && !track.filePath.startsWith("online:") && !track.filePath.startsWith("http") ->
            "content://media/external/audio/media/${track.id}"
        track.filePath.isNotBlank() && !track.filePath.startsWith("online:") -> track.filePath
        track.albumId > 0L -> "content://media/external/audio/albumart/${track.albumId}"
        else -> null
    }

    // Short label above icon
    val sleepTimerLabel = when (activeSleepMode) {
        SleepTimerMode.TIMER -> "${sleepTimerMinutesLeft}m"
        SleepTimerMode.AFTER_SONG -> "Song"
        SleepTimerMode.END_OF_PLAYLIST -> "End"
        null -> null
    }

    // Full scrolling status text
    val sleepTimerStatus = when (activeSleepMode) {
        SleepTimerMode.TIMER -> {
            val mins = sleepTimerMinutesLeft ?: 0
            val h = mins / 60
            val m = mins % 60
            when {
                h > 0 && m > 0 -> "Stops in ${h}h ${m}m"
                h > 0 -> "Stops in ${h}h"
                else -> "Stops in ${m} min"
            }
        }
        SleepTimerMode.AFTER_SONG -> {
            val songName = viewModel.getQueueTracks()
                .find { it.id == sleepAfterSongId }?.let { "${it.title} — ${it.artist}" }
                ?: "selected song"
            "Stops after \"$songName\""
        }
        SleepTimerMode.END_OF_PLAYLIST -> "Stops at end of playlist"
        null -> null
    }

    var isLyricsExpanded by remember { mutableStateOf(false) }
    androidx.activity.compose.BackHandler(enabled = isLyricsExpanded) {
        isLyricsExpanded = false
    }
    var showAddToPlaylistSheet by remember { mutableStateOf(false) }
    var showTrackMenuSheet by remember { mutableStateOf(false) }
    var showEqualizerSheet by remember { mutableStateOf(false) }
    val activeAudioFormat by viewModel.activeAudioFormat.collectAsState()
    val isShuffleEnabled by viewModel.isShuffleModeEnabled.collectAsState()
    val upcomingQueueSize by viewModel.upcomingTrackCountState.collectAsState()
    val isPlaylistContext by viewModel.isPlaylistContext.collectAsState()
    val activePlaylistInfo by viewModel.currentPlayingPlaylist.collectAsState()

    Box(modifier = modifier.fillMaxSize()) {
        // Full-screen immersive album art background
        AlbumArtBackground(
            albumArtUri = albumArtUri,
            initialBias = viewModel.getTrackBackgroundBias(track),
            onBiasChanged = { newBias ->
                viewModel.saveTrackBackgroundBias(track, newBias)
            },
            modifier = Modifier.fillMaxSize()
        )

        // Full-screen scrim: tapping anywhere outside the lyrics card closes it!
        if (isLyricsExpanded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        isLyricsExpanded = false
                    }
            )
        }

        // Main content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Space for top navigation bar
            Spacer(
                modifier = Modifier
                    .statusBarsPadding()
                    .height(60.dp)
            )

            val enableLyrics by viewModel.enableLyrics.collectAsState()
            val isDarkMode by viewModel.isDarkMode.collectAsState()
            val playButtonPosition by viewModel.playButtonPosition.collectAsState()
            val lyricsFetchStatusMap by viewModel.lyricsFetchStatus.collectAsState()
            val trackLyricsStatus = lyricsFetchStatusMap[track.id] ?: com.akshay.musicplayer.ui.viewmodel.LyricsFetchStatus.IDLE
            val lyricsOffsetMs by viewModel.lyricsOffsetMs.collectAsState()
            val savedUserPlaylistTrackIds by viewModel.savedUserPlaylistTrackIds.collectAsState()

            // Center Content: Synchronized Lyrics View OR Spacer
            if (enableLyrics) {
                LyricsView(
                    lyrics = track.lyrics,
                    currentPositionMs = playbackState.currentPositionMs,
                    lyricsFetchStatus = trackLyricsStatus,
                    lyricsOffsetMs = lyricsOffsetMs,
                    trackTitle = track.title,
                    trackArtist = track.artist,
                    isSavedInUserPlaylist = track.id in savedUserPlaylistTrackIds,
                    isExpanded = isLyricsExpanded,
                    onExpandedChange = { isLyricsExpanded = it },
                    onAdjustOffset = { viewModel.adjustLyricsOffset(it) },
                    onResetOffset = { viewModel.resetLyricsOffset() },
                    onSearchCandidates = { query -> viewModel.searchLrclibCandidates(query) },
                    onApplyCandidate = { candidate -> viewModel.applyLrclibCandidate(track.id, candidate) },
                    onSeekTo = { timestampMs -> viewModel.seekTo(timestampMs) },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.weight(1f))

            // Bottom section: Song info, actions, and playback controls
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        ReelSongInfo(
                            track = track,
                            onArtistClick = { viewModel.openArtistFromTrack(track) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AudioQualityCapsule(
                            audioFormat = activeAudioFormat
                        )
                        ExpressiveIconBadge(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Track options",
                            containerColor = Color.White.copy(alpha = 0.16f),
                            contentColor = Color.White,
                            shape = ExpressiveSquircleShape,
                            size = 40.dp,
                            iconSize = 20.dp,
                            onClick = { showTrackMenuSheet = true }
                        )
                    }
                }

                val context = androidx.compose.ui.platform.LocalContext.current
                val isOnlineSong = track.filePath.startsWith("online:") || track.artworkUrl != null
                val downloadStates by viewModel.downloadStates.collectAsState()
                val trackDlState = downloadStates[track.id]

                OfflineActionsOverlay(
                    repeatMode = repeatMode,
                    isShuffleEnabled = isShuffleEnabled,
                    isSleepTimerActive = activeSleepMode != null,
                    sleepTimerLabel = sleepTimerLabel,
                    sleepTimerStatus = sleepTimerStatus,
                    queueSize = upcomingQueueSize,
                    isOnlineSong = isOnlineSong,
                    isDownloading = trackDlState?.isDownloading == true,
                    downloadProgress = trackDlState?.progress ?: 0f,
                    isDownloaded = trackDlState?.isDownloaded == true,
                    onSleepTimerClick = { viewModel.showSleepTimerSheet() },
                    onShuffleClick = { viewModel.toggleShuffleMode() },
                    onRepeatClick = { viewModel.cycleRepeatMode(context) },
                    onQueueClick = { viewModel.toggleQueueSheet() },
                    onDownloadClick = {
                        viewModel.downloadOnlineTrack(context, track)
                    },
                    onDownloadLongClick = {
                        viewModel.downloadOnlineTrack(context, track)
                    },
                    onCancelDownloadClick = { viewModel.cancelDownload(track.id) },
                    onAddToPlaylistClick = {
                        showAddToPlaylistSheet = true
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                if (showTrackMenuSheet) {
                    com.akshay.musicplayer.ui.components.TrackMenuBottomSheet(
                        track = track,
                        isDarkMode = isDarkMode,
                        activePlaylistInfo = activePlaylistInfo,
                        isPlaylistContext = isPlaylistContext,
                        onGoToArtist = {
                            viewModel.openArtistFromTrack(track)
                        },
                        onGoToAlbum = {
                            viewModel.openAlbumForCurrentTrack(track)
                        },
                        onShowEqualizer = { showEqualizerSheet = true },
                        onAddToPlaylist = { showAddToPlaylistSheet = true },
                        onDismiss = { showTrackMenuSheet = false }
                    )
                }

                if (showEqualizerSheet) {
                    com.akshay.musicplayer.ui.components.EqualizerBottomSheet(
                        effectsController = viewModel.audioEffectsController,
                        isDarkMode = isDarkMode,
                        onDismiss = { showEqualizerSheet = false }
                    )
                }

                if (showAddToPlaylistSheet) {
                    com.akshay.musicplayer.ui.components.AddToPlaylistBottomSheet(
                        track = track,
                        viewModel = viewModel,
                        isDarkMode = isDarkMode,
                        onDismiss = { showAddToPlaylistSheet = false }
                    )
                }

                ReelPlayerControls(
                    playbackState = playbackState,
                    onPlayPauseClick = {
                        if (!isCurrentRealmActive) {
                            val targetRealm = if (isOfflineRealm == true) PlayerViewModel.PlayerRealm.OFFLINE else PlayerViewModel.PlayerRealm.ONLINE
                            viewModel.switchToRealmAndPlay(targetRealm, track = track)
                        } else {
                            viewModel.togglePlayPause()
                        }
                    },
                    onNextClick = {
                        if (!isCurrentRealmActive) {
                            val targetRealm = if (isOfflineRealm == true) PlayerViewModel.PlayerRealm.OFFLINE else PlayerViewModel.PlayerRealm.ONLINE
                            viewModel.switchToRealmAndPlay(targetRealm, track = null)
                        } else {
                            viewModel.playNextTrack()
                        }
                    },
                    onPreviousClick = {
                        if (!isCurrentRealmActive) {
                            val targetRealm = if (isOfflineRealm == true) PlayerViewModel.PlayerRealm.OFFLINE else PlayerViewModel.PlayerRealm.ONLINE
                            viewModel.switchToRealmAndPlay(targetRealm, track = null)
                        } else {
                            viewModel.playPreviousTrack()
                        }
                    },
                    onSeek = { seekPos ->
                        if (isCurrentRealmActive) {
                            viewModel.seekTo(seekPos)
                        }
                    },
                    isResolvingTrack = if (isCurrentRealmActive) isResolvingTrack else false,
                    playButtonPosition = playButtonPosition,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

// ─── Expressive Reel Song Info ───

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ReelSongInfo(
    track: TrackEntity,
    onArtistClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val artistInteraction = remember { MutableInteractionSource() }
    val isArtistPressed by artistInteraction.collectIsPressedAsState()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = 8.dp)
    ) {
        Text(
            text = track.title,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontFamily = ActiveAppFontFamily,
                fontSize = 25.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp,
                lineHeight = 30.sp
            ),
            color = Color.White,
            maxLines = 1,
            modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE)
        )

        Spacer(modifier = Modifier.height(6.dp))

        Surface(
            shape = ExpressivePillShape,
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.88f),
            modifier = Modifier
                .expressivePressScale(pressed = isArtistPressed, pressedScale = 0.95f)
                .clip(ExpressivePillShape)
                .clickable(
                    interactionSource = artistInteraction,
                    indication = null,
                    onClick = onArtistClick
                )
        ) {
            Text(
                text = track.artist,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = ActiveAppItalicFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
            )
        }
    }
}

// ─── Expressive Reel Playback Controls (ExpressiveWavyScrubber + Morphing Square↔Circle Play/Pause) ───

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ReelPlayerControls(
    playbackState: PlaybackState,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onSeek: (Long) -> Unit,
    isResolvingTrack: Boolean,
    playButtonPosition: String,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme

    var isSeeking by remember { mutableStateOf(false) }
    var userSeekFraction by remember { mutableFloatStateOf(0f) }
    var pendingSeekPosition by remember { mutableStateOf<Long?>(null) }
    var showRemainingTime by remember { mutableStateOf(false) }

    val playPauseMorph = remember {
        Morph(MaterialShapes.Square.normalized(), MaterialShapes.Circle.normalized())
    }

    LaunchedEffect(playbackState.currentPositionMs) {
        if (pendingSeekPosition != null && kotlin.math.abs(playbackState.currentPositionMs - pendingSeekPosition!!) <= 1500L) {
            pendingSeekPosition = null
        }
    }
    LaunchedEffect(playbackState.currentTrackId) {
        pendingSeekPosition = null
    }

    val durationMs = playbackState.durationMs.coerceAtLeast(1L)
    val displayPosMs = if (isSeeking) {
        (userSeekFraction * durationMs).toLong()
    } else {
        pendingSeekPosition ?: playbackState.currentPositionMs
    }
    val progress = (displayPosMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    val showLoading = isSeeking || isResolvingTrack || (playbackState.isBuffering && playbackState.isPlaying)

    val playPauseButton: @Composable (Boolean) -> Unit = { isHeroCenter ->
        val buttonSize = if (isHeroCenter) 68.dp else 56.dp
        val iconSize = if (isHeroCenter) 34.dp else 28.dp
        val morphProgress by animateFloatAsState(
            targetValue = if (playbackState.isPlaying) 0f else 1f,
            animationSpec = motionScheme.defaultSpatialSpec(),
            label = "reelPlayMorph"
        )
        val morphShape = MorphPolygonShape(
            morph = playPauseMorph,
            percentage = morphProgress,
            fitSquare = true
        )
        val interaction = remember { MutableInteractionSource() }
        val isPressed by interaction.collectIsPressedAsState()

        if (showLoading) {
            Box(
                modifier = Modifier
                    .size(buttonSize)
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Button,
                        onClick = onPlayPauseClick
                    ),
                contentAlignment = Alignment.Center
            ) {
                ExpressiveContainedLoadingIndicator(
                    containerColor = colorScheme.primaryContainer,
                    indicatorColor = colorScheme.onPrimaryContainer,
                    size = if (isHeroCenter) 60.dp else 52.dp
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .expressivePressScale(pressed = isPressed, pressedScale = 0.90f)
                    .size(buttonSize)
                    .clip(morphShape)
                    .background(colorScheme.primary)
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Button,
                        onClick = onPlayPauseClick
                    ),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = playbackState.isPlaying,
                    transitionSpec = {
                        (scaleIn(initialScale = 0.65f, animationSpec = motionScheme.defaultSpatialSpec()) + fadeIn(motionScheme.defaultEffectsSpec()))
                            .togetherWith(scaleOut(targetScale = 0.65f, animationSpec = motionScheme.defaultEffectsSpec()) + fadeOut(motionScheme.defaultEffectsSpec()))
                    },
                    label = "reelPlayPauseIcon"
                ) { isPlaying ->
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = colorScheme.onPrimary,
                        modifier = Modifier.size(iconSize)
                    )
                }
            }
        }
    }

    val wavySlider: @Composable (Modifier) -> Unit = { sliderModifier ->
        Column(modifier = sliderModifier) {
            AnimatedVisibility(
                visible = isSeeking,
                enter = fadeIn(motionScheme.defaultEffectsSpec()) + scaleIn(initialScale = 0.85f, animationSpec = motionScheme.defaultSpatialSpec()),
                exit = fadeOut(motionScheme.defaultEffectsSpec()) + scaleOut(targetScale = 0.85f, animationSpec = motionScheme.defaultEffectsSpec()),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Surface(
                    shape = ExpressivePillShape,
                    color = colorScheme.primary,
                    modifier = Modifier.padding(bottom = 4.dp)
                ) {
                    Text(
                        text = formatReelTime(displayPosMs),
                        style = tabularTextStyle(
                            MaterialTheme.typography.labelMedium.copy(
                                fontFamily = ActiveAppFontFamily,
                                fontWeight = FontWeight.ExtraBold
                            )
                        ),
                        color = colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
            ExpressiveWavyScrubber(
                progress = progress,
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
                color = colorScheme.primary,
                trackColor = Color.White.copy(alpha = 0.26f),
                thumbColor = colorScheme.primaryContainer,
                showThumb = true,
                interactive = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    val timeRow: @Composable (Modifier) -> Unit = { timeModifier ->
        Row(
            modifier = timeModifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatReelTime(displayPosMs),
                style = tabularTextStyle(
                    MaterialTheme.typography.labelMedium.copy(
                        fontFamily = ActiveAppFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                ),
                color = Color.White.copy(alpha = 0.86f)
            )
            val remainingMs = (durationMs - displayPosMs).coerceAtLeast(0L)
            Surface(
                shape = ExpressivePillShape,
                color = Color.White.copy(alpha = if (showRemainingTime) 0.16f else 0.0f),
                modifier = Modifier
                    .clip(ExpressivePillShape)
                    .clickable { showRemainingTime = !showRemainingTime }
            ) {
                Text(
                    text = if (showRemainingTime) "-${formatReelTime(remainingMs)}" else formatReelTime(playbackState.durationMs),
                    style = tabularTextStyle(
                        MaterialTheme.typography.labelMedium.copy(
                            fontFamily = ActiveAppFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                    ),
                    color = Color.White.copy(alpha = 0.86f),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        when (playButtonPosition) {
            "Right" -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    wavySlider(Modifier.weight(1f))
                    playPauseButton(false)
                }
                timeRow(Modifier.padding(start = 4.dp, end = 68.dp))
            }
            "Center" -> {
                wavySlider(Modifier.fillMaxWidth())
                timeRow(Modifier.padding(horizontal = 4.dp))
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ExpressiveIconBadge(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = "Previous track",
                        containerColor = Color.White.copy(alpha = 0.16f),
                        contentColor = Color.White,
                        shape = ExpressiveSquircleShape,
                        size = 50.dp,
                        iconSize = 26.dp,
                        onClick = onPreviousClick
                    )
                    playPauseButton(true)
                    ExpressiveIconBadge(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Next track",
                        containerColor = Color.White.copy(alpha = 0.16f),
                        contentColor = Color.White,
                        shape = ExpressiveSquircleShape,
                        size = 50.dp,
                        iconSize = 26.dp,
                        onClick = onNextClick
                    )
                }
            }
            else -> { // "Left" (Default)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    playPauseButton(false)
                    wavySlider(Modifier.weight(1f))
                }
                timeRow(Modifier.padding(start = 68.dp, end = 4.dp))
            }
        }
    }
}

private fun formatReelTime(durationMs: Long): String {
    val totalSeconds = (durationMs / 1000).coerceAtLeast(0)
    val seconds = totalSeconds % 60
    val minutes = (totalSeconds / 60) % 60
    val hours = totalSeconds / 3600
    return if (hours > 0) {
        String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

// ─── Modern Empty Player View ───

@Composable
private fun PlayerEmptyStateView() {
    val colorScheme = MaterialTheme.colorScheme

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(32.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                LivingShapeBackdrop(
                    seedKey = "player_empty",
                    colors = listOf(
                        colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                        colorScheme.secondaryContainer.copy(alpha = 0.45f)
                    ),
                    shapeCount = 3,
                    modifier = Modifier.size(168.dp)
                )
                ExpressiveIconBadge(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = null,
                    containerColor = colorScheme.primaryContainer,
                    contentColor = colorScheme.onPrimaryContainer,
                    shape = ExpressiveCookie9Shape,
                    size = 86.dp,
                    iconSize = 40.dp
                )
            }

            Text(
                text = "No Song Playing",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = ActiveAppFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp
                ),
                color = colorScheme.onBackground
            )

            Text(
                text = "Pick a song from your Offline Library or Online Charts to start playing",
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = ActiveAppFontFamily),
                color = colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 280.dp)
            )
        }
    }
}
