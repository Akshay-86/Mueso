@file:Suppress("DEPRECATION")
package com.akshay.musicplayer.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akshay.musicplayer.data.db.PlaylistEntity
import com.akshay.musicplayer.ui.components.ClassicBottomBar
import com.akshay.musicplayer.ui.components.ClassicNavTab
import com.akshay.musicplayer.ui.components.DockedMiniPlayer
import com.akshay.musicplayer.ui.screens.ClassicPlayerScreen
import com.akshay.musicplayer.ui.theme.expressivePressScale
import com.akshay.musicplayer.ui.viewmodel.PlayerViewModel
import kotlinx.coroutines.launch

private val BgDark: Color
    @Composable
    get() = if (com.akshay.musicplayer.ui.theme.LocalIsPureBlack.current) Color(0xFF000000) else MaterialTheme.colorScheme.background

private val AccentOrange: Color
    @Composable
    get() = com.akshay.musicplayer.ui.theme.LocalAccentColor.current

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MainScreen(viewModel: PlayerViewModel) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val pagerState = rememberPagerState(initialPage = 1, pageCount = { 3 })
    val classicPagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })
    val dualPagerState = rememberPagerState(
        initialPage = if (viewModel.activeRealm.value == PlayerViewModel.PlayerRealm.OFFLINE) 1 else 2,
        pageCount = { 4 }
    )
    val coroutineScope = rememberCoroutineScope()
    var selectedPlaylist by remember { mutableStateOf<PlaylistEntity?>(null) }
    var selectedTrackForPlaylist by remember { mutableStateOf<com.akshay.musicplayer.domain.models.TrackEntity?>(null) }
    val onlinePlaylists by viewModel.onlinePlaylists.collectAsState()
    var isSearchActive by remember { mutableStateOf(false) }
    val searchQuery by viewModel.searchQuery.collectAsState()

    val selectedArtistPage by viewModel.selectedArtistPage.collectAsState()
    val isLoadingArtistPage by viewModel.isLoadingArtistPage.collectAsState()
    val selectedOnlinePlaylist by viewModel.selectedOnlinePlaylist.collectAsState()

    var showSettingsScreen by remember { mutableStateOf(false) }
    var showListeningHistory by remember { mutableStateOf(false) }
    val listeningHistory by viewModel.listeningHistory.collectAsState()
    val isGuestPersonalizationEnabled by viewModel.isGuestPersonalizationEnabled.collectAsState()
    val hasUnbackedUpChanges by viewModel.hasUnbackedUpChanges.collectAsState()
    val isBackupInProgress by viewModel.isBackupInProgress.collectAsState()
    val googleAccount by viewModel.googleAccount.collectAsState()

    val playerLayoutStyle by viewModel.playerLayoutStyle.collectAsState()
    val isSpotifyImportOpen by viewModel.isSpotifyImportOpen.collectAsState()
    var classicNavTab by remember { mutableStateOf(ClassicNavTab.LIBRARY) }
    var isClassicPlayerExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(playerLayoutStyle) {
        if (playerLayoutStyle == "classic") {
            if (showSettingsScreen) {
                classicNavTab = ClassicNavTab.SETTINGS
                classicPagerState.scrollToPage(ClassicNavTab.SETTINGS.ordinal)
                showSettingsScreen = false
            }
        } else if (playerLayoutStyle == "dual") {
            if (classicNavTab == ClassicNavTab.SETTINGS) {
                showSettingsScreen = true
                classicNavTab = ClassicNavTab.LIBRARY
                classicPagerState.scrollToPage(0)
            }
            val target = if (viewModel.activeRealm.value == PlayerViewModel.PlayerRealm.OFFLINE) 1 else 2
            dualPagerState.scrollToPage(target)
        } else {
            if (classicNavTab == ClassicNavTab.SETTINGS) {
                showSettingsScreen = true
                classicNavTab = ClassicNavTab.LIBRARY
                classicPagerState.scrollToPage(0)
            }
        }
    }

    val playbackState by viewModel.playbackState.collectAsState()
    val activeAudioFormat by viewModel.activeAudioFormat.collectAsState()
    val currentTrack = remember(playbackState.currentTrackId, viewModel.getQueueTracks()) {
        viewModel.getQueueTracks().firstOrNull { it.id == playbackState.currentTrackId }
    }

    val navigateToPlayer: () -> Unit = {
        when (playerLayoutStyle) {
            "classic" -> isClassicPlayerExpanded = true
            "dual" -> {
                val target = if (viewModel.activeRealm.value == PlayerViewModel.PlayerRealm.OFFLINE) 1 else 2
                coroutineScope.launch { dualPagerState.animateScrollToPage(target) }
            }
            else -> coroutineScope.launch { pagerState.animateScrollToPage(1) }
        }
    }

    val isClassic = playerLayoutStyle == "classic"
    val isDual = playerLayoutStyle == "dual"
    val isReels = !isClassic && !isDual

    var isOnlineDetailActive by remember { mutableStateOf(false) }

    androidx.activity.compose.BackHandler(enabled = isClassicPlayerExpanded) {
        isClassicPlayerExpanded = false
    }

    androidx.activity.compose.BackHandler(enabled = selectedArtistPage != null) {
        viewModel.closeArtist()
    }

    androidx.activity.compose.BackHandler(enabled = selectedOnlinePlaylist != null) {
        viewModel.closeSelectedOnlinePlaylist()
    }

    androidx.activity.compose.BackHandler(enabled = showListeningHistory) {
        showListeningHistory = false
    }

    androidx.activity.compose.BackHandler(enabled = showSettingsScreen && !showListeningHistory) {
        showSettingsScreen = false
    }

    androidx.activity.compose.BackHandler(enabled = isSearchActive && !showListeningHistory) {
        isSearchActive = false
    }

    androidx.activity.compose.BackHandler(enabled = isClassic && classicNavTab != ClassicNavTab.LIBRARY && !isClassicPlayerExpanded && selectedPlaylist == null && selectedArtistPage == null && selectedOnlinePlaylist == null && !isSearchActive && !showSettingsScreen && !showListeningHistory && !isOnlineDetailActive) {
        classicNavTab = ClassicNavTab.LIBRARY
        coroutineScope.launch {
            classicPagerState.animateScrollToPage(
                page = ClassicNavTab.LIBRARY.ordinal,
                animationSpec = tween(280, easing = FastOutSlowInEasing)
            )
        }
    }

    androidx.activity.compose.BackHandler(enabled = isReels && pagerState.currentPage != 1 && selectedPlaylist == null && selectedArtistPage == null && selectedOnlinePlaylist == null && !isSearchActive && !showSettingsScreen && !showListeningHistory && !isOnlineDetailActive) {
        coroutineScope.launch { pagerState.animateScrollToPage(1) }
    }

    androidx.activity.compose.BackHandler(enabled = isDual && (dualPagerState.currentPage == 0 || dualPagerState.currentPage == 3) && selectedPlaylist == null && selectedArtistPage == null && selectedOnlinePlaylist == null && !isSearchActive && !showSettingsScreen && !showListeningHistory && !isOnlineDetailActive) {
        coroutineScope.launch {
            val target = if (dualPagerState.currentPage == 0) 1 else 2
            dualPagerState.animateScrollToPage(target)
        }
    }

    val isAtHomePlayer = when {
        isClassic -> !isClassicPlayerExpanded
        isDual -> dualPagerState.currentPage == 1 || dualPagerState.currentPage == 2
        else -> pagerState.currentPage == 1
    }

    androidx.activity.compose.BackHandler(enabled = isAtHomePlayer && !isClassicPlayerExpanded && selectedPlaylist == null && selectedArtistPage == null && selectedOnlinePlaylist == null && !isSearchActive && !showSettingsScreen && !showListeningHistory && !isOnlineDetailActive && hasUnbackedUpChanges && googleAccount != null) {
        viewModel.performDriveBackup(context)
        (context as? android.app.Activity)?.moveTaskToBack(true)
    }

    val isDarkMode by viewModel.isDarkMode.collectAsState()

    val sharedPreferences = remember(context) { context.getSharedPreferences("mueso_prefs", android.content.Context.MODE_PRIVATE) }
    var showOnboardingDialog by remember { mutableStateOf(!sharedPreferences.getBoolean("has_seen_google_onboarding", false)) }

    LaunchedEffect(showOnboardingDialog) {
        android.util.Log.d("MUESO_ONBOARDING", "MainScreen state: showOnboardingDialog=$showOnboardingDialog, has_seen_google_onboarding=${sharedPreferences.getBoolean("has_seen_google_onboarding", false)}")
    }

    val googleSignInLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        android.util.Log.d("MUESO_AUTH", "googleSignInLauncher activity result: resultCode=${result.resultCode}")
        val task = com.google.android.gms.auth.api.signin.GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account = task.getResult(com.google.android.gms.common.api.ApiException::class.java)
            val email = account?.email
            android.util.Log.d("MUESO_AUTH", "Google Sign-In success: $email")

            if (!email.isNullOrBlank()) {
                android.widget.Toast.makeText(context, "Verifying Google account $email...", android.widget.Toast.LENGTH_SHORT).show()
                viewModel.connectAndBackupGoogleAccount(context, email) { success, msg ->
                    android.util.Log.d("MUESO_AUTH", "connectAndBackupGoogleAccount result: success=$success, msg=$msg")
                    if (success) {
                        viewModel.setGoogleAccount(account)
                        sharedPreferences.edit().putBoolean("has_seen_google_onboarding", true).apply()
                        android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_LONG).show()
                    } else {
                        android.widget.Toast.makeText(context, "Backup failed: $msg", android.widget.Toast.LENGTH_LONG).show()
                    }
                }
            }
        } catch (e: com.google.android.gms.common.api.ApiException) {
            android.util.Log.w("MUESO_AUTH", "Google Sign-In failed: statusCode=${e.statusCode}", e)
            android.widget.Toast.makeText(context, "Sign-in cancelled", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.initGoogleDriveAccount(context)
    }

    Scaffold(
        containerColor = if (isDarkMode) BgDark else Color.White,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isOnlineActive = when (playerLayoutStyle) {
                "classic" -> classicNavTab == ClassicNavTab.EXPLORE
                "dual" -> dualPagerState.currentPage >= 2
                else -> pagerState.currentPage == 2
            }

            if (isClassic) {
                // ─── CLASSIC DUAL-MODE ARCHITECTURE ───
                Box(modifier = Modifier.fillMaxSize()) {
                    HorizontalPager(
                        state = classicPagerState,
                        modifier = Modifier.fillMaxSize(),
                        userScrollEnabled = false,
                        beyondViewportPageCount = 2
                    ) { page ->
                        when (page) {
                            0 -> {
                                OfflineLibraryScreen(
                                    viewModel = viewModel,
                                    onNavigateToPlayer = navigateToPlayer,
                                    onPlaylistClick = { selectedPlaylist = it }
                                )
                            }
                            1 -> {
                                OnlinePlaylistsScreen(
                                    viewModel = viewModel,
                                    onNavigateToPlayer = navigateToPlayer,
                                    onDetailVisibilityChanged = { isOnlineDetailActive = it },
                                    onOpenListeningHistory = { showListeningHistory = true }
                                )
                            }
                            2 -> {
                                SettingsScreen(
                                    viewModel = viewModel,
                                    onBackClick = {
                                        classicNavTab = ClassicNavTab.LIBRARY
                                        coroutineScope.launch {
                                            classicPagerState.animateScrollToPage(
                                                page = ClassicNavTab.LIBRARY.ordinal,
                                                animationSpec = tween(280, easing = FastOutSlowInEasing)
                                            )
                                        }
                                    },
                                    onOpenListeningHistory = { showListeningHistory = true }
                                )
                            }
                        }
                    }

                    // Floating MiniPlayer & Bottom Navigation Bar overlay (hidden when Spotify Import is open)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = !isSpotifyImportOpen,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth(),
                        enter = androidx.compose.animation.slideInVertically(
                            initialOffsetY = { it },
                            animationSpec = tween(220, easing = FastOutSlowInEasing)
                        ) + androidx.compose.animation.fadeIn(tween(180)),
                        exit = androidx.compose.animation.slideOutVertically(
                            targetOffsetY = { it },
                            animationSpec = tween(200, easing = FastOutSlowInEasing)
                        ) + androidx.compose.animation.fadeOut(tween(160))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // Floating MiniPlayer with enter/exit transition
                            androidx.compose.animation.AnimatedVisibility(
                                visible = currentTrack != null && !isClassicPlayerExpanded && selectedPlaylist == null && selectedArtistPage == null && selectedOnlinePlaylist == null && !isSearchActive,
                                enter = androidx.compose.animation.fadeIn(animationSpec = tween(180, delayMillis = 60)) +
                                        androidx.compose.animation.scaleIn(initialScale = 0.88f, transformOrigin = TransformOrigin(0.5f, 0.5f)),
                                exit = androidx.compose.animation.fadeOut(animationSpec = tween(150)) +
                                        androidx.compose.animation.scaleOut(targetScale = 0.88f, transformOrigin = TransformOrigin(0.5f, 0.5f))
                            ) {
                                DockedMiniPlayer(
                                    track = currentTrack,
                                    playbackState = playbackState,
                                    audioFormat = activeAudioFormat,
                                    isDarkMode = isDarkMode,
                                    onExpandClick = { isClassicPlayerExpanded = true },
                                    onPlayPauseClick = { viewModel.togglePlayPause() },
                                    onPreviousClick = { viewModel.playPreviousTrack() },
                                    onNextClick = { viewModel.playNextTrack() },
                                    modifier = Modifier.padding(bottom = 6.dp)
                                )
                            }

                            // Persistent Bottom Navigation Bar
                            ClassicBottomBar(
                                currentTab = classicNavTab,
                                isDarkMode = isDarkMode,
                                onTabSelected = { tab ->
                                    classicNavTab = tab
                                    coroutineScope.launch {
                                        classicPagerState.animateScrollToPage(
                                            page = tab.ordinal,
                                            animationSpec = tween(280, easing = FastOutSlowInEasing)
                                        )
                                    }
                                }
                            )
                        }
                    }
                }

                // Full-screen Classic Player Expansion (Animates directly into/from floating mini player)
                androidx.compose.animation.AnimatedVisibility(
                    visible = isClassicPlayerExpanded && currentTrack != null,
                    modifier = Modifier.fillMaxSize(),
                    enter = androidx.compose.animation.slideInVertically(
                        initialOffsetY = { (it * 0.80f).toInt() },
                        animationSpec = androidx.compose.animation.core.spring(
                            dampingRatio = 0.85f,
                            stiffness = 400f
                        )
                    ) + androidx.compose.animation.scaleIn(
                        initialScale = 0.40f,
                        transformOrigin = TransformOrigin(0.5f, 0.90f),
                        animationSpec = androidx.compose.animation.core.spring(
                            dampingRatio = 0.85f,
                            stiffness = 400f
                        )
                    ) + androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(200)),
                    exit = androidx.compose.animation.slideOutVertically(
                        targetOffsetY = { (it * 0.80f).toInt() },
                        animationSpec = androidx.compose.animation.core.tween(260, easing = FastOutSlowInEasing)
                    ) + androidx.compose.animation.scaleOut(
                        targetScale = 0.40f,
                        transformOrigin = TransformOrigin(0.5f, 0.90f),
                        animationSpec = androidx.compose.animation.core.tween(260, easing = FastOutSlowInEasing)
                    ) + androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(220))
                ) {
                    if (currentTrack != null) {
                        ClassicPlayerScreen(
                            track = currentTrack,
                            viewModel = viewModel,
                            onCollapseClick = { isClassicPlayerExpanded = false }
                        )
                    }
                }

            } else if (isDual) {
                // ─── DUAL REALM 4-PAGE ARCHITECTURE ───
                HorizontalPager(
                    state = dualPagerState,
                    modifier = Modifier.fillMaxSize(),
                    userScrollEnabled = !isSearchActive
                ) { page ->
                    when (page) {
                        0 -> OfflineLibraryScreen(
                            viewModel = viewModel,
                            onNavigateToPlayer = {
                                coroutineScope.launch { dualPagerState.animateScrollToPage(1) }
                            },
                            onPlaylistClick = { selectedPlaylist = it }
                        )
                        1 -> PlayerScreen(
                            viewModel = viewModel,
                            isOfflineRealm = true
                        )
                        2 -> PlayerScreen(
                            viewModel = viewModel,
                            isOfflineRealm = false
                        )
                        3 -> OnlinePlaylistsScreen(
                            viewModel = viewModel,
                            onNavigateToPlayer = {
                                coroutineScope.launch { dualPagerState.animateScrollToPage(2) }
                            },
                            onDetailVisibilityChanged = { isOnlineDetailActive = it },
                            onOpenListeningHistory = { showListeningHistory = true }
                        )
                    }
                }
            } else {
                // ─── REELS VERTICAL SWIPER & 3-PAGE PAGER ARCHITECTURE ───
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    userScrollEnabled = !isSearchActive
                ) { page ->
                    when (page) {
                        0 -> OfflineLibraryScreen(
                            viewModel = viewModel,
                            onNavigateToPlayer = navigateToPlayer,
                            onPlaylistClick = { selectedPlaylist = it }
                        )
                        1 -> PlayerScreen(viewModel = viewModel)
                        2 -> OnlinePlaylistsScreen(
                            viewModel = viewModel,
                            onNavigateToPlayer = navigateToPlayer,
                            onDetailVisibilityChanged = { isOnlineDetailActive = it },
                            onOpenListeningHistory = { showListeningHistory = true }
                        )
                    }
                }
            }

            val activeQueue by viewModel.activeQueue.collectAsState()
            val hasTrackPlaying = activeQueue.isNotEmpty() || currentTrack != null

            // Top Navigation Bar with integrated search (hidden when viewing a playlist detail on active page, settings, or full player)
            val shouldHideTopBar = if (isClassic) {
                (selectedPlaylist != null) || (selectedArtistPage != null) || (selectedOnlinePlaylist != null) || isOnlineDetailActive || (classicNavTab == ClassicNavTab.SETTINGS) || isClassicPlayerExpanded
            } else if (isDual) {
                (selectedPlaylist != null) || (selectedArtistPage != null) || (selectedOnlinePlaylist != null) || (dualPagerState.currentPage == 3 && isOnlineDetailActive)
            } else {
                (selectedPlaylist != null) || (selectedArtistPage != null) || (selectedOnlinePlaylist != null) || (pagerState.currentPage == 2 && isOnlineDetailActive)
            }

            val currentNavPage = when (playerLayoutStyle) {
                "classic" -> if (classicNavTab == ClassicNavTab.EXPLORE) 2 else 0
                "dual" -> dualPagerState.currentPage
                else -> pagerState.currentPage
            }

            // Full-screen scrim when search is active:
            // Tapping outside the floating search dropdown dismisses search UI without clearing the query
            if (isSearchActive) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            indication = null,
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                        ) {
                            isSearchActive = false
                        }
                )
            }

            if (!shouldHideTopBar) {
                TopNavigationBarWithSearch(
                    isOnlineActive = isOnlineActive,
                    isSearchActive = isSearchActive,
                    searchQuery = searchQuery,
                    isDarkMode = isDarkMode,
                    currentPage = currentNavPage,
                    isDualMode = isDual,
                    hasTrackPlaying = hasTrackPlaying,
                    onSearchClick = { isSearchActive = true },
                    onSearchClose = {
                        isSearchActive = false
                        viewModel.setSearchQuery("")
                    },
                    onQueryChange = { viewModel.setSearchQuery(it) },
                    onSettingsClick = {
                        if (isClassic) {
                            classicNavTab = ClassicNavTab.SETTINGS
                            coroutineScope.launch {
                                classicPagerState.animateScrollToPage(
                                    page = ClassicNavTab.SETTINGS.ordinal,
                                    animationSpec = tween(280, easing = FastOutSlowInEasing)
                                )
                            }
                        } else {
                            showSettingsScreen = true
                        }
                    },
                    googleAccount = googleAccount,
                    hasUnbackedUpChanges = hasUnbackedUpChanges,
                    isBackupInProgress = isBackupInProgress,
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }

            // Floating search results dropdown
            AnimatedVisibility(
                visible = isSearchActive && searchQuery.isNotEmpty(),
                enter = expandVertically(
                    animationSpec = tween(250),
                    expandFrom = Alignment.Top
                ) + fadeIn(tween(200)),
                exit = shrinkVertically(
                    animationSpec = tween(200),
                    shrinkTowards = Alignment.Top
                ) + fadeOut(tween(150)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 60.dp)
            ) {
                val results by viewModel.searchResults.collectAsState()
                val artistResults by viewModel.artistResults.collectAsState()
                val playlistResults by viewModel.playlistResults.collectAsState()
                val isSearchingOnline by viewModel.isSearchingOnline.collectAsState()
                val searchCategory by viewModel.searchCategory.collectAsState()

                val hasAnyResults = when (searchCategory.trim().lowercase()) {
                    "artists", "artist" -> artistResults.isNotEmpty()
                    "albums", "album", "playlists", "playlist" -> playlistResults.isNotEmpty()
                    else -> results.isNotEmpty() || artistResults.isNotEmpty() || playlistResults.isNotEmpty()
                }

                val isPureBlack = com.akshay.musicplayer.ui.theme.LocalIsPureBlack.current
                val accent = AccentOrange
                val searchOnAccent = if (accent.luminance() > 0.45f) Color(0xFF101216) else Color.White
                val searchContainerBg = if (!isDarkMode) {
                    Color(0xFFFAFAFD).copy(alpha = 0.98f)
                } else if (isPureBlack) {
                    Color(0xFF101012).copy(alpha = 0.98f)
                } else {
                    Color(0xFF1A1A22).copy(alpha = 0.98f)
                }
                val searchTileBg = if (!isDarkMode) {
                    Color(0xFFF0EFF5)
                } else if (isPureBlack) {
                    Color(0xFF18181D)
                } else {
                    Color.White.copy(alpha = 0.06f)
                }
                val searchSectionAccent = if (!isDarkMode && accent.luminance() > 0.6f) Color(0xFF16161C) else accent

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .heightIn(max = 460.dp)
                        .shadow(
                            elevation = 20.dp,
                            shape = RoundedCornerShape(26.dp),
                            ambientColor = Color.Black.copy(alpha = if (isDarkMode) 0.50f else 0.16f),
                            spotColor = Color.Black.copy(alpha = if (isDarkMode) 0.60f else 0.22f)
                        )
                        .clip(RoundedCornerShape(26.dp))
                        .background(searchContainerBg)
                        .clickable(
                            indication = null,
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                        ) { /* consume clicks inside search container */ }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    // Search Category Filter Chips ("All" stays first & default)
                    val searchCategories = listOf("All", "Songs", "Albums", "Playlists", "Artists")
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(searchCategories) { cat ->
                            val isSelected = cat.equals(searchCategory, ignoreCase = true)
                            val chipInteraction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                            val isChipPressed by chipInteraction.collectIsPressedAsState()
                            val chipCorner by androidx.compose.animation.core.animateDpAsState(
                                targetValue = if (isSelected) 24.dp else 14.dp,
                                animationSpec = com.akshay.musicplayer.ui.theme.ExpressiveMotion.spatialSpring(),
                                label = "searchChipCorner"
                            )
                            val chipBg by animateColorAsState(
                                targetValue = if (isSelected) accent
                                else if (isDarkMode) Color.White.copy(alpha = 0.08f)
                                else Color(0xFFECEBF2),
                                animationSpec = com.akshay.musicplayer.ui.theme.ExpressiveMotion.effectsSpring(),
                                label = "chipBg"
                            )
                            val chipTextColor by animateColorAsState(
                                targetValue = if (isSelected) searchOnAccent
                                else if (isDarkMode) Color.White.copy(alpha = 0.78f)
                                else Color(0xFF3A3A46),
                                animationSpec = com.akshay.musicplayer.ui.theme.ExpressiveMotion.effectsSpring(),
                                label = "chipTextColor"
                            )
                            Box(
                                modifier = Modifier
                                    .expressivePressScale(pressed = isChipPressed, pressedScale = 0.92f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clickable(
                                        interactionSource = chipInteraction,
                                        indication = null,
                                        onClick = { viewModel.setSearchCategory(cat) }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(chipCorner))
                                        .background(chipBg)
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = cat,
                                        color = chipTextColor,
                                        fontSize = 12.5.sp,
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        letterSpacing = (-0.1).sp
                                    )
                                }
                            }
                        }
                    }

                    if (isSearchingOnline && !hasAnyResults) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                color = accent,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                "Searching $searchCategory online...",
                                color = if (isDarkMode) Color.White.copy(alpha = 0.75f) else Color(0xFF454552),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    } else if (!hasAnyResults) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 26.dp, horizontal = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            com.akshay.musicplayer.ui.components.ExpressiveIconBadge(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                containerColor = accent.copy(alpha = if (isDarkMode) 0.16f else 0.12f),
                                contentColor = searchSectionAccent,
                                shape = com.akshay.musicplayer.ui.theme.ExpressiveCookie9Shape,
                                size = 48.dp,
                                iconSize = 22.dp
                            )
                            Text(
                                "No matching $searchCategory found",
                                color = if (isDarkMode) Color.White.copy(alpha = 0.68f) else Color(0xFF5D5D6B),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // 1. Songs / Tracks
                            if (!searchCategory.equals("Artists", ignoreCase = true) && !searchCategory.equals("Albums", ignoreCase = true) && !searchCategory.equals("Playlists", ignoreCase = true)) {
                                if (searchCategory.equals("All", ignoreCase = true) && results.isNotEmpty() && (artistResults.isNotEmpty() || playlistResults.isNotEmpty())) {
                                    item {
                                        Text(
                                            "Songs",
                                            color = searchSectionAccent,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = (-0.2).sp,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                items(results.size) { index ->
                                    val track = results[index]
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(searchTileBg)
                                            .clickable {
                                                viewModel.playTrack(track)
                                                isSearchActive = false
                                                viewModel.setSearchQuery("")
                                                navigateToPlayer()
                                            }
                                            .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        val thumbModel = track.artworkUrl ?: "content://media/external/audio/albumart/${track.albumId}"
                                        Box(
                                            modifier = Modifier
                                                .size(46.dp)
                                                .clip(com.akshay.musicplayer.ui.theme.ExpressiveSquircleShape)
                                                .background(if (isDarkMode) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            com.akshay.musicplayer.ui.components.SmartArtworkImage(
                                                artworkUrl = thumbModel,
                                                contentDescription = null,
                                                modifier = Modifier.fillMaxSize(),
                                                thumbnailQuality = "Low (Fast)"
                                            )
                                        }

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = track.title,
                                                color = if (isDarkMode) Color.White else Color(0xFF16161C),
                                                fontSize = 14.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = (-0.2).sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = track.artist,
                                                color = if (isDarkMode) Color.White.copy(alpha = 0.60f) else Color(0xFF5D5D6B),
                                                fontSize = 12.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        var showSearchMenu by remember { mutableStateOf(false) }
                                        val menuBg = if (isPureBlack) Color(0xFF151519) else if (isDarkMode) Color(0xFF22222C) else Color(0xFFFFFFFF)
                                        val itemTextColor = if (isDarkMode) Color.White else Color(0xFF16161C)
                                        val itemIconTint = searchSectionAccent

                                        Box {
                                            IconButton(
                                                onClick = { showSearchMenu = true },
                                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.MoreVert,
                                                    contentDescription = "Options",
                                                    tint = if (isDarkMode) Color.White.copy(alpha = 0.72f) else Color(0xFF454552),
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            DropdownMenu(
                                                expanded = showSearchMenu,
                                                onDismissRequest = { showSearchMenu = false },
                                                shape = RoundedCornerShape(24.dp),
                                                containerColor = menuBg,
                                                shadowElevation = 12.dp
                                            ) {
                                                DropdownMenuItem(
                                                    text = { Text("Play Next", color = itemTextColor, fontWeight = FontWeight.SemiBold) },
                                                    leadingIcon = {
                                                        Icon(
                                                            Icons.AutoMirrored.Filled.PlaylistPlay,
                                                            contentDescription = null,
                                                            tint = itemIconTint,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    },
                                                    modifier = Modifier.heightIn(min = 48.dp),
                                                    onClick = {
                                                        showSearchMenu = false
                                                        viewModel.playNext(track)
                                                        android.widget.Toast.makeText(context, "Playing next: \"${track.title}\"", android.widget.Toast.LENGTH_SHORT).show()
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Add to Queue", color = itemTextColor, fontWeight = FontWeight.SemiBold) },
                                                    leadingIcon = {
                                                        Icon(
                                                            Icons.AutoMirrored.Filled.QueueMusic,
                                                            contentDescription = null,
                                                            tint = itemIconTint,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    },
                                                    modifier = Modifier.heightIn(min = 48.dp),
                                                    onClick = {
                                                        showSearchMenu = false
                                                        viewModel.addToQueue(track)
                                                        android.widget.Toast.makeText(context, "Added to queue: \"${track.title}\"", android.widget.Toast.LENGTH_SHORT).show()
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Add to Playlist", color = itemTextColor, fontWeight = FontWeight.SemiBold) },
                                                    leadingIcon = {
                                                        Icon(
                                                            Icons.AutoMirrored.Filled.PlaylistAdd,
                                                            contentDescription = null,
                                                            tint = itemIconTint,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    },
                                                    modifier = Modifier.heightIn(min = 48.dp),
                                                    onClick = {
                                                        showSearchMenu = false
                                                        selectedTrackForPlaylist = track
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 2. Playlists / Albums items
                            if (searchCategory.equals("Albums", ignoreCase = true) || searchCategory.equals("Playlists", ignoreCase = true) || (searchCategory.equals("All", ignoreCase = true) && playlistResults.isNotEmpty())) {
                                if (searchCategory.equals("All", ignoreCase = true)) {
                                    item {
                                        Text(
                                            "Albums & Playlists",
                                            color = searchSectionAccent,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = (-0.2).sp,
                                            modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 2.dp)
                                        )
                                    }
                                }
                                items(playlistResults) { pl ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(searchTileBg)
                                            .clickable {
                                                viewModel.setSelectedOnlinePlaylist(
                                                    SelectedOnlinePlaylist(
                                                        id = pl.id,
                                                        title = pl.title,
                                                        subtitle = pl.subtitle,
                                                        artworkUrl = pl.artworkUrl
                                                    )
                                                )
                                                isSearchActive = false
                                                viewModel.setSearchQuery("")
                                            }
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(46.dp)
                                                .clip(com.akshay.musicplayer.ui.theme.ExpressiveSquircleShape)
                                                .background(if (isDarkMode) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (!pl.artworkUrl.isNullOrBlank()) {
                                                com.akshay.musicplayer.ui.components.SmartArtworkImage(
                                                    artworkUrl = pl.artworkUrl,
                                                    contentDescription = pl.title,
                                                    modifier = Modifier.fillMaxSize(),
                                                    thumbnailQuality = "Low (Fast)"
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                                                    contentDescription = null,
                                                    tint = searchSectionAccent,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = pl.title,
                                                color = if (isDarkMode) Color.White else Color(0xFF16161C),
                                                fontSize = 14.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = (-0.2).sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (pl.subtitle.isNotBlank()) {
                                                Text(
                                                    text = pl.subtitle,
                                                    color = if (isDarkMode) Color.White.copy(alpha = 0.60f) else Color(0xFF5D5D6B),
                                                    fontSize = 12.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 3. Artist items
                            if (searchCategory.equals("Artists", ignoreCase = true) || (searchCategory.equals("All", ignoreCase = true) && artistResults.isNotEmpty())) {
                                if (searchCategory.equals("All", ignoreCase = true)) {
                                    item {
                                        Text(
                                            "Artists",
                                            color = searchSectionAccent,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = (-0.2).sp,
                                            modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 6.dp, bottom = 2.dp)
                                        )
                                    }
                                }
                                items(artistResults) { artist ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(searchTileBg)
                                            .clickable {
                                                viewModel.openArtist(artist.id, artist.name, artist.thumbnailUrl)
                                                isSearchActive = false
                                                viewModel.setSearchQuery("")
                                            }
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(46.dp)
                                                .clip(com.akshay.musicplayer.ui.theme.ExpressiveCookie9Shape)
                                                .background(if (isDarkMode) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (!artist.thumbnailUrl.isNullOrBlank()) {
                                                com.akshay.musicplayer.ui.components.SmartArtworkImage(
                                                    artworkUrl = artist.thumbnailUrl,
                                                    contentDescription = artist.name,
                                                    modifier = Modifier.fillMaxSize(),
                                                    thumbnailQuality = "Low (Fast)"
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Default.MusicNote,
                                                    contentDescription = null,
                                                    tint = searchSectionAccent,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = artist.name,
                                                color = if (isDarkMode) Color.White else Color(0xFF16161C),
                                                fontSize = 14.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = (-0.2).sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val sub = if (artist.subscribers.isNotBlank()) "Artist • ${artist.subscribers}" else "Artist"
                                            Text(
                                                text = sub,
                                                color = if (isDarkMode) Color.White.copy(alpha = 0.60f) else Color(0xFF5D5D6B),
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
            }

            // Overlay Playlist Detail
            if (selectedPlaylist != null) {
                PlaylistDetailScreen(
                    playlist = selectedPlaylist!!,
                    viewModel = viewModel,
                    onBack = { selectedPlaylist = null },
                    onNavigateToPlayer = {
                        selectedPlaylist = null
                        navigateToPlayer()
                    }
                )
            }

            // Overlay Artist Detail Screen
            androidx.compose.animation.AnimatedVisibility(
                visible = selectedArtistPage != null,
                enter = androidx.compose.animation.slideInVertically(initialOffsetY = { it }) + androidx.compose.animation.fadeIn(tween(250)),
                exit = androidx.compose.animation.slideOutVertically(targetOffsetY = { it }) + androidx.compose.animation.fadeOut(tween(200)),
                modifier = Modifier.fillMaxSize()
            ) {
                ArtistDetailScreen(
                    artistPage = selectedArtistPage,
                    isLoading = isLoadingArtistPage,
                    isDarkMode = isDarkMode,
                    viewModel = viewModel,
                    onBackClick = { viewModel.closeArtist() },
                    onArtistClick = { artist ->
                        viewModel.openArtist(artist.id, artist.name, artist.thumbnailUrl)
                    },
                    onPlaylistClick = { pl ->
                        viewModel.setSelectedOnlinePlaylist(pl)
                    },
                    onNavigateToPlayer = {
                        viewModel.closeArtist()
                        navigateToPlayer()
                    }
                )
            }

            // Overlay Selected Online Playlist / Album Details
            androidx.compose.animation.AnimatedVisibility(
                visible = selectedOnlinePlaylist != null,
                enter = androidx.compose.animation.slideInVertically(initialOffsetY = { it }) + androidx.compose.animation.fadeIn(tween(250)),
                exit = androidx.compose.animation.slideOutVertically(targetOffsetY = { it }) + androidx.compose.animation.fadeOut(tween(200)),
                modifier = Modifier.fillMaxSize()
            ) {
                if (selectedOnlinePlaylist != null) {
                    val pl = selectedOnlinePlaylist!!
                    var playlistTracks by remember(pl.id) { mutableStateOf<List<com.akshay.musicplayer.domain.models.TrackEntity>>(emptyList()) }
                    var isLoadingTracks by remember(pl.id) { mutableStateOf(true) }

                    LaunchedEffect(pl.id) {
                        isLoadingTracks = true
                        val query = if (pl.id == "LM") "browse:LM" else "browse:${pl.id}"
                        val fetched = viewModel.getCuratedPlaylistTracks(query)
                        playlistTracks = fetched
                        val trueDesc = viewModel.fetchPlaylistDescription(pl.id) ?: viewModel.getPlaylistDescription(pl.id)
                        if (!trueDesc.isNullOrBlank() && trueDesc != pl.description) {
                            viewModel.setSelectedOnlinePlaylist(pl.copy(description = trueDesc))
                        }
                        isLoadingTracks = false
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
                        onBackClick = { viewModel.closeSelectedOnlinePlaylist() },
                        onPlayAllClick = {
                            if (playlistTracks.isNotEmpty()) {
                                viewModel.playOnlinePlaylist(playlistTracks, 0, pl)
                                viewModel.closeSelectedOnlinePlaylist()
                                navigateToPlayer()
                            }
                        },
                        onShuffleClick = {
                            if (playlistTracks.isNotEmpty()) {
                                viewModel.playOnlinePlaylist(playlistTracks.shuffled(), 0, pl)
                                viewModel.closeSelectedOnlinePlaylist()
                                navigateToPlayer()
                            }
                        },
                        onTrackClick = { idx ->
                            viewModel.playOnlinePlaylist(playlistTracks, idx, pl)
                            viewModel.closeSelectedOnlinePlaylist()
                            navigateToPlayer()
                        }
                    )
                }
            }

            // Add to Playlist Bottom Sheet (YouTube, Online, Local)
            if (selectedTrackForPlaylist != null) {
                com.akshay.musicplayer.ui.components.AddToPlaylistBottomSheet(
                    track = selectedTrackForPlaylist!!,
                    viewModel = viewModel,
                    isDarkMode = isDarkMode,
                    onDismiss = { selectedTrackForPlaylist = null }
                )
            }

        }



        // Dedicated Full-Page Settings Screen Overlay with smooth slide-up animation
        androidx.compose.animation.AnimatedVisibility(
            visible = showSettingsScreen,
            enter = androidx.compose.animation.slideInVertically(
                initialOffsetY = { it },
                animationSpec = spring(stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow)
            ) + androidx.compose.animation.fadeIn(tween(250)),
            exit = androidx.compose.animation.slideOutVertically(
                targetOffsetY = { it },
                animationSpec = spring(stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow)
            ) + androidx.compose.animation.fadeOut(tween(200)),
            modifier = Modifier.fillMaxSize()
        ) {
            SettingsScreen(
                viewModel = viewModel,
                onBackClick = { showSettingsScreen = false },
                onOpenListeningHistory = { showListeningHistory = true }
            )
        }

        // Dedicated Full-Page Listening History Overlay
        androidx.compose.animation.AnimatedVisibility(
            visible = showListeningHistory,
            enter = androidx.compose.animation.slideInVertically(
                initialOffsetY = { it },
                animationSpec = spring(stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow)
            ) + androidx.compose.animation.fadeIn(tween(250)),
            exit = androidx.compose.animation.slideOutVertically(
                targetOffsetY = { it },
                animationSpec = spring(stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow)
            ) + androidx.compose.animation.fadeOut(tween(200)),
            modifier = Modifier.fillMaxSize()
        ) {
            ListeningHistoryScreen(
                history = listeningHistory,
                isDarkMode = isDarkMode,
                isGuestPersonalizationEnabled = isGuestPersonalizationEnabled,
                onBack = { showListeningHistory = false },
                onPlayEntry = { entry ->
                    viewModel.playHistoryEntry(entry)
                    showListeningHistory = false
                    showSettingsScreen = false
                    navigateToPlayer()
                },
                onRemoveEntry = { id -> viewModel.removeListeningHistoryEntry(id) },
                onClearAll = { viewModel.clearListeningHistory() },
                onOpenPrivacySettings = {
                    showListeningHistory = false
                    if (isClassic) {
                        classicNavTab = ClassicNavTab.SETTINGS
                        coroutineScope.launch {
                            classicPagerState.animateScrollToPage(
                                page = ClassicNavTab.SETTINGS.ordinal,
                                animationSpec = tween(280, easing = FastOutSlowInEasing)
                            )
                        }
                    } else {
                        showSettingsScreen = true
                    }
                }
            )
        }


        // First-Launch Google Drive Backup Onboarding Dialog
        if (showOnboardingDialog) {
            com.akshay.musicplayer.ui.components.GoogleBackupOnboardingDialog(
                isDarkMode = isDarkMode,
                onSignInClick = {
                    showOnboardingDialog = false
                    val repo = com.akshay.musicplayer.data.backup.GoogleDriveBackupRepository(context)
                    googleSignInLauncher.launch(repo.getSignInIntent(context))
                },
                onSkipClick = {
                    showOnboardingDialog = false
                    sharedPreferences.edit().putBoolean("has_seen_google_onboarding", true).apply()
                }
            )
        }
    }
}

// ─── Top Navigation Bar ──────────────────────────────────────

@Composable
fun TopNavigationBarWithSearch(
    isOnlineActive: Boolean,
    isSearchActive: Boolean,
    searchQuery: String,
    isDarkMode: Boolean = true,
    currentPage: Int = 1,
    isDualMode: Boolean = false,
    hasTrackPlaying: Boolean = false,
    onSearchClick: () -> Unit,
    onSearchClose: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSettingsClick: () -> Unit = {},
    googleAccount: com.google.android.gms.auth.api.signin.GoogleSignInAccount? = null,
    hasUnbackedUpChanges: Boolean = false,
    isBackupInProgress: Boolean = false,
    modifier: Modifier = Modifier
) {
    val focusRequester = remember { FocusRequester() }
    val isPlayerPage = if (isDualMode) (currentPage == 1 || currentPage == 2) else (currentPage == 1)
    val isPlayerPageNoTrackLightMode = isPlayerPage && !isDarkMode && !hasTrackPlaying

    val syncPulseTransition = rememberInfiniteTransition(label = "syncPulse")
    val syncPulseAlpha by syncPulseTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "syncPulseAlpha"
    )

    val syncStatusColor = when {
        googleAccount == null -> Color.Transparent
        isBackupInProgress -> AccentOrange
        hasUnbackedUpChanges -> Color(0xFFFFB300)
        else -> Color(0xFF4CAF50)
    }

    val activeHaloColor = if (isBackupInProgress) syncStatusColor.copy(alpha = syncPulseAlpha) else syncStatusColor

    val textColor = when {
        isPlayerPageNoTrackLightMode -> Color(0xFF1D1D1F)
        isPlayerPage -> Color.White
        isDarkMode -> Color.White
        else -> Color(0xFF1D1D1F)
    }
    val textSub = when {
        isPlayerPageNoTrackLightMode -> Color.Black.copy(alpha = 0.5f)
        isPlayerPage -> Color.White.copy(alpha = 0.6f)
        isDarkMode -> Color.White.copy(alpha = 0.4f)
        else -> Color.Black.copy(alpha = 0.4f)
    }
    val searchBg = when {
        isPlayerPageNoTrackLightMode -> Color.Black.copy(alpha = 0.05f)
        isPlayerPage -> Color.White.copy(alpha = 0.2f)
        isDarkMode -> Color.White.copy(alpha = 0.1f)
        else -> Color.Black.copy(alpha = 0.05f)
    }

    LaunchedEffect(isSearchActive) {
        if (isSearchActive) {
            try { focusRequester.requestFocus() } catch (_: Exception) {}
        }
    }

    val topBarBg = if (isDarkMode) BgDark else Color.White

    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (isPlayerPage) Modifier
                else Modifier.background(
                    brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(
                            topBarBg,
                            topBarBg.copy(alpha = 0.8f),
                            Color.Transparent
                        )
                    )
                )
            )
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Use a Box with weight(1f) so the layout size stays fixed during animation
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterEnd
        ) {
            // Left: App Symbol & Mueso Name (hide when search is active)
            androidx.compose.animation.AnimatedVisibility(
                visible = !isSearchActive,
                enter = fadeIn(tween(200)),
                exit = fadeOut(tween(150)),
                modifier = Modifier.align(Alignment.CenterStart)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .then(
                                if (googleAccount != null) {
                                    Modifier.border(
                                        width = 2.dp,
                                        color = activeHaloColor,
                                        shape = CircleShape
                                    )
                                } else Modifier
                            )
                            .clip(CircleShape)
                            .clickable(
                                onClick = onSettingsClick,
                                onClickLabel = "Open Settings and Profile"
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (googleAccount?.photoUrl != null) {
                            coil.compose.AsyncImage(
                                model = googleAccount.photoUrl,
                                contentDescription = "Settings and Profile",
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Settings",
                                tint = if (isPlayerPageNoTrackLightMode) Color(0xFF1D1D1F) else AccentOrange,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Text(
                        text = "Mueso",
                        color = textColor,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 22.sp,
                        letterSpacing = (-0.5).sp
                    )
                }
            }

            // Right: Expressive Pill Search bar
            androidx.compose.animation.AnimatedVisibility(
                visible = isSearchActive,
                enter = expandHorizontally(
                    animationSpec = com.akshay.musicplayer.ui.theme.ExpressiveMotion.spatialSpring(),
                    expandFrom = Alignment.End
                ) + fadeIn(tween(200)),
                exit = shrinkHorizontally(
                    animationSpec = tween(220),
                    shrinkTowards = Alignment.End
                ) + fadeOut(tween(150)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(com.akshay.musicplayer.ui.theme.ExpressivePillShape)
                        .background(searchBg)
                        .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                Icon(
                    Icons.Default.Search,
                    contentDescription = null,
                    tint = textSub,
                    modifier = Modifier.size(20.dp)
                )
                BasicTextField(
                    value = searchQuery,
                    onValueChange = onQueryChange,
                    textStyle = TextStyle(
                        color = textColor,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    singleLine = true,
                    cursorBrush = SolidColor(AccentOrange),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester),
                    decorationBox = { innerTextField ->
                        Box {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    "Search songs, albums, artists...",
                                    color = textSub,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            innerTextField()
                        }
                    }
                )
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Clear",
                            tint = textSub,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        } // End AnimatedVisibility
        } // End Box

        // Action buttons: Search/Close toggle
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = {
                    if (isSearchActive) onSearchClose() else onSearchClick()
                },
                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Icon(
                    imageVector = if (isSearchActive) Icons.Default.Close else Icons.Default.Search,
                    contentDescription = if (isSearchActive) "Close search" else "Search songs",
                    tint = textColor
                )
            }
        }
    }
}

@Composable
fun PlaceholderScreen(title: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 32.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(title, color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f), style = MaterialTheme.typography.headlineMedium)
    }
}
