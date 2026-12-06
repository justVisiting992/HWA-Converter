package io.github.justvisiting992.mediaconverter.core.engine

import android.content.Context
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.FFmpegKitConfig
import com.arthenica.ffmpegkit.FFprobeKit
import com.arthenica.ffmpegkit.ReturnCode
import com.arthenica.ffmpegkit.StreamInformation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

/** The outcome of one ffmpeg run, in the app's own terms. */
sealed interface EngineResult {
    data object Success : EngineResult

    data object Cancelled : EngineResult

    /** ffmpeg ran and failed; [logTail] is the end of its log, for the job card. */
    data class Failed(val logTail: String) : EngineResult
}

/**
 * A still picture stored as a grid of coded tiles, the HEIF and
 * AVIF way: the picture itself is [canvasWidth] x [canvasHeight],
 * assembled from [columns] x [rows] tiles. When [tilesAsFrames]
 * is false each tile is its own stream and [streamIndices] names
 * them in raster order; when it is true a single stream carries
 * every tile as a frame and [streamIndices] holds just that one.
 * Either way the plain stream probe only ever sees one tile, so
 * without this declaration a conversion would convert one tile
 * and call it the photo.
 */
data class TileGrid(
    val canvasWidth: Long,
    val canvasHeight: Long,
    val columns: Int,
    val rows: Int,
    val streamIndices: List<Int>,
    val tilesAsFrames: Boolean,
)

/** What ffprobe learned about one input file. Every field is nullable: an
 * unprobeable field stays unknown rather than becoming a made-up value. */
data class InputInfo(
    val durationMs: Long?,
    val format: String?,
    val sizeBytes: Long?,
    val overallBitrateBps: Long?,
    val videoCodec: String?,
    val width: Long?,
    val height: Long?,
    val videoBitrateBps: Long?,
    val audioCodec: String?,
    val pixFmt: String? = null,
    /** Frames in the picture stream, when the probe reports a count. */
    val frameCount: Long? = null,
    /** Average frame rate of the picture stream, when reported. */
    val frameRate: Double? = null,
    /** The tile grid declaration, when the still is stored as one.
     *  [width] and [height] then report the canvas, not a tile. */
    val tileGrid: TileGrid? = null,
) {
    /**
     * True when the file is a still image, not a video: an image
     * codec on the picture stream, no sound, and an image container
     * or one of the image codecs that only ever means a still. A
     * video with an attached picture never qualifies, because the
     * picture stream there rides along with real audio or video.
     * HEIF and AVIF stills carry their picture on a video codec
     * (HEVC, AV1) inside a movie container, so no codec or format
     * string gives them away; a single frame and no real duration
     * do, which is what the last clause reads.
     */
    val isImage: Boolean
        get() {
            val codec = videoCodec?.lowercase() ?: return false
            if (audioCodec != null) return false
            val fmt = format?.lowercase().orEmpty()
            return codec in IMAGE_CODECS || "image2" in fmt ||
                fmt == "gif" || "webp" in fmt || tileGrid != null ||
                (frameCount == 1L &&
                    (durationMs == null || durationMs <= 1000))
        }

    /** True when the picture stream carries an alpha channel. */
    val hasAlpha: Boolean
        get() {
            val fmt = pixFmt?.lowercase() ?: return false
            return fmt in ALPHA_PIX_FMTS || fmt.startsWith("yuva") ||
                fmt.startsWith("gbrap")
        }

    companion object {
        private val IMAGE_CODECS = setOf(
            "mjpeg", "png", "webp", "gif", "bmp", "tiff",
            "jpegls", "ppm", "pgm", "pbm", "pam",
        )
        private val ALPHA_PIX_FMTS = setOf(
            "rgba", "argb", "abgr", "bgra", "pal8", "ya8", "ya16",
        )
    }
}

/**
 * Collects one ffmpeg run's log lines for the debug log file. A long
 * encode logs thousands of progress lines, so the collector keeps the
 * first [HEAD_LINES] lines (input description, stream mapping, encoder
 * init, the diagnostic part) and the last [TAIL_LINES], and says in the
 * output how many lines were elided between them.
 */
