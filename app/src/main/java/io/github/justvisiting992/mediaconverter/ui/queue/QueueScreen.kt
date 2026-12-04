package io.github.justvisiting992.mediaconverter.ui.queue

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Queue
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.annotation.StringRes
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.justvisiting992.mediaconverter.R
import io.github.justvisiting992.mediaconverter.core.engine.ConversionPreset
import io.github.justvisiting992.mediaconverter.core.engine.InputInfo
import io.github.justvisiting992.mediaconverter.core.engine.PresetCommands
import io.github.justvisiting992.mediaconverter.core.queue.ConversionJob
import io.github.justvisiting992.mediaconverter.core.queue.ConversionQueue
import io.github.justvisiting992.mediaconverter.core.queue.ConversionQueueViewModel
import io.github.justvisiting992.mediaconverter.core.queue.JobStatus
import io.github.justvisiting992.mediaconverter.ui.components.HwaCard
import io.github.justvisiting992.mediaconverter.ui.theme.pureBlackOutline
import io.github.justvisiting992.mediaconverter.ui.components.IconBadge
import io.github.justvisiting992.mediaconverter.ui.components.OneLineShrinkText
import io.github.justvisiting992.mediaconverter.ui.components.rememberActivityStarter
import io.github.justvisiting992.mediaconverter.ui.components.InfoChip
import io.github.justvisiting992.mediaconverter.ui.components.OnGradientTextShadow
import io.github.justvisiting992.mediaconverter.ui.components.Thumbnails
import io.github.justvisiting992.mediaconverter.ui.components.estimateOutputBytes
import io.github.justvisiting992.mediaconverter.ui.components.formatDurationMs
import io.github.justvisiting992.mediaconverter.ui.components.formatEtaLeft
import io.github.justvisiting992.mediaconverter.ui.components.formatSizeBytes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The Queue tab: every conversion, in its own place, queued, running
 * and finished jobs as cards, with a way to clear the finished ones so
 * the list does not grow forever.
 */
