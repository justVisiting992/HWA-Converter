package io.github.justvisiting992.mediaconverter.ui.tour

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector4D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.TwoWayConverter
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.justvisiting992.mediaconverter.R
import io.github.justvisiting992.mediaconverter.Tab
import kotlin.coroutines.resume
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/** Anchor keys for the UI elements the tour points at. */
object TourKeys {
    const val ADD_FILES = "add_files"
    const val START = "start"
    const val PRESETS = "presets"
    const val NAV_QUEUE = "nav_queue"
    const val HARDWARE_HERO = "hardware_hero"
    const val NAV_SETTINGS = "nav_settings"
}

/** One target's bounds, and when they were reported. */
data class TourBound(val rect: Rect, val atNanos: Long)

/**
 * Where tour targets are on screen, in window coordinates, reported by
 * the targets themselves as they are composed. Snapshot state: the
 * tour recomposes the moment a target appears after a tab switch.
 * Entries keep their report time because a tab switch leaves the old
 * screen's entries behind: the tour must be able to tell bounds that
 * were reported after its switch request from stale ones.
 */
object TourBounds {
    val map = mutableStateMapOf<String, TourBound>()
}

/** Mark this element as a tour target under [key]. */
fun Modifier.tourTarget(key: String): Modifier = onGloballyPositioned {
    TourBounds.map[key] = TourBound(it.boundsInWindow(), System.nanoTime())
}

/** Animates a [Rect] corner by corner. */
private val RectConverter = object : TwoWayConverter<Rect, AnimationVector4D> {
    override val convertFromVector: (AnimationVector4D) -> Rect =
        { v -> Rect(v.v1, v.v2, v.v3, v.v4) }
    override val convertToVector: (Rect) -> AnimationVector4D =
        { r -> AnimationVector4D(r.left, r.top, r.right, r.bottom) }
}

/** Remembers whether the first-run tour has been completed. */
object TourPrefs {
    private const val PREFS = "feature_tour"
    private const val KEY = "seen"

    fun seen(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY, false)

    fun markSeen(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY, true).apply()
    }
}

private data class TourStep(
    val tab: Tab?,
    val targetKey: String?,
    @StringRes val titleRes: Int,
    @StringRes val bodyRes: Int,
)

private val TOUR_STEPS = listOf(
    TourStep(
        tab = null, targetKey = null,
        titleRes = R.string.tour_welcome_title,
        bodyRes = R.string.tour_welcome_body,
    ),
    TourStep(
        tab = Tab.CONVERT, targetKey = TourKeys.PRESETS,
        titleRes = R.string.tour_pick_title,
        bodyRes = R.string.tour_pick_body,
    ),
    TourStep(
        tab = Tab.CONVERT, targetKey = TourKeys.ADD_FILES,
        titleRes = R.string.tour_add_title,
        bodyRes = R.string.tour_add_body,
    ),
    TourStep(
        tab = Tab.CONVERT, targetKey = TourKeys.START,
        titleRes = R.string.tour_start_title,
        bodyRes = R.string.tour_start_body,
    ),
    TourStep(
        tab = Tab.CONVERT, targetKey = TourKeys.NAV_QUEUE,
        titleRes = R.string.tour_queue_title,
        bodyRes = R.string.tour_queue_body,
    ),
    TourStep(
        tab = Tab.HARDWARE, targetKey = TourKeys.HARDWARE_HERO,
        titleRes = R.string.tour_hardware_title,
        bodyRes = R.string.tour_hardware_body,
    ),
    TourStep(
        tab = Tab.SETTINGS, targetKey = TourKeys.NAV_SETTINGS,
        titleRes = R.string.tour_settings_title,
        bodyRes = R.string.tour_settings_body,
    ),
    TourStep(
        tab = null, targetKey = null,
        titleRes = R.string.tour_done_title,
        bodyRes = R.string.tour_done_body,
    ),
)

/** The activity hosting this composition, unwrapping locale wrappers. */
private fun Context.findActivity(): Activity? {
    var ctx: Context? = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

/**
 * One soft snapshot of the window, blurred: the window is captured at
 * full size, scaled down hard, and box blurred twice. The result is
 * only ever drawn stretched back to full size, which is what makes
 * it read as a pleasant blur. Null when the capture is unavailable
 * (before API 26, or the system refuses), so the caller can fall back
 * to the plain dim.
 */
private suspend fun captureBlurredBackdrop(activity: Activity): Bitmap? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null
    val decor = activity.window.decorView
    val w = decor.width
    val h = decor.height
    if (w <= 0 || h <= 0) return null
    val full = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val ok = suspendCancellableCoroutine { cont ->
        try {
            PixelCopy.request(
                activity.window,
                full,
                { result: Int ->
                    if (cont.isActive) {
                        cont.resume(result == PixelCopy.SUCCESS)
                    }
                },
                Handler(Looper.getMainLooper()),
            )
        } catch (e: Exception) {
            if (cont.isActive) cont.resume(false)
        }
    }
    if (!ok) {
        full.recycle()
        return null
    }
    return withContext(Dispatchers.Default) {
        val small = Bitmap.createScaledBitmap(
            full,
            (w / 6).coerceAtLeast(1),
            (h / 6).coerceAtLeast(1),
            true,
        )
        full.recycle()
        boxBlur(small, 3)
        boxBlur(small, 3)
        small
    }
}

