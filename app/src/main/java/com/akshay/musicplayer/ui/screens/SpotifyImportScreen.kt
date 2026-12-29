package com.akshay.musicplayer.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akshay.musicplayer.domain.models.TrackEntity
import com.akshay.musicplayer.ui.components.ExpressiveContainedLoadingIndicator
import com.akshay.musicplayer.ui.components.ExpressiveIconBadge
import com.akshay.musicplayer.ui.components.ExpressiveLoadingIndicator
import com.akshay.musicplayer.ui.components.ExpressiveWavyScrubber
import com.akshay.musicplayer.ui.components.LivingShapeBackdrop
import com.akshay.musicplayer.ui.components.LocalBottomOverlayPadding
import com.akshay.musicplayer.ui.components.expressiveSegmentedShape
import com.akshay.musicplayer.ui.theme.ExpressiveClover4Shape
import com.akshay.musicplayer.ui.theme.ExpressiveCookie12Shape
import com.akshay.musicplayer.ui.theme.ExpressiveCookie9Shape
import com.akshay.musicplayer.ui.theme.ExpressiveMotion
import com.akshay.musicplayer.ui.theme.ExpressivePillShape
import com.akshay.musicplayer.ui.theme.ExpressiveSoftBurstShape
import com.akshay.musicplayer.ui.theme.ExpressiveSquircleShape
import com.akshay.musicplayer.ui.theme.ActiveAppFontFamily
import com.akshay.musicplayer.ui.theme.expressivePressScale
import com.akshay.musicplayer.ui.theme.tabularTextStyle
import com.akshay.musicplayer.ui.viewmodel.PlayerViewModel
import com.akshay.musicplayer.ui.viewmodel.managers.SpotifyImportState
import com.akshay.musicplayer.ui.viewmodel.managers.TrackMatchResult

private val SpotifyGreen = Color(0xFF1DB954)
private val AccentOrange: Color
    @Composable
    get() = MaterialTheme.colorScheme.primary

