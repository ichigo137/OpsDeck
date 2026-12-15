package com.opsdeck.feature.render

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.opsdeck.core.common.formatIso
import com.opsdeck.core.common.plural
import com.opsdeck.core.designsystem.Accent
import com.opsdeck.core.designsystem.Background
import com.opsdeck.core.designsystem.EmptyState
import com.opsdeck.core.designsystem.InfoRow
import com.opsdeck.core.designsystem.MonoStyle
import com.opsdeck.core.designsystem.MessageBanner
import com.opsdeck.core.designsystem.OpsCard
import com.opsdeck.core.designsystem.OpsLabel
import com.opsdeck.core.designsystem.ScreenHeader
import com.opsdeck.core.designsystem.StatusPill
import com.opsdeck.core.designsystem.TextPrimary
import com.opsdeck.core.designsystem.TextSecondary
import com.opsdeck.domain.model.RenderService

@Composable
fun RenderScreen(
    viewModel: RenderViewModel = hiltViewModel(),
    onAddConnection: () -> Unit,
    onOpenService: (RenderService) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    ScreenHeader(
                        title = "Render",
                        subtitle = if (state.hasConnections) {
                            "${plural(state.connections.size, "account", "accounts")} · " +
                                plural(state.serviceCount, "service", "services")
                        } else {
                            "Workspaces and services"
                        },
                    )
                }
                if (state.hasConnections) {
                    IconButton(onClick = viewModel::refresh, enabled = !state.refreshing) {
                        if (state.refreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = Accent,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh Render", tint = TextPrimary)
                        }
                    }
                }
            }
        }

        state.message?.let { message ->
            item {
                MessageBanner(
                    message = message,
                    isError = !message.startsWith("Render data"),
                    onDismiss = viewModel::dismissMessage,
                )
            }
        }

        if (!state.hasConnections) {
            item {
                EmptyState(
                    icon = Icons.Rounded.Cloud,
                    title = "No Render connection",
                    message = "Add a Render API key to see your workspaces and services.",
                    actionLabel = "Connect Render",
                    onAction = onAddConnection,
                )
            }
        } else if (state.groups.isEmpty()) {
            item {
                OpsCard {
                    Text(
                        text = "No workspaces found for this key.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }
        } else {
            state.groups.forEach { group ->
                item(key = "owner-${group.owner.id}") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                    ) {
                        OpsLabel(group.owner.name)
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = plural(group.services.size, "service", "services"),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                    }
                }
                if (group.services.isEmpty()) {
                    item(key = "empty-${group.owner.id}") {
                        Text(
                            text = "No services in this workspace.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
                items(count = group.services.size, key = { group.services[it].id }) { index ->
                    val service = group.services[index]
                    ServiceCard(
                        service = service,
                        expanded = false,
                        onToggle = { onOpenService(service) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ServiceCard(service: RenderService, expanded: Boolean, onToggle: () -> Unit) {
    OpsCard(onClick = onToggle) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = service.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${service.type} · ${service.ownerName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
            StatusPill(service.health)
        }
        if (expanded) {
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp),
                color = Color(0xFF22303F),
            )
            InfoRow("Type", service.type)
            InfoRow("Workspace", service.ownerName)
            InfoRow("Region", service.region ?: "Unknown")
            InfoRow("Suspended", if (service.suspended) "Yes" else "No")
            service.repo?.takeIf { it.isNotBlank() }?.let { InfoRow("Repository", it, mono = true) }
            service.branch?.takeIf { it.isNotBlank() }?.let { InfoRow("Branch", it, mono = true) }
            service.serviceUrl?.takeIf { it.isNotBlank() }?.let { InfoRow("URL", it, mono = true) }
            service.dashboardUrl?.takeIf { it.isNotBlank() }?.let { InfoRow("Dashboard", it, mono = true) }
            InfoRow("Updated", formatIso(service.updatedAt))
            Spacer(Modifier.height(2.dp))
            Text(text = "ID · ${service.id}", style = MonoStyle)
        }
    }
}
