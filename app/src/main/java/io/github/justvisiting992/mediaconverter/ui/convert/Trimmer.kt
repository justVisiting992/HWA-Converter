package io.github.justvisiting992.mediaconverter.ui.convert

import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import io.github.justvisiting992.mediaconverter.R
import io.github.justvisiting992.mediaconverter.core.queue.ConversionQueueViewModel
import io.github.justvisiting992.mediaconverter.ui.components.Thumbnails
import io.github.justvisiting992.mediaconverter.ui.components.formatDurationMs
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

/** One file's trim range, in seconds from its start. */
data class TrimRange(val startSec: Double, val endSec: Double)

private fun formatSec(v: Double): String =
    if (v == v.toLong().toDouble()) {
        v.toLong().toString()
    } else {
        "%.1f".format(v)
    }

private fun roundToTenth(v: Double): Double = (v * 10).roundToInt() / 10.0

/**
 * Fits a video of [videoWidth] x [videoHeight] inside the
 * preview's texture view without stretching it: the same
 * letterbox the old video view drew, reached by scaling the
 * texture itself.
 */
private fun fitPreview(
    tv: TextureView,
    videoWidth: Int,
    videoHeight: Int,
) {
    if (videoWidth <= 0 || videoHeight <= 0) return
    val viewWidth = tv.width
    val viewHeight = tv.height
    if (viewWidth <= 0 || viewHeight <= 0) return
    val aspect = videoHeight.toDouble() / videoWidth
    val newWidth: Int
    val newHeight: Int
    if (viewHeight > (viewWidth * aspect).toInt()) {
        newWidth = viewWidth
        newHeight = (viewWidth * aspect).toInt()
    } else {
        newWidth = (viewHeight / aspect).toInt()
        newHeight = viewHeight
    }
    val matrix = Matrix()
    matrix.setScale(
        newWidth.toFloat() / viewWidth,
        newHeight.toFloat() / viewHeight,
    )
    matrix.postTranslate(
        (viewWidth - newWidth) / 2f,
        (viewHeight - newHeight) / 2f,
    )
    tv.setTransform(matrix)
}

/**
 * The trimmer: one staged file at a time, with a live preview.
 *
 * The staged files sit in a selector row on top; the chosen one
 * plays through the platform's own media player into a texture
 * view, no player library, and its filmstrip below carries a
 * start and an end handle over the frames the app's thumbnail
 * grabber pulls from it. The texture view is deliberate: it
 * renders as part of the page, so the preview scrolls with the
 * list. A surface view's picture is composited apart from the
 * page, and while the list moved it lagged behind the cards and
 * flashed black, which read as a stutter on every scroll with
 * the trimmer open. Dragging a handle seeks the preview to that
 * point, playing runs from the start handle to the end handle
 * and stops there, and the two fields under the strip hold the
 * same range as exact seconds for long files, where a drag is
 * worth several seconds. Every file keeps its own range:
 * switching files switches the range, the preview and the strip
 * with it.
 */
