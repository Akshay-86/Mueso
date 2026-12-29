package com.akshay.musicplayer.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akshay.musicplayer.data.remote.innertube.InnerTubeArtist
import com.akshay.musicplayer.data.remote.innertube.InnerTubeArtistPage
import com.akshay.musicplayer.data.remote.innertube.InnerTubePlaylist
import com.akshay.musicplayer.data.remote.innertube.InnerTubeTrack
import com.akshay.musicplayer.ui.components.ExpressiveContainedLoadingIndicator
import com.akshay.musicplayer.ui.components.ExpressiveIconBadge
import com.akshay.musicplayer.ui.components.LivingShapeBackdrop
import com.akshay.musicplayer.ui.components.LocalBottomOverlayPadding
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
import com.akshay.musicplayer.ui.viewmodel.PlayerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArtistDetailScreen(
    artistPage: InnerTubeArtistPage?,
    isLoading: Boolean,
    isDarkMode: Boolean = true,
    viewModel: PlayerViewModel,
    onBackClick: () -> Unit,
    onArtistClick: (InnerTubeArtist) -> Unit,
    onPlaylistClick: (SelectedOnlinePlaylist) -> Unit,
    onNavigateToPlayer: () -> Unit
) {
    BackHandler(onBack = onBackClick)

    val colorScheme = MaterialTheme.colorScheme
    val bgColor = colorScheme.background
    val accent = colorScheme.primary
    val onAccent = colorScheme.onPrimary
    val textColor = colorScheme.onBackground
    val textSubColor = colorScheme.onSurfaceVariant
    val cardBg = colorScheme.surfaceContainer
    val menuBg = colorScheme.surfaceContainerHigh
    var isBioExpanded by remember { mutableStateOf(false) }
    var showSplitMenu by remember { mutableStateOf(false) }

    val bottomClearance = LocalBottomOverlayPadding.current +
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        if (artistPage == null && isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    ExpressiveContainedLoadingIndicator(size = 64.dp)
                    Text(
                        "Loading artist details...",
                        color = textSubColor,
                        fontFamily = ActiveAppFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        } else if (artistPage != null) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = bottomClearance)
            ) {
                // 1. Hero Header Section
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(360.dp)
                    ) {
                        val banner = artistPage.bannerUrl ?: artistPage.thumbnailUrl
                        if (!banner.isNullOrBlank()) {
                            SmartArtworkImage(
                                artworkUrl = banner,
                                contentDescription = artistPage.name,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                                thumbnailQuality = "High"
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(colorScheme.primaryContainer, colorScheme.tertiaryContainer)
                                        )
                                    )
                            )
                        }

                        // Living animated M3E shapes backdrop over banner scrim edge
                        LivingShapeBackdrop(
                            modifier = Modifier.fillMaxSize(),
                            seedKey = artistPage.name,
                            colors = listOf(
                                colorScheme.primary.copy(alpha = 0.14f),
                                colorScheme.tertiaryContainer.copy(alpha = 0.18f),
                                colorScheme.secondaryContainer.copy(alpha = 0.14f)
                            ),
                            shapeCount = 3
                        )

                        // Gradient Scrim
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            colorScheme.scrim.copy(alpha = 0.42f),
                                            Color.Transparent,
                                            bgColor.copy(alpha = 0.88f),
                                            bgColor
                                        ),
                                        startY = 0f,
                                        endY = Float.POSITIVE_INFINITY
                                    )
                                )
                        )

                        // Top Back Button
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier
                                .statusBarsPadding()
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(colorScheme.scrim.copy(alpha = 0.45f))
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White
                            )
                        }

                        // Hero Info (Name, Audience, SplitButtonLayout Actions)
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = artistPage.name,
                                color = textColor,
                                fontFamily = ActiveAppFontFamily,
                                fontSize = 34.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.6).sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            if (artistPage.subscribers.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(ExpressivePillShape)
                                        .background(colorScheme.surfaceContainerHigh.copy(alpha = 0.92f))
                                        .padding(horizontal = 12.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = artistPage.subscribers,
                                        color = textSubColor,
                                        style = tabularTextStyle(MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                    )
                                }
                            }

                            if (artistPage.description.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = artistPage.description,
                                    color = textColor.copy(alpha = 0.82f),
                                    fontFamily = ActiveAppFontFamily,
                                    fontSize = 13.sp,
                                    maxLines = if (isBioExpanded) Int.MAX_VALUE else 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.clickable { isBioExpanded = !isBioExpanded }
                                )
                                Text(
                                    text = if (isBioExpanded) "Show less" else "Read more",
                                    color = accent,
                                    fontFamily = ActiveAppFontFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier
                                        .padding(top = 4.dp)
                                        .clip(ExpressivePillShape)
                                        .clickable { isBioExpanded = !isBioExpanded }
                                        .padding(vertical = 2.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Action Controls: M3E SplitButtonLayout (Play All + Quick Shuffle/Radio Menu)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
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
                                                    if (artistPage.topSongs.isNotEmpty()) {
                                                        viewModel.playArtistTopSongs(artistPage.topSongs, startIndex = 0)
                                                    } else {
                                                        viewModel.playArtistRadio(artistPage)
                                                    }
                                                    onNavigateToPlayer()
                                                },
                                                modifier = Modifier.heightIn(min = 48.dp),
                                                shapes = leadingShapes,
                                                colors = primaryColors
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.PlayArrow,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(SplitButtonDefaults.LeadingIconSize)
                                                )
                                                Spacer(modifier = Modifier.size(ButtonDefaults.IconSpacing))
                                                Text(
                                                    "Play All",
                                                    fontFamily = ActiveAppFontFamily,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.ExtraBold
                                                )
                                            }
                                        },
                                        trailingButton = {
                                            SplitButtonDefaults.TrailingButton(
                                                checked = showSplitMenu,
                                                onCheckedChange = { showSplitMenu = it },
                                                modifier = Modifier.heightIn(min = 48.dp),
                                                shapes = trailingShapes,
                                                colors = primaryColors
                                            ) {
                                                val rotation by animateFloatAsState(
                                                    targetValue = if (showSplitMenu) 180f else 0f,
                                                    animationSpec = ExpressiveMotion.spatialSpring(),
                                                    label = "artistSplitChevron"
                                                )
                                                Icon(
                                                    imageVector = Icons.Default.KeyboardArrowDown,
                                                    contentDescription = "Quick actions",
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
                                        shape = RoundedCornerShape(22.dp),
                                        containerColor = menuBg
                                    ) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    "Shuffle Artist",
                                                    color = textColor,
                                                    fontFamily = ActiveAppFontFamily,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(Icons.Default.Shuffle, contentDescription = null, tint = accent)
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp),
                                            onClick = {
                                                showSplitMenu = false
                                                viewModel.playArtistRadio(artistPage)
                                                onNavigateToPlayer()
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    "Start Radio Mix",
                                                    color = textColor,
                                                    fontFamily = ActiveAppFontFamily,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(Icons.Default.Radio, contentDescription = null, tint = accent)
                                            },
                                            modifier = Modifier.heightIn(min = 48.dp),
                                            onClick = {
                                                showSplitMenu = false
                                                viewModel.playArtistRadio(artistPage)
                                                onNavigateToPlayer()
                                            }
                                        )
                                    }
                                }

                                FilledTonalButton(
                                    onClick = {
                                        viewModel.playArtistRadio(artistPage)
                                        onNavigateToPlayer()
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = colorScheme.secondaryContainer,
                                        contentColor = colorScheme.onSecondaryContainer
                                    ),
                                    shape = ExpressivePillShape,
                                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Radio,
                                        contentDescription = "Radio",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        "Radio Mix",
                                        fontFamily = ActiveAppFontFamily,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Top Songs Section
                if (artistPage.topSongs.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(20.dp))
                        SectionHeader(
                            title = "Top songs",
                            textColor = textColor,
                            actionText = if (artistPage.topSongs.size > 5) "Play all" else null,
                            onAction = {
                                viewModel.playArtistTopSongs(artistPage.topSongs, startIndex = 0)
                                onNavigateToPlayer()
                            }
                        )
                    }

                    itemsIndexed(artistPage.topSongs) { index, track ->
                        ArtistTrackRow(
                            index = index,
                            totalCount = artistPage.topSongs.size,
                            track = track,
                            textColor = textColor,
                            textSubColor = textSubColor,
                            rowBg = cardBg,
                            artBg = colorScheme.surfaceContainerHigh,
                            onClick = {
                                viewModel.playArtistTopSongs(artistPage.topSongs, startIndex = index)
                                onNavigateToPlayer()
                            }
                        )
                    }
                }

                // 3. Albums Shelf
                if (artistPage.albums.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(24.dp))
                        SectionHeader(title = "Albums", textColor = textColor)
                        PlaylistShelfRow(
                            playlists = artistPage.albums,
                            textColor = textColor,
                            textSubColor = textSubColor,
                            cardBg = cardBg,
                            onPlaylistClick = { pl ->
                                onPlaylistClick(
                                    SelectedOnlinePlaylist(
                                        id = pl.id,
                                        title = pl.title,
                                        subtitle = pl.subtitle.ifBlank { artistPage.name },
                                        artworkUrl = pl.artworkUrl
                                    )
                                )
                            }
                        )
                    }
                }

                // 4. Singles & EPs Shelf
                if (artistPage.singlesAndEPs.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(24.dp))
                        SectionHeader(title = "Singles & EPs", textColor = textColor)
                        PlaylistShelfRow(
                            playlists = artistPage.singlesAndEPs,
                            textColor = textColor,
                            textSubColor = textSubColor,
                            cardBg = cardBg,
                            onPlaylistClick = { pl ->
                                onPlaylistClick(
                                    SelectedOnlinePlaylist(
                                        id = pl.id,
                                        title = pl.title,
                                        subtitle = pl.subtitle.ifBlank { artistPage.name },
                                        artworkUrl = pl.artworkUrl
                                    )
                                )
                            }
                        )
                    }
                }

                // 5. Videos Shelf
                if (artistPage.videos.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(24.dp))
                        SectionHeader(title = "Videos", textColor = textColor)
                        VideoShelfRow(
                            videos = artistPage.videos,
                            textColor = textColor,
                            textSubColor = textSubColor,
                            cardBg = cardBg,
                            onVideoClick = { vid ->
                                viewModel.playTrack(vid.toTrackEntity())
                                onNavigateToPlayer()
                            }
                        )
                    }
                }

                // 6. Live Performances Shelf
                if (artistPage.livePerformances.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(24.dp))
                        SectionHeader(title = "Live Performances", textColor = textColor)
                        VideoShelfRow(
                            videos = artistPage.livePerformances,
                            textColor = textColor,
                            textSubColor = textSubColor,
                            cardBg = cardBg,
                            onVideoClick = { vid ->
                                viewModel.playTrack(vid.toTrackEntity())
                                onNavigateToPlayer()
                            }
                        )
                    }
                }

                // 7. Featured On & Playlists
                val allPlaylists = (artistPage.featuredOn + artistPage.playlistsByArtist).distinctBy { it.id }
                if (allPlaylists.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(24.dp))
                        SectionHeader(title = "Featured On & Playlists", textColor = textColor)
                        PlaylistShelfRow(
                            playlists = allPlaylists,
                            textColor = textColor,
                            textSubColor = textSubColor,
                            cardBg = cardBg,
                            onPlaylistClick = { pl ->
                                onPlaylistClick(
                                    SelectedOnlinePlaylist(
                                        id = pl.id,
                                        title = pl.title,
                                        subtitle = pl.subtitle.ifBlank { artistPage.name },
                                        artworkUrl = pl.artworkUrl
                                    )
                                )
                            }
                        )
                    }
                }

                // 8. Fans Might Also Like (Similar Artists)
                if (artistPage.similarArtists.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(24.dp))
                        SectionHeader(title = "Fans might also like", textColor = textColor)
                        SimilarArtistsShelfRow(
                            artists = artistPage.similarArtists,
                            textColor = textColor,
                            textSubColor = textSubColor,
                            onArtistClick = onArtistClick
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    textColor: Color,
    actionText: String? = null,
    onAction: (() -> Unit)? = null
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = textColor,
            fontFamily = ActiveAppFontFamily,
            fontSize = 21.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.4).sp
        )
        if (actionText != null && onAction != null) {
            Box(
                modifier = Modifier
                    .defaultMinSize(minHeight = 40.dp)
                    .clip(ExpressivePillShape)
                    .background(colorScheme.primaryContainer)
                    .clickable { onAction() }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = actionText,
                    color = colorScheme.onPrimaryContainer,
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun ArtistTrackRow(
    index: Int,
    totalCount: Int,
    track: InnerTubeTrack,
    textColor: Color,
    textSubColor: Color,
    rowBg: Color,
    artBg: Color,
    onClick: () -> Unit
) {
    val shape = expressiveSegmentedShape(index = index, count = totalCount)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = if (index < totalCount - 1) 2.5.dp else 0.dp)
            .clip(shape)
            .background(rowBg)
            .clickable { onClick() }
            .heightIn(min = 64.dp)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = (index + 1).toString(),
            color = textSubColor,
            style = tabularTextStyle(MaterialTheme.typography.labelLarge),
            textAlign = TextAlign.Center,
            modifier = Modifier.width(26.dp)
        )

        Spacer(modifier = Modifier.width(8.dp))

        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(ExpressiveSquircleShape)
                .background(artBg)
        ) {
            if (!track.artworkUrl.isNullOrBlank()) {
                SmartArtworkImage(
                    artworkUrl = track.artworkUrl,
                    contentDescription = track.title,
                    modifier = Modifier.fillMaxSize(),
                    thumbnailQuality = "Low (Fast)"
                )
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                color = textColor,
                fontFamily = ActiveAppFontFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val subText = listOfNotNull(
                track.artist.takeIf { it.isNotBlank() },
                track.album?.takeIf { it.isNotBlank() }
            ).joinToString(" • ")
            if (subText.isNotBlank()) {
                Text(
                    text = subText,
                    color = textSubColor,
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (track.durationSec > 0) {
            val mins = track.durationSec / 60
            val secs = track.durationSec % 60
            val durString = "$mins:${secs.toString().padStart(2, '0')}"
            Text(
                text = durString,
                color = textSubColor,
                style = tabularTextStyle(MaterialTheme.typography.labelMedium),
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}

@Composable
private fun PlaylistShelfRow(
    playlists: List<InnerTubePlaylist>,
    textColor: Color,
    textSubColor: Color,
    cardBg: Color,
    onPlaylistClick: (InnerTubePlaylist) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.padding(vertical = 8.dp)
    ) {
        items(playlists) { pl ->
            Column(
                modifier = Modifier
                    .width(148.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { onPlaylistClick(pl) }
                    .padding(bottom = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(148.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(cardBg)
                ) {
                    if (!pl.artworkUrl.isNullOrBlank()) {
                        SmartArtworkImage(
                            artworkUrl = pl.artworkUrl,
                            contentDescription = pl.title,
                            modifier = Modifier.fillMaxSize(),
                            thumbnailQuality = "Medium"
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            ExpressiveIconBadge(
                                imageVector = Icons.Default.Album,
                                contentDescription = null,
                                containerColor = colorScheme.primaryContainer,
                                contentColor = colorScheme.onPrimaryContainer,
                                shape = ExpressiveClover4Shape,
                                size = 56.dp,
                                iconSize = 26.dp
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = pl.title,
                    color = textColor,
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.2).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
                if (pl.subtitle.isNotBlank()) {
                    Text(
                        text = pl.subtitle,
                        color = textSubColor,
                        style = tabularTextStyle(MaterialTheme.typography.labelSmall),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoShelfRow(
    videos: List<InnerTubeTrack>,
    textColor: Color,
    textSubColor: Color,
    cardBg: Color,
    onVideoClick: (InnerTubeTrack) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.padding(vertical = 8.dp)
    ) {
        items(videos) { vid ->
            Column(
                modifier = Modifier
                    .width(210.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { onVideoClick(vid) }
                    .padding(bottom = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(210.dp)
                        .height(118.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(cardBg),
                    contentAlignment = Alignment.Center
                ) {
                    if (!vid.artworkUrl.isNullOrBlank()) {
                        SmartArtworkImage(
                            artworkUrl = vid.artworkUrl,
                            contentDescription = vid.title,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                            thumbnailQuality = "Medium"
                        )
                    }
                    ExpressiveIconBadge(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Play",
                        containerColor = colorScheme.scrim.copy(alpha = 0.68f),
                        contentColor = Color.White,
                        shape = ExpressiveCookie9Shape,
                        size = 42.dp,
                        iconSize = 22.dp
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = vid.title,
                    color = textColor,
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun SimilarArtistsShelfRow(
    artists: List<InnerTubeArtist>,
    textColor: Color,
    textSubColor: Color,
    onArtistClick: (InnerTubeArtist) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.padding(vertical = 8.dp)
    ) {
        items(artists) { artist ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(114.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { onArtistClick(artist) }
                    .padding(vertical = 4.dp, horizontal = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(102.dp)
                        .clip(CircleShape)
                        .background(colorScheme.surfaceContainerHigh),
                    contentAlignment = Alignment.Center
                ) {
                    if (!artist.thumbnailUrl.isNullOrBlank()) {
                        SmartArtworkImage(
                            artworkUrl = artist.thumbnailUrl,
                            contentDescription = artist.name,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                            thumbnailQuality = "Medium"
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = textSubColor,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = artist.name,
                    color = textColor,
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.2).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                if (artist.subscribers.isNotBlank()) {
                    Text(
                        text = artist.subscribers,
                        color = textSubColor,
                        style = tabularTextStyle(MaterialTheme.typography.labelSmall),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
