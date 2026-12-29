package com.akshay.musicplayer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.akshay.musicplayer.domain.models.TrackEntity
import com.akshay.musicplayer.ui.theme.ExpressiveCookie9Shape
import com.akshay.musicplayer.ui.theme.ExpressivePillShape
import com.akshay.musicplayer.ui.theme.ExpressiveSoftBurstShape
import com.akshay.musicplayer.ui.theme.ExpressiveSquircleShape
import com.akshay.musicplayer.ui.theme.ActiveAppFontFamily
import com.akshay.musicplayer.ui.theme.expressivePressScale
import com.akshay.musicplayer.ui.theme.tabularTextStyle

private data class QueueHolder(
    val stableId: Long,
    val track: TrackEntity
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueBottomSheet(
    tracks: List<TrackEntity>,
    currentTrackId: Long?,
    isPlaylistContext: Boolean = false,
    playlistTrackCount: Int = 0,
    isDarkMode: Boolean = true,
    onTrackClick: (Int) -> Unit,
    onMove: (from: Int, to: Int) -> Unit = { _, _ -> },
    onRemove: (Int, TrackEntity) -> Unit = { _, _ -> },
    onClearQueue: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)
    val colorScheme = MaterialTheme.colorScheme
    val sheetBg = colorScheme.surfaceContainerLow
    val cardBg = colorScheme.surfaceContainer
    val textPrimary = colorScheme.onSurface
    val textSecondary = colorScheme.onSurfaceVariant
    val accent = colorScheme.primary

    // Only show tracks AFTER the currently playing one (upcoming queue)
    val currentIndex = tracks.indexOfFirst { it.id == currentTrackId }
    val upcomingStartIndex = if (currentIndex >= 0) currentIndex + 1 else 0
    val upcomingTracks = if (upcomingStartIndex < tracks.size) {
        tracks.subList(upcomingStartIndex, tracks.size)
    } else {
        emptyList()
    }

    val currentTrack = tracks.find { it.id == currentTrackId }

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
                .padding(horizontal = 12.dp)
        ) {
            // Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    ExpressiveIconBadge(
                        imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                        contentDescription = null,
                        containerColor = colorScheme.primaryContainer,
                        contentColor = colorScheme.onPrimaryContainer,
                        shape = ExpressiveCookie9Shape,
                        size = 42.dp,
                        iconSize = 20.dp
                    )
                    Column {
                        Text(
                            text = "Playing Queue",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = ActiveAppFontFamily,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.4).sp
                            ),
                            color = textPrimary
                        )
                        Text(
                            text = "${tracks.size} tracks total",
                            style = tabularTextStyle(
                                MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = ActiveAppFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            ),
                            color = textSecondary
                        )
                    }
                }

                if (upcomingTracks.isNotEmpty()) {
                    val clearInteraction = remember { MutableInteractionSource() }
                    val isClearPressed by clearInteraction.collectIsPressedAsState()
                    Row(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .expressivePressScale(pressed = isClearPressed)
                            .clip(ExpressivePillShape)
                            .clickable(
                                interactionSource = clearInteraction,
                                indication = null,
                                onClick = onClearQueue
                            )
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(ExpressivePillShape)
                                .background(accent.copy(alpha = 0.15f))
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = "Clear Queue",
                                tint = accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Clear",
                                color = accent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            // Borderless Tonal Now Playing Hero Card with Organic Accent Backdrop
            if (currentTrack != null) {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = colorScheme.primaryContainer.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        LivingShapeBackdrop(
                            modifier = Modifier.matchParentSize(),
                            seedKey = currentTrack.id,
                            shapeCount = 3,
                            motionIntensity = 0.85f
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val currentArtUri = currentTrack.artworkUrl ?: "content://media/external/audio/albumart/${currentTrack.albumId}"
                            SmartArtworkImage(
                                artworkUrl = currentArtUri,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(ExpressiveSquircleShape),
                                contentScale = ContentScale.Crop,
                                thumbnailQuality = "Low (Fast)"
                            )

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "NOW PLAYING",
                                        color = accent,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.8.sp
                                    )
                                    EqualizerBarsAnimation(
                                        color = accent,
                                        maxHeight = 12.dp,
                                        barWidth = 2.5.dp
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = currentTrack.title,
                                    color = textPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.25).sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = currentTrack.artist,
                                    color = textSecondary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Up Next Section Header
            Text(
                text = "UP NEXT (${upcomingTracks.size})",
                style = tabularTextStyle(
                    MaterialTheme.typography.labelSmall.copy(
                        fontFamily = ActiveAppFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.9.sp
                    )
                ),
                color = textSecondary,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            )

            if (upcomingTracks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ExpressiveIconBadge(
                            imageVector = Icons.AutoMirrored.Filled.QueueMusic,
                            contentDescription = null,
                            containerColor = cardBg,
                            contentColor = textSecondary,
                            shape = ExpressiveSoftBurstShape,
                            size = 56.dp,
                            iconSize = 26.dp
                        )
                        Text(
                            "No more tracks in queue",
                            color = textSecondary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            } else {
                var nextHolderId by remember { mutableLongStateOf(1L) }
                var localUpcomingTracks by remember(upcomingTracks) {
                    mutableStateOf(
                        upcomingTracks.map { track ->
                            QueueHolder(stableId = nextHolderId++, track = track)
                        }
                    )
                }
                var draggedHolderId by remember { mutableStateOf<Long?>(null) }
                var initialDragLocalIndex by remember { mutableStateOf<Int?>(null) }
                var draggedIndex by remember { mutableStateOf<Int?>(null) }
                var dragOffset by remember { mutableFloatStateOf(0f) }
                val itemHeightPx = with(LocalDensity.current) { 68.dp.toPx() }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    contentPadding = PaddingValues(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(2.5.dp)
                ) {
                    itemsIndexed(localUpcomingTracks, key = { _, holder -> holder.stableId }) { localIndex, holder ->
                        val track = holder.track
                        val isDragging = draggedHolderId == holder.stableId
                        val globalIndex = upcomingStartIndex + localIndex
                        val itemShape = expressiveSegmentedShape(localIndex, localUpcomingTracks.size)

                        Column(
                            modifier = Modifier.animateItem()
                        ) {
                            QueueTrackItem(
                                indexNumber = localIndex + 1,
                                track = track,
                                isPlaying = false,
                                isDragging = isDragging,
                                dragOffsetY = if (isDragging) dragOffset else 0f,
                                shape = itemShape,
                                rowBg = cardBg,
                                onClick = { onTrackClick(globalIndex) },
                                onRemove = {
                                    val list = localUpcomingTracks.toMutableList()
                                    val removeIdx = list.indexOfFirst { it.stableId == holder.stableId }
                                    if (removeIdx != -1) {
                                        val removed = list.removeAt(removeIdx)
                                        localUpcomingTracks = list
                                        onRemove(upcomingStartIndex + removeIdx, removed.track)
                                    }
                                },
                                dragModifier = Modifier.pointerInput(holder.stableId) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = {
                                            val curIdx = localUpcomingTracks.indexOfFirst { it.stableId == holder.stableId }
                                            if (curIdx != -1) {
                                                initialDragLocalIndex = curIdx
                                                draggedIndex = curIdx
                                                draggedHolderId = holder.stableId
                                                dragOffset = 0f
                                                android.util.Log.d("MUESO_DRAG", "[Queue] Started dragging '${track.title}' from local index $curIdx (global ${upcomingStartIndex + curIdx})")
                                            }
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            dragOffset += dragAmount.y

                                            var current = draggedIndex ?: return@detectDragGesturesAfterLongPress

                                            while (dragOffset > itemHeightPx * 0.5f && current < localUpcomingTracks.size - 1) {
                                                val next = current + 1
                                                val list = localUpcomingTracks.toMutableList()
                                                val item = list.removeAt(current)
                                                list.add(next, item)
                                                localUpcomingTracks = list
                                                current = next
                                                draggedIndex = next
                                                dragOffset -= itemHeightPx
                                                android.util.Log.d("MUESO_DRAG", "[Queue] Locally moved '${track.title}' DOWN to index $next")
                                            }
                                            while (dragOffset < -itemHeightPx * 0.5f && current > 0) {
                                                val prev = current - 1
                                                val list = localUpcomingTracks.toMutableList()
                                                val item = list.removeAt(current)
                                                list.add(prev, item)
                                                localUpcomingTracks = list
                                                current = prev
                                                draggedIndex = prev
                                                dragOffset += itemHeightPx
                                                android.util.Log.d("MUESO_DRAG", "[Queue] Locally moved '${track.title}' UP to index $prev")
                                            }
                                        },
                                        onDragEnd = {
                                            val startLocal = initialDragLocalIndex
                                            val endLocal = draggedIndex
                                            if (startLocal != null && endLocal != null && startLocal != endLocal) {
                                                val globalFrom = upcomingStartIndex + startLocal
                                                val globalTo = upcomingStartIndex + endLocal
                                                onMove(globalFrom, globalTo)
                                                android.util.Log.d("MUESO_DRAG", "[Queue] Drag finished! Committed queue move from global index $globalFrom -> $globalTo")
                                            }
                                            draggedIndex = null
                                            draggedHolderId = null
                                            initialDragLocalIndex = null
                                            dragOffset = 0f
                                        },
                                        onDragCancel = {
                                            val startLocal = initialDragLocalIndex
                                            val endLocal = draggedIndex
                                            if (startLocal != null && endLocal != null && startLocal != endLocal) {
                                                val globalFrom = upcomingStartIndex + startLocal
                                                val globalTo = upcomingStartIndex + endLocal
                                                onMove(globalFrom, globalTo)
                                                android.util.Log.d("MUESO_DRAG", "[Queue] Drag end/cancel! Committed queue move from global index $globalFrom -> $globalTo")
                                            }
                                            draggedIndex = null
                                            draggedHolderId = null
                                            initialDragLocalIndex = null
                                            dragOffset = 0f
                                        }
                                    )
                                }
                            )

                            // Divider after the last song of playlist
                            if (isPlaylistContext && playlistTrackCount > 0 && globalIndex == playlistTrackCount - 1) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp, horizontal = 6.dp)
                                        .clip(ExpressivePillShape)
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    colorScheme.primaryContainer,
                                                    colorScheme.tertiaryContainer
                                                )
                                            )
                                        )
                                        .padding(vertical = 10.dp, horizontal = 14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "END OF PLAYLIST  •  RADIO RECOMMENDATIONS NEXT",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = ActiveAppFontFamily,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.7.sp
                                        ),
                                        color = colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QueueTrackItem(
    indexNumber: Int,
    track: TrackEntity,
    isPlaying: Boolean,
    isDragging: Boolean,
    dragOffsetY: Float,
    shape: Shape,
    rowBg: Color,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    dragModifier: Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val bgColor = when {
        isDragging -> colorScheme.surfaceContainerHighest
        isPlaying -> colorScheme.primaryContainer.copy(alpha = 0.72f)
        else -> rowBg
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(if (isDragging) 1f else 0f)
            .graphicsLayer {
                translationY = dragOffsetY
                scaleX = if (isDragging) 1.02f else 1f
                scaleY = if (isDragging) 1.02f else 1f
                shadowElevation = if (isDragging) 10f else 0f
            }
            .clip(shape)
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(start = 12.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "$indexNumber",
            style = tabularTextStyle(
                MaterialTheme.typography.labelSmall.copy(
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            ),
            color = colorScheme.onSurfaceVariant,
            modifier = Modifier.width(18.dp)
        )

        val artModel = track.artworkUrl ?: "content://media/external/audio/albumart/${track.albumId}"
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(ExpressiveSquircleShape)
                .background(colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center
        ) {
            SmartArtworkImage(
                artworkUrl = artModel,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                thumbnailQuality = "Low (Fast)"
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = track.artist,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 12.sp
                ),
                color = colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        val minutes = (track.duration / 1000) / 60
        val seconds = (track.duration / 1000) % 60
        Text(
            text = "%d:%02d".format(minutes, seconds),
            style = tabularTextStyle(
                MaterialTheme.typography.labelSmall.copy(
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            ),
            color = colorScheme.onSurfaceVariant
        )

        // Dedicated Reorder Handle (48dp touch target)
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(ExpressiveSquircleShape)
                .then(dragModifier),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.DragHandle,
                contentDescription = "Reorder",
                tint = colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }

        // Remove from Queue Button (48dp touch target)
        Box(
            modifier = Modifier
                .size(48.dp)
                .clickable { onRemove() },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(ExpressiveSquircleShape)
                    .background(colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Remove from Queue",
                    tint = colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
