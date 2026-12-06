package io.github.justvisiting992.mediaconverter.core.engine

import androidx.annotation.StringRes
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt
import io.github.justvisiting992.mediaconverter.BuildConfig
import io.github.justvisiting992.mediaconverter.R
import io.github.justvisiting992.mediaconverter.core.capability.DeviceCodecReport
import io.github.justvisiting992.mediaconverter.core.capability.EncoderCapability
import io.github.justvisiting992.mediaconverter.core.locale.Strings

/**
 * What the user wants done to a file, a goal, not an encoder. The engine
 * decides which encoder serves the goal, from the live [DeviceCodecReport].
 *
 * The rule this file exists to enforce: a preset is only offered when the
 * device can actually run it, and a hardware preset never silently falls
 * back to the CPU. If the hardware encoder is missing, [PresetCommands]
 * returns [PresetCommand.Unavailable] with the reason in plain words.
 */
/** Which MediaStore collection an output belongs in. */
enum class MediaKind { VIDEO, AUDIO, IMAGE }

enum class ConversionPreset(
    val id: String,
    @StringRes val labelRes: Int,
    @StringRes val descriptionRes: Int,
    val outputExtension: String,
    val kind: MediaKind,
    val mimeType: String,
) {
    H264_HARDWARE(
        id = "h264-hw",
        labelRes = R.string.preset_h264_hw_label,
        descriptionRes = R.string.preset_h264_hw_desc,
        outputExtension = "mp4",
        kind = MediaKind.VIDEO,
        mimeType = "video/mp4",
    ),
    HEVC_HARDWARE(
        id = "hevc-hw",
        labelRes = R.string.preset_hevc_hw_label,
        descriptionRes = R.string.preset_hevc_hw_desc,
        outputExtension = "mp4",
        kind = MediaKind.VIDEO,
        mimeType = "video/mp4",
    ),
    VP9_HARDWARE(
        id = "vp9-hw",
        labelRes = R.string.preset_vp9_hw_label,
        descriptionRes = R.string.preset_vp9_hw_desc,
        outputExtension = "webm",
        kind = MediaKind.VIDEO,
        mimeType = "video/webm",
    ),
    AV1_HARDWARE(
        id = "av1-hw",
        labelRes = R.string.preset_av1_hw_label,
        descriptionRes = R.string.preset_av1_hw_desc,
        outputExtension = "mp4",
        kind = MediaKind.VIDEO,
        mimeType = "video/mp4",
    ),
    H264_SOFTWARE(
        id = "h264-sw-max",
        labelRes = R.string.preset_h264_sw_label,
        descriptionRes = R.string.preset_h264_sw_desc,
        outputExtension = "mp4",
        kind = MediaKind.VIDEO,
        mimeType = "video/mp4",
    ),
    HEVC_SOFTWARE(
        id = "hevc-sw-max",
        labelRes = R.string.preset_hevc_sw_label,
        descriptionRes = R.string.preset_hevc_sw_desc,
        outputExtension = "mp4",
        kind = MediaKind.VIDEO,
        mimeType = "video/mp4",
    ),
    VP9_SOFTWARE(
        id = "vp9-sw",
        labelRes = R.string.preset_vp9_sw_label,
        descriptionRes = R.string.preset_vp9_sw_desc,
        outputExtension = "webm",
        kind = MediaKind.VIDEO,
        mimeType = "video/webm",
    ),
    AV1_SOFTWARE(
        id = "av1-sw",
        labelRes = R.string.preset_av1_sw_label,
        descriptionRes = R.string.preset_av1_sw_desc,
        outputExtension = "mp4",
        kind = MediaKind.VIDEO,
        mimeType = "video/mp4",
    ),
    AUDIO_AAC(
        id = "audio-aac",
        labelRes = R.string.preset_audio_aac_label,
        descriptionRes = R.string.preset_audio_aac_desc,
        outputExtension = "m4a",
        kind = MediaKind.AUDIO,
        mimeType = "audio/mp4",
    ),
    AUDIO_MP3(
        id = "audio-mp3",
        labelRes = R.string.preset_audio_mp3_label,
        descriptionRes = R.string.preset_audio_mp3_desc,
        outputExtension = "mp3",
        kind = MediaKind.AUDIO,
        mimeType = "audio/mpeg",
    ),
    AUDIO_OPUS(
        id = "audio-opus",
        labelRes = R.string.preset_audio_opus_label,
        descriptionRes = R.string.preset_audio_opus_desc,
        outputExtension = "opus",
        kind = MediaKind.AUDIO,
        mimeType = "audio/opus",
    ),
    AUDIO_FLAC(
        id = "audio-flac",
        labelRes = R.string.preset_audio_flac_label,
        descriptionRes = R.string.preset_audio_flac_desc,
        outputExtension = "flac",
        kind = MediaKind.AUDIO,
        mimeType = "audio/flac",
    ),
    AUDIO_WAV(
        id = "audio-wav",
        labelRes = R.string.preset_audio_wav_label,
        descriptionRes = R.string.preset_audio_wav_desc,
        outputExtension = "wav",
        kind = MediaKind.AUDIO,
        mimeType = "audio/wav",
    ),
    REMUX_MP4(
        id = "remux-mp4",
        labelRes = R.string.preset_remux_mp4_label,
        descriptionRes = R.string.preset_remux_mp4_desc,
        outputExtension = "mp4",
        kind = MediaKind.VIDEO,
        mimeType = "video/mp4",
    ),
    REMUX_MKV(
        id = "remux-mkv",
        labelRes = R.string.preset_remux_mkv_label,
        descriptionRes = R.string.preset_remux_mkv_desc,
        outputExtension = "mkv",
        kind = MediaKind.VIDEO,
        mimeType = "video/x-matroska",
    ),
    TRIM_COPY(
        id = "trim-copy",
        labelRes = R.string.preset_trim_label,
        descriptionRes = R.string.preset_trim_desc,
        outputExtension = "mp4",
        kind = MediaKind.VIDEO,
        mimeType = "video/mp4",
    ),
    GIF(
        id = "gif",
        labelRes = R.string.preset_gif_label,
        descriptionRes = R.string.preset_gif_desc,
        outputExtension = "gif",
        kind = MediaKind.IMAGE,
        mimeType = "image/gif",
    ),
    SPEED(
        id = "speed",
        labelRes = R.string.preset_speed_label,
        descriptionRes = R.string.preset_speed_desc,
        outputExtension = "mp4",
        kind = MediaKind.VIDEO,
        mimeType = "video/mp4",
    ),
    REVERSE(
        id = "reverse",
        labelRes = R.string.preset_reverse_label,
        descriptionRes = R.string.preset_reverse_desc,
        outputExtension = "mp4",
        kind = MediaKind.VIDEO,
        mimeType = "video/mp4",
    ),
    FIT_SIZE(
        id = "fit-size",
        labelRes = R.string.preset_fit_size_label,
        descriptionRes = R.string.preset_fit_size_desc,
        outputExtension = "mp4",
        kind = MediaKind.VIDEO,
        mimeType = "video/mp4",
    ),
    IMAGE_SHRINK(
        // The extension and mime type here are placeholders: a
        // shrink keeps the input's own format, so the queue asks
        // imageOutputSpec for the real ones, per file, the way a
        // custom job's shape comes from its manual options.
        id = "image-shrink",
        labelRes = R.string.preset_image_shrink_label,
        descriptionRes = R.string.preset_image_shrink_desc,
        outputExtension = "jpg",
        kind = MediaKind.IMAGE,
        mimeType = "image/jpeg",
    ),
    IMAGE_CONVERT(
        // Same placeholder story as IMAGE_SHRINK: the chosen
        // format decides the real extension and mime type.
        id = "image-convert",
        labelRes = R.string.preset_image_convert_label,
        descriptionRes = R.string.preset_image_convert_desc,
        outputExtension = "jpg",
        kind = MediaKind.IMAGE,
        mimeType = "image/jpeg",
    ),
    CUSTOM(
        id = "custom",
        labelRes = R.string.preset_custom_label,
        descriptionRes = R.string.preset_custom_desc,
        outputExtension = "mp4",
        kind = MediaKind.VIDEO,
        mimeType = "video/mp4",
    ),
}

/** Which engine runs the job, shown to the user, never hidden. */
enum class EngineKind {
    HARDWARE,
    SOFTWARE,
    COPY,
}

/** The outcome of building a command for one preset. */
sealed interface PresetCommand {
    /** A runnable ffmpeg argument list (without the leading `ffmpeg`). */
    data class Ready(
        val command: List<String>,
        val engine: EngineKind,
        /** One line for the job log: which encoder, and why. */
        val note: String,
        /** True when the command decodes the input on the media engine. */
        val usedHardwareDecode: Boolean = false,
    ) : PresetCommand

    /** The preset cannot run on this device, or is missing an input it needs. */
    data class Unavailable(val reason: String) : PresetCommand
}

/**
 * Turns a preset + a live capability report into the exact ffmpeg command
 * the app will run. This is the layer in front of FFmpeg: it picks the
 * encoder, pins it by component name, and refuses, loudly, when the
 * hardware the preset needs is not there.
 *
 * The command is also input-aware. Decoding is half the pipeline: a
 * hardware encoder fed by a software decoder still pegs the CPU (a
 * 1080p AV1 WebM decodes through libdav1d at ~70% CPU while the media
 * engine idles between frames, measured on-device, 2026-11-26). So
 * when the probe found a hardware decoder for the input's codec, the
 * command selects FFmpeg's matching `*_mediacodec` decoder. If that
 * decoder rejects the file it fails within seconds, and the queue
 * retries once with software decode and says so, see ConversionQueue.
 *
 * FFmpeg facts this relies on (ffmpeg-kit-full-gpl 8.1.9, FFmpeg 8.1.2):
 * - The MediaCodec wrappers (`h264_mediacodec`, `hevc_mediacodec`,
 *   `vp9_mediacodec`, `av1_mediacodec` for decode; the first two for
 *   encode) are in every ffmpeg-kit variant. The encoder's `codec_name`
 *   option selects the backend via MediaCodec createCodecByName (NULL by
 *   default = createEncoderByType, i.e. the platform's pick). Decoders
 *   have no equivalent pin, the wrapper resolves the platform decoder
 *   for the codec, which on a probed device is the hardware component.
 * - Hardware encoders take no CRF, bitrate only (`-b:v`). 8-bit input
 *   only, hence `-pix_fmt yuv420p`.
 * - The software path is libx264/libx265, which is why this app is GPL.
 */
