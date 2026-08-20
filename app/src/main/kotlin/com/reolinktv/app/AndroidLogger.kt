package com.reolinktv.app

import android.content.Context
import android.util.Log as AndroidLog
import com.reolinktv.core.ports.Logger
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class LogLevel { DEBUG, INFO, WARN, ERROR }

data class LogEntry(
    val timestampMillis: Long,
    val level: LogLevel,
    val tag: String,
    val message: String,
)

/**
 * [Logger] that mirrors every line to logcat, a per-session log file and an
 * in-memory ring buffer (for the on-screen log viewer).
 *
 * The log file lives under `Android/data/<app>/files/logs/` so it can be pulled
 * with `adb pull` or browsed from a file manager on the TV.
 */
class AndroidLogger(context: Context) : Logger {

    private val appContext = context.applicationContext

    private val _entries = MutableStateFlow<List<LogEntry>>(emptyList())
    val entries: StateFlow<List<LogEntry>> = _entries.asStateFlow()

    private val sessionFile: File? = runCatching {
        val dir = File(appContext.getExternalFilesDir(null), "logs").apply { mkdirs() }
        purgeOldLogs(dir)
        File(dir, "session-${System.currentTimeMillis()}.log")
    }.getOrNull()

    val logFilePath: String? get() = sessionFile?.absolutePath

    private val writer: PrintWriter? = runCatching {
        sessionFile?.writer()?.buffered()?.let { PrintWriter(it) }
    }.getOrNull()

    init {
        info(TAG, "session started")
        logFilePath?.let { info(TAG, "log file: $it") }
    }

    override fun debug(tag: String, message: String) = log(LogLevel.DEBUG, tag, message, null)

    override fun info(tag: String, message: String) = log(LogLevel.INFO, tag, message, null)

    override fun warn(tag: String, message: String, throwable: Throwable?) =
        log(LogLevel.WARN, tag, message, throwable)

    override fun error(tag: String, message: String, throwable: Throwable?) =
        log(LogLevel.ERROR, tag, message, throwable)

    /** Clears the in-memory on-screen buffer (the session file is left intact). */
    fun clear() {
        _entries.value = emptyList()
    }

    @Synchronized
    private fun log(level: LogLevel, tag: String, message: String, throwable: Throwable?) {
        when (level) {
            LogLevel.DEBUG -> AndroidLog.d(tag, message, throwable)
            LogLevel.INFO -> AndroidLog.i(tag, message, throwable)
            LogLevel.WARN -> AndroidLog.w(tag, message, throwable)
            LogLevel.ERROR -> AndroidLog.e(tag, message, throwable)
        }

        writer?.let { w ->
            w.println("${timestamp()} ${level.name.padEnd(5)} $tag: $message")
            throwable?.let { t ->
                w.println("  ${StringWriter().also { t.printStackTrace(PrintWriter(it)) }}")
            }
            w.flush()
        }

        _entries.value = (_entries.value + LogEntry(System.currentTimeMillis(), level, tag, message))
            .takeLast(MAX_ENTRIES)
    }

    private fun timestamp(): String = Instant.ofEpochMilli(System.currentTimeMillis())
        .atZone(ZoneId.systemDefault())
        .format(FORMATTER)

    private fun purgeOldLogs(dir: File) {
        val cutoff = System.currentTimeMillis() - LOG_RETENTION_MILLIS
        dir.listFiles { file -> file.name.startsWith("session-") && file.name.endsWith(".log") }
            ?.filter { it.lastModified() < cutoff }
            ?.forEach { it.delete() }
    }

    private companion object {
        const val TAG = "ReolinkApp"
        const val MAX_ENTRIES = 1000
        val LOG_RETENTION_MILLIS = 14L * 24 * 60 * 60 * 1000
        val FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS")
    }
}
