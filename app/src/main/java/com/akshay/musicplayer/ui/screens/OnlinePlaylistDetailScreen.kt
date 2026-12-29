package com.akshay.musicplayer.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import com.akshay.musicplayer.ui.viewmodel.DownloadProgress
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.akshay.musicplayer.domain.models.TrackEntity
import com.akshay.musicplayer.ui.viewmodel.PlayerViewModel
import kotlinx.coroutines.launch

import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import com.akshay.musicplayer.ui.components.AddToPlaylistBottomSheet
import com.akshay.musicplayer.ui.components.EqualizerBarsAnimation
import com.akshay.musicplayer.ui.components.ExpressiveCircularWavyProgress
import com.akshay.musicplayer.ui.components.ExpressiveContainedLoadingIndicator
import com.akshay.musicplayer.ui.components.ExpressiveIconBadge
import com.akshay.musicplayer.ui.components.LivingShapeBackdrop
import com.akshay.musicplayer.ui.components.LocalBottomOverlayPadding
import com.akshay.musicplayer.ui.components.expressiveSegmentedShape
import com.akshay.musicplayer.ui.theme.ExpressiveClover4Shape
import com.akshay.musicplayer.ui.theme.ExpressiveCookie9Shape
import com.akshay.musicplayer.ui.theme.ExpressiveMotion
import com.akshay.musicplayer.ui.theme.ExpressivePillShape
import com.akshay.musicplayer.ui.theme.ExpressiveSoftBurstShape
import com.akshay.musicplayer.ui.theme.ExpressiveSquircleShape
import com.akshay.musicplayer.ui.theme.ActiveAppFontFamily
import com.akshay.musicplayer.ui.theme.tabularTextStyle

private val AccentOrange: Color
    @Composable
    get() = MaterialTheme.colorScheme.primary

private val TextSecondary: Color
    @Composable
    get() = MaterialTheme.colorScheme.onSurfaceVariant

