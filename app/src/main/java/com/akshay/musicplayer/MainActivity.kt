package com.akshay.musicplayer

import android.content.ContentResolver
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModelProvider
import com.akshay.musicplayer.data.repository.TrackRepositoryImpl
import com.akshay.musicplayer.data.sources.LocalMediaStoreDataSource
import com.akshay.musicplayer.domain.usecase.GetLocalTracksUseCase
import com.akshay.musicplayer.media.player.ExoPlayerController
import com.akshay.musicplayer.ui.screens.MainScreen
import com.akshay.musicplayer.ui.screens.SplashScreen
import com.akshay.musicplayer.ui.screens.WelcomeScreen
import com.akshay.musicplayer.ui.theme.ColorSourceMode
import com.akshay.musicplayer.ui.theme.MusicPlayerTheme
import com.akshay.musicplayer.ui.utils.PlaylistColorExtractor
import com.akshay.musicplayer.ui.viewmodel.PlayerViewModel
import com.akshay.musicplayer.util.PermissionHelper
import kotlinx.coroutines.Dispatchers

class MainActivity : ComponentActivity() {

    private lateinit var playerViewModel: PlayerViewModel
    private lateinit var mediaPlayerController: ExoPlayerController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)

        com.akshay.musicplayer.ui.utils.AppDiagnostics.init(applicationContext)
        com.akshay.musicplayer.ui.utils.AppDiagnostics.logI("MUESO_LIFE", "App launch")
        AppContainer.initialize(applicationContext)
        com.akshay.musicplayer.data.remote.stream.OnlineStreamExtractor.init(applicationContext)

        // Setup ViewModel
        setupViewModel()

        try {
            val serviceIntent = android.content.Intent(this, com.akshay.musicplayer.media.service.MusicPlayerService::class.java)
            startService(serviceIntent)
        } catch (e: Exception) {
            android.util.Log.w("MainActivity", "Failed to startService: ${e.message}")
        }

        handleNotificationIntent(intent)

        setContent {
            val isDarkMode by playerViewModel.isDarkMode.collectAsState()
            val themeMode by playerViewModel.themeMode.collectAsState()
            val usePureBlack by playerViewModel.usePureBlack.collectAsState()
            val accentColorId by playerViewModel.accentColorId.collectAsState()
            val paletteStyle by playerViewModel.paletteStyle.collectAsState()
            val colorSourceMode by playerViewModel.colorSourceMode.collectAsState()
            val fontScaleOption by playerViewModel.fontScaleOption.collectAsState()
            val appFontOption by playerViewModel.appFontOption.collectAsState()
            val reduceMotion by playerViewModel.reduceMotion.collectAsState()
            val cornerRadiusOption by playerViewModel.cornerRadiusOption.collectAsState()
            val lyricsFontSizeOption by playerViewModel.lyricsFontSizeOption.collectAsState()
            val playbackState by playerViewModel.playbackState.collectAsState()
            val activeQueue by playerViewModel.activeQueue.collectAsState()

            val showOnLockscreen by playerViewModel.showOnLockscreen.collectAsState()
            val highRefreshRate by playerViewModel.highRefreshRate.collectAsState()

            val systemInDark = androidx.compose.foundation.isSystemInDarkTheme()
            LaunchedEffect(systemInDark, themeMode) {
                playerViewModel.updateSystemTheme(systemInDark)
            }
            val isEffectiveDark = when (com.akshay.musicplayer.ui.theme.ThemeMode.fromId(themeMode)) {
                com.akshay.musicplayer.ui.theme.ThemeMode.SYSTEM -> systemInDark
                com.akshay.musicplayer.ui.theme.ThemeMode.DARK -> true
                com.akshay.musicplayer.ui.theme.ThemeMode.LIGHT -> false
            }

            val view = androidx.compose.ui.platform.LocalView.current
            if (!view.isInEditMode) {
                SideEffect {
                    val targetWindow = (view.context as? android.app.Activity)?.window ?: window
                    val insetsController = androidx.core.view.WindowCompat.getInsetsController(targetWindow, view)
                    insetsController.isAppearanceLightStatusBars = !isEffectiveDark
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        insetsController.isAppearanceLightNavigationBars = !isEffectiveDark
                    }
                }
            }

            val pendingDeleteIntent by playerViewModel.pendingDeleteIntent.collectAsState()
            val pendingWriteIntent by playerViewModel.pendingWriteIntent.collectAsState()

            val deleteLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                contract = androidx.activity.result.contract.ActivityResultContracts.StartIntentSenderForResult()
            ) { result ->
                if (result.resultCode == android.app.Activity.RESULT_OK) {
                    playerViewModel.onDeletePermissionResult(applicationContext, granted = true)
                    android.widget.Toast.makeText(applicationContext, "Song deleted from device", android.widget.Toast.LENGTH_SHORT).show()
                } else {
                    playerViewModel.onDeletePermissionResult(applicationContext, granted = false)
                }
            }

            val writeLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                contract = androidx.activity.result.contract.ActivityResultContracts.StartIntentSenderForResult()
            ) { result ->
                if (result.resultCode == android.app.Activity.RESULT_OK) {
                    android.widget.Toast.makeText(applicationContext, "Permission granted", android.widget.Toast.LENGTH_SHORT).show()
                }
                playerViewModel.clearPendingWriteIntent()
            }

            LaunchedEffect(pendingDeleteIntent) {
                pendingDeleteIntent?.let { sender ->
                    try {
                        deleteLauncher.launch(
                            androidx.activity.result.IntentSenderRequest.Builder(sender).build()
                        )
                    } catch (e: Exception) {
                        android.util.Log.e("MainActivity", "Failed to launch delete intent: ${e.message}", e)
                        playerViewModel.onDeletePermissionResult(applicationContext, granted = false)
                    }
                }
            }

            LaunchedEffect(pendingWriteIntent) {
                pendingWriteIntent?.let { sender ->
                    try {
                        writeLauncher.launch(
                            androidx.activity.result.IntentSenderRequest.Builder(sender).build()
                        )
                    } catch (e: Exception) {
                        android.util.Log.e("MainActivity", "Failed to launch write intent: ${e.message}", e)
                        playerViewModel.clearPendingWriteIntent()
                    }
                }
            }

            LaunchedEffect(showOnLockscreen) {
                updateLockScreenDisplay(showOnLockscreen)
            }
            LaunchedEffect(highRefreshRate) {
                updateRefreshRate(highRefreshRate)
            }

            val context = androidx.compose.ui.platform.LocalContext.current
            val currentTrack = remember(playbackState.currentTrackId, activeQueue) {
                playbackState.currentTrackId?.let { id -> activeQueue.firstOrNull { it.id == id } }
            }
            var dynamicSeedColor by remember { mutableStateOf<Color?>(null) }
            LaunchedEffect(currentTrack?.id, currentTrack?.artworkUrl, colorSourceMode) {
                val mode = ColorSourceMode.fromId(colorSourceMode)
                if (mode != ColorSourceMode.ALBUM_ART) {
                    dynamicSeedColor = null
                    return@LaunchedEffect
                }
                val track = currentTrack
                if (track == null) {
                    dynamicSeedColor = null
                    return@LaunchedEffect
                }
                val extracted = PlaylistColorExtractor.extractGradientColors(context, listOf(track))
                if (!extracted.isNullOrEmpty()) {
                    dynamicSeedColor = extracted.first()
                }
            }
            val muesoPrefs = remember(context) { getSharedPreferences("mueso_prefs", android.content.Context.MODE_PRIVATE) }
            var hasCompletedOnboarding by remember {
                mutableStateOf(
                    muesoPrefs.getBoolean("has_completed_welcome_onboarding", false)
                )
            }

            MusicPlayerTheme(
                themeMode = themeMode,
                usePureBlack = usePureBlack,
                accentColorId = accentColorId,
                fontScaleOption = fontScaleOption,
                cornerRadiusOption = cornerRadiusOption,
                lyricsFontSizeOption = lyricsFontSizeOption,
                paletteStyle = paletteStyle,
                colorSourceMode = colorSourceMode,
                dynamicSeedColor = dynamicSeedColor,
                appFontOption = appFontOption,
                reduceMotion = reduceMotion
            ) {
                var showSplash by remember { mutableStateOf(true) }

                if (showSplash) {
                    SplashScreen(
                        onAnimationFinished = {
                            showSplash = false
                            if (hasCompletedOnboarding) {
                                playerViewModel.restoreLastPlaybackStateOrOffline(context)
                            }
                        }
                    )
                } else {
                    AnimatedContent(
                        targetState = hasCompletedOnboarding,
                        transitionSpec = {
                            (fadeIn(animationSpec = tween(350, easing = FastOutSlowInEasing)) +
                             slideInHorizontally(
                                 initialOffsetX = { fullWidth -> fullWidth / 4 },
                                 animationSpec = tween(350, easing = FastOutSlowInEasing)
                             ))
                             .togetherWith(
                                 fadeOut(animationSpec = tween(250, easing = FastOutSlowInEasing)) +
                                 slideOutHorizontally(
                                     targetOffsetX = { fullWidth -> -fullWidth / 4 },
                                     animationSpec = tween(250, easing = FastOutSlowInEasing)
                                 )
                             )
                        },
                        label = "WelcomeToMainTransition"
                    ) { onboarded ->
                        if (!onboarded) {
                            WelcomeScreen(
                                viewModel = playerViewModel,
                                isDarkMode = isEffectiveDark,
                                onContinue = {
                                    muesoPrefs.edit()
                                        .putBoolean("has_completed_welcome_onboarding", true)
                                        .putBoolean("has_prompted_battery_optimization", true)
                                        .putBoolean("has_seen_google_onboarding", true)
                                        .apply()
                                    hasCompletedOnboarding = true
                                    playerViewModel.restoreLastPlaybackStateOrOffline(context)
                                }
                            )
                        } else {
                            MainScreen(viewModel = playerViewModel)
                        }
                    }
                }
            }
        }
    }

    private fun setupViewModel() {
        val appContext = applicationContext
        val contentResolver: ContentResolver = appContext.contentResolver
        val mediaStoreDataSource = LocalMediaStoreDataSource(contentResolver, Dispatchers.IO)
        val trackRepository = TrackRepositoryImpl(mediaStoreDataSource)
        val getLocalTracksUseCase = GetLocalTracksUseCase(trackRepository)
        val db = com.akshay.musicplayer.data.db.AppDatabase.getDatabase(appContext)
        val playlistDao = db.playlistDao()
        val onlinePlaylistDao = db.onlinePlaylistDao()
        val listeningHistoryDao = db.listeningHistoryDao()
        val prefs = appContext.getSharedPreferences("mueso_prefs", android.content.Context.MODE_PRIVATE)

        playerViewModel = ViewModelProvider(
            this,
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                    val controller = ExoPlayerController.getInstance(appContext)
                    return PlayerViewModel(
                        getLocalTracksUseCase,
                        controller,
                        playlistDao,
                        onlinePlaylistDao,
                        prefs,
                        listeningHistoryDao = listeningHistoryDao
                    ) as T
                }
            }
        ).get(PlayerViewModel::class.java)

        mediaPlayerController = playerViewModel.mediaPlayerController as ExoPlayerController
    }

    override fun onResume() {
        super.onResume()
        if (::playerViewModel.isInitialized) {
            playerViewModel.checkAndResumePendingInstall(this)
        }
    }

    private fun setupLockScreenDisplay() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
    }

    private fun updateLockScreenDisplay(enabled: Boolean) {
        if (isFinishing || isDestroyed) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                setShowWhenLocked(enabled)
                setTurnScreenOn(enabled)
            } else {
                @Suppress("DEPRECATION")
                if (enabled) {
                    window.addFlags(
                        android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                    )
                } else {
                    window.clearFlags(
                        android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                        android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                    )
                }
            }
        } catch (e: Exception) {
            android.util.Log.w("MainActivity", "Failed to update lockscreen display: ${e.message}")
        }
    }

    private fun updateRefreshRate(enabled: Boolean) {
        if (isFinishing || isDestroyed) return
        try {
            val displayManager = getSystemService(android.content.Context.DISPLAY_SERVICE) as? android.hardware.display.DisplayManager
            val currentDisplay = try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) display else displayManager?.getDisplay(android.view.Display.DEFAULT_DISPLAY)
            } catch (e: Exception) {
                displayManager?.getDisplay(android.view.Display.DEFAULT_DISPLAY)
            }
            val maxMode = currentDisplay?.supportedModes?.maxByOrNull { it.refreshRate }
            val params = window.attributes
            params.preferredDisplayModeId = if (enabled && maxMode != null) maxMode.modeId else 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                params.preferredRefreshRate = if (enabled) 120f else 0f
            }
            window.attributes = params
        } catch (e: Exception) {
            android.util.Log.w("MainActivity", "Failed to update refresh rate: ${e.message}")
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: android.content.Intent?) {
        if (intent == null) return
        when (intent.action) {
            com.akshay.musicplayer.media.notification.NotificationHelper.ACTION_OPEN_OFFLINE_LIBRARY -> {
                playerViewModel.setOfflineLibraryTab(1)
            }
            com.akshay.musicplayer.media.notification.NotificationHelper.ACTION_PLAY_DOWNLOADED -> {
                val filePath = intent.getStringExtra(com.akshay.musicplayer.media.notification.NotificationHelper.EXTRA_FILE_PATH)
                if (!filePath.isNullOrBlank()) {
                    playerViewModel.playLocalTrackByPath(filePath)
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        playerViewModel.saveCurrentPlaybackPosition()
    }

    override fun onStop() {
        super.onStop()
        playerViewModel.saveCurrentPlaybackPosition()
    }

    override fun onDestroy() {
        playerViewModel.saveCurrentPlaybackPosition()
        super.onDestroy()
        if (isFinishing) {
            val isPlaying = mediaPlayerController.playbackState().value.isPlaying ||
                    com.akshay.musicplayer.media.service.MediaSessionBridge.isOnlinePlaying ||
                    com.akshay.musicplayer.media.service.MediaSessionBridge.isServiceRunning
            if (!isPlaying) {
                mediaPlayerController.release()
            }
        }
    }
}