object PresetCommands {

    /**
     * Presets this device can actually run, in display order. Hardware
     * presets appear only when the report has a hardware encoder for them;
     * software, audio and trim always work.
     */
    fun availablePresets(report: DeviceCodecReport): List<ConversionPreset> =
        ConversionPreset.entries.filter { preset ->
            when (preset) {
                ConversionPreset.H264_HARDWARE ->
                    report.hasHardwareEncoder(DeviceCodecReport.MIME_AVC)
                ConversionPreset.HEVC_HARDWARE ->
                    report.hasHardwareEncoder(DeviceCodecReport.MIME_HEVC)
                ConversionPreset.VP9_HARDWARE ->
                    // FFmpeg's VP9/AV1 MediaCodec encoder wrappers arrived
                    // in FFmpeg 6.1; the legacy edition's FFmpeg 6.0 does
                    // not have them, so these presets are never offered
                    // there, whatever the probe finds.
                    !BuildConfig.LEGACY_ENGINE &&
                        report.hasHardwareEncoder(DeviceCodecReport.MIME_VP9)
                ConversionPreset.AV1_HARDWARE ->
                    !BuildConfig.LEGACY_ENGINE &&
                        report.hasHardwareEncoder(DeviceCodecReport.MIME_AV1)
                else -> true
            }
        }

    /**
     * Build the ffmpeg command for [preset], or say why it cannot run.
     *
     * [input] is the probed description of the source file; when present
     * it drives the decoder choice and the bitrate (see [hardwareBitrate]).
     * [softwareDecode] forces CPU decode, the queue sets it when it
     * retries a job whose hardware decoder failed fast. [trimStartSeconds]
     * / [trimEndSeconds] are only read by [ConversionPreset.TRIM_COPY],
     * [speedFactor] only by [ConversionPreset.SPEED], [targetSizeMb]
     * only by [ConversionPreset.FIT_SIZE], and [imageOptions] only
     * by [ConversionPreset.IMAGE_CONVERT].
     */
    fun build(
        preset: ConversionPreset,
        inputPath: String,
        outputPath: String,
        report: DeviceCodecReport,
        input: InputInfo? = null,
        softwareDecode: Boolean = false,
        videoBitrateBps: Long? = null,
        trimStartSeconds: Double? = null,
        trimEndSeconds: Double? = null,
        speedFactor: Double? = null,
        targetSizeMb: Int? = null,
        imageOptions: ImageOptions? = null,
        softwareEncode: Boolean = false,
    ): PresetCommand {
        // A photo is not a video and a video is not a photo. The
        // image presets are the only ones that run on a photo
        // (plus Make a GIF, which turns a still into a one-frame
        // GIF just fine), and they refuse everything else, so a
        // mixed batch fails per file in plain words instead of
        // producing junk files.
        if (input != null && input.isImage &&
            preset != ConversionPreset.IMAGE_SHRINK &&
            preset != ConversionPreset.IMAGE_CONVERT &&
            preset != ConversionPreset.GIF
        ) {
            return PresetCommand.Unavailable(
                Strings.get(R.string.refusal_is_image),
            )
        }
        if (input != null && !input.isImage &&
            (preset == ConversionPreset.IMAGE_SHRINK ||
                preset == ConversionPreset.IMAGE_CONVERT)
        ) {
            return PresetCommand.Unavailable(
                Strings.get(R.string.refusal_not_image),
            )
        }
        return when (preset) {
        ConversionPreset.H264_HARDWARE -> if (softwareEncode) {
            build(
                preset = ConversionPreset.H264_SOFTWARE,
                inputPath = inputPath,
                outputPath = outputPath,
                report = report,
                input = input,
                softwareDecode = softwareDecode,
            )
        } else {
            hardwareVideo(
            mimeType = DeviceCodecReport.MIME_AVC,
            ffmpegEncoder = "h264_mediacodec",
            codecLabel = "H.264",
            inputPath = inputPath,
            outputPath = outputPath,
            report = report,
            input = input,
            softwareDecode = softwareDecode,
            videoBitrateBps = videoBitrateBps,
            extraVideoArgs = emptyList(),
        ) }
        ConversionPreset.HEVC_HARDWARE -> if (softwareEncode) {
            build(
                preset = ConversionPreset.HEVC_SOFTWARE,
                inputPath = inputPath,
                outputPath = outputPath,
                report = report,
                input = input,
                softwareDecode = softwareDecode,
            )
        } else {
            hardwareVideo(
            mimeType = DeviceCodecReport.MIME_HEVC,
            ffmpegEncoder = "hevc_mediacodec",
            codecLabel = "HEVC",
            inputPath = inputPath,
            outputPath = outputPath,
            report = report,
            input = input,
            softwareDecode = softwareDecode,
            videoBitrateBps = videoBitrateBps,
            // hvc1 tag: the MP4 brand Apple players expect for HEVC.
            extraVideoArgs = listOf("-tag:v", "hvc1"),
        ) }
        ConversionPreset.VP9_HARDWARE -> if (softwareEncode) {
            build(
                preset = ConversionPreset.VP9_SOFTWARE,
                inputPath = inputPath,
                outputPath = outputPath,
                report = report,
                input = input,
                softwareDecode = softwareDecode,
            )
        } else {
            hardwareVideo(
            mimeType = DeviceCodecReport.MIME_VP9,
            ffmpegEncoder = "vp9_mediacodec",
            codecLabel = "VP9",
            inputPath = inputPath,
            outputPath = outputPath,
            report = report,
            input = input,
            softwareDecode = softwareDecode,
            videoBitrateBps = videoBitrateBps,
            extraVideoArgs = emptyList(),
            audioArgs = listOf("-c:a", "libopus", "-b:a", "128k"),
            containerArgs = emptyList(),
        ) }
        ConversionPreset.AV1_HARDWARE -> if (softwareEncode) {
            build(
                preset = ConversionPreset.AV1_SOFTWARE,
                inputPath = inputPath,
                outputPath = outputPath,
                report = report,
                input = input,
                softwareDecode = softwareDecode,
            )
        } else {
            hardwareVideo(
            mimeType = DeviceCodecReport.MIME_AV1,
            ffmpegEncoder = "av1_mediacodec",
            codecLabel = "AV1",
            inputPath = inputPath,
            outputPath = outputPath,
            report = report,
            input = input,
            softwareDecode = softwareDecode,
            videoBitrateBps = videoBitrateBps,
            extraVideoArgs = emptyList(),
        ) }
        ConversionPreset.H264_SOFTWARE -> {
            val decode = decodeChoice(report, input, softwareDecode)
            PresetCommand.Ready(
                command = listOf("-y") + decode.args + listOf(
                    "-i", inputPath,
                    "-threads", "0",
                    "-c:v", "libx264", "-preset", "slow", "-crf", "18",
                    "-pix_fmt", "yuv420p",
                    "-c:a", "aac", "-b:a", "128k",
                    "-sn",
                    "-movflags", "+faststart",
                    outputPath,
                ),
                engine = EngineKind.SOFTWARE,
                note = Strings.get(R.string.note_sw_x264, decode.label),
                usedHardwareDecode = decode.hardware,
            )
        }
        ConversionPreset.HEVC_SOFTWARE -> {
            val decode = decodeChoice(report, input, softwareDecode)
            PresetCommand.Ready(
                command = listOf("-y") + decode.args + listOf(
                    "-i", inputPath,
                    "-threads", "0",
                    "-c:v", "libx265", "-preset", "medium", "-crf", "22",
                    "-pix_fmt", "yuv420p", "-tag:v", "hvc1",
                    "-c:a", "aac", "-b:a", "128k",
                    "-sn",
                    "-movflags", "+faststart",
                    outputPath,
                ),
                engine = EngineKind.SOFTWARE,
                note = Strings.get(R.string.note_sw_x265, decode.label),
                usedHardwareDecode = decode.hardware,
            )
        }
        ConversionPreset.VP9_SOFTWARE -> {
            val decode = decodeChoice(report, input, softwareDecode)
            PresetCommand.Ready(
                command = listOf("-y") + decode.args + listOf(
                    "-i", inputPath,
                    "-threads", "0",
                    // Constant-quality VP9: -b:v 0 with a CRF target.
                    "-c:v", "libvpx-vp9", "-b:v", "0", "-crf", "30",
                    "-deadline", "good", "-cpu-used", "2", "-row-mt", "1",
                    "-pix_fmt", "yuv420p",
                    "-c:a", "libopus", "-b:a", "128k",
                    "-sn",
                    outputPath,
                ),
                engine = EngineKind.SOFTWARE,
                note = Strings.get(R.string.note_sw_vp9, decode.label),
                usedHardwareDecode = decode.hardware,
            )
        }
        ConversionPreset.AV1_SOFTWARE -> {
            val decode = decodeChoice(report, input, softwareDecode)
            PresetCommand.Ready(
                command = listOf("-y") + decode.args + listOf(
                    "-i", inputPath,
                    "-threads", "0",
                    // libaom is the AV1 encoder in this FFmpeg build (no
                    // SVT-AV1); cpu-used 5 is the usable speed/quality
                    // point, and it is still slow, hence the label.
                    "-c:v", "libaom-av1", "-crf", "32", "-b:v", "0",
                    "-cpu-used", "5", "-row-mt", "1",
                    "-pix_fmt", "yuv420p",
                    "-c:a", "aac", "-b:a", "128k",
                    "-sn",
                    "-movflags", "+faststart",
                    outputPath,
                ),
                engine = EngineKind.SOFTWARE,
                note = Strings.get(R.string.note_sw_av1, decode.label),
                usedHardwareDecode = decode.hardware,
            )
        }
        ConversionPreset.CUSTOM -> PresetCommand.Unavailable(
            Strings.get(R.string.refusal_custom_path),
        )
        ConversionPreset.AUDIO_AAC -> PresetCommand.Ready(
            command = listOf(
                "-y", "-i", inputPath,
                "-vn", "-c:a", "aac", "-b:a", "192k",
                outputPath,
            ),
            engine = EngineKind.SOFTWARE,
            note = Strings.get(R.string.note_audio_aac),
        )
        ConversionPreset.AUDIO_MP3 -> PresetCommand.Ready(
            command = listOf(
                "-y", "-i", inputPath,
                "-vn", "-c:a", "libmp3lame", "-b:a", "192k",
                outputPath,
            ),
            engine = EngineKind.SOFTWARE,
            note = Strings.get(R.string.note_audio_mp3),
        )
        ConversionPreset.AUDIO_OPUS -> PresetCommand.Ready(
            command = listOf(
                "-y", "-i", inputPath,
                "-vn", "-c:a", "libopus", "-b:a", "128k",
                outputPath,
            ),
            engine = EngineKind.SOFTWARE,
            note = Strings.get(R.string.note_audio_opus),
        )
        ConversionPreset.AUDIO_FLAC -> PresetCommand.Ready(
            command = listOf(
                "-y", "-i", inputPath,
                "-vn", "-c:a", "flac",
                outputPath,
            ),
            engine = EngineKind.SOFTWARE,
            note = Strings.get(R.string.note_audio_flac),
        )
        ConversionPreset.AUDIO_WAV -> PresetCommand.Ready(
            command = listOf(
                "-y", "-i", inputPath,
                "-vn", "-c:a", "pcm_s16le",
                outputPath,
            ),
            engine = EngineKind.SOFTWARE,
            note = Strings.get(R.string.note_audio_wav),
        )
        ConversionPreset.REMUX_MP4 -> PresetCommand.Ready(
            command = listOf(
                "-y", "-i", inputPath,
                // Picture and sound only: subtitle, data and
                // attachment streams an MP4 cannot hold would fail
                // the whole copy, and a remux promises the film,
                // not its side streams.
                "-map", "0:v?", "-map", "0:a?",
                "-c", "copy",
                "-movflags", "+faststart",
                outputPath,
            ),
            engine = EngineKind.COPY,
            note = Strings.get(R.string.note_remux_mp4),
        )
        ConversionPreset.REMUX_MKV -> PresetCommand.Ready(
            command = listOf(
                "-y", "-i", inputPath,
                "-c", "copy",
                outputPath,
            ),
            engine = EngineKind.COPY,
            note = Strings.get(R.string.note_remux_mkv),
        )
        ConversionPreset.GIF -> {
            val decode = decodeChoice(report, input, softwareDecode)
            PresetCommand.Ready(
                command = listOf("-y") + decode.args + listOf(
                    "-i", inputPath,
                    "-threads", "0",
                    "-an",
                    "-sn",
                    "-vf", "fps=12,scale=480:-2:flags=lanczos",
                    "-loop", "0",
                    outputPath,
                ),
                engine = EngineKind.SOFTWARE,
                note = Strings.get(R.string.note_gif, decode.label),
                usedHardwareDecode = decode.hardware,
            )
        }
        ConversionPreset.SPEED -> {
            val factor = speedFactor
            when {
                factor == null || factor <= 0.0 ->
                    PresetCommand.Unavailable(
                        Strings.get(R.string.refusal_speed_missing),
                    )
                // A file the probe knows has sound but no picture
                // has nothing to speed up as a video.
                input != null && input.videoCodec == null &&
                    input.audioCodec != null ->
                    PresetCommand.Unavailable(
                        Strings.get(R.string.refusal_no_video),
                    )
                else -> editVideo(
                    inputPath = inputPath,
                    outputPath = outputPath,
                    report = report,
                    input = input,
                    softwareDecode = softwareDecode,
                    softwareEncode = softwareEncode,
                    filterArgs = listOf(
                        "-vf", "setpts=PTS/${factorText(factor)}",
                        "-af", atempoChain(factor),
                    ),
                )
            }
        }
        ConversionPreset.REVERSE -> {
            val durationMs = input?.durationMs
            when {
                input != null && input.videoCodec == null &&
                    input.audioCodec != null ->
                    PresetCommand.Unavailable(
                        Strings.get(R.string.refusal_no_video),
                    )
                durationMs != null &&
                    durationMs > REVERSE_MAX_DURATION_MS ->
                    PresetCommand.Unavailable(
                        Strings.get(R.string.refusal_reverse_long),
                    )
                // An unknown length cannot be segmented, and the
                // unsegmented filter holds every frame in memory:
                // refuse rather than risk the phone's RAM on a file
                // whose length nobody knows.
                durationMs == null ->
                    PresetCommand.Unavailable(
                        Strings.get(R.string.refusal_reverse_unknown),
                    )
                else -> editVideo(
                    inputPath = inputPath,
                    outputPath = outputPath,
                    report = report,
                    input = input,
                    softwareDecode = softwareDecode,
                    softwareEncode = softwareEncode,
                    filterArgs = reverseFilterArgs(input),
                )
            }
        }
        ConversionPreset.TRIM_COPY -> {
            if (trimStartSeconds == null || trimEndSeconds == null ||
                trimEndSeconds <= trimStartSeconds
            ) {
                PresetCommand.Unavailable(
                    Strings.get(R.string.refusal_trim_times),
                )
            } else {
                PresetCommand.Ready(
                    // -ss before -i: fast seek. With -c copy the cut lands
                    // on the nearest keyframe, so the edges are approximate.
                    command = listOf(
                        "-y", "-ss", trimStartSeconds.toString(),
                        "-to", trimEndSeconds.toString(),
                        "-i", inputPath,
                        "-c", "copy",
                        outputPath,
                    ),
                    engine = EngineKind.COPY,
                    note = Strings.get(R.string.note_trim),
                )
            }
        }
        ConversionPreset.FIT_SIZE -> fitSize(
            inputPath = inputPath,
            outputPath = outputPath,
            report = report,
            input = input,
            softwareDecode = softwareDecode,
            softwareEncode = softwareEncode,
            targetSizeMb = targetSizeMb,
        )
        ConversionPreset.IMAGE_SHRINK -> imageCommand(
            inputPath = inputPath,
            outputPath = outputPath,
            input = input,
            options = null,
        )
        ConversionPreset.IMAGE_CONVERT -> imageCommand(
            inputPath = inputPath,
            outputPath = outputPath,
            input = input,
            options = imageOptions ?: ImageOptions(),
        )
        }
    }

