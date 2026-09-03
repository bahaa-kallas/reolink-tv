package com.reolinktv.adapter.persistence.cameras

import com.reolinktv.core.camera.model.CameraAuth
import com.reolinktv.core.camera.model.CameraId
import com.reolinktv.core.camera.model.CameraRecord
import com.reolinktv.core.camera.model.StreamUrl
import com.reolinktv.core.credentials.model.CredentialId
import com.reolinktv.core.reconcile.model.CameraPresence
import com.reolinktv.core.reconcile.model.ConnectionStatus
import kotlinx.serialization.Serializable
import kotlin.time.Instant

@Serializable
data class StreamUrlDto(
    val label: String,
    val url: String,
)

@Serializable
data class CameraDto(
    val uid: String,
    val displayName: String,
    val model: String? = null,
    val macAddress: String? = null,
    val lastKnownIp: String? = null,
    val lastKnownPort: Int? = null,
    val lastSeenMillis: Long? = null,
    val workingCredentialId: String? = null,
    val auth: String = AUTH_CREDENTIALS_REQUIRED,
    val streams: List<StreamUrlDto> = emptyList(),
)

private const val AUTH_OPEN = "open"
private const val AUTH_CREDENTIALS_REQUIRED = "credentials"

fun CameraRecord.toDto(): CameraDto {
    val presence = presence as? CameraPresence.Online
    return CameraDto(
        uid = id.value,
        displayName = displayName,
        model = model,
        macAddress = macAddress,
        lastKnownIp = presence?.ip,
        lastKnownPort = presence?.port,
        lastSeenMillis = presence?.lastSeen?.toEpochMilliseconds(),
        workingCredentialId = workingCredentialId?.value,
        auth = auth.toDto(),
        streams = streams.map { StreamUrlDto(it.label, it.url) },
    )
}

fun CameraDto.toDomain(): CameraRecord {
    val presence = if (lastKnownIp != null && lastKnownPort != null) {
        CameraPresence.Online(
            ip = lastKnownIp,
            port = lastKnownPort,
            lastSeen = Instant.fromEpochMilliseconds(lastSeenMillis ?: 0L),
        )
    } else {
        CameraPresence.Offline
    }
    // Transient connection states make no sense in a freshly launched process;
    // always start disconnected (the app will reconnect immediately).
    return CameraRecord(
        id = CameraId(uid),
        displayName = displayName,
        model = model,
        macAddress = macAddress,
        presence = presence,
        connection = ConnectionStatus.Disconnected,
        workingCredentialId = workingCredentialId?.let { CredentialId(it) },
        auth = auth.toAuth(),
        streams = streams.map { StreamUrl(it.label, it.url) },
    )
}

private fun CameraAuth.toDto(): String = when (this) {
    CameraAuth.Open -> AUTH_OPEN
    CameraAuth.CredentialsRequired -> AUTH_CREDENTIALS_REQUIRED
}

private fun String.toAuth(): CameraAuth = when (this) {
    AUTH_OPEN -> CameraAuth.Open
    else -> CameraAuth.CredentialsRequired
}
