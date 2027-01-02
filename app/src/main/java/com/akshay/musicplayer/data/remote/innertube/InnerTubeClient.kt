package com.akshay.musicplayer.data.remote.innertube

import android.util.Log
import com.akshay.musicplayer.ui.utils.AppDiagnostics
import com.akshay.musicplayer.ui.viewmodel.managers.SettingsManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Thread-safe guest cookie jar for YouTube / YouTube Music session continuity.
 * Persists only allowlisted anonymous guest cookies in a dedicated SharedPreferences file
 * (`mueso_guest_cookies`), completely separate from `mueso_yt_auth.xml`.
 *
 * When [bypassForAuth] is true (authenticated session active), guest cookies are neither
 * loaded onto requests (avoiding OkHttp BridgeInterceptor overwriting an explicit auth
 * Cookie header) nor saved from responses.
 */
class GuestCookieJar(
    private val prefsProvider: (() -> android.content.SharedPreferences?)? = {
        try {
            com.akshay.musicplayer.AppContainer.getContext()
                .getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE)
        } catch (_: Exception) {
            null
        }
    }
) : CookieJar {

    companion object {
        private const val TAG = "MUESO_COOKIE_JAR"
        const val PREFS_NAME = "mueso_guest_cookies"
        private const val KEY_COOKIES = "guest_cookies_json"
        private val PERSISTED_GUEST_COOKIES = setOf(
            "VISITOR_INFO1_LIVE",
            "YSC",
            "PREF",
            "SOCS",
            "CONSENT"
        )
    }

    private val lock = Any()
    private var loadedFromPrefs = false
    private val cookies = mutableListOf<Cookie>()

    @Volatile
    var bypassForAuth: Boolean = false

    private fun ensureLoadedLocked() {
        if (loadedFromPrefs) return
        loadedFromPrefs = true
        val prefs = try { prefsProvider?.invoke() } catch (_: Exception) { null } ?: return
        val raw = prefs.getString(KEY_COOKIES, null) ?: return
        val now = System.currentTimeMillis()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val name = obj.optString("name").takeIf { it.isNotBlank() } ?: continue
                if (name !in PERSISTED_GUEST_COOKIES) continue
                val value = obj.optString("value")
                val domain = obj.optString("domain").takeIf { it.isNotBlank() } ?: continue
                val path = obj.optString("path").ifBlank { "/" }
                val expiresAt = obj.optLong("expiresAt", Long.MAX_VALUE)
                if (expiresAt <= now) continue
                val hostOnly = obj.optBoolean("hostOnly", false)
                val secure = obj.optBoolean("secure", false)
                val httpOnly = obj.optBoolean("httpOnly", false)

                val builder = Cookie.Builder()
                    .name(name)
                    .value(value)
                    .path(path)
                if (hostOnly) builder.hostOnlyDomain(domain) else builder.domain(domain)
                if (expiresAt < Long.MAX_VALUE) builder.expiresAt(expiresAt)
                if (secure) builder.secure()
                if (httpOnly) builder.httpOnly()

                cookies.add(builder.build())
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to restore guest cookies from prefs", e)
        }
    }

    private fun persistLocked() {
        val prefs = try { prefsProvider?.invoke() } catch (_: Exception) { null } ?: return
        val now = System.currentTimeMillis()
        try {
            val arr = JSONArray()
            for (cookie in cookies) {
                if (cookie.name !in PERSISTED_GUEST_COOKIES) continue
                if (cookie.expiresAt <= now) continue
                val obj = JSONObject()
                obj.put("name", cookie.name)
                obj.put("value", cookie.value)
                obj.put("domain", cookie.domain)
                obj.put("path", cookie.path)
                obj.put("expiresAt", cookie.expiresAt)
                obj.put("hostOnly", cookie.hostOnly)
                obj.put("secure", cookie.secure)
                obj.put("httpOnly", cookie.httpOnly)
                arr.put(obj)
            }
            prefs.edit().putString(KEY_COOKIES, arr.toString()).apply()
        } catch (e: Exception) {
            Log.w(TAG, "Failed to persist guest cookies", e)
        }
    }

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        if (bypassForAuth || cookies.isEmpty()) return
        val now = System.currentTimeMillis()
        synchronized(lock) {
            ensureLoadedLocked()
            var changed = false
            var persistNeeded = false
            for (newCookie in cookies) {
                // Never store non-allowlisted cookies if they look like auth cookies
                val removed = this.cookies.removeAll { existing ->
                    existing.name == newCookie.name &&
                        existing.domain == newCookie.domain &&
                        existing.path == newCookie.path
                }
                if (removed) {
                    changed = true
                    if (newCookie.name in PERSISTED_GUEST_COOKIES) persistNeeded = true
                }
                if (newCookie.expiresAt > now) {
                    // Only keep allowlisted guest cookies in jar to avoid ever capturing auth cookies
                    if (newCookie.name in PERSISTED_GUEST_COOKIES) {
                        this.cookies.add(newCookie)
                        changed = true
                        persistNeeded = true
                    }
                }
            }
            if (changed && persistNeeded) {
                persistLocked()
            }
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        if (bypassForAuth) return emptyList()
        val now = System.currentTimeMillis()
        synchronized(lock) {
            ensureLoadedLocked()
            val removedExpired = cookies.removeAll { it.expiresAt <= now }
            if (removedExpired) {
                persistLocked()
            }
            return cookies.filter { it.matches(url) }
        }
    }

    fun hasCookiesFor(url: HttpUrl): Boolean = loadForRequest(url).isNotEmpty()

    fun clear() {
        synchronized(lock) {
            cookies.clear()
            loadedFromPrefs = true
            try {
                prefsProvider?.invoke()?.edit()?.clear()?.apply()
            } catch (e: Exception) {
                Log.w(TAG, "Failed to clear guest cookies prefs", e)
            }
        }
    }
}

