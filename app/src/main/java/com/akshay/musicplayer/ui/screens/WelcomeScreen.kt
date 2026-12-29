@file:Suppress("DEPRECATION")
package com.akshay.musicplayer.ui.screens

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.akshay.musicplayer.R
import com.akshay.musicplayer.data.backup.GoogleDriveBackupRepository
import com.akshay.musicplayer.data.remote.innertube.InnerTubeArtist
import com.akshay.musicplayer.ui.components.ExpressiveIconBadge
import com.akshay.musicplayer.ui.components.ExpressiveLoadingIndicator
import com.akshay.musicplayer.ui.components.ExpressiveSegmentedGroup
import com.akshay.musicplayer.ui.components.ExpressiveSegmentedItem
import com.akshay.musicplayer.ui.components.LivingShapeBackdrop
import com.akshay.musicplayer.ui.components.LocalAppSnackbar
import com.akshay.musicplayer.ui.components.SmartArtworkImage
import com.akshay.musicplayer.ui.theme.ExpressiveClover4Shape
import com.akshay.musicplayer.ui.theme.ExpressiveCookie9Shape
import com.akshay.musicplayer.ui.theme.ExpressiveFlowerShape
import com.akshay.musicplayer.ui.theme.ExpressiveMotion
import com.akshay.musicplayer.ui.theme.ExpressivePillShape
import com.akshay.musicplayer.ui.theme.ExpressiveSoftBurstShape
import com.akshay.musicplayer.ui.theme.ExpressiveSquircleShape
import com.akshay.musicplayer.ui.theme.ActiveAppFontFamily
import com.akshay.musicplayer.ui.theme.ActiveAppItalicFontFamily
import com.akshay.musicplayer.ui.theme.expressivePressScale
import com.akshay.musicplayer.ui.viewmodel.PlayerViewModel
import com.akshay.musicplayer.util.BatteryOptimizationHelper
import com.akshay.musicplayer.util.PermissionHelper
import kotlinx.coroutines.delay

private data class WelcomeInfoData(
    val title: String,
    val whatItDoes: String,
    val whenToUse: String
)

private data class WelcomeSetupItem(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val badgeShape: Shape,
    val isGranted: Boolean,
    val actionLabel: String,
    val isOptional: Boolean = false,
    val onAction: () -> Unit
)

