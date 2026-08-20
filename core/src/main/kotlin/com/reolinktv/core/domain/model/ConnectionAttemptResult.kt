package com.reolinktv.core.domain.model

/** Result of a single connection/authentication attempt against a camera. */
sealed interface ConnectionAttemptResult {
    data object Success : ConnectionAttemptResult
    data object AuthenticationFailed : ConnectionAttemptResult
    data class ConnectionFailed(val reason: String) : ConnectionAttemptResult
}
