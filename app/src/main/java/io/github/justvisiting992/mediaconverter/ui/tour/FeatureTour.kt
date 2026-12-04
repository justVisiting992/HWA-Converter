package io.github.justvisiting992.mediaconverter.ui.tour

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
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
import io.github.justvisiting992.mediaconverter.ui.theme.pureBlackOutline
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
 * An entry lives only while its element does: leaving the
 * composition removes it, so the map can never point the tour at
 * something that is no longer on the page. A target that existed
 * in an earlier state of the screen (the conversion menus of a
 * batch that is gone, a Start button that was never rebuilt) once
 * kept its last position here forever, and the tour dutifully
 * placed its card and its circle on that ghost, up at the top of
 * the screen where the element had last been seen scrolling away.
 */
object TourBounds {
    val map = mutableStateMapOf<String, Rect>()
}

/** Mark this element as a tour target under [key]. */
fun Modifier.tourTarget(key: String): Modifier = composed {
    DisposableEffect(key) {
        onDispose { TourBounds.map.remove(key) }
    }
    onGloballyPositioned { TourBounds.map[key] = it.boundsInWindow() }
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
 * sharp. The window is a true circle at every moment, animated
 * as a center and a radius: at the start of the tour, and on
 * every step that changes the tab, it closes in concentrically
 * from a circle that covers the whole screen until it wraps the
 * target, and on steps that stay on one screen it glides from
 * target to target, staying circular. At the start of the tour,
 * and again whenever a step changes the tab, the tour waits
 * about 750 ms before it commences, so the user sees the app's
 * own page plain for a brief moment, with nothing over it. The
 * backdrop never snaps in or out around that pause: it fades out
 * as the pause begins and fades back in as the step commences,
 * because a wash that vanishes in one frame is a flash. The
 * backdrop is drawn, never captured: there is no snapshot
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
    // tab, the card and the window first let the page be watched
    // plain for about 750 ms, and only then commence. The
    // backdrop fades out as the pause begins and back in as the
    // step commences (see scrimIn below): the page is bare for
    // the pause, and neither edge of the pause is a snap.
    var stepReady by remember { mutableStateOf(false) }
    // Whether the current step's window closes in from the whole
    // screen (tour start and tab changes) or glides from the
    // previous target (steps that stay on the screen).
    var fromScreen by remember { mutableStateOf(true) }
    LaunchedEffect(index) {
        val target = step.tab
        val needsSwitch = target != null && target != currentTab
        if (needsSwitch) onSelectTab(target!!)
        fromScreen = index == 0 || needsSwitch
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
        // to hold it with room to breathe: its radius is half the
        // target's own diameter (its diagonal, the smallest circle
        // that contains the target) plus a fixed 24dp margin. A
        // fixed margin, not a multiplier, so big targets get the
        // same breathing room as small ones instead of a circle
        // that swallows the page. The circle is animated as a
        // center and a radius, never as its bounding rectangle: a
        // rectangle tweened corner by corner inscribes an oval
        // that sweeps and bulges across the screen while it
        // morphs, which is the flashing black blob the recordings
        // showed on tab changes. As a center and a radius the
        // window is a true circle at every moment: closing in
        // concentrically on steps that changed the tab, gliding
        // from wherever it is now on steps that stay on the
        // screen, even mid-flight when Next is tapped early.
        // A target counts only while its center is inside the
        // window. An element can be composed yet sit outside it
        // (a list item held in the scroll cache above the visible
        // rows, a page mid-swipe), and pointing the circle and the
        // card at a place the user cannot see is worse than the
        // step's plain centered card, which is what a step with
        // no target on screen gets.
        val target = hole?.takeIf {
            it.center.x in 0f..screenW && it.center.y in 0f..screenH
        }
        val spotMarginPx = with(density) { 24.dp.toPx() }
        val spotCenter = target?.center
        val spotRadius = target?.let {
            sqrt(it.width * it.width + it.height * it.height) / 2f +
                spotMarginPx
        }
        // The center animates as two plain floats, one per axis:
        // no converter types involved.
        val centerXAnim = remember { Animatable(0f) }
        val centerYAnim = remember { Animatable(0f) }
        val radiusAnim = remember { Animatable(0f) }
        val scrimIn = remember { Animatable(0f) }
        val cardIn = remember { Animatable(0f) }
        // The backdrop's strength follows stepReady, fading in
        // both directions and never snapping: out as a watching
        // pause begins, so the page shows plain, and back in as
        // the step commences, under the closing circle and the
        // rising card. The old code cut the wash off in a single
        // frame at the tap and faded it back over the new step,
        // and that one-frame cut was a flash on every tab change.
        LaunchedEffect(stepReady) {
            scrimIn.animateTo(
                if (stepReady) 1f else 0f, tween(220),
            )
        }
        var commencedIndex by remember { mutableStateOf(-1) }
        LaunchedEffect(index, stepReady, spotCenter, spotRadius) {
            val center = spotCenter ?: return@LaunchedEffect
            val radius = spotRadius ?: return@LaunchedEffect
            if (!stepReady) return@LaunchedEffect
            if (commencedIndex == index) {
                // This step is already showing: if its target
                // shifts under the window, keep the circle glued
                // to it instead of commencing again.
                centerXAnim.snapTo(center.x)
                centerYAnim.snapTo(center.y)
                radiusAnim.snapTo(radius)
                return@LaunchedEffect
            }
            commencedIndex = index
            if (fromScreen || radiusAnim.value == 0f) {
                // Close in: the center snaps to the target and
                // the radius shrinks from a circle big enough to
                // cover the whole screen from that center, so the
                // window stays centered on the target throughout.
                val cover = listOf(
                    Offset(0f, 0f), Offset(screenW, 0f),
                    Offset(0f, screenH), Offset(screenW, screenH),
                ).maxOf { (it - center).getDistance() }
                centerXAnim.snapTo(center.x)
                centerYAnim.snapTo(center.y)
                radiusAnim.snapTo(cover)
                radiusAnim.animateTo(
                    radius, tween(550, easing = FastOutSlowInEasing),
                )
            } else {
                launch {
                    centerXAnim.animateTo(
                        center.x, tween(550, easing = FastOutSlowInEasing),
                    )
                }
                launch {
                    centerYAnim.animateTo(
                        center.y, tween(550, easing = FastOutSlowInEasing),
                    )
                }
                launch {
                    radiusAnim.animateTo(
                        radius, tween(550, easing = FastOutSlowInEasing),
                    )
                }
            }
        }
        LaunchedEffect(index, stepReady) {
            if (stepReady) {
                cardIn.snapTo(0f)
                cardIn.animateTo(1f, tween(320))
            }
        }

        // Card placement: right against the target, just below it
        // when it sits in the top half of the screen, just above it
        // otherwise; centered when the step has no target.
        val placeBelow = target != null && target.center.y < screenH * 0.5f
        val cardH = cardRect?.height ?: 0f
        val cardY: Float = when {
            target == null -> (screenH - cardH) / 2f
            placeBelow -> target.bottom + padPx + gapPx
            else -> target.top - padPx - gapPx - cardH
        }.coerceIn(marginPx, (screenH - cardH - marginPx).coerceAtLeast(marginPx))

        // The backdrop: the theme's colors as a gradient at 80%
        // strength, with the spotlight circle left out of the
        // fill so the target itself shows through, live and sharp.
        // The Canvas stays composed for the whole tour; its layer
        // alpha is scrimIn, which is 0 through a watching pause,
        // so then the page stands plain with nothing over it, and
        // no window is cut until the step commences.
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
            if (stepReady && spotCenter != null) {
                val cx = centerXAnim.value
                val cy = centerYAnim.value
                val r = radiusAnim.value
                val path = Path().apply {
                    addRect(Rect(Offset.Zero, size))
                    addOval(Rect(cx - r, cy - r, cx + r, cy + r))
                    fillType = PathFillType.EvenOdd
                }
                drawPath(path, gradient)
            } else {
                drawRect(gradient)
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
                .pureBlackOutline(RoundedCornerShape(24.dp))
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
