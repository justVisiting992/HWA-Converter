package io.github.justvisiting992.mediaconverter.core.queue

import android.app.RecoverableSecurityException
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.exifinterface.media.ExifInterface
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.justvisiting992.mediaconverter.core.capability.DeviceCodecReport
import io.github.justvisiting992.mediaconverter.core.engine.ConversionEngine
import io.github.justvisiting992.mediaconverter.core.engine.ConversionPreset
import io.github.justvisiting992.mediaconverter.core.engine.EngineKind
import io.github.justvisiting992.mediaconverter.core.engine.EngineResult
import io.github.justvisiting992.mediaconverter.core.engine.InputInfo
import io.github.justvisiting992.mediaconverter.core.engine.LogCollector
import io.github.justvisiting992.mediaconverter.core.engine.MediaKind
import io.github.justvisiting992.mediaconverter.core.engine.PresetCommand
import io.github.justvisiting992.mediaconverter.R
import io.github.justvisiting992.mediaconverter.core.engine.PresetCommands
import io.github.justvisiting992.mediaconverter.core.locale.Strings
import io.github.justvisiting992.mediaconverter.core.logging.AppLog
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Where one conversion stands. The UI renders this, nothing else. */
sealed interface JobStatus {
    data object Queued : JobStatus

    /**
     * [fraction] is null when the input duration is unknown,
     * indeterminate, honestly. [speed] is realtime multiples (2.5 =
     * two and a half times realtime), null before ffmpeg reports any.
     */
    data class Running(
        val fraction: Float?,
        val speed: Double? = null,
        /** Output bytes written so far, as ffmpeg reports them. */
        val sizeBytes: Long? = null,
    ) : JobStatus

    data object Done : JobStatus

    data class Failed(val reason: String) : JobStatus

    data object Cancelled : JobStatus
}

/** One conversion the user asked for, from pick to outcome. */
data class ConversionJob(
    val id: Long,
    val inputUri: Uri,
    val inputName: String,
    val preset: ConversionPreset,
    /** MediaStore entry the output is written to; null when creation failed up front. */
    val outputUri: Uri?,
    val outputName: String,
    /** Human place the output lands, e.g. "Movies/HWA Converter". */
    val outputFolder: String,
    /** The exact ffmpeg arguments (kept for the job log / command view). */
    val command: List<String>,
    /** One line from the preset layer: which encoder runs, and why. */
    val note: String,
    /** What ffprobe found in the input before the command was built. */
    val inputInfo: InputInfo? = null,
    /** True when the command decodes on the media engine (retry ladder). */
    val usedHardwareDecode: Boolean = false,
    /** Which engine the command encodes on (retry ladder). */
    val engine: EngineKind = EngineKind.SOFTWARE,
    /** The manual options for a CUSTOM job; null for preset jobs. */
    val manual: PresetCommands.ManualOptions? = null,
    /**
     * The speed factor for a SPEED job; kept on the job so the
     * decode retry rebuilds the same command, not a factorless one.
     */
    val speedFactor: Double? = null,
    /** The target size for a FIT_SIZE job; kept for the same reason. */
    val targetSizeMb: Int? = null,
    /** The image panel's options for an IMAGE_CONVERT job. */
    val image: PresetCommands.ImageOptions? = null,
    /**
     * Where an image job's ffmpeg run actually writes: a plain file
     * in the cache, copied into the MediaStore entry on success.
     * Image outputs never go through the SAF write path: the image
     * muxer reopens its output as it writes, and a reopened SAF
     * handle crashes inside the engine's native library (seen on
     * device 2026-12-04, SIGSEGV in saf_open on the mux thread).
     * Null for every non-image job.
     */
    val imageTempPath: String? = null,
    val status: JobStatus,
    /**
     * The finished job's debug log text, composed when the job ended
     * and held in memory only. It is written to the device solely when
     * the user asks, tapping the log on the job card, or sharing it.
     */
    val debugLog: String? = null,
    /** The saved log file; null until the user saves the log. */
    val logUri: Uri? = null,
    /** True once the user deleted the original file from the device. */
    val originalDeleted: Boolean = false,
    /** True when a delete attempt was refused by the system. */
    val originalDeleteFailed: Boolean = false,
    /** The finished output's size in bytes, captured at completion. */
    val outputSizeBytes: Long? = null,
)

/**
 * The conversion queue. Jobs run strictly one at a time, hardware codec
 * instances are scarce, and two encodes at once would fight over the same
 * media engine, in the order they were added.
 *
 * Outputs are MediaStore entries created before the encode starts (ffmpeg
 * writes through the SAF write path) and published only on success; a
 * failed or cancelled job's entry is deleted, so a half-written file never
 * shows up in the user's gallery.
 */
class ConversionQueue(private val appContext: Context) {

    companion object {
        /** The EXIF tags an image conversion copies when the panel
         *  says keep the details: camera, exposure, lens and place.
         *  Dimensions and orientation are deliberately absent (see
         *  [copyExifTags]). */
        private val EXIF_COPY_TAGS = listOf(
            ExifInterface.TAG_DATETIME,
            ExifInterface.TAG_DATETIME_ORIGINAL,
            ExifInterface.TAG_DATETIME_DIGITIZED,
            ExifInterface.TAG_MAKE,
            ExifInterface.TAG_MODEL,
            ExifInterface.TAG_SOFTWARE,
            ExifInterface.TAG_ARTIST,
            ExifInterface.TAG_COPYRIGHT,
            ExifInterface.TAG_IMAGE_DESCRIPTION,
            ExifInterface.TAG_EXPOSURE_TIME,
            ExifInterface.TAG_F_NUMBER,
            ExifInterface.TAG_EXPOSURE_PROGRAM,
            ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY,
            ExifInterface.TAG_SHUTTER_SPEED_VALUE,
            ExifInterface.TAG_APERTURE_VALUE,
            ExifInterface.TAG_BRIGHTNESS_VALUE,
            ExifInterface.TAG_EXPOSURE_BIAS_VALUE,
            ExifInterface.TAG_MAX_APERTURE_VALUE,
            ExifInterface.TAG_METERING_MODE,
            ExifInterface.TAG_FLASH,
            ExifInterface.TAG_FOCAL_LENGTH,
            ExifInterface.TAG_FOCAL_LENGTH_IN_35MM_FILM,
            ExifInterface.TAG_WHITE_BALANCE,
            ExifInterface.TAG_SENSING_METHOD,
            ExifInterface.TAG_SCENE_CAPTURE_TYPE,
            ExifInterface.TAG_CONTRAST,
            ExifInterface.TAG_SATURATION,
            ExifInterface.TAG_SHARPNESS,
            ExifInterface.TAG_COLOR_SPACE,
            ExifInterface.TAG_LENS_MAKE,
            ExifInterface.TAG_LENS_MODEL,
            ExifInterface.TAG_GPS_LATITUDE,
            ExifInterface.TAG_GPS_LATITUDE_REF,
            ExifInterface.TAG_GPS_LONGITUDE,
            ExifInterface.TAG_GPS_LONGITUDE_REF,
            ExifInterface.TAG_GPS_ALTITUDE,
            ExifInterface.TAG_GPS_ALTITUDE_REF,
            ExifInterface.TAG_GPS_TIMESTAMP,
            ExifInterface.TAG_GPS_DATESTAMP,
            ExifInterface.TAG_GPS_PROCESSING_METHOD,
        )
    }