class LogCollector {
    private val lines = mutableListOf<String>()
    private var elided = 0

    @Synchronized
    fun append(line: String) {
        if (lines.size < HEAD_LINES + TAIL_LINES) {
            lines.add(line)
        } else {
            lines.removeAt(HEAD_LINES)
            lines.add(line)
            elided++
        }
    }

    @Synchronized
    fun render(): String {
        if (elided == 0) return lines.joinToString("\n")
        val head = lines.subList(0, HEAD_LINES).joinToString("\n")
        val tail = lines.subList(HEAD_LINES, lines.size).joinToString("\n")
        return head + "\n... [$elided log lines omitted] ...\n" + tail
    }

    private companion object {
        const val HEAD_LINES = 300
        const val TAIL_LINES = 1500
    }
}

/**
 * The layer that actually runs ffmpeg (via the vendored FFmpegKit) and
 * probes inputs with ffprobe. Everything above this file speaks in presets
 * and jobs; this file is the only place that touches FFmpegKit.
 *
 * Files arrive as SAF content URIs (the system picker never gives real
 * paths), so both input and output go through FFmpegKit's SAF parameters,
 * pipe-backed paths ffmpeg can read and write.
 */
object ConversionEngine {

    /**
     * Probe the media at [inputUri]: duration, container, size, bitrates
     * and the picture and sound streams' codec and dimensions. Returns
     * null only when ffprobe produces nothing at all; individual fields
     * are null when ffprobe does not report them. Blocking; call off the
     * main thread.
     */
    fun probeInput(context: Context, inputUri: Uri): InputInfo? {
        val path = FFmpegKitConfig.getSafParameterForRead(context, inputUri)
        val session = runCatching { FFprobeKit.getMediaInformation(path) }.getOrNull()
            ?: return null
        val info = session.mediaInformation ?: return null
        val streams = info.streams.orEmpty()
        val audio = streams.firstOrNull { it.type == "audio" }
        // A HEIF still arrives as several picture streams of one
        // codec: the tiles, a thumbnail, sometimes a depth map.
        // The picture itself is the largest of them, so among the
        // streams sharing the first picture stream's codec the
        // largest area wins. A video's cover art rides on a
        // different codec than the film, so it never takes over.
        val pictureStreams = streams.filter { it.type == "video" }
        val firstPicture = pictureStreams.firstOrNull()
        val video = if (firstPicture == null) {
            null
        } else {
            val sameCodec = pictureStreams.filter {
                it.codec == firstPicture.codec
            }
            if (sameCodec.size > 1) {
                sameCodec.maxByOrNull {
                    (it.width ?: 0L) * (it.height ?: 0L)
                } ?: firstPicture
            } else {
                firstPicture
            }
        }
        val durationMs = info.duration?.toDoubleOrNull()
            ?.let { (it * 1000).toLong() }?.takeIf { it > 0 }
        val frameCount = runCatching {
            video?.getNumberProperty("nb_frames")
        }.getOrNull()
        // A tiled still's streams all report the tile's size; the
        // picture's real size has to be worked out from the tile
        // streams and the photo's own dimensions, and then
        // overrides the tile size everywhere the app reasons
        // about the picture.
        val tileGrid = probeTileGrid(
            context = context,
            inputUri = inputUri,
            streams = streams,
            video = video,
            audioCodec = audio?.codec,
            durationMs = durationMs,
            frameCount = frameCount,
        )
        return InputInfo(
            durationMs = durationMs,
            format = info.format,
            sizeBytes = info.size?.toLongOrNull(),
            overallBitrateBps = info.bitrate?.toLongOrNull(),
            videoCodec = video?.codec,
            width = tileGrid?.canvasWidth ?: video?.width,
            height = tileGrid?.canvasHeight ?: video?.height,
            videoBitrateBps = video?.bitrate?.toLongOrNull(),
            audioCodec = audio?.codec,
            pixFmt = runCatching {
                video?.getStringProperty("pix_fmt")
            }.getOrNull(),
            frameCount = frameCount,
            frameRate = runCatching {
                parseRational(video?.getStringProperty("avg_frame_rate"))
            }.getOrNull(),
            tileGrid = tileGrid,
        )
    }

