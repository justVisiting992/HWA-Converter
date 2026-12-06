package io.github.justvisiting992.mediaconverter.ui.convert

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import android.webkit.MimeTypeMap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Gif
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Card
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import io.github.justvisiting992.mediaconverter.ui.theme.pureBlackOutline
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.justvisiting992.mediaconverter.BuildConfig
import io.github.justvisiting992.mediaconverter.R
import io.github.justvisiting992.mediaconverter.core.capability.DeviceCodecReport
import io.github.justvisiting992.mediaconverter.core.engine.ConversionPreset
import io.github.justvisiting992.mediaconverter.ui.tour.TourKeys
import io.github.justvisiting992.mediaconverter.ui.tour.tourTarget
import io.github.justvisiting992.mediaconverter.core.engine.PresetCommands
import io.github.justvisiting992.mediaconverter.core.queue.ConversionJob
import io.github.justvisiting992.mediaconverter.core.queue.ConversionQueueViewModel
import io.github.justvisiting992.mediaconverter.core.queue.JobStatus
import io.github.justvisiting992.mediaconverter.ui.components.GradientChip
import io.github.justvisiting992.mediaconverter.ui.components.HwaCard
import io.github.justvisiting992.mediaconverter.ui.components.HeroPanel
import io.github.justvisiting992.mediaconverter.ui.components.IconBadge
import io.github.justvisiting992.mediaconverter.ui.components.InfoChip
import io.github.justvisiting992.mediaconverter.ui.components.OnGradientTextShadow
import io.github.justvisiting992.mediaconverter.ui.components.LocalOneLineGroupSize
import io.github.justvisiting992.mediaconverter.ui.components.OneLineShrinkText
import io.github.justvisiting992.mediaconverter.ui.components.Thumbnails
import io.github.justvisiting992.mediaconverter.ui.components.estimateOutputBytes
import io.github.justvisiting992.mediaconverter.ui.components.formatDurationMs
import io.github.justvisiting992.mediaconverter.ui.components.formatEtaLeft
import io.github.justvisiting992.mediaconverter.ui.components.formatSizeBytes
import kotlinx.coroutines.delay

/** Preset groups, in display order, the Convert tab's menu structure. */
private data class PresetCategory(
    @StringRes val titleRes: Int,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val members: List<ConversionPreset>,
)

private fun categoriesFor(available: List<ConversionPreset>): List<PresetCategory> {
    fun group(
        @StringRes titleRes: Int,
        icon: androidx.compose.ui.graphics.vector.ImageVector,
        vararg members: ConversionPreset,
    ) = PresetCategory(titleRes, icon, members.filter { it in available })
    return listOf(
        group(
            R.string.category_hardware, Icons.Filled.Bolt,
            ConversionPreset.H264_HARDWARE, ConversionPreset.HEVC_HARDWARE,
            ConversionPreset.VP9_HARDWARE, ConversionPreset.AV1_HARDWARE,
        ),
        group(
            R.string.category_software, Icons.Filled.Code,
            ConversionPreset.H264_SOFTWARE, ConversionPreset.HEVC_SOFTWARE,
            ConversionPreset.VP9_SOFTWARE, ConversionPreset.AV1_SOFTWARE,
        ),
        group(
            R.string.category_no_reencode, Icons.Filled.ContentCopy,
            ConversionPreset.REMUX_MP4, ConversionPreset.REMUX_MKV,
            ConversionPreset.TRIM_COPY,
        ),
        group(
            R.string.category_audio, Icons.Filled.MusicNote,
            ConversionPreset.AUDIO_AAC, ConversionPreset.AUDIO_MP3,
            ConversionPreset.AUDIO_OPUS, ConversionPreset.AUDIO_FLAC,
            ConversionPreset.AUDIO_WAV,
        ),
        group(
            R.string.category_create, Icons.Filled.AutoAwesome,
            ConversionPreset.GIF, ConversionPreset.SPEED,
            ConversionPreset.REVERSE,
        ),
        group(
            R.string.category_images, Icons.Filled.Image,
            ConversionPreset.IMAGE_CONVERT,
        ),
        // Advanced stands alone, last: it is a panel of its own,
        // not one more Create preset.
        group(
            R.string.category_advanced, Icons.Filled.Tune,
            ConversionPreset.CUSTOM,
        ),
    ).filter { it.members.isNotEmpty() }
}

