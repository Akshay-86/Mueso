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
 * Maintains an in-memory ring buffer backed by a 64 KB file in app internal storage.
 */
object AppDiagnostics {
    private const val MAX_ENTRIES = 150
    private const val MAX_FILE_BYTES = 64 * 1024
    private const val LOG_FILE_NAME = "mueso_diag_logs.txt"

    private val lock = Any()
    private val fileWriteLock = Any()
    private val entries = ArrayDeque<String>(MAX_ENTRIES)
    private val timestampFormat = SimpleDateFormat("MM-dd HH:mm:ss", Locale.US)
    private val ioExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "MuesoDiagLogger").apply { isDaemon = true }
    }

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
                    val lines = file.readLines(Charsets.UTF_8)
                        .asSequence()
                        .map { it.trimEnd() }
                        .filter { it.isNotBlank() }
                        .toList()
                    val tail = if (lines.size > MAX_ENTRIES) {
                        lines.subList(lines.size - MAX_ENTRIES, lines.size)
                    } else {
                        lines
                    }
                    entries.clear()
                    entries.addAll(tail)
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

    fun logI(tag: String, message: String) {
        appendEntry("I", tag, message, null)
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
            return entries.drop(start)
        }
    }

    fun clearLogs() {
        val file: File?
        synchronized(lock) {
            entries.clear()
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
        val recentLogs = getRecentLogs(80)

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
            appendLine("Recent Errors & Warnings (${recentLogs.size}):")
            if (recentLogs.isEmpty()) {
                appendLine("No warnings or errors recorded.")
            } else {
                recentLogs.forEach { line ->
                    appendLine(line)
                }
            }
        }.trimEnd()
    }

    private fun appendEntry(level: String, tag: String, message: String, throwable: Throwable?) {
        val snapshot: List<String>
        val file: File?
        synchronized(lock) {
            val formatted = formatEntryLocked(level, tag, message, throwable)
            if (entries.size >= MAX_ENTRIES) {
                entries.removeFirst()
            }
            entries.addLast(formatted)
            snapshot = entries.toList()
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
            val formatted = formatEntryLocked(
                level = "FATAL",
                tag = "Crash(${thread.name})",
                message = "Uncaught exception",
                throwable = throwable
            )
            if (entries.size >= MAX_ENTRIES) {
                entries.removeFirst()
            }
            entries.addLast(formatted)
            snapshot = entries.toList()
            file = logFile
        }
        if (file != null) {
            writeSnapshotToFile(file, snapshot)
        }
    }

    private fun formatEntryLocked(
        level: String,
        tag: String,
        message: String,
        throwable: Throwable?
    ): String {
        val ts = timestampFormat.format(Date())
        val cleanTag = tag.replace(Regex("[\\r\\n]+"), " ").trim()
        val cleanMsg = sanitizeSecrets(message.replace(Regex("[\\r\\n]+"), " ").trim())
        val throwablePart = if (throwable != null) {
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
            buildString {
                append(" | ").append(exName)
                if (!exMsg.isNullOrBlank()) {
                    append(": ").append(exMsg)
                }
                if (topFrame != null) {
                    append(" (").append(topFrame).append(")")
                }
            }
        } else {
            ""
        }
        return "[$ts] $level/$cleanTag: $cleanMsg$throwablePart"
    }

    private fun sanitizeSecrets(input: String): String {
        return input
            .replace(Regex("(?i)(SAPISIDHASH\\s+)[^\\s,;\"']+"), "$1[REDACTED]")
            .replace(Regex("(?i)(visitorData=)[^&\\s,;\"']+"), "$1[REDACTED]")
            .replace(Regex("(?i)(Authorization[:=]\\s*)[^\\r\\n,;]+"), "$1[REDACTED]")
            .replace(Regex("(?i)(Cookie[:=]\\s*)[^\\r\\n]+"), "$1[REDACTED]")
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