    /** Codecs a still can be tile-gridded on inside a movie
     *  container. Anything else never needs the grid check. */
    private val TILEABLE_CODECS = setOf("hevc", "av1", "vvc")

    /**
     * Work out a tiled still's grid, when it has one. The kit's
     * ffprobe predates stream groups, so the grid declaration
     * itself cannot be read; what the ordinary probe does see is
     * every tile as its own stream of one codec and one size,
     * and the picture's real size sits in its EXIF dimensions.
     * Those two facts pin the grid down: the canvas must divide
     * into exactly as many tiles as there are tile streams (or,
     * when one stream carries the tiles as frames, exactly as
     * many frames), and it must land inside the last tile's
     * span. Tiles are written in raster order, so stream order
     * is tile order. Anything short of an exact match returns
     * null and the file is treated as an ordinary still, exactly
     * as before. The gates up front keep the check off
     * everything but plausible stills.
     */
    private fun probeTileGrid(
        context: Context,
        inputUri: Uri,
        streams: List<StreamInformation>,
        video: StreamInformation?,
        audioCodec: String?,
        durationMs: Long?,
        frameCount: Long?,
    ): TileGrid? {
        val codec = video?.codec?.lowercase() ?: return null
        if (codec !in TILEABLE_CODECS) return null
        if (audioCodec != null) return null
        if (durationMs != null && durationMs > 1000) return null
        val tileW = video.width ?: return null
        val tileH = video.height ?: return null
        if (tileW <= 0 || tileH <= 0) return null
        // The tile streams: every picture stream of the chosen
        // stream's codec and size. A thumbnail or depth map of a
        // different size is not one of them; one of the same
        // size breaks the exact count below and vetoes the grid.
        val tileStreams = streams.filter {
            it.type == "video" && it.codec == video.codec &&
                it.width == tileW && it.height == tileH
        }
        if (tileStreams.isEmpty()) return null
        val (canvasW, canvasH) = readExifCanvas(context, inputUri)
            ?: return null
        val cols = ((canvasW + tileW - 1) / tileW).toInt()
        val rows = ((canvasH + tileH - 1) / tileH).toInt()
        if (cols <= 0 || rows <= 0) return null
        // The canvas sits inside the last tile's span: larger
        // than the grid minus one tile, no larger than the grid.
        if (canvasW <= (cols - 1) * tileW ||
            canvasH <= (rows - 1) * tileH
        ) {
            return null
        }
        val tiles = cols.toLong() * rows.toLong()
        if (tiles <= 1) return null
        return when {
            tileStreams.size > 1 &&
                tileStreams.size.toLong() == tiles -> {
                val indices = tileStreams.mapNotNull {
                    it.index?.toInt()
                }.sorted()
                if (indices.size != tileStreams.size) {
                    null
                } else {
                    TileGrid(
                        canvasW, canvasH, cols, rows, indices, false,
                    )
                }
            }
            tileStreams.size == 1 && frameCount != null &&
                frameCount == tiles -> {
                val index = tileStreams.first().index?.toInt()
                if (index == null) {
                    null
                } else {
                    TileGrid(
                        canvasW, canvasH, cols, rows,
                        listOf(index), true,
                    )
                }
            }
            else -> null
        }
    }

    /** A photo's full dimensions from its EXIF, when it carries
     *  them: the pixel dimensions first, the image dimensions
     *  behind them. Null when neither pair is there. */
    private fun readExifCanvas(
        context: Context,
        inputUri: Uri,
    ): Pair<Long, Long>? = runCatching {
        context.contentResolver.openInputStream(inputUri)?.use { stream ->
            val exif = ExifInterface(stream)
            var w = exif.getAttributeInt(
                ExifInterface.TAG_PIXEL_X_DIMENSION, 0,
            )
            var h = exif.getAttributeInt(
                ExifInterface.TAG_PIXEL_Y_DIMENSION, 0,
            )
            if (w <= 0 || h <= 0) {
                w = exif.getAttributeInt(ExifInterface.TAG_IMAGE_WIDTH, 0)
                h = exif.getAttributeInt(ExifInterface.TAG_IMAGE_LENGTH, 0)
            }
            if (w > 0 && h > 0) w.toLong() to h.toLong() else null
        }
    }.getOrNull()

