package com.reolinktv.core.credentials.model

@JvmInline
value class CredentialId(val value: String) {
    init {
        require(value.isNotBlank()) { "CredentialId must not be blank" }
    }
}