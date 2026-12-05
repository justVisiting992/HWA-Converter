package io.github.justvisiting992.mediaconverter.core.engine

import android.content.Context
import android.net.Uri
import com.arthenica.ffmpegkit.FFmpegKit
import com.arthenica.ffmpegkit.FFmpegKitConfig
import com.arthenica.ffmpegkit.FFprobeKit
import com.arthenica.ffmpegkit.ReturnCode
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
        // A tiled still's streams all report the tile's size; the
        // picture's real size lives only in the grid declaration,
        // so it is probed separately and overrides the tile size
        // everywhere the app reasons about the picture.
        val tileGrid = probeTileGrid(
            path = path,
            videoCodec = video?.codec,
            tileWidth = video?.width,
            tileHeight = video?.height,
            audioCodec = audio?.codec,
            durationMs = durationMs,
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
            frameCount = runCatching {
                video?.getNumberProperty("nb_frames")
            }.getOrNull(),
            frameRate = runCatching {
                parseRational(video?.getStringProperty("avg_frame_rate"))
            }.getOrNull(),
            tileGrid = tileGrid,
        )
    }

    /** Codecs a still can be tile-gridded on inside a movie
     *  container. Anything else never needs the second probe. */
    private val TILEABLE_CODECS = setOf("hevc", "av1", "vvc")

    /**
     * Read a tiled still's grid declaration, when it has one.
     * The media information probe does not ask for stream groups,
     * so this runs a second, narrower ffprobe that does, and
     * parses the tile grid component out of its JSON. Every check
     * is strict: the declared tile offsets must form the complete
     * raster grid for the probed tile size, and the canvas must
     * land inside the last tile's span. Anything short of that
     * returns null and the file is treated as an ordinary still,
     * exactly as before. The gates up front keep the extra probe
     * off everything but plausible stills.
     */
    private fun probeTileGrid(
        path: String,
        videoCodec: String?,
        tileWidth: Long?,
        tileHeight: Long?,
        audioCodec: String?,
        durationMs: Long?,
    ): TileGrid? {
        val codec = videoCodec?.lowercase() ?: return null
        if (codec !in TILEABLE_CODECS) return null
        if (audioCodec != null) return null
        if (durationMs != null && durationMs > 1000) return null
        val tileW = tileWidth ?: return null
        val tileH = tileHeight ?: return null
        if (tileW <= 0 || tileH <= 0) return null
        val output = runCatching {
            FFprobeKit.executeWithArguments(
                arrayOf(
                    "-v", "error",
                    "-show_stream_groups",
                    "-of", "json",
                    path,
                ),
            ).output
        }.getOrNull() ?: return null
        val start = output.indexOf('{')
        val end = output.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        val root = runCatching {
            org.json.JSONObject(output.substring(start, end + 1))
        }.getOrNull() ?: return null
        val groups = root.optJSONArray("stream_groups") ?: return null
        for (g in 0 until groups.length()) {
            val components = groups.optJSONObject(g)
                ?.optJSONArray("components") ?: continue
            for (c in 0 until components.length()) {
                val comp = components.optJSONObject(c) ?: continue
                val grid = parseTileGridComponent(comp, tileW, tileH)
                if (grid != null) return grid
            }
        }
        return null
    }

    /** One stream group component as a [TileGrid], or null when
     *  it is not a complete, consistent tile grid. */
    private fun parseTileGridComponent(
        comp: org.json.JSONObject,
        tileW: Long,
        tileH: Long,
    ): TileGrid? {
        val tiles = comp.optInt("nb_tiles", 0)
        if (tiles <= 1) return null
        val canvasW = comp.optLong("width", 0)
        val canvasH = comp.optLong("height", 0)
        if (canvasW <= 0 || canvasH <= 0) return null
        val subs = comp.optJSONArray("subcomponents") ?: return null
        if (subs.length() != tiles) return null
        val placed = ArrayList<Triple<Int, Long, Long>>(tiles)
        for (s in 0 until subs.length()) {
            val sub = subs.optJSONObject(s) ?: return null
            val index = sub.optInt("stream_index", -1)
            val x = sub.optLong("tile_horizontal_offset", -1)
            val y = sub.optLong("tile_vertical_offset", -1)
            if (index < 0 || x < 0 || y < 0) return null
            placed += Triple(index, x, y)
        }
        val cols = placed.map { it.second }.distinct().size
        val rows = placed.map { it.third }.distinct().size
        if (cols <= 0 || rows <= 0 || cols * rows != tiles) return null
        // The canvas sits inside the last tile's span: larger
        // than the grid minus one tile, no larger than the grid.
        if (canvasW <= (cols - 1) * tileW || canvasW > cols * tileW) {
            return null
        }
        if (canvasH <= (rows - 1) * tileH || canvasH > rows * tileH) {
            return null
        }
        placed.sortWith(compareBy({ it.third }, { it.second }))
        for ((i, p) in placed.withIndex()) {
            if (p.second != (i % cols) * tileW ||
                p.third != (i / cols) * tileH
            ) {
                return null
            }
        }
        val indices = placed.map { it.first }
        val distinct = indices.distinct()
        return when {
            distinct.size == tiles -> TileGrid(
                canvasW, canvasH, cols, rows, indices, false,
            )
            distinct.size == 1 -> TileGrid(
                canvasW, canvasH, cols, rows, distinct, true,
            )
            else -> null
        }
    }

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

    private const val LOG_TAIL_CHARS = 1500
}