    // The queue owns its scope: conversions keep running while the app
    // is in the background (the foreground service keeps the process
    // alive), independent of any screen's lifecycle.
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _jobs = MutableStateFlow<List<ConversionJob>>(emptyList())
    val jobs: StateFlow<List<ConversionJob>> = _jobs

    /**
     * The Start gate. Picking files queues jobs but converts nothing:
     * the pump waits here until [start] opens the gate. The gate
     * closes again on its own when the queue drains, so the next
     * batch the user picks also waits for its own Start.
     */
    private val gateOpen = MutableStateFlow(false)

    private val _awaitingStart = MutableStateFlow(false)

    /** True while queued jobs are waiting for the user's Start. */
    val awaitingStart: StateFlow<Boolean> = _awaitingStart

    init {
        scope.launch {
            combine(_jobs, gateOpen) { jobs, open ->
                !open && jobs.any { it.status is JobStatus.Queued }
            }.collect { _awaitingStart.value = it }
        }
    }

    /** Open the Start gate and run everything queued so far. */
    fun start() {
        gateOpen.value = true
        pump()
    }

    private var nextId = 1L
    private var pumpJob: Job? = null

    /**
     * Batches whose jobs are still being created. Creating a job
     * probes its file and builds its command on a background
     * thread, which takes a moment, and [start] is tapped before
     * the jobs land. The pump reads this so a Start is never spent
     * on a momentarily empty queue.
     */
    private var pendingCreations = 0

    /**
     * The cancel handle of each running job, by job id. Cancel
     * must stop the job it was tapped on, never whichever job
     * happened to run last.
     */
    private val runningDeferreds =
        mutableMapOf<Long, Deferred<EngineResult>>()

    /**
     * The coroutine running each job, by job id. Cancel stops the
     * whole run, not only the engine call inside it.
     */
    private val runningJobs = mutableMapOf<Long, Job>()

    // The latest capability report, kept so a failed job's command can be
    // rebuilt (the decode retry ladder) without re-probing the device.
    @Volatile
    private var codecReport: DeviceCodecReport? = null

    /**
     * Queue one job per picked file, all with the same [preset]. A preset
     * that cannot run (e.g. trim without times) becomes a Failed job with
     * the reason showing, visible, never silently dropped.
     */
    fun addJobs(
        uris: List<Uri>,
        preset: ConversionPreset,
        report: DeviceCodecReport,
        trimStartSeconds: Double?,
        trimEndSeconds: Double?,
        manual: PresetCommands.ManualOptions? = null,
        speedFactor: Double? = null,
        targetSizeMb: Int? = null,
        image: PresetCommands.ImageOptions? = null,
    ) {
        codecReport = report
        pendingCreations++
        scope.launch {
            try {
                val created = withContext(Dispatchers.IO) {
                    uris.map { uri ->
                        createJob(
                            appContext, uri, preset, report,
                            trimStartSeconds, trimEndSeconds, manual,
                            speedFactor, targetSizeMb, image,
                        )
                    }
                }
                _jobs.update { it + created }
            } finally {
                pendingCreations--
            }
            pump()
        }
    }

    /** Cancel whatever is running right now (the notification's action). */
    /** Drop every finished job (done, failed, cancelled) from the list. */
    fun clearFinished() {
        _jobs.update { list ->
            list.filter {
                it.status is JobStatus.Running || it.status is JobStatus.Queued
            }
        }
    }

    /** How one attempt to delete an original file ended. */
    enum class DeleteOutcome { DELETED, NEEDS_APPROVAL, FAILED }

    /**
     * Delete one finished job's original file from the device, through
     * the document permission the file pick granted. MediaStore files
     * on Android 11 and up often demand the system's own approval
     * first; those come back as [DeleteOutcome.NEEDS_APPROVAL] and the
     * UI asks with MediaStore's batched request. The job's flags are
     * set here for DELETED and FAILED; NEEDS_APPROVAL stays unmarked
     * until the user answers the system dialog.
     */
    suspend fun deleteOriginal(job: ConversionJob): DeleteOutcome =
        withContext(Dispatchers.IO) {
            val resolver = appContext.contentResolver
            val outcome = try {
                if (DocumentsContract.deleteDocument(resolver, job.inputUri)) {
                    DeleteOutcome.DELETED
                } else if (resolver.delete(job.inputUri, null, null) > 0) {
                    DeleteOutcome.DELETED
                } else {
                    DeleteOutcome.FAILED
                }
            } catch (e: RecoverableSecurityException) {
                DeleteOutcome.NEEDS_APPROVAL
            } catch (e: SecurityException) {
                if (Build.VERSION.SDK_INT >= 30 &&
                    job.inputUri.authority == MediaStore.AUTHORITY
                ) {
                    DeleteOutcome.NEEDS_APPROVAL
                } else {
                    DeleteOutcome.FAILED
                }
            } catch (e: Exception) {
                DeleteOutcome.FAILED
            }
            when (outcome) {
                DeleteOutcome.DELETED -> markOriginal(job.id, deleted = true)
                DeleteOutcome.FAILED -> markOriginal(job.id, deleted = false)
                DeleteOutcome.NEEDS_APPROVAL -> Unit
            }
            outcome
        }

    /** Record the answer to the system's delete approval dialog. */
    fun markOriginal(jobId: Long, deleted: Boolean) {
        _jobs.update { list ->
            list.map {
                if (it.id == jobId) {
                    it.copy(
                        originalDeleted = deleted,
                        originalDeleteFailed = !deleted,
                    )
                } else {
                    it
                }
            }
        }
    }

    /** The original file's size in bytes, when the provider reports it. */
    fun originalSizeBytes(uri: Uri): Long? = try {
        appContext.contentResolver.query(
            uri, arrayOf(OpenableColumns.SIZE), null, null, null,
        )?.use { cursor ->
            if (cursor.moveToFirst() && !cursor.isNull(0)) {
                cursor.getLong(0)
            } else {
                null
            }
        }
    } catch (e: Exception) {
        null
    }

    fun cancelCurrent() {
        _jobs.value.firstOrNull { it.status is JobStatus.Running }
            ?.let { cancel(it.id) }
    }

    fun cancel(jobId: Long) {
        val job = _jobs.value.firstOrNull { it.id == jobId } ?: return
        when (job.status) {
            is JobStatus.Queued -> {
                discardOutput(job)
                setStatus(jobId, JobStatus.Cancelled)
            }
            is JobStatus.Running -> {
                // Stop the whole run, and say so on the card at
                // once: the job is cancelled from this tap,
                // whatever the encoder does afterwards. Writes
                // that land later for this job are ignored once
                // it is Cancelled (see setStatusWhileRunning), so
                // nothing can revive it.
                runningDeferreds[jobId]?.cancel()
                runningJobs[jobId]?.cancel()
                discardOutput(job)
                setStatus(jobId, JobStatus.Cancelled)
            }
            else -> Unit
        }
    }