@Composable
fun OnlinePlaylistDetailScreen(
    title: String,
    subtitle: String?,
    description: String? = null,
    gradientColors: List<Color>,
    tracks: List<TrackEntity>,
    isLoading: Boolean,
    isCustomUserPlaylist: Boolean = false,
    isDarkMode: Boolean = true,
    viewModel: PlayerViewModel? = null,
    artworkUrl: String? = null,
    onBackClick: () -> Unit,
    onPlayAllClick: () -> Unit,
    onShuffleClick: (() -> Unit)? = null,
    onPlayNextClick: (() -> Unit)? = null,
    onAddToQueueClick: (() -> Unit)? = null,
    onTrackClick: (Int) -> Unit,
    onRemoveTrack: ((TrackEntity) -> Unit)? = null,
    onMoveTrack: ((fromIndex: Int, toIndex: Int) -> Unit)? = null,
    onDownloadTrack: ((TrackEntity) -> Unit)? = null,
    onDeletePlaylist: (() -> Unit)? = null,
    onRenamePlaylist: ((String) -> Unit)? = null,
    onEditPlaylistDetails: ((name: String, description: String) -> Unit)? = null,
    spotifyUrl: String? = null,
    onSyncSpotify: (() -> Unit)? = null,
    onLinkSpotify: ((String) -> Unit)? = null,
    onUnlinkSpotify: (() -> Unit)? = null
) {
    var searchQuery by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }

    androidx.activity.compose.BackHandler {
        if (showSearch) {
            showSearch = false
            searchQuery = ""
        } else {
            onBackClick()
        }
    }
    var showMenu by remember { mutableStateOf(false) }
    var showDownloadDialog by remember { mutableStateOf(false) }
    var showAddToPlaylist by remember { mutableStateOf(false) }
    var selectedTrackForPlaylist by remember { mutableStateOf<TrackEntity?>(null) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showLinkSpotifyDialog by remember { mutableStateOf(false) }

    val colorScheme = MaterialTheme.colorScheme
    val accent = colorScheme.primary
    val onAccent = colorScheme.onPrimary
    val textPrimary = colorScheme.onSurface
    val textSecondary = colorScheme.onSurfaceVariant
    val tonalSurface = colorScheme.surfaceContainerHigh
    val menuContainerColor = colorScheme.surfaceContainerHigh
    val dialogFieldBg = colorScheme.surfaceContainer
    val menuShape = RoundedCornerShape(22.dp)
    val menuTextPrimary = colorScheme.onSurface
    val menuIconTint = colorScheme.onSurfaceVariant
    val context = LocalContext.current
    var displayTracks by remember(tracks) { mutableStateOf(tracks) }
    var initialDragIndex by remember { mutableStateOf<Int?>(null) }
    var draggedIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val itemHeightPx = with(LocalDensity.current) { 68.dp.toPx() }

    val playbackState by viewModel?.playbackState?.collectAsState() ?: remember { mutableStateOf(null) }
    val currentPlayingId = playbackState?.currentTrackId
    val isPlaybackPlaying = playbackState?.isPlaying == true

    val downloadStates by viewModel?.downloadStates?.collectAsState() ?: remember { mutableStateOf(emptyMap()) }
    val activeDownloads = remember(downloadStates, displayTracks) {
        displayTracks.mapNotNull { track -> downloadStates[track.id] }.filter { it.isDownloading }
    }

    val filteredTracks = remember(searchQuery, displayTracks) {
        if (searchQuery.isBlank()) displayTracks
        else {
            val q = searchQuery.trim().lowercase()
            displayTracks.filter { com.akshay.musicplayer.data.remote.OnlineMusicRepository.isQueryMatch(it.title, it.artist, q) }
        }
    }

    val totalDurationMs = remember(tracks) { tracks.sumOf { it.duration } }
    val durationFormatted = remember(totalDurationMs) {
        val totalSec = totalDurationMs / 1000
        val hours = totalSec / 3600
        val mins = (totalSec % 3600) / 60
        when {
            hours > 0 && mins > 0 -> "${hours} hr ${mins} min"
            hours > 0 -> "${hours} hr"
            mins > 0 -> "${mins} min"
            else -> "${totalSec} sec"
        }
    }

    val dynamicGradient = com.akshay.musicplayer.ui.utils.rememberPlaylistGradient(
        tracks = tracks,
        title = title,
        fallbackGradient = if (gradientColors.isNotEmpty() && gradientColors != listOf(Color(0xFF8E2DE2), Color(0xFF4A00E0))) gradientColors else null
    )

    if (showAddToPlaylist && viewModel != null) {
        AddToPlaylistBottomSheet(
            tracks = displayTracks,
            viewModel = viewModel,
            isDarkMode = isDarkMode,
            onDismiss = { showAddToPlaylist = false }
        )
    }

    if (selectedTrackForPlaylist != null && viewModel != null) {
        AddToPlaylistBottomSheet(
            track = selectedTrackForPlaylist,
            viewModel = viewModel,
            isDarkMode = isDarkMode,
            onDismiss = { selectedTrackForPlaylist = null }
        )
    }


    if (showRenameDialog && (onEditPlaylistDetails != null || onRenamePlaylist != null)) {
        EditPlaylistDetailsDialog(
            initialName = title,
            initialDescription = description ?: "",
            isDarkMode = isDarkMode,
            onConfirm = { newName, newDesc ->
                if (onEditPlaylistDetails != null) {
                    onEditPlaylistDetails(newName, newDesc)
                } else if (onRenamePlaylist != null) {
                    onRenamePlaylist(newName)
                }
                showRenameDialog = false
            },
            onDismiss = { showRenameDialog = false }
        )
    }

    if (showDeleteConfirmDialog && onDeletePlaylist != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            shape = RoundedCornerShape(28.dp),
            title = {
                Text(
                    "Delete Playlist",
                    color = textPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 21.sp,
                    letterSpacing = (-0.4).sp
                )
            },
            text = { Text("Are you sure you want to delete \"$title\"?", color = textSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirmDialog = false
                        onDeletePlaylist()
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    shape = ExpressivePillShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF453A))
                ) {
                    Text("Delete", color = Color.White, fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteConfirmDialog = false },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    shape = ExpressivePillShape
                ) {
                    Text("Cancel", color = textSecondary, fontWeight = FontWeight.SemiBold)
                }
            },
            containerColor = menuContainerColor
        )
    }

    if (showLinkSpotifyDialog && onLinkSpotify != null) {
        var inputUrl by remember(spotifyUrl) { mutableStateOf(spotifyUrl ?: "") }
        AlertDialog(
            onDismissRequest = { showLinkSpotifyDialog = false },
            shape = RoundedCornerShape(28.dp),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ExpressiveIconBadge(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        containerColor = Color(0xFF1DB954).copy(alpha = 0.2f),
                        contentColor = Color(0xFF1DB954),
                        shape = ExpressiveCookie9Shape,
                        size = 36.dp,
                        iconSize = 18.dp
                    )
                    Text(
                        if (spotifyUrl.isNullOrBlank()) "Link Spotify Playlist" else "Edit Spotify Link",
                        color = textPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 19.sp,
                        letterSpacing = (-0.3).sp
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Paste a public Spotify playlist link to enable 1-tap syncing of newly added songs into this playlist.",
                        color = textSecondary,
                        fontSize = 13.sp
                    )
                    OutlinedTextField(
                        value = inputUrl,
                        onValueChange = { inputUrl = it },
                        placeholder = { Text("https://open.spotify.com/playlist/...", color = textSecondary.copy(alpha = 0.6f), fontSize = 13.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedContainerColor = dialogFieldBg,
                            unfocusedContainerColor = dialogFieldBg,
                            focusedTextColor = textPrimary,
                            unfocusedTextColor = textPrimary,
                            cursorColor = Color(0xFF1DB954)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!spotifyUrl.isNullOrBlank() && onUnlinkSpotify != null) {
                        TextButton(
                            onClick = {
                                onUnlinkSpotify()
                                showLinkSpotifyDialog = false
                            },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            shape = ExpressivePillShape,
                            colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFFF453A))
                        ) {
                            Icon(Icons.Default.LinkOff, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Unlink Spotify Playlist", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = inputUrl.trim()
                        if (trimmed.isNotBlank()) {
                            onLinkSpotify(trimmed)
                            showLinkSpotifyDialog = false
                        }
                    },
                    enabled = inputUrl.isNotBlank(),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    shape = ExpressivePillShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF1DB954),
                        disabledContainerColor = dialogFieldBg
                    )
                ) {
                    Text(if (spotifyUrl.isNullOrBlank()) "Link & Sync" else "Save", color = Color(0xFF0A1F12), fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showLinkSpotifyDialog = false },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    shape = ExpressivePillShape
                ) {
                    Text("Cancel", color = textSecondary, fontWeight = FontWeight.SemiBold)
                }
            },
            containerColor = menuContainerColor
        )
    }

    val bottomClearance = LocalBottomOverlayPadding.current +
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = bottomClearance)
        ) {
            // Top Hero Banner Gradient starting from y=0
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    dynamicGradient.firstOrNull() ?: colorScheme.primaryContainer,
                                    dynamicGradient.lastOrNull() ?: colorScheme.surfaceContainerHigh,
                                    colorScheme.background
                                )
                            )
                        )
                        .statusBarsPadding()
                        .padding(bottom = 22.dp)
                ) {
                    // Living animated M3E shapes backdrop
                    LivingShapeBackdrop(
                        modifier = Modifier.matchParentSize(),
                        seedKey = title,
                        colors = listOf(
                            Color.White.copy(alpha = 0.10f),
                            colorScheme.primaryContainer.copy(alpha = 0.22f),
                            colorScheme.tertiaryContainer.copy(alpha = 0.18f)
                        ),
                        shapeCount = 3
                    )

                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Header with Back Button, Title, Search Toggle, and 3-Dots Menu
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(
                                onClick = onBackClick,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.24f))
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = Color.White
                                )
                            }
                            Text(
                                text = title,
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.3).sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp)
                            )

                            // Search button
                            IconButton(
                                onClick = { showSearch = !showSearch },
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (showSearch || searchQuery.isNotEmpty()) accent
                                        else Color.Black.copy(alpha = 0.24f)
                                    )
                            ) {
                                Icon(
                                    Icons.Default.Search,
                                    contentDescription = "Search in playlist",
                                    tint = if (showSearch || searchQuery.isNotEmpty()) onAccent else Color.White
                                )
                            }

                            // Top Bar 3-dots Menu for Playlist Management / Library / Share
                            Box {
                                IconButton(
                                    onClick = { showMenu = true },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.24f))
                                ) {
                                    Icon(
                                        Icons.Default.MoreVert,
                                        contentDescription = "Playlist Management",
                                        tint = Color.White
                                    )
                                }

                                DropdownMenu(
                                    expanded = showMenu,
                                    onDismissRequest = { showMenu = false },
                                    shape = menuShape,
                                    containerColor = menuContainerColor,
                                    shadowElevation = 12.dp
                                ) {
                                    if (onSyncSpotify != null) {
                                        DropdownMenuItem(
                                            text = {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                    Icon(Icons.Default.Sync, contentDescription = null, tint = Color(0xFF1DB954), modifier = Modifier.size(18.dp))
                                                    Text("Sync with Spotify", color = menuTextPrimary, fontWeight = FontWeight.Medium)
                                                }
                                            },
                                            onClick = {
                                                showMenu = false
                                                onSyncSpotify()
                                            },
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp).clip(RoundedCornerShape(14.dp))
                                        )
                                    }

                                    if (onLinkSpotify != null) {
                                        DropdownMenuItem(
                                            text = {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                    Icon(Icons.Default.Link, contentDescription = null, tint = Color(0xFF1DB954), modifier = Modifier.size(18.dp))
                                                    Text(if (spotifyUrl.isNullOrBlank()) "Link Spotify playlist" else "Edit Spotify link", color = menuTextPrimary, fontWeight = FontWeight.Medium)
                                                }
                                            },
                                            onClick = {
                                                showMenu = false
                                                showLinkSpotifyDialog = true
                                            },
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp).clip(RoundedCornerShape(14.dp))
                                        )
                                    }

                                    if (onEditPlaylistDetails != null || onRenamePlaylist != null) {
                                        DropdownMenuItem(
                                            text = {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                    Icon(Icons.Default.Edit, contentDescription = null, tint = menuIconTint, modifier = Modifier.size(18.dp))
                                                    Text("Edit playlist", color = menuTextPrimary, fontWeight = FontWeight.Medium)
                                                }
                                            },
                                            onClick = {
                                                showMenu = false
                                                showRenameDialog = true
                                            },
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp).clip(RoundedCornerShape(14.dp))
                                        )
                                    }

                                    DropdownMenuItem(
                                        text = {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                                Text(if (isCustomUserPlaylist) "Add to another playlist" else "Save to My Music", color = menuTextPrimary, fontWeight = FontWeight.Medium)
                                            }
                                        },
                                        onClick = {
                                            showMenu = false
                                            showAddToPlaylist = true
                                        },
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp).clip(RoundedCornerShape(14.dp))
                                    )

                                    DropdownMenuItem(
                                        text = {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Icon(Icons.Default.Share, contentDescription = null, tint = menuIconTint, modifier = Modifier.size(18.dp))
                                                Text("Share playlist", color = menuTextPrimary, fontWeight = FontWeight.Medium)
                                            }
                                        },
                                        onClick = {
                                            showMenu = false
                                            val shareText = buildString {
                                                append("Check out \"$title\" playlist on Mueso:\n")
                                                displayTracks.take(15).forEachIndexed { i, t ->
                                                    append("${i + 1}. ${t.title} - ${t.artist}\n")
                                                }
                                                if (displayTracks.size > 15) append("... and ${displayTracks.size - 15} more songs")
                                            }
                                            val sendIntent = android.content.Intent().apply {
                                                action = android.content.Intent.ACTION_SEND
                                                putExtra(android.content.Intent.EXTRA_TEXT, shareText)
                                                type = "text/plain"
                                            }
                                            context.startActivity(android.content.Intent.createChooser(sendIntent, "Share Playlist"))
                                        },
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp).clip(RoundedCornerShape(14.dp))
                                    )

                                    if (onDeletePlaylist != null) {
                                        DropdownMenuItem(
                                            text = {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                    Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFFF5252), modifier = Modifier.size(18.dp))
                                                    Text("Delete playlist", color = Color(0xFFFF5252), fontWeight = FontWeight.SemiBold)
                                                }
                                            },
                                            onClick = {
                                                showMenu = false
                                                showDeleteConfirmDialog = true
                                            },
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp).clip(RoundedCornerShape(14.dp))
                                        )
                                    }
                                }
                            }
                        }

                        // Search Bar if toggled
                        AnimatedVisibility(
                            visible = showSearch,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Find in playlist...", color = Color.White.copy(alpha = 0.65f), fontSize = 13.5.sp) },
                                singleLine = true,
                                leadingIcon = {
                                    Icon(Icons.Default.Search, contentDescription = null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
                                },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(48.dp)) {
                                            Icon(Icons.Default.Close, contentDescription = "Clear", tint = Color.White, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                shape = ExpressivePillShape,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color.Transparent,
                                    unfocusedBorderColor = Color.Transparent,
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    cursorColor = Color.White,
                                    focusedContainerColor = Color.Black.copy(alpha = 0.38f),
                                    unfocusedContainerColor = Color.Black.copy(alpha = 0.24f)
                                )
                            )
                        }

                        // Centered Hero Cover Art Card
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            val effectiveArtworkUrl = remember(artworkUrl, tracks, isCustomUserPlaylist) {
                                artworkUrl?.takeIf { it.isNotBlank() }
                                    ?: if (!isCustomUserPlaylist) tracks.firstOrNull { !it.artworkUrl.isNullOrBlank() }?.artworkUrl else null
                            }
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(216.dp)) {
                                LivingShapeBackdrop(
                                    modifier = Modifier.fillMaxSize(),
                                    seedKey = "hero_art_$title",
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.14f),
                                        colorScheme.tertiaryContainer.copy(alpha = 0.20f)
                                    ),
                                    shapeCount = 2
                                )
                                if (!effectiveArtworkUrl.isNullOrBlank()) {
                                    com.akshay.musicplayer.ui.components.SmartArtworkImage(
                                        artworkUrl = effectiveArtworkUrl,
                                        contentDescription = title,
                                        modifier = Modifier
                                            .size(168.dp)
                                            .shadow(
                                                elevation = 14.dp,
                                                shape = RoundedCornerShape(28.dp),
                                                ambientColor = Color.Black.copy(alpha = 0.35f),
                                                spotColor = Color.Black.copy(alpha = 0.45f)
                                            )
                                            .clip(RoundedCornerShape(28.dp)),
                                        thumbnailQuality = "Medium (480p)"
                                    )
                                } else {
                                    com.akshay.musicplayer.ui.components.PlaylistCollageArt(
                                        tracks = tracks,
                                        modifier = Modifier
                                            .size(168.dp)
                                            .shadow(
                                                elevation = 14.dp,
                                                shape = RoundedCornerShape(28.dp),
                                                ambientColor = Color.Black.copy(alpha = 0.35f),
                                                spotColor = Color.Black.copy(alpha = 0.45f)
                                            ),
                                        cornerRadius = 28.dp,
                                        fallbackGradient = dynamicGradient
                                    )
                                }
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = title,
                                    color = Color.White,
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.5).sp,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!description.isNullOrBlank()) {
                                    Text(
                                        text = description,
                                        color = Color.White.copy(alpha = 0.85f),
                                        fontSize = 12.5.sp,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    )
                                } else if (!subtitle.isNullOrBlank()) {
                                    Text(
                                        text = subtitle,
                                        color = Color.White.copy(alpha = 0.82f),
                                        fontSize = 13.sp,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .clip(ExpressivePillShape)
                                        .background(Color.Black.copy(alpha = 0.24f))
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = if (totalDurationMs > 0) "${tracks.size} tracks  •  $durationFormatted" else "${tracks.size} tracks",
                                        color = Color.White.copy(alpha = 0.88f),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        style = TextStyle(fontFeatureSettings = "tnum")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Action Controls Bar (M3E SplitButtonLayout + Shuffle + More Menu)
            item {
                var showSplitMenu by remember { mutableStateOf(false) }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val actionEnabled = tracks.isNotEmpty() && !isLoading
                        Box {
                            val leadingShapes = SplitButtonDefaults.leadingButtonShapesFor(SplitButtonDefaults.MediumContainerHeight)
                            val trailingShapes = SplitButtonDefaults.trailingButtonShapesFor(SplitButtonDefaults.MediumContainerHeight)
                            val primaryColors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = onAccent,
                                disabledContainerColor = tonalSurface,
                                disabledContentColor = textSecondary
                            )
                            SplitButtonLayout(
                                leadingButton = {
                                    SplitButtonDefaults.LeadingButton(
                                        onClick = onPlayAllClick,
                                        enabled = actionEnabled,
                                        modifier = Modifier.heightIn(min = 50.dp),
                                        shapes = leadingShapes,
                                        colors = primaryColors
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(SplitButtonDefaults.LeadingIconSize))
                                        Spacer(modifier = Modifier.size(ButtonDefaults.IconSpacing))
                                        Text("Play All", fontFamily = ActiveAppFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, maxLines = 1)
                                    }
                                },
                                trailingButton = {
                                    SplitButtonDefaults.TrailingButton(
                                        checked = showSplitMenu,
                                        onCheckedChange = { if (actionEnabled) showSplitMenu = it },
                                        enabled = actionEnabled,
                                        modifier = Modifier.heightIn(min = 50.dp),
                                        shapes = trailingShapes,
                                        colors = primaryColors
                                    ) {
                                        val rotation by animateFloatAsState(
                                            targetValue = if (showSplitMenu) 180f else 0f,
                                            animationSpec = ExpressiveMotion.spatialSpring(),
                                            label = "onlineSplitChevron"
                                        )
                                        Icon(
                                            Icons.Default.KeyboardArrowDown,
                                            contentDescription = "Quick play options",
                                            modifier = Modifier
                                                .size(SplitButtonDefaults.TrailingIconSize)
                                                .graphicsLayer { rotationZ = rotation }
                                        )
                                    }
                                }
                            )

                            DropdownMenu(
                                expanded = showSplitMenu,
                                onDismissRequest = { showSplitMenu = false },
                                shape = menuShape,
                                containerColor = menuContainerColor,
                                shadowElevation = 12.dp
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Shuffle play", color = menuTextPrimary, fontFamily = ActiveAppFontFamily, fontWeight = FontWeight.SemiBold) },
                                    leadingIcon = { Icon(Icons.Default.Shuffle, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp)) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    onClick = {
                                        showSplitMenu = false
                                        if (onShuffleClick != null) onShuffleClick()
                                        else viewModel?.playOnlineShuffle(filteredTracks)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Start mix / Radio", color = menuTextPrimary, fontFamily = ActiveAppFontFamily, fontWeight = FontWeight.SemiBold) },
                                    leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp)) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    onClick = {
                                        showSplitMenu = false
                                        if (tracks.isNotEmpty()) {
                                            viewModel?.startMix(filteredTracks)
                                            android.widget.Toast.makeText(context, "Starting Mix...", android.widget.Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Play next", color = menuTextPrimary, fontFamily = ActiveAppFontFamily, fontWeight = FontWeight.Medium) },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistPlay, contentDescription = null, tint = menuIconTint, modifier = Modifier.size(18.dp)) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    onClick = {
                                        showSplitMenu = false
                                        if (onPlayNextClick != null) onPlayNextClick()
                                        else {
                                            viewModel?.playNextTracks(filteredTracks)
                                            android.widget.Toast.makeText(context, "Playing next after current song", android.widget.Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                )
                            }
                        }

                        // Shuffle Tonal Pill Button
                        FilledTonalButton(
                            onClick = {
                                if (onShuffleClick != null) onShuffleClick()
                                else viewModel?.playOnlineShuffle(filteredTracks)
                            },
                            enabled = actionEnabled,
                            shape = ExpressivePillShape,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = colorScheme.secondaryContainer,
                                contentColor = colorScheme.onSecondaryContainer,
                                disabledContainerColor = tonalSurface.copy(alpha = 0.5f)
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                        ) {
                            Icon(Icons.Default.Shuffle, contentDescription = "Shuffle", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Shuffle", fontFamily = ActiveAppFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
                        }

                        // 3-Dots Action Row Menu Button
                        var showActionMenu by remember { mutableStateOf(false) }
                        Box {
                            ExpressiveIconBadge(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "More Options",
                                containerColor = tonalSurface,
                                contentColor = if (tracks.isNotEmpty() && !isLoading) textPrimary else textSecondary.copy(alpha = 0.5f),
                                shape = ExpressiveCookie9Shape,
                                size = 48.dp,
                                iconSize = 21.dp,
                                onClick = {
                                    if (tracks.isNotEmpty() && !isLoading) showActionMenu = true
                                }
                            )

                            DropdownMenu(
                                expanded = showActionMenu,
                                onDismissRequest = { showActionMenu = false },
                                shape = menuShape,
                                containerColor = menuContainerColor,
                                shadowElevation = 12.dp
                            ) {
                                if (onSyncSpotify != null) {
                                    DropdownMenuItem(
                                        text = {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Icon(Icons.Default.Sync, contentDescription = null, tint = Color(0xFF1DB954), modifier = Modifier.size(18.dp))
                                                Text("Sync with Spotify", color = menuTextPrimary, fontWeight = FontWeight.Medium)
                                            }
                                        },
                                        onClick = {
                                            showActionMenu = false
                                            onSyncSpotify()
                                        },
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp).clip(RoundedCornerShape(14.dp))
                                    )
                                }
                                if (onLinkSpotify != null) {
                                    DropdownMenuItem(
                                        text = {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Icon(Icons.Default.Link, contentDescription = null, tint = Color(0xFF1DB954), modifier = Modifier.size(18.dp))
                                                Text(if (spotifyUrl.isNullOrBlank()) "Link Spotify playlist" else "Edit Spotify link", color = menuTextPrimary, fontWeight = FontWeight.Medium)
                                            }
                                        },
                                        onClick = {
                                            showActionMenu = false
                                            showLinkSpotifyDialog = true
                                        },
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp).clip(RoundedCornerShape(14.dp))
                                    )
                                }
                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                            Text("Start mix", color = menuTextPrimary, fontWeight = FontWeight.Medium)
                                        }
                                    },
                                    onClick = {
                                        showActionMenu = false
                                        if (tracks.isNotEmpty()) {
                                            viewModel?.startMix(filteredTracks)
                                            android.widget.Toast.makeText(context, "Starting Mix...", android.widget.Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp).clip(RoundedCornerShape(14.dp))
                                )

                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Icon(Icons.AutoMirrored.Filled.PlaylistPlay, contentDescription = null, tint = menuIconTint, modifier = Modifier.size(18.dp))
                                            Text("Play next", color = menuTextPrimary, fontWeight = FontWeight.Medium)
                                        }
                                    },
                                    onClick = {
                                        showActionMenu = false
                                        if (onPlayNextClick != null) {
                                            onPlayNextClick()
                                        } else {
                                            viewModel?.playNextTracks(filteredTracks)
                                            android.widget.Toast.makeText(context, "Playing next after current song", android.widget.Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp).clip(RoundedCornerShape(14.dp))
                                )

                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = null, tint = menuIconTint, modifier = Modifier.size(18.dp))
                                            Text("Add to queue", color = menuTextPrimary, fontWeight = FontWeight.Medium)
                                        }
                                    },
                                    onClick = {
                                        showActionMenu = false
                                        if (onAddToQueueClick != null) {
                                            onAddToQueueClick()
                                        } else {
                                            viewModel?.addTracksToQueue(filteredTracks)
                                            android.widget.Toast.makeText(context, "Added ${filteredTracks.size} track(s) to Queue", android.widget.Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp).clip(RoundedCornerShape(14.dp))
                                )

                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Icon(Icons.Default.Download, contentDescription = null, tint = menuIconTint, modifier = Modifier.size(18.dp))
                                            Text("Download playlist", color = menuTextPrimary, fontWeight = FontWeight.Medium)
                                        }
                                    },
                                    onClick = {
                                        showActionMenu = false
                                        showDownloadDialog = true
                                    },
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp).clip(RoundedCornerShape(14.dp))
                                )

                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                            Text("Save to playlist", color = menuTextPrimary, fontWeight = FontWeight.Medium)
                                        }
                                    },
                                    onClick = {
                                        showActionMenu = false
                                        showAddToPlaylist = true
                                    },
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp).clip(RoundedCornerShape(14.dp))
                                )

                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Icon(Icons.Default.Share, contentDescription = null, tint = menuIconTint, modifier = Modifier.size(18.dp))
                                            Text("Share", color = menuTextPrimary, fontWeight = FontWeight.Medium)
                                        }
                                    },
                                    onClick = {
                                        showActionMenu = false
                                        val shareText = buildString {
                                            append("Check out \"$title\" playlist on Mueso:\n")
                                            displayTracks.take(15).forEachIndexed { i, t ->
                                                append("${i + 1}. ${t.title} - ${t.artist}\n")
                                            }
                                            if (displayTracks.size > 15) append("... and ${displayTracks.size - 15} more songs")
                                        }
                                        val sendIntent = android.content.Intent().apply {
                                            action = android.content.Intent.ACTION_SEND
                                            putExtra(android.content.Intent.EXTRA_TEXT, shareText)
                                            type = "text/plain"
                                        }
                                        context.startActivity(android.content.Intent.createChooser(sendIntent, "Share Playlist"))
                                    },
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp).clip(RoundedCornerShape(14.dp))
                                )
                            }
                        }
                    }
                }
            }

            // Active Downloads Progress Banner Card
            if (activeDownloads.isNotEmpty()) {
                item {
                    val firstDl = activeDownloads.first()
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.14f)),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ExpressiveCircularWavyProgress(
                                progress = { firstDl.progress },
                                size = 34.dp,
                                color = accent,
                                trackColor = accent.copy(alpha = 0.2f)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Downloading ${activeDownloads.size} track(s)... (${(firstDl.progress * 100).toInt()}%)",
                                    color = textPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { firstDl.progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(ExpressivePillShape),
                                    color = accent,
                                    trackColor = accent.copy(alpha = 0.2f)
                                )
                            }
                            IconButton(
                                onClick = {
                                    displayTracks.forEach { trk ->
                                        if (downloadStates[trk.id]?.isDownloading == true) {
                                            viewModel?.cancelDownload(trk.id)
                                        }
                                    }
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Cancel All Downloads",
                                    tint = accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Loading Spinner
            if (isLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ExpressiveContainedLoadingIndicator(size = 56.dp)
                            Text("Loading playlist tracks...", color = TextSecondary, fontFamily = ActiveAppFontFamily, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            } else if (filteredTracks.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Box(
                                modifier = Modifier
                                    .size(96.dp)
                                    .clip(ExpressiveSoftBurstShape)
                                    .background(accent.copy(alpha = 0.12f))
                            )
                            ExpressiveIconBadge(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = null,
                                containerColor = accent.copy(alpha = 0.2f),
                                contentColor = accent,
                                shape = ExpressiveClover4Shape,
                                size = 60.dp,
                                iconSize = 28.dp
                            )
                        }
                        Text(
                            if (tracks.isEmpty()) "No tracks in this playlist yet" else "No matching tracks found",
                            color = textSecondary,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            } else {
                itemsIndexed(filteredTracks, key = { index, trk -> "${trk.id}_$index" }) { index, track ->
                    val isDragging = draggedIndex == index
                    val isPlaying = isPlaybackPlaying && track.id == currentPlayingId

                    OnlineTrackListItem(
                        index = index + 1,
                        totalCount = filteredTracks.size,
                        track = track,
                        isPlaying = isPlaying,
                        isCustomUserPlaylist = isCustomUserPlaylist,
                        isDarkMode = isDarkMode,
                        isDragging = isDragging,
                        dragOffsetY = if (isDragging) dragOffset else 0f,
                        downloadState = downloadStates[track.id],
                        onClick = { onTrackClick(index) },
                        onPlayNext = { trk ->
                            viewModel?.playNext(trk)
                            android.widget.Toast.makeText(context, "Playing next: ${trk.title}", android.widget.Toast.LENGTH_SHORT).show()
                        },
                        onAddToQueue = { trk ->
                            viewModel?.addToQueue(trk)
                            android.widget.Toast.makeText(context, "Added to queue: ${trk.title}", android.widget.Toast.LENGTH_SHORT).show()
                        },
                        onAddToPlaylist = { trk ->
                            selectedTrackForPlaylist = trk
                        },
                        onDownload = { trk ->
                            onDownloadTrack?.invoke(trk) ?: viewModel?.downloadOnlineTrack(context, trk)
                        },
                        onCancelDownload = { viewModel?.cancelDownload(track.id) },
                        onGoToArtist = { trk ->
                            viewModel?.setSearchQuery(trk.artist)
                        },
                        onShare = { trk ->
                            val sendIntent = android.content.Intent().apply {
                                action = android.content.Intent.ACTION_SEND
                                putExtra(android.content.Intent.EXTRA_TEXT, "Listening to \"${trk.title}\" by ${trk.artist} on Mueso")
                                type = "text/plain"
                            }
                            context.startActivity(android.content.Intent.createChooser(sendIntent, "Share Track"))
                        },
                        onMoveUp = if (isCustomUserPlaylist && onMoveTrack != null && searchQuery.isBlank() && index > 0) {
                            { onMoveTrack.invoke(index, index - 1) }
                        } else null,
                        onMoveDown = if (isCustomUserPlaylist && onMoveTrack != null && searchQuery.isBlank() && index < filteredTracks.size - 1) {
                            { onMoveTrack.invoke(index, index + 1) }
                        } else null,
                        onRemove = if (onRemoveTrack != null) {
                            { trk -> onRemoveTrack.invoke(trk) }
                        } else null,
                        dragModifier = if (isCustomUserPlaylist && onMoveTrack != null && searchQuery.isBlank()) {
                            Modifier.pointerInput(track.id) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        initialDragIndex = index
                                        draggedIndex = index
                                        dragOffset = 0f
                                        android.util.Log.d("MUESO_DRAG", "[OnlinePlaylist] Started dragging '${track.title}' from index $index")
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        dragOffset += dragAmount.y

                                        var current = draggedIndex ?: return@detectDragGesturesAfterLongPress

                                        while (dragOffset > itemHeightPx * 0.5f && current < displayTracks.size - 1) {
                                            val next = current + 1
                                            val list = displayTracks.toMutableList()
                                            val item = list.removeAt(current)
                                            list.add(next, item)
                                            displayTracks = list
                                            current = next
                                            draggedIndex = next
                                            dragOffset -= itemHeightPx
                                            android.util.Log.d("MUESO_DRAG", "[OnlinePlaylist] Locally moved '${track.title}' DOWN to index $next")
                                        }
                                        while (dragOffset < -itemHeightPx * 0.5f && current > 0) {
                                            val prev = current - 1
                                            val list = displayTracks.toMutableList()
                                            val item = list.removeAt(current)
                                            list.add(prev, item)
                                            displayTracks = list
                                            current = prev
                                            draggedIndex = prev
                                            dragOffset += itemHeightPx
                                            android.util.Log.d("MUESO_DRAG", "[OnlinePlaylist] Locally moved '${track.title}' UP to index $prev")
                                        }
                                    },
                                    onDragEnd = {
                                        val start = initialDragIndex
                                        val finalIdx = draggedIndex
                                        if (start != null && finalIdx != null && start != finalIdx) {
                                            onMoveTrack.invoke(start, finalIdx)
                                            android.util.Log.d("MUESO_DRAG", "[OnlinePlaylist] Drag finished! Committed move from $start -> $finalIdx")
                                        }
                                        draggedIndex = null
                                        initialDragIndex = null
                                        dragOffset = 0f
                                    },
                                    onDragCancel = {
                                        val start = initialDragIndex
                                        val finalIdx = draggedIndex
                                        if (start != null && finalIdx != null && start != finalIdx) {
                                            onMoveTrack.invoke(start, finalIdx)
                                            android.util.Log.d("MUESO_DRAG", "[OnlinePlaylist] Drag end/cancel! Committed move from $start -> $finalIdx")
                                        }
                                        draggedIndex = null
                                        initialDragIndex = null
                                        dragOffset = 0f
                                    }
                                )
                            }
                        } else Modifier
                    )
                }
            }
        }

        if (showDownloadDialog) {
            DownloadPlaylistDialog(
                playlistTitle = title,
                tracks = tracks,
                isDarkMode = isDarkMode,
                onConfirmDownload = { selectedTracks ->
                    selectedTracks.forEach { track ->
                        onDownloadTrack?.invoke(track) ?: viewModel?.downloadOnlineTrack(context, track)
                    }
                    showDownloadDialog = false
                    android.widget.Toast.makeText(context, "Downloading ${selectedTracks.size} tracks...", android.widget.Toast.LENGTH_SHORT).show()
                },
                onDismiss = { showDownloadDialog = false }
            )
        }
    }
}

