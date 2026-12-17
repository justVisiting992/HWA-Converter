package io.github.justvisiting992.mediaconverter

import io.github.justvisiting992.mediaconverter.core.capability.DeviceCodecReport
import io.github.justvisiting992.mediaconverter.core.capability.EncoderCapability
import io.github.justvisiting992.mediaconverter.core.engine.ConversionPreset
import io.github.justvisiting992.mediaconverter.core.engine.PresetCommands
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PresetSelectionTest {

    private fun encoder(mimeType: String, hardware: Boolean) = EncoderCapability(
        componentName = if (hardware) "c2.test.encoder" else "c2.android.encoder",
        mimeType = mimeType,
        isHardware = hardware,
        maxWidth = 3840,
        maxHeight = 2160,
        maxBitrate = 100_000_000,
        profiles = emptyList(),
    )

    private fun report(vararg videoEncoders: EncoderCapability) = DeviceCodecReport(
        videoEncoders = videoEncoders.toList(),
        audioEncoders = emptyList(),
    )

    @Test
    fun hardwarePresetsAppearOnlyWithHardwareEncoders() {
        val presets = PresetCommands.availablePresets(
            report(
                encoder(DeviceCodecReport.MIME_AVC, hardware = true),
                encoder(DeviceCodecReport.MIME_HEVC, hardware = true),
                // Software VP9 and AV1 encoders must not unlock the
                // hardware presets: those are never faked.
                encoder(DeviceCodecReport.MIME_VP9, hardware = false),
                encoder(DeviceCodecReport.MIME_AV1, hardware = false),
            ),
        )
        assertTrue(ConversionPreset.H264_HARDWARE in presets)
        assertTrue(ConversionPreset.HEVC_HARDWARE in presets)
        assertFalse(ConversionPreset.VP9_HARDWARE in presets)
        assertFalse(ConversionPreset.AV1_HARDWARE in presets)
    }

    @Test
    fun vp9AndAv1HardwarePresetsFollowTheEngineEdition() {
        val presets = PresetCommands.availablePresets(
            report(
                encoder(DeviceCodecReport.MIME_VP9, hardware = true),
                encoder(DeviceCodecReport.MIME_AV1, hardware = true),
            ),
        )
        // FFmpeg's VP9 and AV1 MediaCodec encoder wrappers arrived in
        // FFmpeg 6.1, so the legacy edition (FFmpeg 6.0) never offers
        // these two, whatever the probe finds.
        if (BuildConfig.LEGACY_ENGINE) {
            assertFalse(ConversionPreset.VP9_HARDWARE in presets)
            assertFalse(ConversionPreset.AV1_HARDWARE in presets)
        } else {
            assertTrue(ConversionPreset.VP9_HARDWARE in presets)
            assertTrue(ConversionPreset.AV1_HARDWARE in presets)
        }
    }

    @Test
    fun noHardwareEncodersStillOffersEveryNonHardwarePreset() {
        val presets = PresetCommands.availablePresets(report())
        val hardwarePresets = setOf(
            ConversionPreset.H264_HARDWARE,
            ConversionPreset.HEVC_HARDWARE,
            ConversionPreset.VP9_HARDWARE,
            ConversionPreset.AV1_HARDWARE,
        )
        assertTrue(presets.none { it in hardwarePresets })
        assertEquals(
            ConversionPreset.entries.size - hardwarePresets.size,
            presets.size,
        )
        // Display order is the enum order, filtered.
        assertEquals(
            ConversionPreset.entries.filter { it !in hardwarePresets },
            presets,
        )
    }
}
