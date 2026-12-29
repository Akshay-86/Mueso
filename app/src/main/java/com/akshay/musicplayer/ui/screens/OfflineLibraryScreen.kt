package com.akshay.musicplayer.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import android.os.Build
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akshay.musicplayer.domain.models.TrackEntity
import com.akshay.musicplayer.ui.components.EqualizerBarsAnimation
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
import com.akshay.musicplayer.data.db.PlaylistEntity
import com.akshay.musicplayer.ui.state.PlayerUiState
import com.akshay.musicplayer.ui.viewmodel.PlayerViewModel
import com.akshay.musicplayer.util.PermissionHelper
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import coil.request.ImageRequest
import android.content.ContentUris
import android.net.Uri
import androidx.compose.ui.graphics.graphicsLayer

private val AccentOrange: Color
    @Composable
    get() = MaterialTheme.colorScheme.primary

@Composable
private fun expressiveOnAccent(accent: Color): Color =
    MaterialTheme.colorScheme.onPrimary

@Composable
private fun offlineTonalSurface(isDarkMode: Boolean): Color =
    MaterialTheme.colorScheme.surfaceContainer

@Composable
private fun offlineMenuSurface(isDarkMode: Boolean): Color =
    MaterialTheme.colorScheme.surfaceContainerHigh

@Composable
fun OfflineLibraryScreen(
    viewModel: PlayerViewModel,
    onNavigateToPlayer: () -> Unit,
    onPlaylistClick: (PlaylistEntity) -> Unit
) {
    val context = LocalContext.current
    val sharedPreferences = remember(context) { context.getSharedPreferences("mueso_prefs", android.content.Context.MODE_PRIVATE) }
    val savedSortName = remember { sharedPreferences.getString("offline_sort_option", SortOption.DATE_ADDED.name) }
    var sortOption by remember {
        mutableStateOf(
            try { SortOption.valueOf(savedSortName ?: SortOption.DATE_ADDED.name) }
            catch (_: Exception) { SortOption.DATE_ADDED }
        )
    }

    val uiState by viewModel.uiState.collectAsState()
    val selectedTab by viewModel.offlineLibraryTab.collectAsState()
    var trackToAdd by remember { mutableStateOf<TrackEntity?>(null) }
    val playlists by viewModel.playlists.collectAsState()
    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val playerLayoutStyle by viewModel.playerLayoutStyle.collectAsState()
    val playbackState by viewModel.playbackState.collectAsState()
    val isClassic = playerLayoutStyle == "classic"
    val hasTrackPlaying = playbackState.currentTrackId != 0L
    val accent = AccentOrange
    val onAccent = expressiveOnAccent(accent)
    val tonalSurface = offlineTonalSurface(isDarkMode)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = 60.dp)
        ) {
            // ── M3E Connected ButtonGroup / ToggleButton Switcher ("Playlists" | "All Songs") ──
            val colorScheme = MaterialTheme.colorScheme
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val tabs = listOf("Playlists" to 0, "All Songs" to 1)
                tabs.forEachIndexed { i, (title, tabIndex) ->
                    val isSelected = selectedTab == tabIndex
                    val shapes = if (i == 0) {
                        ButtonGroupDefaults.connectedLeadingButtonShapes()
                    } else {
                        ButtonGroupDefaults.connectedTrailingButtonShapes()
                    }
                    ToggleButton(
                        checked = isSelected,
                        onCheckedChange = { if (it) viewModel.setOfflineLibraryTab(tabIndex) },
                        shapes = shapes,
                        colors = ToggleButtonDefaults.colors(
                            containerColor = colorScheme.surfaceContainerHigh,
                            contentColor = colorScheme.onSurfaceVariant,
                            checkedContainerColor = colorScheme.primaryContainer,
                            checkedContentColor = colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = if (tabIndex == 0) Icons.Default.LibraryMusic else Icons.Default.MusicNote,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = title,
                            fontFamily = ActiveAppFontFamily,
                            fontSize = 14.sp,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                            letterSpacing = (-0.2).sp
                        )
                    }
                }
            }

            val bottomPadding = LocalBottomOverlayPadding.current +
                WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

            // Animated tab content
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    if (targetState > initialState) {
                        (slideInHorizontally(
                            animationSpec = ExpressiveMotion.spatialSpring(),
                            initialOffsetX = { it }
                        ) + fadeIn(ExpressiveMotion.effectsSpring()))
                            .togetherWith(
                                slideOutHorizontally(
                                    animationSpec = ExpressiveMotion.spatialSpring(),
                                    targetOffsetX = { -it / 3 }
                                ) + fadeOut(ExpressiveMotion.effectsSpring())
                            )
                    } else {
                        (slideInHorizontally(
                            animationSpec = ExpressiveMotion.spatialSpring(),
                            initialOffsetX = { -it }
                        ) + fadeIn(ExpressiveMotion.effectsSpring()))
                            .togetherWith(
                                slideOutHorizontally(
                                    animationSpec = ExpressiveMotion.spatialSpring(),
                                    targetOffsetX = { it / 3 }
                                ) + fadeOut(ExpressiveMotion.effectsSpring())
                            )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                label = "tabContent"
            ) { tab ->
                when (tab) {
                    1 -> AllSongsTab(
                        uiState = uiState,
                        sortOption = sortOption,
                        isDarkMode = isDarkMode,
                        viewModel = viewModel,
                        bottomPadding = bottomPadding,
                        onSortChange = {
                            sortOption = it
                            sharedPreferences.edit().putString("offline_sort_option", it.name).apply()
                        },
                        onTrackClick = { list, index ->
                            viewModel.playQueue(list, index)
                            onNavigateToPlayer()
                        },
                        onAddToPlaylist = { trackToAdd = it },
                        onRefresh = { viewModel.loadLocalTracks(forceReload = true) }
                    )
                    else -> PlaylistsTab(
                        viewModel = viewModel,
                        isDarkMode = isDarkMode,
                        bottomPadding = bottomPadding,
                        onPlaylistClick = onPlaylistClick
                    )
                }
            }
        }

        // Add to Playlist bottom sheet style dialog
        if (trackToAdd != null) {
            com.akshay.musicplayer.ui.components.AddToPlaylistBottomSheet(
                track = trackToAdd!!,
                viewModel = viewModel,
                isDarkMode = isDarkMode,
                onDismiss = { trackToAdd = null }
            )
        }
    }
}