    private fun createJob(
        context: Context,
        inputUri: Uri,
        preset: ConversionPreset,
        report: DeviceCodecReport,
        trimStartSeconds: Double?,
        trimEndSeconds: Double?,
        manual: PresetCommands.ManualOptions?,
        speedFactor: Double?,
        targetSizeMb: Int? = null,
        image: PresetCommands.ImageOptions? = null,
    ): ConversionJob {
        val id = nextId++
        val inputName = queryDisplayName(context, inputUri) ?: "input"
        val base = inputName.substringBeforeLast('.', inputName)
        // Probe first: the command is built from what the file actually
        // is (codec, resolution, bitrate), not from guesses. The probe
        // also decides an image job's output shape, so it runs before
        // the output is named, not after.
        val inputInfo = ConversionEngine.probeInput(context, inputUri)
        // A custom job's file shape comes from the manual options, not
        // the placeholder values on the CUSTOM preset entry. An image
        // job's shape comes from its own spec: the input's format for
        // a shrink, the panel's chosen format for a conversion.
        val custom = if (preset == ConversionPreset.CUSTOM) manual else null
        val (outExt, outMime, outKind) = if (custom != null) {
            PresetCommands.manualOutputSpec(custom)
        } else if (
            preset == ConversionPreset.IMAGE_SHRINK ||
            preset == ConversionPreset.IMAGE_CONVERT
        ) {
            PresetCommands.imageOutputSpec(image, inputInfo)
        } else {
            Triple(preset.outputExtension, preset.mimeType, preset.kind)
        }
        val outputName = "${base}_${preset.id}.$outExt"
        val outputUri = MediaStoreOutput.create(
            context, outputName, outKind, outMime,
        )
        if (outputUri == null) {
            AppLog.log(
                "queue",
                "job refused: ${preset.id} for $inputName " +
                    "(output entry could not be created)",
            )
            return ConversionJob(
                id = id, inputUri = inputUri, inputName = inputName, preset = preset,
                outputUri = null, outputName = outputName,
                outputFolder = MediaStoreOutput.folderLabel(outKind),
                command = emptyList(), note = "", inputInfo = inputInfo,
                status = JobStatus.Failed(Strings.get(R.string.queue_output_create_failed)),
            )
        }
        // Image jobs write to a cache file, not the SAF path (see
        // ConversionJob.imageTempPath); the queue copies the
        // finished picture into the entry above on success.
        val imageTempPath = if (
            preset == ConversionPreset.IMAGE_SHRINK ||
            preset == ConversionPreset.IMAGE_CONVERT
        ) {
            val dir = File(context.cacheDir, "image_out").apply { mkdirs() }
            // A WebP job's cache file holds a PNG: the engine
            // cannot write WebP, so it stages a PNG and the copy
            // step re-encodes it with the platform's encoder.
            val tempExt = if (outExt == "webp") "png" else outExt
            File(dir, "job-$id.$tempExt").absolutePath
        } else {
            null
        }
        val writePath = imageTempPath
            ?: ConversionEngine.outputPath(context, outputUri)
        return when (
            val built = if (custom != null) {
                PresetCommands.buildManual(
                    options = custom,
                    inputPath = ConversionEngine.inputPath(context, inputUri),
                    outputPath = writePath,
                    report = report,
                    input = inputInfo,
                )
            } else {
                PresetCommands.build(
                    preset = preset,
                    inputPath = ConversionEngine.inputPath(context, inputUri),
                    outputPath = writePath,
                    report = report,
                    input = inputInfo,
                    trimStartSeconds = trimStartSeconds,
                    trimEndSeconds = trimEndSeconds,
                    speedFactor = speedFactor,
                    targetSizeMb = targetSizeMb,
                    imageOptions = image,
                )
            }
        ) {
            is PresetCommand.Unavailable -> {
                MediaStoreOutput.discard(context, outputUri)
                AppLog.log(
                    "queue",
                    "job refused: ${preset.id} for $inputName " +
                        "(${built.reason})",
                )
                ConversionJob(
                    id = id, inputUri = inputUri, inputName = inputName, preset = preset,
                    outputUri = null, outputName = outputName,
                    outputFolder = MediaStoreOutput.folderLabel(outKind),
                    command = emptyList(), note = "", inputInfo = inputInfo,
                    status = JobStatus.Failed(built.reason),
                )
            }
            is PresetCommand.Ready -> ConversionJob(
                id = id, inputUri = inputUri, inputName = inputName, preset = preset,
                outputUri = outputUri, outputName = outputName,
                outputFolder = MediaStoreOutput.folderLabel(outKind),
                command = built.command, note = built.note,
                inputInfo = inputInfo,
                usedHardwareDecode = built.usedHardwareDecode,
                engine = built.engine,
                manual = custom,
                speedFactor = speedFactor,
                targetSizeMb = targetSizeMb,
                image = image,
                imageTempPath = imageTempPath,
                status = JobStatus.Queued,
            )
        }
    }

    /** Start the runner if it is not already going. */
    private fun pump() {
        if (pumpJob?.isActive == true) return
        pumpJob = scope.launch {
            while (true) {
                val next = _jobs.value.firstOrNull { it.status is JobStatus.Queued }
                if (next == null) {
                    // No job right now. A batch whose Start was
                    // already tapped can still be in creation (see
                    // pendingCreations): wait for it to land
                    // instead of leaving and closing the gate,
                    // which stranded the landed jobs behind a
                    // second Start.
                    if (pendingCreations > 0) {
                        delay(50)
                        continue
                    }
                    break
                }
                // The Start gate: queued jobs wait here until the
                // user taps Start. Jobs added while a batch is already
                // running join it, the gate is open by then.
                if (!gateOpen.value) {
                    gateOpen.first { it }
                }
                // Never two at once, whoever called this loop: if
                // a job is already running, wait for it to leave
                // Running before starting the next. Hardware codec
                // instances are scarce, and parallel encodes are
                // how the queue wedged.
                if (_jobs.value.any { it.status is JobStatus.Running }) {
                    delay(100)
                    continue
                }
                // The job runs as its own coroutine, so Cancel can
                // stop the whole run, and so nothing inside one job
                // can kill this loop or strand the jobs behind it:
                // a run that ends by cancellation is expected here,
                // and any other escape lands the job as Failed
                // instead of leaving it frozen at Running.
                val running = scope.async { runJob(next) }
                runningJobs[next.id] = running
                try {
                    running.await()
                } catch (e: CancellationException) {
                    // The job was cancelled; its status already
                    // says so. Keep the loop going.
                } catch (e: Exception) {
                    AppLog.error(
                        "queue",
                        "job ${next.id} (${next.preset.id}) " +
                            "escaped its runner",
                        e,
                    )
                    if (_jobs.value.firstOrNull { it.id == next.id }
                            ?.status is JobStatus.Running
                    ) {
                        discardOutput(next)
                        setStatus(
                            next.id,
                            JobStatus.Failed(
                                Strings.get(
                                    R.string.queue_conversion_failed_silent,
                                ),
                            ),
                        )
                    }
                } finally {
                    runningJobs.remove(next.id)
                }
            }
            // Drained: re-arm the gate, so the next picked batch
            // waits for its own Start.
            gateOpen.value = false
            // A batch can land in the same beat this loop leaves:
            // its own pump() call then finds this loop still
            // marked active and is turned away. Look once more
            // before going, so landed work is never stranded
            // waiting for a Start that was already tapped.
            pumpJob = null
            if (pendingCreations > 0 ||
                _jobs.value.any { it.status is JobStatus.Queued }
            ) {
                pump()
            }
        }
    }

