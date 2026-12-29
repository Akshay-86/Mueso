package com.akshay.musicplayer.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.HorizontalUncontainedCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.akshay.musicplayer.ui.theme.ExpressiveClover4Shape
import com.akshay.musicplayer.ui.theme.ExpressiveCookie9Shape
import com.akshay.musicplayer.ui.theme.ExpressiveFlowerShape
import com.akshay.musicplayer.ui.theme.ExpressiveMotion
import com.akshay.musicplayer.ui.theme.ExpressivePillShape
import com.akshay.musicplayer.ui.theme.ExpressiveSoftBurstShape
import com.akshay.musicplayer.ui.theme.ExpressiveSquircleShape
import com.akshay.musicplayer.ui.theme.LocalIsPureBlack
import com.akshay.musicplayer.ui.theme.ActiveAppFontFamily
import com.akshay.musicplayer.data.db.OnlinePlaylistEntity
import com.akshay.musicplayer.data.remote.innertube.InnerTubePlaylist
import com.akshay.musicplayer.data.remote.innertube.InnerTubeShelf
import com.akshay.musicplayer.data.remote.innertube.InnerTubeTrack
import com.akshay.musicplayer.data.remote.innertube.isVideoShelf
import com.akshay.musicplayer.domain.models.TrackEntity
import com.akshay.musicplayer.domain.models.SupportedLanguages
import com.akshay.musicplayer.ui.components.ExpressiveContainedLoadingIndicator
import com.akshay.musicplayer.ui.components.ExpressiveIconBadge
import com.akshay.musicplayer.ui.components.ExpressiveLoadingIndicator
import com.akshay.musicplayer.ui.components.LanguageBadge
import com.akshay.musicplayer.ui.components.LanguageSelectorBottomSheet
import com.akshay.musicplayer.ui.components.LivingShapeBackdrop
import com.akshay.musicplayer.ui.components.LocalAppSnackbar
import com.akshay.musicplayer.ui.components.LocalBottomOverlayPadding
import com.akshay.musicplayer.ui.components.PlaylistCollageArt
import com.akshay.musicplayer.ui.components.SmartArtworkImage
import com.akshay.musicplayer.ui.components.YouTubeLoginDialog
import com.akshay.musicplayer.ui.components.expressiveSegmentedShape
import com.akshay.musicplayer.ui.theme.tabularTextStyle
import com.akshay.musicplayer.ui.viewmodel.PlayerViewModel
import com.akshay.musicplayer.ui.viewmodel.managers.YouTubeAccount

private val AccentColor: Color
    @Composable
    get() = MaterialTheme.colorScheme.primary

private val TextSecondary: Color
    @Composable
    get() = MaterialTheme.colorScheme.onSurfaceVariant

private data class FeaturedCarouselItem(
    val key: String,
    val title: String,
    val subtitle: String,
    val artworkUrl: String,
    val badge: String,
    val playlist: InnerTubePlaylist? = null,
    val track: InnerTubeTrack? = null
)

