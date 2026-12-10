package ru.smartschedule.app

import android.content.Context
import android.os.Build
import android.os.Process
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.time.format.DateTimeFormatter
import kotlin.system.exitProcess

/** Small private, rotating diagnostic log. It never records timetable or backup contents. */
internal object AppLogger {
    private const val LOG_DIR = "diagnostics"
    private const val LOG_NAME = "app.log"
    private const val MAX_LOG_BYTES = 512L * 1024L
    private val lock = Any()
    @Volatile private var logFile: File? = null

    fun install(context: Context) {
        synchronized(lock) {
            logFile = File(File(context.filesDir, LOG_DIR).apply { mkdirs() }, LOG_NAME)
            if (Thread.getDefaultUncaughtExceptionHandler() !is CrashHandler) {
                val previous = Thread.getDefaultUncaughtExceptionHandler()
                Thread.setDefaultUncaughtExceptionHandler(CrashHandler(previous))
            }
            write("I", "Crash logger installed")
        }
    }

    fun info(tag: String, message: String) = write("I", "$tag: $message")
    fun warn(tag: String, message: String, error: Throwable? = null) = write("W", "$tag: $message", error)
    fun error(tag: String, message: String, error: Throwable? = null) = write("E", "$tag: $message", error)

    fun exportText(context: Context): String {
        val device = """
            Smart School Schedule diagnostics
            App version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})
            Build ID: ${BuildConfig.UPDATE_BUILD_ID}
            Device: ${Build.MANUFACTURER} ${Build.MODEL}
            Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})
            Generated: ${DateTimeFormatter.ISO_INSTANT.format(Instant.now())}
            Timetable and backup contents are not included.

        """.trimIndent()
        return device + readAll(context)
    }

    fun readRecent(context: Context, maxChars: Int = 60_000): String {
        val content = readAll(context)
        return if (content.length <= maxChars) content else "(Showing the most recent $maxChars characters)\n" + content.takeLast(maxChars)
    }

    fun clear(context: Context) {
        synchronized(lock) {
            val file = logFile ?: File(File(context.filesDir, LOG_DIR), LOG_NAME)
            file.delete()
            File(file.parentFile, "$LOG_NAME.1").delete()
        }
        info("Diagnostics", "Log cleared by user")
    }

    private fun readAll(context: Context): String {
        val file = logFile ?: File(File(context.filesDir, LOG_DIR), LOG_NAME)
        return synchronized(lock) {
            try {
                val previous = File(file.parentFile, "$LOG_NAME.1")
                buildString {
                    if (previous.exists()) append("--- Previous rotated log ---\n").append(previous.readText(StandardCharsets.UTF_8))
                    if (file.exists()) append(file.readText(StandardCharsets.UTF_8)) else append("(No log entries yet)\n")
                }
            } catch (error: Exception) {
                "(Unable to read internal log: ${error.message})\n"
            }
        }
    }

    private fun write(level: String, message: String, error: Throwable? = null) {
        try {
            synchronized(lock) {
                val file = logFile ?: return
                if (file.exists() && file.length() > MAX_LOG_BYTES) {
                    val backup = File(file.parentFile, "$LOG_NAME.1")
                    backup.delete()
                    file.renameTo(backup)
                }
                FileOutputStream(file, true).bufferedWriter(StandardCharsets.UTF_8).use { writer ->
                    writer.append(DateTimeFormatter.ISO_INSTANT.format(Instant.now()))
                        .append(" ").append(level)
                        .append(" [").append(Thread.currentThread().name).append("] ")
                        .append(message).append('\n')
                    if (error != null) {
                        writer.append(error.stackTraceToString()).append('\n')
                    }
                }
            }
        } catch (_: Exception) {
            // Diagnostics must never be able to crash the app they're diagnosing.
        }
    }

    private class CrashHandler(
        private val previous: Thread.UncaughtExceptionHandler?
    ) : Thread.UncaughtExceptionHandler {
        override fun uncaughtException(thread: Thread, error: Throwable) {
            AppLogger.error("FATAL", "Uncaught exception on ${thread.name}", error)
            try {
                previous?.uncaughtException(thread, error) ?: run {
                    Process.killProcess(Process.myPid())
                    exitProcess(10)
                }
            } catch (_: Exception) {
                Process.killProcess(Process.myPid())
                exitProcess(10)
            }
        }
    }
}