@Composable
fun TrimmerCard(
    files: List<ConversionQueueViewModel.StagedFile>,
    file: ConversionQueueViewModel.StagedFile,
    range: TrimRange,
    onSelectFile: (Uri) -> Unit,
    onRangeChange: (TrimRange) -> Unit,
) {
    val context = LocalContext.current
    val durationMs = file.info?.durationMs ?: 0L
    val durationSec = durationMs / 1000.0
    val rangeState = rememberUpdatedState(range)
    val fileUriState = rememberUpdatedState(file.uri)

    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var textureView by remember { mutableStateOf<TextureView?>(null) }
    var loadedUri by remember { mutableStateOf<Uri?>(null) }
    var prepared by remember(file.uri) { mutableStateOf(false) }
    var playing by remember(file.uri) { mutableStateOf(false) }
    var positionMs by remember(file.uri) {
        mutableStateOf((range.startSec * 1000).toInt())
    }
    var frames by remember(file.uri) { mutableStateOf<List<Bitmap>>(emptyList()) }
    var startText by remember(file.uri) {
        mutableStateOf(formatSec(range.startSec))
    }
    var endText by remember(file.uri) {
        mutableStateOf(formatSec(range.endSec))
    }

    LaunchedEffect(file.uri) {
        if (durationMs > 0 && file.info?.videoCodec != null) {
            frames = Thumbnails.strip(context, file.uri, durationMs)
        }
    }
    // Loads the chosen file into the player on the given
    // surface: used when the texture first appears, and again
    // from the view update when the chosen file changes under a
    // live texture. Switching files stops the old one here, so
    // nothing keeps playing into the next file.
    fun loadCurrent(mp: MediaPlayer, surface: Surface) {
        val uri = fileUriState.value
        loadedUri = uri
        prepared = false
        playing = false
        mp.reset()
        mp.setSurface(surface)
        runCatching {
            mp.setDataSource(context, uri)
            mp.prepareAsync()
        }.onFailure { playing = false }
    }

    // Leaving the trimmer releases the player, off the main
    // thread: releasing on it can block, and the card leaves in
    // the middle of a scroll, where a block is a visible hitch.
    DisposableEffect(Unit) {
        onDispose {
            val mp = player
            player = null
            if (mp != null) {
                Thread { runCatching { mp.release() } }.start()
            }
        }
    }
    // The playhead follows the player, and the selection is what
    // plays: reaching the end handle pauses and rewinds to the
    // start handle, ready to play the same part again.
    LaunchedEffect(playing, file.uri) {
        if (!playing) return@LaunchedEffect
        val mp = player ?: return@LaunchedEffect
        while (true) {
            // The player can be released under this loop when
            // the card leaves in the middle of play: stop then.
            val pos = try {
                mp.currentPosition
            } catch (e: IllegalStateException) {
                break
            }
            positionMs = pos
            val endMs = (rangeState.value.endSec * 1000).toInt()
            if (endMs > 0 && pos >= endMs) {
                mp.pause()
                playing = false
                val startMs = (rangeState.value.startSec * 1000).toInt()
                mp.seekTo(startMs)
                positionMs = startMs
                break
            }
            delay(100)
        }
    }

    fun seekPreview(sec: Double) {
        val mp = player ?: return
        if (prepared) {
            val ms = (sec * 1000).toInt()
            runCatching { mp.seekTo(ms) }
            positionMs = ms
        }
    }

    fun togglePlay() {
        val mp = player ?: return
        if (!prepared) return
        if (playing) {
            mp.pause()
            playing = false
        } else {
            val startMs = (rangeState.value.startSec * 1000).toInt()
            val endMs = (rangeState.value.endSec * 1000).toInt()
            if (mp.currentPosition < startMs ||
                (endMs > 0 && mp.currentPosition >= endMs)
            ) {
                mp.seekTo(startMs)
                positionMs = startMs
            }
            mp.start()
            playing = true
        }
    }

    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
        Column(
            Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // The batch, one chip per file: tap one and the whole
            // trimmer below becomes that file.
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(files, key = { it.uri.toString() }) { f ->
                    val selected = f.uri == file.uri
                    var thumb by remember(f.uri) {
                        mutableStateOf(Thumbnails.cached(f.uri))
                    }
                    LaunchedEffect(f.uri) {
                        if (thumb == null && f.info?.videoCodec != null) {
                            thumb = Thumbnails.load(context, f.uri)
                        }
                    }
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme
                                        .surfaceContainerHigh
                                },
                            )
                            .clickable { onSelectFile(f.uri) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        thumb?.let {
                            Image(
                                it.asImageBitmap(),
                                contentDescription = null,
                                modifier = Modifier
                                    .size(width = 40.dp, height = 24.dp)
                                    .clip(RoundedCornerShape(6.dp)),
                                contentScale = ContentScale.Crop,
                            )
                        }
                        Text(
                            f.name,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 130.dp),
                        )
                    }
                }
            }
            // The live preview, with its one control and the
            // running time over it.
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black),
            ) {
                AndroidView(
                    factory = { ctx ->
                        TextureView(ctx).also { tv ->
                            textureView = tv
                            tv.surfaceTextureListener =
                                object :
                                    TextureView.SurfaceTextureListener {
                                    override fun onSurfaceTextureAvailable(
                                        st: SurfaceTexture,
                                        width: Int,
                                        height: Int,
                                    ) {
                                        val mp = player ?: MediaPlayer()
                                            .also { created ->
                                                created.setOnPreparedListener { p ->
                                                    prepared = true
                                                    p.seekTo(
                                                        (rangeState.value
                                                            .startSec * 1000)
                                                            .toInt(),
                                                    )
                                                }
                                                created
                                                    .setOnCompletionListener {
                                                        playing = false
                                                    }
                                                created.setOnErrorListener {
                                                        _, _, _ ->
                                                    playing = false
                                                    true
                                                }
                                                created
                                                    .setOnVideoSizeChangedListener {
                                                            _, vw, vh ->
                                                        textureView?.let {
                                                            fitPreview(
                                                                it, vw, vh,
                                                            )
                                                        }
                                                    }
                                                player = created
                                            }
                                        if (loadedUri !=
                                            fileUriState.value
                                        ) {
                                            loadCurrent(
                                                mp, Surface(st),
                                            )
                                        } else {
                                            // The texture went away
                                            // and came back (the card
                                            // scrolled out and in):
                                            // same file, just give
                                            // the player its surface
                                            // again.
                                            mp.setSurface(Surface(st))
                                        }
                                    }

                                    override fun onSurfaceTextureSizeChanged(
                                        st: SurfaceTexture,
                                        width: Int,
                                        height: Int,
                                    ) {
                                        val mp = player ?: return
                                        if (mp.videoWidth > 0) {
                                            textureView?.let {
                                                fitPreview(
                                                    it,
                                                    mp.videoWidth,
                                                    mp.videoHeight,
                                                )
                                            }
                                        }
                                    }

                                    override fun onSurfaceTextureDestroyed(
                                        st: SurfaceTexture,
                                    ): Boolean {
                                        player?.setSurface(null)
                                        return true
                                    }

                                    override fun onSurfaceTextureUpdated(
                                        st: SurfaceTexture,
                                    ) = Unit
                                }
                        }
                    },
                    update = { tv ->
                        val mp = player
                        if (mp != null && tv.isAvailable &&
                            loadedUri != file.uri
                        ) {
                            tv.surfaceTexture?.let { st ->
                                loadCurrent(mp, Surface(st))
                            }
                        }
                        if (mp != null && mp.videoWidth > 0) {
                            fitPreview(
                                tv, mp.videoWidth, mp.videoHeight,
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
                IconButton(
                    onClick = { togglePlay() },
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(
                            MaterialTheme.colorScheme.surface
                                .copy(alpha = 0.85f),
                        ),
                ) {
                    Icon(
                        if (playing) {
                            Icons.Filled.Pause
                        } else {
                            Icons.Filled.PlayArrow
                        },
                        contentDescription = null,
                    )
                }
                if (durationMs > 0) {
                    Text(
                        "${formatDurationMs(positionMs.toLong())} | " +
                            formatDurationMs(durationMs),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black.copy(alpha = 0.55f))
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            if (durationSec > 0) {
                TrimStrip(
                    frames = frames,
                    durationSec = durationSec,
                    range = range,
                    positionMs = positionMs,
                    prepared = prepared,
                    onRangeChange = { newRange ->
                        onRangeChange(newRange)
                        startText = formatSec(newRange.startSec)
                        endText = formatSec(newRange.endSec)
                    },
                    onSeek = { sec -> seekPreview(sec) },
                    onHandleSeek = { sec -> seekPreview(sec) },
                )
            }
            // The same range as exact seconds: on a long file a
            // drag lands seconds away from the point, the fields
            // land on it.
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = startText,
                    onValueChange = { text ->
                        startText = text
                        text.toDoubleOrNull()?.let { v ->
                            val hi = (range.endSec - 0.1)
                                .coerceAtLeast(0.0)
                            val c = v.coerceIn(0.0, hi)
                            onRangeChange(TrimRange(c, range.endSec))
                            seekPreview(c)
                        }
                    },
                    label = { Text(stringResource(R.string.trim_start)) },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                    ),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = endText,
                    onValueChange = { text ->
                        endText = text
                        text.toDoubleOrNull()?.let { v ->
                            val hi = if (durationSec > 0) {
                                durationSec
                            } else {
                                Double.MAX_VALUE
                            }
                            val c = v.coerceIn(range.startSec + 0.1, hi)
                            onRangeChange(TrimRange(range.startSec, c))
                            seekPreview(c)
                        }
                    },
                    label = { Text(stringResource(R.string.trim_end)) },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                    ),
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/**
 * The filmstrip: the file's frames in a row, the parts outside
 * the selection dimmed, a handle at each end of the selection,
 * and the playhead over it all. Dragging works on the whole
 * strip: the handle nearer the finger is the one that moves.
 * The gesture is claimed in the initial pass, before the tab
 * pager or the list can see it, but only once the drag proves
 * horizontal; a vertical drag is handed back untouched, so the
 * page still scrolls from the strip.
 */
@Composable
private fun TrimStrip(
    frames: List<Bitmap>,
    durationSec: Double,
    range: TrimRange,
    positionMs: Int,
    prepared: Boolean,
    onRangeChange: (TrimRange) -> Unit,
    onSeek: (Double) -> Unit,
    onHandleSeek: (Double) -> Unit,
) {
    val rangeState = rememberUpdatedState(range)
    var widthPx by remember { mutableStateOf(0) }
    val density = LocalDensity.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    val gesture = Modifier.pointerInput(durationSec, isRtl) {
        awaitEachGesture {
            val down = awaitFirstDown(
                requireUnconsumed = false,
                pass = PointerEventPass.Initial,
            )
            val width = widthPx.toFloat()
            if (width <= 0f) return@awaitEachGesture
            // Pointer x is always physical, measured from the
            // left, while the strip's own layout mirrors in RTL:
            // the frames run right to left and the dim boxes sit
            // at the layout ends. The gesture therefore reads
            // every touch in time coordinates, mirrored when the
            // layout is, so the handle under the finger is the
            // one that moves in both directions. Without this,
            // a Persian drag moved the opposite handle.
            fun timeX(x: Float): Float = if (isRtl) width - x else x
            fun secAt(x: Float): Double =
                (timeX(x) / width * durationSec).coerceIn(0.0, durationSec)
            val startX =
                (rangeState.value.startSec / durationSec * width).toFloat()
            val endX =
                (rangeState.value.endSec / durationSec * width).toFloat()
            val downX = timeX(down.position.x)
            val dragStart = abs(downX - startX) <= abs(downX - endX)
            var decided = false
            var dragging = false
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes
                    .firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) {
                    // A plain tap seeks the preview to that point.
                    if (!dragging) onSeek(secAt(down.position.x))
                    break
                }
                val dx = change.position.x - down.position.x
                val dy = change.position.y - down.position.y
                if (!decided) {
                    when {
                        abs(dx) > viewConfiguration.touchSlop &&
                            abs(dx) > abs(dy) -> {
                            decided = true
                            dragging = true
                        }
                        abs(dy) > viewConfiguration.touchSlop -> break
                    }
                }
                if (dragging) {
                    change.consume()
                    val sec = roundToTenth(secAt(change.position.x))
                    val r = rangeState.value
                    if (dragStart) {
                        val ns = sec
                            .coerceAtMost(r.endSec - 0.1)
                            .coerceAtLeast(0.0)
                        if (ns != r.startSec) {
                            onRangeChange(TrimRange(ns, r.endSec))
                            onHandleSeek(ns)
                        }
                    } else {
                        val ne = sec
                            .coerceAtLeast(r.startSec + 0.1)
                            .coerceAtMost(durationSec)
                        if (ne != r.endSec) {
                            onRangeChange(TrimRange(r.startSec, ne))
                            onHandleSeek(ne)
                        }
                    }
                }
            }
        }
    }

    Box(
        Modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .onSizeChanged { widthPx = it.width }
            .then(gesture),
    ) {
        if (frames.isNotEmpty()) {
            Row(Modifier.fillMaxSize()) {
                frames.forEach { frame ->
                    Image(
                        frame.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                }
            }
        }
        if (widthPx > 0) {
            val startX = (range.startSec / durationSec * widthPx).toFloat()
            val endX = (range.endSec / durationSec * widthPx).toFloat()
            // Drawn offsets are physical too, so in RTL the
            // handles and the playhead sit at the mirrored
            // position, over the dim edges the layout already
            // mirrors.
            fun physX(timePx: Float): Float =
                if (isRtl) widthPx - timePx else timePx
            Box(
                Modifier
                    .width(with(density) { startX.toDp() })
                    .fillMaxHeight()
                    .background(Color.Black.copy(alpha = 0.55f)),
            )
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .width(with(density) { (widthPx - endX).toDp() })
                    .fillMaxHeight()
                    .background(Color.Black.copy(alpha = 0.55f)),
            )
            if (prepared) {
                val playX =
                    (positionMs / 1000.0 / durationSec * widthPx).toFloat()
                Box(
                    Modifier
                        .offset { IntOffset(physX(playX).toInt() - 1, 0) }
                        .width(2.dp)
                        .fillMaxHeight()
                        .background(Color.White),
                )
            }
            TrimHandle(xPx = physX(startX), density = density)
            TrimHandle(xPx = physX(endX), density = density)
        }
    }
}

/** One selection handle: a primary bar with a light grip line. */
@Composable
private fun TrimHandle(
    xPx: Float,
    density: androidx.compose.ui.unit.Density,
) {
    Box(
        Modifier
            .offset { IntOffset((xPx - with(density) { 7.dp.toPx() }).toInt(), 0) }
            .width(14.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(4.dp))
            .background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .width(2.dp)
                .height(24.dp)
                .background(
                    MaterialTheme.colorScheme.onPrimary
                        .copy(alpha = 0.8f),
                ),
        )
    }
}
