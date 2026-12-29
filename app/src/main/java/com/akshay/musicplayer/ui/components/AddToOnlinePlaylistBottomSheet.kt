package com.akshay.musicplayer.ui.components

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Stream
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.akshay.musicplayer.data.db.OnlinePlaylistEntity
import com.akshay.musicplayer.data.db.PlaylistEntity
import com.akshay.musicplayer.data.remote.innertube.InnerTubePlaylist
import com.akshay.musicplayer.domain.models.TrackEntity
import com.akshay.musicplayer.ui.screens.CreateOnlinePlaylistDialog
import com.akshay.musicplayer.ui.screens.CreatePlaylistDialog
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

private val YouTubeAccent: Color
    @Composable
    get() = MaterialTheme.colorScheme.error

private val OnlineAccent: Color
    @Composable
    get() = MaterialTheme.colorScheme.secondary

private val LocalAccent: Color
    @Composable
    get() = MaterialTheme.colorScheme.tertiary

sealed class PlaylistItemWrapper {
    data class YouTube(val playlist: InnerTubePlaylist) : PlaylistItemWrapper()
    data class CustomOnline(val playlist: OnlinePlaylistEntity) : PlaylistItemWrapper()
    data class Local(val playlist: PlaylistEntity) : PlaylistItemWrapper()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToPlaylistBottomSheet(
    track: TrackEntity? = null,
    tracks: List<TrackEntity> = emptyList(),
    viewModel: PlayerViewModel,
    isDarkMode: Boolean = true,
    onDismiss: () -> Unit
) {
    val sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)
    val context = LocalContext.current
    val snackbar = LocalAppSnackbar.current
    val showFeedback: (String) -> Unit = { message ->
        snackbar?.show(message) ?: Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }
    val effectiveTracks = remember(track, tracks) {
        if (track != null) listOf(track) else tracks
    }

    val isYouTubeLoggedIn by viewModel.isYouTubeLoggedIn.collectAsState()
    val youtubeUserPlaylists by viewModel.youtubeUserPlaylists.collectAsState()
    val onlinePlaylists by viewModel.onlinePlaylists.collectAsState()
    val offlinePlaylists by viewModel.playlists.collectAsState()

    var selectedFilter by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    var showCreateDialogType by remember { mutableStateOf<String?>(null) } // "online", "local", "youtube"
    var showCreateChoiceDialog by remember { mutableStateOf(false) }

    val colorScheme = MaterialTheme.colorScheme
    val accent = colorScheme.primary
    val sheetBg = colorScheme.surfaceContainerLow
    val cardBg = colorScheme.surfaceContainer
    val textPrimary = colorScheme.onSurface
    val textSecondary = colorScheme.onSurfaceVariant
    val closeBtnBg = colorScheme.surfaceContainerHighest

    // Dialog for creating YouTube playlist
    if (showCreateDialogType == "youtube") {
        CreateOnlinePlaylistDialog(
            onDismiss = { showCreateDialogType = null },
            onCreate = { name, desc ->
                viewModel.createYouTubePlaylist(name, desc ?: "") { id ->
                    if (id != null) {
                        effectiveTracks.forEach { trk ->
                            viewModel.addTrackToYouTubePlaylist(
                                InnerTubePlaylist(id = id, title = name),
                                trk
                            ) { _ -> }
                        }
                        val msg = if (effectiveTracks.isEmpty()) "Created YouTube Playlist \"$name\""
                        else if (effectiveTracks.size == 1) "Added \"${effectiveTracks.first().title}\" to \"$name\" (YouTube)"
                        else "Added ${effectiveTracks.size} tracks to \"$name\" (YouTube)"
                        showFeedback(msg)
                        onDismiss()
                    } else {
                        showFeedback("Failed to create YouTube Playlist")
                    }
                }
                showCreateDialogType = null
            },
            isDarkMode = isDarkMode
        )
    }