class InnerTubeClient(
    httpClient: OkHttpClient = OkHttpClient.Builder()
        .cookieJar(GuestCookieJar())
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build(),
    var settingsManager: SettingsManager? = null,
    val guestCookieJar: GuestCookieJar = (httpClient.cookieJar as? GuestCookieJar) ?: GuestCookieJar()
) {
    companion object {
        private const val TAG = "MUESO_INNERTUBE"
        private const val YTM_BASE_URL = "https://music.youtube.com/youtubei/v1"
        private const val YTM_SW_JS_DATA_URL = "https://music.youtube.com/sw.js_data"
        private const val USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Safari/537.36"
        private const val CLIENT_VERSION = "1.20261117.06.00"
        private const val CLIENT_NAME = "WEB_REMIX"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private const val PREFS_NAME = "mueso_prefs"
        private const val KEY_VISITOR_DATA = "visitor_data"
        private const val KEY_GUEST_PERSONALIZATION = "guest_personalization_enabled"
        private const val MAX_PLAYBACK_TRACKING_CACHE = 20

        // Official LastWave InnerTube search filters (base64 protobuf)
        const val SONG_SEARCH_FILTER = "EgWKAQIIAWoKEAkQBRAKEAMQBA=="
        const val ARTIST_SEARCH_FILTER = "EgWKAQIgAWoKEAkQBRAKEAMQBA=="
        const val ALBUM_SEARCH_FILTER = "EgWKAQIYAWoKEAkQBRAKEAMQBA=="
        const val PLAYLIST_SEARCH_FILTER = "EgWKAQIoAWoKEAkQBRAKEAMQBA=="

        private const val MAX_CONCURRENT_SEARCHES = 3
        private const val SEARCH_COOLDOWN_BASE_MS = 30_000L
        private const val SEARCH_COOLDOWN_MAX_MS = 120_000L

        private val CPN_CHARS = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-_"
        private val VISITOR_DATA_JSON_REGEX = Regex("\"visitorData\"\\s*:\\s*\"([^\"]+)\"")
        private val VISITOR_DATA_TOKEN_REGEX = Regex("\"(Cgt[A-Za-z0-9_\\-=%+]{16,})\"")
        private val VIEWS_COUNT_REGEX = Regex("(?i)\\b\\d+(?:[.,]\\d+)?[kmb]?\\s+views\\b")
    }

    private data class PlaybackTrackingUrls(
        val playbackBaseUrl: String?,
        val watchtimeBaseUrl: String?,
        val ei: String?,
        val durationSec: Float
    )

    private val playbackTrackingCache = object : LinkedHashMap<String, PlaybackTrackingUrls>(
        MAX_PLAYBACK_TRACKING_CACHE,
        0.75f,
        true
    ) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, PlaybackTrackingUrls>?): Boolean {
            return size > MAX_PLAYBACK_TRACKING_CACHE
        }
    }

    private fun trackingCacheKey(videoId: String, cpn: String): String = "$videoId|$cpn"

    private val searchSemaphore = Semaphore(MAX_CONCURRENT_SEARCHES)
    private val searchCircuitLock = Any()

    @Volatile
    private var searchCircuitOpenUntilMs: Long = 0L

    @Volatile
    private var consecutiveSearch403Count: Int = 0

    fun isSearchCircuitOpen(): Boolean = System.currentTimeMillis() < searchCircuitOpenUntilMs

    private fun authModeTag(): String {
        val loggedIn = isLoggedIn()
        val hasVisitor = !getVisitorData().isNullOrBlank()
        return when {
            loggedIn -> "auth=loggedIn"
            hasVisitor -> "auth=guest(visitorData=set)"
            else -> "auth=guest(visitorData=none)"
        }
    }

    private fun extractSanitizedErrorSummary(body: String?): String? {
        if (body.isNullOrBlank()) return null
        return try {
            val json = JSONObject(body)
            val err = json.optJSONObject("error") ?: return null
            val status = err.optString("status").takeIf { it.isNotBlank() }
            val message = err.optString("message")
                .replace(Regex("[\\r\\n]+"), " ")
                .trim()
                .takeIf { it.isNotBlank() }
                ?.take(120)
            listOfNotNull(
                status?.let { "status=$it" },
                message?.let { "msg=\"$it\"" }
            ).joinToString(" ").takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    private fun logHttpFailure(
        endpoint: String,
        code: Int,
        responseBody: String? = null,
        contextNote: String? = null
    ) {
        val errDetail = extractSanitizedErrorSummary(responseBody)
        val msg = buildString {
            append(endpoint).append(" HTTP ").append(code)
            append(" [").append(authModeTag()).append("]")
            if (!contextNote.isNullOrBlank()) {
                append(" (").append(contextNote).append(")")
            }
            if (!errDetail.isNullOrBlank()) {
                append(" | ").append(errDetail)
            }
        }
        AppDiagnostics.logW(TAG, msg)
    }

    private fun recordSearchHttpStatus(
        code: Int,
        source: String,
        errorBody: String? = null,
        userInitiated: Boolean = true
    ) {
        if (code in 200..299) {
            synchronized(searchCircuitLock) {
                consecutiveSearch403Count = 0
                searchCircuitOpenUntilMs = 0L
            }
            return
        }
        if (code == 403 || code == 429) {
            val now = System.currentTimeMillis()
            val alreadyOpen: Boolean
            val cooldownMs: Long
            synchronized(searchCircuitLock) {
                alreadyOpen = now < searchCircuitOpenUntilMs
                if (!alreadyOpen) {
                    consecutiveSearch403Count = (consecutiveSearch403Count + 1).coerceAtMost(4)
                    val shift = (consecutiveSearch403Count - 1).coerceIn(0, 2)
                    cooldownMs = (SEARCH_COOLDOWN_BASE_MS shl shift).coerceAtMost(SEARCH_COOLDOWN_MAX_MS)
                    searchCircuitOpenUntilMs = now + cooldownMs
                } else {
                    cooldownMs = (searchCircuitOpenUntilMs - now).coerceAtLeast(0L)
                }
            }
            if (!alreadyOpen) {
                val originTag = if (userInitiated) "$source (user-initiated)" else source
                Log.w(TAG, "$originTag returned HTTP $code; opening background search circuit breaker for ${cooldownMs / 1000}s")
                logHttpFailure("/search", code, errorBody, "$originTag, bgCooldown=${cooldownMs / 1000}s")
            } else if (userInitiated) {
                Log.w(TAG, "$source (user-initiated) returned HTTP $code while background circuit breaker is open")
                logHttpFailure("/search", code, errorBody, "$source (user-initiated)")
            }
            if (!isLoggedIn() && (!alreadyOpen || userInitiated)) {
                // Clear potentially stale/rejected guest visitorData so the next request can recover without it
                setVisitorData(null)
            }
        } else {
            Log.w(TAG, "$source returned error code: $code")
            logHttpFailure("/search", code, errorBody, source)
        }
    }

    private suspend inline fun <T> withSearchGuard(
        defaultValue: T,
        userInitiated: Boolean = true,
        crossinline block: suspend () -> T
    ): T {
        if (userInitiated) {
            return block()
        }
        if (isSearchCircuitOpen()) return defaultValue
        return searchSemaphore.withPermit {
            if (isSearchCircuitOpen()) return@withPermit defaultValue
            block()
        }
    }

    private suspend fun <T> executeCancellable(
        request: Request,
        handle: (okhttp3.Response) -> T
    ): T {
        val call = httpClient.newCall(request)
        val cancelHandle = currentCoroutineContext()[Job]?.invokeOnCompletion { cause ->
            if (cause is CancellationException) {
                call.cancel()
            }
        }
        return try {
            call.execute().use(handle)
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            throw e
        } finally {
            cancelHandle?.dispose()
        }
    }

    private suspend fun executeSearchJson(
        source: String,
        userInitiated: Boolean,
        buildPayload: () -> JSONObject
    ): JSONObject? {
        val hadGuestVisitor = !isLoggedIn() && !getVisitorData().isNullOrBlank()
        val request = buildBaseRequest("search", buildPayload())
        var shouldRetryWithoutVisitor = false

        val firstResult = executeCancellable(request) { response ->
            if (!response.isSuccessful) {
                val errBody = response.body?.string()
                recordSearchHttpStatus(response.code, source, errBody, userInitiated = userInitiated)
                if (userInitiated && response.code == 403 && hadGuestVisitor) {
                    shouldRetryWithoutVisitor = true
                }
                return@executeCancellable null
            }
            recordSearchHttpStatus(response.code, source, userInitiated = userInitiated)
            val json = JSONObject(response.body?.string() ?: return@executeCancellable null)
            extractVisitorData(response, json)
            json
        }
        if (firstResult != null || !shouldRetryWithoutVisitor) {
            return firstResult
        }

        currentCoroutineContext().ensureActive()
        setVisitorData(null)
        val retryRequest = buildBaseRequest("search", buildPayload())
        return executeCancellable(retryRequest) { response ->
            if (!response.isSuccessful) {
                val errBody = response.body?.string()
                recordSearchHttpStatus(response.code, "$source-retry", errBody, userInitiated = userInitiated)
                return@executeCancellable null
            }
            recordSearchHttpStatus(response.code, "$source-retry", userInitiated = userInitiated)
            val json = JSONObject(response.body?.string() ?: return@executeCancellable null)
            extractVisitorData(response, json)
            json
        }
    }

    @Volatile
    private var cachedVisitorData: String? = null
    @Volatile
    private var localGuestPersonalizationEnabled: Boolean = false

    private fun getFallbackPrefs(): android.content.SharedPreferences? {
        return try {
            com.akshay.musicplayer.AppContainer.getContext().getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE)
        } catch (_: Exception) {
            null
        }
    }

    var isGuestPersonalizationEnabled: Boolean
        get() = settingsManager?.isGuestPersonalizationEnabled?.value
            ?: getFallbackPrefs()?.getBoolean(KEY_GUEST_PERSONALIZATION, false)
            ?: localGuestPersonalizationEnabled
        set(value) {
            localGuestPersonalizationEnabled = value
            settingsManager?.setGuestPersonalizationEnabled(value)
                ?: getFallbackPrefs()?.edit()?.putBoolean(KEY_GUEST_PERSONALIZATION, value)?.apply()
        }

    fun getVisitorData(): String? {
        // Always return visitorData when available — it's a session token needed
        // for continuation requests, not just a personalization feature.
        // Re-read SharedPreferences (in-memory map on Android) so updates/clears
        // from other InnerTubeClient instances are observed immediately.
        val sm = settingsManager
        val fromPrefs = if (sm != null) {
            sm.getVisitorData()
        } else {
            val prefs = getFallbackPrefs() ?: return cachedVisitorData
            prefs.getString(KEY_VISITOR_DATA, null)
        }
        if (fromPrefs != cachedVisitorData) {
            cachedVisitorData = fromPrefs
        }
        return fromPrefs
    }

    @Synchronized
    fun setVisitorData(visitorData: String?) {
        val normalized = visitorData?.takeIf { it.isNotBlank() }
        if (normalized == cachedVisitorData) {
            val currentPref = settingsManager?.getVisitorData()
                ?: getFallbackPrefs()?.getString(KEY_VISITOR_DATA, null)
            if (currentPref == normalized) return
        }
        cachedVisitorData = normalized
        val sm = settingsManager
        if (sm != null) {
            sm.setVisitorData(normalized)
        } else {
            val prefs = getFallbackPrefs()
            if (normalized == null) {
                prefs?.edit()?.remove(KEY_VISITOR_DATA)?.apply()
            } else {
                prefs?.edit()?.putString(KEY_VISITOR_DATA, normalized)?.apply()
            }
        }
    }

    @Synchronized
    fun clearGuestSession() {
        cachedVisitorData = null
        settingsManager?.setVisitorData(null)
        getFallbackPrefs()?.edit()?.remove(KEY_VISITOR_DATA)?.apply()
        guestCookieJar.clear()
        synchronized(playbackTrackingCache) {
            playbackTrackingCache.clear()
        }
        Log.d(TAG, "Cleared anonymous guest session visitor token, cookies, and playback cache")
    }

    fun extractVisitorData(response: okhttp3.Response? = null, json: JSONObject? = null) {
        // Always extract visitorData — it's a session token needed for continuations
        val headerToken = response?.header("X-Goog-Visitor-Id")?.takeIf { it.isNotBlank() }
            ?: response?.header("x-goog-visitor-id")?.takeIf { it.isNotBlank() }
        val jsonToken = json?.optJSONObject("responseContext")?.optString("visitorData")?.takeIf { it.isNotBlank() }
        val token = headerToken ?: jsonToken
        val current = getVisitorData()
        if (!token.isNullOrBlank() && token != current) {
            setVisitorData(token)
            Log.d(TAG, "Captured guest session visitorData: $token")
        }
    }

    /**
     * Bootstraps an anonymous guest session token from `https://music.youtube.com/sw.js_data`
     * when the current `visitorData` token is null or blank. Never overwrites an authenticated session.
     */
    suspend fun bootstrapVisitorSession(): String? = withContext(Dispatchers.IO) {
        if (isLoggedIn()) {
            return@withContext null
        }
        val existing = getVisitorData()
        if (!existing.isNullOrBlank()) {
            return@withContext existing
        }

        try {
            val request = Request.Builder()
                .url(YTM_SW_JS_DATA_URL)
                .header("User-Agent", USER_AGENT)
                .header("Origin", "https://music.youtube.com")
                .header("Referer", "https://music.youtube.com/")
                .header("Accept", "*/*")
                .get()
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.w(TAG, "bootstrapVisitorSession failed: sw.js_data returned HTTP ${response.code}")
                    logHttpFailure("sw.js_data", response.code, null, "bootstrapVisitorSession")
                    return@withContext null
                }
                val rawBody = response.body?.string().orEmpty()
                val headerToken = response.header("X-Goog-Visitor-Id")?.takeIf { it.isNotBlank() }
                    ?: response.header("x-goog-visitor-id")?.takeIf { it.isNotBlank() }
                val stripped = stripXssiPrefix(rawBody)
                val bodyToken = extractVisitorDataFromSwJsData(stripped)
                val token = bodyToken ?: headerToken
                if (token.isNullOrBlank()) {
                    Log.w(TAG, "bootstrapVisitorSession: HTTP ${response.code} but no visitorData found in sw.js_data")
                    AppDiagnostics.logW(TAG, "bootstrapVisitorSession: HTTP ${response.code} missing visitor token")
                    return@withContext null
                }
                if (isLoggedIn()) {
                    return@withContext null
                }
                if (token != getVisitorData()) {
                    setVisitorData(token)
                }
                Log.d(TAG, "bootstrapVisitorSession succeeded from sw.js_data (len=${token.length})")
                return@withContext token
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.w(TAG, "bootstrapVisitorSession failed", e)
            AppDiagnostics.logW(TAG, "bootstrapVisitorSession failed", e)
            return@withContext null
        }
    }

    private fun stripXssiPrefix(raw: String): String {
        val trimmed = raw.trimStart()
        return when {
            trimmed.startsWith(")]}'\r\n") -> trimmed.substring(6)
            trimmed.startsWith(")]}'\n") -> trimmed.substring(5)
            trimmed.startsWith(")]}'") -> trimmed.substring(4).trimStart('\r', '\n')
            else -> trimmed
        }
    }

    private fun extractVisitorDataFromSwJsData(body: String): String? {
        if (body.isBlank()) return null
        try {
            if (body.startsWith("[")) {
                val root = JSONArray(body)
                val candidate = root.optJSONArray(0)
                    ?.optJSONArray(2)
                    ?.optJSONArray(0)
                    ?.optJSONArray(0)
                    ?.optString(13)
                    ?.takeIf { it.isNotBlank() && it.startsWith("Cg") }
                if (candidate != null) return candidate
            }
        } catch (_: Exception) {
            // Fall through to regex extraction
        }
        return VISITOR_DATA_JSON_REGEX.find(body)?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }
            ?: VISITOR_DATA_TOKEN_REGEX.find(body)?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }
    }

    private val httpClient: OkHttpClient = httpClient.newBuilder()
        .apply {
            if (httpClient.cookieJar === CookieJar.NO_COOKIES) {
                cookieJar(guestCookieJar)
            }
        }
        .addInterceptor { chain ->
            val original = chain.request()
            val requestBuilder = original.newBuilder()
            // Only send guest visitorData when not authenticated; mixing guest visitorData
            // with auth Cookie/SAPISIDHASH can trigger HTTP 403 on InnerTube endpoints.
            if (!isLoggedIn()) {
                val visitor = getVisitorData()
                if (!visitor.isNullOrBlank() && original.header("X-Goog-Visitor-Id") == null) {
                    requestBuilder.header("X-Goog-Visitor-Id", visitor)
                }
            }
            val response = chain.proceed(requestBuilder.build())
            // Dedupe visitorData writes across concurrent successful responses in guest mode
            if (response.isSuccessful && !isLoggedIn()) {
                val headerToken = response.header("X-Goog-Visitor-Id")?.takeIf { it.isNotBlank() }
                    ?: response.header("x-goog-visitor-id")?.takeIf { it.isNotBlank() }
                if (!headerToken.isNullOrBlank() && headerToken != getVisitorData()) {
                    setVisitorData(headerToken)
                }
            }
            response
        }
        .build()

    /**
     * Reports playback start via `/youtubei/v1/player` + `/api/stats/playback` and caches
     * `videostatsWatchtimeUrl` under `videoId|cpn` for subsequent [reportWatchtime] calls.
     *
     * Returns the `cpn` used on real HTTP 2xx success, or `null` if skipped or failed.
     */
    suspend fun reportPlaybackStart(
        videoId: String,
        cpn: String = generateCpn()
    ): String? = withContext(Dispatchers.IO) {
        if (!isGuestPersonalizationEnabled || isLoggedIn() || videoId.isBlank() || cpn.isBlank()) {
            return@withContext null
        }
        try {
            if (getVisitorData().isNullOrBlank()) {
                bootstrapVisitorSession()
            }
            val payload = JSONObject().apply {
                put("context", buildContext())
                put("videoId", videoId)
                put("cpn", cpn)
                put("contentCheckOk", true)
                put("racyCheckOk", true)
                put("playbackContext", JSONObject().apply {
                    put("contentPlaybackContext", JSONObject().apply {
                        put("signatureTimestamp", System.currentTimeMillis() / 86_400_000L - 1L)
                    })
                })
            }
            val request = buildBaseRequest("player", payload)
            val tracking = httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errBody = response.body?.string()
                    Log.w(TAG, "reportPlaybackStart /player failed for $videoId with HTTP ${response.code}")
                    logHttpFailure("/player", response.code, errBody, "reportPlaybackStart:$videoId")
                    return@withContext null
                }
                val bodyStr = response.body?.string() ?: run {
                    Log.w(TAG, "reportPlaybackStart /player empty body for $videoId (HTTP ${response.code})")
                    AppDiagnostics.logW(TAG, "reportPlaybackStart /player empty body for $videoId (HTTP ${response.code})")
                    return@withContext null
                }
                val json = JSONObject(bodyStr)
                extractVisitorData(response, json)

                val playbackTracking = json.optJSONObject("playbackTracking")
                val playbackBaseUrl = playbackTracking
                    ?.optJSONObject("videostatsPlaybackUrl")
                    ?.optString("baseUrl")
                    ?.takeIf { it.isNotBlank() }
                val watchtimeBaseUrl = playbackTracking
                    ?.optJSONObject("videostatsWatchtimeUrl")
                    ?.optString("baseUrl")
                    ?.takeIf { it.isNotBlank() }
                val ei = playbackBaseUrl?.toHttpUrlOrNull()?.queryParameter("ei")?.takeIf { it.isNotBlank() }
                    ?: watchtimeBaseUrl?.toHttpUrlOrNull()?.queryParameter("ei")?.takeIf { it.isNotBlank() }
                    ?: json.optJSONObject("responseContext")?.optString("eventId")?.takeIf { it.isNotBlank() }
                val durationSec = json.optJSONObject("videoDetails")
                    ?.optString("lengthSeconds")
                    ?.toFloatOrNull()
                    ?: 0f

                PlaybackTrackingUrls(
                    playbackBaseUrl = playbackBaseUrl,
                    watchtimeBaseUrl = watchtimeBaseUrl,
                    ei = ei,
                    durationSec = durationSec
                )
            }

            val playbackUrl = tracking.playbackBaseUrl
            if (playbackUrl.isNullOrBlank()) {
                Log.w(TAG, "reportPlaybackStart: missing videostatsPlaybackUrl for $videoId (hasWatchtime=${!tracking.watchtimeBaseUrl.isNullOrBlank()})")
                AppDiagnostics.logW(TAG, "reportPlaybackStart: missing videostatsPlaybackUrl for $videoId")
                return@withContext null
            }

            val ok = sendPlaybackStatsPing(playbackUrl, videoId, cpn, tracking.ei)
            if (!ok) {
                return@withContext null
            }

            if (!tracking.watchtimeBaseUrl.isNullOrBlank()) {
                synchronized(playbackTrackingCache) {
                    playbackTrackingCache[trackingCacheKey(videoId, cpn)] = tracking
                }
            } else {
                Log.w(TAG, "reportPlaybackStart: missing videostatsWatchtimeUrl for $videoId")
            }

            Log.d(TAG, "Anonymous guest playback start reported for videoId=$videoId cpn=$cpn")
            return@withContext cpn
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.w(TAG, "reportPlaybackStart failed for videoId=$videoId", e)
            AppDiagnostics.logW(TAG, "reportPlaybackStart failed for videoId=$videoId", e)
            return@withContext null
        }
    }

    /**
     * Reports periodic or final watchtime via the cached `videostatsWatchtimeUrl` for `videoId|cpn`
     * without re-calling `/youtubei/v1/player`.
     */
    suspend fun reportWatchtime(
        videoId: String,
        cpn: String,
        cmtSec: Float,
        stSec: Float,
        etSec: Float,
        lenSec: Float,
        state: String,
        isFinal: Boolean = false
    ): Boolean = withContext(Dispatchers.IO) {
        if (!isGuestPersonalizationEnabled || isLoggedIn() || videoId.isBlank() || cpn.isBlank()) {
            return@withContext false
        }
        val key = trackingCacheKey(videoId, cpn)
        val tracking = synchronized(playbackTrackingCache) { playbackTrackingCache[key] }
        val watchtimeBaseUrl = tracking?.watchtimeBaseUrl
        if (watchtimeBaseUrl.isNullOrBlank()) {
            Log.w(TAG, "reportWatchtime: no cached videostatsWatchtimeUrl for videoId=$videoId cpn=$cpn")
            return@withContext false
        }

        try {
            val base = watchtimeBaseUrl.toHttpUrlOrNull() ?: run {
                Log.w(TAG, "reportWatchtime: invalid watchtimeBaseUrl for videoId=$videoId")
                return@withContext false
            }
            val effectiveLen = if (lenSec > 0f) lenSec else tracking.durationSec
            val urlBuilder = base.newBuilder()
                .setQueryParameter("ver", "2")
                .setQueryParameter("c", CLIENT_NAME)
                .setQueryParameter("cpn", cpn)
                .setQueryParameter("cmt", formatSeconds(cmtSec))
                .setQueryParameter("st", formatSeconds(stSec))
                .setQueryParameter("et", formatSeconds(etSec))
                .setQueryParameter("state", state.ifBlank { "playing" })

            if (effectiveLen > 0f) {
                urlBuilder.setQueryParameter("len", formatSeconds(effectiveLen))
            }
            if (isFinal) {
                urlBuilder.setQueryParameter("final", "1")
            }
            if (!tracking.ei.isNullOrBlank() && base.queryParameter("ei").isNullOrBlank()) {
                urlBuilder.setQueryParameter("ei", tracking.ei)
            }

            val visitor = getVisitorData()
            val preliminaryUrl = urlBuilder.build()
            val hasCookies = guestCookieJar.hasCookiesFor(preliminaryUrl)
            if (hasCookies) {
                urlBuilder.removeAllQueryParameters("visitor_data")
            } else if (!visitor.isNullOrBlank() && preliminaryUrl.queryParameter("visitor_data").isNullOrBlank()) {
                urlBuilder.setQueryParameter("visitor_data", visitor)
            }

            val requestBuilder = Request.Builder()
                .url(urlBuilder.build())
                .header("User-Agent", USER_AGENT)
                .header("Origin", "https://music.youtube.com")
                .header("Referer", "https://music.youtube.com/")
                .get()
            if (!visitor.isNullOrBlank()) {
                requestBuilder.header("X-Goog-Visitor-Id", visitor)
            }

            val ok = httpClient.newCall(requestBuilder.build()).execute().use { response ->
                if (response.isSuccessful) {
                    Log.d(TAG, "reportWatchtime OK (HTTP ${response.code}) for $videoId cpn=$cpn state=$state cmt=${formatSeconds(cmtSec)} final=$isFinal")
                } else {
                    Log.w(TAG, "reportWatchtime FAILED (HTTP ${response.code}) for $videoId cpn=$cpn state=$state final=$isFinal")
                    logHttpFailure("/api/stats/watchtime", response.code, null, "videoId=$videoId, state=$state, final=$isFinal")
                }
                response.isSuccessful
            }
            if (isFinal) {
                synchronized(playbackTrackingCache) {
                    playbackTrackingCache.remove(key)
                }
            }
            return@withContext ok
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.w(TAG, "reportWatchtime exception for videoId=$videoId cpn=$cpn", e)
            AppDiagnostics.logW(TAG, "reportWatchtime exception for videoId=$videoId", e)
            return@withContext false
        }
    }

    suspend fun reportPlayback(videoId: String): Boolean = reportPlaybackStart(videoId) != null

    private fun formatSeconds(value: Float): String {
        val safe = if (value.isFinite() && value >= 0f) value else 0f
        return String.format(Locale.US, "%.3f", safe)
    }

    private fun generateCpn(): String {
        return (1..16).map { CPN_CHARS.random() }.joinToString("")
    }

    private fun sendPlaybackStatsPing(
        baseUrl: String,
        videoId: String,
        cpn: String,
        ei: String?
    ): Boolean {
        return try {
            val base = baseUrl.toHttpUrlOrNull() ?: run {
                Log.w(TAG, "sendPlaybackStatsPing: invalid baseUrl for $videoId")
                return false
            }
            val urlBuilder = base.newBuilder()
                .setQueryParameter("ver", "2")
                .setQueryParameter("c", CLIENT_NAME)
                .setQueryParameter("cpn", cpn)
            if (!ei.isNullOrBlank() && base.queryParameter("ei").isNullOrBlank()) {
                urlBuilder.setQueryParameter("ei", ei)
            }
            val visitor = getVisitorData()
            val preliminaryUrl = urlBuilder.build()
            val hasCookies = guestCookieJar.hasCookiesFor(preliminaryUrl)
            if (hasCookies) {
                urlBuilder.removeAllQueryParameters("visitor_data")
            } else if (!visitor.isNullOrBlank() && preliminaryUrl.queryParameter("visitor_data").isNullOrBlank()) {
                urlBuilder.setQueryParameter("visitor_data", visitor)
            }
            val requestBuilder = Request.Builder()
                .url(urlBuilder.build())
                .header("User-Agent", USER_AGENT)
                .header("Origin", "https://music.youtube.com")
                .header("Referer", "https://music.youtube.com/")
                .get()
            if (!visitor.isNullOrBlank()) {
                requestBuilder.header("X-Goog-Visitor-Id", visitor)
            }
            httpClient.newCall(requestBuilder.build()).execute().use { response ->
                if (response.isSuccessful) {
                    Log.d(TAG, "Playback stats ping OK (HTTP ${response.code}) for $videoId cpn=$cpn hasCookies=$hasCookies")
                } else {
                    Log.w(TAG, "Playback stats ping FAILED (HTTP ${response.code}) for $videoId cpn=$cpn hasCookies=$hasCookies")
                    logHttpFailure("/api/stats/playback", response.code, null, "videoId=$videoId")
                }
                response.isSuccessful
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.w(TAG, "Failed to ping playback tracking URL for $videoId", e)
            AppDiagnostics.logW(TAG, "Playback tracking ping failed for $videoId", e)
            false
        }
    }

    @Volatile
    private var authCookie: String? = null

    fun setAuthCookie(cookie: String?) {
        this.authCookie = cookie
        guestCookieJar.bypassForAuth = !cookie.isNullOrBlank()
    }

    fun getAuthCookie(): String? = authCookie

    fun isLoggedIn(): Boolean {
        val c = authCookie
        return !c.isNullOrBlank() && (c.contains("SAPISID") || c.contains("__Secure-1PAPISID") || c.contains("SID"))
    }

    private fun extractCookieValue(cookieString: String?, key: String): String? {
        if (cookieString.isNullOrBlank()) return null
        val regex = Regex("(?:^|;\\s*)$key=([^;]+)")
        return regex.find(cookieString)?.groupValues?.getOrNull(1)
    }

    private fun getSapisidHash(sapisid: String, origin: String = "https://music.youtube.com"): String {
        val timestamp = System.currentTimeMillis() / 1000
        val payload = "$timestamp $sapisid $origin"
        val md = java.security.MessageDigest.getInstance("SHA-1")
        val digest = md.digest(payload.toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }
        return "$timestamp" + "_" + hex
    }

    private fun buildContext(): JSONObject {
        val userLocale = java.util.Locale.getDefault()
        val country = userLocale.country.takeIf { it.isNotBlank() } ?: "IN"
        val language = userLocale.language.takeIf { it.isNotBlank() } ?: "en"

        return JSONObject().apply {
            put("client", JSONObject().apply {
                put("clientName", CLIENT_NAME)
                put("clientVersion", CLIENT_VERSION)
                put("hl", language)
                put("gl", country)
                // Include guest visitorData only when not authenticated
                if (!isLoggedIn()) {
                    val visitor = getVisitorData()
                    if (!visitor.isNullOrBlank()) {
                        put("visitorData", visitor)
                    }
                }
            })
        }
    }

    private fun buildBaseRequest(endpoint: String, payload: JSONObject): Request {
        val separator = if (endpoint.contains("?")) "&" else "?"
        val url = "$YTM_BASE_URL/$endpoint${separator}prettyPrint=false"
        val requestBuilder = Request.Builder()
            .url(url)
            .header("Content-Type", "application/json")
            .header("User-Agent", USER_AGENT)
            .header("Referer", "https://music.youtube.com/")
            .header("Origin", "https://music.youtube.com")
            .header("X-Origin", "https://music.youtube.com")
            .header("X-YouTube-Client-Name", "67")
            .header("X-YouTube-Client-Version", CLIENT_VERSION)

        // Send guest visitorData header only when not authenticated
        if (!isLoggedIn()) {
            val visitor = getVisitorData()
            if (!visitor.isNullOrBlank()) {
                requestBuilder.header("X-Goog-Visitor-Id", visitor)
            }
        }

        val cookie = authCookie
        if (!cookie.isNullOrBlank()) {
            requestBuilder.header("Cookie", cookie)
            requestBuilder.header("X-Goog-AuthUser", "0")
            val sapisid = extractCookieValue(cookie, "SAPISID")
                ?: extractCookieValue(cookie, "__Secure-1PAPISID")
                ?: extractCookieValue(cookie, "__Secure-3PAPISID")

            if (!sapisid.isNullOrBlank()) {
                try {
                    val hash = getSapisidHash(sapisid)
                    requestBuilder.header("Authorization", "SAPISIDHASH $hash")
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to generate SAPISIDHASH for YouTube Music auth", e)
                }
            }
        }

        return requestBuilder
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()
    }

    // ==========================================
    // 1. SEARCH
    // ==========================================
    suspend fun search(
        query: String,
        filter: String? = null,
        userInitiated: Boolean = true
    ): List<InnerTubeTrack> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        if (cleanQuery.isBlank()) return@withContext emptyList()
        ensureActive()

        withSearchGuard(emptyList(), userInitiated = userInitiated) {
            try {
                val json = executeSearchJson("Search", userInitiated) {
                    JSONObject().apply {
                        put("context", buildContext())
                        put("query", cleanQuery)
                        if (!filter.isNullOrBlank()) {
                            put("params", filter)
                        }
                    }
                } ?: return@withSearchGuard emptyList()
                return@withSearchGuard parseSearchResults(json)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "Search failed for query: '$cleanQuery'", e)
                AppDiagnostics.logE(TAG, "Search failed", e)
                return@withSearchGuard emptyList()
            }
        }
    }

    private fun parseSearchResults(json: JSONObject): List<InnerTubeTrack> {
        val tracks = mutableListOf<InnerTubeTrack>()
        val seenVideoIds = mutableSetOf<String>()

        fun extractFromItem(item: JSONObject) {
            val track = parseResponsiveListItem(item)
            if (track != null && seenVideoIds.add(track.videoId)) {
                tracks.add(track)
            }
        }

        fun extractFromCard(card: JSONObject) {
            val titleRuns = card.optJSONObject("title")?.optJSONArray("runs")
            val title = titleRuns?.optJSONObject(0)?.optString("text")
            val navEndpoint = titleRuns?.optJSONObject(0)?.optJSONObject("navigationEndpoint")
                ?: card.optJSONObject("navigationEndpoint")
                ?: card.optJSONObject("onTap")?.optJSONObject("watchEndpoint")
            val videoId = navEndpoint?.optJSONObject("watchEndpoint")?.optString("videoId")
                ?: card.optJSONObject("playlistItemData")?.optString("videoId")
            val subRuns = card.optJSONObject("subtitle")?.optJSONArray("runs")
            var artist = "Unknown Artist"
            var durationSec = 0
            var explicitVideoBadge = false
            var explicitSongBadge = false
            var hasViewsCount = false
            if (subRuns != null) {
                var channelArtist: String? = null
                val candidateTexts = mutableListOf<String>()
                for (k in 0 until subRuns.length()) {
                    val run = subRuns.optJSONObject(k) ?: continue
                    val text = run.optString("text", "").trim()
                    if (text.isBlank() || text == "•" || text == "|") continue
                    val bId = run.optJSONObject("navigationEndpoint")
                        ?.optJSONObject("browseEndpoint")?.optString("browseId")
                    if (!bId.isNullOrBlank() && bId.startsWith("UC") && channelArtist == null) {
                        channelArtist = text
                    }
                    if (text.equals("Video", ignoreCase = true)) {
                        explicitVideoBadge = true
                    } else if (text.equals("Song", ignoreCase = true) || text.equals("Single", ignoreCase = true)) {
                        explicitSongBadge = true
                    }
                    if (VIEWS_COUNT_REGEX.containsMatchIn(text)) {
                        hasViewsCount = true
                    }
                    if (text.matches(Regex("\\d+:\\d+(:\\d+)?"))) {
                        durationSec = parseDurationToSeconds(text)
                    } else if (TextMatch.isLikelyArtistDetail(text)) {
                        candidateTexts.add(text)
                    }
                }
                artist = channelArtist ?: candidateTexts.firstOrNull() ?: "Unknown Artist"
            }
            val itemType = when {
                explicitVideoBadge -> "Video"
                explicitSongBadge -> "Song"
                hasViewsCount -> "Video"
                else -> "Song"
            }

            val thumbList = card.optJSONObject("thumbnail")?.optJSONObject("musicThumbnailRenderer")
                ?.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
            val thumbUrl = thumbList?.optJSONObject(thumbList.length() - 1)?.optString("url")
                ?: if (!videoId.isNullOrBlank()) "https://i.ytimg.com/vi/$videoId/hq720.jpg" else null

            if (!videoId.isNullOrBlank() && !title.isNullOrBlank() && seenVideoIds.add(videoId)) {
                tracks.add(
                    InnerTubeTrack(
                        videoId = videoId,
                        title = title,
                        artist = artist,
                        durationSec = durationSec,
                        artworkUrl = getHighResArtworkUrl(thumbUrl),
                        itemType = itemType
                    )
                )
            }

            val cardContents = card.optJSONArray("contents")
            if (cardContents != null) {
                for (k in 0 until cardContents.length()) {
                    val cardItem = cardContents.optJSONObject(k)?.optJSONObject("musicResponsiveListItemRenderer")
                    if (cardItem != null) extractFromItem(cardItem)
                }
            }
        }

        val contents = json.optJSONObject("contents")
            ?.optJSONObject("tabbedSearchResultsRenderer")
            ?.optJSONArray("tabs")?.optJSONObject(0)
            ?.optJSONObject("tabRenderer")
            ?.optJSONObject("content")
            ?.optJSONObject("sectionListRenderer")
            ?.optJSONArray("contents") ?: return emptyList()

        // Parse official song shelves and item sections BEFORE musicCardShelfRenderer
        // so real official Song entries win deduplication over fan-upload card items.
        val deferredCards = mutableListOf<JSONObject>()
        for (i in 0 until contents.length()) {
            val section = contents.optJSONObject(i) ?: continue

            // 1. Check musicShelfRenderer
            val shelf = section.optJSONObject("musicShelfRenderer")
            if (shelf != null) {
                val items = shelf.optJSONArray("contents")
                if (items != null) {
                    for (j in 0 until items.length()) {
                        val item = items.optJSONObject(j)?.optJSONObject("musicResponsiveListItemRenderer") ?: continue
                        extractFromItem(item)
                    }
                }
            }

            // 2. Check itemSectionRenderer (Individual rows)
            val itemSection = section.optJSONObject("itemSectionRenderer")
            if (itemSection != null) {
                val items = itemSection.optJSONArray("contents")
                if (items != null) {
                    for (j in 0 until items.length()) {
                        val item = items.optJSONObject(j)?.optJSONObject("musicResponsiveListItemRenderer") ?: continue
                        extractFromItem(item)
                    }
                }
            }

            // 3. Defer musicCardShelfRenderer (top card + nested fan-upload items) as fallback
            val card = section.optJSONObject("musicCardShelfRenderer")
            if (card != null) {
                deferredCards.add(card)
            }
        }

        deferredCards.forEach { extractFromCard(it) }

        // Prioritize songs first, then videos and other results
        return tracks.sortedWith(
            compareByDescending<InnerTubeTrack> { it.itemType.equals("Song", ignoreCase = true) }
        )
    }

    private fun parseResponsiveListItem(item: JSONObject): InnerTubeTrack? {
        val flexColumns = item.optJSONArray("flexColumns") ?: return null
        if (flexColumns.length() == 0) return null

        // Column 1: Title & videoId
        val col1 = flexColumns.optJSONObject(0)?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
            ?.optJSONObject("text")?.optJSONArray("runs") ?: return null
        val title = col1.optJSONObject(0)?.optString("text") ?: return null
        val navEndpoint = col1.optJSONObject(0)?.optJSONObject("navigationEndpoint")
            ?: item.optJSONObject("navigationEndpoint")
            ?: item.optJSONObject("playNavigationEndpoint")
            ?: item.optJSONObject("overlay")?.optJSONObject("musicItemThumbnailOverlayRenderer")
                ?.optJSONObject("content")?.optJSONObject("musicPlayButtonRenderer")
                ?.optJSONObject("playNavigationEndpoint")
        val videoId = navEndpoint?.optJSONObject("watchEndpoint")?.optString("videoId")
            ?: item.optJSONObject("playlistItemData")?.optString("videoId")
            ?: return null

        if (videoId.isBlank()) return null

        // Column 2+: Artists, Album, Duration
        var artistName = "Unknown Artist"
        var albumName: String? = null
        var albumBrowseId: String? = null
        var durationSec = 0
        var explicitVideoBadge = false
        var explicitSongBadge = false
        var hasViewsCount = false
        val artistRefs = mutableListOf<InnerTubeArtistRef>()

        for (colIdx in 1 until flexColumns.length()) {
            val col = flexColumns.optJSONObject(colIdx)?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
                ?.optJSONObject("text")?.optJSONArray("runs") ?: continue

            val runsList = mutableListOf<String>()
            for (k in 0 until col.length()) {
                val run = col.optJSONObject(k) ?: continue
                val text = run.optString("text", "").trim()
                if (text == "•" || text == "|" || text.isBlank()) continue
                runsList.add(text)

                if (text.equals("Video", ignoreCase = true)) {
                    explicitVideoBadge = true
                } else if (text.equals("Song", ignoreCase = true) || text.equals("Single", ignoreCase = true)) {
                    explicitSongBadge = true
                }
                if (VIEWS_COUNT_REGEX.containsMatchIn(text)) {
                    hasViewsCount = true
                }

                val browseId = run.optJSONObject("navigationEndpoint")
                    ?.optJSONObject("browseEndpoint")?.optString("browseId")
                if (!browseId.isNullOrBlank()) {
                    if (browseId.startsWith("UC")) {
                        artistRefs.add(InnerTubeArtistRef(browseId, text))
                    } else if (browseId.startsWith("MPRE") || browseId.startsWith("FEmusic")) {
                        albumBrowseId = browseId
                        albumName = text
                    }
                }
            }
            val filteredRuns = runsList.filter { text ->
                !text.equals("Song", ignoreCase = true) &&
                !text.equals("Video", ignoreCase = true) &&
                !text.equals("Single", ignoreCase = true) &&
                !text.contains("views", ignoreCase = true) &&
                !text.contains("plays", ignoreCase = true)
            }

            // Explicitly find duration run matching timestamp pattern (m:ss or h:mm:ss)
            val durRun = filteredRuns.find { it.matches(Regex("\\d+:\\d+(:\\d+)?")) }
            if (durRun != null && durationSec == 0) {
                durationSec = parseDurationToSeconds(durRun)
            }

            val nonDurRuns = filteredRuns.filter { TextMatch.isLikelyArtistDetail(it) }
            if (nonDurRuns.isNotEmpty()) {
                if (artistName == "Unknown Artist") {
                    artistName = nonDurRuns[0]
                }
                if (albumName == null && nonDurRuns.size >= 2) {
                    albumName = nonDurRuns[1]
                }
            }
        }

        if (artistRefs.isNotEmpty()) {
            artistName = artistRefs.joinToString(", ") { it.name }
        }

        // Fixed column (often duration)
        val fixedColumns = item.optJSONArray("fixedColumns")
        if (fixedColumns != null && fixedColumns.length() > 0) {
            val durText = fixedColumns.optJSONObject(0)
                ?.optJSONObject("musicResponsiveListItemFixedColumnRenderer")
                ?.optJSONObject("text")?.optJSONArray("runs")?.optJSONObject(0)?.optString("text")
            if (!durText.isNullOrBlank() && durationSec == 0) {
                durationSec = parseDurationToSeconds(durText)
            }
        }

        // Thumbnail
        val thumbList = item.optJSONObject("thumbnail")?.optJSONObject("musicThumbnailRenderer")
            ?.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
        val artworkUrl = thumbList?.optJSONObject(thumbList.length() - 1)?.optString("url")
            ?: "https://i.ytimg.com/vi/$videoId/hq720.jpg"

        val itemType = when {
            explicitVideoBadge -> "Video"
            explicitSongBadge -> "Song"
            hasViewsCount -> "Video"
            else -> "Song"
        }

        return InnerTubeTrack(
            videoId = videoId,
            title = title,
            artist = artistName,
            artists = artistRefs,
            album = albumName,
            albumBrowseId = albumBrowseId,
            durationSec = durationSec,
            artworkUrl = getHighResArtworkUrl(artworkUrl),
            itemType = itemType
        )
    }

    // ==========================================
    // 2. RADIO / RECOMMENDATIONS (/next)
    // ==========================================
    suspend fun getRadioTracks(videoId: String): List<InnerTubeTrack> = withContext(Dispatchers.IO) {
        if (videoId.isBlank()) return@withContext emptyList()

        val playlistId = if (videoId.startsWith("RDAMVM")) videoId else "RDAMVM$videoId"
        val payload = JSONObject().apply {
            put("context", buildContext())
            put("videoId", videoId)
            put("playlistId", playlistId)
            put("isAutomix", true)
            put("enablePersistentPlaylistPanel", true)
        }

        try {
            val request = buildBaseRequest("next", payload)
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errBody = response.body?.string()
                    Log.w(TAG, "Radio /next request returned code: ${response.code}")
                    logHttpFailure("/next", response.code, errBody, "radio:$videoId")
                    return@withContext emptyList()
                }
                val json = JSONObject(response.body?.string() ?: return@withContext emptyList())
                extractVisitorData(response, json)
                return@withContext parseRadioResults(json, videoId)
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "Radio /next request failed for videoId: '$videoId'", e)
            AppDiagnostics.logE(TAG, "Radio /next failed for $videoId", e)
            return@withContext emptyList()
        }
    }

    private fun parseRadioResults(json: JSONObject, seedVideoId: String): List<InnerTubeTrack> {
        val tracks = mutableListOf<InnerTubeTrack>()
        val tabs = json.optJSONObject("contents")
            ?.optJSONObject("singleColumnMusicWatchNextResultsRenderer")
            ?.optJSONObject("tabbedRenderer")
            ?.optJSONObject("watchNextTabbedResultsRenderer")
            ?.optJSONArray("tabs") ?: return emptyList()

        for (i in 0 until tabs.length()) {
            val tab = tabs.optJSONObject(i)?.optJSONObject("tabRenderer") ?: continue
            val queueRenderer = tab.optJSONObject("content")?.optJSONObject("musicQueueRenderer") ?: continue
            val items = queueRenderer.optJSONObject("content")
                ?.optJSONObject("playlistPanelRenderer")
                ?.optJSONArray("contents") ?: continue

            for (j in 0 until items.length()) {
                val item = items.optJSONObject(j)?.optJSONObject("playlistPanelVideoRenderer") ?: continue
                val trackId = item.optString("videoId")
                if (trackId.isBlank() || trackId == seedVideoId) continue

                val title = item.optJSONObject("title")?.optJSONArray("runs")?.optJSONObject(0)?.optString("text") ?: "Unknown Title"
                val artistRuns = item.optJSONObject("shortBylineText")?.optJSONArray("runs")
                val artist = artistRuns?.optJSONObject(0)?.optString("text") ?: "Unknown Artist"
                val durationText = item.optJSONObject("lengthText")?.optJSONArray("runs")?.optJSONObject(0)?.optString("text") ?: ""
                val durationSec = parseDurationToSeconds(durationText)

                val thumbnails = item.optJSONObject("thumbnail")?.optJSONObject("musicThumbnailRenderer")
                    ?.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
                val thumbUrl = thumbnails?.optJSONObject(thumbnails.length() - 1)?.optString("url")
                    ?: "https://i.ytimg.com/vi/$trackId/hq720.jpg"

                tracks.add(
                    InnerTubeTrack(
                        videoId = trackId,
                        title = title,
                        artist = artist,
                        durationSec = durationSec,
                        artworkUrl = getHighResArtworkUrl(thumbUrl)
                    )
                )
            }
        }
        return tracks
    }

    // ==========================================
    // 3. EXPLORE, HOME & CHARTS PLAYLISTS (/browse)
    // ==========================================
    suspend fun getHomeFeedResult(): InnerTubeBrowseResult = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("context", buildContext())
            put("browseId", "FEmusic_home")
        }

        try {
            val request = buildBaseRequest("browse", payload)
            val initialResult = httpClient.newCall(request).execute().use { response ->
                ensureActive()
                if (!response.isSuccessful) {
                    val errBody = response.body?.string()
                    Log.w(TAG, "getHomeFeedResult: FEmusic_home returned HTTP ${response.code}, falling back to FEmusic_explore")
                    logHttpFailure("/browse", response.code, errBody, "FEmusic_home")
                    return@use null
                }
                val bodyStr = response.body?.string()
                if (bodyStr.isNullOrBlank()) {
                    Log.w(TAG, "getHomeFeedResult: FEmusic_home returned empty body (HTTP ${response.code}), falling back to FEmusic_explore")
                    AppDiagnostics.logW(TAG, "Home feed FEmusic_home empty body (HTTP ${response.code})")
                    return@use null
                }
                val json = JSONObject(bodyStr)
                extractVisitorData(response, json)
                parseBrowseResult(json)
            }
            if (initialResult != null && initialResult.shelves.isNotEmpty()) {
                return@withContext autoHydrateShelves(initialResult)
            }
            if (initialResult != null) {
                Log.w(TAG, "getHomeFeedResult: FEmusic_home parsed 0 shelves (hasVisitor=${!getVisitorData().isNullOrBlank()}, loggedIn=${isLoggedIn()}), falling back to FEmusic_explore")
            }
            return@withContext getExploreResult()
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "getHomeFeedResult failed, falling back to explore", e)
            AppDiagnostics.logE(TAG, "Home feed failed, falling back to explore", e)
            return@withContext getExploreResult()
        }
    }

    private suspend fun autoHydrateShelves(
        initialResult: InnerTubeBrowseResult,
        targetShelfCount: Int = 8,
        maxIterations: Int = 3
    ): InnerTubeBrowseResult = coroutineScope {
        if (initialResult.shelves.isEmpty()) return@coroutineScope initialResult

        val accumulated = initialResult.shelves.toMutableList()
        val seenKeys = mutableSetOf<String>()

        fun computeShelfKey(shelf: InnerTubeShelf): String {
            val normTitle = shelf.title.trim().lowercase()
            if (normTitle.isNotBlank()) return normTitle
            val firstTrackId = shelf.tracks.firstOrNull()?.videoId ?: ""
            val firstPlId = shelf.playlists.firstOrNull()?.id ?: ""
            return "$firstTrackId|$firstPlId"
        }

        accumulated.forEach { shelf ->
            val key = computeShelfKey(shelf)
            if (key.isNotBlank()) seenKeys.add(key)
        }

        var currentContinuation = initialResult.continuationToken
        var iterations = 0

        while (accumulated.size < targetShelfCount && !currentContinuation.isNullOrBlank() && iterations < maxIterations) {
            ensureActive()
            iterations++
            val contResult = try {
                getShelvesContinuation(currentContinuation)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.w(TAG, "autoHydrateShelves continuation failed at iteration $iterations", e)
                break
            }
            ensureActive()
            Log.d(TAG, "autoHydrateShelves iteration $iterations: got ${contResult.shelves.size} shelves, nextToken=${contResult.continuationToken != null}")
            currentContinuation = contResult.continuationToken

            if (contResult.shelves.isEmpty()) {
                break
            }

            for (shelf in contResult.shelves) {
                val key = computeShelfKey(shelf)
                if (key.isNotBlank() && seenKeys.add(key) && (shelf.tracks.isNotEmpty() || shelf.playlists.isNotEmpty())) {
                    accumulated.add(shelf)
                }
            }
        }

        InnerTubeBrowseResult(accumulated, currentContinuation)
    }

    suspend fun getHomeFeedShelves(): List<InnerTubeShelf> = getHomeFeedResult().shelves

    suspend fun getExploreResult(): InnerTubeBrowseResult = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("context", buildContext())
            put("browseId", "FEmusic_explore")
        }

        try {
            val request = buildBaseRequest("browse", payload)
            val initialResult = httpClient.newCall(request).execute().use { response ->
                ensureActive()
                if (!response.isSuccessful) {
                    val errBody = response.body?.string()
                    logHttpFailure("/browse", response.code, errBody, "FEmusic_explore")
                    return@use null
                }
                val json = JSONObject(response.body?.string() ?: return@use null)
                extractVisitorData(response, json)
                parseBrowseResult(json)
            }
            if (initialResult != null && initialResult.shelves.isNotEmpty()) {
                return@withContext autoHydrateShelves(initialResult)
            }
            return@withContext initialResult ?: InnerTubeBrowseResult(emptyList(), null)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "getExploreResult failed", e)
            AppDiagnostics.logE(TAG, "getExploreResult failed", e)
            return@withContext InnerTubeBrowseResult(emptyList(), null)
        }
    }

    suspend fun getExploreShelves(): List<InnerTubeShelf> = getExploreResult().shelves

    suspend fun getShelvesContinuation(continuationToken: String): InnerTubeBrowseResult = withContext(Dispatchers.IO) {
        if (continuationToken.isBlank()) return@withContext InnerTubeBrowseResult(emptyList(), null)
        val payload = JSONObject().apply {
            put("context", buildContext())
            put("continuation", continuationToken)
        }

        try {
            val request = buildBaseRequest("browse?continuation=$continuationToken", payload)
            httpClient.newCall(request).execute().use { response ->
                ensureActive()
                if (!response.isSuccessful) {
                    val errBody = response.body?.string()
                    logHttpFailure("/browse", response.code, errBody, "continuation")
                    return@withContext InnerTubeBrowseResult(emptyList(), null)
                }
                val json = JSONObject(response.body?.string() ?: return@withContext InnerTubeBrowseResult(emptyList(), null))
                extractVisitorData(response, json)
                return@withContext parseBrowseResult(json)
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "getShelvesContinuation failed", e)
            AppDiagnostics.logE(TAG, "getShelvesContinuation failed", e)
            return@withContext InnerTubeBrowseResult(emptyList(), null)
        }
    }

    suspend fun getChartsShelves(): List<InnerTubeShelf> = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("context", buildContext())
            put("browseId", "FEmusic_charts")
        }

        try {
            val request = buildBaseRequest("browse", payload)
            httpClient.newCall(request).execute().use { response ->
                ensureActive()
                if (response.isSuccessful) {
                    val json = JSONObject(response.body?.string() ?: "")
                    extractVisitorData(response, json)
                    val shelves = parseBrowseShelves(json)
                    val audioShelves = shelves.filterNot { isVideoShelf(it.title, it.subtitle) }
                        .map { shelf ->
                            shelf.copy(
                                playlists = shelf.playlists.filterNot { isVideoShelf(it.title, it.subtitle) },
                                tracks = shelf.tracks.filterNot { it.itemType.equals("Video", ignoreCase = true) }
                            )
                        }
                        .filter { it.tracks.isNotEmpty() || it.playlists.isNotEmpty() }

                    if (audioShelves.isNotEmpty()) {
                        return@withContext audioShelves
                    }
                }
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "getChartsShelves failed", e)
            AppDiagnostics.logE(TAG, "getChartsShelves failed", e)
        }

        // When YouTube Music FEmusic_charts delivers video charts or no audio songs,
        // supply pure audio song charts: 'Top Global Songs' and 'Trending Audio Hits'
        if (isSearchCircuitOpen()) return@withContext emptyList()
        val result = mutableListOf<InnerTubeShelf>()
        val topSongs = searchSongs("Top Global Songs", limit = 25, userInitiated = false)
        if (topSongs.isNotEmpty()) {
            result.add(
                InnerTubeShelf(
                    title = "Top Global Songs",
                    subtitle = "Most played audio tracks worldwide",
                    tracks = topSongs.filter { !it.itemType.equals("Video", ignoreCase = true) }
                )
            )
        }
        if (isSearchCircuitOpen()) return@withContext result
        val trendingSongs = searchSongs("Trending Audio Hits", limit = 25, userInitiated = false)
        if (trendingSongs.isNotEmpty()) {
            result.add(
                InnerTubeShelf(
                    title = "Trending Audio Hits",
                    subtitle = "Popular audio tracks trending now",
                    tracks = trendingSongs.filter { !it.itemType.equals("Video", ignoreCase = true) }
                )
            )
        }
        return@withContext result
    }

    /**
     * Dual search combining official release tracks and general search,
     * ranked in 3 tiers:
     * 1. YouTube Music songs matching search query (official tracks & remixes of the query)
     * 2. YouTube video results matching search query (official music videos, lyrical videos)
     * 3. Alike / similar songs and videos below from both YouTube Music and YouTube
     */
    suspend fun searchSongs(
        query: String,
        limit: Int = 30,
        userInitiated: Boolean = true
    ): List<InnerTubeTrack> = withContext(Dispatchers.IO) {
        if (query.isBlank() || (!userInitiated && isSearchCircuitOpen())) return@withContext emptyList()
        val (filtered, unfiltered) = coroutineScope {
            val filteredDeferred = async {
                try {
                    search(query, filter = SONG_SEARCH_FILTER, userInitiated = userInitiated)
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    Log.w(TAG, "searchSongs filtered search failed for '$query'", e)
                    emptyList()
                }
            }
            val unfilteredDeferred = async {
                try {
                    search(query, filter = null, userInitiated = userInitiated)
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    Log.w(TAG, "searchSongs unfiltered search failed for '$query'", e)
                    emptyList()
                }
            }
            filteredDeferred.await() to unfilteredDeferred.await()
        }

        if (filtered.isEmpty() && unfiltered.isNotEmpty()) {
            Log.w(TAG, "searchSongs: SONG_SEARCH_FILTER returned 0 results for '$query'; falling back to ${unfiltered.size} unfiltered results")
        }

        val allTracks = (filtered + unfiltered)
            .distinctBy { it.videoId }
            .filter { it.videoId.isNotBlank() }

        val matchingSongs = mutableListOf<InnerTubeTrack>()
        val matchingVideos = mutableListOf<InnerTubeTrack>()
        val alikeSongs = mutableListOf<InnerTubeTrack>()
        val alikeVideos = mutableListOf<InnerTubeTrack>()

        for (track in allTracks) {
            val isVid = track.itemType.equals("Video", ignoreCase = true)
            val matches = com.akshay.musicplayer.data.remote.OnlineMusicRepository.isQueryMatch(track.title, track.artist, query)
            when {
                matches && !isVid -> matchingSongs.add(track)
                matches && isVid -> matchingVideos.add(track)
                !matches && !isVid -> alikeSongs.add(track)
                else -> alikeVideos.add(track)
            }
        }

        val rankComparator = compareByDescending<InnerTubeTrack> {
            com.akshay.musicplayer.data.remote.OnlineMusicRepository.computeTrackRelevanceScore(it.title, it.artist, query)
        }

        (matchingSongs.sortedWith(rankComparator) +
            matchingVideos.sortedWith(rankComparator) +
            alikeSongs.sortedWith(rankComparator) +
            alikeVideos.sortedWith(rankComparator)).take(limit)
    }

    private fun isTrackQueryMatch(title: String, artist: String, query: String): Boolean {
        val q = query.trim().lowercase()
        if (q.isBlank()) return true
        val t = title.lowercase()
        val a = artist.lowercase()

        val pattern = Regex("(?i)(?:\\b|^)${Regex.escape(q)}(?:\\b|$)")
        if (pattern.containsMatchIn(t) || pattern.containsMatchIn(a) || t.contains(q) || a.contains(q)) {
            return true
        }

        val tokens = q.split(Regex("[^a-zA-Z0-9]+")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return true
        val combined = "$t $a"
        return tokens.all { tok ->
            Regex("(?i)(?:\\b|^)${Regex.escape(tok)}").containsMatchIn(combined)
        }
    }

    suspend fun searchTracks(query: String): List<InnerTubeTrack> = searchSongs(query)

    suspend fun searchPlaylists(
        query: String,
        filter: String? = null,
        userInitiated: Boolean = true
    ): List<InnerTubePlaylist> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        if (cleanQuery.isBlank()) return@withContext emptyList()
        ensureActive()

        withSearchGuard(emptyList(), userInitiated = userInitiated) {
            try {
                val json = executeSearchJson("searchPlaylists", userInitiated) {
                    JSONObject().apply {
                        put("context", buildContext())
                        put("query", cleanQuery)
                        put("params", filter ?: PLAYLIST_SEARCH_FILTER)
                    }
                } ?: return@withSearchGuard emptyList()
                return@withSearchGuard parseSearchPlaylists(json)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "searchPlaylists failed for query: '$cleanQuery'", e)
                return@withSearchGuard emptyList()
            }
        }
    }

    suspend fun searchOfficialCardPlaylist(
        query: String,
        userInitiated: Boolean = false
    ): InnerTubePlaylist? = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        if (cleanQuery.isBlank()) return@withContext null
        ensureActive()

        withSearchGuard(null, userInitiated = userInitiated) {
            try {
                val json = executeSearchJson("searchOfficialCardPlaylist", userInitiated) {
                    JSONObject().apply {
                        put("context", buildContext())
                        put("query", cleanQuery)
                    }
                } ?: return@withSearchGuard null
                val cardPlaylist = parseMusicCardShelfPlaylist(json)
                if (cardPlaylist != null) return@withSearchGuard cardPlaylist

                // Fallback: search regular items in the same response for an official RDCLAK / YouTube Music playlist
                val allPlaylists = parseSearchPlaylists(json)
                return@withSearchGuard allPlaylists.firstOrNull { it.isOfficial } ?: allPlaylists.firstOrNull()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "searchOfficialCardPlaylist failed for query: '$cleanQuery'", e)
                null
            }
        }
    }

    suspend fun searchOfficialCardPlaylists(queries: List<String>): List<InnerTubePlaylist> = coroutineScope {
        if (isSearchCircuitOpen()) return@coroutineScope emptyList()
        val cleanQueries = queries.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        val deferreds = cleanQueries.map { query ->
            async {
                ensureActive()
                if (isSearchCircuitOpen()) return@async null
                searchOfficialCardPlaylist(query, userInitiated = false)
            }
        }
        deferreds.mapNotNull { it.await() }
    }

    suspend fun searchAlbums(
        query: String,
        userInitiated: Boolean = true
    ): List<InnerTubePlaylist> =
        searchPlaylists(query, filter = ALBUM_SEARCH_FILTER, userInitiated = userInitiated)

    suspend fun searchArtists(
        query: String,
        userInitiated: Boolean = true
    ): List<InnerTubeArtist> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()

        withSearchGuard(emptyList(), userInitiated = userInitiated) {
            try {
                val json = executeSearchJson("searchArtists", userInitiated) {
                    JSONObject().apply {
                        put("context", buildContext())
                        put("query", query)
                        put("params", ARTIST_SEARCH_FILTER)
                    }
                } ?: return@withSearchGuard emptyList()
                return@withSearchGuard parseSearchArtists(json)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "searchArtists failed for query: '$query'", e)
                return@withSearchGuard emptyList()
            }
        }
    }

    private fun parseSearchArtists(json: JSONObject): List<InnerTubeArtist> {
        val artists = mutableListOf<InnerTubeArtist>()
        val seenIds = mutableSetOf<String>()

        val contents = json.optJSONObject("contents")
            ?.optJSONObject("tabbedSearchResultsRenderer")
            ?.optJSONArray("tabs")?.optJSONObject(0)
            ?.optJSONObject("tabRenderer")
            ?.optJSONObject("content")
            ?.optJSONObject("sectionListRenderer")
            ?.optJSONArray("contents") ?: return emptyList()

        for (i in 0 until contents.length()) {
            val section = contents.optJSONObject(i) ?: continue

            // 1. Check card shelf (Top result)
            val card = section.optJSONObject("musicCardShelfRenderer")
            if (card != null) {
                val titleRuns = card.optJSONObject("title")?.optJSONArray("runs")
                val title = titleRuns?.optJSONObject(0)?.optString("text")
                val browseId = titleRuns?.optJSONObject(0)?.optJSONObject("navigationEndpoint")
                    ?.optJSONObject("browseEndpoint")?.optString("browseId")
                    ?: card.optJSONObject("navigationEndpoint")?.optJSONObject("browseEndpoint")?.optString("browseId")

                var subs = ""
                val subRuns = card.optJSONObject("subtitle")?.optJSONArray("runs")
                if (subRuns != null) {
                    val parts = mutableListOf<String>()
                    for (k in 0 until subRuns.length()) {
                        val text = subRuns.optJSONObject(k)?.optString("text", "")?.trim() ?: ""
                        if (text.isNotBlank() && text != "•" && text != "|") {
                            parts.add(text)
                        }
                    }
                    subs = parts.joinToString(" • ")
                }

                val thumbList = card.optJSONObject("thumbnail")?.optJSONObject("musicThumbnailRenderer")
                    ?.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
                val thumbUrl = thumbList?.optJSONObject(thumbList.length() - 1)?.optString("url")

                if (!title.isNullOrBlank() && !browseId.isNullOrBlank() && seenIds.add(browseId)) {
                    artists.add(
                        InnerTubeArtist(
                            id = browseId,
                            name = title,
                            subscribers = subs,
                            thumbnailUrl = getHighResArtworkUrl(thumbUrl)
                        )
                    )
                }
            }

            // 2. Shelf contents
            val shelf = section.optJSONObject("musicShelfRenderer") ?: continue
            val items = shelf.optJSONArray("contents") ?: continue

            for (j in 0 until items.length()) {
                val item = items.optJSONObject(j)?.optJSONObject("musicResponsiveListItemRenderer") ?: continue
                val flexCols = item.optJSONArray("flexColumns") ?: continue
                if (flexCols.length() == 0) continue

                val col1Runs = flexCols.optJSONObject(0)?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
                    ?.optJSONObject("text")?.optJSONArray("runs") ?: continue
                val title = col1Runs.optJSONObject(0)?.optString("text") ?: continue

                var browseId: String? = null
                for (r in 0 until col1Runs.length()) {
                    val nav = col1Runs.optJSONObject(r)?.optJSONObject("navigationEndpoint")
                    val bId = nav?.optJSONObject("browseEndpoint")?.optString("browseId")
                    if (!bId.isNullOrBlank()) {
                        browseId = bId
                        break
                    }
                }
                if (browseId == null) {
                    browseId = item.optJSONObject("navigationEndpoint")?.optJSONObject("browseEndpoint")?.optString("browseId")
                }

                if (browseId.isNullOrBlank()) continue
                if (!seenIds.add(browseId)) continue

                var subtitle = ""
                if (flexCols.length() > 1) {
                    val col2Runs = flexCols.optJSONObject(1)?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
                        ?.optJSONObject("text")?.optJSONArray("runs")
                    if (col2Runs != null) {
                        val parts = mutableListOf<String>()
                        for (k in 0 until col2Runs.length()) {
                            val text = col2Runs.optJSONObject(k)?.optString("text", "")?.trim() ?: ""
                            if (text.isNotBlank() && text != "•" && text != "|") {
                                parts.add(text)
                            }
                        }
                        subtitle = parts.joinToString(" • ")
                    }
                }

                val thumbList = item.optJSONObject("thumbnail")?.optJSONObject("musicThumbnailRenderer")
                    ?.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
                val thumbUrl = thumbList?.optJSONObject(thumbList.length() - 1)?.optString("url")

                artists.add(
                    InnerTubeArtist(
                        id = browseId,
                        name = title,
                        subscribers = subtitle,
                        thumbnailUrl = getHighResArtworkUrl(thumbUrl)
                    )
                )
            }
        }
        return artists
    }

    suspend fun getArtistPage(browseId: String): InnerTubeArtistPage? = withContext(Dispatchers.IO) {
        if (browseId.isBlank()) return@withContext null

        val payload = JSONObject().apply {
            put("context", buildContext())
            put("browseId", browseId)
        }

        try {
            val request = buildBaseRequest("browse", payload)
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errBody = response.body?.string()
                    logHttpFailure("/browse", response.code, errBody, "artist:$browseId")
                    return@withContext null
                }
                val json = JSONObject(response.body?.string() ?: return@withContext null)
                extractVisitorData(response, json)
                return@withContext parseArtistPage(browseId, json)
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "getArtistPage failed for browseId: '$browseId'", e)
            return@withContext null
        }
    }

    private fun parseArtistPage(browseId: String, json: JSONObject): InnerTubeArtistPage {
        val header = json.optJSONObject("header")?.optJSONObject("musicImmersiveHeaderRenderer")
            ?: json.optJSONObject("header")?.optJSONObject("musicVisualHeaderRenderer")
            ?: json.optJSONObject("header")?.optJSONObject("musicHeaderRenderer")

        var artistName = header?.optJSONObject("title")?.optJSONArray("runs")?.optJSONObject(0)?.optString("text") ?: "Artist"
        if (artistName.isBlank() || artistName == "Artist") {
            val altTitle = json.optJSONObject("header")?.optJSONObject("musicHeaderRenderer")?.optJSONObject("title")?.optJSONArray("runs")?.optJSONObject(0)?.optString("text")
            if (!altTitle.isNullOrBlank()) artistName = altTitle
        }

        // Bio / Description
        var description = ""
        val descRuns = header?.optJSONObject("description")?.optJSONArray("runs")
        if (descRuns != null) {
            val sb = StringBuilder()
            for (i in 0 until descRuns.length()) {
                sb.append(descRuns.optJSONObject(i)?.optString("text", "") ?: "")
            }
            description = sb.toString().trim()
        } else {
            description = header?.optJSONObject("description")?.optString("simpleText", "") ?: ""
        }

        // Monthly audience / Subscribers
        var subscribers = ""
        val subBtnText = header?.optJSONObject("subscriptionButton")?.optJSONObject("subscribeButtonRenderer")
            ?.optJSONObject("subscriberCountText")?.optJSONArray("runs")?.optJSONObject(0)?.optString("text")
        val strapline = header?.optJSONObject("straplineTextOne")?.optJSONArray("runs")?.optJSONObject(0)?.optString("text")
        val subText = header?.optJSONObject("subtitle")?.optJSONArray("runs")?.optJSONObject(0)?.optString("text")
        subscribers = when {
            !subBtnText.isNullOrBlank() -> subBtnText
            !strapline.isNullOrBlank() -> strapline
            !subText.isNullOrBlank() -> subText
            else -> ""
        }

        // Thumbnails / Banner
        val thumbList = header?.optJSONObject("thumbnail")?.optJSONObject("musicThumbnailRenderer")
            ?.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
            ?: header?.optJSONObject("foregroundThumbnail")?.optJSONObject("musicThumbnailRenderer")
                ?.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
        val thumbUrl = thumbList?.optJSONObject(thumbList.length() - 1)?.optString("url")

        // Radio / Play endpoints
        val playBtnNav = header?.optJSONObject("playButton")?.optJSONObject("buttonRenderer")?.optJSONObject("navigationEndpoint")
        val radioBtnNav = header?.optJSONObject("startRadioButton")?.optJSONObject("buttonRenderer")?.optJSONObject("navigationEndpoint")
        val radioPlaylistId = radioBtnNav?.optJSONObject("watchPlaylistEndpoint")?.optString("playlistId")
            ?: radioBtnNav?.optJSONObject("watchEndpoint")?.optString("playlistId")
        val radioVideoId = radioBtnNav?.optJSONObject("watchEndpoint")?.optString("videoId")
            ?: playBtnNav?.optJSONObject("watchEndpoint")?.optString("videoId")
        val shufflePlaylistId = playBtnNav?.optJSONObject("watchPlaylistEndpoint")?.optString("playlistId")

        // Parse Sections
        val topSongs = mutableListOf<InnerTubeTrack>()
        val albums = mutableListOf<InnerTubePlaylist>()
        val singlesAndEPs = mutableListOf<InnerTubePlaylist>()
        val videos = mutableListOf<InnerTubeTrack>()
        val livePerformances = mutableListOf<InnerTubeTrack>()
        val featuredOn = mutableListOf<InnerTubePlaylist>()
        val playlistsByArtist = mutableListOf<InnerTubePlaylist>()
        val similarArtists = mutableListOf<InnerTubeArtist>()

        val sectionList = json.optJSONObject("contents")
            ?.optJSONObject("singleColumnBrowseResultsRenderer")
            ?.optJSONArray("tabs")?.optJSONObject(0)
            ?.optJSONObject("tabRenderer")
            ?.optJSONObject("content")
            ?.optJSONObject("sectionListRenderer")
            ?.optJSONArray("contents")

        if (sectionList != null) {
            for (i in 0 until sectionList.length()) {
                val sectionObj = sectionList.optJSONObject(i) ?: continue
                val musicShelf = sectionObj.optJSONObject("musicShelfRenderer")
                val carousel = sectionObj.optJSONObject("musicCarouselShelfRenderer")

                // 1. Top Songs shelf
                if (musicShelf != null) {
                    val shelfTitle = musicShelf.optJSONObject("title")?.optJSONArray("runs")?.optJSONObject(0)?.optString("text", "") ?: ""
                    val items = musicShelf.optJSONArray("contents")
                    if (items != null) {
                        for (j in 0 until items.length()) {
                            val item = items.optJSONObject(j)?.optJSONObject("musicResponsiveListItemRenderer") ?: continue
                            val track = parseResponsiveListItem(item)
                            if (track != null) {
                                topSongs.add(track)
                            }
                        }
                    }
                }

                // 2. Carousel Shelves (Albums, Singles, Videos, Featured, Fans might like)
                if (carousel != null) {
                    val headerObj = carousel.optJSONObject("header")?.optJSONObject("musicCarouselShelfBasicHeaderRenderer")
                    val shelfTitle = headerObj?.optJSONObject("title")?.optJSONArray("runs")?.optJSONObject(0)?.optString("text", "") ?: ""
                    val titleLower = shelfTitle.lowercase()
                    val items = carousel.optJSONArray("contents") ?: continue

                    for (j in 0 until items.length()) {
                        val itemObj = items.optJSONObject(j) ?: continue
                        val twoRow = itemObj.optJSONObject("musicTwoRowItemRenderer")
                        val responsive = itemObj.optJSONObject("musicResponsiveListItemRenderer")

                        if (twoRow != null) {
                            val title = twoRow.optJSONObject("title")?.optJSONArray("runs")?.optJSONObject(0)?.optString("text") ?: continue
                            val subtitle = twoRow.optJSONObject("subtitle")?.optJSONArray("runs")?.let { runs ->
                                val parts = mutableListOf<String>()
                                for (r in 0 until runs.length()) {
                                    val t = runs.optJSONObject(r)?.optString("text", "")?.trim() ?: ""
                                    if (t.isNotBlank() && t != "•" && t != "|") parts.add(t)
                                }
                                parts.joinToString(" • ")
                            } ?: ""

                            val nav = twoRow.optJSONObject("navigationEndpoint")
                            val itemBrowseId = nav?.optJSONObject("browseEndpoint")?.optString("browseId")
                            val watchEndpoint = nav?.optJSONObject("watchEndpoint")
                            val videoId = watchEndpoint?.optString("videoId")
                            val playlistId = watchEndpoint?.optString("playlistId")
                                ?: itemBrowseId?.removePrefix("VL")

                            val itemThumb = twoRow.optJSONObject("thumbnailRenderer")?.optJSONObject("musicThumbnailRenderer")
                                ?.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
                            val thumbArt = itemThumb?.optJSONObject(itemThumb.length() - 1)?.optString("url")
                            val highResArt = getHighResArtworkUrl(thumbArt)

                            when {
                                titleLower.contains("fan") || titleLower.contains("similar") || titleLower.contains("like") || (itemBrowseId != null && itemBrowseId.startsWith("UC")) -> {
                                    if (!itemBrowseId.isNullOrBlank()) {
                                        similarArtists.add(
                                            InnerTubeArtist(
                                                id = itemBrowseId,
                                                name = title,
                                                subscribers = subtitle,
                                                thumbnailUrl = highResArt
                                            )
                                        )
                                    }
                                }
                                titleLower.contains("single") || titleLower.contains("ep") -> {
                                    val plId = playlistId ?: itemBrowseId ?: ""
                                    if (plId.isNotBlank()) {
                                        singlesAndEPs.add(
                                            InnerTubePlaylist(
                                                id = plId,
                                                title = title,
                                                subtitle = subtitle,
                                                artworkUrl = highResArt
                                            )
                                        )
                                    }
                                }
                                titleLower.contains("album") -> {
                                    val plId = playlistId ?: itemBrowseId ?: ""
                                    if (plId.isNotBlank()) {
                                        albums.add(
                                            InnerTubePlaylist(
                                                id = plId,
                                                title = title,
                                                subtitle = subtitle,
                                                artworkUrl = highResArt
                                            )
                                        )
                                    }
                                }
                                titleLower.contains("live") -> {
                                    if (!videoId.isNullOrBlank()) {
                                        livePerformances.add(
                                            InnerTubeTrack(
                                                videoId = videoId,
                                                title = title,
                                                artist = artistName,
                                                artworkUrl = highResArt,
                                                itemType = "Video"
                                            )
                                        )
                                    }
                                }
                                titleLower.contains("video") -> {
                                    if (!videoId.isNullOrBlank()) {
                                        videos.add(
                                            InnerTubeTrack(
                                                videoId = videoId,
                                                title = title,
                                                artist = artistName,
                                                artworkUrl = highResArt,
                                                itemType = "Video"
                                            )
                                        )
                                    }
                                }
                                titleLower.contains("featured") -> {
                                    val plId = playlistId ?: itemBrowseId ?: ""
                                    if (plId.isNotBlank()) {
                                        featuredOn.add(
                                            InnerTubePlaylist(
                                                id = plId,
                                                title = title,
                                                subtitle = subtitle,
                                                artworkUrl = highResArt
                                            )
                                        )
                                    }
                                }
                                else -> {
                                    val plId = playlistId ?: itemBrowseId ?: ""
                                    if (plId.isNotBlank()) {
                                        playlistsByArtist.add(
                                            InnerTubePlaylist(
                                                id = plId,
                                                title = title,
                                                subtitle = subtitle,
                                                artworkUrl = highResArt
                                            )
                                        )
                                    }
                                }
                            }
                        } else if (responsive != null) {
                            val track = parseResponsiveListItem(responsive)
                            if (track != null) {
                                if (titleLower.contains("video")) {
                                    videos.add(track)
                                } else {
                                    topSongs.add(track)
                                }
                            }
                        }
                    }
                }
            }
        }

        return InnerTubeArtistPage(
            id = browseId,
            name = artistName,
            subscribers = subscribers,
            description = description,
            bannerUrl = thumbUrl,
            thumbnailUrl = thumbUrl,
            radioPlaylistId = radioPlaylistId,
            radioVideoId = radioVideoId,
            shufflePlaylistId = shufflePlaylistId,
            topSongs = topSongs,
            albums = albums,
            singlesAndEPs = singlesAndEPs,
            videos = videos,
            livePerformances = livePerformances,
            featuredOn = featuredOn,
            playlistsByArtist = playlistsByArtist,
            similarArtists = similarArtists
        )
    }


    private fun parseMusicCardShelfPlaylist(json: JSONObject): InnerTubePlaylist? {
        val contents = json.optJSONObject("contents")
            ?.optJSONObject("tabbedSearchResultsRenderer")
            ?.optJSONArray("tabs")?.optJSONObject(0)
            ?.optJSONObject("tabRenderer")
            ?.optJSONObject("content")
            ?.optJSONObject("sectionListRenderer")
            ?.optJSONArray("contents") ?: return null

        for (i in 0 until contents.length()) {
            val section = contents.optJSONObject(i) ?: continue
            val card = section.optJSONObject("musicCardShelfRenderer") ?: continue

            val titleRuns = card.optJSONObject("title")?.optJSONArray("runs") ?: continue
            val title = titleRuns.optJSONObject(0)?.optString("text")?.trim() ?: continue
            if (title.isBlank()) continue

            var subtitle = ""
            var author = ""
            val subRuns = card.optJSONObject("subtitle")?.optJSONArray("runs")
            if (subRuns != null) {
                val parts = mutableListOf<String>()
                for (k in 0 until subRuns.length()) {
                    val text = subRuns.optJSONObject(k)?.optString("text", "")?.trim() ?: ""
                    if (text.isNotBlank() && text != "•" && text != "|") {
                        parts.add(text)
                    }
                }
                subtitle = parts.joinToString(" • ")
                if (parts.size >= 2) {
                    author = parts[1]
                } else if (parts.size == 1 && !parts[0].equals("Playlist", ignoreCase = true)) {
                    author = parts[0]
                }
            }
            if (author.isBlank() && subtitle.contains("YouTube Music", ignoreCase = true)) {
                author = "YouTube Music"
            }

            var browseId: String? = null
            for (r in 0 until titleRuns.length()) {
                val nav = titleRuns.optJSONObject(r)?.optJSONObject("navigationEndpoint")
                val bId = nav?.optJSONObject("browseEndpoint")?.optString("browseId")
                if (!bId.isNullOrBlank()) {
                    browseId = bId
                    break
                }
            }
            if (browseId.isNullOrBlank()) {
                browseId = card.optJSONObject("navigationEndpoint")?.optJSONObject("browseEndpoint")?.optString("browseId")
            }

            var resolvedPlaylistId: String? = null
            if (!browseId.isNullOrBlank()) {
                resolvedPlaylistId = if (browseId.startsWith("VL")) browseId.removePrefix("VL") else browseId
            }

            if (resolvedPlaylistId.isNullOrBlank()) {
                val buttons = card.optJSONArray("buttons")
                if (buttons != null) {
                    for (b in 0 until buttons.length()) {
                        val btn = buttons.optJSONObject(b)?.optJSONObject("buttonRenderer")
                        val cmd = btn?.optJSONObject("command") ?: btn?.optJSONObject("navigationEndpoint")
                        val plId = cmd?.optJSONObject("watchPlaylistEndpoint")?.optString("playlistId")
                        if (!plId.isNullOrBlank()) {
                            resolvedPlaylistId = plId
                            break
                        }
                    }
                }
            }

            if (resolvedPlaylistId.isNullOrBlank()) continue
            if (resolvedPlaylistId.startsWith("UC") || resolvedPlaylistId.startsWith("FE") || subtitle.startsWith("Artist", ignoreCase = true)) {
                continue
            }

            val thumbList = card.optJSONObject("thumbnail")?.optJSONObject("musicThumbnailRenderer")
                ?.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
            val thumbUrl = thumbList?.optJSONObject(thumbList.length() - 1)?.optString("url")

            return InnerTubePlaylist(
                id = resolvedPlaylistId,
                title = title,
                subtitle = subtitle.ifBlank { "Playlist • YouTube Music" },
                artworkUrl = getHighResArtworkUrl(thumbUrl),
                author = author.ifBlank { "YouTube Music" }
            )
        }
        return null
    }

    private fun parseSearchPlaylists(json: JSONObject): List<InnerTubePlaylist> {
        val playlists = mutableListOf<InnerTubePlaylist>()
        val seenIds = mutableSetOf<String>()

        val contents = json.optJSONObject("contents")
            ?.optJSONObject("tabbedSearchResultsRenderer")
            ?.optJSONArray("tabs")?.optJSONObject(0)
            ?.optJSONObject("tabRenderer")
            ?.optJSONObject("content")
            ?.optJSONObject("sectionListRenderer")
            ?.optJSONArray("contents") ?: return emptyList()

        for (i in 0 until contents.length()) {
            val section = contents.optJSONObject(i) ?: continue

            // 1. Check musicCardShelfRenderer (Official Hero Card)
            val card = section.optJSONObject("musicCardShelfRenderer")
            if (card != null) {
                val titleRuns = card.optJSONObject("title")?.optJSONArray("runs")
                val cardTitle = titleRuns?.optJSONObject(0)?.optString("text")?.trim()
                if (!cardTitle.isNullOrBlank()) {
                    var subtitle = ""
                    var author = ""
                    val subRuns = card.optJSONObject("subtitle")?.optJSONArray("runs")
                    if (subRuns != null) {
                        val parts = mutableListOf<String>()
                        for (k in 0 until subRuns.length()) {
                            val text = subRuns.optJSONObject(k)?.optString("text", "")?.trim() ?: ""
                            if (text.isNotBlank() && text != "•" && text != "|") {
                                parts.add(text)
                            }
                        }
                        subtitle = parts.joinToString(" • ")
                        if (parts.size >= 2) {
                            author = parts[1]
                        } else if (parts.size == 1 && !parts[0].equals("Playlist", ignoreCase = true)) {
                            author = parts[0]
                        }
                    }
                    if (author.isBlank() && subtitle.contains("YouTube Music", ignoreCase = true)) {
                        author = "YouTube Music"
                    }

                    var browseId: String? = null
                    for (r in 0 until (titleRuns?.length() ?: 0)) {
                        val nav = titleRuns?.optJSONObject(r)?.optJSONObject("navigationEndpoint")
                        val bId = nav?.optJSONObject("browseEndpoint")?.optString("browseId")
                        if (!bId.isNullOrBlank()) {
                            browseId = bId
                            break
                        }
                    }
                    if (browseId.isNullOrBlank()) {
                        browseId = card.optJSONObject("navigationEndpoint")?.optJSONObject("browseEndpoint")?.optString("browseId")
                    }

                    var resolvedPlaylistId: String? = null
                    if (!browseId.isNullOrBlank()) {
                        resolvedPlaylistId = if (browseId.startsWith("VL")) browseId.removePrefix("VL") else browseId
                    }
                    if (resolvedPlaylistId.isNullOrBlank()) {
                        val buttons = card.optJSONArray("buttons")
                        if (buttons != null) {
                            for (b in 0 until buttons.length()) {
                                val btn = buttons.optJSONObject(b)?.optJSONObject("buttonRenderer")
                                val cmd = btn?.optJSONObject("command") ?: btn?.optJSONObject("navigationEndpoint")
                                val plId = cmd?.optJSONObject("watchPlaylistEndpoint")?.optString("playlistId")
                                if (!plId.isNullOrBlank()) {
                                    resolvedPlaylistId = plId
                                    break
                                }
                            }
                        }
                    }

                    if (!resolvedPlaylistId.isNullOrBlank() &&
                        !resolvedPlaylistId.startsWith("UC") &&
                        !resolvedPlaylistId.startsWith("FE") &&
                        !subtitle.startsWith("Artist", ignoreCase = true) &&
                        seenIds.add(resolvedPlaylistId)
                    ) {
                        val thumbList = card.optJSONObject("thumbnail")?.optJSONObject("musicThumbnailRenderer")
                            ?.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
                        val thumbUrl = thumbList?.optJSONObject(thumbList.length() - 1)?.optString("url")

                        playlists.add(
                            InnerTubePlaylist(
                                id = resolvedPlaylistId,
                                title = cardTitle,
                                subtitle = subtitle.ifBlank { "Playlist • YouTube Music" },
                                artworkUrl = getHighResArtworkUrl(thumbUrl),
                                author = author.ifBlank { "YouTube Music" }
                            )
                        )
                    }
                }
            }

            // 2. Shelf contents
            val shelf = section.optJSONObject("musicShelfRenderer") ?: continue
            val items = shelf.optJSONArray("contents") ?: continue

            for (j in 0 until items.length()) {
                val item = items.optJSONObject(j)?.optJSONObject("musicResponsiveListItemRenderer") ?: continue
                val flexCols = item.optJSONArray("flexColumns") ?: continue
                if (flexCols.length() == 0) continue

                val col1Runs = flexCols.optJSONObject(0)?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
                    ?.optJSONObject("text")?.optJSONArray("runs") ?: continue
                val title = col1Runs.optJSONObject(0)?.optString("text")?.trim() ?: continue
                if (title.isBlank()) continue

                var subtitle = ""
                var itemTypeCandidate = ""
                var author = ""
                if (flexCols.length() > 1) {
                    val col2Runs = flexCols.optJSONObject(1)?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
                        ?.optJSONObject("text")?.optJSONArray("runs")
                    if (col2Runs != null) {
                        val parts = mutableListOf<String>()
                        for (k in 0 until col2Runs.length()) {
                            val text = col2Runs.optJSONObject(k)?.optString("text", "")?.trim() ?: ""
                            if (text.isNotBlank() && text != "•" && text != "|") {
                                parts.add(text)
                            }
                        }
                        if (parts.isNotEmpty()) {
                            itemTypeCandidate = parts[0]
                        }
                        subtitle = parts.joinToString(" • ")
                        if (parts.size >= 2) {
                            author = parts[1]
                        } else if (parts.size == 1 && !parts[0].equals("Playlist", ignoreCase = true)) {
                            author = parts[0]
                        }
                    }
                }
                if (author.isBlank() && subtitle.contains("YouTube Music", ignoreCase = true)) {
                    author = "YouTube Music"
                }

                // Video and non-playlist clutter filtering
                if (isVideoShelf(title, subtitle) ||
                    title.contains("Official Music Video", ignoreCase = true) ||
                    title.contains("Official Video", ignoreCase = true) ||
                    title.contains("Video Song", ignoreCase = true) ||
                    title.contains("Full Video", ignoreCase = true) ||
                    title.contains("4K Video", ignoreCase = true) ||
                    title.contains("Lyric Video", ignoreCase = true) ||
                    itemTypeCandidate.equals("Video", ignoreCase = true) ||
                    itemTypeCandidate.equals("Artist", ignoreCase = true) ||
                    itemTypeCandidate.equals("Channel", ignoreCase = true) ||
                    itemTypeCandidate.equals("Podcast", ignoreCase = true) ||
                    itemTypeCandidate.equals("Episode", ignoreCase = true) ||
                    subtitle.startsWith("Video", ignoreCase = true) ||
                    subtitle.startsWith("Artist", ignoreCase = true) ||
                    subtitle.startsWith("Channel", ignoreCase = true)
                ) {
                    continue
                }

                var browseId: String? = null
                for (r in 0 until col1Runs.length()) {
                    val nav = col1Runs.optJSONObject(r)?.optJSONObject("navigationEndpoint")
                    val bId = nav?.optJSONObject("browseEndpoint")?.optString("browseId")
                    if (!bId.isNullOrBlank()) {
                        browseId = bId
                        break
                    }
                }
                if (browseId.isNullOrBlank()) {
                    browseId = item.optJSONObject("navigationEndpoint")?.optJSONObject("browseEndpoint")?.optString("browseId")
                }

                var resolvedPlaylistId: String? = null
                if (!browseId.isNullOrBlank()) {
                    resolvedPlaylistId = if (browseId.startsWith("VL")) browseId.removePrefix("VL") else browseId
                } else {
                    val navEndpoint = item.optJSONObject("overlay")
                        ?.optJSONObject("musicItemThumbnailOverlayRenderer")
                        ?.optJSONObject("content")
                        ?.optJSONObject("musicPlayButtonRenderer")
                        ?.optJSONObject("playNavigationEndpoint")
                        ?: item.optJSONObject("playNavigationEndpoint")
                    val plId = navEndpoint?.optJSONObject("watchEndpoint")?.optString("playlistId")
                    if (!plId.isNullOrBlank()) {
                        resolvedPlaylistId = plId
                    }
                }

                if (resolvedPlaylistId.isNullOrBlank()) continue

                // Exclude channels, artists and non-playlist browse IDs
                if (resolvedPlaylistId.startsWith("UC") || resolvedPlaylistId.startsWith("FE")) {
                    continue
                }

                if (!seenIds.add(resolvedPlaylistId)) continue

                val thumbList = item.optJSONObject("thumbnail")?.optJSONObject("musicThumbnailRenderer")
                    ?.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
                val thumbUrl = thumbList?.optJSONObject(thumbList.length() - 1)?.optString("url")

                playlists.add(
                    InnerTubePlaylist(
                        id = resolvedPlaylistId,
                        title = title,
                        subtitle = subtitle,
                        artworkUrl = getHighResArtworkUrl(thumbUrl),
                        author = author
                    )
                )
            }
        }
        return playlists
    }

    private val moodParamsMap = mapOf(
        "chill" to "ggMPOg1uX1JOQWZFeDByc2Jm",
        "relax" to "ggMPOg1uX1JOQWZFeDByc2Jm",
        "workout" to "ggMPOg1uX09LWkhnTjRGRUJh",
        "work out" to "ggMPOg1uX09LWkhnTjRGRUJh",
        "energize" to "ggMPOg1uX2lRZUZiMnNrQnJW",
        "energise" to "ggMPOg1uX2lRZUZiMnNrQnJW",
        "feel good" to "ggMPOg1uXzZQbDB5eThLRTQ3",
        "focus" to "ggMPOg1uX0NvNGNhWThMYWRh",
        "gaming" to "ggMPOg1uX3NmUVV4Vzl3WGQ0",
        "party" to "ggMPOg1uX0pmQ0s2V0JRclZs",
        "romance" to "ggMPOg1uX0FzQ2FhZWtUY211",
        "sad" to "ggMPOg1uX0JLQ0gySWZKZVY1",
        "sleep" to "ggMPOg1uX1MxaFQ3Z0JMZkN4",
        "commute" to "ggMPOg1uX044Z2o5WERLckpU",
        "pop" to "ggMPOg1uX1lLQkxHbHhWQUUy",
        "hip-hop" to "ggMPOg1uX0M2dmRieXNxTW1s",
        "rock" to "ggMPOg1uXzJKTm5jUEZ5Uzlu",
        "indie & alternative" to "ggMPOg1uX21NWWpBbU01SDgy",
        "indie" to "ggMPOg1uX21NWWpBbU01SDgy",
        "dance & electronic" to "ggMPOg1uX1NPTld3SDN3WGs4",
        "electronic" to "ggMPOg1uX1NPTld3SDN3WGs4",
        "r&b & soul" to "ggMPOg1uX2JxQ2hxc2J5UFhR",
        "r&b" to "ggMPOg1uX2JxQ2hxc2J5UFhR",
        "k-pop" to "ggMPOg1uX0JrbjBDOFFPSzJW",
        "classical" to "ggMPOg1uX1N4VmduTmdUR3dm",
        "jazz" to "ggMPOg1uX3lPcDFRaE9wM1BS",
        "hindi" to "ggMPOg1uX2ZvbzNJMzJwRkFT",
        "punjabi" to "ggMPOg1uX1ZKNkRodjF2YWxv",
        "telugu" to "ggMPOg1uX0syaEVmTXhSOVl6",
        "tamil" to "ggMPOg1uX2p2emtjU3J3ZVFB",
        "indian pop" to "ggMPOg1uXzNleFNpSmk2TTcy",
        "desi hip-hop" to "ggMPOg1uX3VtYUhGSmtKdlhr",
        "devotional" to "ggMPOg1uX3g1dEo4cmZVY1Jm"
    )

    private val dynamicMoodParamsCache = java.util.concurrent.ConcurrentHashMap<String, String>()

    suspend fun getShelvesForMood(mood: String): List<InnerTubeShelf> = withContext(Dispatchers.IO) {
        val normalized = mood.trim().lowercase()
        if (normalized == "all") {
            return@withContext if (isLoggedIn() || isGuestPersonalizationEnabled) getHomeFeedShelves() else getExploreShelves()
        }

        try {
            var params = moodParamsMap[normalized] ?: dynamicMoodParamsCache[normalized]

            if (params == null) {
                val fetchedMap = fetchMoodsAndGenresMap()
                dynamicMoodParamsCache.putAll(fetchedMap)
                params = dynamicMoodParamsCache[normalized]
            }

            if (!params.isNullOrBlank()) {
                val payload = JSONObject().apply {
                    put("context", buildContext())
                    put("browseId", "FEmusic_moods_and_genres_category")
                    put("params", params)
                }
                val request = buildBaseRequest("browse", payload)
                httpClient.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val json = JSONObject(response.body?.string() ?: "")
                        extractVisitorData(response, json)
                        val shelves = parseBrowseShelves(json)
                        if (shelves.isNotEmpty()) {
                            Log.d(TAG, "getShelvesForMood parsed ${shelves.size} shelves for $mood")
                            return@withContext shelves
                        }
                    }
                }
            }

            // Fallback: search playlists and tracks for this mood
            val searchResults = searchPlaylists("$mood hits")
            val topSongs = searchTracks("$mood songs")
            val fallbackShelves = mutableListOf<InnerTubeShelf>()
            if (topSongs.isNotEmpty()) {
                fallbackShelves.add(
                    InnerTubeShelf(
                        title = "Top $mood Tracks",
                        subtitle = "Trending in $mood",
                        tracks = topSongs
                    )
                )
            }
            if (searchResults.isNotEmpty()) {
                fallbackShelves.add(
                    InnerTubeShelf(
                        title = "$mood Playlists & Mixes",
                        subtitle = "Curated for $mood",
                        playlists = searchResults
                    )
                )
            }
            if (fallbackShelves.isNotEmpty()) {
                return@withContext fallbackShelves
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "getShelvesForMood failed for $mood", e)
        }
        return@withContext getExploreShelves()
    }

    private suspend fun fetchMoodsAndGenresMap(): Map<String, String> = withContext(Dispatchers.IO) {
        val map = mutableMapOf<String, String>()
        try {
            val payload = JSONObject().apply {
                put("context", buildContext())
                put("browseId", "FEmusic_moods_and_genres")
            }
            val request = buildBaseRequest("browse", payload)
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext emptyMap()
                val json = JSONObject(response.body?.string() ?: return@withContext emptyMap())
                extractVisitorData(response, json)
                val sections = json.optJSONObject("contents")
                    ?.optJSONObject("singleColumnBrowseResultsRenderer")
                    ?.optJSONArray("tabs")?.optJSONObject(0)
                    ?.optJSONObject("tabRenderer")
                    ?.optJSONObject("content")
                    ?.optJSONObject("sectionListRenderer")
                    ?.optJSONArray("contents") ?: return@withContext emptyMap()

                for (i in 0 until sections.length()) {
                    val section = sections.optJSONObject(i) ?: continue
                    val grid = section.optJSONObject("gridRenderer") ?: section.optJSONObject("musicGridRenderer") ?: continue
                    val items = grid.optJSONArray("items") ?: continue
                    for (j in 0 until items.length()) {
                        val item = items.optJSONObject(j) ?: continue
                        val btn = item.optJSONObject("musicNavigationButtonRenderer") ?: continue
                        val btnText = btn.optJSONObject("buttonText")?.optJSONArray("runs")?.optJSONObject(0)?.optString("text")?.trim()?.lowercase() ?: continue
                        val nav = btn.optJSONObject("clickCommand")?.optJSONObject("browseEndpoint") ?: continue
                        val p = nav.optString("params")
                        if (p.isNotBlank()) {
                            map[btnText] = p
                        }
                    }
                }
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.w(TAG, "fetchMoodsAndGenresMap error", e)
        }
        return@withContext map
    }

    private fun extractRunsText(runs: JSONArray?): String? {
        if (runs == null || runs.length() == 0) return null
        val sb = StringBuilder()
        for (i in 0 until runs.length()) {
            val t = runs.optJSONObject(i)?.optString("text")
            if (!t.isNullOrEmpty()) sb.append(t)
        }
        return sb.toString().trim().takeIf { it.isNotBlank() }
    }

    fun parseBrowseResult(json: JSONObject): InnerTubeBrowseResult {
        val shelves = mutableListOf<InnerTubeShelf>()
        val sectionListRenderer = json.optJSONObject("contents")
            ?.optJSONObject("singleColumnBrowseResultsRenderer")
            ?.optJSONArray("tabs")?.optJSONObject(0)
            ?.optJSONObject("tabRenderer")
            ?.optJSONObject("content")
            ?.optJSONObject("sectionListRenderer")

        val continuationSectionList = json.optJSONObject("continuationContents")
            ?.optJSONObject("sectionListContinuation")
            ?: json.optJSONObject("sectionListContinuation")

        val musicShelfContinuation = json.optJSONObject("continuationContents")
            ?.optJSONObject("musicShelfContinuation")
        val carouselContinuation = json.optJSONObject("continuationContents")
            ?.optJSONObject("musicCarouselShelfContinuation")

        val sectionList = sectionListRenderer?.optJSONArray("contents")
            ?: continuationSectionList?.optJSONArray("contents")
            ?: musicShelfContinuation?.optJSONArray("contents")
            ?: carouselContinuation?.optJSONArray("contents")
            ?: return InnerTubeBrowseResult(emptyList(), null)

        var continuationToken = sectionListRenderer?.optJSONArray("continuations")
            ?.optJSONObject(0)?.optJSONObject("nextContinuationData")?.optString("continuation")
            ?.takeIf { it.isNotBlank() }
            ?: continuationSectionList?.optJSONArray("continuations")
                ?.optJSONObject(0)?.optJSONObject("nextContinuationData")?.optString("continuation")
                ?.takeIf { it.isNotBlank() }
            ?: musicShelfContinuation?.optJSONArray("continuations")
                ?.optJSONObject(0)?.optJSONObject("nextContinuationData")?.optString("continuation")
                ?.takeIf { it.isNotBlank() }
            ?: carouselContinuation?.optJSONArray("continuations")
                ?.optJSONObject(0)?.optJSONObject("nextContinuationData")?.optString("continuation")
                ?.takeIf { it.isNotBlank() }

        for (i in 0 until sectionList.length()) {
            val rawSectionObj = sectionList.optJSONObject(i) ?: continue

            // Check if this item is a continuationItemRenderer
            val continuationItem = rawSectionObj.optJSONObject("continuationItemRenderer")
            if (continuationItem != null && continuationToken.isNullOrBlank()) {
                val endpoint = continuationItem.optJSONObject("continuationEndpoint")
                val token = endpoint?.optJSONObject("continuationCommand")?.optString("token")
                    ?: endpoint?.optJSONObject("browseContinuationEndpoint")?.optString("continuation")
                    ?: endpoint?.optJSONObject("nextContinuationData")?.optString("continuation")
                    ?: endpoint?.optString("continuation")
                    ?: continuationItem.optString("continuation")
                if (!token.isNullOrBlank()) {
                    continuationToken = token
                }
                continue
            }

            val sectionObj = rawSectionObj.optJSONObject("itemSectionRenderer")?.optJSONArray("contents")?.optJSONObject(0)
                ?: rawSectionObj

            val carousel = sectionObj.optJSONObject("musicCarouselShelfRenderer")
            val musicShelf = sectionObj.optJSONObject("musicShelfRenderer")
            val grid = sectionObj.optJSONObject("gridRenderer") ?: sectionObj.optJSONObject("musicGridRenderer")

            val shelfTitle = extractRunsText(carousel?.optJSONObject("header")?.optJSONObject("musicCarouselShelfBasicHeaderRenderer")?.optJSONObject("title")?.optJSONArray("runs"))
                ?: carousel?.optJSONObject("header")?.optJSONObject("musicCarouselShelfBasicHeaderRenderer")?.optJSONObject("title")?.optString("simpleText")?.takeIf { it.isNotBlank() }
                ?: extractRunsText(carousel?.optJSONObject("header")?.optJSONObject("musicHeaderRenderer")?.optJSONObject("title")?.optJSONArray("runs"))
                ?: extractRunsText(musicShelf?.optJSONObject("title")?.optJSONArray("runs"))
                ?: musicShelf?.optJSONObject("title")?.optString("simpleText")?.takeIf { it.isNotBlank() }
                ?: extractRunsText(musicShelf?.optJSONObject("header")?.optJSONObject("musicHeaderRenderer")?.optJSONObject("title")?.optJSONArray("runs"))
                ?: extractRunsText(grid?.optJSONObject("header")?.optJSONObject("gridHeaderRenderer")?.optJSONObject("title")?.optJSONArray("runs"))
                ?: extractRunsText(grid?.optJSONObject("header")?.optJSONObject("musicHeaderRenderer")?.optJSONObject("title")?.optJSONArray("runs"))
                ?: extractRunsText(grid?.optJSONObject("header")?.optJSONObject("musicCarouselShelfBasicHeaderRenderer")?.optJSONObject("title")?.optJSONArray("runs"))
                ?: extractRunsText(grid?.optJSONObject("title")?.optJSONArray("runs"))
                ?: "Featured"

            val shelfSubtitle = extractRunsText(carousel?.optJSONObject("header")?.optJSONObject("musicCarouselShelfBasicHeaderRenderer")?.optJSONObject("strapline")?.optJSONArray("runs"))
                ?: carousel?.optJSONObject("header")?.optJSONObject("musicCarouselShelfBasicHeaderRenderer")?.optJSONObject("strapline")?.optString("simpleText")?.takeIf { it.isNotBlank() }
                ?: extractRunsText(musicShelf?.optJSONObject("strapline")?.optJSONArray("runs"))
                ?: extractRunsText(musicShelf?.optJSONObject("header")?.optJSONObject("musicHeaderRenderer")?.optJSONObject("subtitle")?.optJSONArray("runs"))
                ?: extractRunsText(grid?.optJSONObject("header")?.optJSONObject("gridHeaderRenderer")?.optJSONObject("subtitle")?.optJSONArray("runs"))
                ?: extractRunsText(grid?.optJSONObject("header")?.optJSONObject("musicHeaderRenderer")?.optJSONObject("subtitle")?.optJSONArray("runs"))
                ?: ""

            // Filter out video-specific shelves (e.g. 'Top music videos', 'New music videos', 'Video charts')
            if (isVideoShelf(shelfTitle, shelfSubtitle)) continue

            val items = carousel?.optJSONArray("contents")
                ?: musicShelf?.optJSONArray("contents")
                ?: grid?.optJSONArray("items")
                ?: grid?.optJSONArray("contents")
                ?: continue

            val playlistsInShelf = mutableListOf<InnerTubePlaylist>()
            val tracksInShelf = mutableListOf<InnerTubeTrack>()

            for (j in 0 until items.length()) {
                val itemObj = items.optJSONObject(j) ?: continue
                val twoRow = itemObj.optJSONObject("musicTwoRowItemRenderer")
                val responsive = itemObj.optJSONObject("musicResponsiveListItemRenderer")
                val gridPlaylist = itemObj.optJSONObject("gridPlaylistRenderer")
                val gridVideo = itemObj.optJSONObject("gridVideoRenderer")
                val compactStation = itemObj.optJSONObject("compactStationRenderer")

                if (twoRow != null) {
                    val title = twoRow.optJSONObject("title")?.optJSONArray("runs")?.optJSONObject(0)?.optString("text")
                        ?: twoRow.optJSONObject("title")?.optString("simpleText")
                        ?: continue
                    val subRuns = twoRow.optJSONObject("subtitle")?.optJSONArray("runs")
                    val subtitle = if (subRuns != null) {
                        val sb = StringBuilder()
                        for (k in 0 until subRuns.length()) {
                            sb.append(subRuns.optJSONObject(k)?.optString("text", "") ?: "")
                        }
                        sb.toString().trim()
                    } else {
                        twoRow.optJSONObject("subtitle")?.optString("simpleText", "") ?: ""
                    }

                    // Filter out video items and video playlists
                    if (isVideoShelf(title, subtitle)) continue

                    val navEndpoint = twoRow.optJSONObject("navigationEndpoint")
                        ?: twoRow.optJSONObject("onTap")
                    val browseId = navEndpoint?.optJSONObject("browseEndpoint")?.optString("browseId")
                    val watchEndpoint = navEndpoint?.optJSONObject("watchEndpoint")
                        ?: twoRow.optJSONObject("thumbnailOverlay")?.optJSONObject("musicItemThumbnailOverlayRenderer")
                            ?.optJSONObject("content")?.optJSONObject("musicPlayButtonRenderer")
                            ?.optJSONObject("playNavigationEndpoint")?.optJSONObject("watchEndpoint")
                    val playlistId = watchEndpoint?.optString("playlistId")
                        ?: navEndpoint?.optJSONObject("watchPlaylistEndpoint")?.optString("playlistId")
                    val videoId = watchEndpoint?.optString("videoId")

                    val thumbList = twoRow.optJSONObject("thumbnailRenderer")?.optJSONObject("musicThumbnailRenderer")
                        ?.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
                    val artworkUrl = thumbList?.optJSONObject(thumbList.length() - 1)?.optString("url") ?: ""
                    val highResArt = getHighResArtworkUrl(artworkUrl)

                    // If it's a song item (has videoId and is not explicitly a playlist/album browseId)
                    if (!videoId.isNullOrBlank() && (browseId.isNullOrBlank() || (!browseId.startsWith("VL") && !browseId.startsWith("MPRE") && !browseId.startsWith("UC")))) {
                        val isVideoItem = subtitle.contains("video", ignoreCase = true) ||
                                title.contains("Official Music Video", ignoreCase = true) ||
                                title.contains("Official Video", ignoreCase = true)
                        if (!isVideoItem) {
                            var trackArtist = subtitle
                            if (trackArtist.startsWith("Song • ", ignoreCase = true)) {
                                trackArtist = trackArtist.substring(7).trim()
                            } else if (trackArtist.startsWith("Song •", ignoreCase = true)) {
                                trackArtist = trackArtist.substring(6).trim()
                            }
                            tracksInShelf.add(
                                InnerTubeTrack(
                                    videoId = videoId,
                                    title = title,
                                    artist = trackArtist.ifBlank { "YouTube Music" },
                                    artworkUrl = highResArt,
                                    itemType = "Song"
                                )
                            )
                        }
                    } else {
                        val targetId = when {
                            !browseId.isNullOrBlank() -> browseId
                            !playlistId.isNullOrBlank() -> playlistId
                            !videoId.isNullOrBlank() -> "online:$videoId"
                            else -> ""
                        }
                        if (targetId.isNotBlank()) {
                            playlistsInShelf.add(
                                InnerTubePlaylist(
                                    id = targetId,
                                    title = title,
                                    subtitle = subtitle,
                                    artworkUrl = highResArt
                                )
                            )
                        }
                    }
                } else if (responsive != null) {
                    val track = parseResponsiveListItem(responsive)
                    if (track != null) {
                        if (!track.itemType.equals("Video", ignoreCase = true) &&
                            !track.title.contains("Official Music Video", ignoreCase = true) &&
                            !track.title.contains("Official Video", ignoreCase = true)
                        ) {
                            tracksInShelf.add(track)
                        }
                    } else {
                        // Responsive item might be a playlist/album
                        val flexColumns = responsive.optJSONArray("flexColumns")
                        val col1 = flexColumns?.optJSONObject(0)?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
                            ?.optJSONObject("text")?.optJSONArray("runs")
                        val responsiveTitle = col1?.optJSONObject(0)?.optString("text")
                        val navEndpoint = col1?.optJSONObject(0)?.optJSONObject("navigationEndpoint")
                            ?: responsive.optJSONObject("navigationEndpoint")
                        val browseId = navEndpoint?.optJSONObject("browseEndpoint")?.optString("browseId")
                        val playlistId = navEndpoint?.optJSONObject("watchPlaylistEndpoint")?.optString("playlistId")
                        val targetId = browseId ?: playlistId
                        if (!targetId.isNullOrBlank() && !responsiveTitle.isNullOrBlank()) {
                            var responsiveSubtitle = ""
                            if (flexColumns.length() > 1) {
                                val col2Runs = flexColumns.optJSONObject(1)?.optJSONObject("musicResponsiveListItemFlexColumnRenderer")
                                    ?.optJSONObject("text")?.optJSONArray("runs")
                                responsiveSubtitle = extractRunsText(col2Runs) ?: ""
                            }
                            val thumbList = responsive.optJSONObject("thumbnail")?.optJSONObject("musicThumbnailRenderer")
                                ?.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
                            val thumbUrl = thumbList?.optJSONObject(thumbList.length() - 1)?.optString("url")
                            if (!isVideoShelf(responsiveTitle, responsiveSubtitle)) {
                                playlistsInShelf.add(
                                    InnerTubePlaylist(
                                        id = targetId,
                                        title = responsiveTitle,
                                        subtitle = responsiveSubtitle,
                                        artworkUrl = getHighResArtworkUrl(thumbUrl)
                                    )
                                )
                            }
                        }
                    }
                } else if (gridPlaylist != null) {
                    val plTitle = gridPlaylist.optJSONObject("title")?.optJSONArray("runs")?.optJSONObject(0)?.optString("text")
                        ?: gridPlaylist.optJSONObject("title")?.optString("simpleText")
                    val plId = gridPlaylist.optJSONObject("navigationEndpoint")?.optJSONObject("browseEndpoint")?.optString("browseId")
                        ?: gridPlaylist.optString("playlistId")
                    val sub = extractRunsText(gridPlaylist.optJSONObject("shortBylineText")?.optJSONArray("runs")) ?: ""
                    val thumbList = gridPlaylist.optJSONObject("thumbnail")?.optJSONObject("musicThumbnailRenderer")
                        ?.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
                        ?: gridPlaylist.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
                    val thumbUrl = thumbList?.optJSONObject(thumbList.length() - 1)?.optString("url")
                    if (!plTitle.isNullOrBlank() && !plId.isNullOrBlank() && !isVideoShelf(plTitle, sub)) {
                        playlistsInShelf.add(
                            InnerTubePlaylist(
                                id = plId,
                                title = plTitle,
                                subtitle = sub,
                                artworkUrl = getHighResArtworkUrl(thumbUrl)
                            )
                        )
                    }
                } else if (gridVideo != null) {
                    val vTitle = gridVideo.optJSONObject("title")?.optJSONArray("runs")?.optJSONObject(0)?.optString("text")
                        ?: gridVideo.optJSONObject("title")?.optString("simpleText")
                    val vId = gridVideo.optString("videoId").takeIf { it.isNotBlank() }
                        ?: gridVideo.optJSONObject("navigationEndpoint")?.optJSONObject("watchEndpoint")?.optString("videoId")
                    val artistName = extractRunsText(gridVideo.optJSONObject("shortBylineText")?.optJSONArray("runs")) ?: "YouTube Music"
                    val thumbList = gridVideo.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
                    val thumbUrl = thumbList?.optJSONObject(thumbList.length() - 1)?.optString("url")
                    if (!vTitle.isNullOrBlank() && !vId.isNullOrBlank() && !isVideoShelf(vTitle, artistName)) {
                        tracksInShelf.add(
                            InnerTubeTrack(
                                videoId = vId,
                                title = vTitle,
                                artist = artistName,
                                artworkUrl = getHighResArtworkUrl(thumbUrl),
                                itemType = "Song"
                            )
                        )
                    }
                } else if (compactStation != null) {
                    val sTitle = compactStation.optJSONObject("title")?.optJSONArray("runs")?.optJSONObject(0)?.optString("text")
                    val sNav = compactStation.optJSONObject("navigationEndpoint")
                    val sBrowseId = sNav?.optJSONObject("browseEndpoint")?.optString("browseId")
                    val sPlaylistId = sNav?.optJSONObject("watchEndpoint")?.optString("playlistId")
                    val sTargetId = sBrowseId ?: sPlaylistId
                    val sub = extractRunsText(compactStation.optJSONObject("description")?.optJSONArray("runs")) ?: ""
                    val thumbList = compactStation.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
                    val thumbUrl = thumbList?.optJSONObject(thumbList.length() - 1)?.optString("url")
                    if (!sTitle.isNullOrBlank() && !sTargetId.isNullOrBlank() && !isVideoShelf(sTitle, sub)) {
                        playlistsInShelf.add(
                            InnerTubePlaylist(
                                id = sTargetId,
                                title = sTitle,
                                subtitle = sub,
                                artworkUrl = getHighResArtworkUrl(thumbUrl)
                            )
                        )
                    }
                }
            }

            if (playlistsInShelf.isNotEmpty() || tracksInShelf.isNotEmpty()) {
                shelves.add(
                    InnerTubeShelf(
                        title = shelfTitle,
                        subtitle = shelfSubtitle,
                        playlists = playlistsInShelf,
                        tracks = tracksInShelf
                    )
                )
            }
        }

        if (continuationToken.isNullOrBlank()) {
            continuationToken = extractContinuationTokenFallback(json)
        }

        return InnerTubeBrowseResult(shelves, continuationToken)
    }

    private fun extractContinuationTokenFallback(json: JSONObject): String? {
        val jsonStr = json.toString()
        val commandTokenRegex = Regex("\"continuationCommand\"\\s*:\\s*\\{[^}]*\"token\"\\s*:\\s*\"([^\"]+)\"")
        val nextContinuationRegex = Regex("\"nextContinuationData\"\\s*:\\s*\\{[^}]*\"continuation\"\\s*:\\s*\"([^\"]+)\"")
        val continuationRegex = Regex("\"continuation\"\\s*:\\s*\"([a-zA-Z0-9%_-]{20,})\"")
        val tokenRegex = Regex("\"token\"\\s*:\\s*\"([a-zA-Z0-9%_-]{20,})\"")
        return commandTokenRegex.find(jsonStr)?.groupValues?.getOrNull(1)
            ?: nextContinuationRegex.find(jsonStr)?.groupValues?.getOrNull(1)
            ?: continuationRegex.find(jsonStr)?.groupValues?.getOrNull(1)
            ?: tokenRegex.find(jsonStr)?.groupValues?.getOrNull(1)
    }

    fun parseBrowseShelves(json: JSONObject): List<InnerTubeShelf> {
        return parseBrowseResult(json).shelves
    }

    // ==========================================
    // 4. PLAYLIST TRACKS (/browse)
    // ==========================================
    suspend fun getPlaylistTracks(playlistId: String): List<InnerTubeTrack> = withContext(Dispatchers.IO) {
        if (playlistId.startsWith("online:")) {
            val videoId = playlistId.removePrefix("online:")
            val radioTracks = getRadioTracks(videoId)
            if (radioTracks.isNotEmpty()) return@withContext radioTracks
        }

        val cleanBrowseId = when {
            playlistId.startsWith("VL") || playlistId.startsWith("MPRE") || playlistId.startsWith("FEmusic") || playlistId.startsWith("UC") -> playlistId
            else -> "VL$playlistId"
        }
        val payload = JSONObject().apply {
            put("context", buildContext())
            put("browseId", cleanBrowseId)
        }

        try {
            val request = buildBaseRequest("browse", payload)
            val resultTracks = httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errBody = response.body?.string()
                    Log.w(TAG, "getPlaylistTracks returned error: ${response.code}")
                    logHttpFailure("/browse", response.code, errBody, "playlist:$playlistId")
                    return@use null
                }
                val json = JSONObject(response.body?.string() ?: return@use null)
                extractVisitorData(response, json)
                val parsed = parsePlaylistTracks(json)
                val desc = parsePlaylistDescription(json)
                if (!desc.isNullOrBlank()) {
                    val cleanId = playlistId.removePrefix("VL")
                    playlistDescriptions[cleanId] = desc
                    playlistDescriptions[playlistId] = desc
                }
                val isAlbum = cleanBrowseId.startsWith("MPRE")
                val headerTitle = if (isAlbum) parseAlbumHeaderTitle(json) else null
                if (isAlbum) {
                    parsed.map { track ->
                        track.copy(
                            album = headerTitle ?: track.album,
                            albumBrowseId = cleanBrowseId
                        )
                    }
                } else {
                    parsed
                }
            }
            if (resultTracks.isNullOrEmpty() && playlistId.contains("RD")) {
                val videoId = playlistId.removePrefix("VL").removePrefix("RDAMVM").removePrefix("RD")
                return@withContext getRadioTracks(videoId)
            }
            return@withContext resultTracks ?: emptyList()
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "getPlaylistTracks failed for playlistId: $playlistId", e)
            AppDiagnostics.logE(TAG, "getPlaylistTracks failed for $playlistId", e)
            if (playlistId.contains("RD")) {
                val videoId = playlistId.removePrefix("VL").removePrefix("RDAMVM").removePrefix("RD")
                return@withContext getRadioTracks(videoId)
            }
            return@withContext emptyList()
        }
    }

    private fun parseAlbumHeaderTitle(json: JSONObject): String? {
        val twoColumnTabs = json.optJSONObject("contents")
            ?.optJSONObject("twoColumnBrowseResultsRenderer")
            ?.optJSONArray("tabs")?.optJSONObject(0)
            ?.optJSONObject("tabRenderer")
            ?.optJSONObject("content")
            ?.optJSONObject("sectionListRenderer")
            ?.optJSONArray("contents")

        val singleColumnTabs = json.optJSONObject("contents")
            ?.optJSONObject("singleColumnBrowseResultsRenderer")
            ?.optJSONArray("tabs")?.optJSONObject(0)
            ?.optJSONObject("tabRenderer")
            ?.optJSONObject("content")
            ?.optJSONObject("sectionListRenderer")
            ?.optJSONArray("contents")

        val secList = twoColumnTabs ?: singleColumnTabs
        if (secList != null) {
            for (i in 0 until secList.length()) {
                val header = secList.optJSONObject(i)?.optJSONObject("musicResponsiveHeaderRenderer")
                    ?: secList.optJSONObject(i)?.optJSONObject("musicDetailHeaderRenderer")
                if (header != null) {
                    val titleObj = header.opt("title")
                    val title = extractRunsText(titleObj)
                    if (!title.isNullOrBlank()) return title
                }
            }
        }

        val items = mutableListOf<JSONObject>()
        collectJsonObjects(json, "musicResponsiveHeaderRenderer", items)
        collectJsonObjects(json, "musicDetailHeaderRenderer", items)
        for (item in items) {
            val title = extractRunsText(item.opt("title"))
            if (!title.isNullOrBlank()) return title
        }
        return null
    }

    private val playlistDescriptions = java.util.concurrent.ConcurrentHashMap<String, String>()

    fun getCachedPlaylistDescription(playlistId: String): String? {
        val cleanId = playlistId.removePrefix("VL")
        return playlistDescriptions[cleanId] ?: playlistDescriptions[playlistId]
    }

    suspend fun fetchPlaylistDescription(playlistId: String): String? = withContext(Dispatchers.IO) {
        val cleanId = playlistId.removePrefix("VL")
        val cached = playlistDescriptions[cleanId] ?: playlistDescriptions[playlistId]
        if (!cached.isNullOrBlank()) {
            return@withContext cached
        }

        val cleanBrowseId = when {
            playlistId.startsWith("VL") || playlistId.startsWith("MPRE") || playlistId.startsWith("FEmusic") || playlistId.startsWith("UC") -> playlistId
            else -> "VL$playlistId"
        }
        val payload = JSONObject().apply {
            put("context", buildContext())
            put("browseId", cleanBrowseId)
        }
        try {
            val request = buildBaseRequest("browse", payload)
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errBody = response.body?.string()
                    logHttpFailure("/browse", response.code, errBody, "playlistDesc:$playlistId")
                    return@withContext null
                }
                val bodyStr = response.body?.string() ?: return@withContext null
                val json = JSONObject(bodyStr)
                extractVisitorData(response, json)
                val desc = parsePlaylistDescription(json)
                if (!desc.isNullOrBlank()) {
                    playlistDescriptions[cleanId] = desc
                    playlistDescriptions[playlistId] = desc
                }
                return@withContext desc
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "fetchPlaylistDescription failed for $playlistId", e)
            return@withContext null
        }
    }

    private fun extractRunsText(obj: Any?): String? {
        if (obj == null) return null
        if (obj is String) {
            val trimmed = obj.trim()
            if (trimmed.isNotBlank()) return trimmed
            return null
        }
        if (obj is JSONObject) {
            val directText = obj.optString("simpleText", "").ifBlank { obj.optString("text", "") }
            if (directText.isNotBlank()) return directText

            val runs = obj.optJSONArray("runs")
            if (runs != null && runs.length() > 0) {
                val sb = StringBuilder()
                for (i in 0 until runs.length()) {
                    val runObj = runs.optJSONObject(i)
                    val text = runObj?.optString("text", "") ?: ""
                    sb.append(text)
                }
                val res = sb.toString().trim()
                if (res.isNotBlank()) return res
            }
        }
        return null
    }

    private fun parsePlaylistDescription(json: JSONObject): String? {
        fun extractFromNode(node: Any?, depth: Int = 0): String? {
            if (node == null || depth > 10) return null
            if (node is JSONObject) {
                // Priority 1: User-editable playlist header (for user-owned playlists)
                val editHdr = node.optJSONObject("musicPlaylistEditHeaderRenderer")
                    ?: node.optJSONObject("editHeader")?.optJSONObject("musicPlaylistEditHeaderRenderer")
                if (editHdr != null) {
                    val descNode = editHdr.opt("description")
                    val descText = extractRunsText(descNode)
                    if (!descText.isNullOrBlank() && !descText.startsWith("Playlist •", ignoreCase = true) && !descText.startsWith("Album •", ignoreCase = true)) {
                        return descText
                    }
                }

                // Priority 2: Description shelf renderer (for curated/public playlists with description shelves)
                val shelfDesc = node.optJSONObject("musicDescriptionShelfRenderer")?.opt("description")
                if (shelfDesc != null) {
                    val descText = extractRunsText(shelfDesc)
                    if (!descText.isNullOrBlank() && !descText.startsWith("Playlist •", ignoreCase = true) && !descText.startsWith("Album •", ignoreCase = true)) {
                        return descText
                    }
                }

                // Priority 3: Responsive header description
                val respHdr = node.optJSONObject("musicResponsiveHeaderRenderer")
                    ?: node.optJSONObject("musicDetailHeaderRenderer")
                if (respHdr != null) {
                    val descObj = respHdr.opt("description")
                    if (descObj is JSONObject) {
                        val innerShelf = descObj.optJSONObject("musicDescriptionShelfRenderer")?.opt("description")
                        val innerShelfText = extractRunsText(innerShelf)
                        if (!innerShelfText.isNullOrBlank() && !innerShelfText.startsWith("Playlist •", ignoreCase = true)) {
                            return innerShelfText
                        }
                    }
                    val descText = extractRunsText(descObj)
                    if (!descText.isNullOrBlank() && !descText.startsWith("Playlist •", ignoreCase = true) && !descText.startsWith("Album •", ignoreCase = true)) {
                        return descText
                    }
                }

                // Priority 4: Search children, strictly skipping microformat, accessibility, tracking, and track list items
                for (key in node.keys()) {
                    if (key == "microformat" || key == "microformatDataRenderer" || key == "accessibility" ||
                        key == "accessibilityData" || key == "trackingParams" || key == "musicResponsiveListItemRenderer" ||
                        key == "playlistVideoRenderer" || key == "continuations" || key == "subtitle" || key == "secondSubtitle" || key == "straplineTextOne" || key == "straplineTextTwo"
                    ) {
                        continue
                    }
                    val child = node.opt(key)
                    val res = extractFromNode(child, depth + 1)
                    if (!res.isNullOrBlank()) return res
                }
            } else if (node is org.json.JSONArray) {
                for (i in 0 until node.length()) {
                    val item = node.opt(i)
                    val res = extractFromNode(item, depth + 1)
                    if (!res.isNullOrBlank()) return res
                }
            }
            return null
        }

        return extractFromNode(json)
    }

    private fun parsePlaylistTracks(json: JSONObject): List<InnerTubeTrack> {
        val tracks = mutableListOf<InnerTubeTrack>()
        val twoColumnSections = json.optJSONObject("contents")
            ?.optJSONObject("twoColumnBrowseResultsRenderer")
            ?.optJSONObject("secondaryContents")
            ?.optJSONObject("sectionListRenderer")
            ?.optJSONArray("contents")

        val singleColumnSections = json.optJSONObject("contents")
            ?.optJSONObject("singleColumnBrowseResultsRenderer")
            ?.optJSONArray("tabs")?.optJSONObject(0)
            ?.optJSONObject("tabRenderer")
            ?.optJSONObject("content")
            ?.optJSONObject("sectionListRenderer")
            ?.optJSONArray("contents")

        val twoColumnTabs = json.optJSONObject("contents")
            ?.optJSONObject("twoColumnBrowseResultsRenderer")
            ?.optJSONArray("tabs")?.optJSONObject(0)
            ?.optJSONObject("tabRenderer")
            ?.optJSONObject("content")
            ?.optJSONObject("sectionListRenderer")
            ?.optJSONArray("contents")

        val sectionList = twoColumnSections ?: singleColumnSections ?: twoColumnTabs

        if (sectionList != null) {
            for (i in 0 until sectionList.length()) {
                val shelf = sectionList.optJSONObject(i)?.optJSONObject("musicPlaylistShelfRenderer")
                    ?: sectionList.optJSONObject(i)?.optJSONObject("musicShelfRenderer") ?: continue

                val items = shelf.optJSONArray("contents") ?: continue
                for (j in 0 until items.length()) {
                    val item = items.optJSONObject(j)?.optJSONObject("musicResponsiveListItemRenderer") ?: continue
                    val track = parseResponsiveListItem(item)
                    if (track != null) {
                        tracks.add(track)
                    }
                }
            }
        }

        // Fallback: If sectionList didn't match, collect any musicResponsiveListItemRenderer across the payload
        if (tracks.isEmpty()) {
            val items = mutableListOf<JSONObject>()
            collectJsonObjects(json, "musicResponsiveListItemRenderer", items)
            for (item in items) {
                val track = parseResponsiveListItem(item)
                if (track != null) {
                    tracks.add(track)
                }
            }
        }

        return tracks.distinctBy { it.videoId }
    }

    private fun collectJsonObjects(node: Any?, keyToFind: String, result: MutableList<JSONObject>, depth: Int = 0) {
        if (depth > 12 || node == null) return
        if (node is JSONObject) {
            val target = node.optJSONObject(keyToFind)
            if (target != null) {
                result.add(target)
            }
            val keys = node.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                collectJsonObjects(node.opt(k), keyToFind, result, depth + 1)
            }
        } else if (node is org.json.JSONArray) {
            for (i in 0 until node.length()) {
                collectJsonObjects(node.opt(i), keyToFind, result, depth + 1)
            }
        }
    }

    // ==========================================
    // 5. USER AUTHENTICATED LIBRARY (LIKED SONGS & PLAYLISTS)
    // ==========================================
    suspend fun getUserPlaylists(): List<InnerTubePlaylist> = withContext(Dispatchers.IO) {
        if (!isLoggedIn()) return@withContext emptyList()

        val payload = JSONObject().apply {
            put("context", buildContext())
            put("browseId", "FEmusic_liked_playlists")
        }

        try {
            val request = buildBaseRequest("browse", payload)
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext emptyList()
                val json = JSONObject(response.body?.string() ?: return@withContext emptyList())
                val playlists = mutableListOf<InnerTubePlaylist>()

                val sectionList = json.optJSONObject("contents")
                    ?.optJSONObject("singleColumnBrowseResultsRenderer")
                    ?.optJSONArray("tabs")?.optJSONObject(0)
                    ?.optJSONObject("tabRenderer")
                    ?.optJSONObject("content")
                    ?.optJSONObject("sectionListRenderer")
                    ?.optJSONArray("contents") ?: return@withContext emptyList()

                for (i in 0 until sectionList.length()) {
                    val grid = sectionList.optJSONObject(i)?.optJSONObject("gridRenderer") ?: continue
                    val items = grid.optJSONArray("items") ?: continue
                    for (j in 0 until items.length()) {
                        val item = items.optJSONObject(j)?.optJSONObject("musicTwoRowItemRenderer") ?: continue
                        val title = item.optJSONObject("title")?.optJSONArray("runs")?.optJSONObject(0)?.optString("text") ?: continue
                        val subtitle = item.optJSONObject("subtitle")?.optJSONArray("runs")?.optJSONObject(0)?.optString("text") ?: ""
                        val browseId = item.optJSONObject("navigationEndpoint")?.optJSONObject("browseEndpoint")?.optString("browseId") ?: ""
                        val thumbList = item.optJSONObject("thumbnailRenderer")?.optJSONObject("musicThumbnailRenderer")
                            ?.optJSONObject("thumbnail")?.optJSONArray("thumbnails")
                        val artwork = thumbList?.optJSONObject(thumbList.length() - 1)?.optString("url")

                        if (browseId.isNotBlank()) {
                            playlists.add(
                                InnerTubePlaylist(
                                    id = browseId,
                                    title = title,
                                    subtitle = subtitle,
                                    artworkUrl = getHighResArtworkUrl(artwork)
                                )
                            )
                        }
                    }
                }
                return@withContext playlists
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "getUserPlaylists failed", e)
            return@withContext emptyList()
        }
    }

    suspend fun getLikedSongs(): List<InnerTubeTrack> = withContext(Dispatchers.IO) {
        if (!isLoggedIn()) return@withContext emptyList()
        return@withContext getPlaylistTracks("LM")
    }

    suspend fun setTrackLiked(videoId: String, isLiked: Boolean): Boolean = withContext(Dispatchers.IO) {
        if (!isLoggedIn() || videoId.isBlank()) return@withContext false

        val endpoint = if (isLiked) "like/like" else "like/removelike"
        val payload = JSONObject().apply {
            put("context", buildContext())
            put("target", JSONObject().apply {
                put("videoId", videoId)
            })
        }

        try {
            val request = buildBaseRequest(endpoint, payload)
            httpClient.newCall(request).execute().use { response ->
                return@withContext response.isSuccessful
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "setTrackLiked failed for videoId: $videoId", e)
            return@withContext false
        }
    }

    suspend fun addTrackToPlaylist(playlistId: String, videoId: String): Boolean = withContext(Dispatchers.IO) {
        if (!isLoggedIn() || playlistId.isBlank() || videoId.isBlank()) return@withContext false

        val cleanPlaylistId = playlistId.removePrefix("VL")
        val payload = JSONObject().apply {
            put("context", buildContext())
            put("playlistId", cleanPlaylistId)
            put("actions", org.json.JSONArray().apply {
                put(JSONObject().apply {
                    put("addedVideoId", videoId)
                    put("action", "ACTION_ADD_VIDEO")
                })
            })
        }

        try {
            val request = buildBaseRequest("browse/edit_playlist", payload)
            httpClient.newCall(request).execute().use { response ->
                val body = response.body?.string() ?: ""
                Log.d(TAG, "addTrackToPlaylist response code: ${response.code}, body: ${body.take(200)}")
                return@withContext response.isSuccessful
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "addTrackToPlaylist failed for playlist: $playlistId, videoId: $videoId", e)
            return@withContext false
        }
    }

    suspend fun createPlaylist(title: String, description: String = ""): String? = withContext(Dispatchers.IO) {
        if (!isLoggedIn() || title.isBlank()) return@withContext null

        val payload = JSONObject().apply {
            put("context", buildContext())
            put("title", title)
            put("description", description)
            put("privacyStatus", "PRIVATE")
        }

        try {
            val request = buildBaseRequest("playlist/create", payload)
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errBody = response.body?.string()
                    logHttpFailure("/playlist/create", response.code, errBody, "createPlaylist")
                    return@withContext null
                }
                val json = JSONObject(response.body?.string() ?: return@withContext null)
                val playlistId = json.optString("playlistId")
                return@withContext if (playlistId.isNotBlank()) playlistId else null
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "createPlaylist failed for title: $title", e)
            return@withContext null
        }
    }

    suspend fun editPlaylistDetails(playlistId: String, newName: String, newDescription: String = ""): Boolean = withContext(Dispatchers.IO) {
        if (!isLoggedIn() || playlistId.isBlank() || newName.isBlank()) return@withContext false
        val cleanPlaylistId = playlistId.removePrefix("VL")
        val payload = JSONObject().apply {
            put("context", buildContext())
            put("playlistId", cleanPlaylistId)
            put("actions", org.json.JSONArray().apply {
                put(JSONObject().apply {
                    put("action", "ACTION_SET_PLAYLIST_NAME")
                    put("playlistName", newName)
                })
                put(JSONObject().apply {
                    put("action", "ACTION_SET_PLAYLIST_DESCRIPTION")
                    put("playlistDescription", newDescription)
                })
            })
        }
        try {
            val request = buildBaseRequest("browse/edit_playlist", payload)
            httpClient.newCall(request).execute().use { response ->
                val body = response.body?.string() ?: ""
                Log.d(TAG, "editPlaylistDetails response code: ${response.code}, body: ${body.take(200)}")
                return@withContext response.isSuccessful
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "editPlaylistDetails failed for playlist: $playlistId", e)
            return@withContext false
        }
    }

    suspend fun renamePlaylist(playlistId: String, newName: String): Boolean =
        editPlaylistDetails(playlistId, newName, "")

    suspend fun deletePlaylist(playlistId: String): Boolean = withContext(Dispatchers.IO) {
        if (!isLoggedIn() || playlistId.isBlank()) return@withContext false
        val cleanPlaylistId = playlistId.removePrefix("VL")
        val payload = JSONObject().apply {
            put("context", buildContext())
            put("playlistId", cleanPlaylistId)
        }
        try {
            val request = buildBaseRequest("playlist/delete", payload)
            httpClient.newCall(request).execute().use { response ->
                val body = response.body?.string() ?: ""
                Log.d(TAG, "deletePlaylist response code: ${response.code}, body: ${body.take(200)}")
                return@withContext response.isSuccessful
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "deletePlaylist failed for playlist: $playlistId", e)
            return@withContext false
        }
    }

    suspend fun removeTrackFromPlaylist(playlistId: String, videoId: String): Boolean = withContext(Dispatchers.IO) {
        if (!isLoggedIn() || playlistId.isBlank() || videoId.isBlank()) return@withContext false
        val cleanPlaylistId = playlistId.removePrefix("VL")
        val payload = JSONObject().apply {
            put("context", buildContext())
            put("playlistId", cleanPlaylistId)
            put("actions", org.json.JSONArray().apply {
                put(JSONObject().apply {
                    put("action", "ACTION_REMOVE_VIDEO_BY_VIDEO_ID")
                    put("removedVideoId", videoId)
                })
            })
        }
        try {
            val request = buildBaseRequest("browse/edit_playlist", payload)
            httpClient.newCall(request).execute().use { response ->
                val body = response.body?.string() ?: ""
                Log.d(TAG, "removeTrackFromPlaylist response code: ${response.code}, body: ${body.take(200)}")
                return@withContext response.isSuccessful
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "removeTrackFromPlaylist failed for playlist: $playlistId, videoId: $videoId", e)
            return@withContext false
        }
    }


    // ==========================================
    // 7. ACCOUNT PROFILE (/account/account_menu)
    // ==========================================
    suspend fun getAccountInfo(): InnerTubeAccountInfo? = withContext(Dispatchers.IO) {
        if (!isLoggedIn()) return@withContext null
        val payload = JSONObject().apply {
            put("context", buildContext())
        }
        try {
            val request = buildBaseRequest("account/account_menu", payload)
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errBody = response.body?.string()
                    Log.w(TAG, "getAccountInfo returned error: ${response.code}")
                    logHttpFailure("/account/account_menu", response.code, errBody, "getAccountInfo")
                    return@withContext null
                }
                val json = JSONObject(response.body?.string() ?: return@withContext null)
                val actions = json.optJSONArray("actions") ?: return@withContext null
                val header = actions.optJSONObject(0)
                    ?.optJSONObject("openPopupAction")
                    ?.optJSONObject("popup")
                    ?.optJSONObject("multiPageMenuRenderer")
                    ?.optJSONObject("header")
                    ?.optJSONObject("activeAccountHeaderRenderer") ?: return@withContext null

                val name = header.optJSONObject("accountName")?.optJSONArray("runs")?.optJSONObject(0)?.optString("text")
                    ?: "YouTube Music User"
                val handle = header.optJSONObject("channelHandle")?.optJSONArray("runs")?.optJSONObject(0)?.optString("text")
                    ?: header.optJSONObject("email")?.optJSONArray("runs")?.optJSONObject(0)?.optString("text")
                val thumbs = header.optJSONObject("accountPhoto")?.optJSONArray("thumbnails")
                val avatar = thumbs?.optJSONObject(thumbs.length() - 1)?.optString("url")

                Log.d(TAG, "Fetched account info: name='$name', handle='$handle'")
                return@withContext InnerTubeAccountInfo(name, handle, avatar)
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e(TAG, "getAccountInfo failed", e)
            return@withContext null
        }
    }

    // ==========================================
    // UTILS
    // ==========================================
    private fun parseDurationToSeconds(text: String): Int {
        if (text.isBlank() || !text.contains(":")) return 0
        val parts = text.split(":")
        return try {
            when (parts.size) {
                2 -> parts[0].toInt() * 60 + parts[1].toInt()
                3 -> parts[0].toInt() * 3600 + parts[1].toInt() * 60 + parts[2].toInt()
                else -> 0
            }
        } catch (_: Exception) {
            0
        }
    }

    private fun getHighResArtworkUrl(url: String?): String? {
        if (url.isNullOrBlank()) return null
        return if (url.contains("=w") || url.contains("=s")) {
            url.replace(Regex("=w\\d+-h\\d+.*"), "=w1200-h1200-l90-rj")
                .replace(Regex("=s\\d+.*"), "=s1200")
        } else if (url.contains("/vi/") && url.contains("/hqdefault.jpg")) {
            url.replace("/hqdefault.jpg", "/maxresdefault.jpg")
        } else {
            url
        }
    }
}
