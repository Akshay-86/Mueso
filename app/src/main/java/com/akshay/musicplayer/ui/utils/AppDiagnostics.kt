package com.akshay.musicplayer.ui.utils

import android.content.Context
import android.os.Build
import com.akshay.musicplayer.BuildConfig
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Thread-safe diagnostic logger and crash/spec report builder.
 * Maintains a deduplicated in-memory ring buffer for warnings/errors and a
 * lightweight lifecycle/playback breadcrumb buffer, backed by a 64 KB file in internal storage.
 */
object AppDiagnostics {
    private const val MAX_ENTRIES = 150
    private const val MAX_BREADCRUMBS = 40
    private const val MAX_FILE_BYTES = 64 * 1024
    private const val LOG_FILE_NAME = "mueso_diag_logs.txt"

    data class RuntimeSnapshot(
        val layoutMode: String = "unknown",
        val isYouTubeLoggedIn: Boolean? = null,
        val hasGuestVisitorData: Boolean? = null,
        val isNetworkOnline: Boolean? = null,
        val queueSize: Int? = null,
        val currentTrackType: String = "none",
        val playbackState: String = "IDLE",
        val isPlaying: Boolean? = null
    )

    private data class DiagEntry(
        val level: String,
        val tag: String,
        val message: String,
        val throwablePart: String,
        val lastTimestamp: String,
        val count: Int = 1
    ) {
        fun matches(level: String, tag: String, message: String, throwablePart: String): Boolean {
            return this.level == level &&
                this.tag == tag &&
                this.message == message &&
                normalizeThrowableForDedup(this.throwablePart) == normalizeThrowableForDedup(throwablePart)
        }

        fun format(): String {
            val suffix = if (count > 1) " (x$count)" else ""
            val prefix = if (lastTimestamp.isNotBlank()) "[$lastTimestamp] " else ""
            return "$prefix$level/$tag: $message$throwablePart$suffix"
        }
    }

    private val PERSISTED_LINE_REGEX = Regex("^\\[([^\\]]+)]\\s+([A-Z]+)/([^:]+):\\s*(.*?)(?:\\s+\\(x(\\d+)\\))?$")
    private val STACK_LINE_NUMBER_REGEX = Regex("\\(([A-Za-z0-9_.$<>]+):-?\\d+\\)")

