package com.reolinktv.core.ports

enum class LogLevel { DEBUG, INFO, WARN, ERROR }

/**
 * Immutable, framework-agnostic log record broadcast from the core to every
 * registered [LogObserver]. Carries no Android, IO or coroutine types.
 */
data class LogEntry(
    val timestampMillis: Long,
    val level: LogLevel,
    val tag: String,
    val message: String,
    val throwable: Throwable? = null,
)