    // Dialog for creating Custom Online Playlist
    if (showCreateDialogType == "online") {
        CreateOnlinePlaylistDialog(
            onDismiss = { showCreateDialogType = null },
            onCreate = { name, desc ->
                viewModel.createOnlinePlaylist(name, desc) { newId ->
                    if (effectiveTracks.isNotEmpty()) {
                        viewModel.addTracksToOnlinePlaylist(newId, effectiveTracks)
                    }
                }
                showCreateDialogType = null
                val msg = if (effectiveTracks.isEmpty()) "Created Online Playlist \"$name\""
                else if (effectiveTracks.size == 1) "Added \"${effectiveTracks.first().title}\" to \"$name\""
                else "Added ${effectiveTracks.size} tracks to \"$name\""
                showFeedback(msg)
                onDismiss()
            },
            isDarkMode = isDarkMode
        )
    }

    // Dialog for creating Local Playlist
    if (showCreateDialogType == "local") {
        CreatePlaylistDialog(
            isDarkMode = isDarkMode,
            onConfirm = { name ->
                viewModel.createPlaylist(name) { newId ->
                    if (effectiveTracks.isNotEmpty()) {
                        if (effectiveTracks.size == 1) {
                            viewModel.addTrackToPlaylist(newId, effectiveTracks.first().id)
                        } else {
                            viewModel.addTracksToPlaylist(newId, effectiveTracks.map { it.id })
                        }
                    }
                }
                showCreateDialogType = null
                val msg = if (effectiveTracks.isEmpty()) "Created Local Playlist \"$name\""
                else if (effectiveTracks.size == 1) "Added \"${effectiveTracks.first().title}\" to \"$name\""
                else "Added ${effectiveTracks.size} tracks to \"$name\""
                showFeedback(msg)
                onDismiss()
            },
            onDismiss = { showCreateDialogType = null }
        )
    }

    // Choice Dialog to pick playlist type if clicking "Create New"
    if (showCreateChoiceDialog) {
        CreatePlaylistChoiceDialog(
            isYouTubeLoggedIn = isYouTubeLoggedIn,
            isDarkMode = isDarkMode,
            onSelectType = { type ->
                showCreateChoiceDialog = false
                showCreateDialogType = type
            },
            onDismiss = { showCreateChoiceDialog = false }
        )
    }

    // Build unified playlists list according to filter
    val allItems = remember(youtubeUserPlaylists, onlinePlaylists, offlinePlaylists, selectedFilter, isYouTubeLoggedIn) {
        val list = mutableListOf<PlaylistItemWrapper>()
        if (selectedFilter == "All" || selectedFilter == "YouTube") {
            if (isYouTubeLoggedIn) {
                list.addAll(youtubeUserPlaylists.map { PlaylistItemWrapper.YouTube(it) })
            }
        }
        if (selectedFilter == "All" || selectedFilter == "Online") {
            list.addAll(onlinePlaylists.map { PlaylistItemWrapper.CustomOnline(it) })
        }
        if (selectedFilter == "All" || selectedFilter == "Local") {
            list.addAll(offlinePlaylists.map { PlaylistItemWrapper.Local(it) })
        }
        list
    }

