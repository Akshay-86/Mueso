@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
package com.akshay.musicplayer.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.Morph
import androidx.media3.common.Player
import com.akshay.musicplayer.domain.models.LrclibSearchResultItem
import com.akshay.musicplayer.domain.models.TrackEntity
import com.akshay.musicplayer.ui.state.PlaybackState
import com.akshay.musicplayer.ui.theme.ExpressiveClover4Shape
import com.akshay.musicplayer.ui.theme.ExpressiveCookie9Shape
import com.akshay.musicplayer.ui.theme.ExpressivePillShape
import com.akshay.musicplayer.ui.theme.ExpressiveSoftBurstShape
import com.akshay.musicplayer.ui.theme.ExpressiveSquircleShape
import com.akshay.musicplayer.ui.theme.LocalIsPureBlack
import com.akshay.musicplayer.ui.theme.LocalLyricsFontSize
import com.akshay.musicplayer.ui.theme.MorphPolygonShape
import com.akshay.musicplayer.ui.theme.ActiveAppFontFamily
import com.akshay.musicplayer.ui.theme.ActiveAppItalicFontFamily
import com.akshay.musicplayer.ui.theme.expressivePressScale
import com.akshay.musicplayer.ui.theme.tabularTextStyle
import com.akshay.musicplayer.ui.viewmodel.LyricsFetchStatus
import com.akshay.musicplayer.ui.viewmodel.PlayerViewModel
import kotlinx.coroutines.launch
import java.util.Locale

