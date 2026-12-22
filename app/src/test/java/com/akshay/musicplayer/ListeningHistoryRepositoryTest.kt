package com.akshay.musicplayer

import com.akshay.musicplayer.data.db.ListeningHistoryDao
import com.akshay.musicplayer.data.db.ListeningHistoryEntity
import com.akshay.musicplayer.data.repository.ListeningHistoryRepository
import com.akshay.musicplayer.domain.models.TrackEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ListeningHistoryRepositoryTest {

    private class FakeListeningHistoryDao : ListeningHistoryDao {
        private val rows = MutableStateFlow<List<ListeningHistoryEntity>>(emptyList())
        private var nextId = 1L

        val allRows: List<ListeningHistoryEntity>
            get() = rows.value

        override fun insert(entry: ListeningHistoryEntity): Long {
            val id = if (entry.id == 0L) nextId++ else entry.id
            val stored = entry.copy(id = id)
            rows.value = rows.value.filterNot { it.id == id } + stored
            return id
        }

        override fun observeRecent(limit: Int): Flow<List<ListeningHistoryEntity>> =
            rows.map { list -> sorted(list).take(limit) }

        override fun getRecent(limit: Int): List<ListeningHistoryEntity> =
            sorted(rows.value).take(limit)

        override fun deleteById(id: Long): Int {
            val before = rows.value.size
            rows.value = rows.value.filterNot { it.id == id }
            return before - rows.value.size
        }

        override fun deleteOlderThan(cutoffMs: Long): Int {
            val before = rows.value.size
            rows.value = rows.value.filter { it.playedAtMs >= cutoffMs }
            return before - rows.value.size
        }

        override fun trimToLimit(maxRows: Int): Int {
            val before = rows.value.size
            val keepIds = sorted(rows.value).take(maxRows).map { it.id }.toSet()
            rows.value = rows.value.filter { it.id in keepIds }
            return before - rows.value.size
        }

        override fun clearAll(): Int {
            val before = rows.value.size
            rows.value = emptyList()
            return before
        }

        private fun sorted(list: List<ListeningHistoryEntity>): List<ListeningHistoryEntity> =
            list.sortedWith(
                compareByDescending<ListeningHistoryEntity> { it.playedAtMs }
                    .thenByDescending { it.id }
            )
    }

    private val baseNowMs = 1_760_000_000_000L
    private val dayMs = 24L * 60L * 60L * 1000L

    private fun sampleTrack(
        id: Long = 10L,
        title: String = "Blinding Lights",
        artist: String = "The Weeknd",
        album: String = "After Hours",
        durationMs: Long = 200_000L,
        filePath: String = "online:abc123"
    ) = TrackEntity(
        id = id,
        title = title,
        artist = artist,
        album = album,
        duration = durationMs,
        albumId = 0L,
        filePath = filePath,
        artworkUrl = "https://i.ytimg.com/vi/abc123/hq720.jpg"
    )

    private fun historyEntry(
        id: Long = 0L,
        trackId: String = "yt:v1",
        videoId: String? = "v1",
        title: String = "Song",
        artist: String = "Artist",
        durationMs: Long = 200_000L,
        playedMs: Long = 180_000L,
        isOnline: Boolean = true,
        completed: Boolean = false,
        skippedEarly: Boolean = false,
        playedAtMs: Long = baseNowMs
    ) = ListeningHistoryEntity(
        id = id,
        trackId = trackId,
        videoId = videoId,
        title = title,
        artist = artist,
        album = "Album",
        artworkUrl = videoId?.let { "https://i.ytimg.com/vi/$it/hq720.jpg" },
        durationMs = durationMs,
        playedMs = playedMs,
        isOnline = isOnline,
        completed = completed,
        skippedEarly = skippedEarly,
        playedAtMs = playedAtMs,
        filePath = videoId?.let { "online:$it" } ?: "/storage/emulated/0/Music/song.mp3"
    )

    @Test
    fun recordPlay_filtersMicroPlaysAndBlankTitles() = runBlocking {
        val dao = FakeListeningHistoryDao()
        val repo = ListeningHistoryRepository(dao) { baseNowMs }

        assertNull(
            repo.recordPlay(
                track = sampleTrack(title = "   "),
                videoId = "abc123",
                playedMs = 60_000L,
                durationMs = 200_000L,
                completed = true,
                skippedEarly = false
            )
        )
        assertNull(
            repo.recordPlay(
                track = sampleTrack(),
                videoId = "abc123",
                playedMs = 4_999L,
                durationMs = 200_000L,
                completed = false,
                skippedEarly = true
            )
        )
        assertTrue(dao.allRows.isEmpty())

        // Completed play is accepted even if playedMs is short
        val completedId = repo.recordPlay(
            track = sampleTrack(),
            videoId = "abc123",
            playedMs = 2_000L,
            durationMs = 200_000L,
            completed = true,
            skippedEarly = false
        )
        assertNotNull(completedId)

        // Exactly 5_000ms non-completed play is accepted
        val fiveSecId = repo.recordPlay(
            track = sampleTrack(title = "Starboy", filePath = "online:xyz789"),
            videoId = "xyz789",
            playedMs = ListeningHistoryRepository.MIN_PLAY_MS,
            durationMs = 200_000L,
            completed = false,
            skippedEarly = true
        )
        assertNotNull(fiveSecId)
        assertEquals(2, dao.allRows.size)
        assertEquals("yt:abc123", dao.allRows.first { it.id == completedId }.trackId)
        assertTrue(dao.allRows.first { it.id == completedId }.isOnline)
    }

    @Test
    fun recordPlay_prunesOldRowsAndCapsLimit() = runBlocking {
        val dao = FakeListeningHistoryDao()
        val repo = ListeningHistoryRepository(dao) { baseNowMs }

        // Seed 1 row older than 90 days
        dao.insert(historyEntry(trackId = "yt:old", videoId = "old", playedAtMs = baseNowMs - (91L * dayMs)))

        // Seed 1005 recent rows
        for (i in 1..1005) {
            dao.insert(
                historyEntry(
                    trackId = "yt:t$i",
                    videoId = "t$i",
                    title = "Track $i",
                    playedAtMs = baseNowMs - (i * 1000L)
                )
            )
        }

        repo.recordPlay(
            track = sampleTrack(title = "Newest"),
            videoId = "newest",
            playedMs = 60_000L,
            durationMs = 200_000L,
            completed = false,
            skippedEarly = false,
            playedAtMs = baseNowMs
        )

        val stored = dao.getRecent(limit = 2000)
        assertEquals(ListeningHistoryRepository.MAX_HISTORY_ROWS, stored.size)
        assertEquals("newest", stored.first().videoId)
        assertTrue(stored.none { it.videoId == "old" })
    }

    @Test
    fun computeTopArtists_appliesRecencyDecayCompletionBoostSkipPenaltyAndExcludesUnknown() {
        val dao = FakeListeningHistoryDao()
        val repo = ListeningHistoryRepository(dao) { baseNowMs }

        val history = listOf(
            // Artist A: 1 completed play today -> strong score (2.0)
            historyEntry(
                id = 1,
                trackId = "yt:a1",
                videoId = "a1",
                artist = "Artist A",
                playedMs = 200_000L,
                completed = true,
                playedAtMs = baseNowMs
            ),
            // Artist B: 1 completed play 28 days ago (2 half-lives -> 2.0 * 0.25 = 0.5)
            historyEntry(
                id = 2,
                trackId = "yt:b1",
                videoId = "b1",
                artist = "Artist B",
                playedMs = 200_000L,
                completed = true,
                playedAtMs = baseNowMs - (28L * dayMs)
            ),
            // Artist C: only early skips -> net negative, excluded
            historyEntry(
                id = 3,
                trackId = "yt:c1",
                videoId = "c1",
                artist = "Artist C",
                playedMs = 10_000L,
                completed = false,
                skippedEarly = true,
                playedAtMs = baseNowMs
            ),
            // Artist D: partial listen today (0.25 + 1.25 * 0.5 = 0.875)
            historyEntry(
                id = 4,
                trackId = "yt:d1",
                videoId = "d1",
                artist = "Artist D",
                playedMs = 100_000L,
                durationMs = 200_000L,
                completed = false,
                skippedEarly = false,
                playedAtMs = baseNowMs
            ),
            // Unknown / blank artists -> excluded
            historyEntry(
                id = 5,
                trackId = "yt:u1",
                videoId = "u1",
                artist = "Unknown Artist",
                completed = true,
                playedAtMs = baseNowMs
            ),
            historyEntry(
                id = 6,
                trackId = "yt:u2",
                videoId = "u2",
                artist = "   ",
                completed = true,
                playedAtMs = baseNowMs
            )
        )

        val topArtists = repo.computeTopArtists(history, limit = 5, nowMs = baseNowMs)
        assertEquals(listOf("Artist A", "Artist D", "Artist B"), topArtists.map { it.first })
        assertTrue(topArtists[0].second > topArtists[1].second)
        assertTrue(topArtists[1].second > topArtists[2].second)
        assertEquals(2.0, topArtists[0].second, 0.001)
        assertEquals(0.875, topArtists[1].second, 0.001)
        assertEquals(0.5, topArtists[2].second, 0.001)
    }

    @Test
    fun computeTopArtists_mergesCaseInsensitiveArtistNamesAndKeepsLatestCasing() {
        val dao = FakeListeningHistoryDao()
        val repo = ListeningHistoryRepository(dao) { baseNowMs }

        val history = listOf(
            historyEntry(
                id = 1,
                artist = "the weeknd",
                completed = true,
                playedAtMs = baseNowMs - (1L * dayMs)
            ),
            historyEntry(
                id = 2,
                artist = "The Weeknd",
                completed = true,
                playedAtMs = baseNowMs
            )
        )

        val top = repo.computeTopArtists(history, limit = 5, nowMs = baseNowMs)
        assertEquals(1, top.size)
        assertEquals("The Weeknd", top[0].first)
        assertTrue(top[0].second > 3.8)
    }

    @Test
    fun computeTopTracks_deduplicatesAndFiltersNetNegativeTracks() {
        val dao = FakeListeningHistoryDao()
        val repo = ListeningHistoryRepository(dao) { baseNowMs }

        val history = listOf(
            historyEntry(
                id = 1,
                trackId = "yt:fav",
                videoId = "fav",
                title = "Favorite",
                playedMs = 150_000L,
                completed = false,
                playedAtMs = baseNowMs - (2L * dayMs)
            ),
            historyEntry(
                id = 2,
                trackId = "yt:fav",
                videoId = "fav",
                title = "Favorite",
                playedMs = 200_000L,
                completed = true,
                playedAtMs = baseNowMs
            ),
            historyEntry(
                id = 3,
                trackId = "yt:good",
                videoId = "good",
                title = "Good Once",
                playedMs = 120_000L,
                completed = false,
                playedAtMs = baseNowMs
            ),
            historyEntry(
                id = 4,
                trackId = "yt:skip",
                videoId = "skip",
                title = "Skipped Song",
                playedMs = 8_000L,
                completed = false,
                skippedEarly = true,
                playedAtMs = baseNowMs
            )
        )

        val topTracks = repo.computeTopTracks(history, limit = 20, nowMs = baseNowMs)
        assertEquals(listOf("fav", "good"), topTracks.map { it.videoId })
        assertEquals(2L, topTracks.first().id)
    }

    @Test
    fun buildRecentlyPlayedShelf_deduplicatesOnlineTracksAndCapsAt12() {
        val dao = FakeListeningHistoryDao()
        val repo = ListeningHistoryRepository(dao) { baseNowMs }

        val entries = mutableListOf<ListeningHistoryEntity>()
        // Local track without videoId should be excluded
        entries.add(historyEntry(id = 100, trackId = "local:1", videoId = null, isOnline = false, playedAtMs = baseNowMs + 5000L))
        // Duplicate of v1 (newer + older)
        entries.add(historyEntry(id = 101, trackId = "yt:v1", videoId = "v1", title = "V1 New", playedAtMs = baseNowMs + 4000L))
        entries.add(historyEntry(id = 102, trackId = "yt:v1", videoId = "v1", title = "V1 Old", playedAtMs = baseNowMs - 4000L))
        for (i in 2..15) {
            entries.add(
                historyEntry(
                    id = i.toLong(),
                    trackId = "yt:v$i",
                    videoId = "v$i",
                    title = "Track $i",
                    playedAtMs = baseNowMs - (i * 1000L)
                )
            )
        }

        val shelf = repo.buildRecentlyPlayedShelf(entries)
        assertNotNull(shelf)
        assertEquals("Recently Played", shelf!!.title)
        assertEquals(12, shelf.tracks.size)
        assertEquals("v1", shelf.tracks.first().videoId)
        assertEquals("V1 New", shelf.tracks.first().title)
        assertEquals(12, shelf.tracks.map { it.videoId }.toSet().size)
    }

    @Test
    fun observeRemoveAndClear_workWithFakeDao() = runBlocking {
        val dao = FakeListeningHistoryDao()
        val repo = ListeningHistoryRepository(dao) { baseNowMs }

        val id1 = repo.recordPlay(sampleTrack(title = "One"), "vid1", 30_000L, 200_000L, false, false, baseNowMs)!!
        repo.recordPlay(sampleTrack(title = "Two"), "vid2", 30_000L, 200_000L, false, false, baseNowMs + 1000L)!!

        val initial = repo.observeHistory().first()
        assertEquals(listOf("vid2", "vid1"), initial.map { it.videoId })

        repo.removeEntry(id1)
        assertEquals(listOf("vid2"), repo.observeHistory().first().map { it.videoId })

        repo.clearAll()
        assertTrue(repo.observeHistory().first().isEmpty())
    }

    @Test
    fun recentlySkippedTracking_suppressesRecentEarlySkipsUnlessReplayed() {
        val dao = FakeListeningHistoryDao()
        val repo = ListeningHistoryRepository(dao) { baseNowMs }

        val history = listOf(
            // Recently skipped early -> suppressed
            historyEntry(
                id = 1,
                trackId = "yt:skipNow",
                videoId = "skipNow",
                title = "Skip Now",
                artist = "A",
                playedMs = 8_000L,
                completed = false,
                skippedEarly = true,
                playedAtMs = baseNowMs - (1L * dayMs)
            ),
            // Previously skipped early, later completed -> NOT suppressed
            historyEntry(
                id = 2,
                trackId = "yt:redeemed",
                videoId = "redeemed",
                title = "Redeemed",
                artist = "B",
                playedMs = 8_000L,
                completed = false,
                skippedEarly = true,
                playedAtMs = baseNowMs - (2L * dayMs)
            ),
            historyEntry(
                id = 3,
                trackId = "yt:redeemed",
                videoId = "redeemed",
                title = "Redeemed",
                artist = "B",
                playedMs = 200_000L,
                completed = true,
                skippedEarly = false,
                playedAtMs = baseNowMs
            )
        )

        val skippedVids = repo.computeRecentlySkippedVideoIds(history, baseNowMs)
        assertTrue("skipNow" in skippedVids)
        assertTrue("redeemed" !in skippedVids)
    }
}
