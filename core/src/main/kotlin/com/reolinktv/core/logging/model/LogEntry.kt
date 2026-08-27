package com.reolinktv.core.logging.model


/**
 * Immutable, framework-agnostic log record broadcast from the core to every
 * registered [com.reolinktv.core.logging.LogObserver]. Carries no Android, IO or coroutine types.
 */
data class LogEntry(
    val timestampMillis: Long,
    val level: LogLevel,
    val tag: String,
    val message: String,
    val throwable: Throwable? = null,
)
