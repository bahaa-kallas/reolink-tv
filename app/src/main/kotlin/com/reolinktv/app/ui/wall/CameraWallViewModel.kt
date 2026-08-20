package com.reolinktv.app.ui.wall

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reolinktv.adapter.video.ReolinkRtspConnectionAdapter
import com.reolinktv.core.domain.model.CameraId
import com.reolinktv.core.domain.model.CameraPresence
import com.reolinktv.core.domain.model.CameraRecord
import com.reolinktv.core.domain.model.ConnectionStatus
import com.reolinktv.core.ports.CameraRepository
import com.reolinktv.core.ports.Logger
import com.reolinktv.core.usecase.ConnectCameraUseCase
import com.reolinktv.core.usecase.ConnectOutcome
import com.reolinktv.core.usecase.RefreshCamerasUseCase
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Duration.Companion.minutes

data class CameraTileState(
    val record: CameraRecord,
    val connection: ConnectionStatus = ConnectionStatus.Disconnected,
)

enum class TileStatus { CONNECTED, CONNECTING, OFFLINE, AUTH_FAILED, CONNECTION_FAILED, DISCOVERED }

data class CameraWallUiState(
    val cameras: List<CameraTileState> = emptyList(),
    val isDiscovering: Boolean = false,
)

fun tileStatus(tile: CameraTileState): TileStatus = when (tile.connection) {
    ConnectionStatus.Connected -> TileStatus.CONNECTED
    ConnectionStatus.Connecting -> TileStatus.CONNECTING
    ConnectionStatus.AuthenticationFailed -> TileStatus.AUTH_FAILED
    ConnectionStatus.ConnectionFailed -> TileStatus.CONNECTION_FAILED
    ConnectionStatus.Disconnected -> when (tile.record.presence) {
        CameraPresence.Offline -> TileStatus.OFFLINE
        is CameraPresence.Online -> TileStatus.DISCOVERED
    }
}

class CameraWallViewModel(
    private val repository: CameraRepository,
    private val refreshUseCase: RefreshCamerasUseCase,
    private val connectUseCase: ConnectCameraUseCase,
    private val connection: ReolinkRtspConnectionAdapter,
    private val logger: Logger,
) : ViewModel() {

    private val _cameras = MutableStateFlow<List<CameraRecord>>(emptyList())
    private val _connectionStates = MutableStateFlow<Map<CameraId, ConnectionStatus>>(emptyMap())
    private val _isDiscovering = MutableStateFlow(false)
    private val stateMutex = Mutex()

    val uiState: StateFlow<CameraWallUiState> =
        combine(_cameras, _connectionStates, _isDiscovering) { cameras, conns, discovering ->
            CameraWallUiState(
                cameras = cameras.map { CameraTileState(it, conns[it.id] ?: ConnectionStatus.Disconnected) },
                isDiscovering = discovering,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CameraWallUiState())

    init {
        connection.setStateListener { id, state ->
            _connectionStates.update { it + (id to state) }
        }
        start()
    }

    fun playerFor(cameraId: CameraId) = connection.playerFor(cameraId)

    fun setAudioFocus(focusedId: CameraId?, muted: Boolean) {
        _cameras.value.forEach { camera ->
            connection.playerFor(camera.id)?.volume = if (camera.id == focusedId && !muted) 1f else 0f
        }
    }

    fun rediscover() {
        viewModelScope.launch { refreshAndReconcile() }
    }

    private fun start() {
        viewModelScope.launch {
            stateMutex.withLock {
                _cameras.value = repository.load()
                logger.info(TAG, "loaded ${_cameras.value.size} cached camera(s)")
            }
            refreshAndReconcile()
            connectAll()
        }
        viewModelScope.launch {
            while (isActive) {
                delay(DISCOVERY_INTERVAL)
                refreshAndReconcile()
                connectAll()
            }
        }
    }

    private suspend fun refreshAndReconcile() = stateMutex.withLock {
        _isDiscovering.value = true
        try {
            val result = refreshUseCase.run()
            _cameras.value = result.records
            result.events.forEach { logger.info(TAG, "reconcile: $it") }
        } finally {
            _isDiscovering.value = false
        }
    }

    private suspend fun connectAll() = stateMutex.withLock {
        _cameras.value
            .filter { it.presence is CameraPresence.Online && it.connection in CONNECTABLE }
            .forEach { connectInternal(it.id) }
    }

    private suspend fun connectInternal(cameraId: CameraId) {
        _cameras.update { list ->
            list.map { if (it.id == cameraId) it.copy(connection = ConnectionStatus.Connecting) else it }
        }
        when (val outcome = connectUseCase.connect(cameraId)) {
            is ConnectOutcome.Connected -> setConnection(cameraId, ConnectionStatus.Connected)
            ConnectOutcome.AuthenticationFailed, ConnectOutcome.NoCredentials -> {
                logger.warn(TAG, "authentication failed for $cameraId")
                setConnection(cameraId, ConnectionStatus.AuthenticationFailed)
            }
            is ConnectOutcome.ConnectionFailed -> {
                logger.warn(TAG, "connection failed for $cameraId: ${outcome.reason}")
                setConnection(cameraId, ConnectionStatus.ConnectionFailed)
            }
            ConnectOutcome.NotFound -> Unit
        }
    }

    private fun setConnection(cameraId: CameraId, connection: ConnectionStatus) {
        _cameras.update { list ->
            list.map { if (it.id == cameraId) it.copy(connection = connection) else it }
        }
    }

    private companion object {
        const val TAG = "CameraWall"
        val DISCOVERY_INTERVAL = 5.minutes
        val CONNECTABLE = setOf(
            ConnectionStatus.Disconnected,
            ConnectionStatus.AuthenticationFailed,
            ConnectionStatus.ConnectionFailed,
        )
    }
}
