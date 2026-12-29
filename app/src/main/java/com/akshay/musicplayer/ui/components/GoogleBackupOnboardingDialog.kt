package com.akshay.musicplayer.ui.components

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.akshay.musicplayer.ui.theme.ExpressiveCookie9Shape
import com.akshay.musicplayer.ui.theme.ExpressivePillShape
import com.akshay.musicplayer.ui.theme.ActiveAppFontFamily
import com.akshay.musicplayer.ui.theme.expressivePressScale

@Composable
fun GoogleBackupOnboardingDialog(
    isDarkMode: Boolean = true,
    onSignInClick: () -> Unit,
    onSkipClick: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val accent = colorScheme.primary
    val onAccent = colorScheme.onPrimary
    val dialogBg = colorScheme.surfaceContainerHigh
    val textPrimary = colorScheme.onSurface
    val textSub = colorScheme.onSurfaceVariant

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
                    LivingShapeBackdrop(
                        modifier = Modifier.size(104.dp),
                        colors = listOf(
                            colorScheme.primaryContainer.copy(alpha = 0.50f),
                            colorScheme.tertiaryContainer.copy(alpha = 0.40f),
                            colorScheme.secondaryContainer.copy(alpha = 0.35f)
                        ),
                        shapeCount = 2,
                        motionIntensity = 0.85f
                    )
                    ExpressiveIconBadge(
                        imageVector = Icons.Default.CloudUpload,
                        contentDescription = null,
                        containerColor = colorScheme.primaryContainer,
                        contentColor = colorScheme.onPrimaryContainer,
                        shape = ExpressiveCookie9Shape,
                        size = 64.dp,
                        iconSize = 30.dp
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Backup Your Playlists",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = ActiveAppFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 21.sp,
                        letterSpacing = (-0.4).sp
                    ),
                    color = textPrimary,
                    textAlign = TextAlign.Center
                )
            }
        },
        text = {
            Text(
                text = "Connect your Google account to safely store your custom playlists in your personal Google Drive. You can restore them anytime if you reinstall Mueso or switch devices.",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = ActiveAppFontFamily,
                    lineHeight = 20.sp
                ),
                color = textSub,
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
                        text = "Connect Google Drive",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = ActiveAppFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        ),
                        color = onAccent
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
                        text = "Skip for Now",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = ActiveAppFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        ),
                        color = textSub
                    )
                }
            }
        },
        dismissButton = {}
    )
}