// ─── All Songs Tab ───────────────────────────────────────────

@Composable
private fun AllSongsTab(
    uiState: PlayerUiState,
    sortOption: SortOption,
    isDarkMode: Boolean,
    viewModel: PlayerViewModel,
    bottomPadding: Dp = 80.dp,
    onSortChange: (SortOption) -> Unit,
    onTrackClick: (List<TrackEntity>, Int) -> Unit,
    onAddToPlaylist: (TrackEntity) -> Unit,
    onRefresh: () -> Unit = {}
) {
    val context = LocalContext.current
    val playbackState by viewModel.playbackState.collectAsState()
    var isAudioGranted by remember { mutableStateOf(PermissionHelper.isAudioPermissionGranted(context)) }
    val audioPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted ->
        isAudioGranted = granted
        if (granted) {
            onRefresh()
        }
    }
    var trackToRename by remember { mutableStateOf<TrackEntity?>(null) }
    var trackToDelete by remember { mutableStateOf<TrackEntity?>(null) }

    if (trackToRename != null) {
        RenameTrackDialog(
            track = trackToRename!!,
            isDarkMode = isDarkMode,
            onConfirm = { newTitle ->
                viewModel.renameTrack(context, trackToRename!!.id, newTitle)
                trackToRename = null
            },
            onDismiss = { trackToRename = null }
        )
    }

    if (trackToDelete != null) {
        DeleteTrackConfirmationDialog(
            track = trackToDelete!!,
            isDarkMode = isDarkMode,
            onConfirm = {
                viewModel.deleteTrack(context, trackToDelete!!)
                trackToDelete = null
            },
            onDismiss = { trackToDelete = null }
        )
    }

    when (val state = uiState) {
        is PlayerUiState.Success -> {
            val tracks = state.tracks
            val sortedTracks = remember(tracks, sortOption) {
                when (sortOption) {
                    SortOption.DATE_ADDED -> tracks.sortedWith(
                        compareByDescending<TrackEntity> { it.dateModified }
                            .thenByDescending { it.id }
                    )
                    SortOption.A_Z -> tracks.sortedWith(
                        compareBy<TrackEntity> { it.title.trim().trim('"', '\'', '[', '(', '{').lowercase() }
                            .thenBy { it.artist.trim().lowercase() }
                    )
                    SortOption.Z_A -> tracks.sortedWith(
                        compareByDescending<TrackEntity> { it.title.trim().trim('"', '\'', '[', '(', '{').lowercase() }
                            .thenByDescending { it.artist.trim().lowercase() }
                    )
                    SortOption.ARTIST -> tracks.sortedWith(
                        compareBy<TrackEntity> { it.artist.trim().trim('"', '\'', '[', '(', '{').lowercase() }
                            .thenBy { it.title.trim().lowercase() }
                    )
                }
            }

            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                val accent = AccentOrange
                val onAccent = expressiveOnAccent(accent)
                val tonalSurface = offlineTonalSurface(isDarkMode)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${tracks.size} tracks",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = tabularTextStyle(MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ExpressiveIconBadge(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh Offline Library",
                            containerColor = tonalSurface,
                            contentColor = accent,
                            shape = ExpressiveCookie9Shape,
                            size = 40.dp,
                            iconSize = 20.dp,
                            onClick = onRefresh
                        )
                        SortChip(
                            currentSort = sortOption,
                            isDarkMode = isDarkMode,
                            onSortChange = onSortChange
                        )
                    }
                }

                if (tracks.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 32.dp)
                            .padding(bottom = bottomPadding),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!isAudioGranted) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Box(
                                        modifier = Modifier
                                            .size(116.dp)
                                            .clip(ExpressiveSoftBurstShape)
                                            .background(accent.copy(alpha = 0.12f))
                                    )
                                    ExpressiveIconBadge(
                                        imageVector = Icons.Default.MusicNote,
                                        contentDescription = null,
                                        containerColor = accent.copy(alpha = 0.2f),
                                        contentColor = accent,
                                        shape = ExpressiveCookie9Shape,
                                        size = 72.dp,
                                        iconSize = 34.dp
                                    )
                                }
                                Text(
                                    text = "Audio Permission Required",
                                    color = MaterialTheme.colorScheme.onBackground,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.4).sp
                                )
                                Text(
                                    text = "Mueso needs audio access permission to discover and play your local MP3s and downloaded music.",
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f),
                                    fontSize = 13.5.sp,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                Button(
                                    onClick = {
                                        audioPermissionLauncher.launch(PermissionHelper.getAudioPermission())
                                    },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accent,
                                        contentColor = onAccent
                                    ),
                                    shape = ExpressivePillShape,
                                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Grant Music Permission", fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Box(
                                        modifier = Modifier
                                            .size(116.dp)
                                            .clip(ExpressiveSoftBurstShape)
                                            .background(accent.copy(alpha = 0.12f))
                                    )
                                    ExpressiveIconBadge(
                                        imageVector = Icons.Default.MusicNote,
                                        contentDescription = null,
                                        containerColor = accent.copy(alpha = 0.2f),
                                        contentColor = accent,
                                        shape = ExpressiveCookie9Shape,
                                        size = 72.dp,
                                        iconSize = 34.dp
                                    )
                                }
                                Text(
                                    text = "No Offline Songs Found",
                                    color = MaterialTheme.colorScheme.onBackground,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.4).sp
                                )
                                Text(
                                    text = "Downloaded songs and local MP3s will appear here. Tap below after downloading.",
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f),
                                    fontSize = 13.5.sp,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                Button(
                                    onClick = onRefresh,
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accent,
                                        contentColor = onAccent
                                    ),
                                    shape = ExpressivePillShape,
                                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Rescan & Refresh Library", fontWeight = FontWeight.ExtraBold)
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = bottomPadding)
                    ) {
                        itemsIndexed(items = sortedTracks, key = { index, track -> "${track.id}_$index" }) { index, track ->
                            val isPlaying = playbackState.isPlaying && playbackState.currentTrackId == track.id
                            TrackListItem(
                                track = track,
                                index = index,
                                totalCount = sortedTracks.size,
                                isPlaying = isPlaying,
                                isDarkMode = isDarkMode,
                                onClick = { onTrackClick(sortedTracks, index) },
                                onAddToPlaylist = { onAddToPlaylist(track) },
                                onRename = { trackToRename = track },
                                onDelete = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                        viewModel.deleteTrack(context, track)
                                    } else {
                                        trackToDelete = track
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
        is PlayerUiState.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                ExpressiveContainedLoadingIndicator(size = 64.dp)
            }
        }
        is PlayerUiState.Empty, is PlayerUiState.Error -> {
            val accent = AccentOrange
            val onAccent = expressiveOnAccent(accent)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp)
                    .padding(bottom = bottomPadding),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(116.dp)
                                .clip(ExpressiveSoftBurstShape)
                                .background(accent.copy(alpha = 0.12f))
                        )
                        ExpressiveIconBadge(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            containerColor = accent.copy(alpha = 0.2f),
                            contentColor = accent,
                            shape = ExpressiveCookie9Shape,
                            size = 72.dp,
                            iconSize = 34.dp
                        )
                    }
                    Text(
                        text = "No Offline Songs Found",
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.4).sp
                    )
                    Text(
                        text = "Downloaded songs and local MP3s will appear here.\nTap below to scan your device.",
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f),
                        fontSize = 13.5.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Button(
                        onClick = onRefresh,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = onAccent
                        ),
                        shape = ExpressivePillShape,
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Rescan & Refresh Library", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