@Composable
private fun DownloadPlaylistDialog(
    playlistTitle: String,
    tracks: List<TrackEntity>,
    isDarkMode: Boolean = true,
    onConfirmDownload: (List<TrackEntity>) -> Unit,
    onDismiss: () -> Unit
) {
    val selectedTracks = remember(tracks) { mutableStateListOf<TrackEntity>().apply { addAll(tracks) } }
    val colorScheme = MaterialTheme.colorScheme
    val accent = colorScheme.primary
    val onAccent = colorScheme.onPrimary
    val dialogBg = colorScheme.surfaceContainerHigh
    val textPrimary = colorScheme.onSurface
    val textSub = colorScheme.onSurfaceVariant
    val itemBg = colorScheme.surfaceContainer

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.fillMaxWidth(0.95f),
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
        shape = RoundedCornerShape(28.dp),
        containerColor = dialogBg,
        title = {
            Column {
                Text(
                    "Download Playlist",
                    color = textPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 21.sp,
                    letterSpacing = (-0.4).sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text("Select tracks to download offline", color = textSub, fontSize = 12.5.sp)
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${selectedTracks.size} of ${tracks.size} selected",
                        color = accent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                    TextButton(
                        onClick = {
                            if (selectedTracks.size == tracks.size) {
                                selectedTracks.clear()
                            } else {
                                selectedTracks.clear()
                                selectedTracks.addAll(tracks)
                            }
                        },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        shape = ExpressivePillShape
                    ) {
                        Text(
                            if (selectedTracks.size == tracks.size) "Deselect All" else "Select All",
                            color = accent,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                androidx.compose.foundation.lazy.LazyColumn(
                    modifier = Modifier.height(280.dp),
                    verticalArrangement = Arrangement.spacedBy(2.5.dp)
                ) {
                    items(count = tracks.size, key = { index -> "${tracks[index].id}_$index" }) { index ->
                        val track = tracks[index]
                        val isChecked = selectedTracks.contains(track)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(expressiveSegmentedShape(index = index, count = tracks.size))
                                .background(if (isChecked) colorScheme.primaryContainer else itemBg)
                                .clickable {
                                    if (isChecked) selectedTracks.remove(track)
                                    else selectedTracks.add(track)
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { checked ->
                                    if (checked) selectedTracks.add(track)
                                    else selectedTracks.remove(track)
                                },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = accent,
                                    checkmarkColor = onAccent,
                                    uncheckedColor = textSub
                                )
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    track.title,
                                    color = textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    track.artist,
                                    color = textSub,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (selectedTracks.isNotEmpty()) onConfirmDownload(selectedTracks) },
                enabled = selectedTracks.isNotEmpty(),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = onAccent,
                    disabledContainerColor = itemBg
                ),
                shape = ExpressivePillShape
            ) {
                Text(
                    "Download (${selectedTracks.size})",
                    fontWeight = FontWeight.ExtraBold,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                shape = ExpressivePillShape
            ) {
                Text("Cancel", color = textSub, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
private fun OnlineTrackListItem(
    index: Int,
    totalCount: Int,
    track: TrackEntity,
    isPlaying: Boolean = false,
    isCustomUserPlaylist: Boolean = false,
    isDarkMode: Boolean = true,
    isDragging: Boolean = false,
    dragOffsetY: Float = 0f,
    downloadState: DownloadProgress? = null,
    onClick: () -> Unit,
    onPlayNext: (TrackEntity) -> Unit,
    onAddToQueue: (TrackEntity) -> Unit,
    onAddToPlaylist: (TrackEntity) -> Unit,
    onDownload: ((TrackEntity) -> Unit)? = null,
    onCancelDownload: (() -> Unit)? = null,
    onGoToArtist: (TrackEntity) -> Unit,
    onShare: (TrackEntity) -> Unit,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
    onRemove: ((TrackEntity) -> Unit)? = null,
    dragModifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val textColor = if (isPlaying) colorScheme.onPrimaryContainer else colorScheme.onSurface
    val textSub = if (isPlaying) colorScheme.onPrimaryContainer.copy(alpha = 0.78f) else colorScheme.onSurfaceVariant
    val accent = colorScheme.primary
    val menuContainerColor = colorScheme.surfaceContainerHigh
    val menuShape = RoundedCornerShape(22.dp)
    val menuTextPrimary = colorScheme.onSurface
    val menuIconTint = colorScheme.onSurfaceVariant
    val zeroBasedIndex = (index - 1).coerceAtLeast(0)
    val rowShape = expressiveSegmentedShape(index = zeroBasedIndex, count = totalCount.coerceAtLeast(1))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(if (isDragging) 1f else 0f)
            .graphicsLayer {
                translationY = dragOffsetY
                shadowElevation = if (isDragging) 8f else 0f
            }
            .padding(start = 16.dp, end = 16.dp, bottom = if (zeroBasedIndex < totalCount - 1) 2.5.dp else 0.dp)
            .clip(rowShape)
            .background(
                when {
                    isDragging -> colorScheme.surfaceContainerHighest
                    isPlaying -> colorScheme.primaryContainer
                    else -> colorScheme.surfaceContainer
                }
            )
            .then(dragModifier)
            .clickable(onClick = onClick)
            .heightIn(min = 64.dp)
            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Track number or animated equalizer visualizer
        if (isPlaying) {
            Box(
                modifier = Modifier.width(24.dp),
                contentAlignment = Alignment.Center
            ) {
                EqualizerBarsAnimation(
                    color = accent,
                    maxHeight = 14.dp,
                    barWidth = 2.5.dp
                )
            }
        } else {
            Text(
                text = "$index",
                color = textSub,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                style = TextStyle(fontFeatureSettings = "tnum"),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.width(24.dp)
            )
        }

        // Thumbnail artwork
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(ExpressiveSquircleShape)
                .background(if (isDarkMode) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)),
            contentAlignment = Alignment.Center
        ) {
            com.akshay.musicplayer.ui.components.SmartArtworkImage(
                artworkUrl = track.artworkUrl ?: "content://media/external/audio/albumart/${track.albumId}",
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                thumbnailQuality = "Low (Fast)"
            )
        }

        // Title and Artist
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                color = if (isPlaying) accent else textColor,
                fontSize = 15.sp,
                fontWeight = if (isPlaying) FontWeight.ExtraBold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = track.artist,
                color = textSub,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Duration
        if (track.duration > 0) {
            val mins = (track.duration / 1000) / 60
            val secs = (track.duration / 1000) % 60
            Text(
                text = "%d:%02d".format(mins, secs),
                color = textSub,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }

        // Download status icon / spinner / cancel
        when {
            downloadState?.isDownloading == true -> {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onCancelDownload?.invoke() },
                    contentAlignment = Alignment.Center
                ) {
                    ExpressiveCircularWavyProgress(
                        progress = { downloadState.progress },
                        size = 32.dp,
                        color = accent,
                        trackColor = accent.copy(alpha = 0.22f)
                    )
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cancel Download",
                        tint = accent,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
            downloadState?.isDownloaded == true -> {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Downloaded",
                    tint = Color(0xFF34C759),
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Overflow Options Menu
        var showTrackMenu by remember { mutableStateOf(false) }
        Box {
            IconButton(
                onClick = { showTrackMenu = true },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    Icons.Default.MoreVert,
                    contentDescription = "Track options",
                    tint = textSub
                )
            }

            DropdownMenu(
                expanded = showTrackMenu,
                onDismissRequest = { showTrackMenu = false },
                shape = menuShape,
                containerColor = menuContainerColor,
                shadowElevation = 12.dp
            ) {
                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.AutoMirrored.Filled.PlaylistPlay, contentDescription = null, tint = menuIconTint, modifier = Modifier.size(18.dp))
                            Text("Play next", color = menuTextPrimary, fontWeight = FontWeight.Medium)
                        }
                    },
                    onClick = {
                        showTrackMenu = false
                        onPlayNext(track)
                    },
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp).clip(RoundedCornerShape(14.dp))
                )

                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = null, tint = menuIconTint, modifier = Modifier.size(18.dp))
                            Text("Add to queue", color = menuTextPrimary, fontWeight = FontWeight.Medium)
                        }
                    },
                    onClick = {
                        showTrackMenu = false
                        onAddToQueue(track)
                    },
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp).clip(RoundedCornerShape(14.dp))
                )

                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = null, tint = menuIconTint, modifier = Modifier.size(18.dp))
                            Text("Add to playlist", color = menuTextPrimary, fontWeight = FontWeight.Medium)
                        }
                    },
                    onClick = {
                        showTrackMenu = false
                        onAddToPlaylist(track)
                    },
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp).clip(RoundedCornerShape(14.dp))
                )

                if (downloadState?.isDownloading == true) {
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Default.Close, contentDescription = null, tint = Color(0xFFFF5252), modifier = Modifier.size(18.dp))
                                Text("Cancel download", color = menuTextPrimary, fontWeight = FontWeight.Medium)
                            }
                        },
                        onClick = {
                            showTrackMenu = false
                            onCancelDownload?.invoke()
                        },
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp).clip(RoundedCornerShape(14.dp))
                    )
                } else if (downloadState?.isDownloaded == true) {
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF00E676), modifier = Modifier.size(18.dp))
                                Text("Downloaded", color = menuTextPrimary, fontWeight = FontWeight.Medium)
                            }
                        },
                        onClick = {
                            showTrackMenu = false
                        },
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp).clip(RoundedCornerShape(14.dp))
                    )
                } else if (onDownload != null) {
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Default.Download, contentDescription = null, tint = menuIconTint, modifier = Modifier.size(18.dp))
                                Text("Download", color = menuTextPrimary, fontWeight = FontWeight.Medium)
                            }
                        },
                        onClick = {
                            showTrackMenu = false
                            onDownload(track)
                        },
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp).clip(RoundedCornerShape(14.dp))
                    )
                }

                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = menuIconTint, modifier = Modifier.size(18.dp))
                            Text("Go to artist", color = menuTextPrimary, fontWeight = FontWeight.Medium)
                        }
                    },
                    onClick = {
                        showTrackMenu = false
                        onGoToArtist(track)
                    },
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp).clip(RoundedCornerShape(14.dp))
                )

                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Default.Share, contentDescription = null, tint = menuIconTint, modifier = Modifier.size(18.dp))
                            Text("Share", color = menuTextPrimary, fontWeight = FontWeight.Medium)
                        }
                    },
                    onClick = {
                        showTrackMenu = false
                        onShare(track)
                    },
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp).clip(RoundedCornerShape(14.dp))
                )

                if (isCustomUserPlaylist) {
                    if (onMoveUp != null) {
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Default.ArrowUpward, contentDescription = null, tint = menuIconTint, modifier = Modifier.size(18.dp))
                                    Text("Move up", color = menuTextPrimary, fontWeight = FontWeight.Medium)
                                }
                            },
                            onClick = {
                                showTrackMenu = false
                                onMoveUp()
                            },
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp).clip(RoundedCornerShape(14.dp))
                        )
                    }

                    if (onMoveDown != null) {
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Default.ArrowDownward, contentDescription = null, tint = menuIconTint, modifier = Modifier.size(18.dp))
                                    Text("Move down", color = menuTextPrimary, fontWeight = FontWeight.Medium)
                                }
                            },
                            onClick = {
                                showTrackMenu = false
                                onMoveDown()
                            },
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp).clip(RoundedCornerShape(14.dp))
                        )
                    }

                    if (onRemove != null) {
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFFF5252), modifier = Modifier.size(18.dp))
                                    Text("Remove from playlist", color = Color(0xFFFF5252), fontWeight = FontWeight.SemiBold)
                                }
                            },
                            onClick = {
                                showTrackMenu = false
                                onRemove(track)
                            },
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp).clip(RoundedCornerShape(14.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditPlaylistDetailsDialog(
    initialName: String,
    initialDescription: String = "",
    isDarkMode: Boolean = true,
    onConfirm: (name: String, description: String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    var description by remember(initialDescription) { mutableStateOf(initialDescription) }
    val colorScheme = MaterialTheme.colorScheme
    val accent = colorScheme.primary
    val onAccent = colorScheme.onPrimary
    val dialogBg = colorScheme.surfaceContainerHigh
    val fieldBg = colorScheme.surfaceContainer
    val textPrimary = colorScheme.onSurface
    val textSecondary = colorScheme.onSurfaceVariant

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = dialogBg,
        title = {
            Text(
                "Edit Playlist Details",
                color = textPrimary,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 21.sp,
                letterSpacing = (-0.4).sp
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Playlist Title", color = textSecondary, fontSize = 12.sp) },
                    placeholder = { Text("Playlist Title", color = textSecondary) },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = fieldBg,
                        unfocusedContainerColor = fieldBg,
                        focusedTextColor = textPrimary,
                        unfocusedTextColor = textPrimary,
                        cursorColor = accent
                    )
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Description (Optional)", color = textSecondary, fontSize = 12.sp) },
                    placeholder = { Text("Add an optional description...", color = textSecondary) },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = fieldBg,
                        unfocusedContainerColor = fieldBg,
                        focusedTextColor = textPrimary,
                        unfocusedTextColor = textPrimary,
                        cursorColor = accent
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) onConfirm(name.trim(), description.trim())
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = onAccent,
                    disabledContainerColor = fieldBg
                ),
                shape = ExpressivePillShape
            ) {
                Text("Save", fontWeight = FontWeight.ExtraBold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                shape = ExpressivePillShape
            ) {
                Text("Cancel", color = textSecondary, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}
