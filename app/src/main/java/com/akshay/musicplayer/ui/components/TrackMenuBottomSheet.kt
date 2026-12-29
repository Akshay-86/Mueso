package com.akshay.musicplayer.ui.components

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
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
import com.akshay.musicplayer.ui.theme.ExpressiveSoftBurstShape
import com.akshay.musicplayer.ui.theme.ExpressiveSquircleShape
import com.akshay.musicplayer.ui.theme.ActiveAppFontFamily

private data class TrackMenuActionSpec(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val containerColor: Color,
    val contentColor: Color,
    val badgeShape: Shape,
    val onClick: () -> Unit
)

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
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    val colorScheme = MaterialTheme.colorScheme

    val sheetBg = colorScheme.surfaceContainerLow
    val cardBg = colorScheme.surfaceContainer
    val textPrimary = colorScheme.onSurface
    val textSecondary = colorScheme.onSurfaceVariant

    val hasValidAlbum = !track.album.isNullOrBlank() &&
        track.album != "<unknown>" &&
        track.album != "YouTube Music" &&
        track.album != "Music Video" &&
        track.album != "Curated Playlist"
    val hasDirectAlbum = !track.albumBrowseId.isNullOrBlank()
    val isPlayingFromAlbumOrPlaylist = activePlaylistInfo != null || isPlaylistContext
    val showGoToAlbum = hasDirectAlbum || isPlayingFromAlbumOrPlaylist || hasValidAlbum

    val actions = buildList {
        add(
            TrackMenuActionSpec(
                icon = Icons.AutoMirrored.Filled.PlaylistAdd,
                title = "Add to Playlist",
                subtitle = "Save to user or offline collection",
                containerColor = colorScheme.primaryContainer,
                contentColor = colorScheme.onPrimaryContainer,
                badgeShape = ExpressiveCookie9Shape,
                onClick = {
                    onDismiss()
                    onAddToPlaylist()
                }
            )
        )
        add(
            TrackMenuActionSpec(
                icon = Icons.Default.GraphicEq,
                title = "Equalizer & DSP",
                subtitle = "Bass boost, frequency bands & studio clarity",
                containerColor = colorScheme.tertiaryContainer,
                contentColor = colorScheme.onTertiaryContainer,
                badgeShape = ExpressiveClover4Shape,
                onClick = {
                    onDismiss()
                    onShowEqualizer()
                }
            )
        )
        add(
            TrackMenuActionSpec(
                icon = Icons.Default.Person,
                title = "Go to Artist",
                subtitle = track.artist,
                containerColor = colorScheme.secondaryContainer,
                contentColor = colorScheme.onSecondaryContainer,
                badgeShape = ExpressiveSquircleShape,
                onClick = {
                    onDismiss()
                    onGoToArtist()
                }
            )
        )
        if (showGoToAlbum) {
            val albumTitle = when {
                hasValidAlbum -> track.album
                activePlaylistInfo != null -> activePlaylistInfo.title
                else -> "Current Album"
            }
            add(
                TrackMenuActionSpec(
                    icon = Icons.Default.Album,
                    title = "Go to Album",
                    subtitle = albumTitle,
                    containerColor = colorScheme.primaryContainer,
                    contentColor = colorScheme.onPrimaryContainer,
                    badgeShape = ExpressiveSoftBurstShape,
                    onClick = {
                        onDismiss()
                        onGoToAlbum()
                    }
                )
            )
        }
        add(
            TrackMenuActionSpec(
                icon = Icons.Default.Share,
                title = "Share Track",
                subtitle = "Share song details with friends",
                containerColor = colorScheme.tertiaryContainer,
                contentColor = colorScheme.onTertiaryContainer,
                badgeShape = ExpressiveCookie12Shape,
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
        )
    }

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
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Borderless HCT Track Header Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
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
                        .background(colorScheme.surfaceContainerHighest)
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = ActiveAppFontFamily,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.35).sp
                        ),
                        color = textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = ActiveAppFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Segmented Expressive Action List
            ExpressiveSegmentedGroup {
                actions.forEachIndexed { index, spec ->
                    ExpressiveSegmentedItem(
                        index = index,
                        count = actions.size,
                        containerColor = cardBg,
                        onClick = spec.onClick
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            ExpressiveIconBadge(
                                imageVector = spec.icon,
                                contentDescription = null,
                                containerColor = spec.containerColor,
                                contentColor = spec.contentColor,
                                shape = spec.badgeShape,
                                size = 42.dp,
                                iconSize = 20.dp
                            )

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = spec.title,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = ActiveAppFontFamily,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = textPrimary
                                )
                                Text(
                                    text = spec.subtitle,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = ActiveAppFontFamily,
                                        fontSize = 12.sp
                                    ),
                                    color = textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