    /** An ffprobe rational ("30000/1001") as a plain number. */
    private fun parseRational(raw: String?): Double? {
        if (raw.isNullOrBlank()) return null
        val parts = raw.split('/')
        val num = parts.getOrNull(0)?.toDoubleOrNull() ?: return null
        val den = parts.getOrNull(1)?.toDoubleOrNull() ?: 1.0
        if (den <= 0) return null
        return (num / den).takeIf { it > 0 }
    }

    /** The read path ffmpeg should use for a picked input file. */
    fun inputPath(context: Context, inputUri: Uri): String =
        FFmpegKitConfig.getSafParameterForRead(context, inputUri)

    /** The write path ffmpeg should use for an output entry created in MediaStore. */
    fun outputPath(context: Context, outputUri: Uri): String =
        FFmpegKitConfig.getSafParameterForWrite(context, outputUri)

    /**
     * Run one ffmpeg command to completion. [onProgress] receives a 0..1
     * fraction when [totalDurationMs] is known (null when it is not,
     * statistics still arrive, they just cannot be turned into a
     * fraction), the current speed as a multiple of realtime, and the
     * output size written so far in bytes.
     * Every ffmpeg log line is also passed to [onLog] for the debug log.
     * Cancelling the calling coroutine cancels the ffmpeg session.
     */
    suspend fun run(
        command: List<String>,
        totalDurationMs: Long?,
        onProgress: (fraction: Float?, speed: Double?, sizeBytes: Long?) -> Unit,
        onLog: (String) -> Unit = {},
    ): EngineResult = withContext(Dispatchers.IO) {
        suspendCancellableCoroutine { cont ->
            val session = FFmpegKit.executeWithArgumentsAsync(
                command.toTypedArray(),
                { completed ->
                    if (!cont.isActive) return@executeWithArgumentsAsync
                    val rc = completed.returnCode
                    val result = when {
                        ReturnCode.isSuccess(rc) -> EngineResult.Success
                        ReturnCode.isCancel(rc) -> EngineResult.Cancelled
                        else -> EngineResult.Failed(
                            completed.allLogsAsString.trim().takeLast(LOG_TAIL_CHARS),
                        )
                    }
                    cont.resume(result)
                },
                { log -> onLog(log.message) },
                { stats ->
                    val fraction = if (totalDurationMs != null && totalDurationMs > 0) {
                        (stats.time / totalDurationMs).toFloat().coerceIn(0f, 1f)
                    } else {
                        null
                    }
                    onProgress(
                        fraction,
                        stats.speed.takeIf { it > 0 },
                        stats.size.takeIf { it > 0 },
                    )
                },
            )
            cont.invokeOnCancellation { session.cancel() }
        }
    }

    /**
     * Count the keyframes in the first [windowSeconds] of the
     * video at [path], or null when the count cannot be read.
     * The queue uses it to check a finished conversion: a long
     * video with fewer than two keyframes in its first seconds
     * is a broken prediction chain, whatever ffmpeg's return
     * code said. The window keeps the probe cheap on long files:
     * only the opening packets are read. Blocking; call off the
     * main thread.
     */
    fun countKeyframesInWindow(path: String, windowSeconds: Int): Int? {
        val session = runCatching {
            FFprobeKit.executeWithArguments(
                arrayOf(
                    "-v", "error",
                    "-select_streams", "v:0",
                    "-read_intervals", "%+$windowSeconds",
                    "-show_entries", "packet=flags",
                    "-of", "csv=p=0",
                    path,
                ),
            )
        }.getOrNull() ?: return null
        if (!ReturnCode.isSuccess(session.returnCode)) return null
        val output = session.output ?: return null
        return output.lineSequence().count { line ->
            line.trim().startsWith("K")
        }
    }

    private const val LOG_TAIL_CHARS = 1500
}