// ─── Sort Chip ───────────────────────────────────────────────

@Composable
private fun SortChip(
    currentSort: SortOption,
    isDarkMode: Boolean,
    onSortChange: (SortOption) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val colorScheme = MaterialTheme.colorScheme
    val chipBg = colorScheme.surfaceContainerHigh
    val textTint = colorScheme.onSurface
    val menuBg = colorScheme.surfaceContainerHigh
    val itemTextColor = colorScheme.onSurface
    val itemIconTint = colorScheme.onSurfaceVariant
    val accent = colorScheme.primary

    Box {
        Row(
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .clip(ExpressivePillShape)
                .background(chipBg)
                .clickable { expanded = true }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = when (currentSort) {
                    SortOption.DATE_ADDED -> Icons.Default.Schedule
                    SortOption.A_Z, SortOption.Z_A -> Icons.Default.SortByAlpha
                    SortOption.ARTIST -> Icons.Default.Person
                },
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = when (currentSort) {
                    SortOption.DATE_ADDED -> "Recent"
                    SortOption.A_Z -> "A–Z"
                    SortOption.Z_A -> "Z–A"
                    SortOption.ARTIST -> "Artist"
                },
                color = textTint,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            offset = DpOffset(0.dp, 6.dp),
            shape = RoundedCornerShape(22.dp),
            containerColor = menuBg,
            shadowElevation = 12.dp
        ) {
            listOf(
                Triple(SortOption.DATE_ADDED, "Recently Added", Icons.Default.Schedule),
                Triple(SortOption.A_Z, "Title (A–Z)", Icons.Default.SortByAlpha),
                Triple(SortOption.Z_A, "Title (Z–A)", Icons.Default.SortByAlpha),
                Triple(SortOption.ARTIST, "Artist", Icons.Default.Person)
            ).forEach { (option, label, icon) ->
                val isSelected = currentSort == option
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                icon,
                                null,
                                tint = if (isSelected) accent else itemIconTint,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                label,
                                color = if (isSelected) accent else itemTextColor,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    },
                    onClick = { onSortChange(option); expanded = false },
                    modifier = Modifier
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) accent.copy(alpha = 0.14f) else Color.Transparent),
                    trailingIcon = {
                        if (isSelected) {
                            Box(
                                Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(accent)
                            )
                        }
                    }
                )
            }
        }
    }
}

