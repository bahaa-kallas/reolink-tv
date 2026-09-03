package com.reolinktv.app.ui.wall

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import androidx.media3.ui.PlayerView
import com.reolinktv.app.R
import com.reolinktv.app.ui.components.AppLogo
import com.reolinktv.app.ui.components.EmptyState
import com.reolinktv.app.ui.components.RadiusMedium
import com.reolinktv.app.ui.components.RadiusPill
import com.reolinktv.app.ui.components.StatusDot
import com.reolinktv.app.ui.components.TvButton
import com.reolinktv.app.ui.components.TvOverscan
import com.reolinktv.app.ui.components.focusHighlight
import com.reolinktv.app.ui.theme.ErrRed
import com.reolinktv.app.ui.theme.InfoCyan
import com.reolinktv.app.ui.theme.OkGreen
import com.reolinktv.app.ui.theme.TextMuted
import com.reolinktv.app.ui.theme.WarnAmber
import com.reolinktv.app.ui.wall.model.CameraTileState
import com.reolinktv.app.ui.wall.model.TileStatus
import com.reolinktv.core.camera.model.CameraId
import com.reolinktv.core.reconcile.model.CameraPresence
import com.reolinktv.core.reconcile.model.ConnectionStatus

@Composable
fun CameraWallScreen(
    viewModel: CameraWallViewModel,
    onOpenSettings: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var focusedId by remember { mutableStateOf<CameraId?>(null) }
    var muted by remember { mutableStateOf(false) }

    LaunchedEffect(focusedId, muted) {
        viewModel.setAudioFocus(focusedId, muted)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyUp && event.key == Key.Menu) {
                    onOpenSettings()
                    true
                } else {
                    false
                }
            },
    ) {
        WallHeader(onOpenSettings = onOpenSettings)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            when {
                state.cameras.isEmpty() -> WallEmptyState(state.isDiscovering)

                state.cameras.size == 1 -> {
                    val tile = state.cameras.first()
                    val id = tile.record.id
                    LaunchedEffect(id) { focusedId = id }
                    CameraTile(
                        tile = tile,
                        player = viewModel.getPlayer(id),
                        isFocused = true,
                        muted = muted,
                        onFocused = { focusedId = id },
                        onClick = {
                            if (focusedId == id) muted = !muted else {
                                focusedId = id
                                muted = false
                            }
                        },
                        onToggleQuality = { viewModel.toggleQuality(id) },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                horizontal = TvOverscan,
                                vertical = 12.dp,
                            ),
                    )
                }

                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = TvOverscan,
                            end = TvOverscan,
                            top = 12.dp,
                            bottom = 12.dp,
                        ),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        items(state.cameras, key = { it.record.id.value }) { tile ->
                            val id = tile.record.id
                            CameraTile(
                                tile = tile,
                                player = viewModel.getPlayer(id),
                                isFocused = focusedId == id,
                                muted = muted,
                                onFocused = { focusedId = id },
                                onClick = {
                                    if (focusedId == id) muted = !muted
                                    else {
                                        focusedId = id
                                        muted = false
                                    }
                                },
                                onToggleQuality = { viewModel.toggleQuality(id) },
                                modifier = Modifier.aspectRatio(16f / 9f),
                            )
                        }
                    }
                }
            }
        }

        if (state.cameras.isNotEmpty()) {
            WallFooter()
        }
    }
}

