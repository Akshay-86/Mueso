package com.akshay.musicplayer.data.repository

import com.akshay.musicplayer.data.db.ListeningHistoryDao
import com.akshay.musicplayer.data.db.ListeningHistoryEntity
import com.akshay.musicplayer.data.remote.OnlineMusicRepository
import com.akshay.musicplayer.data.remote.innertube.InnerTubeShelf
import com.akshay.musicplayer.data.remote.innertube.InnerTubeTrack
import com.akshay.musicplayer.domain.models.TrackEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlin.math.pow

class ListeningHistoryRepository(
    private val dao: ListeningHistoryDao,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    companion object {
        const val MIN_PLAY_MS = 5_000L
        const val MAX_HISTORY_ROWS = 1_000
        const val RETENTION_DAYS = 90L
        const val RETENTION_MS = RETENTION_DAYS * 24L * 60L * 60L * 1000L
        const val HALF_LIFE_DAYS = 14.0
        const val HALF_LIFE_MS = HALF_LIFE_DAYS * 24.0 * 60.0 * 60.0 * 1000.0
        const val SKIP_SUPPRESSION_WINDOW_MS = 14L * 24L * 60L * 60L * 1000L
        const val MAX_RECENTLY_PLAYED_SHELF_ITEMS = 12
        const val MAX_RECOMMENDATION_SHELF_ITEMS = 15
        const val RECENTLY_PLAYED_SHELF_TITLE = "Recently Played"

        private val EXCLUDED_ARTIST_KEYS = setOf(
            "",
            "unknown artist",
            "unknown",
            "<unknown>",
            "various artists",
            "n/a"
        )
    }

    suspend fun recordPlay(
        track: TrackEntity,
        videoId: String?,
        playedMs: Long,
        durationMs: Long,
        completed: Boolean,
        skippedEarly: Boolean,
        playedAtMs: Long = clockMs()
    ): Long? = withContext(Dispatchers.IO) {
        val cleanTitle = track.title.trim()
        if (cleanTitle.isEmpty()) return@withContext null

        val safePlayedMs = playedMs.coerceAtLeast(0L)
        if (!completed && safePlayedMs < MIN_PLAY_MS) return@withContext null

        val cleanVideoId = videoId?.trim()?.takeIf { it.isNotEmpty() }
            ?: extractOnlineVideoIdFromPath(track.filePath)
        val isOnline = cleanVideoId != null ||
            track.filePath.startsWith("online:") ||
            track.filePath.startsWith("http://") ||
            track.filePath.startsWith("https://")

        val canonicalTrackId = when {
            cleanVideoId != null -> "yt:$cleanVideoId"
            track.id != 0L -> "local:${track.id}"
            track.filePath.isNotBlank() -> "path:${track.filePath.trim()}"
            else -> "title:${cleanTitle.lowercase()}|${track.artist.trim().lowercase()}"
        }

        val resolvedDurationMs = when {
            durationMs > 0L -> durationMs
            track.duration > 0L -> track.duration
            else -> 0L
        }

        val entry = ListeningHistoryEntity(
            trackId = canonicalTrackId,
            videoId = cleanVideoId,
            title = cleanTitle,
            artist = track.artist.trim().ifBlank { "Unknown Artist" },
            album = track.album.trim(),
            artworkUrl = track.artworkUrl?.trim()?.takeIf { it.isNotEmpty() },
            durationMs = resolvedDurationMs,
            playedMs = safePlayedMs,
            isOnline = isOnline,
            completed = completed,
            skippedEarly = skippedEarly,
            playedAtMs = playedAtMs,
            filePath = track.filePath.trim().takeIf { it.isNotEmpty() }
        )

        val insertedId = dao.insert(entry)
        dao.deleteOlderThan(playedAtMs - RETENTION_MS)
        dao.trimToLimit(MAX_HISTORY_ROWS)
        insertedId
    }

    fun observeHistory(limit: Int = 200): Flow<List<ListeningHistoryEntity>> =
        dao.observeRecent(limit)

    suspend fun getRecent(limit: Int = 500): List<ListeningHistoryEntity> =
        withContext(Dispatchers.IO) { dao.getRecent(limit) }

    suspend fun removeEntry(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteById(id)
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        dao.clearAll()
    }

    fun computeTopArtists(
        history: List<ListeningHistoryEntity>,
        limit: Int = 5,
        nowMs: Long = clockMs()
    ): List<Pair<String, Double>> {
        if (history.isEmpty() || limit <= 0) return emptyList()

        data class ArtistAcc(
            var displayName: String,
            var latestPlayedAtMs: Long,
            var score: Double
        )

        val scores = LinkedHashMap<String, ArtistAcc>()
        for (entry in history) {
            val rawArtist = entry.artist.trim()
            val normalizedKey = normalizeArtistKey(rawArtist)
            if (normalizedKey in EXCLUDED_ARTIST_KEYS) continue

            val entryScore = scoreEntry(entry, nowMs)
            val existing = scores[normalizedKey]
            if (existing == null) {
                scores[normalizedKey] = ArtistAcc(
                    displayName = rawArtist,
                    latestPlayedAtMs = entry.playedAtMs,
                    score = entryScore
                )
            } else {
                existing.score += entryScore
                if (entry.playedAtMs >= existing.latestPlayedAtMs) {
                    existing.latestPlayedAtMs = entry.playedAtMs
                    existing.displayName = rawArtist
                }
            }
        }

        return scores.values
            .filter { it.score > 0.0 }
            .sortedWith(
                compareByDescending<ArtistAcc> { it.score }
                    .thenByDescending { it.latestPlayedAtMs }
                    .thenBy { it.displayName.lowercase() }
            )
            .take(limit)
            .map { it.displayName to it.score }
    }

    fun computeTopTracks(
        history: List<ListeningHistoryEntity>,
        limit: Int = 20,
        nowMs: Long = clockMs()
    ): List<ListeningHistoryEntity> {
        if (history.isEmpty() || limit <= 0) return emptyList()

        data class TrackAcc(
            var representative: ListeningHistoryEntity,
            var score: Double
        )

        val scores = LinkedHashMap<String, TrackAcc>()
        for (entry in history) {
            if (entry.title.isBlank()) continue
            val key = canonicalTrackKey(entry)
            val entryScore = scoreEntry(entry, nowMs)
            val existing = scores[key]
            if (existing == null) {
                scores[key] = TrackAcc(representative = entry, score = entryScore)
            } else {
                existing.score += entryScore
                if (entry.playedAtMs >= existing.representative.playedAtMs) {
                    existing.representative = entry
                }
            }
        }

        return scores.values
            .filter { it.score > 0.0 }
            .sortedWith(
                compareByDescending<TrackAcc> { it.score }
                    .thenByDescending { it.representative.playedAtMs }
            )
            .take(limit)
            .map { it.representative }
    }

    fun buildRecentlyPlayedShelf(
        history: List<ListeningHistoryEntity>,
        limit: Int = MAX_RECENTLY_PLAYED_SHELF_ITEMS
    ): InnerTubeShelf? {
        if (history.isEmpty() || limit <= 0) return null

        val seenVideoIds = HashSet<String>()
        val recentTracks = ArrayList<InnerTubeTrack>(limit)

        val sorted = history.sortedWith(
            compareByDescending<ListeningHistoryEntity> { it.playedAtMs }
                .thenByDescending { it.id }
        )

        for (entry in sorted) {
            val videoId = entry.videoId?.trim()?.takeIf { it.isNotEmpty() } ?: continue
            if (!seenVideoIds.add(videoId)) continue
            recentTracks.add(toInnerTubeTrack(entry, videoId))
            if (recentTracks.size >= limit) break
        }

        if (recentTracks.isEmpty()) return null
        return InnerTubeShelf(
            title = RECENTLY_PLAYED_SHELF_TITLE,
            subtitle = "Jump back into songs you played recently",
            tracks = recentTracks
        )
    }

    suspend fun buildPersonalizedShelves(
        history: List<ListeningHistoryEntity>,
        onlineRepo: OnlineMusicRepository,
        preferredLanguage: String,
        seedArtists: Set<String> = emptySet()
    ): List<InnerTubeShelf> {
        val cleanSeedArtists = seedArtists
            .map { it.trim() }
            .filter { it.isNotBlank() && normalizeArtistKey(it) !in EXCLUDED_ARTIST_KEYS }
            .distinctBy { normalizeArtistKey(it) }

        if (history.isEmpty() && cleanSeedArtists.isEmpty()) return emptyList()

        val nowMs = clockMs()
        val shelves = ArrayList<InnerTubeShelf>(3)

        // 1. Local "Recently Played" shelf (up to 12 deduplicated online tracks with valid videoId)
        buildRecentlyPlayedShelf(history)?.let { shelves.add(it) }

        val topArtists = computeTopArtists(history, limit = 5, nowMs = nowMs)
        val topTracks = computeTopTracks(history, limit = 20, nowMs = nowMs)
        if (topArtists.isEmpty() && topTracks.isEmpty() && cleanSeedArtists.isEmpty()) {
            return shelves
        }

        val skippedVideoIds = computeRecentlySkippedVideoIds(history, nowMs)
        val skippedTitleArtistKeys = computeRecentlySkippedTitleArtistKeys(history, nowMs)
        val usedRecommendationVideoIds = HashSet<String>()

        fun filterRecommendationTracks(candidates: List<TrackEntity>, excludeVideoId: String? = null): List<InnerTubeTrack> {
            val out = ArrayList<InnerTubeTrack>(MAX_RECOMMENDATION_SHELF_ITEMS)
            val seenInShelf = HashSet<String>()
            for (candidate in candidates) {
                if (candidate.isVideo) continue
                val vid = try {
                    onlineRepo.extractVideoId(candidate).trim()
                } catch (_: Exception) {
                    ""
                }
                if (vid.isEmpty()) continue
                if (excludeVideoId != null && vid == excludeVideoId) continue
                if (vid in skippedVideoIds) continue
                if (titleArtistKey(candidate.title, candidate.artist) in skippedTitleArtistKeys) continue
                if (vid in usedRecommendationVideoIds) continue
                if (!seenInShelf.add(vid)) continue

                out.add(trackEntityToInnerTubeTrack(candidate, vid))
                if (out.size >= MAX_RECOMMENDATION_SHELF_ITEMS) break
            }
            return out
        }

        val primaryArtist = topArtists.firstOrNull()?.first
        var firstRecSeedVideoId: String? = null
        var firstRecSeedArtistKey: String? = null

        val isSpecificLanguage = preferredLanguage.isNotBlank() &&
            !preferredLanguage.equals("Auto", ignoreCase = true) &&
            !preferredLanguage.equals("Default", ignoreCase = true)

        // 2. First recommendation shelf: "Because you listened to <topArtist>" (or seed artist for new users)
        if (primaryArtist != null) {
            val primaryArtistKey = normalizeArtistKey(primaryArtist)
            val seedEntry = topTracks.firstOrNull {
                normalizeArtistKey(it.artist) == primaryArtistKey && !it.videoId.isNullOrBlank()
            } ?: topTracks.firstOrNull {
                normalizeArtistKey(it.artist) == primaryArtistKey
            }

            val seedVideoId = seedEntry?.videoId?.trim()?.takeIf { it.isNotEmpty() }
            val candidates = safeFetch {
                if (seedEntry != null && seedVideoId != null) {
                    onlineRepo.getRelatedRecommendations(toTrackEntity(seedEntry))
                } else {
                    onlineRepo.searchOnlineTracks("$primaryArtist songs")
                }
            }
            val tracks = filterRecommendationTracks(candidates, excludeVideoId = seedVideoId)
                .ifEmpty {
                    // Fallback to artist search if radio came back empty or all skipped
                    if (seedEntry != null && seedVideoId != null) {
                        val fallbackCandidates = safeFetch {
                            onlineRepo.searchOnlineTracks("$primaryArtist songs")
                        }
                        filterRecommendationTracks(fallbackCandidates, excludeVideoId = seedVideoId)
                    } else {
                        emptyList()
                    }
                }

            if (tracks.isNotEmpty()) {
                tracks.forEach { usedRecommendationVideoIds.add(it.videoId) }
                firstRecSeedVideoId = seedVideoId
                firstRecSeedArtistKey = primaryArtistKey
                val subtitle = if (isSpecificLanguage) {
                    "Based on your listening • $preferredLanguage"
                } else {
                    "Similar tracks based on your listening"
                }
                shelves.add(
                    InnerTubeShelf(
                        title = "Because you listened to $primaryArtist",
                        subtitle = subtitle,
                        tracks = tracks
                    )
                )
            }
        } else if (cleanSeedArtists.isNotEmpty()) {
            val seedArtist = cleanSeedArtists.first()
            val candidates = safeFetch {
                onlineRepo.searchOnlineTracks("$seedArtist songs")
            }
            val tracks = filterRecommendationTracks(candidates)
            if (tracks.isNotEmpty()) {
                tracks.forEach { usedRecommendationVideoIds.add(it.videoId) }
                firstRecSeedArtistKey = normalizeArtistKey(seedArtist)
                val subtitle = if (isSpecificLanguage) {
                    "Picked from your favorite artists • $preferredLanguage"
                } else {
                    "Picked from your favorite artists"
                }
                shelves.add(
                    InnerTubeShelf(
                        title = "Because you like $seedArtist",
                        subtitle = subtitle,
                        tracks = tracks
                    )
                )
            }
        }

        // 3. Second recommendation shelf: "Picked from your listening" (or 2nd seed artist if history < 2 artists)
        val secondarySeedEntry = topTracks.firstOrNull { entry ->
            val vid = entry.videoId?.trim()?.takeIf { it.isNotEmpty() }
            vid != null &&
                vid != firstRecSeedVideoId &&
                normalizeArtistKey(entry.artist) != firstRecSeedArtistKey
        } ?: topTracks.firstOrNull { entry ->
            val vid = entry.videoId?.trim()?.takeIf { it.isNotEmpty() }
            vid != null && vid != firstRecSeedVideoId
        }

        val secondaryArtist = topArtists.firstOrNull {
            normalizeArtistKey(it.first) != firstRecSeedArtistKey
        }?.first

        val fallbackSeedArtist = if (topArtists.size < 2) {
            cleanSeedArtists.firstOrNull {
                normalizeArtistKey(it) != firstRecSeedArtistKey
            }
        } else {
            null
        }

        if (secondarySeedEntry != null) {
            val seedVid = secondarySeedEntry.videoId?.trim()?.takeIf { it.isNotEmpty() }
            val candidates = safeFetch {
                onlineRepo.getRelatedRecommendations(toTrackEntity(secondarySeedEntry))
            }
            val tracks = filterRecommendationTracks(candidates, excludeVideoId = seedVid)
            if (tracks.isNotEmpty()) {
                tracks.forEach { usedRecommendationVideoIds.add(it.videoId) }
                shelves.add(
                    InnerTubeShelf(
                        title = "Picked from your listening",
                        subtitle = "More like ${secondarySeedEntry.title}",
                        tracks = tracks
                    )
                )
            }
        } else if (secondaryArtist != null) {
            val candidates = safeFetch {
                onlineRepo.searchOnlineTracks("$secondaryArtist songs")
            }
            val tracks = filterRecommendationTracks(candidates)
            if (tracks.isNotEmpty()) {
                tracks.forEach { usedRecommendationVideoIds.add(it.videoId) }
                shelves.add(
                    InnerTubeShelf(
                        title = "Picked from your listening",
                        subtitle = "Because you play $secondaryArtist",
                        tracks = tracks
                    )
                )
            }
        } else if (fallbackSeedArtist != null) {
            val candidates = safeFetch {
                onlineRepo.searchOnlineTracks("$fallbackSeedArtist songs")
            }
            val tracks = filterRecommendationTracks(candidates)
            if (tracks.isNotEmpty()) {
                tracks.forEach { usedRecommendationVideoIds.add(it.videoId) }
                val subtitle = if (isSpecificLanguage) {
                    "Picked from your favorite artists • $preferredLanguage"
                } else {
                    "Picked from your favorite artists"
                }
                shelves.add(
                    InnerTubeShelf(
                        title = "Because you like $fallbackSeedArtist",
                        subtitle = subtitle,
                        tracks = tracks
                    )
                )
            }
        }

        return shelves
    }

    internal fun scoreEntry(entry: ListeningHistoryEntity, nowMs: Long): Double {
        val ageMs = (nowMs - entry.playedAtMs).coerceAtLeast(0L)
        val decay = 0.5.pow(ageMs.toDouble() / HALF_LIFE_MS)
        val ratio = when {
            entry.durationMs > 0L -> (entry.playedMs.toDouble() / entry.durationMs.toDouble()).coerceIn(0.0, 1.0)
            entry.completed -> 1.0
            else -> 0.35
        }

        val baseWeight = when {
            entry.completed -> 2.0
            entry.skippedEarly -> -0.75
            ratio >= 0.85 -> 0.25 + (1.25 * ratio) + 0.35
            else -> 0.25 + (1.25 * ratio)
        }
        return baseWeight * decay
    }

    internal fun computeRecentlySkippedVideoIds(
        history: List<ListeningHistoryEntity>,
        nowMs: Long
    ): Set<String> {
        val latestByVideo = HashMap<String, ListeningHistoryEntity>()
        val scoreByVideo = HashMap<String, Double>()
        for (entry in history) {
            val vid = entry.videoId?.trim()?.takeIf { it.isNotEmpty() } ?: continue
            scoreByVideo[vid] = (scoreByVideo[vid] ?: 0.0) + scoreEntry(entry, nowMs)
            val prev = latestByVideo[vid]
            if (prev == null || entry.playedAtMs >= prev.playedAtMs) {
                latestByVideo[vid] = entry
            }
        }

        val result = HashSet<String>()
        for ((vid, latest) in latestByVideo) {
            val isRecentEarlySkip = latest.skippedEarly &&
                !latest.completed &&
                (nowMs - latest.playedAtMs) <= SKIP_SUPPRESSION_WINDOW_MS
            val isNetNegative = (scoreByVideo[vid] ?: 0.0) < 0.0
            if (isRecentEarlySkip || isNetNegative) {
                result.add(vid)
            }
        }
        return result
    }

    internal fun computeRecentlySkippedTitleArtistKeys(
        history: List<ListeningHistoryEntity>,
        nowMs: Long
    ): Set<String> {
        val latestByKey = HashMap<String, ListeningHistoryEntity>()
        for (entry in history) {
            if (entry.title.isBlank()) continue
            val key = titleArtistKey(entry.title, entry.artist)
            val prev = latestByKey[key]
            if (prev == null || entry.playedAtMs >= prev.playedAtMs) {
                latestByKey[key] = entry
            }
        }

        val result = HashSet<String>()
        for ((key, latest) in latestByKey) {
            if (latest.skippedEarly &&
                !latest.completed &&
                (nowMs - latest.playedAtMs) <= SKIP_SUPPRESSION_WINDOW_MS
            ) {
                result.add(key)
            }
        }
        return result
    }

    private fun canonicalTrackKey(entry: ListeningHistoryEntity): String {
        val vid = entry.videoId?.trim()?.takeIf { it.isNotEmpty() }
        if (vid != null) return "yt:$vid"
        if (entry.trackId.isNotBlank()) return entry.trackId.trim()
        return titleArtistKey(entry.title, entry.artist)
    }

    private fun normalizeArtistKey(artist: String): String =
        artist.trim().lowercase().replace(Regex("\\s+"), " ")

    private fun titleArtistKey(title: String, artist: String): String =
        "${title.trim().lowercase()}|${normalizeArtistKey(artist)}"

    private fun extractOnlineVideoIdFromPath(filePath: String): String? {
        if (!filePath.startsWith("online:")) return null
        return filePath.removePrefix("online:")
            .substringBefore("?")
            .substringBefore("&")
            .trim()
            .takeIf { it.isNotEmpty() && !it.contains(" ") }
    }

    private fun toInnerTubeTrack(entry: ListeningHistoryEntity, videoId: String): InnerTubeTrack {
        return InnerTubeTrack(
            videoId = videoId,
            title = entry.title,
            artist = entry.artist.ifBlank { "Unknown Artist" },
            album = entry.album.takeIf { it.isNotBlank() },
            durationSec = (entry.durationMs / 1000L).toInt().coerceAtLeast(0),
            artworkUrl = entry.artworkUrl?.takeIf { it.isNotBlank() }
                ?: "https://i.ytimg.com/vi/$videoId/hq720.jpg",
            itemType = "Song"
        )
    }

    private fun trackEntityToInnerTubeTrack(track: TrackEntity, videoId: String): InnerTubeTrack {
        return InnerTubeTrack(
            videoId = videoId,
            title = track.title,
            artist = track.artist.ifBlank { "Unknown Artist" },
            album = track.album.takeIf { it.isNotBlank() },
            albumBrowseId = track.albumBrowseId,
            durationSec = (track.duration / 1000L).toInt().coerceAtLeast(0),
            artworkUrl = track.artworkUrl?.takeIf { it.isNotBlank() }
                ?: "https://i.ytimg.com/vi/$videoId/hq720.jpg",
            itemType = if (track.isVideo) "Video" else "Song"
        )
    }

    private fun toTrackEntity(entry: ListeningHistoryEntity): TrackEntity {
        val vid = entry.videoId?.trim()?.takeIf { it.isNotEmpty() }
        val filePath = when {
            !entry.filePath.isNullOrBlank() -> entry.filePath
            vid != null -> "online:$vid"
            else -> ""
        }
        val stableId = (entry.trackId.hashCode().toLong() and 0x7FFFFFFFFFFFFFFFL).coerceAtLeast(1L)
        return TrackEntity(
            id = stableId,
            title = entry.title,
            artist = entry.artist,
            album = entry.album,
            duration = entry.durationMs,
            albumId = 0L,
            filePath = filePath,
            artworkUrl = entry.artworkUrl
        )
    }

    private suspend inline fun safeFetch(block: () -> List<TrackEntity>): List<TrackEntity> {
        return try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
    }
}