    private val lock = Any()
    private val fileWriteLock = Any()
    private val entries = ArrayDeque<DiagEntry>(MAX_ENTRIES)
    private val breadcrumbs = ArrayDeque<DiagEntry>(MAX_BREADCRUMBS)
    private val timestampFormat = SimpleDateFormat("MM-dd HH:mm:ss", Locale.US)
    private val ioExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "MuesoDiagLogger").apply { isDaemon = true }
    }

    @Volatile
    private var runtimeSnapshotProvider: (() -> RuntimeSnapshot)? = null

    private var initialized = false
    private var logFile: File? = null
    private var previousHandler: Thread.UncaughtExceptionHandler? = null

    fun init(context: Context) {
        val appContext = context.applicationContext ?: context
        synchronized(lock) {
            if (initialized) return
            initialized = true

            val file = File(appContext.filesDir, LOG_FILE_NAME)
            logFile = file

            if (file.exists()) {
                try {
                    val parsedEntries = mutableListOf<DiagEntry>()
                    val parsedBreadcrumbs = mutableListOf<DiagEntry>()
                    file.readLines(Charsets.UTF_8)
                        .asSequence()
                        .map { it.trimEnd() }
                        .filter { it.isNotBlank() }
                        .forEach { line ->
                            val parsed = parsePersistedLine(line)
                            if (parsed.level == "I") {
                                parsedBreadcrumbs.add(parsed)
                            } else {
                                parsedEntries.add(parsed)
                            }
                        }

                    entries.clear()
                    val dedupedEntries = ArrayList<DiagEntry>()
                    for (parsed in parsedEntries) {
                        val existingIdx = dedupedEntries.indexOfLast {
                            it.matches(parsed.level, parsed.tag, parsed.message, parsed.throwablePart)
                        }
                        if (existingIdx >= 0) {
                            val existing = dedupedEntries.removeAt(existingIdx)
                            dedupedEntries.add(
                                existing.copy(
                                    throwablePart = parsed.throwablePart.ifBlank { existing.throwablePart },
                                    lastTimestamp = parsed.lastTimestamp.ifBlank { existing.lastTimestamp },
                                    count = existing.count + parsed.count
                                )
                            )
                        } else {
                            dedupedEntries.add(parsed)
                        }
                    }
                    val entryTail = if (dedupedEntries.size > MAX_ENTRIES) {
                        dedupedEntries.subList(dedupedEntries.size - MAX_ENTRIES, dedupedEntries.size)
                    } else {
                        dedupedEntries
                    }
                    entries.addAll(entryTail)

                    breadcrumbs.clear()
                    val crumbTail = if (parsedBreadcrumbs.size > MAX_BREADCRUMBS) {
                        parsedBreadcrumbs.subList(parsedBreadcrumbs.size - MAX_BREADCRUMBS, parsedBreadcrumbs.size)
                    } else {
                        parsedBreadcrumbs
                    }
                    breadcrumbs.addAll(crumbTail)
                } catch (_: Exception) {
                    // Ignore corrupted diagnostic log file on startup
                }
            }

            val currentHandler = Thread.getDefaultUncaughtExceptionHandler()
            previousHandler = currentHandler
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                recordFatalSync(thread, throwable)
                previousHandler?.uncaughtException(thread, throwable)
            }
        }
    }

    fun registerRuntimeSnapshotProvider(provider: () -> RuntimeSnapshot) {
        runtimeSnapshotProvider = provider
    }

    fun logI(tag: String, message: String) {
        appendBreadcrumb(tag, message)
    }

    fun logW(tag: String, message: String, throwable: Throwable? = null) {
        appendEntry("W", tag, message, throwable)
    }

    fun logE(tag: String, message: String, throwable: Throwable? = null) {
        appendEntry("E", tag, message, throwable)
    }

    fun getLogCount(): Int {
        synchronized(lock) {
            return entries.size
        }
    }

    fun getRecentLogs(maxLines: Int = 80): List<String> {
        if (maxLines <= 0) return emptyList()
        synchronized(lock) {
            if (entries.isEmpty()) return emptyList()
            val count = minOf(maxLines, entries.size)
            val start = entries.size - count
            return entries.drop(start).map { it.format() }
        }
    }

    internal fun getRecentLogsNewestFirst(maxLines: Int = 80): List<String> =
        getRecentLogs(maxLines).asReversed()

    fun getRecentBreadcrumbs(maxLines: Int = 30): List<String> {
        if (maxLines <= 0) return emptyList()
        synchronized(lock) {
            if (breadcrumbs.isEmpty()) return emptyList()
            val count = minOf(maxLines, breadcrumbs.size)
            val start = breadcrumbs.size - count
            return breadcrumbs.drop(start).map { it.format() }
        }
    }

    fun clearLogs() {
        val file: File?
        synchronized(lock) {
            entries.clear()
            breadcrumbs.clear()
            file = logFile
        }
        if (file != null) {
            ioExecutor.execute {
                synchronized(fileWriteLock) {
                    try {
                        if (file.exists()) {
                            file.writeText("", Charsets.UTF_8)
                        }
                    } catch (_: Exception) {
                    }
                }
            }
        }
    }

    fun buildReport(
        context: Context,
        extraSpecs: Map<String, String> = emptyMap()
    ): String {
        val appContext = context.applicationContext ?: context
        val res = appContext.resources
        val config = res.configuration
        val dm = res.displayMetrics

        val versionName = BuildConfig.VERSION_NAME
        val gitSha = BuildConfig.GIT_COMMIT_SHA
        val buildTime = if (BuildConfig.BUILD_TIME_MILLIS > 0L) {
            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
                .format(Date(BuildConfig.BUILD_TIME_MILLIS))
        } else {
            "unknown"
        }
        val abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown"
        val densityStr = String.format(Locale.US, "%.2f", dm.density)
        val fontScaleStr = String.format(Locale.US, "%.2f", config.fontScale)
        val snapshot = runCatching { runtimeSnapshotProvider?.invoke() }.getOrNull()
        val recentCrumbs = getRecentBreadcrumbs(30)
        val recentLogs = getRecentLogsNewestFirst(80)

        return buildString {
            appendLine("Mueso Diagnostic Report")
            appendLine("=======================")
            appendLine("Version: $versionName ($gitSha)")
            appendLine("Build Time: $buildTime")
            appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Architecture: $abi")
            appendLine()
            appendLine("Display & Scaling:")
            appendLine("Screen: ${config.screenWidthDp}dp x ${config.screenHeightDp}dp (sw${config.smallestScreenWidthDp}dp)")
            appendLine("Density: ${densityStr}x (${dm.densityDpi} dpi)")
            appendLine("System Font Scale: ${fontScaleStr}x")
            if (extraSpecs.isNotEmpty()) {
                appendLine()
                appendLine("App Configuration:")
                extraSpecs.forEach { (key, value) ->
                    appendLine("$key: $value")
                }
            }
            appendLine()
            appendLine("Runtime & Playback Snapshot:")
            if (snapshot == null) {
                appendLine("Unavailable (runtime provider not registered)")
            } else {
                val authStr = when (snapshot.isYouTubeLoggedIn) {
                    true -> "loggedIn=true"
                    false -> "loggedIn=false"
                    null -> "loggedIn=unknown"
                }
                val visitorStr = when (snapshot.hasGuestVisitorData) {
                    true -> "guestVisitorData=set"
                    false -> "guestVisitorData=none"
                    null -> "guestVisitorData=unknown"
                }
                val netStr = when (snapshot.isNetworkOnline) {
                    true -> "online"
                    false -> "offline"
                    null -> "unknown"
                }
                val playingStr = snapshot.isPlaying?.toString() ?: "unknown"
                appendLine("Layout Mode: ${snapshot.layoutMode}")
                appendLine("YouTube Auth: $authStr, $visitorStr")
                appendLine("Network: $netStr")
                appendLine("Queue Size: ${snapshot.queueSize ?: "unknown"}")
                appendLine("Current Track: ${snapshot.currentTrackType}")
                appendLine("Playback State: ${snapshot.playbackState} (isPlaying=$playingStr)")
            }
            appendLine()
            appendLine("Lifecycle & Playback Breadcrumbs (${recentCrumbs.size}):")
            if (recentCrumbs.isEmpty()) {
                appendLine("No lifecycle breadcrumbs recorded.")
            } else {
                recentCrumbs.forEach { line ->
                    appendLine(line)
                }
            }
            appendLine()
            appendLine("Recent Errors & Warnings (${recentLogs.size}, newest first):")
            if (recentLogs.isEmpty()) {
                appendLine("No warnings or errors recorded.")
            } else {
                recentLogs.forEach { line ->
                    appendLine(line)
                }
            }
        }.trimEnd()
    }

    private fun appendBreadcrumb(tag: String, message: String) {
        val snapshot: List<String>
        val file: File?
        synchronized(lock) {
            val ts = timestampFormat.format(Date())
            val cleanTag = sanitizeTag(tag)
            val cleanMsg = sanitizeMessage(message)
            val last = breadcrumbs.lastOrNull()
            if (last != null && last.matches("I", cleanTag, cleanMsg, "")) {
                breadcrumbs.removeLast()
                breadcrumbs.addLast(last.copy(lastTimestamp = ts, count = last.count + 1))
            } else {
                if (breadcrumbs.size >= MAX_BREADCRUMBS) {
                    breadcrumbs.removeFirst()
                }
                breadcrumbs.addLast(DiagEntry("I", cleanTag, cleanMsg, "", ts, 1))
            }
            snapshot = buildPersistedSnapshotLocked()
            file = logFile
        }
        if (file != null) {
            ioExecutor.execute {
                writeSnapshotToFile(file, snapshot)
            }
        }
    }

    private fun appendEntry(level: String, tag: String, message: String, throwable: Throwable?) {
        val snapshot: List<String>
        val file: File?
        synchronized(lock) {
            val ts = timestampFormat.format(Date())
            val cleanTag = sanitizeTag(tag)
            val cleanMsg = sanitizeMessage(message)
            val throwablePart = formatThrowablePart(throwable)

            val existingIdx = findMatchingEntryIndexLocked(level, cleanTag, cleanMsg, throwablePart)
            if (existingIdx >= 0) {
                val existing = entries.removeAt(existingIdx)
                entries.addLast(
                    existing.copy(
                        throwablePart = throwablePart.ifBlank { existing.throwablePart },
                        lastTimestamp = ts,
                        count = existing.count + 1
                    )
                )
            } else {
                if (entries.size >= MAX_ENTRIES) {
                    entries.removeFirst()
                }
                entries.addLast(DiagEntry(level, cleanTag, cleanMsg, throwablePart, ts, 1))
            }
            snapshot = buildPersistedSnapshotLocked()
            file = logFile
        }
        if (file != null) {
            ioExecutor.execute {
                writeSnapshotToFile(file, snapshot)
            }
        }
    }

    private fun recordFatalSync(thread: Thread, throwable: Throwable) {
        val snapshot: List<String>
        val file: File?
        synchronized(lock) {
            val ts = timestampFormat.format(Date())
            val entry = DiagEntry(
                level = "FATAL",
                tag = sanitizeTag("Crash(${thread.name})"),
                message = "Uncaught exception",
                throwablePart = formatThrowablePart(throwable),
                lastTimestamp = ts,
                count = 1
            )
            if (entries.size >= MAX_ENTRIES) {
                entries.removeFirst()
            }
            entries.addLast(entry)
            snapshot = buildPersistedSnapshotLocked()
            file = logFile
        }
        if (file != null) {
            writeSnapshotToFile(file, snapshot)
        }
    }

    private fun findMatchingEntryIndexLocked(
        level: String,
        tag: String,
        message: String,
        throwablePart: String
    ): Int {
        for (i in entries.size - 1 downTo 0) {
            if (entries[i].matches(level, tag, message, throwablePart)) {
                return i
            }
        }
        return -1
    }

    private fun buildPersistedSnapshotLocked(): List<String> {
        val combined = ArrayList<String>(breadcrumbs.size + entries.size)
        breadcrumbs.forEach { combined.add(it.format()) }
        entries.forEach { combined.add(it.format()) }
        return combined
    }

    private fun parsePersistedLine(line: String): DiagEntry {
        val match = PERSISTED_LINE_REGEX.matchEntire(line) ?: return DiagEntry(
            level = "W",
            tag = "Persisted",
            message = sanitizeSecrets(line),
            throwablePart = "",
            lastTimestamp = "",
            count = 1
        )
        val ts = match.groupValues[1]
        val level = match.groupValues[2]
        val tag = match.groupValues[3].trim()
        val rawBody = sanitizeSecrets(match.groupValues[4].trim())
        val sepIdx = rawBody.indexOf(" | ")
        val msg = if (sepIdx >= 0) rawBody.substring(0, sepIdx) else rawBody
        val throwablePart = if (sepIdx >= 0) rawBody.substring(sepIdx) else ""
        val count = match.groupValues[5].toIntOrNull()?.coerceAtLeast(1) ?: 1
        return DiagEntry(
            level = level,
            tag = tag,
            message = msg,
            throwablePart = throwablePart,
            lastTimestamp = ts,
            count = count
        )
    }

    private fun normalizeThrowableForDedup(throwablePart: String): String {
        if (throwablePart.isBlank()) return ""
        return STACK_LINE_NUMBER_REGEX.replace(throwablePart, "($1)")
    }

    private fun sanitizeTag(tag: String): String =
        tag.replace(Regex("[\\r\\n]+"), " ").trim()

    private fun sanitizeMessage(message: String): String =
        sanitizeSecrets(message.replace(Regex("[\\r\\n]+"), " ").trim())

    private fun formatThrowablePart(throwable: Throwable?): String {
        if (throwable == null) return ""
        val exName = throwable.javaClass.simpleName.ifBlank { "Throwable" }
        val exMsg = throwable.message
            ?.replace(Regex("[\\r\\n]+"), " ")
            ?.trim()
            ?.let { sanitizeSecrets(it) }
            ?.take(160)
        val topFrame = throwable.stackTrace.firstOrNull()?.let { frame ->
            val simpleClass = frame.className.substringAfterLast('.')
            "$simpleClass.${frame.methodName}:${frame.lineNumber}"
        }
        return buildString {
            append(" | ").append(exName)
            if (!exMsg.isNullOrBlank()) {
                append(": ").append(exMsg)
            }
            if (topFrame != null) {
                append(" (").append(topFrame).append(")")
            }
        }
    }

    private fun sanitizeSecrets(input: String): String {
        return input
            .replace(Regex("(?i)(SAPISIDHASH\\s+)[^\\s,;\"']+"), "$1[REDACTED]")
            .replace(Regex("(?i)(visitorData=)[^&\\s,;\"']+"), "$1[REDACTED]")
            .replace(Regex("(?i)(X-Goog-Visitor-Id[:=]\\s*)[^\\s,;\"']+"), "$1[REDACTED]")
            .replace(Regex("(?i)(Authorization[:=]\\s*)[^\\r\\n,;]+"), "$1[REDACTED]")
            .replace(Regex("(?i)(Cookie[:=]\\s*)[^\\r\\n]+"), "$1[REDACTED]")
            .replace(Regex("(?i)((?:__Secure-[13]P)?APISID=)[^;\\s]+"), "$1[REDACTED]")
    }

    private fun writeSnapshotToFile(file: File, snapshot: List<String>) {
        synchronized(fileWriteLock) {
            try {
                file.parentFile?.mkdirs()
                val trimmed = ArrayList(snapshot)
                var text = trimmed.joinToString(separator = "\n", postfix = if (trimmed.isEmpty()) "" else "\n")
                while (trimmed.isNotEmpty() && text.toByteArray(Charsets.UTF_8).size > MAX_FILE_BYTES) {
                    trimmed.removeAt(0)
                    text = trimmed.joinToString(separator = "\n", postfix = if (trimmed.isEmpty()) "" else "\n")
                }
                file.writeText(text, Charsets.UTF_8)
            } catch (_: Exception) {
                // Avoid throwing from diagnostic logger
            }
        }
    }
}
