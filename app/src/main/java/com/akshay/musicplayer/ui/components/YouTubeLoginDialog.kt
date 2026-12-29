package com.akshay.musicplayer.ui.components

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.util.Log
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.akshay.musicplayer.ui.theme.ExpressiveCookie9Shape
import com.akshay.musicplayer.ui.theme.ExpressivePillShape
import com.akshay.musicplayer.ui.theme.ExpressiveSquircleShape
import com.akshay.musicplayer.ui.theme.ActiveAppFontFamily

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun YouTubeLoginDialog(
    cleanSession: Boolean = false,
    onDismiss: () -> Unit,
    onLoginSuccess: (cookieString: String, userName: String?) -> Unit
) {
    val context = LocalContext.current
    val snackbar = LocalAppSnackbar.current
    var isLoading by remember { mutableStateOf(true) }
    var webViewInstance by remember { mutableStateOf<WebView?>(null) }

    val colorScheme = MaterialTheme.colorScheme
    val headerBg = colorScheme.surfaceContainer
    val onSurface = colorScheme.onSurface
    val onSurfaceVariant = colorScheme.onSurfaceVariant
    val buttonBg = colorScheme.surfaceContainerHighest

    val showFeedback: (String) -> Unit = { message ->
        snackbar?.show(message) ?: Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = colorScheme.surface
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Borderless HCT Tonal Header Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(headerBg)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ExpressiveIconBadge(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        containerColor = buttonBg,
                        contentColor = onSurface,
                        shape = ExpressiveCookie9Shape,
                        size = 40.dp,
                        iconSize = 20.dp,
                        onClick = onDismiss
                    )

                    Spacer(modifier = Modifier.width(4.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Connect YouTube Music",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = ActiveAppFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp,
                                letterSpacing = (-0.3).sp
                            ),
                            color = onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Sync your Liked Songs & Playlists",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = ActiveAppFontFamily
                            ),
                            color = onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (isLoading) {
                        Box(
                            modifier = Modifier
                                .clip(ExpressivePillShape)
                                .background(colorScheme.primaryContainer)
                                .padding(6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            ExpressiveLoadingIndicator(
                                size = 24.dp,
                                color = colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    ExpressiveIconBadge(
                        imageVector = Icons.Default.AccountCircle,
                        contentDescription = "Switch Account",
                        containerColor = buttonBg,
                        contentColor = onSurface,
                        shape = ExpressiveSquircleShape,
                        size = 40.dp,
                        iconSize = 20.dp,
                        onClick = {
                            val cm = CookieManager.getInstance()
                            cm.removeAllCookies {
                                cm.flush()
                                android.webkit.WebStorage.getInstance().deleteAllData()
                                webViewInstance?.clearCache(true)
                                webViewInstance?.clearHistory()
                                webViewInstance?.loadUrl("https://accounts.google.com/AddSession?continue=https://music.youtube.com/")
                            }
                            showFeedback("Session cleared. Sign into another account")
                        }
                    )

                    ExpressiveIconBadge(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Reload",
                        containerColor = buttonBg,
                        contentColor = onSurface,
                        shape = ExpressiveSquircleShape,
                        size = 40.dp,
                        iconSize = 20.dp,
                        onClick = { webViewInstance?.reload() }
                    )
                }

                // WebView Container
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                webViewInstance = this
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.setSupportZoom(true)
                                settings.builtInZoomControls = true
                                settings.displayZoomControls = false
                                settings.userAgentString =
                                    "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Mobile Safari/537.36"

                                val cookieManager = CookieManager.getInstance()
                                cookieManager.setAcceptCookie(true)
                                cookieManager.setAcceptThirdPartyCookies(this, true)

                                webViewClient = object : WebViewClient() {
                                    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                        isLoading = true
                                        super.onPageStarted(view, url, favicon)
                                    }

                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        isLoading = false
                                        super.onPageFinished(view, url)

                                        val currentUrl = url ?: ""
                                        if (currentUrl.contains("music.youtube.com")) {
                                            val ytmCookies = cookieManager.getCookie("https://music.youtube.com") ?: ""
                                            if (ytmCookies.contains("SAPISID") || ytmCookies.contains("__Secure-1PAPISID") || ytmCookies.contains("SID")) {
                                                Log.d("MUESO_YTM_LOGIN", "Authenticated cookies detected on music.youtube.com")
                                                showFeedback("YouTube Music Connected Successfully!")
                                                onLoginSuccess(ytmCookies, null)
                                                onDismiss()
                                            }
                                        }
                                    }

                                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                        val nextUrl = request?.url?.toString() ?: ""
                                        if (nextUrl.contains("music.youtube.com")) {
                                            val cookies = cookieManager.getCookie("https://music.youtube.com") ?: ""
                                            if (cookies.contains("SAPISID") || cookies.contains("__Secure-1PAPISID") || cookies.contains("SID")) {
                                                Log.d("MUESO_YTM_LOGIN", "Captured valid auth cookies before redirect to music.youtube.com")
                                                showFeedback("YouTube Music Connected Successfully!")
                                                onLoginSuccess(cookies, null)
                                                onDismiss()
                                                return true
                                            }
                                        }
                                        return false
                                    }
                                }

                                if (cleanSession) {
                                    cookieManager.removeAllCookies {
                                        cookieManager.flush()
                                        android.webkit.WebStorage.getInstance().deleteAllData()
                                        loadUrl("https://accounts.google.com/ServiceLogin?continue=https://music.youtube.com/")
                                    }
                                } else {
                                    loadUrl("https://accounts.google.com/AccountChooser?continue=https://music.youtube.com/")
                                }
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}