    /**
     * The output frame rate and GOP size a MediaCodec encode is
     * pinned to, from the rate the encode will actually run at.
     * Without a pin, FFmpeg configures the encoder from the input
     * stream's reported frame rate, and a stream can report its
     * timebase instead of a rate: the phone's own screen recordings
     * report 90000 for a 90 fps picture. The encoder builds its
     * keyframe interval and rate control from that number (its log
     * warns "set gop_size properly (>= fps)" as it defaults the
     * interval), emits one keyframe for the whole file, and the
     * prediction chain under it smears every moving area into
     * blocks while still areas stay sharp. Pinning the real rate
     * and a two-second GOP makes the encoder emit keyframes
     * regularly again, the way healthy files carry them. A rate
     * outside 1 to 240, or none probed, pins nothing and leaves
     * the command exactly as it was.
     */
    private fun mediacodecRateArgs(effectiveFps: Double?): List<String> {
        val fps = effectiveFps ?: return emptyList()
        if (fps < 1.0 || fps > 240.0) return emptyList()
        val gop = (fps * 2).roundToInt().coerceAtLeast(1)
        return listOf("-r", fmtNum(fps), "-g", gop.toString())
    }

    /**
     * True when [encoder] can take [input]'s picture size: the
     * probe records each encoder's maximum width and height, and
     * an input past either one fails inside MediaCodec with a raw
     * configure error, so the size is checked here, before any
     * command is built. An unknown size on either side passes:
     * refusing on a guess would break files that convert fine.
     */
    private fun encoderFits(
        encoder: EncoderCapability,
        input: InputInfo?,
    ): Boolean {
        val width = input?.width
        val height = input?.height
        val maxWidth = encoder.maxWidth
        val maxHeight = encoder.maxHeight
        if (width != null && maxWidth != null && width > maxWidth) {
            return false
        }
        if (height != null && maxHeight != null && height > maxHeight) {
            return false
        }
        return true
    }

    private fun hardwareVideo(
        mimeType: String,
        ffmpegEncoder: String,
        codecLabel: String,
        inputPath: String,
        outputPath: String,
        report: DeviceCodecReport,
        input: InputInfo?,
        softwareDecode: Boolean,
        videoBitrateBps: Long?,
        extraVideoArgs: List<String>,
        audioArgs: List<String> = listOf("-c:a", "aac", "-b:a", "128k"),
        containerArgs: List<String> = listOf("-movflags", "+faststart"),
        noteOverride: String? = null,
    ): PresetCommand {
        val encoder = report.bestHardwareEncoder(mimeType)
            ?: return PresetCommand.Unavailable(
                Strings.get(R.string.refusal_no_hw_encoder, codecLabel),
            )
        if (!encoderFits(encoder, input)) {
            return PresetCommand.Unavailable(
                Strings.get(
                    R.string.refusal_hw_too_big,
                    codecLabel,
                    encoder.maxWidth ?: 0,
                    encoder.maxHeight ?: 0,
                ),
            )
        }
        val decode = decodeChoice(report, input, softwareDecode)
        val bitrate = videoBitrateBps
            ?: hardwareBitrate(mimeType, input, encoder.maxBitrate)
        return PresetCommand.Ready(
            command = listOf("-y") + decode.args + listOf(
                "-i", inputPath,
                "-threads", "0",
                "-c:v", ffmpegEncoder,
                // Pin the exact component the probe found, never let the
                // platform silently pick a software encoder instead.
                "-codec_name", encoder.componentName,
                "-b:v", bitrate.toString(),
                "-pix_fmt", "yuv420p",
            ) + mediacodecRateArgs(input?.frameRate) +
                extraVideoArgs + audioArgs + listOf("-sn") +
                containerArgs + listOf(outputPath),
            engine = EngineKind.HARDWARE,
            note = noteOverride ?: Strings.get(
                R.string.note_hw_encode,
                codecLabel,
                encoder.componentName,
                "%.1f".format(bitrate / 1e6),
                decode.label,
            ),
            usedHardwareDecode = decode.hardware,
        )
    }

