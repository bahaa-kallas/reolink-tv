package com.reolinktv.core.domain.reconcile

import com.reolinktv.core.domain.model.CameraId
import com.reolinktv.core.domain.model.CameraPresence
import com.reolinktv.core.domain.model.CameraRecord
import com.reolinktv.core.domain.model.ConnectionStatus
import com.reolinktv.core.domain.model.DiscoveredCamera
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.comparables.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotBeBlank
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlin.time.Instant

private val uidA = CameraId("9527000AAAAAAAA")
private val uidB = CameraId("9527000BBBBBBBB")

class CameraReconcilerSpec : StringSpec({

    "adds a newly discovered camera online" {
        val result = reconcile(emptyList(), listOf(discovered(uidA, "192.168.1.10")), now(1000))

        result.records shouldHaveSize 1
        result.records.first().id shouldBe uidA
        result.records.first().presence.shouldBeInstanceOf<CameraPresence.Online>().ip shouldBe "192.168.1.10"
        result.records.first().connection shouldBe ConnectionStatus.Disconnected
        result.events shouldContain ReconciliationEvent.CameraAdded(uidA)
    }

    "updates the ip of a known camera instead of creating a duplicate" {
        val result = reconcile(
            listOf(record(uidA, ip = "192.168.1.10")),
            listOf(discovered(uidA, "192.168.1.27")),
            now(2000),
        )

        result.records shouldHaveSize 1
        val online = result.records.first().presence.shouldBeInstanceOf<CameraPresence.Online>()
        online.ip shouldBe "192.168.1.27"
        online.lastSeen shouldBe now(2000)
        result.events shouldContain ReconciliationEvent.CameraIpChanged(uidA, "192.168.1.10", "192.168.1.27")
    }

    "keeps cameras that were not discovered but marks them offline" {
        val result = reconcile(listOf(record(uidA), record(uidB)), emptyList(), now(1000))

        result.records shouldHaveSize 2
        result.records.forEach { it.presence shouldBe CameraPresence.Offline }
    }

    "brings an offline camera back online when rediscovered" {
        val result = reconcile(
            listOf(record(uidA, presence = CameraPresence.Offline)),
            listOf(discovered(uidA, "192.168.1.10")),
            now(1000),
        )

        result.records.first().presence.shouldBeInstanceOf<CameraPresence.Online>()
        result.events shouldContain ReconciliationEvent.CameraReturnedOnline(uidA)
    }

    "ignores duplicate discovery results" {
        val result = reconcile(
            emptyList(),
            listOf(discovered(uidA, "192.168.1.10"), discovered(uidA, "192.168.1.10")),
            now(1000),
        )

        result.records shouldHaveSize 1
        result.events shouldContain ReconciliationEvent.DuplicateDiscoveryIgnored(uidA)
    }

    "keeps a connected camera connected when it is rediscovered" {
        val result = reconcile(
            listOf(record(uidA, connection = ConnectionStatus.Connected)),
            listOf(discovered(uidA, "192.168.1.10")),
            now(1000),
        )

        result.records.first().connection shouldBe ConnectionStatus.Connected
        result.records.first().presence.shouldBeInstanceOf<CameraPresence.Online>()
    }

    "disconnects a camera when it disappears from the network" {
        val result = reconcile(
            listOf(record(uidA, connection = ConnectionStatus.Connected)),
            emptyList(),
            now(1000),
        )

        result.records.first().presence shouldBe CameraPresence.Offline
        result.records.first().connection shouldBe ConnectionStatus.Disconnected
    }

    "prefers the discovered name and keeps the persisted model when missing" {
        val result = reconcile(
            listOf(record(uidA, name = "Front Door", model = "RLC-520A")),
            listOf(discovered(uidA, "192.168.1.10", name = "Back Door", model = null)),
            now(1000),
        )

        result.records.first().displayName shouldBe "Back Door"
        result.records.first().model shouldBe "RLC-520A"
    }

    "keeps the persisted name when the discovered name is blank" {
        val result = reconcile(
            listOf(record(uidA, name = "Front Door")),
            listOf(discovered(uidA, "192.168.1.10", name = "")),
            now(1000),
        )

        result.records.first().displayName shouldBe "Front Door"
    }

    "always gives an online camera an ip and port" {
        val result = reconcile(emptyList(), listOf(discovered(uidA, "192.168.1.10")), now(1000))

        val online = result.records.first().presence.shouldBeInstanceOf<CameraPresence.Online>()
        online.ip.shouldNotBeBlank()
        online.port shouldBeGreaterThan 0
    }
})

private fun record(
    id: CameraId,
    ip: String = "192.168.1.10",
    name: String = "cam",
    model: String? = null,
    presence: CameraPresence = CameraPresence.Online("192.168.1.10", 9000, now(0)),
    connection: ConnectionStatus = ConnectionStatus.Disconnected,
) = CameraRecord(
    id = id,
    displayName = name,
    model = model,
    macAddress = null,
    presence = presence,
    connection = connection,
    workingCredentialId = null,
)

private fun discovered(
    id: CameraId,
    ip: String,
    name: String = "cam",
    model: String? = null,
) = DiscoveredCamera(
    id = id,
    displayName = name,
    model = model,
    macAddress = null,
    ip = ip,
    port = 9000,
)

private fun reconcile(
    persisted: List<CameraRecord>,
    discovered: List<DiscoveredCamera>,
    now: Instant,
) = CameraReconciler.reconcile(persisted, discovered, now)

private fun now(millis: Long): Instant = Instant.fromEpochMilliseconds(millis)
