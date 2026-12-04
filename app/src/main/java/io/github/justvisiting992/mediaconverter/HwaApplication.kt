package io.github.justvisiting992.mediaconverter

import android.app.Application
import android.content.ContentValues
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import io.github.justvisiting992.mediaconverter.core.logging.AppLog
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * App start: opens the app log and installs the crash handler.
 *
 * The log (AppLog) records what the app does, in its private files
 * only. The crash handler runs in every build: a crash writes its
 * report (stack trace plus the log's last lines) to the log folder,
 * to Downloads/HWA Converter where the user can reach it, and to
 * the external files backup, then hands over to the system handler
 * so the crash itself behaves exactly as it would without us.
 * Deliberately near dependency-free (AppLog is plain file IO), so
 * it cannot itself be the thing that fails to load.
 */
class HwaApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        AppLog.init(this)
        AppLog.log(
            "app",
            "start ${BuildConfig.VERSION_NAME} " +
                "(${BuildConfig.VERSION_CODE}) on " +
                "${Build.MANUFACTURER} ${Build.MODEL}, " +
                "Android ${Build.VERSION.RELEASE} " +
                "(API ${Build.VERSION.SDK_INT})",
        )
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
        pw.println("HWA Converter crash")
        pw.println("Time: $stamp")
        pw.println("App: ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})")
        pw.println(
            "Device: ${Build.MANUFACTURER} ${Build.MODEL} · " +
                "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
        )
        pw.println("Thread: ${thread.name}")
        pw.println()
        throwable.printStackTrace(pw)
        pw.println()
        pw.println("--- Last app log lines ---")
        pw.println(AppLog.tail(100))
        pw.flush()
        val text = sw.toString()
        val name = "hwa-crash-$stamp.txt"
        // The copy the Settings diagnostics list and share: the
        // app's own log folder.
        runCatching {
            AppLog.crashDir()?.let { dir ->
                File(dir, "crash-$stamp.txt").writeText(text)
            }
        }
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
