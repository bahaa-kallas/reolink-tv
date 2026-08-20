package com.reolinktv.core.domain.reconcile

import com.reolinktv.core.domain.model.CameraId
import com.reolinktv.core.domain.model.CameraPresence
import com.reolinktv.core.domain.model.CameraRecord
import com.reolinktv.core.domain.model.ConnectionStatus
import com.reolinktv.core.domain.model.DiscoveredCamera
import kotlin.time.Instant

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
object CameraReconciler {

    fun reconcile(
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
        )
}
