package com.akshay.musicplayer

import com.akshay.musicplayer.ui.utils.AppDiagnostics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AppDiagnosticsTest {

    @Before
    fun setup() {
        AppDiagnostics.clearLogs()
    }

    @Test
    fun deduplicatesRepeatedWarningsAndPreservesEarlierEntries() {
        AppDiagnostics.logE("MUESO_EXO", "Initial playback error")
        repeat(70) {
            AppDiagnostics.logW("InnerTubeClient", "/search HTTP 403 [auth=guest(visitorData=none)]")
        }

        assertEquals(2, AppDiagnostics.getLogCount())
        val logs = AppDiagnostics.getRecentLogs(10)
        assertEquals(2, logs.size)
        assertTrue(logs[0].contains("Initial playback error"))
        assertTrue(logs[1].contains("/search HTTP 403"))
        assertTrue(logs[1].contains("(x70)"))
    }

    @Test
    fun breadcrumbsDoNotInflateErrorCountAndCollapseConsecutiveDuplicates() {
        AppDiagnostics.logI("MUESO_LIFE", "App launch")
        AppDiagnostics.logI("MUESO_RESTORE", "Queue restored")
        AppDiagnostics.logI("MUESO_RESTORE", "Queue restored")

        assertEquals(0, AppDiagnostics.getLogCount())
        val crumbs = AppDiagnostics.getRecentBreadcrumbs(10)
        assertEquals(2, crumbs.size)
        assertTrue(crumbs[0].contains("App launch"))
        assertTrue(crumbs[1].contains("Queue restored (x2)"))
    }

    @Test
    fun sanitizesSensitiveTokensAndCookies() {
        AppDiagnostics.logW(
            "InnerTubeClient",
            "Failed Cookie: SAPISID=secret123; Authorization: SAPISIDHASH 12345_abcd visitorData=Cg12345 X-Goog-Visitor-Id=Cg999"
        )

        val logs = AppDiagnostics.getRecentLogs(5)
        assertEquals(1, logs.size)
        val entry = logs[0]
        assertFalse(entry.contains("secret123"))
        assertFalse(entry.contains("12345_abcd"))
        assertFalse(entry.contains("Cg12345"))
        assertFalse(entry.contains("Cg999"))
        assertTrue(entry.contains("[REDACTED]"))
    }
}
