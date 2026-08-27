package com.reolinktv.core.usecase

import com.reolinktv.core.camera.CameraController
import com.reolinktv.core.camera.CameraRepository
import com.reolinktv.core.camera.ConnectCameraUseCase
import com.reolinktv.core.camera.ConnectOutcome
import com.reolinktv.core.camera.model.CameraId
import com.reolinktv.core.camera.model.CameraRecord
import com.reolinktv.core.camera.model.ConnectionAttemptResult
import com.reolinktv.core.credentials.CredentialPair
import com.reolinktv.core.credentials.CredentialStore
import com.reolinktv.core.credentials.model.CredentialId
import com.reolinktv.core.reconcile.model.CameraPresence
import com.reolinktv.core.reconcile.model.ConnectionStatus
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import kotlin.time.Instant

private val camera = CameraRecord(
    id = CameraId("9527000AAAAAAAA"),
    displayName = "Front Door",
    model = null,
    macAddress = null,
    presence = CameraPresence.Online("192.168.1.10", 9000, Instant.fromEpochMilliseconds(0L)),
    connection = ConnectionStatus.Disconnected,
    workingCredentialId = null,
)
private val c1 = CredentialPair(CredentialId("1"), "admin", "p1")
private val c2 = CredentialPair(CredentialId("2"), "admin", "p2")

class ConnectCameraUseCaseSpec : StringSpec({

    "connects with the previously successful credential without trying others" {
        val attempts = mutableListOf<CredentialId>()
        val connection = FakeConnection { _, credential ->
            attempts += credential.id
            ConnectionAttemptResult.Success
        }
        val repository = FakeRepository(listOf(camera.copy(workingCredentialId = CredentialId("2"))))
        val useCase =
            ConnectCameraUseCase(repository, FakeCredentialStore(listOf(c1, c2)), connection)

        val outcome = useCase.connect(camera.id)

        outcome shouldBe ConnectOutcome.Connected(CredentialId("2"))
        attempts shouldBe listOf(CredentialId("2"))
        repository.persistedWorkingCredential(camera.id) shouldBe CredentialId("2")
    }

    "falls back to the other credentials when the known-good credential fails" {
        val attempts = mutableListOf<CredentialId>()
        val connection = FakeConnection { _, credential ->
            attempts += credential.id
            if (credential.id == CredentialId("2")) {
                ConnectionAttemptResult.AuthenticationFailed
            } else {
                ConnectionAttemptResult.Success
            }
        }
        val repository = FakeRepository(listOf(camera.copy(workingCredentialId = CredentialId("2"))))
        val useCase =
            ConnectCameraUseCase(repository, FakeCredentialStore(listOf(c1, c2)), connection)

        val outcome = useCase.connect(camera.id)

        outcome shouldBe ConnectOutcome.Connected(CredentialId("1"))
        attempts shouldBe listOf(CredentialId("2"), CredentialId("1"))
        repository.persistedWorkingCredential(camera.id) shouldBe CredentialId("1")
    }

    "reports authentication failure when no credential works" {
        val connection = FakeConnection { _, _ -> ConnectionAttemptResult.AuthenticationFailed }
        val useCase = ConnectCameraUseCase(
            FakeRepository(listOf(camera)),
            FakeCredentialStore(listOf(c1, c2)),
            connection,
        )

        useCase.connect(camera.id) shouldBe ConnectOutcome.AuthenticationFailed
    }

    "reports no credentials when none are configured" {
        val connection = FakeConnection { _, _ -> ConnectionAttemptResult.Success }
        val useCase = ConnectCameraUseCase(
            FakeRepository(listOf(camera)),
            FakeCredentialStore(emptyList()),
            connection,
        )

        useCase.connect(camera.id) shouldBe ConnectOutcome.NoCredentials
    }

    "reports a connection failure and remembers no credential" {
        val attempts = mutableListOf<CredentialId>()
        val connection = FakeConnection { _, credential ->
            attempts += credential.id
            ConnectionAttemptResult.ConnectionFailed("unreachable")
        }
        val repository = FakeRepository(listOf(camera))
        val useCase =
            ConnectCameraUseCase(repository, FakeCredentialStore(listOf(c1, c2)), connection)

        val outcome = useCase.connect(camera.id)

        outcome shouldBe ConnectOutcome.ConnectionFailed("unreachable")
        attempts shouldBe listOf(CredentialId("1"))
        repository.persistedWorkingCredential(camera.id) shouldBe null
    }
})

private class FakeConnection(
    private val onConnect: (CameraRecord, CredentialPair) -> ConnectionAttemptResult,
) : CameraController {
    override suspend fun connect(camera: CameraRecord, credential: CredentialPair): ConnectionAttemptResult =
        onConnect(camera, credential)

    override suspend fun disconnect(cameraId: CameraId) = Unit

    override fun setStateListener(listener: (CameraId, ConnectionStatus) -> Unit) = Unit
}

private class FakeRepository(initial: List<CameraRecord>) : CameraRepository {
    private var state: List<CameraRecord> = initial

    override suspend fun load(): List<CameraRecord> = state

    override suspend fun save(cameras: List<CameraRecord>) {
        state = cameras
    }

    fun persistedWorkingCredential(cameraId: CameraId): CredentialId? =
        state.firstOrNull { it.id == cameraId }?.workingCredentialId
}

private class FakeCredentialStore(private val pairs: List<CredentialPair>) : CredentialStore {
    override suspend fun list(): List<CredentialPair> = pairs

    override suspend fun upsert(pair: CredentialPair) = Unit

    override suspend fun delete(id: CredentialId) = Unit
}