private fun inkOn(background: Color): Color =
    if (background.luminance() > 0.34f) Color(0xFF0B140E) else Color.White

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpotifyImportScreen(
    viewModel: PlayerViewModel,
    onBackClick: () -> Unit
) {
    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val isYouTubeLoggedIn by viewModel.isYouTubeLoggedIn.collectAsState()
    val youtubeUserName by viewModel.youtubeUserName.collectAsState()
    val importState by viewModel.spotifyImportState.collectAsState()
    val playlistData by viewModel.spotifyPlaylistData.collectAsState()
    val matchResults by viewModel.spotifyMatchResults.collectAsState()
    val matchProgress by viewModel.spotifyMatchProgress.collectAsState()
    val errorMessage by viewModel.spotifyErrorMessage.collectAsState()
    val spotifyCreatedDestination by viewModel.spotifyCreatedDestination.collectAsState()
    val syncTargetPlaylistName by viewModel.spotifySyncTargetPlaylistName.collectAsState()
    val isSyncMode = viewModel.spotifyIsSyncMode
    val previewingTrackId by viewModel.previewingTrackId.collectAsState()
    val isPreviewLoading by viewModel.isPreviewLoading.collectAsState()
    val isPreviewPlaying by viewModel.isPreviewPlaying.collectAsState()

    var spotifyUrl by remember { mutableStateOf("") }
    var showDestinationDialog by remember { mutableStateOf(false) }

    val colorScheme = MaterialTheme.colorScheme
    val bgColor = colorScheme.background
    val cardBg = colorScheme.surfaceContainer
    val innerTonalBg = colorScheme.surfaceContainerHigh
    val textPrimary = colorScheme.onSurface
    val textSub = colorScheme.onSurfaceVariant
    val dividerColor = colorScheme.outlineVariant.copy(alpha = 0.4f)
    val spotifyTextInk = if (isDarkMode) SpotifyGreen else Color(0xFF0F7A35)

    val context = androidx.compose.ui.platform.LocalContext.current

    val handleBack = {
        viewModel.stopSpotifyPreview()
        onBackClick()
    }

    androidx.activity.compose.BackHandler(onBack = { handleBack() })

    if (showDestinationDialog) {
        AlertDialog(
            onDismissRequest = { showDestinationDialog = false },
            containerColor = cardBg,
            shape = RoundedCornerShape(28.dp),
            title = {
                Text(
                    text = "Save Playlist To",
                    color = textPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.4).sp
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Choose where to create \"${playlistData?.name ?: "this playlist"}\":",
                        color = textSub,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp
                    )

                    // Option 1: Mueso Online Playlist
                    DestinationOptionCard(
                        title = "Mueso Online Playlist",
                        subtitle = "Custom playlist with cloud backup",
                        icon = Icons.Default.CloudQueue,
                        iconBg = AccentOrange,
                        iconShape = ExpressiveSquircleShape,
                        innerTonalBg = innerTonalBg,
                        textPrimary = textPrimary,
                        textSub = textSub,
                        onClick = {
                            showDestinationDialog = false
                            viewModel.createSpotifyPlaylist()
                        }
                    )

                    // Option 2: YouTube Music Account Playlist
                    DestinationOptionCard(
                        title = "YouTube Music Playlist",
                        subtitle = if (isYouTubeLoggedIn) "Syncs directly to your YouTube account (${youtubeUserName ?: "Signed In"})"
                        else "Sign in to YouTube to sync directly",
                        icon = Icons.Default.PlayArrow,
                        iconBg = Color(0xFFFF0000),
                        iconShape = ExpressiveCookie9Shape,
                        badgeText = if (isYouTubeLoggedIn) "Connected" else null,
                        badgeColor = Color(0xFF34C759),
                        isDarkMode = isDarkMode,
                        innerTonalBg = innerTonalBg,
                        textPrimary = textPrimary,
                        textSub = textSub,
                        onClick = {
                            if (!isYouTubeLoggedIn) {
                                android.widget.Toast.makeText(context, "Please sign in to YouTube Music in the Online tab first", android.widget.Toast.LENGTH_LONG).show()
                            } else {
                                showDestinationDialog = false
                                viewModel.createSpotifyYouTubePlaylist()
                            }
                        }
                    )
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(
                    onClick = { showDestinationDialog = false },
                    shape = ExpressivePillShape,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel", color = textSub, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (isSyncMode) "Sync with Spotify" else "Import from Spotify",
                        color = textPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp
                    )
                },
                navigationIcon = {
                    ExpressiveIconBadge(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        containerColor = innerTonalBg,
                        contentColor = textPrimary,
                        shape = ExpressiveSquircleShape,
                        size = 40.dp,
                        iconSize = 20.dp,
                        onClick = { handleBack() },
                        modifier = Modifier.padding(start = 6.dp)
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = bgColor)
            )
        },
        floatingActionButtonPosition = FabPosition.Center,
        floatingActionButton = {
            if (importState == SpotifyImportState.Ready) {
                val selectedCount = matchResults.count { it.isSelected && it.matchedTrack != null }
                if (selectedCount > 0) {
                    val fabColor = if (isSyncMode) SpotifyGreen else AccentOrange
                    val fabInk = inkOn(fabColor)
                    ExtendedFloatingActionButton(
                        onClick = {
                            if (isSyncMode) {
                                viewModel.appendSpotifySyncTracks()
                            } else {
                                showDestinationDialog = true
                            }
                        },
                        containerColor = fabColor,
                        contentColor = fabInk,
                        shape = ExpressivePillShape,
                        elevation = FloatingActionButtonDefaults.elevation(
                            defaultElevation = 8.dp,
                            pressedElevation = 2.dp
                        ),
                        icon = {
                            AnimatedContent(
                                targetState = isSyncMode,
                                transitionSpec = {
                                    (scaleIn(ExpressiveMotion.spatialSpring()) + fadeIn())
                                        .togetherWith(scaleOut(ExpressiveMotion.effectsSpring()) + fadeOut())
                                },
                                label = "fabIcon"
                            ) { sync ->
                                Icon(
                                    if (sync) Icons.Default.Sync else Icons.AutoMirrored.Filled.PlaylistAdd,
                                    contentDescription = null,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        },
                        text = {
                            Text(
                                text = if (isSyncMode) "Add to Playlist ($selectedCount tracks)" else "Create Playlist ($selectedCount tracks)",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                style = TextStyle(fontFeatureSettings = "tnum")
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth(0.9f)
                            .heightIn(min = 56.dp)
                            .padding(bottom = 16.dp)
                    )
                }
            }
        },
        containerColor = bgColor
    ) { innerPadding ->
        val bottomClearance = LocalBottomOverlayPadding.current +
            if (importState == SpotifyImportState.Ready) 88.dp else 16.dp
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(2.5.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = bottomClearance)
        ) {
            // ─── Header / URL Hero Card ───
            item {
                Spacer(modifier = Modifier.height(0.dp))
                if (isSyncMode) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(28.dp))
                            .background(cardBg)
                    ) {
                        LivingShapeBackdrop(
                            modifier = Modifier.matchParentSize(),
                            seedKey = "spotify_sync_${syncTargetPlaylistName ?: ""}",
                            colors = listOf(
                                SpotifyGreen.copy(alpha = if (isDarkMode) 0.12f else 0.14f),
                                colorScheme.tertiaryContainer.copy(alpha = 0.14f)
                            ),
                            shapeCount = 2
                        )
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                ExpressiveIconBadge(
                                    imageVector = Icons.Default.Sync,
                                    contentDescription = null,
                                    containerColor = SpotifyGreen.copy(alpha = 0.18f),
                                    contentColor = spotifyTextInk,
                                    shape = ExpressiveSoftBurstShape,
                                    size = 50.dp,
                                    iconSize = 24.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Syncing Spotify Playlist",
                                        color = textPrimary,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = (-0.3).sp
                                    )
                                    Text(
                                        "Destination: ${syncTargetPlaylistName ?: "Playlist"}",
                                        color = spotifyTextInk,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Text(
                                "Comparing your Spotify playlist with Mueso. Matching newly added tracks below:",
                                color = textSub,
                                fontSize = 13.sp,
                                lineHeight = 19.sp
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(28.dp))
                            .background(cardBg)
                    ) {
                        LivingShapeBackdrop(
                            modifier = Modifier.matchParentSize(),
                            seedKey = "spotify_import_hero",
                            colors = listOf(
                                SpotifyGreen.copy(alpha = if (isDarkMode) 0.11f else 0.13f),
                                colorScheme.tertiaryContainer.copy(alpha = 0.14f)
                            ),
                            shapeCount = 2
                        )
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Header
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                ExpressiveIconBadge(
                                    imageVector = Icons.Default.MusicNote,
                                    contentDescription = null,
                                    containerColor = SpotifyGreen.copy(alpha = 0.18f),
                                    contentColor = spotifyTextInk,
                                    shape = ExpressiveCookie9Shape,
                                    size = 50.dp,
                                    iconSize = 24.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Spotify Playlist URL",
                                        color = textPrimary,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = (-0.3).sp
                                    )
                                    Text(
                                        "Paste a public Spotify playlist link",
                                        color = textSub,
                                        fontSize = 12.5.sp
                                    )
                                }
                                if (importState == SpotifyImportState.Ready || importState == SpotifyImportState.Done) {
                                    val newImportInteraction = remember { MutableInteractionSource() }
                                    val isNewImportPressed by newImportInteraction.collectIsPressedAsState()
                                    Surface(
                                        onClick = {
                                            viewModel.resetSpotifyImport()
                                            spotifyUrl = ""
                                        },
                                        interactionSource = newImportInteraction,
                                        shape = ExpressivePillShape,
                                        color = SpotifyGreen.copy(alpha = 0.16f),
                                        modifier = Modifier
                                            .expressivePressScale(pressed = isNewImportPressed)
                                            .defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                "New Import",
                                                color = spotifyTextInk,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Borderless tonal URL Input Field
                            val urlInteractionSource = remember { MutableInteractionSource() }
                            val isUrlFocused by urlInteractionSource.collectIsFocusedAsState()
                            val urlBgColor by animateColorAsState(
                                targetValue = if (isUrlFocused) {
                                    SpotifyGreen.copy(alpha = if (isDarkMode) 0.16f else 0.12f)
                                } else {
                                    innerTonalBg
                                },
                                animationSpec = ExpressiveMotion.effectsSpring(),
                                label = "urlBg"
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(urlBgColor)
                                    .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Default.Link,
                                    contentDescription = null,
                                    tint = if (isUrlFocused) spotifyTextInk else textSub,
                                    modifier = Modifier.size(19.dp)
                                )
                                BasicTextField(
                                    value = spotifyUrl,
                                    onValueChange = { spotifyUrl = it },
                                    textStyle = TextStyle(color = textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                                    singleLine = true,
                                    cursorBrush = SolidColor(SpotifyGreen),
                                    interactionSource = urlInteractionSource,
                                    modifier = Modifier.weight(1f),
                                    decorationBox = { innerTextField ->
                                        Box(contentAlignment = Alignment.CenterStart) {
                                            if (spotifyUrl.isEmpty()) {
                                                Text(
                                                    "https://open.spotify.com/playlist/...",
                                                    color = textSub.copy(alpha = 0.6f),
                                                    fontSize = 13.5.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            innerTextField()
                                        }
                                    }
                                )
                                if (spotifyUrl.isNotEmpty()) {
                                    IconButton(
                                        onClick = { spotifyUrl = "" },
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

                            // Guide text capsule (borderless tonal + crisp vector icon)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = SpotifyGreen.copy(alpha = if (isDarkMode) 0.11f else 0.10f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Info,
                                        contentDescription = null,
                                        tint = spotifyTextInk,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        "Open Spotify → Open playlist → Share → Copy link.",
                                        color = spotifyTextInk,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            // Import / Cancel Pill CTA Button
                            val isRunning = importState == SpotifyImportState.FetchingSpotify || importState == SpotifyImportState.MatchingTracks
                            val btnColor = if (isRunning) Color(0xFFFF453A) else SpotifyGreen
                            val btnInk = inkOn(btnColor)
                            val importBtnInteraction = remember { MutableInteractionSource() }
                            val isImportBtnPressed by importBtnInteraction.collectIsPressedAsState()

                            Button(
                                onClick = {
                                    if (isRunning) {
                                        viewModel.resetSpotifyImport()
                                    } else {
                                        viewModel.fetchSpotifyPlaylist(context, spotifyUrl)
                                    }
                                },
                                enabled = isRunning || spotifyUrl.isNotBlank(),
                                interactionSource = importBtnInteraction,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = btnColor,
                                    contentColor = btnInk,
                                    disabledContainerColor = innerTonalBg,
                                    disabledContentColor = textSub.copy(alpha = 0.55f)
                                ),
                                shape = ExpressivePillShape,
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                modifier = Modifier
                                    .expressivePressScale(pressed = isImportBtnPressed, pressedScale = 0.96f)
                                    .fillMaxWidth()
                                    .height(52.dp)
                            ) {
                                AnimatedContent(
                                    targetState = isRunning,
                                    transitionSpec = {
                                        (scaleIn(ExpressiveMotion.spatialSpring()) + fadeIn())
                                            .togetherWith(scaleOut(ExpressiveMotion.effectsSpring()) + fadeOut())
                                    },
                                    label = "importBtnContent"
                                ) { running ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (running) {
                                            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Text("Cancel Import", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                                        } else {
                                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Text("Import Playlist", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ─── Error Message ───
            if (importState == SpotifyImportState.Error && errorMessage != null) {
                item {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = colorScheme.errorContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ExpressiveIconBadge(
                                imageVector = Icons.Default.Error,
                                contentDescription = null,
                                containerColor = colorScheme.error.copy(alpha = 0.18f),
                                contentColor = colorScheme.error,
                                shape = ExpressiveCookie9Shape,
                                size = 40.dp,
                                iconSize = 20.dp
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "Import Failed",
                                    color = colorScheme.onErrorContainer,
                                    fontFamily = ActiveAppFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    letterSpacing = (-0.2).sp
                                )
                                Text(
                                    errorMessage!!,
                                    color = colorScheme.onErrorContainer.copy(alpha = 0.88f),
                                    fontFamily = ActiveAppFontFamily,
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp
                                )
                            }
                        }
                    }
                }
            }

            // ─── Playlist Header (after fetch) ───
            if (playlistData != null && importState != SpotifyImportState.Idle && importState != SpotifyImportState.FetchingSpotify) {
                item {
                    Spacer(modifier = Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(28.dp))
                            .background(cardBg)
                    ) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            SpotifyGreen.copy(alpha = if (isDarkMode) 0.16f else 0.12f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                        LivingShapeBackdrop(
                            modifier = Modifier.matchParentSize(),
                            seedKey = playlistData?.name ?: "spotify_playlist_header",
                            colors = listOf(
                                SpotifyGreen.copy(alpha = 0.12f),
                                colorScheme.primaryContainer.copy(alpha = 0.14f)
                            ),
                            shapeCount = 2
                        )
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                // Playlist artwork (PRESERVED animated 4-quadrant preview or full playlist art)
                                SpotifyAnimatedArtworkCard(
                                    playlistArtworkUrl = playlistData?.artworkUrl,
                                    matchResults = matchResults,
                                    isMatching = importState == SpotifyImportState.MatchingTracks
                                )

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        playlistData!!.name,
                                        color = textPrimary,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = (-0.4).sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Surface(
                                        shape = ExpressivePillShape,
                                        color = SpotifyGreen.copy(alpha = 0.16f),
                                        modifier = Modifier.padding(top = 6.dp)
                                    ) {
                                        Text(
                                            "${playlistData!!.tracks.size} tracks from Spotify",
                                            color = spotifyTextInk,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            style = TextStyle(fontFeatureSettings = "tnum"),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            // Matching progress (Official M3E LinearWavyProgressIndicator via ExpressiveWavyScrubber)
                            if (importState == SpotifyImportState.MatchingTracks) {
                                val total = playlistData!!.tracks.size
                                val progress = (matchProgress.toFloat() / total.coerceAtLeast(1)).coerceIn(0f, 1f)
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "Finding YouTube alternatives...",
                                            color = textSub,
                                            fontFamily = ActiveAppFontFamily,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Surface(
                                            shape = ExpressivePillShape,
                                            color = SpotifyGreen.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                "$matchProgress / $total",
                                                color = spotifyTextInk,
                                                style = tabularTextStyle(MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold)),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    ExpressiveWavyScrubber(
                                        progress = progress,
                                        isPlaying = true,
                                        onSeek = {},
                                        color = SpotifyGreen,
                                        trackColor = colorScheme.surfaceContainerHighest,
                                        showThumb = false,
                                        interactive = false
                                    )
                                }
                            }

                            // Match summary & Checkbox selection
                            if (importState == SpotifyImportState.Ready || importState == SpotifyImportState.Done) {
                                val matched = matchResults.count { it.matchedTrack != null }
                                val total = matchResults.size
                                val selectedCount = matchResults.count { it.isSelected && it.matchedTrack != null }
                                val allMatchedSelected = matched > 0 && matchResults.filter { it.matchedTrack != null }.all { it.isSelected }

                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    color = innerTonalBg
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Checkbox(
                                                checked = allMatchedSelected,
                                                onCheckedChange = { isChecked ->
                                                    viewModel.selectAllSpotifyTracks(isChecked)
                                                },
                                                colors = CheckboxDefaults.colors(
                                                    checkedColor = SpotifyGreen,
                                                    checkmarkColor = inkOn(SpotifyGreen),
                                                    uncheckedColor = textSub
                                                )
                                            )
                                            Text(
                                                "$selectedCount of $matched selected",
                                                color = textPrimary,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                style = TextStyle(fontFeatureSettings = "tnum")
                                            )
                                        }
                                        if (matched < total) {
                                            Surface(
                                                shape = ExpressivePillShape,
                                                color = Color(0xFFFF453A).copy(alpha = 0.14f)
                                            ) {
                                                Text(
                                                    "${total - matched} unmatched",
                                                    color = Color(0xFFFF453A),
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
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

            // ─── Track Match List ───
            if (matchResults.isNotEmpty()) {
                item(key = "match_list_spacer") {
                    Spacer(modifier = Modifier.height(14.dp))
                }
                itemsIndexed(matchResults) { index, matchResult ->
                    val isThisPreviewing = previewingTrackId == matchResult.matchedTrack?.id
                    TrackMatchItem(
                        index = index,
                        totalCount = matchResults.size,
                        matchResult = matchResult,
                        isDarkMode = isDarkMode,
                        cardBg = cardBg,
                        innerTonalBg = innerTonalBg,
                        textPrimary = textPrimary,
                        textSub = textSub,
                        dividerColor = dividerColor,
                        isPlaying = isThisPreviewing && isPreviewPlaying,
                        isPreviewLoading = isThisPreviewing && isPreviewLoading,
                        onToggleSelect = { viewModel.toggleSpotifyTrackSelection(index) },
                        onPlayPreview = { track ->
                            viewModel.toggleSpotifyPreview(context, track)
                        },
                        onRetrySearch = { query -> viewModel.retrySpotifyMatch(index, query) },
                        onSelectMatch = { track -> viewModel.selectSpotifyMatch(index, track) },
                        onToggleAlternatives = { viewModel.toggleSpotifyAlternatives(index) }
                    )
                }
            }

            // ─── Success State ───
            if (importState == SpotifyImportState.Done) {
                item {
                    Spacer(modifier = Modifier.height(14.dp))
                    val isYt = spotifyCreatedDestination == "youtube"
                    val successTint = if (isSyncMode) SpotifyGreen else if (isYt) Color(0xFFFF0000) else SpotifyGreen
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(28.dp))
                            .background(successTint.copy(alpha = if (isDarkMode) 0.14f else 0.11f))
                    ) {
                        LivingShapeBackdrop(
                            modifier = Modifier.matchParentSize(),
                            seedKey = "spotify_done_${playlistData?.name ?: ""}",
                            colors = listOf(
                                successTint.copy(alpha = 0.14f),
                                colorScheme.tertiaryContainer.copy(alpha = 0.14f)
                            ),
                            shapeCount = 2
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Box(
                                    modifier = Modifier
                                        .size(92.dp)
                                        .clip(ExpressiveSoftBurstShape)
                                        .background(successTint.copy(alpha = 0.16f))
                                )
                                ExpressiveIconBadge(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    containerColor = successTint,
                                    contentColor = inkOn(successTint),
                                    shape = ExpressiveCookie9Shape,
                                    size = 62.dp,
                                    iconSize = 32.dp
                                )
                            }
                            Text(
                                if (isSyncMode) "Sync Complete!" else if (isYt) "Created in YouTube Music!" else "Playlist Created in Mueso!",
                                color = textPrimary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.4).sp,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                if (isSyncMode) "Successfully added newly matched tracks to \"${syncTargetPlaylistName ?: "playlist"}\"."
                                else if (isYt) "\"${playlistData?.name}\" has been synced directly to your YouTube Music account."
                                else "\"${playlistData?.name}\" has been saved to your Mueso Online Playlists.",
                                color = textSub,
                                fontSize = 13.5.sp,
                                lineHeight = 19.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))

                            val doneBtnInteraction = remember { MutableInteractionSource() }
                            val isDoneBtnPressed by doneBtnInteraction.collectIsPressedAsState()

                            Button(
                                onClick = { handleBack() },
                                interactionSource = doneBtnInteraction,
                                shape = ExpressivePillShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = successTint,
                                    contentColor = inkOn(successTint)
                                ),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                modifier = Modifier
                                    .expressivePressScale(pressed = isDoneBtnPressed)
                                    .heightIn(min = 48.dp)
                            ) {
                                Text(
                                    "Done",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.5.sp,
                                    modifier = Modifier.padding(horizontal = 20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // ─── Creating State ───
            if (importState == SpotifyImportState.Creating) {
                item {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(28.dp),
                        color = cardBg
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 32.dp, horizontal = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            val creatingAccent = if (isSyncMode) SpotifyGreen else AccentOrange
                            ExpressiveContainedLoadingIndicator(
                                containerColor = creatingAccent.copy(alpha = 0.16f),
                                indicatorColor = creatingAccent,
                                size = 64.dp
                            )
                            Text(
                                if (isSyncMode) "Adding tracks to playlist..." else "Creating playlist...",
                                color = textPrimary,
                                fontFamily = ActiveAppFontFamily,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.2).sp
                            )
                        }
                    }
                }
            }
        }
    }
}

// ─── Destination Option Card for Save Dialog ───

@Composable
private fun DestinationOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconBg: Color,
    iconShape: androidx.compose.ui.graphics.Shape = ExpressiveSquircleShape,
    badgeText: String? = null,
    badgeColor: Color = Color(0xFF34C759),
    isDarkMode: Boolean = true,
    innerTonalBg: Color,
    textPrimary: Color,
    textSub: Color,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(22.dp),
        color = innerTonalBg,
        modifier = Modifier
            .expressivePressScale(pressed = isPressed, pressedScale = 0.96f)
            .fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 64.dp)
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ExpressiveIconBadge(
                imageVector = icon,
                contentDescription = null,
                containerColor = iconBg,
                contentColor = inkOn(iconBg),
                shape = iconShape,
                size = 44.dp,
                iconSize = 22.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        color = textPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.2).sp
                    )
                    if (badgeText != null) {
                        Surface(
                            shape = ExpressivePillShape,
                            color = badgeColor.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = badgeText,
                                color = if (isDarkMode) badgeColor else Color(0xFF0E7A2E),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = subtitle,
                    color = textSub,
                    fontSize = 12.sp
                )
            }
        }
    }
}

// ─── Status Capsule Component ───

@Composable
private fun MatchStatusCapsule(
    isSearching: Boolean,
    isMatched: Boolean,
    isSelected: Boolean,
    isDarkMode: Boolean,
    accentColor: Color,
    textSub: Color,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = when {
            isSearching -> "searching"
            isMatched && isSelected -> "matched"
            isMatched && !isSelected -> "skipped"
            else -> "unmatched"
        },
        transitionSpec = {
            (fadeIn() + scaleIn(ExpressiveMotion.spatialSpring()))
                .togetherWith(fadeOut() + scaleOut(ExpressiveMotion.effectsSpring()))
                .using(SizeTransform(clip = false))
        },
        modifier = modifier.padding(horizontal = 2.dp, vertical = 2.dp),
        label = "statusCapsule"
    ) { state ->
        when (state) {
            "searching" -> {
                Surface(
                    shape = ExpressivePillShape,
                    color = accentColor.copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        ExpressiveLoadingIndicator(
                            color = accentColor,
                            size = 16.dp
                        )
                        Text(
                            "Matching",
                            color = if (!isDarkMode && accentColor.luminance() > 0.6f) Color(0xFF16161C) else accentColor,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
            "matched" -> {
                val green = if (isDarkMode) Color(0xFF34C759) else Color(0xFF127A2E)
                Surface(
                    shape = ExpressivePillShape,
                    color = Color(0xFF34C759).copy(alpha = 0.16f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            tint = green,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            "Matched",
                            color = green,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
            "skipped" -> {
                Surface(
                    shape = ExpressivePillShape,
                    color = if (isDarkMode) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.06f)
                ) {
                    Text(
                        "Skipped",
                        color = textSub,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
            else -> {
                Surface(
                    shape = ExpressivePillShape,
                    color = Color(0xFFFF453A).copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = null,
                            tint = Color(0xFFFF453A),
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            "Unmatched",
                            color = Color(0xFFFF453A),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

// ─── Tactile Preview Playback Button ───

@Composable
private fun PreviewPlayButton(
    isPlaying: Boolean,
    isLoading: Boolean,
    accentColor: Color,
    isDarkMode: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val cornerRadius by animateDpAsState(
        targetValue = if (isPlaying) 11.dp else 20.dp,
        animationSpec = ExpressiveMotion.spatialSpring(),
        label = "previewCorner"
    )
    val buttonBg by animateColorAsState(
        targetValue = if (isPlaying) accentColor
        else if (isDarkMode) Color.White.copy(alpha = 0.12f)
        else Color.Black.copy(alpha = 0.08f),
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "previewBtnBg"
    )
    val iconColor = if (isPlaying) inkOn(accentColor) else if (isDarkMode) Color.White else Color(0xFF16161C)

    Box(
        modifier = Modifier
            .expressivePressScale(pressed = isPressed, pressedScale = 0.88f)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(cornerRadius))
                .background(buttonBg),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = when {
                    isLoading -> "loading"
                    isPlaying -> "playing"
                    else -> "idle"
                },
                transitionSpec = {
                    (scaleIn(ExpressiveMotion.spatialSpring()) + fadeIn())
                        .togetherWith(scaleOut(ExpressiveMotion.effectsSpring()) + fadeOut())
                },
                label = "previewIcon"
            ) { state ->
                when (state) {
                    "loading" -> {
                        ExpressiveLoadingIndicator(
                            color = iconColor,
                            size = 20.dp
                        )
                    }
                    "playing" -> {
                        Icon(
                            imageVector = Icons.Default.Pause,
                            contentDescription = "Pause Preview",
                            tint = iconColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    else -> {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Play Preview",
                            tint = iconColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

// ─── Alternative Track Row ───

@Composable
private fun AlternativeTrackRow(
    alt: TrackEntity,
    isSelected: Boolean,
    isDarkMode: Boolean,
    textPrimary: Color,
    textSub: Color,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    Row(
        modifier = Modifier
            .expressivePressScale(pressed = isPressed, pressedScale = 0.98f)
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .background(if (isSelected) SpotifyGreen.copy(alpha = 0.14f) else Color.Transparent)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Thumbnail
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(ExpressiveSquircleShape)
                .background(if (isDarkMode) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f)),
            contentAlignment = Alignment.Center
        ) {
            val artUrl = alt.artworkUrl
            if (artUrl != null) {
                com.akshay.musicplayer.ui.components.SmartArtworkImage(
                    artworkUrl = artUrl,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    thumbnailQuality = "Low (Fast)"
                )
            } else {
                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = textSub, modifier = Modifier.size(18.dp))
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                alt.title,
                color = textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "${alt.artist} • ${if (alt.isVideo) "Video" else "YT Music"}",
                color = textSub,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        AnimatedContent(
            targetState = isSelected,
            transitionSpec = {
                (scaleIn(ExpressiveMotion.spatialSpring()) + fadeIn())
                    .togetherWith(scaleOut(ExpressiveMotion.effectsSpring()) + fadeOut())
            },
            label = "altSelectedIcon"
        ) { selected ->
            if (selected) {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = "Selected",
                    tint = if (isDarkMode) SpotifyGreen else Color(0xFF0F7A35),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

// ─── Individual Track Match Item ───

@Composable
private fun TrackMatchItem(
    index: Int,
    totalCount: Int,
    matchResult: TrackMatchResult,
    isDarkMode: Boolean,
    cardBg: Color,
    innerTonalBg: Color,
    textPrimary: Color,
    textSub: Color,
    dividerColor: Color,
    isPlaying: Boolean,
    isPreviewLoading: Boolean,
    onToggleSelect: () -> Unit,
    onPlayPreview: (TrackEntity) -> Unit,
    onRetrySearch: (String) -> Unit,
    onSelectMatch: (TrackEntity) -> Unit,
    onToggleAlternatives: () -> Unit
) {
    val isMatched = matchResult.matchedTrack != null
    var manualQuery by remember { mutableStateOf("") }
    var showSearchField by remember { mutableStateOf(false) }
    val spotifyTextInk = if (isDarkMode) SpotifyGreen else Color(0xFF0F7A35)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer(alpha = if (matchResult.isSelected || !isMatched) 1f else 0.56f),
        shape = expressiveSegmentedShape(index = index, count = totalCount),
        color = cardBg
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // ── Top: Spotify original track ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Checkbox for selection
                Checkbox(
                    checked = matchResult.isSelected && isMatched,
                    onCheckedChange = {
                        if (isMatched) {
                            onToggleSelect()
                        } else {
                            showSearchField = true
                            manualQuery = "${matchResult.spotifyTrack.title} ${matchResult.spotifyTrack.artist}"
                            if (matchResult.alternativeResults.isEmpty()) {
                                onRetrySearch(manualQuery)
                            }
                        }
                    },
                    colors = CheckboxDefaults.colors(
                        checkedColor = SpotifyGreen,
                        uncheckedColor = if (isMatched) textSub else Color(0xFFFF453A).copy(alpha = 0.6f),
                        checkmarkColor = inkOn(SpotifyGreen)
                    )
                )

                // Index number
                Text(
                    "${index + 1}",
                    color = textSub,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    modifier = Modifier.width(22.dp)
                )

                // Spotify icon badge
                ExpressiveIconBadge(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = null,
                    containerColor = SpotifyGreen,
                    contentColor = inkOn(SpotifyGreen),
                    shape = ExpressiveClover4Shape,
                    size = 24.dp,
                    iconSize = 13.dp
                )

                Spacer(modifier = Modifier.width(2.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        matchResult.spotifyTrack.title,
                        color = textPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.2).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        matchResult.spotifyTrack.artist,
                        color = spotifyTextInk,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Clean Status Capsule
                MatchStatusCapsule(
                    isSearching = matchResult.isSearching,
                    isMatched = isMatched,
                    isSelected = matchResult.isSelected,
                    isDarkMode = isDarkMode,
                    accentColor = AccentOrange,
                    textSub = textSub
                )
            }

            // ── Bottom: Matched YT track (or "Not Found") ──
            if (!matchResult.isSearching) {
                if (isMatched) {
                    val ytCardInteraction = remember { MutableInteractionSource() }
                    val ytCardPressed by ytCardInteraction.collectIsPressedAsState()
                    val arrowRotation by animateFloatAsState(
                        targetValue = if (matchResult.showAlternatives) 180f else 0f,
                        animationSpec = ExpressiveMotion.spatialSpring(),
                        label = "arrowRotation"
                    )

                    // Matched YT track card (borderless tonal nested surface)
                    Surface(
                        onClick = { onToggleAlternatives() },
                        interactionSource = ytCardInteraction,
                        shape = RoundedCornerShape(18.dp),
                        color = innerTonalBg,
                        modifier = Modifier
                            .expressivePressScale(pressed = ytCardPressed, pressedScale = 0.98f)
                            .fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // YT thumbnail
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(ExpressiveSquircleShape)
                                    .background(if (isDarkMode) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f)),
                                contentAlignment = Alignment.Center
                            ) {
                                val artworkUrl = matchResult.matchedTrack!!.artworkUrl
                                if (artworkUrl != null) {
                                    com.akshay.musicplayer.ui.components.SmartArtworkImage(
                                        artworkUrl = artworkUrl,
                                        contentDescription = null,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop,
                                        thumbnailQuality = "Low (Fast)"
                                    )
                                } else {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = AccentOrange, modifier = Modifier.size(20.dp))
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    val isVid = matchResult.matchedTrack!!.isVideo
                                    Icon(
                                        imageVector = if (isVid) Icons.Default.PlayArrow else Icons.Default.MusicNote,
                                        contentDescription = null,
                                        tint = if (isVid) Color(0xFFFF2D20) else Color(0xFFFF0033),
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        if (isVid) "YouTube Video" else "YouTube Music",
                                        color = textSub,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    matchResult.matchedTrack!!.title,
                                    color = textPrimary,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    matchResult.matchedTrack!!.artist,
                                    color = textSub,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // Elevated Play Preview Button
                            PreviewPlayButton(
                                isPlaying = isPlaying,
                                isLoading = isPreviewLoading,
                                accentColor = AccentOrange,
                                isDarkMode = isDarkMode,
                                onClick = { matchResult.matchedTrack?.let { onPlayPreview(it) } }
                            )

                            // Expand/collapse alternatives with animated rotation
                            Icon(
                                Icons.Default.ExpandMore,
                                contentDescription = "Alternatives",
                                tint = textSub,
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .size(20.dp)
                                    .graphicsLayer { rotationZ = arrowRotation }
                            )
                        }
                    }
                } else {
                    // Not found — show borderless tonal search option
                    val noMatchInteraction = remember { MutableInteractionSource() }
                    val noMatchPressed by noMatchInteraction.collectIsPressedAsState()

                    Surface(
                        onClick = {
                            showSearchField = true
                            manualQuery = com.akshay.musicplayer.data.remote.OnlineMusicRepository.cleanSearchQuery(
                                matchResult.spotifyTrack.title,
                                matchResult.spotifyTrack.artist
                            )
                            if (matchResult.alternativeResults.isEmpty()) {
                                onRetrySearch(manualQuery)
                            }
                        },
                        interactionSource = noMatchInteraction,
                        shape = RoundedCornerShape(18.dp),
                        color = Color(0xFFFF453A).copy(alpha = if (isDarkMode) 0.14f else 0.10f),
                        modifier = Modifier
                            .expressivePressScale(pressed = noMatchPressed, pressedScale = 0.98f)
                            .fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 56.dp)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ExpressiveIconBadge(
                                imageVector = Icons.Default.SearchOff,
                                contentDescription = null,
                                containerColor = Color(0xFFFF453A).copy(alpha = 0.18f),
                                contentColor = Color(0xFFFF453A),
                                shape = ExpressiveSquircleShape,
                                size = 36.dp,
                                iconSize = 18.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("No match found", color = Color(0xFFFF453A), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                                Text("Tap to search YouTube and match this song", color = textSub, fontSize = 11.5.sp)
                            }
                            Icon(Icons.Default.Search, contentDescription = "Manual Search", tint = AccentOrange, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }

            // ── Manual Search Field ──
            AnimatedVisibility(
                visible = showSearchField || (matchResult.showAlternatives && matchResult.alternativeResults.isNotEmpty()),
                enter = expandVertically(ExpressiveMotion.spatialSpring()) + fadeIn(),
                exit = shrinkVertically(ExpressiveMotion.effectsSpring()) + fadeOut()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Search input
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(innerTonalBg)
                            .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Search, contentDescription = null, tint = textSub, modifier = Modifier.size(18.dp))
                        BasicTextField(
                            value = manualQuery,
                            onValueChange = { manualQuery = it },
                            textStyle = TextStyle(color = textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                            singleLine = true,
                            cursorBrush = SolidColor(AccentOrange),
                            modifier = Modifier.weight(1f),
                            decorationBox = { inner ->
                                Box {
                                    if (manualQuery.isEmpty()) Text("Search YouTube...", color = textSub.copy(alpha = 0.6f), fontSize = 13.sp)
                                    inner()
                                }
                            }
                        )
                        if (manualQuery.isNotBlank()) {
                            val searchBtnInteraction = remember { MutableInteractionSource() }
                            val isSearchBtnPressed by searchBtnInteraction.collectIsPressedAsState()

                            Surface(
                                shape = ExpressivePillShape,
                                color = AccentOrange,
                                modifier = Modifier
                                    .expressivePressScale(pressed = isSearchBtnPressed)
                                    .clip(ExpressivePillShape)
                                    .clickable(interactionSource = searchBtnInteraction, indication = null) {
                                        onRetrySearch(manualQuery)
                                    }
                            ) {
                                Text(
                                    "Search",
                                    color = inkOn(AccentOrange),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    // Alternative results list
                    if (matchResult.alternativeResults.isNotEmpty()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = innerTonalBg
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                                matchResult.alternativeResults.forEachIndexed { altIndex, alt ->
                                    val isSelected = matchResult.matchedTrack?.id == alt.id
                                    AlternativeTrackRow(
                                        alt = alt,
                                        isSelected = isSelected,
                                        isDarkMode = isDarkMode,
                                        textPrimary = textPrimary,
                                        textSub = textSub,
                                        onClick = { onSelectMatch(alt) }
                                    )

                                    if (altIndex < matchResult.alternativeResults.size - 1) {
                                        HorizontalDivider(color = dividerColor)
                                    }
                                }
                            }
                        }
                    }

                    // Searching indicator
                    if (matchResult.isSearching) {
                        Row(
                            modifier = Modifier.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ExpressiveLoadingIndicator(color = AccentOrange, size = 18.dp)
                            Text("Searching...", color = textSub, fontFamily = ActiveAppFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Dynamic 4-quadrant artwork card for Spotify import.
 * When artwork is missing or during track matching, displays a 2x2 collage of real-time
 * matched song artworks with a smooth looping radar/wave sweep animation across the 4 quadrants.
 * Seamlessly transitions to the authentic playlist cover art when available.
 */
@Composable
private fun SpotifyAnimatedArtworkCard(
    playlistArtworkUrl: String?,
    matchResults: List<TrackMatchResult>,
    isMatching: Boolean,
    modifier: Modifier = Modifier
) {
    val showQuadrantPreview = isMatching || playlistArtworkUrl.isNullOrBlank()

    val matchedArtworks = remember(matchResults) {
        matchResults.mapNotNull { it.matchedTrack?.artworkUrl?.takeIf { url -> url.isNotBlank() } }.take(4)
    }

    val infiniteTransition = rememberInfiniteTransition(label = "SpotifyRadarTransition")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "radarPhase"
    )

    val cardContainerBg = MaterialTheme.colorScheme.surfaceContainerLowest

    Box(
        modifier = modifier
            .size(72.dp)
            .shadow(
                elevation = if (isMatching) 8.dp else 4.dp,
                shape = ExpressiveSquircleShape,
                ambientColor = SpotifyGreen.copy(alpha = if (isMatching) 0.35f else 0.15f),
                spotColor = Color.Black.copy(alpha = 0.3f)
            )
            .clip(ExpressiveSquircleShape)
            .background(cardContainerBg),
        contentAlignment = Alignment.Center
    ) {
        Crossfade(
            targetState = showQuadrantPreview,
            animationSpec = tween(durationMillis = 350),
            label = "ArtworkPreviewCrossfade"
        ) { isQuadrant ->
            if (isQuadrant) {
                SpotifyQuadrantGrid(
                    matchedArtworks = matchedArtworks,
                    phase = if (isMatching) phase else -1f,
                    isMatching = isMatching
                )
            } else {
                com.akshay.musicplayer.ui.components.SmartArtworkImage(
                    artworkUrl = playlistArtworkUrl ?: "",
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    thumbnailQuality = "Medium (480p)"
                )
            }
        }
    }
}

@Composable
private fun SpotifyQuadrantGrid(
    matchedArtworks: List<String>,
    phase: Float,
    isMatching: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithContent {
                drawContent()
                if (isMatching && phase >= 0f) {
                    val sweepProgress = phase / 4f
                    val travelDistance = size.width + size.height + 60f
                    val currentX = (sweepProgress * travelDistance) - 30f
                    drawLine(
                        color = SpotifyGreen.copy(alpha = 0.22f),
                        start = androidx.compose.ui.geometry.Offset(currentX, -15f),
                        end = androidx.compose.ui.geometry.Offset(currentX - size.height - 30f, size.height + 15f),
                        strokeWidth = 14.dp.toPx()
                    )
                }
            }
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                SpotifyQuadrantItem(
                    index = 0,
                    artworkUrl = matchedArtworks.getOrNull(0),
                    phase = phase,
                    isMatching = isMatching,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                SpotifyQuadrantItem(
                    index = 1,
                    artworkUrl = matchedArtworks.getOrNull(1),
                    phase = phase,
                    isMatching = isMatching,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                SpotifyQuadrantItem(
                    index = 2,
                    artworkUrl = matchedArtworks.getOrNull(2),
                    phase = phase,
                    isMatching = isMatching,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                SpotifyQuadrantItem(
                    index = 3,
                    artworkUrl = matchedArtworks.getOrNull(3),
                    phase = phase,
                    isMatching = isMatching,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        }
    }
}

private fun calculateQuadrantIntensity(phase: Float, index: Int): Float {
    if (phase < 0f) return 0f
    // Clockwise order: 0 (TL) -> 1 (TR) -> 3 (BR) -> 2 (BL)
    val order = when (index) {
        0 -> 0
        1 -> 1
        3 -> 2
        2 -> 3
        else -> index
    }
    val diff = ((phase - order + 2f) % 4f + 4f) % 4f - 2f
    return if (diff >= -1f && diff <= 1f) {
        val cosVal = kotlin.math.cos(diff * (Math.PI / 2.0).toFloat())
        (cosVal * cosVal).coerceIn(0f, 1f)
    } else {
        0f
    }
}

@Composable
private fun SpotifyQuadrantItem(
    index: Int,
    artworkUrl: String?,
    phase: Float,
    isMatching: Boolean,
    modifier: Modifier = Modifier
) {
    val intensity = if (isMatching) calculateQuadrantIntensity(phase, index) else 0f
    val itemBg = MaterialTheme.colorScheme.surfaceContainerHigh

    Box(
        modifier = modifier
            .background(itemBg)
            .drawWithContent {
                drawContent()
                if (intensity > 0.005f) {
                    drawRect(color = SpotifyGreen.copy(alpha = 0.30f * intensity))
                    drawCircle(
                        color = Color.White.copy(alpha = 0.20f * intensity),
                        radius = size.minDimension * 0.45f
                    )
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Crossfade(
            targetState = artworkUrl,
            animationSpec = tween(durationMillis = 300),
            label = "quadrantArt_$index"
        ) { url ->
            if (!url.isNullOrBlank()) {
                com.akshay.musicplayer.ui.components.SmartArtworkImage(
                    artworkUrl = url,
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val scale = 1f + 0.04f * intensity
                            scaleX = scale
                            scaleY = scale
                        },
                    contentScale = ContentScale.Crop,
                    thumbnailQuality = "Low (Fast)"
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(SpotifyGreen.copy(alpha = 0.08f + 0.16f * intensity)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = SpotifyGreen.copy(alpha = 0.35f + 0.55f * intensity),
                        modifier = Modifier
                            .size(13.dp)
                            .graphicsLayer {
                                val scale = 1f + 0.15f * intensity
                                scaleX = scale
                                scaleY = scale
                            }
                    )
                }
            }
        }
    }
}