    // Filter items by search query
    val filteredItems = remember(allItems, searchQuery) {
        if (searchQuery.isBlank()) allItems
        else allItems.filter { item ->
            when (item) {
                is PlaylistItemWrapper.YouTube -> item.playlist.title.contains(searchQuery, ignoreCase = true)
                is PlaylistItemWrapper.CustomOnline -> item.playlist.name.contains(searchQuery, ignoreCase = true)
                is PlaylistItemWrapper.Local -> item.playlist.name.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    ExpressiveIconBadge(
                        imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                        contentDescription = null,
                        containerColor = colorScheme.primaryContainer,
                        contentColor = colorScheme.onPrimaryContainer,
                        shape = ExpressiveCookie12Shape,
                        size = 44.dp,
                        iconSize = 22.dp
                    )
                    Text(
                        text = "Add to Playlist",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = ActiveAppFontFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.4).sp
                        ),
                        color = textPrimary
                    )
                }
                ExpressiveIconBadge(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close",
                    containerColor = closeBtnBg,
                    contentColor = textPrimary,
                    shape = ExpressiveSquircleShape,
                    size = 38.dp,
                    iconSize = 18.dp,
                    onClick = onDismiss
                )
            }

            // Track info preview capsule
            if (track != null || effectiveTracks.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                TrackPreviewCapsule(
                    track = track ?: effectiveTracks.firstOrNull(),
                    trackCount = effectiveTracks.size,
                    accentColor = accent,
                    cardBg = cardBg,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Borderless Tonal Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        "Search playlists...",
                        color = textSecondary,
                        fontSize = 13.sp,
                        maxLines = 1
                    )
                },
                leadingIcon = {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Clear",
                                tint = textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                textStyle = LocalTextStyle.current.copy(
                    fontSize = 13.sp,
                    lineHeight = 16.sp
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = cardBg,
                    unfocusedContainerColor = cardBg,
                    focusedTextColor = textPrimary,
                    unfocusedTextColor = textPrimary,
                    cursorColor = accent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Spring-morphing Category filter chips
            val filterOptions = mutableListOf<Triple<String, Int, ImageVector>>()
            filterOptions.add(Triple("All", allItems.size, Icons.AutoMirrored.Filled.QueueMusic))
            if (isYouTubeLoggedIn) {
                filterOptions.add(Triple("YouTube", youtubeUserPlaylists.size, Icons.Default.CloudQueue))
            }
            filterOptions.add(Triple("Online", onlinePlaylists.size, Icons.Default.Stream))
            filterOptions.add(Triple("Local", offlinePlaylists.size, Icons.Default.Folder))

            LazyRow(
                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(filterOptions) { (filter, count, icon) ->
                    val isSelected = selectedFilter == filter
                    CategoryFilterChip(
                        label = filter,
                        count = count,
                        icon = icon,
                        isSelected = isSelected,
                        activeColor = accent,
                        cardBg = cardBg,
                        isDarkMode = isDarkMode,
                        textPrimary = textPrimary,
                        onClick = { selectedFilter = filter }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Elevated Borderless 'Create New Playlist' Card
            CreatePlaylistElevatedCard(
                selectedFilter = selectedFilter,
                accentColor = accent,
                textPrimary = textPrimary,
                textSecondary = textSecondary,
                isDarkMode = isDarkMode,
                onClick = {
                    when (selectedFilter) {
                        "YouTube" -> showCreateDialogType = "youtube"
                        "Online" -> showCreateDialogType = "online"
                        "Local" -> showCreateDialogType = "local"
                        else -> showCreateChoiceDialog = true
                    }
                }
            )

            Spacer(modifier = Modifier.height(14.dp))

            if (filteredItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ExpressiveIconBadge(
                            imageVector = if (searchQuery.isNotBlank()) Icons.Default.SearchOff else Icons.AutoMirrored.Filled.PlaylistAdd,
                            contentDescription = null,
                            containerColor = accent.copy(alpha = 0.14f),
                            contentColor = accent,
                            shape = ExpressiveSoftBurstShape,
                            size = 56.dp,
                            iconSize = 26.dp
                        )
                        Text(
                            text = if (searchQuery.isNotBlank()) "No playlists matching \"$searchQuery\""
                            else if (selectedFilter == "YouTube" && !isYouTubeLoggedIn) "Sign in to YouTube Music to view your playlists"
                            else "No playlists found in this category",
                            color = textSecondary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            } else {
                Text(
                    text = if (searchQuery.isNotBlank()) "Search Results (${filteredItems.size})" else "Choose Destination Playlist",
                    style = tabularTextStyle(
                        MaterialTheme.typography.labelSmall.copy(
                            fontFamily = ActiveAppFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.3.sp
                        )
                    ),
                    color = textSecondary,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                LazyColumn(
                    modifier = Modifier.heightIn(max = 340.dp),
                    verticalArrangement = Arrangement.spacedBy(2.5.dp)
                ) {
                    itemsIndexed(filteredItems) { index, item ->
                        val itemShape = expressiveSegmentedShape(index, filteredItems.size)
                        when (item) {
                            is PlaylistItemWrapper.YouTube -> {
                                YouTubePlaylistItemRow(
                                    ytPlaylist = item.playlist,
                                    effectiveTracks = effectiveTracks,
                                    viewModel = viewModel,
                                    cardBg = cardBg,
                                    shape = itemShape,
                                    textPrimary = textPrimary,
                                    textSecondary = textSecondary,
                                    onDismiss = onDismiss
                                )
                            }

                            is PlaylistItemWrapper.CustomOnline -> {
                                CustomOnlinePlaylistItemRow(
                                    onlinePl = item.playlist,
                                    effectiveTracks = effectiveTracks,
                                    viewModel = viewModel,
                                    cardBg = cardBg,
                                    shape = itemShape,
                                    textPrimary = textPrimary,
                                    textSecondary = textSecondary,
                                    onDismiss = onDismiss
                                )
                            }

                            is PlaylistItemWrapper.Local -> {
                                LocalPlaylistItemRow(
                                    localPl = item.playlist,
                                    effectiveTracks = effectiveTracks,
                                    viewModel = viewModel,
                                    cardBg = cardBg,
                                    shape = itemShape,
                                    textPrimary = textPrimary,
                                    textSecondary = textSecondary,
                                    onDismiss = onDismiss
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackPreviewCapsule(
    track: TrackEntity?,
    trackCount: Int,
    accentColor: Color,
    cardBg: Color,
    textPrimary: Color,
    textSecondary: Color
) {
    if (track == null && trackCount == 0) return

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (trackCount > 1) {
                ExpressiveIconBadge(
                    imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                    contentDescription = null,
                    containerColor = accentColor.copy(alpha = 0.18f),
                    contentColor = accentColor,
                    shape = ExpressiveSquircleShape,
                    size = 40.dp,
                    iconSize = 20.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$trackCount tracks selected",
                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                        color = textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Adding multi-track selection",
                        color = textSecondary,
                        fontSize = 11.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(ExpressivePillShape)
                        .background(accentColor.copy(alpha = 0.16f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Batch",
                        color = accentColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            } else if (track != null) {
                val artworkUrl = track.artworkUrl ?: if (track.filePath.startsWith("online:")) {
                    val vid = track.filePath.removePrefix("online:")
                    if (vid.isNotBlank()) "https://i.ytimg.com/vi/$vid/hqdefault.jpg" else null
                } else if (track.albumId > 0) {
                    "content://media/external/audio/albumart/${track.albumId}"
                } else null

                if (!artworkUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = artworkUrl,
                        contentDescription = null,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(ExpressiveSquircleShape)
                    )
                } else {
                    ExpressiveIconBadge(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        containerColor = accentColor.copy(alpha = 0.18f),
                        contentColor = accentColor,
                        shape = ExpressiveSquircleShape,
                        size = 40.dp,
                        iconSize = 18.dp
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        color = textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist,
                        color = textSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(ExpressivePillShape)
                        .background(accentColor.copy(alpha = 0.16f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Track",
                        color = accentColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryFilterChip(
    label: String,
    count: Int,
    icon: ImageVector,
    isSelected: Boolean,
    activeColor: Color,
    cardBg: Color,
    isDarkMode: Boolean,
    textPrimary: Color,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val onActive = colorScheme.onPrimary
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val corner by animateDpAsState(
        targetValue = if (isSelected) 24.dp else 14.dp,
        animationSpec = ExpressiveMotion.spatialSpring(),
        label = "ChipCorner_$label"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) activeColor else cardBg,
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "ChipBg_$label"
    )
    val textColor by animateColorAsState(
        targetValue = if (isSelected) onActive else textPrimary,
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "ChipTextColor_$label"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (isSelected) 1.12f else 1f,
        animationSpec = ExpressiveMotion.spatialSpring(),
        label = "ChipIconScale_$label"
    )

    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .expressivePressScale(pressed = isPressed, pressedScale = 0.93f)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(corner))
                .background(bgColor)
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) onActive else colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(15.dp)
                    .graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                    }
            )
            Text(
                text = when (label) {
                    "All" -> "All ($count)"
                    "YouTube" -> "YouTube Music ($count)"
                    "Online" -> "Online ($count)"
                    "Local" -> "Local ($count)"
                    else -> "$label ($count)"
                },
                style = tabularTextStyle(
                    MaterialTheme.typography.labelMedium.copy(
                        fontFamily = ActiveAppFontFamily,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
                    )
                ),
                color = textColor
            )
        }
    }
}

@Composable
private fun CreatePlaylistElevatedCard(
    selectedFilter: String,
    accentColor: Color,
    textPrimary: Color,
    textSecondary: Color,
    isDarkMode: Boolean,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val onAccent = colorScheme.onPrimary
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(20.dp),
        color = colorScheme.primaryContainer.copy(alpha = 0.68f),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .expressivePressScale(pressed = isPressed, pressedScale = 0.96f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ExpressiveIconBadge(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                containerColor = accentColor,
                contentColor = onAccent,
                shape = ExpressiveCookie9Shape,
                size = 42.dp,
                iconSize = 22.dp
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Create New Playlist",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = ActiveAppFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = colorScheme.onPrimaryContainer
                )
                Text(
                    text = when (selectedFilter) {
                        "YouTube" -> "Create on YouTube Music"
                        "Online" -> "Create Online Playlist with Cloud Sync"
                        "Local" -> "Create Local Device Playlist"
                        else -> "YouTube, Online, or Device playlist"
                    },
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = ActiveAppFontFamily,
                        fontSize = 11.sp
                    ),
                    color = colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                )
            }

            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(ExpressiveSquircleShape)
                    .background(colorScheme.onPrimaryContainer.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun YouTubePlaylistItemRow(
    ytPlaylist: InnerTubePlaylist,
    effectiveTracks: List<TrackEntity>,
    viewModel: PlayerViewModel,
    cardBg: Color,
    shape: Shape,
    textPrimary: Color,
    textSecondary: Color,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val snackbar = LocalAppSnackbar.current
    val showFeedback: (String) -> Unit = { message ->
        snackbar?.show(message) ?: Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }
    val colorScheme = MaterialTheme.colorScheme
    var ytTracks by remember(ytPlaylist.id) { mutableStateOf<List<TrackEntity>?>(null) }

    LaunchedEffect(ytPlaylist.id) {
        val query = if (ytPlaylist.id == "LM") "browse:LM" else "browse:${ytPlaylist.id}"
        ytTracks = viewModel.getCuratedPlaylistTracks(query)
    }

    val isAlreadyInYtPlaylist = remember(ytTracks, effectiveTracks) {
        if (effectiveTracks.size == 1) {
            val single = effectiveTracks.first()
            val targetVideoId = if (single.filePath.startsWith("online:")) single.filePath.removePrefix("online:") else ""
            ytTracks?.any { ytTrack ->
                ytTrack.id == single.id ||
                    (targetVideoId.isNotBlank() && ytTrack.filePath == single.filePath) ||
                    (ytTrack.title.equals(single.title, ignoreCase = true) && ytTrack.artist.equals(single.artist, ignoreCase = true))
            } ?: false
        } else false
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val addedColor = colorScheme.tertiary
    val ytAccent = YouTubeAccent

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .expressivePressScale(pressed = isPressed, pressedScale = 0.985f)
            .clip(shape)
            .background(if (isAlreadyInYtPlaylist) colorScheme.tertiaryContainer.copy(alpha = 0.65f) else cardBg)
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                if (isAlreadyInYtPlaylist && effectiveTracks.size == 1) {
                    showFeedback("Already in \"${ytPlaylist.title}\"")
                    onDismiss()
                    return@clickable
                }
                showFeedback("Adding to \"${ytPlaylist.title}\"...")
                effectiveTracks.forEach { trk ->
                    viewModel.addTrackToYouTubePlaylist(ytPlaylist, trk) { _ -> }
                }
                showFeedback("Added ${effectiveTracks.size} song(s) to \"${ytPlaylist.title}\" (YouTube Music)")
                onDismiss()
            }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!ytPlaylist.artworkUrl.isNullOrBlank()) {
            AsyncImage(
                model = ytPlaylist.artworkUrl,
                contentDescription = ytPlaylist.title,
                modifier = Modifier
                    .size(44.dp)
                    .clip(ExpressiveSquircleShape)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(ExpressiveSquircleShape)
                    .background(Brush.linearGradient(listOf(colorScheme.errorContainer, colorScheme.error.copy(alpha = 0.85f)))),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Filled.PlaylistPlay, contentDescription = null, tint = colorScheme.onError)
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = ytPlaylist.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = ActiveAppFontFamily, fontSize = 14.sp, fontWeight = FontWeight.Bold),
                    color = textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Box(
                    modifier = Modifier
                        .clip(ExpressivePillShape)
                        .background(colorScheme.errorContainer)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "YouTube",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = ActiveAppFontFamily, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold),
                        color = colorScheme.onErrorContainer
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (ytPlaylist.subtitle.isNotBlank()) ytPlaylist.subtitle else "YouTube Music Playlist",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = ActiveAppFontFamily, fontSize = 11.sp),
                    color = textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isAlreadyInYtPlaylist) {
                    Text(
                        text = "• Added",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = ActiveAppFontFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = addedColor
                    )
                }
            }
        }

        AnimatedContent(
            targetState = isAlreadyInYtPlaylist,
            transitionSpec = {
                (scaleIn(ExpressiveMotion.spatialSpring()) + fadeIn())
                    .togetherWith(scaleOut(targetScale = 0.5f) + fadeOut())
            },
            label = "YtCheckmarkAnim"
        ) { alreadyIn ->
            ExpressiveIconBadge(
                imageVector = if (alreadyIn) Icons.Default.CheckCircle else Icons.Default.Add,
                contentDescription = if (alreadyIn) "Already Added" else "Add",
                containerColor = if (alreadyIn) colorScheme.tertiaryContainer else colorScheme.errorContainer,
                contentColor = if (alreadyIn) colorScheme.onTertiaryContainer else ytAccent,
                shape = if (alreadyIn) ExpressiveCookie12Shape else ExpressiveSquircleShape,
                size = 34.dp,
                iconSize = 18.dp
            )
        }
    }
}

@Composable
private fun CustomOnlinePlaylistItemRow(
    onlinePl: OnlinePlaylistEntity,
    effectiveTracks: List<TrackEntity>,
    viewModel: PlayerViewModel,
    cardBg: Color,
    shape: Shape,
    textPrimary: Color,
    textSecondary: Color,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val snackbar = LocalAppSnackbar.current
    val showFeedback: (String) -> Unit = { message ->
        snackbar?.show(message) ?: Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }
    val colorScheme = MaterialTheme.colorScheme
    val userTracksFlow = remember(onlinePl.id) { viewModel.getOnlinePlaylistTracks(onlinePl.id) }
    val userTracks by userTracksFlow.collectAsState(initial = emptyList())
    val isAlreadyInPlaylist = remember(userTracks, effectiveTracks) {
        if (effectiveTracks.size == 1) {
            val single = effectiveTracks.first()
            userTracks.any { it.id == single.id || (it.title.equals(single.title, ignoreCase = true) && it.artist.equals(single.artist, ignoreCase = true)) }
        } else false
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val addedColor = colorScheme.tertiary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .expressivePressScale(pressed = isPressed, pressedScale = 0.985f)
            .clip(shape)
            .background(if (isAlreadyInPlaylist) colorScheme.tertiaryContainer.copy(alpha = 0.65f) else cardBg)
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                if (isAlreadyInPlaylist && effectiveTracks.size == 1) {
                    showFeedback("Already in \"${onlinePl.name}\"")
                    onDismiss()
                    return@clickable
                }
                if (effectiveTracks.size == 1) {
                    viewModel.addTrackToOnlinePlaylist(onlinePl.id, effectiveTracks.first())
                } else {
                    viewModel.addTracksToOnlinePlaylist(onlinePl.id, effectiveTracks)
                }
                showFeedback("Added ${effectiveTracks.size} track(s) to \"${onlinePl.name}\"")
                onDismiss()
            }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PlaylistCollageArt(
            tracks = userTracks,
            modifier = Modifier
                .size(44.dp)
                .clip(ExpressiveSquircleShape),
            cornerRadius = 12.dp,
            fallbackGradient = listOf(colorScheme.secondary, colorScheme.primary)
        )

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = onlinePl.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = ActiveAppFontFamily, fontSize = 14.sp, fontWeight = FontWeight.Bold),
                    color = textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Box(
                    modifier = Modifier
                        .clip(ExpressivePillShape)
                        .background(colorScheme.secondaryContainer)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "Online",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = ActiveAppFontFamily, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold),
                        color = colorScheme.onSecondaryContainer
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (!onlinePl.description.isNullOrBlank()) onlinePl.description else "${userTracks.size} songs",
                    style = tabularTextStyle(MaterialTheme.typography.bodySmall.copy(fontFamily = ActiveAppFontFamily, fontSize = 11.sp)),
                    color = textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isAlreadyInPlaylist) {
                    Text(
                        text = "• Added",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = ActiveAppFontFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = addedColor
                    )
                }
            }
        }

        AnimatedContent(
            targetState = isAlreadyInPlaylist,
            transitionSpec = {
                (scaleIn(ExpressiveMotion.spatialSpring()) + fadeIn())
                    .togetherWith(scaleOut(targetScale = 0.5f) + fadeOut())
            },
            label = "CustomOnlineCheckmarkAnim"
        ) { alreadyIn ->
            ExpressiveIconBadge(
                imageVector = if (alreadyIn) Icons.Default.CheckCircle else Icons.Default.Add,
                contentDescription = if (alreadyIn) "Already Added" else "Add",
                containerColor = if (alreadyIn) colorScheme.tertiaryContainer else colorScheme.primaryContainer,
                contentColor = if (alreadyIn) colorScheme.onTertiaryContainer else colorScheme.onPrimaryContainer,
                shape = if (alreadyIn) ExpressiveCookie12Shape else ExpressiveSquircleShape,
                size = 34.dp,
                iconSize = 18.dp
            )
        }
    }
}

@Composable
private fun LocalPlaylistItemRow(
    localPl: PlaylistEntity,
    effectiveTracks: List<TrackEntity>,
    viewModel: PlayerViewModel,
    cardBg: Color,
    shape: Shape,
    textPrimary: Color,
    textSecondary: Color,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val snackbar = LocalAppSnackbar.current
    val showFeedback: (String) -> Unit = { message ->
        snackbar?.show(message) ?: Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }
    val colorScheme = MaterialTheme.colorScheme
    val localTracksFlow = remember(localPl.id) { viewModel.getPlaylistTracks(localPl.id) }
    val localTracks by localTracksFlow.collectAsState(initial = emptyList())
    val isAlreadyInPlaylist = remember(localTracks, effectiveTracks) {
        if (effectiveTracks.size == 1) {
            val single = effectiveTracks.first()
            localTracks.any { it.id == single.id || (it.title.equals(single.title, ignoreCase = true) && it.artist.equals(single.artist, ignoreCase = true)) }
        } else false
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val addedColor = LocalAccent

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .expressivePressScale(pressed = isPressed, pressedScale = 0.985f)
            .clip(shape)
            .background(if (isAlreadyInPlaylist) colorScheme.tertiaryContainer.copy(alpha = 0.65f) else cardBg)
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                if (isAlreadyInPlaylist && effectiveTracks.size == 1) {
                    showFeedback("Already in \"${localPl.name}\"")
                    onDismiss()
                    return@clickable
                }
                if (effectiveTracks.size == 1) {
                    viewModel.addTrackToPlaylist(localPl.id, effectiveTracks.first().id)
                } else {
                    viewModel.addTracksToPlaylist(localPl.id, effectiveTracks.map { it.id })
                }
                showFeedback("Added ${effectiveTracks.size} track(s) to \"${localPl.name}\"")
                onDismiss()
            }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PlaylistCollageArt(
            tracks = localTracks,
            modifier = Modifier
                .size(44.dp)
                .clip(ExpressiveSquircleShape),
            cornerRadius = 12.dp,
            fallbackGradient = listOf(colorScheme.tertiary, colorScheme.primary)
        )

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = localPl.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = ActiveAppFontFamily, fontSize = 14.sp, fontWeight = FontWeight.Bold),
                    color = textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Box(
                    modifier = Modifier
                        .clip(ExpressivePillShape)
                        .background(colorScheme.tertiaryContainer)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "Local",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = ActiveAppFontFamily, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold),
                        color = colorScheme.onTertiaryContainer
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "${localTracks.size} songs",
                    style = tabularTextStyle(MaterialTheme.typography.bodySmall.copy(fontFamily = ActiveAppFontFamily, fontSize = 11.sp)),
                    color = textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isAlreadyInPlaylist) {
                    Text(
                        text = "• Added",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = ActiveAppFontFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = addedColor
                    )
                }
            }
        }

        AnimatedContent(
            targetState = isAlreadyInPlaylist,
            transitionSpec = {
                (scaleIn(ExpressiveMotion.spatialSpring()) + fadeIn())
                    .togetherWith(scaleOut(targetScale = 0.5f) + fadeOut())
            },
            label = "LocalCheckmarkAnim"
        ) { alreadyIn ->
            ExpressiveIconBadge(
                imageVector = if (alreadyIn) Icons.Default.CheckCircle else Icons.Default.Add,
                contentDescription = if (alreadyIn) "Already Added" else "Add",
                containerColor = colorScheme.tertiaryContainer,
                contentColor = colorScheme.onTertiaryContainer,
                shape = if (alreadyIn) ExpressiveCookie12Shape else ExpressiveSquircleShape,
                size = 34.dp,
                iconSize = 18.dp
            )
        }
    }
}

