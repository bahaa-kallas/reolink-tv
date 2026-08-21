package com.reolinktv.core.ports

import java.util.concurrent.CopyOnWriteArraySet

/**
 * Pure-Kotlin multiplexer implementing the inbound [Logger] port. Broadcasts
 * every log call to all registered [LogObserver] plugins; a failing observer
 * never prevents the others from receiving the entry.
 */
class CompositeLogger : Logger {

    private val observers = CopyOnWriteArraySet<LogObserver>()

    fun register(observer: LogObserver) {
        observers.add(observer)
    }

    fun unregister(observer: LogObserver) {
        observers.remove(observer)
    }

    override fun debug(tag: String, message: String) =
        emit(LogEntry(now(), LogLevel.DEBUG, tag, message))

    override fun info(tag: String, message: String) =
        emit(LogEntry(now(), LogLevel.INFO, tag, message))

    override fun warn(tag: String, message: String, throwable: Throwable?) =
        emit(LogEntry(now(), LogLevel.WARN, tag, message, throwable))

    override fun error(tag: String, message: String, throwable: Throwable?) =
        emit(LogEntry(now(), LogLevel.ERROR, tag, message, throwable))

    private fun emit(entry: LogEntry) {
        observers.forEach { observer ->
            runCatching { observer.onLog(entry) }
        }
    }

    private fun now(): Long = System.currentTimeMillis()
}
