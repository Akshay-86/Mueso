@file:Suppress("DEPRECATION")
package com.akshay.musicplayer.ui.screens

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.akshay.musicplayer.R
import com.akshay.musicplayer.data.backup.GoogleDriveBackupRepository
import com.akshay.musicplayer.ui.components.ExpressiveIconBadge
import com.akshay.musicplayer.ui.theme.ExpressiveClover4Shape
import com.akshay.musicplayer.ui.theme.ExpressiveCookie9Shape
import com.akshay.musicplayer.ui.theme.ExpressiveMotion
import com.akshay.musicplayer.ui.theme.ExpressivePillShape
import com.akshay.musicplayer.ui.theme.ExpressiveSoftBurstShape
import com.akshay.musicplayer.ui.theme.ExpressiveSquircleShape
import com.akshay.musicplayer.ui.theme.LocalAccentColor
import com.akshay.musicplayer.ui.theme.LocalIsPureBlack
import com.akshay.musicplayer.ui.theme.expressivePressScale
import com.akshay.musicplayer.ui.viewmodel.PlayerViewModel
import com.akshay.musicplayer.util.BatteryOptimizationHelper
import com.akshay.musicplayer.util.PermissionHelper

private fun welcomeOnColor(background: Color): Color =
    if (background.luminance() > 0.56f) Color(0xFF141218) else Color.White

