package com.reolinktv.core.reconcile.model

/**
 * The connection/authentication status of a camera for this session.
 *
 * Failure reasons are captured as distinct states ([AuthenticationFailed] vs
 * [ConnectionFailed]) rather than a shared enum, so a "failed with unknown
 * reason" state cannot be expressed.
 */
sealed interface ConnectionStatus {
    data object Disconnected : ConnectionStatus
    data object Connecting : ConnectionStatus
    data object Connected : ConnectionStatus
    data object AuthenticationFailed : ConnectionStatus
    data object ConnectionFailed : ConnectionStatus
}