// ─── Track List Item ─────────────────────────────────────────

@Composable
fun TrackListItem(
    track: TrackEntity,
    index: Int = 0,
    totalCount: Int = 1,
    isPlaying: Boolean = false,
    isDarkMode: Boolean = true,
    onClick: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onRename: () -> Unit = {},
    onDelete: () -> Unit = {}
) {
    val colorScheme = MaterialTheme.colorScheme
    var showMenu by remember { mutableStateOf(false) }
    val minutes = (track.duration / 1000) / 60
    val seconds = (track.duration / 1000) % 60

    val iconTint = colorScheme.onSurfaceVariant
    val menuBg = colorScheme.surfaceContainerHigh
    val itemTextColor = colorScheme.onSurface
    val itemIconTint = colorScheme.onSurfaceVariant
    val accent = colorScheme.primary
    val rowBg = if (isPlaying) colorScheme.primaryContainer else colorScheme.surfaceContainer
    val rowShape = expressiveSegmentedShape(index = index, count = totalCount)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = if (index < totalCount - 1) 2.5.dp else 0.dp)
            .clip(rowShape)
            .background(rowBg)
            .clickable(onClick = onClick)
            .heightIn(min = 64.dp)
            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Artwork thumbnail — real album art with MusicNote fallback
        val context = LocalContext.current
        val artModel = remember(track.albumId, track.artworkUrl) {
            track.artworkUrl?.takeIf { it.isNotBlank() }
                ?: ContentUris.withAppendedId(
                    Uri.parse("content://media/external/audio/albumart"),
                    track.albumId
                )
        }
        val imageRequest = remember(artModel) {
            ImageRequest.Builder(context).data(artModel).crossfade(true).build()
        }
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(ExpressiveSquircleShape)
                .background(offlineTonalSurface(isDarkMode)),
            contentAlignment = Alignment.Center
        ) {
            // Fallback icon always drawn behind — only visible if art fails
            Icon(
                Icons.Default.MusicNote,
                contentDescription = null,
                tint = if (isDarkMode) Color.White.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.25f),
                modifier = Modifier.size(22.dp)
            )
            AsyncImage(
                model = imageRequest,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (isPlaying) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.50f)),
                    contentAlignment = Alignment.Center
                ) {
                    EqualizerBarsAnimation(
                        color = Color.White,
                        maxHeight = 16.dp,
                        barWidth = 2.5.dp
                    )
                }
            }
        }

        // Track info
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                color = if (isPlaying) accent else MaterialTheme.colorScheme.onBackground,
                fontSize = 15.sp,
                fontWeight = if (isPlaying) FontWeight.ExtraBold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = track.artist,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.62f),
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Text(
                    text = "·",
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.42f),
                    fontSize = 13.sp
                )
                Text(
                    text = "%d:%02d".format(minutes, seconds),
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.50f),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }

        // 3-dot menu
        Box {
            IconButton(
                onClick = { showMenu = true },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    Icons.Default.MoreVert,
                    contentDescription = "Track options",
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }

            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false },
                offset = DpOffset((-8).dp, 0.dp),
                shape = RoundedCornerShape(22.dp),
                containerColor = menuBg,
                shadowElevation = 12.dp
            ) {
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.PlaylistAdd,
                                null,
                                tint = itemIconTint,
                                modifier = Modifier.size(20.dp)
                            )
                            Text("Add to Playlist", color = itemTextColor, fontWeight = FontWeight.Medium)
                        }
                    },
                    onClick = {
                        showMenu = false
                        onAddToPlaylist()
                    },
                    modifier = Modifier
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .clip(RoundedCornerShape(14.dp))
                )

                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Default.Edit,
                                null,
                                tint = itemIconTint,
                                modifier = Modifier.size(20.dp)
                            )
                            Text("Rename Song", color = itemTextColor, fontWeight = FontWeight.Medium)
                        }
                    },
                    onClick = {
                        showMenu = false
                        onRename()
                    },
                    modifier = Modifier
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .clip(RoundedCornerShape(14.dp))
                )

                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                null,
                                tint = Color(0xFFEF5350),
                                modifier = Modifier.size(20.dp)
                            )
                            Text("Delete Song", color = Color(0xFFEF5350), fontWeight = FontWeight.SemiBold)
                        }
                    },
                    onClick = {
                        showMenu = false
                        onDelete()
                    },
                    modifier = Modifier
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            }
        }
    }
}