@Composable
fun WelcomeScreen(
    viewModel: PlayerViewModel,
    isDarkMode: Boolean = true,
    onContinue: () -> Unit
) {
    val context = LocalContext.current
    val accentColor = LocalAccentColor.current
    val onAccentColor = welcomeOnColor(accentColor)
    val isPureBlack = LocalIsPureBlack.current

    val rawBgColor = if (isDarkMode) {
        if (isPureBlack) Color(0xFF000000) else Color(0xFF0E0D11)
    } else {
        Color(0xFFF3F1F6)
    }
    val rawCardBg = if (isDarkMode) {
        if (isPureBlack) Color(0xFF111114) else Color(0xFF19181F)
    } else {
        Color(0xFFFFFFFF)
    }
    val rawTonalSubtle = if (isDarkMode) {
        if (isPureBlack) Color(0xFF1C1C22) else Color(0xFF24232D)
    } else {
        Color(0xFFECE9F1)
    }

    val bgColor by animateColorAsState(
        targetValue = rawBgColor,
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "welcome_bg_color"
    )
    val cardBg by animateColorAsState(
        targetValue = rawCardBg,
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "welcome_card_bg"
    )

    val textPrimary = if (isDarkMode) Color(0xFFF6F4FA) else Color(0xFF1B1B1F)
    val textSub = if (isDarkMode) Color.White.copy(alpha = 0.65f) else Color(0xFF636169)
    val emeraldSuccessColor = if (isDarkMode) Color(0xFF34D399) else Color(0xFF059669)

    // Permission States
    var isAudioGranted by remember { mutableStateOf(PermissionHelper.isAudioPermissionGranted(context)) }
    var isNotificationGranted by remember { mutableStateOf(PermissionHelper.isNotificationPermissionGranted(context)) }
    var isBatteryIgnored by remember { mutableStateOf(PermissionHelper.isBatteryOptimizationIgnored(context)) }

    val googleAccount by viewModel.googleAccount.collectAsState()
    val googleAccountEmail by viewModel.googleAccountEmail.collectAsState()
    val playerLayoutStyle by viewModel.playerLayoutStyle.collectAsState()
    val isGuestPersonalizationEnabled by viewModel.isGuestPersonalizationEnabled.collectAsState()
    var selectedLayout by remember(playerLayoutStyle) { mutableStateOf(playerLayoutStyle) }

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
                        Toast.makeText(context, "Google Drive connected: $email", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Google Drive setup: $msg", Toast.LENGTH_SHORT).show()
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // ─── TOP SECTION: Header + UI Style + Permissions ───
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // ─── CENTERED HEADER: Expressive Logo Badge & Title ───
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp, bottom = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(ExpressiveSoftBurstShape)
                            .background(accentColor.copy(alpha = if (isDarkMode) 0.20f else 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_logo),
                            contentDescription = "Mueso Logo",
                            modifier = Modifier
                                .size(44.dp)
                                .clip(ExpressiveSquircleShape)
                        )
                    }

                    Text(
                        text = "Welcome to Mueso",
                        color = textPrimary,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.6).sp,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "Quick Setup • Tailor your music experience",
                        color = textSub,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                        textAlign = TextAlign.Center
                    )
                }

                // ─── PLAYER UI STYLE SELECTOR (2 primary cards + animated Dual Realm toggle) ───
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Choose your interface",
                        color = accentColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.3).sp,
                        modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
                    )

                    val isReelSwiperActive = selectedLayout == "reels" || selectedLayout == "dual"
                    val isClassicActive = selectedLayout == "classic"

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Card 1: Reel Swiper (Full-screen vertical swipe player)
                        UiStyleCard(
                            title = "Reel Swiper",
                            subtitle = "Full-screen vertical swipe player",
                            icon = Icons.Default.ViewCarousel,
                            badgeShape = ExpressiveCookie9Shape,
                            isSelected = isReelSwiperActive,
                            accentColor = accentColor,
                            onAccentColor = onAccentColor,
                            cardBg = cardBg,
                            tonalSubtle = rawTonalSubtle,
                            textPrimary = textPrimary,
                            textSub = textSub,
                            isDarkMode = isDarkMode,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                if (!isReelSwiperActive) {
                                    selectedLayout = "reels"
                                    viewModel.setPlayerLayoutStyle("reels")
                                }
                            }
                        )

                        // Card 2: Classic (Bottom docked mini player)
                        UiStyleCard(
                            title = "Classic",
                            subtitle = "Bottom docked mini player",
                            icon = Icons.Default.Dashboard,
                            badgeShape = ExpressiveSoftBurstShape,
                            isSelected = isClassicActive,
                            accentColor = accentColor,
                            onAccentColor = onAccentColor,
                            cardBg = cardBg,
                            tonalSubtle = rawTonalSubtle,
                            textPrimary = textPrimary,
                            textSub = textSub,
                            isDarkMode = isDarkMode,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                if (!isClassicActive) {
                                    selectedLayout = "classic"
                                    viewModel.setPlayerLayoutStyle("classic")
                                }
                            }
                        )
                    }

                    // Animated toggle for "Dual Realm Mode" when Reel Swiper is active
                    AnimatedVisibility(
                        visible = isReelSwiperActive,
                        enter = fadeIn(ExpressiveMotion.effectsSpring()) + expandVertically(ExpressiveMotion.spatialSpring()),
                        exit = fadeOut(ExpressiveMotion.effectsSpring()) + shrinkVertically(ExpressiveMotion.spatialSpring())
                    ) {
                        DualRealmToggleCard(
                            isEnabled = selectedLayout == "dual",
                            accentColor = accentColor,
                            cardBg = cardBg,
                            tonalSubtle = rawTonalSubtle,
                            textPrimary = textPrimary,
                            textSub = textSub,
                            isDarkMode = isDarkMode,
                            onToggle = { enabled ->
                                val target = if (enabled) "dual" else "reels"
                                selectedLayout = target
                                viewModel.setPlayerLayoutStyle(target)
                            }
                        )
                    }
                }

                // ─── PERMISSIONS & SETUP ───
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Permissions & setup",
                        color = textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.3).sp,
                        modifier = Modifier.padding(start = 4.dp, top = 2.dp, bottom = 2.dp)
                    )

                    // Card 1: Music & Audio Access
                    WelcomePermissionCard(
                        title = "Music & Audio Files",
                        description = "Index local MP3s & device downloads",
                        icon = Icons.Default.MusicNote,
                        badgeShape = ExpressiveCookie9Shape,
                        isGranted = isAudioGranted,
                        actionLabel = "Grant",
                        accentColor = accentColor,
                        onAccentColor = onAccentColor,
                        cardBg = cardBg,
                        tonalSubtle = rawTonalSubtle,
                        textPrimary = textPrimary,
                        textSub = textSub,
                        successColor = emeraldSuccessColor,
                        isDarkMode = isDarkMode,
                        onAction = {
                            audioPermissionLauncher.launch(PermissionHelper.getAudioPermission())
                        }
                    )

                    // Card 2: Notifications & Controls
                    WelcomePermissionCard(
                        title = "Lockscreen Controls",
                        description = "Media playback controls & lockscreen art",
                        icon = Icons.Default.Notifications,
                        badgeShape = ExpressiveClover4Shape,
                        isGranted = isNotificationGranted,
                        actionLabel = "Enable",
                        accentColor = accentColor,
                        onAccentColor = onAccentColor,
                        cardBg = cardBg,
                        tonalSubtle = rawTonalSubtle,
                        textPrimary = textPrimary,
                        textSub = textSub,
                        successColor = emeraldSuccessColor,
                        isDarkMode = isDarkMode,
                        onAction = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                PermissionHelper.openNotificationSettings(context)
                            }
                        }
                    )

                    // Card 3: Background Playback (Battery)
                    WelcomePermissionCard(
                        title = "Background Playback",
                        description = "Prevents system from stopping audio",
                        icon = Icons.Default.Bolt,
                        badgeShape = ExpressiveSoftBurstShape,
                        isGranted = isBatteryIgnored,
                        actionLabel = "Allow",
                        accentColor = accentColor,
                        onAccentColor = onAccentColor,
                        cardBg = cardBg,
                        tonalSubtle = rawTonalSubtle,
                        textPrimary = textPrimary,
                        textSub = textSub,
                        successColor = emeraldSuccessColor,
                        isDarkMode = isDarkMode,
                        onAction = {
                            BatteryOptimizationHelper.requestIgnoreBatteryOptimizations(context)
                        }
                    )

                    // Card 4: Google Drive Backup (Optional)
                    val isDriveConnected = !googleAccountEmail.isNullOrBlank() || googleAccount != null
                    val driveEmail = googleAccountEmail ?: googleAccount?.email
                    WelcomePermissionCard(
                        title = "Google Drive Backup",
                        description = if (isDriveConnected && driveEmail != null) "Synced with $driveEmail" else "Sync playlists & preferences (Optional)",
                        icon = Icons.Default.CloudUpload,
                        badgeShape = ExpressiveSquircleShape,
                        isGranted = isDriveConnected,
                        actionLabel = "Connect",
                        accentColor = accentColor,
                        onAccentColor = onAccentColor,
                        cardBg = cardBg,
                        tonalSubtle = rawTonalSubtle,
                        textPrimary = textPrimary,
                        textSub = textSub,
                        successColor = emeraldSuccessColor,
                        isDarkMode = isDarkMode,
                        isOptional = true,
                        onAction = {
                            val repo = GoogleDriveBackupRepository(context)
                            googleSignInLauncher.launch(repo.getSignInIntent(context))
                        }
                    )

                    // Card 5: Guest Taste Personalization (Optional)
                    WelcomePermissionCard(
                        title = "Guest Personalization",
                        description = if (isGuestPersonalizationEnabled) "Anonymous recommendations active" else "Adapt music taste without sign-in",
                        icon = Icons.Default.Tune,
                        badgeShape = ExpressiveClover4Shape,
                        isGranted = isGuestPersonalizationEnabled,
                        actionLabel = "Enable",
                        accentColor = accentColor,
                        onAccentColor = onAccentColor,
                        cardBg = cardBg,
                        tonalSubtle = rawTonalSubtle,
                        textPrimary = textPrimary,
                        textSub = textSub,
                        successColor = emeraldSuccessColor,
                        isDarkMode = isDarkMode,
                        isOptional = true,
                        onAction = {
                            viewModel.setGuestPersonalizationEnabled(!isGuestPersonalizationEnabled)
                        }
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
            }

            // ─── BOTTOM SECTION: "Skip Setup" ABOVE "Continue to Mueso" ───
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Noticeable skip button above Continue to Mueso (>=48dp touch height)
                TextButton(
                    onClick = onContinue,
                    shape = ExpressivePillShape,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        text = "Skip Setup",
                        color = accentColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                val continueInteraction = remember { MutableInteractionSource() }
                val continuePressed by continueInteraction.collectIsPressedAsState()

                // Continue button: active ONLY when all permissions are granted!
                Button(
                    onClick = onContinue,
                    enabled = allPermissionsGranted,
                    interactionSource = continueInteraction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = onAccentColor,
                        disabledContainerColor = rawTonalSubtle,
                        disabledContentColor = textSub.copy(alpha = 0.65f)
                    ),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                    shape = ExpressivePillShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .expressivePressScale(continuePressed && allPermissionsGranted, pressedScale = 0.96f)
                ) {
                    Text(
                        text = if (allPermissionsGranted) "Continue to Mueso" else "Grant All Permissions to Continue",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.2).sp
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomePermissionCard(
    title: String,
    description: String,
    icon: ImageVector,
    badgeShape: Shape,
    isGranted: Boolean,
    actionLabel: String,
    accentColor: Color,
    onAccentColor: Color,
    cardBg: Color,
    tonalSubtle: Color,
    textPrimary: Color,
    textSub: Color,
    successColor: Color,
    isDarkMode: Boolean,
    isOptional: Boolean = false,
    onAction: () -> Unit
) {
    val animatedBadgeBg by animateColorAsState(
        targetValue = if (isGranted) successColor.copy(alpha = if (isDarkMode) 0.18f else 0.14f)
        else accentColor.copy(alpha = if (isDarkMode) 0.16f else 0.12f),
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "perm_badge_bg"
    )
    val animatedBadgeTint by animateColorAsState(
        targetValue = if (isGranted) successColor else accentColor,
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "perm_badge_tint"
    )
    val animatedCardBg by animateColorAsState(
        targetValue = if (isGranted) {
            if (isDarkMode) successColor.copy(alpha = 0.08f) else successColor.copy(alpha = 0.06f)
        } else cardBg,
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "perm_card_bg"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(animatedCardBg)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ExpressiveIconBadge(
            imageVector = if (isGranted) Icons.Default.Check else icon,
            contentDescription = null,
            containerColor = animatedBadgeBg,
            contentColor = animatedBadgeTint,
            shape = badgeShape,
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
                    text = title,
                    color = textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isOptional) {
                    Box(
                        modifier = Modifier
                            .clip(ExpressivePillShape)
                            .background(tonalSubtle)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "Optional",
                            color = textSub,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Text(
                text = description,
                color = textSub,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Distinct states with AnimatedContent
        AnimatedContent(
            targetState = isGranted,
            transitionSpec = {
                fadeIn(ExpressiveMotion.effectsSpring()) togetherWith fadeOut(ExpressiveMotion.effectsSpring())
            },
            label = "perm_state_transition"
        ) { granted ->
            if (granted) {
                // Borderless emerald tonal pill
                Box(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(ExpressivePillShape)
                        .then(
                            if (isOptional) Modifier.clickable { onAction() } else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .clip(ExpressivePillShape)
                            .background(successColor.copy(alpha = if (isDarkMode) 0.18f else 0.14f))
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
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                val actionInteraction = remember { MutableInteractionSource() }
                val actionPressed by actionInteraction.collectIsPressedAsState()

                Button(
                    onClick = onAction,
                    interactionSource = actionInteraction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = onAccentColor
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
                        text = actionLabel,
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
    accentColor: Color,
    onAccentColor: Color,
    cardBg: Color,
    tonalSubtle: Color,
    textPrimary: Color,
    textSub: Color,
    isDarkMode: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val animatedBg by animateColorAsState(
        targetValue = if (isSelected) accentColor.copy(alpha = if (isDarkMode) 0.22f else 0.16f) else cardBg,
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "ui_style_bg"
    )
    val animatedCorner by animateDpAsState(
        targetValue = if (isSelected) 26.dp else 20.dp,
        animationSpec = ExpressiveMotion.spatialSpring(),
        label = "ui_style_corner"
    )

    Box(
        modifier = modifier
            .expressivePressScale(isPressed, pressedScale = 0.96f)
            .defaultMinSize(minHeight = 112.dp)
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
                    containerColor = if (isSelected) accentColor else tonalSubtle,
                    contentColor = if (isSelected) onAccentColor else textSub,
                    shape = badgeShape,
                    size = 42.dp,
                    iconSize = 20.dp
                )

                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) accentColor else tonalSubtle),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = onAccentColor,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    color = textPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.3).sp,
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
private fun DualRealmToggleCard(
    isEnabled: Boolean,
    accentColor: Color,
    cardBg: Color,
    tonalSubtle: Color,
    textPrimary: Color,
    textSub: Color,
    isDarkMode: Boolean,
    onToggle: (Boolean) -> Unit
) {
    val animatedBg by animateColorAsState(
        targetValue = if (isEnabled) accentColor.copy(alpha = if (isDarkMode) 0.16f else 0.12f) else cardBg,
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "dual_realm_bg"
    )
    val onAccentColor = welcomeOnColor(accentColor)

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
            containerColor = if (isEnabled) accentColor else tonalSubtle,
            contentColor = if (isEnabled) onAccentColor else textSub,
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