@Composable
fun QueueScreen(
    modifier: Modifier = Modifier,
    queueViewModel: ConversionQueueViewModel = viewModel(),
    expertMode: Boolean = true,
) {
    val jobs by queueViewModel.jobs.collectAsState()
    val awaitingStart by queueViewModel.awaitingStart.collectAsState()
    val context = LocalContext.current
    LaunchedEffect(Unit) { queueViewModel.attach(context) }

    val hasFinished = jobs.any {
        it.status is JobStatus.Done ||
            it.status is JobStatus.Failed ||
            it.status is JobStatus.Cancelled
    }
    // Finished jobs whose original file is still on the device: the
    // only ones the Delete originals button may touch.
    val deletable = jobs.filter {
        it.status is JobStatus.Done && !it.originalDeleted
    }
    var confirmDelete by remember { mutableStateOf(false) }
    var originalsBytes by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(deletable.map { it.id }) {
        originalsBytes = withContext(Dispatchers.IO) {
            var total = 0L
            var any = false
            for (job in deletable) {
                queueViewModel.originalSizeBytes(job.inputUri)?.let {
                    total += it
                    any = true
                }
            }
            if (any) total else null
        }
    }
    // MediaStore files can demand the system's own approval before
    // they may be deleted; the answer lands here and is recorded.
    var pendingApprovalIds by remember {
        mutableStateOf<List<Long>>(emptyList())
    }
    val approvalLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        val approved = result.resultCode == Activity.RESULT_OK
        pendingApprovalIds.forEach {
            queueViewModel.markOriginal(it, approved)
        }
        pendingApprovalIds = emptyList()
    }
    val scope = rememberCoroutineScope()
    fun runDelete() {
        val targets = deletable
        scope.launch {
            val needsApproval = mutableListOf<ConversionJob>()
            for (job in targets) {
                if (queueViewModel.deleteOriginal(job) ==
                    ConversionQueue.DeleteOutcome.NEEDS_APPROVAL
                ) {
                    needsApproval += job
                }
            }
            val media = needsApproval.filter {
                it.inputUri.authority == MediaStore.AUTHORITY
            }
            (needsApproval - media.toSet()).forEach {
                queueViewModel.markOriginal(it.id, deleted = false)
            }
            if (media.isNotEmpty()) {
                if (Build.VERSION.SDK_INT >= 30) {
                    pendingApprovalIds = media.map { it.id }
                    runCatching {
                        val request = MediaStore.createDeleteRequest(
                            context.contentResolver,
                            media.map { it.inputUri },
                        )
                        approvalLauncher.launch(
                            IntentSenderRequest.Builder(request.intentSender)
                                .build(),
                        )
                    }.onFailure {
                        media.forEach {
                            queueViewModel.markOriginal(it.id, deleted = false)
                        }
                        pendingApprovalIds = emptyList()
                    }
                } else {
                    media.forEach {
                        queueViewModel.markOriginal(it.id, deleted = false)
                    }
                }
            }
        }
    }
    Box(modifier = modifier) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp, top = 16.dp,
            bottom = if (hasFinished || deletable.isNotEmpty()) {
                224.dp
            } else {
                120.dp
            },
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (awaitingStart) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = { queueViewModel.start(context) }) {
                        Icon(
                            Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.size(4.dp))
                        Text(stringResource(R.string.queue_start))
                    }
                }
            }
        }

        items(jobs, key = { it.id }) { job ->
            // Cards fade in as jobs land and fade out when they
            // are cleared, gliding over the gaps they leave.
            Box(Modifier.animateItem()) {
                JobCard(
                    job,
                    waitingToStart = awaitingStart,
                    onCancel = { queueViewModel.cancel(job.id) },
                    onSaveLog = { queueViewModel.saveLog(job.id) },
                    expertMode = expertMode,
                )
            }
        }
    }
    if (jobs.isEmpty()) {
        // The empty state stands centered in the space the user
        // actually sees: from below the status bar (the screen's
        // own top padding) to the top edge of the floating pill.
        // The pill stack measures 84 dp over the navigation inset,
        // the same measure the floating buttons clear by, so
        // reserving that much at the bottom centers the block in
        // exactly the space between the two.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 84.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(
                12.dp, Alignment.CenterVertically,
            ),
        ) {
            IconBadge(
                icon = Icons.Filled.Queue,
                container = MaterialTheme.colorScheme.surfaceContainerHigh,
                content = MaterialTheme.colorScheme.onSurfaceVariant,
                size = 52.dp,
            )
            Text(
                stringResource(R.string.queue_empty_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                stringResource(R.string.queue_empty_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    Column(
        modifier = Modifier
            .align(Alignment.BottomEnd)
            .navigationBarsPadding()
            .padding(end = 16.dp, bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.End,
    ) {
        AnimatedVisibility(
            visible = hasFinished,
            enter = fadeIn(tween(200)) +
                slideInVertically(tween(200)) { it / 2 },
            exit = fadeOut(tween(150)) +
                slideOutVertically(tween(150)) { it / 2 },
        ) {
            ExtendedFloatingActionButton(
                onClick = { queueViewModel.clearFinished() },
                    icon = {
                        Icon(Icons.Filled.ClearAll, contentDescription = null)
                    },
                    text = {
                        Text(stringResource(R.string.queue_clear_finished))
                    },
                    containerColor =
                        MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                )
            }
        AnimatedVisibility(
            visible = deletable.isNotEmpty(),
            enter = fadeIn(tween(200)) +
                slideInVertically(tween(200)) { it / 2 },
            exit = fadeOut(tween(150)) +
                slideOutVertically(tween(150)) { it / 2 },
        ) {
            ExtendedFloatingActionButton(
                onClick = { confirmDelete = true },
                    icon = {
                        Icon(Icons.Filled.Delete, contentDescription = null)
                    },
                    text = {
                        Text(
                            stringResource(
                                if (deletable.size == 1) {
                                    R.string.queue_delete_original_one
                                } else {
                                    R.string.queue_delete_originals
                                },
                            ) + " (${deletable.size})",
                        )
                    },
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor =
                        MaterialTheme.colorScheme.onErrorContainer,
                )
        }
    }
    // The dialog's strings are resolved here, in the screen's own
    // composition: a dialog window composes with the raw activity
    // context, not the app's localized one, so stringResource calls
    // inside the dialog itself would come out in the system
    // language instead of the chosen one.
    val deleteTitle = stringResource(
        if (deletable.size == 1) {
            R.string.delete_original_title_one
        } else {
            R.string.delete_originals_title
        },
    )
    val deleteBody = stringResource(R.string.delete_originals_body)
    val deleteConfirmLabel = stringResource(
        R.string.delete_originals_confirm,
    )
    val cancelLabel = stringResource(R.string.job_cancel)
    if (confirmDelete) {
        AlertDialog(
            modifier = Modifier.pureBlackOutline(
                RoundedCornerShape(28.dp),
            ),
            onDismissRequest = { confirmDelete = false },
            title = { Text(deleteTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(deleteBody)
                    Text(
                        listOfNotNull(
                            "${deletable.size}",
                            originalsBytes?.let { formatSizeBytes(it) },
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        runDelete()
                    },
                ) {
                    Text(
                        deleteConfirmLabel,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(cancelLabel)
                }
            },
        )
    }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun JobCard(
    job: ConversionJob,
    waitingToStart: Boolean = false,
    onCancel: () -> Unit,
    onSaveLog: () -> Unit = {},
    expertMode: Boolean = true,
) {
    val context = LocalContext.current
    // Intents leave through the hosting Activity: the composition
    // context is the language-wrapped configuration context, which
    // cannot start activities (see rememberActivityStarter).
    val startActivity = rememberActivityStarter()
    // Sharing a log that is not saved yet saves it first, then shares
    // when the saved URI lands on the job.
    var pendingLogShare by remember(job.id) { mutableStateOf(false) }
    var commandExpanded by remember(job.id) { mutableStateOf(false) }
    val savedLogUri = job.logUri
    LaunchedEffect(savedLogUri) {
        if (pendingLogShare && savedLogUri != null) {
            pendingLogShare = false
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_STREAM, savedLogUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, context.getString(R.string.share_debug_log_title)))
        }
    }
    // Share the debug log: share the saved file when there is one,
    // otherwise save first and share when the save lands (the effect
    // above watches for it).
    val shareLog: () -> Unit = {
        if (job.logUri != null) {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_STREAM, job.logUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(
                Intent.createChooser(
                    intent,
                    context.getString(R.string.share_debug_log_title),
                ),
            )
        } else {
            pendingLogShare = true
            onSaveLog()
        }
    }
    val info = job.inputInfo
    var thumb by remember(job.id) { mutableStateOf(Thumbnails.cached(job.inputUri)) }
    if (info?.videoCodec != null && thumb == null) {
        LaunchedEffect(job.id) { thumb = Thumbnails.load(context, job.inputUri) }
    }
    val scheme = MaterialTheme.colorScheme
    HwaCard(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
    ) {
        Column(
            Modifier
                .background(
                    Brush.linearGradient(
                        listOf(scheme.primaryContainer, scheme.secondaryContainer),
                    ),
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                if (info?.videoCodec != null) {
                    val bitmap = thumb
                    if (bitmap != null) {
                        Image(
                            bitmap.asImageBitmap(),
                            contentDescription = null,
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(16.dp)),
                            contentScale = ContentScale.Crop,
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    MaterialTheme.colorScheme.surfaceContainerHigh,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                if (info?.isImage == true) {
                                    Icons.Filled.Image
                                } else {
                                    Icons.Filled.Movie
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                Column(
                    Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        job.inputName,
                        style = MaterialTheme.typography.bodyMedium
                            .copy(shadow = OnGradientTextShadow),
                        fontWeight = FontWeight.Medium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    // The preset's name: its own label in Expert
                    // Mode; in Easy Mode the plain name of the
                    // choice it came from. Jobs whose conversion
                    // has no plain name (remux, manual) show none.
                    val presetTitleRes = if (expertMode) {
                        job.preset.labelRes
                    } else {
                        easyPresetTitleRes(job.preset)
                    }
                    if (presetTitleRes != null) {
                        Text(
                            stringResource(presetTitleRes),
                            style = MaterialTheme.typography.bodySmall
                                .copy(shadow = OnGradientTextShadow),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
            if (expertMode && info != null) {
                // Source and destination as two tall chips with a
                // flash between them. The rows correspond, so the two
                // chips always hold the same number of lines: codec
                // and format, resolution, audio, then duration and
                // size, with the destination size the estimate. What
                // the file is on the left, what it becomes on the
                // right.
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FactStack(sourceFactLines(job, info), Modifier.weight(1f))
                    // The flash between the chips: an arrow, the
                    // sign that points from what the file is to
                    // what it becomes. The auto-mirrored icon flips
                    // on its own in right-to-left languages, so in
                    // Persian it points left, from the source chip
                    // toward the destination chip as the row
                    // reverses.
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    FactStack(destFactLines(job, info), Modifier.weight(1f))
                }
            }
            if (expertMode && job.command.isNotEmpty()) {
                // The command in a rectangle like the old log box:
                // one line at a glance, and a tap expands it to the
                // full command. Another tap folds it back. A long
                // press, folded or expanded, copies the command to
                // the clipboard, so it can be run or shared anywhere.
                val clipboard = LocalClipboardManager.current
                val commandText = stringResource(R.string.job_command_prefix) +
                    PresetCommands.displayCommand(job.command)
                val copiedText = stringResource(R.string.command_copied)
                Box(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            MaterialTheme.colorScheme.surfaceContainerHigh,
                        )
                        .combinedClickable(
                            onClick = { commandExpanded = !commandExpanded },
                            onLongClick = {
                                clipboard.setText(AnnotatedString(commandText))
                                Toast.makeText(
                                    context, copiedText, Toast.LENGTH_SHORT,
                                ).show()
                            },
                        )
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    Text(
                        commandText,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (commandExpanded) {
                            Int.MAX_VALUE
                        } else {
                            1
                        },
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            when (val status = job.status) {
                is JobStatus.Queued -> Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        if (waitingToStart) {
                            stringResource(R.string.job_waiting)
                        } else {
                            stringResource(R.string.job_queued)
                        },
                        style = MaterialTheme.typography.bodyMedium
                            .copy(shadow = OnGradientTextShadow),
                    )
                    TextButton(onClick = onCancel) {
                        Text(stringResource(R.string.job_cancel))
                    }
                }
                is JobStatus.Running -> Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (status.fraction != null) {
                        val animatedFraction by animateFloatAsState(
                            targetValue = status.fraction,
                            animationSpec = tween(400),
                            label = "jobProgress",
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                "${(status.fraction * 100).toInt()}%",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                LinearProgressIndicator(
                                    progress = { animatedFraction },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                val eta = formatEtaLeft(
                                    context,
                                    info?.durationMs, status.fraction, status.speed,
                                )
                                Text(
                                    listOfNotNull(
                                        // The speed multiplier is a
                                        // technical figure: Expert
                                        // Mode only. The time left and
                                        // the size are plain and stay.
                                        (if (expertMode) status.speed else null)?.let {
                                            stringResource(
                                                R.string.job_speed,
                                                "%.1f".format(it),
                                            )
                                        },
                                        eta,
                                        status.sizeBytes?.let { formatSizeBytes(it) },
                                    ).joinToString(" · ")
                                        .ifEmpty { stringResource(R.string.job_converting) },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                        Text(
                            listOfNotNull(
                                stringResource(R.string.job_converting),
                                (if (expertMode) status.speed else null)?.let {
                                    stringResource(R.string.job_speed, "%.1f".format(it))
                                },
                                status.sizeBytes?.let { formatSizeBytes(it) },
                            ).joinToString(" · "),
                            style = MaterialTheme.typography.bodyMedium
                                .copy(shadow = OnGradientTextShadow),
                        )
                    }
                    TextButton(onClick = onCancel) {
                        Text(stringResource(R.string.job_cancel))
                    }
                }
                is JobStatus.Done -> Column {
                    Text(
                        stringResource(
                            R.string.job_saved_to,
                            job.outputFolder,
                            job.outputName,
                        ),
                        style = MaterialTheme.typography.bodyMedium
                            .copy(shadow = OnGradientTextShadow),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    job.outputSizeBytes?.let { outSize ->
                        Text(
                            formatSizeBytes(outSize),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        val inSize = job.inputInfo?.sizeBytes
                        if (inSize != null && inSize > 0) {
                            val pct = Math.round(
                                Math.abs(
                                    (outSize - inSize).toDouble() /
                                        inSize * 100,
                                ),
                            ).toInt()
                            Text(
                                when {
                                    pct == 0 -> stringResource(
                                        R.string.job_size_same,
                                    )
                                    outSize < inSize -> stringResource(
                                        R.string.job_size_smaller,
                                        "$pct%",
                                        formatSizeBytes(inSize),
                                    )
                                    else -> stringResource(
                                        R.string.job_size_larger,
                                        "$pct%",
                                        formatSizeBytes(inSize),
                                    )
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color =
                                    MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    val outUri = job.outputUri
                    if (outUri != null) {
                        val outMime = MimeTypeMap.getSingleton()
                            .getMimeTypeFromExtension(
                                job.outputName.substringAfterLast('.').lowercase(),
                            ) ?: "video/*"
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilledTonalButton(
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                onClick = {
                                runCatching {
                                    startActivity(
                                        Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(outUri, outMime)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        },
                                    )
                                }
                            }) {
                                Icon(
                                    Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.size(4.dp))
                                ButtonLabel(stringResource(R.string.job_open))
                            }
                            FilledTonalButton(
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                onClick = {
                                runCatching {
                                    val send = Intent(Intent.ACTION_SEND).apply {
                                        type = outMime
                                        putExtra(Intent.EXTRA_STREAM, outUri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    startActivity(
                                        Intent.createChooser(send, context.getString(R.string.share_file_title)),
                                    )
                                }
                            }) {
                                Icon(
                                    Icons.Filled.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.size(4.dp))
                                ButtonLabel(stringResource(R.string.job_share))
                            }
                            if (expertMode && job.debugLog != null) {
                                ShareLogButton(
                                    onClick = shareLog,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                    if (job.originalDeleted) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.Check,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint =
                                    MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.size(4.dp))
                            Text(
                                stringResource(R.string.job_original_deleted),
                                style = MaterialTheme.typography.bodySmall,
                                color =
                                    MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else if (job.originalDeleteFailed) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.Warning,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = MaterialTheme.colorScheme.error,
                            )
                            Spacer(Modifier.size(4.dp))
                            Text(
                                stringResource(
                                    R.string.job_original_delete_failed,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
                is JobStatus.Failed -> Text(
                    // The failure reason is engine language. Easy
                    // Mode shows one plain sentence instead; the
                    // reason still lives in the job's debug log.
                    if (expertMode) {
                        status.reason
                    } else {
                        stringResource(R.string.easy_job_failed)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
                is JobStatus.Cancelled -> Text(
                    stringResource(R.string.job_cancelled),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            // Failed and cancelled cards have no Open or Share, so
            // Share log stands here on its own, filling the line. On
            // done cards it sits in the button row above, right
            // after Share.
            if (expertMode && job.debugLog != null &&
                job.status !is JobStatus.Done
            ) {
                Row(Modifier.fillMaxWidth()) {
                    ShareLogButton(
                        onClick = shareLog,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/** The token right after [flag] in an ffmpeg argument list. */
private fun argAfter(cmd: List<String>, flag: String): String? {
    val i = cmd.indexOf(flag)
    return if (i >= 0 && i + 1 < cmd.size) cmd[i + 1] else null
}

/** A short container name from the probe's format string. */
private fun formatShortFromProbe(format: String?): String? {
    val f = format?.lowercase() ?: return null
    return when {
        "webm" in f -> "WEBM"
        "matroska" in f -> "MKV"
        "mp4" in f || "mov" in f -> "MP4"
        "mp3" in f -> "MP3"
        "flac" in f -> "FLAC"
        "wav" in f -> "WAV"
        "ogg" in f -> "OGG"
        else -> null
    }
}

/**
 * The source chip's four lines, in the row order both chips share:
 * codec and format, resolution, audio, duration and size.
 */
private fun sourceFactLines(
    job: ConversionJob,
    info: InputInfo,
): List<String> {
    val codec = (info.videoCodec ?: info.audioCodec)?.uppercase()
    val ext = job.inputName.substringAfterLast('.', "")
        .uppercase()
        .ifEmpty { null } ?: formatShortFromProbe(info.format)
    val line1 = listOfNotNull(
        codec,
        ext?.takeUnless { it.equals(codec, ignoreCase = true) },
    ).joinToString(" · ")
    val line2 = if (info.width != null && info.height != null) {
        "${info.width}×${info.height}"
    } else {
        "-"
    }
    val line3 = info.audioCodec?.uppercase() ?: "-"
    val line4 = listOfNotNull(
        info.durationMs?.let { formatDurationMs(it) },
        info.sizeBytes?.let { formatSizeBytes(it) },
    ).joinToString(" · ")
    return listOf(
        line1.ifEmpty { "-" },
        line2,
        line3,
        line4.ifEmpty { "-" },
    )
}

/** The short name of the audio a command produces. */
private fun destAudioShort(
    cmd: List<String>,
    info: InputInfo,
): String? {
    if ("-an" in cmd) return null
    return when (argAfter(cmd, "-c:a") ?: argAfter(cmd, "-c")) {
        "aac" -> "AAC"
        "libmp3lame" -> "MP3"
        "libopus" -> "Opus"
        "flac" -> "FLAC"
        "pcm_s16le" -> "WAV"
        "copy" -> info.audioCodec?.uppercase()
        else -> null
    }
}

/** The output's duration when the command trims, else null. */
private fun trimDurationMs(cmd: List<String>): Long? {
    val start = argAfter(cmd, "-ss")?.toDoubleOrNull()
    val end = argAfter(cmd, "-to")?.toDoubleOrNull()
    return if (start != null && end != null && end > start) {
        ((end - start) * 1000).toLong()
    } else {
        null
    }
}

private fun evenRound(v: Double): Int {
    val r = Math.round(v).toInt()
    return if (r % 2 == 0) r else r - 1
}

/** The output's resolution, following the command's scale filter. */
private fun destResolution(
    cmd: List<String>,
    srcW: Long,
    srcH: Long,
): String {
    val vf = argAfter(cmd, "-vf") ?: argAfter(cmd, "-filter:v")
        ?: return "$srcW×$srcH"
    // The GIF form: scale=480:-2, a fixed width.
    Regex("scale=(\\d+):-2").find(vf)?.let { m ->
        val w = m.groupValues[1].toLong()
        return "$w×${evenRound(srcH.toDouble() * w / srcW)}"
    }
    // The manual form: scale=-2:min(ih\,720), a height cap.
    Regex("scale=-2:min\\(ih\\\\,(\\d+)\\)").find(vf)?.let { m ->
        val maxH = m.groupValues[1].toLong()
        if (srcH <= maxH) return "$srcW×$srcH"
        return "${evenRound(srcW.toDouble() * maxH / srcH)}×$maxH"
    }
    return "$srcW×$srcH"
}

/** The output's estimated size in bytes, when one can be known. */
private fun destEstimateBytes(
    cmd: List<String>,
    info: InputInfo,
    destDurMs: Long?,
): Long? {
    if (destDurMs == null) return null
    val videoArg = argAfter(cmd, "-c:v") ?: argAfter(cmd, "-c")
    if (videoArg == "copy") {
        // A copy keeps the source's bytes, scaled by any trim.
        val srcSize = info.sizeBytes ?: return null
        val srcDur = info.durationMs ?: return null
        if (srcDur <= 0) return null
        return srcSize * destDurMs / srcDur
    }
    if ("-crf" in cmd) {
        // CRF encodes carry no usable bitrate: a "-b:v 0" beside a
        // "-crf" is a placeholder, so no honest estimate exists.
        val bv = argAfter(cmd, "-b:v")
        if (bv == null || bv == "0") return null
    }
    return estimateOutputBytes(cmd, destDurMs)
}

/**
 * The destination chip's four lines, mirroring the source's rows.
 * The facts are read from the job's own command, so they describe
 * the conversion that will actually run.
 */
private fun destFactLines(
    job: ConversionJob,
    info: InputInfo,
): List<String> {
    val cmd = job.command
    val audioOnly = "-vn" in cmd
    val outExt = job.outputName.substringAfterLast('.', "").uppercase()
    val videoCodec = when (argAfter(cmd, "-c:v") ?: argAfter(cmd, "-c")) {
        "hevc_mediacodec", "libx265" -> "HEVC"
        "h264_mediacodec", "libx264" -> "H.264"
        "vp9_mediacodec", "libvpx-vp9" -> "VP9"
        "av1_mediacodec", "libaom-av1" -> "AV1"
        "gif" -> "GIF"
        "copy" -> info.videoCodec?.uppercase()
        else -> null
    } ?: targetCodecShort(job.preset, info)
    val audioCodec = destAudioShort(cmd, info)
    val headCodec = if (audioOnly) audioCodec else videoCodec
    val line1 = listOfNotNull(
        headCodec,
        outExt.ifEmpty { null }?.takeUnless {
            it.equals(headCodec, ignoreCase = true)
        },
    ).joinToString(" · ")
    val line2 = when {
        audioOnly -> "-"
        info.width == null || info.height == null -> "-"
        else -> destResolution(cmd, info.width, info.height)
    }
    val line3 = audioCodec ?: "-"
    val destDurMs = trimDurationMs(cmd) ?: info.durationMs
    val est = destEstimateBytes(cmd, info, destDurMs)
    val line4 = listOfNotNull(
        destDurMs?.let { formatDurationMs(it) },
        est?.let { "≈ " + formatSizeBytes(it) },
    ).joinToString(" · ")
    return listOf(
        line1.ifEmpty { "-" },
        line2,
        line3,
        line4.ifEmpty { "-" },
    )
}

/** One tall chip holding all of a side's facts, one per line. */
@Composable
private fun FactStack(facts: List<String>, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        facts.forEach { fact ->
            Text(
                fact,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * A button label that never wraps: the shared one-line shrink
 * text at the label size, so the button row stays exactly one
 * line tall in every language.
 */
@Composable
private fun ButtonLabel(text: String) {
    OneLineShrinkText(text, MaterialTheme.typography.labelLarge)
}

/** The Share log action as a real themed button. */
@Composable
private fun ShareLogButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 12.dp),
    ) {
        ButtonLabel(stringResource(R.string.job_share_log))
    }
}

/**
 * The short name of what a preset produces, for the destination
 * bubble. Copy presets (remux, trim) keep the source codec, so they
 * read it from the input. Custom varies too much to name, so it
 * shows the container alone.
 */
private fun targetCodecShort(
    preset: ConversionPreset,
    info: InputInfo?,
): String? = when (preset) {
    ConversionPreset.H264_HARDWARE,
    ConversionPreset.H264_SOFTWARE -> "H.264"
    ConversionPreset.HEVC_HARDWARE,
    ConversionPreset.HEVC_SOFTWARE -> "HEVC"
    ConversionPreset.VP9_HARDWARE,
    ConversionPreset.VP9_SOFTWARE -> "VP9"
    ConversionPreset.AV1_HARDWARE,
    ConversionPreset.AV1_SOFTWARE -> "AV1"
    ConversionPreset.AUDIO_AAC -> "AAC"
    ConversionPreset.AUDIO_MP3 -> "MP3"
    ConversionPreset.AUDIO_OPUS -> "Opus"
    ConversionPreset.AUDIO_FLAC -> "FLAC"
    ConversionPreset.AUDIO_WAV -> "WAV"
    ConversionPreset.REMUX_MP4,
    ConversionPreset.REMUX_MKV,
    ConversionPreset.TRIM_COPY ->
        info?.videoCodec?.uppercase() ?: info?.audioCodec?.uppercase()
    ConversionPreset.GIF -> "GIF"
    // The edit presets encode with the best encoder on the
    // device, so the codec varies and the bubble names none.
    // Fit to size varies the same way, and an image job's format
    // comes from its input or its panel, so it names none either.
    ConversionPreset.SPEED, ConversionPreset.REVERSE,
    ConversionPreset.CUSTOM, ConversionPreset.FIT_SIZE,
    ConversionPreset.IMAGE_SHRINK, ConversionPreset.IMAGE_CONVERT ->
        null
}

/**
 * The plain name of a conversion, for Easy Mode job cards: the
 * name of the easy choice the preset belongs to. Conversions
 * with no easy counterpart (remux, manual) return null and the
 * card shows no preset line at all.
 */
@StringRes
private fun easyPresetTitleRes(preset: ConversionPreset): Int? = when (preset) {
    ConversionPreset.H264_HARDWARE, ConversionPreset.HEVC_HARDWARE,
    ConversionPreset.VP9_HARDWARE, ConversionPreset.AV1_HARDWARE ->
        R.string.easy_fast_title
    ConversionPreset.H264_SOFTWARE, ConversionPreset.HEVC_SOFTWARE,
    ConversionPreset.VP9_SOFTWARE, ConversionPreset.AV1_SOFTWARE ->
        R.string.easy_quality_title
    ConversionPreset.AUDIO_AAC, ConversionPreset.AUDIO_MP3,
    ConversionPreset.AUDIO_OPUS, ConversionPreset.AUDIO_FLAC,
    ConversionPreset.AUDIO_WAV -> R.string.easy_audio_title
    ConversionPreset.TRIM_COPY -> R.string.easy_trim_title
    ConversionPreset.GIF -> R.string.easy_gif_title
    ConversionPreset.FIT_SIZE -> R.string.easy_shrink_title
    ConversionPreset.IMAGE_SHRINK -> R.string.easy_photo_title
    ConversionPreset.REMUX_MP4, ConversionPreset.REMUX_MKV,
    ConversionPreset.SPEED, ConversionPreset.REVERSE,
    ConversionPreset.CUSTOM, ConversionPreset.IMAGE_CONVERT -> null
}