// ─── Playlists Tab ───────────────────────────────────────────

@Composable
private fun PlaylistsTab(
    viewModel: PlayerViewModel,
    isDarkMode: Boolean = true,
    bottomPadding: Dp = 80.dp,
    onPlaylistClick: (PlaylistEntity) -> Unit
) {
    val playlists by viewModel.playlists.collectAsState()
    var showCreateDialog by remember { mutableStateOf(false) }
    var renamePlaylist by remember { mutableStateOf<PlaylistEntity?>(null) }

    if (showCreateDialog) {
        CreatePlaylistDialog(
            isDarkMode = isDarkMode,
            onConfirm = { name ->
                viewModel.createPlaylist(name)
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false }
        )
    }

    renamePlaylist?.let { playlistToRename ->
        RenamePlaylistDialog(
            initialName = playlistToRename.name,
            isDarkMode = isDarkMode,
            onConfirm = { newName ->
                viewModel.renamePlaylist(playlistToRename.id, newName)
                renamePlaylist = null
            },
            onDismiss = { renamePlaylist = null }
        )
    }

    val accent = AccentOrange
    val onAccent = expressiveOnAccent(accent)

    Box(modifier = Modifier.fillMaxSize()) {
        if (playlists.isEmpty()) {
            // Empty state
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = bottomPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(136.dp)) {
                    LivingShapeBackdrop(
                        modifier = Modifier.fillMaxSize(),
                        seedKey = "offline_empty_state",
                        colors = listOf(
                            accent.copy(alpha = 0.16f),
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.22f)
                        ),
                        shapeCount = 2
                    )
                    ExpressiveIconBadge(
                        imageVector = Icons.Default.LibraryMusic,
                        contentDescription = null,
                        containerColor = accent.copy(alpha = 0.2f),
                        contentColor = accent,
                        shape = ExpressiveClover4Shape,
                        size = 72.dp,
                        iconSize = 34.dp
                    )
                }
                Text(
                    "No playlists yet",
                    color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.4).sp
                )
                Button(
                    onClick = { showCreateDialog = true },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = onAccent
                    ),
                    shape = ExpressivePillShape,
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                ) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Create Playlist", fontWeight = FontWeight.ExtraBold)
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${playlists.size} playlists",
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.72f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                    ExpressiveIconBadge(
                        imageVector = Icons.Default.Add,
                        contentDescription = "New Playlist",
                        containerColor = accent,
                        contentColor = onAccent,
                        shape = ExpressiveCookie9Shape,
                        size = 42.dp,
                        iconSize = 22.dp,
                        onClick = { showCreateDialog = true }
                    )
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = bottomPadding),
                    verticalArrangement = Arrangement.spacedBy(2.5.dp)
                ) {
                    itemsIndexed(items = playlists, key = { _, it -> it.id }) { index, playlist ->
                        PlaylistItem(
                            playlist = playlist,
                            index = index,
                            totalCount = playlists.size,
                            isDarkMode = isDarkMode,
                            onClick = { onPlaylistClick(playlist) },
                            onRename = { renamePlaylist = playlist },
                            onDelete = { viewModel.deletePlaylist(playlist.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaylistItem(
    playlist: PlaylistEntity,
    index: Int = 0,
    totalCount: Int = 1,
    isDarkMode: Boolean = true,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    var showMenu by remember { mutableStateOf(false) }
    val itemBg = colorScheme.surfaceContainer
    val textPrimary = colorScheme.onSurface
    val textSecondary = colorScheme.onSurfaceVariant
    val iconTint = colorScheme.onSurfaceVariant
    val menuBg = colorScheme.surfaceContainerHigh
    val itemIconTint = colorScheme.onSurfaceVariant
    val accent = colorScheme.primary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(expressiveSegmentedShape(index = index, count = totalCount))
            .background(itemBg)
            .clickable(onClick = onClick)
            .heightIn(min = 72.dp)
            .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ExpressiveIconBadge(
            imageVector = Icons.AutoMirrored.Filled.QueueMusic,
            contentDescription = null,
            containerColor = accent.copy(alpha = 0.18f),
            contentColor = accent,
            shape = ExpressiveClover4Shape,
            size = 50.dp,
            iconSize = 24.dp
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = playlist.name,
                color = textPrimary,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.2).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Playlist",
                color = textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Box {
            IconButton(
                onClick = { showMenu = true },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    Icons.Default.MoreVert,
                    contentDescription = "Options",
                    tint = iconTint
                )
            }

            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false },
                shape = RoundedCornerShape(22.dp),
                containerColor = menuBg,
                shadowElevation = 12.dp
            ) {
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = null,
                                tint = itemIconTint,
                                modifier = Modifier.size(18.dp)
                            )
                            Text("Rename", color = textPrimary, fontWeight = FontWeight.Medium)
                        }
                    },
                    onClick = {
                        showMenu = false
                        onRename()
                    },
                    modifier = Modifier
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = null,
                                tint = Color(0xFFEF5350),
                                modifier = Modifier.size(18.dp)
                            )
                            Text("Delete", color = Color(0xFFEF5350), fontWeight = FontWeight.SemiBold)
                        }
                    },
                    onClick = {
                        showMenu = false
                        onDelete()
                    },
                    modifier = Modifier
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            }
        }
    }
}

