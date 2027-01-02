package com.akshay.musicplayer.data.remote.stream

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import com.akshay.musicplayer.data.remote.NetworkMonitor
import com.akshay.musicplayer.ui.utils.AppDiagnostics
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.resume

@android.annotation.SuppressLint("StaticFieldLeak")
object OnlineStreamExtractor {
    private const val TAG = "MUESO_STREAM_EXTRACTOR"
    private const val COLD_RESOLVE_TIMEOUT_MS = 15_000L
    private const val WARM_RESOLVE_TIMEOUT_MS = 8_000L
    private const val BUNDLE_READY_WAIT_STEPS = 50
    private const val BUNDLE_READY_WAIT_DELAY_MS = 100L
    private const val FETCH_RETRY_DELAY_MS = 400L
    private const val WEBVIEW_RESET_COOLDOWN_MS = 30_000L

    private sealed class ResolveAttempt {
        data class Success(val url: String) : ResolveAttempt()
        data class Error(val message: String) : ResolveAttempt()
        data class TimedOut(val timeoutMs: Long) : ResolveAttempt()
        data object Unavailable : ResolveAttempt()
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val streamCache = ConcurrentHashMap<String, String>()
    private val resolveMutex = Mutex()
    private val nextRequestId = AtomicLong(0L)
    private val pendingRequests = ConcurrentHashMap<String, CancellableContinuation<ResolveAttempt>>()

    @android.annotation.SuppressLint("StaticFieldLeak")
    private var persistentWebView: WebView? = null
    @Volatile
    private var isBundleLoaded = false
    @Volatile
    private var isSessionWarm = false
    @Volatile
    private var lastWebViewResetMs = 0L

    fun cacheStreamUrl(videoId: String, url: String) {
        if (videoId.isNotBlank() && url.isNotBlank()) {
            val cleanUrl = cleanStreamUrl(url)
            streamCache[videoId] = cleanUrl
            val clen = extractClen(cleanUrl)
            Log.d(TAG, "Cached stream URL for videoId=$videoId (clen=${if (clen != null) "${clen / (1024*1024)}MB" else "unknown"})")
        }
    }

    fun isStreamUrlValid(url: String): Boolean {
        if (url.isBlank() || !url.startsWith("http")) return false
        val expireStr = try {
            Uri.parse(url).getQueryParameter("expire")
        } catch (_: Exception) { null }
        if (expireStr != null) {
            val expireSec = expireStr.toLongOrNull() ?: 0L
            val currentSec = System.currentTimeMillis() / 1000L
            if (currentSec >= expireSec - 60L) {
                return false
            }
        }
        return true
    }

    fun getCachedStreamUrl(videoId: String): String? {
        val url = streamCache[videoId] ?: return null
        if (!isStreamUrlValid(url)) {
            streamCache.remove(videoId)
            return null
        }
        return url
    }

    fun invalidateCache(videoId: String) {
        streamCache.remove(videoId)
    }

    fun clearAllCache() {
        streamCache.clear()
    }

    fun cleanStreamUrl(url: String): String {
        if (url.isBlank() || !url.startsWith("http")) return url
        return try {
            val uri = Uri.parse(url)
            val paramNames = uri.queryParameterNames
            if (!paramNames.contains("range") && !paramNames.contains("rn") && !paramNames.contains("rbuf")) {
                return url
            }
            val builder = uri.buildUpon().clearQuery()
            for (name in paramNames) {
                if (name != "range" && name != "rn" && name != "rbuf") {
                    for (value in uri.getQueryParameters(name)) {
                        builder.appendQueryParameter(name, value)
                    }
                }
            }
            builder.build().toString()
        } catch (_: Exception) {
            url
        }
    }

    fun extractClen(url: String): Long? {
        return try {
            Uri.parse(url).getQueryParameter("clen")?.toLongOrNull()
        } catch (_: Exception) {
            null
        }
    }

    fun init(context: Context) {
        if (persistentWebView != null) return
        if (Looper.myLooper() == Looper.getMainLooper()) {
            ensureInitialized(context)
        } else {
            mainHandler.post { ensureInitialized(context) }
        }
    }

