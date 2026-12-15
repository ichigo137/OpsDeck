package com.opsdeck.feature.render

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.opsdeck.core.common.formatIso
import com.opsdeck.core.common.plural
import com.opsdeck.core.designsystem.Accent
import com.opsdeck.core.designsystem.Background
import com.opsdeck.core.designsystem.CardBorder
import com.opsdeck.core.designsystem.CardShape
import com.opsdeck.core.designsystem.Danger
import com.opsdeck.core.designsystem.InfoRow
import com.opsdeck.core.designsystem.MessageBanner
import com.opsdeck.core.designsystem.MonoStyle
import com.opsdeck.core.designsystem.OpsButton
import com.opsdeck.core.designsystem.OpsCard
import com.opsdeck.core.designsystem.OpsConfirmDialog
import com.opsdeck.core.designsystem.OpsDetailHeader
import com.opsdeck.core.designsystem.OpsInlineSpinner
import com.opsdeck.core.designsystem.OpsLabel
import com.opsdeck.core.designsystem.OpsTabRow
import com.opsdeck.core.designsystem.Pill
import com.opsdeck.core.designsystem.SectionHeader
import com.opsdeck.core.designsystem.StatusPill
import com.opsdeck.core.designsystem.Success
import com.opsdeck.core.designsystem.SurfaceHigh
import com.opsdeck.core.designsystem.TextPrimary
import com.opsdeck.core.designsystem.TextSecondary
import com.opsdeck.core.designsystem.Warning
import com.opsdeck.core.designsystem.opsFieldColors

@Composable
fun RenderServiceScreen(
    viewModel: RenderServiceViewModel = hiltViewModel(),
    onBack: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.deleted) {
        if (state.deleted) onBack()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background),
    ) {
        OpsDetailHeader(
            title = state.service?.name ?: "Render service",
            subtitle = state.service?.let { "${it.type} · ${it.ownerName}" },
            onBack = onBack,
            badge = { state.service?.let { StatusPill(it.health) } },
        )
        OpsTabRow(
            tabs = RenderServiceTab.entries.map { it.label },
            selectedIndex = state.tab.ordinal,
            onSelect = { viewModel.selectTab(RenderServiceTab.entries[it]) },
        )
        when (state.tab) {
            RenderServiceTab.OVERVIEW -> OverviewTab(state, viewModel)
            RenderServiceTab.DEPLOYS -> DeploysTab(state, viewModel)
            RenderServiceTab.ENV_VARS -> EnvVarsTab(state, viewModel)
            RenderServiceTab.LOGS -> LogsTab(state, viewModel)
        }
    }
}

private fun LazyListScope.statusMessage(state: RenderServiceUiState, onDismiss: () -> Unit) {
    val message = state.message ?: return
    item { MessageBanner(message = message, isError = state.messageIsError, onDismiss = onDismiss) }
}

@Composable
private fun OverviewTab(state: RenderServiceUiState, viewModel: RenderServiceViewModel) {
    var confirmDelete by remember { mutableStateOf(false) }
    val service = state.service
    val suspended = service?.suspended == true

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        statusMessage(state) { viewModel.dismissMessage() }

        if (service != null) {
            item {
                OpsCard {
                    SectionHeader("Service")
                    Spacer(Modifier.height(8.dp))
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

        item {
            OpsCard {
                SectionHeader("Actions")
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Actions apply to the live service. Destructive actions ask for confirmation.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OpsButton(
                        text = "Restart",
                        onClick = viewModel::restart,
                        modifier = Modifier.weight(1f),
                        enabled = !state.busy,
                    )
                    OpsButton(
                        text = if (suspended) "Resume" else "Suspend",
                        onClick = viewModel::toggleSuspend,
                        modifier = Modifier.weight(1f),
                        tonal = true,
                        enabled = !state.busy,
                    )
                }
                Spacer(Modifier.height(14.dp))
                OpsLabel("Scale instances")
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = state.instances,
                        onValueChange = viewModel::updateInstances,
                        singleLine = true,
                        placeholder = { Text("e.g. 2", color = TextSecondary) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = opsFieldColors(),
                        enabled = !state.busy,
                    )
                    Spacer(Modifier.width(10.dp))
                    OpsButton(
                        text = "Scale",
                        onClick = viewModel::scale,
                        enabled = !state.busy,
                    )
                }
                Spacer(Modifier.height(14.dp))
                OpsButton(
                    text = "Delete service",
                    onClick = { confirmDelete = true },
                    modifier = Modifier.fillMaxWidth(),
                    destructive = true,
                    enabled = !state.busy,
                )
            }
        }
    }

    if (confirmDelete) {
        val name = service?.name ?: "this service"
        OpsConfirmDialog(
            title = "Delete service",
            message = "This permanently deletes $name and stops all its deploys and traffic. This cannot be undone.",
            confirmLabel = "Delete service",
            onConfirm = viewModel::deleteService,
            onDismiss = { confirmDelete = false },
        )
    }
}