/** A simple separable box blur over the bitmap's pixels, in place. */
private fun boxBlur(bmp: Bitmap, radius: Int) {
    val w = bmp.width
    val h = bmp.height
    if (w <= 0 || h <= 0 || radius <= 0) return
    val src = IntArray(w * h)
    bmp.getPixels(src, 0, w, 0, 0, w, h)
    val dst = IntArray(w * h)
    val window = (radius * 2 + 1).toFloat()
    // Horizontal pass.
    for (y in 0 until h) {
        var a = 0
        var r = 0
        var g = 0
        var b = 0
        val row = y * w
        for (i in -radius..radius) {
            val p = src[row + i.coerceIn(0, w - 1)]
            a += android.graphics.Color.alpha(p)
            r += android.graphics.Color.red(p)
            g += android.graphics.Color.green(p)
            b += android.graphics.Color.blue(p)
        }
        for (x in 0 until w) {
            dst[row + x] = android.graphics.Color.argb(
                (a / window).roundToInt(),
                (r / window).roundToInt(),
                (g / window).roundToInt(),
                (b / window).roundToInt(),
            )
            val outP = src[row + (x - radius).coerceIn(0, w - 1)]
            val inP = src[row + (x + radius + 1).coerceIn(0, w - 1)]
            a += android.graphics.Color.alpha(inP) -
                android.graphics.Color.alpha(outP)
            r += android.graphics.Color.red(inP) -
                android.graphics.Color.red(outP)
            g += android.graphics.Color.green(inP) -
                android.graphics.Color.green(outP)
            b += android.graphics.Color.blue(inP) -
                android.graphics.Color.blue(outP)
        }
    }
    // Vertical pass.
    for (x in 0 until w) {
        var a = 0
        var r = 0
        var g = 0
        var b = 0
        for (i in -radius..radius) {
            val p = dst[i.coerceIn(0, h - 1) * w + x]
            a += android.graphics.Color.alpha(p)
            r += android.graphics.Color.red(p)
            g += android.graphics.Color.green(p)
            b += android.graphics.Color.blue(p)
        }
        for (y in 0 until h) {
            src[y * w + x] = android.graphics.Color.argb(
                (a / window).roundToInt(),
                (r / window).roundToInt(),
                (g / window).roundToInt(),
                (b / window).roundToInt(),
            )
            val outP = dst[(y - radius).coerceIn(0, h - 1) * w + x]
            val inP = dst[(y + radius + 1).coerceIn(0, h - 1) * w + x]
            a += android.graphics.Color.alpha(inP) -
                android.graphics.Color.alpha(outP)
            r += android.graphics.Color.red(inP) -
                android.graphics.Color.red(outP)
            g += android.graphics.Color.green(inP) -
                android.graphics.Color.green(outP)
            b += android.graphics.Color.blue(inP) -
                android.graphics.Color.blue(outP)
        }
    }
    bmp.setPixels(src, 0, w, 0, 0, w, h)
}

/**
 * The first-run feature tour, in the style of Google's app tours: a
 * simple card sits right against the element a step is about, with a
 * title, one short text, step dots, and Skip / Next (Got it on the
 * last step) inside the card. Behind the card the app is blurred: a
 * soft snapshot of the screen with a dark tint, and a clear window
 * over the target so the real element stays sharp and readable. On
 * every step the window opens as the whole screen and closes in from
 * the edges until it wraps the target, and the card fades in as it
 * settles. If the snapshot is unavailable the tour falls back to the
 * plain dim it always had, so it can never break.
 */
