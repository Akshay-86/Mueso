@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
package com.akshay.musicplayer.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.akshay.musicplayer.domain.models.LrclibSearchResultItem
import com.akshay.musicplayer.domain.models.TrackEntity
import com.akshay.musicplayer.ui.state.PlaybackState
import com.akshay.musicplayer.ui.theme.ExpressiveClover4Shape
import com.akshay.musicplayer.ui.theme.ExpressiveCookie9Shape
import com.akshay.musicplayer.ui.theme.ExpressiveMotion
import com.akshay.musicplayer.ui.theme.ExpressivePillShape
import com.akshay.musicplayer.ui.theme.ExpressiveSoftBurstShape
import com.akshay.musicplayer.ui.theme.ExpressiveSquircleShape
import com.akshay.musicplayer.ui.theme.LocalAccentColor
import com.akshay.musicplayer.ui.theme.LocalIsPureBlack
import com.akshay.musicplayer.ui.theme.LocalLyricsFontSize
import com.akshay.musicplayer.ui.theme.expressivePressScale
import com.akshay.musicplayer.ui.viewmodel.LyricsFetchStatus
import com.akshay.musicplayer.ui.viewmodel.PlayerViewModel
import kotlinx.coroutines.launch
import java.util.Locale

private val SheetSurfaceShape = RoundedCornerShape(28.dp)
private val FullScreenCandidateShape = RoundedCornerShape(22.dp)

