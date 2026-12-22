package com.akshay.musicplayer.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akshay.musicplayer.BuildConfig
import com.akshay.musicplayer.R
import com.akshay.musicplayer.ui.components.ExpressiveIconBadge
import com.akshay.musicplayer.ui.theme.ExpressiveClover4Shape
import com.akshay.musicplayer.ui.theme.ExpressiveCookie9Shape
import com.akshay.musicplayer.ui.theme.ExpressivePillShape
import com.akshay.musicplayer.ui.theme.ExpressiveSoftBurstShape
import com.akshay.musicplayer.ui.theme.ExpressiveSquircleShape
import com.akshay.musicplayer.ui.theme.LocalAccentColor
import com.akshay.musicplayer.ui.theme.LocalIsPureBlack
import com.akshay.musicplayer.ui.theme.expressivePressScale
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val AccentColor: Color
    @Composable
    get() = LocalAccentColor.current

private fun aboutOnColor(background: Color): Color =
    if (background.luminance() > 0.56f) Color(0xFF141218) else Color.White

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    isDarkMode: Boolean,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current

    BackHandler(onBack = onBackClick)

    val accentColor = AccentColor
    val onAccentColor = aboutOnColor(accentColor)
    val isPureBlack = LocalIsPureBlack.current

    val bgColor = when {
        isPureBlack -> Color(0xFF000000)
        isDarkMode -> Color(0xFF0E0D11)
        else -> Color(0xFFF3F1F6)
    }
    val cardBg = when {
        isPureBlack -> Color(0xFF111114)
        isDarkMode -> Color(0xFF19181F)
        else -> Color(0xFFFFFFFF)
    }
    val tonalChipBg = when {
        isPureBlack -> Color(0xFF1E1E24)
        isDarkMode -> Color(0xFF26252F)
        else -> Color(0xFFECE9F1)
    }
    val textPrimary = when {
        isPureBlack -> Color.White
        isDarkMode -> Color(0xFFF6F4FA)
        else -> Color(0xFF1B1B1F)
    }
    val textSub = when {
        isPureBlack -> Color.White.copy(alpha = 0.66f)
        isDarkMode -> Color.White.copy(alpha = 0.64f)
        else -> Color(0xFF636169)
    }
    val dividerColor = when {
        isPureBlack -> Color.White.copy(alpha = 0.06f)
        isDarkMode -> Color.White.copy(alpha = 0.06f)
        else -> Color.Black.copy(alpha = 0.055f)
    }
    val heroCardBg = Brush.linearGradient(
        colors = when {
            isPureBlack -> listOf(
                accentColor.copy(alpha = 0.20f),
                Color(0xFF111114)
            )
            isDarkMode -> listOf(
                accentColor.copy(alpha = 0.24f),
                Color(0xFF1D1B25)
            )
            else -> listOf(
                accentColor.copy(alpha = 0.16f),
                Color(0xFFFFFFFF)
            )
        }
    )

    val appVersion = remember {
        val name = BuildConfig.VERSION_NAME
        if (name.startsWith("v", ignoreCase = true)) name else "v$name"
    }
    val gitSha = BuildConfig.GIT_COMMIT_SHA
    val buildTimeFormatted = remember {
        try {
            if (BuildConfig.BUILD_TIME_MILLIS > 0) {
                SimpleDateFormat("MMM dd, yyyy • HH:mm", Locale.getDefault()).format(Date(BuildConfig.BUILD_TIME_MILLIS))
            } else "N/A"
        } catch (_: Exception) {
            "N/A"
        }
    }

    val supportedAbi = remember {
        Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a"
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "About Mueso",
                        color = textPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp
                    )
                },
                navigationIcon = {
                    ExpressiveIconBadge(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        containerColor = tonalChipBg,
                        contentColor = textPrimary,
                        shape = ExpressiveSquircleShape,
                        size = 40.dp,
                        iconSize = 20.dp,
                        modifier = Modifier.padding(start = 8.dp),
                        onClick = onBackClick
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = bgColor)
            )
        },
        containerColor = bgColor
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            contentPadding = PaddingValues(top = 6.dp, bottom = 44.dp)
        ) {
            // ─── 1. Hero Header Banner ───
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(heroCardBg)
                ) {
                    // Decorative low-alpha M3 Expressive cutouts anchored behind right side
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 34.dp, y = (-26).dp)
                            .size(132.dp)
                            .clip(ExpressiveSoftBurstShape)
                            .background(accentColor.copy(alpha = if (isDarkMode) 0.16f else 0.14f))
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .offset(x = (-24).dp, y = 26.dp)
                            .size(92.dp)
                            .clip(ExpressiveCookie9Shape)
                            .background(accentColor.copy(alpha = if (isDarkMode) 0.10f else 0.09f))
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(ExpressiveCookie9Shape)
                                .background(accentColor.copy(alpha = if (isDarkMode) 0.22f else 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_logo),
                                contentDescription = "Mueso Logo",
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(ExpressiveSquircleShape)
                            )
                        }

                        Text(
                            text = "Mueso",
                            color = textPrimary,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.6).sp
                        )

                        Text(
                            text = "Fast, Modern & Beautiful Music Experience",
                            color = textSub,
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp,
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.Medium
                        )

                        // Version & Build Badges
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = ExpressivePillShape,
                                color = accentColor
                            ) {
                                Text(
                                    text = appVersion,
                                    color = onAccentColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }

                            if (gitSha.isNotBlank() && gitSha != "dev") {
                                Surface(
                                    shape = ExpressivePillShape,
                                    color = tonalChipBg,
                                    modifier = Modifier
                                        .clip(ExpressivePillShape)
                                        .clickable {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            clipboard.setPrimaryClip(ClipData.newPlainText("Commit SHA", gitSha))
                                            Toast.makeText(context, "Copied commit SHA: $gitSha", Toast.LENGTH_SHORT).show()
                                        }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Code,
                                            contentDescription = null,
                                            tint = textSub,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = gitSha,
                                            color = textPrimary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            style = TextStyle(fontFeatureSettings = "tnum")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ─── 2. Developer & Links ───
            item {
                AboutSectionHeader("Developer & Community", accentColor)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(cardBg)
                        .padding(vertical = 4.dp)
                ) {
                    LinkRow(
                        icon = Icons.Default.Person,
                        title = "Created by Akshay",
                        subtitle = "@Akshay-86 on GitHub",
                        badgeShape = ExpressiveCookie9Shape,
                        accentColor = accentColor,
                        onClick = {
                            try {
                                uriHandler.openUri("https://github.com/Akshay-86")
                            } catch (_: Exception) {}
                        },
                        textPrimary = textPrimary,
                        textSub = textSub
                    )
                    HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 16.dp))
                    LinkRow(
                        icon = Icons.Default.Code,
                        title = "GitHub Repository",
                        subtitle = "Source code, releases & contributions",
                        badgeShape = ExpressiveSquircleShape,
                        accentColor = accentColor,
                        onClick = {
                            try {
                                uriHandler.openUri("https://github.com/Akshay-86/Mueso")
                            } catch (_: Exception) {}
                        },
                        textPrimary = textPrimary,
                        textSub = textSub
                    )
                    HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 16.dp))
                    LinkRow(
                        icon = Icons.Default.BugReport,
                        title = "Report an Issue",
                        subtitle = "Suggest features or submit bug reports",
                        badgeShape = ExpressiveClover4Shape,
                        accentColor = accentColor,
                        onClick = {
                            try {
                                uriHandler.openUri("https://github.com/Akshay-86/Mueso/issues")
                            } catch (_: Exception) {}
                        },
                        textPrimary = textPrimary,
                        textSub = textSub
                    )
                }
            }

            // ─── 3. Build & System Info ───
            item {
                AboutSectionHeader("Build & System Information", accentColor)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(cardBg)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    InfoRow("Package Name", context.packageName, textPrimary, textSub)
                    HorizontalDivider(color = dividerColor)
                    InfoRow("Version", appVersion, textPrimary, textSub)
                    HorizontalDivider(color = dividerColor)
                    InfoRow("Commit Hash", gitSha, textPrimary, textSub)
                    HorizontalDivider(color = dividerColor)
                    InfoRow("Architecture ABI", supportedAbi, textPrimary, textSub)
                    HorizontalDivider(color = dividerColor)
                    InfoRow("Build Time", buildTimeFormatted, textPrimary, textSub)
                    HorizontalDivider(color = dividerColor)
                    InfoRow("Android Version", "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})", textPrimary, textSub)

                    val copyInteraction = remember { MutableInteractionSource() }
                    val copyPressed by copyInteraction.collectIsPressedAsState()

                    Button(
                        onClick = {
                            val specs = """
                                Mueso Diagnostic Specs:
                                Version: $appVersion ($gitSha)
                                Architecture: $supportedAbi
                                Build Time: $buildTimeFormatted
                                Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})
                                Device: ${Build.MANUFACTURER} ${Build.MODEL}
                            """.trimIndent()
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Mueso Diagnostic Specs", specs))
                            Toast.makeText(context, "Copied diagnostic specs to clipboard", Toast.LENGTH_SHORT).show()
                        },
                        interactionSource = copyInteraction,
                        shape = ExpressivePillShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor.copy(alpha = if (isDarkMode) 0.20f else 0.14f),
                            contentColor = accentColor
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .heightIn(min = 48.dp)
                            .expressivePressScale(copyPressed)
                    ) {
                        Icon(
                            Icons.Default.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Copy Diagnostic Specs",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        )
                    }
                }
            }

            // ─── 4. Credits & Inspirations ───
            item {
                AboutSectionHeader("Credits & Inspirations", accentColor)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(cardBg)
                        .padding(vertical = 4.dp)
                ) {
                    LinkRow(
                        icon = Icons.Default.Favorite,
                        title = "Resso (by ByteDance)",
                        subtitle = "Core UI/UX inspiration for Mueso's reels-style vertical music player (now discontinued)",
                        badgeShape = ExpressiveSoftBurstShape,
                        accentColor = accentColor,
                        onClick = {
                            try {
                                uriHandler.openUri("https://en.wikipedia.org/wiki/Resso")
                            } catch (_: Exception) {}
                        },
                        textPrimary = textPrimary,
                        textSub = textSub
                    )
                    HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 16.dp))
                    LinkRow(
                        icon = Icons.Default.MusicNote,
                        title = "Zuno (by @noFAYZ)",
                        subtitle = "Desktop YouTube Music client; streaming strategies & reference",
                        badgeShape = ExpressiveCookie9Shape,
                        accentColor = accentColor,
                        onClick = {
                            try {
                                uriHandler.openUri("https://github.com/noFAYZ/zuno")
                            } catch (_: Exception) {}
                        },
                        textPrimary = textPrimary,
                        textSub = textSub
                    )
                    HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 16.dp))
                    LinkRow(
                        icon = Icons.Default.Shield,
                        title = "SponsorBlock API",
                        subtitle = "Crowd-sourced database for skipping non-music segments",
                        badgeShape = ExpressiveClover4Shape,
                        accentColor = accentColor,
                        onClick = {
                            try {
                                uriHandler.openUri("https://sponsor.ajay.app")
                            } catch (_: Exception) {}
                        },
                        textPrimary = textPrimary,
                        textSub = textSub
                    )
                    HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 16.dp))
                    LinkRow(
                        icon = Icons.Default.Lyrics,
                        title = "LRCLIB API",
                        subtitle = "Community-driven synchronized karaoke lyrics provider",
                        badgeShape = ExpressiveSquircleShape,
                        accentColor = accentColor,
                        onClick = {
                            try {
                                uriHandler.openUri("https://lrclib.net")
                            } catch (_: Exception) {}
                        },
                        textPrimary = textPrimary,
                        textSub = textSub
                    )
                    HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 16.dp))
                    LinkRow(
                        icon = Icons.Default.PlayCircle,
                        title = "android-youtube-player",
                        subtitle = "Headless IFrame audio engine by Pierfrancesco Soffritti",
                        badgeShape = ExpressiveSoftBurstShape,
                        accentColor = accentColor,
                        onClick = {
                            try {
                                uriHandler.openUri("https://github.com/PierfrancescoSoffritti/android-youtube-player")
                            } catch (_: Exception) {}
                        },
                        textPrimary = textPrimary,
                        textSub = textSub
                    )
                    HorizontalDivider(color = dividerColor, modifier = Modifier.padding(horizontal = 16.dp))
                    LinkRow(
                        icon = Icons.AutoMirrored.Filled.Label,
                        title = "JAudioTagger",
                        subtitle = "Audio tagging library by Adrien Poupa for ID3 & MP4 metadata",
                        badgeShape = ExpressiveCookie9Shape,
                        accentColor = accentColor,
                        onClick = {
                            try {
                                uriHandler.openUri("https://github.com/AdrienPoupa/jaudiotagger")
                            } catch (_: Exception) {}
                        },
                        textPrimary = textPrimary,
                        textSub = textSub
                    )
                }
            }

            // ─── 5. License ───
            item {
                AboutSectionHeader("License", accentColor)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(cardBg)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ExpressiveIconBadge(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = null,
                            containerColor = accentColor.copy(alpha = 0.16f),
                            contentColor = accentColor,
                            shape = ExpressiveCookie9Shape,
                            size = 44.dp,
                            iconSize = 21.dp
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "MIT License",
                                color = textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.2).sp
                            )
                            Text("Free and Open Source Software", color = textSub, fontSize = 12.5.sp)
                        }
                    }

                    Text(
                        text = "Mueso is 100% free and open-source software distributed under the MIT License.",
                        color = textSub,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp
                    )
                }
            }

            // ─── 6. Footer ───
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Crafted with passion for music lovers",
                        color = textSub,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "© 2026 Mueso",
                        color = textSub.copy(alpha = 0.72f),
                        fontSize = 11.5.sp,
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutSectionHeader(
    title: String,
    accentColor: Color
) {
    Text(
        text = title,
        color = accentColor,
        fontSize = 14.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.3).sp,
        modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
    )
}

@Composable
private fun LinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badgeShape: Shape,
    accentColor: Color,
    onClick: () -> Unit,
    textPrimary: Color,
    textSub: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 60.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            ExpressiveIconBadge(
                imageVector = icon,
                contentDescription = null,
                containerColor = accentColor.copy(alpha = 0.14f),
                contentColor = accentColor,
                shape = badgeShape,
                size = 42.dp,
                iconSize = 20.dp
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    title,
                    color = textPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    subtitle,
                    color = textSub,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            Icons.AutoMirrored.Filled.OpenInNew,
            contentDescription = null,
            tint = textSub,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun InfoRow(
    label: String,
    value: String,
    textPrimary: Color,
    textSub: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            color = textSub,
            fontSize = 13.sp,
            modifier = Modifier.padding(end = 12.dp)
        )
        Text(
            value,
            color = textPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            style = TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}
