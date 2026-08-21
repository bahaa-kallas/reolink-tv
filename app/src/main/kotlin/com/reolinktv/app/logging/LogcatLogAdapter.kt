package com.reolinktv.app.logging

import android.util.Log
import com.reolinktv.core.ports.LogEntry
import com.reolinktv.core.ports.LogLevel
import com.reolinktv.core.ports.LogObserver

/** Console adapter: forwards log entries to the platform logcat. */
class LogcatLogAdapter : LogObserver {

    override fun onLog(entry: LogEntry) {
        when (entry.level) {
            LogLevel.DEBUG -> Log.d(entry.tag, entry.message, entry.throwable)
            LogLevel.INFO -> Log.i(entry.tag, entry.message, entry.throwable)
            LogLevel.WARN -> Log.w(entry.tag, entry.message, entry.throwable)
            LogLevel.ERROR -> Log.e(entry.tag, entry.message, entry.throwable)
        }
    }
}
