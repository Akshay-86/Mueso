package com.akshay.musicplayer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.akshay.musicplayer.ui.theme.ExpressiveCookie9Shape
import com.akshay.musicplayer.ui.theme.ExpressivePillShape
import com.akshay.musicplayer.ui.theme.ExpressiveSoftBurstShape
import com.akshay.musicplayer.ui.theme.LocalAccentColor
import com.akshay.musicplayer.ui.theme.LocalIsPureBlack
import com.akshay.musicplayer.ui.theme.expressivePressScale

private val AccentOrange: Color
    @Composable get() = LocalAccentColor.current

@Composable
fun GoogleBackupOnboardingDialog(
    isDarkMode: Boolean = true,
    onSignInClick: () -> Unit,
    onSkipClick: () -> Unit
) {
    val isPureBlack = LocalIsPureBlack.current
    val accent = AccentOrange
    val onAccent = if (accent.luminance() > 0.45f) Color(0xFF101014) else Color.White
    val dialogBg = when {
        isPureBlack -> Color(0xFF111115)
        isDarkMode -> Color(0xFF1B1B26)
        else -> Color(0xFFFBFBFF)
    }
    val textPrimary = if (isDarkMode) Color.White else Color(0xFF15151C)
    val textSub = if (isDarkMode) Color.White.copy(alpha = 0.68f) else Color(0xFF5A5A66)

    val ctaInteraction = remember { MutableInteractionSource() }
    val isCtaPressed by ctaInteraction.collectIsPressedAsState()

    LaunchedEffect(Unit) {
        android.util.Log.d("MUESO_ONBOARDING", "GoogleBackupOnboardingDialog composable rendered on screen.")
    }

    AlertDialog(
        onDismissRequest = onSkipClick,
        modifier = Modifier.fillMaxWidth(0.92f),
        properties = DialogProperties(usePlatformDefaultWidth = false),
        shape = RoundedCornerShape(28.dp),
        containerColor = dialogBg,
        tonalElevation = 0.dp,
        title = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .graphicsLayer { rotationZ = 15f }
                            .clip(ExpressiveSoftBurstShape)
                            .background(accent.copy(alpha = 0.12f))
                    )
                    ExpressiveIconBadge(
                        imageVector = Icons.Default.CloudUpload,
                        contentDescription = null,
                        containerColor = accent.copy(alpha = 0.22f),
                        contentColor = accent,
                        shape = ExpressiveCookie9Shape,
                        size = 64.dp,
                        iconSize = 30.dp
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Backup Your Playlists",
                    color = textPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 21.sp,
                    letterSpacing = (-0.4).sp,
                    textAlign = TextAlign.Center
                )
            }
        },
        text = {
            Text(
                text = "Connect your Google account to safely store your custom playlists in your personal Google Drive. You can restore them anytime if you reinstall Mueso or switch devices.",
                color = textSub,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Button(
                    onClick = onSignInClick,
                    interactionSource = ctaInteraction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = onAccent
                    ),
                    shape = ExpressivePillShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .expressivePressScale(pressed = isCtaPressed)
                ) {
                    Text(
                        "Connect Google Drive",
                        color = onAccent,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                }
                TextButton(
                    onClick = onSkipClick,
                    shape = ExpressivePillShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text(
                        "Skip for Now",
                        color = textSub,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    )
                }
            }
        },
        dismissButton = {}
    )
}
