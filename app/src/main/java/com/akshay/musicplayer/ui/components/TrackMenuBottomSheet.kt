package com.akshay.musicplayer.ui.components

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akshay.musicplayer.domain.models.TrackEntity
import com.akshay.musicplayer.ui.theme.ExpressiveClover4Shape
import com.akshay.musicplayer.ui.theme.ExpressiveCookie12Shape
import com.akshay.musicplayer.ui.theme.ExpressiveCookie9Shape
import com.akshay.musicplayer.ui.theme.ExpressivePillShape
import com.akshay.musicplayer.ui.theme.ExpressiveSoftBurstShape
import com.akshay.musicplayer.ui.theme.ExpressiveSquircleShape
import com.akshay.musicplayer.ui.theme.LocalAccentColor
import com.akshay.musicplayer.ui.theme.LocalIsPureBlack
import com.akshay.musicplayer.ui.theme.expressivePressScale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackMenuBottomSheet(
    track: TrackEntity,
    isDarkMode: Boolean = true,
    activePlaylistInfo: com.akshay.musicplayer.ui.screens.SelectedOnlinePlaylist? = null,
    isPlaylistContext: Boolean = false,
    onGoToArtist: () -> Unit = {},
    onGoToAlbum: () -> Unit = {},
    onShowEqualizer: () -> Unit = {},
    onAddToPlaylist: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accent = LocalAccentColor.current
    val isPureBlack = LocalIsPureBlack.current

    val sheetBg = when {
        isPureBlack -> Color(0xFF0B0B0E)
        isDarkMode -> Color(0xFF15151F)
        else -> Color(0xFFFBFBFF)
    }
    val cardBg = when {
        isPureBlack -> Color(0xFF15151B)
        isDarkMode -> Color(0xFF20202E)
        else -> Color(0xFFF0F0F6)
    }
    val textPrimary = if (isDarkMode) Color.White else Color(0xFF13131A)
    val textSecondary = if (isDarkMode) Color.White.copy(alpha = 0.62f) else Color(0xFF5D5D6A)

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
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Borderless Tonal Track Header Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(cardBg)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val menuArtUri = remember(track.id, track.artworkUrl, track.albumId, track.filePath) {
                    when {
                        !track.artworkUrl.isNullOrBlank() -> track.artworkUrl
                        track.id > 0L && !track.filePath.startsWith("online:") && !track.filePath.startsWith("http") ->
                            "content://media/external/audio/media/${track.id}"
                        track.filePath.isNotBlank() && !track.filePath.startsWith("online:") -> track.filePath
                        track.albumId > 0L -> "content://media/external/audio/albumart/${track.albumId}"
                        else -> null
                    }
                }
                SmartArtworkImage(
                    artworkUrl = menuArtUri,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    thumbnailQuality = "Medium (480p)",
                    modifier = Modifier
                        .size(58.dp)
                        .clip(ExpressiveSquircleShape)
                        .background(if (isDarkMode) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f))
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        color = textPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.35).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = track.artist,
                        color = textSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Grouped Borderless Tonal Action Block
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(cardBg)
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                TrackMenuItem(
                    icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                    title = "Add to Playlist",
                    subtitle = "Save to user or offline collection",
                    tint = accent,
                    badgeShape = ExpressiveCookie9Shape,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    onClick = {
                        onDismiss()
                        onAddToPlaylist()
                    }
                )

                TrackMenuItem(
                    icon = Icons.Default.GraphicEq,
                    title = "Equalizer & DSP",
                    subtitle = "Bass boost, frequency bands & studio clarity",
                    tint = Color(0xFFAB47BC),
                    badgeShape = ExpressiveClover4Shape,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    onClick = {
                        onDismiss()
                        onShowEqualizer()
                    }
                )

                TrackMenuItem(
                    icon = Icons.Default.Person,
                    title = "Go to Artist",
                    subtitle = track.artist,
                    tint = Color(0xFF26A69A),
                    badgeShape = ExpressiveSquircleShape,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    onClick = {
                        onDismiss()
                        onGoToArtist()
                    }
                )

                val hasValidAlbum = !track.album.isNullOrBlank() &&
                    track.album != "<unknown>" &&
                    track.album != "YouTube Music" &&
                    track.album != "Music Video" &&
                    track.album != "Curated Playlist"
                val hasDirectAlbum = !track.albumBrowseId.isNullOrBlank()
                val isPlayingFromAlbumOrPlaylist = activePlaylistInfo != null || isPlaylistContext
                val showGoToAlbum = hasDirectAlbum || isPlayingFromAlbumOrPlaylist || hasValidAlbum

                if (showGoToAlbum) {
                    val albumTitle = when {
                        hasValidAlbum -> track.album
                        activePlaylistInfo != null -> activePlaylistInfo.title
                        else -> "Current Album"
                    }
                    TrackMenuItem(
                        icon = Icons.Default.Album,
                        title = "Go to Album",
                        subtitle = albumTitle,
                        tint = Color(0xFF42A5F5),
                        badgeShape = ExpressiveSoftBurstShape,
                        textPrimary = textPrimary,
                        textSecondary = textSecondary,
                        onClick = {
                            onDismiss()
                            onGoToAlbum()
                        }
                    )
                }

                TrackMenuItem(
                    icon = Icons.Default.Share,
                    title = "Share Track",
                    subtitle = "Share song details with friends",
                    tint = Color(0xFFFFA726),
                    badgeShape = ExpressiveCookie12Shape,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    onClick = {
                        onDismiss()
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TEXT, "Listening to \"${track.title}\" by ${track.artist} on Mueso")
                            type = "text/plain"
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share Track"))
                    }
                )
            }
        }
    }
}

@Composable
private fun TrackMenuItem(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    tint: Color,
    badgeShape: Shape,
    textPrimary: Color,
    textSecondary: Color,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .expressivePressScale(pressed = isPressed, pressedScale = 0.96f)
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ExpressiveIconBadge(
            imageVector = icon,
            contentDescription = null,
            containerColor = tint.copy(alpha = 0.16f),
            contentColor = tint,
            shape = badgeShape,
            size = 42.dp,
            iconSize = 20.dp
        )

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            if (subtitle != null) {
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