private fun deployStatusColor(status: String): Color = when (status) {
    "live" -> Success
    "created", "queued", "build_in_progress", "update_in_progress", "pre_deploy_in_progress" -> Accent
    "build_failed", "update_failed", "pre_deploy_failed", "canceled", "deactivated", "unknown" -> Danger
    else -> TextSecondary
}

private fun deployStatusLabel(status: String): String =
    status.split('_').joinToString(" ") { part ->
        part.replaceFirstChar { it.uppercase() }
    }

@Composable
private fun DeploysTab(state: RenderServiceUiState, viewModel: RenderServiceViewModel) {
    var pendingRollback by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        statusMessage(state) { viewModel.dismissMessage() }

        item {
            OpsCard {
                SectionHeader("Trigger a deploy")
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Deploys the latest commit on the connected branch.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .clickable { viewModel.toggleClearCache() }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = state.clearCache,
                        onCheckedChange = { viewModel.toggleClearCache() },
                        colors = CheckboxDefaults.colors(checkedColor = Accent, uncheckedColor = TextSecondary),
                    )
                    Text(
                        text = "Clear build cache first",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                    )
                }
                Spacer(Modifier.height(6.dp))
                OpsButton(
                    text = "Deploy latest",
                    onClick = viewModel::triggerDeploy,
                    modifier = Modifier.fillMaxWidth(),
                    busy = state.busy,
                    enabled = !state.busy,
                )
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    SectionHeader("Recent deploys")
                    Text(
                        text = plural(state.deploys.size, "deploy", "deploys"),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                IconButton(onClick = viewModel::loadDeploys) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh deploys", tint = TextPrimary)
                }
            }
        }
        if (state.deploysLoading && state.deploys.isEmpty()) item { OpsInlineSpinner() }
        state.deploysError?.let { error -> item { MessageBanner(message = error, isError = true) } }
        if (!state.deploysLoading && state.deploysError == null && state.deploys.isEmpty()) {
            item {
                Text(
                    text = "No deploys found for this service.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }
        items(state.deploys, key = { it.id }) { deploy ->
            OpsCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Pill(deployStatusLabel(deploy.status), deployStatusColor(deploy.status))
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = deploy.commitMessage?.lineSequence()?.firstOrNull()?.takeIf { it.isNotBlank() }
                                ?: "Deploy ${deploy.id.take(8)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                        )
                        Spacer(Modifier.height(4.dp))
                        val commit = deploy.commitId?.take(7)
                        val parts = listOfNotNull(
                            commit?.let { "commit $it" },
                            deploy.trigger,
                            formatIso(deploy.createdAt),
                        )
                        Text(
                            text = parts.joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                    }
                    if (deploy.isInProgress) {
                        Spacer(Modifier.width(8.dp))
                        OpsButton(
                            text = "Cancel",
                            onClick = { viewModel.cancelDeploy(deploy.id) },
                            tonal = true,
                            enabled = !state.busy,
                        )
                    } else if (deploy.isLive) {
                        Spacer(Modifier.width(8.dp))
                        OpsButton(
                            text = "Rollback",
                            onClick = { pendingRollback = deploy.id },
                            tonal = true,
                            enabled = !state.busy,
                        )
                    }
                }
            }
        }
    }

    pendingRollback?.let { deployId ->
        OpsConfirmDialog(
            title = "Roll back deploy",
            message = "Render will deploy the code from ${deployId.take(8)} and stop the current version.",
            confirmLabel = "Roll back",
            destructive = false,
            onConfirm = {
                pendingRollback = null
                viewModel.rollback(deployId)
            },
            onDismiss = { pendingRollback = null },
        )
    }
}