    private fun ensureInitialized(context: Context) {
        val appContext = context.applicationContext
        if (persistentWebView != null) return
        if (Looper.myLooper() != Looper.getMainLooper()) {
            mainHandler.post { ensureInitialized(appContext) }
            return
        }

        try {
            val wv = WebView(appContext)
            persistentWebView = wv

            @android.annotation.SuppressLint("SetJavaScriptEnabled")
            wv.settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                allowFileAccess = false
                allowContentAccess = false
                @Suppress("DEPRECATION")
                allowFileAccessFromFileURLs = false
                @Suppress("DEPRECATION")
                allowUniversalAccessFromFileURLs = false
            }

            class AndroidBridge {
                @JavascriptInterface
                fun onReady() {
                    Log.d(TAG, "Headless resolver JS bundle loaded and ready")
                    isBundleLoaded = true
                }

                @JavascriptInterface
                fun onResolved(id: String, requestId: String, streamUrl: String, mimeType: String) {
                    Log.d(TAG, "JS resolver successfully resolved audio stream for $id (mime=$mimeType)")
                    val clean = cleanStreamUrl(streamUrl)
                    cacheStreamUrl(id, clean)
                    isSessionWarm = true
                    val cont = pendingRequests.remove(requestId)
                    try {
                        if (cont != null && cont.isActive) {
                            cont.resume(ResolveAttempt.Success(clean))
                        }
                    } catch (e: Exception) {
                        Log.w(TAG, "Continuation resume ignored for $id (already completed or cancelled): ${e.message}")
                    }
                }

                @JavascriptInterface
                fun onError(id: String, requestId: String, error: String) {
                    Log.w(TAG, "JS resolver error for $id: $error")
                    val cont = pendingRequests.remove(requestId)
                    try {
                        if (cont != null && cont.isActive) {
                            cont.resume(ResolveAttempt.Error(error))
                        }
                    } catch (e: Exception) {
                        Log.w(TAG, "Continuation resume ignored for $id (already completed or cancelled): ${e.message}")
                    }
                }
            }

            wv.addJavascriptInterface(AndroidBridge(), "AndroidBridge")

            wv.webChromeClient = object : WebChromeClient() {
                override fun onConsoleMessage(cm: ConsoleMessage?): Boolean {
                    Log.d("MUESO_WV_CONSOLE", "${cm?.message()} (${cm?.sourceId()}:${cm?.lineNumber()})")
                    return true
                }
            }

            wv.webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                    val reqUrl = request?.url?.toString() ?: return null
                    if (reqUrl.contains("yt_resolver.bundle.js")) {
                        return try {
                            val stream = appContext.assets.open("yt_resolver.bundle.js")
                            WebResourceResponse("application/javascript", "UTF-8", stream)
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed to load bundle from assets", e)
                            AppDiagnostics.logE(TAG, "Failed to load yt_resolver.bundle.js from assets", e)
                            null
                        }
                    }
                    return super.shouldInterceptRequest(view, request)
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    view?.evaluateJavascript("if (window.YtResolver && window.AndroidBridge) { window.AndroidBridge.onReady(); }", null)
                }

                override fun onRenderProcessGone(view: WebView?, detail: android.webkit.RenderProcessGoneDetail?): Boolean {
                    if (view !== persistentWebView) return true
                    Log.w(TAG, "Headless resolver WebView render process gone; resetting instance")
                    AppDiagnostics.logW(TAG, "Headless resolver WebView render process gone (didCrash=${detail?.didCrash()})")
                    resetWebView(appContext, reason = "WebView render process gone", reinit = false)
                    return true
                }
            }

            val html = """
                <!DOCTYPE html>
                <html>
                <head>
                    <meta charset="utf-8">
                    <script src="https://www.youtube.com/yt_resolver.bundle.js" onload="if (window.AndroidBridge && window.AndroidBridge.onReady) window.AndroidBridge.onReady();"></script>
                </head>
                <body>
                    <script>
                        window.resolveTrack = async function(videoId, requestId) {
                            try {
                                let attempts = 0;
                                while (!window.YtResolver && attempts < 50) {
                                    await new Promise(r => setTimeout(r, 100));
                                    attempts++;
                                }
                                if (!window.YtResolver) {
                                    throw new Error("YtResolver bundle not loaded after 5s");
                                }
                                console.log("[YT_RESOLVER] resolving for " + videoId);
                                const result = await window.YtResolver.resolveDownloadUrl(videoId);
                                console.log("[YT_RESOLVER] resolved successfully for " + videoId);
                                if (window.AndroidBridge) {
                                    window.AndroidBridge.onResolved(videoId, requestId, result.url, result.mimeType || "audio/mp4");
                                }
                            } catch (e) {
                                console.error("[YT_RESOLVER] resolveTrack error: " + (e.stack || e.message || e));
                                if (window.AndroidBridge) {
                                    window.AndroidBridge.onError(videoId, requestId, e.message || String(e));
                                }
                            }
                        };
                        window.addEventListener("load", function() {
                            if (window.YtResolver && window.AndroidBridge && window.AndroidBridge.onReady) {
                                window.AndroidBridge.onReady();
                            }
                        });
                    </script>
                </body>
                </html>
            """.trimIndent()

