package com.reolinktv.app.ui.updates

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.reolinktv.app.R
import com.reolinktv.app.ui.components.InfoBanner
import com.reolinktv.app.ui.components.RadiusMedium
import com.reolinktv.app.ui.components.StatusBadge
import com.reolinktv.app.ui.components.TvButton
import com.reolinktv.app.ui.components.TvContentMaxWidth
import com.reolinktv.app.ui.components.TvScreen
import com.reolinktv.app.ui.theme.ErrRed
import com.reolinktv.app.ui.theme.OkGreen
import com.reolinktv.app.ui.theme.WarnAmber
import com.reolinktv.core.update.model.ReleaseInfo

@Composable
fun UpdatesScreen(
    viewModel: UpdatesViewModel,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val state by viewModel.state.collectAsStateWithLifecycle()

    TvScreen(title = stringResource(R.string.updates), onBack = onBack) {
        LazyColumn(
            modifier = Modifier
                .fillMaxHeight()
                .widthIn(max = TvContentMaxWidth)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 8.dp,
                bottom = 40.dp,
            ),
        ) {
            item(key = "current-version") {
                VersionCard(currentVersion = state.currentVersion)
            }

            item(key = "internet-hint") {
                InfoBanner(
                    text = stringResource(R.string.updates_requires_internet),
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }

            item(key = "check") {
                TvButton(
                    text = stringResource(R.string.check_for_updates),
                    icon = Icons.Rounded.Refresh,
                    enabled = when (state.status) {
                        UpdateStatus.Failed,
                        UpdateStatus.Idle,
                        UpdateStatus.UpdateAvailable,
                        UpdateStatus.UpToDate -> true

                        UpdateStatus.Checking,
                        UpdateStatus.Downloading,
                        UpdateStatus.Installing -> false
                    },
                    onClick = viewModel::check,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }

            when (state.status) {
                UpdateStatus.Checking -> item(key = "checking") {
                    CheckingRow(modifier = Modifier.padding(vertical = 12.dp))
                }

                UpdateStatus.Downloading -> item(key = "downloading") {
                    DownloadingRow(
                        progress = state.progress,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                }

                UpdateStatus.UpdateAvailable -> {
                    item(key = "update-available") {
                        UpdateAvailableCard(
                            release = state.release,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    }
                    item(key = "install") {
                        TvButton(
                            text = stringResource(R.string.install_update),
                            icon = Icons.Rounded.Download,
                            onClick = viewModel::install,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    }
                }

                UpdateStatus.UpToDate -> item(key = "up-to-date") {
                    MessageBanner(
                        text = stringResource(R.string.up_to_date),
                        color = OkGreen,
                        icon = Icons.Rounded.CheckCircle,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }

                UpdateStatus.Installing -> item(key = "installing") {
                    MessageBanner(
                        text = stringResource(R.string.installing),
                        color = WarnAmber,
                        icon = Icons.Rounded.Info,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }

                UpdateStatus.Failed -> item(key = "failed") {
                    MessageBanner(
                        text = stringResource(errorText(state.error)),
                        color = ErrRed,
                        icon = Icons.Rounded.Error,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }

                UpdateStatus.Idle -> Unit
            }

            if (state.installPermissionRequired) {
                item(key = "install-permission") {
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        MessageBanner(
                            text = stringResource(R.string.install_permission_needed),
                            color = WarnAmber,
                            icon = Icons.Rounded.Info,
                        )
                        Spacer(Modifier.height(8.dp))
                        TvButton(
                            text = stringResource(R.string.open_settings),
                            icon = Icons.Rounded.Settings,
                            primary = false,
                            onClick = viewModel::openInstallSettings,
                        )
                    }
                }
            }
        }
    }
}

private fun errorText(error: UpdateError?): Int = when (error) {
    UpdateError.VerificationFailed -> R.string.verification_failed
    UpdateError.InvalidApk -> R.string.invalid_update
    else -> R.string.update_network_error
}

@Composable
private fun VersionCard(currentVersion: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(RadiusMedium))
            .background(
                MaterialTheme.colorScheme.surfaceContainer,
                RoundedCornerShape(RadiusMedium),
            )
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            imageVector = Icons.Rounded.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
        )
        Column {
            Text(
                text = stringResource(R.string.current_version),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = currentVersion,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun CheckingRow(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(24.dp),
            color = MaterialTheme.colorScheme.primary,
            strokeWidth = 3.dp,
        )
        Text(
            text = stringResource(R.string.checking_updates),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DownloadingRow(progress: Float?, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = stringResource(R.string.downloading_update),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        if (progress != null) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun UpdateAvailableCard(release: ReleaseInfo?, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(RadiusMedium))
            .background(OkGreen.copy(alpha = 0.10f), RoundedCornerShape(RadiusMedium))
            .border(
                width = 1.dp,
                color = OkGreen.copy(alpha = 0.45f),
                shape = RoundedCornerShape(RadiusMedium),
            )
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        StatusBadge(
            text = stringResource(R.string.update_available),
            color = OkGreen,
            icon = Icons.Rounded.CheckCircle,
        )
        if (release != null) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = release.tag,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (release.notes.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = release.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun MessageBanner(
    text: String,
    color: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(RadiusMedium))
            .background(color.copy(alpha = 0.12f), RoundedCornerShape(RadiusMedium))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