    private suspend fun runJob(job: ConversionJob) {
        val context = appContext
        setStatus(job.id, JobStatus.Running(null))
        AppLog.log(
            "queue",
            "job ${job.id} started: ${job.preset.id} for ${job.inputName}",
        )
        val collector = LogCollector()
        val startedAt = System.nanoTime()
        // The start of the current attempt: the retry ladders
        // judge "failed fast" per attempt, not per job, so a job
        // that already retried once gets the same honest window
        // on its next attempt.
        var attemptStartedAt = startedAt
        val inputInfo = job.inputInfo
        try {
            val totalMs = totalDurationFor(job, inputInfo?.durationMs)

            // One engine run in its own Deferred, so cancel() can stop
            // this job without killing the pump loop behind it.
            // Cancelling it makes the engine cancel the ffmpeg session.
            suspend fun execute(command: List<String>): EngineResult = coroutineScope {
                // Progress is throttled before it touches the job
                // state: ffmpeg statistics arrive several times a
                // second, and every state write rebuilds the jobs
                // list and recomposes every collector (job cards,
                // the notification), the app felt that churn, not
                // the conversion. At most one update per 500 ms,
                // plus the first report and any whole-percent step.
                var lastForwardAt = 0L
                var lastPercent = -1
                val deferred = async {
                    ConversionEngine.run(
                        command, totalMs,
                        onProgress = { fraction, speed, size ->
                            val now = System.nanoTime() / 1_000_000
                            val percent = fraction?.let { (it * 100).toInt() } ?: -1
                            if (lastForwardAt == 0L || percent != lastPercent ||
                                now - lastForwardAt >= 500
                            ) {
                                lastForwardAt = now
                                lastPercent = percent
                                setStatusWhileRunning(
                                    job.id,
                                    JobStatus.Running(fraction, speed, size),
                                )
                            }
                        },
                        onLog = { line -> collector.append(line) },
                    )
                }
                runningDeferreds[job.id] = deferred
                deferred.await()
            }

            var current = job
            var result = execute(current.command)
            // Decode retry ladder: a hardware decoder that rejects a
            // file fails at startup, within seconds, a failure minutes
            // in is something else and is reported, not retried. The
            // retry rebuilds the same command with CPU decode, updates
            // the job so the card and the log show what actually ran,
            // and the ffmpeg -y flag overwrites the partial output.
            if (result is EngineResult.Failed && current.usedHardwareDecode &&
                (System.nanoTime() - attemptStartedAt) / 1e9 < 20.0
            ) {
                val report = codecReport
                val outUri = current.outputUri
                val rebuilt = if (report != null && outUri != null) {
                    if (current.manual != null) {
                        PresetCommands.buildManual(
                            options = current.manual.copy(hardwareDecode = false),
                            inputPath = ConversionEngine.inputPath(context, current.inputUri),
                            outputPath = ConversionEngine.outputPath(context, outUri),
                            report = report,
                            input = current.inputInfo,
                        )
                    } else {
                        PresetCommands.build(
                            preset = current.preset,
                            inputPath = ConversionEngine.inputPath(context, current.inputUri),
                            outputPath = ConversionEngine.outputPath(context, outUri),
                            report = report,
                            input = current.inputInfo,
                            softwareDecode = true,
                            speedFactor = current.speedFactor,
                            targetSizeMb = current.targetSizeMb,
                            imageOptions = current.image,
                        )
                    }
                } else {
                    null
                }
                if (rebuilt is PresetCommand.Ready) {
                    collector.append(
                        "--- hardware decode failed fast; retrying with CPU decode ---",
                    )
                    current = current.copy(
                        command = rebuilt.command,
                        note = rebuilt.note,
                        usedHardwareDecode = false,
                        engine = rebuilt.engine,
                    )
                    _jobs.update { jobs ->
                        jobs.map { if (it.id == job.id) current else it }
                    }
                    attemptStartedAt = System.nanoTime()
                    result = execute(current.command)
                }
            }
            // Encode retry ladder, the mirror of the decode one: a
            // hardware encoder that rejects a file (a size or rate
            // past what it can configure) fails at startup, within
            // seconds; a failure minutes in is something else and
            // is reported, not retried. The retry rebuilds the same
            // job on the CPU encoder, and the card and the log show
            // what actually ran.
            if (result is EngineResult.Failed &&
                current.engine == EngineKind.HARDWARE &&
                (System.nanoTime() - attemptStartedAt) / 1e9 < 20.0
            ) {
                val report = codecReport
                val outUri = current.outputUri
                val rebuilt = if (report != null && outUri != null) {
                    if (current.manual != null) {
                        val manual = current.manual
                        val cpuVideo = when (manual.video) {
                            PresetCommands.ManualVideoCodec.H264_HW ->
                                PresetCommands.ManualVideoCodec.H264_SW
                            PresetCommands.ManualVideoCodec.HEVC_HW ->
                                PresetCommands.ManualVideoCodec.HEVC_SW
                            PresetCommands.ManualVideoCodec.VP9_HW ->
                                PresetCommands.ManualVideoCodec.VP9_SW
                            PresetCommands.ManualVideoCodec.AV1_HW ->
                                PresetCommands.ManualVideoCodec.AV1_SW
                            else -> manual.video
                        }
                        if (cpuVideo != manual.video) {
                            PresetCommands.buildManual(
                                options = manual.copy(
                                    video = cpuVideo,
                                    hardwareDecode =
                                        current.usedHardwareDecode,
                                ),
                                inputPath = ConversionEngine.inputPath(
                                    context, current.inputUri,
                                ),
                                outputPath = ConversionEngine.outputPath(
                                    context, outUri,
                                ),
                                report = report,
                                input = current.inputInfo,
                            )
                        } else {
                            null
                        }
                    } else {
                        PresetCommands.build(
                            preset = current.preset,
                            inputPath = ConversionEngine.inputPath(
                                context, current.inputUri,
                            ),
                            outputPath = ConversionEngine.outputPath(
                                context, outUri,
                            ),
                            report = report,
                            input = current.inputInfo,
                            softwareDecode = !current.usedHardwareDecode,
                            softwareEncode = true,
                            speedFactor = current.speedFactor,
                            targetSizeMb = current.targetSizeMb,
                            imageOptions = current.image,
                        )
                    }
                } else {
                    null
                }
                if (rebuilt is PresetCommand.Ready) {
                    collector.append(
                        "--- hardware encode failed fast; retrying with CPU encode ---",
                    )
                    current = current.copy(
                        command = rebuilt.command,
                        note = rebuilt.note,
                        engine = rebuilt.engine,
                    )
                    _jobs.update { jobs ->
                        jobs.map { if (it.id == job.id) current else it }
                    }
                    attemptStartedAt = System.nanoTime()
                    result = execute(current.command)
                }
            }
            val elapsedSec = (System.nanoTime() - startedAt) / 1e9
            val finishedJob = current
            when (result) {
                EngineResult.Success -> {
                    // A success that lost the race with the user's
                    // Cancel is not published: the job was cancelled,
                    // its output is discarded like any cancelled job's.
                    val stillRunning = _jobs.value
                        .firstOrNull { it.id == job.id }
                        ?.status is JobStatus.Running
                    // An image job's picture sits in its cache file:
                    // move it into the MediaStore entry before
                    // anything publishes or measures it. A failed
                    // move fails the job the way a failed conversion
                    // does: the entry is discarded, no half picture.
                    val copied = if (stillRunning &&
                        finishedJob.imageTempPath != null
                    ) {
                        copyImageOutput(finishedJob)
                    } else {
                        true
                    }
                    // Read the finished file back before it is
                    // published: a conversion that wrote a broken
                    // file fails here, in plain words, instead of
                    // reporting Done over a corrupt output.
                    val validationError = if (copied && stillRunning) {
                        validateOutput(finishedJob, inputInfo)
                    } else {
                        null
                    }
                    if (!copied) {
                        discardOutput(finishedJob)
                        val reason = Strings.get(
                            R.string.queue_output_create_failed,
                        )
                        finishWithLog(
                            finishedJob, inputInfo, collector,
                            "Failed: $reason", elapsedSec,
                        )
                        AppLog.log(
                            "queue",
                            "job ${job.id} failed: ${job.preset.id}: $reason",
                        )
                        setStatusWhileRunning(
                            job.id, JobStatus.Failed(reason),
                        )
                    } else if (validationError != null) {
                        discardOutput(finishedJob)
                        finishWithLog(
                            finishedJob, inputInfo, collector,
                            "Failed: $validationError", elapsedSec,
                        )
                        AppLog.log(
                            "queue",
                            "job ${job.id} failed validation: " +
                                "${job.preset.id}: $validationError",
                        )
                        setStatusWhileRunning(
                            job.id, JobStatus.Failed(validationError),
                        )
                    } else if (stillRunning) {
                        finishedJob.outputUri?.let {
                            MediaStoreOutput.publish(context, it)
                        }
                        // An image conversion that was told to
                        // keep the photo's details gets them copied
                        // from the original now that the output is
                        // final: FFmpeg cannot carry the full EXIF
                        // block, so the platform's own reader does
                        // it. A failure here never fails the job:
                        // the picture itself is already made.
                        if (finishedJob.image?.keepExif == true) {
                            val copied = runCatching {
                                copyExifTags(finishedJob)
                            }.isSuccess
                            collector.append(
                                if (copied) {
                                    "--- EXIF tags copied from the original ---"
                                } else {
                                    "--- EXIF copy failed; output keeps no details ---"
                                },
                            )
                        }
                        // Capture the output's real size for the
                        // card's size verdict, while the entry is fresh.
                        val outSize = finishedJob.outputUri?.let {
                            originalSizeBytes(it)
                        }
                        if (outSize != null) {
                            _jobs.update { jobs ->
                                jobs.map {
                                    if (it.id == job.id) {
                                        it.copy(outputSizeBytes = outSize)
                                    } else {
                                        it
                                    }
                                }
                            }
                        }
                    } else {
                        discardOutput(finishedJob)
                    }
                    if (copied && validationError == null) {
                        finishWithLog(
                            finishedJob, inputInfo, collector,
                            "Done", elapsedSec,
                        )
                        AppLog.log(
                            "queue",
                            "job ${job.id} done: ${job.preset.id} " +
                                "in ${"%.1f".format(Locale.US, elapsedSec)}s",
                        )
                        setStatusWhileRunning(job.id, JobStatus.Done)
                    }
                }
                EngineResult.Cancelled -> {
                    discardOutput(finishedJob)
                    finishWithLog(finishedJob, inputInfo, collector, "Cancelled", elapsedSec)
                    AppLog.log(
                        "queue",
                        "job ${job.id} cancelled: ${job.preset.id}",
                    )
                    setStatusWhileRunning(job.id, JobStatus.Cancelled)
                }
                is EngineResult.Failed -> {
                    discardOutput(finishedJob)
                    val reason = failureReason(result.logTail)
                    finishWithLog(finishedJob, inputInfo, collector, "Failed: $reason", elapsedSec)
                    AppLog.log(
                        "queue",
                        "job ${job.id} failed: ${job.preset.id}: $reason",
                    )
                    setStatusWhileRunning(job.id, JobStatus.Failed(reason))
                }
            }
        } catch (e: CancellationException) {
            discardOutput(job)
            val elapsedSec = (System.nanoTime() - startedAt) / 1e9
            val latest = _jobs.value.firstOrNull { it.id == job.id } ?: job
            finishWithLog(latest, inputInfo, collector, "Cancelled", elapsedSec)
            AppLog.log(
                "queue",
                "job ${job.id} cancelled: ${job.preset.id}",
            )
            setStatusWhileRunning(job.id, JobStatus.Cancelled)
        } finally {
            runningDeferreds.remove(job.id)
        }
    }

