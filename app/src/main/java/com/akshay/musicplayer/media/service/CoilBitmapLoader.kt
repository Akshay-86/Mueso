package com.akshay.musicplayer.media.service

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.drawable.BitmapDrawable
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.Log
import android.util.Size
import androidx.annotation.RequiresApi
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.BitmapLoader
import coil.annotation.ExperimentalCoilApi
import coil.imageLoader
import coil.memory.MemoryCache
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.akshay.musicplayer.data.remote.OnlineMusicRepository
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File
import java.nio.ByteBuffer

class CoilBitmapLoader(private val context: Context) : BitmapLoader {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val repo = OnlineMusicRepository()

    // Use the application's singleton ImageLoader to avoid dual DiskLruCache corruption on
    // cacheDir/image_cache, while bypassing MemoryCache per-request so Notification/MediaSession
    // never shares or gets stuck on a partially-decoded or mutated Bitmap.
    private val imageLoader get() = context.imageLoader

    companion object {
        private const val TAG = "CoilBitmapLoader"
        private const val MAX_ARTWORK_SIZE = 1024
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
    }

    override fun supportsMimeType(mimeType: String): Boolean {
        return mimeType.startsWith("image/")
    }

    override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> {
        val future = SettableFuture.create<Bitmap>()
        scope.launch {
            try {
                val bitmap = decodeByteArrayStrict(data)
                if (bitmap != null) {
                    future.set(bitmap)
                } else {
                    future.setException(IllegalArgumentException("Failed to decode bitmap from byte array (${data.size} bytes)"))
                }
            } catch (e: Exception) {
                future.setException(e)
            }
        }
        return future
    }

    override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> {
        val future = SettableFuture.create<Bitmap>()
        scope.launch {
            try {
                val bitmap = loadBitmapInternal(uri)
                if (bitmap != null) {
                    future.set(bitmap)
                } else {
                    future.setException(IllegalArgumentException("Failed to load bitmap from uri: $uri"))
                }
            } catch (e: Exception) {
                future.setException(e)
            }
        }
        return future
    }

    override fun loadBitmapFromMetadata(metadata: MediaMetadata): ListenableFuture<Bitmap>? {
        if (metadata.artworkData != null) {
            return decodeBitmap(metadata.artworkData!!)
        }
        if (metadata.artworkUri != null) {
            return loadBitmap(metadata.artworkUri!!)
        }
        return null
    }

    private suspend fun loadBitmapInternal(uri: Uri): Bitmap? {
        val uriString = uri.toString()

        // 1. If it's a web URL (e.g. YouTube CDN, Google usercontent, Spotify CDN)
        if (uriString.startsWith("http://") || uriString.startsWith("https://")) {
            val candidates = repo.getYouTubeArtworkFallbackList(uriString)
            for (candidate in candidates) {
                try {
                    val bm = fetchRemoteBitmapStrict(candidate)
                    if (bm != null) return bm
                } catch (_: Exception) {}
            }
        }

        // 2. If it's a MediaStore content URI (e.g. content://media/external/audio/media/123)
        if (uri.scheme == "content") {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && uriString.contains("audio/media")) {
                try {
                    val bm = context.contentResolver.loadThumbnail(uri, Size(MAX_ARTWORK_SIZE, MAX_ARTWORK_SIZE), null)
                    toSafeSoftwareBitmap(bm)?.let { return it }
                } catch (_: Exception) {}
            }
            // Try extracting embedded picture via MediaMetadataRetriever
            extractEmbeddedPicture { it.setDataSource(context, uri) }?.let { rawBytes ->
                decodeByteArrayStrict(rawBytes)?.let { return it }
            }
        }

        // 3. If it's a local audio file or file URI (e.g. /storage/... or file://...)
        val filePath = if (uri.scheme == "file") uri.path else if (!uriString.contains("://")) uriString else null
        if (filePath != null) {
            val file = File(filePath)
            if (file.exists()) {
                // Try extracting embedded audio metadata
                extractEmbeddedPicture { it.setDataSource(file.absolutePath) }?.let { rawBytes ->
                    decodeByteArrayStrict(rawBytes)?.let { return it }
                }

                // Try decoding directly as image file
                decodeFileStrict(file)?.let { return it }
            }
        }