data class SelectedOnlinePlaylist(
    val id: String,
    val title: String,
    val subtitle: String,
    val description: String? = null,
    val artworkUrl: String? = null,
    val gradientColors: List<Long> = listOf(0xFF8E2DE2, 0xFF4A00E0),
    val isYouTubeUserPlaylist: Boolean = false,
    val initialTracks: List<TrackEntity>? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnlinePlaylistsScreen(
    viewModel: PlayerViewModel,
    onNavigateToPlayer: () -> Unit,
    onDetailVisibilityChanged: (Boolean) -> Unit = {},
    onOpenListeningHistory: () -> Unit = {}
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val snackbar = LocalAppSnackbar.current
    val showFeedback: (String) -> Unit = { msg ->
        if (snackbar != null) snackbar.show(msg)
        else Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }

    val colorScheme = MaterialTheme.colorScheme
    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val isPureBlack = LocalIsPureBlack.current
    val textColor = colorScheme.onBackground
    val textSub = colorScheme.onSurfaceVariant
    val tonalSurface = colorScheme.surfaceContainerHigh
    val onAccentColor = colorScheme.onPrimary
    val cardCorner = com.akshay.musicplayer.ui.theme.LocalCornerRadius.current.radiusDp

    // YouTube Music Auth State
    val isYouTubeLoggedIn by viewModel.isYouTubeLoggedIn.collectAsState()
    val youtubeUserName by viewModel.youtubeUserName.collectAsState()
    val youtubeUserHandle by viewModel.youtubeUserHandle.collectAsState()
    val youtubeUserAvatar by viewModel.youtubeUserAvatar.collectAsState()
    val youtubeSavedAccounts by viewModel.youtubeSavedAccounts.collectAsState()
    val youtubeLikedSongs by viewModel.youtubeLikedSongs.collectAsState()
    val youtubeUserPlaylists by viewModel.youtubeUserPlaylists.collectAsState()

    // Dynamic Explore & Charts Shelves & Continuation
    val exploreShelves by viewModel.exploreShelves.collectAsState()
    val chartsShelves by viewModel.chartsShelves.collectAsState()
    val selectedMoodCategory by viewModel.selectedMoodCategory.collectAsState()
    val isExploreLoading by viewModel.isExploreLoading.collectAsState()
    val exploreContinuationToken by viewModel.exploreContinuationToken.collectAsState()
    val isLoadingMoreShelves by viewModel.isLoadingMoreShelves.collectAsState()

    // User's Preferred Language(s) for Personalized Playlists
    val preferredLanguage by viewModel.preferredLanguage.collectAsState()
    val preferredLanguages by viewModel.preferredLanguages.collectAsState()
    val specificLanguages = remember(preferredLanguages) {
        preferredLanguages.filter {
            it.isNotBlank() && !it.equals("Auto", ignoreCase = true) && !it.equals("Default", ignoreCase = true)
        }
    }
    val languageChipLabel = remember(specificLanguages) {
        when {
            specificLanguages.isEmpty() -> "Auto"
            specificLanguages.size == 1 -> specificLanguages.first()
            else -> "${specificLanguages.first()} + ${specificLanguages.size - 1}"
        }
    }
    val languageChipScript = remember(specificLanguages) {
        SupportedLanguages.getNativeScript(specificLanguages.firstOrNull() ?: "Auto")
    }
    val languagePlaylists by viewModel.languagePlaylists.collectAsState()
    val languagePlaylistShelves by viewModel.languagePlaylistShelves.collectAsState()
    val isLanguageLoading by viewModel.isLanguageLoading.collectAsState()
    val personalizedShelves by viewModel.personalizedShelves.collectAsState()

    // Dynamic data-driven feed shelves with title and content deduplication
    val displayShelves = remember(exploreShelves, chartsShelves, languagePlaylistShelves, languagePlaylists, personalizedShelves, selectedMoodCategory, preferredLanguage) {
        if (selectedMoodCategory == "All") {
            viewModel.combineShelves(
                homeShelves = exploreShelves,
                languageShelves = languagePlaylistShelves,
                chartsShelves = chartsShelves,
                languagePlaylists = languagePlaylists,
                preferredLanguage = preferredLanguage,
                personalizedShelves = personalizedShelves
            )
        } else {
            val cleanMoodShelves = exploreShelves
                .filterNot { isVideoShelf(it.title, it.subtitle) }
                .map { shelf ->
                    shelf.copy(
                        playlists = shelf.playlists.filterNot { isVideoShelf(it.title, it.subtitle) },
                        tracks = shelf.tracks.filterNot {
                            it.itemType.equals("Video", ignoreCase = true) ||
                            it.title.contains("Official Music Video", ignoreCase = true) ||
                            it.title.contains("Official Video", ignoreCase = true)
                        }
                    )
                }
                .filter { it.tracks.isNotEmpty() || it.playlists.isNotEmpty() }

            val result = mutableListOf<InnerTubeShelf>()
            val seenTitles = mutableSetOf<String>()
            val seenTrackIds = mutableSetOf<String>()
            val seenPlaylistIds = mutableSetOf<String>()
            for (shelf in cleanMoodShelves) {
                val normTitle = shelf.title.trim().lowercase()
                if (normTitle.isBlank() || seenTitles.contains(normTitle)) continue
                if (shelf.tracks.isNotEmpty()) {
                    val novelTracks = shelf.tracks.filter { !seenTrackIds.contains(it.videoId) }
                    if (novelTracks.isEmpty() && seenTrackIds.isNotEmpty()) continue
                    seenTitles.add(normTitle)
                    shelf.tracks.forEach { seenTrackIds.add(it.videoId) }
                    result.add(shelf)
                } else if (shelf.playlists.isNotEmpty()) {
                    val novelPlaylists = shelf.playlists.filter { !seenPlaylistIds.contains(it.id) }
                    if (novelPlaylists.isEmpty() && seenPlaylistIds.isNotEmpty()) continue
                    seenTitles.add(normTitle)
                    shelf.playlists.forEach { seenPlaylistIds.add(it.id) }
                    result.add(shelf)
                }
            }
            result
        }
    }

    val customOnlinePlaylists by viewModel.onlinePlaylists.collectAsState()

    var showYouTubeLoginDialog by remember { mutableStateOf(false) }
    var loginDialogCleanSession by remember { mutableStateOf(false) }
    var showAccountSwitcherDialog by remember { mutableStateOf(false) }
    var showLanguageSheet by remember { mutableStateOf(false) }
    var selectedPlaylist by remember { mutableStateOf<SelectedOnlinePlaylist?>(null) }
    var selectedCustomPlaylist by remember { mutableStateOf<OnlinePlaylistEntity?>(null) }
    var showCreateChoiceDialog by remember { mutableStateOf(false) }
    var showCreateDialogType by remember { mutableStateOf<String?>(null) } // "youtube", "online", "local"
    var editingPlaylist by remember { mutableStateOf<OnlinePlaylistEntity?>(null) }
    var showSpotifySyncScreen by remember { mutableStateOf(false) }
    var linkingSpotifyPlaylist by remember { mutableStateOf<OnlinePlaylistEntity?>(null) }

    val triggerSpotifySync: (OnlinePlaylistEntity) -> Unit = { playlist ->
        val url = playlist.spotifyUrl
        if (url.isNullOrBlank()) {
            linkingSpotifyPlaylist = playlist
        } else {
            viewModel.syncSpotifyPlaylist(
                context = context,
                playlistId = playlist.id,
                playlistName = playlist.name,
                spotifyUrl = url,
                onChecking = {
                    Toast.makeText(context, "Checking Spotify for updates...", Toast.LENGTH_SHORT).show()
                },
                onNoNewTracks = {
                    Toast.makeText(context, "All caught up! \"${playlist.name}\" is already up to date. ✨", Toast.LENGTH_LONG).show()
                },
                onNewTracksFound = { count ->
                    Toast.makeText(context, "Found $count new track(s)! Matching...", Toast.LENGTH_SHORT).show()
                    showSpotifySyncScreen = true
                },
                onError = { err ->
                    Toast.makeText(context, "Spotify Sync failed: $err", Toast.LENGTH_LONG).show()
                }
            )
        }
    }

    val isDetailOpen = selectedPlaylist != null || selectedCustomPlaylist != null
    LaunchedEffect(isDetailOpen, showSpotifySyncScreen) {
        onDetailVisibilityChanged(isDetailOpen || showSpotifySyncScreen)
        viewModel.setSpotifyImportOpen(showSpotifySyncScreen)
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.setSpotifyImportOpen(false)
            onDetailVisibilityChanged(false)
        }
    }

    androidx.activity.compose.BackHandler(enabled = isDetailOpen || showSpotifySyncScreen) {
        if (showSpotifySyncScreen) {
            viewModel.resetSpotifyImport()
            showSpotifySyncScreen = false
        } else {
            selectedPlaylist = null
            selectedCustomPlaylist = null
        }
    }

    var lastObservedLanguage by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(preferredLanguage) {
        val languageChanged = lastObservedLanguage != null && lastObservedLanguage != preferredLanguage
        lastObservedLanguage = preferredLanguage

        if (languageChanged) {
            viewModel.loadLanguagePlaylists(preferredLanguage, force = true)
            viewModel.loadExploreAndCharts(force = true)
        } else {
            val isAuto = preferredLanguage.isBlank() || preferredLanguage.equals("Auto", ignoreCase = true) || preferredLanguage.equals("Default", ignoreCase = true)
            if (exploreShelves.isEmpty() || (!isAuto && chartsShelves.isEmpty())) {
                viewModel.loadExploreAndCharts(force = false)
            }
            if (!isAuto && languagePlaylists.isEmpty() && languagePlaylistShelves.isEmpty()) {
                viewModel.loadLanguagePlaylists(preferredLanguage, force = false)
            }
        }
    }

    val mainListState = rememberLazyListState()
    var isPullRefreshing by remember { mutableStateOf(false) }

    LaunchedEffect(isExploreLoading, isLanguageLoading) {
        if (isPullRefreshing && !isExploreLoading && !isLanguageLoading) {
            isPullRefreshing = false
        }
    }

    // Build Featured Picks as a distinct cross-shelf round-robin spotlight
    // so it never mirrors the first playlist shelf ("Featured playlists for you") 1:1.
    val heroCarouselItems = remember(personalizedShelves, displayShelves) {
        val seenKeys = mutableSetOf<String>()
        val firstPlaylistShelf = displayShelves.firstOrNull { it.playlists.isNotEmpty() }
        val excludedFromFirstShelfIds = firstPlaylistShelf?.playlists?.map { it.id }?.toSet().orEmpty()
        val distinctPlaylistShelves = displayShelves.filter { it !== firstPlaylistShelf && it.playlists.isNotEmpty() }
        val distinctPersonalizedShelves = personalizedShelves.filter { shelf ->
            shelf !== firstPlaylistShelf && shelf.playlists.any { !excludedFromFirstShelfIds.contains(it.id) }
        }
        val items = mutableListOf<FeaturedCarouselItem>()
        val candidatePlaylistShelves = (distinctPlaylistShelves + distinctPersonalizedShelves).distinctBy { it.title }

        // Round-robin pass: take at most 1 novel playlist per shelf per round for true variety
        var round = 0
        while (items.size < 8 && round < 4) {
            var addedThisRound = false
            for (shelf in candidatePlaylistShelves) {
                val eligible = shelf.playlists.filter {
                    !it.artworkUrl.isNullOrBlank() &&
                        !excludedFromFirstShelfIds.contains(it.id) &&
                        !seenKeys.contains("pl_${it.id}")
                }
                val pick = eligible.firstOrNull() ?: continue
                if (seenKeys.add("pl_${pick.id}")) {
                    items.add(
                        FeaturedCarouselItem(
                            key = "pl_${pick.id}",
                            title = pick.title,
                            subtitle = pick.subtitle.ifBlank { shelf.title },
                            artworkUrl = pick.artworkUrl!!,
                            badge = shelf.title.take(18),
                            playlist = pick
                        )
                    )
                    addedThisRound = true
                    if (items.size >= 8) break
                }
            }
            if (!addedThisRound) break
            round++
        }

        // Fill remaining slots with distinct tracks from song shelves (never mirroring first playlist shelf)
        if (items.size < 4) {
            val songShelves = displayShelves.filter { it.tracks.isNotEmpty() }
            var trackRound = 0
            while (items.size < 6 && trackRound < 3) {
                var addedThisRound = false
                for (shelf in songShelves) {
                    val eligible = shelf.tracks.filter {
                        !it.artworkUrl.isNullOrBlank() && !seenKeys.contains("tr_${it.videoId}")
                    }
                    val pick = eligible.firstOrNull() ?: continue
                    if (seenKeys.add("tr_${pick.videoId}")) {
                        items.add(
                            FeaturedCarouselItem(
                                key = "tr_${pick.videoId}",
                                title = pick.title,
                                subtitle = pick.artist.ifBlank { shelf.title },
                                artworkUrl = pick.artworkUrl!!,
                                badge = shelf.title.take(18),
                                track = pick
                            )
                        )
                        addedThisRound = true
                        if (items.size >= 6) break
                    }
                }
                if (!addedThisRound) break
                trackRound++
            }
        }
        items
    }

    // Also guard against any duplicate playlist card appearing back-to-back between
    // Featured Picks and the very first playlist shelf below it.
    val featuredPlaylistIds = remember(heroCarouselItems) {
        heroCarouselItems.mapNotNull { it.playlist?.id }.toSet()
    }
    val renderDisplayShelves = remember(displayShelves, featuredPlaylistIds) {
        if (featuredPlaylistIds.isEmpty()) {
            displayShelves
        } else {
            val firstPlaylistShelfIndex = displayShelves.indexOfFirst { it.playlists.isNotEmpty() }
            if (firstPlaylistShelfIndex == -1) {
                displayShelves
            } else {
                displayShelves.mapIndexedNotNull { idx, shelf ->
                    if (idx == firstPlaylistShelfIndex) {
                        val deduped = shelf.playlists.filterNot { featuredPlaylistIds.contains(it.id) }
                        if (deduped.isEmpty()) null else shelf.copy(playlists = deduped)
                    } else {
                        shelf
                    }
                }
            }
        }
    }

    val shouldLoadMore by remember {
        derivedStateOf {
            val totalItems = mainListState.layoutInfo.totalItemsCount
            val lastVisibleItemIndex = mainListState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            totalItems > 0 &&
                lastVisibleItemIndex >= totalItems - 2 &&
                !isLoadingMoreShelves &&
                !isExploreLoading &&
                !exploreContinuationToken.isNullOrBlank()
        }
    }

    LaunchedEffect(shouldLoadMore, exploreContinuationToken, isLoadingMoreShelves, isExploreLoading) {
        if (shouldLoadMore && !exploreContinuationToken.isNullOrBlank() && !isLoadingMoreShelves && !isExploreLoading) {
            viewModel.loadMoreShelves()
        }
    }

    val pullToRefreshState = rememberPullToRefreshState()
    val bottomClearance = LocalBottomOverlayPadding.current +
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        PullToRefreshBox(
            isRefreshing = isPullRefreshing,
            onRefresh = {
                isPullRefreshing = true
                if (isYouTubeLoggedIn) {
                    viewModel.refreshYouTubeLibrary()
                }
                viewModel.loadExploreAndCharts(force = true)
                showFeedback(if (isYouTubeLoggedIn) "Refreshing library & charts..." else "Refreshing feed...")
            },
            state = pullToRefreshState,
            modifier = Modifier.fillMaxSize(),
            indicator = {
                PullToRefreshDefaults.IndicatorBox(
                    state = pullToRefreshState,
                    isRefreshing = isPullRefreshing,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 64.dp),
                    containerColor = colorScheme.primaryContainer
                ) {
                    ExpressiveLoadingIndicator(
                        color = colorScheme.onPrimaryContainer,
                        size = 32.dp
                    )
                }
            }
        ) {
            LazyColumn(
                state = mainListState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomClearance)
            ) {
            // Top Spacing & Header
            item {
                Spacer(
                    modifier = Modifier
                        .statusBarsPadding()
                        .height(60.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp)
                    ) {
                        Text(
                            text = "YouTube Music Hub",
                            color = textColor,
                            fontSize = 26.sp,
                            lineHeight = 30.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.6).sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Live dynamic charts, ready-made playlists & library",
                            color = textSub,
                            fontSize = 13.sp,
                            letterSpacing = (-0.1).sp
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        // Listening History Badge (Expressive Squircle, >= 48dp touch target)
                        ExpressiveIconBadge(
                            imageVector = Icons.Default.History,
                            contentDescription = "Listening History",
                            containerColor = tonalSurface,
                            contentColor = textColor,
                            shape = ExpressiveSquircleShape,
                            size = 42.dp,
                            iconSize = 20.dp,
                            onClick = onOpenListeningHistory
                        )

                        // Create Playlist Badge (Expressive 9-lobed Cookie, >= 48dp touch target)
                        ExpressiveIconBadge(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Create Playlist",
                            containerColor = AccentColor,
                            contentColor = onAccentColor,
                            shape = ExpressiveCookie9Shape,
                            size = 42.dp,
                            iconSize = 22.dp,
                            onClick = { showCreateChoiceDialog = true }
                        )
                    }
                }
            }

            // Mood & Activity Category Filter Chips
            item {
                val moodCategories = listOf(
                    "All", "Chill", "Workout", "Energize", "Feel good", "Romance", 
                    "Focus", "Party", "Sad", "Sleep", "Commute", "Gaming",
                    "Pop", "Hip-hop", "Rock", "Indie & alternative", "Dance & electronic", 
                    "R&B & soul", "K-Pop", "Classical"
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Dedicated Language Selector Pill (borderless high-contrast tonal fill, 48dp touch height)
                    item {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(ExpressivePillShape)
                                .clickable { showLanguageSheet = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = ExpressivePillShape,
                                color = AccentColor.copy(alpha = if (isDarkMode) 0.22f else 0.14f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .heightIn(min = 40.dp)
                                        .padding(start = 8.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    LanguageBadge(
                                        script = languageChipScript,
                                        size = 24.dp,
                                        fontSize = 11.sp,
                                        accentColor = AccentColor
                                    )
                                    Text(
                                        text = languageChipLabel,
                                        color = textColor,
                                        fontFamily = ActiveAppFontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = (-0.2).sp
                                    )
                                    Icon(
                                        imageVector = Icons.Default.ArrowDropDown,
                                        contentDescription = "Select Language",
                                        tint = AccentColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    items(moodCategories, key = { it }) { mood ->
                        val isSelected = mood.equals(selectedMoodCategory, ignoreCase = true)
                        val moodIcon = when (mood.lowercase()) {
                            "all" -> Icons.Default.Explore
                            "chill" -> Icons.Default.Spa
                            "workout" -> Icons.Default.FitnessCenter
                            "energize" -> Icons.Default.Bolt
                            "feel good" -> Icons.Default.SentimentSatisfiedAlt
                            "romance" -> Icons.Default.Favorite
                            "focus" -> Icons.Default.Psychology
                            "party" -> Icons.Default.Celebration
                            "sad" -> Icons.Default.WaterDrop
                            "sleep" -> Icons.Default.Bedtime
                            "commute" -> Icons.Default.DirectionsCar
                            "gaming" -> Icons.Default.SportsEsports
                            "pop" -> Icons.Default.Mic
                            "hip-hop" -> Icons.Default.Album
                            "rock" -> Icons.Default.ElectricBolt
                            "indie & alternative" -> Icons.Default.Audiotrack
                            "dance & electronic" -> Icons.Default.GraphicEq
                            "r&b & soul" -> Icons.Default.Nightlife
                            "k-pop" -> Icons.Default.AutoAwesome
                            "classical" -> Icons.Default.Piano
                            else -> Icons.Default.MusicNote
                        }
                        ToggleButton(
                            checked = isSelected,
                            onCheckedChange = { viewModel.selectMoodCategory(mood) },
                            colors = ToggleButtonDefaults.colors(
                                containerColor = colorScheme.surfaceContainerHigh,
                                contentColor = colorScheme.onSurfaceVariant,
                                checkedContainerColor = colorScheme.primaryContainer,
                                checkedContentColor = colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(
                                imageVector = moodIcon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = mood,
                                fontFamily = ActiveAppFontFamily,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                letterSpacing = (-0.2).sp,
                                maxLines = 1
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            // 1. Compact Single-Row YouTube Music Account Bar (~68dp tall, above-the-fold friendly)
            item {
                val heroContainerStart = if (isYouTubeLoggedIn) colorScheme.primaryContainer else colorScheme.surfaceContainerHigh
                val heroContainerEnd = if (isYouTubeLoggedIn) colorScheme.tertiaryContainer else colorScheme.surfaceContainerHighest
                val heroTextInk = if (isYouTubeLoggedIn) colorScheme.onPrimaryContainer else colorScheme.onSurface
                val heroSubInk = if (isYouTubeLoggedIn) colorScheme.onPrimaryContainer.copy(alpha = 0.78f) else colorScheme.onSurfaceVariant
                val heroBtnBg = colorScheme.primary
                val heroBtnInk = colorScheme.onPrimary
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                        .heightIn(min = 68.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(listOf(heroContainerStart, heroContainerEnd))
                        )
                ) {
                    // Living animated M3E shapes backdrop
                    LivingShapeBackdrop(
                        modifier = Modifier.matchParentSize(),
                        seedKey = if (isYouTubeLoggedIn) youtubeUserName else "guest_hub",
                        colors = listOf(
                            colorScheme.primary.copy(alpha = 0.14f),
                            colorScheme.tertiary.copy(alpha = 0.10f),
                            heroTextInk.copy(alpha = 0.06f)
                        ),
                        shapeCount = 2
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    if (isYouTubeLoggedIn) {
                                        if (youtubeLikedSongs.isNotEmpty()) {
                                            viewModel.playOnlinePlaylist(youtubeLikedSongs, 0)
                                            onNavigateToPlayer()
                                        } else {
                                            viewModel.refreshYouTubeLibrary()
                                        }
                                    } else {
                                        loginDialogCleanSession = true
                                        showYouTubeLoginDialog = true
                                    }
                                }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (isYouTubeLoggedIn && !youtubeUserAvatar.isNullOrBlank()) {
                                SmartArtworkImage(
                                    artworkUrl = youtubeUserAvatar!!,
                                    contentDescription = youtubeUserName ?: "YouTube Music",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(ExpressiveSquircleShape)
                                        .background(heroTextInk.copy(alpha = 0.12f))
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(ExpressiveSquircleShape)
                                        .background(colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AccountCircle,
                                        contentDescription = null,
                                        tint = colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "YouTube Music",
                                    color = heroTextInk,
                                    fontFamily = ActiveAppFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp,
                                    lineHeight = 18.sp,
                                    letterSpacing = (-0.2).sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isYouTubeLoggedIn) {
                                        youtubeUserName?.takeIf { it.isNotBlank() } ?: "Synced library & likes"
                                    } else {
                                        "Sign in to sync library & likes"
                                    },
                                    color = heroSubInk,
                                    fontFamily = ActiveAppFontFamily,
                                    fontSize = 12.sp,
                                    lineHeight = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (!isYouTubeLoggedIn) {
                            Button(
                                onClick = {
                                    loginDialogCleanSession = true
                                    showYouTubeLoginDialog = true
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = heroBtnBg,
                                    contentColor = heroBtnInk
                                ),
                                shape = ExpressivePillShape,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(
                                    text = "Sign in",
                                    fontFamily = ActiveAppFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.5.sp,
                                    maxLines = 1
                                )
                            }
                        } else {
                            FilledTonalButton(
                                onClick = { showAccountSwitcherDialog = true },
                                shape = ExpressivePillShape,
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = heroTextInk.copy(alpha = 0.14f),
                                    contentColor = heroTextInk
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Account",
                                    fontFamily = ActiveAppFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    maxLines = 1
                                )
                            }
                        }

                        ExpressiveIconBadge(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh feed",
                            containerColor = heroTextInk.copy(alpha = 0.14f),
                            contentColor = heroTextInk,
                            shape = ExpressiveClover4Shape,
                            size = 40.dp,
                            iconSize = 20.dp,
                            onClick = {
                                if (isYouTubeLoggedIn) {
                                    viewModel.refreshYouTubeLibrary()
                                }
                                viewModel.loadExploreAndCharts(force = true)
                                val message = if (isYouTubeLoggedIn) {
                                    "Refreshing library & charts..."
                                } else {
                                    "Refreshing feed..."
                                }
                                showFeedback(message)
                            }
                        )
                    }
                }
            }

            // 1.5 Top Featured M3E HorizontalMultiBrowseCarousel
            if (heroCarouselItems.isNotEmpty() && !(displayShelves.isEmpty() && (isLanguageLoading || isExploreLoading))) {
                item(key = "featured_multi_browse_carousel") {
                    val carouselState = rememberCarouselState { heroCarouselItems.size }
                    Column(modifier = Modifier.padding(top = 18.dp)) {
                        Column(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "Featured Picks",
                                color = textColor,
                                fontFamily = ActiveAppFontFamily,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.4).sp
                            )
                            Text(
                                text = if (isYouTubeLoggedIn) {
                                    "Cross-shelf highlights from your charts, moods & discoveries"
                                } else {
                                    "Top highlights across charts, albums & playlists"
                                },
                                color = textSub,
                                fontFamily = ActiveAppFontFamily,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                        HorizontalMultiBrowseCarousel(
                            state = carouselState,
                            preferredItemWidth = 224.dp,
                            itemSpacing = 12.dp,
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(228.dp)
                        ) { index ->
                            val item = heroCarouselItems[index]
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .maskClip(MaterialTheme.shapes.extraLarge)
                                    .background(colorScheme.surfaceContainerHigh)
                                    .clickable {
                                        if (item.playlist != null) {
                                            selectedPlaylist = SelectedOnlinePlaylist(
                                                id = item.playlist.id,
                                                title = item.playlist.title,
                                                subtitle = item.playlist.subtitle,
                                                artworkUrl = item.playlist.artworkUrl
                                            )
                                        } else if (item.track != null) {
                                            viewModel.playOnlinePlaylist(listOf(item.track.toTrackEntity().copy(isVideo = false)), 0)
                                            onNavigateToPlayer()
                                        }
                                    }
                            ) {
                                SmartArtworkImage(
                                    artworkUrl = item.artworkUrl,
                                    contentDescription = item.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                    thumbnailQuality = "Medium (480p)"
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    Color.Transparent,
                                                    Color.Black.copy(alpha = 0.25f),
                                                    Color.Black.copy(alpha = 0.82f)
                                                )
                                            )
                                        )
                                )
                                Surface(
                                    shape = ExpressivePillShape,
                                    color = colorScheme.primaryContainer.copy(alpha = 0.92f),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = item.badge,
                                        color = colorScheme.onPrimaryContainer,
                                        fontFamily = ActiveAppFontFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .fillMaxWidth()
                                        .padding(14.dp)
                                ) {
                                    Text(
                                        text = item.title,
                                        color = Color.White,
                                        fontFamily = ActiveAppFontFamily,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = (-0.2).sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (item.subtitle.isNotBlank()) {
                                        Text(
                                            text = item.subtitle,
                                            color = Color.White.copy(alpha = 0.82f),
                                            fontFamily = ActiveAppFontFamily,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Custom In-App Online Playlists (Top Priority)
            if (customOnlinePlaylists.isNotEmpty()) {
                item {
                    Column(modifier = Modifier.padding(top = 24.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "My Custom Playlists",
                                color = textColor,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.4).sp
                            )
                            Surface(
                                shape = ExpressivePillShape,
                                color = tonalSurface
                            ) {
                                Text(
                                    text = "${customOnlinePlaylists.size} playlist${if (customOnlinePlaylists.size != 1) "s" else ""}",
                                    color = textSub,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        val customCarouselState = rememberCarouselState { customOnlinePlaylists.size }
                        HorizontalUncontainedCarousel(
                            state = customCarouselState,
                            itemWidth = 188.dp,
                            itemSpacing = 12.dp,
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(252.dp)
                                .padding(vertical = 4.dp)
                        ) { index ->
                            val playlist = customOnlinePlaylists[index]
                            CustomPlaylistCard(
                                playlist = playlist,
                                viewModel = viewModel,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .maskClip(RoundedCornerShape(24.dp)),
                                isDarkMode = isDarkMode,
                                onClick = { selectedCustomPlaylist = playlist },
                                onSetHero = { viewModel.setHeroPlaylistId("custom_${playlist.id}") },
                                onEdit = { editingPlaylist = playlist },
                                onDelete = { viewModel.deleteOnlinePlaylist(playlist.id) },
                                onSyncSpotify = { triggerSpotifySync(playlist) },
                                onLinkSpotify = { linkingSpotifyPlaylist = playlist }
                            )
                        }
                    }
                }
            }

            // 3. User Liked Playlists (When Signed In)
            if (isYouTubeLoggedIn && youtubeUserPlaylists.isNotEmpty() && selectedMoodCategory == "All") {
                item {
                    Column(modifier = Modifier.padding(top = 24.dp)) {
                        Text(
                            text = "My YouTube Music Playlists",
                            color = textColor,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.4).sp,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                        )

                        val ytCarouselState = rememberCarouselState { youtubeUserPlaylists.size }
                        HorizontalUncontainedCarousel(
                            state = ytCarouselState,
                            itemWidth = 188.dp,
                            itemSpacing = 12.dp,
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(252.dp)
                                .padding(vertical = 4.dp)
                        ) { index ->
                            val pl: InnerTubePlaylist = youtubeUserPlaylists[index]
                            PlaylistSquareCard(
                                playlist = pl,
                                isDarkMode = isDarkMode,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .maskClip(RoundedCornerShape(24.dp)),
                                onClick = {
                                    selectedPlaylist = SelectedOnlinePlaylist(
                                        id = pl.id,
                                        title = pl.title,
                                        subtitle = pl.subtitle,
                                        artworkUrl = pl.artworkUrl,
                                        isYouTubeUserPlaylist = true
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // 4. Dedicated Data-Driven Dynamic Feed Shelves
            val showLanguageSkeleton = displayShelves.isEmpty() && (isLanguageLoading || isExploreLoading)

            if (showLanguageSkeleton) {
                item(key = "language_skeleton_section") {
                    val shimmerBrush = rememberShimmerBrush(isDarkMode = isDarkMode)
                    LanguageSkeletonSection(
                        isDarkMode = isDarkMode,
                        shimmerBrush = shimmerBrush
                    )
                }
            } else if (displayShelves.isEmpty() && !isExploreLoading && !isLanguageLoading) {
                item(key = "empty_or_offline_state") {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        shape = RoundedCornerShape(24.dp),
                        color = tonalSurface
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (selectedMoodCategory == "All") {
                                        if (preferredLanguage.equals("Auto", ignoreCase = true) || preferredLanguage.equals("Default", ignoreCase = true)) "Couldn't load music feed" else "Couldn't load $preferredLanguage music"
                                    } else "No content found for \"$selectedMoodCategory\"",
                                    color = textColor,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.2).sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Check connection & retry",
                                    color = textSub,
                                    fontSize = 13.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Button(
                                onClick = {
                                    if (selectedMoodCategory == "All") {
                                        viewModel.loadLanguagePlaylists(preferredLanguage, force = true)
                                        viewModel.loadExploreAndCharts(force = true)
                                    } else {
                                        viewModel.loadExploreAndCharts(mood = selectedMoodCategory, force = true)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AccentColor,
                                    contentColor = onAccentColor
                                ),
                                shape = ExpressivePillShape,
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Retry", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            } else {
                renderDisplayShelves.forEach { shelf ->
                    if (shelf.tracks.isNotEmpty()) {
                        item(key = "song_shelf_${shelf.title}_${shelf.tracks.firstOrNull()?.videoId ?: ""}") {
                            OnlineSongShelf(
                                shelf = shelf,
                                isDarkMode = isDarkMode,
                                textColor = textColor,
                                textSub = textSub,
                                onSeeAll = {
                                    val trackEntities = shelf.tracks.map { it.toTrackEntity().copy(isVideo = false) }
                                    selectedPlaylist = SelectedOnlinePlaylist(
                                        id = "shelf_${shelf.title}",
                                        title = shelf.title,
                                        subtitle = shelf.subtitle.ifBlank { "${shelf.tracks.size} songs" },
                                        initialTracks = trackEntities
                                    )
                                },
                                onPlayAll = {
                                    val trackEntities = shelf.tracks.map { it.toTrackEntity().copy(isVideo = false) }
                                    viewModel.playOnlinePlaylist(trackEntities, 0)
                                    onNavigateToPlayer()
                                },
                                onTrackClick = { globalIndex ->
                                    val trackEntities = shelf.tracks.map { it.toTrackEntity().copy(isVideo = false) }
                                    viewModel.playOnlinePlaylist(trackEntities, globalIndex)
                                    onNavigateToPlayer()
                                }
                            )
                        }
                    } else if (shelf.playlists.isNotEmpty()) {
                        item(key = "playlist_shelf_${shelf.title}_${shelf.playlists.firstOrNull()?.id ?: ""}") {
                            val isAuto = specificLanguages.isEmpty()
                            val matchedLang = specificLanguages.firstOrNull { lang ->
                                shelf.subtitle.contains(lang, ignoreCase = true) ||
                                    shelf.title.contains(lang, ignoreCase = true)
                            } ?: specificLanguages.firstOrNull()
                            val badgeScript = if (!isAuto && matchedLang != null && (shelf.title.contains("Featured", ignoreCase = true) || shelf.subtitle.contains(matchedLang, ignoreCase = true))) {
                                SupportedLanguages.getNativeScript(matchedLang)
                            } else {
                                null
                            }
                            OnlinePlaylistShelf(
                                title = shelf.title,
                                subtitle = shelf.subtitle,
                                playlists = shelf.playlists,
                                isDarkMode = isDarkMode,
                                textColor = textColor,
                                textSub = textSub,
                                badgeScript = badgeScript,
                                onPlaylistClick = { pl ->
                                    selectedPlaylist = SelectedOnlinePlaylist(
                                        id = pl.id,
                                        title = pl.title,
                                        subtitle = pl.subtitle,
                                        artworkUrl = pl.artworkUrl
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // Paginated continuation loading indicator
            if (isLoadingMoreShelves && !exploreContinuationToken.isNullOrBlank()) {
                item(key = "loading_more_shelves_indicator") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        ExpressiveContainedLoadingIndicator(size = 48.dp)
                    }
                }
            }
        }
        }

        // YouTube Music Login Dialog
        if (showYouTubeLoginDialog) {
            YouTubeLoginDialog(
                cleanSession = loginDialogCleanSession,
                onDismiss = {
                    showYouTubeLoginDialog = false
                    loginDialogCleanSession = false
                },
                onLoginSuccess = { cookie, name ->
                    viewModel.saveYouTubeCookies(cookie, name)
                }
            )
        }

        // Account Switcher Dialog
        if (showAccountSwitcherDialog) {
            AccountSwitcherDialog(
                currentAccountName = youtubeUserName,
                currentAccountHandle = youtubeUserHandle,
                savedAccounts = youtubeSavedAccounts,
                isDarkMode = isDarkMode,
                onDismiss = { showAccountSwitcherDialog = false },
                onSelectAccount = { accountId ->
                    viewModel.switchYouTubeAccount(accountId)
                    showAccountSwitcherDialog = false
                },
                onRemoveAccount = { accountId ->
                    viewModel.removeYouTubeAccount(accountId)
                },
                onAddNewAccount = {
                    showAccountSwitcherDialog = false
                    loginDialogCleanSession = true
                    showYouTubeLoginDialog = true
                },
                onLogoutCurrent = {
                    viewModel.logoutYouTube()
                    showAccountSwitcherDialog = false
                }
            )
        }

        // Choice Dialog to pick playlist type if clicking "+"
        if (showCreateChoiceDialog) {
            com.akshay.musicplayer.ui.components.CreatePlaylistChoiceDialog(
                isYouTubeLoggedIn = isYouTubeLoggedIn,
                isDarkMode = isDarkMode,
                onSelectType = { type ->
                    showCreateChoiceDialog = false
                    showCreateDialogType = type
                },
                onDismiss = { showCreateChoiceDialog = false }
            )
        }

        // Dialog for creating YouTube playlist
        if (showCreateDialogType == "youtube") {
            CreateOnlinePlaylistDialog(
                onDismiss = { showCreateDialogType = null },
                onCreate = { name, desc ->
                    viewModel.createYouTubePlaylist(name, desc ?: "") { id ->
                        if (id != null) {
                            Toast.makeText(context, "Created YouTube Playlist \"$name\"", Toast.LENGTH_SHORT).show()
                            viewModel.refreshYouTubeLibrary()
                        } else {
                            Toast.makeText(context, "Failed to create YouTube Playlist", Toast.LENGTH_SHORT).show()
                        }
                    }
                    showCreateDialogType = null
                },
                isDarkMode = isDarkMode
            )
        }

        // Dialog for creating Custom Online Playlist
        if (showCreateDialogType == "online") {
            CreateOnlinePlaylistDialog(
                onDismiss = { showCreateDialogType = null },
                onCreate = { name, desc ->
                    viewModel.createOnlinePlaylist(name, desc)
                    showCreateDialogType = null
                    Toast.makeText(context, "Created Online Playlist \"$name\"", Toast.LENGTH_SHORT).show()
                },
                isDarkMode = isDarkMode
            )
        }

        // Dialog for creating Local Playlist
        if (showCreateDialogType == "local") {
            CreatePlaylistDialog(
                isDarkMode = isDarkMode,
                onConfirm = { name ->
                    viewModel.createPlaylist(name)
                    showCreateDialogType = null
                    Toast.makeText(context, "Created Local Playlist \"$name\"", Toast.LENGTH_SHORT).show()
                },
                onDismiss = { showCreateDialogType = null }
            )
        }

        // Edit Online Playlist Dialog
        if (editingPlaylist != null) {
            val plToEdit = editingPlaylist!!
            EditPlaylistDialog(
                initialName = plToEdit.name,
                initialDescription = plToEdit.description ?: "",
                onConfirm = { newName, _ ->
                    viewModel.renameOnlinePlaylist(plToEdit.id, newName)
                    editingPlaylist = null
                },
                onDismiss = { editingPlaylist = null }
            )
        }

        // Dedicated Multi-Select Music Language Bottom Sheet
        if (showLanguageSheet) {
            LanguageSelectorBottomSheet(
                selectedLanguage = preferredLanguage,
                selectedLanguages = preferredLanguages,
                isDarkMode = isDarkMode,
                onLanguageSelected = { newLang ->
                    viewModel.setPreferredLanguage(newLang)
                    showLanguageSheet = false
                },
                onApplyLanguages = { langs ->
                    viewModel.setPreferredLanguages(langs)
                    showLanguageSheet = false
                },
                onDismiss = { showLanguageSheet = false }
            )
        }

        // Overlay for Selected Online Playlist Details
        AnimatedVisibility(
            visible = selectedPlaylist != null,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(androidx.compose.animation.core.tween(250)),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(androidx.compose.animation.core.tween(200))
        ) {
            if (selectedPlaylist != null) {
                val pl = selectedPlaylist!!
                var playlistTracks by remember { mutableStateOf<List<TrackEntity>>(emptyList()) }
                var isLoadingTracks by remember { mutableStateOf(true) }

                LaunchedEffect(pl.id) {
                    if (pl.initialTracks != null && pl.initialTracks.isNotEmpty()) {
                        playlistTracks = pl.initialTracks
                        isLoadingTracks = false
                    } else {
                        isLoadingTracks = true
                        val query = when {
                            pl.id.startsWith("query:") -> pl.id.removePrefix("query:")
                            pl.id.startsWith("browse:") -> pl.id
                            pl.id == "LM" -> "browse:LM"
                            else -> "browse:${pl.id}"
                        }
                        val fetched = viewModel.getCuratedPlaylistTracks(query)
                        playlistTracks = fetched
                        if (pl.id.startsWith("VL") || pl.id.startsWith("MPRE") || pl.id.startsWith("RD") || pl.id == "LM") {
                            val trueDesc = viewModel.fetchPlaylistDescription(pl.id) ?: viewModel.getPlaylistDescription(pl.id)
                            if (!trueDesc.isNullOrBlank() && trueDesc != pl.description) {
                                selectedPlaylist = pl.copy(description = trueDesc)
                            }
                        }
                        isLoadingTracks = false
                    }
                }

                OnlinePlaylistDetailScreen(
                    title = pl.title,
                    subtitle = pl.subtitle,
                    description = pl.description,
                    gradientColors = pl.gradientColors.map { Color(it) },
                    tracks = playlistTracks,
                    isLoading = isLoadingTracks,
                    isCustomUserPlaylist = pl.isYouTubeUserPlaylist,
                    isDarkMode = isDarkMode,
                    viewModel = viewModel,
                    artworkUrl = pl.artworkUrl,
                    onDownloadTrack = { track -> viewModel.downloadOnlineTrack(context, track) },
                    onBackClick = { selectedPlaylist = null },
                    onPlayAllClick = {
                        if (playlistTracks.isNotEmpty()) {
                            viewModel.playOnlinePlaylist(playlistTracks, 0, pl)
                            selectedPlaylist = null
                            onNavigateToPlayer()
                        }
                    },
                    onShuffleClick = {
                        if (playlistTracks.isNotEmpty()) {
                            viewModel.playOnlineShuffle(playlistTracks, pl)
                            selectedPlaylist = null
                            onNavigateToPlayer()
                        }
                    },
                    onPlayNextClick = {
                        if (playlistTracks.isNotEmpty()) {
                            viewModel.playNextTracks(playlistTracks)
                            Toast.makeText(context, "Playing ${playlistTracks.size} track(s) next", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onAddToQueueClick = {
                        if (playlistTracks.isNotEmpty()) {
                            viewModel.addTracksToQueue(playlistTracks)
                            Toast.makeText(context, "Added ${playlistTracks.size} track(s) to Queue", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onTrackClick = { index ->
                        viewModel.playOnlinePlaylist(playlistTracks, index, pl)
                        selectedPlaylist = null
                        onNavigateToPlayer()
                    },
                    onRemoveTrack = if (pl.isYouTubeUserPlaylist) { track ->
                        val vid = if (track.filePath.startsWith("online:")) track.filePath.removePrefix("online:")
                        else if (track.artworkUrl != null && track.artworkUrl.contains("/vi/")) track.artworkUrl.substringAfter("/vi/").substringBefore("/")
                        else ""
                        if (vid.isNotBlank()) {
                            viewModel.removeTrackFromYouTubePlaylist(pl.id, vid) { success ->
                                if (success) {
                                    playlistTracks = playlistTracks.filter { it.id != track.id }
                                    Toast.makeText(context, "Removed from YouTube Playlist", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Failed to remove from YouTube Playlist", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    } else null,
                    onEditPlaylistDetails = if (pl.isYouTubeUserPlaylist) { newName, newDesc ->
                        viewModel.editYouTubePlaylistDetails(pl.id, newName, newDesc) { success ->
                            if (success) {
                                selectedPlaylist = pl.copy(title = newName, description = newDesc)
                                Toast.makeText(context, "Updated YouTube Playlist", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "Failed to update YouTube Playlist", Toast.LENGTH_SHORT).show()
                            }
                        }
                    } else null,
                    onDeletePlaylist = if (pl.isYouTubeUserPlaylist) {
                        {
                            viewModel.deleteYouTubePlaylist(pl.id) { success ->
                                if (success) {
                                    selectedPlaylist = null
                                    Toast.makeText(context, "Deleted YouTube Playlist", Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, "Failed to delete YouTube Playlist", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    } else null
                )
            }
        }

        // Overlay for Selected Custom Playlist Details
        AnimatedVisibility(
            visible = selectedCustomPlaylist != null,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(androidx.compose.animation.core.tween(250)),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(androidx.compose.animation.core.tween(200))
        ) {
            if (selectedCustomPlaylist != null) {
                val custom = customOnlinePlaylists.find { it.id == selectedCustomPlaylist?.id } ?: selectedCustomPlaylist!!
                val flow = remember(custom.id) { viewModel.getOnlinePlaylistTracks(custom.id) }
                val tracks by flow.collectAsState(initial = emptyList())

                OnlinePlaylistDetailScreen(
                    title = custom.name,
                    subtitle = "${tracks.size} tracks",
                    description = custom.description,
                    gradientColors = listOf(Color(0xFF8E2DE2), Color(0xFF4A00E0)),
                    tracks = tracks,
                    isLoading = false,
                    isCustomUserPlaylist = true,
                    isDarkMode = isDarkMode,
                    viewModel = viewModel,
                    spotifyUrl = custom.spotifyUrl,
                    onSyncSpotify = if (!custom.spotifyUrl.isNullOrBlank()) {
                        { triggerSpotifySync(custom) }
                    } else null,
                    onLinkSpotify = { newUrl ->
                        viewModel.updateOnlinePlaylistSpotifyUrl(custom.id, newUrl)
                        triggerSpotifySync(custom.copy(spotifyUrl = newUrl))
                    },
                    onUnlinkSpotify = {
                        viewModel.updateOnlinePlaylistSpotifyUrl(custom.id, null)
                        Toast.makeText(context, "Unlinked from Spotify", Toast.LENGTH_SHORT).show()
                    },
                    onDownloadTrack = { track -> viewModel.downloadOnlineTrack(context, track) },
                    onBackClick = { selectedCustomPlaylist = null },
                    onPlayAllClick = {
                        if (tracks.isNotEmpty()) {
                            viewModel.playOnlinePlaylist(tracks, 0)
                            selectedCustomPlaylist = null
                            onNavigateToPlayer()
                        }
                    },
                    onShuffleClick = {
                        if (tracks.isNotEmpty()) {
                            viewModel.playOnlineShuffle(tracks)
                            selectedCustomPlaylist = null
                            onNavigateToPlayer()
                        }
                    },
                    onPlayNextClick = {
                        if (tracks.isNotEmpty()) {
                            viewModel.playNextTracks(tracks)
                            Toast.makeText(context, "Playing ${tracks.size} track(s) next", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onAddToQueueClick = {
                        if (tracks.isNotEmpty()) {
                            viewModel.addTracksToQueue(tracks)
                            Toast.makeText(context, "Added ${tracks.size} track(s) to Queue", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onTrackClick = { index: Int ->
                        viewModel.playOnlinePlaylist(tracks, index)
                        selectedCustomPlaylist = null
                        onNavigateToPlayer()
                    },
                    onRemoveTrack = { track: TrackEntity ->
                        viewModel.removeTrackFromOnlinePlaylist(custom.id, track.id)
                    },
                    onMoveTrack = { fromIndex: Int, toIndex: Int ->
                        viewModel.moveTrackInOnlinePlaylist(custom.id, fromIndex, toIndex)
                    },
                    onEditPlaylistDetails = { newName: String, newDesc: String ->
                        viewModel.updateOnlinePlaylistDetails(custom.id, newName, newDesc)
                    },
                    onDeletePlaylist = {
                        viewModel.deleteOnlinePlaylist(custom.id)
                        selectedCustomPlaylist = null
                    }
                )
            }
        }

        // Overlay for Spotify Sync Screen
        AnimatedVisibility(
            visible = showSpotifySyncScreen,
            enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(androidx.compose.animation.core.tween(300)),
            exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut(androidx.compose.animation.core.tween(250))
        ) {
            SpotifyImportScreen(
                viewModel = viewModel,
                onBackClick = {
                    viewModel.resetSpotifyImport()
                    showSpotifySyncScreen = false
                }
            )
        }

        // Dialog for linking Spotify to an existing playlist
        if (linkingSpotifyPlaylist != null) {
            val targetPlaylist = linkingSpotifyPlaylist!!
            var inputUrl by remember { mutableStateOf(targetPlaylist.spotifyUrl ?: "") }
            AlertDialog(
                onDismissRequest = { linkingSpotifyPlaylist = null },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1DB954).copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.MusicNote, contentDescription = null, tint = Color(0xFF1DB954), modifier = Modifier.size(16.dp))
                        }
                        Text("Link Spotify Playlist", color = colorScheme.onSurface, fontFamily = ActiveAppFontFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    }
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "Paste the public Spotify link for \"${targetPlaylist.name}\" to enable 1-tap resyncing in the future:",
                            color = colorScheme.onSurfaceVariant,
                            fontSize = 13.sp
                        )
                        OutlinedTextField(
                            value = inputUrl,
                            onValueChange = { inputUrl = it },
                            placeholder = { Text("https://open.spotify.com/playlist/...", fontSize = 13.sp) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF1DB954),
                                unfocusedBorderColor = colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val trimmed = inputUrl.trim()
                            if (trimmed.isNotBlank()) {
                                viewModel.updateOnlinePlaylistSpotifyUrl(targetPlaylist.id, trimmed)
                                linkingSpotifyPlaylist = null
                                triggerSpotifySync(targetPlaylist.copy(spotifyUrl = trimmed))
                            }
                        },
                        enabled = inputUrl.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1DB954))
                    ) {
                        Text("Link & Sync", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { linkingSpotifyPlaylist = null }) {
                        Text("Cancel")
                    }
                },
                containerColor = colorScheme.surfaceContainerHigh
            )
        }
    }
}

@Composable
fun OnlinePlaylistShelf(
    title: String,
    subtitle: String,
    playlists: List<InnerTubePlaylist>,
    isDarkMode: Boolean,
    textColor: Color,
    textSub: Color,
    badgeScript: String? = null,
    onPlaylistClick: (InnerTubePlaylist) -> Unit
) {
    if (playlists.isEmpty()) return

    Column(modifier = Modifier.padding(top = 24.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!badgeScript.isNullOrBlank()) {
                    LanguageBadge(
                        script = badgeScript,
                        size = 34.dp,
                        fontSize = 14.sp,
                        accentColor = AccentColor
                    )
                }
                Column {
                    Text(
                        text = title,
                        color = textColor,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.4).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            color = textSub,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 2.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        val shelfCarouselState = rememberCarouselState { playlists.size }
        HorizontalUncontainedCarousel(
            state = shelfCarouselState,
            itemWidth = 188.dp,
            itemSpacing = 12.dp,
            contentPadding = PaddingValues(horizontal = 20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(252.dp)
                .padding(vertical = 4.dp)
        ) { index ->
            val pl = playlists[index]
            PlaylistSquareCard(
                playlist = pl,
                isDarkMode = isDarkMode,
                modifier = Modifier
                    .fillMaxSize()
                    .maskClip(RoundedCornerShape(24.dp)),
                onClick = { onPlaylistClick(pl) }
            )
        }
    }
}

@Composable
fun OnlinePlaylistShelf(
    shelf: InnerTubeShelf,
    isDarkMode: Boolean,
    textColor: Color,
    textSub: Color,
    badgeScript: String? = null,
    onPlaylistClick: (InnerTubePlaylist) -> Unit
) {
    OnlinePlaylistShelf(
        title = shelf.title,
        subtitle = shelf.subtitle,
        playlists = shelf.playlists,
        isDarkMode = isDarkMode,
        textColor = textColor,
        textSub = textSub,
        badgeScript = badgeScript,
        onPlaylistClick = onPlaylistClick
    )
}

@Composable
fun OnlineSongShelf(
    shelf: InnerTubeShelf,
    isDarkMode: Boolean,
    textColor: Color,
    textSub: Color,
    onSeeAll: () -> Unit,
    onPlayAll: () -> Unit,
    onTrackClick: (Int) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val pillBg = colorScheme.surfaceContainerHigh
    Column(modifier = Modifier.padding(top = 24.dp)) {
        // Section Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f, fill = false)) {
                Text(
                    text = shelf.title,
                    color = textColor,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.4).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (shelf.subtitle.isNotBlank()) {
                    Text(
                        text = shelf.subtitle,
                        color = textSub,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 2.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // "Play all" borderless tonal pill
                Surface(
                    onClick = onPlayAll,
                    shape = ExpressivePillShape,
                    color = pillBg
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Play all",
                            tint = textColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Play all",
                            color = textColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.1).sp
                        )
                    }
                }

                // "See all" borderless accent tonal pill
                Surface(
                    onClick = onSeeAll,
                    shape = ExpressivePillShape,
                    color = AccentColor.copy(alpha = if (isDarkMode) 0.22f else 0.14f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "See all",
                            color = AccentColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.1).sp
                        )
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "See all",
                            tint = AccentColor,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }

        // Iconic 3-Row "Quick Picks" Horizontal Shelf with snap fling & segmented rows
        val songChunks = remember(shelf.tracks) { shelf.tracks.chunked(3) }
        val quickPicksListState = rememberLazyListState()
        val snapFlingBehavior = rememberSnapFlingBehavior(lazyListState = quickPicksListState)

        LazyRow(
            state = quickPicksListState,
            flingBehavior = snapFlingBehavior,
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(
                items = songChunks,
                key = { chunkIndex, _ -> "chunk_${shelf.title}_$chunkIndex" }
            ) { chunkIndex, chunk ->
                Column(
                    modifier = Modifier
                        .fillParentMaxWidth(0.86f)
                        .widthIn(min = 280.dp, max = 330.dp),
                    verticalArrangement = Arrangement.spacedBy(2.5.dp)
                ) {
                    chunk.forEachIndexed { itemIndex, track ->
                        val globalIndex = chunkIndex * 3 + itemIndex
                        CompactSongRowItem(
                            track = track,
                            isDarkMode = isDarkMode,
                            rowIndex = itemIndex,
                            rowsInColumn = chunk.size,
                            onClick = { onTrackClick(globalIndex) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CompactSongRowItem(
    track: InnerTubeTrack,
    isDarkMode: Boolean,
    rowIndex: Int = 0,
    rowsInColumn: Int = 1,
    onClick: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val imageRequest = remember(track.artworkUrl) {
        track.artworkUrl?.takeIf { it.isNotBlank() }?.let { url ->
            ImageRequest.Builder(context)
                .data(url)
                .crossfade(true)
                .build()
        }
    }
    val textPrimary = colorScheme.onSurface
    val textSec = colorScheme.onSurfaceVariant
    val rowShape = expressiveSegmentedShape(
        index = rowIndex,
        count = rowsInColumn,
        outerRadius = 22.dp,
        innerRadius = 6.dp
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .clip(rowShape)
            .background(colorScheme.surfaceContainer)
            .clickable(onClick = onClick)
            .padding(start = 8.dp, end = 2.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 46x46dp Expressive Squircle cover art thumbnail
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(ExpressiveSquircleShape)
                .background(colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            if (imageRequest != null) {
                AsyncImage(
                    model = imageRequest,
                    contentDescription = track.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (!track.artworkUrl.isNullOrBlank()) {
                com.akshay.musicplayer.ui.components.SmartArtworkImage(
                    artworkUrl = track.artworkUrl,
                    contentDescription = track.title,
                    modifier = Modifier.fillMaxSize(),
                    thumbnailQuality = "Low (240p)"
                )
            } else {
                Icon(
                    Icons.Default.MusicNote,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Song title and artist / duration subtitle
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = track.title,
                color = textPrimary,
                fontFamily = ActiveAppFontFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.2).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            val subtitle = remember(track.artist, track.durationSec) {
                val artist = track.artist.ifBlank { "YouTube Music" }
                if (track.durationSec > 0) {
                    val mins = track.durationSec / 60
                    val secs = track.durationSec % 60
                    "$artist • $mins:${secs.toString().padStart(2, '0')}"
                } else {
                    artist
                }
            }
            Text(
                text = subtitle,
                color = textSec,
                style = tabularTextStyle(MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp)),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(4.dp))

        IconButton(
            onClick = onClick,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = "Play",
                tint = colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
fun OnlineSongCard(
    track: InnerTubeTrack,
    isDarkMode: Boolean,
    onClick: () -> Unit
) {
    CompactSongRowItem(track = track, isDarkMode = isDarkMode, onClick = onClick)
}

@Composable
fun PlaylistSquareCard(
    playlist: InnerTubePlaylist,
    isDarkMode: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    DynamicPlaylistCard(
        title = playlist.title,
        subtitle = playlist.subtitle,
        artworkUrl = playlist.artworkUrl,
        isDarkMode = isDarkMode,
        modifier = modifier,
        onClick = onClick
    )
}

@Composable
fun DynamicPlaylistCard(
    title: String,
    subtitle: String,
    artworkUrl: String?,
    isDarkMode: Boolean,
    gradientColors: List<Long>? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = colorScheme.surfaceContainer
    val textPrimary = colorScheme.onSurface
    val textSec = colorScheme.onSurfaceVariant

    val context = androidx.compose.ui.platform.LocalContext.current
    val imageRequest = remember(artworkUrl) {
        artworkUrl?.takeIf { it.isNotBlank() }?.let { url ->
            ImageRequest.Builder(context)
                .data(url)
                .crossfade(true)
                .build()
        }
    }

    val sizedModifier = if (modifier == Modifier) {
        Modifier.width(180.dp).height(248.dp)
    } else {
        modifier
    }

    Column(
        modifier = sizedModifier
            .clip(RoundedCornerShape(24.dp))
            .background(cardBg)
            .clickable(onClick = onClick)
            .padding(10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(18.dp))
                .then(
                    if (!artworkUrl.isNullOrBlank()) {
                        Modifier.background(Color.Black.copy(alpha = 0.2f))
                    } else if (gradientColors != null && gradientColors.size >= 2) {
                        Modifier.background(Brush.linearGradient(gradientColors.map { Color(it) }))
                    } else {
                        Modifier.background(Color.Black.copy(alpha = 0.2f))
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            if (imageRequest != null) {
                AsyncImage(
                    model = imageRequest,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (!artworkUrl.isNullOrBlank()) {
                com.akshay.musicplayer.ui.components.SmartArtworkImage(
                    artworkUrl = artworkUrl,
                    contentDescription = title,
                    modifier = Modifier.fillMaxSize(),
                    thumbnailQuality = "Medium (480p)"
                )
            } else {
                Icon(
                    Icons.Default.MusicNote,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(40.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.Top
        ) {
            Text(
                text = title,
                color = textPrimary,
                fontSize = 14.sp,
                lineHeight = 17.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.2).sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    color = textSec,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun CustomPlaylistCard(
    playlist: OnlinePlaylistEntity,
    viewModel: PlayerViewModel,
    modifier: Modifier = Modifier,
    isDarkMode: Boolean,
    onClick: () -> Unit,
    onSetHero: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onSyncSpotify: (() -> Unit)? = null,
    onLinkSpotify: (() -> Unit)? = null,
    onPlay: (() -> Unit)? = null
) {
    val tracksFlow = remember(playlist.id) { viewModel.getOnlinePlaylistTracks(playlist.id) }
    val tracks by tracksFlow.collectAsState(initial = emptyList())
    val colorScheme = MaterialTheme.colorScheme
    val cardBg = colorScheme.surfaceContainer
    val onAccentColor = colorScheme.onPrimary
    val textPrimary = colorScheme.onSurface
    val textSec = colorScheme.onSurfaceVariant

    var showMenu by remember { mutableStateOf(false) }

    val sizedModifier = if (modifier == Modifier) {
        Modifier.width(180.dp).height(248.dp)
    } else {
        modifier
    }

    Column(
        modifier = sizedModifier
            .clip(RoundedCornerShape(24.dp))
            .background(cardBg)
            .clickable(onClick = onClick)
            .padding(10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center
        ) {
            PlaylistCollageArt(
                tracks = tracks,
                modifier = Modifier.fillMaxSize(),
                cornerRadius = 18.dp
            )

            // 3-Dots Menu Button overlay in top-end corner
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
            ) {
                val menuCorner = com.akshay.musicplayer.ui.theme.LocalCornerRadius.current.radiusDp
                val menuBg = colorScheme.surfaceContainerHigh
                val itemTextColor = colorScheme.onSurface
                val itemIconTint = colorScheme.onSurfaceVariant

                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .clickable { showMenu = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.MoreVert,
                        contentDescription = "Playlist options",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }

                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false },
                    shape = RoundedCornerShape(menuCorner),
                    containerColor = menuBg,
                    shadowElevation = 10.dp
                ) {
                    if (!playlist.spotifyUrl.isNullOrBlank() && onSyncSpotify != null) {
                        DropdownMenuItem(
                            text = { Text("Sync with Spotify", color = itemTextColor) },
                            onClick = { showMenu = false; onSyncSpotify() },
                            leadingIcon = { Icon(Icons.Default.Sync, contentDescription = null, tint = Color(0xFF1DB954)) }
                        )
                    } else if (onLinkSpotify != null) {
                        DropdownMenuItem(
                            text = { Text("Link Spotify", color = itemTextColor) },
                            onClick = { showMenu = false; onLinkSpotify() },
                            leadingIcon = { Icon(Icons.Default.Link, contentDescription = null, tint = Color(0xFF1DB954)) }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text("Edit Details", color = itemTextColor) },
                        onClick = { showMenu = false; onEdit() },
                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = itemIconTint) }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete Playlist", color = Color(0xFFEF5350)) },
                        onClick = { showMenu = false; onDelete() },
                        leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFEF5350)) }
                    )
                }
            }

            // Quick Play Button in bottom-end corner
            if (tracks.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(40.dp)
                        .shadow(6.dp, ExpressiveCookie9Shape, spotColor = AccentColor)
                        .clip(ExpressiveCookie9Shape)
                        .background(AccentColor)
                        .clickable {
                            if (onPlay != null) {
                                onPlay()
                            } else if (tracks.isNotEmpty()) {
                                viewModel.playOnlinePlaylist(
                                    tracks = tracks,
                                    startIndex = 0,
                                    playlistInfo = SelectedOnlinePlaylist(
                                        id = playlist.id.toString(),
                                        title = playlist.name,
                                        subtitle = "${tracks.size} track${if (tracks.size != 1) "s" else ""}",
                                        artworkUrl = playlist.artworkUrl
                                    )
                                )
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.PlayArrow,
                        contentDescription = "Play",
                        tint = onAccentColor,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.Top
        ) {
            Text(
                text = playlist.name,
                color = textPrimary,
                fontSize = 14.sp,
                lineHeight = 17.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.2).sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "${tracks.size} track${if (tracks.size != 1) "s" else ""}",
                color = textSec,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun CreateOnlinePlaylistDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String?) -> Unit,
    isDarkMode: Boolean = true
) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Online Playlist") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Playlist Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Description (Optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onCreate(name.trim(), desc.trim().ifBlank { null }) },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = AccentColor)
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun EditPlaylistDialog(
    initialName: String,
    initialDescription: String,
    onConfirm: (String, String?) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var desc by remember { mutableStateOf(initialDescription) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Playlist") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Playlist Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Description (Optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onConfirm(name.trim(), desc.trim().ifBlank { null }) },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = AccentColor)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}



@Composable
fun AccountSwitcherDialog(
    currentAccountName: String?,
    currentAccountHandle: String?,
    savedAccounts: List<YouTubeAccount>,
    isDarkMode: Boolean,
    onDismiss: () -> Unit,
    onSelectAccount: (String) -> Unit,
    onRemoveAccount: (String) -> Unit,
    onAddNewAccount: () -> Unit,
    onLogoutCurrent: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val bg = colorScheme.surfaceContainerHigh
    val textColor = colorScheme.onSurface
    val textSub = colorScheme.onSurfaceVariant
    val cardCorner = com.akshay.musicplayer.ui.theme.LocalCornerRadius.current.radiusDp

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "YouTube Music Accounts",
                    color = textColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = textSub)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Switch between accounts or sign in with another account:",
                    fontSize = 13.sp,
                    color = textSub
                )

                savedAccounts.forEach { acc ->
                    val isActive = (acc.name == currentAccountName && (acc.handle == currentAccountHandle || acc.handle == null))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isActive) (if (isDarkMode) Color(0xFF8E2DE2).copy(alpha = 0.25f) else Color(0xFF8E2DE2).copy(alpha = 0.12f))
                                else (if (isDarkMode) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.04f))
                            )
                            .border(
                                width = if (isActive) 1.5.dp else 0.dp,
                                color = if (isActive) Color(0xFF8E2DE2) else Color.Transparent,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                if (!isActive) onSelectAccount(acc.id)
                            }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (!acc.avatarUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = acc.avatarUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                )
                            } else {
                                Icon(
                                    Icons.Default.AccountCircle,
                                    contentDescription = null,
                                    tint = if (isActive) Color(0xFF8E2DE2) else textSub,
                                    modifier = Modifier.size(38.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = acc.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = textColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isActive) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = "Active",
                                            tint = Color(0xFF8E2DE2),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                if (!acc.handle.isNullOrBlank()) {
                                    Text(
                                        text = acc.handle,
                                        fontSize = 12.sp,
                                        color = textSub,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = { onRemoveAccount(acc.id) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "Remove Account",
                                tint = textSub,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Add Account Button
                OutlinedButton(
                    onClick = onAddNewAccount,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF8E2DE2)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF8E2DE2).copy(alpha = 0.6f))
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Add Another Account", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = Color(0xFF8E2DE2), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onLogoutCurrent) {
                Text("Log Out", color = Color.Red.copy(alpha = 0.8f))
            }
        },
        containerColor = bg,
        shape = RoundedCornerShape(24.dp)
    )
}

@Composable
fun rememberShimmerBrush(isDarkMode: Boolean): Brush {
    val colorScheme = MaterialTheme.colorScheme
    val shimmerColors = listOf(
        colorScheme.surfaceContainer,
        colorScheme.surfaceContainerHighest,
        colorScheme.surfaceContainer
    )

    val transition = rememberInfiniteTransition(label = "ShimmerTransition")
    val translateAnim by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1300f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ShimmerTranslation"
    )

    return Brush.linearGradient(
        colors = shimmerColors,
        start = Offset(translateAnim - 500f, translateAnim - 500f),
        end = Offset(translateAnim, translateAnim)
    )
}

@Composable
fun ShimmerShelfHeader(
    shimmerBrush: Brush,
    hasPillPlaceholder: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f, fill = false)) {
            // Title placeholder bar
            Box(
                modifier = Modifier
                    .width(190.dp)
                    .height(20.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(shimmerBrush)
            )
            Spacer(modifier = Modifier.height(6.dp))
            // Subtitle placeholder bar
            Box(
                modifier = Modifier
                    .width(130.dp)
                    .height(14.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(shimmerBrush)
            )
        }
        if (hasPillPlaceholder) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .width(76.dp)
                        .height(30.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(shimmerBrush)
                )
                Box(
                    modifier = Modifier
                        .width(68.dp)
                        .height(30.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(shimmerBrush)
                )
            }
        }
    }
}

@Composable
fun ShimmerCardSkeletonItem(
    isDarkMode: Boolean,
    shimmerBrush: Brush
) {
    val cardBg = MaterialTheme.colorScheme.surfaceContainer

    Column(
        modifier = Modifier
            .width(180.dp)
            .height(248.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(cardBg)
            .padding(10.dp)
    ) {
        // 160x160dp square rounded box
        Box(
            modifier = Modifier
                .size(160.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(shimmerBrush)
        )
        Spacer(modifier = Modifier.height(10.dp))
        // 2 lines of text skeleton below
        Box(
            modifier = Modifier
                .fillMaxWidth(0.82f)
                .height(14.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(shimmerBrush)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.55f)
                .height(12.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(shimmerBrush)
        )
    }
}

@Composable
fun CompactSongRowSkeletonItem(
    shimmerBrush: Brush
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .padding(vertical = 5.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 50x50dp softly rounded thumbnail skeleton
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(shimmerBrush)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            // Title text bar
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.68f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(shimmerBrush)
            )
            Spacer(modifier = Modifier.height(6.dp))
            // Artist/album text bar
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.42f)
                    .height(12.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(shimmerBrush)
            )
        }
    }
}

@Composable
fun LanguageSkeletonSection(
    isDarkMode: Boolean,
    shimmerBrush: Brush,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        // Shimmer shelf 1 ("Featured playlists for you" placeholder):
        // - Title & subtitle shimmer placeholder bars
        // - Horizontal row (LazyRow) of 4 card skeleton items (160x160dp square rounded box + 2 lines of text skeleton below)
        Column(modifier = Modifier.padding(top = 24.dp)) {
            ShimmerShelfHeader(shimmerBrush = shimmerBrush)
            Spacer(modifier = Modifier.height(4.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                userScrollEnabled = false
            ) {
                items(4) {
                    ShimmerCardSkeletonItem(isDarkMode = isDarkMode, shimmerBrush = shimmerBrush)
                }
            }
        }

        // Shimmer shelf 2 ("Trending songs for you" placeholder):
        // - Title & subtitle shimmer placeholder bars
        // - 4 compact song skeleton rows (50x50dp rounded thumbnail skeleton + 2 title/artist text bars)
        Column(modifier = Modifier.padding(top = 24.dp)) {
            ShimmerShelfHeader(shimmerBrush = shimmerBrush, hasPillPlaceholder = true)
            Spacer(modifier = Modifier.height(6.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                repeat(4) {
                    CompactSongRowSkeletonItem(shimmerBrush = shimmerBrush)
                }
            }
        }

        // Shimmer shelf 3 ("Brb, Being Nostalgic!" placeholder):
        // - Title & subtitle shimmer placeholder bars
        // - Horizontal row of 4 card skeleton items (160x160dp)
        Column(modifier = Modifier.padding(top = 24.dp)) {
            ShimmerShelfHeader(shimmerBrush = shimmerBrush)
            Spacer(modifier = Modifier.height(4.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                userScrollEnabled = false
            ) {
                items(4) {
                    ShimmerCardSkeletonItem(isDarkMode = isDarkMode, shimmerBrush = shimmerBrush)
                }
            }
        }

        // Shimmer shelf 4 ("Albums for you" placeholder):
        // - Title & subtitle shimmer placeholder bars
        // - Horizontal row of 4 card skeleton items (160x160dp)
        Column(modifier = Modifier.padding(top = 24.dp)) {
            ShimmerShelfHeader(shimmerBrush = shimmerBrush)
            Spacer(modifier = Modifier.height(4.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                userScrollEnabled = false
            ) {
                items(4) {
                    ShimmerCardSkeletonItem(isDarkMode = isDarkMode, shimmerBrush = shimmerBrush)
                }
            }
        }
    }
}