    /**
     * Compose the finished job's debug log and keep it on the job, in
     * memory. Nothing is written to the device here: the file lands in
     * Downloads only when the user taps the log (or shares it), see
     * [saveLog].
     */
    private fun finishWithLog(
        job: ConversionJob,
        info: InputInfo?,
        collector: LogCollector,
        resultLine: String,
        elapsedSec: Double,
    ) {
        val text = buildDebugLog(job, info, collector, resultLine, elapsedSec)
        _jobs.update { jobs ->
            jobs.map { if (it.id == job.id) it.copy(debugLog = text) else it }
        }
    }

    /**
     * Copy the original photo's EXIF tags onto a finished image
     * job's output. Only the descriptive tags travel: the pixel
     * dimensions and the orientation stay behind, because the
     * output's own values are the true ones (its size may have
     * changed, and its pixels are already stored the way they
     * should display). Works for JPEG, PNG and WebP outputs, the
     * formats the platform reader can write.
     */
    private fun copyExifTags(job: ConversionJob) {
        val outUri = job.outputUri ?: return
        val name = job.outputName.lowercase()
        if (!name.endsWith(".jpg") && !name.endsWith(".png") &&
            !name.endsWith(".webp")
        ) {
            return
        }
        val source = appContext.contentResolver
            .openInputStream(job.inputUri)
            ?.use { ExifInterface(it) } ?: return
        val pfd = appContext.contentResolver
            .openFileDescriptor(outUri, "rw") ?: return
        pfd.use {
            val target = ExifInterface(it.fileDescriptor)
            for (tag in EXIF_COPY_TAGS) {
                source.getAttribute(tag)?.let { value ->
                    target.setAttribute(tag, value)
                }
            }
            target.saveAttributes()
        }
    }

