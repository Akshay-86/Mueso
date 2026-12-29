@file:Suppress("DEPRECATION")
package com.akshay.musicplayer.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.akshay.musicplayer.BuildConfig
import com.akshay.musicplayer.data.backup.GoogleDriveBackupRepository
import com.akshay.musicplayer.domain.models.SupportedLanguages
import com.akshay.musicplayer.ui.components.EqualizerBottomSheet
import com.akshay.musicplayer.ui.components.ExpressiveIconBadge
import com.akshay.musicplayer.ui.components.ExpressiveLoadingIndicator
import com.akshay.musicplayer.ui.components.ExpressiveSegmentedGroup
import com.akshay.musicplayer.ui.components.ExpressiveSegmentedItem
import com.akshay.musicplayer.ui.components.LanguageBadge
import com.akshay.musicplayer.ui.components.LanguageSelectorBottomSheet
import com.akshay.musicplayer.ui.components.LocalAppSnackbar
import com.akshay.musicplayer.ui.components.LocalBottomOverlayPadding
import com.akshay.musicplayer.ui.components.expressiveSegmentedShape
import com.akshay.musicplayer.ui.theme.AppFontOption
import com.akshay.musicplayer.ui.theme.ColorSourceMode
import com.akshay.musicplayer.ui.theme.ExpressiveClover4Shape
import com.akshay.musicplayer.ui.theme.ExpressiveCookie12Shape
import com.akshay.musicplayer.ui.theme.ExpressiveCookie9Shape
import com.akshay.musicplayer.ui.theme.ExpressiveMotion
import com.akshay.musicplayer.ui.theme.ExpressivePaletteStyle
import com.akshay.musicplayer.ui.theme.ExpressivePillShape
import com.akshay.musicplayer.ui.theme.ExpressiveSoftBurstShape
import com.akshay.musicplayer.ui.theme.ExpressiveSquircleShape
import com.akshay.musicplayer.ui.theme.LocalDynamicSeedColor
import com.akshay.musicplayer.ui.theme.LocalIsPureBlack
import com.akshay.musicplayer.ui.theme.ActiveAppFontFamily
import com.akshay.musicplayer.ui.theme.ActiveAppItalicFontFamily
import com.akshay.musicplayer.ui.theme.ThemeMode
import com.akshay.musicplayer.ui.theme.ThemePresets
import com.akshay.musicplayer.ui.theme.expressivePressScale
import com.akshay.musicplayer.ui.theme.tabularTextStyle
import com.akshay.musicplayer.ui.viewmodel.PlayerViewModel
import com.akshay.musicplayer.util.BatteryOptimizationHelper
import com.akshay.musicplayer.util.PermissionHelper
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.common.api.ApiException
import com.materialkolor.rememberDynamicColorScheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

private data class SettingInfoData(
    val title: String,
    val whatItDoes: String,
    val whenToUse: String
)

private enum class SettingsCategory(
    val title: String,
    val subtitleHint: String
) {
    APPEARANCE("Appearance & Color Engine", "Theme, live color theme, seed & text scale"),
    PLAYER_LAYOUT("Player & Layout", "Swipe vs Classic player, separate queues & lyrics UI"),
    AUDIO_PLAYBACK("Audio & Playback", "Quality, EQ, crossfade, effects & auto-skip"),
    DISCOVERY_PRIVACY("Discovery & Privacy", "Languages, on-device taste learning & history"),
    DOWNLOADS_STORAGE("Downloads & Storage", "Audio quality, folder, lyrics & library rescan"),
    LIBRARY_SYNC("Import & Backup", "Import Spotify playlists, Google Drive cloud backup & JSON export"),
    PERMISSIONS_UPDATES("Permissions, Updates & About", "System access, app updates & About Mueso")
}

private fun semanticSuccessColor(isDarkMode: Boolean): Color =
    if (isDarkMode) Color(0xFF4ADE80) else Color(0xFF15803D)

