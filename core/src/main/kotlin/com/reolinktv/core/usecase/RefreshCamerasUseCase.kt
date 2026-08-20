package com.reolinktv.core.usecase

import com.reolinktv.core.domain.reconcile.CameraReconciler
import com.reolinktv.core.domain.reconcile.ReconciliationResult
import com.reolinktv.core.ports.CameraDiscoveryPort
import com.reolinktv.core.ports.CameraRepository
import com.reolinktv.core.ports.Clock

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
        val result = CameraReconciler.reconcile(persisted, discovered, clock.now())
        repository.save(result.records)
        return result
    }
}
