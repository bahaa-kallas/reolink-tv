package com.reolinktv.app.ui.logs

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.reolinktv.app.R
import com.reolinktv.core.logging.model.LogEntry
import com.reolinktv.core.logging.model.LogLevel
import com.reolinktv.app.ui.components.StatusBadge
import com.reolinktv.app.ui.components.TvButton
import com.reolinktv.app.ui.components.TvContentMaxWidth
import com.reolinktv.app.ui.components.TvScreen
import com.reolinktv.app.ui.theme.ErrRed
import com.reolinktv.app.ui.theme.InfoCyan
import com.reolinktv.app.ui.theme.TextMuted
import com.reolinktv.app.ui.theme.WarnAmber
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.flow.StateFlow

@Composable
fun LogsScreen(
    entries: StateFlow<List<LogEntry>>,
    logFilePath: String?,
    onClear: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val logs by entries.collectAsStateWithLifecycle()

    TvScreen(
        title = stringResource(R.string.logs),
        onBack = onBack,
        actions = {
            TvButton(
                text = stringResource(R.string.clear_logs),
                icon = Icons.Rounded.Delete,
                onClick = onClear,
                primary = false,
            )
        },
    ) {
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
            if (logFilePath != null) {
                item(key = "log-path") {
                    Text(
                        text = "${stringResource(R.string.log_file)}: $logFilePath",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            item(key = "logs-hint") {
                Text(
                    text = stringResource(R.string.logs_hint),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
            items(logs.asReversed()) { entry ->
                LogRow(entry)
            }
        }
    }
}

@Composable
private fun LogRow(entry: LogEntry) {
    val color = levelColor(entry.level)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        StatusBadge(
            text = entry.level.name,
            color = color,
            modifier = Modifier.padding(top = 2.dp),
        )
        Text(
            text = "${formatTime(entry.timestampMillis)}  ${entry.tag}",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .padding(start = 12.dp)
                .padding(top = 3.dp),
        )
    }
    Text(
        text = entry.message,
        color = MaterialTheme.colorScheme.onSurface,
        style = MaterialTheme.typography.bodySmall,
        fontFamily = FontFamily.Monospace,
        modifier = Modifier.padding(start = 12.dp),
    )
}

private fun levelColor(level: LogLevel): Color = when (level) {
    LogLevel.DEBUG -> TextMuted
    LogLevel.INFO -> InfoCyan
    LogLevel.WARN -> WarnAmber
    LogLevel.ERROR -> ErrRed
}

private fun formatTime(millis: Long): String =
    Instant.ofEpochMilli(millis)
        .atZone(ZoneId.systemDefault())
        .format(TIME_FORMATTER)

private val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss.SSS")
