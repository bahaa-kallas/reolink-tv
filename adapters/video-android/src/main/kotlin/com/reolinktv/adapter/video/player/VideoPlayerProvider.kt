package com.reolinktv.adapter.video.player

import androidx.media3.common.Player
import com.reolinktv.core.camera.model.CameraId

interface VideoPlayerProvider {

    fun getPlayer(cameraId: CameraId): Player
}