@Composable
fun CreatePlaylistChoiceDialog(
    isYouTubeLoggedIn: Boolean,
    isDarkMode: Boolean = true,
    onSelectType: (type: String) -> Unit, // "youtube", "online", "local"
    onDismiss: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val sheetBg = colorScheme.surfaceContainerHigh
    val cardBg = colorScheme.surfaceContainer
    val textPrimary = colorScheme.onSurface
    val textSecondary = colorScheme.onSurfaceVariant

    val options = buildList {
        if (isYouTubeLoggedIn) {
            add(
                ChoiceOptionSpec(
                    type = "youtube",
                    title = "YouTube Music Playlist",
                    subtitle = "Syncs with your YouTube account",
                    icon = Icons.Default.CloudQueue,
                    containerColor = colorScheme.errorContainer,
                    contentColor = colorScheme.onErrorContainer,
                    badgeShape = ExpressiveSoftBurstShape
                )
            )
        }
        add(
            ChoiceOptionSpec(
                type = "online",
                title = "Custom Online Playlist",
                subtitle = "Online streaming playlist with cloud backup",
                icon = Icons.Default.Stream,
                containerColor = colorScheme.primaryContainer,
                contentColor = colorScheme.onPrimaryContainer,
                badgeShape = ExpressiveCookie9Shape
            )
        )
        add(
            ChoiceOptionSpec(
                type = "local",
                title = "Device Local Playlist",
                subtitle = "Stored locally on your phone",
                icon = Icons.Default.LibraryMusic,
                containerColor = colorScheme.tertiaryContainer,
                contentColor = colorScheme.onTertiaryContainer,
                badgeShape = ExpressiveClover4Shape
            )
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = sheetBg,
        tonalElevation = 0.dp,
        title = {
            Text(
                text = "Create New Playlist",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = ActiveAppFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    letterSpacing = (-0.4).sp
                ),
                color = textPrimary
            )
        },
        text = {
            ExpressiveSegmentedGroup {
                options.forEachIndexed { index, spec ->
                    ExpressiveSegmentedItem(
                        index = index,
                        count = options.size,
                        containerColor = cardBg,
                        onClick = { onSelectType(spec.type) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ExpressiveIconBadge(
                                imageVector = spec.icon,
                                contentDescription = null,
                                containerColor = spec.containerColor,
                                contentColor = spec.contentColor,
                                shape = spec.badgeShape,
                                size = 42.dp,
                                iconSize = 20.dp
                            )
                            Column {
                                Text(
                                    text = spec.title,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = ActiveAppFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    ),
                                    color = textPrimary
                                )
                                Text(
                                    text = spec.subtitle,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = ActiveAppFontFamily,
                                        fontSize = 11.sp
                                    ),
                                    color = textSecondary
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
                onClick = onDismiss,
                shape = ExpressivePillShape,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = "Cancel",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = ActiveAppFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = textSecondary
                )
            }
        }
    )
}

private data class ChoiceOptionSpec(
    val type: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val containerColor: Color,
    val contentColor: Color,
    val badgeShape: Shape
)
