package io.github.justvisiting992.mediaconverter.ui.update

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.justvisiting992.mediaconverter.ui.components.OneLineShrinkText
import io.github.justvisiting992.mediaconverter.R
import io.github.justvisiting992.mediaconverter.core.update.UpdateController
import io.github.justvisiting992.mediaconverter.ui.components.IconBadge
import io.github.justvisiting992.mediaconverter.ui.components.InfoChip
import io.github.justvisiting992.mediaconverter.ui.components.OnGradientTextShadow
import io.github.justvisiting992.mediaconverter.ui.components.formatSizeBytes

/**
 * The update card: a floating card over a dimmed screen, in the
 * style of the feature tour's cards. It appears when the checker
 * finds a newer release on GitHub. The only ways out are its two
 * buttons: Download & Install, or Download Later (which remembers
 * the version and does not ask again for it).
 */
@Composable
fun UpdateDialog(controller: UpdateController) {
    val info by controller.dialogInfo.collectAsState()
    val current = info ?: return
    val progress by controller.progress.collectAsState()
    val scheme = MaterialTheme.colorScheme

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.linearGradient(
                        listOf(scheme.primaryContainer, scheme.tertiaryContainer),
                    ),
                )
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                IconBadge(
                    icon = Icons.Filled.Download,
                    container = scheme.primary,
                    content = scheme.onPrimary,
                    size = 44.dp,
                )
                Column {
                    Text(
                        stringResource(R.string.update_available),
                        style = MaterialTheme.typography.titleLarge
                            .copy(shadow = OnGradientTextShadow),
                        fontWeight = FontWeight.Bold,
                        color = scheme.onPrimaryContainer,
                    )
                    Text(
                        stringResource(R.string.update_on_github),
                        style = MaterialTheme.typography.bodyMedium
                            .copy(shadow = OnGradientTextShadow),
                        color = scheme.onPrimaryContainer,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                InfoChip(stringResource(R.string.update_version, current.version))
                if (current.sizeBytes > 0) {
                    InfoChip(formatSizeBytes(current.sizeBytes))
                }
            }
            if (current.notes.isNotBlank()) {
                // The changelog scrolls inside a capped area, so a
                // long note is fully readable and the card keeps
                // its size.
                Box(
                    modifier = Modifier
                        .heightIn(max = 180.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    Text(
                        current.notes,
                        style = MaterialTheme.typography.bodyMedium
                            .copy(shadow = OnGradientTextShadow),
                        color = scheme.onPrimaryContainer,
                    )
                }
            }
            if (progress != null) {
                val fraction = progress ?: 0f
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LinearProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        stringResource(R.string.update_downloading, (fraction * 100).toInt()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onPrimaryContainer,
                    )
                }
            }
            // The row is two equal halves: the text button fills
            // and centers in the left half, the pill button
            // centers in the right half. Packed to the end, the
            // text button used to sit glued to the pill, right of
            // its own half's center.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (progress != null) {
                    // While the APK downloads, the way out is
                    // cancelling the download itself, not a
                    // greyed-out Download Later.
                    TextButton(
                        onClick = { controller.cancelDownload() },
                        modifier = Modifier.weight(1f),
                    ) {
                        OneLineShrinkText(
                            stringResource(R.string.update_cancel_download),
                            MaterialTheme.typography.labelLarge,
                        )
                    }
                } else {
                    TextButton(
                        onClick = { controller.postpone() },
                        modifier = Modifier.weight(1f),
                    ) {
                        OneLineShrinkText(
                            stringResource(R.string.update_later),
                            MaterialTheme.typography.labelLarge,
                        )
                    }
                }
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    GradientButton(
                        text = if (progress != null) stringResource(R.string.update_downloading_short) else stringResource(R.string.update_install),
                        enabled = progress == null,
                        onClick = { controller.downloadAndInstall() },
                    )
                }
            }
        }
    }
}

/** A pill button filled with the app's primary to tertiary
 *  gradient, like the hero panels. */
@Composable
private fun GradientButton(
    text: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(
                Brush.linearGradient(
                    listOf(scheme.primary, scheme.tertiary),
                ),
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        // One line, always: the label shrinks to fit the pill
        // instead of wrapping inside it (the two-line "Download &
        // Install" the user screenshotted).
        OneLineShrinkText(
            text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = scheme.onPrimary,
        )
    }
}
