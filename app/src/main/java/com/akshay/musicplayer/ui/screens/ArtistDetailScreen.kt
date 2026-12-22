package com.akshay.musicplayer.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akshay.musicplayer.data.remote.innertube.InnerTubeArtist
import com.akshay.musicplayer.data.remote.innertube.InnerTubeArtistPage
import com.akshay.musicplayer.data.remote.innertube.InnerTubePlaylist
import com.akshay.musicplayer.data.remote.innertube.InnerTubeTrack
import com.akshay.musicplayer.domain.models.TrackEntity
import com.akshay.musicplayer.ui.components.ExpressiveIconBadge
import com.akshay.musicplayer.ui.components.SmartArtworkImage
import com.akshay.musicplayer.ui.theme.ExpressiveClover4Shape
import com.akshay.musicplayer.ui.theme.ExpressiveCookie9Shape
import com.akshay.musicplayer.ui.theme.ExpressivePillShape
import com.akshay.musicplayer.ui.theme.ExpressiveSoftBurstShape
import com.akshay.musicplayer.ui.theme.ExpressiveSquircleShape
import com.akshay.musicplayer.ui.theme.LocalIsPureBlack
import com.akshay.musicplayer.ui.viewmodel.PlayerViewModel

private val AccentOrange: Color
    @Composable
    get() = com.akshay.musicplayer.ui.theme.LocalAccentColor.current

private val DarkBg: Color
    @Composable
    get() = if (com.akshay.musicplayer.ui.theme.LocalIsPureBlack.current) Color(0xFF000000) else Color(0xFF0F0F13)

private val SurfaceDark: Color
    @Composable
    get() = if (com.akshay.musicplayer.ui.theme.LocalIsPureBlack.current) Color(0xFF0D0D0D) else Color(0xFF1E1E2E)

private val TextMuted = Color(0xFF8E8E93)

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

    val isPureBlack = LocalIsPureBlack.current
    val accent = AccentOrange
    val onAccent = if (accent.luminance() > 0.55f) Color(0xFF141418) else Color.White
    val textColor = if (isDarkMode) Color.White else Color(0xFF1D1D1F)
    val textSubColor = if (isDarkMode) TextMuted else Color(0xFF6E6E73)
    val cardBg = when {
        isPureBlack -> Color(0xFF141418)
        isDarkMode -> Color(0xFF212129)
        else -> Color(0xFFEEEEF4)
    }
    var isBioExpanded by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isDarkMode) DarkBg else Color(0xFFF6F6F9))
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
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(ExpressiveSoftBurstShape)
                                .background(accent.copy(alpha = 0.14f))
                        )
                        CircularProgressIndicator(color = accent, strokeWidth = 3.5.dp, modifier = Modifier.size(40.dp))
                    }
                    Text(
                        "Loading artist details...",
                        color = textSubColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        } else if (artistPage != null) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 120.dp)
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
                                            listOf(accent.copy(alpha = 0.7f), Color(0xFF4A00E0))
                                        )
                                    )
                            ) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 40.dp, y = (-30).dp)
                                        .size(180.dp)
                                        .clip(ExpressiveSoftBurstShape)
                                        .background(Color.White.copy(alpha = 0.10f))
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .offset(x = (-40).dp, y = (-20).dp)
                                        .size(130.dp)
                                        .clip(ExpressiveCookie9Shape)
                                        .background(Color.White.copy(alpha = 0.08f))
                                )
                            }
                        }

                        // Gradient Scrim
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Black.copy(alpha = 0.42f),
                                            Color.Transparent,
                                            if (isDarkMode) DarkBg.copy(alpha = 0.88f) else Color(0xFFF6F6F9).copy(alpha = 0.88f),
                                            if (isDarkMode) DarkBg else Color(0xFFF6F6F9)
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
                                .background(Color.Black.copy(alpha = 0.45f))
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = Color.White
                            )
                        }

                        // Hero Info (Name, Audience, Action Buttons)
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = artistPage.name,
                                color = textColor,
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
                                        .background(cardBg.copy(alpha = 0.9f))
                                        .padding(horizontal = 12.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = artistPage.subscribers,
                                        color = textSubColor,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        style = TextStyle(fontFeatureSettings = "tnum")
                                    )
                                }
                            }

                            if (artistPage.description.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = artistPage.description,
                                    color = if (isDarkMode) Color.White.copy(alpha = 0.82f) else Color(0xFF3C3C43),
                                    fontSize = 13.sp,
                                    maxLines = if (isBioExpanded) Int.MAX_VALUE else 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.clickable { isBioExpanded = !isBioExpanded }
                                )
                                Text(
                                    text = if (isBioExpanded) "Show less" else "Read more",
                                    color = accent,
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

                            // Action Buttons (Shuffle & Radio)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = {
                                        viewModel.playArtistRadio(artistPage)
                                        onNavigateToPlayer()
                                    },
                                    modifier = Modifier.height(50.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accent,
                                        contentColor = onAccent
                                    ),
                                    shape = ExpressivePillShape,
                                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Shuffle,
                                        contentDescription = "Shuffle",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        "Shuffle",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }

                                Button(
                                    onClick = {
                                        viewModel.playArtistRadio(artistPage)
                                        onNavigateToPlayer()
                                    },
                                    modifier = Modifier.height(50.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = cardBg,
                                        contentColor = textColor
                                    ),
                                    shape = ExpressivePillShape,
                                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Radio,
                                        contentDescription = "Radio",
                                        modifier = Modifier.size(18.dp),
                                        tint = accent
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        "Radio Mix",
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
                            index = index + 1,
                            track = track,
                            textColor = textColor,
                            textSubColor = textSubColor,
                            artBg = cardBg,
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
            fontSize = 21.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.4).sp
        )
        if (actionText != null && onAction != null) {
            Box(
                modifier = Modifier
                    .defaultMinSize(minHeight = 40.dp)
                    .clip(ExpressivePillShape)
                    .background(AccentOrange.copy(alpha = 0.14f))
                    .clickable { onAction() }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = actionText,
                    color = AccentOrange,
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
    track: InnerTubeTrack,
    textColor: Color,
    textSubColor: Color,
    artBg: Color = Color.White.copy(alpha = 0.08f),
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = index.toString(),
            color = textSubColor,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            style = TextStyle(fontFeatureSettings = "tnum"),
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
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                style = TextStyle(fontFeatureSettings = "tnum"),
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
                                containerColor = AccentOrange.copy(alpha = 0.18f),
                                contentColor = AccentOrange,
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
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        style = TextStyle(fontFeatureSettings = "tnum"),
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
                        containerColor = Color.Black.copy(alpha = 0.68f),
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
                        .background(Color.White.copy(alpha = 0.08f)),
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
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        style = TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
