package com.reolinktv.adapter.video

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.rtsp.RtspMediaSource
import com.reolinktv.adapter.video.player.VideoPlayerProvider
import com.reolinktv.core.camera.CameraController
import com.reolinktv.core.camera.model.CameraId
import com.reolinktv.core.camera.model.CameraRecord
import com.reolinktv.core.camera.model.ConnectionAttemptResult
import com.reolinktv.core.camera.model.StreamUrl
import com.reolinktv.core.credentials.CredentialPair
import com.reolinktv.core.logging.Logger
import com.reolinktv.core.reconcile.model.CameraPresence
import com.reolinktv.core.reconcile.model.ConnectionStatus
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * Media3/ExoPlayer RTSP connection adapter. Owns the players, RTSP URLs and
 * Media3 types — none of which leak into core.
 *
 * Authentication is verified by attempting the RTSP connection: a 401-type
 * failure is classified as [ConnectionAttemptResult.AuthenticationFailed].
 */
class ReolinkCameraAdapter(
    context: Context,
    private val logger: Logger,
    private val connectTimeout: Duration = 15.seconds,
) : CameraController, VideoPlayerProvider {

    private val appContext = context.applicationContext
    private val players = ConcurrentHashMap<CameraId, ExoPlayer>()
    private val credentials = ConcurrentHashMap<CameraId, CredentialPair?>()
    private val listeners = CopyOnWriteArrayList<(CameraId, ConnectionStatus) -> Unit>()

    override suspend fun connect(
        camera: CameraRecord,
        credential: CredentialPair?,
        stream: StreamUrl,
    ): ConnectionAttemptResult {
        val presence = camera.presence as? CameraPresence.Online
            ?: return ConnectionAttemptResult.ConnectionFailed("no known IP")

        logger.info(TAG, "connecting ${camera.id.value} at ${presence.ip} (${stream.label})")

        credentials[camera.id] = credential
        val player = players[camera.id] ?: createPlayer().also { players[camera.id] = it }
        notify(camera.id, ConnectionStatus.Connecting)

        return try {
            player.setMediaItem(
                MediaItem.fromUri(
                    RtspStreams.withCredentials(
                        stream.url,
                        credential
                    )
                )
            )
            player.prepare()
            player.playWhenReady = true

            when (val outcome = awaitOutcome(player, connectTimeout.inWholeMilliseconds)) {
                ConnectionAttemptResult.Success -> {
                    logger.info(TAG, "connected ${camera.id.value}")
                    notify(camera.id, ConnectionStatus.Connected)
                    outcome
                }
                ConnectionAttemptResult.AuthenticationFailed -> {
                    logger.warn(TAG, "authentication failed for ${camera.id.value}")
                    notify(camera.id, ConnectionStatus.AuthenticationFailed)
                    release(camera.id)
                    outcome
                }
                is ConnectionAttemptResult.ConnectionFailed -> {
                    logger.warn(TAG, "connection failed for ${camera.id.value}: ${outcome.reason}")
                    notify(camera.id, ConnectionStatus.ConnectionFailed)
                    release(camera.id)
                    outcome
                }
            }
        } catch (e: Exception) {
            logger.error(TAG, "exception while connecting ${camera.id.value}", e)
            notify(camera.id, ConnectionStatus.ConnectionFailed)
            release(camera.id)
            ConnectionAttemptResult.ConnectionFailed(e.message ?: e.javaClass.simpleName)
        }
    }

    override suspend fun switchStream(cameraId: CameraId, stream: StreamUrl) {
        val player = players[cameraId] ?: return
        logger.info(TAG, "switching ${cameraId.value} to ${stream.label}")
        player.setMediaItem(
            MediaItem.fromUri(
                RtspStreams.withCredentials(
                    stream.url,
                    credentials[cameraId]
                )
            )
        )
        player.prepare()
        player.playWhenReady = true
    }

    override suspend fun disconnect(cameraId: CameraId) {
        release(cameraId)
        notify(cameraId, ConnectionStatus.Disconnected)
    }

    override fun setStateListener(listener: (CameraId, ConnectionStatus) -> Unit) {
        listeners.add(listener)
    }

    @androidx.annotation.OptIn(markerClass = [UnstableApi::class])
    private fun createPlayer(): ExoPlayer =
        ExoPlayer.Builder(appContext)
            .setMediaSourceFactory(RtspMediaSource.Factory())
            .build()

    private fun release(cameraId: CameraId) {
        players.remove(cameraId)?.release()
    }

    private fun notify(cameraId: CameraId, state: ConnectionStatus) {
        listeners.forEach { it(cameraId, state) }
    }

    private suspend fun awaitOutcome(player: ExoPlayer, timeoutMs: Long): ConnectionAttemptResult {
        val deferred = CompletableDeferred<ConnectionAttemptResult>()
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                logger.debug(TAG, "playback state -> ${stateName(state)}")
                if (state == Player.STATE_READY) deferred.complete(ConnectionAttemptResult.Success)
            }

            override fun onPlayerError(error: PlaybackException) {
                logger.error(
                    TAG,
                    "player error code=${error.errorCode} (${error.errorCodeName}): ${error.message}",
                    error,
                )
                deferred.complete(classify(error))
            }
        }
        player.addListener(listener)
        try {
            return withTimeoutOrNull(timeoutMs.milliseconds) { deferred.await() }
                ?: ConnectionAttemptResult.ConnectionFailed(
                    "timeout after ${timeoutMs}ms (last state ${stateName(player.playbackState)})",
                )
        } finally {
            player.removeListener(listener)
        }
    }

    private fun stateName(state: Int): String = when (state) {
        Player.STATE_IDLE -> "IDLE"
        Player.STATE_BUFFERING -> "BUFFERING"
        Player.STATE_READY -> "READY"
        Player.STATE_ENDED -> "ENDED"
        else -> "UNKNOWN($state)"
    }

    private fun classify(error: PlaybackException): ConnectionAttemptResult {
        val codeName = error.errorCodeName
        val message = error.message ?: ""
        val causeText = error.cause?.toString() ?: ""
        val summary = listOf(codeName, message, causeText)
            .filter { it.isNotBlank() }
            .joinToString(" | ")
        val auth = AUTH_HINT.containsMatchIn("$codeName $message $causeText")
        return if (auth) {
            ConnectionAttemptResult.AuthenticationFailed
        } else {
            ConnectionAttemptResult.ConnectionFailed(summary.ifBlank { "player error code ${error.errorCode}" })
        }
    }

    // TODO remove !!
    override fun getPlayer(cameraId: CameraId): Player = players[cameraId]!!

    private companion object {
        const val TAG = "ReolinkVideo"
        val AUTH_HINT = Regex("401|403|unauthorized|authorization|authentication|forbidden", RegexOption.IGNORE_CASE)
    }
}