    /**
     * Write a finished job's debug log to Download/HWA Converter and
     * point the job at the file. Returns the file's URI (the existing
     * one when the log was already saved), or null when the job has no
     * log or the write is not possible.
     */
    suspend fun saveLog(jobId: Long): Uri? {
        val job = _jobs.value.firstOrNull { it.id == jobId } ?: return null
        job.logUri?.let { return it }
        val text = job.debugLog ?: return null
        val uri = withContext(Dispatchers.IO) {
            DebugLogStore.write(appContext, job, text)
        } ?: return null
        _jobs.update { jobs ->
            jobs.map { if (it.id == jobId) it.copy(logUri = uri) else it }
        }
        return uri
    }

    /**
     * The debug log's header: everything needed to diagnose a conversion
     * without the phone in hand, device, app, the probed input, the
     * exact command, the outcome, followed by the ffmpeg log itself.
     */
    private fun buildDebugLog(
        job: ConversionJob,
        info: InputInfo?,
        collector: LogCollector,
        resultLine: String,
        elapsedSec: Double,
    ): String {
        val sb = StringBuilder()
        sb.appendLine("HWA Converter debug log")
        sb.appendLine(
            "Time: " + SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date()),
        )
        val context = appContext
        val pkg = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0)
        }.getOrNull()
        val code = pkg?.let {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                it.longVersionCode
            } else {
                @Suppress("DEPRECATION") it.versionCode.toLong()
            }
        }
        sb.appendLine("App: ${pkg?.versionName ?: "?"} (build ${code ?: "?"})")
        val soc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Build.SOC_MODEL
        } else {
            "unknown"
        }
        sb.appendLine(
            "Device: ${Build.MANUFACTURER} ${Build.MODEL} · SoC $soc · " +
                "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
        )
        sb.appendLine("Input: ${job.inputName}")
        if (info != null) {
            sb.appendLine(
                "Input probe: format=${info.format ?: "?"} · " +
                    "duration=${info.durationMs?.let { "%.1fs".format(it / 1000.0) } ?: "?"} · " +
                    "size=${info.sizeBytes?.let { "%.1f MB".format(it / 1e6) } ?: "?"} · " +
                    "overall=${info.overallBitrateBps?.let { "%.2f Mbps".format(it / 1e6) } ?: "?"}",
            )
            sb.appendLine(
                "Video stream: ${info.videoCodec ?: "?"} " +
                    "${info.width ?: "?"}x${info.height ?: "?"} @ " +
                    (info.videoBitrateBps?.let { "%.2f Mbps".format(it / 1e6) } ?: "?"),
            )
            sb.appendLine("Audio stream: ${info.audioCodec ?: "none"}")
        } else {
            sb.appendLine("Input probe: unavailable")
        }
        sb.appendLine("Preset: ${job.preset.id} (${Strings.get(job.preset.labelRes)})")
        sb.appendLine("Note: ${job.note}")
        sb.appendLine("Command: ffmpeg " + PresetCommands.displayCommand(job.command))
        sb.appendLine("Result: $resultLine")
        sb.appendLine("Elapsed: ${"%.1f".format(elapsedSec)}s")
        sb.appendLine()
        sb.appendLine("--- ffmpeg log ---")
        sb.append(collector.render())
        return sb.toString()
    }

    /**
     * The progress denominator. For trim it is the length of the cut, not
     * the whole input; for everything else the input duration.
     */
    private fun totalDurationFor(job: ConversionJob, inputDurationMs: Long?): Long? {
        if (job.preset == ConversionPreset.TRIM_COPY) {
            val args = job.command
            val ss = args.getOrNull(args.indexOf("-ss") + 1)?.toDoubleOrNull()
            val to = args.getOrNull(args.indexOf("-to") + 1)?.toDoubleOrNull()
            if (ss != null && to != null && to > ss) return ((to - ss) * 1000).toLong()
        }
        // A speed change stretches or squeezes the runtime by
        // its factor: the output length is the input length over
        // the factor, and progress is measured against the output.
        if (job.preset == ConversionPreset.SPEED) {
            val factor = job.speedFactor
            if (factor != null && factor > 0 && inputDurationMs != null) {
                return (inputDurationMs / factor).toLong()
            }
        }
        return inputDurationMs
    }

    /**
     * Read the finished file back and check it is what the job
     * promised: the expected streams are present, the length is
     * the length the job should have produced, and a long video
     * carries more than one keyframe in its opening seconds.
     * Returns a plain-words reason when the file fails a check,
     * null when it passes (or when there is nothing to check
     * against). ffmpeg exiting cleanly is not proof the file is
     * whole: the 2026-12-06 hardware encodes reported success
     * while writing one keyframe per file, and only reading the
     * output back catches that class.
     */
    private fun validateOutput(
        job: ConversionJob,
        inputInfo: InputInfo?,
    ): String? {
        val outUri = job.outputUri ?: return null
        val info = inputInfo ?: return null
        if (job.imageTempPath != null) return null
        val context = appContext
        val out = ConversionEngine.probeInput(context, outUri)
            ?: return Strings.get(R.string.validation_unreadable)
        val manual = job.manual
        val expectVideo = when {
            manual != null ->
                manual.video != PresetCommands.ManualVideoCodec.NONE
            else -> job.preset.kind == MediaKind.VIDEO
        }
        if (expectVideo && info.videoCodec != null &&
            out.videoCodec == null
        ) {
            return Strings.get(R.string.validation_no_video)
        }
        val expectAudio = when {
            manual != null ->
                manual.audio != PresetCommands.ManualAudioCodec.NONE
            job.preset == ConversionPreset.GIF -> false
            else -> true
        }
        if (expectAudio && info.audioCodec != null &&
            out.audioCodec == null
        ) {
            return Strings.get(R.string.validation_no_audio)
        }
        val expectedMs = totalDurationFor(job, info.durationMs)
        val outMs = out.durationMs
        // Trim is exempt from the length check: a stream-copy cut
        // lands on keyframes by design, so its length is honestly
        // approximate, and failing it would punish the design.
        if ((expectVideo || expectAudio) &&
            job.preset != ConversionPreset.TRIM_COPY &&
            expectedMs != null && outMs != null
        ) {
            val diff = kotlin.math.abs(outMs - expectedMs)
            if (diff > 2_000 && diff > expectedMs / 4) {
                return Strings.get(R.string.validation_duration)
            }
        }
        // Copy jobs are exempt from the keyframe check: a remux
        // faithfully inherits the source's keyframes, sparse or
        // not. The check exists to catch encoders, not copies.
        if (expectVideo && job.engine != EngineKind.COPY &&
            (outMs ?: 0) > 8_000
        ) {
            val keys = ConversionEngine.countKeyframesInWindow(
                ConversionEngine.inputPath(context, outUri),
                windowSeconds = 12,
            )
            if (keys != null && keys < 2) {
                return Strings.get(R.string.validation_keyframes)
            }
        }
        return null
    }

    private fun failureReason(logTail: String): String {
        val lastLine = logTail.lineSequence().map { it.trim() }.lastOrNull { it.isNotEmpty() }
        return if (lastLine != null) {
            Strings.get(R.string.queue_conversion_failed, lastLine)
        } else {
            Strings.get(R.string.queue_conversion_failed_silent)
        }
    }

    private fun setStatus(jobId: Long, status: JobStatus) {
        _jobs.update { jobs ->
            jobs.map { if (it.id == jobId) it.copy(status = status) else it }
        }
    }

    /**
     * Write a status only while the job is still Running. Once the
     * user has cancelled a job its card says Cancelled, and nothing
     * that lands afterwards, a late progress tick, a session that
     * finished anyway, may revive it to Running or Done.
     */
    private fun setStatusWhileRunning(jobId: Long, status: JobStatus) {
        _jobs.update { jobs ->
            jobs.map {
                if (it.id == jobId && it.status is JobStatus.Running) {
                    it.copy(status = status)
                } else {
                    it
                }
            }
        }
    }

    private fun discardOutput(job: ConversionJob) {
        job.imageTempPath?.let { path ->
            scope.launch(Dispatchers.IO) { File(path).delete() }
        }
        val uri = job.outputUri ?: return
        val context = appContext
        scope.launch(Dispatchers.IO) { MediaStoreOutput.discard(context, uri) }
    }

    /**
     * Move a finished image job's picture from its cache file into
     * its MediaStore entry. True when the entry now holds the whole
     * picture; the cache file is removed once it does.
     */
    private fun copyImageOutput(job: ConversionJob): Boolean {
        val temp = job.imageTempPath?.let { File(it) } ?: return false
        val outUri = job.outputUri ?: return false
        val ok = if (job.outputName.lowercase().endsWith(".webp")) {
            writeWebpOutput(job, temp, outUri)
        } else {
            runCatching {
                val stream = appContext.contentResolver
                    .openOutputStream(outUri, "w")
                    ?: error("no output stream")
                stream.use { out ->
                    temp.inputStream().use { it.copyTo(out) }
                }
            }.isSuccess
        }
        if (ok) temp.delete()
        return ok
    }

    /**
     * Finish a WebP image job. Its cache file holds a PNG, the
     * engine having no WebP encoder, so the picture is decoded
     * and written into its entry with the platform's WebP
     * encoder instead of being copied byte for byte. The
     * panel's quality steps become the encoder's 0 to 100
     * quality; a shrink stores no options and takes the highest
     * step, the one its own spec already used for the PNG stage.
     * A picture too large to hold decoded lands as an ordinary
     * failed copy: the job fails, its entry is discarded, and
     * the app does not.
     */
    private fun writeWebpOutput(
        job: ConversionJob,
        temp: File,
        outUri: Uri,
    ): Boolean {
        return try {
            val bitmap = BitmapFactory.decodeFile(temp.absolutePath)
                ?: return false
            try {
                val stream = appContext.contentResolver
                    .openOutputStream(outUri, "w") ?: return false
                val format = if (
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
                ) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION") Bitmap.CompressFormat.WEBP
                }
                val quality = when (job.image?.quality) {
                    PresetCommands.ImageQuality.GOOD -> 85
                    PresetCommands.ImageQuality.SMALL -> 75
                    else -> 92
                }
                stream.use { out -> bitmap.compress(format, quality, out) }
            } finally {
                bitmap.recycle()
            }
        } catch (t: Throwable) {
            false
        }
    }

    /** The display name of a picked file, for the staging UI. */
    fun displayName(uri: Uri): String? = queryDisplayName(appContext, uri)

    private fun queryDisplayName(context: Context, uri: Uri): String? =
        runCatching {
            context.contentResolver.query(
                uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index >= 0) cursor.getString(index) else null
                } else {
                    null
                }
            }
        }.getOrNull() ?: uri.lastPathSegment
}