        // 4. Default Coil fallback for any other URI scheme
        return try {
            val request = ImageRequest.Builder(context)
                .data(uri)
                .crossfade(false)
                .allowHardware(false)
                .bitmapConfig(Bitmap.Config.ARGB_8888)
                .memoryCachePolicy(CachePolicy.DISABLED)
                .size(MAX_ARTWORK_SIZE, MAX_ARTWORK_SIZE)
                .build()
            val result = imageLoader.execute(request) as? SuccessResult ?: return null
            val bm = (result.drawable as? BitmapDrawable)?.bitmap ?: return null
            toSafeSoftwareBitmap(bm)
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Fetches a remote image via the shared Coil ImageLoader (bypassing MemoryCache) and
     * verifies the cached file on API 28+ with ImageDecoder's strict partial-image check so
     * truncated/corrupt JPEGs are evicted and retried with the next fallback candidate.
     */
    @OptIn(ExperimentalCoilApi::class)
    private suspend fun fetchRemoteBitmapStrict(url: String): Bitmap? {
        val request = ImageRequest.Builder(context)
            .data(url)
            .addHeader("User-Agent", USER_AGENT)
            .crossfade(false)
            .allowHardware(false)
            .bitmapConfig(Bitmap.Config.ARGB_8888)
            .memoryCachePolicy(CachePolicy.DISABLED)
            .size(MAX_ARTWORK_SIZE, MAX_ARTWORK_SIZE)
            .build()
        val result = imageLoader.execute(request) as? SuccessResult ?: return null

        val diskKey = result.diskCacheKey
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && diskKey != null) {
            val snapshot = imageLoader.diskCache?.openSnapshot(diskKey)
            if (snapshot != null) {
                try {
                    val file = snapshot.data.toFile()
                    return decodeSourceStrict(ImageDecoder.createSource(file))
                } catch (e: ImageDecoder.DecodeException) {
                    Log.w(TAG, "Evicting truncated/corrupt cached artwork for $url: ${e.message}")
                    snapshot.close()
                    imageLoader.diskCache?.remove(diskKey)
                    imageLoader.memoryCache?.remove(MemoryCache.Key(url))
                    return null
                } catch (_: Exception) {
                    // Fall through to drawable bitmap below
                } finally {
                    try {
                        snapshot.close()
                    } catch (_: Exception) {}
                }
            }
        }

        val bm = (result.drawable as? BitmapDrawable)?.bitmap ?: return null
        return toSafeSoftwareBitmap(bm)
    }

    private fun extractEmbeddedPicture(configure: (MediaMetadataRetriever) -> Unit): ByteArray? {
        return try {
            val retriever = MediaMetadataRetriever()
            try {
                configure(retriever)
                retriever.embeddedPicture
            } finally {
                retriever.release()
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun decodeByteArrayStrict(data: ByteArray): Bitmap? {
        if (data.isEmpty()) return null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return try {
                decodeSourceStrict(ImageDecoder.createSource(ByteBuffer.wrap(data)))
            } catch (e: ImageDecoder.DecodeException) {
                Log.w(TAG, "Rejected truncated/corrupt artwork byte array: ${e.message}")
                null
            } catch (_: Exception) {
                null
            }
        }
        val opts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val bm = BitmapFactory.decodeByteArray(data, 0, data.size, opts) ?: return null
        return toSafeSoftwareBitmap(bm)
    }

    private fun decodeFileStrict(file: File): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return try {
                decodeSourceStrict(ImageDecoder.createSource(file))
            } catch (_: Exception) {
                null
            }
        }
        val opts = BitmapFactory.Options().apply {
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val bm = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return null
        return toSafeSoftwareBitmap(bm)
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun decodeSourceStrict(source: ImageDecoder.Source): Bitmap {
        return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.isMutableRequired = false
            // Reject truncated/incomplete images instead of returning a half-decoded Bitmap
            decoder.setOnPartialImageListener { false }
            val w = info.size.width
            val h = info.size.height
            if (w > MAX_ARTWORK_SIZE || h > MAX_ARTWORK_SIZE) {
                val scale = minOf(MAX_ARTWORK_SIZE.toFloat() / w, MAX_ARTWORK_SIZE.toFloat() / h)
                decoder.setTargetSize(
                    (w * scale).toInt().coerceAtLeast(1),
                    (h * scale).toInt().coerceAtLeast(1)
                )
            }
        }
    }

    /**
     * Returns an immutable, software ARGB_8888 Bitmap bounded to MAX_ARTWORK_SIZE, detached from
     * any shared cache or pool so MediaSession/Notification cannot observe recycled or mutated pixels.
     */
    private fun toSafeSoftwareBitmap(bm: Bitmap): Bitmap? {
        if (bm.isRecycled || bm.width <= 0 || bm.height <= 0) return null
        val w = bm.width
        val h = bm.height
        val needsScale = w > MAX_ARTWORK_SIZE || h > MAX_ARTWORK_SIZE
        val scaled = if (needsScale) {
            val scale = minOf(MAX_ARTWORK_SIZE.toFloat() / w, MAX_ARTWORK_SIZE.toFloat() / h)
            val targetW = (w * scale).toInt().coerceAtLeast(1)
            val targetH = (h * scale).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(bm, targetW, targetH, true)
        } else {
            bm
        }
        return if (scaled === bm || scaled.config != Bitmap.Config.ARGB_8888 || scaled.isMutable) {
            val copy = scaled.copy(Bitmap.Config.ARGB_8888, false)
            if (scaled !== bm) scaled.recycle()
            copy
        } else {
            scaled
        }
    }
}
