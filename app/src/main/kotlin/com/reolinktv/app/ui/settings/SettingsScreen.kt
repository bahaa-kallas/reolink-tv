package com.reolinktv.app.ui.settings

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.reolinktv.app.LanguageManager
import com.reolinktv.app.R
import com.reolinktv.core.domain.model.CredentialPair

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    currentLanguage: String,
    logFilePath: String?,
    onLanguageSelected: (String) -> Unit,
    onRediscover: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenUpdates: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val credentials by viewModel.credentials.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<CredentialPair?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0B0C)),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        item(key = "title") {
            Text(
                text = stringResource(R.string.settings),
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
            )
        }

        item(key = "credentials-header") {
            SectionTitle(stringResource(R.string.credentials))
        }

        if (credentials.isEmpty()) {
            item(key = "credentials-empty") {
                Text(
                    text = stringResource(R.string.no_credentials_hint),
                    color = Color(0xFFB0B3B8),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                )
            }
        }

        items(credentials, key = { "credential-${it.id.value}" }) { credential ->
            FocusableRow(
                onClick = { editing = credential },
                content = {
                    Text(
                        text = credential.username,
                        color = Color.White,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                    )
                },
            )
        }

        item(key = "add-credential") {
            FocusableRow(
                onClick = { showAddDialog = true },
                content = {
                    Text(
                        text = stringResource(R.string.add_credential),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                },
            )
        }

        item(key = "cameras-header") {
            SectionTitle(stringResource(R.string.cameras))
        }
        item(key = "rediscover") {
            FocusableRow(
                onClick = onRediscover,
                content = {
                    Text(
                        text = stringResource(R.string.rediscover),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                },
            )
        }

        item(key = "language-header") {
            SectionTitle(stringResource(R.string.language))
        }
        item(key = "language-en") {
            FocusableRow(
                onClick = { onLanguageSelected(LanguageManager.EN) },
                content = { LanguageLabel(stringResource(R.string.english), currentLanguage == LanguageManager.EN) },
            )
        }
        item(key = "language-ar") {
            FocusableRow(
                onClick = { onLanguageSelected(LanguageManager.AR) },
                content = { LanguageLabel(stringResource(R.string.arabic), currentLanguage == LanguageManager.AR) },
            )
        }

        item(key = "updates-header") {
            SectionTitle(stringResource(R.string.updates))
        }
        item(key = "check-for-updates") {
            FocusableRow(
                onClick = onOpenUpdates,
                content = {
                    Text(
                        text = stringResource(R.string.check_for_updates),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                },
            )
        }

        item(key = "diagnostics-header") {
            SectionTitle(stringResource(R.string.diagnostics))
        }
        item(key = "view-logs") {
            FocusableRow(
                onClick = onOpenLogs,
                content = {
                    Text(
                        text = stringResource(R.string.view_logs),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                },
            )
        }
        logFilePath?.let { path ->
            item(key = "log-path") {
                Text(
                    text = "${stringResource(R.string.log_file)}: $path",
                    color = Color(0xFFB0B3B8),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                )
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
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = Color(0xFFB0B3B8),
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
    )
}

@Composable
private fun LanguageLabel(label: String, selected: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            color = Color.White,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Text(
                text = "✓",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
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