@Composable
private fun EnvVarsTab(state: RenderServiceUiState, viewModel: RenderServiceViewModel) {
    var showAdd by remember { mutableStateOf(false) }
    var editKey by remember { mutableStateOf<String?>(null) }
    var pendingDelete by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        statusMessage(state) { viewModel.dismissMessage() }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    SectionHeader("Environment variables")
                    Text(
                        text = "Values are masked. Changes apply on the next deploy or restart.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                IconButton(onClick = viewModel::toggleEnvVarsVisible) {
                    Icon(
                        imageVector = if (state.envVarsVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (state.envVarsVisible) "Hide values" else "Show values",
                        tint = TextPrimary,
                    )
                }
                IconButton(onClick = viewModel::loadEnvVars) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh env vars", tint = TextPrimary)
                }
            }
        }
        item {
            OpsButton(
                text = "Add variable",
                onClick = { showAdd = true },
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.busy,
            )
        }
        if (state.envVarsLoading && state.envVars.isEmpty()) item { OpsInlineSpinner() }
        state.envVarsError?.let { error -> item { MessageBanner(message = error, isError = true) } }
        if (!state.envVarsLoading && state.envVarsError == null && state.envVars.isEmpty()) {
            item {
                Text(
                    text = "No environment variables set directly on this service.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }
        items(state.envVars, key = { it.key }) { envVar ->
            OpsCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = envVar.key,
                            style = MonoStyle.copy(color = TextPrimary),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (state.envVarsVisible) envVar.value.ifEmpty { "(empty)" } else "••••••••••",
                            style = MonoStyle,
                        )
                    }
                    IconButton(onClick = { editKey = envVar.key }, enabled = !state.busy) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit ${envVar.key}", tint = Accent)
                    }
                    IconButton(onClick = { pendingDelete = envVar.key }, enabled = !state.busy) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete ${envVar.key}", tint = Danger)
                    }
                }
            }
        }
    }

    if (showAdd) {
        EnvVarDialog(
            title = "Add variable",
            initialKey = "",
            initialValue = "",
            keyEditable = true,
            onDismiss = { showAdd = false },
            onSave = { key, value ->
                showAdd = false
                viewModel.saveEnvVar(key, value)
            },
        )
    }
    editKey?.let { key ->
        val current = state.envVars.firstOrNull { it.key == key }?.value.orEmpty()
        EnvVarDialog(
            title = "Edit variable",
            initialKey = key,
            initialValue = current,
            keyEditable = false,
            onDismiss = { editKey = null },
            onSave = { _, value ->
                editKey = null
                viewModel.saveEnvVar(key, value)
            },
        )
    }
    pendingDelete?.let { key ->
        OpsConfirmDialog(
            title = "Delete variable",
            message = "Delete the environment variable \"$key\" from this service?",
            confirmLabel = "Delete",
            onConfirm = {
                pendingDelete = null
                viewModel.deleteEnvVar(key)
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

@Composable
private fun EnvVarDialog(
    title: String,
    initialKey: String,
    initialValue: String,
    keyEditable: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
) {
    var key by remember { mutableStateOf(initialKey) }
    var value by remember { mutableStateOf(initialValue) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceHigh,
        titleContentColor = TextPrimary,
        title = { Text(text = title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column {
                OutlinedTextField(
                    value = key,
                    onValueChange = { key = it },
                    label = { Text("Key") },
                    enabled = keyEditable,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = opsFieldColors(),
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = { Text("Value") },
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = opsFieldColors(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(key, value) }) {
                Text("Save", color = Accent, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        },
    )
}

@Composable
private fun LogsTab(state: RenderServiceUiState, viewModel: RenderServiceViewModel) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        statusMessage(state) { viewModel.dismissMessage() }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    SectionHeader("Recent logs")
                    Text(
                        text = "Newest first · up to 100 entries",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                IconButton(onClick = viewModel::loadLogs) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh logs", tint = TextPrimary)
                }
            }
        }
        if (state.logsLoading && state.logs.isEmpty()) item { OpsInlineSpinner(text = "Loading logs…") }
        state.logsError?.let { error -> item { MessageBanner(message = error, isError = true) } }
        if (!state.logsLoading && state.logsError == null && state.logs.isEmpty()) {
            item {
                Text(
                    text = "No recent logs found for this service.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }
        items(state.logs, key = { it.id }) { log ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = CardShape,
                color = SurfaceHigh,
                border = CardBorder,
            ) {
                Column(Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val level = log.level
                        if (!level.isNullOrBlank()) {
                            val color = when (level.lowercase()) {
                                "error", "critical", "fatal" -> Danger
                                "warning", "warn" -> Warning
                                else -> TextSecondary
                            }
                            Pill(level.lowercase().replaceFirstChar { it.uppercase() }, color, showDot = false)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(
                            text = formatIso(log.timestamp),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = log.message,
                        style = MonoStyle.copy(color = TextPrimary),
                    )
                }
            }
        }
    }
}
