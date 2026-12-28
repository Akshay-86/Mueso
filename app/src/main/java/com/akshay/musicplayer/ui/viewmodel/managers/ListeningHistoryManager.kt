package com.akshay.musicplayer.ui.viewmodel.managers

import com.akshay.musicplayer.data.db.ListeningHistoryDao
import com.akshay.musicplayer.data.db.ListeningHistoryEntity
import com.akshay.musicplayer.data.remote.OnlineMusicRepository
import com.akshay.musicplayer.data.remote.innertube.InnerTubeShelf
import com.akshay.musicplayer.data.repository.ListeningHistoryRepository
import com.akshay.musicplayer.domain.models.TrackEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class ListeningHistoryManager(
    dao: ListeningHistoryDao,
    private val onlineRepository: OnlineMusicRepository,
    private val scope: CoroutineScope,
    private val repository: ListeningHistoryRepository = ListeningHistoryRepository(dao)
) {
    companion object {
        const val REFRESH_COOLDOWN_MS = 5L * 60L * 1000L
    }

    val history: StateFlow<List<ListeningHistoryEntity>> =
        repository.observeHistory()
            .stateIn(
                scope = scope,
                started = SharingStarted.Eagerly,
                initialValue = emptyList()
            )

    private val _personalizedShelves = MutableStateFlow<List<InnerTubeShelf>>(emptyList())
    val personalizedShelves: StateFlow<List<InnerTubeShelf>> = _personalizedShelves.asStateFlow()

    private val _isRefreshingShelves = MutableStateFlow(false)
    val isRefreshingShelves: StateFlow<Boolean> = _isRefreshingShelves.asStateFlow()

    @Volatile
    private var lastRefreshTimeMs: Long = 0L

    @Volatile
    private var lastRefreshLanguage: String = ""

    @Volatile
    private var lastHistorySignature: Int = 0

    @Volatile
    private var lastSeedArtists: Set<String> = emptySet()

    private var refreshJob: Job? = null

    fun recordPlay(
        track: TrackEntity,
        videoId: String?,
        playedMs: Long,
        durationMs: Long,
        completed: Boolean,
        skippedEarly: Boolean,
        playedAtMs: Long = System.currentTimeMillis()
    ) {
        scope.launch(Dispatchers.IO) {
            try {
                val insertedId = repository.recordPlay(
                    track = track,
                    videoId = videoId,
                    playedMs = playedMs,
                    durationMs = durationMs,
                    completed = completed,
                    skippedEarly = skippedEarly,
                    playedAtMs = playedAtMs
                )
                if (insertedId != null) {
                    updateRecentlyPlayedShelfLocally()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Best-effort local history persistence; never interrupt playback.
            }
        }
    }

    fun removeEntry(id: Long) {
        scope.launch(Dispatchers.IO) {
            try {
                repository.removeEntry(id)
                updateRecentlyPlayedShelfLocally()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Best-effort removal.
            }
        }
    }

    fun clearHistory() {
        refreshJob?.cancel()
        refreshJob = null
        lastRefreshTimeMs = 0L
        lastRefreshLanguage = ""
        lastHistorySignature = 0
        lastSeedArtists = emptySet()
        _personalizedShelves.value = emptyList()
        _isRefreshingShelves.value = false

        scope.launch(Dispatchers.IO) {
            try {
                repository.clearAll()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Best-effort clear.
            }
        }
    }

    fun refreshPersonalizedShelves(
        preferredLanguage: String,
        force: Boolean = false,
        seedArtists: Set<String> = emptySet()
    ) {
        val normalizedLanguage = preferredLanguage.trim()
        val normalizedSeeds = seedArtists.map { it.trim() }.filter { it.isNotBlank() }.toSet()
        val nowMs = System.currentTimeMillis()
        val languageChanged = !normalizedLanguage.equals(lastRefreshLanguage, ignoreCase = true)
        val seedsChanged = normalizedSeeds != lastSeedArtists

        if (!force && !languageChanged && !seedsChanged) {
            if (refreshJob?.isActive == true) return
            val withinCooldown = (nowMs - lastRefreshTimeMs) < REFRESH_COOLDOWN_MS
            val hasShelves = _personalizedShelves.value.isNotEmpty()
            val currentSignature = computeSignature(history.value)
            if (withinCooldown && (hasShelves || currentSignature == lastHistorySignature)) {
                return
            }
        }

        if (force || languageChanged || seedsChanged) {
            refreshJob?.cancel()
        }

        refreshJob = scope.launch(Dispatchers.IO) {
            _isRefreshingShelves.value = true
            try {
                val recent = repository.getRecent(limit = 500)
                val signature = computeSignature(recent)

                if (!isActive) return@launch
                if (recent.isEmpty() && normalizedSeeds.isEmpty()) {
                    _personalizedShelves.value = emptyList()
                    lastRefreshTimeMs = System.currentTimeMillis()
                    lastRefreshLanguage = normalizedLanguage
                    lastHistorySignature = signature
                    lastSeedArtists = normalizedSeeds
                    return@launch
                }

                if (!force &&
                    !languageChanged &&
                    !seedsChanged &&
                    _personalizedShelves.value.isNotEmpty() &&
                    signature == lastHistorySignature &&
                    (System.currentTimeMillis() - lastRefreshTimeMs) < REFRESH_COOLDOWN_MS
                ) {
                    return@launch
                }

                val shelves = repository.buildPersonalizedShelves(
                    history = recent,
                    onlineRepo = onlineRepository,
                    preferredLanguage = normalizedLanguage,
                    seedArtists = normalizedSeeds
                )
                if (!isActive) return@launch

                _personalizedShelves.value = shelves
                lastRefreshTimeMs = System.currentTimeMillis()
                lastRefreshLanguage = normalizedLanguage
                lastHistorySignature = signature
                lastSeedArtists = normalizedSeeds
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Keep existing shelves if a network refresh fails.
            } finally {
                _isRefreshingShelves.value = false
            }
        }
    }

    private suspend fun updateRecentlyPlayedShelfLocally() {
        val recent = repository.getRecent(limit = 200)
        val recentShelf = repository.buildRecentlyPlayedShelf(recent)
        val existing = _personalizedShelves.value
        if (recent.isEmpty() && recentShelf == null) {
            _personalizedShelves.value = emptyList()
            return
        }

        val withoutOldRecent = existing.filterNot {
            it.title.equals(ListeningHistoryRepository.RECENTLY_PLAYED_SHELF_TITLE, ignoreCase = true)
        }
        _personalizedShelves.value = if (recentShelf != null) {
            listOf(recentShelf) + withoutOldRecent
        } else {
            withoutOldRecent
        }
    }

    private fun computeSignature(entries: List<ListeningHistoryEntity>): Int {
        if (entries.isEmpty()) return 0
        var hash = entries.size
        entries.take(5).forEach { entry ->
            hash = 31 * hash + entry.id.hashCode()
            hash = 31 * hash + entry.playedAtMs.hashCode()
            hash = 31 * hash + if (entry.completed) 1 else 0
            hash = 31 * hash + if (entry.skippedEarly) 2 else 0
        }
        return hash
    }
}