    /** The longest input Reverse accepts. Its segment graph grows
     *  with the runtime, and so does the conversion time. */
    private const val REVERSE_MAX_DURATION_MS = 600_000L

    /**
     * The encode half shared by the two edit presets (Speed and
     * Reverse): the caller's filter arguments go in, and the best
     * encoder on the device does the encode: HEVC hardware, else
     * H.264 hardware, else libx265 on the CPU. The job's note
     * always says which one ran, so the CPU path is a stated
     * outcome, never a silent fallback: these presets promise an
     * operation, not an engine (the GIF preset works the same way).
     */
    private fun editVideo(
        inputPath: String,
        outputPath: String,
        report: DeviceCodecReport,
        input: InputInfo?,
        softwareDecode: Boolean,
        softwareEncode: Boolean = false,
        filterArgs: List<String>,
    ): PresetCommand {
        if (!softwareEncode &&
            report.bestHardwareEncoder(DeviceCodecReport.MIME_HEVC)
                ?.let { encoderFits(it, input) } == true
        ) {
            return hardwareVideo(
                mimeType = DeviceCodecReport.MIME_HEVC,
                ffmpegEncoder = "hevc_mediacodec",
                codecLabel = "HEVC",
                inputPath = inputPath,
                outputPath = outputPath,
                report = report,
                input = input,
                softwareDecode = softwareDecode,
                videoBitrateBps = null,
                extraVideoArgs = filterArgs + listOf("-tag:v", "hvc1"),
            )
        }
        if (!softwareEncode &&
            report.bestHardwareEncoder(DeviceCodecReport.MIME_AVC)
                ?.let { encoderFits(it, input) } == true
        ) {
            return hardwareVideo(
                mimeType = DeviceCodecReport.MIME_AVC,
                ffmpegEncoder = "h264_mediacodec",
                codecLabel = "H.264",
                inputPath = inputPath,
                outputPath = outputPath,
                report = report,
                input = input,
                softwareDecode = softwareDecode,
                videoBitrateBps = null,
                extraVideoArgs = filterArgs,
            )
        }
        val decode = decodeChoice(report, input, softwareDecode)
        return PresetCommand.Ready(
            command = listOf("-y") + decode.args + listOf(
                "-i", inputPath,
                "-threads", "0",
            ) + filterArgs + listOf(
                "-c:v", "libx265", "-preset", "medium", "-crf", "22",
                "-pix_fmt", "yuv420p", "-tag:v", "hvc1",
                "-c:a", "aac", "-b:a", "128k",
                "-sn",
                "-movflags", "+faststart",
                outputPath,
            ),
            engine = EngineKind.SOFTWARE,
            note = Strings.get(R.string.note_sw_x265, decode.label),
            usedHardwareDecode = decode.hardware,
        )
    }

    /** A speed factor as ffmpeg filter text: plain, no exponent. */
    private fun factorText(factor: Double): String =
        if (factor == factor.toLong().toDouble()) {
            factor.toLong().toString()
        } else {
            factor.toString()
        }

    /**
     * The audio half of a speed change: atempo keeps the pitch.
     * One atempo spans 0.5 to 100, so only the slowest factor the
     * panel offers (0.25) needs two in a chain.
     */
    private fun atempoChain(factor: Double): String =
        if (factor < 0.5) {
            "atempo=0.5,atempo=${factorText(factor / 0.5)}"
        } else {
            "atempo=${factorText(factor)}"
        }

    /**
     * The filter arguments that reverse a video (and its sound).
     *
     * The plain reverse filter holds every frame in memory until
     * the stream ends, which a phone cannot do for more than a
     * few seconds. So an input of known length beyond one segment
     * is reversed in segments inside a single filter graph:
     * split, reverse each segment on its own (a few seconds of
     * frames at a time, shorter segments at higher resolutions),
     * then join the segments in reverse order. Short inputs, and
     * inputs the probe could not describe, take the plain filters.
     */
    private fun reverseFilterArgs(input: InputInfo?): List<String> {
        val durationMs = input?.durationMs
        if (input == null || durationMs == null) {
            return listOf("-vf", "reverse", "-af", "areverse")
        }
        val segmentSec = when {
            (input.height ?: 0L) >= 2160L -> 2
            (input.height ?: 0L) >= 1080L -> 4
            else -> 8
        }
        val durationSec = durationMs / 1000.0
        if (durationSec <= segmentSec) {
            return listOf("-vf", "reverse", "-af", "areverse")
        }
        val segments = ceil(durationSec / segmentSec).toInt()
        val graph = StringBuilder()
        graph.append(
            "[0:v]split=$segments" +
                (0 until segments).joinToString("") { "[v$it]" } + ";",
        )
        for (i in 0 until segments) {
            graph.append("[v$i]trim=start=${i * segmentSec}")
            if (i < segments - 1) {
                graph.append(":end=${(i + 1) * segmentSec}")
            }
            graph.append(",setpts=PTS-STARTPTS,reverse[r$i];")
        }
        graph.append(
            (segments - 1 downTo 0).joinToString("") { "[r$it]" },
        )
        graph.append("concat=n=$segments:v=1:a=0[vout]")
        val hasAudio = input.audioCodec != null
        if (hasAudio) {
            graph.append(
                ";[0:a]asplit=$segments" +
                    (0 until segments).joinToString("") { "[a$it]" } + ";",
            )
            for (i in 0 until segments) {
                graph.append("[a$i]atrim=start=${i * segmentSec}")
                if (i < segments - 1) {
                    graph.append(":end=${(i + 1) * segmentSec}")
                }
                graph.append(",asetpts=PTS-STARTPTS,areverse[s$i];")
            }
            graph.append(
                (segments - 1 downTo 0).joinToString("") { "[s$it]" },
            )
            graph.append("concat=n=$segments:v=0:a=1[aout]")
        }
        return if (hasAudio) {
            listOf(
                "-filter_complex", graph.toString(),
                "-map", "[vout]", "-map", "[aout]",
            )
        } else {
            listOf("-filter_complex", graph.toString(), "-map", "[vout]")
        }
    }

    /** A chosen input decoder: ffmpeg input args plus how to describe it. */
    private data class DecodeChoice(
        /** Input-side args placed before `-i`; empty for software decode. */
        val args: List<String>,
        val hardware: Boolean,
        /** Short label for the job note, e.g. "hardware (av1_mediacodec)". */
        val label: String,
    )

    /**
     * Pick the decoder for the input's video codec. Hardware when the
     * probe found a hardware decoder for it, decode output is
     * bit-identical either way, so this costs no quality. Falls back to
     * CPU decode, and says so, when there is no hardware decoder, the
     * codec has no MediaCodec wrapper, the input is unknown, or the
     * caller forced software (the retry ladder).
     */
    private fun decodeChoice(
        report: DeviceCodecReport,
        input: InputInfo?,
        softwareDecode: Boolean,
        softwareLabel: String? = null,
    ): DecodeChoice {
        val codec = input?.videoCodec?.lowercase()
        val (wrapper, mime) = when (codec) {
            "av1" -> "av1_mediacodec" to DeviceCodecReport.MIME_AV1
            "vp9" -> "vp9_mediacodec" to DeviceCodecReport.MIME_VP9
            "h264", "avc" -> "h264_mediacodec" to DeviceCodecReport.MIME_AVC
            "hevc", "h265" -> "hevc_mediacodec" to DeviceCodecReport.MIME_HEVC
            else -> null to null
        }
        if (softwareDecode) {
            return DecodeChoice(
                args = emptyList(),
                hardware = false,
                label = softwareLabel
                    ?: Strings.get(R.string.decode_cpu_retry),
            )
        }
        if (wrapper == null || mime == null) {
            return DecodeChoice(
                args = emptyList(),
                hardware = false,
                label = Strings.get(
                    R.string.decode_cpu_no_path,
                    codec ?: Strings.get(R.string.decode_this_input),
                ),
            )
        }
        val decoder = report.bestHardwareDecoder(mime)
            ?: return DecodeChoice(
                args = emptyList(),
                hardware = false,
                label = Strings.get(
                    R.string.decode_cpu_no_decoder,
                    codec?.uppercase() ?: "",
                ),
            )
        return DecodeChoice(
            args = listOf("-c:v", wrapper),
            hardware = true,
            label = Strings.get(R.string.decode_hw, wrapper, decoder.componentName),
        )
    }

