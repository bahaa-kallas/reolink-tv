package com.reolinktv.app.ui.wall

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reolinktv.adapter.persistence.settings.AndroidDiscoveryProtocolStore
import com.reolinktv.adapter.persistence.settings.DiscoveryProtocol
import com.reolinktv.adapter.video.player.VideoPlayerProvider
import com.reolinktv.app.ui.wall.model.CameraTileState
import com.reolinktv.core.camera.CameraController
import com.reolinktv.core.camera.CameraRepository
import com.reolinktv.core.camera.ConnectCameraUseCase
import com.reolinktv.core.camera.ConnectOutcome
import com.reolinktv.core.camera.model.CameraAuth
import com.reolinktv.core.camera.model.CameraId
import com.reolinktv.core.camera.model.CameraRecord
import com.reolinktv.core.logging.Logger
import com.reolinktv.core.reconcile.RefreshCamerasUseCase
import com.reolinktv.core.reconcile.model.CameraPresence
import com.reolinktv.core.reconcile.model.ConnectionStatus
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Duration.Companion.minutes

data class CameraWallUiState(
    val cameras: List<CameraTileState> = emptyList(),
    val isDiscovering: Boolean = false,
)

class CameraWallViewModel(
    private val repository: CameraRepository,
    private val refreshUseCase: RefreshCamerasUseCase,
    private val connectUseCase: ConnectCameraUseCase,
    private val cameraController: CameraController,
    private val videoPlayerProvider: VideoPlayerProvider,
    private val protocolStore: AndroidDiscoveryProtocolStore,
    private val logger: Logger,
) : ViewModel() {

    private val _cameras = MutableStateFlow<List<CameraRecord>>(emptyList())
    private val _connectionStates = MutableStateFlow<Map<CameraId, ConnectionStatus>>(emptyMap())
    private val _isDiscovering = MutableStateFlow(false)
    private val _activeProtocol = MutableStateFlow(DiscoveryProtocol.REOLINK)
    private val _selectedStreamIndex = MutableStateFlow<Map<CameraId, Int>>(emptyMap())
    private val stateMutex = Mutex()

    val uiState: StateFlow<CameraWallUiState> =
        combine(
            _cameras,
            _connectionStates,
            _isDiscovering,
            _activeProtocol,
            _selectedStreamIndex,
        ) { cameras, conns, discovering, protocol, selected ->
            CameraWallUiState(
                cameras = cameras
                    .filter { it.auth.matches(protocol) }
                    .map {
                        CameraTileState(
                            record = it,
                            connection = conns[it.id] ?: ConnectionStatus.Disconnected,
                            selectedStreamIndex = selected[it.id] ?: 0,
                        )
                    },
                isDiscovering = discovering,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), CameraWallUiState())

    init {
        cameraController.setStateListener { id, state ->
            _connectionStates.update { it + (id to state) }
        }
        viewModelScope.launch {
            protocolStore.protocol.collect { _activeProtocol.value = it }
        }
        start()
    }

    fun getPlayer(cameraId: CameraId) = videoPlayerProvider.getPlayer(cameraId)

    fun setAudioFocus(focusedId: CameraId?, muted: Boolean) {
        _cameras.value.forEach { camera ->
            videoPlayerProvider.getPlayer(camera.id).volume =
                if (camera.id == focusedId && !muted) 1f else 0f
        }
    }

    fun toggleQuality(cameraId: CameraId) {
        val streams = _cameras.value.firstOrNull { it.id == cameraId }?.streams ?: return
        if (streams.size <= 1) return
        val current = _selectedStreamIndex.value[cameraId] ?: 0
        val next = (current + 1) % streams.size
        viewModelScope.launch {
            cameraController.switchStream(cameraId, streams[next])
            _selectedStreamIndex.update { it + (cameraId to next) }
        }
    }

    fun rediscover() {
        viewModelScope.launch { refreshAndReconcile() }
    }

    private fun start() {
        viewModelScope.launch {
            stateMutex.withLock {
                _cameras.value = repository.load()
                _activeProtocol.value = protocolStore.get()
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
            _activeProtocol.value = protocolStore.get()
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
            is ConnectOutcome.Connected -> {
                setConnection(cameraId, ConnectionStatus.Connected)
                _selectedStreamIndex.update { it + (cameraId to 0) }
            }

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

/** Which cameras the active discovery protocol should show on the wall. */
private fun CameraAuth.matches(protocol: DiscoveryProtocol): Boolean = when (protocol) {
    DiscoveryProtocol.REOLINK -> this is CameraAuth.CredentialsRequired
    DiscoveryProtocol.ONVIF -> this is CameraAuth.Open
}
