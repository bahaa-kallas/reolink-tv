package com.reolinktv.core.domain.credentials

import com.reolinktv.core.domain.model.CredentialId
import com.reolinktv.core.domain.model.CredentialPair

object CredentialOrdering {

    /**
     * Returns credentials in the order they should be attempted for a camera.
     *
     * If [knownWorking] is set, that credential is tried FIRST; the remaining
     * credentials follow in their original order. When it is null, the original
     * order is preserved.
     */
    fun order(
        credentials: List<CredentialPair>,
        knownWorking: CredentialId?,
    ): List<CredentialPair> {
        if (knownWorking == null) return credentials
        val known = credentials.filter { it.id == knownWorking }
        val rest = credentials.filter { it.id != knownWorking }
        return known + rest
    }
}
