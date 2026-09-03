package com.reolinktv.core.credentials

import com.reolinktv.core.credentials.model.CredentialId

/**
 * In-memory [CredentialStore] test double.
 */
class FakeCredentialStore(private val pairs: List<CredentialPair> = emptyList()) : CredentialStore {
    override suspend fun list(): List<CredentialPair> = pairs
    override suspend fun upsert(pair: CredentialPair) = Unit
    override suspend fun delete(id: CredentialId) = Unit
}
