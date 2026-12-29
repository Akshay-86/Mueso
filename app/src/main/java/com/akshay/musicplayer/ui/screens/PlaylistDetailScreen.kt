package com.akshay.musicplayer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.akshay.musicplayer.data.db.PlaylistEntity
import com.akshay.musicplayer.domain.models.TrackEntity
import com.akshay.musicplayer.ui.viewmodel.PlayerViewModel

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import com.akshay.musicplayer.ui.components.AddToPlaylistBottomSheet
import com.akshay.musicplayer.ui.components.ExpressiveIconBadge
import com.akshay.musicplayer.ui.components.LivingShapeBackdrop
import com.akshay.musicplayer.ui.components.LocalBottomOverlayPadding
import com.akshay.musicplayer.ui.components.PlaylistCollageArt
import com.akshay.musicplayer.ui.components.SmartArtworkImage
import com.akshay.musicplayer.ui.components.expressiveSegmentedShape
import com.akshay.musicplayer.ui.theme.ExpressiveClover4Shape
import com.akshay.musicplayer.ui.theme.ExpressiveCookie9Shape
import com.akshay.musicplayer.ui.theme.ExpressiveMotion
import com.akshay.musicplayer.ui.theme.ExpressivePillShape
import com.akshay.musicplayer.ui.theme.ExpressiveSoftBurstShape
import com.akshay.musicplayer.ui.theme.ExpressiveSquircleShape
import com.akshay.musicplayer.ui.theme.ActiveAppFontFamily
import com.akshay.musicplayer.ui.theme.tabularTextStyle
import com.akshay.musicplayer.ui.utils.rememberPlaylistGradient

private val AccentOrange: Color
    @Composable
    get() = MaterialTheme.colorScheme.primary

