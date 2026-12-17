package io.github.justvisiting992.mediaconverter.core.update

/**
 * The pure decisions behind the update checker, kept free of Android
 * types so they can be unit tested on the JVM: is the remote version
 * newer, and which release asset fits this device.
 */
object UpdateLogic {

    /** "0.2.10" is newer than "0.2.9": compare number by number. */
    fun isNewer(remote: String, current: String): Boolean {
        fun parts(v: String) = v.split(".")
            .map { part -> part.filter { it.isDigit() }.toIntOrNull() ?: 0 }
        val r = parts(remote)
        val c = parts(current)
        for (i in 0 until maxOf(r.size, c.size)) {
            val rv = r.getOrElse(i) { 0 }
            val cv = c.getOrElse(i) { 0 }
            if (rv != cv) return rv > cv
        }
        return false
    }

    /**
     * The release asset that fits this device, or null when none does.
     * Assets are named HWA-Converter-v<version>-<abi>.apk, plus a
     * -universal.apk that fits every device. The device ABIs are tried
     * in the order the system reports them, so a phone that can run
     * both arm64-v8a and armeabi-v7a gets the arm64 build when both
     * exist and the 32-bit build when only that one was published.
     * Matching is on the exact -<abi>.apk ending, never a substring,
     * so an x86 device is never offered the x86_64 build.
     *
     * There is deliberately no "first APK in the list" fallback: an
     * APK for another architecture cannot install, and offering it
     * would send the user to a dead end. Null means the checker
     * reports honestly that this release has no build for the device.
     */
    fun chooseApkName(assetNames: List<String>, supportedAbis: List<String>): String? {
        val apks = assetNames.filter { it.endsWith(".apk") }
        for (abi in supportedAbis) {
            if (abi.isEmpty()) continue
            apks.firstOrNull { it.endsWith("-$abi.apk") }?.let { return it }
        }
        return apks.firstOrNull { it.endsWith("-universal.apk") }
    }
}
