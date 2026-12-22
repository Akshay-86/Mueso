@file:Suppress("DEPRECATION")
package com.akshay.musicplayer.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import java.util.Locale
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akshay.musicplayer.data.backup.GoogleDriveBackupRepository
import com.akshay.musicplayer.domain.models.SupportedLanguages
import com.akshay.musicplayer.ui.components.ExpressiveIconBadge
import com.akshay.musicplayer.ui.components.LanguageBadge
import com.akshay.musicplayer.ui.components.LanguageSelectorBottomSheet
import com.akshay.musicplayer.ui.theme.ExpressiveClover4Shape
import com.akshay.musicplayer.ui.theme.ExpressiveCookie9Shape
import com.akshay.musicplayer.ui.theme.ExpressiveMotion
import com.akshay.musicplayer.ui.theme.ExpressivePillShape
import com.akshay.musicplayer.ui.theme.ExpressiveSoftBurstShape
import com.akshay.musicplayer.ui.theme.ExpressiveSquircleShape
import com.akshay.musicplayer.ui.theme.LocalAccentColor
import com.akshay.musicplayer.ui.theme.LocalIsPureBlack
import com.akshay.musicplayer.ui.theme.ThemePresets
import com.akshay.musicplayer.ui.theme.expressivePressScale
import com.akshay.musicplayer.ui.viewmodel.PlayerViewModel
import com.akshay.musicplayer.util.BatteryOptimizationHelper
import com.akshay.musicplayer.util.PermissionHelper
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.Lifecycle
import com.google.android.gms.auth.api.signin.GoogleSignIn
import java.text.SimpleDateFormat
import java.util.Date
import kotlinx.coroutines.launch

private val AccentOrange: Color
    @Composable
    get() = LocalAccentColor.current