/** MediaStore entries for conversion outputs: create pending, publish or discard. */
object MediaStoreOutput {

    private const val FOLDER = "HWA Converter"

    fun folderLabel(kind: MediaKind): String = when (kind) {
        MediaKind.AUDIO -> "Music/$FOLDER"
        MediaKind.IMAGE -> "Pictures/$FOLDER"
        MediaKind.VIDEO -> "Movies/$FOLDER"
    }

    /** Create a pending output entry; null when MediaStore refuses. */
    fun create(
        context: Context,
        displayName: String,
        kind: MediaKind,
        mimeType: String,
    ): Uri? {
        val resolver = context.contentResolver
        val volume = MediaStore.VOLUME_EXTERNAL_PRIMARY
        val collection = when (kind) {
            MediaKind.AUDIO -> MediaStore.Audio.Media.getContentUri(volume)
            MediaKind.IMAGE -> MediaStore.Images.Media.getContentUri(volume)
            MediaKind.VIDEO -> MediaStore.Video.Media.getContentUri(volume)
        }
        val directory = when (kind) {
            MediaKind.AUDIO -> Environment.DIRECTORY_MUSIC
            MediaKind.IMAGE -> Environment.DIRECTORY_PICTURES
            MediaKind.VIDEO -> Environment.DIRECTORY_MOVIES
        }
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(
                    MediaStore.MediaColumns.RELATIVE_PATH,
                    "$directory/$FOLDER",
                )
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        }
        return runCatching { resolver.insert(collection, values) }.getOrNull()
    }

    /** Make a finished output visible to other apps. */
    fun publish(context: Context, uri: Uri) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            runCatching { context.contentResolver.update(uri, values, null, null) }
        }
    }

    /** Remove an output entry whose conversion did not complete. */
    fun discard(context: Context, uri: Uri) {
        runCatching { context.contentResolver.delete(uri, null, null) }
    }
}

/** Debug log files in Downloads/HWA Converter, one per finished job. */
object DebugLogStore {

    private const val FOLDER = "HWA Converter"

    /**
     * Write [text] as the job's debug log file and return its URI, or
     * null when the write is not possible. Below API 29 there is no
     * MediaStore Downloads collection, so no log file is written there.
     */
    fun write(context: Context, job: ConversionJob, text: String): Uri? {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val base = job.inputName.substringBeforeLast('.', job.inputName)
        return writeNamed(context, "hwa-log_${base}_$stamp.txt", text)
    }

    /**
     * Write [text] to Downloads/HWA Converter under an exact file
     * name and return its URI, or null when the write is not
     * possible. Below API 29 there is no MediaStore Downloads
     * collection, so no file is written there.
     */
    fun writeNamed(context: Context, displayName: String, text: String): Uri? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
            put(
                MediaStore.MediaColumns.RELATIVE_PATH,
                Environment.DIRECTORY_DOWNLOADS + "/" + FOLDER,
            )
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val collection =
            MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val uri = runCatching { resolver.insert(collection, values) }.getOrNull()
            ?: return null
        val written = runCatching {
            resolver.openOutputStream(uri)?.use {
                it.write(text.toByteArray(Charsets.UTF_8))
            }
            true
        }.getOrDefault(false)
        if (!written) {
            runCatching { resolver.delete(uri, null, null) }
            return null
        }
        val publish = ContentValues().apply {
            put(MediaStore.MediaColumns.IS_PENDING, 0)
        }
        runCatching { resolver.update(uri, publish, null, null) }
        return uri
    }
}