@Composable
fun ClassicFullScreenLyricsView(
    track: TrackEntity,
    playbackState: PlaybackState,
    viewModel: PlayerViewModel,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current

    val accent = LocalAccentColor.current
    val isPureBlack = LocalIsPureBlack.current
    val lyricsFont = LocalLyricsFontSize.current

    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val lyricsOffsetMs by viewModel.lyricsOffsetMs.collectAsState()
    val lyricsFetchStatusMap by viewModel.lyricsFetchStatus.collectAsState()
    val trackLyricsStatus = lyricsFetchStatusMap[track.id] ?: LyricsFetchStatus.IDLE
    val isShuffleEnabled by viewModel.isShuffleModeEnabled.collectAsState()
    val repeatMode by viewModel.repeatMode.collectAsState()

    val bgColor = when {
        isPureBlack -> Color.Black
        isDarkMode -> Color(0xFF0E0E13)
        else -> Color(0xFFF6F6FA)
    }
    val tonalSurface = when {
        isPureBlack -> Color(0xFF17171D)
        isDarkMode -> Color.White.copy(alpha = 0.08f)
        else -> Color.Black.copy(alpha = 0.06f)
    }
    val tonalSurfaceStrong = when {
        isPureBlack -> Color(0xFF22222A)
        isDarkMode -> Color.White.copy(alpha = 0.12f)
        else -> Color.Black.copy(alpha = 0.09f)
    }
    val textPrimary = if (isDarkMode) Color.White else Color(0xFF141418)
    val textSecondary = if (isDarkMode) Color.White.copy(alpha = 0.56f) else Color(0xFF5A5A64)
    val onAccent = if (accent.luminance() > 0.45f) Color(0xFF101014) else Color.White
    val activeTonalInk = if (!isDarkMode && accent.luminance() > 0.6f) Color(0xFF121218) else accent

    // Search and tools state
    var isSearchInputActive by remember { mutableStateOf(false) }
    var isOffsetAdjusterActive by remember { mutableStateOf(false) }
    val initialQuery = remember(track.title) {
        com.akshay.musicplayer.data.remote.OnlineMusicRepository.cleanTitleForLyrics(track.title)
    }
    var searchQuery by remember(track.title) { mutableStateOf(initialQuery) }
    var isSearchingCandidates by remember { mutableStateOf(false) }
    var candidateResults by remember { mutableStateOf<List<LrclibSearchResultItem>?>(null) }

    // Seekbar dragging state
    var isDraggingSlider by remember { mutableStateOf(false) }
    var dragSliderValue by remember { mutableFloatStateOf(0f) }

    val currentPosMs = if (isDraggingSlider) dragSliderValue.toLong() else playbackState.currentPositionMs
    val durationMs = playbackState.durationMs.coerceAtLeast(1L)
    val adjustedPositionMs = (currentPosMs + lyricsOffsetMs).coerceAtLeast(0L)

    val lyrics = track.lyrics

    val activeIndex = remember(adjustedPositionMs, lyrics) {
        if (lyrics != null && lyrics.lines.isNotEmpty()) {
            val idx = lyrics.lines.indexOfLast { it.timestampMs <= adjustedPositionMs }
            if (idx < 0) 0 else idx
        } else 0
    }

    val listState = rememberLazyListState()

    // Smoothly auto-scroll to keep the active line centered
    LaunchedEffect(activeIndex) {
        if (candidateResults == null && lyrics != null && lyrics.lines.isNotEmpty() && activeIndex in lyrics.lines.indices) {
            listState.animateScrollToItem((activeIndex - 2).coerceAtLeast(0))
        }
    }

    fun triggerSearch(q: String) {
        if (q.isBlank()) return
        isSearchingCandidates = true
        coroutineScope.launch {
            val results = viewModel.searchLrclibCandidates(q)
            candidateResults = results
            isSearchingCandidates = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .statusBarsPadding()
            .navigationBarsPadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp)
        ) {
            // ─── 1. Top Navigation Bar: Expressive Badges & Track Info ───
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: Collapse Arrow Badge
                ExpressiveIconBadge(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Collapse Lyrics",
                    containerColor = tonalSurface,
                    contentColor = textPrimary,
                    shape = ExpressiveSquircleShape,
                    size = 42.dp,
                    iconSize = 24.dp,
                    onClick = onClose
                )

                // Center: Track Title & Artist
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = track.title,
                        color = textPrimary,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.3).sp,
                        maxLines = 1,
                        modifier = Modifier.basicMarquee()
                    )
                    Text(
                        text = track.artist,
                        color = textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Right: Action Badges (Sync Adjuster & Online Search)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    ExpressiveIconBadge(
                        imageVector = Icons.Default.Sync,
                        contentDescription = "Adjust Lyrics Sync",
                        containerColor = when {
                            isOffsetAdjusterActive -> accent
                            lyricsOffsetMs != 0L -> accent.copy(alpha = 0.16f)
                            else -> tonalSurface
                        },
                        contentColor = when {
                            isOffsetAdjusterActive -> onAccent
                            lyricsOffsetMs != 0L -> activeTonalInk
                            else -> textPrimary.copy(alpha = 0.85f)
                        },
                        shape = ExpressiveClover4Shape,
                        size = 40.dp,
                        iconSize = 19.dp,
                        onClick = {
                            isOffsetAdjusterActive = !isOffsetAdjusterActive
                            if (isOffsetAdjusterActive) isSearchInputActive = false
                        }
                    )

                    ExpressiveIconBadge(
                        imageVector = if (isSearchInputActive) Icons.Default.Close else Icons.Default.Search,
                        contentDescription = "Search Lyrics Online",
                        containerColor = when {
                            isSearchInputActive -> accent
                            candidateResults != null -> accent.copy(alpha = 0.16f)
                            else -> tonalSurface
                        },
                        contentColor = when {
                            isSearchInputActive -> onAccent
                            candidateResults != null -> activeTonalInk
                            else -> textPrimary.copy(alpha = 0.85f)
                        },
                        shape = ExpressiveCookie9Shape,
                        size = 40.dp,
                        iconSize = 20.dp,
                        onClick = {
                            isSearchInputActive = !isSearchInputActive
                            if (isSearchInputActive) {
                                isOffsetAdjusterActive = false
                                if (candidateResults == null && searchQuery.isNotBlank()) {
                                    triggerSearch(searchQuery)
                                }
                            } else {
                                candidateResults = null
                            }
                        }
                    )
                }
            }

            // ─── 2. Expandable Borderless Search Sheet ───
            AnimatedVisibility(
                visible = isSearchInputActive,
                enter = expandVertically(ExpressiveMotion.spatialSpring()) + fadeIn(ExpressiveMotion.effectsSpring()),
                exit = shrinkVertically(ExpressiveMotion.effectsSpring()) + fadeOut(ExpressiveMotion.effectsSpring())
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .heightIn(min = 52.dp)
                        .clip(ExpressivePillShape)
                        .background(tonalSurface)
                        .padding(start = 16.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = activeTonalInk,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))

                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        textStyle = TextStyle(
                            color = textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        cursorBrush = SolidColor(accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = {
                            keyboardController?.hide()
                            triggerSearch(searchQuery)
                        }),
                        decorationBox = { inner ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search song title or artist...",
                                        color = textSecondary,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                inner()
                            }
                        }
                    )

                    if (searchQuery.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(ExpressivePillShape)
                                .clickable(role = Role.Button) {
                                    searchQuery = ""
                                    candidateResults = null
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear",
                                tint = textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Expressive Cookie9 Search Trigger Button
                    val searchTriggerInteraction = remember { MutableInteractionSource() }
                    val searchTriggerPressed by searchTriggerInteraction.collectIsPressedAsState()
                    Box(
                        modifier = Modifier
                            .expressivePressScale(pressed = searchTriggerPressed)
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clickable(
                                interactionSource = searchTriggerInteraction,
                                indication = null,
                                role = Role.Button
                            ) {
                                keyboardController?.hide()
                                triggerSearch(searchQuery)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(ExpressiveCookie9Shape)
                                .background(accent),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSearchingCandidates) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = onAccent,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Search",
                                    tint = onAccent,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            }

            // ─── 3. Expandable Borderless 28dp Sync Offset Adjuster Card ───
            AnimatedVisibility(
                visible = isOffsetAdjusterActive,
                enter = expandVertically(ExpressiveMotion.spatialSpring()) + fadeIn(ExpressiveMotion.effectsSpring()),
                exit = shrinkVertically(ExpressiveMotion.effectsSpring()) + fadeOut(ExpressiveMotion.effectsSpring())
            ) {
                val formattedOffset = if (lyricsOffsetMs >= 0) {
                    "+${String.format(Locale.US, "%.1fs", lyricsOffsetMs / 1000.0)}"
                } else {
                    String.format(Locale.US, "%.1fs", lyricsOffsetMs / 1000.0)
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .clip(SheetSurfaceShape)
                        .background(tonalSurface)
                        .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ExpressiveIconBadge(
                                imageVector = Icons.Default.Sync,
                                contentDescription = null,
                                containerColor = accent.copy(alpha = 0.16f),
                                contentColor = activeTonalInk,
                                shape = ExpressiveClover4Shape,
                                size = 34.dp,
                                iconSize = 17.dp
                            )
                            Text(
                                text = "Sync offset",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = textPrimary
                            )
                            Box(
                                modifier = Modifier
                                    .clip(ExpressivePillShape)
                                    .background(tonalSurfaceStrong)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = formattedOffset,
                                    style = TextStyle(
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (lyricsOffsetMs != 0L) activeTonalInk else textPrimary,
                                        fontFeatureSettings = "tnum"
                                    )
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(ExpressivePillShape)
                                .clickable(role = Role.Button) { isOffsetAdjusterActive = false },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close Sync Adjuster",
                                tint = textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SyncPillButton(
                            label = "−0.5s",
                            containerColor = accent.copy(alpha = 0.16f),
                            contentColor = activeTonalInk,
                            modifier = Modifier.weight(1f),
                            onClick = { viewModel.adjustLyricsOffset(-500L) }
                        )
                        SyncPillButton(
                            label = "+0.5s",
                            containerColor = accent.copy(alpha = 0.16f),
                            contentColor = activeTonalInk,
                            modifier = Modifier.weight(1f),
                            onClick = { viewModel.adjustLyricsOffset(500L) }
                        )
                        if (lyricsOffsetMs != 0L) {
                            val resetInteraction = remember { MutableInteractionSource() }
                            val resetPressed by resetInteraction.collectIsPressedAsState()
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .expressivePressScale(pressed = resetPressed, pressedScale = 0.94f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(ExpressivePillShape)
                                    .background(tonalSurfaceStrong)
                                    .clickable(
                                        interactionSource = resetInteraction,
                                        indication = ripple(bounded = true),
                                        role = Role.Button
                                    ) { viewModel.resetLyricsOffset() }
                                    .padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.RestartAlt,
                                        contentDescription = null,
                                        tint = textPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Reset",
                                        fontSize = 12.5.sp,
                                        color = textPrimary,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ─── 4. Main Body: ALL Lyrics OR Candidate Search Results ───
            val currentCandidates = candidateResults
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                if (isSearchingCandidates) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(
                                color = accent,
                                modifier = Modifier.size(30.dp),
                                strokeWidth = 3.dp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Searching lyrics candidates online...",
                                color = textSecondary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                } else if (currentCandidates != null) {
                    // Candidate Results List
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Found ${currentCandidates.size} Matches",
                                style = TextStyle(
                                    color = activeTonalInk,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.2).sp,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                            Surface(
                                onClick = { candidateResults = null },
                                shape = ExpressivePillShape,
                                color = tonalSurface,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Show lyrics",
                                        color = textPrimary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        if (currentCandidates.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    ExpressiveIconBadge(
                                        imageVector = Icons.Default.SearchOff,
                                        contentDescription = null,
                                        containerColor = tonalSurface,
                                        contentColor = textSecondary,
                                        shape = ExpressiveSoftBurstShape,
                                        size = 64.dp,
                                        iconSize = 28.dp
                                    )
                                    Text(
                                        text = "No matches found for \"$searchQuery\"",
                                        color = textSecondary,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(vertical = 8.dp)
                            ) {
                                items(currentCandidates, key = { it.id }) { item ->
                                    FullScreenCandidateCard(
                                        item = item,
                                        accent = accent,
                                        activeTonalInk = activeTonalInk,
                                        tonalSurface = tonalSurface,
                                        tonalSurfaceStrong = tonalSurfaceStrong,
                                        textPrimary = textPrimary,
                                        textSecondary = textSecondary,
                                        onClick = {
                                            viewModel.applyLrclibCandidate(track.id, item)
                                            candidateResults = null
                                            isSearchInputActive = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                } else if (trackLyricsStatus == LyricsFetchStatus.FETCHING) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(
                                color = accent,
                                modifier = Modifier.size(30.dp),
                                strokeWidth = 3.dp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Searching lyrics for \"${track.title}\"...",
                                color = textSecondary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else if (lyrics != null && lyrics.lines.isNotEmpty()) {
                    // ── ALL LYRICS AT ONCE, BOLD EXPRESSIVE ACTIVE LINE, AUTO-SCROLL ──
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(top = 72.dp, bottom = 132.dp)
                    ) {
                        itemsIndexed(lyrics.lines) { index, line ->
                            val isActive = index == activeIndex
                            val animatedAlpha by animateFloatAsState(
                                targetValue = if (isActive) 1f else 0.32f,
                                animationSpec = ExpressiveMotion.effectsSpring(),
                                label = "lyricsLineAlpha"
                            )
                            val animatedScale by animateFloatAsState(
                                targetValue = if (isActive) 1.045f else 1.0f,
                                animationSpec = ExpressiveMotion.spatialSpring(),
                                label = "lyricsLineScale"
                            )
                            val activeFontSize = (lyricsFont.activeSp + 4f).coerceAtLeast(24f).sp
                            val inactiveFontSize = (lyricsFont.inactiveSp * 1.05f).coerceAtLeast(16f).sp

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { viewModel.seekTo(line.timestampMs) }
                                    .padding(vertical = 6.dp, horizontal = 6.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    text = line.text,
                                    fontSize = if (isActive) activeFontSize else inactiveFontSize,
                                    lineHeight = if (isActive) (activeFontSize.value * 1.28f).sp else (inactiveFontSize.value * 1.32f).sp,
                                    letterSpacing = if (isActive) (-0.4).sp else 0.sp,
                                    color = textPrimary.copy(alpha = animatedAlpha),
                                    fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    textAlign = TextAlign.Start,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .graphicsLayer {
                                            scaleX = animatedScale
                                            scaleY = animatedScale
                                            transformOrigin = TransformOrigin(0f, 0.5f)
                                        }
                                )
                            }
                        }
                    }
                } else if (lyrics != null && !lyrics.rawText.isNullOrBlank() && !lyrics.rawText.equals("null", ignoreCase = true)) {
                    // Plain Text Lyrics
                    val plainLines = lyrics.rawText.lines()
                        .map { it.trim() }
                        .filter { it.isNotBlank() && !it.equals("null", ignoreCase = true) }

                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .clip(ExpressivePillShape)
                                .background(accent.copy(alpha = 0.14f))
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = activeTonalInk,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Plain text lyrics • Synced unavailable",
                                color = activeTonalInk,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            items(plainLines) { line ->
                                Text(
                                    text = line,
                                    fontSize = 16.5.sp,
                                    lineHeight = 25.sp,
                                    color = textPrimary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                } else {
                    // No lyrics found state
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ExpressiveIconBadge(
                                imageVector = Icons.Default.Lyrics,
                                contentDescription = null,
                                containerColor = tonalSurface,
                                contentColor = textSecondary,
                                shape = ExpressiveSoftBurstShape,
                                size = 76.dp,
                                iconSize = 36.dp
                            )
                            Text(
                                text = "No lyrics found for this song",
                                color = textPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.3).sp
                            )
                            Text(
                                text = "You can search and link lyrics online manually",
                                color = textSecondary,
                                fontSize = 13.5.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))

                            val emptySearchInteraction = remember { MutableInteractionSource() }
                            val emptySearchPressed by emptySearchInteraction.collectIsPressedAsState()
                            Button(
                                onClick = { isSearchInputActive = true },
                                interactionSource = emptySearchInteraction,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent,
                                    contentColor = onAccent
                                ),
                                shape = ExpressivePillShape,
                                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                                modifier = Modifier
                                    .expressivePressScale(pressed = emptySearchPressed)
                                    .defaultMinSize(minHeight = 52.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    tint = onAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Search Lyrics Online",
                                    color = onAccent,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
            }

            // ─── 5. Bottom Section: Expressive Wavy Scrubber & Controls ───
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 14.dp)
            ) {
                WavyProgressBar(
                    progress = (currentPosMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f),
                    isPlaying = playbackState.isPlaying,
                    activeColor = accent,
                    trackColor = if (isDarkMode) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.12f),
                    onSeek = { fraction ->
                        isDraggingSlider = true
                        dragSliderValue = fraction * durationMs.toFloat()
                    },
                    onSeekFinished = {
                        viewModel.seekTo(dragSliderValue.toLong())
                        isDraggingSlider = false
                    },
                    waveAmplitude = 3.5.dp,
                    wavelength = 26.dp,
                    strokeWidth = 3.5.dp,
                    showThumb = true,
                    interactive = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatTime(currentPosMs),
                        style = TextStyle(
                            color = textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        )
                    )
                    Text(
                        text = formatTime(durationMs),
                        style = TextStyle(
                            color = textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Playback Controls Row: Shuffle, Prev, Morphing Play/Pause Hero, Next, Repeat, Dismiss Lyrics
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Shuffle
                    ExpressiveIconBadge(
                        imageVector = Icons.Default.Shuffle,
                        contentDescription = "Shuffle",
                        containerColor = if (isShuffleEnabled) accent.copy(alpha = 0.16f) else Color.Transparent,
                        contentColor = if (isShuffleEnabled) activeTonalInk else textSecondary,
                        shape = ExpressiveSquircleShape,
                        size = 42.dp,
                        iconSize = 22.dp,
                        onClick = { viewModel.toggleShuffleMode() }
                    )

                    // Previous Track
                    ExpressiveIconBadge(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = "Previous",
                        containerColor = tonalSurface,
                        contentColor = textPrimary,
                        shape = ExpressiveSquircleShape,
                        size = 50.dp,
                        iconSize = 28.dp,
                        onClick = { viewModel.playPreviousTrack() }
                    )

                    // Morphing Play/Pause Hero Button (Squircle playing <-> Circle paused)
                    val playInteraction = remember { MutableInteractionSource() }
                    val playPressed by playInteraction.collectIsPressedAsState()
                    val heroCorner by animateDpAsState(
                        targetValue = if (playbackState.isPlaying) 20.dp else 34.dp,
                        animationSpec = ExpressiveMotion.spatialSpring(),
                        label = "lyricsHeroCorner"
                    )
                    val heroShape = RoundedCornerShape(heroCorner)

                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .expressivePressScale(pressed = playPressed, pressedScale = 0.91f)
                            .shadow(10.dp, heroShape, ambientColor = accent.copy(alpha = 0.3f), spotColor = accent.copy(alpha = 0.45f))
                            .clip(heroShape)
                            .background(accent)
                            .clickable(
                                interactionSource = playInteraction,
                                indication = ripple(bounded = true, color = onAccent.copy(alpha = 0.25f)),
                                role = Role.Button
                            ) { viewModel.togglePlayPause() },
                        contentAlignment = Alignment.Center
                    ) {
                        if (playbackState.isBuffering && playbackState.isPlaying) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(28.dp),
                                color = onAccent,
                                strokeWidth = 3.dp
                            )
                        } else {
                            Icon(
                                imageVector = if (playbackState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                                tint = onAccent,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }

                    // Next Track
                    ExpressiveIconBadge(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Next",
                        containerColor = tonalSurface,
                        contentColor = textPrimary,
                        shape = ExpressiveSquircleShape,
                        size = 50.dp,
                        iconSize = 28.dp,
                        onClick = { viewModel.playNextTrack() }
                    )

                    // Repeat Mode
                    val isRepeatOne = repeatMode == Player.REPEAT_MODE_ONE
                    val isRepeatAll = repeatMode == Player.REPEAT_MODE_ALL
                    val repeatActive = isRepeatOne || isRepeatAll
                    ExpressiveIconBadge(
                        imageVector = if (isRepeatOne) Icons.Default.RepeatOne else Icons.Default.Repeat,
                        contentDescription = "Repeat",
                        containerColor = if (repeatActive) accent.copy(alpha = 0.16f) else Color.Transparent,
                        contentColor = if (repeatActive) activeTonalInk else textSecondary,
                        shape = ExpressiveSquircleShape,
                        size = 42.dp,
                        iconSize = 22.dp,
                        onClick = { viewModel.cycleRepeatMode(context) }
                    )

                    // Active Lyrics Icon (Tap to close full-screen lyrics back to album art)
                    ExpressiveIconBadge(
                        imageVector = Icons.Default.Lyrics,
                        contentDescription = "Hide Lyrics",
                        containerColor = accent.copy(alpha = 0.18f),
                        contentColor = activeTonalInk,
                        shape = ExpressiveCookie9Shape,
                        size = 42.dp,
                        iconSize = 20.dp,
                        onClick = onClose
                    )
                }
            }
        }
    }
}

@Composable
private fun SyncPillButton(
    label: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    Box(
        modifier = modifier
            .expressivePressScale(pressed = isPressed, pressedScale = 0.94f)
            .defaultMinSize(minHeight = 48.dp)
            .clip(ExpressivePillShape)
            .background(containerColor)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = contentColor.copy(alpha = 0.2f)),
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontSize = 13.sp,
                color = contentColor,
                fontWeight = FontWeight.ExtraBold,
                fontFeatureSettings = "tnum"
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun FullScreenCandidateCard(
    item: LrclibSearchResultItem,
    accent: Color,
    activeTonalInk: Color,
    tonalSurface: Color,
    tonalSurfaceStrong: Color,
    textPrimary: Color,
    textSecondary: Color,
    onClick: () -> Unit
) {
    val durationMin = item.durationSeconds / 60
    val durationSec = item.durationSeconds % 60
    val formattedDuration = String.format(Locale.getDefault(), "%d:%02d", durationMin, durationSec)

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .expressivePressScale(pressed = isPressed, pressedScale = 0.97f)
            .clip(FullScreenCandidateShape)
            .background(tonalSurface)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ExpressiveIconBadge(
            imageVector = if (item.isSynced) Icons.Default.Sync else Icons.Default.MusicNote,
            contentDescription = null,
            containerColor = if (item.isSynced) accent.copy(alpha = 0.16f) else tonalSurfaceStrong,
            contentColor = if (item.isSynced) activeTonalInk else textSecondary,
            shape = if (item.isSynced) ExpressiveClover4Shape else ExpressiveSquircleShape,
            size = 42.dp,
            iconSize = 19.dp
        )

        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.trackName,
                    color = textPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = formattedDuration,
                        style = TextStyle(
                            color = textSecondary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        )
                    )

                    Box(
                        modifier = Modifier
                            .clip(ExpressivePillShape)
                            .background(
                                if (item.isSynced) accent.copy(alpha = 0.18f) else tonalSurfaceStrong
                            )
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = if (item.isSynced) "Synced" else "Plain",
                            color = if (item.isSynced) activeTonalInk else textSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            val subtitle = listOf(item.artistName, item.albumName).filter { it.isNotBlank() }.joinToString(" • ")
            if (subtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    color = textSecondary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun formatTime(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
}
