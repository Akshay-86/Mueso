@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
package com.akshay.musicplayer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akshay.musicplayer.domain.models.TrackEntity
import com.akshay.musicplayer.ui.theme.ExpressivePillShape
import com.akshay.musicplayer.ui.theme.ActiveAppFontFamily
import com.akshay.musicplayer.ui.theme.expressivePressScale

@Composable
fun SongInfo(
    track: TrackEntity,
    onArtistClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
    ) {
        Text(
            text = track.title,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontFamily = ActiveAppFontFamily,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.45).sp
            ),
            color = Color.White,
            maxLines = 1,
            modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE)
        )

        Spacer(modifier = Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .expressivePressScale(pressed = isPressed)
                .heightIn(min = 32.dp)
                .clip(ExpressivePillShape)
                .background(colorScheme.surfaceContainerHighest.copy(alpha = 0.28f))
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onArtistClick
                )
                .padding(horizontal = 12.dp, vertical = 5.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = track.artist,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = Color.White.copy(alpha = 0.92f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