private val SheetSurfaceShape = RoundedCornerShape(28.dp)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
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

    val colorScheme = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme
    val isPureBlack = LocalIsPureBlack.current
    val lyricsFont = LocalLyricsFontSize.current

    val lyricsOffsetMs by viewModel.lyricsOffsetMs.collectAsState()
    val lyricsFetchStatusMap by viewModel.lyricsFetchStatus.collectAsState()
    val trackLyricsStatus = lyricsFetchStatusMap[track.id] ?: LyricsFetchStatus.IDLE
    val isShuffleEnabled by viewModel.isShuffleModeEnabled.collectAsState()
    val repeatMode by viewModel.repeatMode.collectAsState()

    val bgColor = if (isPureBlack) Color.Black else colorScheme.background
    val tonalSurface = if (isPureBlack) colorScheme.surfaceContainerLow else colorScheme.surfaceContainer
    val tonalSurfaceHigh = colorScheme.surfaceContainerHigh
    val textPrimary = colorScheme.onSurface
    val textSecondary = colorScheme.onSurfaceVariant

    val playPauseMorph = remember {
        Morph(MaterialShapes.Square.normalized(), MaterialShapes.Circle.normalized())
    }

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
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    ) {
        // Subtle HCT tonal ambient top wash (AMOLED black preserved at bottom)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            colorScheme.primaryContainer.copy(alpha = if (isPureBlack) 0.22f else 0.42f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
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
                ExpressiveIconBadge(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Collapse Lyrics",
                    containerColor = tonalSurfaceHigh,
                    contentColor = textPrimary,
                    shape = ExpressiveSquircleShape,
                    size = 44.dp,
                    iconSize = 24.dp,
                    onClick = onClose
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = ActiveAppFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.3).sp
                        ),
                        color = textPrimary,
                        maxLines = 1,
                        modifier = Modifier.basicMarquee()
                    )
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = ActiveAppItalicFontFamily
                        ),
                        color = textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    ExpressiveIconBadge(
                        imageVector = Icons.Default.Sync,
                        contentDescription = "Adjust Lyrics Sync",
                        containerColor = when {
                            isOffsetAdjusterActive -> colorScheme.primary
                            lyricsOffsetMs != 0L -> colorScheme.primaryContainer
                            else -> tonalSurfaceHigh
                        },
                        contentColor = when {
                            isOffsetAdjusterActive -> colorScheme.onPrimary
                            lyricsOffsetMs != 0L -> colorScheme.onPrimaryContainer
                            else -> textPrimary
                        },
                        shape = ExpressiveClover4Shape,
                        size = 42.dp,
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
                            isSearchInputActive -> colorScheme.primary
                            candidateResults != null -> colorScheme.tertiaryContainer
                            else -> tonalSurfaceHigh
                        },
                        contentColor = when {
                            isSearchInputActive -> colorScheme.onPrimary
                            candidateResults != null -> colorScheme.onTertiaryContainer
                            else -> textPrimary
                        },
                        shape = ExpressiveCookie9Shape,
                        size = 42.dp,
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
                enter = expandVertically(motionScheme.defaultSpatialSpec()) + fadeIn(motionScheme.defaultEffectsSpec()),
                exit = shrinkVertically(motionScheme.defaultEffectsSpec()) + fadeOut(motionScheme.defaultEffectsSpec())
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
                        tint = colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))

                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = ActiveAppFontFamily,
                            color = textPrimary,
                            fontWeight = FontWeight.SemiBold
                        ),
                        cursorBrush = SolidColor(colorScheme.primary),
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
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = textSecondary,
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
                                .background(colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSearchingCandidates) {
                                ExpressiveLoadingIndicator(
                                    color = colorScheme.onPrimary,
                                    size = 24.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Search",
                                    tint = colorScheme.onPrimary,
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
                enter = expandVertically(motionScheme.defaultSpatialSpec()) + fadeIn(motionScheme.defaultEffectsSpec()),
                exit = shrinkVertically(motionScheme.defaultEffectsSpec()) + fadeOut(motionScheme.defaultEffectsSpec())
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
                                containerColor = colorScheme.primaryContainer,
                                contentColor = colorScheme.onPrimaryContainer,
                                shape = ExpressiveClover4Shape,
                                size = 34.dp,
                                iconSize = 17.dp
                            )
                            Text(
                                text = "Sync offset",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = ActiveAppFontFamily,
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = textPrimary
                            )
                            Box(
                                modifier = Modifier
                                    .clip(ExpressivePillShape)
                                    .background(tonalSurfaceHigh)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = formattedOffset,
                                    style = tabularTextStyle(
                                        MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = ActiveAppFontFamily,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    ),
                                    color = if (lyricsOffsetMs != 0L) colorScheme.primary else textPrimary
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
                            containerColor = colorScheme.primaryContainer,
                            contentColor = colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f),
                            onClick = { viewModel.adjustLyricsOffset(-500L) }
                        )
                        SyncPillButton(
                            label = "+0.5s",
                            containerColor = colorScheme.primaryContainer,
                            contentColor = colorScheme.onPrimaryContainer,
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
                                    .background(tonalSurfaceHigh)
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
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = ActiveAppFontFamily,
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = textPrimary,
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
                            ExpressiveLoadingIndicator(
                                color = colorScheme.primary,
                                size = 52.dp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Searching lyrics candidates online...",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = ActiveAppFontFamily,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = textSecondary
                            )
                        }
                    }
                } else if (currentCandidates != null) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Found ${currentCandidates.size} Matches",
                                style = tabularTextStyle(
                                    MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = ActiveAppFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = (-0.2).sp
                                    )
                                ),
                                color = colorScheme.primary
                            )
                            Surface(
                                onClick = { candidateResults = null },
                                shape = ExpressivePillShape,
                                color = tonalSurfaceHigh,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Show lyrics",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = ActiveAppFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = textPrimary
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
                                        containerColor = tonalSurfaceHigh,
                                        contentColor = textSecondary,
                                        shape = ExpressiveSoftBurstShape,
                                        size = 64.dp,
                                        iconSize = 28.dp
                                    )
                                    Text(
                                        text = "No matches found for \"$searchQuery\"",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = ActiveAppFontFamily,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        color = textSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(vertical = 8.dp)
                            ) {
                                ExpressiveSegmentedGroup {
                                    currentCandidates.forEachIndexed { index, item ->
                                        FullScreenCandidateSegmentedItem(
                                            index = index,
                                            count = currentCandidates.size,
                                            item = item,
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
                    }
                } else if (trackLyricsStatus == LyricsFetchStatus.FETCHING) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            ExpressiveLoadingIndicator(
                                color = colorScheme.primary,
                                size = 52.dp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Searching lyrics for \"${track.title}\"...",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = ActiveAppFontFamily,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = textSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else if (lyrics != null && lyrics.lines.isNotEmpty()) {
                    // ── ALL LYRICS AT ONCE, EMPHASIZED ActiveAppItalicFontFamily ACTIVE LINE, AUTO-SCROLL ──
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(top = 72.dp, bottom = 132.dp)
                    ) {
                        itemsIndexed(lyrics.lines) { index, line ->
                            val isActive = index == activeIndex
                            val animatedAlpha by animateFloatAsState(
                                targetValue = if (isActive) 1f else 0.34f,
                                animationSpec = motionScheme.defaultEffectsSpec(),
                                label = "lyricsLineAlpha"
                            )
                            val animatedScale by animateFloatAsState(
                                targetValue = if (isActive) 1.05f else 1.0f,
                                animationSpec = motionScheme.defaultSpatialSpec(),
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
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontFamily = if (isActive) ActiveAppItalicFontFamily else ActiveAppFontFamily,
                                        fontSize = if (isActive) activeFontSize else inactiveFontSize,
                                        lineHeight = if (isActive) (activeFontSize.value * 1.26f).sp else (inactiveFontSize.value * 1.32f).sp,
                                        letterSpacing = if (isActive) (-0.5).sp else 0.sp
                                    ),
                                    color = (if (isActive) colorScheme.primary else textPrimary).copy(alpha = animatedAlpha),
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
                    val plainLines = lyrics.rawText.lines()
                        .map { it.trim() }
                        .filter { it.isNotBlank() && !it.equals("null", ignoreCase = true) }

                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .clip(ExpressivePillShape)
                                .background(colorScheme.primaryContainer)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Plain text lyrics • Synced unavailable",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = ActiveAppFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = colorScheme.onPrimaryContainer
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
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontFamily = ActiveAppFontFamily,
                                        fontSize = 16.5.sp,
                                        lineHeight = 25.sp
                                    ),
                                    color = textPrimary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ExpressiveIconBadge(
                                imageVector = Icons.Default.Lyrics,
                                contentDescription = null,
                                containerColor = tonalSurfaceHigh,
                                contentColor = textSecondary,
                                shape = ExpressiveSoftBurstShape,
                                size = 76.dp,
                                iconSize = 36.dp
                            )
                            Text(
                                text = "No lyrics found for this song",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = ActiveAppFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.3).sp
                                ),
                                color = textPrimary
                            )
                            Text(
                                text = "You can search and link lyrics online manually",
                                style = MaterialTheme.typography.bodyMedium,
                                color = textSecondary,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))

                            val emptySearchInteraction = remember { MutableInteractionSource() }
                            val emptySearchPressed by emptySearchInteraction.collectIsPressedAsState()
                            Button(
                                onClick = { isSearchInputActive = true },
                                interactionSource = emptySearchInteraction,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colorScheme.primary,
                                    contentColor = colorScheme.onPrimary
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
                                    tint = colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Search Lyrics Online",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = ActiveAppFontFamily,
                                        fontWeight = FontWeight.ExtraBold
                                    ),
                                    color = colorScheme.onPrimary
                                )
                            }
                        }
                    }
                }
            }

            // ─── 5. Bottom Section: Official ExpressiveWavyScrubber & HorizontalFloatingToolbar ───
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ExpressiveWavyScrubber(
                    progress = (currentPosMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f),
                    isPlaying = playbackState.isPlaying,
                    onSeek = { fraction ->
                        isDraggingSlider = true
                        dragSliderValue = fraction * durationMs.toFloat()
                    },
                    onSeekFinished = {
                        viewModel.seekTo(dragSliderValue.toLong())
                        isDraggingSlider = false
                    },
                    color = colorScheme.primary,
                    trackColor = colorScheme.surfaceContainerHighest,
                    thumbColor = colorScheme.primary,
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
                        style = tabularTextStyle(
                            MaterialTheme.typography.labelMedium.copy(
                                fontFamily = ActiveAppFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        ),
                        color = textSecondary
                    )
                    Text(
                        text = formatTime(durationMs),
                        style = tabularTextStyle(
                            MaterialTheme.typography.labelMedium.copy(
                                fontFamily = ActiveAppFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        ),
                        color = textSecondary
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Official Material 3 Expressive HorizontalFloatingToolbar Transport Bar
                HorizontalFloatingToolbar(
                    expanded = true,
                    colors = FloatingToolbarDefaults.standardFloatingToolbarColors(
                        toolbarContainerColor = tonalSurface,
                        toolbarContentColor = textPrimary
                    ),
                    shape = ExpressivePillShape,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ExpressiveIconBadge(
                            imageVector = Icons.Default.Shuffle,
                            contentDescription = "Shuffle",
                            containerColor = if (isShuffleEnabled) colorScheme.secondaryContainer else Color.Transparent,
                            contentColor = if (isShuffleEnabled) colorScheme.onSecondaryContainer else textSecondary,
                            shape = ExpressiveSquircleShape,
                            size = 44.dp,
                            iconSize = 21.dp,
                            onClick = { viewModel.toggleShuffleMode() }
                        )

                        ExpressiveIconBadge(
                            imageVector = Icons.Default.SkipPrevious,
                            contentDescription = "Previous",
                            containerColor = tonalSurfaceHigh,
                            contentColor = textPrimary,
                            shape = ExpressiveSquircleShape,
                            size = 46.dp,
                            iconSize = 26.dp,
                            onClick = { viewModel.playPreviousTrack() }
                        )

                        // Morphing Square <-> Circle Play/Pause Hero Button
                        val playInteraction = remember { MutableInteractionSource() }
                        val playPressed by playInteraction.collectIsPressedAsState()
                        val morphProgress by animateFloatAsState(
                            targetValue = if (playbackState.isPlaying) 0f else 1f,
                            animationSpec = motionScheme.defaultSpatialSpec(),
                            label = "lyricsHeroMorph"
                        )
                        val heroShape = MorphPolygonShape(
                            morph = playPauseMorph,
                            percentage = morphProgress,
                            fitSquare = true
                        )

                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .expressivePressScale(pressed = playPressed, pressedScale = 0.90f)
                                .shadow(
                                    elevation = 8.dp,
                                    shape = heroShape,
                                    ambientColor = colorScheme.primary.copy(alpha = 0.30f),
                                    spotColor = colorScheme.primary.copy(alpha = 0.42f)
                                )
                                .clip(heroShape)
                                .background(colorScheme.primary)
                                .clickable(
                                    interactionSource = playInteraction,
                                    indication = ripple(bounded = true, color = colorScheme.onPrimary.copy(alpha = 0.25f)),
                                    role = Role.Button
                                ) { viewModel.togglePlayPause() },
                            contentAlignment = Alignment.Center
                        ) {
                            if (playbackState.isBuffering && playbackState.isPlaying) {
                                ExpressiveLoadingIndicator(
                                    color = colorScheme.onPrimary,
                                    size = 34.dp
                                )
                            } else {
                                AnimatedContent(
                                    targetState = playbackState.isPlaying,
                                    transitionSpec = {
                                        (scaleIn(initialScale = 0.65f, animationSpec = motionScheme.defaultSpatialSpec()) + fadeIn(motionScheme.defaultEffectsSpec()))
                                            .togetherWith(scaleOut(targetScale = 0.65f, animationSpec = motionScheme.defaultEffectsSpec()) + fadeOut(motionScheme.defaultEffectsSpec()))
                                    },
                                    label = "lyricsPlayPauseAnim"
                                ) { isPlaying ->
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = if (isPlaying) "Pause" else "Play",
                                        tint = colorScheme.onPrimary,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }
                        }

                        ExpressiveIconBadge(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = "Next",
                            containerColor = tonalSurfaceHigh,
                            contentColor = textPrimary,
                            shape = ExpressiveSquircleShape,
                            size = 46.dp,
                            iconSize = 26.dp,
                            onClick = { viewModel.playNextTrack() }
                        )

                        val isRepeatOne = repeatMode == Player.REPEAT_MODE_ONE
                        val isRepeatAll = repeatMode == Player.REPEAT_MODE_ALL
                        val repeatActive = isRepeatOne || isRepeatAll
                        ExpressiveIconBadge(
                            imageVector = if (isRepeatOne) Icons.Default.RepeatOne else Icons.Default.Repeat,
                            contentDescription = "Repeat",
                            containerColor = if (repeatActive) colorScheme.secondaryContainer else Color.Transparent,
                            contentColor = if (repeatActive) colorScheme.onSecondaryContainer else textSecondary,
                            shape = ExpressiveSquircleShape,
                            size = 44.dp,
                            iconSize = 21.dp,
                            onClick = { viewModel.cycleRepeatMode(context) }
                        )

                        ExpressiveIconBadge(
                            imageVector = Icons.Default.Lyrics,
                            contentDescription = "Hide Lyrics",
                            containerColor = colorScheme.primaryContainer,
                            contentColor = colorScheme.onPrimaryContainer,
                            shape = ExpressiveCookie9Shape,
                            size = 44.dp,
                            iconSize = 20.dp,
                            onClick = onClose
                        )
                    }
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
            style = tabularTextStyle(
                MaterialTheme.typography.labelLarge.copy(
                    fontFamily = ActiveAppFontFamily,
                    fontWeight = FontWeight.ExtraBold
                )
            ),
            color = contentColor,
            maxLines = 1
        )
    }
}

