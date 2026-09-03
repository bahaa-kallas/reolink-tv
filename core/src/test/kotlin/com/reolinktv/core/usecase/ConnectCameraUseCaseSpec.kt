package com.reolinktv.core.usecase

import com.reolinktv.core.camera.ConnectCameraUseCase
import com.reolinktv.core.camera.ConnectOutcome
import com.reolinktv.core.camera.FakeCameraController
import com.reolinktv.core.camera.FakeCameraRepository
import com.reolinktv.core.camera.model.CameraAuth
import com.reolinktv.core.camera.model.CameraId
import com.reolinktv.core.camera.model.CameraRecord
import com.reolinktv.core.camera.model.ConnectionAttemptResult
import com.reolinktv.core.camera.model.StreamUrl
import com.reolinktv.core.credentials.CredentialPair
import com.reolinktv.core.credentials.FakeCredentialStore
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
    auth = CameraAuth.CredentialsRequired,
    streams = listOf(StreamUrl("Low", "rtsp://192.168.1.10:554/h264Preview_01_sub")),
)
private val c1 = CredentialPair(CredentialId("1"), "admin", "p1")
private val c2 = CredentialPair(CredentialId("2"), "admin", "p2")

class ConnectCameraUseCaseSpec : StringSpec({

    "connects with the previously successful credential without trying others" {
        val repository =
            FakeCameraRepository(listOf(camera.copy(workingCredentialId = CredentialId("2"))))
        val controller = FakeCameraController()
        val useCase = ConnectCameraUseCase(
            repository,
            FakeCredentialStore(listOf(c1, c2)),
            controller,
        )

        val outcome = useCase.connect(camera.id)

        outcome shouldBe ConnectOutcome.Connected(CredentialId("2"))
        controller.connectCalls.map { it.credential?.id } shouldBe listOf(CredentialId("2"))
        repository.persistedWorkingCredential(camera.id) shouldBe CredentialId("2")
    }

    "falls back to the other credentials when the known-good credential fails" {
        val repository =
            FakeCameraRepository(listOf(camera.copy(workingCredentialId = CredentialId("2"))))
        val controller = FakeCameraController { _, credential, _ ->
            if (credential?.id == CredentialId("2")) {
                ConnectionAttemptResult.AuthenticationFailed
            } else {
                ConnectionAttemptResult.Success
            }
        }
        val useCase = ConnectCameraUseCase(
            repository,
            FakeCredentialStore(listOf(c1, c2)),
            controller,
        )

        val outcome = useCase.connect(camera.id)

        outcome shouldBe ConnectOutcome.Connected(CredentialId("1"))
        controller.connectCalls.map { it.credential?.id } shouldBe listOf(
            CredentialId("2"),
            CredentialId("1")
        )
        repository.persistedWorkingCredential(camera.id) shouldBe CredentialId("1")
    }

    "reports authentication failure when no credential works" {
        val useCase = ConnectCameraUseCase(
            FakeCameraRepository(listOf(camera)),
            FakeCredentialStore(listOf(c1, c2)),
            FakeCameraController { _, _, _ -> ConnectionAttemptResult.AuthenticationFailed },
        )

        useCase.connect(camera.id) shouldBe ConnectOutcome.AuthenticationFailed
    }

    "reports no credentials when none are configured" {
        val useCase = ConnectCameraUseCase(
            FakeCameraRepository(listOf(camera)),
            FakeCredentialStore(),
            FakeCameraController(),
        )

        useCase.connect(camera.id) shouldBe ConnectOutcome.NoCredentials
    }

    "reports a connection failure and remembers no credential" {
        val repository = FakeCameraRepository(listOf(camera))
        val controller = FakeCameraController { _, _, _ ->
            ConnectionAttemptResult.ConnectionFailed("unreachable")
        }
        val useCase = ConnectCameraUseCase(
            repository,
            FakeCredentialStore(listOf(c1, c2)),
            controller,
        )

        val outcome = useCase.connect(camera.id)

        outcome shouldBe ConnectOutcome.ConnectionFailed("unreachable")
        controller.connectCalls.map { it.credential?.id } shouldBe listOf(CredentialId("1"))
        repository.persistedWorkingCredential(camera.id) shouldBe null
    }

    "connects an open camera with no credential" {
        val open = camera.copy(auth = CameraAuth.Open)
        val controller = FakeCameraController()
        val useCase = ConnectCameraUseCase(
            FakeCameraRepository(listOf(open)),
            FakeCredentialStore(),
            controller,
        )

        val outcome = useCase.connect(open.id)

        outcome shouldBe ConnectOutcome.Connected(null)
        controller.connectCalls.map { it.credential } shouldBe listOf(null)
    }

    "fails to connect a camera that has no resolved streams" {
        val noStreams = camera.copy(streams = emptyList())
        val useCase = ConnectCameraUseCase(
            FakeCameraRepository(listOf(noStreams)),
            FakeCredentialStore(listOf(c1)),
            FakeCameraController(),
        )

        useCase.connect(noStreams.id) shouldBe ConnectOutcome.ConnectionFailed("no stream uri")
    }
})
