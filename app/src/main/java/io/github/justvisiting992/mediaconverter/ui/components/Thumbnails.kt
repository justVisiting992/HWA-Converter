package io.github.justvisiting992.mediaconverter.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Video thumbnails for job cards, from the platform's own frame
 * grabber, no image library, no new dependencies. Frames are decoded
 * off the main thread, downscaled to card size before caching, and
 * kept in a small in-memory cache (24 entries), so scrolling a long
 * queue costs nothing after the first pass.
 */
object Thumbnails {

    private const val MAX_WIDTH = 288

    private val cache = LruCache<String, Bitmap>(24)

    fun cached(uri: Uri): Bitmap? = cache.get(uri.toString())

    /** Load (or return the cached) poster frame for a video input. */
    suspend fun load(context: Context, uri: Uri): Bitmap? {
        cache.get(uri.toString())?.let { return it }
        val frame = withContext(Dispatchers.IO) {
            runCatching {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, uri)
                    retriever.getFrameAtTime(
                        1_000_000,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                    )
                } finally {
                    retriever.release()
                }
            }.getOrNull()
        } ?: withContext(Dispatchers.IO) { decodeStill(context, uri) }
            ?: return null
        val scaled = if (frame.width > MAX_WIDTH) {
            val height = (frame.height * (MAX_WIDTH.toFloat() / frame.width)).toInt()
            Bitmap.createScaledBitmap(frame, MAX_WIDTH, height.coerceAtLeast(1), true)
        } else {
            frame
        }
        cache.put(uri.toString(), scaled)
        return scaled
    }

    /**
     * A still picture's thumbnail, decoded from the file itself:
     * the frame grabber only speaks video, so a photo staged or
     * queued would otherwise sit behind a generic icon. Decoded
     * at a sample size that lands near card size; the caller's
     * downscale finishes the job.
     */
    private fun decodeStill(context: Context, uri: Uri): Bitmap? =
        runCatching {
            val bounds = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return@runCatching null
            }
            var sample = 1
            val longest = maxOf(bounds.outWidth, bounds.outHeight)
            while (longest / (sample * 2) >= MAX_WIDTH) {
                sample *= 2
            }
            val options = BitmapFactory.Options().apply {
                inSampleSize = sample
            }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            }
        }.getOrNull()

    private const val STRIP_WIDTH = 144

    private val stripCache = LruCache<String, List<Bitmap>>(12)

    /**
     * The filmstrip for the trimmer: [count] frames spread evenly
     * across the file, grabbed with the same retriever on a
     * background thread and cached per file, so reopening the
     * trimmer or switching back to a file costs nothing.
     */
    suspend fun strip(
        context: Context,
        uri: Uri,
        durationMs: Long,
        count: Int = 10,
    ): List<Bitmap> {
        stripCache.get(uri.toString())?.let { return it }
        if (durationMs <= 0) return emptyList()
        val frames = withContext(Dispatchers.IO) {
            runCatching {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, uri)
                    val out = ArrayList<Bitmap>(count)
                    for (i in 0 until count) {
                        val atUs = (durationMs * 1000.0 * (i + 0.5) / count)
                            .toLong()
                        val frame = retriever.getFrameAtTime(
                            atUs,
                            MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                        ) ?: continue
                        val scaled = if (frame.width > STRIP_WIDTH) {
                            val height = (frame.height *
                                (STRIP_WIDTH.toFloat() / frame.width))
                                .toInt().coerceAtLeast(1)
                            Bitmap.createScaledBitmap(
                                frame, STRIP_WIDTH, height, true,
                            )
                        } else {
                            frame
                        }
                        out.add(scaled)
                    }
                    out
                } finally {
                    retriever.release()
                }
            }.getOrNull()
        } ?: emptyList()
        if (frames.isNotEmpty()) stripCache.put(uri.toString(), frames)
        return frames
    }
}