@Composable
private fun FullScreenCandidateSegmentedItem(
    index: Int,
    count: Int,
    item: LrclibSearchResultItem,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val durationMin = item.durationSeconds / 60
    val durationSec = item.durationSeconds % 60
    val formattedDuration = String.format(Locale.getDefault(), "%d:%02d", durationMin, durationSec)

    ExpressiveSegmentedItem(
        index = index,
        count = count,
        containerColor = colorScheme.surfaceContainer,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ExpressiveIconBadge(
                imageVector = if (item.isSynced) Icons.Default.Sync else Icons.Default.MusicNote,
                contentDescription = null,
                containerColor = if (item.isSynced) colorScheme.tertiaryContainer else colorScheme.surfaceContainerHigh,
                contentColor = if (item.isSynced) colorScheme.onTertiaryContainer else colorScheme.onSurfaceVariant,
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
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = ActiveAppFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = colorScheme.onSurface,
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
                            style = tabularTextStyle(
                                MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                            ),
                            color = colorScheme.onSurfaceVariant
                        )

                        Box(
                            modifier = Modifier
                                .clip(ExpressivePillShape)
                                .background(
                                    if (item.isSynced) colorScheme.tertiaryContainer else colorScheme.surfaceContainerHigh
                                )
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = if (item.isSynced) "Synced" else "Plain",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = ActiveAppFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.sp
                                ),
                                color = if (item.isSynced) colorScheme.onTertiaryContainer else colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                val subtitle = listOf(item.artistName, item.albumName).filter { it.isNotBlank() }.joinToString(" • ")
                if (subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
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