@Composable
fun WelcomeScreen(
    viewModel: PlayerViewModel,
    isDarkMode: Boolean = true,
    onContinue: () -> Unit
) {
    val context = LocalContext.current
    val snackbar = LocalAppSnackbar.current
    val colorScheme = MaterialTheme.colorScheme

    fun notify(message: String) {
        if (snackbar != null) {
            snackbar.show(message)
        } else {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    val emeraldSuccessColor = if (isDarkMode) Color(0xFF4ADE80) else Color(0xFF15803D)

    var step by remember { mutableIntStateOf(0) }
    BackHandler(enabled = step == 1) {
        step = 0
    }

    // Permission States
    var isAudioGranted by remember { mutableStateOf(PermissionHelper.isAudioPermissionGranted(context)) }
    var isNotificationGranted by remember { mutableStateOf(PermissionHelper.isNotificationPermissionGranted(context)) }
    var isBatteryIgnored by remember { mutableStateOf(PermissionHelper.isBatteryOptimizationIgnored(context)) }

    val googleAccount by viewModel.googleAccount.collectAsState()
    val googleAccountEmail by viewModel.googleAccountEmail.collectAsState()
    val playerLayoutStyle by viewModel.playerLayoutStyle.collectAsState()
    val isGuestPersonalizationEnabled by viewModel.isGuestPersonalizationEnabled.collectAsState()
    val preferredLanguages by viewModel.preferredLanguages.collectAsState()
    val favoriteArtists by viewModel.favoriteArtists.collectAsState()
    var selectedLayout by remember(playerLayoutStyle) { mutableStateOf(playerLayoutStyle) }
    var activeInfo by remember { mutableStateOf<WelcomeInfoData?>(null) }

    // Activity Result Launchers
    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        isAudioGranted = granted
        if (granted) {
            viewModel.restoreLastPlaybackStateOrOffline(context)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        isNotificationGranted = granted
    }

    val googleSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val task = com.google.android.gms.auth.api.signin.GoogleSignIn.getSignedInAccountFromIntent(result.data)
        try {
            val account = task.getResult(com.google.android.gms.common.api.ApiException::class.java)
            val email = account?.email
            if (!email.isNullOrBlank()) {
                viewModel.connectAndBackupGoogleAccount(context, email) { success, msg ->
                    if (success) {
                        viewModel.setGoogleAccount(account)
                        notify("Google Drive connected: $email")
                    } else {
                        notify("Google Drive setup: $msg")
                    }
                }
            }
        } catch (_: Exception) {}
    }

    // Refresh state when user returns to app from system settings or battery dialog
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

    val allPermissionsGranted = isAudioGranted && isNotificationGranted && isBatteryIgnored
    val isDriveConnected = !googleAccountEmail.isNullOrBlank() || googleAccount != null
    val driveEmail = googleAccountEmail ?: googleAccount?.email

    val setupItems = listOf(
        WelcomeSetupItem(
            title = "Music & Audio Files",
            description = "Index local MP3s & device downloads",
            icon = Icons.Default.MusicNote,
            badgeShape = ExpressiveCookie9Shape,
            isGranted = isAudioGranted,
            actionLabel = "Grant",
            onAction = { audioPermissionLauncher.launch(PermissionHelper.getAudioPermission()) }
        ),
        WelcomeSetupItem(
            title = "Lockscreen Controls",
            description = "Media playback controls & lockscreen art",
            icon = Icons.Default.Notifications,
            badgeShape = ExpressiveClover4Shape,
            isGranted = isNotificationGranted,
            actionLabel = "Enable",
            onAction = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    PermissionHelper.openNotificationSettings(context)
                }
            }
        ),
        WelcomeSetupItem(
            title = "Background Playback",
            description = "Prevents system from stopping audio",
            icon = Icons.Default.Bolt,
            badgeShape = ExpressiveSoftBurstShape,
            isGranted = isBatteryIgnored,
            actionLabel = "Allow",
            onAction = { BatteryOptimizationHelper.requestIgnoreBatteryOptimizations(context) }
        ),
        WelcomeSetupItem(
            title = "Google Drive Backup",
            description = if (isDriveConnected && driveEmail != null) "Synced with $driveEmail" else "Sync playlists & preferences (Optional)",
            icon = Icons.Default.CloudUpload,
            badgeShape = ExpressiveSquircleShape,
            isGranted = isDriveConnected,
            actionLabel = "Connect",
            isOptional = true,
            onAction = {
                val repo = GoogleDriveBackupRepository(context)
                googleSignInLauncher.launch(repo.getSignInIntent(context))
            }
        ),
        WelcomeSetupItem(
            title = "On-Device Taste Learning",
            description = if (isGuestPersonalizationEnabled) "Learning plays & skips locally" else "Builds mixes on-device without sign-in",
            icon = Icons.Default.Tune,
            badgeShape = ExpressiveFlowerShape,
            isGranted = isGuestPersonalizationEnabled,
            actionLabel = "Enable",
            isOptional = true,
            onAction = { viewModel.setGuestPersonalizationEnabled(!isGuestPersonalizationEnabled) }
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colorScheme.surface)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                val spatial = ExpressiveMotion.spatialSpring<IntOffset>()
                val effects = ExpressiveMotion.effectsSpring<Float>()
                if (targetState > initialState) {
                    (slideInHorizontally(animationSpec = spatial) { it / 3 } + fadeIn(effects))
                        .togetherWith(slideOutHorizontally(animationSpec = spatial) { -it / 5 } + fadeOut(effects))
                } else {
                    (slideInHorizontally(animationSpec = spatial) { -it / 3 } + fadeIn(effects))
                        .togetherWith(slideOutHorizontally(animationSpec = spatial) { it / 5 } + fadeOut(effects))
                }
            },
            label = "welcome_step_transition"
        ) { currentStep ->
            if (currentStep == 0) {
                // ═══════════════════════════════════════════════════════════
                // STEP 1: WELCOME, PLAYER STYLE & PERMISSIONS
                // ═══════════════════════════════════════════════════════════
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        // ─── CENTERED HERO HEADER ───
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            LivingShapeBackdrop(
                                modifier = Modifier.matchParentSize(),
                                seedKey = "welcome_hero",
                                colors = listOf(
                                    colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                                    colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                    colorScheme.primaryContainer.copy(alpha = 0.35f)
                                ),
                                shapeCount = 3
                            )

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier.size(76.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(76.dp)
                                            .clip(ExpressiveSoftBurstShape)
                                            .background(colorScheme.primaryContainer)
                                    )
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_logo),
                                        contentDescription = "Mueso Logo",
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(ExpressiveSquircleShape)
                                    )
                                }

                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "Your music,",
                                        color = colorScheme.onSurface,
                                        fontFamily = ActiveAppFontFamily,
                                        fontSize = 30.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = (-0.8).sp,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = "in every shape.",
                                        color = colorScheme.primary,
                                        fontFamily = ActiveAppItalicFontFamily,
                                        fontSize = 28.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = (-0.5).sp,
                                        textAlign = TextAlign.Center
                                    )
                                }

                                Text(
                                    text = "Step 1 of 2 • Choose your player & permissions",
                                    color = colorScheme.onSurfaceVariant,
                                    fontFamily = ActiveAppFontFamily,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        // ─── PLAYER UI STYLE SELECTOR ───
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Choose your interface",
                                color = colorScheme.primary,
                                fontFamily = ActiveAppFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.25).sp,
                                modifier = Modifier.padding(start = 6.dp, bottom = 2.dp)
                            )

                            val isReelSwiperActive = selectedLayout == "reels" || selectedLayout == "dual"
                            val isClassicActive = selectedLayout == "classic"

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                UiStyleCard(
                                    title = "Swipe Player (Reels)",
                                    subtitle = "Full-screen vertical swipe player like Reels",
                                    icon = Icons.Default.ViewCarousel,
                                    badgeShape = ExpressiveCookie9Shape,
                                    isSelected = isReelSwiperActive,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        if (!isReelSwiperActive) {
                                            selectedLayout = "reels"
                                            viewModel.setPlayerLayoutStyle("reels")
                                        }
                                    }
                                )

                                UiStyleCard(
                                    title = "Classic Player",
                                    subtitle = "Mini-player bar + Library, Explore & Settings tabs",
                                    icon = Icons.Default.Dashboard,
                                    badgeShape = ExpressiveSoftBurstShape,
                                    isSelected = isClassicActive,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        if (!isClassicActive) {
                                            selectedLayout = "classic"
                                            viewModel.setPlayerLayoutStyle("classic")
                                        }
                                    }
                                )
                            }

                            AnimatedVisibility(
                                visible = isReelSwiperActive,
                                enter = fadeIn(ExpressiveMotion.effectsSpring()) + expandVertically(ExpressiveMotion.spatialSpring()),
                                exit = fadeOut(ExpressiveMotion.effectsSpring()) + shrinkVertically(ExpressiveMotion.spatialSpring())
                            ) {
                                DualRealmToggleCard(
                                    isEnabled = selectedLayout == "dual",
                                    onToggle = { enabled ->
                                        val target = if (enabled) "dual" else "reels"
                                        selectedLayout = target
                                        viewModel.setPlayerLayoutStyle(target)
                                    },
                                    onInfoClick = {
                                        activeInfo = WelcomeInfoData(
                                            title = "Separate Offline & Online Players",
                                            whatItDoes = "Gives your local MP3 library and YouTube Music streams their own independent swipe pages and playback queues (Dual Realm).",
                                            whenToUse = "Turn this on if you like keeping downloaded local music and online discovery queues completely separate."
                                        )
                                    }
                                )
                            }
                        }

                        // ─── PERMISSIONS & SETUP (ExpressiveSegmentedGroup) ───
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Permissions & setup",
                                color = colorScheme.onSurface,
                                fontFamily = ActiveAppFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.25).sp,
                                modifier = Modifier.padding(start = 6.dp, top = 2.dp, bottom = 2.dp)
                            )

                            ExpressiveSegmentedGroup {
                                setupItems.forEachIndexed { index, item ->
                                    val rowContainer by animateColorAsState(
                                        targetValue = if (item.isGranted) {
                                            emeraldSuccessColor.copy(alpha = if (isDarkMode) 0.11f else 0.08f)
                                        } else {
                                            colorScheme.surfaceContainer
                                        },
                                        animationSpec = ExpressiveMotion.effectsSpring(),
                                        label = "perm_row_bg_$index"
                                    )
                                    ExpressiveSegmentedItem(
                                        index = index,
                                        count = setupItems.size,
                                        containerColor = rowContainer
                                    ) {
                                        WelcomePermissionRow(
                                            item = item,
                                            successColor = emeraldSuccessColor,
                                            isDarkMode = isDarkMode
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                    }

                    // ─── BOTTOM SECTION: "Skip Setup" ABOVE "Next: Pick Your Vibe →" ───
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        TextButton(
                            onClick = onContinue,
                            shape = ExpressivePillShape,
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = "Skip Setup",
                                color = colorScheme.primary,
                                fontFamily = ActiveAppFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        val continueInteraction = remember { MutableInteractionSource() }
                        val continuePressed by continueInteraction.collectIsPressedAsState()

                        Button(
                            onClick = { step = 1 },
                            enabled = allPermissionsGranted,
                            interactionSource = continueInteraction,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colorScheme.primary,
                                contentColor = colorScheme.onPrimary,
                                disabledContainerColor = colorScheme.surfaceContainerHigh,
                                disabledContentColor = colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                            ),
                            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                            shape = ExpressivePillShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .expressivePressScale(continuePressed && allPermissionsGranted, pressedScale = 0.96f)
                        ) {
                            Text(
                                text = if (allPermissionsGranted) "Next: Pick Your Vibe →" else "Grant All Permissions to Continue",
                                fontFamily = ActiveAppFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.2).sp
                            )
                        }
                    }
                }
            } else {
                // ═══════════════════════════════════════════════════════════
                // STEP 2: LIVE-FETCHED LANGUAGES & SEARCHABLE FAVORITE ARTISTS
                // ═══════════════════════════════════════════════════════════
                WelcomeVibeStep(
                    viewModel = viewModel,
                    preferredLanguages = preferredLanguages,
                    favoriteArtists = favoriteArtists,
                    onBack = { step = 0 },
                    onFinish = {
                        viewModel.setFavoriteArtists(favoriteArtists)
                        viewModel.loadExploreAndCharts(force = true)
                        onContinue()
                    },
                    onSkip = onContinue
                )
            }
        }

        activeInfo?.let { info ->
            AlertDialog(
                onDismissRequest = { activeInfo = null },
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
                        onClick = { activeInfo = null },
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
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WelcomeVibeStep(
    viewModel: PlayerViewModel,
    preferredLanguages: Set<String>,
    favoriteArtists: Set<String>,
    onBack: () -> Unit,
    onFinish: () -> Unit,
    onSkip: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val languages = remember {
        listOf("Auto", "Telugu", "Hindi", "Tamil", "English", "Malayalam", "Kannada", "Punjabi", "Korean")
    }
    val isAuto = preferredLanguages.isEmpty() ||
        (preferredLanguages.size == 1 && preferredLanguages.first().equals("Auto", ignoreCase = true))

    var artistQuery by remember { mutableStateOf("") }
    var artists by remember { mutableStateOf<List<InnerTubeArtist>>(emptyList()) }
    var isLoadingArtists by remember { mutableStateOf(false) }
    var fetchError by remember { mutableStateOf(false) }
    var retryToken by remember { mutableIntStateOf(0) }

    LaunchedEffect(artistQuery, preferredLanguages, retryToken) {
        val trimmed = artistQuery.trim()
        if (trimmed.isNotEmpty()) {
            delay(350)
        }
        isLoadingArtists = true
        fetchError = false
        try {
            val fetched = if (trimmed.isNotEmpty()) {
                viewModel.onlineRepository.innerTube.searchArtists(trimmed)
            } else {
                val specific = preferredLanguages.filter { !it.equals("Auto", ignoreCase = true) }
                if (specific.isEmpty()) {
                    viewModel.onlineRepository.innerTube.searchArtists("top music artists")
                } else {
                    val combined = linkedMapOf<String, InnerTubeArtist>()
                    specific.take(2).forEach { lang ->
                        val res = viewModel.onlineRepository.innerTube.searchArtists("top $lang music artists")
                        res.forEach { artist ->
                            combined.putIfAbsent(artist.id.ifBlank { artist.name.lowercase() }, artist)
                        }
                    }
                    combined.values.toList()
                }
            }
            artists = fetched.distinctBy { it.name.lowercase() }.take(18)
        } catch (_: Exception) {
            fetchError = true
            artists = emptyList()
        } finally {
            isLoadingArtists = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // ─── TOP BAR + EXPRESSIVE HEADER ───
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ExpressiveIconBadge(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to Step 1",
                    containerColor = colorScheme.surfaceContainerHigh,
                    contentColor = colorScheme.onSurface,
                    shape = ExpressiveSquircleShape,
                    size = 48.dp,
                    iconSize = 20.dp,
                    onClick = onBack
                )
                Box(
                    modifier = Modifier
                        .clip(ExpressivePillShape)
                        .background(colorScheme.primaryContainer)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Step 2 of 2",
                        color = colorScheme.onPrimaryContainer,
                        fontFamily = ActiveAppFontFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Tailor your music",
                    color = colorScheme.onSurface,
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-0.7).sp
                )
                Text(
                    text = "just for you.",
                    color = colorScheme.primary,
                    fontFamily = ActiveAppItalicFontFamily,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.4).sp
                )
                Text(
                    text = "Pick languages & favorite artists to seed your Explore mixes right away.",
                    color = colorScheme.onSurfaceVariant,
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }

            // ─── LANGUAGES (ToggleButton FlowRow) ───
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(colorScheme.surfaceContainer)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Music Languages",
                    color = colorScheme.onSurface,
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    languages.forEach { lang ->
                        val checked = if (lang == "Auto") {
                            isAuto
                        } else {
                            !isAuto && preferredLanguages.any { it.equals(lang, ignoreCase = true) }
                        }

                        ToggleButton(
                            checked = checked,
                            onCheckedChange = {
                                if (lang == "Auto") {
                                    viewModel.setPreferredLanguages(setOf("Auto"))
                                } else {
                                    val currentSpecific = preferredLanguages
                                        .filter { !it.equals("Auto", ignoreCase = true) }
                                        .toMutableSet()
                                    val existing = currentSpecific.firstOrNull { it.equals(lang, ignoreCase = true) }
                                    if (existing != null) {
                                        currentSpecific.remove(existing)
                                    } else {
                                        currentSpecific.add(lang)
                                    }
                                    viewModel.setPreferredLanguages(
                                        if (currentSpecific.isEmpty()) setOf("Auto") else currentSpecific
                                    )
                                }
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                            colors = ToggleButtonDefaults.colors(
                                containerColor = colorScheme.surfaceContainerHigh,
                                contentColor = colorScheme.onSurfaceVariant,
                                checkedContainerColor = colorScheme.primaryContainer,
                                checkedContentColor = colorScheme.onPrimaryContainer
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = lang,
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

            // ─── LIVE-FETCHED SEARCHABLE FAVORITE ARTISTS ───
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Favorite Artists",
                        color = colorScheme.onSurface,
                        fontFamily = ActiveAppFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (favoriteArtists.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .clip(ExpressivePillShape)
                                .background(colorScheme.secondaryContainer)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${favoriteArtists.size} picked",
                                color = colorScheme.onSecondaryContainer,
                                fontFamily = ActiveAppFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Selected Artists Pill Strip
                if (favoriteArtists.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(favoriteArtists.toList(), key = { it }) { picked ->
                            Row(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 40.dp)
                                    .clip(ExpressivePillShape)
                                    .background(colorScheme.primaryContainer)
                                    .clickable { viewModel.toggleFavoriteArtist(picked) }
                                    .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = picked,
                                    color = colorScheme.onPrimaryContainer,
                                    fontFamily = ActiveAppFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Remove $picked",
                                    tint = colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }

                // Search Bar
                OutlinedTextField(
                    value = artistQuery,
                    onValueChange = { artistQuery = it },
                    placeholder = {
                        Text(
                            text = "Search any artist...",
                            fontFamily = ActiveAppFontFamily,
                            fontSize = 13.5.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = colorScheme.onSurfaceVariant
                        )
                    },
                    trailingIcon = {
                        if (artistQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { artistQuery = "" },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear search",
                                    tint = colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = ExpressivePillShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colorScheme.primary,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = colorScheme.surfaceContainerHigh,
                        unfocusedContainerColor = colorScheme.surfaceContainerHigh,
                        focusedTextColor = colorScheme.onSurface,
                        unfocusedTextColor = colorScheme.onSurface,
                        focusedPlaceholderColor = colorScheme.onSurfaceVariant,
                        unfocusedPlaceholderColor = colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                )

                // Live Artist Results
                when {
                    isLoadingArtists -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            ExpressiveLoadingIndicator(size = 40.dp)
                        }
                    }
                    fetchError || artists.isEmpty() -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(colorScheme.surfaceContainer)
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = if (fetchError) {
                                    "Could not reach YouTube Music right now"
                                } else {
                                    "No artists found for \"${artistQuery.trim()}\""
                                },
                                color = colorScheme.onSurfaceVariant,
                                fontFamily = ActiveAppFontFamily,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center
                            )
                            TextButton(
                                onClick = { retryToken++ },
                                shape = ExpressivePillShape,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Retry", fontFamily = ActiveAppFontFamily, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    else -> {
                        ExpressiveSegmentedGroup {
                            artists.forEachIndexed { index, artist ->
                                val isPicked = favoriteArtists.any { it.equals(artist.name, ignoreCase = true) }
                                val rowBg by animateColorAsState(
                                    targetValue = if (isPicked) colorScheme.secondaryContainer else colorScheme.surfaceContainer,
                                    animationSpec = ExpressiveMotion.effectsSpring(),
                                    label = "artist_row_bg_$index"
                                )
                                ExpressiveSegmentedItem(
                                    index = index,
                                    count = artists.size,
                                    containerColor = rowBg,
                                    onClick = { viewModel.toggleFavoriteArtist(artist.name) }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 60.dp)
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        SmartArtworkImage(
                                            artworkUrl = artist.thumbnailUrl,
                                            contentDescription = artist.name,
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(ExpressiveSquircleShape)
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = artist.name,
                                                color = if (isPicked) colorScheme.onSecondaryContainer else colorScheme.onSurface,
                                                fontFamily = ActiveAppFontFamily,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (artist.subscribers.isNotBlank()) {
                                                Text(
                                                    text = artist.subscribers,
                                                    color = if (isPicked) {
                                                        colorScheme.onSecondaryContainer.copy(alpha = 0.78f)
                                                    } else {
                                                        colorScheme.onSurfaceVariant
                                                    },
                                                    fontFamily = ActiveAppFontFamily,
                                                    fontSize = 11.5.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isPicked) colorScheme.primary else colorScheme.surfaceContainerHigh
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (isPicked) Icons.Default.Check else Icons.Default.Add,
                                                contentDescription = if (isPicked) "Selected" else "Add",
                                                tint = if (isPicked) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
        }

        // ─── BOTTOM SECTION: "Skip for now" ABOVE "Finish & Start Listening" ───
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            TextButton(
                onClick = onSkip,
                shape = ExpressivePillShape,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = "Skip for now",
                    color = colorScheme.primary,
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            val finishInteraction = remember { MutableInteractionSource() }
            val finishPressed by finishInteraction.collectIsPressedAsState()

            Button(
                onClick = onFinish,
                interactionSource = finishInteraction,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.primary,
                    contentColor = colorScheme.onPrimary
                ),
                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                shape = ExpressivePillShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .expressivePressScale(finishPressed, pressedScale = 0.96f)
            ) {
                Text(
                    text = "Finish & Start Listening",
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.2).sp
                )
            }
        }
    }
}

@Composable
private fun WelcomePermissionRow(
    item: WelcomeSetupItem,
    successColor: Color,
    isDarkMode: Boolean
) {
    val colorScheme = MaterialTheme.colorScheme
    val animatedBadgeBg by animateColorAsState(
        targetValue = if (item.isGranted) {
            successColor.copy(alpha = if (isDarkMode) 0.20f else 0.14f)
        } else {
            colorScheme.primaryContainer
        },
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "perm_badge_bg"
    )
    val animatedBadgeTint by animateColorAsState(
        targetValue = if (item.isGranted) successColor else colorScheme.onPrimaryContainer,
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "perm_badge_tint"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ExpressiveIconBadge(
            imageVector = if (item.isGranted) Icons.Default.Check else item.icon,
            contentDescription = null,
            containerColor = animatedBadgeBg,
            contentColor = animatedBadgeTint,
            shape = item.badgeShape,
            size = 44.dp,
            iconSize = 20.dp
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = item.title,
                    color = colorScheme.onSurface,
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (item.isOptional) {
                    Box(
                        modifier = Modifier
                            .clip(ExpressivePillShape)
                            .background(colorScheme.surfaceContainerHighest)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "Optional",
                            color = colorScheme.onSurfaceVariant,
                            fontFamily = ActiveAppFontFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Text(
                text = item.description,
                color = colorScheme.onSurfaceVariant,
                fontFamily = ActiveAppFontFamily,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        AnimatedContent(
            targetState = item.isGranted,
            transitionSpec = {
                fadeIn(ExpressiveMotion.effectsSpring()) togetherWith fadeOut(ExpressiveMotion.effectsSpring())
            },
            label = "perm_state_transition"
        ) { granted ->
            if (granted) {
                Box(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(ExpressivePillShape)
                        .then(
                            if (item.isOptional) Modifier.clickable { item.onAction() } else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .clip(ExpressivePillShape)
                            .background(successColor.copy(alpha = if (isDarkMode) 0.20f else 0.14f))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = successColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Active",
                            color = successColor,
                            fontFamily = ActiveAppFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            } else {
                val actionInteraction = remember { MutableInteractionSource() }
                val actionPressed by actionInteraction.collectIsPressedAsState()

                Button(
                    onClick = item.onAction,
                    interactionSource = actionInteraction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.primary,
                        contentColor = colorScheme.onPrimary
                    ),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                    shape = ExpressivePillShape,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                    modifier = Modifier
                        .defaultMinSize(minWidth = 74.dp, minHeight = 48.dp)
                        .height(48.dp)
                        .expressivePressScale(actionPressed)
                ) {
                    Text(
                        text = item.actionLabel,
                        fontFamily = ActiveAppFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun UiStyleCard(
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
        targetValue = if (isSelected) colorScheme.primaryContainer else colorScheme.surfaceContainer,
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "ui_style_bg"
    )
    val animatedCorner by animateDpAsState(
        targetValue = if (isSelected) 28.dp else 20.dp,
        animationSpec = ExpressiveMotion.spatialSpring(),
        label = "ui_style_corner"
    )

    Box(
        modifier = modifier
            .expressivePressScale(isPressed, pressedScale = 0.96f)
            .defaultMinSize(minHeight = 114.dp)
            .clip(RoundedCornerShape(animatedCorner))
            .background(animatedBg)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                    size = 42.dp,
                    iconSize = 20.dp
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
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    color = if (isSelected) colorScheme.onPrimaryContainer else colorScheme.onSurface,
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.25).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = if (isSelected) {
                        colorScheme.onPrimaryContainer.copy(alpha = 0.80f)
                    } else {
                        colorScheme.onSurfaceVariant
                    },
                    fontFamily = ActiveAppFontFamily,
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
private fun DualRealmToggleCard(
    isEnabled: Boolean,
    onToggle: (Boolean) -> Unit,
    onInfoClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val animatedBg by animateColorAsState(
        targetValue = if (isEnabled) colorScheme.secondaryContainer else colorScheme.surfaceContainer,
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "dual_realm_bg"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 68.dp)
            .clip(RoundedCornerShape(22.dp))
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
            size = 42.dp,
            iconSize = 20.dp
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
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

            Text(
                text = "Gives local songs and YouTube streams their own independent player pages & queues",
                color = if (isEnabled) {
                    colorScheme.onSecondaryContainer.copy(alpha = 0.80f)
                } else {
                    colorScheme.onSurfaceVariant
                },
                fontFamily = ActiveAppFontFamily,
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
