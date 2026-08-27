package com.reolinktv.app.logging

import android.content.Context
import com.reolinktv.core.logging.model.LogEntry
import com.reolinktv.core.logging.LogObserver
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * File storage adapter: appends each log entry to a per-session file under
 * `Android/data/<app>/files/logs/`, so it can be pulled with `adb pull` or
 * browsed from a file manager on the TV.
 */
class FileLogAdapter(context: Context) : LogObserver {

    private val sessionFile: File? = runCatching {
        val dir = File(context.applicationContext.getExternalFilesDir(null), "logs").apply { mkdirs() }
        purgeOldLogs(dir)
        File(dir, "session-${System.currentTimeMillis()}.log")
    }.getOrNull()

    val logFilePath: String? get() = sessionFile?.absolutePath

    private val writer: PrintWriter? = runCatching {
        sessionFile?.writer()?.buffered()?.let { PrintWriter(it) }
    }.getOrNull()

    @Synchronized
    override fun onLog(entry: LogEntry) {
        writer?.let { w ->
            w.println(
                "${formatTime(entry.timestampMillis)} " +
                    "${entry.level.name.padEnd(5)} ${entry.tag}: ${entry.message}",
            )
            entry.throwable?.let { t ->
                w.println("  ${StringWriter().also { t.printStackTrace(PrintWriter(it)) }}")
            }
            w.flush()
        }
    }

    private fun formatTime(millis: Long): String =
        Instant.ofEpochMilli(millis)
            .atZone(ZoneId.systemDefault())
            .format(FORMATTER)

    private fun purgeOldLogs(dir: File) {
        val cutoff = System.currentTimeMillis() - LOG_RETENTION_MILLIS
        dir.listFiles { file -> file.name.startsWith("session-") && file.name.endsWith(".log") }
            ?.filter { it.lastModified() < cutoff }
            ?.forEach { it.delete() }
    }

    private companion object {
        val LOG_RETENTION_MILLIS = 14L * 24 * 60 * 60 * 1000
        val FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS")
    }
}