/**
 * The Convert tab, in three staged steps: pick files, pick a
 * conversion from the categorized menu (only what this device can
 * actually run is shown), then tap Start. Before the first pick the
 * tab shows only the hero and a line saying to pick a file; the
 * menus appear for a staged batch and leave with it, while the
 * queue works through the jobs one at a time. The Custom entry
 * opens the manual panel: container, codecs, quality, size, decode
 * path.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ConvertScreen(
    report: DeviceCodecReport?,
    modifier: Modifier = Modifier,
    queueViewModel: ConversionQueueViewModel = viewModel(),
    onStartPressed: () -> Unit = {},
    expertMode: Boolean = true,
) {
    val context = LocalContext.current

    // Connect the screen to the process-wide queue (the same one the
    // foreground service renders into the progress notification).
    LaunchedEffect(Unit) { queueViewModel.attach(context) }

    // Android 13+ needs a runtime grant before the conversion
    // notification can appear. Asked for once, when the first files
    // are picked; conversions run either way.
    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }

    // The Start gate, read through derived state: the queue's job
    // list changes on every progress tick while a conversion runs,
    // and this screen should only react when the waiting count or
    // the gate itself changes, not several times a second.
    val jobs by queueViewModel.jobs.collectAsState()
    val awaitingStart by queueViewModel.awaitingStart.collectAsState()
    val waitingCount by remember {
        derivedStateOf { jobs.count { it.status is JobStatus.Queued } }
    }

    val presets = remember(report) {
        report?.let { PresetCommands.availablePresets(it) } ?: emptyList()
    }
    val categories = remember(presets) { categoriesFor(presets) }
    // The staged batch lives in the queue view model, not in this
    // screen: the screen is destroyed on every tab switch, the view
    // model is not, so the batch survives the switch. Picking only
    // stages; the menus below belong to a staged batch, nothing is
    // pre-chosen, and Start creates the jobs.
    val stagedFiles by queueViewModel.stagedFiles.collectAsState()
    val batchPresetId by queueViewModel.batchPresetId.collectAsState()
    val cascadePlayed by queueViewModel.cascadePlayed.collectAsState()
    // Easy Mode offers only its five plain choices. A conversion
    // chosen in Expert Mode that Easy does not offer (a codec
    // preset, remux, manual) is forgotten when the mode flips, so
    // nothing invisible is set to run behind a plain menu.
    val easyPresetIds = remember {
        setOf(
            ConversionPreset.HEVC_HARDWARE.id,
            ConversionPreset.H264_HARDWARE.id,
            ConversionPreset.HEVC_SOFTWARE.id,
            ConversionPreset.AUDIO_MP3.id,
            ConversionPreset.TRIM_COPY.id,
            ConversionPreset.GIF.id,
            ConversionPreset.FIT_SIZE.id,
            ConversionPreset.IMAGE_SHRINK.id,
        )
    }
    LaunchedEffect(expertMode, batchPresetId) {
        if (!expertMode && batchPresetId != null &&
            batchPresetId !in easyPresetIds
        ) {
            queueViewModel.setBatchPreset(null)
        }
    }
    val batchPreset = presets.firstOrNull { it.id == batchPresetId }
    val staged = stagedFiles.isNotEmpty()
    // What the staged batch holds, by the probe's word, and the
    // menus follow it: a batch of only videos never offers the
    // photo conversions, a batch of only photos never offers the
    // video ones, and a mixed batch offers both, each kind then
    // converted with its own kind's conversion. A file whose probe
    // failed counts as a video, the long-standing assumption
    // everywhere else.
    val hasVideo = stagedFiles.any { it.info?.isImage != true }
    val hasImage = stagedFiles.any { it.info?.isImage == true }
    val visibleCategories = categories.filter { category ->
        if (category.members.any {
                it == ConversionPreset.IMAGE_CONVERT
            }
        ) {
            hasImage
        } else {
            hasVideo
        }
    }
    // A conversion whose side has left the batch is forgotten:
    // remove the last photo and a chosen photo conversion cannot
    // stay set behind a menu that no longer shows it, and the
    // same the other way round.
    LaunchedEffect(hasVideo, hasImage, batchPresetId) {
        val preset = batchPreset ?: return@LaunchedEffect
        val imageSide = preset == ConversionPreset.IMAGE_SHRINK ||
            preset == ConversionPreset.IMAGE_CONVERT
        if ((imageSide && !hasImage) || (!imageSide && !hasVideo)) {
            queueViewModel.setBatchPreset(null)
        }
    }
    // The staged list's entrance cascade plays once per batch.
    // When it has had time to run its longest stagger (the delay
    // is capped at six steps of 60 ms, plus the 260 ms fade), the
    // batch is marked played in the view model, and from then on
    // every item of this batch simply renders, however often the
    // list recycles it while scrolling.
    LaunchedEffect(staged) {
        if (staged && !queueViewModel.cascadePlayed.value) {
            delay(700)
            queueViewModel.markCascadePlayed()
        }
    }
    var expandedTitle by remember(categories) {
        mutableStateOf(categories.firstOrNull()?.titleRes)
    }

    // Trimming keeps a range per staged file, not one for the
    // batch: the trimmer shows one file at a time, and each file's
    // start and end are its own, kept here by file while the user
    // moves between them.
    var trimRanges by remember {
        mutableStateOf<Map<String, TrimRange>>(emptyMap())
    }
    var trimSelectedUri by remember { mutableStateOf<Uri?>(null) }
    // The trimmer works on videos only: in a mixed batch a photo
    // is never the file in the trimmer.
    val trimFile = stagedFiles.firstOrNull {
        it.uri == trimSelectedUri && it.info?.isImage != true
    } ?: stagedFiles.firstOrNull { it.info?.isImage != true }

    // Manual (Custom) panel state.
    var manualContainer by remember { mutableStateOf(PresetCommands.ManualContainer.MP4) }
    var manualVideo by remember { mutableStateOf(PresetCommands.ManualVideoCodec.HEVC_HW) }
    var manualAudio by remember { mutableStateOf(PresetCommands.ManualAudioCodec.AAC) }
    var manualBitrate by remember { mutableStateOf("") }
    var manualCrf by remember { mutableStateOf("") }
    var manualAudioBitrate by remember { mutableStateOf<Int?>(128) }
    var manualMaxHeight by remember { mutableStateOf<Int?>(null) }
    var manualHwDecode by remember { mutableStateOf(true) }
    var manualFrameRate by remember { mutableStateOf<Int?>(null) }
    var manualSwPreset by remember {
        mutableStateOf(PresetCommands.SwPreset.BALANCED)
    }
    var manualRotate by remember {
        mutableStateOf(PresetCommands.Rotate.NONE)
    }
    var manualMirror by remember {
        mutableStateOf(PresetCommands.Mirror.OFF)
    }
    var manualFramePad by remember {
        mutableStateOf(PresetCommands.FramePad.KEEP)
    }
    var manualMotionBlur by remember {
        mutableStateOf(PresetCommands.Level.OFF)
    }
    var manualVideoFadeIn by remember { mutableStateOf(0.0) }
    var manualVideoFadeOut by remember { mutableStateOf(0.0) }
    var manualSampleRate by remember { mutableStateOf<Int?>(null) }
    var manualChannels by remember { mutableStateOf<Int?>(null) }
    var manualVolume by remember { mutableStateOf(100) }
    var manualEcho by remember {
        mutableStateOf(PresetCommands.Level.OFF)
    }
    var manualDenoise by remember {
        mutableStateOf(PresetCommands.Level.OFF)
    }
    var manualAudioFadeIn by remember { mutableStateOf(0.0) }
    var manualAudioFadeOut by remember { mutableStateOf(0.0) }
    var manualReverseAudio by remember { mutableStateOf(false) }

    // The speed panel's factor: one for the whole batch, unlike
    // the trimmer's per-file ranges.
    var speedFactor by remember { mutableStateOf(1.5) }

    // The fit size panel's target: one size for the whole batch,
    // the same one-choice-per-batch shape as the speed factor.
    var targetSizeMb by remember { mutableStateOf(25) }

    // The image panel's choices, one set for the whole batch.
    var imageFormat by remember {
        mutableStateOf(PresetCommands.ImageFormat.ORIGINAL)
    }
    var imageMaxSide by remember { mutableStateOf<Int?>(null) }
    var imageQuality by remember {
        mutableStateOf(PresetCommands.ImageQuality.GOOD)
    }
    var imageKeepExif by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        if (uris.isNotEmpty() && report != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                    context, Manifest.permission.POST_NOTIFICATIONS,
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            // Stage the files in the view model, convert nothing:
            // the menus appear for them, and Start (below) creates
            // their jobs with the conversion the user picks next.
            queueViewModel.stage(context, uris)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
    // The tab's two faces crossfade: picking the first file brings
    // the staged list in over the empty state, and removing the
    // last file fades the list back out into it.
    AnimatedContent(
        targetState = staged,
        transitionSpec = {
            (fadeIn(tween(220)) +
                slideInVertically(tween(220)) { it / 10 })
                .togetherWith(fadeOut(tween(160)))
        },
        label = "stagedState",
        modifier = Modifier.fillMaxSize(),
    ) { targetStaged ->
    if (report != null && !targetStaged) {
        // Nothing staged: the hero, and the pick-first line
        // centered in the space between the hero and the bottom
        // bar, badged the way the Queue tab's empty state is.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 120.dp),
        ) {
            if (expertMode) ConvertHero(report) else EasyHero()
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    IconBadge(
                        icon = Icons.Filled.PermMedia,
                        container = MaterialTheme.colorScheme.surfaceContainerHigh,
                        content = MaterialTheme.colorScheme.onSurfaceVariant,
                        size = 52.dp,
                    )
                    Text(
                        stringResource(R.string.convert_pick_first),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }
        }
    } else {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        // With the trimmer open the list ends lower: the extra
        // bottom room lets the whole card scroll clear of the
        // floating Add files and Start buttons, which used to
        // cover the trim fields at the end of the list.
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp, top = 16.dp,
            bottom = when (batchPreset) {
                ConversionPreset.TRIM_COPY -> 236.dp
                ConversionPreset.SPEED -> 208.dp
                ConversionPreset.FIT_SIZE -> 208.dp
                ConversionPreset.IMAGE_CONVERT -> 400.dp
                else -> 120.dp
            },
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (report == null) {
            item { Text(stringResource(R.string.convert_probing)) }
        } else {
            item(key = "hero") {
                StaggeredContent(
                    index = 0, animatePlacement = false,
                    cascade = !cascadePlayed,
                ) {
                    if (expertMode) ConvertHero(report) else EasyHero()
                }
            }
            itemsIndexed(
                stagedFiles,
                key = { _, f -> f.uri.toString() },
            ) { index, file ->
                StaggeredContent(
                    index = 1 + index, animatePlacement = true,
                    cascade = !cascadePlayed,
                ) {
                    StagedFileCard(
                        file,
                        onRemove = { queueViewModel.unstage(file.uri) },
                        expertMode = expertMode,
                    )
                }
            }
            item(key = "convert_with") {
                StaggeredContent(
                    index = 1 + stagedFiles.size,
                    animatePlacement = false,
                    cascade = !cascadePlayed,
                ) {
                    Text(
                        stringResource(R.string.convert_with),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
            if (expertMode) {
            // With Advanced open, the category menus leave the
            // list: their items fade out (the StaggeredContent
            // item animation) and the panel below glides up to
            // sit right under the batch. Closing Advanced brings
            // them back and the panel glides down again.
            if (batchPreset != ConversionPreset.CUSTOM) {
            itemsIndexed(
                visibleCategories,
                key = { _, c -> c.titleRes },
            ) { index, category ->
                // The first category card doubles as the tour's
                // "presets" anchor.
                val card: @Composable () -> Unit = {
                    CategoryCard(
                        category = category,
                        selected = batchPreset,
                        expanded = expandedTitle == category.titleRes,
                        onToggle = {
                            expandedTitle =
                                if (expandedTitle == category.titleRes) null
                                else category.titleRes
                        },
                        onSelect = { preset ->
                            queueViewModel.setBatchPreset(preset.id)
                        },
                    )
                }
                StaggeredContent(
                    index = 2 + stagedFiles.size + index,
                    animatePlacement = true,
                    cascade = !cascadePlayed,
                ) {
                    if (category == visibleCategories.firstOrNull()) {
                        Box(Modifier.tourTarget(TourKeys.PRESETS)) { card() }
                    } else {
                        card()
                    }
                }
            }
            }
            item(key = "manual_panel") {
                // The placement animation is what carries the
                // panel up under the batch when the menus leave
                // and back down when they return; the visibility
                // animation only opens and closes the panel
                // itself.
                Box(
                    Modifier.animateItem(
                        fadeInSpec = null,
                        fadeOutSpec = null,
                    ),
                ) {
                AnimatedVisibility(
                    visible = batchPreset == ConversionPreset.CUSTOM,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    ManualPanel(
                        report = report,
                        onClose = { queueViewModel.setBatchPreset(null) },
                        container = manualContainer,
                        onContainer = { manualContainer = it },
                        video = manualVideo,
                        onVideo = { manualVideo = it },
                        audio = manualAudio,
                        onAudio = { manualAudio = it },
                        bitrate = manualBitrate,
                        onBitrate = { manualBitrate = it },
                        crf = manualCrf,
                        onCrf = { manualCrf = it },
                        audioBitrate = manualAudioBitrate,
                        onAudioBitrate = { manualAudioBitrate = it },
                        maxHeight = manualMaxHeight,
                        onMaxHeight = { manualMaxHeight = it },
                        hwDecode = manualHwDecode,
                        onHwDecode = { manualHwDecode = it },
                        frameRate = manualFrameRate,
                        onFrameRate = { manualFrameRate = it },
                        swPreset = manualSwPreset,
                        onSwPreset = { manualSwPreset = it },
                        rotate = manualRotate,
                        onRotate = { manualRotate = it },
                        mirror = manualMirror,
                        onMirror = { manualMirror = it },
                        framePad = manualFramePad,
                        onFramePad = { manualFramePad = it },
                        motionBlur = manualMotionBlur,
                        onMotionBlur = { manualMotionBlur = it },
                        videoFadeIn = manualVideoFadeIn,
                        onVideoFadeIn = { manualVideoFadeIn = it },
                        videoFadeOut = manualVideoFadeOut,
                        onVideoFadeOut = { manualVideoFadeOut = it },
                        sampleRate = manualSampleRate,
                        onSampleRate = { manualSampleRate = it },
                        channels = manualChannels,
                        onChannels = { manualChannels = it },
                        volume = manualVolume,
                        onVolume = { manualVolume = it },
                        echo = manualEcho,
                        onEcho = { manualEcho = it },
                        denoise = manualDenoise,
                        onDenoise = { manualDenoise = it },
                        audioFadeIn = manualAudioFadeIn,
                        onAudioFadeIn = { manualAudioFadeIn = it },
                        audioFadeOut = manualAudioFadeOut,
                        onAudioFadeOut = { manualAudioFadeOut = it },
                        reverseAudio = manualReverseAudio,
                        onReverseAudio = { manualReverseAudio = it },
                    )
                }
                }
            }
            } else {
                item(key = "easy_menu") {
                    StaggeredContent(
                        index = 2 + stagedFiles.size,
                        animatePlacement = true,
                        cascade = !cascadePlayed,
                    ) {
                        // The tour's Pick anchor, same as the first
                        // expert category card carries.
                        Box(Modifier.tourTarget(TourKeys.PRESETS)) {
                            EasyMenuCard(
                                presets = presets,
                                selectedId = batchPresetId,
                                // The plain menu follows the batch
                                // (see hasVideo / hasImage above):
                                // video choices for videos, the
                                // photo choice for photos, both
                                // for a mixed batch.
                                hasVideo = hasVideo,
                                hasImage = hasImage,
                                onSelect = { preset ->
                                    queueViewModel.setBatchPreset(preset.id)
                                },
                            )
                        }
                    }
                }
            }
            item(key = "trimmer") {
                AnimatedVisibility(
                    visible = batchPreset == ConversionPreset.TRIM_COPY,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    val file = trimFile
                    if (file != null) {
                        val durSec = (file.info?.durationMs ?: 0L) / 1000.0
                        val range = trimRanges[file.uri.toString()]
                            ?: TrimRange(0.0, durSec)
                        TrimmerCard(
                            files = stagedFiles.filter {
                                it.info?.isImage != true
                            },
                            file = file,
                            range = range,
                            onSelectFile = { trimSelectedUri = it },
                            onRangeChange = { newRange ->
                                trimRanges = trimRanges +
                                    (file.uri.toString() to newRange)
                            },
                        )
                    }
                }
            }
            item(key = "speed_panel") {
                AnimatedVisibility(
                    visible = batchPreset == ConversionPreset.SPEED,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    SpeedPanel(
                        factor = speedFactor,
                        onSelect = { speedFactor = it },
                    )
                }
            }
            item(key = "fit_size_panel") {
                AnimatedVisibility(
                    visible = batchPreset == ConversionPreset.FIT_SIZE,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    FitSizePanel(
                        targetMb = targetSizeMb,
                        onSelect = { targetSizeMb = it },
                    )
                }
            }
            item(key = "image_panel") {
                AnimatedVisibility(
                    visible = batchPreset == ConversionPreset.IMAGE_CONVERT,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    ImagePanel(
                        format = imageFormat,
                        onFormat = { imageFormat = it },
                        maxSide = imageMaxSide,
                        onMaxSide = { imageMaxSide = it },
                        quality = imageQuality,
                        onQuality = { imageQuality = it },
                        keepExif = imageKeepExif,
                        onKeepExif = { imageKeepExif = it },
                    )
                }
            }
            }
        }
    }
    }
    if (report != null) {
        // The action stack, floating above the navigation pill:
        // Add files on top; Start below it once a staged batch has
        // its conversion, and a second Start for jobs already
        // waiting on the gate. Nothing converts until Start.
        // The stack is measured from the same navigation-bar inset
        // the pill floats above, not from the screen's edge: the
        // pill is 60 dp tall with a 12 dp margin, so 84 dp leaves
        // a 12 dp gap on every phone. A flat offset from the edge
        // put the buttons under the pill on Samsung, whose nav
        // inset is much larger than Xiaomi's gesture bar.
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 16.dp, bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.End,
        ) {
            ExtendedFloatingActionButton(
                onClick = {
                    picker.launch(arrayOf("video/*", "audio/*", "image/*"))
                },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.add_files)) },
                modifier = Modifier.tourTarget(TourKeys.ADD_FILES),
            )
            AnimatedVisibility(
                visible = staged && batchPreset != null,
                enter = fadeIn(tween(200)) +
                    slideInVertically(tween(200)) { it / 2 },
                exit = fadeOut(tween(150)) +
                    slideOutVertically(tween(150)) { it / 2 },
            ) {
                ExtendedFloatingActionButton(
                    onClick = {
                        batchPreset?.let { preset ->
                            val rep = report ?: return@let
                            if (preset == ConversionPreset.TRIM_COPY) {
                                // Trimming commits one file at a
                                // time: the file in the trimmer goes
                                // to the queue with its own range
                                // and starts, leaves the batch, and
                                // the trimmer lands on the next file
                                // by itself. No file can reach the
                                // queue untrimmed, and the rest of
                                // the batch is never swept in unset.
                                val file = trimFile ?: return@let
                                val durSec =
                                    (file.info?.durationMs ?: 0L) / 1000.0
                                val range = trimRanges[file.uri.toString()]
                                    ?: TrimRange(0.0, durSec)
                                val wasLast = stagedFiles.size == 1
                                queueViewModel.addJobs(
                                    context = context,
                                    uris = listOf(file.uri),
                                    preset = preset,
                                    report = rep,
                                    // Both ends always go: the
                                    // trim build refuses a range
                                    // with a missing end, and the
                                    // range's own end defaults to
                                    // the file's end.
                                    trimStartSeconds = range.startSec,
                                    trimEndSeconds = range.endSec,
                                    manual = null,
                                )
                                queueViewModel.start(context)
                                trimRanges =
                                    trimRanges - file.uri.toString()
                                queueViewModel.unstage(file.uri)
                                // The last file committed: the
                                // batch is done, land on the Queue
                                // like an ordinary Start.
                                if (wasLast) onStartPressed()
                            } else {
                            val manual = if (preset == ConversionPreset.CUSTOM) {
                                PresetCommands.ManualOptions(
                                    container = manualContainer,
                                    video = manualVideo,
                                    audio = manualAudio,
                                    videoBitrateKbps = manualBitrate.toIntOrNull(),
                                    crf = manualCrf.toIntOrNull(),
                                    audioBitrateKbps = manualAudioBitrate,
                                    maxHeight = manualMaxHeight,
                                    hardwareDecode = manualHwDecode,
                                    frameRate = manualFrameRate,
                                    swPreset = manualSwPreset,
                                    rotate = manualRotate,
                                    mirror = manualMirror,
                                    framePad = manualFramePad,
                                    motionBlur = manualMotionBlur,
                                    videoFadeInSec = manualVideoFadeIn,
                                    videoFadeOutSec = manualVideoFadeOut,
                                    sampleRate = manualSampleRate,
                                    channels = manualChannels,
                                    volumePercent = manualVolume,
                                    echo = manualEcho,
                                    denoise = manualDenoise,
                                    audioFadeInSec = manualAudioFadeIn,
                                    audioFadeOutSec = manualAudioFadeOut,
                                    reverseAudio = manualReverseAudio,
                                )
                            } else {
                                null
                            }
                            // A mixed batch converts each file
                            // with its own kind's conversion: the
                            // chosen one where it fits, and the
                            // other kind's plain default where it
                            // does not, so no file is refused for
                            // sharing a batch with the other kind.
                            // A single-kind batch is exactly the
                            // old path: one call, the chosen
                            // conversion, every file.
                            val imageSide = preset ==
                                ConversionPreset.IMAGE_SHRINK ||
                                preset == ConversionPreset.IMAGE_CONVERT
                            val videoFiles = stagedFiles.filter {
                                it.info?.isImage != true
                            }
                            val imageFiles = stagedFiles.filter {
                                it.info?.isImage == true
                            }
                            val imageOptions =
                                PresetCommands.ImageOptions(
                                    format = imageFormat,
                                    maxSide = imageMaxSide,
                                    quality = imageQuality,
                                    keepExif = imageKeepExif,
                                )
                            if (videoFiles.isNotEmpty()) {
                                val videoPreset = if (!imageSide) {
                                    preset
                                } else {
                                    presets.firstOrNull {
                                        it == ConversionPreset.HEVC_HARDWARE
                                    } ?: presets.firstOrNull {
                                        it == ConversionPreset.H264_HARDWARE
                                    } ?: presets.firstOrNull {
                                        it == ConversionPreset.HEVC_SOFTWARE
                                    }
                                }
                                if (videoPreset != null) {
                                    queueViewModel.addJobs(
                                        context = context,
                                        uris = videoFiles.map { it.uri },
                                        preset = videoPreset,
                                        report = rep,
                                        trimStartSeconds = null,
                                        trimEndSeconds = null,
                                        manual = if (
                                            videoPreset ==
                                                ConversionPreset.CUSTOM
                                        ) {
                                            manual
                                        } else {
                                            null
                                        },
                                        // The factor goes only with
                                        // the speed preset, the way
                                        // trim times go only with
                                        // trim; the same discipline
                                        // for the target size, which
                                        // goes only with Fit to size.
                                        speedFactor = if (
                                            videoPreset ==
                                                ConversionPreset.SPEED
                                        ) {
                                            speedFactor
                                        } else {
                                            null
                                        },
                                        targetSizeMb = if (
                                            videoPreset ==
                                                ConversionPreset.FIT_SIZE
                                        ) {
                                            targetSizeMb
                                        } else {
                                            null
                                        },
                                        image = null,
                                    )
                                }
                            }
                            if (imageFiles.isNotEmpty()) {
                                val photoPreset = when {
                                    preset ==
                                        ConversionPreset.IMAGE_CONVERT ->
                                        ConversionPreset.IMAGE_CONVERT
                                    preset ==
                                        ConversionPreset.IMAGE_SHRINK ->
                                        ConversionPreset.IMAGE_SHRINK
                                    expertMode ->
                                        ConversionPreset.IMAGE_CONVERT
                                    else -> ConversionPreset.IMAGE_SHRINK
                                }
                                queueViewModel.addJobs(
                                    context = context,
                                    uris = imageFiles.map { it.uri },
                                    preset = photoPreset,
                                    report = rep,
                                    trimStartSeconds = null,
                                    trimEndSeconds = null,
                                    manual = null,
                                    speedFactor = null,
                                    targetSizeMb = null,
                                    // The panel's options go only
                                    // with an image conversion.
                                    image = if (
                                        photoPreset ==
                                            ConversionPreset.IMAGE_CONVERT
                                    ) {
                                        imageOptions
                                    } else {
                                        null
                                    },
                                )
                            }
                            queueViewModel.start(context)
                            // The batch is the queue's now: the tab
                            // goes back to waiting for the next pick.
                            queueViewModel.clearStaging()
                            onStartPressed()
                            }
                        }
                    },
                    icon = {
                        Icon(
                            if (batchPreset == ConversionPreset.TRIM_COPY) {
                                Icons.Filled.ContentCut
                            } else {
                                Icons.Filled.PlayArrow
                            },
                            contentDescription = null,
                        )
                    },
                    text = {
                        Text(
                            when {
                                batchPreset == ConversionPreset.TRIM_COPY ->
                                    stringResource(R.string.start_trimming)
                                stagedFiles.size == 1 ->
                                    stringResource(R.string.start_conversion)
                                else -> stringResource(
                                    R.string.start_conversions_n,
                                    stagedFiles.size,
                                )
                            },
                        )
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.tourTarget(TourKeys.START),
                )
            }
            AnimatedVisibility(
                visible = awaitingStart,
                enter = fadeIn(tween(200)) +
                    slideInVertically(tween(200)) { it / 2 },
                exit = fadeOut(tween(150)) +
                    slideOutVertically(tween(150)) { it / 2 },
            ) {
                ExtendedFloatingActionButton(
                    onClick = {
                        queueViewModel.start(context)
                        onStartPressed()
                    },
                    icon = { Icon(Icons.Filled.PlayArrow, contentDescription = null) },
                    text = {
                        Text(
                            if (waitingCount == 1) {
                                stringResource(R.string.start_conversion)
                            } else {
                                stringResource(
                                    R.string.start_conversions_n,
                                    waitingCount,
                                )
                            },
                        )
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }
    }
    }
}

/**
 * One staged file's card, between the hero and the conversion
 * menus: the frame the queue cards use, the file's name, and the
 * probed facts in the fact lines' own format: codec and container,
 * resolution, then duration and size.
 */