private fun settingsOnColor(background: Color): Color =
    if (background.luminance() > 0.56f) Color(0xFF141218) else Color.White

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: PlayerViewModel,
    onBackClick: () -> Unit,
    onOpenListeningHistory: () -> Unit = {}
) {
    val context = LocalContext.current
    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val usePureBlack by viewModel.usePureBlack.collectAsState()
    val accentColorId by viewModel.accentColorId.collectAsState()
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

    val accentColor = LocalAccentColor.current
    val onAccentColor = settingsOnColor(accentColor)
    val isPureBlack = LocalIsPureBlack.current

    val bgColor = when {
        isPureBlack -> Color(0xFF000000)
        isDarkMode -> Color(0xFF0E0D11)
        else -> Color(0xFFF3F1F6)
    }
    val cardBg = when {
        isPureBlack -> Color(0xFF111114)
        isDarkMode -> Color(0xFF19181F)
        else -> Color(0xFFFFFFFF)
    }
    val tonalChipBg = when {
        isPureBlack -> Color(0xFF1E1E24)
        isDarkMode -> Color(0xFF26252F)
        else -> Color(0xFFECE9F1)
    }
    val textPrimary = when {
        isPureBlack -> Color.White
        isDarkMode -> Color(0xFFF6F4FA)
        else -> Color(0xFF1B1B1F)
    }
    val textSub = when {
        isPureBlack -> Color.White.copy(alpha = 0.66f)
        isDarkMode -> Color.White.copy(alpha = 0.64f)
        else -> Color(0xFF636169)
    }
    val dividerColor = when {
        isPureBlack -> Color.White.copy(alpha = 0.06f)
        isDarkMode -> Color.White.copy(alpha = 0.06f)
        else -> Color.Black.copy(alpha = 0.055f)
    }
    val cardCorner = 24.dp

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
            val account = task.getResult(com.google.android.gms.common.api.ApiException::class.java)
            val email = account?.email

            if (!email.isNullOrBlank()) {
                android.widget.Toast.makeText(context, "Verifying Google account $email...", android.widget.Toast.LENGTH_SHORT).show()
                viewModel.connectAndBackupGoogleAccount(context, email) { success, msg ->
                    if (success) {
                        viewModel.setGoogleAccount(account)
                        android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_LONG).show()
                    } else {
                        android.widget.Toast.makeText(context, "Backup failed: $msg", android.widget.Toast.LENGTH_LONG).show()
                    }
                }
            }
        } catch (_: com.google.android.gms.common.api.ApiException) {
            android.widget.Toast.makeText(context, "Sign-in cancelled", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.initGoogleDriveAccount(context)
    }

    val listState = rememberLazyListState()

    val appVersionName = remember(context) {
        try {
            val name = com.akshay.musicplayer.BuildConfig.VERSION_NAME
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
    androidx.activity.compose.BackHandler(enabled = showSpotifyImport) {
        showSpotifyImport = false
        viewModel.setSpotifyImportOpen(false)
    }
    androidx.activity.compose.BackHandler(enabled = showAboutPage) {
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
                        containerColor = accentColor.copy(alpha = 0.16f),
                        contentColor = accentColor,
                        shape = ExpressiveCookie9Shape,
                        size = 40.dp,
                        iconSize = 20.dp
                    )
                    Text(
                        "Restore Playlists from Cloud?",
                        color = textPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 19.sp,
                        letterSpacing = (-0.4).sp
                    )
                }
            },
            text = {
                Text(
                    "Restoring from Google Drive will merge cloud playlists with your local library. Any conflicting playlists will be updated to match the cloud version. Continue?",
                    color = textSub,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRestoreConfirmDialog = false
                        viewModel.performDriveRestore(context) { _, msg ->
                            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = onAccentColor
                    ),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                    shape = ExpressivePillShape,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Restore Now", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showRestoreConfirmDialog = false },
                    shape = ExpressivePillShape,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel", color = textSub, fontWeight = FontWeight.SemiBold)
                }
            },
            containerColor = cardBg,
            shape = RoundedCornerShape(28.dp)
        )
    }

    if (showClearBackupConfirmDialog) {
        ConfirmClearBackupDialog(
            isDarkMode = isDarkMode,
            onConfirm = {
                showClearBackupConfirmDialog = false
                viewModel.deleteBackup(context) { _, msg ->
                    android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
                }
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
            onDismiss = { showLanguageSheet = false }
        )
    }

    if (showResetGuestDialog) {
        val errorColor = Color(0xFFFF453A)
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
                        containerColor = errorColor.copy(alpha = 0.16f),
                        contentColor = errorColor,
                        shape = ExpressiveClover4Shape,
                        size = 40.dp,
                        iconSize = 20.dp
                    )
                    Text(
                        "Reset Guest Taste Profile?",
                        color = textPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 19.sp,
                        letterSpacing = (-0.4).sp
                    )
                }
            },
            text = {
                Text(
                    "This will wipe your anonymous guest token and clear recommendation history. Recommendations without sign-in will adapt anew. Continue?",
                    color = textSub,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetGuestDialog = false
                        viewModel.resetGuestPersonalization()
                        android.widget.Toast.makeText(context, "Guest taste profile reset", android.widget.Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = errorColor,
                        contentColor = Color.White
                    ),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                    shape = ExpressivePillShape,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Reset Profile", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showResetGuestDialog = false },
                    shape = ExpressivePillShape,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel", color = textSub, fontWeight = FontWeight.SemiBold)
                }
            },
            containerColor = cardBg,
            shape = RoundedCornerShape(28.dp)
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            "Settings",
                            color = textPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 24.sp,
                            letterSpacing = (-0.6).sp
                        )
                    },
                    navigationIcon = {
                        ExpressiveIconBadge(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            containerColor = tonalChipBg,
                            contentColor = textPrimary,
                            shape = ExpressiveSquircleShape,
                            size = 40.dp,
                            iconSize = 20.dp,
                            modifier = Modifier.padding(start = 8.dp),
                            onClick = onBackClick
                        )
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = bgColor)
                )
            },
            containerColor = bgColor
        ) { innerPadding ->
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 120.dp)
            ) {

                // ═══════════════════════════════════════════════════════════
                // 1. APPEARANCE & THEME
                // ═══════════════════════════════════════════════════════════
                item {
                    SettingsSectionHeader("Appearance & Interface", accentColor)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(cardCorner))
                            .background(cardBg)
                            .padding(vertical = 4.dp)
                    ) {
                        ThemeModeSelectorItem(
                            currentMode = themeMode,
                            isDarkMode = isDarkMode,
                            accentColor = accentColor,
                            onModeSelect = { viewModel.setThemeMode(it) }
                        )
                        HorizontalDivider(color = dividerColor)
                        SettingsToggleItem(
                            title = "Pure Black (AMOLED)",
                            subtitle = "Pitch black background for battery saving on OLED screens",
                            icon = Icons.Default.Contrast,
                            checked = usePureBlack,
                            isDarkMode = isDarkMode,
                            accentColor = accentColor,
                            onCheckedChange = { viewModel.setUsePureBlack(it) }
                        )
                        HorizontalDivider(color = dividerColor)
                        AccentColorPickerItem(
                            currentAccentId = accentColorId,
                            isDarkMode = isDarkMode,
                            onAccentSelect = { viewModel.setAccentColorId(it) }
                        )
                        HorizontalDivider(color = dividerColor)
                        PlayerLayoutStyleSection(
                            playerLayoutStyle = playerLayoutStyle,
                            isDarkMode = isDarkMode,
                            isPureBlack = isPureBlack,
                            accentColor = accentColor,
                            onSelectLayout = { target ->
                                if (target != playerLayoutStyle) {
                                    viewModel.setPlayerLayoutStyle(target)
                                }
                            }
                        )
                        HorizontalDivider(color = dividerColor)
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
                            isDarkMode = isDarkMode,
                            accentColor = accentColor,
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
                        HorizontalDivider(color = dividerColor)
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
                            isDarkMode = isDarkMode,
                            accentColor = accentColor,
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
                        HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 16.dp))
                        // Music & Content Language
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 60.dp)
                                .clickable { showLanguageSheet = true }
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
                                        .background(accentColor.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    LanguageBadge(
                                        script = SupportedLanguages.getNativeScript(preferredLanguage),
                                        size = 32.dp,
                                        fontSize = 14.sp,
                                        accentColor = accentColor
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Music & Content Language",
                                        color = textPrimary,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "$preferredLanguage (${SupportedLanguages.getNativeName(preferredLanguage)}) • Curates online library & lyrics",
                                        color = textSub,
                                        fontSize = 11.5.sp,
                                        lineHeight = 15.sp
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
                                        .background(accentColor.copy(alpha = 0.14f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = preferredLanguage,
                                        color = accentColor,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = textSub,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // ═══════════════════════════════════════════════════════════
                // 2. AUDIO & PLAYBACK ENGINE
                // ═══════════════════════════════════════════════════════════
                item {
                    SettingsSectionHeader("Audio & Playback", accentColor)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(cardCorner))
                            .background(cardBg)
                            .padding(vertical = 4.dp)
                    ) {
                        SettingsSelectorItem(
                            title = "Streaming Audio Quality",
                            subtitle = "Online playback bit rate",
                            icon = Icons.Default.GraphicEq,
                            currentValue = audioQuality,
                            options = listOf("High (320 kbps)", "Medium (160 kbps)", "Low (96 kbps)"),
                            isDarkMode = isDarkMode,
                            accentColor = accentColor,
                            onSelect = { viewModel.setAudioQuality(it) }
                        )
                        HorizontalDivider(color = dividerColor)
                        SettingsToggleItem(
                            title = "Synchronized Karaoke Lyrics",
                            subtitle = "Display real-time synchronized lyrics in player",
                            icon = Icons.Default.Lyrics,
                            checked = enableLyrics,
                            isDarkMode = isDarkMode,
                            accentColor = accentColor,
                            onCheckedChange = { viewModel.setEnableLyrics(it) }
                        )
                        HorizontalDivider(color = dividerColor)
                        SettingsToggleItem(
                            title = "Show Over Lockscreen",
                            subtitle = "Keep full player view available when phone is locked",
                            icon = Icons.Default.Lock,
                            checked = showOnLockscreen,
                            isDarkMode = isDarkMode,
                            accentColor = accentColor,
                            onCheckedChange = { viewModel.setShowOnLockscreen(it) }
                        )
                        HorizontalDivider(color = dividerColor)
                        SettingsToggleItem(
                            title = "High Refresh Rate (120Hz)",
                            subtitle = "Peak display refresh rate for ultra-smooth UI animations",
                            icon = Icons.Default.Bolt,
                            checked = highRefreshRate,
                            isDarkMode = isDarkMode,
                            accentColor = accentColor,
                            onCheckedChange = { viewModel.setHighRefreshRate(it) }
                        )
                        HorizontalDivider(color = dividerColor)
                        SettingsSelectorItem(
                            title = "Play Button Position",
                            subtitle = "Placement of playback control button",
                            icon = Icons.Default.PlayCircle,
                            currentValue = playButtonPosition,
                            options = listOf("Left", "Right", "Center"),
                            isDarkMode = isDarkMode,
                            accentColor = accentColor,
                            onSelect = { viewModel.setPlayButtonPosition(it) }
                        )
                    }
                }

                // ═══════════════════════════════════════════════════════════
                // PRIVACY & STREAMING
                // ═══════════════════════════════════════════════════════════
                item {
                    SettingsSectionHeader("Privacy & Streaming", accentColor)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(cardCorner))
                            .background(cardBg)
                            .padding(vertical = 4.dp)
                    ) {
                        SettingsToggleItem(
                            title = "Guest Taste Personalization",
                            subtitle = "Powers on-device listening personalization and sends best-effort anonymous YouTube Music playback signals when signed out.",
                            icon = Icons.Default.Tune,
                            checked = isGuestPersonalizationEnabled,
                            isDarkMode = isDarkMode,
                            accentColor = accentColor,
                            onCheckedChange = { viewModel.setGuestPersonalizationEnabled(it) }
                        )
                        HorizontalDivider(color = dividerColor)
                        SettingsClickableItem(
                            title = "Listening History",
                            subtitle = "View, manage, or clear tracks played on this device",
                            icon = Icons.Default.History,
                            isDarkMode = isDarkMode,
                            onClick = onOpenListeningHistory
                        )
                        HorizontalDivider(color = dividerColor)
                        SettingsClickableItem(
                            title = "Reset Guest Taste Profile",
                            subtitle = "Wipe anonymous guest token and reset recommendation profile",
                            icon = Icons.Default.Refresh,
                            isDarkMode = isDarkMode,
                            onClick = { showResetGuestDialog = true }
                        )
                    }
                }

                // ═══════════════════════════════════════════════════════════
                // 2. APP PERMISSIONS & SYSTEM ACCESS
                // ═══════════════════════════════════════════════════════════
                item {
                    SettingsSectionHeader("App Permissions & Access", accentColor)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(cardCorner))
                            .background(cardBg)
                            .padding(vertical = 4.dp)
                    ) {
                        // 1. Music & Audio Storage
                        SettingsPermissionItem(
                            title = "Music & Audio Files",
                            subtitle = if (isAudioGranted) "Granted • Access to local songs & downloads" else "Declined / Not Granted • Tap to allow storage access",
                            icon = Icons.Default.MusicNote,
                            isGranted = isAudioGranted,
                            grantedLabel = "GRANTED",
                            actionLabel = "GRANT",
                            isDarkMode = isDarkMode,
                            accentColor = accentColor,
                            onClick = {
                                if (isAudioGranted) {
                                    PermissionHelper.openAppSettings(context)
                                } else {
                                    audioPermissionLauncher.launch(PermissionHelper.getAudioPermission())
                                }
                            }
                        )
                        HorizontalDivider(color = dividerColor)

                        // 2. Lockscreen & Notifications
                        SettingsPermissionItem(
                            title = "Lockscreen & Notifications",
                            subtitle = if (isNotificationGranted) "Granted • Lockscreen controls & alerts enabled" else "Declined / Not Granted • Tap to enable playback controls",
                            icon = Icons.Default.Notifications,
                            isGranted = isNotificationGranted,
                            grantedLabel = "GRANTED",
                            actionLabel = "GRANT",
                            isDarkMode = isDarkMode,
                            accentColor = accentColor,
                            onClick = {
                                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                                    if (isNotificationGranted) {
                                        PermissionHelper.openNotificationSettings(context)
                                    } else {
                                        notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                } else {
                                    PermissionHelper.openNotificationSettings(context)
                                }
                            }
                        )
                        HorizontalDivider(color = dividerColor)

                        // 3. Background Playback
                        SettingsPermissionItem(
                            title = "Background Playback",
                            subtitle = if (isBatteryIgnored) "Unrestricted • Music stays playing when screen is locked" else "Optimized • Tap to allow unrestricted playback",
                            icon = Icons.Default.Bolt,
                            isGranted = isBatteryIgnored,
                            grantedLabel = "UNRESTRICTED",
                            actionLabel = "ALLOW",
                            isDarkMode = isDarkMode,
                            accentColor = accentColor,
                            onClick = {
                                BatteryOptimizationHelper.requestIgnoreBatteryOptimizations(context)
                            }
                        )
                    }
                }

                // ═══════════════════════════════════════════════════════════
                // 3. SMART SKIP (SPONSORBLOCK)
                // ═══════════════════════════════════════════════════════════
                item {
                    SettingsSectionHeader("Smart Skip (SponsorBlock)", accentColor)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(cardCorner))
                            .background(cardBg)
                            .padding(vertical = 4.dp)
                    ) {
                        SettingsToggleItem(
                            title = "Enable SponsorBlock",
                            subtitle = "Skip sponsored segments, self-promos, and non-music filler",
                            icon = Icons.Default.Shield,
                            checked = enableSponsorBlock,
                            isDarkMode = isDarkMode,
                            accentColor = accentColor,
                            onCheckedChange = { viewModel.setEnableSponsorBlock(it) }
                        )

                        AnimatedVisibility(visible = enableSponsorBlock) {
                            Column(modifier = Modifier.padding(start = 16.dp)) {
                                HorizontalDivider(color = dividerColor)
                                SettingsToggleItem(title = "Skip Sponsor Segments", subtitle = "Paid brand sponsorships", icon = Icons.Default.Shield, checked = skipSponsor, isDarkMode = isDarkMode, accentColor = accentColor, onCheckedChange = { viewModel.setSkipSponsor(it) })
                                HorizontalDivider(color = dividerColor)
                                SettingsToggleItem(title = "Skip Self-Promotion", subtitle = "Channel promos & merch", icon = Icons.Default.Campaign, checked = skipSelfPromo, isDarkMode = isDarkMode, accentColor = accentColor, onCheckedChange = { viewModel.setSkipSelfPromo(it) })
                                HorizontalDivider(color = dividerColor)
                                SettingsToggleItem(title = "Skip Interaction Prompts", subtitle = "Subscribe & like reminders", icon = Icons.Default.ThumbUp, checked = skipInteraction, isDarkMode = isDarkMode, accentColor = accentColor, onCheckedChange = { viewModel.setSkipInteraction(it) })
                                HorizontalDivider(color = dividerColor)
                                SettingsToggleItem(title = "Skip Intros & Outros", subtitle = "Non-music intro/outro video clips", icon = Icons.Default.MusicNote, checked = skipIntroOutro, isDarkMode = isDarkMode, accentColor = accentColor, onCheckedChange = { viewModel.setSkipIntroOutro(it) })
                                HorizontalDivider(color = dividerColor)
                                SettingsToggleItem(title = "Skip Non-Music Filler", subtitle = "Interludes & off-topic dialogue", icon = Icons.Default.ChatBubble, checked = skipNonMusicOffTopic, isDarkMode = isDarkMode, accentColor = accentColor, onCheckedChange = { viewModel.setSkipNonMusicOffTopic(it) })
                            }
                        }
                    }
                }

                // ═══════════════════════════════════════════════════════════
                // 4. DOWNLOADS & OFFLINE STORAGE
                // ═══════════════════════════════════════════════════════════
                item {
                    SettingsSectionHeader("Downloads & Storage", accentColor)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(cardCorner))
                            .background(cardBg)
                            .padding(vertical = 4.dp)
                    ) {
                        SettingsSelectorItem(
                            title = "Download Audio Quality",
                            subtitle = "Audio bit rate for offline tracks",
                            icon = Icons.Default.MusicNote,
                            currentValue = downloadQuality,
                            options = listOf("Highest (320 kbps)", "Standard (256 kbps)", "Medium (128 kbps)"),
                            isDarkMode = isDarkMode,
                            accentColor = accentColor,
                            onSelect = { viewModel.setDownloadQuality(it) }
                        )
                        HorizontalDivider(color = dividerColor)
                        SettingsFolderSelectorItem(
                            title = "Download Location",
                            subtitle = "Folder where downloaded tracks are saved",
                            icon = Icons.Default.Folder,
                            currentFolder = downloadFolder,
                            isDarkMode = isDarkMode,
                            onFolderSelect = { viewModel.setDownloadFolder(it) }
                        )
                        HorizontalDivider(color = dividerColor)
                        SettingsToggleItem(
                            title = "Embed Lyrics in Downloads",
                            subtitle = "Store synced lyrics in ID3 tags & save .lrc files",
                            icon = Icons.Default.Lyrics,
                            checked = embedLyricsInDownload,
                            isDarkMode = isDarkMode,
                            accentColor = accentColor,
                            onCheckedChange = { viewModel.setEmbedLyricsInDownload(it) }
                        )
                    }
                }

                // ═══════════════════════════════════════════════════════════
                // 5. CLOUD BACKUP & PLAYLISTS
                // ═══════════════════════════════════════════════════════════
                item {
                    SettingsSectionHeader("Cloud Backup & Playlists", accentColor)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(cardCorner))
                            .background(cardBg)
                            .padding(vertical = 4.dp)
                    ) {
                        // Google Drive Account Row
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
                                    containerColor = accentColor.copy(alpha = 0.16f),
                                    contentColor = accentColor,
                                    shape = ExpressiveCookie9Shape,
                                    size = 40.dp,
                                    iconSize = 20.dp
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = googleAccount?.displayName ?: googleAccountEmail ?: googleAccount?.email ?: "Google Drive",
                                        color = textPrimary,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (!googleAccountEmail.isNullOrBlank() || googleAccount != null) "Cloud backup connected" else "Sign in to backup playlists",
                                        color = textSub,
                                        fontSize = 11.5.sp
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            if (!googleAccountEmail.isNullOrBlank() || googleAccount != null) {
                                TextButton(
                                    onClick = { viewModel.signOutGoogle(context) },
                                    shape = ExpressivePillShape,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Sign Out", color = accentColor, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Button(
                                    onClick = {
                                        val repo = GoogleDriveBackupRepository(context)
                                        googleSignInLauncher.launch(repo.getSignInIntent(context))
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accentColor,
                                        contentColor = onAccentColor
                                    ),
                                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                                    shape = ExpressivePillShape,
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                                ) {
                                    Text("Sign In", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // Google Drive Connected Options
                        if (!googleAccountEmail.isNullOrBlank() || googleAccount != null) {
                            HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 16.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val lastTimeStr = if (lastBackupTimestamp > 0) {
                                    SimpleDateFormat("MMM dd • hh:mm a", Locale.getDefault()).format(Date(lastBackupTimestamp))
                                } else "Never"
                                val sizeStr = if (lastBackupSizeBytes > 0) {
                                    val kb = lastBackupSizeBytes / 1024.0
                                    if (kb < 1024) String.format(Locale.getDefault(), "%.1f KB", kb) else String.format(Locale.getDefault(), "%.2f MB", kb / 1024.0)
                                } else "0 KB"
                                val syncGreen = if (isDarkMode) Color(0xFF34D399) else Color(0xFF059669)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .clip(ExpressivePillShape)
                                            .background((if (hasUnbackedUpChanges) accentColor else syncGreen).copy(alpha = 0.14f))
                                            .padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(if (hasUnbackedUpChanges) accentColor else syncGreen)
                                        )
                                        Text(
                                            text = if (hasUnbackedUpChanges) "Pending Changes" else "Synced",
                                            color = if (hasUnbackedUpChanges) accentColor else syncGreen,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        "Last sync: $lastTimeStr • $sizeStr",
                                        color = textSub,
                                        fontSize = 11.sp,
                                        style = TextStyle(fontFeatureSettings = "tnum")
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            viewModel.performDriveBackup(context) { _, msg ->
                                                android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        enabled = !isBackupInProgress && !isRestoreInProgress,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = accentColor,
                                            contentColor = onAccentColor
                                        ),
                                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                                        shape = ExpressivePillShape,
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 48.dp),
                                        contentPadding = PaddingValues(vertical = 10.dp)
                                    ) {
                                        if (isBackupInProgress) {
                                            CircularProgressIndicator(color = onAccentColor, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }
                                        Text("Backup Now", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    }

                                    Button(
                                        onClick = {
                                            showRestoreConfirmDialog = true
                                        },
                                        enabled = !isBackupInProgress && !isRestoreInProgress,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = tonalChipBg,
                                            contentColor = textPrimary
                                        ),
                                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                                        shape = ExpressivePillShape,
                                        modifier = Modifier
                                            .weight(1f)
                                            .defaultMinSize(minHeight = 48.dp),
                                        contentPadding = PaddingValues(vertical = 10.dp)
                                    ) {
                                        if (isRestoreInProgress) {
                                            CircularProgressIndicator(color = accentColor, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }
                                        Text("Restore", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Button(
                                    onClick = {
                                        showClearBackupConfirmDialog = true
                                    },
                                    enabled = !isBackupInProgress && !isRestoreInProgress,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFFF453A).copy(alpha = if (isDarkMode) 0.16f else 0.12f),
                                        contentColor = Color(0xFFFF453A)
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
                                    Text("Clear Cloud Backup", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 16.dp))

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
                                            if (success) {
                                                android.widget.Toast.makeText(context, "Playlists imported successfully!", android.widget.Toast.LENGTH_SHORT).show()
                                            } else {
                                                android.widget.Toast.makeText(context, "Invalid JSON playlist format", android.widget.Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    } catch (_: Exception) {
                                        android.widget.Toast.makeText(context, "Failed to read file", android.widget.Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        }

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
                                    containerColor = tonalChipBg,
                                    contentColor = textPrimary,
                                    shape = ExpressiveSquircleShape,
                                    size = 40.dp,
                                    iconSize = 20.dp
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("Local JSON Playlists", color = textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                                    Text("Export or restore playlists locally", color = textSub, fontSize = 11.5.sp)
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(
                                    onClick = {
                                        coroutineScope.launch {
                                            val path = viewModel.exportPlaylistsToJson(context)
                                            if (path != null) {
                                                android.widget.Toast.makeText(context, "Exported JSON to Downloads!", android.widget.Toast.LENGTH_LONG).show()
                                            } else {
                                                android.widget.Toast.makeText(context, "Export failed", android.widget.Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = tonalChipBg,
                                        contentColor = textPrimary
                                    ),
                                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                                    shape = ExpressivePillShape,
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("Export", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = { jsonPickerLauncher.launch("*/*") },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accentColor.copy(alpha = 0.16f),
                                        contentColor = accentColor
                                    ),
                                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                                    shape = ExpressivePillShape,
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("Import", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 16.dp))

                        // Spotify Import Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 60.dp)
                                .clickable {
                                    showSpotifyImport = true
                                    viewModel.setSpotifyImportOpen(true)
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
                                    imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                                    contentDescription = null,
                                    containerColor = Color(0xFF1DB954).copy(alpha = 0.16f),
                                    contentColor = Color(0xFF1DB954),
                                    shape = ExpressiveClover4Shape,
                                    size = 40.dp,
                                    iconSize = 20.dp
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("Import from Spotify", color = textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                                    Text("Import public Spotify playlist via link", color = textSub, fontSize = 11.5.sp)
                                }
                            }
                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = textSub, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // ═══════════════════════════════════════════════════════════
                // 6. ABOUT & APP UPDATES
                // ═══════════════════════════════════════════════════════════
                item {
                    val isCheckingUpdate by viewModel.isCheckingUpdate.collectAsState()
                    val updateInfo by viewModel.updateInfo.collectAsState()
                    val updateDownloadProgress by viewModel.updateDownloadProgress.collectAsState()
                    val updateStatusMessage by viewModel.updateStatusMessage.collectAsState()
                    val isUpdateDownloaded by viewModel.isUpdateDownloaded.collectAsState()
                    var isNotesExpanded by remember { mutableStateOf(false) }

                    SettingsSectionHeader("About & Updates", accentColor)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(cardCorner))
                            .background(cardBg)
                            .padding(vertical = 4.dp)
                    ) {
                        // Check for Updates Row
                        val updateGreen = if (isDarkMode) Color(0xFF34D399) else Color(0xFF16A34A)
                        val isGreenAction = isUpdateDownloaded || updateInfo?.isNewVersionAvailable == true
                        val updateBtnBg = if (isGreenAction) updateGreen else accentColor
                        val updateBtnInk = settingsOnColor(updateBtnBg)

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
                                    containerColor = accentColor.copy(alpha = 0.16f),
                                    contentColor = accentColor,
                                    shape = ExpressiveSoftBurstShape,
                                    size = 40.dp,
                                    iconSize = 20.dp
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("Check for Updates", color = textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = updateStatusMessage ?: "Version $appVersionName",
                                        color = textSub,
                                        fontSize = 11.5.sp,
                                        style = TextStyle(fontFeatureSettings = "tnum")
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
                                    CircularProgressIndicator(color = updateBtnInk, modifier = Modifier.size(13.dp), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Checking...", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                } else if (updateDownloadProgress != null) {
                                    Text(
                                        "${(updateDownloadProgress!! * 100).toInt()}%",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        style = TextStyle(fontFeatureSettings = "tnum")
                                    )
                                } else if (isUpdateDownloaded) {
                                    Icon(Icons.Default.SystemUpdate, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Install", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                } else if (updateInfo?.isNewVersionAvailable == true) {
                                    Icon(Icons.Default.DownloadForOffline, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Download", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                } else {
                                    Text("Check", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // Update Available Banner
                        if (updateInfo?.isNewVersionAvailable == true) {
                            HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 16.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.NewReleases, contentDescription = null, tint = updateGreen, modifier = Modifier.size(18.dp))
                                    Text("Update Available: ${updateInfo!!.tagName}", color = updateGreen, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                }

                                if (!updateInfo!!.releaseNotes.isNullOrBlank()) {
                                    val notesScrollState = rememberScrollState()
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(tonalChipBg)
                                            .padding(12.dp)
                                    ) {
                                        Text(
                                            text = "What's New in ${updateInfo!!.tagName}:",
                                            color = textPrimary,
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
                                                color = textSub,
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
                                                color = accentColor,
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
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Downloading update...", color = textSub, fontSize = 11.5.sp)
                                            Text(
                                                "${(prog * 100).toInt()}%",
                                                color = accentColor,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                style = TextStyle(fontFeatureSettings = "tnum")
                                            )
                                        }
                                        LinearProgressIndicator(
                                            progress = { prog },
                                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(ExpressivePillShape),
                                            color = accentColor,
                                            trackColor = tonalChipBg
                                        )
                                    }
                                } else if (isUpdateDownloaded) {
                                    Button(
                                        onClick = { viewModel.installDownloadedUpdate(context) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = updateGreen,
                                            contentColor = settingsOnColor(updateGreen)
                                        ),
                                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                                        shape = ExpressivePillShape,
                                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                                        contentPadding = PaddingValues(vertical = 10.dp)
                                    ) {
                                        Icon(Icons.Default.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Install Update", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    }
                                } else {
                                    Button(
                                        onClick = { viewModel.downloadUpdate(context) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = updateGreen,
                                            contentColor = settingsOnColor(updateGreen)
                                        ),
                                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                                        shape = ExpressivePillShape,
                                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
                                        contentPadding = PaddingValues(vertical = 10.dp)
                                    ) {
                                        Icon(Icons.Default.DownloadForOffline, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        val sizeStr = updateInfo!!.apkSizeString?.let { " ($it)" } ?: ""
                                        Text("Download Update$sizeStr", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = dividerColor)

                        // About Mueso Row
                        SettingsClickableItem(
                            title = "About Mueso",
                            subtitle = "Features, credits, architecture & specs",
                            icon = Icons.Default.Info,
                            isDarkMode = isDarkMode,
                            onClick = { showAboutPage = true }
                        )
                    }
                }

                // ═══════════════════════════════════════════════════════════
                // EXPERIMENTAL FEATURES (COLLAPSIBLE AT BOTTOM)
                // ═══════════════════════════════════════════════════════════
                item {
                    var isExperimentalExpanded by remember { mutableStateOf(false) }

                    SettingsSectionHeader("Experimental Features", accentColor)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(cardCorner))
                            .background(cardBg)
                            .padding(vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 64.dp)
                                .clickable { isExperimentalExpanded = !isExperimentalExpanded }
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
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = null,
                                    containerColor = accentColor.copy(alpha = 0.16f),
                                    contentColor = accentColor,
                                    shape = ExpressiveSoftBurstShape,
                                    size = 40.dp,
                                    iconSize = 20.dp
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        "Experimental Audio & DSP",
                                        color = textPrimary,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = if (isExperimentalExpanded) "Tap to collapse" else "Equalizer, Bit-Perfect, Studio Clarity & Crossfade",
                                        color = textSub,
                                        fontSize = 11.5.sp
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (isExperimentalExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = if (isExperimentalExpanded) "Collapse" else "Expand",
                                tint = textSub,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        AnimatedVisibility(visible = isExperimentalExpanded) {
                            Column {
                                HorizontalDivider(color = dividerColor)
                                SettingsClickableItem(
                                    title = "Equalizer & Audio DSP",
                                    subtitle = "Hardware multi-band EQ, bass boost & acoustic presets",
                                    icon = Icons.Default.Tune,
                                    isDarkMode = isDarkMode,
                                    onClick = { showEqualizerSheet = true }
                                )
                                HorizontalDivider(color = dividerColor)
                                SettingsToggleItem(
                                    title = "Bit-Perfect Mode",
                                    subtitle = "Bypass all DSP for pure PCM bitstream to external USB DACs",
                                    icon = Icons.Default.Headphones,
                                    checked = isBitPerfectEnabled,
                                    isDarkMode = isDarkMode,
                                    accentColor = accentColor,
                                    onCheckedChange = { viewModel.setBitPerfectEnabled(it) }
                                )
                                HorizontalDivider(color = dividerColor)
                                SettingsToggleItem(
                                    title = "Studio Master Clarity",
                                    subtitle = "Acoustic high-shelf excitation (+2.5dB air curve) for vocals",
                                    icon = Icons.Default.Speed,
                                    checked = isStudioMasterClarityEnabled,
                                    isDarkMode = isDarkMode,
                                    accentColor = accentColor,
                                    onCheckedChange = { viewModel.setStudioMasterClarityEnabled(it) }
                                )
                                HorizontalDivider(color = dividerColor)
                                SettingsToggleItem(
                                    title = "Audio Crossfade",
                                    subtitle = if (crossfadeEnabled) "${crossfadeSeconds}s smooth transition between tracks" else "Gapless track playback",
                                    icon = Icons.Default.Shuffle,
                                    checked = crossfadeEnabled,
                                    isDarkMode = isDarkMode,
                                    accentColor = accentColor,
                                    onCheckedChange = { viewModel.setCrossfadeEnabled(it) }
                                )
                                AnimatedVisibility(visible = crossfadeEnabled) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("Transition Duration", color = textSub, fontSize = 12.sp)
                                            Text(
                                                "${crossfadeSeconds}s",
                                                color = accentColor,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                style = TextStyle(fontFeatureSettings = "tnum")
                                            )
                                        }
                                        Slider(
                                            value = crossfadeSeconds.toFloat(),
                                            onValueChange = { viewModel.setCrossfadeSeconds(it.toInt()) },
                                            valueRange = 1f..12f,
                                            steps = 10,
                                            colors = SliderDefaults.colors(
                                                thumbColor = accentColor,
                                                activeTrackColor = accentColor,
                                                inactiveTrackColor = if (isDarkMode) Color.White.copy(alpha = 0.1f) else Color.Black.copy(alpha = 0.08f)
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // ═══════════════════════════════════════════════════════════
                // 7. DEVELOPER & MAINTENANCE
                // ═══════════════════════════════════════════════════════════
                item {
                    val isCheckingPreBuild by viewModel.isCheckingPreBuild.collectAsState()
                    val preBuildUpdateInfo by viewModel.preBuildUpdateInfo.collectAsState()
                    val preBuildDownloadProgress by viewModel.preBuildDownloadProgress.collectAsState()
                    val preBuildStatusMessage by viewModel.preBuildStatusMessage.collectAsState()
                    val isPreBuildDownloaded by viewModel.isPreBuildDownloaded.collectAsState()
                    var isPreBuildNotesExpanded by remember { mutableStateOf(false) }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AnimatedVisibility(visible = showPreBuildOption) {
                            val preBuildGreen = if (isDarkMode) Color(0xFF34D399) else Color(0xFF16A34A)
                            val preBuildBtnBg = if (isPreBuildDownloaded) preBuildGreen else accentColor
                            val preBuildBtnInk = settingsOnColor(preBuildBtnBg)

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(24.dp))
                                    .background(cardBg)
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    "Developer Pre-Builds",
                                    color = accentColor,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.3).sp
                                )
                                Text(
                                    text = preBuildStatusMessage ?: "Install testing release from GitHub tag 'Pre_Builds'",
                                    color = textSub,
                                    fontSize = 11.5.sp
                                )

                                if (!preBuildUpdateInfo?.releaseNotes.isNullOrBlank()) {
                                    val preBuildScrollState = rememberScrollState()
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(tonalChipBg)
                                            .padding(12.dp)
                                    ) {
                                        Text(
                                            text = "Pre-Build Details:",
                                            color = textPrimary,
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
                                                color = textSub,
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
                                                color = accentColor,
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
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Downloading Pre-Build...", color = textSub, fontSize = 11.5.sp)
                                            Text(
                                                "${(prog * 100).toInt()}%",
                                                color = accentColor,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                style = TextStyle(fontFeatureSettings = "tnum")
                                            )
                                        }
                                        LinearProgressIndicator(
                                            progress = { prog },
                                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(ExpressivePillShape),
                                            color = accentColor,
                                            trackColor = tonalChipBg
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
                                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        if (isCheckingPreBuild) {
                                            CircularProgressIndicator(color = preBuildBtnInk, modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Checking Pre-Build...", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                        } else if (isPreBuildDownloaded) {
                                            Icon(Icons.Default.SystemUpdate, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Install Pre-Build", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                        } else if (preBuildUpdateInfo?.isNewVersionAvailable == true) {
                                            Icon(Icons.Default.DownloadForOffline, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            val sizeStr = preBuildUpdateInfo?.apkSizeString?.let { " ($it)" } ?: ""
                                            Text("Download Pre-Build$sizeStr", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                        } else {
                                            Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Check for Pre-Build", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .clip(ExpressivePillShape)
                                .background(cardBg)
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onTap = { viewModel.forceRefreshAll(context) },
                                        onLongPress = {
                                            showPreBuildOption = !showPreBuildOption
                                            val status = if (showPreBuildOption) "Pre-Build Developer Mode Enabled" else "Pre-Build Developer Mode Disabled"
                                            android.widget.Toast.makeText(context, status, android.widget.Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                }
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
                                Text("Rescan Songs & Refresh Library", color = textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Text(
                            text = "Mueso Player $appVersionName • Open Source MIT",
                            color = textSub.copy(alpha = 0.72f),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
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
            com.akshay.musicplayer.ui.components.EqualizerBottomSheet(
                effectsController = viewModel.audioEffectsController,
                isDarkMode = isDarkMode,
                onDismiss = { showEqualizerSheet = false }
            )
        }
    }
}

// ═══════════════════════════════════════════════════════════════════════════
// COMPACT REUSABLE SETTINGS COMPONENTS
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
private fun SettingsSectionHeader(
    title: String,
    color: Color = AccentOrange
) {
    Text(
        text = title,
        color = color,
        fontSize = 14.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.3).sp,
        modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
    )
}

@Composable
private fun SettingsClickableItem(
    title: String,
    subtitle: String? = null,
    icon: ImageVector,
    isDarkMode: Boolean,
    onClick: () -> Unit
) {
    val accentColor = LocalAccentColor.current
    val textPrimary = if (isDarkMode) Color(0xFFF6F4FA) else Color(0xFF1B1B1F)
    val textSub = if (isDarkMode) Color.White.copy(alpha = 0.64f) else Color(0xFF636169)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 60.dp)
            .clickable(onClick = onClick)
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
                containerColor = accentColor.copy(alpha = if (isDarkMode) 0.16f else 0.12f),
                contentColor = accentColor,
                shape = settingsBadgeShapeFor(icon),
                size = 40.dp,
                iconSize = 20.dp
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    color = textPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                if (subtitle != null) {
                    Text(text = subtitle, color = textSub, fontSize = 11.5.sp, lineHeight = 15.sp)
                }
            }
        }
        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = textSub,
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
    isDarkMode: Boolean,
    accentColor: Color = AccentOrange,
    onCheckedChange: (Boolean) -> Unit
) {
    val textPrimary = if (isDarkMode) Color(0xFFF6F4FA) else Color(0xFF1B1B1F)
    val textSub = if (isDarkMode) Color.White.copy(alpha = 0.64f) else Color(0xFF636169)
    val onAccentColor = settingsOnColor(accentColor)

    val badgeContainer by animateColorAsState(
        targetValue = if (checked) accentColor.copy(alpha = if (isDarkMode) 0.22f else 0.16f)
        else if (isDarkMode) Color(0xFF26252F) else Color(0xFFECE9F1),
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "badgeContainer"
    )
    val iconTint by animateColorAsState(
        targetValue = if (checked) accentColor else textSub,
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
            .defaultMinSize(minHeight = 60.dp)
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
                Text(title, color = textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = textSub, fontSize = 11.5.sp, lineHeight = 15.sp)
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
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
                            tint = accentColor
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = null,
                            modifier = Modifier.size(SwitchDefaults.IconSize),
                            tint = if (isDarkMode) Color(0xFF26252F) else Color(0xFF636169)
                        )
                    }
                }
            },
            colors = SwitchDefaults.colors(
                checkedThumbColor = onAccentColor,
                checkedTrackColor = accentColor,
                checkedBorderColor = Color.Transparent,
                uncheckedThumbColor = if (isDarkMode) Color(0xFFE0DDE6) else Color.White,
                uncheckedTrackColor = if (isDarkMode) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.14f),
                uncheckedBorderColor = Color.Transparent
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
    isDarkMode: Boolean,
    accentColor: Color = AccentOrange,
    onSelect: (String) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    val isPureBlack = LocalIsPureBlack.current
    val textPrimary = if (isDarkMode) Color(0xFFF6F4FA) else Color(0xFF1B1B1F)
    val textSub = if (isDarkMode) Color.White.copy(alpha = 0.64f) else Color(0xFF636169)
    val tonalChipBg = if (isPureBlack) Color(0xFF1E1E24) else if (isDarkMode) Color(0xFF26252F) else Color(0xFFECE9F1)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 60.dp)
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
                containerColor = accentColor.copy(alpha = if (isDarkMode) 0.16f else 0.12f),
                contentColor = accentColor,
                shape = settingsBadgeShapeFor(icon),
                size = 40.dp,
                iconSize = 20.dp
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, color = textSub, fontSize = 11.5.sp, lineHeight = 15.sp)
                }
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(ExpressivePillShape)
                    .background(tonalChipBg)
                    .padding(horizontal = 11.dp, vertical = 5.dp)
            ) {
                Text(
                    text = currentValue,
                    color = accentColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = textSub,
                modifier = Modifier.size(16.dp)
            )
        }
    }

    if (showDialog) {
        val dialogBg = if (isPureBlack) Color(0xFF111114) else if (isDarkMode) Color(0xFF1B1A22) else Color.White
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
                        containerColor = accentColor.copy(alpha = 0.16f),
                        contentColor = accentColor,
                        shape = settingsBadgeShapeFor(icon),
                        size = 40.dp,
                        iconSize = 20.dp
                    )
                    Text(
                        text = title,
                        color = textPrimary,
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
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    options.forEach { option ->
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
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isSelected) accentColor.copy(alpha = if (isDarkMode) 0.20f else 0.14f) else tonalChipBg.copy(alpha = 0.45f))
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
                                color = if (isSelected) accentColor else textPrimary,
                                fontSize = 14.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(accentColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected",
                                        tint = settingsOnColor(accentColor),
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
                    Text("Cancel", color = textSub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            },
            containerColor = dialogBg,
            shape = RoundedCornerShape(28.dp)
        )
    }
}

@Composable
private fun PlayerLayoutStyleSection(
    playerLayoutStyle: String,
    isDarkMode: Boolean,
    isPureBlack: Boolean,
    accentColor: Color,
    onSelectLayout: (String) -> Unit
) {
    val textPrimary = if (isDarkMode) Color(0xFFF6F4FA) else Color(0xFF1B1B1F)
    val textSub = if (isDarkMode) Color.White.copy(alpha = 0.64f) else Color(0xFF636169)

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
                    containerColor = accentColor.copy(alpha = if (isDarkMode) 0.18f else 0.14f),
                    contentColor = accentColor,
                    shape = ExpressiveCookie9Shape,
                    size = 40.dp,
                    iconSize = 20.dp
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Player Layout Style",
                        color = textPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Choose your playback interface",
                        color = textSub,
                        fontSize = 11.5.sp
                    )
                }
            }
            val activeBadge = when (playerLayoutStyle) {
                "classic" -> "Classic Player"
                "dual" -> "Dual Realm"
                else -> "Reel Swiper"
            }
            Box(
                modifier = Modifier
                    .clip(ExpressivePillShape)
                    .background(accentColor.copy(alpha = 0.14f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = activeBadge,
                    color = accentColor,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }

        // 2 Primary Layout Options in a Row (weight 1f each)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Card 1: Reel Swiper
            PrimaryLayoutCard(
                title = "Reel Swiper",
                subtitle = "Full-screen vertical swipe player",
                icon = Icons.Default.ViewCarousel,
                badgeShape = ExpressiveCookie9Shape,
                isSelected = isReelSwiperActive,
                isDarkMode = isDarkMode,
                isPureBlack = isPureBlack,
                accentColor = accentColor,
                modifier = Modifier.weight(1f),
                onClick = {
                    if (playerLayoutStyle != "reels") {
                        onSelectLayout("reels")
                    }
                }
            )

            // Card 2: Classic Player
            PrimaryLayoutCard(
                title = "Classic Player",
                subtitle = "Bottom docked mini-player",
                icon = Icons.Default.Dashboard,
                badgeShape = ExpressiveSoftBurstShape,
                isSelected = isClassicActive,
                isDarkMode = isDarkMode,
                isPureBlack = isPureBlack,
                accentColor = accentColor,
                modifier = Modifier.weight(1f),
                onClick = {
                    if (playerLayoutStyle != "classic") {
                        onSelectLayout("classic")
                    }
                }
            )
        }

        // Animated Dual Realm Mode toggle directly underneath
        AnimatedVisibility(
            visible = playerLayoutStyle != "classic",
            enter = fadeIn(ExpressiveMotion.effectsSpring()) + expandVertically(ExpressiveMotion.spatialSpring()),
            exit = fadeOut(ExpressiveMotion.effectsSpring()) + shrinkVertically(ExpressiveMotion.spatialSpring())
        ) {
            DualRealmToggleSettingCard(
                isEnabled = playerLayoutStyle == "dual",
                isDarkMode = isDarkMode,
                isPureBlack = isPureBlack,
                accentColor = accentColor,
                onToggle = { enabled ->
                    onSelectLayout(if (enabled) "dual" else "reels")
                }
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
    isDarkMode: Boolean,
    isPureBlack: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val textPrimary = if (isDarkMode) Color(0xFFF6F4FA) else Color(0xFF1B1B1F)
    val textSub = if (isDarkMode) Color.White.copy(alpha = 0.64f) else Color(0xFF636169)
    val onAccentColor = settingsOnColor(accentColor)
    val tonalSubtle = if (isPureBlack && isDarkMode) Color(0xFF1C1C22)
    else if (isDarkMode) Color(0xFF24232D)
    else Color(0xFFECE9F1)

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val animatedBg by animateColorAsState(
        targetValue = if (isSelected) accentColor.copy(alpha = if (isDarkMode) 0.22f else 0.16f) else tonalSubtle.copy(alpha = if (isDarkMode) 0.85f else 0.72f),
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
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExpressiveIconBadge(
                    imageVector = icon,
                    contentDescription = null,
                    containerColor = if (isSelected) accentColor else tonalSubtle,
                    contentColor = if (isSelected) onAccentColor else textSub,
                    shape = badgeShape,
                    size = 38.dp,
                    iconSize = 19.dp
                )

                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) accentColor else if (isDarkMode) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = onAccentColor,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    color = textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.2).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = textSub,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DualRealmToggleSettingCard(
    isEnabled: Boolean,
    isDarkMode: Boolean,
    isPureBlack: Boolean,
    accentColor: Color,
    onToggle: (Boolean) -> Unit
) {
    val textPrimary = if (isDarkMode) Color(0xFFF6F4FA) else Color(0xFF1B1B1F)
    val textSub = if (isDarkMode) Color.White.copy(alpha = 0.64f) else Color(0xFF636169)
    val onAccentColor = settingsOnColor(accentColor)
    val tonalSubtle = if (isPureBlack && isDarkMode) Color(0xFF1C1C22)
    else if (isDarkMode) Color(0xFF24232D)
    else Color(0xFFECE9F1)

    val animatedBg by animateColorAsState(
        targetValue = if (isEnabled) accentColor.copy(alpha = if (isDarkMode) 0.16f else 0.12f) else tonalSubtle.copy(alpha = if (isDarkMode) 0.85f else 0.72f),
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
            containerColor = if (isEnabled) accentColor else tonalSubtle,
            contentColor = if (isEnabled) onAccentColor else textSub,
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
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Dual Realm Mode",
                    color = textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                if (isEnabled) {
                    Box(
                        modifier = Modifier
                            .clip(ExpressivePillShape)
                            .background(accentColor.copy(alpha = 0.20f))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "4-Page Swipe",
                            color = accentColor,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Text(
                text = "Separate offline & online decks with 4-page swipe",
                color = textSub,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Switch(
            checked = isEnabled,
            onCheckedChange = { onToggle(it) },
            colors = SwitchDefaults.colors(
                checkedThumbColor = onAccentColor,
                checkedTrackColor = accentColor,
                checkedBorderColor = Color.Transparent,
                uncheckedThumbColor = if (isDarkMode) Color.LightGray else Color.White,
                uncheckedTrackColor = if (isDarkMode) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.14f),
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

@Composable
private fun ThemeModeSelectorItem(
    currentMode: String,
    isDarkMode: Boolean,
    accentColor: Color,
    onModeSelect: (String) -> Unit
) {
    val isPureBlack = LocalIsPureBlack.current
    val textPrimary = if (isDarkMode) Color(0xFFF6F4FA) else Color(0xFF1B1B1F)
    val textSub = if (isDarkMode) Color.White.copy(alpha = 0.64f) else Color(0xFF636169)
    val onAccentColor = settingsOnColor(accentColor)
    val containerBg = if (isPureBlack) Color(0xFF1C1C22) else if (isDarkMode) Color(0xFF24232D) else Color(0xFFECE9F1)

    val modes = listOf(
        Triple(com.akshay.musicplayer.ui.theme.ThemeMode.SYSTEM.id, "System", Icons.Default.BrightnessAuto),
        Triple(com.akshay.musicplayer.ui.theme.ThemeMode.DARK.id, "Dark", Icons.Default.DarkMode),
        Triple(com.akshay.musicplayer.ui.theme.ThemeMode.LIGHT.id, "Light", Icons.Default.LightMode)
    )

    val effectiveMode = when {
        currentMode.equals("system", ignoreCase = true) -> "system"
        currentMode.equals("light", ignoreCase = true) -> "light"
        else -> "dark"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ExpressiveIconBadge(
                imageVector = Icons.Default.Palette,
                contentDescription = null,
                containerColor = accentColor.copy(alpha = if (isDarkMode) 0.18f else 0.14f),
                contentColor = accentColor,
                shape = ExpressiveSquircleShape,
                size = 40.dp,
                iconSize = 20.dp
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("App Theme", color = textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                Text("Select theme color mode", color = textSub, fontSize = 11.5.sp)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(ExpressivePillShape)
                .background(containerBg)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            modes.forEach { (id, label, icon) ->
                val isSelected = effectiveMode.equals(id, ignoreCase = true)
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) accentColor else Color.Transparent,
                    animationSpec = ExpressiveMotion.effectsSpring(),
                    label = "themeModeBg"
                )
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) onAccentColor else textSub,
                    animationSpec = ExpressiveMotion.effectsSpring(),
                    label = "themeModeText"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 44.dp)
                        .clip(ExpressivePillShape)
                        .background(bgColor)
                        .clickable { onModeSelect(id) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(16.dp))
                        Text(
                            text = label,
                            color = contentColor,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AccentColorPickerItem(
    currentAccentId: String,
    isDarkMode: Boolean,
    onAccentSelect: (String) -> Unit
) {
    val textPrimary = if (isDarkMode) Color(0xFFF6F4FA) else Color(0xFF1B1B1F)
    val textSub = if (isDarkMode) Color.White.copy(alpha = 0.64f) else Color(0xFF636169)
    val activeAccent = LocalAccentColor.current
    val isPureBlack = LocalIsPureBlack.current
    val tonalChipBg = if (isPureBlack) Color(0xFF1E1E24) else if (isDarkMode) Color(0xFF26252F) else Color(0xFFECE9F1)
    val isCustomSelected = currentAccentId.startsWith("custom_")
    var showCustomDialog by remember { mutableStateOf(false) }

    if (showCustomDialog) {
        CustomColorPickerDialog(
            initialColorHex = if (isCustomSelected) currentAccentId.removePrefix("custom_") else "FF512F",
            isDarkMode = isDarkMode,
            onDismiss = { showCustomDialog = false },
            onColorSelected = { newId ->
                onAccentSelect(newId)
            }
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
                    containerColor = activeAccent.copy(alpha = if (isDarkMode) 0.18f else 0.14f),
                    contentColor = activeAccent,
                    shape = ExpressiveSoftBurstShape,
                    size = 40.dp,
                    iconSize = 20.dp
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Accent Color Palette", color = textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                    Text("Highlight color across the player", color = textSub, fontSize = 11.5.sp)
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            val activeName = ThemePresets.getPalette(currentAccentId).name
            Box(
                modifier = Modifier
                    .clip(ExpressivePillShape)
                    .background(activeAccent.copy(alpha = 0.14f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(activeName, color = activeAccent, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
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
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .background(customPalette.primary)
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .background(customPalette.secondary)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.45f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = "Custom",
                            color = activeAccent,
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
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(palette.primary)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .background(palette.secondary)
                            )
                        }
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.45f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = palette.name,
                        color = if (isSelected) activeAccent else textSub,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Custom Color Option Button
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
                            .background(tonalChipBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Custom Color",
                            tint = activeAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = "Custom",
                        color = textSub,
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
    isDarkMode: Boolean,
    onDismiss: () -> Unit,
    onColorSelected: (String) -> Unit
) {
    val isPureBlack = LocalIsPureBlack.current
    val textPrimary = if (isDarkMode) Color.White else Color(0xFF1D1D1F)
    val textSub = if (isDarkMode) Color.White.copy(alpha = 0.6f) else Color(0xFF6E6E73)

    val cleanInitial = initialColorHex.removePrefix("custom_").removePrefix("#").take(6)
    val initialInt = try {
        cleanInitial.toLong(16).toInt()
    } catch (_: Exception) {
        0xFF512F
    }

    var red by remember { mutableFloatStateOf(android.graphics.Color.red(initialInt).toFloat()) }
    var green by remember { mutableFloatStateOf(android.graphics.Color.green(initialInt).toFloat()) }
    var blue by remember { mutableFloatStateOf(android.graphics.Color.blue(initialInt).toFloat()) }

    val currentColorInt = android.graphics.Color.rgb(red.toInt().coerceIn(0, 255), green.toInt().coerceIn(0, 255), blue.toInt().coerceIn(0, 255))
    val currentColor = Color(currentColorInt)
    val currentHex = String.format(Locale.US, "%02X%02X%02X", red.toInt().coerceIn(0, 255), green.toInt().coerceIn(0, 255), blue.toInt().coerceIn(0, 255))

    var hexInputText by remember { mutableStateOf(currentHex) }

    val quickColors = listOf(
        Color(0xFFFF1744), Color(0xFFFF4081), Color(0xFFE040FB), Color(0xFF7C4DFF),
        Color(0xFF536DFE), Color(0xFF448AFF), Color(0xFF00E5FF), Color(0xFF1DE9B6),
        Color(0xFF00E676), Color(0xFF76FF03), Color(0xFFFFEA00), Color(0xFFFF9100),
        Color(0xFFFF3D00), Color(0xFF8D6E63), Color(0xFFB0BEC5), Color(0xFFFF6D00)
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = if (isPureBlack) Color(0xFF111114) else if (isDarkMode) Color(0xFF1B1A22) else Color.White,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ExpressiveIconBadge(
                    imageVector = Icons.Default.Palette,
                    contentDescription = null,
                    containerColor = currentColor.copy(alpha = 0.18f),
                    contentColor = currentColor,
                    shape = ExpressiveCookie9Shape,
                    size = 40.dp,
                    iconSize = 20.dp
                )
                Text(
                    "Custom Accent Color",
                    color = textPrimary,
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
                    val luminance = (red * 0.299 + green * 0.587 + blue * 0.114)
                    Text(
                        text = "#$currentHex",
                        color = if (luminance > 160) Color(0xFF141218) else Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }

                Text("Quick Swatches", color = textSub, fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
                                    hexInputText = String.format(Locale.US, "%02X%02X%02X", red.toInt().coerceIn(0, 255), green.toInt().coerceIn(0, 255), blue.toInt().coerceIn(0, 255))
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                val cLum = c.luminance()
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = if (cLum > 0.56f) Color(0xFF141218) else Color.White,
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
                        Text("Red: ${red.toInt()}", color = Color(0xFFFF5252), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, style = TextStyle(fontFeatureSettings = "tnum"))
                        Text("Green: ${green.toInt()}", color = Color(0xFF69F0AE), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, style = TextStyle(fontFeatureSettings = "tnum"))
                        Text("Blue: ${blue.toInt()}", color = Color(0xFF448AFF), fontSize = 11.5.sp, fontWeight = FontWeight.Bold, style = TextStyle(fontFeatureSettings = "tnum"))
                    }
                    Slider(
                        value = red,
                        onValueChange = {
                            red = it
                            hexInputText = String.format(Locale.US, "%02X%02X%02X", red.toInt().coerceIn(0, 255), green.toInt().coerceIn(0, 255), blue.toInt().coerceIn(0, 255))
                        },
                        valueRange = 0f..255f,
                        colors = SliderDefaults.colors(thumbColor = Color(0xFFFF5252), activeTrackColor = Color(0xFFFF5252))
                    )
                    Slider(
                        value = green,
                        onValueChange = {
                            green = it
                            hexInputText = String.format(Locale.US, "%02X%02X%02X", red.toInt().coerceIn(0, 255), green.toInt().coerceIn(0, 255), blue.toInt().coerceIn(0, 255))
                        },
                        valueRange = 0f..255f,
                        colors = SliderDefaults.colors(thumbColor = Color(0xFF69F0AE), activeTrackColor = Color(0xFF69F0AE))
                    )
                    Slider(
                        value = blue,
                        onValueChange = {
                            blue = it
                            hexInputText = String.format(Locale.US, "%02X%02X%02X", red.toInt().coerceIn(0, 255), green.toInt().coerceIn(0, 255), blue.toInt().coerceIn(0, 255))
                        },
                        valueRange = 0f..255f,
                        colors = SliderDefaults.colors(thumbColor = Color(0xFF448AFF), activeTrackColor = Color(0xFF448AFF))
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
                    prefix = { Text("#", color = currentColor, fontWeight = FontWeight.Bold) },
                    label = { Text("Hex Color Code") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = currentColor,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = if (isDarkMode) Color(0xFF26252F) else Color(0xFFECE9F1),
                        unfocusedContainerColor = if (isDarkMode) Color(0xFF26252F) else Color(0xFFECE9F1),
                        cursorColor = currentColor,
                        focusedLabelColor = currentColor,
                        unfocusedLabelColor = textSub,
                        focusedTextColor = textPrimary,
                        unfocusedTextColor = textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val luminance = (red * 0.299 + green * 0.587 + blue * 0.114)
            Button(
                onClick = {
                    onColorSelected("custom_$currentHex")
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = currentColor,
                    contentColor = if (luminance > 160) Color(0xFF141218) else Color.White
                ),
                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                shape = ExpressivePillShape,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Apply Color", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = ExpressivePillShape,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel", color = textSub, fontWeight = FontWeight.SemiBold)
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
    isDarkMode: Boolean,
    onFolderSelect: (String) -> Unit
) {
    val context = LocalContext.current
    var showDialog by remember { mutableStateOf(false) }
    val isPureBlack = LocalIsPureBlack.current
    val textPrimary = if (isDarkMode) Color.White else Color(0xFF1D1D1F)
    val textSub = if (isDarkMode) Color.White.copy(alpha = 0.55f) else Color(0xFF6E6E73)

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

    val tonalChipBg = if (isPureBlack) Color(0xFF1E1E24) else if (isDarkMode) Color(0xFF26252F) else Color(0xFFECE9F1)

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
                containerColor = AccentOrange.copy(alpha = if (isDarkMode) 0.16f else 0.12f),
                contentColor = AccentOrange,
                shape = ExpressiveSquircleShape,
                size = 40.dp,
                iconSize = 20.dp
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, color = textSub, fontSize = 11.5.sp)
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
                    .background(tonalChipBg)
                    .padding(horizontal = 11.dp, vertical = 5.dp)
            ) {
                Text(
                    text = displayFolder,
                    color = AccentOrange,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = textSub, modifier = Modifier.size(16.dp))
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            shape = RoundedCornerShape(28.dp),
            containerColor = if (isPureBlack) Color(0xFF111114) else if (isDarkMode) Color(0xFF1B1A22) else Color.White,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ExpressiveIconBadge(
                        imageVector = Icons.Default.Folder,
                        contentDescription = null,
                        containerColor = AccentOrange.copy(alpha = 0.16f),
                        contentColor = AccentOrange,
                        shape = ExpressiveSquircleShape,
                        size = 40.dp,
                        iconSize = 20.dp
                    )
                    Text(
                        "Choose Download Location",
                        color = textPrimary,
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
                            .background(if (isPublicDefault) AccentOrange.copy(alpha = if (isDarkMode) 0.18f else 0.12f) else tonalChipBg)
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
                            containerColor = if (isPublicDefault) AccentOrange else tonalChipBg,
                            contentColor = if (isPublicDefault) settingsOnColor(AccentOrange) else textSub,
                            shape = ExpressiveCookie9Shape,
                            size = 38.dp,
                            iconSize = 19.dp
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Music/Mueso (Recommended)", color = textPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Public music directory. Visible to all media players & file managers.", color = textSub, fontSize = 11.5.sp, lineHeight = 15.sp)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 60.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(tonalChipBg)
                            .clickable { folderPickerLauncher.launch(null) }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ExpressiveIconBadge(
                            imageVector = Icons.Default.CreateNewFolder,
                            contentDescription = null,
                            containerColor = AccentOrange.copy(alpha = 0.16f),
                            contentColor = AccentOrange,
                            shape = ExpressiveClover4Shape,
                            size = 38.dp,
                            iconSize = 19.dp
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Choose Custom Directory...", color = textPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Pick any folder on internal storage or SD card via system file picker.", color = textSub, fontSize = 11.5.sp, lineHeight = 15.sp)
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
                    Text("Cancel", color = textSub, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}

@Composable
private fun SettingsBatteryItem(
    isDarkMode: Boolean
) {
    val context = LocalContext.current
    var isIgnoring by remember {
        mutableStateOf(com.akshay.musicplayer.util.BatteryOptimizationHelper.isIgnoringBatteryOptimizations(context))
    }
    val textPrimary = if (isDarkMode) Color(0xFFF6F4FA) else Color(0xFF1B1B1F)
    val textSub = if (isDarkMode) Color.White.copy(alpha = 0.64f) else Color(0xFF636169)
    val successColor = if (isDarkMode) Color(0xFF34D399) else Color(0xFF059669)
    val badgeColor = if (isIgnoring) successColor else AccentOrange

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 60.dp)
            .clickable {
                com.akshay.musicplayer.util.BatteryOptimizationHelper.requestIgnoreBatteryOptimizations(context)
            }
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
                imageVector = Icons.Default.Bolt,
                contentDescription = null,
                containerColor = badgeColor.copy(alpha = if (isDarkMode) 0.18f else 0.14f),
                contentColor = badgeColor,
                shape = ExpressiveSoftBurstShape,
                size = 40.dp,
                iconSize = 20.dp
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Background Playback", color = textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    text = if (isIgnoring) "Unrestricted • Playback stays active when screen is off" else "Optimized • Tap to allow unrestricted playback",
                    color = textSub,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Box(
            modifier = Modifier
                .clip(ExpressivePillShape)
                .background(badgeColor.copy(alpha = 0.16f))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = if (isIgnoring) "UNRESTRICTED" else "OPTIMIZED",
                color = badgeColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun SettingsPermissionItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    isGranted: Boolean,
    grantedLabel: String,
    actionLabel: String,
    isDarkMode: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    val textPrimary = if (isDarkMode) Color(0xFFF6F4FA) else Color(0xFF1B1B1F)
    val textSub = if (isDarkMode) Color.White.copy(alpha = 0.64f) else Color(0xFF636169)
    val successColor = if (isDarkMode) Color(0xFF34D399) else Color(0xFF059669)
    val stateColor = if (isGranted) successColor else accentColor

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 60.dp)
            .clickable(onClick = onClick)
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
                containerColor = stateColor.copy(alpha = if (isDarkMode) 0.18f else 0.14f),
                contentColor = stateColor,
                shape = settingsBadgeShapeFor(icon),
                size = 40.dp,
                iconSize = 20.dp
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    text = subtitle,
                    color = textSub,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Box(
            modifier = Modifier
                .clip(ExpressivePillShape)
                .background(stateColor.copy(alpha = if (isGranted) 0.16f else 0.18f))
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Text(
                text = if (isGranted) grantedLabel else actionLabel,
                color = stateColor,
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
    val isPureBlack = LocalIsPureBlack.current
    val cardBg = if (isPureBlack) Color(0xFF111114) else if (isDarkMode) Color(0xFF1B1A22) else Color(0xFFFFFFFF)
    val textPrimary = if (isDarkMode) Color(0xFFF6F4FA) else Color(0xFF1B1B1F)
    val textSub = if (isDarkMode) Color.White.copy(alpha = 0.64f) else Color(0xFF636169)
    val errorColor = Color(0xFFFF453A)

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
                    containerColor = errorColor.copy(alpha = 0.16f),
                    contentColor = errorColor,
                    shape = ExpressiveClover4Shape,
                    size = 40.dp,
                    iconSize = 20.dp
                )
                Text(
                    "Clear Cloud Backup?",
                    color = textPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 19.sp,
                    letterSpacing = (-0.4).sp
                )
            }
        },
        text = {
            Text(
                "This will permanently delete your playlist, settings, and lyrics backup from Google Drive. Your local playlists and device settings will not be affected.\n\nAre you sure you want to proceed?",
                color = textSub,
                fontSize = 13.5.sp,
                lineHeight = 19.sp
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = errorColor,
                    contentColor = Color.White
                ),
                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                shape = ExpressivePillShape,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Clear Backup", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = ExpressivePillShape,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Cancel", color = textSub, fontWeight = FontWeight.SemiBold)
            }
        },
        containerColor = cardBg,
        shape = RoundedCornerShape(28.dp)
    )
}
