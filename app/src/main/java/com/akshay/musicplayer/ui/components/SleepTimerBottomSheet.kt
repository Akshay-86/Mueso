package com.akshay.musicplayer.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akshay.musicplayer.domain.models.TrackEntity
import com.akshay.musicplayer.ui.theme.ExpressiveCookie9Shape
import com.akshay.musicplayer.ui.theme.ExpressiveMotion
import com.akshay.musicplayer.ui.theme.ExpressivePillShape
import com.akshay.musicplayer.ui.theme.ExpressiveSoftBurstShape
import com.akshay.musicplayer.ui.theme.ExpressiveSquircleShape
import com.akshay.musicplayer.ui.theme.LocalAccentColor
import com.akshay.musicplayer.ui.theme.LocalAccentGradient
import com.akshay.musicplayer.ui.theme.LocalIsPureBlack
import com.akshay.musicplayer.ui.theme.expressivePressScale
import kotlinx.coroutines.flow.distinctUntilChanged

enum class SleepTimerMode { TIMER, AFTER_SONG, END_OF_PLAYLIST }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepTimerBottomSheet(
    tracks: List<TrackEntity>,
    currentTrackId: Long?,
    activeSleepMode: SleepTimerMode?,
    activeTimerMinutes: Int?,
    activeSleepSongId: Long?,
    isPlaylistContext: Boolean = false,
    isDarkMode: Boolean = true,
    onSetTimer: (minutes: Int) -> Unit,
    onSetAfterSong: (trackId: Long) -> Unit,
    onSetEndOfPlaylist: () -> Unit,
    onCancelTimer: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)
    val accentColor = LocalAccentColor.current
    val accentGradient = LocalAccentGradient.current
    val onAccent = if (accentColor.luminance() > 0.45f) Color(0xFF101014) else Color.White

    val isPureBlack = LocalIsPureBlack.current
    val sheetBg = when {
        isPureBlack -> Color(0xFF0A0A0D)
        isDarkMode -> Color(0xFF15151F)
        else -> Color(0xFFFBFBFF)
    }
    val cardBg = when {
        isPureBlack -> Color(0xFF15151B)
        isDarkMode -> Color(0xFF21212E)
        else -> Color(0xFFF0F0F6)
    }
    val textPrimary = if (isDarkMode) Color.White else Color(0xFF13131A)
    val textSecondary = if (isDarkMode) Color.White.copy(alpha = 0.62f) else Color(0xFF5D5D6A)
    val closeBtnBg = if (isDarkMode) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.06f)

    var selectedTab by remember { mutableIntStateOf(0) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 40.dp, height = 4.dp)
                        .clip(ExpressivePillShape)
                        .background(if (isDarkMode) Color.White.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.20f))
                )
            }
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
                        imageVector = Icons.Default.Timer,
                        contentDescription = null,
                        containerColor = accentColor.copy(alpha = 0.18f),
                        contentColor = accentColor,
                        shape = ExpressiveSoftBurstShape,
                        size = 44.dp,
                        iconSize = 22.dp
                    )
                    Text(
                        text = "Sleep Timer",
                        color = textPrimary,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.4).sp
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

            Spacer(modifier = Modifier.height(14.dp))

            // Borderless Active Timer Hero Card
            AnimatedContent(
                targetState = activeSleepMode,
                transitionSpec = {
                    (fadeIn(animationSpec = tween(200)) + expandVertically(animationSpec = ExpressiveMotion.spatialSpring()))
                        .togetherWith(fadeOut(animationSpec = tween(160)) + shrinkVertically(animationSpec = ExpressiveMotion.spatialSpring()))
                },
                label = "ActiveTimerHeroCard"
            ) { mode ->
                if (mode != null) {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = accentColor.copy(alpha = if (isDarkMode) 0.16f else 0.12f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .offset(x = 20.dp, y = (-20).dp)
                                    .size(88.dp)
                                    .graphicsLayer { rotationZ = 14f }
                                    .clip(ExpressiveCookie9Shape)
                                    .background(accentColor.copy(alpha = 0.14f))
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Timer,
                                        contentDescription = null,
                                        tint = accentColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    val statusText = when (mode) {
                                        SleepTimerMode.TIMER -> "${activeTimerMinutes}m remaining"
                                        SleepTimerMode.AFTER_SONG -> {
                                            val songTitle = tracks.find { it.id == activeSleepSongId }?.title ?: "song"
                                            "Stops after \"$songTitle\""
                                        }
                                        SleepTimerMode.END_OF_PLAYLIST -> "Stops at end of playlist"
                                    }
                                    Text(
                                        text = statusText,
                                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                        color = accentColor,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }

                                if (mode == SleepTimerMode.TIMER) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        QuickExtensionPill(
                                            label = "+5 min",
                                            accentColor = accentColor,
                                            onAccent = onAccent,
                                            onClick = { onSetTimer((activeTimerMinutes ?: 0) + 5) }
                                        )
                                        QuickExtensionPill(
                                            label = "+15 min",
                                            accentColor = accentColor,
                                            onAccent = onAccent,
                                            onClick = { onSetTimer((activeTimerMinutes ?: 0) + 15) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Borderless Tonal Tab Row with Spring Morph
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(cardBg)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val tabs = listOf(
                    Triple("Timer", Icons.Default.AccessTime, 0),
                    Triple("After Song", Icons.Default.MusicNote, 1),
                    Triple("End of List", Icons.AutoMirrored.Filled.PlaylistPlay, 2)
                )
                tabs.forEach { (label, icon, index) ->
                    val isTabSelected = selectedTab == index
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val tabBg by animateColorAsState(
                        targetValue = if (isTabSelected) accentColor else Color.Transparent,
                        animationSpec = ExpressiveMotion.effectsSpring(),
                        label = "tabBg_$index"
                    )
                    val tabInk by animateColorAsState(
                        targetValue = if (isTabSelected) onAccent else textSecondary,
                        animationSpec = ExpressiveMotion.effectsSpring(),
                        label = "tabInk_$index"
                    )
                    val tabCorner by animateDpAsState(
                        targetValue = if (isTabSelected) 16.dp else 12.dp,
                        animationSpec = ExpressiveMotion.spatialSpring(),
                        label = "tabCorner_$index"
                    )

                    Surface(
                        onClick = { selectedTab = index },
                        interactionSource = interactionSource,
                        shape = RoundedCornerShape(tabCorner),
                        color = tabBg,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .expressivePressScale(pressed = isPressed, pressedScale = 0.94f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = tabInk,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = label,
                                fontSize = 11.5.sp,
                                fontWeight = if (isTabSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = tabInk,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Tab Content
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    if (targetState > initialState) {
                        (slideInHorizontally(animationSpec = ExpressiveMotion.spatialSpring()) { width -> width / 3 } + fadeIn())
                            .togetherWith(slideOutHorizontally(animationSpec = ExpressiveMotion.spatialSpring()) { width -> -width / 3 } + fadeOut())
                    } else {
                        (slideInHorizontally(animationSpec = ExpressiveMotion.spatialSpring()) { width -> -width / 3 } + fadeIn())
                            .togetherWith(slideOutHorizontally(animationSpec = ExpressiveMotion.spatialSpring()) { width -> width / 3 } + fadeOut())
                    }
                },
                label = "SleepTimerTabContent"
            ) { tabIndex ->
                when (tabIndex) {
                    0 -> TimerTab(
                        activeMinutes = if (activeSleepMode == SleepTimerMode.TIMER) activeTimerMinutes else null,
                        accentColor = accentColor,
                        onAccent = onAccent,
                        cardBg = cardBg,
                        isDarkMode = isDarkMode,
                        onSelect = onSetTimer
                    )
                    1 -> AfterSongTab(
                        tracks = tracks,
                        currentTrackId = currentTrackId,
                        activeSongId = if (activeSleepMode == SleepTimerMode.AFTER_SONG) activeSleepSongId else null,
                        accentColor = accentColor,
                        cardBg = cardBg,
                        isDarkMode = isDarkMode,
                        onSelect = onSetAfterSong
                    )
                    2 -> EndOfPlaylistTab(
                        isActive = activeSleepMode == SleepTimerMode.END_OF_PLAYLIST,
                        isPlaylistContext = isPlaylistContext,
                        accentColor = accentColor,
                        onAccent = onAccent,
                        accentGradient = accentGradient,
                        isDarkMode = isDarkMode,
                        onSet = onSetEndOfPlaylist
                    )
                }
            }

            // Cancel button
            AnimatedVisibility(
                visible = activeSleepMode != null,
                enter = fadeIn(animationSpec = tween(200)) + expandVertically(animationSpec = ExpressiveMotion.spatialSpring()),
                exit = fadeOut(animationSpec = tween(160)) + shrinkVertically(animationSpec = ExpressiveMotion.spatialSpring())
            ) {
                Column {
                    Spacer(modifier = Modifier.height(14.dp))
                    TextButton(
                        onClick = onCancelTimer,
                        shape = ExpressivePillShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(
                            Icons.Default.Cancel,
                            contentDescription = null,
                            tint = Color(0xFFFF6B6B),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Cancel Sleep Timer",
                            color = Color(0xFFFF6B6B),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickExtensionPill(
    label: String,
    accentColor: Color,
    onAccent: Color,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = ExpressivePillShape,
        color = accentColor,
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .expressivePressScale(pressed = isPressed, pressedScale = 0.92f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                tint = onAccent,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = onAccent,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun PresetCard(
    minutes: Int,
    isActive: Boolean,
    accentColor: Color,
    onAccent: Color,
    cardBg: Color,
    isDarkMode: Boolean,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val bgColor by animateColorAsState(
        targetValue = if (isActive) accentColor else cardBg,
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "PresetBgColor_$minutes"
    )
    val corner by animateDpAsState(
        targetValue = if (isActive) 24.dp else 18.dp,
        animationSpec = ExpressiveMotion.spatialSpring(),
        label = "PresetCorner_$minutes"
    )
    val textColor by animateColorAsState(
        targetValue = if (isActive) onAccent else (if (isDarkMode) Color.White else Color(0xFF13131A)),
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "PresetTextColor_$minutes"
    )
    val subTextColor = if (isActive) onAccent.copy(alpha = 0.80f)
    else (if (isDarkMode) Color.White.copy(alpha = 0.50f) else Color(0xFF5D5D6A))

    Box(
        modifier = modifier
            .heightIn(min = 74.dp)
            .expressivePressScale(pressed = isPressed, pressedScale = 0.92f)
            .clip(RoundedCornerShape(corner))
            .background(bgColor)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { onSelect(minutes) }
            )
            .padding(vertical = 14.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AnimatedContent(
                    targetState = isActive,
                    transitionSpec = {
                        (scaleIn(ExpressiveMotion.spatialSpring()) + fadeIn())
                            .togetherWith(scaleOut(targetScale = 0.5f) + fadeOut())
                    },
                    label = "PresetIcon_$minutes"
                ) { active ->
                    if (active) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = onAccent,
                            modifier = Modifier.size(13.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.AccessTime,
                            contentDescription = null,
                            tint = subTextColor,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                Text(
                    text = "min",
                    color = subTextColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "$minutes",
                style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                color = textColor,
                fontSize = 25.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun TimerTab(
    activeMinutes: Int?,
    accentColor: Color,
    onAccent: Color,
    cardBg: Color,
    isDarkMode: Boolean = true,
    onSelect: (Int) -> Unit
) {
    val presets = listOf(5, 10, 15, 30, 45, 60)
    var showCustomPicker by remember { mutableStateOf(false) }
    var customHours by remember { mutableIntStateOf(0) }
    var customMinutes by remember { mutableIntStateOf(15) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            "Stop playing after",
            color = if (isDarkMode) Color.White.copy(alpha = 0.62f) else Color(0xFF5D5D6A),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        // Preset grid: 2 rows of 3
        for (row in presets.chunked(3)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                row.forEach { minutes ->
                    PresetCard(
                        minutes = minutes,
                        isActive = activeMinutes == minutes,
                        accentColor = accentColor,
                        onAccent = onAccent,
                        cardBg = cardBg,
                        isDarkMode = isDarkMode,
                        onSelect = onSelect,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Divider with "or" label
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                color = if (isDarkMode) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)
            )
            Text(
                "or set custom",
                color = if (isDarkMode) Color.White.copy(alpha = 0.45f) else Color(0xFF6E6E73),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            HorizontalDivider(
                modifier = Modifier.weight(1f),
                color = if (isDarkMode) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Custom time picker
        AnimatedContent(
            targetState = showCustomPicker,
            transitionSpec = {
                (fadeIn(animationSpec = tween(200)) + expandVertically(ExpressiveMotion.spatialSpring()))
                    .togetherWith(fadeOut(animationSpec = tween(150)) + shrinkVertically(ExpressiveMotion.spatialSpring()))
            },
            label = "CustomPickerAnim"
        ) { isExpanded ->
            if (!isExpanded) {
                val customInteraction = remember { MutableInteractionSource() }
                val isCustomPressed by customInteraction.collectIsPressedAsState()

                Surface(
                    onClick = { showCustomPicker = true },
                    interactionSource = customInteraction,
                    shape = RoundedCornerShape(16.dp),
                    color = cardBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .expressivePressScale(pressed = isCustomPressed, pressedScale = 0.96f)
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 14.dp, horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            Icons.Default.Timer,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "Custom Time",
                            color = if (isDarkMode) Color.White else Color(0xFF13131A),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(cardBg)
                        .padding(vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ScrollWheelPicker(
                            items = (0..12).toList(),
                            selectedIndex = customHours,
                            onSelectedChange = { customHours = it },
                            label = "hr",
                            accentColor = accentColor,
                            isDarkMode = isDarkMode,
                            modifier = Modifier.width(82.dp)
                        )

                        Text(
                            ":",
                            color = if (isDarkMode) Color.White.copy(alpha = 0.5f) else Color(0xFF13131A),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )

                        ScrollWheelPicker(
                            items = (0..59).toList(),
                            selectedIndex = customMinutes,
                            onSelectedChange = { customMinutes = it },
                            label = "min",
                            accentColor = accentColor,
                            isDarkMode = isDarkMode,
                            modifier = Modifier.width(82.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    val totalMinutes = customHours * 60 + customMinutes
                    Button(
                        onClick = { if (totalMinutes > 0) onSelect(totalMinutes) },
                        enabled = totalMinutes > 0,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor,
                            contentColor = onAccent,
                            disabledContainerColor = if (isDarkMode) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f)
                        ),
                        shape = ExpressivePillShape,
                        modifier = Modifier
                            .fillMaxWidth(0.65f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            if (totalMinutes > 0) {
                                val h = totalMinutes / 60
                                val m = totalMinutes % 60
                                when {
                                    h > 0 && m > 0 -> "Set ${h}h ${m}m"
                                    h > 0 -> "Set ${h}h"
                                    else -> "Set ${m}m"
                                }
                            } else "Select time",
                            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScrollWheelPicker(
    items: List<Int>,
    selectedIndex: Int,
    onSelectedChange: (Int) -> Unit,
    label: String,
    accentColor: Color,
    isDarkMode: Boolean = true,
    modifier: Modifier = Modifier
) {
    val visibleItems = 3
    val itemHeight = 40.dp
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = selectedIndex)

    LaunchedEffect(listState) {
        snapshotFlow {
            listState.firstVisibleItemIndex + if (listState.firstVisibleItemScrollOffset > itemHeight.value * 0.5f) 1 else 0
        }
            .distinctUntilChanged()
            .collect { centerIndex ->
                val clampedIndex = centerIndex.coerceIn(0, items.size - 1)
                onSelectedChange(clampedIndex)
            }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            label,
            color = if (isDarkMode) Color.White.copy(alpha = 0.50f) else Color(0xFF5D5D6A),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))

        Box(
            modifier = Modifier.height(itemHeight * visibleItems),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(itemHeight)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.16f))
            )

            LazyColumn(
                state = listState,
                modifier = Modifier.height(itemHeight * visibleItems)
            ) {
                item {
                    Spacer(modifier = Modifier.height(itemHeight))
                }
                items(items.size) { index ->
                    val isSelected = index == selectedIndex
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(itemHeight),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "%02d".format(items[index]),
                            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                            color = if (isSelected) accentColor else (if (isDarkMode) Color.White.copy(alpha = 0.35f) else Color.Black.copy(alpha = 0.35f)),
                            fontSize = if (isSelected) 26.sp else 18.sp,
                            fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                item {
                    Spacer(modifier = Modifier.height(itemHeight))
                }
            }
        }
    }
}

@Composable
private fun AfterSongTab(
    tracks: List<TrackEntity>,
    currentTrackId: Long?,
    activeSongId: Long?,
    accentColor: Color,
    cardBg: Color,
    isDarkMode: Boolean = true,
    onSelect: (Long) -> Unit
) {
    Column {
        Text(
            "Stop after this song finishes",
            color = if (isDarkMode) Color.White.copy(alpha = 0.62f) else Color(0xFF5D5D6A),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))

        val currentIndex = tracks.indexOfFirst { it.id == currentTrackId }.coerceAtLeast(0)
        val relevantTracks = tracks.subList(currentIndex, tracks.size)

        LazyColumn(
            modifier = Modifier.height(280.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            itemsIndexed(relevantTracks) { _, track ->
                val isSelected = track.id == activeSongId
                val isCurrent = track.id == currentTrackId

                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .expressivePressScale(pressed = isPressed, pressedScale = 0.97f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (isSelected) accentColor.copy(alpha = 0.18f) else cardBg)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = { onSelect(track.id) }
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(ExpressiveSquircleShape)
                            .background(
                                when {
                                    isSelected -> accentColor.copy(alpha = 0.28f)
                                    isCurrent -> if (isDarkMode) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
                                    else -> if (isDarkMode) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.05f)
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedContent(
                            targetState = isSelected,
                            transitionSpec = {
                                (scaleIn(ExpressiveMotion.spatialSpring()) + fadeIn())
                                    .togetherWith(scaleOut(targetScale = 0.5f) + fadeOut())
                            },
                            label = "AfterSongIcon_${track.id}"
                        ) { selected ->
                            if (selected) {
                                Icon(
                                    Icons.Default.StopCircle,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            } else {
                                Icon(
                                    Icons.Default.MusicNote,
                                    contentDescription = null,
                                    tint = if (isCurrent) (if (isDarkMode) Color.White else Color(0xFF13131A))
                                    else (if (isDarkMode) Color.White.copy(alpha = 0.52f) else Color(0xFF5D5D6A)),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            track.title,
                            color = when {
                                isSelected -> accentColor
                                isCurrent -> if (isDarkMode) Color.White else Color(0xFF13131A)
                                else -> if (isDarkMode) Color.White.copy(alpha = 0.90f) else Color(0xFF13131A)
                            },
                            fontSize = 14.sp,
                            fontWeight = if (isSelected || isCurrent) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            track.artist,
                            color = if (isDarkMode) Color.White.copy(alpha = 0.56f) else Color(0xFF5D5D6A),
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (isCurrent) {
                        EqualizerBarsAnimation(color = accentColor)
                    } else if (isSelected) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EqualizerBarsAnimation(
    color: Color,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "eqAnim")
    val height1 by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            tween(400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "h1"
    )
    val height2 by infiniteTransition.animateFloat(
        initialValue = 0.8f,
        targetValue = 0.2f,
        animationSpec = infiniteRepeatable(
            tween(550, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "h2"
    )
    val height3 by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            tween(450, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "h3"
    )

    Row(
        modifier = modifier.size(width = 18.dp, height = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(height1)
                .clip(RoundedCornerShape(1.dp))
                .background(color)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(height2)
                .clip(RoundedCornerShape(1.dp))
                .background(color)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(height3)
                .clip(RoundedCornerShape(1.dp))
                .background(color)
        )
    }
}

@Composable
private fun EndOfPlaylistTab(
    isActive: Boolean,
    isPlaylistContext: Boolean,
    accentColor: Color,
    onAccent: Color,
    accentGradient: Brush,
    isDarkMode: Boolean = true,
    onSet: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ExpressiveIconBadge(
            imageVector = Icons.AutoMirrored.Filled.PlaylistPlay,
            contentDescription = null,
            containerColor = if (isActive) accentColor.copy(alpha = 0.22f)
            else if (isDarkMode) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f),
            contentColor = if (isActive) accentColor
            else if (!isPlaylistContext) (if (isDarkMode) Color.White.copy(alpha = 0.28f) else Color.Black.copy(alpha = 0.28f))
            else (if (isDarkMode) Color.White.copy(alpha = 0.72f) else Color(0xFF5D5D6A)),
            shape = ExpressiveCookie9Shape,
            size = 64.dp,
            iconSize = 32.dp
        )

        Text(
            text = when {
                !isPlaylistContext -> "Only available when playing a playlist\n(Radio mode has continuous suggestions)"
                isActive -> "Will stop at end of playlist"
                else -> "Stop playback when the current playlist ends"
            },
            color = if (!isPlaylistContext) (if (isDarkMode) Color.White.copy(alpha = 0.50f) else Color(0xFF5D5D6A))
            else (if (isDarkMode) Color.White.copy(alpha = 0.80f) else Color(0xFF13131A)),
            fontSize = 14.sp,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
        )

        Button(
            onClick = onSet,
            enabled = isPlaylistContext,
            interactionSource = interactionSource,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isActive) accentColor.copy(alpha = 0.20f) else accentColor,
                contentColor = if (isActive) accentColor else onAccent,
                disabledContainerColor = if (isDarkMode) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
            ),
            shape = ExpressivePillShape,
            modifier = Modifier
                .fillMaxWidth(0.65f)
                .heightIn(min = 50.dp)
                .expressivePressScale(pressed = isPressed, pressedScale = 0.95f)
        ) {
            AnimatedContent(
                targetState = isActive,
                transitionSpec = {
                    (scaleIn(ExpressiveMotion.spatialSpring()) + fadeIn())
                        .togetherWith(scaleOut(targetScale = 0.5f) + fadeOut())
                },
                label = "EndOfPlaylistBtnContent"
            ) { active ->
                if (active) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Active", color = accentColor, fontWeight = FontWeight.ExtraBold)
                    }
                } else {
                    Text("Enable", color = onAccent, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}
