package com.reolinktv.core.domain.model

/**
 * A username/password pair for authenticating against a camera.
 *
 * [toString] deliberately redacts the password so that logging a credential
 * (accidentally or otherwise) never exposes it.
 */
data class CredentialPair(
    val id: CredentialId,
    val username: String,
    val password: String,
) {
    override fun toString(): String =
        "CredentialPair(id=$id, username=$username, password=***)"
}
