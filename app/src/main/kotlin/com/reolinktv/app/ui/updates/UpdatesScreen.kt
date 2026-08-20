package com.reolinktv.app.ui.updates

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.reolinktv.app.R
import com.reolinktv.core.domain.model.ReleaseInfo

@Composable
fun UpdatesScreen(
    viewModel: UpdatesViewModel,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0B0C)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.updates),
                color = Color.White,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f),
            )
            FocusableText(text = stringResource(R.string.back), onClick = onBack)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            item(key = "current-version") {
                Text(
                    text = "${stringResource(R.string.current_version)}: ${state.currentVersion}",
                    color = Color(0xFFB0B3B8),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
                )
            }

            item(key = "internet-hint") {
                Row(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Text(
                        text = "ⓘ",
                        color = Color(0xFFB0B3B8),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(end = 8.dp),
                    )
                    Text(
                        text = stringResource(R.string.updates_requires_internet),
                        color = Color(0xFFB0B3B8),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            item(key = "check") {
                FocusableRow(
                    onClick = viewModel::check,
                    content = {
                        Text(
                            text = stringResource(R.string.check_for_updates),
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    },
                )
            }

            when {
                state.isChecking -> item(key = "checking") {
                    Text(
                        text = stringResource(R.string.checking_updates),
                        color = Color(0xFFB0B3B8),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                    )
                }

                state.checkError != null -> item(key = "check-error") {
                    Text(
                        text = "${stringResource(R.string.check_failed)}: ${state.checkError}",
                        color = Color(0xFFEF5350),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                    )
                }

                state.updateAvailable && state.latestRelease != null -> {
                    val latestRelease = state.latestRelease!!
                    item(key = "update-available") {
                        Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
                            Text(
                                text = "${stringResource(R.string.update_available)}: ${latestRelease.tag}",
                                color = Color(0xFF81C784),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            if (latestRelease.notes.isNotBlank()) {
                                Text(
                                    text = latestRelease.notes,
                                    color = Color(0xFFB0B3B8),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                }

                else -> item(key = "up-to-date") {
                    Text(
                        text = stringResource(R.string.up_to_date),
                        color = Color(0xFF81C784),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                    )
                }
            }

            item(key = "releases-header") {
                Text(
                    text = stringResource(R.string.available_releases),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFFB0B3B8),
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                )
            }

            if (state.releases.isEmpty() && !state.isChecking) {
                item(key = "no-releases") {
                    Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
                        Text(
                            text = stringResource(R.string.no_releases_found),
                            color = Color(0xFFB0B3B8),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        if (state.checkError != null) {
                            Text(
                                text = stringResource(R.string.no_releases_hint),
                                color = Color(0xFFB0B3B8),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }

            items(state.releases, key = { "release-${it.tag}" }) { release ->
                ReleaseRow(
                    release = release,
                    isInstalling = state.installingTag == release.tag,
                    progress = state.progress,
                    onInstall = { viewModel.install(release) },
                )
            }

            state.installError?.let { error ->
                item(key = "install-error") {
                    Text(
                        text = "${stringResource(R.string.download_failed)}: $error",
                        color = Color(0xFFEF5350),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ReleaseRow(
    release: ReleaseInfo,
    isInstalling: Boolean,
    progress: Float?,
    onInstall: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused }
            .border(
                width = if (focused) 2.dp else 0.dp,
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(8.dp),
            )
            .padding(horizontal = 24.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = release.tag + if (release.prerelease) " (pre-release)" else "",
                    color = Color.White,
                    style = MaterialTheme.typography.bodyLarge,
                )
                if (release.notes.isNotBlank()) {
                    Text(
                        text = release.notes,
                        color = Color(0xFFB0B3B8),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            FocusableText(
                text = if (isInstalling) stringResource(R.string.installing)
                else stringResource(R.string.install),
                onClick = onInstall,
                enabled = !isInstalling,
            )
        }
        if (isInstalling && progress != null) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun FocusableText(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    var focused by remember { mutableStateOf(false) }
    Text(
        text = text,
        color = when {
            !enabled -> Color(0xFFB0B3B8)
            focused -> MaterialTheme.colorScheme.primary
            else -> Color.White
        },
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier
            .onFocusChanged { focused = it.isFocused }
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    )
}

@Composable
private fun FocusableRow(
    onClick: () -> Unit,
    content: @Composable RowScope.() -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused }
            .clickable(onClick = onClick)
            .border(
                width = if (focused) 2.dp else 0.dp,
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(8.dp),
            )
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        content()
    }
}
