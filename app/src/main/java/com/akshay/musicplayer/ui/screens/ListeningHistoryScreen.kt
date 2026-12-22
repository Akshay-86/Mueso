package com.akshay.musicplayer.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akshay.musicplayer.data.db.ListeningHistoryEntity
import com.akshay.musicplayer.ui.components.ExpressiveIconBadge
import com.akshay.musicplayer.ui.components.SmartArtworkImage
import com.akshay.musicplayer.ui.theme.ExpressiveClover4Shape
import com.akshay.musicplayer.ui.theme.ExpressiveCookie9Shape
import com.akshay.musicplayer.ui.theme.ExpressivePillShape
import com.akshay.musicplayer.ui.theme.ExpressiveSoftBurstShape
import com.akshay.musicplayer.ui.theme.ExpressiveSquircleShape
import com.akshay.musicplayer.ui.theme.LocalAccentColor
import com.akshay.musicplayer.ui.theme.LocalIsPureBlack
import com.akshay.musicplayer.ui.theme.expressivePressScale
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class HistoryDayGroup(
    val label: String,
    val entries: List<ListeningHistoryEntity>
)

private fun historyOnAccent(accent: Color): Color =
    if (accent.luminance() > 0.45f) Color(0xFF101216) else Color.White

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListeningHistoryScreen(
    history: List<ListeningHistoryEntity>,
    isDarkMode: Boolean,
    isGuestPersonalizationEnabled: Boolean,
    onBack: () -> Unit,
    onPlayEntry: (ListeningHistoryEntity) -> Unit,
    onRemoveEntry: (Long) -> Unit,
    onClearAll: () -> Unit,
    onOpenPrivacySettings: (() -> Unit)? = null
) {
    BackHandler { onBack() }

    val accentColor = LocalAccentColor.current
    val isPureBlack = LocalIsPureBlack.current
    val cardCorner = 22.dp

    val bgColor = when {
        isPureBlack -> Color(0xFF000000)
        isDarkMode -> Color(0xFF0D0D12)
        else -> Color(0xFFF5F4F9)
    }
    val cardBg = when {
        isPureBlack -> Color(0xFF131317)
        isDarkMode -> Color(0xFF191922)
        else -> Color(0xFFFFFFFF)
    }
    val innerTonalBg = when {
        isPureBlack -> Color(0xFF1D1D24)
        isDarkMode -> Color(0xFF232330)
        else -> Color(0xFFECEAF4)
    }
    val textPrimary = if (isDarkMode) Color.White else Color(0xFF16161C)
    val textSub = if (isDarkMode) Color.White.copy(alpha = 0.62f) else Color(0xFF5D5D6B)
    val accentInk = if (!isDarkMode && accentColor.luminance() > 0.6f) Color(0xFF16161C) else accentColor
    val destructiveRed = Color(0xFFFF453A)

    var showClearConfirmDialog by remember { mutableStateOf(false) }

    val nowMs = remember(history) { System.currentTimeMillis() }
    val groupedHistory = remember(history, nowMs) {
        groupHistoryByDay(history, nowMs)
    }

    if (showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            icon = {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(ExpressiveSoftBurstShape)
                            .background(destructiveRed.copy(alpha = if (isDarkMode) 0.10f else 0.08f))
                    )
                    ExpressiveIconBadge(
                        imageVector = Icons.Default.DeleteSweep,
                        contentDescription = null,
                        containerColor = destructiveRed.copy(alpha = if (isDarkMode) 0.22f else 0.16f),
                        contentColor = destructiveRed,
                        shape = ExpressiveCookie9Shape,
                        size = 48.dp,
                        iconSize = 24.dp
                    )
                }
            },
            title = {
                Text(
                    text = "Clear Listening History?",
                    color = textPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.4).sp,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Text(
                    text = "This will permanently remove ${history.size} played track${if (history.size == 1) "" else "s"} stored on this device. Your on-device recommendations will start fresh.",
                    color = textSub,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                val confirmInteraction = remember { MutableInteractionSource() }
                val isConfirmPressed by confirmInteraction.collectIsPressedAsState()
                Button(
                    onClick = {
                        showClearConfirmDialog = false
                        onClearAll()
                    },
                    interactionSource = confirmInteraction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = destructiveRed,
                        contentColor = Color.White
                    ),
                    shape = ExpressivePillShape,
                    modifier = Modifier
                        .expressivePressScale(pressed = isConfirmPressed)
                        .heightIn(min = 48.dp)
                ) {
                    Text(
                        "Clear All",
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            },
            dismissButton = {
                val cancelInteraction = remember { MutableInteractionSource() }
                val isCancelPressed by cancelInteraction.collectIsPressedAsState()
                TextButton(
                    onClick = { showClearConfirmDialog = false },
                    interactionSource = cancelInteraction,
                    shape = ExpressivePillShape,
                    colors = ButtonDefaults.textButtonColors(contentColor = textSub),
                    modifier = Modifier
                        .expressivePressScale(pressed = isCancelPressed)
                        .heightIn(min = 48.dp)
                ) {
                    Text("Cancel", fontWeight = FontWeight.Bold)
                }
            },
            containerColor = cardBg,
            shape = RoundedCornerShape(28.dp)
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Listening History",
                            color = textPrimary,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 22.sp,
                            letterSpacing = (-0.5).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val countText = when (history.size) {
                            0 -> "No plays recorded"
                            1 -> "1 track on this device"
                            else -> "${history.size} tracks on this device"
                        }
                        Text(
                            text = countText,
                            color = textSub,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    ExpressiveIconBadge(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        containerColor = innerTonalBg,
                        contentColor = textPrimary,
                        shape = ExpressiveSquircleShape,
                        size = 40.dp,
                        iconSize = 20.dp,
                        onClick = onBack,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                },
                actions = {
                    if (history.isNotEmpty()) {
                        ExpressiveIconBadge(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = "Clear all listening history",
                            containerColor = destructiveRed.copy(alpha = if (isDarkMode) 0.18f else 0.12f),
                            contentColor = destructiveRed,
                            shape = ExpressiveCookie9Shape,
                            size = 40.dp,
                            iconSize = 20.dp,
                            onClick = { showClearConfirmDialog = true },
                            modifier = Modifier.padding(end = 6.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = bgColor)
            )
        },
        containerColor = bgColor
    ) { innerPadding ->
        if (history.isEmpty()) {
            EmptyListeningHistoryState(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 32.dp),
                isDarkMode = isDarkMode,
                accentColor = accentColor,
                accentInk = accentInk,
                cardBg = cardBg,
                innerTonalBg = innerTonalBg,
                textPrimary = textPrimary,
                textSub = textSub,
                isGuestPersonalizationEnabled = isGuestPersonalizationEnabled,
                onOpenPrivacySettings = onOpenPrivacySettings
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 120.dp)
            ) {
                item(key = "personalization_status_banner") {
                    PersonalizationStatusBanner(
                        isGuestPersonalizationEnabled = isGuestPersonalizationEnabled,
                        isDarkMode = isDarkMode,
                        accentColor = accentColor,
                        accentInk = accentInk,
                        cardBg = cardBg,
                        innerTonalBg = innerTonalBg,
                        textPrimary = textPrimary,
                        textSub = textSub,
                        onOpenPrivacySettings = onOpenPrivacySettings
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                }

                groupedHistory.forEachIndexed { groupIndex, group ->
                    item(key = "header_${group.label}") {
                        if (groupIndex > 0) {
                            Spacer(modifier = Modifier.height(22.dp))
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 6.dp, end = 6.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = group.label,
                                color = textPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.3).sp
                            )
                            Surface(
                                shape = ExpressivePillShape,
                                color = accentColor.copy(alpha = if (isDarkMode) 0.18f else 0.14f)
                            ) {
                                Text(
                                    text = "${group.entries.size}",
                                    color = accentInk,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    itemsIndexed(
                        items = group.entries,
                        key = { _, entry -> "history_${entry.id}" }
                    ) { index, entry ->
                        val isFirst = index == 0
                        val isLast = index == group.entries.lastIndex
                        val itemShape = groupedItemShape(
                            isFirst = isFirst,
                            isLast = isLast,
                            corner = cardCorner
                        )

                        Column(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(itemShape)
                                    .background(cardBg)
                            ) {
                                HistoryTrackRow(
                                    entry = entry,
                                    nowMs = nowMs,
                                    isDarkMode = isDarkMode,
                                    isPureBlack = isPureBlack,
                                    accentColor = accentColor,
                                    accentInk = accentInk,
                                    innerTonalBg = innerTonalBg,
                                    textPrimary = textPrimary,
                                    textSub = textSub,
                                    destructiveRed = destructiveRed,
                                    onPlay = { onPlayEntry(entry) },
                                    onRemove = { onRemoveEntry(entry.id) }
                                )
                            }
                            if (!isLast) {
                                Spacer(modifier = Modifier.height(2.5.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonalizationStatusBanner(
    isGuestPersonalizationEnabled: Boolean,
    isDarkMode: Boolean,
    accentColor: Color,
    accentInk: Color,
    cardBg: Color,
    innerTonalBg: Color,
    textPrimary: Color,
    textSub: Color,
    onOpenPrivacySettings: (() -> Unit)?
) {
    val bannerInteraction = remember { MutableInteractionSource() }
    val isPressed by bannerInteraction.collectIsPressedAsState()
    val bannerBg = if (isGuestPersonalizationEnabled) {
        accentColor.copy(alpha = if (isDarkMode) 0.14f else 0.10f)
    } else {
        cardBg
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onOpenPrivacySettings != null) {
                    Modifier.expressivePressScale(pressed = isPressed, pressedScale = 0.98f)
                } else {
                    Modifier
                }
            )
            .clip(RoundedCornerShape(22.dp))
            .background(bannerBg)
            .then(
                if (onOpenPrivacySettings != null) {
                    Modifier.clickable(
                        interactionSource = bannerInteraction,
                        indication = null,
                        onClick = onOpenPrivacySettings
                    )
                } else {
                    Modifier
                }
            )
    ) {
        if (isGuestPersonalizationEnabled) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 6.dp)
                    .size(72.dp)
                    .clip(ExpressiveSoftBurstShape)
                    .background(accentColor.copy(alpha = if (isDarkMode) 0.08f else 0.07f))
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ExpressiveIconBadge(
                imageVector = if (isGuestPersonalizationEnabled) Icons.Default.History else Icons.Default.Shield,
                contentDescription = null,
                containerColor = if (isGuestPersonalizationEnabled) {
                    accentColor.copy(alpha = if (isDarkMode) 0.24f else 0.18f)
                } else {
                    innerTonalBg
                },
                contentColor = if (isGuestPersonalizationEnabled) accentInk else textSub,
                shape = if (isGuestPersonalizationEnabled) ExpressiveClover4Shape else ExpressiveSquircleShape,
                size = 40.dp,
                iconSize = 20.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isGuestPersonalizationEnabled) {
                        "Guest personalization is on"
                    } else {
                        "Guest personalization is off"
                    },
                    color = textPrimary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.2).sp
                )
                Text(
                    text = if (isGuestPersonalizationEnabled) {
                        "Plays below shape your on-device picks"
                    } else {
                        "History stays on this device only"
                    },
                    color = textSub,
                    fontSize = 11.5.sp
                )
            }
            if (onOpenPrivacySettings != null) {
                Surface(
                    shape = ExpressivePillShape,
                    color = if (isGuestPersonalizationEnabled) accentColor else innerTonalBg
                ) {
                    Text(
                        text = "Privacy",
                        color = if (isGuestPersonalizationEnabled) historyOnAccent(accentColor) else textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryTrackRow(
    entry: ListeningHistoryEntity,
    nowMs: Long,
    isDarkMode: Boolean,
    isPureBlack: Boolean,
    accentColor: Color,
    accentInk: Color,
    innerTonalBg: Color,
    textPrimary: Color,
    textSub: Color,
    destructiveRed: Color,
    onPlay: () -> Unit,
    onRemove: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    val badgeBg = if (entry.isOnline) {
        accentColor.copy(alpha = if (isDarkMode) 0.18f else 0.14f)
    } else {
        innerTonalBg
    }
    val badgeTextColor = if (entry.isOnline) {
        accentInk
    } else {
        if (isDarkMode) Color.White.copy(alpha = 0.80f) else Color(0xFF454552)
    }

    val relativeTime = remember(entry.playedAtMs, nowMs) {
        formatRelativeTime(entry.playedAtMs, nowMs)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clickable(onClick = onPlay)
            .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Artwork in Expressive Squircle
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(ExpressiveSquircleShape)
                .background(innerTonalBg),
            contentAlignment = Alignment.Center
        ) {
            if (!entry.artworkUrl.isNullOrBlank()) {
                SmartArtworkImage(
                    artworkUrl = entry.artworkUrl,
                    contentDescription = entry.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = null,
                    tint = if (entry.isOnline) accentInk else textSub,
                    modifier = Modifier.size(24.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        // Track metadata
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = entry.title.ifBlank { "Untitled Track" },
                color = textPrimary,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.2).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = entry.artist.ifBlank { "Unknown Artist" },
                color = textSub,
                fontSize = 12.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = ExpressivePillShape,
                    color = badgeBg
                ) {
                    Text(
                        text = if (entry.isOnline) "Online" else "Local",
                        color = badgeTextColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }

                Text(
                    text = relativeTime,
                    color = textSub,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1
                )

                if (entry.skippedEarly) {
                    Surface(
                        shape = ExpressivePillShape,
                        color = Color(0xFFFF9F0A).copy(alpha = if (isDarkMode) 0.16f else 0.14f)
                    ) {
                        Text(
                            text = "Skipped",
                            color = if (isDarkMode) Color(0xFFFFB340) else Color(0xFFB86B00),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Trailing overflow menu (48dp touch target)
        Box {
            IconButton(
                onClick = { menuExpanded = true },
                modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "More options for ${entry.title}",
                    tint = textSub,
                    modifier = Modifier.size(20.dp)
                )
            }

            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 12.dp,
                containerColor = when {
                    isPureBlack -> Color(0xFF16161B)
                    isDarkMode -> Color(0xFF23232E)
                    else -> Color.White
                }
            ) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "Play now",
                            color = textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = accentInk,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                    onClick = {
                        menuExpanded = false
                        onPlay()
                    }
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "Remove from history",
                            color = destructiveRed,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = null,
                            tint = destructiveRed,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                    onClick = {
                        menuExpanded = false
                        onRemove()
                    }
                )
            }
        }
    }
}

@Composable
private fun EmptyListeningHistoryState(
    modifier: Modifier = Modifier,
    isDarkMode: Boolean,
    accentColor: Color,
    accentInk: Color,
    cardBg: Color,
    innerTonalBg: Color,
    textPrimary: Color,
    textSub: Color,
    isGuestPersonalizationEnabled: Boolean,
    onOpenPrivacySettings: (() -> Unit)?
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(118.dp)
                    .clip(ExpressiveSoftBurstShape)
                    .background(accentColor.copy(alpha = if (isDarkMode) 0.08f else 0.10f))
            )
            ExpressiveIconBadge(
                imageVector = Icons.Default.History,
                contentDescription = null,
                containerColor = accentColor.copy(alpha = if (isDarkMode) 0.18f else 0.14f),
                contentColor = accentInk,
                shape = ExpressiveCookie9Shape,
                size = 76.dp,
                iconSize = 36.dp
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = "No listening history yet",
            color = textPrimary,
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.5).sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Songs you play — online or local — will appear here automatically to power your on-device personalized picks.",
            color = textSub,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(22.dp))

        Surface(
            shape = ExpressivePillShape,
            color = if (isGuestPersonalizationEnabled) {
                accentColor.copy(alpha = if (isDarkMode) 0.16f else 0.12f)
            } else {
                cardBg
            }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = null,
                    tint = if (isGuestPersonalizationEnabled) accentInk else textSub,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (isGuestPersonalizationEnabled) {
                        "Guest Personalization is ON"
                    } else {
                        "Guest Personalization is OFF"
                    },
                    color = textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (onOpenPrivacySettings != null) {
            Spacer(modifier = Modifier.height(14.dp))
            val privacyInteraction = remember { MutableInteractionSource() }
            val isPrivacyPressed by privacyInteraction.collectIsPressedAsState()
            Button(
                onClick = onOpenPrivacySettings,
                interactionSource = privacyInteraction,
                shape = ExpressivePillShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = innerTonalBg,
                    contentColor = accentInk
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                modifier = Modifier
                    .expressivePressScale(pressed = isPrivacyPressed)
                    .heightIn(min = 48.dp)
            ) {
                Text(
                    text = "Manage Privacy Settings",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }
    }
}

private fun groupedItemShape(isFirst: Boolean, isLast: Boolean, corner: Dp): Shape {
    val small = 6.dp
    return RoundedCornerShape(
        topStart = if (isFirst) corner else small,
        topEnd = if (isFirst) corner else small,
        bottomStart = if (isLast) corner else small,
        bottomEnd = if (isLast) corner else small
    )
}

private fun groupHistoryByDay(
    history: List<ListeningHistoryEntity>,
    nowMs: Long
): List<HistoryDayGroup> {
    if (history.isEmpty()) return emptyList()

    val startOfToday = Calendar.getInstance().apply {
        timeInMillis = nowMs
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    val startOfYesterday = Calendar.getInstance().apply {
        timeInMillis = startOfToday
        add(Calendar.DAY_OF_YEAR, -1)
    }.timeInMillis

    val sorted = history.sortedByDescending { it.playedAtMs }
    val today = mutableListOf<ListeningHistoryEntity>()
    val yesterday = mutableListOf<ListeningHistoryEntity>()
    val earlier = mutableListOf<ListeningHistoryEntity>()

    for (entry in sorted) {
        when {
            entry.playedAtMs >= startOfToday -> today.add(entry)
            entry.playedAtMs >= startOfYesterday -> yesterday.add(entry)
            else -> earlier.add(entry)
        }
    }

    return buildList {
        if (today.isNotEmpty()) add(HistoryDayGroup("Today", today))
        if (yesterday.isNotEmpty()) add(HistoryDayGroup("Yesterday", yesterday))
        if (earlier.isNotEmpty()) add(HistoryDayGroup("Earlier", earlier))
    }
}

private fun formatRelativeTime(timestampMs: Long, nowMs: Long): String {
    if (timestampMs <= 0L) return ""
    val diffMs = (nowMs - timestampMs).coerceAtLeast(0L)
    val minuteMs = 60_000L
    val hourMs = 60L * minuteMs
    val dayMs = 24L * hourMs

    return when {
        diffMs < minuteMs -> "Just now"
        diffMs < hourMs -> "${diffMs / minuteMs}m ago"
        diffMs < dayMs -> "${diffMs / hourMs}h ago"
        else -> {
            val nowCal = Calendar.getInstance().apply { timeInMillis = nowMs }
            val itemCal = Calendar.getInstance().apply { timeInMillis = timestampMs }
            val sameYear = nowCal.get(Calendar.YEAR) == itemCal.get(Calendar.YEAR)
            val pattern = if (sameYear) "MMM d" else "MMM d, yyyy"
            SimpleDateFormat(pattern, Locale.getDefault()).format(Date(timestampMs))
        }
    }
}
