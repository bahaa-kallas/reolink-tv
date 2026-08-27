package com.reolinktv.core.credentials

import com.reolinktv.core.credentials.model.CredentialId

/**
 * Securely stores credential pairs. Implementation owns secure storage. 
 */
interface CredentialStore {
    suspend fun list(): List<CredentialPair>
    suspend fun upsert(pair: CredentialPair)
    suspend fun delete(id: CredentialId)
}