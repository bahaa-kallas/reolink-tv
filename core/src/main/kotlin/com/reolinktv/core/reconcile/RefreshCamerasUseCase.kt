package com.reolinktv.core.reconcile

import com.reolinktv.core.camera.CameraDiscoveryPort
import com.reolinktv.core.camera.CameraRepository
import com.reolinktv.core.camera.model.CameraId
import com.reolinktv.core.camera.model.CameraRecord
import com.reolinktv.core.camera.model.DiscoveredCamera
import com.reolinktv.core.reconcile.model.CameraPresence
import com.reolinktv.core.reconcile.model.ConnectionStatus
import com.reolinktv.core.reconcile.model.ReconciliationEvent
import com.reolinktv.core.reconcile.model.ReconciliationResult
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Runs a discovery round, reconciles the result against persisted cameras and
 * persists the reconciled state. Persisted cameras are never deleted because a
 * discovery round found nothing — they are marked OFFLINE instead.
 */
class RefreshCamerasUseCase(
    private val discovery: CameraDiscoveryPort,
    private val repository: CameraRepository,
    private val clock: Clock,
) {
    suspend fun run(): ReconciliationResult {
        val discovered = discovery.discover()
        val persisted = repository.load()
        val result = reconcile(persisted, discovered, clock.now())
        repository.save(result.records)
        return result
    }

    /**
     * Pure reconciliation of persisted camera records against a fresh discovery
     * result. Keyed by stable identity (UID), never IP.
     *
     * Rules:
     *  - discovered UID matches persisted UID  -> update IP/port/lastSeen, keep record
     *  - discovered UID is new                 -> create record
     *  - persisted UID not discovered           -> mark OFFLINE, KEEP record
     *  - duplicate discovery result             -> ignored
     */
    private fun reconcile(
        persisted: List<CameraRecord>,
        discovered: List<DiscoveredCamera>,
        now: Instant,
    ): ReconciliationResult {
        val events = mutableListOf<ReconciliationEvent>()
        val records = LinkedHashMap<CameraId, CameraRecord>()
        persisted.forEach { records[it.id] = it }

        val discoveredIds = mutableSetOf<CameraId>()

        for (camera in discovered) {
            if (!discoveredIds.add(camera.id)) {
                events += ReconciliationEvent.DuplicateDiscoveryIgnored(camera.id)
                continue
            }

            val existing = records[camera.id]
            if (existing == null) {
                records[camera.id] = newRecord(camera, now)
                events += ReconciliationEvent.CameraAdded(camera.id)
                continue
            }

            val wasOffline = existing.presence is CameraPresence.Offline
            if (wasOffline) {
                records[camera.id] = existing.copy(
                    displayName = camera.displayName.ifBlank { existing.displayName },
                    model = camera.model ?: existing.model,
                    macAddress = camera.macAddress ?: existing.macAddress,
                    presence = CameraPresence.Online(camera.ip, camera.port, now),
                    auth = camera.auth,
                    streams = camera.streams,
                )
                events += ReconciliationEvent.CameraReturnedOnline(camera.id)
                continue
            }

            val oldIp = (existing.presence as? CameraPresence.Online)?.ip
            val ipChanged = oldIp != camera.ip
            if (ipChanged) {
                events += ReconciliationEvent.CameraIpChanged(camera.id, oldIp, camera.ip)
            }

            records[camera.id] = existing.copy(
                displayName = camera.displayName.ifBlank { existing.displayName },
                model = camera.model ?: existing.model,
                macAddress = camera.macAddress ?: existing.macAddress,
                presence = CameraPresence.Online(camera.ip, camera.port, now),
                auth = camera.auth,
                streams = camera.streams,
            )
        }

        for ((id, record) in records) {
            if (id !in discoveredIds && record.presence !is CameraPresence.Offline) {
                records[id] = record.copy(
                    presence = CameraPresence.Offline,
                    connection = ConnectionStatus.Disconnected,
                )
                events += ReconciliationEvent.CameraMarkedOffline(id)
            }
        }

        return ReconciliationResult(records.values.toList(), events)
    }

    private fun newRecord(camera: DiscoveredCamera, now: Instant): CameraRecord =
        CameraRecord(
            id = camera.id,
            displayName = camera.displayName,
            model = camera.model,
            macAddress = camera.macAddress,
            presence = CameraPresence.Online(camera.ip, camera.port, now),
            connection = ConnectionStatus.Disconnected,
            workingCredentialId = null,
            auth = camera.auth,
            streams = camera.streams,
        )
}