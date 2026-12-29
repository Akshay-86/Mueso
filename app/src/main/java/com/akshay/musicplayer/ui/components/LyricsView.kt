package com.akshay.musicplayer.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akshay.musicplayer.domain.models.LrclibSearchResultItem
import com.akshay.musicplayer.domain.models.LyricsData
import com.akshay.musicplayer.ui.theme.ExpressiveClover4Shape
import com.akshay.musicplayer.ui.theme.ExpressiveCookie9Shape
import com.akshay.musicplayer.ui.theme.ExpressivePillShape
import com.akshay.musicplayer.ui.theme.ExpressiveSoftBurstShape
import com.akshay.musicplayer.ui.theme.ExpressiveSquircleShape
import com.akshay.musicplayer.ui.theme.LocalLyricsFontSize
import com.akshay.musicplayer.ui.theme.ActiveAppFontFamily
import com.akshay.musicplayer.ui.theme.ActiveAppItalicFontFamily
import com.akshay.musicplayer.ui.theme.expressivePressScale
import com.akshay.musicplayer.ui.theme.tabularTextStyle
import com.akshay.musicplayer.ui.viewmodel.LyricsFetchStatus
import kotlinx.coroutines.launch
import java.util.Locale

private val ExpandedCardShape = RoundedCornerShape(28.dp)

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun LyricsView(
    lyrics: LyricsData?,
    currentPositionMs: Long = 0L,
    lyricsFetchStatus: LyricsFetchStatus = LyricsFetchStatus.IDLE,
    lyricsOffsetMs: Long = 0L,
    trackTitle: String = "",
    trackArtist: String = "",
    isSavedInUserPlaylist: Boolean = false,
    isExpanded: Boolean = false,
    onExpandedChange: (Boolean) -> Unit = {},
    onAdjustOffset: (Long) -> Unit = {},
    onResetOffset: () -> Unit = {},
    onSearchCandidates: suspend (query: String) -> List<LrclibSearchResultItem> = { emptyList() },
    onApplyCandidate: (LrclibSearchResultItem) -> Unit = {},
    onSeekTo: (Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val lyricsFont = LocalLyricsFontSize.current
    val colorScheme = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme
    val adjustedPositionMs = (currentPositionMs + lyricsOffsetMs).coerceAtLeast(0L)

    val (prevLine, currLine, nextLine) = when (lyricsFetchStatus) {
        LyricsFetchStatus.FETCHING -> Triple(null, "Searching lyrics...", null)
        LyricsFetchStatus.NOT_FOUND -> Triple(null, "No lyrics found", null)
        else -> lyrics?.getDisplayLines(adjustedPositionMs) ?: Triple(
            null,
            if (lyricsFetchStatus == LyricsFetchStatus.FETCHING) "Searching lyrics..." else "No lyrics available (Tap to search)",
            null
        )
    }

    AnimatedContent(
        targetState = isExpanded,
        transitionSpec = {
            (fadeIn(motionScheme.defaultEffectsSpec()) + scaleIn(
                initialScale = 0.96f,
                animationSpec = motionScheme.defaultSpatialSpec()
            )) togetherWith (fadeOut(motionScheme.defaultEffectsSpec()) + scaleOut(
                targetScale = 0.96f,
                animationSpec = motionScheme.defaultEffectsSpec()
            ))
        },
        label = "LyricsViewExpandTransition",
        modifier = modifier.fillMaxWidth()
    ) { expanded ->
        if (!expanded) {
            // Normal Reel Player View: Clean 3-Line Synced Lyrics over dark AlbumArtBackground scrim
            val collapsedInteraction = remember { MutableInteractionSource() }
            val isPressed by collapsedInteraction.collectIsPressedAsState()

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .expressivePressScale(pressed = isPressed, pressedScale = 0.97f)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(
                        interactionSource = collapsedInteraction,
                        indication = ripple(bounded = true, color = Color.White.copy(alpha = 0.14f)),
                        role = Role.Button
                    ) {
                        onExpandedChange(true)
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.Start
                ) {
                    AnimatedContent(
                        targetState = Triple(prevLine, currLine, nextLine),
                        transitionSpec = {
                            (slideInVertically(motionScheme.defaultSpatialSpec()) { height -> height / 2 } +
                                fadeIn(motionScheme.defaultEffectsSpec())) togetherWith
                                (slideOutVertically(motionScheme.defaultEffectsSpec()) { height -> -height / 2 } +
                                    fadeOut(motionScheme.defaultEffectsSpec()))
                        },
                        label = "LyricsAnimation"
                    ) { (previous, current, next) ->
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Previous Line
                            if (!previous.isNullOrBlank() && !previous.equals("null", ignoreCase = true)) {
                                val prevFontSize = (lyricsFont.inactiveSp - 2f).coerceAtLeast(13f).sp
                                Text(
                                    text = previous,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontFamily = ActiveAppFontFamily,
                                        fontSize = prevFontSize,
                                        lineHeight = (prevFontSize.value * 1.32f).sp
                                    ),
                                    color = Color.White.copy(alpha = 0.40f),
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Start,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                            }

                            // Current Active Line — Emphasized ActiveAppItalicFontFamily / ExtraBold
                            val activeFontSize = lyricsFont.activeSp.sp
                            val isPlaceholder = lyricsFetchStatus == LyricsFetchStatus.FETCHING || lyrics == null
                            Text(
                                text = if (current.equals("null", ignoreCase = true)) "" else current,
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontFamily = if (isPlaceholder) ActiveAppFontFamily else ActiveAppItalicFontFamily,
                                    fontSize = activeFontSize,
                                    lineHeight = (activeFontSize.value * 1.24f).sp,
                                    letterSpacing = (-0.5).sp
                                ),
                                color = Color.White.copy(alpha = if (isPlaceholder) 0.62f else 1f),
                                fontWeight = if (isPlaceholder) FontWeight.Bold else FontWeight.ExtraBold,
                                textAlign = TextAlign.Start,
                                modifier = Modifier.fillMaxWidth()
                            )

                            // Next Line
                            if (!next.isNullOrBlank() && !next.equals("null", ignoreCase = true)) {
                                Spacer(modifier = Modifier.height(4.dp))
                                val nextFontSize = lyricsFont.inactiveSp.sp
                                Text(
                                    text = next,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontFamily = ActiveAppFontFamily,
                                        fontSize = nextFontSize,
                                        lineHeight = (nextFontSize.value * 1.32f).sp
                                    ),
                                    color = Color.White.copy(alpha = 0.42f),
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Start,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val isPlainOnly = lyrics != null && lyrics.lines.isEmpty() && !lyrics.rawText.isNullOrBlank()
                        Row(
                            modifier = Modifier
                                .clip(ExpressivePillShape)
                                .background(colorScheme.primaryContainer.copy(alpha = 0.88f))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (isPlainOnly) Icons.Default.MusicNote else Icons.Default.Search,
                                contentDescription = null,
                                tint = colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (isPlainOnly) "Plain text lyrics" else "Tap for sync & search",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = ActiveAppFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = colorScheme.onPrimaryContainer
                            )
                        }

                        if (isSavedInUserPlaylist) {
                            Row(
                                modifier = Modifier
                                    .clip(ExpressivePillShape)
                                    .background(colorScheme.tertiaryContainer.copy(alpha = 0.90f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Saved in Playlist",
                                    tint = colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Saved",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = ActiveAppFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Expanded Borderless HCT Tonal Card floating in Player Center
            InlineLyricsTonalCard(
                lyrics = lyrics,
                adjustedPositionMs = adjustedPositionMs,
                lyricsFetchStatus = lyricsFetchStatus,
                lyricsOffsetMs = lyricsOffsetMs,
                trackTitle = trackTitle,
                trackArtist = trackArtist,
                isSavedInUserPlaylist = isSavedInUserPlaylist,
                onClose = { onExpandedChange(false) },
                onAdjustOffset = onAdjustOffset,
                onResetOffset = onResetOffset,
                onSearchCandidates = onSearchCandidates,
                onApplyCandidate = { candidate ->
                    onApplyCandidate(candidate)
                    onExpandedChange(false)
                },
                onSeekTo = onSeekTo
            )
        }
    }
}

@Composable
private fun InlineLyricsTonalCard(
    lyrics: LyricsData?,
    adjustedPositionMs: Long,
    lyricsFetchStatus: LyricsFetchStatus,
    lyricsOffsetMs: Long,
    trackTitle: String,
    trackArtist: String,
    isSavedInUserPlaylist: Boolean,
    onClose: () -> Unit,
    onAdjustOffset: (Long) -> Unit,
    onResetOffset: () -> Unit,
    onSearchCandidates: suspend (query: String) -> List<LrclibSearchResultItem>,
    onApplyCandidate: (LrclibSearchResultItem) -> Unit,
    onSeekTo: (Long) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme
    val lyricsFont = LocalLyricsFontSize.current

    var isSearchInputActive by remember { mutableStateOf(false) }
    val initialQuery = remember(trackTitle) {
        com.akshay.musicplayer.data.remote.OnlineMusicRepository.cleanTitleForLyrics(trackTitle)
    }
    var searchQuery by remember(trackTitle) { mutableStateOf(initialQuery) }
    var isSearching by remember { mutableStateOf(false) }
    var candidateResults by remember { mutableStateOf<List<LrclibSearchResultItem>?>(null) }

    val coroutineScope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current

    val activeIndex = remember(adjustedPositionMs, lyrics) {
        if (lyrics != null && lyrics.lines.isNotEmpty()) {
            val idx = lyrics.lines.indexOfLast { it.timestampMs <= adjustedPositionMs }
            if (idx < 0) 0 else idx
        } else 0
    }

    val listState = rememberLazyListState()

    LaunchedEffect(activeIndex) {
        if (candidateResults == null && lyrics != null && activeIndex in lyrics.lines.indices && !listState.isScrollInProgress) {
            listState.animateScrollToItem((activeIndex - 1).coerceAtLeast(0))
        }
    }

    fun triggerSearch(query: String) {
        if (query.isBlank()) return
        isSearching = true
        coroutineScope.launch {
            val results = onSearchCandidates(query)
            candidateResults = results
            isSearching = false
        }
    }

    // Borderless 28dp pure HCT tonal card
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 240.dp, max = 360.dp)
            .shadow(
                elevation = 16.dp,
                shape = ExpandedCardShape,
                ambientColor = colorScheme.scrim.copy(alpha = 0.35f),
                spotColor = colorScheme.scrim.copy(alpha = 0.45f)
            )
            .clip(ExpandedCardShape)
            .background(colorScheme.surfaceContainer.copy(alpha = 0.96f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                onClose()
            }
            .padding(14.dp)
    ) {
        // Saved Status Header (If track is in user playlist)
        if (isSavedInUserPlaylist) {
            Row(
                modifier = Modifier
                    .padding(bottom = 8.dp)
                    .clip(ExpressivePillShape)
                    .background(colorScheme.tertiaryContainer)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "Lyrics saved to playlist",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = ActiveAppFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = colorScheme.onTertiaryContainer
                )
            }
        }

        // Single Control Row: Left Pill Capsule (Offset or Search Input) + Right Expressive Search Badge
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { /* Consume click so control bar doesn't trigger collapse */ },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSearchInputActive) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(ExpressivePillShape)
                        .background(colorScheme.surfaceContainerHigh)
                        .padding(start = 16.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = ActiveAppFontFamily,
                            color = colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        ),
                        cursorBrush = SolidColor(colorScheme.primary),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = {
                            keyboardController?.hide()
                            triggerSearch(searchQuery)
                        }),
                        decorationBox = { innerTextField ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search song or artist...",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = ActiveAppFontFamily
                                        ),
                                        color = colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                innerTextField()
                            }
                        }
                    )

                    if (searchQuery.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(ExpressivePillShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(bounded = true, radius = 20.dp),
                                    role = Role.Button
                                ) {
                                    searchQuery = ""
                                    candidateResults = null
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear text",
                                tint = colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Right Expressive Cookie9 Search Trigger
                val searchInteraction = remember { MutableInteractionSource() }
                val searchPressed by searchInteraction.collectIsPressedAsState()
                Box(
                    modifier = Modifier
                        .expressivePressScale(pressed = searchPressed)
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clickable(
                            interactionSource = searchInteraction,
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
                            .size(44.dp)
                            .clip(ExpressiveCookie9Shape)
                            .background(colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSearching) {
                            ExpressiveLoadingIndicator(
                                color = colorScheme.onPrimary,
                                size = 24.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search",
                                tint = colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            } else {
                // Default State: Standalone Left Offset Pill Capsule
                val formattedOffset = if (lyricsOffsetMs >= 0) {
                    "+${String.format(Locale.US, "%.1fs", lyricsOffsetMs / 1000.0)}"
                } else {
                    String.format(Locale.US, "%.1fs", lyricsOffsetMs / 1000.0)
                }

                Row(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(min = 48.dp)
                        .clip(ExpressivePillShape)
                        .background(colorScheme.surfaceContainerHigh)
                        .padding(start = 12.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Sync,
                        contentDescription = null,
                        tint = colorScheme.primary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = formattedOffset,
                        style = tabularTextStyle(
                            MaterialTheme.typography.labelMedium.copy(
                                fontFamily = ActiveAppFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        ),
                        color = colorScheme.onSurface,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.width(2.dp))

                    OffsetPillAction(
                        label = "−0.5s",
                        color = colorScheme.primary,
                        onClick = { onAdjustOffset(-500L) }
                    )
                    OffsetPillAction(
                        label = "+0.5s",
                        color = colorScheme.primary,
                        onClick = { onAdjustOffset(500L) }
                    )

                    val resetEnabled = lyricsOffsetMs != 0L
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(ExpressivePillShape)
                            .clickable(
                                enabled = resetEnabled,
                                role = Role.Button,
                                onClick = onResetOffset
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestartAlt,
                            contentDescription = "Reset offset",
                            tint = if (resetEnabled) colorScheme.onSurface else colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Right Expressive Squircle Search Button
                ExpressiveIconBadge(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Expand Search",
                    containerColor = colorScheme.primaryContainer,
                    contentColor = colorScheme.onPrimaryContainer,
                    shape = ExpressiveSquircleShape,
                    size = 44.dp,
                    iconSize = 20.dp,
                    onClick = {
                        isSearchInputActive = true
                        if (candidateResults == null && searchQuery.isNotBlank()) {
                            triggerSearch(searchQuery)
                        }
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Main Content Area: Candidate Results (ExpressiveSegmentedGroup) OR Synced Karaoke Lyrics List
        val currentCandidates = candidateResults
        if (isSearching || lyricsFetchStatus == LyricsFetchStatus.FETCHING && currentCandidates == null && lyrics == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    ExpressiveLoadingIndicator(
                        color = colorScheme.primary,
                        size = 44.dp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (isSearching) "Searching candidates..." else "Fetching synced lyrics...",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = ActiveAppFontFamily,
                            fontWeight = FontWeight.Medium
                        ),
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }
        } else if (currentCandidates != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Matches (${currentCandidates.size})",
                        style = tabularTextStyle(
                            MaterialTheme.typography.labelLarge.copy(
                                fontFamily = ActiveAppFontFamily,
                                fontWeight = FontWeight.ExtraBold
                            )
                        ),
                        color = colorScheme.primary
                    )
                    Surface(
                        onClick = {
                            candidateResults = null
                            isSearchInputActive = false
                        },
                        shape = ExpressivePillShape,
                        color = colorScheme.surfaceContainerHigh,
                        modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Show Lyrics",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = ActiveAppFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = colorScheme.onSurface
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                if (currentCandidates.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        ExpressiveIconBadge(
                            imageVector = Icons.Default.SearchOff,
                            contentDescription = null,
                            containerColor = colorScheme.surfaceContainerHigh,
                            contentColor = colorScheme.onSurfaceVariant,
                            shape = ExpressiveSoftBurstShape,
                            size = 48.dp,
                            iconSize = 22.dp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No matches for '$searchQuery'",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = ActiveAppFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Try searching with song title or artist above",
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                    ) {
                        ExpressiveSegmentedGroup {
                            currentCandidates.forEachIndexed { index, item ->
                                CandidateResultSegmentedItem(
                                    index = index,
                                    count = currentCandidates.size,
                                    item = item,
                                    onClick = {
                                        onApplyCandidate(item)
                                        candidateResults = null
                                    }
                                )
                            }
                        }
                    }
                }
            }
        } else if (lyrics != null && lyrics.lines.isNotEmpty()) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                itemsIndexed(lyrics.lines) { index, line ->
                    val isActive = index == activeIndex
                    val activeFontSize = (lyricsFont.activeSp * 0.80f).coerceAtLeast(17f).sp
                    val inactiveFontSize = (lyricsFont.inactiveSp * 0.82f).coerceAtLeast(13.5f).sp

                    val animatedScale by animateFloatAsState(
                        targetValue = if (isActive) 1.04f else 1.0f,
                        animationSpec = motionScheme.defaultSpatialSpec(),
                        label = "inlineLyricScale"
                    )
                    val animatedAlpha by animateFloatAsState(
                        targetValue = if (isActive) 1f else 0.42f,
                        animationSpec = motionScheme.defaultEffectsSpec(),
                        label = "inlineLyricAlpha"
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = { onSeekTo(line.timestampMs) })
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = line.text,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = if (isActive) ActiveAppItalicFontFamily else ActiveAppFontFamily,
                                fontSize = if (isActive) activeFontSize else inactiveFontSize,
                                lineHeight = if (isActive) (activeFontSize.value * 1.26f).sp else (inactiveFontSize.value * 1.3f).sp,
                                letterSpacing = if (isActive) (-0.35).sp else 0.sp
                            ),
                            color = (if (isActive) colorScheme.primary else colorScheme.onSurface).copy(alpha = animatedAlpha),
                            fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Medium,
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

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Row(
                    modifier = Modifier
                        .clip(ExpressivePillShape)
                        .background(colorScheme.primaryContainer)
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Synced unavailable • Plain text",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = ActiveAppFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = colorScheme.onPrimaryContainer
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(plainLines) { lineText ->
                        Text(
                            text = lineText,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = ActiveAppFontFamily,
                                fontSize = 15.sp,
                                lineHeight = 22.sp
                            ),
                            color = colorScheme.onSurface,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Start,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    ExpressiveIconBadge(
                        imageVector = Icons.Default.Language,
                        contentDescription = null,
                        containerColor = colorScheme.surfaceContainerHigh,
                        contentColor = colorScheme.onSurfaceVariant,
                        shape = ExpressiveSoftBurstShape,
                        size = 54.dp,
                        iconSize = 24.dp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No lyrics loaded",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = ActiveAppFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "Tap search above to pick a candidate",
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun OffsetPillAction(
    label: String,
    color: Color,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    Box(
        modifier = Modifier
            .expressivePressScale(pressed = isPressed, pressedScale = 0.9f)
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(ExpressivePillShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = color.copy(alpha = 0.25f)),
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = tabularTextStyle(
                MaterialTheme.typography.labelMedium.copy(
                    fontFamily = ActiveAppFontFamily,
                    fontWeight = FontWeight.ExtraBold
                )
            ),
            color = color,
            maxLines = 1
        )
    }
}

@Composable
private fun CandidateResultSegmentedItem(
    index: Int,
    count: Int,
    item: LrclibSearchResultItem,
    onClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val durationMin = item.durationSeconds / 60
    val durationSec = item.durationSeconds % 60
    val formattedDuration = String.format(Locale.US, "%d:%02d", durationMin, durationSec)

    ExpressiveSegmentedItem(
        index = index,
        count = count,
        containerColor = colorScheme.surfaceContainerHigh,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ExpressiveIconBadge(
                imageVector = if (item.isSynced) Icons.Default.Sync else Icons.Default.MusicNote,
                contentDescription = null,
                containerColor = if (item.isSynced) colorScheme.tertiaryContainer else colorScheme.surfaceContainerHighest,
                contentColor = if (item.isSynced) colorScheme.onTertiaryContainer else colorScheme.onSurfaceVariant,
                shape = if (item.isSynced) ExpressiveClover4Shape else ExpressiveSquircleShape,
                size = 38.dp,
                iconSize = 18.dp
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

                    Spacer(modifier = Modifier.width(6.dp))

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
                                    if (item.isSynced) colorScheme.tertiaryContainer
                                    else colorScheme.surfaceContainerHighest
                                )
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (item.isSynced) "Synced" else "Plain",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = ActiveAppFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 9.5.sp
                                ),
                                color = if (item.isSynced) colorScheme.onTertiaryContainer else colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                val subtitle = listOf(item.albumName, item.artistName).filter { it.isNotBlank() }.joinToString(" • ")
                if (subtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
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