@Composable
private fun RenamePlaylistDialog(
    initialName: String,
    isDarkMode: Boolean = true,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    val colorScheme = MaterialTheme.colorScheme
    val dialogBg = colorScheme.surfaceContainerHigh
    val fieldBg = colorScheme.surfaceContainer
    val textPrimary = colorScheme.onSurface
    val textSecondary = colorScheme.onSurfaceVariant
    val accent = colorScheme.primary
    val onAccent = colorScheme.onPrimary

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = dialogBg,
        title = {
            Text(
                "Rename Playlist",
                color = textPrimary,
                fontFamily = ActiveAppFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 21.sp,
                letterSpacing = (-0.4).sp
            )
        },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Playlist name", color = textSecondary.copy(alpha = 0.65f)) },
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
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) onConfirm(name.trim())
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
                Text("Rename", fontWeight = FontWeight.ExtraBold)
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

// ─── Create Playlist Dialog ──────────────────────────────────

@Composable
fun CreatePlaylistDialog(
    isDarkMode: Boolean = true,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    val colorScheme = MaterialTheme.colorScheme
    val dialogBg = colorScheme.surfaceContainerHigh
    val fieldBg = colorScheme.surfaceContainer
    val textPrimary = colorScheme.onSurface
    val textSecondary = colorScheme.onSurfaceVariant
    val accent = colorScheme.primary
    val onAccent = colorScheme.onPrimary

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = dialogBg,
        title = {
            Text(
                "New Playlist",
                color = textPrimary,
                fontFamily = ActiveAppFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 21.sp,
                letterSpacing = (-0.4).sp
            )
        },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Playlist name") },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = fieldBg,
                    unfocusedContainerColor = fieldBg,
                    cursorColor = accent,
                    focusedLabelColor = accent,
                    unfocusedLabelColor = textSecondary,
                    focusedTextColor = textPrimary,
                    unfocusedTextColor = textPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onConfirm(name) },
                enabled = name.isNotBlank(),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = onAccent,
                    disabledContainerColor = fieldBg
                ),
                shape = ExpressivePillShape
            ) {
                Text("Create", fontWeight = FontWeight.ExtraBold)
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

// ─── Add to Playlist Bottom Sheet ────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToPlaylistDialog(
    playlists: List<PlaylistEntity>,
    trackToAdd: TrackEntity? = null,
    viewModel: PlayerViewModel? = null,
    isDarkMode: Boolean = true,
    onPlaylistSelected: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)
    val context = LocalContext.current
    var showCreateDialog by remember { mutableStateOf(false) }

    val colorScheme = MaterialTheme.colorScheme
    val sheetBg = colorScheme.surfaceContainerHigh
    val textPrimary = colorScheme.onSurface
    val textSecondary = colorScheme.onSurfaceVariant
    val cardBg = colorScheme.surfaceContainer
    val accent = colorScheme.primary
    val onAccent = colorScheme.onPrimary

    if (showCreateDialog) {
        CreatePlaylistDialog(
            isDarkMode = isDarkMode,
            onConfirm = { name ->
                viewModel?.createPlaylist(name) { id ->
                    if (trackToAdd != null) {
                        viewModel.addTrackToPlaylist(id, trackToAdd.id)
                    }
                }
                showCreateDialog = false
                val msg = if (trackToAdd != null) "Added \"${trackToAdd.title}\" to \"$name\"" else "Created \"$name\""
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                onDismiss()
            },
            onDismiss = { showCreateDialog = false }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .clip(ExpressivePillShape)
                        .background(if (isDarkMode) Color.White.copy(alpha = 0.3f) else Color.Black.copy(alpha = 0.2f))
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Add to Playlist",
                    color = textPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.4).sp
                )
                if (trackToAdd != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = trackToAdd.title,
                        color = accent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            // Create New Playlist Option Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(accent.copy(alpha = 0.14f))
                    .clickable { showCreateDialog = true }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ExpressiveIconBadge(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    containerColor = accent,
                    contentColor = onAccent,
                    shape = ExpressiveCookie9Shape,
                    size = 40.dp,
                    iconSize = 22.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Create New Playlist",
                        color = textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Specify playlist name",
                        color = textSecondary,
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (playlists.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No custom playlists created yet",
                        color = textSecondary,
                        fontSize = 14.sp
                    )
                }
            } else {
                Text(
                    text = "Select Playlist",
                    color = textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp, start = 4.dp)
                )

                LazyColumn(
                    modifier = Modifier.heightIn(max = 300.dp),
                    verticalArrangement = Arrangement.spacedBy(2.5.dp)
                ) {
                    itemsIndexed(items = playlists, key = { _, it -> it.id }) { index, playlist ->
                        val tracksFlow = remember(viewModel, playlist.id) { viewModel?.getPlaylistTracks(playlist.id) }
                        val playlistTracks by tracksFlow?.collectAsState(initial = emptyList())
                            ?: remember { mutableStateOf(emptyList()) }
                        val isAlreadyInPlaylist = remember(playlistTracks, trackToAdd?.id) {
                            trackToAdd != null && playlistTracks.any { it.id == trackToAdd.id }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(expressiveSegmentedShape(index = index, count = playlists.size))
                                .background(cardBg)
                                .clickable {
                                    onPlaylistSelected(playlist.id)
                                    val msg = if (isAlreadyInPlaylist) "Already in \"${playlist.name}\"" else "Added to \"${playlist.name}\""
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    onDismiss()
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ExpressiveIconBadge(
                                imageVector = Icons.AutoMirrored.Filled.PlaylistPlay,
                                contentDescription = null,
                                containerColor = accent.copy(alpha = 0.2f),
                                contentColor = accent,
                                shape = ExpressiveSquircleShape,
                                size = 42.dp,
                                iconSize = 22.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = playlist.name,
                                        color = textPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isAlreadyInPlaylist) {
                                        Text(
                                            text = "(Already added)",
                                            color = Color(0xFF34C759),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Text(
                                    text = "${playlistTracks.size} tracks",
                                    color = textSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (isAlreadyInPlaylist) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Already Added",
                                    tint = Color(0xFF34C759),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

enum class SortOption {
    DATE_ADDED,
    A_Z,
    Z_A,
    ARTIST
}

@Composable
private fun RenameTrackDialog(
    track: TrackEntity,
    isDarkMode: Boolean = true,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var nameInput by remember { mutableStateOf(track.title) }
    val colorScheme = MaterialTheme.colorScheme
    val dialogBg = colorScheme.surfaceContainerHigh
    val fieldBg = colorScheme.surfaceContainer
    val textPrimary = colorScheme.onSurface
    val textSecondary = colorScheme.onSurfaceVariant
    val accent = colorScheme.primary
    val onAccent = colorScheme.onPrimary

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = dialogBg,
        title = {
            Text(
                "Rename Song",
                color = textPrimary,
                fontFamily = ActiveAppFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 21.sp,
                letterSpacing = (-0.4).sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Enter a new title for this song:", color = textSecondary, fontSize = 13.5.sp)
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = fieldBg,
                        unfocusedContainerColor = fieldBg,
                        cursorColor = accent,
                        focusedLabelColor = accent,
                        unfocusedLabelColor = textSecondary,
                        focusedTextColor = textPrimary,
                        unfocusedTextColor = textPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (nameInput.isNotBlank()) onConfirm(nameInput.trim())
                },
                enabled = nameInput.isNotBlank(),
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

@Composable
private fun DeleteTrackConfirmationDialog(
    track: TrackEntity,
    isDarkMode: Boolean = true,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val dialogBg = colorScheme.surfaceContainerHigh
    val textPrimary = colorScheme.onSurface
    val textSecondary = colorScheme.onSurfaceVariant

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = dialogBg,
        title = {
            Text(
                "Delete Song?",
                color = textPrimary,
                fontFamily = ActiveAppFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 21.sp,
                letterSpacing = (-0.4).sp
            )
        },
        text = {
            Text(
                "Are you sure you want to delete \"${track.title}\"? This song will be removed from your offline library.",
                color = textSecondary,
                fontSize = 14.sp
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorScheme.error,
                    contentColor = colorScheme.onError
                ),
                shape = ExpressivePillShape
            ) {
                Text("Delete", fontFamily = ActiveAppFontFamily, fontWeight = FontWeight.ExtraBold)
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
