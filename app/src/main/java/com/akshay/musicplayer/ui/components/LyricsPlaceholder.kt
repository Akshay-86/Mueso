package com.akshay.musicplayer.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akshay.musicplayer.ui.theme.ActiveAppFontFamily
import com.akshay.musicplayer.ui.theme.ActiveAppItalicFontFamily

@Composable
fun LyricsPlaceholder(
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        LivingShapeBackdrop(
            modifier = Modifier.matchParentSize(),
            colors = listOf(
                colorScheme.primary.copy(alpha = 0.16f),
                colorScheme.tertiary.copy(alpha = 0.12f),
                colorScheme.secondary.copy(alpha = 0.10f)
            ),
            shapeCount = 3,
            motionIntensity = 0.9f
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = "You were the shadow\nto my light",
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 36.sp,
                    lineHeight = 44.sp,
                    letterSpacing = (-0.6).sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = Color.White,
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Did you feel us",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontFamily = ActiveAppItalicFontFamily,
                    fontSize = 24.sp,
                    lineHeight = 32.sp,
                    letterSpacing = (-0.25).sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White.copy(alpha = 0.48f),
                textAlign = TextAlign.Start,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