/**
 * The one queue for the whole process. The UI's ViewModel and the
 * foreground service both talk to this instance, so the notification
 * and the job cards always describe the same conversions.
 */
object ConversionRuntime {

    @Volatile
    private var instance: ConversionQueue? = null

    fun get(context: Context): ConversionQueue =
        instance ?: synchronized(this) {
            instance ?: ConversionQueue(context.applicationContext)
                .also { instance = it }
        }
}

/**
 * The UI's handle on the shared queue. It mirrors the runtime queue's
 * jobs into its own flow so the screens can collect one stable flow;
 * the conversions themselves live in [ConversionQueue], not here, so
 * they survive the screen being destroyed and recreated.
 */
class ConversionQueueViewModel : ViewModel() {

    private val _jobs = MutableStateFlow<List<ConversionJob>>(emptyList())
    val jobs: StateFlow<List<ConversionJob>> = _jobs

    private val _awaitingStart = MutableStateFlow(false)

    /** Mirror of the shared queue's Start-gate state. */
    val awaitingStart: StateFlow<Boolean> = _awaitingStart

    /** One staged file: what the Convert tab shows before Start. */
    data class StagedFile(
        val uri: Uri,
        val name: String,
        val info: InputInfo?,
    )

    private val _stagedFiles = MutableStateFlow<List<StagedFile>>(emptyList())

    /**
     * Files picked on the Convert tab, waiting for a conversion and
     * Start. Held here, not in the screen, so switching tabs cannot
     * lose the batch: the screen is destroyed on every tab switch,
     * this view model is not.
     */
    val stagedFiles: StateFlow<List<StagedFile>> = _stagedFiles

    private val _batchPresetId = MutableStateFlow<String?>(null)

    /** The conversion chosen for the staged batch, once chosen. */
    val batchPresetId: StateFlow<String?> = _batchPresetId

    private val _cascadePlayed = MutableStateFlow(false)

    /**
     * Whether the staged list's entrance cascade has played for
     * the current batch. It plays once, when a batch is staged,
     * and never again for that batch: the menus are simply there,
     * however the user scrolls. Held here with the rest of the
     * staging state so neither scrolling nor a tab switch can
     * replay it. A new batch resets it in [stage].
     */
    val cascadePlayed: StateFlow<Boolean> = _cascadePlayed

    /** The Convert tab reports the batch's one cascade is done. */
    fun markCascadePlayed() {
        _cascadePlayed.value = true
    }

    private var queue: ConversionQueue? = null

    /** Connect to the shared queue (idempotent). */
    fun attach(context: Context) {
        if (queue != null) return
        val shared = ConversionRuntime.get(context)
        queue = shared
        viewModelScope.launch {
            shared.jobs.collect { _jobs.value = it }
        }
        viewModelScope.launch {
            shared.awaitingStart.collect { _awaitingStart.value = it }
        }
    }

    /**
     * Stage picked files: resolve each name and probe each file,
     * then hold them here until Start turns them into jobs. The
     * probe is the same one job creation runs, so the facts on the
     * staged cards are the facts the jobs will carry.
     */
    fun stage(context: Context, uris: List<Uri>) {
        attach(context)
        val app = context.applicationContext
        val shared = queue
        viewModelScope.launch {
            // One entry per file: a file that is already staged
            // (picked twice, or shared while it sits in the batch)
            // is not staged again, and neither is a repeat inside
            // this one pick.
            val fresh = uris.distinctBy { it.toString() }.filter { uri ->
                _stagedFiles.value.none { it.uri.toString() == uri.toString() }
            }
            if (fresh.isEmpty()) return@launch
            val probed = withContext(Dispatchers.IO) {
                fresh.map { uri ->
                    StagedFile(
                        uri = uri,
                        name = shared?.displayName(uri)
                            ?: uri.lastPathSegment ?: "input",
                        info = ConversionEngine.probeInput(app, uri),
                    )
                }
            }
            if (_stagedFiles.value.isEmpty()) {
                // A batch staged onto an empty tab is a new
                // batch: it starts unchosen (the previous batch's
                // conversion was left in place when that batch
                // emptied, so its menus could fade out as they
                // were; it is forgotten here, before the new
                // menus show) and its entrance cascade may play.
                _batchPresetId.value = null
                _cascadePlayed.value = false
            }
            _stagedFiles.value = _stagedFiles.value + probed
        }
    }

    /** Record the conversion chosen for the staged batch. */
    fun setBatchPreset(id: String?) {
        _batchPresetId.value = id
    }

    /**
     * Take one file back out of the staged batch. Removing the
     * last one deliberately keeps the chosen conversion for now:
     * the staged menus fade out as the block they were in, with
     * nothing collapsing inside the fade, and the conversion is
     * forgotten when the next batch is staged (see [stage]), so
     * every batch still starts unchosen, like the first.
     */
    fun unstage(uri: Uri) {
        _stagedFiles.value = _stagedFiles.value.filterNot { it.uri == uri }
    }

    /** Start took the batch: forget the staging. */
    fun clearStaging() {
        _stagedFiles.value = emptyList()
        _batchPresetId.value = null
    }

    /** The Start button: open the gate and run the queued jobs. */
    fun start(context: Context) {
        attach(context)
        queue?.start()
        ConversionService.start(context)
    }

    fun addJobs(
        context: Context,
        uris: List<Uri>,
        preset: ConversionPreset,
        report: DeviceCodecReport,
        trimStartSeconds: Double?,
        trimEndSeconds: Double?,
        manual: PresetCommands.ManualOptions? = null,
        speedFactor: Double? = null,
        targetSizeMb: Int? = null,
        image: PresetCommands.ImageOptions? = null,
    ) {
        attach(context)
        queue?.addJobs(
            uris, preset, report, trimStartSeconds, trimEndSeconds, manual,
            speedFactor, targetSizeMb, image,
        )
        ConversionService.start(context)
    }

    /** Drop every finished job from the list. */
    fun clearFinished() {
        queue?.clearFinished()
    }

    /** Delete one finished job's original file from the device. */
    suspend fun deleteOriginal(job: ConversionJob): ConversionQueue.DeleteOutcome? =
        queue?.deleteOriginal(job)

    /** Record the answer to the system's delete approval dialog. */
    fun markOriginal(jobId: Long, deleted: Boolean) {
        queue?.markOriginal(jobId, deleted)
    }

    /** The original file's size in bytes, when known. */
    fun originalSizeBytes(uri: Uri): Long? = queue?.originalSizeBytes(uri)

    /** Save a finished job's debug log to the device, on the user's tap. */
    fun saveLog(jobId: Long) {
        viewModelScope.launch { queue?.saveLog(jobId) }
    }

    fun cancel(jobId: Long) {
        queue?.cancel(jobId)
    }
}
