package com.reolinktv.core.logging

import com.reolinktv.core.logging.model.LogEntry
import com.reolinktv.core.logging.model.LogLevel
import java.util.concurrent.CopyOnWriteArraySet
import kotlin.time.Clock

/**
 * Pure-Kotlin multiplexer implementing the inbound [Logger] port. Broadcasts
 * every log call to all registered [LogObserver] plugins; a failing observer
 * never prevents the others from receiving the entry.
 */
class CompositeLogger(
    val clock: Clock
) : Logger {

    private val observers = CopyOnWriteArraySet<LogObserver>()

    fun register(observer: LogObserver) {
        observers.add(observer)
    }

    fun unregister(observer: LogObserver) {
        observers.remove(observer)
    }

    override fun debug(tag: String, message: String) =
        emit(LogEntry(clock.now().toEpochMilliseconds(), LogLevel.DEBUG, tag, message))

    override fun info(tag: String, message: String) =
        emit(LogEntry(clock.now().toEpochMilliseconds(), LogLevel.INFO, tag, message))

    override fun warn(tag: String, message: String, throwable: Throwable?) =
        emit(LogEntry(clock.now().toEpochMilliseconds(), LogLevel.WARN, tag, message, throwable))

    override fun error(tag: String, message: String, throwable: Throwable?) =
        emit(LogEntry(clock.now().toEpochMilliseconds(), LogLevel.ERROR, tag, message, throwable))

    private fun emit(entry: LogEntry) {
        observers.forEach { observer ->
            runCatching { observer.onLog(entry) }
        }
    }
}
