package io.github.justvisiting992.mediaconverter.ui.tour

import android.content.Context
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.justvisiting992.mediaconverter.R
import io.github.justvisiting992.mediaconverter.Tab
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlinx.coroutines.delay

/** Anchor keys for the UI elements the tour points at. */
object TourKeys {
    const val ADD_FILES = "add_files"
    const val START = "start"
    const val PRESETS = "presets"
    const val NAV_QUEUE = "nav_queue"
    const val HARDWARE_HERO = "hardware_hero"
    const val NAV_SETTINGS = "nav_settings"
}

/**
 * Where tour targets are on screen, in window coordinates, reported by
 * the targets themselves as they are composed. Snapshot state: the
 * tour recomposes the moment a target appears after a tab switch.
 */
object TourBounds {
    val map = mutableStateMapOf<String, Rect>()
}

/** Mark this element as a tour target under [key]. */
fun Modifier.tourTarget(key: String): Modifier = onGloballyPositioned {
    TourBounds.map[key] = it.boundsInWindow()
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
        tab = Tab.CONVERT, targetKey = TourKeys.ADD_FILES,
        titleRes = R.string.tour_add_title,
        bodyRes = R.string.tour_add_body,
    ),
    TourStep(
        tab = Tab.CONVERT, targetKey = TourKeys.PRESETS,
        titleRes = R.string.tour_pick_title,
        bodyRes = R.string.tour_pick_body,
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

/**
 * The Easy Mode tour: the same walk, minus the hardware step
 * (that tab does not exist in Easy Mode), and the Pick step in
 * plain words, with none of the hardware and software talk.
 */
private val TOUR_STEPS_EASY = listOf(
    TourStep(
        tab = null, targetKey = null,
        titleRes = R.string.tour_welcome_title,
        bodyRes = R.string.tour_welcome_body,
    ),
    TourStep(
        tab = Tab.CONVERT, targetKey = TourKeys.ADD_FILES,
        titleRes = R.string.tour_add_title,
        bodyRes = R.string.tour_add_body,
    ),
    TourStep(
        tab = Tab.CONVERT, targetKey = TourKeys.PRESETS,
        titleRes = R.string.tour_pick_title,
        bodyRes = R.string.tour_pick_body_easy,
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

/**
 * The first-run feature tour, in the style of Google's app tours: a
 * simple card sits right against the element a step is about, with a
 * title, one short text, step dots, and Skip / Next (Got it on the
 * last step) inside the card. Behind the card the app is covered by
 * a gradient in the current theme's colors at 80% transparency,
 * with a clear circular window over the target, twice the target's
 * size and centered on it, so the real element stays visible and
 * sharp. On every step the window opens as the whole screen and
 * closes in from the edges until it wraps the target, gliding from
 * target to target on steps that stay on one screen, and the card
 * fades in as it settles. At the start of the tour, and again
 * whenever a step changes the tab, the tour waits about 750 ms
 * before it commences, so the page itself gets a moment to be seen.
 * The backdrop is drawn, never captured: there is no snapshot
 * anywhere in this design, so there is nothing to race, go stale,
 * or fail.
 */
@Composable
internal fun FeatureTour(
    currentTab: Tab,
    onSelectTab: (Tab) -> Unit,
    onFinish: () -> Unit,
    expertMode: Boolean = true,
) {
    val steps = if (expertMode) TOUR_STEPS else TOUR_STEPS_EASY
    var index by remember { mutableStateOf(0) }
    // The easy list is one step shorter: never read past its end
    // if the mode flipped while the tour was open.
    val step = steps[index.coerceIn(0, steps.lastIndex)]
    val isLast = index >= steps.lastIndex

    // A step commences at once when it stays on the current tab.
    // At the start of the tour, and whenever a step changes the
    // tab, the tour first lets the page be watched for about
    // 750 ms with nothing drawn over it, and only then commences.
    var stepReady by remember { mutableStateOf(false) }
    LaunchedEffect(index) {
        val target = step.tab
        val needsSwitch = target != null && target != currentTab
        if (needsSwitch) onSelectTab(target!!)
        if (index == 0 || needsSwitch) {
            stepReady = false
            delay(750)
            stepReady = true
        } else {
            stepReady = true
        }
    }

    val hole: Rect? = step.targetKey?.let { TourBounds.map[it] }
    var cardRect by remember { mutableStateOf<Rect?>(null) }
    val density = LocalDensity.current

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
        val cardRisePx = with(density) { 12.dp.toPx() }

        // The spotlight: a circle centered on the target and sized
        // to hold it with room to breathe: its diameter is the
        // target's own diameter (its diagonal, the smallest circle
        // that contains the target) plus a fixed 24dp margin on
        // every side. A fixed margin, not a multiplier, so big
        // targets get the same breathing room as small ones instead
        // of a circle that swallows the page, animated as its
        // bounding square. On a step with a target
        // the square closes in from the whole screen; on steps that
        // stay on the same screen it glides from wherever it is now,
        // even mid-flight when Next is tapped early, because the
        // animation always starts from the rect's current value. A
        // step without a target, or one still in its watching pause,
        // resets it to the whole screen, unseen: no window is cut
        // then.
        val spotMarginPx = with(density) { 24.dp.toPx() }
        val spotRect = hole?.let {
            val diag = sqrt(it.width * it.width + it.height * it.height)
            val radius = diag / 2f + spotMarginPx
            Rect(
                it.center.x - radius, it.center.y - radius,
                it.center.x + radius, it.center.y + radius,
            )
        }
        val fullScreen = Rect(0f, 0f, screenW, screenH)
        val holeAnim = remember { Animatable(fullScreen, RectConverter) }
        val scrimIn = remember { Animatable(0f) }
        val cardIn = remember { Animatable(0f) }
        LaunchedEffect(spotRect, stepReady) {
            if (!stepReady || spotRect == null) {
                holeAnim.snapTo(fullScreen)
            } else {
                holeAnim.animateTo(
                    spotRect,
                    tween(550, easing = FastOutSlowInEasing),
                )
            }
        }
        LaunchedEffect(stepReady) {
            if (stepReady) {
                scrimIn.snapTo(0f)
                scrimIn.animateTo(1f, tween(180))
            }
        }
        LaunchedEffect(index, stepReady) {
            if (stepReady) {
                cardIn.snapTo(0f)
                cardIn.animateTo(1f, tween(320))
            }
        }
        val animatedSpot = if (spotRect != null) holeAnim.value else null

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

        // The backdrop: the theme's colors as a gradient at 80%
        // strength, with the spotlight circle left out of the
        // fill so the target itself shows through, live and sharp.
        // Nothing is drawn at all while a step is in its watching
        // pause: the page shows plain.
        if (stepReady) {
            val scheme = MaterialTheme.colorScheme
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = scrimIn.value },
            ) {
                val gradient = Brush.linearGradient(
                    colors = listOf(
                        scheme.primary.copy(alpha = 0.8f),
                        scheme.secondary.copy(alpha = 0.8f),
                        scheme.tertiary.copy(alpha = 0.8f),
                    ),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height),
                )
                if (animatedSpot != null) {
                    val path = Path().apply {
                        addRect(Rect(Offset.Zero, size))
                        addOval(animatedSpot)
                        fillType = PathFillType.EvenOdd
                    }
                    drawPath(path, gradient)
                } else {
                    drawRect(gradient)
                }
            }
        }

        if (stepReady) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier
                .offset { IntOffset(0, cardY.roundToInt()) }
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
                        steps.indices.forEach { i ->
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
