package io.github.justvisiting992.mediaconverter

import io.github.justvisiting992.mediaconverter.core.update.UpdateLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateLogicTest {

    @Test
    fun newerVersionComparesNumberByNumber() {
        assertTrue(UpdateLogic.isNewer("1.7.6.3", "1.7.6.2"))
        assertTrue(UpdateLogic.isNewer("0.2.10", "0.2.9"))
        assertTrue(UpdateLogic.isNewer("2.0", "1.9.9.9"))
        assertTrue(UpdateLogic.isNewer("1.7.6.2", "1.7.6"))
    }

    @Test
    fun sameOrOlderVersionIsNotNewer() {
        assertFalse(UpdateLogic.isNewer("1.7.6.2", "1.7.6.2"))
        assertFalse(UpdateLogic.isNewer("1.7.6.1", "1.7.6.2"))
        assertFalse(UpdateLogic.isNewer("1.7.6", "1.7.6.2"))
        assertFalse(UpdateLogic.isNewer("", "1.7.6.2"))
    }

    private val releaseAssets = listOf(
        "HWA-Converter-v9.9.9-arm64-v8a.apk",
        "HWA-Converter-v9.9.9-armeabi-v7a.apk",
        "HWA-Converter-v9.9.9-universal.apk",
        "HWA-Converter-v9.9.9-x86_64.apk",
    )

    @Test
    fun picksTheDevicesFirstSupportedAbi() {
        assertEquals(
            "HWA-Converter-v9.9.9-arm64-v8a.apk",
            UpdateLogic.chooseApkName(
                releaseAssets,
                listOf("arm64-v8a", "armeabi-v7a", "armeabi"),
            ),
        )
        assertEquals(
            "HWA-Converter-v9.9.9-armeabi-v7a.apk",
            UpdateLogic.chooseApkName(
                releaseAssets,
                listOf("armeabi-v7a", "armeabi"),
            ),
        )
        assertEquals(
            "HWA-Converter-v9.9.9-x86_64.apk",
            UpdateLogic.chooseApkName(releaseAssets, listOf("x86_64", "x86")),
        )
    }

    @Test
    fun fallsBackToUniversalOnly() {
        assertEquals(
            "HWA-Converter-v9.9.9-universal.apk",
            UpdateLogic.chooseApkName(releaseAssets, listOf("riscv64")),
        )
        assertEquals(
            "HWA-Converter-v9.9.9-universal.apk",
            UpdateLogic.chooseApkName(releaseAssets, emptyList()),
        )
    }

    @Test
    fun noMatchingAbiAndNoUniversalMeansNoUpdate() {
        val withoutUniversal = releaseAssets.filter { "universal" !in it }
        assertNull(
            UpdateLogic.chooseApkName(withoutUniversal, listOf("riscv64")),
        )
        // An x86 device must never be offered the x86_64 build: the
        // match is on the exact -<abi>.apk ending, not a substring.
        assertNull(
            UpdateLogic.chooseApkName(
                listOf("HWA-Converter-v9.9.9-x86_64.apk"),
                listOf("x86"),
            ),
        )
        assertNull(UpdateLogic.chooseApkName(emptyList(), listOf("arm64-v8a")))
        assertNull(
            UpdateLogic.chooseApkName(
                listOf("notes.txt", "checksums.sha256"),
                listOf("arm64-v8a"),
            ),
        )
    }

    @Test
    fun secondaryAbiIsUsedWhenThePrimaryBuildIsMissing() {
        // An arm64 phone can run the 32-bit build, so a release that
        // only published armeabi-v7a still offers a working update.
        assertEquals(
            "HWA-Converter-v9.9.9-armeabi-v7a.apk",
            UpdateLogic.chooseApkName(
                listOf("HWA-Converter-v9.9.9-armeabi-v7a.apk"),
                listOf("arm64-v8a", "armeabi-v7a", "armeabi"),
            ),
        )
    }
}
