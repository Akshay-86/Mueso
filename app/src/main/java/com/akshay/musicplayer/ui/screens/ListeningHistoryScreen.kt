package com.akshay.musicplayer.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akshay.musicplayer.data.db.ListeningHistoryEntity
import com.akshay.musicplayer.ui.components.SmartArtworkImage
import com.akshay.musicplayer.ui.theme.LocalAccentColor
import com.akshay.musicplayer.ui.theme.LocalCornerRadius
import com.akshay.musicplayer.ui.theme.LocalIsPureBlack
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class HistoryDayGroup(
    val label: String,
    val entries: List<ListeningHistoryEntity>
)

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
    val cardCorner = LocalCornerRadius.current.radiusDp

    val bgColor = when {
        isPureBlack -> Color(0xFF000000)
        isDarkMode -> Color(0xFF0C0C0E)
        else -> Color(0xFFF2F2F7)
    }
    val cardBg = when {
        isPureBlack -> Color(0xFF0D0D0D)
        isDarkMode -> Color(0xFF18181A)
        else -> Color(0xFFFFFFFF)
    }
    val textPrimary = if (isDarkMode) Color.White else Color(0xFF1D1D1F)
    val textSub = if (isDarkMode) Color.White.copy(alpha = 0.60f) else Color(0xFF6E6E73)
    val dividerColor = when {
        isPureBlack -> Color.White.copy(alpha = 0.06f)
        isDarkMode -> Color.White.copy(alpha = 0.08f)
        else -> Color.Black.copy(alpha = 0.06f)
    }
    val destructiveRed = Color(0xFFFF453A)

    var showClearConfirmDialog by remember { mutableStateOf(false) }

    val nowMs = remember(history) { System.currentTimeMillis() }
    val groupedHistory = remember(history, nowMs) {
        groupHistoryByDay(history, nowMs)
    }

    if (showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            title = {
                Text(
                    text = "Clear Listening History?",
                    color = textPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "This will permanently remove ${history.size} played track${if (history.size == 1) "" else "s"} stored on this device. Your on-device recommendations will start fresh.",
                    color = textSub,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirmDialog = false
                        onClearAll()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = destructiveRed),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Clear All", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmDialog = false }) {
                    Text("Cancel", color = textSub)
                }
            },
            containerColor = cardBg,
            shape = RoundedCornerShape(20.dp)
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
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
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
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = textPrimary
                        )
                    }
                },
                actions = {
                    if (history.isNotEmpty()) {
                        IconButton(
                            onClick = { showClearConfirmDialog = true },
                            modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = "Clear all listening history",
                                tint = destructiveRed
                            )
                        }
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
                isPureBlack = isPureBlack,
                accentColor = accentColor,
                cardBg = cardBg,
                cardCorner = cardCorner,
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
                contentPadding = PaddingValues(top = 6.dp, bottom = 120.dp)
            ) {
                item(key = "personalization_status_banner") {
                    PersonalizationStatusBanner(
                        isGuestPersonalizationEnabled = isGuestPersonalizationEnabled,
                        isDarkMode = isDarkMode,
                        isPureBlack = isPureBlack,
                        accentColor = accentColor,
                        cardBg = cardBg,
                        cardCorner = cardCorner,
                        textPrimary = textPrimary,
                        textSub = textSub,
                        onOpenPrivacySettings = onOpenPrivacySettings
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                }

                groupedHistory.forEachIndexed { groupIndex, group ->
                    item(key = "header_${group.label}") {
                        if (groupIndex > 0) {
                            Spacer(modifier = Modifier.height(18.dp))
                        }
                        Text(
                            text = group.label.uppercase(Locale.getDefault()),
                            color = accentColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
                        )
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

                        Column(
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
                                textPrimary = textPrimary,
                                textSub = textSub,
                                destructiveRed = destructiveRed,
                                onPlay = { onPlayEntry(entry) },
                                onRemove = { onRemoveEntry(entry.id) }
                            )
                            if (!isLast) {
                                HorizontalDivider(
                                    color = dividerColor,
                                    modifier = Modifier.padding(start = 78.dp, end = 16.dp)
                                )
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
    isPureBlack: Boolean,
    accentColor: Color,
    cardBg: Color,
    cardCorner: Dp,
    textPrimary: Color,
    textSub: Color,
    onOpenPrivacySettings: (() -> Unit)?
) {
    val borderColor = when {
        isGuestPersonalizationEnabled -> accentColor.copy(alpha = if (isDarkMode) 0.30f else 0.25f)
        isPureBlack -> Color.White.copy(alpha = 0.08f)
        isDarkMode -> Color.White.copy(alpha = 0.10f)
        else -> Color.Black.copy(alpha = 0.07f)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(cardCorner))
            .background(cardBg)
            .border(width = 1.dp, color = borderColor, shape = RoundedCornerShape(cardCorner))
            .then(
                if (onOpenPrivacySettings != null) {
                    Modifier.clickable(onClick = onOpenPrivacySettings)
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(if (isGuestPersonalizationEnabled) accentColor else textSub.copy(alpha = 0.5f))
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (isGuestPersonalizationEnabled) {
                    "Guest personalization is on"
                } else {
                    "Guest personalization is off"
                },
                color = textPrimary,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = if (isGuestPersonalizationEnabled) {
                    "Plays below shape your on-device picks"
                } else {
                    "History stays on this device only"
                },
                color = textSub,
                fontSize = 11.sp
            )
        }
        if (onOpenPrivacySettings != null) {
            Text(
                text = "Privacy",
                color = accentColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )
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
    textPrimary: Color,
    textSub: Color,
    destructiveRed: Color,
    onPlay: () -> Unit,
    onRemove: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    val fallbackArtBg = when {
        isPureBlack -> Color(0xFF1A1A1A)
        isDarkMode -> Color(0xFF26262A)
        else -> Color(0xFFE9E9EE)
    }

    val badgeBg = if (entry.isOnline) {
        accentColor.copy(alpha = if (isDarkMode) 0.18f else 0.12f)
    } else {
        if (isDarkMode) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.07f)
    }
    val badgeTextColor = if (entry.isOnline) {
        accentColor
    } else {
        if (isDarkMode) Color.White.copy(alpha = 0.78f) else Color(0xFF48484A)
    }

    val relativeTime = remember(entry.playedAtMs, nowMs) {
        formatRelativeTime(entry.playedAtMs, nowMs)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clickable(onClick = onPlay)
            .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Artwork
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(fallbackArtBg),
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
                    tint = if (entry.isOnline) accentColor.copy(alpha = 0.85f) else textSub,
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
                fontWeight = FontWeight.SemiBold,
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
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = badgeBg
                ) {
                    Text(
                        text = if (entry.isOnline) "Online" else "Local",
                        color = badgeTextColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                Text(
                    text = "•",
                    color = textSub.copy(alpha = 0.6f),
                    fontSize = 10.sp
                )

                Text(
                    text = relativeTime,
                    color = textSub,
                    fontSize = 11.sp,
                    maxLines = 1
                )

                if (entry.skippedEarly) {
                    Text(
                        text = "•",
                        color = textSub.copy(alpha = 0.6f),
                        fontSize = 10.sp
                    )
                    Text(
                        text = "Skipped",
                        color = Color(0xFFFF9F0A).copy(alpha = if (isDarkMode) 0.9f else 0.85f),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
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
                containerColor = when {
                    isPureBlack -> Color(0xFF141414)
                    isDarkMode -> Color(0xFF222226)
                    else -> Color.White
                }
            ) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "Play now",
                            color = textPrimary,
                            fontSize = 14.sp
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                    },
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
                            fontSize = 14.sp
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
    isPureBlack: Boolean,
    accentColor: Color,
    cardBg: Color,
    cardCorner: Dp,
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
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = if (isDarkMode) 0.16f else 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.History,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(34.dp)
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "No listening history yet",
            color = textPrimary,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Songs you play — online or local — will appear here automatically to power your on-device personalized picks.",
            color = textSub,
            fontSize = 13.5.sp,
            lineHeight = 20.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(20.dp))

        val statusBorder = when {
            isGuestPersonalizationEnabled -> accentColor.copy(alpha = 0.35f)
            isPureBlack -> Color.White.copy(alpha = 0.09f)
            isDarkMode -> Color.White.copy(alpha = 0.10f)
            else -> Color.Black.copy(alpha = 0.08f)
        }

        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(cardCorner))
                .background(cardBg)
                .border(1.dp, statusBorder, RoundedCornerShape(cardCorner))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (isGuestPersonalizationEnabled) accentColor else textSub.copy(alpha = 0.5f))
            )
            Text(
                text = if (isGuestPersonalizationEnabled) {
                    "Guest Personalization is ON"
                } else {
                    "Guest Personalization is OFF"
                },
                color = textPrimary,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (onOpenPrivacySettings != null) {
            Spacer(modifier = Modifier.height(12.dp))
            TextButton(
                onClick = onOpenPrivacySettings,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(
                    text = "Manage Privacy Settings",
                    color = accentColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

private fun groupedItemShape(isFirst: Boolean, isLast: Boolean, corner: Dp): Shape {
    val small = 0.dp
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
