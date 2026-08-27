package com.reolinktv.core.logging

/**
 * Minimal logging abstraction. Implementations must NEVER log credential
 * values (passwords); they may log usernames and credential ids.
 */
interface Logger {
    fun debug(tag: String, message: String)
    fun info(tag: String, message: String)
    fun warn(tag: String, message: String, throwable: Throwable? = null)
    fun error(tag: String, message: String, throwable: Throwable? = null)
}