@Composable
private fun WallHeader(onOpenSettings: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = TvOverscan, vertical = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            AppLogo()
            Column {
                Text(
                    text = stringResource(R.string.app_name),
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = stringResource(R.string.app_tagline),
                    color = TextMuted,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
        TvButton(
            text = stringResource(R.string.settings),
            icon = Icons.Rounded.Settings,
            onClick = onOpenSettings,
            primary = false,
        )
    }
}

@Composable
private fun WallFooter() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = TvOverscan, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(
            text = stringResource(R.string.wall_hints),
            color = TextMuted,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

@Composable
private fun CameraTile(
    tile: CameraTileState,
    player: Player?,
    isFocused: Boolean,
    muted: Boolean,
    onFocused: () -> Unit,
    onClick: () -> Unit,
    onToggleQuality: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val status = tileStatus(tile)
    val currentOnClick by rememberUpdatedState(onClick)
    Column(
        modifier = modifier
            .onFocusChanged { if (it.isFocused) onFocused() }
            .clickable(onClick = onClick)
            .focusHighlight(
                focused = isFocused,
                cornerRadius = RadiusMedium,
                scale = 1.03f,
            )
            .clip(RoundedCornerShape(RadiusMedium))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            if (status == TileStatus.CONNECTED && player != null) {
                VideoSurface(player)
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .pointerInput(Unit) { detectTapGestures { currentOnClick() } },
                )
                TileStatusChip(
                    status = status,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                )
                if (muted && isFocused) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeOff,
                        contentDescription = stringResource(R.string.muted),
                        tint = Color.White,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .size(22.dp),
                    )
                }
                if (tile.record.streams.size > 1) {
                    QualityChip(
                        label = tile.record.streams.getOrNull(tile.selectedStreamIndex)?.label.orEmpty(),
                        onClick = onToggleQuality,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp),
                    )
                }
            } else {
                StatusPlaceholder(tile, status)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = tile.record.displayName,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (muted && isFocused) {
                Text(
                    text = stringResource(R.string.muted),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

@Composable
private fun TileStatusChip(status: TileStatus, modifier: Modifier = Modifier) {
    val (color, text) = tileStatusMeta(status)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(RadiusPill))
            .background(Color.Black.copy(alpha = 0.60f))
            .border(1.dp, color.copy(alpha = 0.55f), RoundedCornerShape(RadiusPill))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StatusDot(color = color, size = 8.dp)
        Text(
            text = text,
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

@Composable
private fun StatusPlaceholder(tile: CameraTileState, status: TileStatus) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(24.dp),
    ) {
        if (status == TileStatus.CONNECTING) {
            CircularProgressIndicator(
                modifier = Modifier.size(40.dp),
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 3.dp,
            )
        } else {
            Icon(
                imageVector = statusIcon(status),
                contentDescription = null,
                tint = tileStatusMeta(status).first,
                modifier = Modifier.size(40.dp),
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = statusText(status),
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
        )
        if (status == TileStatus.AUTH_FAILED) {
            Text(
                text = stringResource(R.string.camera_check_credentials),
                color = TextMuted,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun tileStatusMeta(status: TileStatus): Pair<Color, String> = when (status) {
    TileStatus.CONNECTED -> OkGreen to stringResource(R.string.camera_live)
    TileStatus.CONNECTING -> WarnAmber to stringResource(R.string.camera_connecting)
    TileStatus.OFFLINE -> TextMuted to stringResource(R.string.camera_offline)
    TileStatus.AUTH_FAILED -> ErrRed to stringResource(R.string.camera_authentication_failed)
    TileStatus.CONNECTION_FAILED -> ErrRed to stringResource(R.string.camera_connection_failed)
    TileStatus.DISCOVERED -> InfoCyan to stringResource(R.string.camera_discovered)
}

private fun statusIcon(status: TileStatus): ImageVector = when (status) {
    TileStatus.OFFLINE -> Icons.Rounded.Warning
    TileStatus.AUTH_FAILED -> Icons.Rounded.Lock
    TileStatus.CONNECTION_FAILED -> Icons.Rounded.Error
    TileStatus.DISCOVERED -> Icons.Rounded.Schedule
    TileStatus.CONNECTED, TileStatus.CONNECTING -> Icons.Rounded.Refresh
}

@Composable
private fun statusText(status: TileStatus): String = when (status) {
    TileStatus.OFFLINE -> stringResource(R.string.camera_offline)
    TileStatus.CONNECTING -> stringResource(R.string.camera_connecting)
    TileStatus.AUTH_FAILED -> stringResource(R.string.camera_authentication_failed)
    TileStatus.CONNECTION_FAILED -> stringResource(R.string.camera_connection_failed)
    TileStatus.DISCOVERED -> stringResource(R.string.camera_discovered)
    TileStatus.CONNECTED -> ""
}

@Composable
private fun WallEmptyState(isDiscovering: Boolean) {
    if (isDiscovering) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                strokeWidth = 3.dp,
                modifier = Modifier.size(44.dp),
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.finding_cameras),
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
            )
        }
    } else {
        EmptyState(
            icon = Icons.Rounded.Videocam,
            title = stringResource(R.string.no_cameras),
            subtitle = stringResource(R.string.no_cameras_hint),
        )
    }
}

@Composable
private fun VideoSurface(player: Player) {
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            PlayerView(ctx).apply {
                useController = false
                this.player = player
            }
        },
        update = { it.player = player },
    )
}

@Composable
private fun QualityChip(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(RadiusPill))
            .background(Color.Black.copy(alpha = 0.60f))
            .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(RadiusPill))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = label,
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}


private fun tileStatus(tile: CameraTileState): TileStatus = when (tile.connection) {
    ConnectionStatus.Connected -> TileStatus.CONNECTED
    ConnectionStatus.Connecting -> TileStatus.CONNECTING
    ConnectionStatus.AuthenticationFailed -> TileStatus.AUTH_FAILED
    ConnectionStatus.ConnectionFailed -> TileStatus.CONNECTION_FAILED
    ConnectionStatus.Disconnected -> when (tile.record.presence) {
        CameraPresence.Offline -> TileStatus.OFFLINE
        is CameraPresence.Online -> TileStatus.DISCOVERED
    }
}