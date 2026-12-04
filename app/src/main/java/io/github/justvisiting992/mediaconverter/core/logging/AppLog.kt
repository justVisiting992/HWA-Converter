package io.github.justvisiting992.mediaconverter.core.logging

import android.content.Context
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * The app's own running log: one line per thing worth remembering
 * (a start, a job starting, finishing, failing), kept in the app's
 * private files and nowhere else. Nothing is uploaded, ever; the
 * file leaves the phone only when the user shares it from
 * Settings. It exists so a bug report can carry what the app was
 * doing, not just what it showed.
 *
 * The file is capped: past half a megabyte the old file becomes
 * app.log.1 and a fresh one starts, so the log can never grow
 * without bound. Every write is best effort and swallowed on
 * failure: logging must never be the thing that breaks the app.
 */
object AppLog {

    private const val MAX_BYTES = 512L * 1024L
    private const val LOG_NAME = "app.log"
    private const val OLD_NAME = "app.log.1"
    private const val CRASH_PREFIX = "crash-"

    private val lock = Any()

    @Volatile
    private var logDir: File? = null

    @Volatile
    private var logFile: File? = null

    /** Point the log at the app's private files. Safe to repeat. */
    fun init(context: Context) {
        synchronized(lock) {
            if (logFile != null) return
            val dir = File(context.filesDir, "logs")
            runCatching { dir.mkdirs() }
            logDir = dir
            logFile = File(dir, LOG_NAME)
        }
    }

    /** One line in the log, under a short tag naming the area. */
    fun log(tag: String, message: String) {
        append("[$tag] $message", null)
    }

    /** A line plus a stack trace, for failures worth chasing. */
    fun error(tag: String, message: String, throwable: Throwable?) {
        append("[$tag] ERROR $message", throwable)
    }

    private fun append(line: String, throwable: Throwable?) {
        val file = logFile ?: return
        synchronized(lock) {
            runCatching {
                if (file.exists() && file.length() > MAX_BYTES) {
                    val old = File(file.parentFile, OLD_NAME)
                    old.delete()
                    file.renameTo(old)
                }
                val stamp = SimpleDateFormat(
                    "yyyy-MM-dd HH:mm:ss.SSS", Locale.US,
                ).format(Date())
                file.appendText("$stamp $line\n")
                if (throwable != null) {
                    val sw = StringWriter()
                    throwable.printStackTrace(PrintWriter(sw))
                    file.appendText(sw.toString())
                }
            }
        }
    }

    /** The log's whole current text, for the Settings share. */
    fun readText(): String {
        val file = logFile ?: return ""
        return synchronized(lock) {
            runCatching { file.readText() }.getOrDefault("")
        }
    }

    /** The last [lineCount] lines, for a crash report's tail. */
    fun tail(lineCount: Int): String {
        val text = readText()
        if (text.isEmpty()) return ""
        return text.trimEnd('\n').lines().takeLast(lineCount)
            .joinToString("\n")
    }

    /** Where crash reports land inside the app's private files. */
    fun crashDir(): File? = logDir

    /** Saved crash reports, newest first. */
    fun crashFiles(): List<File> {
        val dir = logDir ?: return emptyList()
        val files = runCatching {
            dir.listFiles { f ->
                f.isFile && f.name.startsWith(CRASH_PREFIX)
            }
        }.getOrNull() ?: return emptyList()
        return files.sortedByDescending { it.lastModified() }
    }
}
