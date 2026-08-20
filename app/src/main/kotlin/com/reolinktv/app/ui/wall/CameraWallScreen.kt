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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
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
import com.reolinktv.core.domain.model.CameraId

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
                state.cameras.isEmpty() -> EmptyState(state.isDiscovering)

                state.cameras.size == 1 -> {
                    val tile = state.cameras.first()
                    val id = tile.record.id
                    LaunchedEffect(id) { focusedId = id }
                    CameraTile(
                        tile = tile,
                        player = viewModel.playerFor(id),
                        isFocused = true,
                        muted = muted,
                        onFocused = { focusedId = id },
                        onClick = { if (focusedId == id) muted = !muted else { focusedId = id; muted = false } },
                    )
                }

                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(state.cameras, key = { it.record.id.value }) { tile ->
                            val id = tile.record.id
                            CameraTile(
                                tile = tile,
                                player = viewModel.playerFor(id),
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
                                modifier = Modifier.aspectRatio(16f / 9f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WallHeader(onOpenSettings: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.app_name),
            color = Color.White,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.weight(1f),
        )
        SettingsButton(onClick = onOpenSettings)
    }
}

@Composable
private fun SettingsButton(onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .onFocusChanged { focused = it.isFocused }
            .clickable(onClick = onClick)
            .border(
                width = if (focused) 2.dp else 0.dp,
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(8.dp),
            )
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.settings),
            color = if (focused) MaterialTheme.colorScheme.primary else Color.White,
            style = MaterialTheme.typography.titleMedium,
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
    modifier: Modifier = Modifier,
) {
    val status = tileStatus(tile)
    val currentOnClick by rememberUpdatedState(onClick)
    Column(
        modifier = modifier
            .onFocusChanged { if (it.isFocused) onFocused() }
            .clickable(onClick = onClick)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF111315))
            .border(
                width = 3.dp,
                color = if (isFocused) MaterialTheme.colorScheme.primary else Color.Transparent,
                shape = RoundedCornerShape(8.dp),
            ),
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
            } else {
                StatusPlaceholder(tile, status)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF111315))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = tile.record.displayName,
                color = Color.White,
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
private fun StatusPlaceholder(tile: CameraTileState, status: TileStatus) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (status == TileStatus.CONNECTING) {
            CircularProgressIndicator(
                modifier = Modifier.size(32.dp),
                color = MaterialTheme.colorScheme.primary,
            )
        } else {
            Text(
                text = statusText(status),
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
            )
            if (status == TileStatus.AUTH_FAILED) {
                Text(
                    text = stringResource(R.string.camera_check_credentials),
                    color = Color(0xFFB0B3B8),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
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
private fun EmptyState(isDiscovering: Boolean) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (isDiscovering) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            Text(
                text = stringResource(R.string.finding_cameras),
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 16.dp),
            )
        } else {
            Text(
                text = stringResource(R.string.no_cameras),
                color = Color.White,
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = stringResource(R.string.no_cameras_hint),
                color = Color(0xFFB0B3B8),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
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
