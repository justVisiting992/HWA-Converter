package io.github.justvisiting992.mediaconverter.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.justvisiting992.mediaconverter.R
import io.github.justvisiting992.mediaconverter.ui.theme.pureBlackOutline

/**
 * Starts an intent from a composable, on the real hosting Activity.
 *
 * The UI composes under the language-wrapped configuration context
 * (AppLocale, provided as LocalContext), which is not an Activity
 * and cannot start activities: the platform refuses the call, and a
 * runCatching around it hides the refusal completely, which is how
 * the queue card's Open and Share buttons sat dead. The view's
 * context chain does hold the Activity, so the starter walks it
 * from LocalView. When no Activity is found it falls back to a
 * new-task launch on the composition context rather than failing
 * silently.
 */
@Composable
fun rememberActivityStarter(): (Intent) -> Unit {
    val context = LocalContext.current
    val view = LocalView.current
    return remember(context, view) {
        { intent: Intent ->
            val activity = view.context.findHostActivity()
            if (activity != null) {
                activity.startActivity(intent)
            } else {
                context.startActivity(
                    intent.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) },
                )
            }
        }
    }
}

/** The Activity in this context's wrapper chain, or null. */
fun Context.findHostActivity(): Activity? {
    var ctx: Context? = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

/**
 * The legibility shadow for text that sits on the app's gradient
 * surfaces (hero panels, gradient job cards, the update card): a
 * whisper, black at 22 percent, two pixels down, slightly blurred.
 * A gradient's contrast changes behind the text, so a flat color
 * alone cannot guarantee readability everywhere on it; this can,
 * without ever looking like an effect. Text on plain surfaces gets
 * no shadow at all. (Legibility pass, user request, 2026-11-28.)
 */
val OnGradientTextShadow = Shadow(
    color = Color.Black.copy(alpha = 0.22f),
    offset = Offset(0f, 2f),
    blurRadius = 4f,
)

/**
 * Small shared building blocks in the app's current design language,
 * the one borrowed from the friendliest modern Android apps: a big
 * gradient hero panel for the headline fact, tinted squircle icon
 * badges that color-code sections, and small tonal chips for facts.
 * All static shapes and brushes: no blur, no per-frame work.
 */

/** A section's icon in a tinted squircle, the color-coding device. */
@Composable
fun IconBadge(
    icon: ImageVector,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(container),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(size * 0.55f),
        )
    }
}

/** A small tonal pill carrying one fact ("H.264 HW", "1920×1080"). */
@Composable
fun InfoChip(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 9.dp, vertical = 3.dp),
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * The hero panel: a large rounded gradient surface for the screen's
 * headline fact. The gradient runs between the theme's two container
 * tones, so every color template gets its own hero and the template's
 * on-container colors stay readable on it.
 */
@Composable
fun HeroPanel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    listOf(scheme.primaryContainer, scheme.tertiaryContainer),
                ),
            )
            .padding(20.dp),
        content = content,
    )
}

/**
 * The app's card. A plain Material card, plus one behaviour: while
 * pure black is in effect it draws the theme gradient as a 1 dp
 * outline, because there the card's black surface would otherwise
 * vanish into the black background. Every card in the app goes
 * through here so the outline is one decision, made once.
 */
@Composable
fun HwaCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    colors: CardColors = CardDefaults.cardColors(),
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.pureBlackOutline(shape),
        shape = shape,
        colors = colors,
        content = content,
    )
}

/**
 * A chooser chip in the app's own selected style. The chosen chip
 * wears the same soft gradient as a chosen preset row, secondary
 * container into primary container, so every color template
 * recolors it with the theme; the unchosen chip stays a plain
 * outlined pill. For panels that offer a row of values: codecs,
 * containers, sizes, formats.
 */
@Composable
fun GradientChip(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(percent = 50)
    Row(
        modifier = modifier
            .clip(shape)
            .then(
                if (selected) {
                    Modifier.background(
                        Brush.linearGradient(
                            listOf(
                                scheme.secondaryContainer,
                                scheme.primaryContainer,
                            ),
                        ),
                    )
                } else {
                    Modifier.border(1.dp, scheme.outline, shape)
                },
            )
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
    ) {
        if (selected) {
            Icon(
                Icons.Filled.Check,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
        }
        label()
    }
}

/** "24:41" or "1:02:03". */
fun formatDurationMs(durationMs: Long): String {
    val totalSec = durationMs / 1000
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) {
        "%d:%02d:%02d".format(h, m, s)
    } else {
        "%d:%02d".format(m, s)
    }
}

