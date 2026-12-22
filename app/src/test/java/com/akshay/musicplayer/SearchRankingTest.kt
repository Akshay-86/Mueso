package com.akshay.musicplayer

import com.akshay.musicplayer.data.remote.OnlineMusicRepository
import com.akshay.musicplayer.domain.models.TrackEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchRankingTest {

    private fun track(
        id: Long,
        title: String,
        artist: String = "ARJN, KDS, FIFTY4",
        isVideo: Boolean = false
    ) = TrackEntity(
        id = id,
        title = title,
        artist = artist,
        album = if (isVideo) "Music Video" else "YouTube Music",
        duration = 240_000L,
        albumId = 0L,
        filePath = "online:vid_$id",
        isVideo = isVideo
    )

    @Test
    fun kalyani_pinsExactAndOfficialRemixAheadOfDerivativeUploadsAndUnrelated() {
        val mixed = listOf(
            track(1, "KALYANI (with Shreya Ghoshal) - Sped Up || qiptt", "qiptt"),
            track(2, "KALYANI — Slowed + Reverb", "J.D Midnight Beats"),
            track(3, "Kalyani Remix (Lyrics)", "D-Muze India"),
            track(4, "Unakkul Naane", "Pritt & Dilushselva"),
            track(5, "Kalyani Piano Cover", "Keys Studio"),
            track(6, "KALYANI (Remix)", "ARJN, KDS, FIFTY4 & Shreya Ghoshal"),
            track(7, "KALYANI", "ARJN, KDS, FIFTY4 & RONN")
        )

        val ranked = OnlineMusicRepository.rankTracks(mixed, "kalyani")
        val titles = ranked.map { it.title }

        assertEquals("KALYANI", titles[0])
        assertEquals("KALYANI (Remix)", titles[1])
        assertEquals("Unakkul Naane", titles.last())

        val remixIdx = titles.indexOf("KALYANI (Remix)")
        assertTrue(remixIdx < titles.indexOf("Kalyani Remix (Lyrics)"))
        assertTrue(remixIdx < titles.indexOf("KALYANI (with Shreya Ghoshal) - Sped Up || qiptt"))
        assertTrue(remixIdx < titles.indexOf("KALYANI — Slowed + Reverb"))
        assertTrue(remixIdx < titles.indexOf("Kalyani Piano Cover"))
    }

    @Test
    fun kalyani_ranksExactAboveOfficialRemixAboveFeat() {
        val tracks = listOf(
            track(1, "KALYANI (feat. Shreya Ghoshal)", "ARJN"),
            track(2, "KALYANI (Remix)", "ARJN, KDS, FIFTY4 & Shreya Ghoshal"),
            track(3, "KALYANI", "ARJN, KDS, FIFTY4 & RONN")
        )

        val ranked = OnlineMusicRepository.rankTracks(tracks, "kalyani")
        assertEquals(
            listOf("KALYANI", "KALYANI (Remix)", "KALYANI (feat. Shreya Ghoshal)"),
            ranked.map { it.title }
        )
    }

    @Test
    fun kalyani_keepsMatchingSongsBeforeMatchingVideos() {
        val tracks = listOf(
            track(1, "KALYANI", "ARJN", isVideo = true),
            track(2, "KALYANI (Remix)", "ARJN", isVideo = false),
            track(3, "KALYANI", "ARJN", isVideo = false)
        )

        val ranked = OnlineMusicRepository.rankTracks(tracks, "kalyani")
        assertEquals(listOf(3L, 2L, 1L), ranked.map { it.id })
    }

    @Test
    fun kalyaniSlowed_respectsExplicitDerivativeKeyword() {
        val tracks = listOf(
            track(1, "KALYANI", "ARJN"),
            track(2, "KALYANI — Slowed + Reverb", "J.D Midnight Beats"),
            track(3, "Kalyani (Slowed)", "Lofi Cuts"),
            track(4, "KALYANI (Sped Up)", "qiptt")
        )

        val ranked = OnlineMusicRepository.rankTracks(tracks, "kalyani slowed")
        val titles = ranked.map { it.title }

        assertEquals("Kalyani (Slowed)", titles[0])
        assertEquals("KALYANI — Slowed + Reverb", titles[1])
        assertTrue(titles.indexOf("KALYANI — Slowed + Reverb") < titles.indexOf("KALYANI"))
        assertTrue(titles.indexOf("KALYANI — Slowed + Reverb") < titles.indexOf("KALYANI (Sped Up)"))
    }

    @Test
    fun weakLocalPartialMatchDoesNotBeatExactOfficialHit() {
        val merged = listOf(
            track(1, "My Kalyani Mashup Status", "Local Artist"),
            track(2, "KALYANI", "ARJN, KDS, FIFTY4 & RONN"),
            track(3, "KALYANI (Remix)", "ARJN, KDS, FIFTY4 & Shreya Ghoshal")
        )

        val ranked = OnlineMusicRepository.rankTracks(merged, "kalyani")
        assertEquals(
            listOf("KALYANI", "KALYANI (Remix)", "My Kalyani Mashup Status"),
            ranked.map { it.title }
        )
    }

    @Test
    fun blankQueryAndEmptyListAreReturnedUnchanged() {
        val tracks = listOf(track(1, "KALYANI"))
        assertEquals(tracks, OnlineMusicRepository.rankTracks(tracks, ""))
        assertTrue(OnlineMusicRepository.rankTracks(emptyList(), "kalyani").isEmpty())
    }
}