@Composable
fun PlaylistDetailScreen(
    playlist: PlaylistEntity,
    viewModel: PlayerViewModel,
    onBack: () -> Unit,
    onNavigateToPlayer: () -> Unit
) {
    val tracksFlow = remember(playlist.id) { viewModel.getPlaylistTracks(playlist.id) }
    val tracks by tracksFlow.collectAsState(initial = emptyList<TrackEntity>())
    val isDarkMode by viewModel.isDarkMode.collectAsState()
    var showMenu by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showAddToPlaylist by remember { mutableStateOf(false) }
    var selectedTrackForPlaylist by remember { mutableStateOf<TrackEntity?>(null) }

    val colorScheme = MaterialTheme.colorScheme
    val context = androidx.compose.ui.platform.LocalContext.current
    val accent = colorScheme.primary
    val onAccent = colorScheme.onPrimary
    val textPrimary = colorScheme.onSurface
    val textSecondary = colorScheme.onSurfaceVariant
    val tonalSurface = colorScheme.surfaceContainerHigh
    val menuContainerColor = colorScheme.surfaceContainerHigh
    val menuShape = RoundedCornerShape(22.dp)
    val menuTextPrimary = colorScheme.onSurface
    val menuIconTint = colorScheme.onSurfaceVariant
    val dropdownBg = menuContainerColor

    // Drag state
    var displayTracks by remember(tracks) { mutableStateOf(tracks) }
    var initialDragIndex by remember { mutableStateOf<Int?>(null) }
    var draggedIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val itemHeightPx = with(LocalDensity.current) { 68.dp.toPx() }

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

    val dynamicGradient = rememberPlaylistGradient(
        tracks = tracks,
        title = playlist.name
    )

    if (showAddToPlaylist) {
        AddToPlaylistBottomSheet(
            tracks = displayTracks,
            viewModel = viewModel,
            isDarkMode = isDarkMode,
            onDismiss = { showAddToPlaylist = false }
        )
    }

    if (selectedTrackForPlaylist != null) {
        AddToPlaylistBottomSheet(
            track = selectedTrackForPlaylist,
            viewModel = viewModel,
            isDarkMode = isDarkMode,
            onDismiss = { selectedTrackForPlaylist = null }
        )
    }


    if (showRenameDialog) {
        RenamePlaylistDialog(
            initialName = playlist.name,
            isDarkMode = isDarkMode,
            onConfirm = { newName ->
                viewModel.renamePlaylist(playlist.id, newName)
                showRenameDialog = false
            },
            onDismiss = { showRenameDialog = false }
        )
    }

    if (showDeleteConfirmDialog) {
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
            text = { Text("Are you sure you want to delete \"${playlist.name}\"?", color = textSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirmDialog = false
                        viewModel.deletePlaylist(playlist.id)
                        onBack()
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
            containerColor = dropdownBg
        )
    }

    androidx.activity.compose.BackHandler {
        if (showSearch) {
            showSearch = false
            searchQuery = ""
        } else {
            onBack()
        }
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
            // Top Hero Banner Gradient with 2x2 Collage Art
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
                        seedKey = playlist.id,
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
                                onClick = onBack,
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
                                text = playlist.name,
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

                            // Options menu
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
                                        contentDescription = "Options",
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
                                                append("Check out \"${playlist.name}\" on Mueso:\n")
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

                        // Search Bar (if toggled)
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

                        // Centered Hero 2x2 Collage Cover Art Card
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(216.dp)) {
                                LivingShapeBackdrop(
                                    modifier = Modifier.fillMaxSize(),
                                    seedKey = "collage_${playlist.id}",
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.14f),
                                        colorScheme.tertiaryContainer.copy(alpha = 0.20f)
                                    ),
                                    shapeCount = 2
                                )
                                PlaylistCollageArt(
                                    tracks = tracks,
                                    modifier = Modifier.size(168.dp),
                                    cornerRadius = 28.dp,
                                    fallbackGradient = dynamicGradient
                                )
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = playlist.name,
                                    color = Color.White,
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.5).sp,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Box(
                                    modifier = Modifier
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

            // Play All SplitButtonLayout + Shuffle & More Actions Bar
            if (tracks.isNotEmpty()) {
                item {
                    var showActionMenu by remember { mutableStateOf(false) }
                    var showSplitMenu by remember { mutableStateOf(false) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // M3E SplitButtonLayout: Play All + Quick Shuffle/Radio Menu
                        Box {
                            val leadingShapes = SplitButtonDefaults.leadingButtonShapesFor(SplitButtonDefaults.MediumContainerHeight)
                            val trailingShapes = SplitButtonDefaults.trailingButtonShapesFor(SplitButtonDefaults.MediumContainerHeight)
                            val primaryColors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = onAccent
                            )
                            SplitButtonLayout(
                                leadingButton = {
                                    SplitButtonDefaults.LeadingButton(
                                        onClick = {
                                            viewModel.touchPlaylist(playlist.id)
                                            viewModel.playQueue(filteredTracks)
                                            onNavigateToPlayer()
                                        },
                                        modifier = Modifier.heightIn(min = 50.dp),
                                        shapes = leadingShapes,
                                        colors = primaryColors
                                    ) {
                                        Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(SplitButtonDefaults.LeadingIconSize))
                                        Spacer(modifier = Modifier.size(ButtonDefaults.IconSpacing))
                                        Text(
                                            "Play All",
                                            fontFamily = ActiveAppFontFamily,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 14.sp,
                                            maxLines = 1
                                        )
                                    }
                                },
                                trailingButton = {
                                    SplitButtonDefaults.TrailingButton(
                                        checked = showSplitMenu,
                                        onCheckedChange = { showSplitMenu = it },
                                        modifier = Modifier.heightIn(min = 50.dp),
                                        shapes = trailingShapes,
                                        colors = primaryColors
                                    ) {
                                        val rotation by animateFloatAsState(
                                            targetValue = if (showSplitMenu) 180f else 0f,
                                            animationSpec = ExpressiveMotion.spatialSpring(),
                                            label = "playlistSplitChevron"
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
                                        viewModel.touchPlaylist(playlist.id)
                                        viewModel.playShuffle(filteredTracks)
                                        onNavigateToPlayer()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Start mix / Radio", color = menuTextPrimary, fontFamily = ActiveAppFontFamily, fontWeight = FontWeight.SemiBold) },
                                    leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp)) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    onClick = {
                                        showSplitMenu = false
                                        if (tracks.isNotEmpty()) {
                                            viewModel.startMix(filteredTracks)
                                            onNavigateToPlayer()
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Play next", color = menuTextPrimary, fontFamily = ActiveAppFontFamily, fontWeight = FontWeight.Medium) },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistPlay, contentDescription = null, tint = menuIconTint, modifier = Modifier.size(18.dp)) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    onClick = {
                                        showSplitMenu = false
                                        viewModel.playNextTracks(filteredTracks)
                                        android.widget.Toast.makeText(context, "Playing next after current song", android.widget.Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }
                        }

                        // Shuffle Tonal Pill Button
                        FilledTonalButton(
                            onClick = {
                                viewModel.touchPlaylist(playlist.id)
                                viewModel.playShuffle(filteredTracks)
                                onNavigateToPlayer()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = colorScheme.secondaryContainer,
                                contentColor = colorScheme.onSecondaryContainer
                            ),
                            shape = ExpressivePillShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Icon(Icons.Default.Shuffle, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Shuffle", fontFamily = ActiveAppFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
                        }

                        // 3-Dots Action Menu Button
                        Box {
                            ExpressiveIconBadge(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "More Options",
                                containerColor = tonalSurface,
                                contentColor = textPrimary,
                                shape = ExpressiveCookie9Shape,
                                size = 48.dp,
                                iconSize = 21.dp,
                                onClick = { showActionMenu = true }
                            )

                            DropdownMenu(
                                expanded = showActionMenu,
                                onDismissRequest = { showActionMenu = false },
                                shape = menuShape,
                                containerColor = menuContainerColor,
                                shadowElevation = 12.dp
                            ) {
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
                                            viewModel.startMix(filteredTracks)
                                            onNavigateToPlayer()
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
                                        if (tracks.isNotEmpty()) {
                                            viewModel.playNextTracks(filteredTracks)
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
                                        if (tracks.isNotEmpty()) {
                                            viewModel.addTracksToQueue(tracks)
                                            android.widget.Toast.makeText(context, "Added ${tracks.size} track(s) to Queue", android.widget.Toast.LENGTH_SHORT).show()
                                        }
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
                                            append("Check out \"${playlist.name}\" on Mueso:\n")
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

            if (tracks.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(contentAlignment = Alignment.Center) {
                                Box(
                                    modifier = Modifier
                                        .size(112.dp)
                                        .clip(ExpressiveSoftBurstShape)
                                        .background(accent.copy(alpha = 0.12f))
                                )
                                ExpressiveIconBadge(
                                    imageVector = Icons.Default.MusicNote,
                                    contentDescription = null,
                                    containerColor = accent.copy(alpha = 0.2f),
                                    contentColor = accent,
                                    shape = ExpressiveClover4Shape,
                                    size = 68.dp,
                                    iconSize = 32.dp
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                "This playlist is empty",
                                color = textPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.3).sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Add songs from the library", color = textSecondary, fontSize = 13.5.sp)
                        }
                    }
                }
            } else {
                itemsIndexed(filteredTracks, key = { index, track -> "${track.id}_$index" }) { index, track ->
                    val isDragging = draggedIndex == index

                    PlaylistTrackItem(
                        index = index + 1,
                        totalCount = filteredTracks.size,
                        track = track,
                        isDarkMode = isDarkMode,
                        isDragging = isDragging,
                        dragOffsetY = if (isDragging) dragOffset else 0f,
                        onClick = {
                            viewModel.touchPlaylist(playlist.id)
                            viewModel.playQueue(filteredTracks, index)
                            onNavigateToPlayer()
                        },
                        onPlayNext = {
                            viewModel.playNext(track)
                            android.widget.Toast.makeText(context, "Playing next: ${track.title}", android.widget.Toast.LENGTH_SHORT).show()
                        },
                        onAddToQueue = {
                            viewModel.addToQueue(track)
                            android.widget.Toast.makeText(context, "Added to queue: ${track.title}", android.widget.Toast.LENGTH_SHORT).show()
                        },
                        onAddToPlaylist = {
                            selectedTrackForPlaylist = track
                        },
                        onGoToArtist = {
                            viewModel.setSearchQuery(track.artist)
                        },
                        onShare = {
                            val sendIntent = android.content.Intent().apply {
                                action = android.content.Intent.ACTION_SEND
                                putExtra(android.content.Intent.EXTRA_TEXT, "Listening to \"${track.title}\" by ${track.artist} on Mueso")
                                type = "text/plain"
                            }
                            context.startActivity(android.content.Intent.createChooser(sendIntent, "Share Track"))
                        },
                        onMoveUp = if (searchQuery.isBlank() && index > 0) {
                            { viewModel.moveTrackInPlaylist(playlist.id, index, index - 1) }
                        } else null,
                        onMoveDown = if (searchQuery.isBlank() && index < filteredTracks.size - 1) {
                            { viewModel.moveTrackInPlaylist(playlist.id, index, index + 1) }
                        } else null,
                        onRemove = { viewModel.removeTrackFromPlaylist(playlist.id, track.id) },
                        dragModifier = if (searchQuery.isNotEmpty()) Modifier else Modifier.pointerInput(track.id) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    initialDragIndex = index
                                    draggedIndex = index
                                    dragOffset = 0f
                                    android.util.Log.d("MUESO_DRAG", "[LocalPlaylist] Started dragging '${track.title}' from index $index")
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
                                        android.util.Log.d("MUESO_DRAG", "[LocalPlaylist] Locally moved '${track.title}' DOWN to index $next")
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
                                        android.util.Log.d("MUESO_DRAG", "[LocalPlaylist] Locally moved '${track.title}' UP to index $prev")
                                    }
                                },
                                onDragEnd = {
                                    val start = initialDragIndex
                                    val finalIdx = draggedIndex
                                    if (start != null && finalIdx != null && start != finalIdx) {
                                        viewModel.moveTrackInPlaylist(playlist.id, start, finalIdx)
                                        android.util.Log.d("MUESO_DRAG", "[LocalPlaylist] Drag finished! Committed move from $start -> $finalIdx")
                                    }
                                    draggedIndex = null
                                    initialDragIndex = null
                                    dragOffset = 0f
                                },
                                onDragCancel = {
                                    val start = initialDragIndex
                                    val finalIdx = draggedIndex
                                    if (start != null && finalIdx != null && start != finalIdx) {
                                        viewModel.moveTrackInPlaylist(playlist.id, start, finalIdx)
                                        android.util.Log.d("MUESO_DRAG", "[LocalPlaylist] Drag end/cancel! Committed move from $start -> $finalIdx")
                                    }
                                    draggedIndex = null
                                    initialDragIndex = null
                                    dragOffset = 0f
                                }
                            )
                        }
                    )
                }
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
    val accent = colorScheme.primary
    val onAccent = colorScheme.onPrimary
    val textPrimary = colorScheme.onSurface
    val textSecondary = colorScheme.onSurfaceVariant

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = dialogBg,
        title = {
            Text(
                "Rename Playlist",
                color = textPrimary,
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
                placeholder = { Text("Playlist name", color = textSecondary) },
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
                shape = ExpressivePillShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = onAccent,
                    disabledContainerColor = fieldBg
                )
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

@Composable
private fun PlaylistTrackItem(
    index: Int,
    totalCount: Int,
    track: TrackEntity,
    isDarkMode: Boolean = true,
    isDragging: Boolean,
    dragOffsetY: Float,
    onClick: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onGoToArtist: () -> Unit,
    onShare: () -> Unit,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
    dragModifier: Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val minutes = (track.duration / 1000) / 60
    val seconds = (track.duration / 1000) % 60

    val textPrimary = colorScheme.onSurface
    val textSecondary = colorScheme.onSurfaceVariant
    val iconTint = colorScheme.onSurfaceVariant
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
                scaleX = if (isDragging) 1.02f else 1f
                scaleY = if (isDragging) 1.02f else 1f
                shadowElevation = if (isDragging) 8f else 0f
            }
            .padding(start = 16.dp, end = 16.dp, bottom = if (zeroBasedIndex < totalCount - 1) 2.5.dp else 0.dp)
            .clip(rowShape)
            .background(if (isDragging) colorScheme.surfaceContainerHighest else colorScheme.surfaceContainer)
            .then(dragModifier)
            .clickable(onClick = onClick)
            .heightIn(min = 64.dp)
            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Album art
        val artworkModel = remember(track.artworkUrl, track.albumId, track.filePath) {
            track.artworkUrl
                ?: if (track.albumId > 0) "content://media/external/audio/albumart/${track.albumId}"
                else track.filePath
        }

        SmartArtworkImage(
            artworkUrl = artworkModel,
            contentDescription = track.title,
            modifier = Modifier
                .size(48.dp)
                .clip(ExpressiveSquircleShape)
        )

        // Track info
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                color = textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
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
                    color = textSecondary,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Text("·", color = textSecondary.copy(alpha = 0.6f), fontSize = 13.sp)
                Text(
                    "%d:%02d".format(minutes, seconds),
                    color = textSecondary.copy(alpha = 0.78f),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
        }

        // Options menu
        var showItemMenu by remember { mutableStateOf(false) }
        Box {
            IconButton(
                onClick = { showItemMenu = true },
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    Icons.Default.MoreVert,
                    contentDescription = "Options",
                    tint = iconTint
                )
            }

            DropdownMenu(
                expanded = showItemMenu,
                onDismissRequest = { showItemMenu = false },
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
                        showItemMenu = false
                        onPlayNext()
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
                        showItemMenu = false
                        onAddToQueue()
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
                        showItemMenu = false
                        onAddToPlaylist()
                    },
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp).clip(RoundedCornerShape(14.dp))
                )

                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = menuIconTint, modifier = Modifier.size(18.dp))
                            Text("Go to artist", color = menuTextPrimary, fontWeight = FontWeight.Medium)
                        }
                    },
                    onClick = {
                        showItemMenu = false
                        onGoToArtist()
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
                        showItemMenu = false
                        onShare()
                    },
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp).clip(RoundedCornerShape(14.dp))
                )

                if (onMoveUp != null) {
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Default.ArrowUpward, contentDescription = null, tint = menuIconTint, modifier = Modifier.size(18.dp))
                                Text("Move up", color = menuTextPrimary, fontWeight = FontWeight.Medium)
                            }
                        },
                        onClick = {
                            showItemMenu = false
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
                            showItemMenu = false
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
                            showItemMenu = false
                            onRemove()
                        },
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp).clip(RoundedCornerShape(14.dp))
                    )
                }
            }
        }
    }
}
