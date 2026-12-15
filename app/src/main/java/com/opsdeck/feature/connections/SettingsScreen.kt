package com.opsdeck.feature.connections

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.opsdeck.core.common.formatEpoch
import com.opsdeck.core.designsystem.Accent
import com.opsdeck.core.designsystem.Background
import com.opsdeck.core.designsystem.ConnectionStatusPill
import com.opsdeck.core.designsystem.Danger
import com.opsdeck.core.designsystem.MessageBanner
import com.opsdeck.core.designsystem.OpsCard
import com.opsdeck.core.designsystem.OpsLabel
import com.opsdeck.core.designsystem.ProviderBadge
import com.opsdeck.core.designsystem.ScreenHeader
import com.opsdeck.core.designsystem.TextPrimary
import com.opsdeck.core.designsystem.TextSecondary
import com.opsdeck.domain.model.Connection

@Composable
fun SettingsScreen(
    viewModel: ConnectionsViewModel = hiltViewModel(),
    onAddConnection: (String?) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var pendingDisconnect by rememberSaveable { mutableStateOf<String?>(null) }
    val pending = state.connections.firstOrNull { it.id == pendingDisconnect }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                title = "Settings",
                subtitle = "Connections and security",
            )
        }

        state.message?.let { message ->
            item {
                MessageBanner(
                    message = message,
                    isError = message.contains("could not") || message.contains("No connection"),
                    onDismiss = viewModel::dismissMessage,
                )
            }
        }

        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                OpsLabel("Connections", modifier = Modifier.weight(1f))
                Button(
                    onClick = { onAddConnection(null) },
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Accent,
                        contentColor = Color(0xFF06121F),
                    ),
                ) {
                    Text("Add connection", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        if (state.connections.isEmpty()) {
            item {
                OpsCard {
                    Text(
                        text = "No connections yet",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Connect a Supabase account with a Personal Access Token, or a Render account with an API key.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }
        } else {
            items(state.connections, key = { it.id }) { connection ->
                ConnectionCard(
                    connection = connection,
                    busy = connection.id in state.busyIds,
                    onRefresh = { viewModel.refresh(connection.id) },
                    onDisconnect = { pendingDisconnect = connection.id },
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OpsLabel("Security", modifier = Modifier.padding(top = 8.dp))
                OpsCard {
                    SecurityLine("Credentials are encrypted with AES-256-GCM.")
                    SecurityLine("The encryption key stays in the Android Keystore.")
                    SecurityLine("Secrets are never stored in the cache or in logs.")
                    SecurityLine("Cloud backup and device transfer are disabled.")
                    SecurityLine("All provider calls use HTTPS and certificate validation.")
                }
            }
        }
    }

    if (pending != null) {
        AlertDialog(
            onDismissRequest = { pendingDisconnect = null },
            containerColor = Color(0xFF17222F),
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text("Disconnect ${pending.provider.displayName}?") },
            text = {
                Text(
                    "This removes the stored credential and all cached data for \"${pending.label}\". " +
                        "You can connect the account again later.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.disconnect(pending.id)
                        pendingDisconnect = null
                    },
                ) {
                    Text("Disconnect", color = Danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDisconnect = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
        )
    }
}

@Composable
private fun ConnectionCard(
    connection: Connection,
    busy: Boolean,
    onRefresh: () -> Unit,
    onDisconnect: () -> Unit,
) {
    OpsCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProviderBadge(connection.provider)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = connection.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
                Text(
                    text = connection.accountSummary ?: "Not synced yet",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
            ConnectionStatusPill(connection.status)
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = "Last sync: ${formatEpoch(connection.lastSyncedAt)}",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
        )
        connection.lastError?.let { error ->
            Spacer(Modifier.height(4.dp))
            Text(
                text = error,
                style = MaterialTheme.typography.bodySmall,
                color = Danger,
            )
        }

        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onRefresh, enabled = !busy) {
                if (busy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        color = Accent,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text("Refresh", color = Accent)
                }
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onDisconnect, enabled = !busy) {
                Text("Disconnect", color = Danger)
            }
        }
    }
}

@Composable
private fun SecurityLine(text: String) {
    Text(
        text = "• $text",
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary,
        modifier = Modifier.padding(vertical = 3.dp),
    )
}
