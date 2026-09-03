package com.reolinktv.app.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.reolinktv.adapter.persistence.settings.DiscoveryProtocol
import com.reolinktv.app.LanguageManager
import com.reolinktv.app.R
import com.reolinktv.app.ui.components.CheckMark
import com.reolinktv.app.ui.components.SectionLabel
import com.reolinktv.app.ui.components.TvContentMaxWidth
import com.reolinktv.app.ui.components.TvListItem
import com.reolinktv.app.ui.components.TvScreen
import com.reolinktv.core.credentials.CredentialPair

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    currentLanguage: String,
    logFilePath: String?,
    onLanguageSelected: (String) -> Unit,
    onDiscoveryProtocolChanged: () -> Unit,
    onRediscover: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenUpdates: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val credentials by viewModel.credentials.collectAsStateWithLifecycle()
    val protocol by viewModel.protocol.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<CredentialPair?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    TvScreen(title = stringResource(R.string.settings), onBack = onBack) {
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
            item(key = "credentials-header") {
                SectionLabel(stringResource(R.string.credentials))
            }

            if (credentials.isEmpty()) {
                item(key = "credentials-empty") {
                    Text(
                        text = stringResource(R.string.no_credentials_hint),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    )
                }
            }

            items(credentials, key = { "credential-${it.id.value}" }) { credential ->
                TvListItem(
                    title = credential.username,
                    icon = Icons.Rounded.Person,
                    onClick = { editing = credential },
                    trailing = {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.edit_credential),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    },
                )
            }

            item(key = "add-credential") {
                TvListItem(
                    title = stringResource(R.string.add_credential),
                    icon = Icons.Rounded.Add,
                    onClick = { showAddDialog = true },
                )
            }

            item(key = "cameras-header") {
                SectionLabel(stringResource(R.string.cameras))
            }
            item(key = "rediscover") {
                TvListItem(
                    title = stringResource(R.string.rediscover),
                    icon = Icons.Rounded.Refresh,
                    onClick = onRediscover,
                )
            }

            item(key = "discovery-header") {
                SectionLabel(stringResource(R.string.discovery_protocol))
            }
            item(key = "discovery-reolink") {
                TvListItem(
                    title = stringResource(R.string.discovery_reolink),
                    icon = Icons.Rounded.Radar,
                    onClick = {
                        viewModel.setProtocol(DiscoveryProtocol.REOLINK)
                        onDiscoveryProtocolChanged()
                    },
                    trailing = {
                        if (protocol == DiscoveryProtocol.REOLINK) CheckMark()
                    },
                )
            }
            item(key = "discovery-onvif") {
                TvListItem(
                    title = stringResource(R.string.discovery_onvif),
                    icon = Icons.Rounded.Radar,
                    onClick = {
                        viewModel.setProtocol(DiscoveryProtocol.ONVIF)
                        onDiscoveryProtocolChanged()
                    },
                    trailing = {
                        if (protocol == DiscoveryProtocol.ONVIF) CheckMark()
                    },
                )
            }

            item(key = "language-header") {
                SectionLabel(stringResource(R.string.language))
            }
            item(key = "language-en") {
                TvListItem(
                    title = stringResource(R.string.english),
                    icon = Icons.Rounded.Language,
                    onClick = { onLanguageSelected(LanguageManager.EN) },
                    trailing = {
                        if (currentLanguage == LanguageManager.EN) CheckMark()
                    },
                )
            }
            item(key = "language-ar") {
                TvListItem(
                    title = stringResource(R.string.arabic),
                    icon = Icons.Rounded.Language,
                    onClick = { onLanguageSelected(LanguageManager.AR) },
                    trailing = {
                        if (currentLanguage == LanguageManager.AR) CheckMark()
                    },
                )
            }

            item(key = "updates-header") {
                SectionLabel(stringResource(R.string.updates))
            }
            item(key = "check-for-updates") {
                TvListItem(
                    title = stringResource(R.string.check_for_updates),
                    icon = Icons.Rounded.SystemUpdate,
                    onClick = onOpenUpdates,
                )
            }

            item(key = "diagnostics-header") {
                SectionLabel(stringResource(R.string.diagnostics))
            }
            item(key = "view-logs") {
                TvListItem(
                    title = stringResource(R.string.view_logs),
                    icon = Icons.Rounded.Build,
                    onClick = onOpenLogs,
                )
            }
            logFilePath?.let { path ->
                item(key = "log-path") {
                    Text(
                        text = "${stringResource(R.string.log_file)}: $path",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        CredentialEditorDialog(
            title = stringResource(R.string.add_credential),
            initialUsername = "",
            initialPassword = "",
            onSave = { username, password ->
                viewModel.add(username, password)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false },
        )
    }

    editing?.let { credential ->
        CredentialEditorDialog(
            title = stringResource(R.string.edit_credential),
            initialUsername = credential.username,
            initialPassword = "",
            onSave = { username, password ->
                viewModel.update(credential.id, username, password)
                editing = null
            },
            onDelete = {
                viewModel.delete(credential.id)
                editing = null
            },
            onDismiss = { editing = null },
        )
    }
}

@Composable
private fun CredentialEditorDialog(
    title: String,
    initialUsername: String,
    initialPassword: String,
    onSave: (String, String) -> Unit,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    var username by remember { mutableStateOf(initialUsername) }
    var password by remember { mutableStateOf(initialPassword) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text(stringResource(R.string.username)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(stringResource(R.string.password)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(username, password) }) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            if (onDelete != null) {
                TextButton(onClick = onDelete) {
                    Text(stringResource(R.string.delete))
                }
            }
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}