@Composable
private fun StagedFileCard(
    file: ConversionQueueViewModel.StagedFile,
    onRemove: () -> Unit,
    expertMode: Boolean = true,
) {
    val context = LocalContext.current
    var thumb by remember(file.uri) { mutableStateOf(Thumbnails.cached(file.uri)) }
    LaunchedEffect(file.uri) { thumb = Thumbnails.load(context, file.uri) }
    val info = file.info
    val resolution = info?.let {
        if (it.width != null && it.height != null) {
            "${it.width}×${it.height}"
        } else {
            null
        }
    }
    val codecLine = info?.let {
        val codec = (it.videoCodec ?: it.audioCodec)?.uppercase()
        val ext = file.name.substringAfterLast('.', "")
            .uppercase()
            .ifEmpty { null }
        listOfNotNull(
            codec,
            ext?.takeUnless { e -> e.equals(codec, ignoreCase = true) },
            resolution,
        ).joinToString(" · ")
    } ?: ""
    // A still picture has no duration to show: its line is the
    // dimensions (in Easy Mode; Expert's codec line above already
    // carries them) and the size.
    val metaLine = info?.let {
        if (it.isImage) {
            listOfNotNull(
                if (expertMode) null else resolution,
                it.sizeBytes?.let { s -> formatSizeBytes(s) },
            )
        } else {
            listOfNotNull(
                it.durationMs?.let { d -> formatDurationMs(d) },
                it.sizeBytes?.let { s -> formatSizeBytes(s) },
            )
        }.joinToString(" · ")
    } ?: ""
    HwaCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val frame = thumb
            if (frame != null) {
                Image(
                    bitmap = frame.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 96.dp, height = 54.dp)
                        .clip(RoundedCornerShape(8.dp)),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(width = 96.dp, height = 54.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            MaterialTheme.colorScheme.surfaceContainerHigh,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        when {
                            info?.isImage == true -> Icons.Filled.Image
                            info?.videoCodec != null -> Icons.Filled.Movie
                            else -> Icons.Filled.MusicNote
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    file.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                // The codec and resolution line is technical
                // detail: Expert Mode only. Duration and size
                // below it are plain facts and stay in both.
                if (expertMode && codecLine.isNotEmpty()) {
                    Text(
                        codecLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (metaLine.isNotEmpty()) {
                    Text(
                        metaLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            // The remove button sits at the row's end edge: the
            // right in left-to-right languages, the left in
            // right-to-left ones, because the row follows the
            // layout direction.
            IconButton(onClick = onRemove) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = stringResource(R.string.staged_remove),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** One expandable menu section of presets. */
@Composable
private fun CategoryCard(
    category: PresetCategory,
    selected: ConversionPreset?,
    expanded: Boolean,
    onToggle: () -> Unit,
    onSelect: (ConversionPreset) -> Unit,
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "chevron",
    )
    val chosen = category.members.firstOrNull { it == selected }
    // Two categories hold a single entry that is itself a whole
    // panel: Advanced (the settings panel) and Images (Convert
    // photo). Opening the card to reveal that one row, which then
    // opens the panel, is a menu inside a menu; these cards select
    // their entry directly instead, and never expand.
    val directEntry = category.members.singleOrNull()
        ?.takeIf {
            it == ConversionPreset.CUSTOM ||
                it == ConversionPreset.IMAGE_CONVERT
        }
    val scheme = MaterialTheme.colorScheme
    // Every category badge wears one of the theme's three vivid
    // colors themselves, not the muted container tones: the
    // containers read washed out side by side. Two rules hold the
    // set together: never a surface color (in Pure Black the
    // surfaces are black, so a badge on one loses its background
    // entirely, which is what happened to the Advanced icon), and
    // neighbours in the menu never share a family, so two cards in
    // a row never wear a similar color. No re-encode is the one
    // that had to move: it sits between Software (tertiary) and
    // Audio (secondary), so primary is its only family that
    // clashes with neither neighbour.
    val (badgeContainer, badgeContent) = when (category.titleRes) {
        R.string.category_hardware -> scheme.primary to scheme.onPrimary
        R.string.category_software -> scheme.tertiary to scheme.onTertiary
        R.string.category_no_reencode -> scheme.primary to scheme.onPrimary
        R.string.category_audio -> scheme.secondary to scheme.onSecondary
        R.string.category_create -> scheme.primary to scheme.onPrimary
        R.string.category_images -> scheme.tertiary to scheme.onTertiary
        R.string.category_advanced -> scheme.secondary to scheme.onSecondary
        else -> scheme.secondary to scheme.onSecondary
    }
    HwaCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (directEntry != null) {
                            onSelect(directEntry)
                        } else {
                            onToggle()
                        }
                    }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                IconBadge(category.icon, badgeContainer, badgeContent)
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(category.titleRes),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (chosen != null) {
                        Text(
                            stringResource(chosen.labelRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                if (directEntry == null) {
                    Icon(
                        Icons.Filled.KeyboardArrowDown,
                        contentDescription = null,
                        modifier = Modifier.rotate(chevronRotation),
                    )
                }
            }
            AnimatedVisibility(
                visible = expanded && directEntry == null,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(Modifier.padding(bottom = 8.dp)) {
                    category.members.forEach { preset ->
                        PresetRow(
                            preset = preset,
                            selected = preset == selected,
                            onClick = { onSelect(preset) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetRow(
    preset: ConversionPreset,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    // The chosen preset wears a full rounded highlight instead of a
    // check mark: a soft gradient in the hero panel's style, but in
    // the theme's secondary family, so the two never read as the
    // same element. Both colors come from the theme, so every color
    // scheme recolors the highlight with it.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.dp)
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
                    Modifier
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column {
            Text(
                stringResource(preset.labelRes),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            )
            AnimatedVisibility(
                visible = selected,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Text(
                    stringResource(preset.descriptionRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

/** The speed factors the panel offers, with their chip labels. */
private val SPEED_FACTORS: List<Pair<Double, String>> = listOf(
    0.25 to "0.25×",
    0.5 to "0.5×",
    0.75 to "0.75×",
    1.25 to "1.25×",
    1.5 to "1.5×",
    2.0 to "2×",
    4.0 to "4×",
)

/**
 * The Speed panel: one factor for the whole batch, picked from
 * chips the way the manual panel picks its options.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SpeedPanel(
    factor: Double,
    onSelect: (Double) -> Unit,
) {
    HwaCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
        Column(
            Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                stringResource(R.string.preset_speed_label),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SPEED_FACTORS.forEach { (value, label) ->
                    FilterChip(
                        selected = factor == value,
                        onClick = { onSelect(value) },
                        label = { Text(label) },
                    )
                }
            }
        }
    }
}

/** The sizes the Fit to size panel offers, in megabytes. */
private val FIT_SIZES_MB: List<Int> = listOf(8, 16, 25, 50, 100)

/**
 * The Fit to size panel (Easy Mode's Make it smaller): one target
 * size for the whole batch, picked from chips the way the speed
 * panel picks its factor. The engine choice stays automatic, so
 * the panel holds nothing but the size itself.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FitSizePanel(
    targetMb: Int,
    onSelect: (Int) -> Unit,
) {
    HwaCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
        Column(
            Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                stringResource(R.string.fit_pick_size),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FIT_SIZES_MB.forEach { mb ->
                    FilterChip(
                        selected = targetMb == mb,
                        onClick = { onSelect(mb) },
                        label = { Text("$mb MB") },
                    )
                }
            }
        }
    }
}

/** The longest-side caps the image panel offers, with labels. */
private val IMAGE_SIDES: List<Pair<Int?, String>> = listOf(
    null to "",
    2160 to "2160",
    1440 to "1440",
    1080 to "1080",
    720 to "720",
)

/**
 * The image panel (Expert Mode): output format, longest-side cap,
 * quality for the lossy formats, and whether the photo's EXIF
 * details are copied onto the output or left off it. One set of
 * choices for the whole batch.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ImagePanel(
    format: PresetCommands.ImageFormat,
    onFormat: (PresetCommands.ImageFormat) -> Unit,
    maxSide: Int?,
    onMaxSide: (Int?) -> Unit,
    quality: PresetCommands.ImageQuality,
    onQuality: (PresetCommands.ImageQuality) -> Unit,
    keepExif: Boolean,
    onKeepExif: (Boolean) -> Unit,
) {
    HwaCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
        Column(
            Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                stringResource(R.string.img_format),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = format ==
                        PresetCommands.ImageFormat.ORIGINAL,
                    onClick = {
                        onFormat(PresetCommands.ImageFormat.ORIGINAL)
                    },
                    label = {
                        Text(stringResource(R.string.img_keep_original))
                    },
                )
                FilterChip(
                    selected = format == PresetCommands.ImageFormat.JPEG,
                    onClick = {
                        onFormat(PresetCommands.ImageFormat.JPEG)
                    },
                    label = { Text("JPEG") },
                )
                FilterChip(
                    selected = format == PresetCommands.ImageFormat.PNG,
                    onClick = {
                        onFormat(PresetCommands.ImageFormat.PNG)
                    },
                    label = { Text("PNG") },
                )
                FilterChip(
                    selected = format == PresetCommands.ImageFormat.GIF,
                    onClick = {
                        onFormat(PresetCommands.ImageFormat.GIF)
                    },
                    label = { Text("GIF") },
                )
                // AVIF rides the libaom encoder inside the modern
                // engine; the legacy engine's build has none, so
                // the chip is not offered there.
                if (!BuildConfig.LEGACY_ENGINE) {
                    FilterChip(
                        selected = format ==
                            PresetCommands.ImageFormat.AVIF,
                        onClick = {
                            onFormat(PresetCommands.ImageFormat.AVIF)
                        },
                        label = { Text("AVIF") },
                    )
                }
                FilterChip(
                    selected = format == PresetCommands.ImageFormat.WEBP,
                    onClick = {
                        onFormat(PresetCommands.ImageFormat.WEBP)
                    },
                    label = { Text("WebP") },
                )
                FilterChip(
                    selected = format == PresetCommands.ImageFormat.BMP,
                    onClick = {
                        onFormat(PresetCommands.ImageFormat.BMP)
                    },
                    label = { Text("BMP") },
                )
                FilterChip(
                    selected = format == PresetCommands.ImageFormat.TIFF,
                    onClick = {
                        onFormat(PresetCommands.ImageFormat.TIFF)
                    },
                    label = { Text("TIFF") },
                )
                FilterChip(
                    selected = format == PresetCommands.ImageFormat.QOI,
                    onClick = {
                        onFormat(PresetCommands.ImageFormat.QOI)
                    },
                    label = { Text("QOI") },
                )
            }
            Text(
                stringResource(R.string.img_max_side),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IMAGE_SIDES.forEach { (side, label) ->
                    FilterChip(
                        selected = maxSide == side,
                        onClick = { onMaxSide(side) },
                        label = {
                            Text(
                                if (side == null) {
                                    stringResource(
                                        R.string.img_keep_original,
                                    )
                                } else {
                                    label
                                },
                            )
                        },
                    )
                }
            }
            Text(
                stringResource(R.string.img_quality),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = quality ==
                        PresetCommands.ImageQuality.HIGH,
                    onClick = {
                        onQuality(PresetCommands.ImageQuality.HIGH)
                    },
                    label = {
                        Text(stringResource(R.string.img_quality_high))
                    },
                )
                FilterChip(
                    selected = quality ==
                        PresetCommands.ImageQuality.GOOD,
                    onClick = {
                        onQuality(PresetCommands.ImageQuality.GOOD)
                    },
                    label = {
                        Text(stringResource(R.string.img_quality_good))
                    },
                )
                FilterChip(
                    selected = quality ==
                        PresetCommands.ImageQuality.SMALL,
                    onClick = {
                        onQuality(PresetCommands.ImageQuality.SMALL)
                    },
                    label = {
                        Text(stringResource(R.string.img_quality_small))
                    },
                )
            }
            Text(
                stringResource(R.string.img_exif),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = !keepExif,
                    onClick = { onKeepExif(false) },
                    label = {
                        Text(stringResource(R.string.img_exif_remove))
                    },
                )
                FilterChip(
                    selected = keepExif,
                    onClick = { onKeepExif(true) },
                    label = {
                        Text(stringResource(R.string.img_exif_keep))
                    },
                )
            }
        }
    }
}

/** The Custom panel: every manual choice, grouped and labelled. */
@Composable
private fun ManualPanel(
    report: DeviceCodecReport,
    onClose: () -> Unit,
    container: PresetCommands.ManualContainer,
    onContainer: (PresetCommands.ManualContainer) -> Unit,
    video: PresetCommands.ManualVideoCodec,
    onVideo: (PresetCommands.ManualVideoCodec) -> Unit,
    audio: PresetCommands.ManualAudioCodec,
    onAudio: (PresetCommands.ManualAudioCodec) -> Unit,
    bitrate: String,
    onBitrate: (String) -> Unit,
    crf: String,
    onCrf: (String) -> Unit,
    audioBitrate: Int?,
    onAudioBitrate: (Int?) -> Unit,
    maxHeight: Int?,
    onMaxHeight: (Int?) -> Unit,
    hwDecode: Boolean,
    onHwDecode: (Boolean) -> Unit,
    frameRate: Int?,
    onFrameRate: (Int?) -> Unit,
    swPreset: PresetCommands.SwPreset,
    onSwPreset: (PresetCommands.SwPreset) -> Unit,
    rotate: PresetCommands.Rotate,
    onRotate: (PresetCommands.Rotate) -> Unit,
    mirror: PresetCommands.Mirror,
    onMirror: (PresetCommands.Mirror) -> Unit,
    framePad: PresetCommands.FramePad,
    onFramePad: (PresetCommands.FramePad) -> Unit,
    motionBlur: PresetCommands.Level,
    onMotionBlur: (PresetCommands.Level) -> Unit,
    videoFadeIn: Double,
    onVideoFadeIn: (Double) -> Unit,
    videoFadeOut: Double,
    onVideoFadeOut: (Double) -> Unit,
    sampleRate: Int?,
    onSampleRate: (Int?) -> Unit,
    channels: Int?,
    onChannels: (Int?) -> Unit,
    volume: Int,
    onVolume: (Int) -> Unit,
    echo: PresetCommands.Level,
    onEcho: (PresetCommands.Level) -> Unit,
    denoise: PresetCommands.Level,
    onDenoise: (PresetCommands.Level) -> Unit,
    audioFadeIn: Double,
    onAudioFadeIn: (Double) -> Unit,
    audioFadeOut: Double,
    onAudioFadeOut: (Double) -> Unit,
    reverseAudio: Boolean,
    onReverseAudio: (Boolean) -> Unit,
) {
    val videoOptions = PresetCommands.ManualVideoCodec.entries.filter { codec ->
        when (codec) {
            PresetCommands.ManualVideoCodec.H264_HW ->
                report.hasHardwareEncoder(DeviceCodecReport.MIME_AVC)
            PresetCommands.ManualVideoCodec.HEVC_HW ->
                report.hasHardwareEncoder(DeviceCodecReport.MIME_HEVC)
            PresetCommands.ManualVideoCodec.VP9_HW ->
                report.hasHardwareEncoder(DeviceCodecReport.MIME_VP9)
            PresetCommands.ManualVideoCodec.AV1_HW ->
                report.hasHardwareEncoder(DeviceCodecReport.MIME_AV1)
            else -> true
        }
    }
    // One option row open at a time across the whole panel. The
    // panel is a list of closed rows now, and opening one closes
    // the previous, so it never grows back into a wall of chips.
    // This state has exactly one writer: the row headers, through
    // toggleRow.
    var openRow by remember { mutableStateOf<String?>(null) }
    val toggleRow: (String) -> Unit = { key ->
        openRow = if (openRow == key) null else key
    }
    val scheme = MaterialTheme.colorScheme
    val isHw = video == PresetCommands.ManualVideoCodec.H264_HW ||
        video == PresetCommands.ManualVideoCodec.HEVC_HW
    val isSw = video == PresetCommands.ManualVideoCodec.H264_SW ||
        video == PresetCommands.ManualVideoCodec.HEVC_SW ||
        video == PresetCommands.ManualVideoCodec.VP9_SW ||
        video == PresetCommands.ManualVideoCodec.AV1_SW
    val reencodes = video != PresetCommands.ManualVideoCodec.COPY &&
        video != PresetCommands.ManualVideoCodec.NONE
    val audioEncodes = audio == PresetCommands.ManualAudioCodec.AAC ||
        audio == PresetCommands.ManualAudioCodec.MP3 ||
        audio == PresetCommands.ManualAudioCodec.OPUS
    val sampleRateLabels = mapOf(
        48000 to "48k", 44100 to "44.1k", 32000 to "32k", 16000 to "16k",
    )
    HwaCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
        Column(
            Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    stringResource(R.string.manual_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                // With Advanced open it is the only menu on the
                // screen, so it carries its own way back: closing
                // it clears the choice and the menus return.
                IconButton(onClick = onClose) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = stringResource(
                            R.string.manual_close,
                        ),
                    )
                }
            }

            ManualSection(
                icon = Icons.Filled.Movie,
                badgeContainer = scheme.primary,
                badgeContent = scheme.onPrimary,
                title = stringResource(R.string.manual_video),
            ) {
                OptionRow(
                    title = stringResource(R.string.manual_video_codec),
                    value = stringResource(video.labelRes),
                    body = stringResource(R.string.manual_video_codec_body),
                    open = openRow == "video_codec",
                    onToggle = { toggleRow("video_codec") },
                ) {
                    ChipGrid(items = videoOptions, columns = 2) { codec, chipModifier ->
                        GradientChip(
                            selected = video == codec,
                            onClick = { onVideo(codec) },
                            modifier = chipModifier,
                            label = {
                                    OneLineShrinkText(
                                        text = stringResource(codec.labelRes),
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                            },
                        )
                    }
                }
                AnimatedHeight(visible = video != PresetCommands.ManualVideoCodec.NONE) {
                    OptionRow(
                        title = stringResource(R.string.manual_container),
                        value = container.label,
                        body = stringResource(R.string.manual_container_body),
                        open = openRow == "container",
                        onToggle = { toggleRow("container") },
                    ) {
                        ChipGrid(
                            items = PresetCommands.ManualContainer.entries,
                            columns = 3,
                        ) { entry, chipModifier ->
                            GradientChip(
                                selected = container == entry,
                                onClick = { onContainer(entry) },
                                modifier = chipModifier,
                                label = {
                                    OneLineShrinkText(
                                        text = entry.label,
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                },
                            )
                        }
                    }
                }
                AnimatedHeight(visible = isHw || isSw) {
                    OptionRow(
                        title = stringResource(R.string.manual_quality),
                        value = if (isHw) {
                            if (bitrate.isBlank()) {
                                stringResource(R.string.manual_auto)
                            } else {
                                "$bitrate kbps"
                            }
                        } else {
                            if (crf.isBlank()) {
                                stringResource(R.string.manual_auto)
                            } else {
                                "CRF $crf"
                            }
                        },
                        body = stringResource(R.string.manual_quality_body),
                        open = openRow == "quality",
                        onToggle = { toggleRow("quality") },
                    ) {
                        if (isHw) {
                            OutlinedTextField(
                                value = bitrate,
                                onValueChange = onBitrate,
                                label = {
                                    Text(stringResource(R.string.manual_bitrate_label))
                                },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                ),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else {
                            OutlinedTextField(
                                value = crf,
                                onValueChange = onCrf,
                                label = {
                                    Text(stringResource(R.string.manual_crf_label))
                                },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                ),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
                AnimatedHeight(visible = reencodes) {
                    OptionRow(
                        title = stringResource(R.string.manual_max_height),
                        value = maxHeight?.let { "${it}p" }
                            ?: stringResource(R.string.manual_original),
                        body = stringResource(R.string.manual_max_height_body),
                        open = openRow == "max_height",
                        onToggle = { toggleRow("max_height") },
                    ) {
                        ChipGrid(
                            items = listOf<Int?>(
                                null, 2160, 1440, 1080, 720, 480, 360,
                            ),
                            columns = 3,
                        ) { height, chipModifier ->
                            GradientChip(
                                selected = maxHeight == height,
                                onClick = { onMaxHeight(height) },
                                modifier = chipModifier,
                                label = {
                                    OneLineShrinkText(
                                        text = height?.let { "${it}p" }
                                            ?: stringResource(R.string.manual_original),
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                },
                            )
                        }
                    }
                }
                AnimatedHeight(visible = isSw) {
                    OptionRow(
                        title = stringResource(R.string.manual_encoder_speed),
                        value = swPresetText(swPreset),
                        body = stringResource(R.string.manual_encoder_speed_body),
                        open = openRow == "encoder_speed",
                        onToggle = { toggleRow("encoder_speed") },
                    ) {
                        ChipGrid(
                            items = PresetCommands.SwPreset.entries,
                            columns = 3,
                        ) { preset, chipModifier ->
                            GradientChip(
                                selected = swPreset == preset,
                                onClick = { onSwPreset(preset) },
                                modifier = chipModifier,
                                label = {
                                    OneLineShrinkText(
                                        text = swPresetText(preset),
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                },
                            )
                        }
                    }
                }
                AnimatedHeight(visible = reencodes) {
                    OptionRow(
                        title = stringResource(R.string.manual_frame_rate),
                        value = frameRate?.let { "$it" }
                            ?: stringResource(R.string.manual_original),
                        body = stringResource(R.string.manual_frame_rate_body),
                        open = openRow == "frame_rate",
                        onToggle = { toggleRow("frame_rate") },
                    ) {
                        ChipGrid(
                            items = listOf<Int?>(null, 60, 50, 30, 25, 24),
                            columns = 3,
                        ) { rate, chipModifier ->
                            GradientChip(
                                selected = frameRate == rate,
                                onClick = { onFrameRate(rate) },
                                modifier = chipModifier,
                                label = {
                                    OneLineShrinkText(
                                        text = rate?.let { "$it" }
                                            ?: stringResource(R.string.manual_original),
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                },
                            )
                        }
                    }
                }
            }

            AnimatedHeight(visible = reencodes) {
                ManualSection(
                    icon = Icons.Filled.AutoAwesome,
                    badgeContainer = scheme.tertiary,
                    badgeContent = scheme.onTertiary,
                    title = stringResource(R.string.manual_effects_video),
                ) {
                    OptionRow(
                        title = stringResource(R.string.manual_rotate),
                        value = rotateText(rotate),
                        body = stringResource(R.string.manual_rotate_body),
                        open = openRow == "rotate",
                        onToggle = { toggleRow("rotate") },
                    ) {
                        ChipGrid(
                            items = PresetCommands.Rotate.entries,
                            columns = 2,
                        ) { entry, chipModifier ->
                            GradientChip(
                                selected = rotate == entry,
                                onClick = { onRotate(entry) },
                                modifier = chipModifier,
                                label = {
                                    OneLineShrinkText(
                                        text = rotateText(entry),
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                },
                            )
                        }
                    }
                    OptionRow(
                        title = stringResource(R.string.manual_mirror),
                        value = mirrorText(mirror),
                        body = stringResource(R.string.manual_mirror_body),
                        open = openRow == "mirror",
                        onToggle = { toggleRow("mirror") },
                    ) {
                        ChipGrid(
                            items = PresetCommands.Mirror.entries,
                            columns = 2,
                        ) { entry, chipModifier ->
                            GradientChip(
                                selected = mirror == entry,
                                onClick = { onMirror(entry) },
                                modifier = chipModifier,
                                label = {
                                    OneLineShrinkText(
                                        text = mirrorText(entry),
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                },
                            )
                        }
                    }
                    OptionRow(
                        title = stringResource(R.string.manual_frame),
                        value = framePadText(framePad),
                        body = stringResource(R.string.manual_frame_body),
                        open = openRow == "frame",
                        onToggle = { toggleRow("frame") },
                    ) {
                        ChipGrid(
                            items = PresetCommands.FramePad.entries,
                            columns = 3,
                        ) { entry, chipModifier ->
                            GradientChip(
                                selected = framePad == entry,
                                onClick = { onFramePad(entry) },
                                modifier = chipModifier,
                                label = {
                                    OneLineShrinkText(
                                        text = framePadText(entry),
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                },
                            )
                        }
                    }
                    OptionRow(
                        title = stringResource(R.string.manual_motion_blur),
                        value = levelText(motionBlur),
                        body = stringResource(R.string.manual_motion_blur_body),
                        open = openRow == "motion_blur",
                        onToggle = { toggleRow("motion_blur") },
                    ) {
                        ChipGrid(
                            items = PresetCommands.Level.entries,
                            columns = 3,
                        ) { level, chipModifier ->
                            GradientChip(
                                selected = motionBlur == level,
                                onClick = { onMotionBlur(level) },
                                modifier = chipModifier,
                                label = {
                                    OneLineShrinkText(
                                        text = levelText(level),
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                },
                            )
                        }
                    }
                    OptionRow(
                        title = stringResource(R.string.manual_fade_in),
                        value = fadeText(videoFadeIn),
                        body = stringResource(R.string.manual_fade_in_body),
                        open = openRow == "video_fade_in",
                        onToggle = { toggleRow("video_fade_in") },
                    ) {
                        ChipGrid(
                            items = listOf(0.0, 0.5, 1.0, 2.0, 3.0, 5.0),
                            columns = 3,
                        ) { value, chipModifier ->
                            GradientChip(
                                selected = videoFadeIn == value,
                                onClick = { onVideoFadeIn(value) },
                                modifier = chipModifier,
                                label = {
                                    OneLineShrinkText(
                                        text = fadeText(value),
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                },
                            )
                        }
                    }
                    OptionRow(
                        title = stringResource(R.string.manual_fade_out),
                        value = fadeText(videoFadeOut),
                        body = stringResource(R.string.manual_fade_out_body),
                        open = openRow == "video_fade_out",
                        onToggle = { toggleRow("video_fade_out") },
                    ) {
                        ChipGrid(
                            items = listOf(0.0, 0.5, 1.0, 2.0, 3.0, 5.0),
                            columns = 3,
                        ) { value, chipModifier ->
                            GradientChip(
                                selected = videoFadeOut == value,
                                onClick = { onVideoFadeOut(value) },
                                modifier = chipModifier,
                                label = {
                                    OneLineShrinkText(
                                        text = fadeText(value),
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                },
                            )
                        }
                    }
                }
            }

            ManualSection(
                icon = Icons.Filled.MusicNote,
                badgeContainer = scheme.secondary,
                badgeContent = scheme.onSecondary,
                title = stringResource(R.string.manual_audio),
            ) {
                OptionRow(
                    title = stringResource(R.string.manual_audio_codec),
                    value = stringResource(audio.labelRes),
                    body = stringResource(R.string.manual_audio_codec_body),
                    open = openRow == "audio_codec",
                    onToggle = { toggleRow("audio_codec") },
                ) {
                    ChipGrid(
                        items = PresetCommands.ManualAudioCodec.entries,
                        columns = 2,
                    ) { codec, chipModifier ->
                        GradientChip(
                            selected = audio == codec,
                            onClick = { onAudio(codec) },
                            modifier = chipModifier,
                            label = {
                                OneLineShrinkText(
                                    text = stringResource(codec.labelRes),
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                            },
                        )
                    }
                }
                AnimatedHeight(visible = audioEncodes) {
                    OptionRow(
                        title = stringResource(R.string.manual_audio_bitrate),
                        value = audioBitrate?.let { "$it" }
                            ?: stringResource(R.string.manual_auto),
                        body = stringResource(R.string.manual_audio_bitrate_body),
                        open = openRow == "audio_bitrate",
                        onToggle = { toggleRow("audio_bitrate") },
                    ) {
                        ChipGrid(
                            items = listOf<Int?>(
                                null, 320, 256, 192, 128, 96, 64,
                            ),
                            columns = 3,
                        ) { rate, chipModifier ->
                            GradientChip(
                                selected = audioBitrate == rate,
                                onClick = { onAudioBitrate(rate) },
                                modifier = chipModifier,
                                label = {
                                    OneLineShrinkText(
                                        text = rate?.let { "$it" }
                                            ?: stringResource(R.string.manual_auto),
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                },
                            )
                        }
                    }
                }
                AnimatedHeight(visible = audioEncodes) {
                    OptionRow(
                        title = stringResource(R.string.manual_sample_rate),
                        value = sampleRate?.let { sampleRateLabels[it] }
                            ?: stringResource(R.string.manual_original),
                        body = stringResource(R.string.manual_sample_rate_body),
                        open = openRow == "sample_rate",
                        onToggle = { toggleRow("sample_rate") },
                    ) {
                        ChipGrid(
                            items = listOf<Int?>(
                                null, 48000, 44100, 32000, 16000,
                            ),
                            columns = 3,
                        ) { rate, chipModifier ->
                            GradientChip(
                                selected = sampleRate == rate,
                                onClick = { onSampleRate(rate) },
                                modifier = chipModifier,
                                label = {
                                    OneLineShrinkText(
                                        text = rate?.let { sampleRateLabels[it] }
                                            ?: stringResource(R.string.manual_original),
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                },
                            )
                        }
                    }
                }
                AnimatedHeight(visible = audioEncodes) {
                    OptionRow(
                        title = stringResource(R.string.manual_channels),
                        value = channelsText(channels),
                        body = stringResource(R.string.manual_channels_body),
                        open = openRow == "channels",
                        onToggle = { toggleRow("channels") },
                    ) {
                        ChipGrid(
                            items = listOf<Int?>(null, 2, 1),
                            columns = 3,
                        ) { count, chipModifier ->
                            GradientChip(
                                selected = channels == count,
                                onClick = { onChannels(count) },
                                modifier = chipModifier,
                                label = {
                                    OneLineShrinkText(
                                        text = channelsText(count),
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                },
                            )
                        }
                    }
                }
            }

            AnimatedHeight(visible = audioEncodes) {
                ManualSection(
                    icon = Icons.Filled.Tune,
                    badgeContainer = scheme.primary,
                    badgeContent = scheme.onPrimary,
                    title = stringResource(R.string.manual_effects_audio),
                ) {
                    OptionRow(
                        title = stringResource(R.string.manual_fade_in),
                        value = fadeText(audioFadeIn),
                        body = stringResource(R.string.manual_fade_in_body),
                        open = openRow == "audio_fade_in",
                        onToggle = { toggleRow("audio_fade_in") },
                    ) {
                        ChipGrid(
                            items = listOf(0.0, 0.5, 1.0, 2.0, 3.0, 5.0),
                            columns = 3,
                        ) { value, chipModifier ->
                            GradientChip(
                                selected = audioFadeIn == value,
                                onClick = { onAudioFadeIn(value) },
                                modifier = chipModifier,
                                label = {
                                    OneLineShrinkText(
                                        text = fadeText(value),
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                },
                            )
                        }
                    }
                    OptionRow(
                        title = stringResource(R.string.manual_fade_out),
                        value = fadeText(audioFadeOut),
                        body = stringResource(R.string.manual_fade_out_body),
                        open = openRow == "audio_fade_out",
                        onToggle = { toggleRow("audio_fade_out") },
                    ) {
                        ChipGrid(
                            items = listOf(0.0, 0.5, 1.0, 2.0, 3.0, 5.0),
                            columns = 3,
                        ) { value, chipModifier ->
                            GradientChip(
                                selected = audioFadeOut == value,
                                onClick = { onAudioFadeOut(value) },
                                modifier = chipModifier,
                                label = {
                                    OneLineShrinkText(
                                        text = fadeText(value),
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                },
                            )
                        }
                    }
                    OptionRow(
                        title = stringResource(R.string.manual_volume),
                        value = "$volume%",
                        body = stringResource(R.string.manual_volume_body),
                        open = openRow == "volume",
                        onToggle = { toggleRow("volume") },
                    ) {
                        ChipGrid(
                            items = listOf(25, 50, 75, 100, 125, 150, 200),
                            columns = 3,
                        ) { pct, chipModifier ->
                            GradientChip(
                                selected = volume == pct,
                                onClick = { onVolume(pct) },
                                modifier = chipModifier,
                                label = {
                                    OneLineShrinkText(
                                        text = "$pct%",
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                },
                            )
                        }
                    }
                    OptionRow(
                        title = stringResource(R.string.manual_echo),
                        value = levelText(echo),
                        body = stringResource(R.string.manual_echo_body),
                        open = openRow == "echo",
                        onToggle = { toggleRow("echo") },
                    ) {
                        ChipGrid(
                            items = PresetCommands.Level.entries,
                            columns = 3,
                        ) { level, chipModifier ->
                            GradientChip(
                                selected = echo == level,
                                onClick = { onEcho(level) },
                                modifier = chipModifier,
                                label = {
                                    OneLineShrinkText(
                                        text = levelText(level),
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                },
                            )
                        }
                    }
                    OptionRow(
                        title = stringResource(R.string.manual_denoise),
                        value = levelText(denoise),
                        body = stringResource(R.string.manual_denoise_body),
                        open = openRow == "denoise",
                        onToggle = { toggleRow("denoise") },
                    ) {
                        ChipGrid(
                            items = PresetCommands.Level.entries,
                            columns = 3,
                        ) { level, chipModifier ->
                            GradientChip(
                                selected = denoise == level,
                                onClick = { onDenoise(level) },
                                modifier = chipModifier,
                                label = {
                                    OneLineShrinkText(
                                        text = levelText(level),
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                },
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            stringResource(R.string.manual_reverse_sound),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Switch(
                            checked = reverseAudio,
                            onCheckedChange = onReverseAudio,
                        )
                    }
                }
            }

            AnimatedHeight(visible = reencodes) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.manual_hw_decode),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            stringResource(R.string.manual_hw_decode_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = hwDecode, onCheckedChange = onHwDecode)
                }
            }
        }
    }
}

/**
 * Expand and collapse driven by hand instead of
 * AnimatedVisibility. An AV size animation does not land on the
 * resting layout size: the transition completes first and the
 * last piece of the distance is applied in a single frame when
 * the content leaves, which at high refresh rates reads as a
 * stutter on everything positioned after the animated box
 * (measured on a 90 fps device recording: a 12.5 px one-frame
 * jump at the end of a sub-menu close, after the motion had
 * already crept to a stop). Here a tween drives the height of a
 * permanent box, the content is measured at its full height
 * inside it, and the content leaves only once the height has
 * landed on exactly zero, so the last animated frame and the
 * resting layout are the same frame. The box itself never
 * leaves, so the spacing around it never changes either.
 *
 * One progress value drives both the height and the fade: the
 * height is the progress times the measured content height, the
 * alpha is the progress itself, so the two can never fall out
 * of step and run one after the other. The measured height is
 * only a multiplier read during composition, never an input to
 * the animation, so a re-measure (the text field's label
 * settling, a font change) cannot restart or delay the motion.
 * The progress starts at the resting value for the visibility
 * it is first composed with, so a panel that opens with rows
 * already visible does not sweep them open.
 */
@Composable
private fun AnimatedHeight(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    var contentHeightPx by remember { mutableStateOf(0f) }
    val progress = remember { Animatable(if (visible) 1f else 0f) }
    LaunchedEffect(visible) {
        progress.animateTo(
            targetValue = if (visible) 1f else 0f,
            animationSpec = tween(250),
        )
    }
    Box(
        modifier = modifier
            .height(
                with(density) {
                    (contentHeightPx * progress.value).toDp()
                },
            )
            .clipToBounds(),
    ) {
        if (visible || progress.value > 0f) {
            Box(
                modifier = Modifier
                    .wrapContentHeight(unbounded = true)
                    .graphicsLayer { alpha = progress.value }
                    .onGloballyPositioned { coordinates ->
                        val measured = coordinates.size.height.toFloat()
                        if (measured != contentHeightPx) {
                            contentHeightPx = measured
                        }
                    },
            ) {
                content()
            }
        }
    }
}

/**
 * One of the Advanced panel's four sections as its own sub-card:
 * a stepped container tone and a small accent badge on the title,
 * so the sections read apart at a glance. Neighbouring sections
 * never share an accent family, the same rule as the category
 * badges on the menu above.
 */
@Composable
private fun ManualSection(
    icon: ImageVector,
    badgeContainer: Color,
    badgeContent: Color,
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .pureBlackOutline(shape)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(12.dp),
        // The option rows carry their touch height as padding
        // inside the row, so the section keeps only a small gap
        // between rows: the row pitch matches the compact layout
        // the card had before the rows grew touch targets.
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            IconBadge(icon, badgeContainer, badgeContent, size = 32.dp)
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
        }
        content()
    }
}

/**
 * One Advanced option as a closed row: its name, its current
 * choice, and a chevron. Tapping opens the explanation and the
 * choices right here inside the panel; the panel keeps only one
 * row open at a time.
 */
@Composable
private fun OptionRow(
    title: String,
    value: String,
    body: String,
    open: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit,
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (open) 180f else 0f,
        label = "optionChevron",
    )
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onToggle)
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            OneLineShrinkText(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Icon(
                Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                modifier = Modifier.rotate(chevronRotation),
            )
        }
        AnimatedHeight(visible = open) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                content()
            }
        }
    }
}

/**
 * Chips on a fixed grid: equal width cells and the same count on
 * every row, so a group reads as a table instead of a pour of
 * pills in whatever widths their labels happen to have.
 */
@Composable
private fun <T> ChipGrid(
    items: List<T>,
    columns: Int,
    chip: @Composable (item: T, modifier: Modifier) -> Unit,
) {
    // One shared label size for the whole grid, so a label that
    // has to shrink takes every label in the group with it and
    // the group always reads at a single size.
    val groupSize = remember { mutableStateOf(Float.MAX_VALUE) }
    CompositionLocalProvider(LocalOneLineGroupSize provides groupSize) {
        // The chips grew taller touch targets as padding; the
        // grid gap shrinks by the same amount, so the row pitch
        // is the one the grid had before.
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            items.chunked(columns).forEach { rowItems ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowItems.forEach { item ->
                        chip(item, Modifier.weight(1f))
                    }
                    repeat(columns - rowItems.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun swPresetText(preset: PresetCommands.SwPreset): String =
    stringResource(
        when (preset) {
            PresetCommands.SwPreset.FAST -> R.string.manual_speed_fast
            PresetCommands.SwPreset.BALANCED -> R.string.manual_speed_balanced
            PresetCommands.SwPreset.SLOW -> R.string.manual_speed_slow
        },
    )

@Composable
private fun rotateText(rotate: PresetCommands.Rotate): String =
    when (rotate) {
        PresetCommands.Rotate.NONE -> stringResource(R.string.manual_off)
        PresetCommands.Rotate.R90 -> "90°"
        PresetCommands.Rotate.R180 -> "180°"
        PresetCommands.Rotate.R270 -> "270°"
    }

@Composable
private fun mirrorText(mirror: PresetCommands.Mirror): String =
    stringResource(
        when (mirror) {
            PresetCommands.Mirror.OFF -> R.string.manual_off
            PresetCommands.Mirror.HORIZONTAL ->
                R.string.manual_mirror_horizontal
            PresetCommands.Mirror.VERTICAL -> R.string.manual_mirror_vertical
        },
    )

@Composable
private fun framePadText(framePad: PresetCommands.FramePad): String =
    when (framePad) {
        PresetCommands.FramePad.KEEP ->
            stringResource(R.string.manual_frame_keep)
        PresetCommands.FramePad.RATIO_16_9 -> "16:9"
        PresetCommands.FramePad.RATIO_9_16 -> "9:16"
        PresetCommands.FramePad.RATIO_1_1 -> "1:1"
        PresetCommands.FramePad.RATIO_4_3 -> "4:3"
    }

@Composable
private fun channelsText(channels: Int?): String =
    when (channels) {
        null -> stringResource(R.string.manual_original)
        2 -> stringResource(R.string.manual_channels_stereo)
        else -> stringResource(R.string.manual_channels_mono)
    }

@Composable
private fun levelText(level: PresetCommands.Level): String =
    stringResource(
        when (level) {
            PresetCommands.Level.OFF -> R.string.manual_off
            PresetCommands.Level.LIGHT -> R.string.manual_light
            PresetCommands.Level.STRONG -> R.string.manual_strong
        },
    )

/** A fade length as the chips show it: off, then seconds. */
@Composable
private fun fadeText(value: Double): String = when {
    value == 0.0 -> stringResource(R.string.manual_off)
    value == value.toLong().toDouble() -> "${value.toLong()}s"
    else -> "${value}s"
}

/**
 * The Convert tab's hero: the app's whole pitch in one panel, whose
 * media engine this is, and which hardware paths it unlocks. Built
 * from the same probe report the presets are built from.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConvertHero(report: DeviceCodecReport) {
    val scheme = MaterialTheme.colorScheme
    HeroPanel(Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IconBadge(
                Icons.Filled.Bolt,
                scheme.primary,
                scheme.onPrimary,
                size = 48.dp,
            )
            Column {
                Text(
                    report.mediaVendor()?.let {
                        stringResource(R.string.convert_hero_engine, it)
                    } ?: stringResource(R.string.convert_hero_engine_fallback),
                    style = MaterialTheme.typography.titleLarge
                        .copy(shadow = OnGradientTextShadow),
                    fontWeight = FontWeight.Bold,
                    color = scheme.onPrimaryContainer,
                )
                Text(
                    stringResource(R.string.convert_hero_body),
                    style = MaterialTheme.typography.bodyMedium
                        .copy(shadow = OnGradientTextShadow),
                    color = scheme.onPrimaryContainer.copy(alpha = 0.8f),
                )
            }
        }
        val chips = buildList {
            if (report.bestHardwareEncoder(DeviceCodecReport.MIME_AVC) != null) {
                add(stringResource(R.string.chip_h264_hw_encode))
            }
            if (report.bestHardwareEncoder(DeviceCodecReport.MIME_HEVC) != null) {
                add(stringResource(R.string.chip_hevc_hw_encode))
            }
            if (report.bestHardwareEncoder(DeviceCodecReport.MIME_VP9) != null) {
                add(stringResource(R.string.chip_vp9_hw_encode))
            }
            if (report.bestHardwareEncoder(DeviceCodecReport.MIME_AV1) != null) {
                add(stringResource(R.string.chip_av1_hw_encode))
            }
            if (report.bestHardwareDecoder(DeviceCodecReport.MIME_AV1) != null) {
                add(stringResource(R.string.chip_av1_hw_decode))
            }
            if (report.bestHardwareDecoder(DeviceCodecReport.MIME_HEVC) != null) {
                add(stringResource(R.string.chip_hevc_hw_decode))
            }
        }
        if (chips.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 14.dp),
            ) {
                chips.forEach { InfoChip(it) }
            }
        }
    }
}

/**
 * The Easy Mode hero: the same panel, one plain promise. No
 * engine name, no codec chips, nothing to decode.
 */
@Composable
private fun EasyHero() {
    val scheme = MaterialTheme.colorScheme
    HeroPanel(Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IconBadge(
                Icons.Filled.Bolt,
                scheme.primary,
                scheme.onPrimary,
                size = 48.dp,
            )
            Column {
                Text(
                    stringResource(R.string.easy_hero_title),
                    style = MaterialTheme.typography.titleLarge
                        .copy(shadow = OnGradientTextShadow),
                    fontWeight = FontWeight.Bold,
                    color = scheme.onPrimaryContainer,
                )
                Text(
                    stringResource(R.string.easy_hero_body),
                    style = MaterialTheme.typography.bodyMedium
                        .copy(shadow = OnGradientTextShadow),
                    color = scheme.onPrimaryContainer.copy(alpha = 0.8f),
                )
            }
        }
    }
}

/** One plain choice in the Easy Mode menu. */
private data class EasyOption(
    val preset: ConversionPreset,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    @StringRes val titleRes: Int,
    @StringRes val bodyRes: Int,
)

/**
 * The Easy Mode conversion menu: five plain choices in one card,
 * each with its explanation always showing, because the
 * explanation is the point. Behind every choice sits one of the
 * ordinary presets, picked seamlessly: Fast conversion is the
 * best hardware encoder this phone has (HEVC where it exists,
 * H.264 otherwise), Best quality is the software HEVC preset,
 * and the rest map one to one.
 */
@Composable
private fun EasyMenuCard(
    presets: List<ConversionPreset>,
    selectedId: String?,
    hasVideo: Boolean,
    hasImage: Boolean,
    onSelect: (ConversionPreset) -> Unit,
) {
    val fast = presets.firstOrNull { it == ConversionPreset.HEVC_HARDWARE }
        ?: presets.firstOrNull { it == ConversionPreset.H264_HARDWARE }
    val options = buildList {
        // The video choices exist only when the batch holds a
        // video or a sound file; a batch of only photos is offered
        // only the photo choice below.
        if (hasVideo) {
        fast?.let {
            add(
                EasyOption(
                    it, Icons.Filled.Bolt,
                    R.string.easy_fast_title, R.string.easy_fast_body,
                ),
            )
        }
        if (ConversionPreset.HEVC_SOFTWARE in presets) {
            add(
                EasyOption(
                    ConversionPreset.HEVC_SOFTWARE, Icons.Filled.AutoAwesome,
                    R.string.easy_quality_title, R.string.easy_quality_body,
                ),
            )
        }
        if (ConversionPreset.AUDIO_MP3 in presets) {
            add(
                EasyOption(
                    ConversionPreset.AUDIO_MP3, Icons.Filled.MusicNote,
                    R.string.easy_audio_title, R.string.easy_audio_body,
                ),
            )
        }
        if (ConversionPreset.TRIM_COPY in presets) {
            add(
                EasyOption(
                    ConversionPreset.TRIM_COPY, Icons.Filled.ContentCut,
                    R.string.easy_trim_title, R.string.easy_trim_body,
                ),
            )
        }
        if (ConversionPreset.GIF in presets) {
            add(
                EasyOption(
                    ConversionPreset.GIF, Icons.Filled.Gif,
                    R.string.easy_gif_title, R.string.easy_gif_body,
                ),
            )
        }
        if (ConversionPreset.FIT_SIZE in presets) {
            add(
                EasyOption(
                    ConversionPreset.FIT_SIZE, Icons.Filled.Compress,
                    R.string.easy_shrink_title, R.string.easy_shrink_body,
                ),
            )
        }
        }
        if (hasImage && ConversionPreset.IMAGE_SHRINK in presets) {
            add(
                EasyOption(
                    ConversionPreset.IMAGE_SHRINK, Icons.Filled.Image,
                    R.string.easy_photo_title, R.string.easy_photo_body,
                ),
            )
        }
    }
    HwaCard(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.padding(vertical = 8.dp)) {
            options.forEach { option ->
                EasyOptionRow(
                    option = option,
                    selected = option.preset.id == selectedId,
                    onClick = { onSelect(option.preset) },
                )
            }
        }
    }
}

@Composable
private fun EasyOptionRow(
    option: EasyOption,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    val (badgeContainer, badgeContent) = when (option.preset) {
        ConversionPreset.HEVC_HARDWARE, ConversionPreset.H264_HARDWARE ->
            scheme.primaryContainer to scheme.onPrimaryContainer
        ConversionPreset.HEVC_SOFTWARE ->
            scheme.tertiaryContainer to scheme.onTertiaryContainer
        ConversionPreset.AUDIO_MP3 ->
            scheme.secondaryContainer to scheme.onSecondaryContainer
        ConversionPreset.FIT_SIZE ->
            scheme.secondaryContainer to scheme.onSecondaryContainer
        ConversionPreset.TRIM_COPY ->
            scheme.tertiaryContainer to scheme.onTertiaryContainer
        ConversionPreset.IMAGE_SHRINK ->
            scheme.tertiaryContainer to scheme.onTertiaryContainer
        else -> scheme.primaryContainer to scheme.onPrimaryContainer
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.dp)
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
                    Modifier
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        IconBadge(option.icon, badgeContainer, badgeContent)
        Column {
            Text(
                stringResource(option.titleRes),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            )
            Text(
                stringResource(option.bodyRes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * One item of the staged list, arriving in a cascade: each item
 * waits a beat longer than the one above it, then fades and
 * rises in, so picking files unfolds the whole list top to
 * bottom instead of snapping it in. The wait is capped, so a
 * long list never keeps the user waiting. The cascade is a
 * once-per-batch welcome, not a property of the item: with
 * [cascade] off, the item renders at once, fully there. The
 * screen passes cascade off for the whole batch once its one
 * cascade has played, because the lazy list destroys and
 * recreates items as they leave and re-enter the screen, and an
 * item that replays its arrival on every return makes the whole
 * list flicker through the cascade again on every scroll. Keyed
 * items also carry the lazy list's item animation, so a card
 * removed with the × fades out while the rest glide up to fill
 * its place.
 */
@Composable
private fun LazyItemScope.StaggeredContent(
    index: Int,
    animatePlacement: Boolean,
    cascade: Boolean,
    content: @Composable () -> Unit,
) {
    var visible by remember { mutableStateOf(!cascade) }
    LaunchedEffect(Unit) {
        if (cascade) {
            delay(index.coerceAtMost(6) * 60L)
            visible = true
        }
    }
    AnimatedVisibility(
        visible = visible,
        modifier = if (animatePlacement) {
            Modifier.animateItem(
                fadeInSpec = null,
                fadeOutSpec = tween(200),
            )
        } else {
            Modifier
        },
        enter = fadeIn(tween(260)) +
            slideInVertically(tween(260)) { it / 3 },
    ) {
        content()
    }
}