    /**
     * The bitrate for a hardware encode: a per-resolution table value,
     * then capped against the source. Hardware encoders have no CRF, so
     * the table is the quality knob, but a flat table value against an
     * ultra-low-bitrate source (a 0.25 Mbps AV1 WebM) inflates the
     * output several-fold for nothing. The cap is 2x the source video
     * bitrate: a newer source codec (AV1) needs roughly 1.3–1.5x its
     * bitrate re-encoded as HEVC/H.264 at equal quality, plus headroom
     * for the hardware encoder being less efficient than a software one.
     * When the video stream doesn't report its own bitrate (WebM often
     * doesn't), the file's overall bitrate stands in, it slightly
     * overstates the video share, which only loosens the cap a little.
     * The result is also clamped to what the encoder component accepts.
     */
    private fun hardwareBitrate(
        mimeType: String,
        input: InputInfo?,
        encoderMaxBitrate: Int?,
    ): Long {
        val height = input?.height?.toInt() ?: 1080
        val hevc = mimeType == DeviceCodecReport.MIME_HEVC ||
            mimeType == DeviceCodecReport.MIME_VP9 ||
            mimeType == DeviceCodecReport.MIME_AV1
        // The tier reads the pixel count when both dimensions are
        // known: a 720x1280 portrait clip carries the same pixels
        // as its 1280x720 landscape twin, and a height-only ladder
        // put it a full tier higher for no reason. Height decides
        // alone only when the width is unknown.
        val area = if (input?.width != null && input.height != null) {
            input.width * input.height
        } else {
            null
        }
        var target = if (area != null) {
            when {
                area >= 3840L * 2160L ->
                    if (hevc) 16_000_000L else 20_000_000L
                area >= 1920L * 1080L ->
                    if (hevc) 4_500_000L else 8_000_000L
                area >= 1280L * 720L ->
                    if (hevc) 2_500_000L else 4_000_000L
                area >= 854L * 480L ->
                    if (hevc) 1_200_000L else 2_000_000L
                else -> if (hevc) 800_000L else 1_200_000L
            }
        } else {
            when {
                height >= 2160 -> if (hevc) 16_000_000L else 20_000_000L
                height >= 1080 -> if (hevc) 4_500_000L else 8_000_000L
                height >= 720 -> if (hevc) 2_500_000L else 4_000_000L
                height >= 480 -> if (hevc) 1_200_000L else 2_000_000L
                else -> if (hevc) 800_000L else 1_200_000L
            }
        }
        val source = input?.videoBitrateBps ?: input?.overallBitrateBps
        if (source != null && source > 0) {
            val cap = maxOf(source * 2, 400_000L)
            if (cap < target) target = cap
        }
        if (encoderMaxBitrate != null && encoderMaxBitrate > 0 &&
            target > encoderMaxBitrate
        ) {
            target = encoderMaxBitrate.toLong()
        }
        return target
    }

    // ------------------------------------------------------------------
    // Manual mode: the user picks container, codecs, quality and size.
    // Same honesty rules as the presets, hardware choices are checked
    // against the probe, impossible combinations are refused in words.
    // ------------------------------------------------------------------

    /** Containers a manual conversion can target. */
    enum class ManualContainer(val label: String, val extension: String, val mimeType: String) {
        MP4("MP4", "mp4", "video/mp4"),
        MKV("MKV", "mkv", "video/x-matroska"),
        WEBM("WebM", "webm", "video/webm"),
    }

    enum class ManualVideoCodec(@StringRes val labelRes: Int) {
        COPY(R.string.mc_copy),
        H264_HW(R.string.mc_h264_hw),
        HEVC_HW(R.string.mc_hevc_hw),
        VP9_HW(R.string.mc_vp9_hw),
        AV1_HW(R.string.mc_av1_hw),
        H264_SW(R.string.mc_h264_sw),
        HEVC_SW(R.string.mc_hevc_sw),
        VP9_SW(R.string.mc_vp9_sw),
        AV1_SW(R.string.mc_av1_sw),
        NONE(R.string.mc_none),
    }

    enum class ManualAudioCodec(
        @StringRes val labelRes: Int,
        /** Output file shape when the job is audio-only. */
        val extension: String,
        val mimeType: String,
    ) {
        COPY(R.string.ma_copy, "", ""),
        AAC(R.string.ma_aac, "m4a", "audio/mp4"),
        MP3(R.string.ma_mp3, "mp3", "audio/mpeg"),
        OPUS(R.string.ma_opus, "opus", "audio/opus"),
        NONE(R.string.ma_none, "", ""),
    }

    /** Software encoder speed. Each codec maps it onto its own
     *  knob; BALANCED is the value the manual path always used,
     *  so an untouched panel builds the same command as before. */
    enum class SwPreset { FAST, BALANCED, SLOW }

    /** A quarter turn of the picture, clockwise. */
    enum class Rotate { NONE, R90, R180, R270 }

    /** Flip the picture over one axis. */
    enum class Mirror { OFF, HORIZONTAL, VERTICAL }

    /** Pad the picture out to a frame shape with black bars. */
    enum class FramePad { KEEP, RATIO_16_9, RATIO_9_16, RATIO_1_1, RATIO_4_3 }

    /** A three step strength, shared by the effects that have one. */
    enum class Level { OFF, LIGHT, STRONG }

    /** Everything the manual panel lets the user choose. */
    data class ManualOptions(
        val container: ManualContainer = ManualContainer.MP4,
        val video: ManualVideoCodec = ManualVideoCodec.HEVC_HW,
        val audio: ManualAudioCodec = ManualAudioCodec.AAC,
        /** Hardware video bitrate; null = the table value for this input. */
        val videoBitrateKbps: Int? = null,
        /** Software quality (CRF); null = the codec's preset default. */
        val crf: Int? = null,
        /** Audio bitrate; null = the encoder's own default. */
        val audioBitrateKbps: Int? = 128,
        /** Cap the output height (downscale only); null = original size. */
        val maxHeight: Int? = null,
        /** True = decode on the media engine when a decoder exists. */
        val hardwareDecode: Boolean = true,
        /** Cap the frame rate; never raises it above the source's. */
        val frameRate: Int? = null,
        val swPreset: SwPreset = SwPreset.BALANCED,
        val rotate: Rotate = Rotate.NONE,
        val mirror: Mirror = Mirror.OFF,
        val framePad: FramePad = FramePad.KEEP,
        val motionBlur: Level = Level.OFF,
        /** Seconds of fade at the picture's start and end; 0 = none. */
        val videoFadeInSec: Double = 0.0,
        val videoFadeOutSec: Double = 0.0,
        /** Output sample rate in Hz; null = the source's own. */
        val sampleRate: Int? = null,
        /** Output channel count (1 or 2); null = the source's own. */
        val channels: Int? = null,
        /** Sound level in percent; 100 = untouched. */
        val volumePercent: Int = 100,
        val echo: Level = Level.OFF,
        val denoise: Level = Level.OFF,
        /** Seconds of fade at the sound's start and end; 0 = none. */
        val audioFadeInSec: Double = 0.0,
        val audioFadeOutSec: Double = 0.0,
        /** Play the sound backwards. */
        val reverseAudio: Boolean = false,
    )

    /** Any picture change that needs the stream re-encoded. */
    private fun ManualOptions.hasVideoEffects(): Boolean =
        rotate != Rotate.NONE || mirror != Mirror.OFF ||
            framePad != FramePad.KEEP || motionBlur != Level.OFF ||
            videoFadeInSec > 0.0 || videoFadeOutSec > 0.0 ||
            frameRate != null

    /** Any sound change that needs the stream re-encoded. */
    private fun ManualOptions.hasAudioChanges(): Boolean =
        sampleRate != null || channels != null ||
            volumePercent != 100 || echo != Level.OFF ||
            denoise != Level.OFF || audioFadeInSec > 0.0 ||
            audioFadeOutSec > 0.0 || reverseAudio

    /** A filter number the way ffmpeg wants it: no trailing zeros. */
    private fun fmtNum(value: Double): String =
        if (value == value.toLong().toDouble()) {
            value.toLong().toString()
        } else {
            "%.3f".format(Locale.US, value).trimEnd('0').trimEnd('.')
        }

    /**
     * A fade out filter ([name] is fade or afade), its start placed
     * [seconds] before the end of the probed duration. Without a
     * duration the fade out cannot be placed, and there is none.
     */
    private fun fadeOutFilter(
        name: String,
        seconds: Double,
        durationSec: Double?,
    ): String? {
        if (seconds <= 0.0 || durationSec == null) return null
        val start = maxOf(0.0, durationSec - seconds)
        return "$name=t=out:st=${fmtNum(start)}:d=${fmtNum(seconds)}"
    }

    /**
     * The sound filter chain for a manual job, in its one fixed
     * order: reverse, denoise, echo, volume, then the fades, the
     * fade out placed from the probed duration (without one it
     * cannot be placed, and is left off). Empty when the sound
     * is untouched.
     */
    private fun audioFilterChain(
        options: ManualOptions,
        input: InputInfo?,
    ): List<String> {
        val chain = mutableListOf<String>()
        if (options.reverseAudio) chain += "areverse"
        when (options.denoise) {
            Level.LIGHT -> chain += "afftdn=nr=8"
            Level.STRONG -> chain += "afftdn=nr=24"
            Level.OFF -> Unit
        }
        when (options.echo) {
            Level.LIGHT -> chain += "aecho=0.8:0.7:50:0.25"
            Level.STRONG -> chain += "aecho=0.8:0.7:120:0.4"
            Level.OFF -> Unit
        }
        if (options.volumePercent != 100) {
            chain += "volume=${fmtNum(options.volumePercent / 100.0)}"
        }
        if (options.audioFadeInSec > 0.0) {
            chain += "afade=t=in:st=0:d=${fmtNum(options.audioFadeInSec)}"
        }
        fadeOutFilter(
            "afade", options.audioFadeOutSec,
            input?.durationMs?.let { it / 1000.0 },
        )?.let { chain += it }
        return chain
    }