            wv.loadDataWithBaseURL("https://www.youtube.com", html, "text/html", "UTF-8", null)
            Log.d(TAG, "Persistent headless resolver WebView created and loading bundle")
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing headless resolver WebView", e)
            AppDiagnostics.logE(TAG, "Error initializing headless resolver WebView", e)
        }
    }

    private fun failAllPendingRequests(reason: String) {
        val keys = pendingRequests.keys.toList()
        for (key in keys) {
            val cont = pendingRequests.remove(key) ?: continue
            try {
                if (cont.isActive) {
                    cont.resume(ResolveAttempt.Error(reason))
                }
            } catch (_: Exception) {}
        }
    }

    private fun resetWebView(appContext: Context, reason: String, reinit: Boolean) {
        val old = persistentWebView
        persistentWebView = null
        isBundleLoaded = false
        isSessionWarm = false
        if (old != null) {
            try {
                old.stopLoading()
                old.removeJavascriptInterface("AndroidBridge")
                old.loadUrl("about:blank")
                old.destroy()
            } catch (_: Exception) {}
        }
        failAllPendingRequests(reason)
        if (reinit) {
            ensureInitialized(appContext)
        }
    }

    private fun isTransientFetchError(error: String): Boolean {
        return error.contains("Failed to fetch", ignoreCase = true) ||
            error.contains("NetworkError", ignoreCase = true) ||
            error.contains("YtResolver bundle not loaded", ignoreCase = true)
    }

    private suspend fun runSingleAttempt(appContext: Context, videoId: String): ResolveAttempt {
        ensureInitialized(appContext)

        var waitCount = 0
        while (!isBundleLoaded && waitCount < BUNDLE_READY_WAIT_STEPS) {
            delay(BUNDLE_READY_WAIT_DELAY_MS)
            waitCount++
        }

        val wv = persistentWebView
        if (wv == null) {
            Log.w(TAG, "persistentWebView is null, cannot extract stream for $videoId")
            AppDiagnostics.logW(TAG, "Stream resolve aborted for $videoId: persistentWebView is null")
            return ResolveAttempt.Unavailable
        }

        val timeoutMs = if (isSessionWarm) WARM_RESOLVE_TIMEOUT_MS else COLD_RESOLVE_TIMEOUT_MS
        val requestId = nextRequestId.incrementAndGet().toString()
        val jsVideoId = JSONObject.quote(videoId)
        val jsRequestId = JSONObject.quote(requestId)

        return withTimeoutOrNull(timeoutMs) {
            suspendCancellableCoroutine { continuation ->
                pendingRequests[requestId] = continuation
                continuation.invokeOnCancellation {
                    pendingRequests.remove(requestId)
                }
                wv.evaluateJavascript("window.resolveTrack($jsVideoId, $jsRequestId);", null)
            }
        } ?: ResolveAttempt.TimedOut(timeoutMs)
    }

    private fun logFinalFailure(videoId: String, attempt: ResolveAttempt) {
        when (attempt) {
            is ResolveAttempt.TimedOut -> {
                AppDiagnostics.logW(TAG, "Stream resolve timed out after ${attempt.timeoutMs / 1000L}s for $videoId")
            }
            is ResolveAttempt.Error -> {
                AppDiagnostics.logW(TAG, "Stream resolve failed for $videoId: ${attempt.message.take(160)}")
            }
            is ResolveAttempt.Success, is ResolveAttempt.Unavailable -> Unit
        }
    }

    /**
     * Resolves the playable audio stream URL for [videoId].
     * 1. Checks in-memory cache first.
     * 2. Executes the bundled YouTube/BotGuard/Innertube decipherer inside a persistent headless WebView.
     */
    suspend fun extractAudioStream(context: Context, videoId: String): String? {
        if (videoId.isBlank()) return null

        // 1. Instant check in cache
        val cached = getCachedStreamUrl(videoId)
        if (!cached.isNullOrBlank()) {
            Log.d(TAG, "Found in-memory cached stream for $videoId")
            return cached
        }

        val appContext = context.applicationContext

        // 2. Headless WebView extraction via bundled Innertube + BotGuard (one at a time, matching Zuno's withDownloadLock)
        return resolveMutex.withLock {
            val cachedInLock = getCachedStreamUrl(videoId)
            if (!cachedInLock.isNullOrBlank()) {
                return@withLock cachedInLock
            }

            withContext(Dispatchers.Main) {
                val firstAttempt = runSingleAttempt(appContext, videoId)
                if (firstAttempt is ResolveAttempt.Success) {
                    return@withContext firstAttempt.url
                }

                if (firstAttempt is ResolveAttempt.Error &&
                    isTransientFetchError(firstAttempt.message) &&
                    NetworkMonitor.isConnected()
                ) {
                    val retryAttempt = if (!isSessionWarm) {
                        // getYt() in yt_resolver.bundle.js caches a rejected promise forever;
                        // reset the WebView (cooldown-guarded) so the retry gets a fresh bundle.
                        val now = SystemClock.elapsedRealtime()
                        if (lastWebViewResetMs == 0L || now - lastWebViewResetMs >= WEBVIEW_RESET_COOLDOWN_MS) {
                            lastWebViewResetMs = now
                            Log.w(TAG, "Resetting headless resolver WebView after cold fetch failure for $videoId: ${firstAttempt.message}")
                            resetWebView(appContext, reason = "Resetting WebView after fetch failure", reinit = true)
                            runSingleAttempt(appContext, videoId)
                        } else {
                            firstAttempt
                        }
                    } else {
                        Log.w(TAG, "Retrying stream resolve after transient fetch error for $videoId: ${firstAttempt.message}")
                        delay(FETCH_RETRY_DELAY_MS)
                        runSingleAttempt(appContext, videoId)
                    }

                    if (retryAttempt is ResolveAttempt.Success) {
                        return@withContext retryAttempt.url
                    }
                    logFinalFailure(videoId, retryAttempt)
                    return@withContext null
                }

                logFinalFailure(videoId, firstAttempt)
                null
            }
        }
    }
}
