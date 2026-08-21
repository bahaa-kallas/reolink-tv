package com.reolinktv.core.ports

/**
 * Outbound port (SPI): receives raw log payloads broadcast from the core.
 * Implementations own the side-effects (logcat, disk, UI buffer, …) and may
 * depend on whatever platform frameworks they need.
 */
fun interface LogObserver {
    fun onLog(entry: LogEntry)
}
