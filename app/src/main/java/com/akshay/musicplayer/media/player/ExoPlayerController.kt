package com.akshay.musicplayer.media.player

import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.Log
import android.util.Size
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import coil.ImageLoader
import coil.request.ImageRequest
import com.akshay.musicplayer.data.remote.OnlineMusicRepository
import com.akshay.musicplayer.domain.models.TrackEntity
import com.akshay.musicplayer.media.service.MusicPlayerService
import com.akshay.musicplayer.ui.utils.AppDiagnostics
import com.akshay.musicplayer.ui.state.PlaybackState
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

class ExoPlayerController(private val context: Context) : MediaPlayerController {

    private var mediaControllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null

    private val _playbackState = MutableStateFlow(PlaybackState())
    private val _mediaEvents = MutableSharedFlow<PlayerEvent>()
    private var currentTrackId: Long? = null
    private var positionUpdateJob: Job? = null
    private var onlineResolutionJob: Job? = null
    @Volatile private var lastValidPositionMs: Long = 0L
    @Volatile private var lastPositionTrackId: Long? = null
    private var pendingRestore: (() -> Unit)? = null
    private var artworkLoadJob: Job? = null
    @Volatile private var isRestoring = false
    private val scope = CoroutineScope(Dispatchers.Main + Job())
    private val artworkImageLoader by lazy {
        ImageLoader.Builder(context.applicationContext)
            .allowHardware(false)
            .build()
    }

    // Online YouTube Player for streaming tracks that cannot be resolved as raw HTTP streams
    private val ytPlayerManager = OnlineYouTubePlayerManager(context)
    private var isPlayingOnline = false
    private var isPlayingDirectOnline = false
    private var currentOnlineTrack: TrackEntity? = null
    private var tracksQueue: List<TrackEntity> = emptyList()
    private var currentQueueIndex: Int = 0

    private var isRestoringOnlineTrack = false
    private var pendingAutoPlayOnResolve = false

    private val _activeAudioFormat = MutableStateFlow(com.akshay.musicplayer.domain.models.ActiveAudioFormat())
    override fun activeAudioFormat(): StateFlow<com.akshay.musicplayer.domain.models.ActiveAudioFormat> = _activeAudioFormat.asStateFlow()
    override fun getOnlinePlayerView(): android.view.View? = ytPlayerManager.playerView

    private var isSyncingToMediaSession = false
    private val mainHandler = Handler(Looper.getMainLooper())
    private var pendingTrackEndedRunnable: Runnable? = null
    private val onlineRepo = OnlineMusicRepository()

    @Volatile private var isWaitingForNetwork: Boolean = false
    private var pendingNetworkRetryTrack: TrackEntity? = null
    private var pendingNetworkRetryIndex: Int = -1
    private var pendingNetworkRetryPosMs: Long = 0L
    private var networkRetryJob: Job? = null
    private var bufferingWatchdogJob: Job? = null
    private var nearEndPrefetchJob: Job? = null
    private var stagedNextTrackId: Long? = null

    // Dual-player equal-power crossfade state (Main-thread only)
    private var standbyPlayer: ExoPlayer? = null
    private var standbyArmedTrackId: Long? = null
    private var standbyArmedQueueIndex: Int = -1
    private var standbyArmedUri: String? = null
    private var standbyReady: Boolean = false
    private var isCrossfading: Boolean = false
    private var isCrossfadeHandingOff: Boolean = false
    private var crossfadeTargetTrackId: Long? = null
    private var crossfadeTargetQueueIndex: Int = -1
    private var crossfadeOverlapMs: Long = 0L
    private var crossfadeJob: Job? = null

    private val networkRestoredListener: () -> Unit = {
        mainHandler.post {
            if (isWaitingForNetwork) {
                Log.i("MUESO_NET", "Network restored callback fired in ExoPlayerController! Resuming playback...")
                retryPendingNetworkTrack()
            }
        }
    }

    override fun isWaitingForNetwork(): Boolean = isWaitingForNetwork
    override fun getCurrentQueue(): List<TrackEntity> = tracksQueue
    override fun getCurrentQueueIndex(): Int = currentQueueIndex

    private fun startBufferingWatchdog() {
        bufferingWatchdogJob?.cancel()
        bufferingWatchdogJob = scope.launch(Dispatchers.Main) {
            delay(6000)
            val controller = mediaController
            if (controller != null && controller.playbackState == Player.STATE_BUFFERING && isPlayingDirectOnline) {
                val track = currentOnlineTrack ?: tracksQueue.getOrNull(currentQueueIndex)
                if (track != null) {
                    val resumePos = maxOf(lastValidPositionMs, _playbackState.value.currentPositionMs, controller.currentPosition).coerceAtLeast(0L)
                    Log.w("MUESO_STREAM", "Buffering stalled for >6s on '${track.title}' at ${resumePos}ms. Refreshing direct audio stream...")
                    val videoId = onlineRepo.extractVideoId(track).ifBlank { track.filePath.removePrefix("online:") }
                    if (videoId.isNotBlank()) {
                        val freshUrl = withContext(Dispatchers.IO) {
                            onlineRepo.resolveStreamUrl(videoId, context, forceRefresh = true)
                        }
                        if (freshUrl.isNotBlank() && freshUrl.startsWith("http") && (currentOnlineTrack?.id == track.id || currentTrackId == track.id)) {
                            Log.i("MUESO_STREAM", "Buffering watchdog: successfully acquired fresh stream URL. Resuming at ${resumePos}ms")
                            playDirectOnlineStreamInExoPlayer(track, freshUrl, startPositionMs = resumePos, autoPlay = true)
                        } else if (currentOnlineTrack?.id == track.id || currentTrackId == track.id) {
                            Log.w("MUESO_STREAM", "Buffering watchdog: stream refresh unsuccessful, staging for network retry at ${resumePos}ms")
                            handleOnlineTrackNetworkError(track, resumePos)
                        }
                    }
                }
            }
        }
    }