    /**
     * The picture filter chain for a manual job, in its one fixed
     * order: turn and flip, pad to the frame shape, motion blur,
     * frame rate, the height cap, then the fades. One chain, so
     * combinations always mean the same thing.
     */
    private fun videoFilterChain(
        options: ManualOptions,
        input: InputInfo?,
    ): List<String> {
        val chain = mutableListOf<String>()
        when (options.rotate) {
            Rotate.R90 -> chain += "transpose=1"
            Rotate.R180 -> {
                chain += "hflip"
                chain += "vflip"
            }
            Rotate.R270 -> chain += "transpose=2"
            Rotate.NONE -> Unit
        }
        when (options.mirror) {
            Mirror.HORIZONTAL -> chain += "hflip"
            Mirror.VERTICAL -> chain += "vflip"
            Mirror.OFF -> Unit
        }
        when (options.framePad) {
            FramePad.RATIO_16_9 -> chain +=
                "pad=w=max(iw\\,ih*16/9):h=max(ih\\,iw*9/16)" +
                    ":x=(ow-iw)/2:y=(oh-ih)/2:color=black"
            FramePad.RATIO_9_16 -> chain +=
                "pad=w=max(iw\\,ih*9/16):h=max(ih\\,iw*16/9)" +
                    ":x=(ow-iw)/2:y=(oh-ih)/2:color=black"
            FramePad.RATIO_1_1 -> chain +=
                "pad=w=max(iw\\,ih):h=max(iw\\,ih)" +
                    ":x=(ow-iw)/2:y=(oh-ih)/2:color=black"
            FramePad.RATIO_4_3 -> chain +=
                "pad=w=max(iw\\,ih*4/3):h=max(ih\\,iw*3/4)" +
                    ":x=(ow-iw)/2:y=(oh-ih)/2:color=black"
            FramePad.KEEP -> Unit
        }
        if (options.framePad != FramePad.KEEP) {
            // Encoders want even sides; a pad can land on an odd one.
            chain += "scale=trunc(iw/2)*2:trunc(ih/2)*2"
        }
        when (options.motionBlur) {
            Level.LIGHT -> chain += "tmix=frames=3"
            Level.STRONG -> chain += "tmix=frames=5"
            Level.OFF -> Unit
        }
        val fps = options.frameRate
        if (fps != null) {
            val source = input?.frameRate
            val effective = if (source != null && source > 0) {
                minOf(fps.toDouble(), source)
            } else {
                fps.toDouble()
            }
            // A cap at or above the source's own rate changes
            // nothing; leave the stream's timing alone then.
            if (source == null || effective < source) {
                chain += "fps=${fmtNum(effective)}"
            }
        }
        if (options.maxHeight != null) {
            chain += "scale=-2:min(ih\\,${options.maxHeight})"
        }
        if (options.videoFadeInSec > 0.0) {
            chain += "fade=t=in:st=0:d=${fmtNum(options.videoFadeInSec)}"
        }
        fadeOutFilter(
            "fade", options.videoFadeOutSec,
            input?.durationMs?.let { it / 1000.0 },
        )?.let { chain += it }
        return chain
    }

    /** The output file a manual job produces: extension, MIME, collection. */
    fun manualOutputSpec(options: ManualOptions): Triple<String, String, MediaKind> =
        if (options.video == ManualVideoCodec.NONE) {
            Triple(options.audio.extension, options.audio.mimeType, MediaKind.AUDIO)
        } else {
            Triple(options.container.extension, options.container.mimeType, MediaKind.VIDEO)
        }

    /** The formats an image job can write. ORIGINAL keeps the
     *  input's own format, the Easy Mode shrink's whole point.
     *  Most are written by the vendored FFmpeg engine itself.
     *  Two take other roads: WebP comes from the platform's own
     *  encoder (the engine's build carries no libwebp, checked
     *  in the shipped library), staged through a PNG the queue
     *  re-encodes as it copies the picture out; and AVIF rides
     *  the libaom encoder inside the modern engine, which the
     *  legacy engine's build does not carry, so the legacy
     *  edition never offers it. */
    enum class ImageFormat {
        ORIGINAL, JPEG, PNG, GIF, AVIF, WEBP, BMP, TIFF, QOI,
    }

    /** The quality steps the image panel offers for the lossy
     *  formats. PNG ignores them: it is lossless at every step. */
    enum class ImageQuality { HIGH, GOOD, SMALL }

    /** The image panel's choices for one batch, stored on the job
     *  the way the manual options and the speed factor are. */
    data class ImageOptions(
        val format: ImageFormat = ImageFormat.ORIGINAL,
        /** Cap the longest side in pixels; null = original size. */
        val maxSide: Int? = null,
        val quality: ImageQuality = ImageQuality.GOOD,
        /** True = copy the photo's EXIF details onto the output
         *  after the encode; false = the output carries none. */
        val keepExif: Boolean = false,
    )

    /** The resolved shape of one image output: file extension,
     *  MIME type, and the encoder arguments that produce it. */
    private data class ImageSpec(
        val extension: String,
        val mimeType: String,
        val encoderArgs: List<String>,
        val formatLabel: String,
    )

    /**
     * Resolve the output format of an image job. ORIGINAL (and a
     * shrink, which passes no options) keeps the input's format
     * where the app can write it back; a format it cannot write
     * (HEIC above all) lands on JPEG, or PNG when the picture has
     * transparency to lose. A shrink keeps only the formats that
     * end smaller: AVIF encoding is slow, and BMP, TIFF and QOI
     * are lossless formats that can outweigh the photo they came
     * from, so those inputs take the fallback in a shrink and
     * keep their format only in a conversion the user asked for.
     */
    private fun imageSpecFor(
        options: ImageOptions?,
        input: InputInfo?,
    ): ImageSpec {
        val quality = options?.quality ?: ImageQuality.HIGH
        val format = when (options?.format ?: ImageFormat.ORIGINAL) {
            ImageFormat.ORIGINAL -> {
                val codec = input?.videoCodec?.lowercase()
                val kept = when (codec) {
                    "mjpeg" -> ImageFormat.JPEG
                    "png" -> ImageFormat.PNG
                    "gif" -> ImageFormat.GIF
                    "webp" -> ImageFormat.WEBP
                    else -> null
                }
                val converted = if (options != null) {
                    when (codec) {
                        "av1" -> if (BuildConfig.LEGACY_ENGINE) {
                            null
                        } else {
                            ImageFormat.AVIF
                        }
                        "bmp" -> ImageFormat.BMP
                        "tiff" -> ImageFormat.TIFF
                        "qoi" -> ImageFormat.QOI
                        else -> null
                    }
                } else {
                    null
                }
                kept ?: converted ?: if (input?.hasAlpha == true) {
                    ImageFormat.PNG
                } else {
                    ImageFormat.JPEG
                }
            }
            else -> options?.format ?: ImageFormat.JPEG
        }
        return when (format) {
            ImageFormat.JPEG -> ImageSpec(
                extension = "jpg",
                mimeType = "image/jpeg",
                encoderArgs = listOf(
                    "-c:v", "mjpeg", "-q:v", when (quality) {
                        ImageQuality.HIGH -> "3"
                        ImageQuality.GOOD -> "5"
                        ImageQuality.SMALL -> "8"
                    },
                    // One still picture, even from an animated
                    // source: the first frame, not a sequence.
                    "-frames:v", "1",
                ),
                formatLabel = "JPEG",
            )
            ImageFormat.PNG -> ImageSpec(
                extension = "png",
                mimeType = "image/png",
                encoderArgs = listOf(
                    "-c:v", "png", "-compression_level", "9",
                    "-frames:v", "1",
                ),
                formatLabel = "PNG",
            )
            ImageFormat.GIF -> ImageSpec(
                extension = "gif",
                mimeType = "image/gif",
                encoderArgs = listOf("-c:v", "gif"),
                formatLabel = "GIF",
            )
            ImageFormat.AVIF -> ImageSpec(
                extension = "avif",
                mimeType = "image/avif",
                encoderArgs = listOf(
                    "-c:v", "libaom-av1",
                    // One still picture at the quality steps the
                    // panel offers, with the encoder's speed
                    // setting raised so a large photo does not
                    // take minutes. Transparency is not carried:
                    // the same trade the JPEG encoder makes.
                    "-crf", when (quality) {
                        ImageQuality.HIGH -> "24"
                        ImageQuality.GOOD -> "32"
                        ImageQuality.SMALL -> "42"
                    },
                    "-cpu-used", "4",
                    "-still-picture", "1",
                    "-frames:v", "1",
                ),
                formatLabel = "AVIF",
            )
            ImageFormat.WEBP -> ImageSpec(
                extension = "webp",
                mimeType = "image/webp",
                // Not the finished file's encoder: the engine
                // writes a PNG into the job's cache file, and the
                // queue re-encodes it with the platform's WebP
                // encoder while copying the picture out. The
                // extension above is the finished file's.
                encoderArgs = listOf(
                    "-c:v", "png", "-compression_level", "9",
                    "-frames:v", "1",
                ),
                formatLabel = "WebP",
            )
            ImageFormat.BMP -> ImageSpec(
                extension = "bmp",
                mimeType = "image/bmp",
                encoderArgs = listOf(
                    "-c:v", "bmp",
                    "-frames:v", "1",
                ),
                formatLabel = "BMP",
            )
            ImageFormat.TIFF -> ImageSpec(
                extension = "tiff",
                mimeType = "image/tiff",
                encoderArgs = listOf(
                    "-c:v", "tiff", "-compression_algo", "lzw",
                    "-frames:v", "1",
                ),
                formatLabel = "TIFF",
            )
            ImageFormat.QOI -> ImageSpec(
                extension = "qoi",
                mimeType = "image/qoi",
                encoderArgs = listOf(
                    "-c:v", "qoi",
                    "-frames:v", "1",
                ),
                formatLabel = "QOI",
            )
            ImageFormat.ORIGINAL -> error("resolved above")
        }
    }

    /** The output file an image job produces: extension, MIME,
     *  collection. The queue asks before it creates the output,
     *  the way it asks for a custom job's shape. */
    fun imageOutputSpec(
        options: ImageOptions?,
        input: InputInfo?,
    ): Triple<String, String, MediaKind> {
        val spec = imageSpecFor(options, input)
        return Triple(spec.extension, spec.mimeType, MediaKind.IMAGE)
    }

