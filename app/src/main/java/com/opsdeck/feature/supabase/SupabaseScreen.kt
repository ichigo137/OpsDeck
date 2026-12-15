package com.opsdeck.feature.supabase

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
import androidx.compose.material.icons.rounded.Bolt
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
import com.opsdeck.core.designsystem.Warning
import com.opsdeck.domain.model.SupabaseProject

@Composable
fun SupabaseScreen(
    viewModel: SupabaseViewModel = hiltViewModel(),
    onAddConnection: () -> Unit,
    onOpenProject: (SupabaseProject) -> Unit,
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
                        title = "Supabase",
                        subtitle = if (state.hasConnections) {
                            "${plural(state.connections.size, "account", "accounts")} · " +
                                plural(state.projectCount, "project", "projects")
                        } else {
                            "Organizations and projects"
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
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh Supabase", tint = TextPrimary)
                        }
                    }
                }
            }
        }

        state.message?.let { message ->
            item {
                MessageBanner(
                    message = message,
                    isError = !message.startsWith("Supabase data"),
                    onDismiss = viewModel::dismissMessage,
                )
            }
        }

        if (state.expiredConnections.isNotEmpty()) {
            item {
                OpsCard {
                    Text(
                        text = "Credential expired",
                        style = MaterialTheme.typography.titleMedium,
                        color = Warning,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = state.expiredConnections.joinToString { it.label } +
                            " was rejected by Supabase. Remove it and add a new token in Settings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }
        }

        if (!state.hasConnections) {
            item {
                EmptyState(
                    icon = Icons.Rounded.Bolt,
                    title = "No Supabase connection",
                    message = "Add a Personal Access Token to see your organizations and projects.",
                    actionLabel = "Connect Supabase",
                    onAction = onAddConnection,
                )
            }
        } else if (state.groups.isEmpty()) {
            item {
                OpsCard {
                    Text(
                        text = "No projects found for this account. Pull to refresh or check the token scopes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }
        } else {
            state.groups.forEach { group ->
                item(key = "org-${group.organization.id}") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                    ) {
                        OpsLabel(group.organization.name)
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = plural(group.projects.size, "project", "projects"),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                    }
                }
                if (group.projects.isEmpty()) {
                    item(key = "empty-${group.organization.id}") {
                        Text(
                            text = "No projects in this organization.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
                items(count = group.projects.size, key = { group.projects[it].ref }) { index ->
                    val project = group.projects[index]
                    ProjectCard(
                        project = project,
                        expanded = false,
                        onToggle = { onOpenProject(project) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ProjectCard(project: SupabaseProject, expanded: Boolean, onToggle: () -> Unit) {
    OpsCard(onClick = onToggle) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = project.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                )
                Spacer(Modifier.height(2.dp))
                Text(text = project.ref, style = MonoStyle)
            }
            StatusPill(project.health)
        }
        if (expanded) {
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp),
                color = Color(0xFF22303F),
            )
            InfoRow("Organization", project.organizationName)
            InfoRow("Region", project.region.ifBlank { "Unknown" })
            InfoRow("Status", project.status, mono = true)
            InfoRow("Reference", project.ref, mono = true)
            project.dbHost?.let { InfoRow("Database host", it, mono = true) }
            InfoRow("Created", formatIso(project.createdAt))
        }
    }
}