@Composable
internal fun FeatureTour(
    currentTab: Tab,
    onSelectTab: (Tab) -> Unit,
    onFinish: () -> Unit,
) {
    var index by remember { mutableStateOf(0) }
    val step = TOUR_STEPS[index]
    val isLast = index == TOUR_STEPS.lastIndex
    // The activity is found through the view: the composition's own
    // context is a localized configuration context since the language
    // work, and its wrapper chain never reaches the activity, while
    // the view always hangs off it.
    val view = LocalView.current
    // The tour renders in its own dialog window (see below), whose
    // context is the raw activity context: the language context and
    // the layout direction are captured here and handed in, so the
    // tour's texts cannot fall back to the system language.
    val localizedContext = LocalContext.current
    val layoutDirection = LocalLayoutDirection.current
    val screenKey = step.tab ?: currentTab

    // The blurred backdrop: one snapshot per screen, not per step.
    // Steps that stay on the same tab reuse it, so only tab changes
    // pay for a capture, and the spotlight glides from target to
    // target in between. The tour lives in a separate window, so the
    // snapshot of the activity window can never contain the tour:
    // nothing is hidden while capturing, the card never vanishes,
    // and the old backdrop stays up until the new one replaces it.
    var backdrop by remember { mutableStateOf<Bitmap?>(null) }
    var backdropScreen by remember { mutableStateOf<Tab?>(null) }
    var failedScreens by remember { mutableStateOf<Set<Tab>>(emptySet()) }

    LaunchedEffect(index) {
        val switched = step.tab != null && step.tab != currentTab
        val switchStart = System.nanoTime()
        if (switched) onSelectTab(step.tab!!)
        if (!switched && backdrop != null && backdropScreen == screenKey) {
            // Same screen, its backdrop is already up.
            return@LaunchedEffect
        }
        // Wait until this step's target is really on screen. After a
        // tab switch the target must report bounds written after the
        // switch was requested (the old screen's entries linger in
        // the map), and the bounds must hold still across two frames
        // before they are trusted. Bottom bar targets live outside
        // the tab content, so any present entry is already right for
        // them. The wait is capped: a step never waits forever.
        val key = step.targetKey
        if (key != null) {
            val needsFresh = switched &&
                key != TourKeys.NAV_QUEUE && key != TourKeys.NAV_SETTINGS
            val deadline = switchStart + 700_000_000L
            var lastRect: Rect? = null
            var stableFrames = 0
            while (System.nanoTime() < deadline) {
                val entry = TourBounds.map[key]
                val usable = entry != null &&
                    (!needsFresh || entry.atNanos >= switchStart)
                if (usable) {
                    if (entry!!.rect == lastRect) {
                        stableFrames++
                        if (stableFrames >= 2) break
                    } else {
                        lastRect = entry.rect
                        stableFrames = 0
                    }
                }
                withFrameNanos { }
            }
        }
        // Two settle frames, so the screen has certainly been drawn
        // as it will be captured.
        withFrameNanos { }
        withFrameNanos { }
        val activity = view.context.findActivity()
            ?: return@LaunchedEffect
        var bmp: Bitmap? = null
        var attempt = 0
        while (bmp == null && attempt < 3) {
            bmp = captureBlurredBackdrop(activity)
            attempt++
            if (bmp == null && attempt < 3) delay(60)
        }
        if (bmp != null) {
            val old = backdrop
            backdrop = bmp
            backdropScreen = screenKey
            failedScreens = failedScreens - screenKey
            if (old != null && old !== bmp) old.recycle()
        } else {
            // Only this screen falls back to the plain dim; other
            // screens keep their backdrop.
            failedScreens = failedScreens + screenKey
        }
    }

    val hole: Rect? = step.targetKey?.let { TourBounds.map[it]?.rect }
    var cardRect by remember { mutableStateOf<Rect?>(null) }
    val density = LocalDensity.current

    // The tour's own window, above the activity: snapshots of the
    // activity window never contain the tour, and this window blocks
    // every touch to the app beneath it while the tour runs.
    Dialog(
        onDismissRequest = onFinish,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
    CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalLayoutDirection provides layoutDirection,
    ) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { /* consume every touch: the tour owns the screen */ },
    ) {
        val screenW = with(density) { maxWidth.toPx() }
        val screenH = with(density) { maxHeight.toPx() }
        val marginPx = with(density) { 16.dp.toPx() }
        val gapPx = with(density) { 12.dp.toPx() }
        val padPx = with(density) { 6.dp.toPx() }
        val holeRadiusPx = with(density) { 18.dp.toPx() }
        val cardRisePx = with(density) { 12.dp.toPx() }

        // The spotlight window: one animated rect. On a fresh screen
        // it starts as the whole screen and closes in to the padded
        // target; on steps that stay on the same screen it glides
        // from wherever it is now, even mid-flight when Next is
        // tapped early, because the animation always starts from the
        // rect's current value.
        val paddedHole = hole?.let {
            Rect(
                it.left - padPx, it.top - padPx,
                it.right + padPx, it.bottom + padPx,
            )
        }
        val fullScreen = Rect(0f, 0f, screenW, screenH)
        val holeAnim = remember { Animatable(fullScreen, RectConverter) }
        val backdropIn = remember { Animatable(0f) }
        val cardIn = remember { Animatable(0f) }
        var lastBackdrop by remember { mutableStateOf<Bitmap?>(null) }
        LaunchedEffect(backdrop, paddedHole) {
            if (backdrop !== lastBackdrop) {
                lastBackdrop = backdrop
                if (backdrop != null) {
                    backdropIn.snapTo(0f)
                    backdropIn.animateTo(1f, tween(180))
                    // A fresh screen: the window opens from the
                    // whole screen again.
                    holeAnim.snapTo(fullScreen)
                }
            }
            if (backdropScreen == screenKey && paddedHole != null) {
                holeAnim.animateTo(
                    paddedHole,
                    tween(550, easing = FastOutSlowInEasing),
                )
            } else if (paddedHole == null) {
                holeAnim.snapTo(fullScreen)
            }
        }
        LaunchedEffect(index) {
            cardIn.snapTo(0f)
            cardIn.animateTo(1f, tween(320))
        }
        // The clear cut is only drawn while the backdrop on screen
        // belongs to this step's screen: mid-switch, the old blurred
        // screen shows whole until its replacement lands.
        val animatedHole = if (
            paddedHole != null && backdropScreen == screenKey
        ) {
            holeAnim.value
        } else {
            null
        }

        // Card placement: right against the target, just below it
        // when it sits in the top half of the screen, just above it
        // otherwise; centered when the step has no target.
        val placeBelow = hole != null && hole.center.y < screenH * 0.5f
        val cardH = cardRect?.height ?: 0f
        val cardY: Float = when {
            hole == null -> (screenH - cardH) / 2f
            placeBelow -> hole.bottom + padPx + gapPx
            else -> hole.top - padPx - gapPx - cardH
        }.coerceIn(marginPx, (screenH - cardH - marginPx).coerceAtLeast(marginPx))

        val bmp = backdrop
        if (bmp != null && screenKey !in failedScreens) {
                // The blurred snapshot, tinted, with a clear window
                // over the target: drawn into its own layer so the
                // clear cut reveals the live app underneath.
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = backdropIn.value },
                ) {
                    val canvas = drawContext.canvas.nativeCanvas
                    val full = RectF(0f, 0f, size.width, size.height)
                    canvas.saveLayer(full, null)
                    val paint = Paint().apply {
                        isFilterBitmap = true
                        isAntiAlias = true
                    }
                    canvas.drawBitmap(bmp, null, full, paint)
                    val tint = Paint().apply {
                        color = android.graphics.Color.argb(128, 0, 0, 0)
                    }
                    canvas.drawRect(full, tint)
                    if (animatedHole != null) {
                        val cut = animatedHole
                        val clear = Paint().apply {
                            isAntiAlias = true
                            xfermode = PorterDuffXfermode(
                                PorterDuff.Mode.CLEAR,
                            )
                        }
                        canvas.drawRoundRect(
                            RectF(cut.left, cut.top, cut.right, cut.bottom),
                            holeRadiusPx,
                            holeRadiusPx,
                            clear,
                        )
                    }
                    canvas.restore()
                }
        } else {
            // The fallback: the plain dim the tour always had, with
            // a static window over the target. Shown while this
            // screen's snapshot is on its way, and kept for the
            // screen if its capture failed for good.
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (paddedHole != null) {
                    val path = Path().apply {
                        addRect(Rect(Offset.Zero, size))
                        addRoundRect(
                            RoundRect(
                                paddedHole,
                                CornerRadius(holeRadiusPx, holeRadiusPx),
                            ),
                        )
                        fillType = PathFillType.EvenOdd
                    }
                    drawPath(path, Color.Black.copy(alpha = 0.72f))
                } else {
                    drawRect(Color.Black.copy(alpha = 0.72f))
                }
            }
        }

        run {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .offset { IntOffset(marginPx.roundToInt(), cardY.roundToInt()) }
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .graphicsLayer {
                        alpha = cardIn.value
                        translationY = (1f - cardIn.value) * cardRisePx
                    }
                    .onGloballyPositioned { cardRect = it.boundsInWindow() },
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(stringResource(step.titleRes), style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(step.bodyRes), style = MaterialTheme.typography.bodyLarge)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    ) {
                        // Step dots: the current step is a short pill,
                        // the rest are plain dots.
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        ) {
                            TOUR_STEPS.indices.forEach { i ->
                                Box(
                                    modifier = Modifier
                                        .width(if (i == index) 18.dp else 6.dp)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(
                                            if (i == index) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                                    .copy(alpha = 0.4f)
                                            },
                                        ),
                                )
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = onFinish) { Text(stringResource(R.string.tour_skip)) }
                        Button(
                            onClick = { if (isLast) onFinish() else index++ },
                        ) {
                            Text(stringResource(if (isLast) R.string.tour_got_it else R.string.tour_next))
                        }
                    }
                }
            }
        }
    }
    }
    }
}