    /**
     * The image command, shared by the Easy shrink (no options:
     * same format out as in, longest side capped at 2048,
     * metadata stripped) and the Expert conversion (the panel's
     * options). Metadata is stripped at the encoder unless the
     * panel says keep it; keeping is completed after the run by
     * the queue, which copies the EXIF tags FFmpeg cannot carry.
     */
    private fun imageCommand(
        inputPath: String,
        outputPath: String,
        input: InputInfo?,
        options: ImageOptions?,
    ): PresetCommand {
        val spec = imageSpecFor(options, input)
        // The size cap: a shrink always caps, at SHRINK_MAX_SIDE.
        // A conversion caps only where the panel set a cap; its
        // Original choice is a null cap and means no scaling at
        // all. (The shrink's fallback used to leak into
        // conversions, so an Original conversion of a large photo
        // silently came out at 2048 px.)
        val cap: Int? = if (options == null) {
            SHRINK_MAX_SIDE
        } else {
            options.maxSide
        }
        val width = input?.width ?: 0
        val height = input?.height ?: 0
        // The cap is applied inside ffmpeg, against the frame it
        // actually decodes: when a still's size is known only
        // through its tiles, the probed size cannot be trusted to
        // decide whether scaling is needed. min() against the real
        // frame size caps an oversized picture and leaves a
        // smaller one untouched, and never upscales. An animated
        // GIF is the exception: its probed size is its real size,
        // and its frames keep the plain conditional scale.
        val scaleFilter = if (spec.extension == "gif") {
            if (cap != null && maxOf(width, height) > cap) {
                "scale=$cap:$cap:force_original_aspect_ratio=decrease" +
                    ":flags=lanczos"
            } else {
                null
            }
        } else if (cap == null) {
            null
        } else {
            "scale=min($cap\\,iw):min($cap\\,ih)" +
                ":force_original_aspect_ratio=decrease:flags=lanczos"
        }
        // A tiled still has to be stitched back into its picture
        // before anything else touches it: left alone, the decode
        // hands over one tile and the conversion faithfully
        // converts that tile. The stitch lays the tiles out on
        // their grid and crops the padding off the canvas, then
        // the usual scale runs on the whole picture. One stream
        // carrying the tiles as frames goes through the tile
        // filter; one stream per tile goes through xstack, fed
        // with every tile stream in raster order.
        val grid = input?.tileGrid
        val videoArgs = when {
            grid == null -> if (scaleFilter != null) {
                listOf("-vf", scaleFilter)
            } else {
                emptyList()
            }
            grid.tilesAsFrames -> listOf(
                // The tiles must reach the tile filter exactly
                // once each: the default frame sync would pad the
                // stream out with duplicates before the grid is
                // complete, so frames pass through untouched.
                "-fps_mode", "passthrough",
                "-vf",
                "tile=${grid.columns}x${grid.rows}" +
                    ":padding=0:margin=0," +
                    "crop=${grid.canvasWidth}:${grid.canvasHeight}:0:0" +
                    (scaleFilter?.let { ",$it" } ?: ""),
            )
            else -> listOf(
                "-filter_complex",
                grid.streamIndices.joinToString("") { "[0:$it]" } +
                    "xstack=inputs=${grid.streamIndices.size}" +
                    ":grid=${grid.columns}x${grid.rows}," +
                    "crop=${grid.canvasWidth}:${grid.canvasHeight}:0:0" +
                    (scaleFilter?.let { ",$it" } ?: "") +
                    "[v]",
                "-map", "[v]",
            )
        }
        val metadataArgs = if (options?.keepExif == true) {
            emptyList()
        } else {
            listOf("-map_metadata", "-1")
        }
        return PresetCommand.Ready(
            command = listOf("-y", "-i", inputPath) + metadataArgs +
                videoArgs + spec.encoderArgs + listOf(outputPath),
            engine = EngineKind.SOFTWARE,
            note = Strings.get(
                if (options == null) {
                    R.string.note_image_shrink
                } else {
                    R.string.note_image_convert
                },
                spec.formatLabel,
            ),
        )
    }

    /** The longest side an Easy Mode photo shrink allows. Beyond
     *  any screen the photo will be viewed on, so the cap costs
     *  nothing visible and takes the waste out of the file. */
    private const val SHRINK_MAX_SIDE = 2048

    /**
     * Fit a video under a target file size. The budget is the
     * target minus a safety margin, split between sound and
     * picture by duration; the picture also never gets a higher
     * bitrate than the source carries, and its resolution steps
     * down when the budget is too small to hold it honestly. A
     * file that already fits is copied, never re-encoded. The
     * encode itself takes the app's usual ladder: best hardware
     * encoder first, x265 on the CPU after that.
     */
    private fun fitSize(
        inputPath: String,
        outputPath: String,
        report: DeviceCodecReport,
        input: InputInfo?,
        softwareDecode: Boolean,
        softwareEncode: Boolean = false,
        targetSizeMb: Int?,
    ): PresetCommand {
        val targetMb = targetSizeMb ?: return PresetCommand.Unavailable(
            Strings.get(R.string.refusal_fit_missing),
        )
        if (input != null && input.videoCodec == null &&
            input.audioCodec != null
        ) {
            return PresetCommand.Unavailable(
                Strings.get(R.string.refusal_no_video),
            )
        }
        val info = input ?: return PresetCommand.Unavailable(
            Strings.get(R.string.refusal_fit_unknown),
        )
        val durationMs = info.durationMs
            ?: return PresetCommand.Unavailable(
                Strings.get(R.string.refusal_fit_unknown),
            )
        val targetBytes = targetMb * 1_000_000L
        val sizeBytes = info.sizeBytes
        if (sizeBytes != null && sizeBytes <= targetBytes) {
            return PresetCommand.Ready(
                command = listOf(
                    "-y", "-i", inputPath,
                    "-map", "0:v?", "-map", "0:a?",
                    "-c", "copy", "-movflags", "+faststart",
                    outputPath,
                ),
                engine = EngineKind.COPY,
                note = Strings.get(R.string.note_fit_already, targetMb),
            )
        }
        val durationSec = durationMs / 1000.0
        val totalKbps = targetBytes * 8.0 * 0.95 / durationSec / 1000.0
        val hasAudio = info.audioCodec != null
        val audioKbps = if (!hasAudio) {
            0
        } else if (totalKbps >= 900) {
            128
        } else if (totalKbps >= 450) {
            96
        } else if (totalKbps >= 250) {
            64
        } else {
            32
        }
        var videoKbps = totalKbps - audioKbps - 16
        info.videoBitrateBps?.let { source ->
            videoKbps = minOf(videoKbps, source / 1000.0 + 32)
        }
        if (videoKbps < 60) {
            return PresetCommand.Unavailable(
                Strings.get(R.string.refusal_fit_unreachable),
            )
        }
        // The tallest picture this budget can hold without
        // smearing: the ladder steps down from the source height,
        // never up.
        val inHeight = info.height?.toInt() ?: 0
        val fitHeight = when {
            inHeight <= 0 -> 0
            inHeight <= 360 -> inHeight
            else -> listOf(2160, 1440, 1080, 720, 480, 360)
                .firstOrNull { h ->
                    h <= inHeight && videoKbps >= when (h) {
                        2160 -> 4200
                        1440 -> 2500
                        1080 -> 1250
                        720 -> 680
                        480 -> 340
                        else -> 180
                    }
                } ?: 360
        }
        val scaleArgs = if (fitHeight in 1 until inHeight) {
            listOf("-vf", "scale=-2:$fitHeight")
        } else {
            emptyList()
        }
        val audioArgs = if (hasAudio) {
            listOf("-c:a", "aac", "-b:a", "${audioKbps}k")
        } else {
            listOf("-an")
        }
        if (!softwareEncode &&
            report.bestHardwareEncoder(DeviceCodecReport.MIME_HEVC)
                ?.let { encoderFits(it, input) } == true
        ) {
            return hardwareVideo(
                mimeType = DeviceCodecReport.MIME_HEVC,
                ffmpegEncoder = "hevc_mediacodec",
                codecLabel = "HEVC",
                inputPath = inputPath,
                outputPath = outputPath,
                report = report,
                input = input,
                softwareDecode = softwareDecode,
                videoBitrateBps = (videoKbps * 1000).toLong(),
                extraVideoArgs = scaleArgs + listOf("-tag:v", "hvc1"),
                audioArgs = audioArgs,
                noteOverride = Strings.get(
                    R.string.note_fit_size, targetMb, "HEVC",
                ),
            )
        }
        if (!softwareEncode &&
            report.bestHardwareEncoder(DeviceCodecReport.MIME_AVC)
                ?.let { encoderFits(it, input) } == true
        ) {
            return hardwareVideo(
                mimeType = DeviceCodecReport.MIME_AVC,
                ffmpegEncoder = "h264_mediacodec",
                codecLabel = "H.264",
                inputPath = inputPath,
                outputPath = outputPath,
                report = report,
                input = input,
                softwareDecode = softwareDecode,
                videoBitrateBps = (videoKbps * 1000).toLong(),
                extraVideoArgs = scaleArgs,
                audioArgs = audioArgs,
                noteOverride = Strings.get(
                    R.string.note_fit_size, targetMb, "H.264",
                ),
            )
        }
        val decode = decodeChoice(report, input, softwareDecode)
        val videoKbpsInt = videoKbps.toInt()
        return PresetCommand.Ready(
            command = listOf("-y") + decode.args + listOf(
                "-i", inputPath,
                "-threads", "0",
            ) + scaleArgs + listOf(
                "-c:v", "libx265", "-preset", "medium",
                "-b:v", "${videoKbpsInt}k",
                "-maxrate", "${videoKbpsInt}k",
                "-bufsize", "${videoKbpsInt * 2}k",
                "-pix_fmt", "yuv420p", "-tag:v", "hvc1",
            ) + audioArgs + listOf(
                "-sn",
                "-movflags", "+faststart",
                outputPath,
            ),
            engine = EngineKind.SOFTWARE,
            note = Strings.get(
                R.string.note_fit_size, targetMb, "x265",
            ),
            usedHardwareDecode = decode.hardware,
        )
    }

