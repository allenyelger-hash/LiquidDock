package io.github.allenyelgerhash.liquiddock.sample.media

import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.media.MediaMetadataRetriever
import android.os.Build
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.scale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class MediaFrame(
    val image: ImageBitmap? = null,
    val landscape: Boolean = false,
    val avatar: ImageBitmap? = null,
)

internal class FrameCache(private val assets: AssetManager) {
    private val frames = object : LruCache<String, Pair<MediaFrame, Int>>(32 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Pair<MediaFrame, Int>): Int = value.second
    }
    private val decoder = Dispatchers.IO.limitedParallelism(1)

    fun cached(path: String?): MediaFrame? = path?.let { frames.get(it)?.first }

    suspend fun load(path: String): MediaFrame = cached(path) ?: withContext(decoder) {
        cached(path) ?: decode(path).also { frames.put(path, it) }.first
    }

    private fun decode(path: String): Pair<MediaFrame, Int> = try {
        if (path.endsWith(".mp4", ignoreCase = true)) {
            assets.openFd(path).use { file ->
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(file.fileDescriptor, file.startOffset, file.length)
                    videoFrame(retriever)
                } finally {
                    retriever.release()
                }
            }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            assets.open(path).use { BitmapFactory.decodeStream(it, null, bounds) }
            val maxSide = maxOf(bounds.outWidth, bounds.outHeight)
            val options = BitmapFactory.Options().apply {
                while (maxSide / inSampleSize.coerceAtLeast(1) > FrameMaxSide * 2) {
                    inSampleSize = inSampleSize.coerceAtLeast(1) * 2
                }
            }
            toFrame(assets.open(path).use { BitmapFactory.decodeStream(it, null, options) })
        }
    } catch (_: Exception) {
        MediaFrame() to 1_024
    }

    private fun videoFrame(retriever: MediaMetadataRetriever): Pair<MediaFrame, Int> {
        val width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
        val height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
        val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
        val rotated = rotation % 180 != 0
        val displayWidth = if (rotated) height else width
        val displayHeight = if (rotated) width else height
        val scale = (FrameMaxSide.toFloat() / maxOf(displayWidth, displayHeight, 1)).coerceAtMost(1f)
        val frame = try {
            if (Build.VERSION.SDK_INT >= 27 && displayWidth > 0 && displayHeight > 0) {
                retriever.getScaledFrameAtTime(
                    -1L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                    (displayWidth * scale).toInt().coerceAtLeast(1),
                    (displayHeight * scale).toInt().coerceAtLeast(1),
                )
            } else {
                retriever.frameAtTime
            }
        } catch (_: RuntimeException) {
            null
        }
        return toFrame(frame, displayWidth > displayHeight, includeAvatar = true)
    }

    private fun toFrame(
        bitmap: Bitmap?,
        landscape: Boolean = false,
        includeAvatar: Boolean = false,
    ): Pair<MediaFrame, Int> {
        val scaled = bitmap?.let {
            val maxSide = maxOf(it.width, it.height)
            if (maxSide <= FrameMaxSide) it
            else it.scale(
                (it.width.toLong() * FrameMaxSide / maxSide).toInt().coerceAtLeast(1),
                (it.height.toLong() * FrameMaxSide / maxSide).toInt().coerceAtLeast(1),
            ).also { scaled -> if (scaled !== it) it.recycle() }
        }
        val avatar = scaled?.takeIf { includeAvatar && it.config != Bitmap.Config.HARDWARE }?.let(::avatarBitmap)
        val bytes = (scaled?.allocationByteCount ?: 1_024) +
            if (avatar != null && avatar !== scaled) avatar.allocationByteCount else 0
        return MediaFrame(scaled?.asImageBitmap(), landscape, avatar?.asImageBitmap()) to bytes
    }

    private fun avatarBitmap(source: Bitmap): Bitmap {
        val side = minOf(source.width, source.height)
        val size = minOf(side, AvatarMaxSide)
        if (source.width == size && source.height == size) return source
        val x = (source.width - side) / 2
        val y = (source.height - side) / 2
        val crop = Rect(x, y, x + side, y + side)
        return Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).also {
            Canvas(it).drawBitmap(source, crop, Rect(0, 0, size, size), Paint(Paint.FILTER_BITMAP_FLAG))
        }
    }

    private companion object {
        const val FrameMaxSide = 960
        const val AvatarMaxSide = 256
    }
}

@Composable
internal fun rememberFrame(cache: FrameCache, path: String?): State<MediaFrame?> = key(cache, path) {
    produceState(cache.cached(path)) {
        if (path != null && value == null) value = cache.load(path)
    }
}
