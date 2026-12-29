package com.akshay.musicplayer.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.HorizontalUncontainedCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.akshay.musicplayer.ui.theme.ActiveAppFontFamily
import com.akshay.musicplayer.ui.theme.ExpressiveClover4Shape
import com.akshay.musicplayer.ui.theme.ExpressiveCookie12Shape
import com.akshay.musicplayer.ui.theme.ExpressiveCookie9Shape
import com.akshay.musicplayer.ui.theme.ExpressiveFlowerShape
import com.akshay.musicplayer.ui.theme.ExpressiveMotion
import com.akshay.musicplayer.ui.theme.ExpressivePillShape
import com.akshay.musicplayer.ui.theme.ExpressivePuffyShape
import com.akshay.musicplayer.ui.theme.ExpressiveSoftBurstShape
import com.akshay.musicplayer.ui.theme.ExpressiveSquircleShape
import com.akshay.musicplayer.ui.theme.tabularTextStyle
import com.akshay.musicplayer.ui.viewmodel.PlayerViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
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

    var isBioExpanded by remember(artistPage?.id) { mutableStateOf(false) }
    var showSplitMenu by remember(artistPage?.id) { mutableStateOf(false) }

    val bottomClearance = LocalBottomOverlayPadding.current +
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 16.dp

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
                LivingShapeBackdrop(
                    modifier = Modifier.fillMaxSize(),
                    seedKey = "artist_loading",
                    colors = listOf(
                        colorScheme.primary.copy(alpha = 0.08f),
                        colorScheme.tertiaryContainer.copy(alpha = 0.12f),
                        colorScheme.secondaryContainer.copy(alpha = 0.08f)
                    ),
                    shapeCount = 3
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    ExpressiveContainedLoadingIndicator(size = 68.dp)
                    Text(
                        text = "Loading artist...",
                        color = textSubColor,
                        fontFamily = ActiveAppFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        } else if (artistPage != null) {
            key(artistPage.id) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = bottomClearance)
                ) {
                    // 1. M3 Expressive Hero Header & Action Bar
                    item(key = "hero_header") {
                        ArtistHeroHeader(
                            artistPage = artistPage,
                            isBioExpanded = isBioExpanded,
                            onToggleBio = { isBioExpanded = !isBioExpanded },
                            showSplitMenu = showSplitMenu,
                            onShowSplitMenuChange = { showSplitMenu = it },
                            bgColor = bgColor,
                            accent = accent,
                            onAccent = onAccent,
                            textColor = textColor,
                            textSubColor = textSubColor,
                            menuBg = menuBg,
                            onBackClick = onBackClick,
                            onPlayAll = {
                                if (artistPage.topSongs.isNotEmpty()) {
                                    viewModel.playArtistTopSongs(artistPage.topSongs, startIndex = 0)
                                } else {
                                    viewModel.playArtistRadio(artistPage)
                                }
                                onNavigateToPlayer()
                            },
                            onShuffle = {
                                if (artistPage.topSongs.isNotEmpty()) {
                                    viewModel.playArtistTopSongs(artistPage.topSongs, shuffle = true)
                                } else {
                                    viewModel.playArtistRadio(artistPage)
                                }
                                onNavigateToPlayer()
                            },
                            onRadio = {
                                viewModel.playArtistRadio(artistPage)
                                onNavigateToPlayer()
                            }
                        )
                    }

                    // 2. Top Songs (Expressive Segmented List)
                    if (artistPage.topSongs.isNotEmpty()) {
                        item(key = "top_songs_header") {
                            Spacer(modifier = Modifier.height(18.dp))
                            SectionHeader(
                                title = "Top songs",
                                subtitle = "${artistPage.topSongs.size} tracks",
                                icon = Icons.Default.GraphicEq,
                                textColor = textColor,
                                textSubColor = textSubColor,
                                actionText = if (artistPage.topSongs.size > 5) "Play all" else null,
                                onAction = {
                                    viewModel.playArtistTopSongs(artistPage.topSongs, startIndex = 0)
                                    onNavigateToPlayer()
                                }
                            )
                        }

                        itemsIndexed(
                            items = artistPage.topSongs,
                            key = { index, track -> "top_${index}_${track.videoId}" }
                        ) { index, track ->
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

                    // 3. Albums — M3E HorizontalMultiBrowseCarousel
                    if (artistPage.albums.isNotEmpty()) {
                        item(key = "albums_carousel") {
                            Spacer(modifier = Modifier.height(26.dp))
                            SectionHeader(
                                title = "Albums",
                                subtitle = "Studio & full-length releases",
                                icon = Icons.Default.Album,
                                textColor = textColor,
                                textSubColor = textSubColor
                            )
                            val albumsCarouselState = rememberCarouselState { artistPage.albums.size }
                            HorizontalMultiBrowseCarousel(
                                state = albumsCarouselState,
                                preferredItemWidth = 196.dp,
                                itemSpacing = 12.dp,
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp)
                                    .padding(vertical = 4.dp)
                            ) { index ->
                                val album = artistPage.albums[index]
                                ExpressiveFeaturedReleaseCard(
                                    playlist = album,
                                    badgeIcon = Icons.Default.Album,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .maskClip(RoundedCornerShape(26.dp)),
                                    onClick = {
                                        onPlaylistClick(
                                            SelectedOnlinePlaylist(
                                                id = album.id,
                                                title = album.title,
                                                subtitle = album.subtitle.ifBlank { artistPage.name },
                                                artworkUrl = album.artworkUrl
                                            )
                                        )
                                    }
                                )
                            }
                        }
                    }

                    // 4. Singles & EPs — M3E HorizontalUncontainedCarousel
                    if (artistPage.singlesAndEPs.isNotEmpty()) {
                        item(key = "singles_carousel") {
                            Spacer(modifier = Modifier.height(26.dp))
                            SectionHeader(
                                title = "Singles & EPs",
                                subtitle = "Recent drops & short-form releases",
                                icon = Icons.Default.MusicNote,
                                textColor = textColor,
                                textSubColor = textSubColor
                            )
                            val singlesCarouselState = rememberCarouselState { artistPage.singlesAndEPs.size }
                            HorizontalUncontainedCarousel(
                                state = singlesCarouselState,
                                itemWidth = 166.dp,
                                itemSpacing = 12.dp,
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(226.dp)
                                    .padding(vertical = 4.dp)
                            ) { index ->
                                val single = artistPage.singlesAndEPs[index]
                                ExpressiveDiscographyCard(
                                    playlist = single,
                                    fallbackIcon = Icons.Default.MusicNote,
                                    textColor = textColor,
                                    textSubColor = textSubColor,
                                    cardBg = cardBg,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .maskClip(RoundedCornerShape(24.dp)),
                                    onClick = {
                                        onPlaylistClick(
                                            SelectedOnlinePlaylist(
                                                id = single.id,
                                                title = single.title,
                                                subtitle = single.subtitle.ifBlank { artistPage.name },
                                                artworkUrl = single.artworkUrl
                                            )
                                        )
                                    }
                                )
                            }
                        }
                    }

                    // 5. Videos — M3E HorizontalUncontainedCarousel
                    if (artistPage.videos.isNotEmpty()) {
                        item(key = "videos_carousel") {
                            Spacer(modifier = Modifier.height(26.dp))
                            SectionHeader(
                                title = "Videos",
                                subtitle = "Official music videos",
                                icon = Icons.Default.PlayCircle,
                                textColor = textColor,
                                textSubColor = textSubColor
                            )
                            val videosCarouselState = rememberCarouselState { artistPage.videos.size }
                            HorizontalUncontainedCarousel(
                                state = videosCarouselState,
                                itemWidth = 248.dp,
                                itemSpacing = 12.dp,
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(172.dp)
                                    .padding(vertical = 4.dp)
                            ) { index ->
                                val vid = artistPage.videos[index]
                                ExpressiveVideoCarouselCard(
                                    video = vid,
                                    isLive = false,
                                    cardBg = cardBg,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .maskClip(RoundedCornerShape(24.dp)),
                                    onClick = {
                                        viewModel.playTrack(vid.toTrackEntity())
                                        onNavigateToPlayer()
                                    }
                                )
                            }
                        }
                    }

                    // 6. Live Performances — M3E HorizontalUncontainedCarousel
                    if (artistPage.livePerformances.isNotEmpty()) {
                        item(key = "live_carousel") {
                            Spacer(modifier = Modifier.height(26.dp))
                            SectionHeader(
                                title = "Live Performances",
                                subtitle = "Stage sessions & concerts",
                                icon = Icons.Default.LiveTv,
                                textColor = textColor,
                                textSubColor = textSubColor
                            )
                            val liveCarouselState = rememberCarouselState { artistPage.livePerformances.size }
                            HorizontalUncontainedCarousel(
                                state = liveCarouselState,
                                itemWidth = 248.dp,
                                itemSpacing = 12.dp,
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(172.dp)
                                    .padding(vertical = 4.dp)
                            ) { index ->
                                val live = artistPage.livePerformances[index]
                                ExpressiveVideoCarouselCard(
                                    video = live,
                                    isLive = true,
                                    cardBg = cardBg,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .maskClip(RoundedCornerShape(24.dp)),
                                    onClick = {
                                        viewModel.playTrack(live.toTrackEntity())
                                        onNavigateToPlayer()
                                    }
                                )
                            }
                        }
                    }

                    // 7. Featured On & Playlists — M3E HorizontalUncontainedCarousel
                    val allPlaylists = (artistPage.featuredOn + artistPage.playlistsByArtist).distinctBy { it.id }
                    if (allPlaylists.isNotEmpty()) {
                        item(key = "playlists_carousel") {
                            Spacer(modifier = Modifier.height(26.dp))
                            SectionHeader(
                                title = "Featured On & Playlists",
                                subtitle = "Curated appearances & artist mixes",
                                icon = Icons.Default.QueueMusic,
                                textColor = textColor,
                                textSubColor = textSubColor
                            )
                            val playlistsCarouselState = rememberCarouselState { allPlaylists.size }
                            HorizontalUncontainedCarousel(
                                state = playlistsCarouselState,
                                itemWidth = 172.dp,
                                itemSpacing = 12.dp,
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(232.dp)
                                    .padding(vertical = 4.dp)
                            ) { index ->
                                val pl = allPlaylists[index]
                                ExpressiveDiscographyCard(
                                    playlist = pl,
                                    fallbackIcon = Icons.Default.QueueMusic,
                                    textColor = textColor,
                                    textSubColor = textSubColor,
                                    cardBg = colorScheme.surfaceContainerHigh,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .maskClip(RoundedCornerShape(24.dp)),
                                    onClick = {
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
                    }

                    // 8. Fans Might Also Like — M3E Similar Artists Carousel with Expressive Shapes
                    if (artistPage.similarArtists.isNotEmpty()) {
                        item(key = "similar_artists_carousel") {
                            Spacer(modifier = Modifier.height(26.dp))
                            SectionHeader(
                                title = "Fans might also like",
                                subtitle = "Related artists in this sound",
                                icon = Icons.Default.AutoAwesome,
                                textColor = textColor,
                                textSubColor = textSubColor
                            )
                            val similarCarouselState = rememberCarouselState { artistPage.similarArtists.size }
                            HorizontalUncontainedCarousel(
                                state = similarCarouselState,
                                itemWidth = 136.dp,
                                itemSpacing = 12.dp,
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(190.dp)
                                    .padding(vertical = 4.dp)
                            ) { index ->
                                val similar = artistPage.similarArtists[index]
                                ExpressiveSimilarArtistCard(
                                    artist = similar,
                                    shape = similarArtistShapeForIndex(index),
                                    textColor = textColor,
                                    textSubColor = textSubColor,
                                    cardBg = cardBg,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .maskClip(RoundedCornerShape(26.dp)),
                                    onClick = { onArtistClick(similar) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ArtistHeroHeader(
    artistPage: InnerTubeArtistPage,
    isBioExpanded: Boolean,
    onToggleBio: () -> Unit,
    showSplitMenu: Boolean,
    onShowSplitMenuChange: (Boolean) -> Unit,
    bgColor: Color,
    accent: Color,
    onAccent: Color,
    textColor: Color,
    textSubColor: Color,
    menuBg: Color,
    onBackClick: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
    onRadio: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 380.dp)
    ) {
        val banner = artistPage.bannerUrl ?: artistPage.thumbnailUrl
        if (!banner.isNullOrBlank()) {
            SmartArtworkImage(
                artworkUrl = banner,
                contentDescription = artistPage.name,
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop,
                thumbnailQuality = "High"
            )
        } else {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(colorScheme.primaryContainer, colorScheme.tertiaryContainer)
                        )
                    )
            )
        }

        // Living animated M3E shapes backdrop
        LivingShapeBackdrop(
            modifier = Modifier.matchParentSize(),
            seedKey = artistPage.name,
            colors = listOf(
                colorScheme.primary.copy(alpha = 0.16f),
                colorScheme.tertiaryContainer.copy(alpha = 0.20f),
                colorScheme.secondaryContainer.copy(alpha = 0.14f)
            ),
            shapeCount = 3
        )

        // Multi-stop vertical scrim into surface background
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            colorScheme.scrim.copy(alpha = 0.45f),
                            Color.Transparent,
                            bgColor.copy(alpha = 0.82f),
                            bgColor
                        )
                    )
                )
        )

        // Top Navigation Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalIconButton(
                onClick = onBackClick,
                modifier = Modifier.size(46.dp),
                shape = ExpressiveSquircleShape,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = colorScheme.surfaceContainerHigh.copy(alpha = 0.82f),
                    contentColor = colorScheme.onSurface
                )
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back"
                )
            }

            Surface(
                shape = ExpressivePillShape,
                color = colorScheme.surfaceContainerHigh.copy(alpha = 0.82f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExpressiveIconBadge(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        containerColor = colorScheme.primaryContainer,
                        contentColor = colorScheme.onPrimaryContainer,
                        shape = ExpressiveCookie9Shape,
                        size = 22.dp,
                        iconSize = 13.dp
                    )
                    Text(
                        text = "Artist",
                        color = colorScheme.onSurface,
                        fontFamily = ActiveAppFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Bottom Hero Content (Name, Subscribers Pill, Bio, M3E Action Bar)
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 112.dp, bottom = 8.dp)
        ) {
            Text(
                text = artistPage.name,
                color = textColor,
                fontFamily = ActiveAppFontFamily,
                fontSize = 36.sp,
                lineHeight = 40.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.8).sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (artistPage.subscribers.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = ExpressivePillShape,
                    color = colorScheme.surfaceContainerHigh.copy(alpha = 0.92f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.People,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = artistPage.subscribers,
                            color = textSubColor,
                            style = tabularTextStyle(
                                MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        )
                    }
                }
            }

            if (artistPage.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colorScheme.surfaceContainer.copy(alpha = 0.72f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onToggleBio)
                        .animateContentSize(animationSpec = ExpressiveMotion.spatialSpring())
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Text(
                            text = artistPage.description,
                            color = textColor.copy(alpha = 0.86f),
                            fontFamily = ActiveAppFontFamily,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            maxLines = if (isBioExpanded) Int.MAX_VALUE else 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isBioExpanded) "Show less" else "Read more",
                            color = accent,
                            fontFamily = ActiveAppFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // M3E Action Bar: SplitButtonLayout (Play All + Quick Menu) + Shuffle + Radio Mix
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
                                onClick = onPlayAll,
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
                                    text = "Play All",
                                    fontFamily = ActiveAppFontFamily,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        },
                        trailingButton = {
                            SplitButtonDefaults.TrailingButton(
                                checked = showSplitMenu,
                                onCheckedChange = onShowSplitMenuChange,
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
                        onDismissRequest = { onShowSplitMenuChange(false) },
                        shape = RoundedCornerShape(22.dp),
                        containerColor = menuBg
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Shuffle Artist",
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
                                onShowSplitMenuChange(false)
                                onShuffle()
                            }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Start Radio Mix",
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
                                onShowSplitMenuChange(false)
                                onRadio()
                            }
                        )
                    }
                }

                FilledTonalIconButton(
                    onClick = onShuffle,
                    modifier = Modifier.size(48.dp),
                    shape = ExpressiveSquircleShape,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = colorScheme.tertiaryContainer,
                        contentColor = colorScheme.onTertiaryContainer
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Shuffle,
                        contentDescription = "Shuffle",
                        modifier = Modifier.size(20.dp)
                    )
                }

                FilledTonalButton(
                    onClick = onRadio,
                    modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = colorScheme.secondaryContainer,
                        contentColor = colorScheme.onSecondaryContainer
                    ),
                    shape = ExpressivePillShape,
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Radio,
                        contentDescription = "Radio",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Radio",
                        fontFamily = ActiveAppFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    textColor: Color,
    textSubColor: Color,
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
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (icon != null) {
                ExpressiveIconBadge(
                    imageVector = icon,
                    contentDescription = null,
                    containerColor = colorScheme.secondaryContainer,
                    contentColor = colorScheme.onSecondaryContainer,
                    shape = ExpressiveSquircleShape,
                    size = 34.dp,
                    iconSize = 18.dp
                )
            }
            Column {
                Text(
                    text = title,
                    color = textColor,
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.4).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = textSubColor,
                        fontFamily = ActiveAppFontFamily,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        if (actionText != null && onAction != null) {
            Surface(
                shape = ExpressivePillShape,
                color = colorScheme.primaryContainer,
                modifier = Modifier
                    .defaultMinSize(minHeight = 38.dp)
                    .clip(ExpressivePillShape)
                    .clickable(onClick = onAction)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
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
    val colorScheme = MaterialTheme.colorScheme
    val shape = expressiveSegmentedShape(index = index, count = totalCount)
    val isTopThree = index < 3

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, bottom = if (index < totalCount - 1) 2.5.dp else 0.dp)
            .clip(shape)
            .background(rowBg)
            .clickable(onClick = onClick)
            .heightIn(min = 66.dp)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(if (isTopThree) ExpressiveCookie9Shape else ExpressiveSquircleShape)
                .background(if (isTopThree) colorScheme.primaryContainer else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = (index + 1).toString(),
                color = if (isTopThree) colorScheme.onPrimaryContainer else textSubColor,
                style = tabularTextStyle(
                    MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (isTopThree) FontWeight.ExtraBold else FontWeight.SemiBold
                    )
                ),
                textAlign = TextAlign.Center
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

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
            Surface(
                shape = ExpressivePillShape,
                color = colorScheme.surfaceContainerHigh,
                modifier = Modifier.padding(start = 8.dp)
            ) {
                Text(
                    text = durString,
                    color = textSubColor,
                    style = tabularTextStyle(MaterialTheme.typography.labelSmall),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun ExpressiveFeaturedReleaseCard(
    playlist: InnerTubePlaylist,
    badgeIcon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .background(colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick)
    ) {
        if (!playlist.artworkUrl.isNullOrBlank()) {
            SmartArtworkImage(
                artworkUrl = playlist.artworkUrl,
                contentDescription = playlist.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                thumbnailQuality = "Medium"
            )
        } else {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                ExpressiveIconBadge(
                    imageVector = badgeIcon,
                    contentDescription = null,
                    containerColor = colorScheme.primaryContainer,
                    contentColor = colorScheme.onPrimaryContainer,
                    shape = ExpressiveClover4Shape,
                    size = 64.dp,
                    iconSize = 30.dp
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.22f),
                            Color.Black.copy(alpha = 0.84f)
                        )
                    )
                )
        )

        ExpressiveIconBadge(
            imageVector = badgeIcon,
            contentDescription = null,
            containerColor = colorScheme.surfaceContainerHighest.copy(alpha = 0.86f),
            contentColor = colorScheme.onSurface,
            shape = ExpressiveCookie9Shape,
            size = 34.dp,
            iconSize = 18.dp,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp)
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Text(
                text = playlist.title,
                color = Color.White,
                fontFamily = ActiveAppFontFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.2).sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (playlist.subtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = playlist.subtitle,
                    color = Color.White.copy(alpha = 0.82f),
                    style = tabularTextStyle(MaterialTheme.typography.labelSmall),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ExpressiveDiscographyCard(
    playlist: InnerTubePlaylist,
    fallbackIcon: ImageVector,
    textColor: Color,
    textSubColor: Color,
    cardBg: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .background(cardBg)
            .clickable(onClick = onClick)
            .padding(10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(ExpressiveSquircleShape)
                .background(colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center
        ) {
            if (!playlist.artworkUrl.isNullOrBlank()) {
                SmartArtworkImage(
                    artworkUrl = playlist.artworkUrl,
                    contentDescription = playlist.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    thumbnailQuality = "Medium"
                )
            } else {
                ExpressiveIconBadge(
                    imageVector = fallbackIcon,
                    contentDescription = null,
                    containerColor = colorScheme.primaryContainer,
                    contentColor = colorScheme.onPrimaryContainer,
                    shape = ExpressiveClover4Shape,
                    size = 56.dp,
                    iconSize = 26.dp
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = playlist.title,
            color = textColor,
            fontFamily = ActiveAppFontFamily,
            fontSize = 14.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.2).sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
        if (playlist.subtitle.isNotBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = playlist.subtitle,
                color = textSubColor,
                style = tabularTextStyle(MaterialTheme.typography.labelSmall),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }
    }
}

@Composable
private fun ExpressiveVideoCarouselCard(
    video: InnerTubeTrack,
    isLive: Boolean,
    cardBg: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .background(cardBg)
            .clickable(onClick = onClick)
    ) {
        if (!video.artworkUrl.isNullOrBlank()) {
            SmartArtworkImage(
                artworkUrl = video.artworkUrl,
                contentDescription = video.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                thumbnailQuality = "Medium"
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.15f),
                            Color.Black.copy(alpha = 0.25f),
                            Color.Black.copy(alpha = 0.85f)
                        )
                    )
                )
        )

        if (isLive) {
            Surface(
                shape = ExpressivePillShape,
                color = colorScheme.tertiaryContainer.copy(alpha = 0.92f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
            ) {
                Text(
                    text = "LIVE",
                    color = colorScheme.onTertiaryContainer,
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        } else if (video.durationSec > 0) {
            val mins = video.durationSec / 60
            val secs = video.durationSec % 60
            Surface(
                shape = ExpressivePillShape,
                color = colorScheme.scrim.copy(alpha = 0.68f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
            ) {
                Text(
                    text = "$mins:${secs.toString().padStart(2, '0')}",
                    color = Color.White,
                    style = tabularTextStyle(MaterialTheme.typography.labelSmall),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        ExpressiveIconBadge(
            imageVector = Icons.Default.PlayArrow,
            contentDescription = "Play",
            containerColor = colorScheme.primaryContainer.copy(alpha = 0.94f),
            contentColor = colorScheme.onPrimaryContainer,
            shape = ExpressiveCookie9Shape,
            size = 44.dp,
            iconSize = 24.dp,
            modifier = Modifier.align(Alignment.Center)
        )

        Text(
            text = video.title,
            color = Color.White,
            fontFamily = ActiveAppFontFamily,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(12.dp)
        )
    }
}

@Composable
private fun ExpressiveSimilarArtistCard(
    artist: InnerTubeArtist,
    shape: Shape,
    textColor: Color,
    textSubColor: Color,
    cardBg: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .background(cardBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(102.dp)
                .clip(shape)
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
                    modifier = Modifier.size(38.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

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
            Spacer(modifier = Modifier.height(2.dp))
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

private fun similarArtistShapeForIndex(index: Int): Shape = when (index % 4) {
    0 -> ExpressiveCookie9Shape
    1 -> ExpressiveClover4Shape
    2 -> ExpressiveCookie12Shape
    else -> ExpressiveFlowerShape
}