    /**
     * Build the ffmpeg command for a manual conversion. Refuses, in
     * words, when the combination cannot work: a missing hardware
     * encoder, audio-copy with no video (the output format would be
     * unknowable), or a WebM container with codecs WebM cannot hold.
     */
    fun buildManual(
        options: ManualOptions,
        inputPath: String,
        outputPath: String,
        report: DeviceCodecReport,
        input: InputInfo? = null,
    ): PresetCommand {
        if (options.video == ManualVideoCodec.NONE) {
            if (options.audio == ManualAudioCodec.COPY ||
                options.audio == ManualAudioCodec.NONE
            ) {
                return PresetCommand.Unavailable(
                    Strings.get(R.string.refusal_audio_only_codec),
                )
            }
            val bitrateArgs = options.audioBitrateKbps?.let {
                listOf("-b:a", "${it}k")
            } ?: emptyList()
            val encoder = when (options.audio) {
                ManualAudioCodec.AAC -> listOf("-c:a", "aac") + bitrateArgs
                ManualAudioCodec.MP3 -> listOf("-c:a", "libmp3lame") + bitrateArgs
                ManualAudioCodec.OPUS -> listOf("-c:a", "libopus") + bitrateArgs
                else -> return PresetCommand.Unavailable(
                    Strings.get(R.string.refusal_pick_audio),
                )
            }
            val args = mutableListOf("-y", "-i", inputPath, "-vn")
            val chain = audioFilterChain(options, input)
            if (chain.isNotEmpty()) {
                args += listOf("-af", chain.joinToString(","))
            }
            args += encoder
            options.sampleRate?.let { args += listOf("-ar", it.toString()) }
            options.channels?.let { args += listOf("-ac", it.toString()) }
            args += outputPath
            return PresetCommand.Ready(
                command = args,
                engine = EngineKind.SOFTWARE,
                note = if (options.audioBitrateKbps != null) {
                    Strings.get(
                        R.string.note_custom_audio,
                        Strings.get(options.audio.labelRes),
                        options.audioBitrateKbps,
                    )
                } else {
                    Strings.get(
                        R.string.note_custom_audio_auto,
                        Strings.get(options.audio.labelRes),
                    )
                },
            )
        }
        // A copied stream passes through untouched: effects and
        // sound changes cannot be applied to it, and the panel
        // hides them for Copy, so this only fires on a stale or
        // mixed state. Refuse in words rather than silently
        // dropping what the user asked for.
        if (options.video == ManualVideoCodec.COPY &&
            options.hasVideoEffects()
        ) {
            return PresetCommand.Unavailable(
                Strings.get(R.string.refusal_manual_effects_copy),
            )
        }
        if (options.audio == ManualAudioCodec.COPY &&
            options.hasAudioChanges()
        ) {
            return PresetCommand.Unavailable(
                Strings.get(R.string.refusal_manual_effects_copy),
            )
        }
        if (options.container == ManualContainer.WEBM &&
            options.video != ManualVideoCodec.VP9_SW &&
            options.video != ManualVideoCodec.AV1_SW &&
            options.video != ManualVideoCodec.VP9_HW &&
            options.video != ManualVideoCodec.AV1_HW &&
            options.video != ManualVideoCodec.COPY
        ) {
            return PresetCommand.Unavailable(
                Strings.get(R.string.refusal_webm_video),
            )
        }
        if (options.container == ManualContainer.WEBM &&
            (options.audio == ManualAudioCodec.AAC || options.audio == ManualAudioCodec.MP3)
        ) {
            return PresetCommand.Unavailable(
                Strings.get(R.string.refusal_webm_audio),
            )
        }

        val decode = decodeChoice(
            report, input,
            softwareDecode = !options.hardwareDecode,
            softwareLabel = Strings.get(R.string.decode_cpu_choice),
        )
        val args = mutableListOf("-y")
        args += decode.args
        args += listOf("-i", inputPath, "-threads", "0")
        var engine = EngineKind.SOFTWARE

        // Video side.
        when (options.video) {
            ManualVideoCodec.COPY -> {
                args += listOf("-c:v", "copy")
                engine = EngineKind.COPY
            }
            ManualVideoCodec.H264_HW, ManualVideoCodec.HEVC_HW,
            ManualVideoCodec.VP9_HW, ManualVideoCodec.AV1_HW -> {
                if (BuildConfig.LEGACY_ENGINE &&
                    (options.video == ManualVideoCodec.VP9_HW ||
                        options.video == ManualVideoCodec.AV1_HW)
                ) {
                    return PresetCommand.Unavailable(
                        Strings.get(R.string.refusal_legacy_vp9_av1),
                    )
                }
                val (mime, wrapper, shortName) = when (options.video) {
                    ManualVideoCodec.HEVC_HW ->
                        Triple(DeviceCodecReport.MIME_HEVC, "hevc_mediacodec", "HEVC")
                    ManualVideoCodec.VP9_HW ->
                        Triple(DeviceCodecReport.MIME_VP9, "vp9_mediacodec", "VP9")
                    ManualVideoCodec.AV1_HW ->
                        Triple(DeviceCodecReport.MIME_AV1, "av1_mediacodec", "AV1")
                    else ->
                        Triple(DeviceCodecReport.MIME_AVC, "h264_mediacodec", "H.264")
                }
                val encoder = report.bestHardwareEncoder(mime)
                    ?: return PresetCommand.Unavailable(
                        Strings.get(R.string.refusal_no_hw_encoder_manual, shortName),
                    )
                if (!encoderFits(encoder, input)) {
                    return PresetCommand.Unavailable(
                        Strings.get(
                            R.string.refusal_hw_too_big,
                            shortName,
                            encoder.maxWidth ?: 0,
                            encoder.maxHeight ?: 0,
                        ),
                    )
                }
                val bitrate = options.videoBitrateKbps?.let { it * 1000L }
                    ?: hardwareBitrate(mime, input, encoder.maxBitrate)
                args += listOf(
                    "-c:v", wrapper,
                    "-codec_name", encoder.componentName,
                    "-b:v", bitrate.toString(),
                    "-pix_fmt", "yuv420p",
                )
                // The rate this encode runs at: the user's frame
                // rate cap when one is set (the fps filter above
                // resolves it the same way), else the source rate.
                val sourceFps = input?.frameRate
                val effectiveFps = when {
                    options.frameRate == null -> sourceFps
                    sourceFps == null || sourceFps <= 0 ->
                        options.frameRate.toDouble()
                    else -> minOf(options.frameRate.toDouble(), sourceFps)
                }
                args += mediacodecRateArgs(effectiveFps)
                if (options.video == ManualVideoCodec.HEVC_HW) {
                    args += listOf("-tag:v", "hvc1")
                }
                engine = EngineKind.HARDWARE
            }
            ManualVideoCodec.H264_SW -> args += listOf(
                "-c:v", "libx264",
                "-preset", when (options.swPreset) {
                    SwPreset.FAST -> "fast"
                    SwPreset.BALANCED -> "slow"
                    SwPreset.SLOW -> "veryslow"
                },
                "-crf", (options.crf ?: 18).toString(), "-pix_fmt", "yuv420p",
            )
            ManualVideoCodec.HEVC_SW -> args += listOf(
                "-c:v", "libx265",
                "-preset", when (options.swPreset) {
                    SwPreset.FAST -> "fast"
                    SwPreset.BALANCED -> "medium"
                    SwPreset.SLOW -> "slow"
                },
                "-crf", (options.crf ?: 22).toString(),
                "-pix_fmt", "yuv420p", "-tag:v", "hvc1",
            )
            ManualVideoCodec.VP9_SW -> args += listOf(
                "-c:v", "libvpx-vp9", "-b:v", "0",
                "-crf", (options.crf ?: 30).toString(),
                "-deadline", "good",
                "-cpu-used", when (options.swPreset) {
                    SwPreset.FAST -> "4"
                    SwPreset.BALANCED -> "2"
                    SwPreset.SLOW -> "0"
                },
                "-row-mt", "1",
                "-pix_fmt", "yuv420p",
            )
            ManualVideoCodec.AV1_SW -> args += listOf(
                "-c:v", "libaom-av1",
                "-crf", (options.crf ?: 32).toString(), "-b:v", "0",
                "-cpu-used", when (options.swPreset) {
                    SwPreset.FAST -> "7"
                    SwPreset.BALANCED -> "5"
                    SwPreset.SLOW -> "3"
                },
                "-row-mt", "1", "-pix_fmt", "yuv420p",
            )
            ManualVideoCodec.NONE -> Unit // handled above
        }

        // The picture chain: turn and flip, pad, blur, rate, the
        // height cap, fades. A copied stream keeps its picture
        // exactly, as it always has.
        if (options.video != ManualVideoCodec.COPY) {
            val chain = videoFilterChain(options, input)
            if (chain.isNotEmpty()) {
                args += listOf("-vf", chain.joinToString(","))
            }
        }

        // Audio side.
        val audioBitrateArgs = options.audioBitrateKbps?.let {
            listOf("-b:a", "${it}k")
        } ?: emptyList()
        when (options.audio) {
            ManualAudioCodec.COPY -> args += listOf("-c:a", "copy")
            ManualAudioCodec.AAC -> args +=
                listOf("-c:a", "aac") + audioBitrateArgs
            ManualAudioCodec.MP3 -> args +=
                listOf("-c:a", "libmp3lame") + audioBitrateArgs
            ManualAudioCodec.OPUS -> args +=
                listOf("-c:a", "libopus") + audioBitrateArgs
            ManualAudioCodec.NONE -> args += listOf("-an")
        }
        if (options.audio != ManualAudioCodec.COPY &&
            options.audio != ManualAudioCodec.NONE
        ) {
            val chain = audioFilterChain(options, input)
            if (chain.isNotEmpty()) {
                args += listOf("-af", chain.joinToString(","))
            }
            options.sampleRate?.let {
                args += listOf("-ar", it.toString())
            }
            options.channels?.let {
                args += listOf("-ac", it.toString())
            }
        }

        // A re-encoded picture drops subtitle streams, the same
        // rule as the presets: an image subtitle would fail the
        // MP4 write, and a text one was never asked for. A copied
        // picture keeps its file whole, subtitles included.
        if (options.video != ManualVideoCodec.COPY) {
            args += listOf("-sn")
        }
        if (options.container == ManualContainer.MP4) {
            args += listOf("-movflags", "+faststart")
        }
        args += outputPath
        return PresetCommand.Ready(
            command = args,
            engine = engine,
            note = Strings.get(
                R.string.note_custom_full,
                options.container.label,
                Strings.get(options.video.labelRes),
                Strings.get(options.audio.labelRes),
                decode.label,
            ),
            usedHardwareDecode = decode.hardware,
        )
    }

    /** One shell-readable line, for the command-mode view and the job log. */
    fun displayCommand(command: List<String>): String =
        command.joinToString(" ") { arg ->
            if (arg.any { it == ' ' || it == '\'' || it == '"' }) "'$arg'" else arg
        }
}
