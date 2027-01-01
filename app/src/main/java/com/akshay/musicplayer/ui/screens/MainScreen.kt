@file:Suppress("DEPRECATION")
package com.akshay.musicplayer.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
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
import com.akshay.musicplayer.ui.components.ExpressiveLoadingIndicator
import com.akshay.musicplayer.ui.components.ExpressiveSegmentedGroup
import com.akshay.musicplayer.ui.components.ExpressiveSegmentedItem
import com.akshay.musicplayer.ui.components.ExpressiveSnackbarHost
import com.akshay.musicplayer.ui.components.LocalAppSnackbar
import com.akshay.musicplayer.ui.components.LocalBottomOverlayPadding
import com.akshay.musicplayer.ui.components.rememberAppSnackbarController
import com.akshay.musicplayer.ui.screens.ClassicPlayerScreen
import com.akshay.musicplayer.ui.theme.ExpressiveCookie9Shape
import com.akshay.musicplayer.ui.theme.ExpressivePillShape
import com.akshay.musicplayer.ui.theme.ExpressiveSquircleShape
import com.akshay.musicplayer.ui.theme.ActiveAppFontFamily
import com.akshay.musicplayer.ui.theme.expressivePressScale
import com.akshay.musicplayer.ui.viewmodel.PlayerViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class, ExperimentalSharedTransitionApi::class)
@Composable
fun MainScreen(viewModel: PlayerViewModel) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val appSnackbar = rememberAppSnackbarController()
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
    var returnToSearchAfterOverlay by remember { mutableStateOf(false) }
    var suppressSearchAutoFocus by remember { mutableStateOf(false) }
    val searchQuery by viewModel.searchQuery.collectAsState()

    val selectedArtistPage by viewModel.selectedArtistPage.collectAsState()
    val isLoadingArtistPage by viewModel.isLoadingArtistPage.collectAsState()
    val selectedOnlinePlaylist by viewModel.selectedOnlinePlaylist.collectAsState()

    val hasSearchDetailOverlay = selectedPlaylist != null || selectedArtistPage != null || selectedOnlinePlaylist != null
    var wasSearchDetailOverlayOpen by remember { mutableStateOf(false) }
    LaunchedEffect(hasSearchDetailOverlay) {
        if (wasSearchDetailOverlayOpen && !hasSearchDetailOverlay && returnToSearchAfterOverlay) {
            returnToSearchAfterOverlay = false
            suppressSearchAutoFocus = true
            isSearchActive = true
        }
        wasSearchDetailOverlayOpen = hasSearchDetailOverlay
    }

    val consumeSearchReturnOnPlay: () -> Unit = {
        if (returnToSearchAfterOverlay) {
            returnToSearchAfterOverlay = false
            suppressSearchAutoFocus = false
            viewModel.setSearchQuery("")
        }
    }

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

    val activeQueue by viewModel.activeQueue.collectAsState()
    val currentTrackId by remember(viewModel) {
        viewModel.playbackState.map { it.currentTrackId }.distinctUntilChanged()
    }.collectAsState(initial = viewModel.playbackState.value.currentTrackId)
    val activeAudioFormat by viewModel.activeAudioFormat.collectAsState()
    val currentTrack = remember(currentTrackId, activeQueue) {
        activeQueue.firstOrNull { it.id == currentTrackId }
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

    androidx.activity.compose.BackHandler(
        enabled = isSearchActive &&
            !showListeningHistory &&
            !showSettingsScreen &&
            !isClassicPlayerExpanded &&
            selectedPlaylist == null &&
            selectedArtistPage == null &&
            selectedOnlinePlaylist == null
    ) {
        suppressSearchAutoFocus = false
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
                appSnackbar.show("Verifying Google account $email...")
                viewModel.connectAndBackupGoogleAccount(context, email) { success, msg ->
                    android.util.Log.d("MUESO_AUTH", "connectAndBackupGoogleAccount result: success=$success, msg=$msg")
                    if (success) {
                        viewModel.setGoogleAccount(account)
                        sharedPreferences.edit().putBoolean("has_seen_google_onboarding", true).apply()
                        appSnackbar.show(msg, duration = SnackbarDuration.Long)
                    } else {
                        appSnackbar.show("Backup failed: $msg", duration = SnackbarDuration.Long)
                    }
                }
            }
        } catch (e: com.google.android.gms.common.api.ApiException) {
            android.util.Log.w("MUESO_AUTH", "Google Sign-In failed: statusCode=${e.statusCode}", e)
            appSnackbar.show("Sign-in cancelled")
        }
    }

    LaunchedEffect(Unit) {
        viewModel.initGoogleDriveAccount(context)
    }

    val isClassicMiniPlayerVisible = isClassic &&
        !isSpotifyImportOpen &&
        currentTrack != null &&
        !isClassicPlayerExpanded &&
        selectedPlaylist == null &&
        selectedArtistPage == null &&
        selectedOnlinePlaylist == null &&
        !isSearchActive &&
        !showSettingsScreen &&
        !showListeningHistory

    val isClassicBottomBarVisible = isClassic &&
        !isSpotifyImportOpen &&
        !isClassicPlayerExpanded &&
        !showSettingsScreen &&
        !showListeningHistory

    val snackbarBottomOffset by animateDpAsState(
        targetValue = when {
            isClassicMiniPlayerVisible -> 158.dp
            isClassicBottomBarVisible -> 84.dp
            else -> 12.dp
        },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "snackbarBottomOffset"
    )

    val bottomOverlayPadding by animateDpAsState(
        targetValue = if (isClassic) {
            84.dp + (if (currentTrack != null) 92.dp else 0.dp) + 16.dp
        } else {
            24.dp
        },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "bottomOverlayPadding"
    )

    CompositionLocalProvider(
        LocalAppSnackbar provides appSnackbar,
        LocalBottomOverlayPadding provides bottomOverlayPadding
    ) {
    SharedTransitionLayout {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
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
                                val miniPlaybackState by viewModel.playbackState.collectAsState()
                                DockedMiniPlayer(
                                    track = currentTrack,
                                    playbackState = miniPlaybackState,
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

            val isSearchOverlayVisible = isSearchActive &&
                !hasSearchDetailOverlay &&
                !showSettingsScreen &&
                !showListeningHistory &&
                !isClassicPlayerExpanded

            // Full-screen scrim when search is active:
            // Tapping outside the floating search dropdown dismisses search UI without clearing the query
            if (isSearchOverlayVisible) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            indication = null,
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                        ) {
                            suppressSearchAutoFocus = false
                            isSearchActive = false
                        }
                )
            }

            var topBarHeightPx by remember { mutableIntStateOf(0) }
            val density = LocalDensity.current

            if (!shouldHideTopBar) {
                TopNavigationBarWithSearch(
                    isOnlineActive = isOnlineActive,
                    isSearchActive = isSearchActive,
                    searchQuery = searchQuery,
                    isDarkMode = isDarkMode,
                    currentPage = currentNavPage,
                    isDualMode = isDual,
                    hasTrackPlaying = hasTrackPlaying,
                    autoFocus = !suppressSearchAutoFocus,
                    onSearchClick = {
                        suppressSearchAutoFocus = false
                        isSearchActive = true
                    },
                    onSearchClose = {
                        returnToSearchAfterOverlay = false
                        suppressSearchAutoFocus = false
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
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .onSizeChanged { topBarHeightPx = it.height }
                )
            }

            // Floating search results dropdown anchored strictly below the top search bar
            val dropdownTopPadding = if (!shouldHideTopBar && topBarHeightPx > 0) {
                with(density) { topBarHeightPx.toDp() }
            } else {
                WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 76.dp
            }
            AnimatedVisibility(
                visible = isSearchOverlayVisible && searchQuery.isNotEmpty(),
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
                    .padding(top = dropdownTopPadding)
            ) {
                val results by viewModel.searchResults.collectAsState()
                val artistResults by viewModel.artistResults.collectAsState()
                val playlistResults by viewModel.playlistResults.collectAsState()
                val isSearchingOnline by viewModel.isSearchingOnline.collectAsState()
                val searchCategory by viewModel.searchCategory.collectAsState()

                val colorScheme = MaterialTheme.colorScheme
                val hasAnyResults = when (searchCategory.trim().lowercase()) {
                    "artists", "artist" -> artistResults.isNotEmpty()
                    "albums", "album", "playlists", "playlist" -> playlistResults.isNotEmpty()
                    else -> results.isNotEmpty() || artistResults.isNotEmpty() || playlistResults.isNotEmpty()
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .heightIn(max = 460.dp)
                        .clickable(
                            indication = null,
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                        ) { /* consume clicks inside search container */ },
                    shape = RoundedCornerShape(28.dp),
                    color = colorScheme.surfaceContainerHigh,
                    contentColor = colorScheme.onSurface,
                    tonalElevation = 0.dp,
                    shadowElevation = 12.dp
                ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    // Search Category Filter Tabs ("All" stays first & default) - all 5 fit cleanly without horizontal scrolling
                    val searchCategories = listOf(
                        "All" to 0.70f,
                        "Songs" to 0.95f,
                        "Albums" to 1.05f,
                        "Playlists" to 1.25f,
                        "Artists" to 1.05f
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        searchCategories.forEachIndexed { index, (cat, weight) ->
                            val isSelected = cat.equals(searchCategory, ignoreCase = true)
                            val shapes = when (index) {
                                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                searchCategories.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                            }
                            ToggleButton(
                                checked = isSelected,
                                onCheckedChange = { viewModel.setSearchCategory(cat) },
                                modifier = Modifier
                                    .weight(weight)
                                    .heightIn(min = 44.dp),
                                shapes = shapes,
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                                colors = ToggleButtonDefaults.colors(
                                    containerColor = colorScheme.surfaceContainerHighest,
                                    contentColor = colorScheme.onSurfaceVariant,
                                    checkedContainerColor = colorScheme.primaryContainer,
                                    checkedContentColor = colorScheme.onPrimaryContainer
                                )
                            ) {
                                Text(
                                    text = cat,
                                    fontFamily = ActiveAppFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    letterSpacing = (-0.2).sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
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
                            ExpressiveLoadingIndicator(
                                color = colorScheme.primary,
                                size = 34.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                "Searching $searchCategory online...",
                                color = colorScheme.onSurfaceVariant,
                                fontFamily = ActiveAppFontFamily,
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
                                containerColor = colorScheme.primaryContainer,
                                contentColor = colorScheme.onPrimaryContainer,
                                shape = ExpressiveCookie9Shape,
                                size = 48.dp,
                                iconSize = 22.dp
                            )
                            Text(
                                "No matching $searchCategory found",
                                color = colorScheme.onSurfaceVariant,
                                fontFamily = ActiveAppFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else {
                        val showSongs = !searchCategory.equals("Artists", ignoreCase = true) &&
                            !searchCategory.equals("Albums", ignoreCase = true) &&
                            !searchCategory.equals("Playlists", ignoreCase = true)
                        val showPlaylists = searchCategory.equals("Albums", ignoreCase = true) ||
                            searchCategory.equals("Playlists", ignoreCase = true) ||
                            (searchCategory.equals("All", ignoreCase = true) && playlistResults.isNotEmpty())
                        val showArtists = searchCategory.equals("Artists", ignoreCase = true) ||
                            (searchCategory.equals("All", ignoreCase = true) && artistResults.isNotEmpty())

                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // 1. Songs / Tracks
                            if (showSongs && results.isNotEmpty()) {
                                item(key = "section_songs") {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        if (searchCategory.equals("All", ignoreCase = true) && results.isNotEmpty() && (artistResults.isNotEmpty() || playlistResults.isNotEmpty())) {
                                            Text(
                                                "Songs",
                                                color = colorScheme.primary,
                                                fontFamily = ActiveAppFontFamily,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = (-0.2).sp,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                            )
                                        }
                                        ExpressiveSegmentedGroup {
                                            results.forEachIndexed { index, track ->
                                                ExpressiveSegmentedItem(
                                                    index = index,
                                                    count = results.size,
                                                    containerColor = colorScheme.surfaceContainer,
                                                    onClick = {
                                                        viewModel.playTrack(track)
                                                        returnToSearchAfterOverlay = false
                                                        suppressSearchAutoFocus = false
                                                        isSearchActive = false
                                                        viewModel.setSearchQuery("")
                                                        navigateToPlayer()
                                                    }
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                    ) {
                                                        val thumbModel = track.artworkUrl ?: "content://media/external/audio/albumart/${track.albumId}"
                                                        Box(
                                                            modifier = Modifier
                                                                .size(46.dp)
                                                                .clip(ExpressiveSquircleShape)
                                                                .background(colorScheme.surfaceContainerHighest),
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
                                                                color = colorScheme.onSurface,
                                                                fontFamily = ActiveAppFontFamily,
                                                                fontSize = 14.5.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                letterSpacing = (-0.2).sp,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            Text(
                                                                text = track.artist,
                                                                color = colorScheme.onSurfaceVariant,
                                                                fontFamily = ActiveAppFontFamily,
                                                                fontSize = 12.sp,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }

                                                        var showSearchMenu by remember { mutableStateOf(false) }

                                                        Box {
                                                            IconButton(
                                                                onClick = { showSearchMenu = true },
                                                                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Default.MoreVert,
                                                                    contentDescription = "Options",
                                                                    tint = colorScheme.onSurfaceVariant,
                                                                    modifier = Modifier.size(20.dp)
                                                                )
                                                            }
                                                            DropdownMenu(
                                                                expanded = showSearchMenu,
                                                                onDismissRequest = { showSearchMenu = false },
                                                                shape = RoundedCornerShape(24.dp),
                                                                containerColor = colorScheme.surfaceContainerHighest,
                                                                shadowElevation = 12.dp
                                                            ) {
                                                                DropdownMenuItem(
                                                                    text = { Text("Play Next", color = colorScheme.onSurface, fontFamily = ActiveAppFontFamily, fontWeight = FontWeight.SemiBold) },
                                                                    leadingIcon = {
                                                                        Icon(
                                                                            Icons.AutoMirrored.Filled.PlaylistPlay,
                                                                            contentDescription = null,
                                                                            tint = colorScheme.primary,
                                                                            modifier = Modifier.size(20.dp)
                                                                        )
                                                                    },
                                                                    modifier = Modifier.heightIn(min = 48.dp),
                                                                    onClick = {
                                                                        showSearchMenu = false
                                                                        viewModel.playNext(track)
                                                                        appSnackbar.show("Playing next: \"${track.title}\"")
                                                                    }
                                                                )
                                                                DropdownMenuItem(
                                                                    text = { Text("Add to Queue", color = colorScheme.onSurface, fontFamily = ActiveAppFontFamily, fontWeight = FontWeight.SemiBold) },
                                                                    leadingIcon = {
                                                                        Icon(
                                                                            Icons.AutoMirrored.Filled.QueueMusic,
                                                                            contentDescription = null,
                                                                            tint = colorScheme.primary,
                                                                            modifier = Modifier.size(20.dp)
                                                                        )
                                                                    },
                                                                    modifier = Modifier.heightIn(min = 48.dp),
                                                                    onClick = {
                                                                        showSearchMenu = false
                                                                        viewModel.addToQueue(track)
                                                                        appSnackbar.show("Added to queue: \"${track.title}\"")
                                                                    }
                                                                )
                                                                DropdownMenuItem(
                                                                    text = { Text("Add to Playlist", color = colorScheme.onSurface, fontFamily = ActiveAppFontFamily, fontWeight = FontWeight.SemiBold) },
                                                                    leadingIcon = {
                                                                        Icon(
                                                                            Icons.AutoMirrored.Filled.PlaylistAdd,
                                                                            contentDescription = null,
                                                                            tint = colorScheme.primary,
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
                                        }
                                    }
                                }
                            }

                            // 2. Playlists / Albums items
                            if (showPlaylists && playlistResults.isNotEmpty()) {
                                item(key = "section_playlists") {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        if (searchCategory.equals("All", ignoreCase = true)) {
                                            Text(
                                                "Albums & Playlists",
                                                color = colorScheme.primary,
                                                fontFamily = ActiveAppFontFamily,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = (-0.2).sp,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                            )
                                        }
                                        ExpressiveSegmentedGroup {
                                            playlistResults.forEachIndexed { index, pl ->
                                                ExpressiveSegmentedItem(
                                                    index = index,
                                                    count = playlistResults.size,
                                                    containerColor = colorScheme.surfaceContainer,
                                                    onClick = {
                                                        returnToSearchAfterOverlay = true
                                                        isSearchActive = false
                                                        viewModel.setSelectedOnlinePlaylist(
                                                            SelectedOnlinePlaylist(
                                                                id = pl.id,
                                                                title = pl.title,
                                                                subtitle = pl.subtitle,
                                                                artworkUrl = pl.artworkUrl
                                                            )
                                                        )
                                                    }
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(46.dp)
                                                                .clip(ExpressiveSquircleShape)
                                                                .background(colorScheme.surfaceContainerHighest),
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
                                                                    tint = colorScheme.primary,
                                                                    modifier = Modifier.size(22.dp)
                                                                )
                                                            }
                                                        }

                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = pl.title,
                                                                color = colorScheme.onSurface,
                                                                fontFamily = ActiveAppFontFamily,
                                                                fontSize = 14.5.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                letterSpacing = (-0.2).sp,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            if (pl.subtitle.isNotBlank()) {
                                                                Text(
                                                                    text = pl.subtitle,
                                                                    color = colorScheme.onSurfaceVariant,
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
                                }
                            }

                            // 3. Artist items
                            if (showArtists && artistResults.isNotEmpty()) {
                                item(key = "section_artists") {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        if (searchCategory.equals("All", ignoreCase = true)) {
                                            Text(
                                                "Artists",
                                                color = colorScheme.primary,
                                                fontFamily = ActiveAppFontFamily,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = (-0.2).sp,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                                            )
                                        }
                                        ExpressiveSegmentedGroup {
                                            artistResults.forEachIndexed { index, artist ->
                                                ExpressiveSegmentedItem(
                                                    index = index,
                                                    count = artistResults.size,
                                                    containerColor = colorScheme.surfaceContainer,
                                                    onClick = {
                                                        returnToSearchAfterOverlay = true
                                                        isSearchActive = false
                                                        viewModel.openArtist(artist.id, artist.name, artist.thumbnailUrl)
                                                    }
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(46.dp)
                                                                .clip(ExpressiveCookie9Shape)
                                                                .background(colorScheme.surfaceContainerHighest),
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
                                                                    tint = colorScheme.primary,
                                                                    modifier = Modifier.size(20.dp)
                                                                )
                                                            }
                                                        }

                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = artist.name,
                                                                color = colorScheme.onSurface,
                                                                fontFamily = ActiveAppFontFamily,
                                                                fontSize = 14.5.sp,
                                                                fontWeight = FontWeight.ExtraBold,
                                                                letterSpacing = (-0.2).sp,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            val sub = if (artist.subscribers.isNotBlank()) "Artist • ${artist.subscribers}" else "Artist"
                                                            Text(
                                                                text = sub,
                                                                color = colorScheme.onSurfaceVariant,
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
                        consumeSearchReturnOnPlay()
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
                                consumeSearchReturnOnPlay()
                                viewModel.playOnlinePlaylist(playlistTracks, 0, pl)
                                viewModel.closeSelectedOnlinePlaylist()
                                navigateToPlayer()
                            }
                        },
                        onShuffleClick = {
                            if (playlistTracks.isNotEmpty()) {
                                consumeSearchReturnOnPlay()
                                viewModel.playOnlinePlaylist(playlistTracks.shuffled(), 0, pl)
                                viewModel.closeSelectedOnlinePlaylist()
                                navigateToPlayer()
                            }
                        },
                        onTrackClick = { idx ->
                            consumeSearchReturnOnPlay()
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

        // App-wide expressive pill snackbar positioned above floating bottom bar & mini-player
        Box(modifier = Modifier.fillMaxSize()) {
            ExpressiveSnackbarHost(
                hostState = appSnackbar.hostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = snackbarBottomOffset.coerceAtLeast(0.dp))
            )
        }
    }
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
    autoFocus: Boolean = true,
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

    val colorScheme = MaterialTheme.colorScheme
    val syncStatusColor = when {
        googleAccount == null -> Color.Transparent
        isBackupInProgress -> colorScheme.primary
        hasUnbackedUpChanges -> Color(0xFFFFB300)
        else -> Color(0xFF4CAF50)
    }

    val activeHaloColor = if (isBackupInProgress) syncStatusColor.copy(alpha = syncPulseAlpha) else syncStatusColor

    val textColor = when {
        isPlayerPageNoTrackLightMode -> colorScheme.onBackground
        isPlayerPage -> Color.White
        else -> colorScheme.onBackground
    }
    val textSub = when {
        isPlayerPageNoTrackLightMode -> colorScheme.onSurfaceVariant
        isPlayerPage -> Color.White.copy(alpha = 0.72f)
        else -> colorScheme.onSurfaceVariant
    }
    val searchBg = when {
        isPlayerPageNoTrackLightMode -> colorScheme.surfaceContainerHigh
        isPlayerPage -> Color.White.copy(alpha = 0.2f)
        else -> colorScheme.surfaceContainerHigh
    }

    LaunchedEffect(isSearchActive) {
        if (isSearchActive && autoFocus) {
            try { focusRequester.requestFocus() } catch (_: Exception) {}
        }
    }

    val topBarBg = colorScheme.background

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
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(CircleShape)
                            .clickable(
                                onClick = onSettingsClick,
                                onClickLabel = "Open Settings and Profile"
                            ),
                        contentAlignment = Alignment.Center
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
                                .clip(CircleShape),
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
                                tint = if (isPlayerPageNoTrackLightMode) colorScheme.onBackground else colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        }
                    }
                    Text(
                        text = "Mueso",
                        color = textColor,
                        fontFamily = ActiveAppFontFamily,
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
                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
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
                        .clip(ExpressivePillShape)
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
                        fontFamily = ActiveAppFontFamily,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    singleLine = true,
                    cursorBrush = SolidColor(colorScheme.primary),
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
