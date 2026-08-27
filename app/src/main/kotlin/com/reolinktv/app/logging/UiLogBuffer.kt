package com.reolinktv.app.logging

import com.reolinktv.core.logging.model.LogEntry
import com.reolinktv.core.logging.LogObserver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * UI buffer adapter: keeps an in-memory ring buffer for the on-screen log
 * viewer. List copies run on a single background thread so a log call never
 * blocks or lags the caller; the UI observes the emitted [StateFlow].
 */
class UiLogBuffer(
    private val maxEntries: Int = MAX_ENTRIES,
) : LogObserver {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default.limitedParallelism(1))

    private val _entries = MutableStateFlow<List<LogEntry>>(emptyList())
    val entries: StateFlow<List<LogEntry>> = _entries.asStateFlow()

    override fun onLog(entry: LogEntry) {
        scope.launch {
            _entries.update { current -> (current + entry).takeLast(maxEntries) }
        }
    }

    /** Clears the on-screen buffer (the session file is left intact). */
    fun clear() {
        scope.launch {
            _entries.update { emptyList() }
        }
    }

    private companion object {
        const val MAX_ENTRIES = 1000
    }
}
