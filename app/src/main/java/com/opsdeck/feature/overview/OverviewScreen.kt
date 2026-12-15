package com.opsdeck.feature.overview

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.opsdeck.core.common.formatEpoch
import com.opsdeck.core.common.plural
import com.opsdeck.core.designsystem.Accent
import com.opsdeck.core.designsystem.Background
import com.opsdeck.core.designsystem.Danger
import com.opsdeck.core.designsystem.MessageBanner
import com.opsdeck.core.designsystem.OpsCard
import com.opsdeck.core.designsystem.OpsLabel
import com.opsdeck.core.designsystem.ScreenHeader
import com.opsdeck.core.designsystem.StatCard
import com.opsdeck.core.designsystem.StatusPill
import com.opsdeck.core.designsystem.Success
import com.opsdeck.core.designsystem.TextPrimary
import com.opsdeck.core.designsystem.TextSecondary
import com.opsdeck.core.designsystem.Warning
import com.opsdeck.domain.model.InfrastructureStatus
import com.opsdeck.domain.model.Provider

@Composable
fun OverviewScreen(
    viewModel: OverviewViewModel = hiltViewModel(),
    onAddConnection: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            ScreenHeader(
                title = "Infrastructure overview",
                subtitle = "Last sync: ${formatEpoch(state.lastSyncedAt)}",
            )
        }

        state.message?.let { message ->
            item {
                MessageBanner(
                    message = message,
                    isError = message != "Synced with providers.",
                    onDismiss = viewModel::dismissMessage,
                )
            }
        }

        if (!state.hasConnections) {
            item {
                OpsCard {
                    Text(
                        text = "Connect your first provider",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Add a Supabase Personal Access Token or a Render API key. " +
                            "OpsDeck then loads your real projects and services.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = onAddConnection,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Accent,
                            contentColor = Color(0xFF06121F),
                        ),
                    ) {
                        Text("Add connection")
                    }
                }
            }
        } else {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard(
                        value = if (state.supabaseConnected) state.supabaseProjects.size.toString() else "—",
                        label = if (state.supabaseConnected) "Supabase projects" else "Supabase not connected",
                        accent = Success,
                        modifier = Modifier.weight(1f),
                    )
                    StatCard(
                        value = if (state.renderConnected) state.renderServices.size.toString() else "—",
                        label = if (state.renderConnected) "Render services" else "Render not connected",
                        accent = Accent,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OpsLabel("Infrastructure health")
                    OpsCard {
                        ProviderHealthRow(
                            provider = Provider.SUPABASE,
                            status = state.supabaseHealth,
                            connected = state.supabaseConnected,
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 12.dp),
                            color = Color(0xFF22303F),
                        )
                        ProviderHealthRow(
                            provider = Provider.RENDER,
                            status = state.renderHealth,
                            connected = state.renderConnected,
                        )
                    }
                }
            }

            if (state.failedServices.isNotEmpty()) {
                item {
                    OpsCard {
                        Text(
                            text = plural(state.failedServices.size, "Render service is down", "Render services are down"),
                            style = MaterialTheme.typography.titleMedium,
                            color = Danger,
                        )
                        Spacer(Modifier.height(8.dp))
                        state.failedServices.forEach { service ->
                            Text(
                                text = "• ${service.name} (${service.ownerName})",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                modifier = Modifier.padding(vertical = 2.dp),
                            )
                        }
                    }
                }
            }

            if (state.expiredConnections.isNotEmpty()) {
                item {
                    OpsCard {
                        Text(
                            text = "Connections need attention",
                            style = MaterialTheme.typography.titleMedium,
                            color = Warning,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = state.expiredConnections.joinToString(", ") { "${it.provider.displayName} · ${it.label}" } +
                                ". The credential was rejected. Remove and reconnect it in Settings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(onClick = onOpenSettings, shape = RoundedCornerShape(12.dp)) {
                            Text("Open Settings", color = TextPrimary)
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OpsLabel("Quick actions")
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = viewModel::refreshAll,
                            enabled = !state.refreshing,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Accent,
                                contentColor = Color(0xFF06121F),
                            ),
                        ) {
                            if (state.refreshing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    color = Color(0xFF06121F),
                                    strokeWidth = 2.dp,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Syncing…")
                            } else {
                                Text("Refresh all")
                            }
                        }
                        OutlinedButton(
                            onClick = onAddConnection,
                            enabled = !state.refreshing,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Add connection", color = TextPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProviderHealthRow(provider: Provider, status: InfrastructureStatus, connected: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f)) {
            Text(
                text = provider.displayName,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
            )
            Text(
                text = if (connected) "Connected" else "Not connected",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
        if (connected) StatusPill(status) else StatusPill(InfrastructureStatus.UNKNOWN)
    }
}
