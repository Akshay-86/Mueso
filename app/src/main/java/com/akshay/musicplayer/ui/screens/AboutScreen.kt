package com.akshay.musicplayer.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akshay.musicplayer.BuildConfig
import com.akshay.musicplayer.R
import com.akshay.musicplayer.ui.components.ExpressiveIconBadge
import com.akshay.musicplayer.ui.components.ExpressiveSegmentedGroup
import com.akshay.musicplayer.ui.components.ExpressiveSegmentedItem
import com.akshay.musicplayer.ui.components.LivingShapeBackdrop
import com.akshay.musicplayer.ui.components.LocalAppSnackbar
import com.akshay.musicplayer.ui.components.LocalBottomOverlayPadding
import com.akshay.musicplayer.ui.theme.ExpressiveClover4Shape
import com.akshay.musicplayer.ui.theme.ExpressiveCookie9Shape
import com.akshay.musicplayer.ui.theme.ExpressiveFlowerShape
import com.akshay.musicplayer.ui.theme.ExpressivePillShape
import com.akshay.musicplayer.ui.theme.ExpressiveSoftBurstShape
import com.akshay.musicplayer.ui.theme.ExpressiveSquircleShape
import com.akshay.musicplayer.ui.theme.ActiveAppFontFamily
import com.akshay.musicplayer.ui.theme.ActiveAppItalicFontFamily
import com.akshay.musicplayer.ui.theme.expressivePressScale
import com.akshay.musicplayer.ui.theme.tabularTextStyle
import com.akshay.musicplayer.ui.utils.AppDiagnostics
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class AboutLinkData(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val badgeShape: Shape,
    val url: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    isDarkMode: Boolean,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val snackbar = LocalAppSnackbar.current
    val colorScheme = MaterialTheme.colorScheme

    BackHandler(onBack = onBackClick)

    fun notifyCopied(message: String) {
        if (snackbar != null) {
            snackbar.show(message)
        } else {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    val heroCardBg = Brush.linearGradient(
        colors = listOf(
            colorScheme.primaryContainer.copy(alpha = 0.88f),
            colorScheme.surfaceContainerHigh
        )
    )

    val appVersion = remember {
        val name = BuildConfig.VERSION_NAME
        if (name.startsWith("v", ignoreCase = true)) name else "v$name"
    }
    val gitSha = BuildConfig.GIT_COMMIT_SHA
    val buildTimeFormatted = remember {
        try {
            if (BuildConfig.BUILD_TIME_MILLIS > 0) {
                SimpleDateFormat("MMM dd, yyyy • HH:mm", Locale.getDefault())
                    .format(Date(BuildConfig.BUILD_TIME_MILLIS))
            } else "N/A"
        } catch (_: Exception) {
            "N/A"
        }
    }
    val supportedAbi = remember {
        Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a"
    }

    val developerLinks = remember {
        listOf(
            AboutLinkData(
                icon = Icons.Default.Person,
                title = "Created by Akshay",
                subtitle = "@Akshay-86 on GitHub",
                badgeShape = ExpressiveCookie9Shape,
                url = "https://github.com/Akshay-86"
            ),
            AboutLinkData(
                icon = Icons.Default.Code,
                title = "GitHub Repository",
                subtitle = "Source code, releases & contributions",
                badgeShape = ExpressiveSquircleShape,
                url = "https://github.com/Akshay-86/Mueso"
            ),
            AboutLinkData(
                icon = Icons.Default.BugReport,
                title = "Report an Issue",
                subtitle = "Suggest features or submit bug reports",
                badgeShape = ExpressiveClover4Shape,
                url = "https://github.com/Akshay-86/Mueso/issues"
            )
        )
    }

    val specRows = remember(context.packageName, appVersion, gitSha, supportedAbi, buildTimeFormatted) {
        listOf(
            "Package Name" to context.packageName,
            "Version" to appVersion,
            "Commit Hash" to gitSha,
            "Architecture ABI" to supportedAbi,
            "Build Time" to buildTimeFormatted,
            "Android Version" to "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
        )
    }

    val creditLinks = remember {
        listOf(
            AboutLinkData(
                icon = Icons.Default.Favorite,
                title = "Resso (by ByteDance)",
                subtitle = "Core UI/UX inspiration for Mueso's reels-style vertical music player (now discontinued)",
                badgeShape = ExpressiveSoftBurstShape,
                url = "https://en.wikipedia.org/wiki/Resso"
            ),
            AboutLinkData(
                icon = Icons.Default.MusicNote,
                title = "Zuno (by @noFAYZ)",
                subtitle = "Desktop YouTube Music client; streaming strategies & reference",
                badgeShape = ExpressiveCookie9Shape,
                url = "https://github.com/noFAYZ/zuno"
            ),
            AboutLinkData(
                icon = Icons.Default.Shield,
                title = "SponsorBlock API",
                subtitle = "Crowd-sourced database for skipping non-music segments",
                badgeShape = ExpressiveClover4Shape,
                url = "https://sponsor.ajay.app"
            ),
            AboutLinkData(
                icon = Icons.Default.Lyrics,
                title = "LRCLIB API",
                subtitle = "Community-driven synchronized karaoke lyrics provider",
                badgeShape = ExpressiveSquircleShape,
                url = "https://lrclib.net"
            ),
            AboutLinkData(
                icon = Icons.Default.PlayCircle,
                title = "android-youtube-player",
                subtitle = "Headless IFrame audio engine by Pierfrancesco Soffritti",
                badgeShape = ExpressiveFlowerShape,
                url = "https://github.com/PierfrancescoSoffritti/android-youtube-player"
            ),
            AboutLinkData(
                icon = Icons.AutoMirrored.Filled.Label,
                title = "JAudioTagger",
                subtitle = "Audio tagging library by Adrien Poupa for ID3 & MP4 metadata",
                badgeShape = ExpressiveCookie9Shape,
                url = "https://github.com/AdrienPoupa/jaudiotagger"
            )
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "About",
                            color = colorScheme.onSurface,
                            fontFamily = ActiveAppFontFamily,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.5).sp
                        )
                        Text(
                            text = "Mueso",
                            color = colorScheme.primary,
                            fontFamily = ActiveAppItalicFontFamily,
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-0.4).sp
                        )
                    }
                },
                navigationIcon = {
                    ExpressiveIconBadge(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        containerColor = colorScheme.surfaceContainerHigh,
                        contentColor = colorScheme.onSurface,
                        shape = ExpressiveSquircleShape,
                        size = 40.dp,
                        iconSize = 20.dp,
                        modifier = Modifier.padding(start = 8.dp),
                        onClick = onBackClick
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colorScheme.surface)
            )
        },
        containerColor = colorScheme.surface
    ) { innerPadding ->
        val bottomOverlayPadding = LocalBottomOverlayPadding.current +
            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            contentPadding = PaddingValues(top = 6.dp, bottom = bottomOverlayPadding)
        ) {
            // ─── 1. Hero Header Banner with LivingShapeBackdrop ───
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(32.dp))
                        .background(heroCardBg)
                ) {
                    LivingShapeBackdrop(
                        modifier = Modifier.matchParentSize(),
                        seedKey = "about_hero",
                        colors = listOf(
                            colorScheme.primary.copy(alpha = 0.14f),
                            colorScheme.tertiary.copy(alpha = 0.16f),
                            colorScheme.secondary.copy(alpha = 0.18f)
                        ),
                        shapeCount = 3
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 30.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(104.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(104.dp)
                                    .clip(ExpressiveFlowerShape)
                                    .background(colorScheme.primary.copy(alpha = 0.16f))
                            )
                            Box(
                                modifier = Modifier
                                    .size(86.dp)
                                    .clip(ExpressiveCookie9Shape)
                                    .background(colorScheme.surfaceContainerLowest.copy(alpha = 0.90f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_logo),
                                    contentDescription = "Mueso Logo",
                                    modifier = Modifier
                                        .size(66.dp)
                                        .clip(ExpressiveSquircleShape)
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Mueso",
                                color = colorScheme.onPrimaryContainer,
                                fontFamily = ActiveAppFontFamily,
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = (-0.9).sp
                            )
                            Text(
                                text = "fast, fluid & expressive.",
                                color = colorScheme.primary,
                                fontFamily = ActiveAppItalicFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.2).sp
                            )
                        }

                        Text(
                            text = "Modern Material 3 Expressive music experience crafted for offline & streaming listening.",
                            color = colorScheme.onSurfaceVariant,
                            fontFamily = ActiveAppFontFamily,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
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
                                color = colorScheme.primary
                            ) {
                                Text(
                                    text = appVersion,
                                    color = colorScheme.onPrimary,
                                    fontFamily = ActiveAppFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    style = tabularTextStyle(MaterialTheme.typography.labelMedium),
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp)
                                )
                            }

                            if (gitSha.isNotBlank() && gitSha != "dev") {
                                Surface(
                                    shape = ExpressivePillShape,
                                    color = colorScheme.surfaceContainerLowest.copy(alpha = 0.85f),
                                    modifier = Modifier
                                        .clip(ExpressivePillShape)
                                        .clickable {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            clipboard.setPrimaryClip(ClipData.newPlainText("Commit SHA", gitSha))
                                            notifyCopied("Copied commit SHA: $gitSha")
                                        }
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Code,
                                            contentDescription = null,
                                            tint = colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = gitSha,
                                            color = colorScheme.onSurface,
                                            fontFamily = ActiveAppFontFamily,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            style = tabularTextStyle(MaterialTheme.typography.labelSmall)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ─── 2. Developer & Community (ExpressiveSegmentedGroup) ───
            item {
                AboutSectionHeader("Developer & Community")
                ExpressiveSegmentedGroup {
                    developerLinks.forEachIndexed { index, link ->
                        ExpressiveSegmentedItem(
                            index = index,
                            count = developerLinks.size,
                            containerColor = colorScheme.surfaceContainer,
                            onClick = {
                                try {
                                    uriHandler.openUri(link.url)
                                } catch (_: Exception) {}
                            }
                        ) {
                            LinkRowContent(link = link)
                        }
                    }
                }
            }

            // ─── 3. Build & System Info (ExpressiveSegmentedGroup) ───
            item {
                AboutSectionHeader("Build & System Information")
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ExpressiveSegmentedGroup {
                        specRows.forEachIndexed { index, (label, value) ->
                            ExpressiveSegmentedItem(
                                index = index,
                                count = specRows.size,
                                containerColor = colorScheme.surfaceContainer
                            ) {
                                InfoRowContent(label = label, value = value)
                            }
                        }
                    }

                    var logCount by remember { mutableIntStateOf(AppDiagnostics.getLogCount()) }

                    fun buildDiagnosticReport(): String = AppDiagnostics.buildReport(
                        context = context,
                        extraSpecs = mapOf(
                            "Version" to "$appVersion ($gitSha)",
                            "ABI" to supportedAbi,
                            "Build Time" to buildTimeFormatted
                        )
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(ExpressivePillShape)
                                .background(
                                    if (logCount > 0) colorScheme.errorContainer else colorScheme.surfaceContainerHigh
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (logCount > 0) "$logCount warnings/errors" else "Clean • 0 errors",
                                color = if (logCount > 0) colorScheme.onErrorContainer else colorScheme.onSurfaceVariant,
                                fontFamily = ActiveAppFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                style = tabularTextStyle(MaterialTheme.typography.labelSmall)
                            )
                        }

                        if (logCount > 0) {
                            TextButton(
                                onClick = {
                                    AppDiagnostics.clearLogs()
                                    logCount = 0
                                    notifyCopied("Diagnostic logs cleared")
                                },
                                shape = ExpressivePillShape,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(
                                    text = "Clear",
                                    color = colorScheme.primary,
                                    fontFamily = ActiveAppFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    val copyInteraction = remember { MutableInteractionSource() }
                    val copyPressed by copyInteraction.collectIsPressedAsState()
                    val shareInteraction = remember { MutableInteractionSource() }
                    val sharePressed by shareInteraction.collectIsPressedAsState()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                val report = buildDiagnosticReport()
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Mueso Diagnostic Specs", report))
                                notifyCopied("Copied diagnostic report to clipboard")
                            },
                            interactionSource = copyInteraction,
                            shape = ExpressivePillShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colorScheme.primaryContainer,
                                contentColor = colorScheme.onPrimaryContainer
                            ),
                            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .expressivePressScale(copyPressed)
                        ) {
                            Icon(
                                Icons.Default.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Copy Specs",
                                fontFamily = ActiveAppFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        Button(
                            onClick = {
                                val report = buildDiagnosticReport()
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Mueso Diagnostic Report ($appVersion)")
                                    putExtra(Intent.EXTRA_TEXT, report)
                                }
                                try {
                                    context.startActivity(Intent.createChooser(sendIntent, "Share Mueso Diagnostics"))
                                } catch (_: Exception) {
                                    notifyCopied("No app available to share logs")
                                }
                            },
                            interactionSource = shareInteraction,
                            shape = ExpressivePillShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colorScheme.primary,
                                contentColor = colorScheme.onPrimary
                            ),
                            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .expressivePressScale(sharePressed)
                        ) {
                            Icon(
                                Icons.Default.Share,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Share Logs",
                                fontFamily = ActiveAppFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // ─── 4. Credits & Inspirations (ExpressiveSegmentedGroup) ───
            item {
                AboutSectionHeader("Credits & Inspirations")
                ExpressiveSegmentedGroup {
                    creditLinks.forEachIndexed { index, link ->
                        ExpressiveSegmentedItem(
                            index = index,
                            count = creditLinks.size,
                            containerColor = colorScheme.surfaceContainer,
                            onClick = {
                                try {
                                    uriHandler.openUri(link.url)
                                } catch (_: Exception) {}
                            }
                        ) {
                            LinkRowContent(link = link)
                        }
                    }
                }
            }

            // ─── 5. License ───
            item {
                AboutSectionHeader("License")
                ExpressiveSegmentedGroup {
                    ExpressiveSegmentedItem(
                        index = 0,
                        count = 1,
                        containerColor = colorScheme.surfaceContainer
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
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
                                    containerColor = colorScheme.secondaryContainer,
                                    contentColor = colorScheme.onSecondaryContainer,
                                    shape = ExpressiveCookie9Shape,
                                    size = 44.dp,
                                    iconSize = 21.dp
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "MIT License",
                                        color = colorScheme.onSurface,
                                        fontFamily = ActiveAppFontFamily,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = (-0.2).sp
                                    )
                                    Text(
                                        text = "Free and Open Source Software",
                                        color = colorScheme.onSurfaceVariant,
                                        fontFamily = ActiveAppFontFamily,
                                        fontSize = 12.5.sp
                                    )
                                }
                            }

                            Text(
                                text = "Mueso is 100% free and open-source software distributed under the MIT License.",
                                color = colorScheme.onSurfaceVariant,
                                fontFamily = ActiveAppFontFamily,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp
                            )
                        }
                    }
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
                        text = "crafted with passion for music lovers",
                        color = colorScheme.onSurfaceVariant,
                        fontFamily = ActiveAppItalicFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "© 2026 Mueso",
                        color = colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                        fontFamily = ActiveAppFontFamily,
                        fontSize = 11.5.sp,
                        style = tabularTextStyle(MaterialTheme.typography.labelSmall)
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutSectionHeader(title: String) {
    Text(
        text = title,
        color = MaterialTheme.colorScheme.primary,
        fontFamily = ActiveAppFontFamily,
        fontSize = 14.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = (-0.25).sp,
        modifier = Modifier.padding(start = 8.dp, bottom = 8.dp)
    )
}

@Composable
private fun LinkRowContent(link: AboutLinkData) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 62.dp)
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
                imageVector = link.icon,
                contentDescription = null,
                containerColor = colorScheme.primaryContainer,
                contentColor = colorScheme.onPrimaryContainer,
                shape = link.badgeShape,
                size = 42.dp,
                iconSize = 20.dp
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = link.title,
                    color = colorScheme.onSurface,
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = link.subtitle,
                    color = colorScheme.onSurfaceVariant,
                    fontFamily = ActiveAppFontFamily,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            Icons.AutoMirrored.Filled.OpenInNew,
            contentDescription = null,
            tint = colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun InfoRowContent(
    label: String,
    value: String
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = colorScheme.onSurfaceVariant,
            fontFamily = ActiveAppFontFamily,
            fontSize = 13.sp,
            modifier = Modifier.padding(end = 12.dp)
        )
        Text(
            text = value,
            color = colorScheme.onSurface,
            fontFamily = ActiveAppFontFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            style = tabularTextStyle(MaterialTheme.typography.bodyMedium),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}
