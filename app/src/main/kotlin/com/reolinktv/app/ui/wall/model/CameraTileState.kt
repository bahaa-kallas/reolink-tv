package com.reolinktv.app.ui.wall.model

import com.reolinktv.core.camera.model.CameraRecord
import com.reolinktv.core.reconcile.model.ConnectionStatus

data class CameraTileState(
    val record: CameraRecord,
    val connection: ConnectionStatus = ConnectionStatus.Disconnected,
    val selectedStreamIndex: Int = 0,
)