    private var isNoisyReceiverRegistered = false
    private val noisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            Log.d("ExoPlayerController", "noisyReceiver received action: $action")
            when (action) {
                AudioManager.ACTION_AUDIO_BECOMING_NOISY -> {
                    Log.i("ExoPlayerController", "ACTION_AUDIO_BECOMING_NOISY -> pausing playback")
                    pause()
                }
                BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED -> {
                    val state = intent.getIntExtra(
                        BluetoothProfile.EXTRA_STATE,
                        BluetoothProfile.STATE_CONNECTED
                    )
                    if (state == BluetoothProfile.STATE_DISCONNECTED ||
                        state == BluetoothProfile.STATE_DISCONNECTING) {
                        Log.i("ExoPlayerController", "Bluetooth A2DP disconnected/disconnecting -> pausing playback")
                        pause()
                    }
                }
            }
        }
    }

    private val listener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            lastKnownExoPlaybackState = playbackState
            if (isPlayingOnline) return
            if (onlineResolutionJob?.isActive == true) {
                Log.d("MUESO_SYNC", "Ignoring onPlaybackStateChanged($playbackState) while onlineResolutionJob is active")
                return
            }

            if (playbackState == Player.STATE_BUFFERING) {
                if (isPlayingDirectOnline) {
                    startBufferingWatchdog()
                }
            } else {
                bufferingWatchdogJob?.cancel()
            }

            if (isRestoring) {
                if (playbackState == Player.STATE_READY) {
                    isRestoring = false
                    updatePlaybackState()
                }
                handlePositionUpdates(mediaController?.isPlaying == true)
                if (playbackState == Player.STATE_ENDED) {
                    val controller = mediaController
                    val dur = controller?.duration ?: 0L
                    val pos = controller?.currentPosition ?: 0L
                    val hasItem = (controller?.mediaItemCount ?: 0) > 0 && controller?.currentMediaItem != null
                    if (hasItem && (dur > 0L && pos >= (dur - 3000L).coerceAtLeast(0L))) {
                        handleTrackEnded()
                    } else {
                        Log.d("MUESO_SYNC", "Ignoring STATE_ENDED during restore: player empty or not at track end (hasItem=$hasItem, pos=$pos, dur=$dur)")
                    }
                }
                return
            }
            updatePlaybackState()
            handlePositionUpdates(mediaController?.isPlaying == true)
            if (playbackState == Player.STATE_ENDED) {
                val controller = mediaController
                val dur = controller?.duration ?: 0L
                val pos = controller?.currentPosition ?: 0L
                val hasItem = (controller?.mediaItemCount ?: 0) > 0 && controller?.currentMediaItem != null
                if (hasItem && (dur > 0L && pos >= (dur - 3000L).coerceAtLeast(0L))) {
                    handleTrackEnded()
                } else {
                    Log.d("MUESO_SYNC", "Ignoring STATE_ENDED: player empty or not at track end (hasItem=$hasItem, pos=$pos, dur=$dur)")
                }
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isPlayingOnline) {
                // Control Center play/pause is handled directly via MediaSessionBridge callbacks.
                // Do not manipulate ytPlayerManager here.
                return
            }
            if (onlineResolutionJob?.isActive == true) return

            if (!isRestoring) {
                updatePlaybackState()
            }
            handlePositionUpdates(isPlaying)
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            if (isPlayingOnline) return
            if (onlineResolutionJob?.isActive == true) return

            if (!isRestoring) {
                updatePlaybackState()
            }
            handlePositionUpdates(mediaController?.isPlaying == true)
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int
        ) {
            // Seeking for online tracks is handled via MediaSessionBridge.onSeekRequested.
            // Do not call ytPlayerManager.seekTo here to prevent loops with ExoPlayer internal seeks.
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (isPlayingOnline) return
            if (mediaItem == null) return

            // A playlist modification (items added, removed, or replaced) must never trigger auto-advance or seekToIndex
            if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED) {
                Log.d("MUESO_SYNC", "ExoPlayer onMediaItemTransition: ignoring transition caused by PLAYLIST_CHANGED")
                return
            }

            val oldId = currentTrackId
            val newId = mediaItem.mediaId.toLongOrNull() ?: currentTrackId

            // If a track is actively resolving in background, do not allow spurious transitions to cancel it
            if (onlineResolutionJob?.isActive == true && newId != currentTrackId) {
                Log.d("MUESO_SYNC", "ExoPlayer onMediaItemTransition: ignoring transition to $newId while track $currentTrackId is actively resolving")
                return
            }

            if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO && oldId != null && oldId != newId) {
                if (com.akshay.musicplayer.media.service.MediaSessionBridge.shouldStopAfterTrack?.invoke(oldId) == true) {
                    Log.i("MUESO_SLEEP", "Sleep timer after song triggered on gapless transition from trackId=$oldId. Pausing.")
                    pause()
                }
            }

            currentTrackId = newId
            Log.d("MUESO_SYNC", "ExoPlayer onMediaItemTransition: oldId=$oldId, newId=$currentTrackId, reason=$reason")
            val newIndex = tracksQueue.indexOfFirst { it.id == newId }
            if (newIndex >= 0) {
                currentQueueIndex = newIndex
                val currentTrack = tracksQueue[newIndex]
                if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO && isOnlineTrack(currentTrack) && !isPlayingDirectOnline) {
                    Log.d("MUESO_SYNC", "ExoPlayer transitioned into online track '${currentTrack.title}'. Handing off to online player.")
                    seekToIndex(newIndex)
                    return
                }
            }
            if (isPlayingDirectOnline) {
                mediaController?.let { controller ->
                    val curIdx = controller.currentMediaItemIndex
                    if (curIdx > 0) {
                        controller.removeMediaItems(0, curIdx)
                    }
                }
            }
            if (oldId != newId) {
                lastPositionTrackId = newId
                if (!isCrossfadeHandingOff) {
                    lastValidPositionMs = 0L
                }
                pendingNetworkRetryPosMs = 0L
                if (isPlayingDirectOnline) {
                    stagedNextTrackId = null
                    trackErrorRetryCount = 0
                    lastErrorTrackId = null
                    val transitionedTrack = tracksQueue.firstOrNull { it.id == newId }
                    if (transitionedTrack != null) {
                        currentOnlineTrack = transitionedTrack
                    }
                    mediaItem.localConfiguration?.uri?.toString()?.let { uriStr ->
                        updateActiveAudioFormatForDirectStream(uriStr)
                    }
                    notifyQueueOrCommandsChanged()
                }
                val currentTrack = tracksQueue.firstOrNull { it.id == currentTrackId }
                if (currentTrack != null) {
                    updateArtworkForCurrentTrack(currentTrack)
                }
            }
            if (!isRestoring) {
                updatePlaybackState()
            }
        }

        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
            if (isPlayingOnline) return

            super.onPlayerError(error)
            Log.e("MUESO_SYNC", "ExoPlayer onPlayerError: ${error.message} [code=${error.errorCode}: ${error.errorCodeName}]", error)

            val curTrack = tracksQueue.getOrNull(currentQueueIndex) ?: currentOnlineTrack
            val videoId = if (curTrack != null) onlineRepo.extractVideoId(curTrack) else ""
            val isOnlineStream = curTrack != null && (isOnlineTrack(curTrack) || isPlayingDirectOnline) && videoId.isNotBlank()
            val isNetDown = !com.akshay.musicplayer.data.remote.NetworkMonitor.isConnected()
            val rootCause = generateSequence<Throwable>(error.cause) { it.cause }
                .lastOrNull()
                ?.let { "${it.javaClass.simpleName}: ${it.message ?: "no message"}" }
                ?.take(160)
            AppDiagnostics.logE(
                "MUESO_EXO",
                "Playback error (${if (isOnlineStream) "online:$videoId" else "local"}, net=${!isNetDown}) [${error.errorCodeName}/${error.errorCode}]${if (rootCause != null) " | root=$rootCause" else ""}",
                error
            )

            // Capture the playback position BEFORE updatePlaybackState() resets it to 0, ONLY if it belongs to the current track
            val controllerMediaItemId = mediaController?.currentMediaItem?.mediaId?.toLongOrNull()
            val isSameTrack = curTrack != null && (controllerMediaItemId == curTrack.id || (curTrack.id == lastPositionTrackId && curTrack.id == currentTrackId))
            val currentControllerPos = if (isSameTrack && controllerMediaItemId == curTrack?.id) (mediaController?.currentPosition ?: 0L) else 0L
            val safeDuration = curTrack?.duration?.coerceAtLeast(0L) ?: 0L
            val candidatePos = if (isSameTrack) {
                maxOf(currentControllerPos, lastValidPositionMs, _playbackState.value.currentPositionMs, pendingNetworkRetryPosMs)
            } else {
                0L
            }
            val savedPos = if (safeDuration > 5_000L && candidatePos >= safeDuration - 5_000L) {
                0L
            } else {
                candidatePos
            }

            updatePlaybackState()
            handlePositionUpdates(false)

            if (isOnlineStream && isNetDown) {
                Log.w("MUESO_NET", "ExoPlayer stream error while offline on '${curTrack?.title}'. Queuing for network recovery at ${savedPos}ms.")
                isPlayingDirectOnline = false
                handleOnlineTrackNetworkError(curTrack!!, savedPos)
                return
            }

            if (isOnlineStream) {
                onlineRepo.invalidateStreamCache(videoId)

                val shouldRetry = lastErrorTrackId != curTrack.id || trackErrorRetryCount < 2
                if (shouldRetry) {
                    if (lastErrorTrackId != curTrack.id) {
                        lastErrorTrackId = curTrack.id
                        trackErrorRetryCount = 1
                    } else {
                        trackErrorRetryCount++
                    }
                    Log.w("MUESO_STREAM", "ExoPlayer stream error on '${curTrack.title}', attempt $trackErrorRetryCount/2: force-refreshing stream...")
                    scope.launch(Dispatchers.IO) {
                        val freshUrl = onlineRepo.resolveStreamUrl(videoId, context, forceRefresh = true)
                        withContext(Dispatchers.Main) {
                            if (currentTrackId == curTrack.id && freshUrl.isNotBlank() && freshUrl.startsWith("http")) {
                                Log.i("MUESO_STREAM", "Retrying direct online stream with fresh URL for '${curTrack.title}' at position ${savedPos}ms...")
                                playDirectOnlineStreamInExoPlayer(curTrack, freshUrl, savedPos)
                                return@withContext
                            }
                            Log.w("MUESO_SYNC", "Direct stream retry failed for '${curTrack.title}', staging for network retry at ${savedPos}ms")
                            handleOnlineTrackNetworkError(curTrack, savedPos)
                        }
                    }
                    return
                }

                Log.w("MUESO_SYNC", "ExoPlayer retries exhausted on '${curTrack.title}'. Checking next track in queue...")
                val nextIdx = currentQueueIndex + 1
                if (nextIdx in tracksQueue.indices) {
                    Log.i("MUESO_SYNC", "Auto-advancing to next track at index $nextIdx after error on '${curTrack.title}'")
                    scope.launch(Dispatchers.Main) {
                        seekToIndex(nextIdx)
                    }
                } else {
                    isPlayingDirectOnline = false
                    scope.launch(Dispatchers.Main) {
                        fallbackToOnlinePlayer(curTrack, videoId, (savedPos / 1000f).coerceAtLeast(0f))
                    }
                }
                return
            }

            scope.launch {
                val fullMessage = buildString {
                    append(error.message ?: "Playback error")
                    append(" [code=").append(error.errorCode).append(": ").append(error.errorCodeName).append("]")
                    var cause = error.cause
                    while (cause != null) {
                        append(" | ")
                        append(cause.message ?: cause.javaClass.simpleName)
                        cause = cause.cause
                    }
                }
                _mediaEvents.emit(PlayerEvent.PlaybackError(fullMessage))
            }
        }
    }

    private fun getBestArtworkUri(track: TrackEntity): Uri? {
        val art = track.artworkUrl
        if (!art.isNullOrBlank()) {
            return if (art.startsWith("http://") || art.startsWith("https://") || art.startsWith("content://") || art.startsWith("file://")) {
                Uri.parse(art)
            } else {
                Uri.fromFile(File(art))
            }
        }
        if (track.id > 0 && !track.filePath.startsWith("online:") && !track.filePath.startsWith("http")) {
            return ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, track.id)
        }
        if (track.filePath.isNotBlank() && !track.filePath.startsWith("online:") && !track.filePath.startsWith("http")) {
            return Uri.fromFile(File(track.filePath))
        }
        return null
    }

    private fun updateArtworkForCurrentTrack(track: TrackEntity) {
        artworkLoadJob?.cancel()
        artworkLoadJob = scope.launch(Dispatchers.IO) {
            val bytes = loadArtworkBytes(track) ?: return@launch
            withContext(Dispatchers.Main) {
                applyArtworkBytesToCurrentMediaItem(track.id, bytes)
            }
        }
    }

    private fun cropToSquare(bm: Bitmap): Bitmap {
        if (bm.width == bm.height) return bm
        val size = minOf(bm.width, bm.height)
        val x = (bm.width - size) / 2
        val y = (bm.height - size) / 2
        return Bitmap.createBitmap(bm, x, y, size, size)
    }

    private suspend fun loadArtworkBytes(track: TrackEntity): ByteArray? {
        try {
            val artUri = getBestArtworkUri(track) ?: return null
            val uriString = artUri.toString()

            // 1. If online HTTP/HTTPS URL
            if (uriString.startsWith("http://") || uriString.startsWith("https://")) {
                val candidates = onlineRepo.getYouTubeArtworkFallbackList(uriString)
                val loader = artworkImageLoader
                for (cand in candidates) {
                    try {
                        val request = ImageRequest.Builder(context)
                            .data(cand)
                            .addHeader("User-Agent", "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36")
                            .allowHardware(false)
                            .build()
                        val result = loader.execute(request)
                        val bm = (result.drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
                        if (bm != null) {
                            val squareBm = cropToSquare(bm)
                            val stream = ByteArrayOutputStream()
                            squareBm.compress(Bitmap.CompressFormat.JPEG, 90, stream)
                            return stream.toByteArray()
                        }
                    } catch (_: Exception) {}
                }
            }

            // 2. If content URI
            if (artUri.scheme == "content") {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && uriString.contains("audio/media")) {
                    try {
                        val bm = context.contentResolver.loadThumbnail(artUri, Size(1024, 1024), null)
                        val squareBm = cropToSquare(bm)
                        val stream = ByteArrayOutputStream()
                        squareBm.compress(Bitmap.CompressFormat.JPEG, 90, stream)
                        return stream.toByteArray()
                    } catch (_: Exception) {}
                }
                try {
                    val raw = try {
                        val retriever = MediaMetadataRetriever()
                        try {
                            retriever.setDataSource(context, artUri)
                            retriever.embeddedPicture
                        } finally {
                            retriever.release()
                        }
                    } catch (_: Exception) {
                        null
                    }
                    if (raw != null) {
                        try {
                            val rawBm = BitmapFactory.decodeByteArray(raw, 0, raw.size)
                            if (rawBm != null) {
                                val squareBm = cropToSquare(rawBm)
                                val stream = ByteArrayOutputStream()
                                squareBm.compress(Bitmap.CompressFormat.JPEG, 90, stream)
                                return stream.toByteArray()
                            }
                        } catch (_: Exception) {}
                        return raw
                    }
                } catch (_: Exception) {}
            }

            // 3. If local file
            val filePath = if (artUri.scheme == "file") artUri.path else if (!uriString.contains("://")) uriString else track.filePath
            if (!filePath.isNullOrBlank() && !filePath.startsWith("online:") && !filePath.startsWith("http")) {
                val file = File(filePath)
                if (file.exists()) {
                    try {
                        val raw = try {
                            val retriever = MediaMetadataRetriever()
                            try {
                                retriever.setDataSource(file.absolutePath)
                                retriever.embeddedPicture
                            } finally {
                                retriever.release()
                            }
                        } catch (_: Exception) {
                            null
                        }
                        if (raw != null) {
                            try {
                                val rawBm = BitmapFactory.decodeByteArray(raw, 0, raw.size)
                                if (rawBm != null) {
                                    val squareBm = cropToSquare(rawBm)
                                    val stream = ByteArrayOutputStream()
                                    squareBm.compress(Bitmap.CompressFormat.JPEG, 90, stream)
                                    return stream.toByteArray()
                                }
                            } catch (_: Exception) {}
                            return raw
                        }
                    } catch (_: Exception) {}

                    try {
                        val bm = BitmapFactory.decodeFile(file.absolutePath)
                        if (bm != null) {
                            val squareBm = cropToSquare(bm)
                            val stream = ByteArrayOutputStream()
                            squareBm.compress(Bitmap.CompressFormat.JPEG, 90, stream)
                            return stream.toByteArray()
                        }
                    } catch (_: Exception) {}
                }
            }
        } catch (_: Exception) {}
        return null
    }

    private fun applyArtworkBytesToCurrentMediaItem(trackId: Long, bytes: ByteArray) {
        val controller = mediaController ?: return
        val currentIndex = controller.currentMediaItemIndex
        if (currentIndex in 0 until controller.mediaItemCount) {
            val item = controller.getMediaItemAt(currentIndex)
            if (item.mediaId == trackId.toString()) {
                val updatedMetadata = item.mediaMetadata.buildUpon()
                    .setArtworkData(bytes, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
                    .build()
                val updatedItem = item.buildUpon()
                    .setMediaMetadata(updatedMetadata)
                    .build()
                controller.replaceMediaItem(currentIndex, updatedItem)
            }
        }
    }

    private fun syncMediaSessionForOnlineTrack(track: TrackEntity, isPlaying: Boolean, positionMs: Long = -1L) {
        com.akshay.musicplayer.media.service.MediaSessionBridge.isOnlinePlaying = true
        if (track.duration > 0L) {
            com.akshay.musicplayer.media.service.MediaSessionBridge.onlineDurationMs = track.duration
        }
        if (positionMs >= 0L) {
            com.akshay.musicplayer.media.service.MediaSessionBridge.onlinePositionMs = positionMs
        }

        mediaController?.let { controller ->
            isSyncingToMediaSession = true
            com.akshay.musicplayer.media.service.MediaSessionBridge.isSyncing = true
            try {
                if (!isPlayingDirectOnline) {
                    controller.volume = 0f
                }

                val currentId = controller.currentMediaItem?.mediaId
                if (currentId != track.id.toString()) {
                    val silenceUri = Uri.parse("android.resource://${context.packageName}/${com.akshay.musicplayer.R.raw.silence}")
                    val artworkUri = getBestArtworkUri(track)
                    val metadata = MediaMetadata.Builder()
                        .setTitle(track.title)
                        .setArtist(track.artist)
                        .setAlbumTitle(track.album.ifBlank { "YouTube Music" })
                        .setArtworkUri(artworkUri)
                        .setIsPlayable(true)
                        .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                        .build()

                    val mediaItem = MediaItem.Builder()
                        .setMediaId(track.id.toString())
                        .setUri(silenceUri)
                        .setMediaMetadata(metadata)
                        .build()

                    val wasPlaying = controller.isPlaying
                    controller.setMediaItem(mediaItem, /* resetPosition = */ false)
                    if (!wasPlaying) {
                        controller.prepare()
                    }
                }

                if (isPlaying) {
                    if (!controller.isPlaying) {
                        controller.play()
                    }
                } else {
                    if (controller.isPlaying) {
                        controller.pause()
                    }
                }

                updateArtworkForCurrentTrack(track)
            } finally {
                mainHandler.postDelayed({
                    isSyncingToMediaSession = false
                    com.akshay.musicplayer.media.service.MediaSessionBridge.isSyncing = false
                }, 400L)
            }
        }
    }

    private fun startServiceIfForeground() {
        if (com.akshay.musicplayer.media.service.MediaSessionBridge.isServiceRunning) {
            return
        }
        try {
            val intent = android.content.Intent(context, MusicPlayerService::class.java)
            context.startService(intent)
        } catch (e: Exception) {
            Log.d("MUESO_SYNC", "Could not startService: ${e.message}")
        }
    }

    private var fallbackJob: Job? = null
    private val failedVideoIdsMap = java.util.concurrent.ConcurrentHashMap<Long, MutableSet<String>>()
    private var trackErrorRetryCount = 0
    private var lastErrorTrackId: Long? = null

    private fun isOnlineTrack(track: TrackEntity): Boolean {
        return track.filePath.startsWith("online:") ||
                track.filePath.contains("googlevideo") ||
                track.filePath.contains("youtube") ||
                track.album == "Online Track" ||
                onlineRepo.extractVideoId(track).isNotBlank()
    }

    private fun handleOnlineTrackNetworkError(track: TrackEntity, positionMs: Long = 0L) {
        fallbackJob?.cancel()
        networkRetryJob?.cancel()
        isWaitingForNetwork = true
        pendingNetworkRetryTrack = track
        pendingNetworkRetryIndex = currentQueueIndex

        val controllerMediaItemId = mediaController?.currentMediaItem?.mediaId?.toLongOrNull()
        val isSameTrack = (lastPositionTrackId == track.id && currentTrackId == track.id && (controllerMediaItemId == null || controllerMediaItemId == track.id))
        val safeTrackDuration = track.duration.coerceAtLeast(0L)
        val rawPosMs = if (isSameTrack) {
            maxOf(
                positionMs,
                lastValidPositionMs,
                pendingNetworkRetryPosMs,
                if (_playbackState.value.currentTrackId == track.id) _playbackState.value.currentPositionMs else 0L
            )
        } else {
            positionMs
        }
        val actualPosMs = if (safeTrackDuration > 5_000L && rawPosMs >= safeTrackDuration - 5_000L) {
            0L
        } else {
            rawPosMs
        }

        lastPositionTrackId = track.id
        pendingNetworkRetryPosMs = actualPosMs
        lastValidPositionMs = actualPosMs
        Log.w("MUESO_NET", "Online playback stalled due to network issue for '${track.title}' at ${actualPosMs}ms. Waiting for network...")

        syncMediaSessionForOnlineTrack(track, isPlaying = false, positionMs = actualPosMs)
        _playbackState.value = _playbackState.value.copy(
            isPlaying = false,
            currentTrackId = track.id,
            currentPositionMs = actualPosMs
        )

        startPeriodicNetworkRetry()
    }

    private fun startPeriodicNetworkRetry() {
        networkRetryJob?.cancel()
        networkRetryJob = scope.launch(Dispatchers.Main) {
            var attempt = 0
            while (isWaitingForNetwork && isActive) {
                delay(6000)
                attempt++
                if (com.akshay.musicplayer.data.remote.NetworkMonitor.isConnected()) {
                    Log.i("MUESO_NET", "Periodic retry detected network online! Retrying (attempt $attempt)")
                    retryPendingNetworkTrack()
                    break
                } else {
                    Log.d("MUESO_NET", "Periodic retry: waiting for network (attempt $attempt)...")
                }
            }
        }
    }

    override fun retryPendingNetworkTrack() {
        val track = pendingNetworkRetryTrack ?: currentOnlineTrack ?: tracksQueue.getOrNull(currentQueueIndex) ?: return
        val targetIndex = if (pendingNetworkRetryIndex in tracksQueue.indices) pendingNetworkRetryIndex else currentQueueIndex
        val controllerMediaItemId = mediaController?.currentMediaItem?.mediaId?.toLongOrNull()
        val isSameTrack = (lastPositionTrackId == track.id && currentTrackId == track.id && (controllerMediaItemId == null || controllerMediaItemId == track.id))
        val safeDuration = track.duration.coerceAtLeast(0L)
        val rawPosMs = if (isSameTrack) {
            maxOf(
                pendingNetworkRetryPosMs,
                lastValidPositionMs,
                if (_playbackState.value.currentTrackId == track.id) _playbackState.value.currentPositionMs else 0L
            )
        } else {
            0L
        }
        val posMs = if (safeDuration > 5_000L && rawPosMs >= safeDuration - 5_000L) {
            0L
        } else {
            rawPosMs
        }
        Log.i("MUESO_NET", "=== Resuming pending track after network recovery: '${track.title}' at ${posMs}ms (savedPos=$pendingNetworkRetryPosMs, lastValid=$lastValidPositionMs) ===")

        isWaitingForNetwork = false
        networkRetryJob?.cancel()
        pendingNetworkRetryTrack = null
        pendingNetworkRetryIndex = -1
        pendingNetworkRetryPosMs = 0L

        scope.launch(Dispatchers.Main) {
            val videoId = onlineRepo.extractVideoId(track).ifBlank {
                val p = track.filePath.removePrefix("online:")
                if (p.length == 11 && !p.contains(" ") && !p.contains("/")) p else ""
            }

            if (videoId.isNotBlank()) {
                currentOnlineTrack = track
                currentQueueIndex = targetIndex
                currentTrackId = track.id

                val streamUrl = withContext(Dispatchers.IO) {
                    onlineRepo.resolveStreamUrl(videoId, context, forceRefresh = true)
                }

                if (streamUrl.isNotBlank() && streamUrl.startsWith("http")) {
                    Log.i("MUESO_NET", "Resuming online track '${track.title}' directly in ExoPlayer at ${posMs}ms")
                    playDirectOnlineStreamInExoPlayer(track, streamUrl, startPositionMs = posMs, autoPlay = true)
                } else {
                    val resumeSec = (posMs / 1000f).coerceAtLeast(0f)
                    Log.w("MUESO_NET", "Direct stream resolution failed on retry. Falling back to WebView player at ${resumeSec}s")
                    isPlayingOnline = true
                    ytPlayerManager.reloadAndPlay(videoId, resumeSec)
                    syncMediaSessionForOnlineTrack(track, isPlaying = true, positionMs = posMs)
                    _playbackState.value = PlaybackState(
                        isPlaying = true,
                        currentTrackId = track.id,
                        currentPositionMs = posMs,
                        durationMs = track.duration.coerceAtLeast(0L)
                    )
                }
            } else {
                seekToIndex(targetIndex)
            }
        }
    }

    private fun retryDirectPlaybackForTrack(track: TrackEntity, index: Int, positionMs: Long) {
        isPlayingOnline = false
        isPlayingDirectOnline = true
        currentOnlineTrack = track
        currentTrackId = track.id
        currentQueueIndex = index
        _playbackState.value = _playbackState.value.copy(
            isPlaying = true,
            isBuffering = true,
            currentTrackId = track.id,
            currentPositionMs = positionMs
        )
        scope.launch(Dispatchers.IO) {
            val videoId = onlineRepo.extractVideoId(track).ifBlank { track.filePath.removePrefix("online:") }
            val streamUrl = if (videoId.isNotBlank()) onlineRepo.resolveStreamUrl(videoId, context, forceRefresh = true) else ""
            withContext(Dispatchers.Main) {
                if (streamUrl.isNotBlank() && streamUrl.startsWith("http")) {
                    Log.i("MUESO_STREAM", "retryDirectPlaybackForTrack: direct stream acquired for '${track.title}'. Resuming at ${positionMs}ms")
                    playDirectOnlineStreamInExoPlayer(track, streamUrl, startPositionMs = positionMs, autoPlay = true)
                } else {
                    handleOnlineTrackNetworkError(track, positionMs)
                }
            }
        }
    }

    private fun handleOnlineTrackError(errorName: String) {
        val track = currentOnlineTrack ?: return
        val currentVid = ytPlayerManager.currentVideoId ?: onlineRepo.extractVideoId(track).ifBlank { track.filePath.removePrefix("online:") }
        if (currentVid.isBlank()) return

        val isNetworkDown = !com.akshay.musicplayer.data.remote.NetworkMonitor.isConnected()
        val isNetworkError = isNetworkDown ||
                errorName == "NETWORK_ERROR" ||
                errorName == "HTML_5_PLAYER" ||
                errorName.contains("NETWORK", ignoreCase = true)

        if (isNetworkError) {
            if (!isNetworkDown && trackErrorRetryCount < 3) {
                trackErrorRetryCount++
                val posSec = (ytPlayerManager.currentPositionMs / 1000f).coerceAtLeast(0f)
                Log.w("MUESO_NET", "Transient network/HTML5 error for '${track.title}'. Quick reload at ${posSec}s with lowest bitrate (attempt $trackErrorRetryCount)")
                ytPlayerManager.reloadAndPlay(currentVid, posSec)
                return
            }
            Log.w("MUESO_NET", "Online track '${track.title}' hit persistent network error '$errorName' (netDown=$isNetworkDown). Entering network wait/retry state.")
            handleOnlineTrackNetworkError(track, ytPlayerManager.currentPositionMs)
            return
        }

        fallbackJob?.cancel()
        fallbackJob = scope.launch(Dispatchers.Main) {
            if (lastErrorTrackId != track.id) {
                lastErrorTrackId = track.id
                trackErrorRetryCount = 0
            }

            if (trackErrorRetryCount < 2) {
                trackErrorRetryCount++
                Log.w("MUESO_SYNC", "Track '${track.title}' ($currentVid) encountered error '$errorName'. Attempting automatic reload retry (attempt $trackErrorRetryCount)...")
                delay(700L * trackErrorRetryCount)
                if (currentOnlineTrack?.id == track.id) {
                    val pos = (ytPlayerManager.currentPositionMs / 1000f).coerceAtLeast(0f)
                    ytPlayerManager.reloadAndPlay(currentVid, pos)
                    return@launch
                }
            }

            Log.w("MUESO_SYNC", "Track '${track.title}' ($currentVid) encountered error '$errorName' after retries.")
            try {
                android.widget.Toast.makeText(
                    context,
                    "Playback error for \"${track.title}\". Please try again.",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            } catch (_: Exception) {}
        }
    }

    private fun getActiveOutputDeviceName(): String {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return "Phone Speaker"
        val devices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        for (device in devices) {
            when (device.type) {
                AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_HEADSET -> return "USB DAC / Audio"
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> {
                    val name = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) device.productName?.toString() else null
                    return if (!name.isNullOrBlank()) "Bluetooth ($name)" else "Bluetooth Audio"
                }
                AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> return "Wired Headphones"
                else -> {}
            }
        }
        return "Phone Speaker"
    }

    private fun buildDirectOnlineMediaItem(track: TrackEntity, streamUrl: String): MediaItem {
        val videoId = onlineRepo.extractVideoId(track).ifBlank { track.filePath.removePrefix("online:") }
        val itag = Uri.parse(streamUrl).getQueryParameter("itag") ?: "audio"
        val customKey = if (videoId.isNotBlank()) "yt_${videoId}_${itag}" else streamUrl

        val mediaItemBuilder = MediaItem.Builder()
            .setMediaId(track.id.toString())
            .setUri(Uri.parse(streamUrl))
            .setCustomCacheKey(customKey)

        if (streamUrl.contains(".mp4", ignoreCase = true) || streamUrl.contains("audio/mp4", ignoreCase = true) || streamUrl.contains("mime=audio%2Fmp4", ignoreCase = true)) {
            mediaItemBuilder.setMimeType(MimeTypes.AUDIO_MP4)
        } else if (streamUrl.contains(".webm", ignoreCase = true) || streamUrl.contains("audio/webm", ignoreCase = true) || streamUrl.contains("mime=audio%2Fwebm", ignoreCase = true)) {
            mediaItemBuilder.setMimeType(MimeTypes.AUDIO_WEBM)
        }

        return mediaItemBuilder
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(track.title)
                    .setArtist(track.artist)
                    .setAlbumTitle(track.album.ifBlank { "YouTube Music" })
                    .setArtworkUri(getBestArtworkUri(track))
                    .setIsPlayable(true)
                    .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                    .build()
            )
            .build()
    }

    private fun updateActiveAudioFormatForDirectStream(streamUrl: String) {
        val isOpus = streamUrl.contains("webm", ignoreCase = true) || streamUrl.contains("opus", ignoreCase = true)
        _activeAudioFormat.value = com.akshay.musicplayer.domain.models.ActiveAudioFormat(
            codec = if (isOpus) "OPUS" else "AAC",
            bitDepth = 16,
            sampleRateHz = 44100,
            bitrateKbps = if (isOpus) 160 else 130,
            isLossless = false,
            isHiRes = false,
            sourceName = "YouTube Music",
            audioOutputDevice = getActiveOutputDeviceName(),
            isBitPerfect = false
        )
    }

    private fun clearStagedNextMediaItems() {
        stagedNextTrackId = null
        nearEndPrefetchJob?.cancel()
        cancelCrossfade(releasePlayer = false)
        if (isPlayingDirectOnline) {
            mediaController?.let { controller ->
                val nextIdx = controller.currentMediaItemIndex + 1
                if (nextIdx in 1 until controller.mediaItemCount) {
                    controller.removeMediaItems(nextIdx, controller.mediaItemCount)
                }
            }
        }
    }

    override fun prepareNextOnlineTrack(nextIndex: Int, track: TrackEntity, streamUrl: String) {
        if (!isPlayingDirectOnline || isPlayingOnline) return
        if (getRepeatMode() == Player.REPEAT_MODE_ONE) return
        if (streamUrl.isBlank() || !streamUrl.startsWith("http")) return
        if (tracksQueue.getOrNull(nextIndex)?.id != track.id) return
        if (track.id == currentTrackId) return
        if (stagedNextTrackId == track.id) return

        val action: () -> Unit = {
            mediaController?.let { controller ->
                if (isPlayingDirectOnline &&
                    getRepeatMode() != Player.REPEAT_MODE_ONE &&
                    tracksQueue.getOrNull(nextIndex)?.id == track.id &&
                    stagedNextTrackId != track.id
                ) {
                    val curIdx = controller.currentMediaItemIndex
                    if (curIdx >= 0) {
                        val trailingStart = curIdx + 1
                        if (trailingStart < controller.mediaItemCount) {
                            controller.removeMediaItems(trailingStart, controller.mediaItemCount)
                        }
                        controller.addMediaItem(buildDirectOnlineMediaItem(track, streamUrl))
                        stagedNextTrackId = track.id
                        Log.i("MUESO_STREAM", "Staged next online MediaItem in ExoPlayer for gapless transition: '${track.title}' (index=$nextIndex)")
                    }
                }
            }
        }

        if (Looper.myLooper() == Looper.getMainLooper()) {
            action()
        } else {
            mainHandler.post(action)
        }
    }

    private fun playDirectOnlineStreamInExoPlayer(
        track: TrackEntity,
        streamUrl: String,
        startPositionMs: Long = 0L,
        autoPlay: Boolean = true
    ) {
        isPlayingOnline = false
        isPlayingDirectOnline = true
        stagedNextTrackId = null
        nearEndPrefetchJob?.cancel()
        currentOnlineTrack = track
        currentTrackId = track.id
        com.akshay.musicplayer.media.service.MediaSessionBridge.isOnlinePlaying = false
        ytPlayerManager.pause()
        mediaController?.volume = 1f

        Log.i("MUESO_STREAM", "playDirectOnlineStreamInExoPlayer: streamUrl=${streamUrl.take(60)}..., startPos=${startPositionMs}ms, autoPlay=$autoPlay, controller.volume=${mediaController?.volume}")
        val mediaItem = buildDirectOnlineMediaItem(track, streamUrl)
        val effectiveDuration = track.duration.coerceAtLeast(0L)

        val action: () -> Unit = {
            mediaController?.let { controller ->
                controller.repeatMode = currentRepeatMode
                controller.setMediaItem(mediaItem, startPositionMs)
                controller.prepare()
                if (autoPlay) {
                    controller.play()
                }

                _playbackState.value = PlaybackState(
                    isPlaying = autoPlay,
                    currentTrackId = track.id,
                    currentPositionMs = startPositionMs,
                    durationMs = effectiveDuration
                )
                lastPositionTrackId = track.id
                lastValidPositionMs = startPositionMs

                updateArtworkForCurrentTrack(track)
            }
        }

        if (mediaController != null) {
            action()
        } else {
            pendingRestore = action
        }

        updateActiveAudioFormatForDirectStream(streamUrl)
    }

    private fun restoreViaOnlineYouTubePlayer(track: TrackEntity, startPositionMs: Long) {
        isPlayingOnline = true
        isPlayingDirectOnline = false
        currentOnlineTrack = track
        currentTrackId = track.id

        com.akshay.musicplayer.media.service.MediaSessionBridge.isOnlinePlaying = true
        com.akshay.musicplayer.media.service.MediaSessionBridge.onlineDurationMs = track.duration.coerceAtLeast(0L)
        com.akshay.musicplayer.media.service.MediaSessionBridge.onlinePositionMs = startPositionMs

        val videoId = onlineRepo.extractVideoId(track).ifBlank { track.filePath.removePrefix("online:") }
        val startSec = (startPositionMs / 1000f).coerceAtLeast(0f)
        Log.d("MUESO_RESTORE", "restoreViaOnlineYouTubePlayer online track '${track.title}' (videoId: $videoId) at ${startSec}s via YouTube")
        ytPlayerManager.cueVideo(videoId, startSec)

        _playbackState.value = PlaybackState(
            isPlaying = false,
            currentTrackId = track.id,
            currentPositionMs = startPositionMs,
            durationMs = track.duration.coerceAtLeast(0L)
        )
        lastPositionTrackId = track.id
        lastValidPositionMs = startPositionMs

        syncMediaSessionForOnlineTrack(track, isPlaying = false, positionMs = startPositionMs)

        _activeAudioFormat.value = com.akshay.musicplayer.domain.models.ActiveAudioFormat(
            codec = "OPUS",
            bitDepth = 16,
            sampleRateHz = 48000,
            bitrateKbps = 160,
            isLossless = false,
            isHiRes = false,
            sourceName = "YouTube Music",
            audioOutputDevice = getActiveOutputDeviceName(),
            isBitPerfect = false
        )
    }

    private fun playViaOnlineYouTubePlayer(track: TrackEntity) {
        isPlayingOnline = true
        isPlayingDirectOnline = false
        currentOnlineTrack = track
        currentTrackId = track.id

        com.akshay.musicplayer.media.service.MediaSessionBridge.isOnlinePlaying = true
        com.akshay.musicplayer.media.service.MediaSessionBridge.onlineDurationMs = track.duration.coerceAtLeast(0L)
        com.akshay.musicplayer.media.service.MediaSessionBridge.onlinePositionMs = 0L

        val videoId = onlineRepo.extractVideoId(track).ifBlank { track.filePath.removePrefix("online:") }
        Log.d("MUESO_SYNC", "Playing online track '${track.title}' via OnlineYouTubePlayerManager (videoId: $videoId)")
        ytPlayerManager.playVideo(videoId, 0f)

        _playbackState.value = PlaybackState(
            isPlaying = true,
            currentTrackId = track.id,
            currentPositionMs = 0L,
            durationMs = track.duration.coerceAtLeast(0L)
        )
        lastPositionTrackId = track.id
        lastValidPositionMs = 0L

        syncMediaSessionForOnlineTrack(track, isPlaying = true, positionMs = 0L)

        _activeAudioFormat.value = com.akshay.musicplayer.domain.models.ActiveAudioFormat(
            codec = "OPUS",
            bitDepth = 16,
            sampleRateHz = 48000,
            bitrateKbps = 160,
            isLossless = false,
            isHiRes = false,
            sourceName = "YouTube Music",
            audioOutputDevice = getActiveOutputDeviceName(),
            isBitPerfect = false
        )
    }

    private fun fallbackToOnlinePlayer(track: TrackEntity, videoId: String, startSeconds: Float = 0f) {
        isPlayingOnline = true
        isPlayingDirectOnline = false
        currentOnlineTrack = track
        currentTrackId = track.id

        // Pause ExoPlayer to release audio focus/track
        mediaController?.pause()

        val startPosMs = (startSeconds * 1000f).toLong()
        com.akshay.musicplayer.media.service.MediaSessionBridge.isOnlinePlaying = true
        com.akshay.musicplayer.media.service.MediaSessionBridge.onlineDurationMs = track.duration.coerceAtLeast(0L)
        com.akshay.musicplayer.media.service.MediaSessionBridge.onlinePositionMs = startPosMs

        Log.d("MUESO_SYNC", "fallbackToOnlinePlayer: playing online track '${track.title}' via OnlineYouTubePlayerManager at ${startSeconds}s (videoId: $videoId)")
        ytPlayerManager.playVideo(videoId, startSeconds)

        _playbackState.value = PlaybackState(
            isPlaying = true,
            currentTrackId = track.id,
            currentPositionMs = startPosMs,
            durationMs = track.duration.coerceAtLeast(0L)
        )

        syncMediaSessionForOnlineTrack(track, isPlaying = true, positionMs = startPosMs)
    }

    init {
        // Initialize the online YouTube player
        ytPlayerManager.initialize()

        ytPlayerManager.onStateChanged = { playing ->
            if (isPlayingOnline) {
                _playbackState.value = _playbackState.value.copy(
                    isPlaying = playing,
                    currentTrackId = currentTrackId
                )
                currentOnlineTrack?.let { track ->
                    syncMediaSessionForOnlineTrack(track, isPlaying = playing)
                }
            }
        }

        ytPlayerManager.onPositionUpdate = { posMs, durMs ->
            if (isPlayingOnline) {
                if (isWaitingForNetwork && posMs > pendingNetworkRetryPosMs) {
                    pendingNetworkRetryPosMs = posMs
                }
                com.akshay.musicplayer.media.service.MediaSessionBridge.onlinePositionMs = posMs
                if (durMs > 0) {
                    val wasDurationZero = com.akshay.musicplayer.media.service.MediaSessionBridge.onlineDurationMs <= 0L
                    com.akshay.musicplayer.media.service.MediaSessionBridge.onlineDurationMs = durMs
                    if (wasDurationZero) {
                        currentOnlineTrack?.let { track ->
                            currentOnlineTrack = track.copy(duration = durMs)
                            syncMediaSessionForOnlineTrack(currentOnlineTrack!!, isPlaying = ytPlayerManager.isPlaying, positionMs = posMs)
                        }
                    }
                }
                _playbackState.value = _playbackState.value.copy(
                    currentPositionMs = posMs,
                    durationMs = if (durMs > 0) durMs else _playbackState.value.durationMs
                )
            }
        }

        ytPlayerManager.onTrackEnded = {
            if (isPlayingOnline) {
                val endedTrackId = currentTrackId
                Log.d("MUESO_SYNC", "YouTubePlayer onTrackEnded -> advancing to next track (endedTrackId=$endedTrackId)")
                scope.launch { _mediaEvents.emit(PlayerEvent.TrackEnded) }

                if (com.akshay.musicplayer.media.service.MediaSessionBridge.shouldStopAfterTrack?.invoke(currentTrackId) == true) {
                    Log.i("MUESO_SLEEP", "Sleep timer after song triggered in YouTubePlayer onTrackEnded for trackId=$currentTrackId. Pausing.")
                    pause()
                } else {
                    pendingTrackEndedRunnable?.let { mainHandler.removeCallbacks(it) }
                    val r = Runnable {
                        if (isPlayingOnline) {
                            if (getRepeatMode() == Player.REPEAT_MODE_ONE) {
                                Log.i("MUESO_REPEAT", "REPEAT_MODE_ONE active: replaying current online track index $currentQueueIndex")
                                seekToIndex(currentQueueIndex)
                            } else if (currentTrackId == endedTrackId && !ytPlayerManager.isPlaying) {
                                Log.i("MUESO_SYNC", "Executing autonomous queue progression from YouTubePlayer onTrackEnded...")
                                seekToNext()
                            }
                        }
                    }
                    pendingTrackEndedRunnable = r
                    mainHandler.postDelayed(r, if (getRepeatMode() == Player.REPEAT_MODE_ONE) 300L else 600L)
                }
            }
        }

        ytPlayerManager.onError = { errName ->
            if (isPlayingOnline) {
                Log.w("MUESO_SYNC", "YouTubePlayer onError: $errName")
                handleOnlineTrackError(errName)
            }
        }

        ytPlayerManager.onNetworkError = { vid, posSec ->
            if (isPlayingOnline) {
                val track = currentOnlineTrack ?: tracksQueue.getOrNull(currentQueueIndex)
                if (track != null) {
                    handleOnlineTrackNetworkError(track, (posSec * 1000).toLong())
                }
            }
        }

        com.akshay.musicplayer.data.remote.NetworkMonitor.addOnNetworkRestoredListener(networkRestoredListener)

        com.akshay.musicplayer.media.service.MediaSessionBridge.onNextRequested = {
            mainHandler.post { seekToNext() }
        }
        com.akshay.musicplayer.media.service.MediaSessionBridge.onPreviousRequested = {
            mainHandler.post { seekToPrevious() }
        }
        com.akshay.musicplayer.media.service.MediaSessionBridge.onPlayRequested = {
            mainHandler.post {
                if (isWaitingForNetwork) {
                    if (com.akshay.musicplayer.data.remote.NetworkMonitor.isConnected()) {
                        retryPendingNetworkTrack()
                    } else {
                        try {
                            android.widget.Toast.makeText(
                                context,
                                "Waiting for network connection...",
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        } catch (_: Exception) {}
                    }
                    return@post
                }
                if (isPlayingOnline) {
                    ytPlayerManager.play()
                }
            }
        }
        com.akshay.musicplayer.media.service.MediaSessionBridge.onPauseRequested = {
            mainHandler.post {
                pause()
            }
        }
        com.akshay.musicplayer.media.service.MediaSessionBridge.hasNextItem = {
            val mode = getRepeatMode()
            if (mode == Player.REPEAT_MODE_ALL) {
                tracksQueue.isNotEmpty()
            } else {
                currentQueueIndex < tracksQueue.size - 1
            }
        }
        com.akshay.musicplayer.media.service.MediaSessionBridge.hasPreviousItem = {
            val mode = getRepeatMode()
            if (mode == Player.REPEAT_MODE_ALL) {
                tracksQueue.isNotEmpty()
            } else {
                currentQueueIndex > 0
            }
        }
        com.akshay.musicplayer.media.service.MediaSessionBridge.onSeekRequested = { seekMs ->
            mainHandler.post {
                seekTo(seekMs)
            }
        }

        try {
            val noisyFilter = IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
            ContextCompat.registerReceiver(
                context,
                noisyReceiver,
                noisyFilter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            isNoisyReceiverRegistered = true
            Log.d("ExoPlayerController", "Successfully registered audio becoming noisy receiver")
        } catch (e: Exception) {
            Log.w("ExoPlayerController", "Failed to register audio becoming noisy receiver", e)
        }

        try {
            val btFilter = IntentFilter(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
            ContextCompat.registerReceiver(
                context,
                noisyReceiver,
                btFilter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            Log.d("ExoPlayerController", "Successfully registered bluetooth connection receiver")
        } catch (e: Exception) {
            Log.w("ExoPlayerController", "Bluetooth receiver registration skipped (requires BLUETOOTH_CONNECT on Android 12+)", e)
        }

        val sessionToken = SessionToken(context, ComponentName(context, MusicPlayerService::class.java))
        mediaControllerFuture = MediaController.Builder(context, sessionToken).buildAsync()
        mediaControllerFuture?.addListener({
            try {
                mediaController = mediaControllerFuture?.get()
                mediaController?.addListener(listener)
                pendingRestore?.invoke()
                pendingRestore = null
                if (!isRestoring && !isPlayingOnline) {
                    updatePlaybackState()
                }
            } catch (e: Exception) {
                Log.e("ExoPlayerController", "Failed to connect to MediaController: ${e.message}", e)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private fun notifyQueueOrCommandsChanged() {
        com.akshay.musicplayer.media.service.MediaSessionBridge.onQueueOrCommandsChanged?.invoke()
    }

    private fun handlePositionUpdates(isPlaying: Boolean) {
        positionUpdateJob?.cancel()
        if (isPlaying && !isPlayingOnline) {
            positionUpdateJob = scope.launch {
                while (isActive) {
                    updatePlaybackState()
                    delay(150)
                }
            }
        }
    }

    private var lastTrackEndedTime: Long = 0L

    private fun handleTrackEnded() {
        val now = System.currentTimeMillis()
        if (now - lastTrackEndedTime < 1200L) {
            Log.d("MUESO_SYNC", "Ignoring duplicate rapid handleTrackEnded within 1.2s")
            return
        }
        lastTrackEndedTime = now
        val endedTrackId = currentTrackId
        Log.i("MUESO_SYNC", "ExoPlayer reached STATE_ENDED on trackId=$endedTrackId (isDirectOnline=$isPlayingDirectOnline)")
        AppDiagnostics.logI("MUESO_PLAY", "Playback ended (trackId=$endedTrackId, directOnline=$isPlayingDirectOnline)")
        scope.launch { _mediaEvents.emit(PlayerEvent.TrackEnded) }

        if (com.akshay.musicplayer.media.service.MediaSessionBridge.shouldStopAfterTrack?.invoke(currentTrackId) == true) {
            Log.i("MUESO_SLEEP", "Sleep timer after song triggered in handleTrackEnded for trackId=$currentTrackId. Pausing.")
            pause()
            return
        }

        if (isCrossfading) {
            Log.i("MUESO_CROSSFADE", "Track ended during active crossfade; completing handoff to trackId=$crossfadeTargetTrackId")
            completeCrossfadeHandoff()
            return
        }

        if (isPlayingDirectOnline) {
            com.akshay.musicplayer.media.service.MediaSessionBridge.isTransitioningOrBuffering = true
            pendingTrackEndedRunnable?.let { mainHandler.removeCallbacks(it) }
            pendingTrackEndedRunnable = null
            if (getRepeatMode() == Player.REPEAT_MODE_ONE) {
                Log.i("MUESO_REPEAT", "REPEAT_MODE_ONE active: replaying current online track index $currentQueueIndex")
                seekToIndex(currentQueueIndex)
            } else if (currentTrackId == endedTrackId && mediaController?.isPlaying == false) {
                Log.i("MUESO_SYNC", "Executing immediate queue progression for next track without dropping foreground...")
                seekToNext()
            }
        }
    }

    private fun maybePrefetchNextOnlineTrack(curPos: Long, dur: Long, isBuffering: Boolean) {
        if (!isPlayingDirectOnline || isPlayingOnline || isBuffering) return
        if (getRepeatMode() == Player.REPEAT_MODE_ONE) return
        if (dur <= 10_000L) return
        val prefs = context.getSharedPreferences("mueso_prefs", Context.MODE_PRIVATE)
        val crossfadeLeadMs = if (prefs.getBoolean("crossfade_enabled", false)) {
            prefs.getInt("crossfade_seconds", 5).coerceIn(1, 12) * 1000L + 15_000L
        } else {
            0L
        }
        val prefetchWindowMs = maxOf(30_000L, crossfadeLeadMs)
        val isNearEnd = curPos >= (dur - prefetchWindowMs) || curPos >= (dur * 0.85).toLong()
        if (!isNearEnd) return
        if (!com.akshay.musicplayer.data.remote.NetworkMonitor.isConnected()) return

        val nextIndex = when {
            currentQueueIndex + 1 in tracksQueue.indices -> currentQueueIndex + 1
            getRepeatMode() == Player.REPEAT_MODE_ALL && tracksQueue.size > 1 -> 0
            else -> return
        }
        val nextTrack = tracksQueue[nextIndex]
        if (!isOnlineTrack(nextTrack) || stagedNextTrackId == nextTrack.id) return
        if (nearEndPrefetchJob?.isActive == true) return

        val vid = onlineRepo.extractVideoId(nextTrack).ifBlank { nextTrack.filePath.removePrefix("online:") }
        if (vid.isBlank() || vid.length != 11) return

        nearEndPrefetchJob = scope.launch(Dispatchers.IO) {
            val streamUrl = onlineRepo.resolveStreamUrl(vid, context)
            if (streamUrl.isNotBlank() && streamUrl.startsWith("http")) {
                withContext(Dispatchers.Main) {
                    prepareNextOnlineTrack(nextIndex, nextTrack, streamUrl)
                }
            }
        }
    }

    @Volatile
    private var lastKnownExoPlaybackState: Int = Player.STATE_IDLE

    override fun getPlaybackStateName(): String {
        if (_playbackState.value.isBuffering) return "BUFFERING"
        if (isPlayingOnline) {
            return if (_playbackState.value.isPlaying) "READY" else "IDLE"
        }
        return when (lastKnownExoPlaybackState) {
            Player.STATE_IDLE -> "IDLE"
            Player.STATE_BUFFERING -> "BUFFERING"
            Player.STATE_READY -> "READY"
            Player.STATE_ENDED -> "ENDED"
            else -> "IDLE"
        }
    }

    private fun updatePlaybackState() {
        if (isPlayingOnline) return
        if (onlineResolutionJob?.isActive == true) return

        val controller = mediaController
        if (controller != null) {
            lastKnownExoPlaybackState = controller.playbackState
            val controllerMediaItemId = controller.currentMediaItem?.mediaId?.toLongOrNull()
            val isCurrentTrackItem = controllerMediaItemId == currentTrackId
            val curPos = controller.currentPosition
            val effectivePos = if (isCurrentTrackItem) {
                if (curPos > 0L) curPos else lastValidPositionMs
            } else 0L
            if (isCurrentTrackItem && curPos > 0L) {
                lastValidPositionMs = curPos
            }
            val playerDur = controller.duration
            val trackDur = currentOnlineTrack?.duration ?: tracksQueue.find { it.id == currentTrackId }?.duration ?: _playbackState.value.durationMs
            val dur = if (isCurrentTrackItem && playerDur > 0L) playerDur else trackDur.coerceAtLeast(0L)
            val isPlayingEffective = (controller.playWhenReady && controller.playbackState != Player.STATE_ENDED) || controller.isPlaying
            val isBuffering = controller.playbackState == Player.STATE_BUFFERING
            _playbackState.value = PlaybackState(
                isPlaying = isPlayingEffective,
                currentTrackId = currentTrackId,
                currentPositionMs = effectivePos,
                durationMs = dur,
                isBuffering = isBuffering
            )
            if (dur > 0L && currentOnlineTrack != null && currentOnlineTrack?.id == currentTrackId && currentOnlineTrack?.duration != dur) {
                currentOnlineTrack = currentOnlineTrack?.copy(duration = dur)
            }
            if (isCurrentTrackItem) {
                maybePrefetchNextOnlineTrack(effectivePos, dur, isBuffering)
            }
            applyCrossfadeIfEnabled(controller, curPos, dur)
        }
    }

    private fun getOrCreateStandbyPlayer(): ExoPlayer {
        standbyPlayer?.let { return it }
        val okHttpClient = okhttp3.OkHttpClient.Builder()
            .connectTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(20, java.util.concurrent.TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .addInterceptor { chain ->
                val req = chain.request()
                val urlStr = req.url.toString()
                val builder = req.newBuilder()
                if (urlStr.contains("googlevideo.com")) {
                    val isMobile = urlStr.contains("c=IOS") || urlStr.contains("c=ANDROID") || (!urlStr.contains("c=WEB") && !urlStr.contains("c=TVHTML5"))
                    val ua = when {
                        urlStr.contains("c=IOS") -> "com.google.ios.youtube/20.11.6 (iPhone10,4; U; CPU iOS 16_7_7 like Mac OS X)"
                        urlStr.contains("c=ANDROID") -> "com.google.android.youtube/21.03.36(Linux; U; Android 16; en_US; SM-S908E Build/TP1A.220624.014) gzip"
                        else -> "com.google.ios.youtube/20.11.6 (iPhone10,4; U; CPU iOS 16_7_7 like Mac OS X)"
                    }
                    builder.header("User-Agent", ua)
                    if (isMobile) {
                        builder.removeHeader("Origin")
                        builder.removeHeader("Referer")
                    }
                    if (req.header("Range") == null) {
                        builder.header("Range", "bytes=0-")
                    }
                }
                chain.proceed(builder.build())
            }
            .build()

        val httpFactory = OkHttpDataSource.Factory(okHttpClient)
        val cacheFactory = CacheDataSource.Factory()
            .setCache(MediaCacheManager.getCache(context))
            .setUpstreamDataSourceFactory(httpFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
        val dataSourceFactory = DefaultDataSource.Factory(context, cacheFactory)
        val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory, ClearDrmExtractorsFactory())
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(15_000, 60_000, 500, 1_500)
            .setPrioritizeTimeOverSizeThresholds(false)
            .build()
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        return ExoPlayer.Builder(context)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            // Crucial: handleAudioFocus = false so standby never steals focus from MusicPlayerService
            .setAudioAttributes(audioAttributes, false)
            .build()
            .also { player ->
                player.addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        standbyReady = (playbackState == Player.STATE_READY)
                    }

                    override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                        Log.w("MUESO_CROSSFADE", "Standby player error (${error.errorCodeName}); falling back to normal transition")
                        AppDiagnostics.logW("MUESO_CROSSFADE", "Standby player error [${error.errorCodeName}/${error.errorCode}]", error)
                        cancelCrossfade(releasePlayer = false)
                    }
                })
                standbyPlayer = player
            }
    }

    private fun releaseStandbyPlayer() {
        standbyPlayer?.let { player ->
            try {
                player.stop()
                player.clearMediaItems()
                player.release()
            } catch (e: Exception) {
                Log.w("MUESO_CROSSFADE", "Error releasing standby player", e)
            }
        }
        standbyPlayer = null
        standbyArmedTrackId = null
        standbyArmedQueueIndex = -1
        standbyArmedUri = null
        standbyReady = false
    }

    private fun cancelCrossfade(releasePlayer: Boolean = false) {
        crossfadeJob?.cancel()
        crossfadeJob = null
        val wasActive = isCrossfading || isCrossfadeHandingOff
        isCrossfading = false
        isCrossfadeHandingOff = false
        crossfadeTargetTrackId = null
        crossfadeTargetQueueIndex = -1
        crossfadeOverlapMs = 0L

        if (releasePlayer) {
            releaseStandbyPlayer()
        } else {
            standbyPlayer?.let { player ->
                try {
                    player.pause()
                    player.stop()
                    player.clearMediaItems()
                    player.volume = 0f
                } catch (_: Exception) {}
            }
            standbyArmedTrackId = null
            standbyArmedQueueIndex = -1
            standbyArmedUri = null
            standbyReady = false
        }

        if (wasActive) {
            mediaController?.let { controller ->
                if (controller.volume < 1.0f) controller.volume = 1.0f
            }
        }
    }

    private fun resolveNextCrossfadeCandidate(controller: MediaController): Triple<Int, TrackEntity, MediaItem>? {
        if (getRepeatMode() == Player.REPEAT_MODE_ONE) return null

        if (isPlayingDirectOnline) {
            val nextQueueIdx = when {
                currentQueueIndex + 1 in tracksQueue.indices -> currentQueueIndex + 1
                getRepeatMode() == Player.REPEAT_MODE_ALL && tracksQueue.size > 1 -> 0
                else -> return null
            }
            val nextTrack = tracksQueue[nextQueueIdx]
            if (nextTrack.id == currentTrackId) return null
            val curIdx = controller.currentMediaItemIndex
            val stagedIdx = curIdx + 1
            if (stagedIdx !in 1 until controller.mediaItemCount) return null
            val stagedItem = controller.getMediaItemAt(stagedIdx)
            if (stagedItem.mediaId != nextTrack.id.toString()) return null
            return Triple(nextQueueIdx, nextTrack, stagedItem)
        } else {
            val nextControllerIdx = controller.nextMediaItemIndex
            if (nextControllerIdx == C.INDEX_UNSET || nextControllerIdx !in 0 until controller.mediaItemCount) return null
            val nextItem = controller.getMediaItemAt(nextControllerIdx)
            val nextId = nextItem.mediaId.toLongOrNull() ?: return null
            if (nextId == currentTrackId) return null
            val nextQueueIdx = tracksQueue.indexOfFirst { it.id == nextId }
            if (nextQueueIdx !in tracksQueue.indices) return null
            val nextTrack = tracksQueue[nextQueueIdx]
            // Local ExoPlayer queue uses silence placeholders for online tracks; don't crossfade into silence
            if (isOnlineTrack(nextTrack)) return null
            return Triple(nextQueueIdx, nextTrack, nextItem)
        }
    }

    private fun armStandbyForNextTrack(nextQueueIdx: Int, nextTrack: TrackEntity, mediaItem: MediaItem) {
        val uriStr = mediaItem.localConfiguration?.uri?.toString() ?: return
        if (standbyArmedTrackId == nextTrack.id && standbyArmedUri == uriStr && standbyPlayer != null) {
            return
        }
        val player = getOrCreateStandbyPlayer()
        standbyReady = false
        standbyArmedTrackId = nextTrack.id
        standbyArmedQueueIndex = nextQueueIdx
        standbyArmedUri = uriStr
        player.playWhenReady = false
        player.volume = 0f
        player.setMediaItem(mediaItem, 0L)
        player.prepare()
        Log.d("MUESO_CROSSFADE", "Armed standby player for '${nextTrack.title}' (index=$nextQueueIdx)")
    }

    private fun startCrossfade(
        controller: MediaController,
        nextTrack: TrackEntity,
        nextQueueIdx: Int,
        fadeMs: Long,
        remainingMs: Long
    ) {
        val standby = standbyPlayer ?: return
        val standbyDur = standby.duration
        val overlapMs = minOf(
            fadeMs,
            remainingMs,
            standbyDur.takeIf { it > 0L }?.div(3) ?: fadeMs
        ).coerceAtLeast(CROSSFADE_MIN_OVERLAP_MS)

        isCrossfading = true
        crossfadeTargetTrackId = nextTrack.id
        crossfadeTargetQueueIndex = nextQueueIdx
        crossfadeOverlapMs = overlapMs

        standby.volume = 0f
        standby.play()
        Log.i("MUESO_CROSSFADE", "Starting ${overlapMs}ms equal-power crossfade into '${nextTrack.title}'")

        crossfadeJob?.cancel()
        crossfadeJob = scope.launch(Dispatchers.Main) {
            while (isActive && isCrossfading) {
                val activeController = mediaController ?: break
                val activeStandby = standbyPlayer ?: break

                if (activeController.playbackState == Player.STATE_ENDED) {
                    completeCrossfadeHandoff()
                    break
                }

                if (!activeController.playWhenReady) {
                    if (activeStandby.isPlaying) activeStandby.pause()
                    delay(CROSSFADE_TICK_MS)
                    continue
                } else if (!activeStandby.isPlaying && activeStandby.playbackState == Player.STATE_READY) {
                    activeStandby.play()
                }

                val standbyPos = activeStandby.currentPosition.coerceAtLeast(0L)
                val progress = (standbyPos.toFloat() / overlapMs.toFloat()).coerceIn(0f, 1f)
                val outGain = cos(progress * CROSSFADE_HALF_PI)
                val inGain = sin(progress * CROSSFADE_HALF_PI)
                val sum = outGain + inGain
                val headroom = if (sum <= 1f) 1f else 1f / sum

                activeController.volume = (outGain * headroom).coerceIn(0f, 1f)
                activeStandby.volume = (inGain * headroom).coerceIn(0f, 1f)

                if (progress >= 1f) {
                    completeCrossfadeHandoff()
                    break
                }
                delay(CROSSFADE_TICK_MS)
            }
        }
    }

    private fun completeCrossfadeHandoff() {
        if (!isCrossfading || isCrossfadeHandingOff) return
        val controller = mediaController
        val standby = standbyPlayer
        val targetId = crossfadeTargetTrackId
        val targetQueueIdx = crossfadeTargetQueueIndex

        if (controller == null || standby == null || targetId == null || targetQueueIdx !in tracksQueue.indices) {
            cancelCrossfade(releasePlayer = false)
            return
        }

        isCrossfading = false
        isCrossfadeHandingOff = true
        val handOffPos = standby.currentPosition.coerceAtLeast(0L)
        val targetTrack = tracksQueue[targetQueueIdx]

        val controllerTargetIdx = if (isPlayingDirectOnline) {
            val idx = controller.currentMediaItemIndex + 1
            if (idx in 1 until controller.mediaItemCount && controller.getMediaItemAt(idx).mediaId == targetId.toString()) idx else -1
        } else {
            val nextIdx = controller.nextMediaItemIndex
            if (nextIdx != C.INDEX_UNSET && nextIdx in 0 until controller.mediaItemCount && controller.getMediaItemAt(nextIdx).mediaId == targetId.toString()) {
                nextIdx
            } else if (targetQueueIdx in 0 until controller.mediaItemCount && controller.getMediaItemAt(targetQueueIdx).mediaId == targetId.toString()) {
                targetQueueIdx
            } else {
                -1
            }
        }

        if (controllerTargetIdx == -1) {
            Log.w("MUESO_CROSSFADE", "Handoff target not found in MediaController; cancelling crossfade")
            cancelCrossfade(releasePlayer = false)
            return
        }

        currentQueueIndex = targetQueueIdx
        currentTrackId = targetId
        lastPositionTrackId = targetId
        lastValidPositionMs = handOffPos
        pendingNetworkRetryPosMs = 0L
        if (isPlayingDirectOnline) {
            stagedNextTrackId = null
            trackErrorRetryCount = 0
            lastErrorTrackId = null
            currentOnlineTrack = targetTrack
            controller.getMediaItemAt(controllerTargetIdx).localConfiguration?.uri?.toString()?.let { uriStr ->
                updateActiveAudioFormatForDirectStream(uriStr)
            }
        }

        controller.volume = 1f
        controller.seekTo(controllerTargetIdx, handOffPos)
        controller.play()

        updateArtworkForCurrentTrack(targetTrack)
        notifyQueueOrCommandsChanged()
        updatePlaybackState()

        scope.launch(Dispatchers.Main) {
            // Keep standby audible briefly until MediaController reaches READY at handOffPos
            var waited = 0L
            while (waited < 160L && isCrossfadeHandingOff) {
                if (controller.playbackState == Player.STATE_READY && controller.isPlaying) break
                delay(20L)
                waited += 20L
            }
            if (isCrossfadeHandingOff) {
                isCrossfadeHandingOff = false
                crossfadeTargetTrackId = null
                crossfadeTargetQueueIndex = -1
                crossfadeOverlapMs = 0L
                standby.pause()
                standby.stop()
                standby.clearMediaItems()
                standby.volume = 0f
                standbyArmedTrackId = null
                standbyArmedQueueIndex = -1
                standbyArmedUri = null
                standbyReady = false
                Log.i("MUESO_CROSSFADE", "Crossfade handoff complete at ${handOffPos}ms for '${targetTrack.title}'")
            }
        }
    }

    private fun applyCrossfadeIfEnabled(controller: MediaController, curPos: Long, dur: Long) {
        if (isCrossfading || isCrossfadeHandingOff) return

        val prefs = context.getSharedPreferences("mueso_prefs", Context.MODE_PRIVATE)
        val crossfadeEnabled = prefs.getBoolean("crossfade_enabled", false)
        val isBitPerfect = prefs.getBoolean("bit_perfect_mode", false)
        if (!crossfadeEnabled || isBitPerfect || isPlayingOnline) {
            if (standbyPlayer != null) cancelCrossfade(releasePlayer = true)
            if (controller.volume < 1.0f) controller.volume = 1.0f
            return
        }

        if (dur <= 0L || !controller.isPlaying || getRepeatMode() == Player.REPEAT_MODE_ONE) {
            if (controller.volume < 1.0f) controller.volume = 1.0f
            return
        }

        val crossfadeSec = prefs.getInt("crossfade_seconds", 5).coerceIn(1, 12)
        val fadeMs = minOf(crossfadeSec * 1000L, dur / 3)
        if (fadeMs < CROSSFADE_MIN_OVERLAP_MS) {
            if (controller.volume < 1.0f) controller.volume = 1.0f
            return
        }

        val remainingMs = dur - curPos
        if (remainingMs <= 0L) return

        val candidate = resolveNextCrossfadeCandidate(controller)
        if (candidate == null) {
            if (standbyArmedTrackId != null) cancelCrossfade(releasePlayer = false)
            if (controller.volume < 1.0f) controller.volume = 1.0f
            return
        }

        val (nextQueueIdx, nextTrack, nextMediaItem) = candidate
        if (remainingMs <= fadeMs + CROSSFADE_ARM_LEAD_MS) {
            armStandbyForNextTrack(nextQueueIdx, nextTrack, nextMediaItem)
        }

        if (remainingMs in CROSSFADE_MIN_OVERLAP_MS..fadeMs &&
            standbyArmedTrackId == nextTrack.id &&
            standbyReady
        ) {
            startCrossfade(controller, nextTrack, nextQueueIdx, fadeMs, remainingMs)
        } else if (controller.volume < 1.0f) {
            controller.volume = 1.0f
        }
    }

    override fun setPlaylistAndPlay(tracks: List<TrackEntity>, startIndex: Int) {
        if (tracks.isEmpty()) return
        cancelCrossfade(releasePlayer = false)
        startServiceIfForeground()
        fallbackJob?.cancel()
        trackErrorRetryCount = 0
        lastErrorTrackId = null
        val safeIndex = startIndex.coerceIn(0, tracks.size - 1)
        tracksQueue = tracks
        currentQueueIndex = safeIndex
        notifyQueueOrCommandsChanged()
        mediaController?.pause()
        mediaController?.clearMediaItems()
        val track = tracks[safeIndex]
        currentTrackId = track.id
        lastPositionTrackId = track.id
        lastValidPositionMs = 0L
        pendingNetworkRetryPosMs = 0L
        Log.d("MUESO_SYNC", "ExoPlayer setPlaylistAndPlay: starting at index=$safeIndex, trackId=$currentTrackId, path=${track.filePath.take(30)}")

        val isOnline = isOnlineTrack(track)
        AppDiagnostics.logI("MUESO_PLAY", "Playback started (${if (isOnline) "online" else "local"}, queueSize=${tracks.size}, index=$safeIndex)")
        if (isOnline) {
            val isNetDown = !com.akshay.musicplayer.data.remote.NetworkMonitor.isConnected()
            if (isNetDown) {
                Log.w("MUESO_NET", "setPlaylistAndPlay: online track '${track.title}' requested while offline. Staging for network restoration.")
                currentOnlineTrack = track
                currentTrackId = track.id
                handleOnlineTrackNetworkError(track, 0L)
                return
            }

            com.akshay.musicplayer.media.service.MediaSessionBridge.isTransitioningOrBuffering = true

            _playbackState.value = PlaybackState(
                isPlaying = true,
                currentTrackId = track.id,
                currentPositionMs = 0L,
                durationMs = track.duration.coerceAtLeast(0L),
                isBuffering = true
            )
            updateArtworkForCurrentTrack(track)

            onlineResolutionJob?.cancel()
            onlineResolutionJob = scope.launch(Dispatchers.IO) {
                try {
                    val videoId = onlineRepo.extractVideoId(track).ifBlank { track.filePath.removePrefix("online:") }
                    val streamUrl = if (videoId.isNotBlank()) onlineRepo.resolveStreamUrl(videoId, context) else ""
                    withContext(Dispatchers.Main) {
                        if (currentTrackId == track.id) {
                            if (streamUrl.isNotBlank() && streamUrl.startsWith("http")) {
                                Log.i("MUESO_STREAM", "Playing '${track.title}' via direct YouTube audio stream in ExoPlayer (videoId=$videoId)")
                                playDirectOnlineStreamInExoPlayer(track, streamUrl)
                            } else {
                                if (!com.akshay.musicplayer.data.remote.NetworkMonitor.isConnected()) {
                                    Log.w("MUESO_STREAM", "Direct stream resolution failed while network offline for '${track.title}'. Waiting for network recovery.")
                                    handleOnlineTrackNetworkError(track, 0L)
                                } else {
                                    Log.w("MUESO_STREAM", "Direct stream resolution failed for '${track.title}'. Falling back to YouTube web player.")
                                    AppDiagnostics.logW("MUESO_STREAM", "Direct stream resolve failed for $videoId; falling back to web player")
                                    playViaOnlineYouTubePlayer(track)
                                }
                            }
                        }
                    }
                } finally {
                    withContext(NonCancellable + Dispatchers.Main) {
                        com.akshay.musicplayer.media.service.MediaSessionBridge.isTransitioningOrBuffering = false
                    }
                }
            }
            return
        }

        // Local or direct HTTP track -> ExoPlayer
        isPlayingOnline = false
        isPlayingDirectOnline = false
        currentOnlineTrack = null
        com.akshay.musicplayer.media.service.MediaSessionBridge.isOnlinePlaying = false
        com.akshay.musicplayer.media.service.MediaSessionBridge.onlineDurationMs = 0L
        com.akshay.musicplayer.media.service.MediaSessionBridge.onlinePositionMs = 0L
        com.akshay.musicplayer.media.service.MediaSessionBridge.onSeekRequested = null
        ytPlayerManager.pause()
        mediaController?.volume = 1f

        val ext = track.filePath.substringAfterLast(".", "").uppercase()
        val isFlac = ext == "FLAC"
        val isWav = ext == "WAV"
        val isBitPerfect = context.getSharedPreferences("mueso_prefs", Context.MODE_PRIVATE).getBoolean("bit_perfect_mode", false)
        _activeAudioFormat.value = com.akshay.musicplayer.domain.models.ActiveAudioFormat(
            codec = if (ext.isNotBlank()) ext else "MP3",
            bitDepth = if (isFlac || isWav) 24 else 16,
            sampleRateHz = 44100,
            bitrateKbps = if (isFlac) 1411 else 320,
            isLossless = isFlac || isWav,
            isHiRes = isFlac,
            sourceName = "Local Storage",
            audioOutputDevice = getActiveOutputDeviceName(),
            isBitPerfect = isBitPerfect
        )

        val silenceUri = Uri.parse("android.resource://${context.packageName}/${com.akshay.musicplayer.R.raw.silence}")
        val mediaItems = tracks.map { t ->
            val metadata = MediaMetadata.Builder()
                .setTitle(t.title)
                .setArtist(t.artist)
                .setAlbumTitle(t.album)
                .setArtworkUri(getBestArtworkUri(t))
                .setIsPlayable(true)
                .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                .build()

            val uri = if (isOnlineTrack(t)) silenceUri else Uri.parse(t.filePath)

            MediaItem.Builder()
                .setMediaId(t.id.toString())
                .setUri(uri)
                .setMediaMetadata(metadata)
                .build()
        }

        val action: () -> Unit = {
            mediaController?.let { controller ->
                controller.repeatMode = currentRepeatMode
                controller.setMediaItems(mediaItems, safeIndex, 0L)
                controller.prepare()
                controller.play()

                _playbackState.value = PlaybackState(
                    isPlaying = true,
                    currentTrackId = tracks[safeIndex].id,
                    currentPositionMs = 0L,
                    durationMs = if (controller.duration > 0) controller.duration else tracks[safeIndex].duration.coerceAtLeast(0L)
                )

                updateArtworkForCurrentTrack(tracks[safeIndex])
            }
        }

        if (mediaController != null) {
            action()
        } else {
            pendingRestore = action
        }
    }

    override fun restoreQueue(tracks: List<TrackEntity>, startIndex: Int, startPositionMs: Long) {
        if (tracks.isEmpty()) return
        cancelCrossfade(releasePlayer = false)
        val track = tracks.getOrNull(startIndex) ?: return
        val isSameTrackAlreadyRestored = currentTrackId == track.id && (isPlayingDirectOnline || isPlayingOnline || isRestoringOnlineTrack)
        tracksQueue = tracks
        currentQueueIndex = startIndex
        notifyQueueOrCommandsChanged()

        if (isSameTrackAlreadyRestored) {
            Log.d("MUESO_RESTORE", "restoreQueue: '${track.title}' is already active/restoring in ExoPlayer. Updating queue (${tracks.size} tracks) without re-resolving.")
            return
        }

        currentTrackId = track.id
        Log.d("MUESO_RESTORE", "ExoPlayerController.restoreQueue called: totalTracks=${tracks.size}, startIndex=$startIndex, startPositionMs=${startPositionMs}ms, trackId=${track.id}, trackTitle='${track.title}', path='${track.filePath}'")
        AppDiagnostics.logI("MUESO_RESTORE", "Queue restored (${tracks.size} tracks, startIndex=$startIndex, online=${isOnlineTrack(track)})")

        if (isOnlineTrack(track)) {
            // Stage initial playback state immediately so UI has track title, artist and duration
            _playbackState.value = PlaybackState(
                isPlaying = false,
                currentTrackId = track.id,
                currentPositionMs = startPositionMs,
                durationMs = track.duration.coerceAtLeast(0L)
            )

            isRestoringOnlineTrack = true
            pendingAutoPlayOnResolve = false
            scope.launch(Dispatchers.IO) {
                val videoId = onlineRepo.extractVideoId(track).ifBlank { track.filePath.removePrefix("online:") }
                val streamUrl = if (videoId.isNotBlank()) onlineRepo.resolveStreamUrl(videoId, context) else ""
                withContext(Dispatchers.Main) {
                    if (currentTrackId == track.id) {
                        val autoPlay = pendingAutoPlayOnResolve
                        isRestoringOnlineTrack = false
                        pendingAutoPlayOnResolve = false
                        if (streamUrl.isNotBlank() && streamUrl.startsWith("http")) {
                            Log.i("MUESO_RESTORE", "restoreQueue: Restoring '${track.title}' via direct YouTube audio stream at ${startPositionMs}ms (autoPlay=$autoPlay)")
                            playDirectOnlineStreamInExoPlayer(track, streamUrl, startPositionMs, autoPlay = autoPlay)
                        } else {
                            restoreViaOnlineYouTubePlayer(track, startPositionMs)
                            if (autoPlay) {
                                ytPlayerManager.play()
                            }
                        }
                    }
                }
            }
            return
        }

        isPlayingOnline = false
        isPlayingDirectOnline = false
        currentOnlineTrack = null
        com.akshay.musicplayer.media.service.MediaSessionBridge.isOnlinePlaying = false
        com.akshay.musicplayer.media.service.MediaSessionBridge.onlineDurationMs = 0L
        com.akshay.musicplayer.media.service.MediaSessionBridge.onlinePositionMs = 0L
        com.akshay.musicplayer.media.service.MediaSessionBridge.onSeekRequested = null
        ytPlayerManager.pause()
        mediaController?.volume = 1f

        val silenceUri = Uri.parse("android.resource://${context.packageName}/${com.akshay.musicplayer.R.raw.silence}")
        val mediaItems = tracks.map { t ->
            val metadata = MediaMetadata.Builder()
                .setTitle(t.title)
                .setArtist(t.artist)
                .setAlbumTitle(t.album)
                .setIsPlayable(true)
                .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                .setArtworkUri(getBestArtworkUri(t))
                .build()

            val uri = if (isOnlineTrack(t)) silenceUri else Uri.parse(t.filePath)

            MediaItem.Builder()
                .setMediaId(t.id.toString())
                .setUri(uri)
                .setMediaMetadata(metadata)
                .build()
        }

        val action: () -> Unit = {
            mediaController?.let { controller ->
                isRestoring = true
                Log.d("MUESO_RESTORE", "ExoPlayerController: applying ${mediaItems.size} items to mediaController at startIndex=$startIndex, pos=${startPositionMs}ms")
                controller.setMediaItems(mediaItems, startIndex, startPositionMs)
                controller.prepare()

                _playbackState.value = PlaybackState(
                    isPlaying = controller.isPlaying,
                    currentTrackId = track.id,
                    currentPositionMs = startPositionMs,
                    durationMs = if (controller.duration > 0) controller.duration else track.duration.coerceAtLeast(0L)
                )

                updateArtworkForCurrentTrack(track)

                scope.launch {
                    delay(3000)
                    if (isRestoring) {
                        isRestoring = false
                        updatePlaybackState()
                    }
                }
            }
        }

        if (mediaController != null) {
            action()
        } else {
            Log.d("MUESO_RESTORE", "ExoPlayerController: mediaController is null, queuing pendingRestore")
            pendingRestore = action
        }
    }

    override fun seekToNext() {
        val nextIndex = currentQueueIndex + 1
        if (nextIndex in tracksQueue.indices) {
            seekToIndex(nextIndex)
        } else if (getRepeatMode() == Player.REPEAT_MODE_ALL && tracksQueue.isNotEmpty()) {
            seekToIndex(0)
        } else {
            Log.d("MUESO_SYNC", "Reached end of playlist in seekToNext, pausing.")
            pause()
        }
    }

    override fun seekToPrevious() {
        val prevIndex = currentQueueIndex - 1
        if (prevIndex in tracksQueue.indices) {
            seekToIndex(prevIndex)
        } else if (getRepeatMode() == Player.REPEAT_MODE_ALL && tracksQueue.isNotEmpty()) {
            seekToIndex(tracksQueue.size - 1)
        }
    }

    override fun togglePlayPause() {
        if (isRestoringOnlineTrack) {
            pendingAutoPlayOnResolve = !pendingAutoPlayOnResolve
            _playbackState.value = _playbackState.value.copy(isPlaying = pendingAutoPlayOnResolve)
            return
        }
        if (onlineResolutionJob?.isActive == true) {
            // User toggled play/pause while stream is actively resolving in background
            val currentWantedState = _playbackState.value.isPlaying
            if (currentWantedState) {
                onlineResolutionJob?.cancel()
                mediaController?.pause()
                ytPlayerManager.pause()
                _playbackState.value = _playbackState.value.copy(isPlaying = false, isBuffering = false)
            } else {
                seekToIndex(currentQueueIndex)
            }
            return
        }
        if (isWaitingForNetwork) {
            val isCurrentlyPlayingOrWaiting = _playbackState.value.isPlaying
            if (isCurrentlyPlayingOrWaiting) {
                // User explicitly clicked pause while waiting/retrying on poor network
                networkRetryJob?.cancel()
                isWaitingForNetwork = false
                mediaController?.pause()
                ytPlayerManager.pause()
                _playbackState.value = _playbackState.value.copy(isPlaying = false, isBuffering = false)
            } else {
                // User wants to resume playback
                if (com.akshay.musicplayer.data.remote.NetworkMonitor.isConnected()) {
                    retryPendingNetworkTrack()
                } else {
                    try {
                        android.widget.Toast.makeText(
                            context,
                            "Waiting for network connection...",
                            android.widget.Toast.LENGTH_SHORT
                        ).show()
                    } catch (_: Exception) {}
                    if (networkRetryJob?.isActive != true) {
                        startPeriodicNetworkRetry()
                    }
                }
            }
            return
        }
        if (isPlayingOnline) {
            val isBrokenOrPaused = !_playbackState.value.isPlaying || !ytPlayerManager.isPlaying
            if (isBrokenOrPaused) {
                val curTrack = currentOnlineTrack ?: tracksQueue.getOrNull(currentQueueIndex)
                if (curTrack != null) {
                    val pos = maxOf(lastValidPositionMs, _playbackState.value.currentPositionMs, ytPlayerManager.currentPositionMs).coerceAtLeast(0L)
                    Log.i("MUESO_SYNC", "togglePlayPause: recovering from stuck/paused online web player for '${curTrack.title}' at ${pos}ms -> switching to direct ExoPlayer stream")
                    isPlayingOnline = false
                    ytPlayerManager.pause()
                    retryDirectPlaybackForTrack(curTrack, currentQueueIndex, pos)
                    return
                }
            }
            ytPlayerManager.togglePlayPause()
        } else {
            val controller = mediaController
            if (controller == null) {
                Log.w("MUESO_SYNC", "togglePlayPause: mediaController is null, waiting for connection...")
                mediaControllerFuture?.addListener({
                    togglePlayPause()
                }, ContextCompat.getMainExecutor(context))
                return
            }

            val isBufferingStalled = controller.playbackState == Player.STATE_BUFFERING && isPlayingDirectOnline
            val shouldPause = ((controller.playWhenReady && controller.playbackState != Player.STATE_ENDED && controller.playbackState != Player.STATE_IDLE) || controller.isPlaying)
            if (shouldPause) {
                bufferingWatchdogJob?.cancel()
                if (isCrossfading) standbyPlayer?.pause()
                controller.pause()
                _playbackState.value = _playbackState.value.copy(isPlaying = false, isBuffering = false)
            } else {
                val currentTrack = tracksQueue.getOrNull(currentQueueIndex)
                val isStaleOrEnded = controller.mediaItemCount == 0 ||
                        controller.playbackState == Player.STATE_ENDED ||
                        controller.playbackState == Player.STATE_IDLE ||
                        isBufferingStalled ||
                        (currentTrack != null && isOnlineTrack(currentTrack) && !isPlayingDirectOnline)

                if (isStaleOrEnded && tracksQueue.isNotEmpty()) {
                    val curTrack = currentTrack ?: tracksQueue[currentQueueIndex.coerceIn(tracksQueue.indices)]
                    val resumePos = maxOf(lastValidPositionMs, _playbackState.value.currentPositionMs, controller.currentPosition).coerceAtLeast(0L)
                    if (isBufferingStalled) {
                        Log.i("MUESO_SYNC", "ExoPlayer togglePlayPause: refreshing stalled buffering direct stream for '${curTrack.title}' at ${resumePos}ms")
                        retryDirectPlaybackForTrack(curTrack, currentQueueIndex, resumePos)
                    } else {
                        Log.d("MUESO_SYNC", "ExoPlayer togglePlayPause: starting/reloading track at index $currentQueueIndex")
                        setPlaylistAndPlay(tracksQueue, currentQueueIndex.coerceIn(tracksQueue.indices))
                    }
                } else {
                    if (isCrossfading) standbyPlayer?.play()
                    controller.play()
                    _playbackState.value = _playbackState.value.copy(isPlaying = true)
                }
            }
        }
    }

    override fun pause() {
        bufferingWatchdogJob?.cancel()
        if (isCrossfading) {
            standbyPlayer?.pause()
        } else if (isCrossfadeHandingOff) {
            cancelCrossfade(releasePlayer = false)
        }
        com.akshay.musicplayer.media.service.MediaSessionBridge.isTransitioningOrBuffering = false
        pendingTrackEndedRunnable?.let {
            mainHandler.removeCallbacks(it)
            pendingTrackEndedRunnable = null
        }
        networkRetryJob?.cancel()
        onlineResolutionJob?.cancel()
        isWaitingForNetwork = false
        ytPlayerManager.pause()
        mediaController?.pause()
        _playbackState.value = _playbackState.value.copy(isPlaying = false, isBuffering = false)
        if (isPlayingOnline) {
            currentOnlineTrack?.let { syncMediaSessionForOnlineTrack(it, isPlaying = false) }
        }
    }

    override fun seekTo(positionMs: Long) {
        cancelCrossfade(releasePlayer = false)
        if (isPlayingOnline) {
            com.akshay.musicplayer.media.service.MediaSessionBridge.onlinePositionMs = positionMs
            ytPlayerManager.seekTo(positionMs / 1000f)
            _playbackState.value = _playbackState.value.copy(currentPositionMs = positionMs)
        } else {
            lastValidPositionMs = positionMs
            _playbackState.value = _playbackState.value.copy(currentPositionMs = positionMs)
            mediaController?.seekTo(positionMs)
            if (isPlayingDirectOnline) {
                startBufferingWatchdog()
            }
        }
    }

    private var currentRepeatMode: Int = Player.REPEAT_MODE_OFF

    override fun setRepeatMode(mode: Int) {
        currentRepeatMode = mode
        if (!isPlayingOnline) {
            mediaController?.repeatMode = mode
        }
        if (mode == Player.REPEAT_MODE_ONE) {
            clearStagedNextMediaItems()
        }
        notifyQueueOrCommandsChanged()
    }

    override fun getRepeatMode(): Int {
        return currentRepeatMode
    }

    override fun setShuffleEnabled(enabled: Boolean) {
        mediaController?.shuffleModeEnabled = enabled
    }

    override fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        Log.d("MUESO_SYNC", "ExoPlayer moveQueueItem: from=$fromIndex, to=$toIndex")
        if (fromIndex in tracksQueue.indices && toIndex in tracksQueue.indices) {
            val mutable = tracksQueue.toMutableList()
            val item = mutable.removeAt(fromIndex)
            mutable.add(toIndex, item)
            tracksQueue = mutable
            if (fromIndex == currentQueueIndex) {
                currentQueueIndex = toIndex
            } else if (fromIndex < currentQueueIndex && toIndex >= currentQueueIndex) {
                currentQueueIndex--
            } else if (fromIndex > currentQueueIndex && toIndex <= currentQueueIndex) {
                currentQueueIndex++
            }
            notifyQueueOrCommandsChanged()
            clearStagedNextMediaItems()
        }
        if (!isOnlinePlaybackOrQueue() && !tracksQueue.any { isOnlineTrack(it) }) {
            mediaController?.let { controller ->
                if (fromIndex in 0 until controller.mediaItemCount && toIndex in 0 until controller.mediaItemCount) {
                    controller.moveMediaItem(fromIndex, toIndex)
                }
            }
        }
    }

    override fun removeQueueItem(index: Int) {
        removeQueueTrack(trackId = -1L, fallbackIndex = index)
    }

    override fun removeQueueTrack(trackId: Long, fallbackIndex: Int) {
        val resolvedIndex = if (trackId != -1L) {
            tracksQueue.indexOfFirst { it.id == trackId }.takeIf { it != -1 } ?: fallbackIndex
        } else {
            fallbackIndex
        }
        Log.d("MUESO_SYNC", "ExoPlayer removeQueueTrack: trackId=$trackId, resolvedIndex=$resolvedIndex")
        if (resolvedIndex in tracksQueue.indices) {
            val mutable = tracksQueue.toMutableList()
            mutable.removeAt(resolvedIndex)
            tracksQueue = mutable
            if (resolvedIndex < currentQueueIndex) {
                currentQueueIndex = (currentQueueIndex - 1).coerceAtLeast(0)
            }
            notifyQueueOrCommandsChanged()
            clearStagedNextMediaItems()
        }
        if (!isOnlinePlaybackOrQueue() && !tracksQueue.any { isOnlineTrack(it) }) {
            mediaController?.let { controller ->
                if (resolvedIndex in 0 until controller.mediaItemCount && resolvedIndex != controller.currentMediaItemIndex) {
                    controller.removeMediaItem(resolvedIndex)
                }
            }
        }
    }

    override fun seekToIndex(index: Int) {
        Log.d("MUESO_SYNC", "seekToIndex: index=$index")
        cancelCrossfade(releasePlayer = false)
        startServiceIfForeground()
        bufferingWatchdogJob?.cancel()
        fallbackJob?.cancel()
        networkRetryJob?.cancel()
        onlineResolutionJob?.cancel()
        nearEndPrefetchJob?.cancel()
        isWaitingForNetwork = false
        currentQueueIndex = index
        notifyQueueOrCommandsChanged()

        val track = tracksQueue.getOrNull(index)

        val controller = mediaController
        val nextStagedIdx = (controller?.currentMediaItemIndex ?: -1) + 1
        if (track != null && isPlayingDirectOnline && !isPlayingOnline && controller != null &&
            nextStagedIdx in 1 until controller.mediaItemCount &&
            controller.getMediaItemAt(nextStagedIdx).mediaId == track.id.toString()
        ) {
            Log.i("MUESO_STREAM", "seekToIndex: Fast-switching to pre-staged next online MediaItem '${track.title}' (index=$index)")
            val stagedItem = controller.getMediaItemAt(nextStagedIdx)
            stagedNextTrackId = null
            trackErrorRetryCount = 0
            lastErrorTrackId = null
            currentTrackId = track.id
            currentOnlineTrack = track
            lastPositionTrackId = track.id
            lastValidPositionMs = 0L
            pendingNetworkRetryPosMs = 0L
            stagedItem.localConfiguration?.uri?.toString()?.let { uriStr ->
                updateActiveAudioFormatForDirectStream(uriStr)
            }
            controller.seekToNextMediaItem()
            controller.play()
            com.akshay.musicplayer.media.service.MediaSessionBridge.isTransitioningOrBuffering = false
            updateArtworkForCurrentTrack(track)
            updatePlaybackState()
            return
        }

        stagedNextTrackId = null

        // Pause active playback to prevent audio bleed when manually skipping,
        // but avoid setting playWhenReady=false if ExoPlayer is already in STATE_ENDED
        // (which would cause MediaSessionService to drop foreground between songs).
        if (controller != null && controller.playbackState != Player.STATE_ENDED && controller.isPlaying) {
            controller.pause()
        }
        ytPlayerManager.pause()

        // Keep CPU & Wi-Fi awake during track resolution and handover
        com.akshay.musicplayer.media.service.MediaSessionBridge.isTransitioningOrBuffering = true

        if (track != null) {
            currentTrackId = track.id
            lastPositionTrackId = track.id
            lastValidPositionMs = 0L
            pendingNetworkRetryPosMs = 0L
            _playbackState.value = PlaybackState(
                isPlaying = true,
                currentTrackId = track.id,
                currentPositionMs = 0L,
                durationMs = track.duration.coerceAtLeast(0L),
                isBuffering = true
            )
            updateArtworkForCurrentTrack(track)
        }

        if (track != null && isOnlineTrack(track)) {
            val isNetDown = !com.akshay.musicplayer.data.remote.NetworkMonitor.isConnected()
            if (isNetDown) {
                Log.w("MUESO_NET", "seekToIndex: online track '${track.title}' requested while offline. Staging for network restoration.")
                currentOnlineTrack = track
                currentTrackId = track.id
                com.akshay.musicplayer.media.service.MediaSessionBridge.isTransitioningOrBuffering = false
                handleOnlineTrackNetworkError(track, 0L)
                return
            }

            onlineResolutionJob = scope.launch(Dispatchers.IO) {
                try {
                    val videoId = onlineRepo.extractVideoId(track).ifBlank { track.filePath.removePrefix("online:") }
                    val streamUrl = if (videoId.isNotBlank()) onlineRepo.resolveStreamUrl(videoId, context) else ""
                    withContext(Dispatchers.Main) {
                        if (currentTrackId == track.id) {
                            if (streamUrl.isNotBlank() && streamUrl.startsWith("http")) {
                                Log.i("MUESO_STREAM", "seekToIndex: Playing '${track.title}' via direct YouTube audio stream in ExoPlayer (videoId=$videoId)")
                                playDirectOnlineStreamInExoPlayer(track, streamUrl)
                            } else {
                                if (!com.akshay.musicplayer.data.remote.NetworkMonitor.isConnected()) {
                                    Log.w("MUESO_STREAM", "seekToIndex: Network disconnected while resolving '${track.title}'. Waiting for network recovery.")
                                    handleOnlineTrackNetworkError(track, 0L)
                                } else {
                                    Log.w("MUESO_STREAM", "seekToIndex: Direct stream resolution failed for '${track.title}'. Falling back to YouTube web player.")
                                    playViaOnlineYouTubePlayer(track)
                                }
                            }
                        }
                    }
                } finally {
                    withContext(NonCancellable + Dispatchers.Main) {
                        com.akshay.musicplayer.media.service.MediaSessionBridge.isTransitioningOrBuffering = false
                    }
                }
            }
            return
        }

        com.akshay.musicplayer.media.service.MediaSessionBridge.isTransitioningOrBuffering = false

        isPlayingOnline = false
        isPlayingDirectOnline = false
        currentOnlineTrack = null
        com.akshay.musicplayer.media.service.MediaSessionBridge.isOnlinePlaying = false
        com.akshay.musicplayer.media.service.MediaSessionBridge.onlineDurationMs = 0L
        com.akshay.musicplayer.media.service.MediaSessionBridge.onlinePositionMs = 0L
        ytPlayerManager.pause()
        mediaController?.volume = 1f
        mediaController?.repeatMode = currentRepeatMode

        if (track != null) {
            val ext = track.filePath.substringAfterLast(".", "").uppercase()
            val isFlac = ext == "FLAC"
            val isWav = ext == "WAV"
            val isBitPerfect = context.getSharedPreferences("mueso_prefs", Context.MODE_PRIVATE).getBoolean("bit_perfect_mode", false)
            _activeAudioFormat.value = com.akshay.musicplayer.domain.models.ActiveAudioFormat(
                codec = if (ext.isNotBlank()) ext else "MP3",
                bitDepth = if (isFlac || isWav) 24 else 16,
                sampleRateHz = 44100,
                bitrateKbps = if (isFlac) 1411 else 320,
                isLossless = isFlac || isWav,
                isHiRes = isFlac,
                sourceName = "Local Storage",
                audioOutputDevice = getActiveOutputDeviceName(),
                isBitPerfect = isBitPerfect
            )
        }

        mediaController?.let { controller ->
            val hasMatchingItem = index in 0 until controller.mediaItemCount &&
                    controller.getMediaItemAt(index).mediaId == track?.id?.toString()
            if (hasMatchingItem) {
                currentTrackId = track?.id ?: currentTrackId
                controller.seekToDefaultPosition(index)
                controller.play()
                updatePlaybackState()
            } else if (index in tracksQueue.indices) {
                setPlaylistAndPlay(tracksQueue, index)
            }
        } ?: run {
            if (index in tracksQueue.indices) {
                setPlaylistAndPlay(tracksQueue, index)
            }
        }
    }

    override fun updateTrackInQueue(index: Int, track: TrackEntity) {
        if (index in tracksQueue.indices) {
            val mutable = tracksQueue.toMutableList()
            mutable[index] = track
            tracksQueue = mutable
        }

        if (isPlayingOnline) return

        mediaController?.let { controller ->
            if (index in 0 until controller.mediaItemCount && track.filePath.startsWith("http")) {
                Log.d("MUESO_SYNC", "ExoPlayer updateTrackInQueue: updating item at index=$index with resolved url=${track.filePath.take(30)}...")
                val oldItem = controller.getMediaItemAt(index)
                val updatedItem = MediaItem.Builder()
                    .setMediaId(track.id.toString())
                    .setUri(track.filePath)
                    .setMediaMetadata(oldItem.mediaMetadata)
                    .build()
                controller.replaceMediaItem(index, updatedItem)
                if (index == controller.currentMediaItemIndex && !isPlayingOnline && (controller.playbackState == Player.STATE_IDLE || controller.playbackState == Player.STATE_ENDED)) {
                    Log.d("MUESO_SYNC", "ExoPlayer updateTrackInQueue: current item updated while IDLE/ENDED. Calling prepare() and play()...")
                    controller.prepare()
                    controller.play()
                }
            }
        }
    }

    private fun isOnlinePlaybackOrQueue(): Boolean {
        if (isPlayingOnline || isPlayingDirectOnline) return true
        if (onlineResolutionJob?.isActive == true) return true
        val currentTrack = tracksQueue.getOrNull(currentQueueIndex) ?: currentOnlineTrack
        if (currentTrack != null && isOnlineTrack(currentTrack)) return true
        return false
    }

    override fun appendTracksToQueue(tracks: List<TrackEntity>) {
        if (tracks.isEmpty()) return
        tracksQueue = tracksQueue + tracks
        notifyQueueOrCommandsChanged()

        // If currently in online playback or appending online tracks, the queue is managed purely in tracksQueue.
        // Never push dummy silence MediaItems to ExoPlayer's controller which would disrupt or skip active stream playback.
        if (isOnlinePlaybackOrQueue() || tracks.any { isOnlineTrack(it) }) return

        val action: () -> Unit = {
            mediaController?.let { controller ->
                Log.d("MUESO_SYNC", "ExoPlayer appendTracksToQueue: appending ${tracks.size} local tracks")
                val newMediaItems = tracks.map { track ->
                    val metadata = MediaMetadata.Builder()
                        .setTitle(track.title)
                        .setArtist(track.artist)
                        .setAlbumTitle(track.album)
                        .setArtworkUri(getBestArtworkUri(track))
                        .setIsPlayable(true)
                        .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                        .build()

                    MediaItem.Builder()
                        .setMediaId(track.id.toString())
                        .setUri(Uri.parse(track.filePath))
                        .setMediaMetadata(metadata)
                        .build()
                }
                controller.addMediaItems(newMediaItems)
            }
        }

        if (mediaController != null) {
            action()
        } else {
            val prev = pendingRestore
            pendingRestore = {
                prev?.invoke()
                action()
            }
        }
    }

    override fun insertTracksToQueue(index: Int, tracks: List<TrackEntity>) {
        if (tracks.isEmpty()) return
        if (index in tracksQueue.indices) {
            val mutable = tracksQueue.toMutableList()
            mutable.addAll(index, tracks)
            tracksQueue = mutable
        } else {
            tracksQueue = tracksQueue + tracks
        }
        notifyQueueOrCommandsChanged()

        if (isOnlinePlaybackOrQueue() || tracks.any { isOnlineTrack(it) }) return

        val action: () -> Unit = {
            mediaController?.let { controller ->
                val safeIndex = index.coerceIn(0, controller.mediaItemCount)
                Log.d("MUESO_SYNC", "ExoPlayer insertTracksToQueue: inserting ${tracks.size} local tracks at index $safeIndex")
                val newMediaItems = tracks.map { track ->
                    val metadata = MediaMetadata.Builder()
                        .setTitle(track.title)
                        .setArtist(track.artist)
                        .setAlbumTitle(track.album)
                        .setArtworkUri(getBestArtworkUri(track))
                        .setIsPlayable(true)
                        .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                        .build()

                    MediaItem.Builder()
                        .setMediaId(track.id.toString())
                        .setUri(Uri.parse(track.filePath))
                        .setMediaMetadata(metadata)
                        .build()
                }
                controller.addMediaItems(safeIndex, newMediaItems)
            }
        }

        if (mediaController != null) {
            action()
        } else {
            val prev = pendingRestore
            pendingRestore = {
                prev?.invoke()
                action()
            }
        }
    }

    override fun clearUpcomingQueue(fromIndex: Int) {
        if (fromIndex + 1 in tracksQueue.indices) {
            tracksQueue = tracksQueue.subList(0, fromIndex + 1)
            notifyQueueOrCommandsChanged()
            clearStagedNextMediaItems()
        }

        if (isOnlinePlaybackOrQueue()) return

        val action: () -> Unit = {
            mediaController?.let { controller ->
                val count = controller.mediaItemCount
                if (fromIndex + 1 < count) {
                    Log.d("MUESO_SYNC", "ExoPlayer clearUpcomingQueue: removing items from ${fromIndex + 1} to $count")
                    controller.removeMediaItems(fromIndex + 1, count)
                }
            }
        }
        if (mediaController != null) {
            action()
        } else {
            val prev = pendingRestore
            pendingRestore = {
                prev?.invoke()
                action()
            }
        }
    }

    override fun release() {
        cancelCrossfade(releasePlayer = true)
        com.akshay.musicplayer.data.remote.NetworkMonitor.removeOnNetworkRestoredListener(networkRestoredListener)
        if (!com.akshay.musicplayer.media.service.MediaSessionBridge.isServiceRunning) {
            com.akshay.musicplayer.media.service.MediaSessionBridge.onNextRequested = null
            com.akshay.musicplayer.media.service.MediaSessionBridge.onPreviousRequested = null
            com.akshay.musicplayer.media.service.MediaSessionBridge.onPlayRequested = null
            com.akshay.musicplayer.media.service.MediaSessionBridge.onPauseRequested = null
            com.akshay.musicplayer.media.service.MediaSessionBridge.hasNextItem = null
            com.akshay.musicplayer.media.service.MediaSessionBridge.hasPreviousItem = null
            com.akshay.musicplayer.media.service.MediaSessionBridge.onSeekRequested = null
            com.akshay.musicplayer.media.service.MediaSessionBridge.onQueueOrCommandsChanged = null

            ytPlayerManager.release()
            positionUpdateJob?.cancel()
            if (isNoisyReceiverRegistered) {
                try {
                    context.unregisterReceiver(noisyReceiver)
                    isNoisyReceiverRegistered = false
                } catch (e: Exception) {
                    Log.w("ExoPlayerController", "Failed to unregister noisy receiver during release", e)
                }
            }
            try {
                mediaController?.removeListener(listener)
                mediaControllerFuture?.let { MediaController.releaseFuture(it) }
            } catch (e: Exception) {
                Log.w("MUESO_MEDIA", "Safely caught MediaController unbind exception during release", e)
            } finally {
                mediaController = null
                mediaControllerFuture = null
                instance = null
            }
        }
    }

    override fun playbackState(): StateFlow<PlaybackState> = _playbackState.asStateFlow()

    override fun mediaEvents(): Flow<PlayerEvent> = _mediaEvents

    companion object {
        private const val CROSSFADE_MIN_OVERLAP_MS = 250L
        private const val CROSSFADE_ARM_LEAD_MS = 12_000L
        private const val CROSSFADE_TICK_MS = 33L
        private val CROSSFADE_HALF_PI = (PI / 2.0).toFloat()

        @android.annotation.SuppressLint("StaticFieldLeak")
        @Volatile
        private var instance: ExoPlayerController? = null

        fun getInstance(context: Context): ExoPlayerController {
            return instance ?: synchronized(this) {
                instance ?: ExoPlayerController(context.applicationContext).also { instance = it }
            }
        }
    }
}