private fun readableOnColor(background: Color): Color =
    if (background.luminance() > 0.56f) Color(0xFF141218) else Color.White

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: PlayerViewModel,
    onBackClick: () -> Unit,
    onOpenListeningHistory: () -> Unit = {}
) {
    val context = LocalContext.current
    val snackbar = LocalAppSnackbar.current
    val colorScheme = MaterialTheme.colorScheme
    val isPureBlack = LocalIsPureBlack.current

    fun notify(message: String, long: Boolean = false) {
        if (snackbar != null) {
            snackbar.show(
                message = message,
                duration = if (long) androidx.compose.material3.SnackbarDuration.Long else androidx.compose.material3.SnackbarDuration.Short
            )
        } else {
            Toast.makeText(context, message, if (long) Toast.LENGTH_LONG else Toast.LENGTH_SHORT).show()
        }
    }

    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val usePureBlack by viewModel.usePureBlack.collectAsState()
    val accentColorId by viewModel.accentColorId.collectAsState()
    val paletteStyle by viewModel.paletteStyle.collectAsState()
    val colorSourceMode by viewModel.colorSourceMode.collectAsState()
    val appFontOption by viewModel.appFontOption.collectAsState()
    val reduceMotion by viewModel.reduceMotion.collectAsState()
    val fontScaleOption by viewModel.fontScaleOption.collectAsState()
    val lyricsFontSizeOption by viewModel.lyricsFontSizeOption.collectAsState()

    val googleAccount by viewModel.googleAccount.collectAsState()
    val googleAccountEmail by viewModel.googleAccountEmail.collectAsState()
    val hasUnbackedUpChanges by viewModel.hasUnbackedUpChanges.collectAsState()
    val lastBackupTimestamp by viewModel.lastBackupTimestamp.collectAsState()
    val lastBackupSizeBytes by viewModel.lastBackupSizeBytes.collectAsState()
    val isBackupInProgress by viewModel.isBackupInProgress.collectAsState()
    val isRestoreInProgress by viewModel.isRestoreInProgress.collectAsState()

    val showOnLockscreen by viewModel.showOnLockscreen.collectAsState()
    val highRefreshRate by viewModel.highRefreshRate.collectAsState()
    val audioQuality by viewModel.audioQuality.collectAsState()
    val downloadQuality by viewModel.downloadQuality.collectAsState()
    val downloadFolder by viewModel.downloadFolder.collectAsState()
    val embedLyricsInDownload by viewModel.embedLyricsInDownload.collectAsState()
    val enableLyrics by viewModel.enableLyrics.collectAsState()
    val preferredLanguage by viewModel.preferredLanguage.collectAsState()
    val preferredLanguages by viewModel.preferredLanguages.collectAsState()

    val playButtonPosition by viewModel.playButtonPosition.collectAsState()
    var showPreBuildOption by remember { mutableStateOf(false) }
    val enableSponsorBlock by viewModel.enableSponsorBlock.collectAsState()
    val skipSponsor by viewModel.skipSponsor.collectAsState()
    val skipSelfPromo by viewModel.skipSelfPromo.collectAsState()
    val skipInteraction by viewModel.skipInteraction.collectAsState()
    val skipIntroOutro by viewModel.skipIntroOutro.collectAsState()
    val skipNonMusicOffTopic by viewModel.skipNonMusicOffTopic.collectAsState()

    // Audiophile & Appearance States
    val isStudioMasterClarityEnabled by viewModel.isStudioMasterClarityEnabled.collectAsState()
    val isBitPerfectEnabled by viewModel.isBitPerfectEnabled.collectAsState()
    val crossfadeEnabled by viewModel.crossfadeEnabled.collectAsState()
    val crossfadeSeconds by viewModel.crossfadeSeconds.collectAsState()
    val playerLayoutStyle by viewModel.playerLayoutStyle.collectAsState()
    val isGuestPersonalizationEnabled by viewModel.isGuestPersonalizationEnabled.collectAsState()

    var showSpotifyImport by remember { mutableStateOf(false) }
    var showAboutPage by remember { mutableStateOf(false) }
    var showEqualizerSheet by remember { mutableStateOf(false) }
    var showRestoreConfirmDialog by remember { mutableStateOf(false) }
    var showClearBackupConfirmDialog by remember { mutableStateOf(false) }
    var showLanguageSheet by remember { mutableStateOf(false) }
    var showResetGuestDialog by remember { mutableStateOf(false) }
    var activeCategory by remember { mutableStateOf<SettingsCategory?>(null) }
    var activeSettingInfo by remember { mutableStateOf<SettingInfoData?>(null) }

    var isAudioGranted by remember { mutableStateOf(PermissionHelper.isAudioPermissionGranted(context)) }
    var isNotificationGranted by remember { mutableStateOf(PermissionHelper.isNotificationPermissionGranted(context)) }
    var isBatteryIgnored by remember { mutableStateOf(PermissionHelper.isBatteryOptimizationIgnored(context)) }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        isAudioGranted = granted
        if (granted) {
            viewModel.forceRefreshAll(context)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        isNotificationGranted = granted
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isAudioGranted = PermissionHelper.isAudioPermissionGranted(context)
                isNotificationGranted = PermissionHelper.isNotificationPermissionGranted(context)
                isBatteryIgnored = PermissionHelper.isBatteryOptimizationIgnored(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Google Sign-In launcher
    val googleSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account = task.getResult(ApiException::class.java)
            val email = account?.email
            if (!email.isNullOrBlank()) {
                notify("Verifying Google account $email...")
                viewModel.connectAndBackupGoogleAccount(context, email) { success, msg ->
                    if (success) {
                        viewModel.setGoogleAccount(account)
                        notify(msg, long = true)
                    } else {
                        notify("Backup failed: $msg", long = true)
                    }
                }
            }
        } catch (_: ApiException) {
            notify("Sign-in cancelled")
        }
    }

    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.initGoogleDriveAccount(context)
    }

    val listState = rememberLazyListState()

    val appVersionName = remember(context) {
        try {
            val name = BuildConfig.VERSION_NAME
            if (name.startsWith("v", ignoreCase = true)) name else "v$name"
        } catch (_: Exception) {
            "v1.1.0"
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.resetUpdateState()
            viewModel.setSpotifyImportOpen(false)
        }
    }

    // Handle sub-screen back navigation
    BackHandler(enabled = showSpotifyImport) {
        showSpotifyImport = false
        viewModel.setSpotifyImportOpen(false)
    }
    BackHandler(enabled = activeCategory != null && !showSpotifyImport && !showAboutPage) {
        activeCategory = null
    }
    BackHandler(enabled = showAboutPage) {
        showAboutPage = false
    }

    if (showRestoreConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreConfirmDialog = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ExpressiveIconBadge(
                        imageVector = Icons.Default.CloudDownload,
                        contentDescription = null,
                        containerColor = colorScheme.primaryContainer,
                        contentColor = colorScheme.onPrimaryContainer,
                        shape = ExpressiveCookie9Shape,
                        size = 40.dp,
                        iconSize = 20.dp
                    )
                    Text(
                        text = "Restore Playlists from Cloud?",
                        color = colorScheme.onSurface,
                        fontFamily = ActiveAppFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 19.sp,
                        letterSpacing = (-0.4).sp
                    )
                }
            },
            text = {
                Text(
                    text = "Restoring from Google Drive will merge cloud playlists with your local library. Any conflicting playlists will be updated to match the cloud version. Continue?",
                    color = colorScheme.onSurfaceVariant,
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRestoreConfirmDialog = false
                        viewModel.performDriveRestore(context) { _, msg -> notify(msg) }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.primary,
                        contentColor = colorScheme.onPrimary
                    ),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                    shape = ExpressivePillShape,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Restore Now", fontFamily = ActiveAppFontFamily, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showRestoreConfirmDialog = false },
                    shape = ExpressivePillShape,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel", color = colorScheme.onSurfaceVariant, fontFamily = ActiveAppFontFamily, fontWeight = FontWeight.SemiBold)
                }
            },
            containerColor = colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(28.dp)
        )
    }

    activeSettingInfo?.let { info ->
        AlertDialog(
            onDismissRequest = { activeSettingInfo = null },
            containerColor = colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(28.dp),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ExpressiveIconBadge(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        containerColor = colorScheme.primaryContainer,
                        contentColor = colorScheme.onPrimaryContainer,
                        shape = ExpressiveCookie9Shape,
                        size = 40.dp,
                        iconSize = 20.dp
                    )
                    Text(
                        text = info.title,
                        color = colorScheme.onSurface,
                        fontFamily = ActiveAppFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        letterSpacing = (-0.3).sp
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = info.whatItDoes,
                        color = colorScheme.onSurface,
                        fontFamily = ActiveAppFontFamily,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp
                    )
                    Text(
                        text = info.whenToUse,
                        color = colorScheme.onSurfaceVariant,
                        fontFamily = ActiveAppFontFamily,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { activeSettingInfo = null },
                    shape = ExpressivePillShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.primary,
                        contentColor = colorScheme.onPrimary
                    ),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Got it", fontFamily = ActiveAppFontFamily, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showClearBackupConfirmDialog) {
        ConfirmClearBackupDialog(
            isDarkMode = isDarkMode,
            onConfirm = {
                showClearBackupConfirmDialog = false
                viewModel.deleteBackup(context) { _, msg -> notify(msg) }
            },
            onDismiss = { showClearBackupConfirmDialog = false }
        )
    }

    if (showLanguageSheet) {
        LanguageSelectorBottomSheet(
            selectedLanguage = preferredLanguage,
            isDarkMode = isDarkMode,
            onLanguageSelected = { newLang ->
                viewModel.setPreferredLanguage(newLang)
            },
            onDismiss = { showLanguageSheet = false },
            selectedLanguages = preferredLanguages,
            onApplyLanguages = { langs ->
                viewModel.setPreferredLanguages(langs)
                showLanguageSheet = false
            }
        )
    }

    if (showResetGuestDialog) {
        AlertDialog(
            onDismissRequest = { showResetGuestDialog = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ExpressiveIconBadge(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        containerColor = colorScheme.errorContainer,
                        contentColor = colorScheme.onErrorContainer,
                        shape = ExpressiveClover4Shape,
                        size = 40.dp,
                        iconSize = 20.dp
                    )
                    Text(
                        text = "Reset Guest Taste Profile?",
                        color = colorScheme.onSurface,
                        fontFamily = ActiveAppFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 19.sp,
                        letterSpacing = (-0.4).sp
                    )
                }
            },
            text = {
                Text(
                    text = "This will wipe your anonymous guest token and clear recommendation history. Recommendations without sign-in will adapt anew. Continue?",
                    color = colorScheme.onSurfaceVariant,
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetGuestDialog = false
                        viewModel.resetGuestPersonalization()
                        notify("Guest taste profile reset")
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.error,
                        contentColor = colorScheme.onError
                    ),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                    shape = ExpressivePillShape,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Reset Profile", fontFamily = ActiveAppFontFamily, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showResetGuestDialog = false },
                    shape = ExpressivePillShape,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel", color = colorScheme.onSurfaceVariant, fontFamily = ActiveAppFontFamily, fontWeight = FontWeight.SemiBold)
                }
            },
            containerColor = colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(28.dp)
        )
    }

    activeSettingInfo?.let { info ->
        AlertDialog(
            onDismissRequest = { activeSettingInfo = null },
            containerColor = colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(28.dp),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ExpressiveIconBadge(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        containerColor = colorScheme.primaryContainer,
                        contentColor = colorScheme.onPrimaryContainer,
                        shape = ExpressiveCookie9Shape,
                        size = 40.dp,
                        iconSize = 20.dp
                    )
                    Text(
                        text = info.title,
                        color = colorScheme.onSurface,
                        fontFamily = ActiveAppFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        letterSpacing = (-0.3).sp
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = info.whatItDoes,
                        color = colorScheme.onSurface,
                        fontFamily = ActiveAppFontFamily,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp
                    )
                    Text(
                        text = info.whenToUse,
                        color = colorScheme.onSurfaceVariant,
                        fontFamily = ActiveAppFontFamily,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { activeSettingInfo = null },
                    shape = ExpressivePillShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.primary,
                        contentColor = colorScheme.onPrimary
                    ),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Got it", fontFamily = ActiveAppFontFamily, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Dynamic seed color preview for Color Engine swatch strip
    val dynamicAlbumSeed = LocalDynamicSeedColor.current
    val presetSeed = ThemePresets.getPalette(accentColorId).primary
    val effectiveSourceMode = ColorSourceMode.fromId(colorSourceMode)
    val effectiveSeedColor = when (effectiveSourceMode) {
        ColorSourceMode.ALBUM_ART -> dynamicAlbumSeed ?: presetSeed
        ColorSourceMode.DYNAMIC_WALLPAPER -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (isDarkMode) dynamicDarkColorScheme(context).primary else dynamicLightColorScheme(context).primary
            } else {
                presetSeed
            }
        }
        ColorSourceMode.PRESET -> presetSeed
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        AnimatedContent(
                            targetState = activeCategory,
                            transitionSpec = {
                                fadeIn(ExpressiveMotion.effectsSpring()) togetherWith fadeOut(ExpressiveMotion.effectsSpring())
                            },
                            label = "settings_topbar_title"
                        ) { category ->
                            if (category == null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Settings",
                                        color = colorScheme.onSurface,
                                        fontFamily = ActiveAppFontFamily,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 25.sp,
                                        letterSpacing = (-0.6).sp
                                    )
                                    Text(
                                        text = "expressive",
                                        color = colorScheme.primary,
                                        fontFamily = ActiveAppItalicFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                            } else {
                                Text(
                                    text = category.title,
                                    color = colorScheme.onSurface,
                                    fontFamily = ActiveAppFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 20.sp,
                                    letterSpacing = (-0.4).sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        ExpressiveIconBadge(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (activeCategory != null) "Back to Settings" else "Back",
                            containerColor = colorScheme.surfaceContainerHigh,
                            contentColor = colorScheme.onSurface,
                            shape = ExpressiveSquircleShape,
                            size = 48.dp,
                            iconSize = 20.dp,
                            modifier = Modifier.padding(start = 6.dp),
                            onClick = {
                                if (activeCategory != null) {
                                    activeCategory = null
                                } else {
                                    onBackClick()
                                }
                            }
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = colorScheme.surface)
                )
            },
            containerColor = colorScheme.surface
        ) { innerPadding ->
            val bottomOverlayPadding = LocalBottomOverlayPadding.current +
                WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

            // Live dynamic summaries for Settings Hub cards
            val appearanceSummary = remember(themeMode, isDarkMode, usePureBlack, paletteStyle, colorSourceMode) {
                val themeLabel = when {
                    themeMode.equals("system", ignoreCase = true) -> if (isDarkMode) "System (Dark)" else "System (Light)"
                    themeMode.equals("light", ignoreCase = true) -> "Light"
                    usePureBlack -> "AMOLED"
                    else -> "Dark"
                }
                val styleLabel = ExpressivePaletteStyle.fromId(paletteStyle).label
                val sourceLabel = when (ColorSourceMode.fromId(colorSourceMode)) {
                    ColorSourceMode.ALBUM_ART -> "Album Art"
                    ColorSourceMode.DYNAMIC_WALLPAPER -> "Wallpaper"
                    ColorSourceMode.PRESET -> "Preset"
                }
                "$themeLabel • $styleLabel • $sourceLabel"
            }
            val layoutSummary = remember(playerLayoutStyle) {
                when (playerLayoutStyle) {
                    "classic" -> "Classic Player • Docked"
                    "dual" -> "Swipe Player • Separate Queues"
                    else -> "Swipe Player"
                }
            }
            val audioSummary = remember(audioQuality, crossfadeEnabled, crossfadeSeconds, enableSponsorBlock) {
                val qShort = audioQuality.substringBefore(" (")
                val cf = if (crossfadeEnabled) "${crossfadeSeconds}s crossfade" else "Gapless"
                val sb = if (enableSponsorBlock) "Auto-skip on" else "Auto-skip off"
                "$qShort • $cf • $sb"
            }
            val discoverySummary = remember(preferredLanguages, isGuestPersonalizationEnabled) {
                val specs = preferredLanguages.filter { !it.equals("Auto", ignoreCase = true) }
                val langText = when {
                    specs.isEmpty() -> "Auto"
                    specs.size == 1 -> specs.first()
                    else -> "${specs.size} languages"
                }
                val guestText = if (isGuestPersonalizationEnabled) "Personalization on" else "Personalization off"
                "$langText • $guestText"
            }
            val downloadsSummary = remember(downloadQuality, embedLyricsInDownload) {
                val qShort = downloadQuality.substringBefore(" (")
                if (embedLyricsInDownload) "$qShort • Embed lyrics" else qShort
            }
            val syncSummary = remember(googleAccountEmail, googleAccount, hasUnbackedUpChanges) {
                val email = googleAccountEmail ?: googleAccount?.email
                when {
                    !email.isNullOrBlank() && hasUnbackedUpChanges -> "Drive pending sync"
                    !email.isNullOrBlank() -> "Drive connected"
                    else -> "Spotify • Local JSON • Drive"
                }
            }
            val permissionsUpdatesSummary = remember(isAudioGranted, isNotificationGranted, isBatteryIgnored, appVersionName) {
                val grantedCount = listOf(isAudioGranted, isNotificationGranted, isBatteryIgnored).count { it }
                "$grantedCount/3 permissions • $appVersionName"
            }

            AnimatedContent(
                targetState = activeCategory,
                transitionSpec = {
                    val enteringSubPage = targetState != null
                    val spatial = ExpressiveMotion.spatialSpring<androidx.compose.ui.unit.IntOffset>()
                    val effects = ExpressiveMotion.effectsSpring<Float>()
                    if (enteringSubPage) {
                        (slideInHorizontally(animationSpec = spatial) { it / 3 } + fadeIn(effects))
                            .togetherWith(slideOutHorizontally(animationSpec = spatial) { -it / 5 } + fadeOut(effects))
                    } else {
                        (slideInHorizontally(animationSpec = spatial) { -it / 3 } + fadeIn(effects))
                            .togetherWith(slideOutHorizontally(animationSpec = spatial) { it / 5 } + fadeOut(effects))
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                label = "settings_subpage_transition"
            ) { category ->
                if (category == null) {
                    // ─── TOP-LEVEL SETTINGS CATEGORY HUB ───
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        contentPadding = PaddingValues(top = 6.dp, bottom = bottomOverlayPadding)
                    ) {
                        item {
                            SettingsSectionHeader("Personalize & Playback")
                            ExpressiveSegmentedGroup {
                                ExpressiveSegmentedItem(
                                    index = 0,
                                    count = 3,
                                    onClick = { activeCategory = SettingsCategory.APPEARANCE }
                                ) {
                                    SettingsHubRow(
                                        title = SettingsCategory.APPEARANCE.title,
                                        summary = appearanceSummary,
                                        icon = Icons.Default.Palette,
                                        badgeShape = ExpressiveSoftBurstShape
                                    )
                                }
                                ExpressiveSegmentedItem(
                                    index = 1,
                                    count = 3,
                                    onClick = { activeCategory = SettingsCategory.PLAYER_LAYOUT }
                                ) {
                                    SettingsHubRow(
                                        title = SettingsCategory.PLAYER_LAYOUT.title,
                                        summary = layoutSummary,
                                        icon = Icons.Default.ViewCarousel,
                                        badgeShape = ExpressiveCookie9Shape
                                    )
                                }
                                ExpressiveSegmentedItem(
                                    index = 2,
                                    count = 3,
                                    onClick = { activeCategory = SettingsCategory.AUDIO_PLAYBACK }
                                ) {
                                    SettingsHubRow(
                                        title = SettingsCategory.AUDIO_PLAYBACK.title,
                                        summary = audioSummary,
                                        icon = Icons.Default.GraphicEq,
                                        badgeShape = ExpressiveClover4Shape
                                    )
                                }
                            }
                        }

                        item {
                            SettingsSectionHeader("Library, Sync & System")
                            ExpressiveSegmentedGroup {
                                ExpressiveSegmentedItem(
                                    index = 0,
                                    count = 4,
                                    onClick = { activeCategory = SettingsCategory.DISCOVERY_PRIVACY }
                                ) {
                                    SettingsHubRow(
                                        title = SettingsCategory.DISCOVERY_PRIVACY.title,
                                        summary = discoverySummary,
                                        icon = Icons.Default.AutoAwesome,
                                        badgeShape = ExpressiveCookie12Shape
                                    )
                                }
                                ExpressiveSegmentedItem(
                                    index = 1,
                                    count = 4,
                                    onClick = { activeCategory = SettingsCategory.DOWNLOADS_STORAGE }
                                ) {
                                    SettingsHubRow(
                                        title = SettingsCategory.DOWNLOADS_STORAGE.title,
                                        summary = downloadsSummary,
                                        icon = Icons.Default.Folder,
                                        badgeShape = ExpressiveSquircleShape
                                    )
                                }
                                ExpressiveSegmentedItem(
                                    index = 2,
                                    count = 4,
                                    onClick = { activeCategory = SettingsCategory.LIBRARY_SYNC }
                                ) {
                                    SettingsHubRow(
                                        title = SettingsCategory.LIBRARY_SYNC.title,
                                        summary = syncSummary,
                                        icon = Icons.Default.CloudUpload,
                                        badgeShape = ExpressiveCookie9Shape
                                    )
                                }
                                ExpressiveSegmentedItem(
                                    index = 3,
                                    count = 4,
                                    onClick = { activeCategory = SettingsCategory.PERMISSIONS_UPDATES }
                                ) {
                                    SettingsHubRow(
                                        title = SettingsCategory.PERMISSIONS_UPDATES.title,
                                        summary = permissionsUpdatesSummary,
                                        icon = Icons.Default.Info,
                                        badgeShape = ExpressiveSoftBurstShape
                                    )
                                }
                            }
                        }

                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Mueso Player $appVersionName • Open Source MIT",
                                    color = colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                    fontFamily = ActiveAppFontFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    style = tabularTextStyle(MaterialTheme.typography.labelSmall)
                                )
                            }
                        }
                    }
                } else {
                    // ─── INNER CATEGORY SUB-PAGE ───
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        contentPadding = PaddingValues(top = 6.dp, bottom = bottomOverlayPadding)
                    ) {
                        when (category) {
                            SettingsCategory.APPEARANCE -> {
                                // ═══════════════════════════════════════════════════════════
                                // 1. APPEARANCE & COLOR ENGINE (TOP — EVERYDAY)
                                // ═══════════════════════════════════════════════════════════
                                item {
                                    SettingsSectionHeader("Appearance & Color Engine")
                                    val count = 6
                                    val activeFontOption = AppFontOption.entries.firstOrNull {
                                        it.id.equals(appFontOption, ignoreCase = true)
                                    } ?: AppFontOption.ROBOTO_FLEX
                                    ExpressiveSegmentedGroup {
                                        ExpressiveSegmentedItem(index = 0, count = count) {
                                            Column(modifier = Modifier.fillMaxWidth()) {
                                                ThemeModeSelectorItem(
                                                    currentMode = themeMode,
                                                    isDarkMode = isDarkMode,
                                                    onModeSelect = { viewModel.setThemeMode(it) }
                                                )
                                                AnimatedVisibility(
                                                    visible = isDarkMode,
                                                    enter = fadeIn(ExpressiveMotion.effectsSpring()) + expandVertically(ExpressiveMotion.spatialSpring()),
                                                    exit = fadeOut(ExpressiveMotion.effectsSpring()) + shrinkVertically(ExpressiveMotion.spatialSpring())
                                                ) {
                                            SettingsToggleItem(
                                                title = "Pure Black (AMOLED)",
                                                subtitle = "Pitch black background for battery saving on OLED screens",
                                                icon = Icons.Default.Contrast,
                                                checked = usePureBlack,
                                                onCheckedChange = { viewModel.setUsePureBlack(it) }
                                            )

                                                }
                                            }
                                        }
                                        ExpressiveSegmentedItem(index = 1, count = count) {
                                            ColorEngineCard(
                                                currentPaletteStyleId = paletteStyle,
                                                currentColorSourceId = colorSourceMode,
                                                seedColor = effectiveSeedColor,
                                                isDarkMode = isDarkMode,
                                                isPureBlack = isPureBlack,
                                                onSelectColorSource = { mode ->
                                                    viewModel.setColorSourceMode(mode.id)
                                                    notify("Color source: ${mode.label}")
                                                },
                                                onSelectPaletteStyle = { style ->
                                                    viewModel.setPaletteStyle(style.id)
                                                },
                                                onInfoClick = {
                                                    activeSettingInfo = SettingInfoData(
                                                        title = "Live Color Theme",
                                                        whatItDoes = "Generates a full Material 3 color palette in real time from the playing song's album art, your device wallpaper, or a preset seed color.",
                                                        whenToUse = "Pick Playing Album Art for music-reactive colors, or choose Preset Seed Color for a consistent look."
                                                    )
                                                }
                                            )
                                        }
                                        ExpressiveSegmentedItem(index = 2, count = count) {
                                            AccentColorPickerItem(
                                                currentAccentId = accentColorId,
                                                onAccentSelect = { viewModel.setAccentColorId(it) }
                                            )

                                        }
                                        ExpressiveSegmentedItem(index = 3, count = count) {
                                            SettingsSelectorItem(
                                                title = "In-App Font",
                                                subtitle = "Typography style across screens & player",
                                                icon = Icons.Default.TextFields,
                                                currentValue = activeFontOption.label,
                                                options = AppFontOption.entries.map { it.label },
                                                onSelect = { selectedLabel ->
                                                    val chosen = AppFontOption.entries.firstOrNull {
                                                        it.label == selectedLabel
                                                    } ?: AppFontOption.ROBOTO_FLEX
                                                    viewModel.setAppFontOption(chosen.id)
                                                }
                                            )
                                        }
                                        ExpressiveSegmentedItem(index = 4, count = count) {
                                            SettingsSelectorItem(
                                                title = "Interface Text Scaling",
                                                subtitle = "Adjust application text size",
                                                icon = Icons.Default.FormatSize,
                                                currentValue = when (fontScaleOption) {
                                                    "small" -> "Small (0.9x)"
                                                    "large" -> "Large (1.1x)"
                                                    "extra_large" -> "Extra Large (1.2x)"
                                                    else -> "Normal (1.0x)"
                                                },
                                                options = listOf("Small (0.9x)", "Normal (1.0x)", "Large (1.1x)", "Extra Large (1.2x)"),
                                                onSelect = {
                                                    val key = when {
                                                        it.startsWith("Small") -> "small"
                                                        it.startsWith("Large") -> "large"
                                                        it.startsWith("Extra") -> "extra_large"
                                                        else -> "normal"
                                                    }
                                                    viewModel.setFontScaleOption(key)
                                                }
                                            )

                                        }
                                        ExpressiveSegmentedItem(index = 5, count = count) {
                                            SettingsToggleItem(
                                                title = "Reduce Motion (Stop Animations)",
                                                subtitle = "Stops floating background shapes, progress waves, and spring bounces",
                                                icon = Icons.Default.Speed,
                                                checked = reduceMotion,
                                                onCheckedChange = { viewModel.setReduceMotion(it) },
                                                onInfoClick = {
                                                    activeSettingInfo = SettingInfoData(
                                                        title = "Reduce Motion",
                                                        whatItDoes = "Freezes floating background shapes, flattens the wavy progress bar into a calm line, and switches Material motion to minimal transitions.",
                                                        whenToUse = "Turn this on if you prefer a calmer, distraction-free interface or want to minimize motion."
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                            SettingsCategory.PLAYER_LAYOUT -> {
                                // ═══════════════════════════════════════════════════════════
                                // 2. PLAYER & LAYOUT (TOP — EVERYDAY)
                                // ═══════════════════════════════════════════════════════════
                                item {
                                    SettingsSectionHeader("Player & Layout")
                                    val count = 6
                                    ExpressiveSegmentedGroup {
                                        ExpressiveSegmentedItem(index = 0, count = count) {
                                            PlayerLayoutStyleSection(
                                                playerLayoutStyle = playerLayoutStyle,
                                                onSelectLayout = { target ->
                                                    if (target != playerLayoutStyle) {
                                                        viewModel.setPlayerLayoutStyle(target)
                                                    }
                                                },
                                                onSeparatePlayersInfoClick = {
                                                    activeSettingInfo = SettingInfoData(
                                                        title = "Separate Offline & Online Players",
                                                        whatItDoes = "Gives local songs and YouTube Music streams their own independent swipe pages and playback queues (Dual Realm).",
                                                        whenToUse = "Turn this on if you like keeping downloaded local music and online discovery queues completely separate."
                                                    )
                                                }
                                            )

                                        }
                                        ExpressiveSegmentedItem(index = 1, count = count) {
                                            SettingsSelectorItem(
                                                title = "Lyrics Font Size",
                                                subtitle = "Size of synchronized karaoke lyrics",
                                                icon = Icons.Default.TextFields,
                                                currentValue = when (lyricsFontSizeOption) {
                                                    "compact" -> "Compact"
                                                    "large" -> "Large"
                                                    "extra_large" -> "Extra Large"
                                                    else -> "Normal"
                                                },
                                                options = listOf("Compact", "Normal", "Large", "Extra Large"),
                                                onSelect = {
                                                    val key = when {
                                                        it.startsWith("Compact") -> "compact"
                                                        it.startsWith("Large") -> "large"
                                                        it.startsWith("Extra") -> "extra_large"
                                                        else -> "normal"
                                                    }
                                                    viewModel.setLyricsFontSizeOption(key)
                                                }
                                            )

                                        }
                                        ExpressiveSegmentedItem(index = 2, count = count) {
                                            SettingsToggleItem(
                                                title = "Synchronized Karaoke Lyrics",
                                                subtitle = "Display real-time synchronized lyrics in player",
                                                icon = Icons.Default.Lyrics,
                                                checked = enableLyrics,
                                                onCheckedChange = { viewModel.setEnableLyrics(it) }
                                            )

                                        }
                                        ExpressiveSegmentedItem(index = 3, count = count) {
                                            SettingsSelectorItem(
                                                title = "Play Button Position",
                                                subtitle = "Placement of playback control button",
                                                icon = Icons.Default.PlayCircle,
                                                currentValue = playButtonPosition,
                                                options = listOf("Left", "Right", "Center"),
                                                onSelect = { viewModel.setPlayButtonPosition(it) }
                                            )

                                        }
                                        ExpressiveSegmentedItem(index = 4, count = count) {
                                            SettingsToggleItem(
                                                title = "Show Over Lockscreen",
                                                subtitle = "Keep full player view available when phone is locked",
                                                icon = Icons.Default.Lock,
                                                checked = showOnLockscreen,
                                                onCheckedChange = { viewModel.setShowOnLockscreen(it) }
                                            )

                                        }
                                        ExpressiveSegmentedItem(index = 5, count = count) {
                                            SettingsToggleItem(
                                                title = "High Refresh Rate (120Hz)",
                                                subtitle = "Peak display refresh rate for ultra-smooth UI animations",
                                                icon = Icons.Default.Bolt,
                                                checked = highRefreshRate,
                                                onCheckedChange = { viewModel.setHighRefreshRate(it) }
                                            )

                                        }
                                    }
                                }
                            }
                            SettingsCategory.AUDIO_PLAYBACK -> {
                                // ═══════════════════════════════════════════════════════════
                                // 3. AUDIO & PLAYBACK (MIDDLE — PLAYBACK & CONTENT)
                                // ═══════════════════════════════════════════════════════════
                                item {
                                    var isAdvancedDspExpanded by remember { mutableStateOf(false) }
                                    SettingsSectionHeader("Audio & Playback")
                                    val count = 4 + (if (isAdvancedDspExpanded) 2 else 0)
                                    ExpressiveSegmentedGroup {
                                        ExpressiveSegmentedItem(index = 0, count = count) {
                                            SettingsSelectorItem(
                                                title = "Streaming Audio Quality",
                                                subtitle = "Online playback bit rate",
                                                icon = Icons.Default.GraphicEq,
                                                currentValue = audioQuality,
                                                options = listOf("High (320 kbps)", "Medium (160 kbps)", "Low (96 kbps)"),
                                                onSelect = { viewModel.setAudioQuality(it) }
                                            )

                                        }
                                        ExpressiveSegmentedItem(
                                            index = 1,
                                            count = count,
                                            onClick = { showEqualizerSheet = true }
                                        ) {
                                                SettingsRowContent(
                                                    title = "Equalizer & Audio DSP",
                                                    subtitle = "Hardware multi-band EQ, bass boost & acoustic presets",
                                                    icon = Icons.Default.Tune
                                                )

                                        }
                                        ExpressiveSegmentedItem(index = 2, count = count) {
                                                Column(modifier = Modifier.fillMaxWidth()) {
                                                    SettingsToggleItem(
                                                        title = "Audio Crossfade",
                                                        subtitle = if (crossfadeEnabled) "${crossfadeSeconds}s smooth transition between tracks" else "Gapless track playback",
                                                        icon = Icons.Default.Shuffle,
                                                        checked = crossfadeEnabled,
                                                        onCheckedChange = { viewModel.setCrossfadeEnabled(it) }
                                                    )
                                                    AnimatedVisibility(visible = crossfadeEnabled) {
                                                        val crossfadeSliderState = remember {
                                                            SliderState(crossfadeSeconds.toFloat().coerceIn(1f, 12f), 10, 1f..12f)
                                                        }
                                                        LaunchedEffect(crossfadeSeconds) {
                                                            val target = crossfadeSeconds.toFloat().coerceIn(1f, 12f)
                                                            if (!crossfadeSliderState.isDragging && crossfadeSliderState.value != target) {
                                                                crossfadeSliderState.value = target
                                                            }
                                                        }

                                                        Column(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Text(
                                                                    text = "Transition Duration",
                                                                    color = colorScheme.onSurfaceVariant,
                                                                    fontFamily = ActiveAppFontFamily,
                                                                    fontSize = 12.sp
                                                                )
                                                                Text(
                                                                    text = "${crossfadeSliderState.value.toInt()}s",
                                                                    color = colorScheme.primary,
                                                                    fontFamily = ActiveAppFontFamily,
                                                                    fontSize = 12.5.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    style = tabularTextStyle(MaterialTheme.typography.labelMedium)
                                                                )
                                                            }
                                                            Slider(
                                                                state = crossfadeSliderState,
                                                                onValueChange = { next ->
                                                                    crossfadeSliderState.value = next
                                                                    viewModel.setCrossfadeSeconds(next.toInt())
                                                                },
                                                                colors = SliderDefaults.colors(
                                                                    thumbColor = colorScheme.primary,
                                                                    activeTrackColor = colorScheme.primary,
                                                                    inactiveTrackColor = colorScheme.surfaceContainerHighest
                                                                )
                                                            )
                                                        }
                                                    }
                                                }

                                        }
                                        ExpressiveSegmentedItem(
                                            index = 3,
                                            count = count,
                                            onClick = { isAdvancedDspExpanded = !isAdvancedDspExpanded }
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .defaultMinSize(minHeight = 60.dp)
                                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    modifier = Modifier.weight(1f),
                                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    ExpressiveIconBadge(
                                                        imageVector = Icons.Default.Headphones,
                                                        contentDescription = null,
                                                        containerColor = colorScheme.primaryContainer,
                                                        contentColor = colorScheme.onPrimaryContainer,
                                                        shape = ExpressiveSoftBurstShape,
                                                        size = 40.dp,
                                                        iconSize = 20.dp
                                                    )
                                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        Text(
                                                            text = "Advanced Audio & DSP",
                                                            color = colorScheme.onSurface,
                                                            fontFamily = ActiveAppFontFamily,
                                                            fontSize = 14.5.sp,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                        Text(
                                                            text = if (isAdvancedDspExpanded) "Tap to collapse" else "Bypass Audio Effects & Vocal Boost",
                                                            color = colorScheme.onSurfaceVariant,
                                                            fontFamily = ActiveAppFontFamily,
                                                            fontSize = 11.5.sp
                                                        )
                                                    }
                                                }
                                                Icon(
                                                    imageVector = if (isAdvancedDspExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                                    contentDescription = if (isAdvancedDspExpanded) "Collapse" else "Expand",
                                                    tint = colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                        if (isAdvancedDspExpanded) {
                                            ExpressiveSegmentedItem(index = 4, count = count) {
                                                SettingsToggleItem(
                                                    title = "Bypass Audio Effects",
                                                    subtitle = "Turns off EQ, Bass Boost, and Clarity for unaltered audio",
                                                    icon = Icons.Default.Headphones,
                                                    checked = isBitPerfectEnabled,
                                                    onCheckedChange = { viewModel.setBitPerfectEnabled(it) },
                                                    onInfoClick = {
                                                        activeSettingInfo = SettingInfoData(
                                                            title = "Bypass Audio Effects",
                                                            whatItDoes = "Temporarily disables Equalizer, Bass Boost, and Vocal & Treble Boost so audio plays without extra DSP processing.",
                                                            whenToUse = "Use when listening on neutral reference headphones or when you want raw, uncolored playback."
                                                        )
                                                    }
                                                )

                                            }
                                            ExpressiveSegmentedItem(index = 5, count = count) {
                                                SettingsToggleItem(
                                                    title = "Vocal & Treble Boost",
                                                    subtitle = "Adds subtle loudness, bass floor, and treble lift for clearer vocals",
                                                    icon = Icons.Default.Speed,
                                                    checked = isStudioMasterClarityEnabled,
                                                    onCheckedChange = { viewModel.setStudioMasterClarityEnabled(it) },
                                                    onInfoClick = {
                                                        activeSettingInfo = SettingInfoData(
                                                            title = "Vocal & Treble Boost",
                                                            whatItDoes = "Applies a gentle loudness enhancer (+1.5 dB), a subtle bass floor, and a +3 dB top-band lift when EQ is active.",
                                                            whenToUse = "Helpful for acoustic tracks, podcasts, or earphones that sound slightly muffled."
                                                        )
                                                    }
                                                )

                                            }
                                        }
                                    }
                                }
                                // ═══════════════════════════════════════════════════════════
                                // 4. SMART SKIP (SPONSORBLOCK)
                                // ═══════════════════════════════════════════════════════════
                                item {
                                    SettingsSectionHeader("Auto-Skip (SponsorBlock)")
                                    ExpressiveSegmentedGroup {
                                        ExpressiveSegmentedItem(
                                            index = 0,
                                            count = if (enableSponsorBlock) 6 else 1
                                        ) {
                                            SettingsToggleItem(
                                                title = "Auto-Skip Non-Music Parts",
                                                subtitle = "Skips sponsorships, intros, outros, and talking in music videos",
                                                icon = Icons.Default.Shield,
                                                checked = enableSponsorBlock,
                                                onCheckedChange = { viewModel.setEnableSponsorBlock(it) },
                                                onInfoClick = {
                                                    activeSettingInfo = SettingInfoData(
                                                        title = "Auto-Skip Non-Music Parts (SponsorBlock)",
                                                        whatItDoes = "Uses community-submitted timestamps from SponsorBlock to automatically jump past non-music segments in YouTube music videos.",
                                                        whenToUse = "Keep this enabled to skip spoken intros, credits, and sponsor reads during continuous listening."
                                                    )
                                                }
                                            )
                                        }

                                        if (enableSponsorBlock) {
                                            ExpressiveSegmentedItem(index = 1, count = 6) {
                                                SettingsToggleItem(
                                                    title = "Skip Sponsor Segments",
                                                    subtitle = "Paid brand sponsorships",
                                                    icon = Icons.Default.Shield,
                                                    checked = skipSponsor,
                                                    onCheckedChange = { viewModel.setSkipSponsor(it) }
                                                )
                                            }
                                            ExpressiveSegmentedItem(index = 2, count = 6) {
                                                SettingsToggleItem(
                                                    title = "Skip Self-Promotion",
                                                    subtitle = "Channel promos & merch",
                                                    icon = Icons.Default.Campaign,
                                                    checked = skipSelfPromo,
                                                    onCheckedChange = { viewModel.setSkipSelfPromo(it) }
                                                )
                                            }
                                            ExpressiveSegmentedItem(index = 3, count = 6) {
                                                SettingsToggleItem(
                                                    title = "Skip Interaction Prompts",
                                                    subtitle = "Subscribe & like reminders",
                                                    icon = Icons.Default.ThumbUp,
                                                    checked = skipInteraction,
                                                    onCheckedChange = { viewModel.setSkipInteraction(it) }
                                                )
                                            }
                                            ExpressiveSegmentedItem(index = 4, count = 6) {
                                                SettingsToggleItem(
                                                    title = "Skip Intros & Outros",
                                                    subtitle = "Non-music intro/outro video clips",
                                                    icon = Icons.Default.MusicNote,
                                                    checked = skipIntroOutro,
                                                    onCheckedChange = { viewModel.setSkipIntroOutro(it) }
                                                )
                                            }
                                            ExpressiveSegmentedItem(index = 5, count = 6) {
                                                SettingsToggleItem(
                                                    title = "Skip Non-Music Filler",
                                                    subtitle = "Interludes & off-topic dialogue",
                                                    icon = Icons.Default.ChatBubble,
                                                    checked = skipNonMusicOffTopic,
                                                    onCheckedChange = { viewModel.setSkipNonMusicOffTopic(it) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            SettingsCategory.DISCOVERY_PRIVACY -> {
                                // ═══════════════════════════════════════════════════════════
                                // 5. DISCOVERY & LANGUAGE (MIDDLE — PLAYBACK & CONTENT)
                                // ═══════════════════════════════════════════════════════════
                                item {
                                    SettingsSectionHeader("Discovery & Language")
                                    val count = 4
                                    val specificLanguages = remember(preferredLanguages) {
                                        preferredLanguages.filter { !it.equals("Auto", ignoreCase = true) }
                                    }
                                    val primaryLanguage = specificLanguages.firstOrNull() ?: "Auto"
                                    val languageChipLabel = when {
                                        specificLanguages.isEmpty() -> "Auto"
                                        specificLanguages.size == 1 -> specificLanguages.first()
                                        else -> "${specificLanguages.first()} + ${specificLanguages.size - 1}"
                                    }
                                    val languageSubtitle = when {
                                        specificLanguages.isEmpty() -> "Auto • Adapts to your listening region & online library"
                                        specificLanguages.size == 1 -> "${specificLanguages.first()} (${SupportedLanguages.getNativeName(specificLanguages.first())}) • Curates online library & lyrics"
                                        else -> "${specificLanguages.joinToString(", ")} • Curates online library & lyrics"
                                    }
                                    ExpressiveSegmentedGroup {
                                        ExpressiveSegmentedItem(
                                            index = 0,
                                            count = count,
                                            onClick = { showLanguageSheet = true }
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .defaultMinSize(minHeight = 62.dp)
                                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    modifier = Modifier.weight(1f),
                                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(40.dp)
                                                            .clip(ExpressiveCookie9Shape)
                                                            .background(colorScheme.primaryContainer),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        LanguageBadge(
                                                            script = SupportedLanguages.getNativeScript(primaryLanguage),
                                                            size = 32.dp,
                                                            fontSize = 14.sp,
                                                            accentColor = colorScheme.onPrimaryContainer
                                                        )
                                                    }
                                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        Text(
                                                            text = "Music & Content Language",
                                                            color = colorScheme.onSurface,
                                                            fontFamily = ActiveAppFontFamily,
                                                            fontSize = 14.5.sp,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                        Text(
                                                            text = languageSubtitle,
                                                            color = colorScheme.onSurfaceVariant,
                                                            fontFamily = ActiveAppFontFamily,
                                                            fontSize = 11.5.sp,
                                                            lineHeight = 15.sp,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(ExpressivePillShape)
                                                            .background(colorScheme.primaryContainer)
                                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                                    ) {
                                                        Text(
                                                            text = languageChipLabel,
                                                            color = colorScheme.onPrimaryContainer,
                                                            fontFamily = ActiveAppFontFamily,
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                    Icon(
                                                        imageVector = Icons.Default.ChevronRight,
                                                        contentDescription = null,
                                                        tint = colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }

                                        }
                                        ExpressiveSegmentedItem(index = 1, count = count) {
                                            SettingsToggleItem(
                                                title = "On-Device Taste Learning",
                                                subtitle = "Learns from your plays and skips locally to build mixes without signing in",
                                                icon = Icons.Default.Tune,
                                                checked = isGuestPersonalizationEnabled,
                                                onCheckedChange = { viewModel.setGuestPersonalizationEnabled(it) },
                                                onInfoClick = {
                                                    activeSettingInfo = SettingInfoData(
                                                        title = "On-Device Taste Learning",
                                                        whatItDoes = "Keeps track of what you play and skip locally on your device (plus best-effort anonymous YouTube Music signals when signed out) to tailor Explore mixes.",
                                                        whenToUse = "Turn on for personalized mixes without a Google account, or turn off to browse neutral charts."
                                                    )
                                                }
                                            )

                                        }
                                        ExpressiveSegmentedItem(
                                            index = 2,
                                            count = count,
                                            onClick = onOpenListeningHistory
                                        ) {
                                            SettingsRowContent(
                                                title = "Listening History",
                                                subtitle = "View, manage, or clear tracks played on this device",
                                                icon = Icons.Default.History
                                            )

                                        }
                                        ExpressiveSegmentedItem(
                                            index = 3,
                                            count = count,
                                            onClick = { showResetGuestDialog = true }
                                        ) {
                                            SettingsRowContent(
                                                title = "Reset Guest Taste Profile",
                                                subtitle = "Wipe anonymous guest token and reset recommendation profile",
                                                icon = Icons.Default.Refresh
                                            )

                                        }
                                    }
                                }
                            }
                            SettingsCategory.DOWNLOADS_STORAGE -> {
                                // ═══════════════════════════════════════════════════════════
                                // 7. DOWNLOADS & OFFLINE STORAGE
                                // ═══════════════════════════════════════════════════════════
                                item {
                                    SettingsSectionHeader("Downloads & Storage")
                                    val count = 4
                                    ExpressiveSegmentedGroup {
                                        ExpressiveSegmentedItem(index = 0, count = count) {
                                            SettingsSelectorItem(
                                                title = "Download Audio Quality",
                                                subtitle = "Audio bit rate for offline tracks",
                                                icon = Icons.Default.MusicNote,
                                                currentValue = downloadQuality,
                                                options = listOf("Highest (320 kbps)", "Standard (256 kbps)", "Medium (128 kbps)"),
                                                onSelect = { viewModel.setDownloadQuality(it) }
                                            )
                                        }
                                        ExpressiveSegmentedItem(index = 1, count = count) {
                                            SettingsFolderSelectorItem(
                                                title = "Download Location",
                                                subtitle = "Folder where downloaded tracks are saved",
                                                icon = Icons.Default.Folder,
                                                currentFolder = downloadFolder,
                                                onFolderSelect = { viewModel.setDownloadFolder(it) }
                                            )
                                        }
                                        ExpressiveSegmentedItem(index = 2, count = count) {
                                            SettingsToggleItem(
                                                title = "Embed Lyrics in Downloads",
                                                subtitle = "Store synced lyrics in ID3 tags & save .lrc files",
                                                icon = Icons.Default.Lyrics,
                                                checked = embedLyricsInDownload,
                                                onCheckedChange = { viewModel.setEmbedLyricsInDownload(it) }
                                            )
                                        }
                                        ExpressiveSegmentedItem(
                                            index = 3,
                                            count = count
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .defaultMinSize(minHeight = 60.dp)
                                                    .pointerInput(Unit) {
                                                        detectTapGestures(
                                                            onTap = { viewModel.forceRefreshAll(context) },
                                                            onLongPress = {
                                                                showPreBuildOption = !showPreBuildOption
                                                                val status = if (showPreBuildOption) "Pre-Build Developer Mode Enabled" else "Pre-Build Developer Mode Disabled"
                                                                notify(status)
                                                            }
                                                        )
                                                    }
                                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    modifier = Modifier.weight(1f),
                                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    ExpressiveIconBadge(
                                                        imageVector = Icons.Default.Refresh,
                                                        contentDescription = null,
                                                        containerColor = colorScheme.primaryContainer,
                                                        contentColor = colorScheme.onPrimaryContainer,
                                                        shape = ExpressiveCookie9Shape,
                                                        size = 40.dp,
                                                        iconSize = 20.dp
                                                    )
                                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        Text(
                                                            text = "Rescan Songs & Refresh Library",
                                                            color = colorScheme.onSurface,
                                                            fontFamily = ActiveAppFontFamily,
                                                            fontSize = 14.5.sp,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                        Text(
                                                            text = "Re-index local tracks & refresh playlists",
                                                            color = colorScheme.onSurfaceVariant,
                                                            fontFamily = ActiveAppFontFamily,
                                                            fontSize = 11.5.sp
                                                        )
                                                    }
                                                }
                                                Icon(
                                                    imageVector = Icons.Default.ChevronRight,
                                                    contentDescription = null,
                                                    tint = colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            SettingsCategory.LIBRARY_SYNC -> {
                                // ═══════════════════════════════════════════════════════════
                                // 7. LIBRARY & SYNC (LOWER — STORAGE & SYNC)
                                // ═══════════════════════════════════════════════════════════
                                item {
                                    SettingsSectionHeader("Import & Backup")
                                    val isConnected = !googleAccountEmail.isNullOrBlank() || googleAccount != null
                                    val totalItems = 3
                                    ExpressiveSegmentedGroup {
                                        // Spotify Import Row
                                        ExpressiveSegmentedItem(
                                            index = 0,
                                            count = totalItems,
                                            onClick = {
                                                showSpotifyImport = true
                                                viewModel.setSpotifyImportOpen(true)
                                            }
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .defaultMinSize(minHeight = 60.dp)
                                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    modifier = Modifier.weight(1f),
                                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    ExpressiveIconBadge(
                                                        imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                                                        contentDescription = null,
                                                        containerColor = Color(0xFF1DB954).copy(alpha = 0.18f),
                                                        contentColor = Color(0xFF1DB954),
                                                        shape = ExpressiveClover4Shape,
                                                        size = 40.dp,
                                                        iconSize = 20.dp
                                                    )
                                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        Text(
                                                            text = "Import from Spotify",
                                                            color = colorScheme.onSurface,
                                                            fontFamily = ActiveAppFontFamily,
                                                            fontSize = 14.5.sp,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                        Text(
                                                            text = "Import public Spotify playlist via link",
                                                            color = colorScheme.onSurfaceVariant,
                                                            fontFamily = ActiveAppFontFamily,
                                                            fontSize = 11.5.sp
                                                        )
                                                    }
                                                }
                                                Icon(
                                                    Icons.Default.ChevronRight,
                                                    contentDescription = null,
                                                    tint = colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }

                                        // Google Drive Account + Sync Controls
                                        ExpressiveSegmentedItem(index = 1, count = totalItems) {
                                            Column(modifier = Modifier.fillMaxWidth()) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .defaultMinSize(minHeight = 64.dp)
                                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(
                                                        modifier = Modifier.weight(1f),
                                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        ExpressiveIconBadge(
                                                            imageVector = Icons.Default.CloudUpload,
                                                            contentDescription = null,
                                                            containerColor = colorScheme.primaryContainer,
                                                            contentColor = colorScheme.onPrimaryContainer,
                                                            shape = ExpressiveCookie9Shape,
                                                            size = 40.dp,
                                                            iconSize = 20.dp
                                                        )
                                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                            Text(
                                                                text = googleAccount?.displayName ?: googleAccountEmail ?: googleAccount?.email ?: "Google Drive",
                                                                color = colorScheme.onSurface,
                                                                fontFamily = ActiveAppFontFamily,
                                                                fontSize = 14.5.sp,
                                                                fontWeight = FontWeight.SemiBold
                                                            )
                                                            Text(
                                                                text = if (isConnected) "Cloud backup connected" else "Sign in to backup playlists",
                                                                color = colorScheme.onSurfaceVariant,
                                                                fontFamily = ActiveAppFontFamily,
                                                                fontSize = 11.5.sp
                                                            )
                                                        }
                                                    }

                                                    Spacer(modifier = Modifier.width(8.dp))

                                                    if (isConnected) {
                                                        TextButton(
                                                            onClick = { viewModel.signOutGoogle(context) },
                                                            shape = ExpressivePillShape,
                                                            modifier = Modifier.heightIn(min = 48.dp)
                                                        ) {
                                                            Text(
                                                                text = "Sign Out",
                                                                color = colorScheme.primary,
                                                                fontFamily = ActiveAppFontFamily,
                                                                fontSize = 12.5.sp,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                    } else {
                                                        Button(
                                                            onClick = {
                                                                val repo = GoogleDriveBackupRepository(context)
                                                                googleSignInLauncher.launch(repo.getSignInIntent(context))
                                                            },
                                                            colors = ButtonDefaults.buttonColors(
                                                                containerColor = colorScheme.primary,
                                                                contentColor = colorScheme.onPrimary
                                                            ),
                                                            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                                                            shape = ExpressivePillShape,
                                                            modifier = Modifier.heightIn(min = 48.dp),
                                                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                                                        ) {
                                                            Text("Sign In", fontFamily = ActiveAppFontFamily, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                                        }
                                                    }
                                                }

                                                if (isConnected) {
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                                    ) {
                                                        val lastTimeStr = if (lastBackupTimestamp > 0) {
                                                            SimpleDateFormat("MMM dd • hh:mm a", Locale.getDefault()).format(Date(lastBackupTimestamp))
                                                        } else "Never"
                                                        val sizeStr = if (lastBackupSizeBytes > 0) {
                                                            val kb = lastBackupSizeBytes / 1024.0
                                                            if (kb < 1024) String.format(Locale.getDefault(), "%.1f KB", kb)
                                                            else String.format(Locale.getDefault(), "%.2f MB", kb / 1024.0)
                                                        } else "0 KB"
                                                        val syncColor = if (hasUnbackedUpChanges) colorScheme.primary else semanticSuccessColor(isDarkMode)

                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Row(
                                                                modifier = Modifier
                                                                    .clip(ExpressivePillShape)
                                                                    .background(syncColor.copy(alpha = 0.14f))
                                                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                            ) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .size(7.dp)
                                                                        .clip(CircleShape)
                                                                        .background(syncColor)
                                                                )
                                                                Text(
                                                                    text = if (hasUnbackedUpChanges) "Pending Changes" else "Synced",
                                                                    color = syncColor,
                                                                    fontFamily = ActiveAppFontFamily,
                                                                    fontSize = 11.5.sp,
                                                                    fontWeight = FontWeight.Bold
                                                                )
                                                            }
                                                            Text(
                                                                text = "Last sync: $lastTimeStr • $sizeStr",
                                                                color = colorScheme.onSurfaceVariant,
                                                                fontFamily = ActiveAppFontFamily,
                                                                fontSize = 11.sp,
                                                                style = tabularTextStyle(MaterialTheme.typography.labelSmall)
                                                            )
                                                        }

                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                        ) {
                                                            Button(
                                                                onClick = {
                                                                    viewModel.performDriveBackup(context) { _, msg -> notify(msg) }
                                                                },
                                                                enabled = !isBackupInProgress && !isRestoreInProgress,
                                                                colors = ButtonDefaults.buttonColors(
                                                                    containerColor = colorScheme.primary,
                                                                    contentColor = colorScheme.onPrimary
                                                                ),
                                                                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                                                                shape = ExpressivePillShape,
                                                                modifier = Modifier
                                                                    .weight(1f)
                                                                    .defaultMinSize(minHeight = 48.dp),
                                                                contentPadding = PaddingValues(vertical = 10.dp)
                                                            ) {
                                                                if (isBackupInProgress) {
                                                                    ExpressiveLoadingIndicator(
                                                                        color = colorScheme.onPrimary,
                                                                        size = 20.dp
                                                                    )
                                                                    Spacer(modifier = Modifier.width(6.dp))
                                                                }
                                                                Text("Backup Now", fontFamily = ActiveAppFontFamily, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                                            }

                                                            Button(
                                                                onClick = { showRestoreConfirmDialog = true },
                                                                enabled = !isBackupInProgress && !isRestoreInProgress,
                                                                colors = ButtonDefaults.buttonColors(
                                                                    containerColor = colorScheme.surfaceContainerHigh,
                                                                    contentColor = colorScheme.onSurface
                                                                ),
                                                                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                                                                shape = ExpressivePillShape,
                                                                modifier = Modifier
                                                                    .weight(1f)
                                                                    .defaultMinSize(minHeight = 48.dp),
                                                                contentPadding = PaddingValues(vertical = 10.dp)
                                                            ) {
                                                                if (isRestoreInProgress) {
                                                                    ExpressiveLoadingIndicator(
                                                                        color = colorScheme.primary,
                                                                        size = 20.dp
                                                                    )
                                                                    Spacer(modifier = Modifier.width(6.dp))
                                                                }
                                                                Text("Restore", fontFamily = ActiveAppFontFamily, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                                            }
                                                        }

                                                        Button(
                                                            onClick = { showClearBackupConfirmDialog = true },
                                                            enabled = !isBackupInProgress && !isRestoreInProgress,
                                                            colors = ButtonDefaults.buttonColors(
                                                                containerColor = colorScheme.errorContainer,
                                                                contentColor = colorScheme.onErrorContainer
                                                            ),
                                                            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                                                            shape = ExpressivePillShape,
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .defaultMinSize(minHeight = 48.dp),
                                                            contentPadding = PaddingValues(vertical = 10.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.Delete,
                                                                contentDescription = null,
                                                                modifier = Modifier.size(17.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(6.dp))
                                                            Text("Clear Cloud Backup", fontFamily = ActiveAppFontFamily, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                                        }
                                                    }
                                                }
                                            }
                                        }


                                        // Local Playlists (JSON)
                                        val jsonPickerLauncher = rememberLauncherForActivityResult(
                                            contract = ActivityResultContracts.GetContent()
                                        ) { uri ->
                                            if (uri != null) {
                                                coroutineScope.launch {
                                                    try {
                                                        val content = context.contentResolver.openInputStream(uri)?.use { it.bufferedReader().readText() }
                                                        if (!content.isNullOrBlank()) {
                                                            val success = viewModel.importPlaylistsFromJson(context, content)
                                                            notify(
                                                                if (success) "Playlists imported successfully!" else "Invalid JSON playlist format"
                                                            )
                                                        }
                                                    } catch (_: Exception) {
                                                        notify("Failed to read file")
                                                    }
                                                }
                                            }
                                        }

                                        ExpressiveSegmentedItem(index = 2, count = totalItems) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .defaultMinSize(minHeight = 64.dp)
                                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    modifier = Modifier.weight(1f),
                                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    ExpressiveIconBadge(
                                                        imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                                                        contentDescription = null,
                                                        containerColor = colorScheme.surfaceContainerHigh,
                                                        contentColor = colorScheme.onSurface,
                                                        shape = ExpressiveSquircleShape,
                                                        size = 40.dp,
                                                        iconSize = 20.dp
                                                    )
                                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                        Text(
                                                            text = "Local JSON Playlists",
                                                            color = colorScheme.onSurface,
                                                            fontFamily = ActiveAppFontFamily,
                                                            fontSize = 14.5.sp,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                        Text(
                                                            text = "Export or restore playlists locally",
                                                            color = colorScheme.onSurfaceVariant,
                                                            fontFamily = ActiveAppFontFamily,
                                                            fontSize = 11.5.sp
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Button(
                                                        onClick = {
                                                            coroutineScope.launch {
                                                                val path = viewModel.exportPlaylistsToJson(context)
                                                                if (path != null) {
                                                                    notify("Exported JSON to Downloads!", long = true)
                                                                } else {
                                                                    notify("Export failed")
                                                                }
                                                            }
                                                        },
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = colorScheme.surfaceContainerHigh,
                                                            contentColor = colorScheme.onSurface
                                                        ),
                                                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                                                        shape = ExpressivePillShape,
                                                        modifier = Modifier.heightIn(min = 48.dp),
                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                                    ) {
                                                        Text("Export", fontFamily = ActiveAppFontFamily, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                    Button(
                                                        onClick = { jsonPickerLauncher.launch("*/*") },
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = colorScheme.primaryContainer,
                                                            contentColor = colorScheme.onPrimaryContainer
                                                        ),
                                                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                                                        shape = ExpressivePillShape,
                                                        modifier = Modifier.heightIn(min = 48.dp),
                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                                    ) {
                                                        Text("Import", fontFamily = ActiveAppFontFamily, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        }


                                    }
                                }
                            }
                            SettingsCategory.PERMISSIONS_UPDATES -> {
                                // ═══════════════════════════════════════════════════════════
                                // 5. APP PERMISSIONS & SYSTEM ACCESS
                                // ═══════════════════════════════════════════════════════════
                                item {
                                    SettingsSectionHeader("App Permissions")
                                    val count = 3
                                    ExpressiveSegmentedGroup {
                                        ExpressiveSegmentedItem(
                                            index = 0,
                                            count = count,
                                            onClick = {
                                                if (isAudioGranted) {
                                                    PermissionHelper.openAppSettings(context)
                                                } else {
                                                    audioPermissionLauncher.launch(PermissionHelper.getAudioPermission())
                                                }
                                            }
                                        ) {
                                            SettingsPermissionRow(
                                                title = "Music & Audio Files",
                                                subtitle = if (isAudioGranted) "Granted • Access to local songs & downloads" else "Declined / Not Granted • Tap to allow storage access",
                                                icon = Icons.Default.MusicNote,
                                                isGranted = isAudioGranted,
                                                grantedLabel = "GRANTED",
                                                actionLabel = "GRANT",
                                                isDarkMode = isDarkMode
                                            )
                                        }
                                        ExpressiveSegmentedItem(
                                            index = 1,
                                            count = count,
                                            onClick = {
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                    if (isNotificationGranted) {
                                                        PermissionHelper.openNotificationSettings(context)
                                                    } else {
                                                        notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                                    }
                                                } else {
                                                    PermissionHelper.openNotificationSettings(context)
                                                }
                                            }
                                        ) {
                                            SettingsPermissionRow(
                                                title = "Lockscreen & Notifications",
                                                subtitle = if (isNotificationGranted) "Granted • Lockscreen controls & alerts enabled" else "Declined / Not Granted • Tap to enable playback controls",
                                                icon = Icons.Default.Notifications,
                                                isGranted = isNotificationGranted,
                                                grantedLabel = "GRANTED",
                                                actionLabel = "GRANT",
                                                isDarkMode = isDarkMode
                                            )
                                        }
                                        ExpressiveSegmentedItem(
                                            index = 2,
                                            count = count,
                                            onClick = { BatteryOptimizationHelper.requestIgnoreBatteryOptimizations(context) }
                                        ) {
                                            SettingsPermissionRow(
                                                title = "Background Playback",
                                                subtitle = if (isBatteryIgnored) "Unrestricted • Music stays playing when screen is locked" else "Optimized • Tap to allow unrestricted playback",
                                                icon = Icons.Default.Bolt,
                                                isGranted = isBatteryIgnored,
                                                grantedLabel = "UNRESTRICTED",
                                                actionLabel = "ALLOW",
                                                isDarkMode = isDarkMode
                                            )
                                        }
                                    }
                                }
                                // ═══════════════════════════════════════════════════════════
                                // 9. ABOUT & APP UPDATES
                                // ═══════════════════════════════════════════════════════════
                                item {
                                    val isCheckingUpdate by viewModel.isCheckingUpdate.collectAsState()
                                    val updateInfo by viewModel.updateInfo.collectAsState()
                                    val updateDownloadProgress by viewModel.updateDownloadProgress.collectAsState()
                                    val updateStatusMessage by viewModel.updateStatusMessage.collectAsState()
                                    val isUpdateDownloaded by viewModel.isUpdateDownloaded.collectAsState()
                                    var isNotesExpanded by remember { mutableStateOf(false) }

                                    SettingsSectionHeader("Updates & About")
                                    ExpressiveSegmentedGroup {
                                        ExpressiveSegmentedItem(index = 0, count = 2) {
                                            Column(modifier = Modifier.fillMaxWidth()) {
                                                val updateGreen = semanticSuccessColor(isDarkMode)
                                                val isGreenAction = isUpdateDownloaded || updateInfo?.isNewVersionAvailable == true
                                                val updateBtnBg = if (isGreenAction) updateGreen else colorScheme.primary
                                                val updateBtnInk = if (isGreenAction) readableOnColor(updateGreen) else colorScheme.onPrimary

                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .defaultMinSize(minHeight = 64.dp)
                                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Row(
                                                        modifier = Modifier.weight(1f),
                                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        ExpressiveIconBadge(
                                                            imageVector = Icons.Default.SystemUpdate,
                                                            contentDescription = null,
                                                            containerColor = colorScheme.primaryContainer,
                                                            contentColor = colorScheme.onPrimaryContainer,
                                                            shape = ExpressiveSoftBurstShape,
                                                            size = 40.dp,
                                                            iconSize = 20.dp
                                                        )
                                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                            Text(
                                                                text = "Check for Updates",
                                                                color = colorScheme.onSurface,
                                                                fontFamily = ActiveAppFontFamily,
                                                                fontSize = 14.5.sp,
                                                                fontWeight = FontWeight.SemiBold
                                                            )
                                                            Text(
                                                                text = updateStatusMessage ?: "Version $appVersionName",
                                                                color = colorScheme.onSurfaceVariant,
                                                                fontFamily = ActiveAppFontFamily,
                                                                fontSize = 11.5.sp,
                                                                style = tabularTextStyle(MaterialTheme.typography.labelSmall)
                                                            )
                                                        }
                                                    }

                                                    Spacer(modifier = Modifier.width(8.dp))

                                                    Button(
                                                        onClick = { viewModel.handleUpdateAction(context) },
                                                        enabled = !isCheckingUpdate && updateDownloadProgress == null,
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = updateBtnBg,
                                                            contentColor = updateBtnInk
                                                        ),
                                                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                                                        shape = ExpressivePillShape,
                                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                                                    ) {
                                                        if (isCheckingUpdate) {
                                                            ExpressiveLoadingIndicator(color = updateBtnInk, size = 18.dp)
                                                            Spacer(modifier = Modifier.width(6.dp))
                                                            Text("Checking...", fontFamily = ActiveAppFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                        } else if (updateDownloadProgress != null) {
                                                            Text(
                                                                text = "${(updateDownloadProgress!! * 100).toInt()}%",
                                                                fontFamily = ActiveAppFontFamily,
                                                                fontSize = 12.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                style = tabularTextStyle(MaterialTheme.typography.labelSmall)
                                                            )
                                                        } else if (isUpdateDownloaded) {
                                                            Icon(Icons.Default.SystemUpdate, contentDescription = null, modifier = Modifier.size(15.dp))
                                                            Spacer(modifier = Modifier.width(4.dp))
                                                            Text("Install", fontFamily = ActiveAppFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                        } else if (updateInfo?.isNewVersionAvailable == true) {
                                                            Icon(Icons.Default.DownloadForOffline, contentDescription = null, modifier = Modifier.size(15.dp))
                                                            Spacer(modifier = Modifier.width(4.dp))
                                                            Text("Download", fontFamily = ActiveAppFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                        } else {
                                                            Text("Check", fontFamily = ActiveAppFontFamily, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                                        }
                                                    }
                                                }

                                                if (updateInfo?.isNewVersionAvailable == true) {
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            Icon(Icons.Default.NewReleases, contentDescription = null, tint = updateGreen, modifier = Modifier.size(18.dp))
                                                            Text(
                                                                text = "Update Available: ${updateInfo!!.tagName}",
                                                                color = updateGreen,
                                                                fontFamily = ActiveAppFontFamily,
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 13.5.sp
                                                            )
                                                        }

                                                        if (!updateInfo!!.releaseNotes.isNullOrBlank()) {
                                                            val notesScrollState = rememberScrollState()
                                                            Column(
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .clip(RoundedCornerShape(16.dp))
                                                                    .background(colorScheme.surfaceContainerHigh)
                                                                    .padding(12.dp)
                                                            ) {
                                                                Text(
                                                                    text = "What's New in ${updateInfo!!.tagName}:",
                                                                    color = colorScheme.onSurface,
                                                                    fontFamily = ActiveAppFontFamily,
                                                                    fontSize = 12.5.sp,
                                                                    fontWeight = FontWeight.Bold
                                                                )
                                                                Spacer(modifier = Modifier.height(4.dp))
                                                                Box(
                                                                    modifier = if (isNotesExpanded) {
                                                                        Modifier
                                                                            .fillMaxWidth()
                                                                            .heightIn(max = 240.dp)
                                                                            .verticalScroll(notesScrollState)
                                                                    } else {
                                                                        Modifier.fillMaxWidth()
                                                                    }
                                                                ) {
                                                                    Text(
                                                                        text = updateInfo!!.releaseNotes!!.trim(),
                                                                        color = colorScheme.onSurfaceVariant,
                                                                        fontFamily = ActiveAppFontFamily,
                                                                        fontSize = 11.5.sp,
                                                                        lineHeight = 16.sp,
                                                                        maxLines = if (isNotesExpanded) Int.MAX_VALUE else 4,
                                                                        overflow = if (isNotesExpanded) TextOverflow.Clip else TextOverflow.Ellipsis
                                                                    )
                                                                }
                                                                if (updateInfo!!.releaseNotes!!.lines().size > 4 || updateInfo!!.releaseNotes!!.length > 180) {
                                                                    Spacer(modifier = Modifier.height(4.dp))
                                                                    Text(
                                                                        text = if (isNotesExpanded) "Show Less" else "Show Full Description",
                                                                        color = colorScheme.primary,
                                                                        fontFamily = ActiveAppFontFamily,
                                                                        fontSize = 11.5.sp,
                                                                        fontWeight = FontWeight.Bold,
                                                                        modifier = Modifier
                                                                            .clickable { isNotesExpanded = !isNotesExpanded }
                                                                            .padding(vertical = 4.dp)
                                                                    )
                                                                }
                                                            }
                                                        }

                                                        if (updateDownloadProgress != null) {
                                                            val prog = updateDownloadProgress!!
                                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                                Row(
                                                                    modifier = Modifier.fillMaxWidth(),
                                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                                ) {
                                                                    Text("Downloading update...", color = colorScheme.onSurfaceVariant, fontFamily = ActiveAppFontFamily, fontSize = 11.5.sp)
                                                                    Text(
                                                                        text = "${(prog * 100).toInt()}%",
                                                                        color = colorScheme.primary,
                                                                        fontFamily = ActiveAppFontFamily,
                                                                        fontSize = 11.5.sp,
                                                                        fontWeight = FontWeight.Bold,
                                                                        style = tabularTextStyle(MaterialTheme.typography.labelSmall)
                                                                    )
                                                                }
                                                                LinearWavyProgressIndicator(
                                                                    progress = { prog.coerceIn(0f, 1f) },
                                                                    modifier = Modifier.fillMaxWidth(),
                                                                    color = colorScheme.primary,
                                                                    trackColor = colorScheme.surfaceContainerHighest
                                                                )
                                                            }
                                                        } else if (isUpdateDownloaded) {
                                                            Button(
                                                                onClick = { viewModel.installDownloadedUpdate(context) },
                                                                colors = ButtonDefaults.buttonColors(
                                                                    containerColor = updateGreen,
                                                                    contentColor = readableOnColor(updateGreen)
                                                                ),
                                                                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                                                                shape = ExpressivePillShape,
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .defaultMinSize(minHeight = 48.dp),
                                                                contentPadding = PaddingValues(vertical = 10.dp)
                                                            ) {
                                                                Icon(Icons.Default.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                                                                Spacer(modifier = Modifier.width(6.dp))
                                                                Text("Install Update", fontFamily = ActiveAppFontFamily, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                                            }
                                                        } else {
                                                            Button(
                                                                onClick = { viewModel.downloadUpdate(context) },
                                                                colors = ButtonDefaults.buttonColors(
                                                                    containerColor = updateGreen,
                                                                    contentColor = readableOnColor(updateGreen)
                                                                ),
                                                                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                                                                shape = ExpressivePillShape,
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .defaultMinSize(minHeight = 48.dp),
                                                                contentPadding = PaddingValues(vertical = 10.dp)
                                                            ) {
                                                                Icon(Icons.Default.DownloadForOffline, contentDescription = null, modifier = Modifier.size(16.dp))
                                                                Spacer(modifier = Modifier.width(6.dp))
                                                                val sizeStr = updateInfo!!.apkSizeString?.let { " ($it)" } ?: ""
                                                                Text("Download Update$sizeStr", fontFamily = ActiveAppFontFamily, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        ExpressiveSegmentedItem(
                                            index = 1,
                                            count = 2,
                                            onClick = { showAboutPage = true }
                                        ) {
                                            SettingsRowContent(
                                                title = "About Mueso",
                                                subtitle = "Features, credits, architecture & specs",
                                                icon = Icons.Default.Info
                                            )
                                        }
                                    }

                                    val isCheckingPreBuild by viewModel.isCheckingPreBuild.collectAsState()
                                    val preBuildUpdateInfo by viewModel.preBuildUpdateInfo.collectAsState()
                                    val preBuildDownloadProgress by viewModel.preBuildDownloadProgress.collectAsState()
                                    val preBuildStatusMessage by viewModel.preBuildStatusMessage.collectAsState()
                                    val isPreBuildDownloaded by viewModel.isPreBuildDownloaded.collectAsState()
                                    var isPreBuildNotesExpanded by remember { mutableStateOf(false) }

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        AnimatedVisibility(visible = showPreBuildOption) {
                                            val preBuildGreen = semanticSuccessColor(isDarkMode)
                                            val preBuildBtnBg = if (isPreBuildDownloaded) preBuildGreen else colorScheme.primary
                                            val preBuildBtnInk = if (isPreBuildDownloaded) readableOnColor(preBuildGreen) else colorScheme.onPrimary

                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(24.dp))
                                                    .background(colorScheme.surfaceContainer)
                                                    .padding(16.dp),
                                                verticalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Text(
                                                    text = "Developer Pre-Builds",
                                                    color = colorScheme.primary,
                                                    fontFamily = ActiveAppFontFamily,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    letterSpacing = (-0.3).sp
                                                )
                                                Text(
                                                    text = preBuildStatusMessage ?: "Install testing release from GitHub tag 'Pre_Builds'",
                                                    color = colorScheme.onSurfaceVariant,
                                                    fontFamily = ActiveAppFontFamily,
                                                    fontSize = 11.5.sp
                                                )

                                                if (!preBuildUpdateInfo?.releaseNotes.isNullOrBlank()) {
                                                    val preBuildScrollState = rememberScrollState()
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clip(RoundedCornerShape(16.dp))
                                                            .background(colorScheme.surfaceContainerHigh)
                                                            .padding(12.dp)
                                                    ) {
                                                        Text(
                                                            text = "Pre-Build Details:",
                                                            color = colorScheme.onSurface,
                                                            fontFamily = ActiveAppFontFamily,
                                                            fontSize = 12.5.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        Box(
                                                            modifier = if (isPreBuildNotesExpanded) {
                                                                Modifier
                                                                    .fillMaxWidth()
                                                                    .heightIn(max = 240.dp)
                                                                    .verticalScroll(preBuildScrollState)
                                                            } else {
                                                                Modifier.fillMaxWidth()
                                                            }
                                                        ) {
                                                            Text(
                                                                text = preBuildUpdateInfo!!.releaseNotes!!.trim(),
                                                                color = colorScheme.onSurfaceVariant,
                                                                fontFamily = ActiveAppFontFamily,
                                                                fontSize = 11.5.sp,
                                                                lineHeight = 16.sp,
                                                                maxLines = if (isPreBuildNotesExpanded) Int.MAX_VALUE else 4,
                                                                overflow = if (isPreBuildNotesExpanded) TextOverflow.Clip else TextOverflow.Ellipsis
                                                            )
                                                        }
                                                        if (preBuildUpdateInfo!!.releaseNotes!!.lines().size > 4 || preBuildUpdateInfo!!.releaseNotes!!.length > 180) {
                                                            Spacer(modifier = Modifier.height(4.dp))
                                                            Text(
                                                                text = if (isPreBuildNotesExpanded) "Show Less" else "Show Full Description",
                                                                color = colorScheme.primary,
                                                                fontFamily = ActiveAppFontFamily,
                                                                fontSize = 11.5.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                modifier = Modifier
                                                                    .clickable { isPreBuildNotesExpanded = !isPreBuildNotesExpanded }
                                                                    .padding(vertical = 4.dp)
                                                            )
                                                        }
                                                    }
                                                }

                                                if (preBuildDownloadProgress != null) {
                                                    val prog = preBuildDownloadProgress!!
                                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween
                                                        ) {
                                                            Text("Downloading Pre-Build...", color = colorScheme.onSurfaceVariant, fontFamily = ActiveAppFontFamily, fontSize = 11.5.sp)
                                                            Text(
                                                                text = "${(prog * 100).toInt()}%",
                                                                color = colorScheme.primary,
                                                                fontFamily = ActiveAppFontFamily,
                                                                fontSize = 11.5.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                style = tabularTextStyle(MaterialTheme.typography.labelSmall)
                                                            )
                                                        }
                                                        LinearWavyProgressIndicator(
                                                            progress = { prog.coerceIn(0f, 1f) },
                                                            modifier = Modifier.fillMaxWidth(),
                                                            color = colorScheme.primary,
                                                            trackColor = colorScheme.surfaceContainerHighest
                                                        )
                                                    }
                                                } else {
                                                    Button(
                                                        onClick = { viewModel.handlePreBuildAction(context) },
                                                        enabled = !isCheckingPreBuild,
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = preBuildBtnBg,
                                                            contentColor = preBuildBtnInk
                                                        ),
                                                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                                                        shape = ExpressivePillShape,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .defaultMinSize(minHeight = 48.dp)
                                                    ) {
                                                        if (isCheckingPreBuild) {
                                                            ExpressiveLoadingIndicator(color = preBuildBtnInk, size = 18.dp)
                                                            Spacer(modifier = Modifier.width(8.dp))
                                                            Text("Checking Pre-Build...", fontFamily = ActiveAppFontFamily, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                                        } else if (isPreBuildDownloaded) {
                                                            Icon(Icons.Default.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                                                            Spacer(modifier = Modifier.width(6.dp))
                                                            Text("Install Pre-Build", fontFamily = ActiveAppFontFamily, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                                        } else if (preBuildUpdateInfo?.isNewVersionAvailable == true) {
                                                            Icon(Icons.Default.DownloadForOffline, contentDescription = null, modifier = Modifier.size(16.dp))
                                                            Spacer(modifier = Modifier.width(6.dp))
                                                            val sizeStr = preBuildUpdateInfo?.apkSizeString?.let { " ($it)" } ?: ""
                                                            Text("Download Pre-Build$sizeStr", fontFamily = ActiveAppFontFamily, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                                        } else {
                                                            Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                                                            Spacer(modifier = Modifier.width(6.dp))
                                                            Text("Check for Pre-Build", fontFamily = ActiveAppFontFamily, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        Text(
                                            text = "Mueso Player $appVersionName • Open Source MIT",
                                            color = colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                            fontFamily = ActiveAppFontFamily,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            style = tabularTextStyle(MaterialTheme.typography.labelSmall),
                                            modifier = Modifier
                                                .clip(ExpressivePillShape)
                                                .pointerInput(Unit) {
                                                    detectTapGestures(
                                                        onLongPress = {
                                                            showPreBuildOption = !showPreBuildOption
                                                            val status = if (showPreBuildOption) "Pre-Build Developer Mode Enabled" else "Pre-Build Developer Mode Disabled"
                                                            notify(status)
                                                        }
                                                    )
                                                }
                                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showSpotifyImport,
            enter = slideInHorizontally(
                initialOffsetX = { fullWidth -> fullWidth },
                animationSpec = tween(300, easing = FastOutSlowInEasing)
            ) + fadeIn(animationSpec = tween(300)),
            exit = slideOutHorizontally(
                targetOffsetX = { fullWidth -> fullWidth },
                animationSpec = tween(250, easing = FastOutSlowInEasing)
            ) + fadeOut(animationSpec = tween(250))
        ) {
            SpotifyImportScreen(
                viewModel = viewModel,
                onBackClick = {
                    showSpotifyImport = false
                    viewModel.setSpotifyImportOpen(false)
                }
            )
        }

        AnimatedVisibility(
            visible = showAboutPage,
            enter = slideInHorizontally(
                initialOffsetX = { fullWidth -> fullWidth },
                animationSpec = tween(300, easing = FastOutSlowInEasing)
            ) + fadeIn(animationSpec = tween(300)),
            exit = slideOutHorizontally(
                targetOffsetX = { fullWidth -> fullWidth },
                animationSpec = tween(250, easing = FastOutSlowInEasing)
            ) + fadeOut(animationSpec = tween(250))
        ) {
            AboutScreen(
                isDarkMode = isDarkMode,
                onBackClick = { showAboutPage = false }
            )
        }

        if (showEqualizerSheet) {
            EqualizerBottomSheet(
                effectsController = viewModel.audioEffectsController,
                isDarkMode = isDarkMode,
                onDismiss = { showEqualizerSheet = false }
            )
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════
// NEW: COLOR ENGINE & LIVE 9-SCHEME PALETTE STYLE PICKER
// ═══════════════════════════════════════════════════════════════════════════

private fun paletteSwatchShapeFor(index: Int): Shape = when (index % 4) {
    0 -> ExpressiveCookie9Shape
    1 -> ExpressiveClover4Shape
    2 -> ExpressiveSoftBurstShape
    else -> ExpressiveSquircleShape
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorEngineCard(
    currentPaletteStyleId: String,
    currentColorSourceId: String,
    seedColor: Color,
    isDarkMode: Boolean,
    isPureBlack: Boolean,
    onSelectColorSource: (ColorSourceMode) -> Unit,
    onSelectPaletteStyle: (ExpressivePaletteStyle) -> Unit,
    onInfoClick: (() -> Unit)? = null
) {
    val colorScheme = MaterialTheme.colorScheme
    val activeStyle = ExpressivePaletteStyle.fromId(currentPaletteStyleId)
    val activeSource = ColorSourceMode.fromId(currentColorSourceId)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExpressiveIconBadge(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    containerColor = colorScheme.primaryContainer,
                    contentColor = colorScheme.onPrimaryContainer,
                    shape = ExpressiveSoftBurstShape,
                    size = 42.dp,
                    iconSize = 20.dp
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Live Color Theme",
                            color = colorScheme.onSurface,
                            fontFamily = ActiveAppFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.25).sp
                        )
                        if (onInfoClick != null) {
                            IconButton(
                                onClick = onInfoClick,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Info,
                                    contentDescription = "About Live Color Theme",
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "Themes the app from album art, wallpaper, or preset colors",
                        color = colorScheme.onSurfaceVariant,
                        fontFamily = ActiveAppFontFamily,
                        fontSize = 11.5.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(ExpressivePillShape)
                    .background(colorScheme.tertiaryContainer)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = activeStyle.label,
                    color = colorScheme.onTertiaryContainer,
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }

        // Color Source Mode Selector using M3E ToggleButton
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Color Source",
                color = colorScheme.onSurfaceVariant,
                fontFamily = ActiveAppFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ColorSourceMode.entries.forEach { mode ->
                    val checked = activeSource == mode
                    val modeIcon = when (mode) {
                        ColorSourceMode.ALBUM_ART -> Icons.Default.Album
                        ColorSourceMode.DYNAMIC_WALLPAPER -> Icons.Default.Wallpaper
                        ColorSourceMode.PRESET -> Icons.Default.Palette
                    }
                    val shortLabel = when (mode) {
                        ColorSourceMode.ALBUM_ART -> "Playing Album Art"
                        ColorSourceMode.DYNAMIC_WALLPAPER -> "Wallpaper Dynamic"
                        ColorSourceMode.PRESET -> "Preset Seed Color"
                    }

                    ToggleButton(
                        checked = checked,
                        onCheckedChange = { if (it) onSelectColorSource(mode) },
                        modifier = Modifier.heightIn(min = 48.dp),
                        colors = ToggleButtonDefaults.colors(
                            containerColor = colorScheme.surfaceContainerHigh,
                            contentColor = colorScheme.onSurfaceVariant,
                            checkedContainerColor = colorScheme.primaryContainer,
                            checkedContentColor = colorScheme.onPrimaryContainer
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = modeIcon,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = shortLabel,
                            fontFamily = ActiveAppFontFamily,
                            fontSize = 12.sp,
                            fontWeight = if (checked) FontWeight.Bold else FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // Live Horizontal Swatch Strip of all 9 ExpressivePaletteStyle schemes
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Palette Style (${ExpressivePaletteStyle.entries.size} live schemes)",
                color = colorScheme.onSurfaceVariant,
                fontFamily = ActiveAppFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                itemsIndexed(ExpressivePaletteStyle.entries) { index, style ->
                    val isSelected = activeStyle == style
                    val previewScheme = rememberDynamicColorScheme(
                        seedColor = seedColor,
                        isDark = isDarkMode,
                        isAmoled = isPureBlack,
                        style = style.toKolorStyle()
                    )
                    val swatchScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.06f else 1.0f,
                        animationSpec = ExpressiveMotion.spatialSpring(),
                        label = "palette_style_scale_${style.id}"
                    )
                    val badgeShape = paletteSwatchShapeFor(index)
                    val tileBg by animateColorAsState(
                        targetValue = if (isSelected) colorScheme.primaryContainer else colorScheme.surfaceContainerHigh,
                        animationSpec = ExpressiveMotion.effectsSpring(),
                        label = "palette_tile_bg_${style.id}"
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier
                            .width(86.dp)
                            .graphicsLayer {
                                scaleX = swatchScale
                                scaleY = swatchScale
                            }
                            .clip(RoundedCornerShape(22.dp))
                            .background(tileBg)
                            .clickable { onSelectPaletteStyle(style) }
                            .padding(horizontal = 8.dp, vertical = 10.dp)
                    ) {
                        // Shaped MaterialShapes preview badge with tri-tone HCT sectors
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(badgeShape)
                                .background(previewScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .background(previewScheme.primary)
                                )
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .background(previewScheme.secondary)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .background(previewScheme.tertiary)
                                    )
                                }
                            }
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(previewScheme.surface.copy(alpha = 0.88f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected",
                                        tint = previewScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = style.label,
                            color = if (isSelected) colorScheme.onPrimaryContainer else colorScheme.onSurface,
                            fontFamily = ActiveAppFontFamily,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════
// COMPACT REUSABLE SETTINGS COMPONENTS (PURE HCT)
// ═══════════════════════════════════════════════════════════════════════════

private fun settingsBadgeShapeFor(icon: ImageVector): Shape = when (icon) {
    Icons.Default.Shield,
    Icons.Default.Tune,
    Icons.Default.Campaign,
    Icons.Default.ThumbUp,
    Icons.Default.ChatBubble -> ExpressiveClover4Shape
    Icons.Default.Bolt,
    Icons.Default.Speed,
    Icons.Default.Headphones,
    Icons.Default.Shuffle,
    Icons.Default.GraphicEq -> ExpressiveSoftBurstShape
    Icons.Default.Info,
    Icons.Default.History,
    Icons.Default.Refresh,
    Icons.Default.MusicNote,
    Icons.Default.Notifications,
    Icons.Default.PlayCircle -> ExpressiveCookie9Shape
    else -> ExpressiveSquircleShape
}

@Composable
private fun SettingsHubRow(
    title: String,
    summary: String,
    icon: ImageVector,
    badgeShape: Shape
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ExpressiveIconBadge(
                imageVector = icon,
                contentDescription = null,
                containerColor = colorScheme.primaryContainer,
                contentColor = colorScheme.onPrimaryContainer,
                shape = badgeShape,
                size = 44.dp,
                iconSize = 21.dp
            )
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    color = colorScheme.onSurface,
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = summary,
                    color = colorScheme.onSurfaceVariant,
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        color = MaterialTheme.colorScheme.primary,
        fontFamily = ActiveAppFontFamily,
        fontSize = 14.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.25).sp,
        modifier = Modifier.padding(start = 8.dp, bottom = 8.dp)
    )
}

@Composable
private fun SettingsRowContent(
    title: String,
    subtitle: String? = null,
    icon: ImageVector
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.weight(1f)
        ) {
            ExpressiveIconBadge(
                imageVector = icon,
                contentDescription = null,
                containerColor = colorScheme.primaryContainer,
                contentColor = colorScheme.onPrimaryContainer,
                shape = settingsBadgeShapeFor(icon),
                size = 40.dp,
                iconSize = 20.dp
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    color = colorScheme.onSurface,
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        color = colorScheme.onSurfaceVariant,
                        fontFamily = ActiveAppFontFamily,
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SettingsToggleItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onInfoClick: (() -> Unit)? = null
) {
    val colorScheme = MaterialTheme.colorScheme

    val badgeContainer by animateColorAsState(
        targetValue = if (checked) colorScheme.primaryContainer else colorScheme.surfaceContainerHigh,
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "badgeContainer"
    )
    val iconTint by animateColorAsState(
        targetValue = if (checked) colorScheme.onPrimaryContainer else colorScheme.onSurfaceVariant,
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "iconTint"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (checked) 1.06f else 1f,
        animationSpec = ExpressiveMotion.spatialSpring(),
        label = "iconScale"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ExpressiveIconBadge(
                imageVector = icon,
                contentDescription = null,
                containerColor = badgeContainer,
                contentColor = iconTint,
                shape = settingsBadgeShapeFor(icon),
                size = 40.dp,
                iconSize = 20.dp,
                modifier = Modifier.graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                }
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    color = colorScheme.onSurface,
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = colorScheme.onSurfaceVariant,
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        if (onInfoClick != null) {
            IconButton(
                onClick = onInfoClick,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = "About $title",
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            thumbContent = {
                AnimatedContent(
                    targetState = checked,
                    transitionSpec = {
                        (scaleIn(initialScale = 0.5f, animationSpec = tween(160)) + fadeIn(tween(140)))
                            .togetherWith(scaleOut(targetScale = 0.5f, animationSpec = tween(140)) + fadeOut(tween(100)))
                    },
                    label = "SwitchThumbAnim"
                ) { isChecked ->
                    if (isChecked) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(SwitchDefaults.IconSize),
                            tint = colorScheme.primary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = null,
                            modifier = Modifier.size(SwitchDefaults.IconSize),
                            tint = colorScheme.surfaceContainerHighest
                        )
                    }
                }
            },
            colors = SwitchDefaults.colors(
                checkedThumbColor = colorScheme.onPrimary,
                checkedTrackColor = colorScheme.primary,
                checkedBorderColor = Color.Transparent,
                uncheckedThumbColor = colorScheme.outline,
                uncheckedTrackColor = colorScheme.surfaceContainerHighest,
                uncheckedBorderColor = colorScheme.outlineVariant
            )
        )
    }
}

@Composable
private fun SettingsSelectorItem(
    title: String,
    subtitle: String? = null,
    icon: ImageVector,
    currentValue: String,
    options: List<String>,
    onSelect: (String) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    var showDialog by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable { showDialog = true }
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ExpressiveIconBadge(
                imageVector = icon,
                contentDescription = null,
                containerColor = colorScheme.primaryContainer,
                contentColor = colorScheme.onPrimaryContainer,
                shape = settingsBadgeShapeFor(icon),
                size = 40.dp,
                iconSize = 20.dp
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    color = colorScheme.onSurface,
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = colorScheme.onSurfaceVariant,
                        fontFamily = ActiveAppFontFamily,
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 128.dp)
                    .clip(ExpressivePillShape)
                    .background(colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 11.dp, vertical = 5.dp)
            ) {
                Text(
                    text = currentValue,
                    color = colorScheme.primary,
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    style = tabularTextStyle(MaterialTheme.typography.labelMedium),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ExpressiveIconBadge(
                        imageVector = icon,
                        contentDescription = null,
                        containerColor = colorScheme.primaryContainer,
                        contentColor = colorScheme.onPrimaryContainer,
                        shape = settingsBadgeShapeFor(icon),
                        size = 40.dp,
                        iconSize = 20.dp
                    )
                    Text(
                        text = title,
                        color = colorScheme.onSurface,
                        fontFamily = ActiveAppFontFamily,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.4).sp
                    )
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    options.forEachIndexed { idx, option ->
                        val isSelected = option.equals(currentValue, ignoreCase = true) ||
                            (option.contains("Classic", ignoreCase = true) && currentValue.contains("Classic", ignoreCase = true)) ||
                            (option.contains("Reels", ignoreCase = true) && currentValue.contains("Reels", ignoreCase = true)) ||
                            (option.contains("320") && currentValue.contains("320")) ||
                            (option.contains("256") && currentValue.contains("256")) ||
                            (option.contains("160") && currentValue.contains("160")) ||
                            (option.contains("128") && currentValue.contains("128")) ||
                            (option.contains("96") && currentValue.contains("96"))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(expressiveSegmentedShape(idx, options.size, outerRadius = 18.dp, innerRadius = 4.dp))
                                .background(
                                    if (isSelected) colorScheme.primaryContainer else colorScheme.surfaceContainerHighest.copy(alpha = 0.55f)
                                )
                                .clickable {
                                    onSelect(option)
                                    showDialog = false
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = option,
                                color = if (isSelected) colorScheme.onPrimaryContainer else colorScheme.onSurface,
                                fontFamily = ActiveAppFontFamily,
                                fontSize = 14.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                style = tabularTextStyle(MaterialTheme.typography.bodyMedium)
                            )
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected",
                                        tint = colorScheme.onPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = { showDialog = false },
                    shape = ExpressivePillShape,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel", color = colorScheme.onSurfaceVariant, fontFamily = ActiveAppFontFamily, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            },
            containerColor = colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(28.dp)
        )
    }
}

@Composable
private fun PlayerLayoutStyleSection(
    playerLayoutStyle: String,
    onSelectLayout: (String) -> Unit,
    onSeparatePlayersInfoClick: (() -> Unit)? = null
) {
    val colorScheme = MaterialTheme.colorScheme
    val isReelSwiperActive = playerLayoutStyle == "reels" || playerLayoutStyle == "dual"
    val isClassicActive = playerLayoutStyle == "classic"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExpressiveIconBadge(
                    imageVector = Icons.Default.ViewCarousel,
                    contentDescription = null,
                    containerColor = colorScheme.primaryContainer,
                    contentColor = colorScheme.onPrimaryContainer,
                    shape = ExpressiveCookie9Shape,
                    size = 40.dp,
                    iconSize = 20.dp
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Player Layout Style",
                        color = colorScheme.onSurface,
                        fontFamily = ActiveAppFontFamily,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Choose your playback interface",
                        color = colorScheme.onSurfaceVariant,
                        fontFamily = ActiveAppFontFamily,
                        fontSize = 11.5.sp
                    )
                }
            }
            val activeBadge = when (playerLayoutStyle) {
                "classic" -> "Classic Player"
                "dual" -> "Separate Players"
                else -> "Swipe Player"
            }
            Box(
                modifier = Modifier
                    .clip(ExpressivePillShape)
                    .background(colorScheme.primaryContainer)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = activeBadge,
                    color = colorScheme.onPrimaryContainer,
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }

        // 2 Primary Layout Options in a Row — equal height & bottom-aligned
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PrimaryLayoutCard(
                title = "Swipe Player (Reels)",
                subtitle = "Full-screen vertical swipe player like Reels",
                icon = Icons.Default.ViewCarousel,
                badgeShape = ExpressiveCookie9Shape,
                isSelected = isReelSwiperActive,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = {
                    if (playerLayoutStyle != "reels") {
                        onSelectLayout("reels")
                    }
                }
            )

            PrimaryLayoutCard(
                title = "Classic Player",
                subtitle = "Mini-player bar + Library, Explore & Settings tabs",
                icon = Icons.Default.Dashboard,
                badgeShape = ExpressiveSoftBurstShape,
                isSelected = isClassicActive,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                onClick = {
                    if (playerLayoutStyle != "classic") {
                        onSelectLayout("classic")
                    }
                }
            )
        }

        // Animated Separate Offline & Online Players toggle directly underneath
        AnimatedVisibility(
            visible = playerLayoutStyle != "classic",
            enter = fadeIn(ExpressiveMotion.effectsSpring()) + expandVertically(ExpressiveMotion.spatialSpring()),
            exit = fadeOut(ExpressiveMotion.effectsSpring()) + shrinkVertically(ExpressiveMotion.spatialSpring())
        ) {
            DualRealmToggleSettingCard(
                isEnabled = playerLayoutStyle == "dual",
                onToggle = { enabled ->
                    onSelectLayout(if (enabled) "dual" else "reels")
                },
                onInfoClick = onSeparatePlayersInfoClick
            )
        }
    }
}

@Composable
private fun PrimaryLayoutCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    badgeShape: Shape,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val animatedBg by animateColorAsState(
        targetValue = if (isSelected) colorScheme.primaryContainer else colorScheme.surfaceContainerHigh,
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "primary_layout_bg"
    )
    val animatedCorner by animateDpAsState(
        targetValue = if (isSelected) 24.dp else 18.dp,
        animationSpec = ExpressiveMotion.spatialSpring(),
        label = "primary_layout_corner"
    )

    Box(
        modifier = modifier
            .expressivePressScale(isPressed, pressedScale = 0.96f)
            .defaultMinSize(minHeight = 108.dp)
            .clip(RoundedCornerShape(animatedCorner))
            .background(animatedBg)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = onClick
            )
            .padding(14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExpressiveIconBadge(
                    imageVector = icon,
                    contentDescription = null,
                    containerColor = if (isSelected) colorScheme.primary else colorScheme.surfaceContainerHighest,
                    contentColor = if (isSelected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                    shape = badgeShape,
                    size = 38.dp,
                    iconSize = 19.dp
                )

                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) colorScheme.primary else colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = colorScheme.onPrimary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    color = if (isSelected) colorScheme.onPrimaryContainer else colorScheme.onSurface,
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.2).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = if (isSelected) colorScheme.onPrimaryContainer.copy(alpha = 0.80f) else colorScheme.onSurfaceVariant,
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    minLines = 2,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DualRealmToggleSettingCard(
    isEnabled: Boolean,
    onToggle: (Boolean) -> Unit,
    onInfoClick: (() -> Unit)? = null
) {
    val colorScheme = MaterialTheme.colorScheme
    val animatedBg by animateColorAsState(
        targetValue = if (isEnabled) colorScheme.secondaryContainer else colorScheme.surfaceContainerHigh,
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "dual_realm_setting_bg"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(animatedBg)
            .clickable { onToggle(!isEnabled) }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ExpressiveIconBadge(
            imageVector = Icons.Default.Layers,
            contentDescription = null,
            containerColor = if (isEnabled) colorScheme.primary else colorScheme.surfaceContainerHighest,
            contentColor = if (isEnabled) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
            shape = ExpressiveClover4Shape,
            size = 40.dp,
            iconSize = 20.dp
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Separate Offline & Online Players",
                    color = if (isEnabled) colorScheme.onSecondaryContainer else colorScheme.onSurface,
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f, fill = false),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (onInfoClick != null) {
                    IconButton(
                        onClick = onInfoClick,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "About Separate Offline & Online Players",
                            tint = colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Text(
                text = "Gives local songs and YouTube streams their own independent player pages & queues",
                color = if (isEnabled) colorScheme.onSecondaryContainer.copy(alpha = 0.80f) else colorScheme.onSurfaceVariant,
                fontFamily = ActiveAppFontFamily,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }

        Switch(
            checked = isEnabled,
            onCheckedChange = { onToggle(it) },
            colors = SwitchDefaults.colors(
                checkedThumbColor = colorScheme.onPrimary,
                checkedTrackColor = colorScheme.primary,
                checkedBorderColor = Color.Transparent,
                uncheckedThumbColor = colorScheme.outline,
                uncheckedTrackColor = colorScheme.surfaceContainerHighest,
                uncheckedBorderColor = colorScheme.outlineVariant
            )
        )
    }
}

@Composable
private fun ThemeModeSelectorItem(
    currentMode: String,
    isDarkMode: Boolean,
    onModeSelect: (String) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val modes = listOf(
        Triple(ThemeMode.SYSTEM.id, "System", Icons.Default.BrightnessAuto),
        Triple(ThemeMode.DARK.id, "Dark", Icons.Default.DarkMode),
        Triple(ThemeMode.LIGHT.id, "Light", Icons.Default.LightMode)
    )

    val effectiveMode = when {
        currentMode.equals("system", ignoreCase = true) -> ThemeMode.SYSTEM.id
        currentMode.equals("light", ignoreCase = true) -> ThemeMode.LIGHT.id
        else -> ThemeMode.DARK.id
    }

    val resolvedBadge = when (effectiveMode) {
        ThemeMode.SYSTEM.id -> if (isDarkMode) "System · Dark" else "System · Light"
        ThemeMode.LIGHT.id -> "Light"
        else -> "Dark"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExpressiveIconBadge(
                    imageVector = Icons.Default.Palette,
                    contentDescription = null,
                    containerColor = colorScheme.primaryContainer,
                    contentColor = colorScheme.onPrimaryContainer,
                    shape = ExpressiveSquircleShape,
                    size = 40.dp,
                    iconSize = 20.dp
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "App Theme",
                        color = colorScheme.onSurface,
                        fontFamily = ActiveAppFontFamily,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Choose system, dark, or light appearance",
                        color = colorScheme.onSurfaceVariant,
                        fontFamily = ActiveAppFontFamily,
                        fontSize = 11.5.sp
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(ExpressivePillShape)
                    .background(colorScheme.primaryContainer)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = resolvedBadge,
                    color = colorScheme.onPrimaryContainer,
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }

        // Connected 3-way M3E ToggleButton bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
        ) {
            modes.forEachIndexed { index, (id, label, icon) ->
                val isSelected = effectiveMode == id
                val shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    modes.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                }

                ToggleButton(
                    checked = isSelected,
                    onCheckedChange = { checked -> if (checked) onModeSelect(id) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                    shapes = shapes,
                    colors = ToggleButtonDefaults.colors(
                        containerColor = colorScheme.surfaceContainerHigh,
                        contentColor = colorScheme.onSurfaceVariant,
                        checkedContainerColor = colorScheme.primaryContainer,
                        checkedContentColor = colorScheme.onPrimaryContainer
                    ),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = label,
                        fontFamily = ActiveAppFontFamily,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun AccentColorPickerItem(
    currentAccentId: String,
    onAccentSelect: (String) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val isCustomSelected = currentAccentId.startsWith("custom_")
    var showCustomDialog by remember { mutableStateOf(false) }

    if (showCustomDialog) {
        CustomColorPickerDialog(
            initialColorHex = if (isCustomSelected) currentAccentId.removePrefix("custom_") else "FF512F",
            onDismiss = { showCustomDialog = false },
            onColorSelected = { newId -> onAccentSelect(newId) }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExpressiveIconBadge(
                    imageVector = Icons.Default.ColorLens,
                    contentDescription = null,
                    containerColor = colorScheme.primaryContainer,
                    contentColor = colorScheme.onPrimaryContainer,
                    shape = ExpressiveSoftBurstShape,
                    size = 40.dp,
                    iconSize = 20.dp
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Preset Seed Color",
                        color = colorScheme.onSurface,
                        fontFamily = ActiveAppFontFamily,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Fallback & Preset mode seed color",
                        color = colorScheme.onSurfaceVariant,
                        fontFamily = ActiveAppFontFamily,
                        fontSize = 11.5.sp
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            val activeName = ThemePresets.getPalette(currentAccentId).name
            Box(
                modifier = Modifier
                    .clip(ExpressivePillShape)
                    .background(colorScheme.primaryContainer)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = activeName,
                    color = colorScheme.onPrimaryContainer,
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isCustomSelected) {
                item {
                    val customPalette = ThemePresets.getPalette(currentAccentId)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { showCustomDialog = true }
                            .padding(vertical = 4.dp, horizontal = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 66.dp, height = 46.dp)
                                .clip(ExpressiveSquircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                Box(modifier = Modifier.weight(1f).fillMaxHeight().background(customPalette.primary))
                                Box(modifier = Modifier.weight(1f).fillMaxHeight().background(customPalette.secondary))
                            }
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.45f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = "Custom",
                            color = colorScheme.primary,
                            fontFamily = ActiveAppFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            items(ThemePresets.AllPalettes) { palette ->
                val isSelected = currentAccentId.equals(palette.id, ignoreCase = true)
                val swatchScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.07f else 1.0f,
                    animationSpec = ExpressiveMotion.spatialSpring(),
                    label = "SwatchScale"
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = swatchScale
                            scaleY = swatchScale
                        }
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onAccentSelect(palette.id) }
                        .padding(vertical = 4.dp, horizontal = 2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 66.dp, height = 46.dp)
                            .clip(ExpressiveSquircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            Box(modifier = Modifier.weight(1f).fillMaxHeight().background(palette.primary))
                            Box(modifier = Modifier.weight(1f).fillMaxHeight().background(palette.secondary))
                        }
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.45f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = palette.name,
                        color = if (isSelected) colorScheme.primary else colorScheme.onSurfaceVariant,
                        fontFamily = ActiveAppFontFamily,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { showCustomDialog = true }
                        .padding(vertical = 4.dp, horizontal = 2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(ExpressiveCookie9Shape)
                            .background(colorScheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Custom Color",
                            tint = colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = "Custom",
                        color = colorScheme.onSurfaceVariant,
                        fontFamily = ActiveAppFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomColorPickerDialog(
    initialColorHex: String,
    onDismiss: () -> Unit,
    onColorSelected: (String) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme

    val cleanInitial = initialColorHex.removePrefix("custom_").removePrefix("#").take(6)
    val initialInt = try {
        cleanInitial.toLong(16).toInt()
    } catch (_: Exception) {
        0xFF512F
    }

    var red by remember { mutableFloatStateOf(android.graphics.Color.red(initialInt).toFloat()) }
    var green by remember { mutableFloatStateOf(android.graphics.Color.green(initialInt).toFloat()) }
    var blue by remember { mutableFloatStateOf(android.graphics.Color.blue(initialInt).toFloat()) }

    val redSliderState = remember { SliderState(red, 0, 0f..255f) }
    val greenSliderState = remember { SliderState(green, 0, 0f..255f) }
    val blueSliderState = remember { SliderState(blue, 0, 0f..255f) }

    LaunchedEffect(red) {
        if (!redSliderState.isDragging && redSliderState.value != red) redSliderState.value = red
    }
    LaunchedEffect(green) {
        if (!greenSliderState.isDragging && greenSliderState.value != green) greenSliderState.value = green
    }
    LaunchedEffect(blue) {
        if (!blueSliderState.isDragging && blueSliderState.value != blue) blueSliderState.value = blue
    }

    val currentColorInt = android.graphics.Color.rgb(
        red.toInt().coerceIn(0, 255),
        green.toInt().coerceIn(0, 255),
        blue.toInt().coerceIn(0, 255)
    )
    val currentColor = Color(currentColorInt)
    val currentHex = String.format(
        Locale.US,
        "%02X%02X%02X",
        red.toInt().coerceIn(0, 255),
        green.toInt().coerceIn(0, 255),
        blue.toInt().coerceIn(0, 255)
    )

    var hexInputText by remember { mutableStateOf(currentHex) }

    val quickColors = listOf(
        Color(0xFFFF1744), Color(0xFFFF4081), Color(0xFFE040FB), Color(0xFF7C4DFF),
        Color(0xFF536DFE), Color(0xFF448AFF), Color(0xFF00E5FF), Color(0xFF1DE9B6),
        Color(0xFF00E676), Color(0xFF76FF03), Color(0xFFFFEA00), Color(0xFFFF9100),
        Color(0xFFFF3D00), Color(0xFF8D6E63), Color(0xFFB0BEC5), Color(0xFFFF6D00)
    )

    fun syncHex() {
        hexInputText = String.format(
            Locale.US,
            "%02X%02X%02X",
            red.toInt().coerceIn(0, 255),
            green.toInt().coerceIn(0, 255),
            blue.toInt().coerceIn(0, 255)
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = colorScheme.surfaceContainerHigh,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ExpressiveIconBadge(
                    imageVector = Icons.Default.Palette,
                    contentDescription = null,
                    containerColor = currentColor.copy(alpha = 0.20f),
                    contentColor = currentColor,
                    shape = ExpressiveCookie9Shape,
                    size = 40.dp,
                    iconSize = 20.dp
                )
                Text(
                    text = "Custom Accent Color",
                    color = colorScheme.onSurface,
                    fontFamily = ActiveAppFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 19.sp,
                    letterSpacing = (-0.4).sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(currentColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "#$currentHex",
                        color = readableOnColor(currentColor),
                        fontFamily = ActiveAppFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        style = tabularTextStyle(MaterialTheme.typography.titleMedium)
                    )
                }

                Text(
                    text = "Quick Swatches",
                    color = colorScheme.onSurfaceVariant,
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(quickColors) { c ->
                        val isSelected = currentColorInt == c.toArgb()
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(if (isSelected) ExpressiveCookie9Shape else ExpressiveSquircleShape)
                                .background(c)
                                .clickable {
                                    red = (c.red * 255f)
                                    green = (c.green * 255f)
                                    blue = (c.blue * 255f)
                                    syncHex()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = readableOnColor(c),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Red: ${red.toInt()}",
                            color = Color(0xFFFF5252),
                            fontFamily = ActiveAppFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            style = tabularTextStyle(MaterialTheme.typography.labelSmall)
                        )
                        Text(
                            "Green: ${green.toInt()}",
                            color = Color(0xFF4ADE80),
                            fontFamily = ActiveAppFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            style = tabularTextStyle(MaterialTheme.typography.labelSmall)
                        )
                        Text(
                            "Blue: ${blue.toInt()}",
                            color = Color(0xFF60A5FA),
                            fontFamily = ActiveAppFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            style = tabularTextStyle(MaterialTheme.typography.labelSmall)
                        )
                    }
                    Slider(
                        state = redSliderState,
                        onValueChange = {
                            redSliderState.value = it
                            red = it
                            syncHex()
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFFFF5252),
                            activeTrackColor = Color(0xFFFF5252),
                            inactiveTrackColor = colorScheme.surfaceContainerHighest
                        )
                    )
                    Slider(
                        state = greenSliderState,
                        onValueChange = {
                            greenSliderState.value = it
                            green = it
                            syncHex()
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFF4ADE80),
                            activeTrackColor = Color(0xFF4ADE80),
                            inactiveTrackColor = colorScheme.surfaceContainerHighest
                        )
                    )
                    Slider(
                        state = blueSliderState,
                        onValueChange = {
                            blueSliderState.value = it
                            blue = it
                            syncHex()
                        },
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFF60A5FA),
                            activeTrackColor = Color(0xFF60A5FA),
                            inactiveTrackColor = colorScheme.surfaceContainerHighest
                        )
                    )
                }

                OutlinedTextField(
                    value = hexInputText,
                    onValueChange = { txt ->
                        val clean = txt.removePrefix("#").filter { it.isLetterOrDigit() }.take(6).uppercase()
                        hexInputText = clean
                        if (clean.length == 6) {
                            try {
                                val cInt = clean.toLong(16).toInt()
                                red = android.graphics.Color.red(cInt).toFloat()
                                green = android.graphics.Color.green(cInt).toFloat()
                                blue = android.graphics.Color.blue(cInt).toFloat()
                            } catch (_: Exception) {}
                        }
                    },
                    prefix = { Text("#", color = currentColor, fontFamily = ActiveAppFontFamily, fontWeight = FontWeight.Bold) },
                    label = { Text("Hex Color Code", fontFamily = ActiveAppFontFamily) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = currentColor,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = colorScheme.surfaceContainerHighest,
                        unfocusedContainerColor = colorScheme.surfaceContainerHighest,
                        cursorColor = currentColor,
                        focusedLabelColor = currentColor,
                        unfocusedLabelColor = colorScheme.onSurfaceVariant,
                        focusedTextColor = colorScheme.onSurface,
                        unfocusedTextColor = colorScheme.onSurface
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onColorSelected("custom_$currentHex")
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = currentColor,
                    contentColor = readableOnColor(currentColor)
                ),
                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                shape = ExpressivePillShape,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Apply Color", fontFamily = ActiveAppFontFamily, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = ExpressivePillShape,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel", color = colorScheme.onSurfaceVariant, fontFamily = ActiveAppFontFamily, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
private fun SettingsFolderSelectorItem(
    title: String = "Download Location",
    subtitle: String = "Folder where downloaded audio files save",
    icon: ImageVector = Icons.Default.Folder,
    currentFolder: String,
    onFolderSelect: (String) -> Unit
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    var showDialog by remember { mutableStateOf(false) }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            } catch (_: Exception) {}
            onFolderSelect(uri.toString())
            showDialog = false
        }
    }

    val displayFolder = when {
        currentFolder == "Internal App Storage" -> "Internal Storage"
        currentFolder.startsWith("content://") -> {
            try {
                val uri = Uri.parse(currentFolder)
                val docId = DocumentsContract.getTreeDocumentId(uri)
                if (docId.startsWith("primary:")) docId.removePrefix("primary:") else docId
            } catch (_: Exception) {
                currentFolder
            }
        }
        else -> currentFolder
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 60.dp)
            .clickable { showDialog = true }
            .padding(horizontal = 16.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            ExpressiveIconBadge(
                imageVector = icon,
                contentDescription = null,
                containerColor = colorScheme.primaryContainer,
                contentColor = colorScheme.onPrimaryContainer,
                shape = ExpressiveSquircleShape,
                size = 40.dp,
                iconSize = 20.dp
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    color = colorScheme.onSurface,
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    color = colorScheme.onSurfaceVariant,
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 11.5.sp
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(ExpressivePillShape)
                    .background(colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 11.dp, vertical = 5.dp)
            ) {
                Text(
                    text = displayFolder,
                    color = colorScheme.primary,
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = colorScheme.surfaceContainerHigh,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ExpressiveIconBadge(
                        imageVector = Icons.Default.Folder,
                        contentDescription = null,
                        containerColor = colorScheme.primaryContainer,
                        contentColor = colorScheme.onPrimaryContainer,
                        shape = ExpressiveSquircleShape,
                        size = 40.dp,
                        iconSize = 20.dp
                    )
                    Text(
                        text = "Choose Download Location",
                        color = colorScheme.onSurface,
                        fontFamily = ActiveAppFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 19.sp,
                        letterSpacing = (-0.4).sp
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val isPublicDefault = currentFolder == "Music/Mueso" || currentFolder == "Music"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 60.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (isPublicDefault) colorScheme.primaryContainer else colorScheme.surfaceContainerHighest)
                            .clickable {
                                onFolderSelect("Music/Mueso")
                                showDialog = false
                            }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ExpressiveIconBadge(
                            imageVector = Icons.Default.FolderSpecial,
                            contentDescription = null,
                            containerColor = if (isPublicDefault) colorScheme.primary else colorScheme.surfaceContainer,
                            contentColor = if (isPublicDefault) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                            shape = ExpressiveCookie9Shape,
                            size = 38.dp,
                            iconSize = 19.dp
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Music/Mueso (Recommended)",
                                color = if (isPublicDefault) colorScheme.onPrimaryContainer else colorScheme.onSurface,
                                fontFamily = ActiveAppFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "Public music directory. Visible to all media players & file managers.",
                                color = if (isPublicDefault) colorScheme.onPrimaryContainer.copy(alpha = 0.80f) else colorScheme.onSurfaceVariant,
                                fontFamily = ActiveAppFontFamily,
                                fontSize = 11.5.sp,
                                lineHeight = 15.sp
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 60.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(colorScheme.surfaceContainerHighest)
                            .clickable { folderPickerLauncher.launch(null) }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ExpressiveIconBadge(
                            imageVector = Icons.Default.CreateNewFolder,
                            contentDescription = null,
                            containerColor = colorScheme.primaryContainer,
                            contentColor = colorScheme.onPrimaryContainer,
                            shape = ExpressiveClover4Shape,
                            size = 38.dp,
                            iconSize = 19.dp
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Choose Custom Directory...",
                                color = colorScheme.onSurface,
                                fontFamily = ActiveAppFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "Pick any folder on internal storage or SD card via system file picker.",
                                color = colorScheme.onSurfaceVariant,
                                fontFamily = ActiveAppFontFamily,
                                fontSize = 11.5.sp,
                                lineHeight = 15.sp
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = { showDialog = false },
                    shape = ExpressivePillShape,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel", color = colorScheme.onSurfaceVariant, fontFamily = ActiveAppFontFamily, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}

@Composable
private fun SettingsPermissionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    isGranted: Boolean,
    grantedLabel: String,
    actionLabel: String,
    isDarkMode: Boolean
) {
    val colorScheme = MaterialTheme.colorScheme
    val successColor = semanticSuccessColor(isDarkMode)
    val stateColor = if (isGranted) successColor else colorScheme.primary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 60.dp)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ExpressiveIconBadge(
                imageVector = if (isGranted) Icons.Default.Check else icon,
                contentDescription = null,
                containerColor = stateColor.copy(alpha = 0.16f),
                contentColor = stateColor,
                shape = settingsBadgeShapeFor(icon),
                size = 40.dp,
                iconSize = 20.dp
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    color = colorScheme.onSurface,
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    color = colorScheme.onSurfaceVariant,
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Box(
            modifier = Modifier
                .clip(ExpressivePillShape)
                .background(stateColor.copy(alpha = 0.16f))
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Text(
                text = if (isGranted) grantedLabel else actionLabel,
                color = stateColor,
                fontFamily = ActiveAppFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun ConfirmClearBackupDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    isDarkMode: Boolean = true
) {
    val colorScheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ExpressiveIconBadge(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    containerColor = colorScheme.errorContainer,
                    contentColor = colorScheme.onErrorContainer,
                    shape = ExpressiveClover4Shape,
                    size = 40.dp,
                    iconSize = 20.dp
                )
                Text(
                    text = "Clear Cloud Backup?",
                    color = colorScheme.onSurface,
                    fontFamily = ActiveAppFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 19.sp,
                    letterSpacing = (-0.4).sp
                )
            }
        },
        text = {
            Text(
                text = "This will permanently delete your playlist, settings, and lyrics backup from Google Drive. Your local playlists and device settings will not be affected.\n\nAre you sure you want to proceed?",
                color = colorScheme.onSurfaceVariant,
                fontFamily = ActiveAppFontFamily,
                fontSize = 13.5.sp,
                lineHeight = 19.sp
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.error,
                    contentColor = colorScheme.onError
                ),
                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                shape = ExpressivePillShape,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Clear Backup", fontFamily = ActiveAppFontFamily, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = ExpressivePillShape,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel", color = colorScheme.onSurfaceVariant, fontFamily = ActiveAppFontFamily, fontWeight = FontWeight.SemiBold)
            }
        },
        containerColor = colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(28.dp)
    )
}
