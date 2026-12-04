package io.github.justvisiting992.mediaconverter

import android.app.Application
import android.content.ContentValues
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Debug-only crash capture. The hand-rolled debug builds kept dying
 * on launch with no stack trace in hand: the phone's logcat app
 * cannot read another app's logs, and adb is not always at hand.
 * In a debug build this installs a handler at the very start of the
 * process (Application.onCreate runs before any activity), so the
 * next launch crash writes its own stack trace to a file the user
 * can find and send, instead of vanishing. In a release build it
 * does nothing at all: no handler, no file, no behaviour change.
 * Deliberately dependency-free, so it cannot itself be the thing
 * that fails to load.
 */
class HwaApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        if (!BuildConfig.DEBUG) return
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching { writeCrashFile(thread, throwable) }
            previous?.uncaughtException(thread, throwable)
        }
    }

    private fun writeCrashFile(thread: Thread, throwable: Throwable) {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val sw = StringWriter()
        val pw = PrintWriter(sw)
        pw.println("HWA Converter launch crash")
        pw.println("Time: $stamp")
        pw.println("App: ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})")
        pw.println(
            "Device: ${Build.MANUFACTURER} ${Build.MODEL} · " +
                "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
        )
        pw.println("Thread: ${thread.name}")
        pw.println()
        throwable.printStackTrace(pw)
        pw.flush()
        val text = sw.toString()
        val name = "hwa-crash-$stamp.txt"
        // The copy the user can reach: Downloads/HWA Converter,
        // the same folder the job debug logs go to.
        runCatching { writeToDownloads(name, text) }
        // Backup inside the app's own files, in case Downloads fails.
        runCatching {
            File(getExternalFilesDir(null), name).writeText(text)
        }
    }

    private fun writeToDownloads(name: String, text: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
            put(
                MediaStore.MediaColumns.RELATIVE_PATH,
                Environment.DIRECTORY_DOWNLOADS + "/HWA Converter",
            )
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val collection =
            MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val uri = contentResolver.insert(collection, values) ?: return
        val written = runCatching {
            contentResolver.openOutputStream(uri)?.use {
                it.write(text.toByteArray(Charsets.UTF_8))
            }
            true
        }.getOrDefault(false)
        if (!written) {
            runCatching { contentResolver.delete(uri, null, null) }
            return
        }
        val publish = ContentValues().apply {
            put(MediaStore.MediaColumns.IS_PENDING, 0)
        }
        runCatching { contentResolver.update(uri, publish, null, null) }
    }
}
