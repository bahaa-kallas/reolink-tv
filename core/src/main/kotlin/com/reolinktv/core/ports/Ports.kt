package com.reolinktv.core.ports

import com.reolinktv.core.domain.model.CameraId
import com.reolinktv.core.domain.model.CameraRecord
import com.reolinktv.core.domain.model.ConnectionAttemptResult
import com.reolinktv.core.domain.model.ConnectionStatus
import com.reolinktv.core.domain.model.CredentialId
import com.reolinktv.core.domain.model.CredentialPair
import com.reolinktv.core.domain.model.DiscoveredCamera
import com.reolinktv.core.domain.model.ReleaseInfo
import kotlin.time.Instant

/** Discovers cameras on the local network. Implementation owns the wire protocol. */
interface CameraDiscoveryPort {
    suspend fun discover(): List<DiscoveredCamera>
}

/** Persists known cameras. Implementation owns the storage mechanism. */
interface CameraRepository {
    suspend fun load(): List<CameraRecord>
    suspend fun save(cameras: List<CameraRecord>)
}

/** Securely stores credential pairs. Implementation owns secure storage. */
interface CredentialStore {
    suspend fun list(): List<CredentialPair>
    suspend fun upsert(pair: CredentialPair)
    suspend fun delete(id: CredentialId)
}

/** Connects/disconnects camera streams and reports ongoing state changes. */
interface CameraConnectionPort {
    suspend fun connect(camera: CameraRecord, credential: CredentialPair): ConnectionAttemptResult
    suspend fun disconnect(cameraId: CameraId)
    fun setStateListener(listener: (cameraId: CameraId, state: ConnectionStatus) -> Unit)
}

fun interface Clock {
    fun now(): Instant
}

/** Lists available app releases. Implementation owns the remote source. */
interface ReleaseSource {
    suspend fun listReleases(): List<ReleaseInfo>
}
