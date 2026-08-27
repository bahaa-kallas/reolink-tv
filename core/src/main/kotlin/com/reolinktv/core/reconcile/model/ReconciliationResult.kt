package com.reolinktv.core.reconcile.model

import com.reolinktv.core.camera.model.CameraRecord

data class ReconciliationResult(
    val records: List<CameraRecord>,
    val events: List<ReconciliationEvent>,
)