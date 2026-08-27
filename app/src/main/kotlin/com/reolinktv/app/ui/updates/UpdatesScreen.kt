package com.reolinktv.app.ui.updates

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.reolinktv.app.R
import com.reolinktv.app.ui.components.InfoBanner
import com.reolinktv.app.ui.components.RadiusMedium
import com.reolinktv.app.ui.components.SectionLabel
import com.reolinktv.app.ui.components.StatusBadge
import com.reolinktv.app.ui.components.TvButton
import com.reolinktv.app.ui.components.TvContentMaxWidth
import com.reolinktv.app.ui.components.TvScreen
import com.reolinktv.app.ui.components.focusHighlight
import com.reolinktv.app.ui.theme.ErrRed
import com.reolinktv.app.ui.theme.OkGreen
import com.reolinktv.app.ui.theme.TextMuted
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
                    onClick = viewModel::check,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }

            when {
                state.isChecking -> item(key = "checking") {
                    CheckingRow(modifier = Modifier.padding(vertical = 12.dp))
                }

                state.checkError != null -> item(key = "check-error") {
                    MessageBanner(
                        text = "${stringResource(R.string.check_failed)}: ${state.checkError}",
                        color = ErrRed,
                        icon = Icons.Rounded.Error,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }

                state.updateAvailable && state.latestRelease != null -> {
                    val latest = state.latestRelease!!
                    item(key = "update-available") {
                        UpdateAvailableCard(
                            release = latest,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    }
                }

                else -> item(key = "up-to-date") {
                    MessageBanner(
                        text = stringResource(R.string.up_to_date),
                        color = OkGreen,
                        icon = Icons.Rounded.CheckCircle,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
            }

            item(key = "releases-header") {
                SectionLabel(stringResource(R.string.available_releases))
            }

            if (state.releases.isEmpty() && !state.isChecking) {
                item(key = "no-releases") {
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        Text(
                            text = stringResource(R.string.no_releases_found),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        if (state.checkError != null) {
                            Text(
                                text = stringResource(R.string.no_releases_hint),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }

            items(state.releases, key = { "release-${it.tag}" }) { release ->
                ReleaseCard(
                    release = release,
                    isInstalling = state.installingTag == release.tag,
                    progress = state.progress,
                    onInstall = { viewModel.install(release) },
                    modifier = Modifier.padding(vertical = 6.dp),
                )
            }

            state.installError?.let { error ->
                item(key = "install-error") {
                    MessageBanner(
                        text = "${stringResource(R.string.download_failed)}: $error",
                        color = ErrRed,
                        icon = Icons.Rounded.Error,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
            }
        }
    }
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
private fun UpdateAvailableCard(release: ReleaseInfo, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(RadiusMedium))
            .background(
                OkGreen.copy(alpha = 0.10f),
                RoundedCornerShape(RadiusMedium),
            )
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

@Composable
private fun ReleaseCard(
    release: ReleaseInfo,
    isInstalling: Boolean,
    progress: Float?,
    onInstall: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var focused by remember { mutableStateOf(false) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused }
            .clickable(enabled = !isInstalling, onClick = onInstall)
            .focusHighlight(focused = focused, cornerRadius = RadiusMedium, scale = 1.02f)
            .clip(RoundedCornerShape(RadiusMedium))
            .background(
                if (focused) MaterialTheme.colorScheme.surfaceContainerHigh
                else MaterialTheme.colorScheme.surfaceContainer,
            )
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = release.tag,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (release.prerelease) {
                        StatusBadge(text = "pre-release", color = WarnAmber)
                    }
                }
                if (release.notes.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = release.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.size(12.dp))
            if (isInstalling) {
                StatusBadge(
                    text = stringResource(R.string.installing),
                    color = TextMuted,
                    icon = Icons.Rounded.Download,
                )
            } else {
                StatusBadge(
                    text = stringResource(R.string.install),
                    color = MaterialTheme.colorScheme.primary,
                    icon = Icons.Rounded.Download,
                )
            }
        }
        if (isInstalling && progress != null) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
            )
        }
    }
}
