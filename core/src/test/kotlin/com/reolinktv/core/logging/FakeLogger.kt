package com.reolinktv.core.logging

import com.reolinktv.core.logging.model.LogLevel

/**
 * In-memory [Logger] test double. Records every call so tests can assert on
 * what (and at which level) the code under test logged.
 */
class FakeLogger : Logger {

    data class Call(
        val level: LogLevel,
        val tag: String,
        val message: String,
        val throwable: Throwable? = null,
    )

    val calls = mutableListOf<Call>()

    override fun debug(tag: String, message: String) =
        record(LogLevel.DEBUG, tag, message)

    override fun info(tag: String, message: String) =
        record(LogLevel.INFO, tag, message)

    override fun warn(tag: String, message: String, throwable: Throwable?) =
        record(LogLevel.WARN, tag, message, throwable)

    override fun error(tag: String, message: String, throwable: Throwable?) =
        record(LogLevel.ERROR, tag, message, throwable)

    private fun record(
        level: LogLevel,
        tag: String,
        message: String,
        throwable: Throwable? = null
    ) {
        calls += Call(level, tag, message, throwable)
    }
}
