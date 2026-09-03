package com.reolinktv.core.reconcile

import com.reolinktv.core.camera.FakeCameraDiscovery
import com.reolinktv.core.camera.FakeCameraRepository
import com.reolinktv.core.camera.model.CameraAuth
import com.reolinktv.core.camera.model.CameraId
import com.reolinktv.core.camera.model.CameraRecord
import com.reolinktv.core.camera.model.DiscoveredCamera
import com.reolinktv.core.camera.model.StreamUrl
import com.reolinktv.core.reconcile.model.CameraPresence
import com.reolinktv.core.reconcile.model.ConnectionStatus
import com.reolinktv.core.reconcile.model.ReconciliationEvent
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.shouldBe
import kotlin.time.Instant
import kotlin.time.TestTimeSource
import kotlin.time.asClock

private val now = Instant.fromEpochMilliseconds(1_000L)
private val clock = TestTimeSource().asClock(now)

class RefreshCamerasUseCaseSpec : StringSpec({

    "carries auth and resolved streams onto a newly added camera" {
        val discovered = DiscoveredCamera(
            id = CameraId("urn:device::src1"),
            displayName = "cam",
            model = null,
            macAddress = null,
            ip = "192.168.1.10",
            port = 1984,
            auth = CameraAuth.Open,
            streams = listOf(StreamUrl("Low", "rtsp://h/1")),
        )
        val repository = FakeCameraRepository()

        val result = RefreshCamerasUseCase(
            FakeCameraDiscovery(listOf(discovered)),
            repository,
            clock,
        ).run()

        val record = result.records.single()
        record.auth shouldBe CameraAuth.Open
        record.streams shouldBe listOf(StreamUrl("Low", "rtsp://h/1"))
        result.events shouldBe listOf(ReconciliationEvent.CameraAdded(record.id))
    }

    "replaces stale resolved streams when a camera is rediscovered" {
        val discovered = DiscoveredCamera(
            id = CameraId("urn:device::src1"),
            displayName = "cam",
            model = null,
            macAddress = null,
            ip = "192.168.1.10",
            port = 1984,
            auth = CameraAuth.Open,
            streams = listOf(StreamUrl("Low", "rtsp://h/new")),
        )
        val existing = CameraRecord(
            id = CameraId("urn:device::src1"),
            displayName = "cam",
            model = null,
            macAddress = null,
            presence = CameraPresence.Online("192.168.1.2", 9000, now),
            connection = ConnectionStatus.Disconnected,
            workingCredentialId = null,
            auth = CameraAuth.Open,
            streams = listOf(StreamUrl("Low", "rtsp://h/old")),
        )
        val repository = FakeCameraRepository(listOf(existing))

        val result = RefreshCamerasUseCase(
            FakeCameraDiscovery(listOf(discovered)),
            repository,
            clock,
        ).run()

        result.records.single().streams shouldBe listOf(StreamUrl("Low", "rtsp://h/new"))
    }

    "keeps a camera that is not discovered persisted but offline" {
        val reolink = CameraRecord(
            id = CameraId("9527000AAAAAAAA"),
            displayName = "Front Door",
            model = null,
            macAddress = null,
            presence = CameraPresence.Online("192.168.1.10", 9000, now),
            connection = ConnectionStatus.Connected,
            workingCredentialId = null,
            auth = CameraAuth.CredentialsRequired,
        )
        val repository = FakeCameraRepository(listOf(reolink))

        val result = RefreshCamerasUseCase(
            FakeCameraDiscovery(),
            repository,
            clock,
        ).run()

        val record = result.records.single()
        record.presence shouldBe CameraPresence.Offline
        record.auth shouldBe CameraAuth.CredentialsRequired
    }
})