/** "67.1 MB", "812 KB". */
fun formatSizeBytes(bytes: Long): String = when {
    bytes >= 1_000_000_000 -> "%.1f GB".format(bytes / 1e9)
    bytes >= 1_000_000 -> "%.1f MB".format(bytes / 1e6)
    bytes >= 1_000 -> "%.0f KB".format(bytes / 1e3)
    else -> "$bytes B"
}

/**
 * Time left for a running job, from how far it is and how fast it is
 * going: "≈ 45 s left", "≈ 3 min left", "≈ 1 h 5 min left". Null when
 * any input is missing, an estimate is never invented. Resolved
 * through [context] so the words follow the app's language.
 */
fun formatEtaLeft(
    context: android.content.Context,
    durationMs: Long?,
    fraction: Float?,
    speed: Double?,
): String? {
    if (durationMs == null || fraction == null || speed == null) return null
    if (fraction <= 0f || speed <= 0) return null
    val remainingSec = (durationMs / 1000.0) * (1f - fraction) / speed
    if (remainingSec < 1) return context.getString(R.string.eta_done)
    val total = remainingSec.toLong()
    return when {
        total < 60 -> context.getString(R.string.eta_sec_left, total)
        total < 3600 -> context.getString(R.string.eta_min_left, total / 60)
        else -> context.getString(
            R.string.eta_h_min_left,
            total / 3600,
            (total % 3600) / 60,
        )
    }
}

/**
 * A font size shared by a group of [OneLineShrinkText]s, provided
 * by the chip grid: when one label in the group has to shrink to
 * fit its cell, the whole group adopts the smaller size, so the
 * labels in a group always render at one size instead of the
 * long word ("Original") shrinking alone next to full-size
 * numbers. The shared value only ever moves down, in the same
 * steps the single-text shrink uses, and never below its floor,
 * so the group settles instead of oscillating.
 */
val LocalOneLineGroupSize =
    compositionLocalOf<MutableState<Float>?> { null }

/**
 * A text that never wraps: it starts at its style's size and
 * shrinks until it fits its bounds on one line, so the element
 * holding it stays exactly one line tall in every language and
 * for every value. A wrapped label broke the update dialog's
 * install button into two lines, and a wrapped component name
 * broke the hardware rows mid-word: both are this text now.
 */
@Composable
fun OneLineShrinkText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
) {
    val groupSize = LocalOneLineGroupSize.current
    var sizeSp by remember(text, style.fontSize) {
        mutableStateOf(style.fontSize.value)
    }
    val effectiveSp = if (groupSize != null) {
        minOf(sizeSp, groupSize.value)
    } else {
        sizeSp
    }
    Text(
        text = text,
        style = style.copy(fontSize = effectiveSp.sp),
        modifier = modifier,
        color = color,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        maxLines = 1,
        softWrap = false,
        onTextLayout = { result ->
            if (result.hasVisualOverflow && effectiveSp > 10f) {
                val next = (effectiveSp * 0.9f).coerceAtLeast(10f)
                if (groupSize != null) {
                    if (next < groupSize.value) {
                        groupSize.value = next
                    }
                } else {
                    sizeSp = next
                }
            }
        },
    )
}

/**
 * Expected output size for a queued job, computed from the bitrates
 * pinned in its own command (-b:v / -b:a) times the input duration.
 * Null when the command pins no bitrate (CRF quality modes, stream
 * copy), those sizes genuinely cannot be known up front.
 */
fun estimateOutputBytes(command: List<String>, durationMs: Long?): Long? {
    if (durationMs == null || durationMs <= 0) return null
    fun bitrateAfter(flag: String): Long? {
        val i = command.indexOf(flag)
        if (i < 0 || i + 1 >= command.size) return null
        val raw = command[i + 1]
        return if (raw.endsWith("k")) {
            raw.dropLast(1).toLongOrNull()?.times(1000)
        } else {
            raw.toLongOrNull()
        }
    }
    val totalBps = listOfNotNull(bitrateAfter("-b:v"), bitrateAfter("-b:a")).sum()
    if (totalBps <= 0) return null
    return totalBps * durationMs / 8000
}
