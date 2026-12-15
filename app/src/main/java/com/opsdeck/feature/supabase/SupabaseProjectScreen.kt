package com.opsdeck.feature.supabase

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.opsdeck.core.designsystem.LabelCapsStyle
import com.opsdeck.core.designsystem.MessageBanner
import com.opsdeck.core.designsystem.MonoStyle
import com.opsdeck.core.designsystem.OpsButton
import com.opsdeck.core.designsystem.OpsCard
import com.opsdeck.core.designsystem.OpsConfirmDialog
import com.opsdeck.core.designsystem.OpsDetailHeader
import com.opsdeck.core.designsystem.OpsInlineSpinner
import com.opsdeck.core.designsystem.OpsLabel
import com.opsdeck.core.designsystem.OpsTabRow
import com.opsdeck.core.designsystem.OutlineColor
import com.opsdeck.core.designsystem.Pill
import com.opsdeck.core.designsystem.SectionHeader
import com.opsdeck.core.designsystem.StatusPill
import com.opsdeck.core.designsystem.SurfaceHigh
import com.opsdeck.core.designsystem.TextPrimary
import com.opsdeck.core.designsystem.TextSecondary
import com.opsdeck.core.designsystem.opsFieldColors
import com.opsdeck.domain.model.SqlResultSet
import com.opsdeck.domain.model.SupabaseProject

@Composable
fun SupabaseProjectScreen(
    viewModel: SupabaseProjectViewModel = hiltViewModel(),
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
            title = state.project?.name ?: "Supabase project",
            subtitle = state.project?.ref ?: "Project",
            onBack = onBack,
            badge = { state.project?.let { StatusPill(it.health) } },
        )
        OpsTabRow(
            tabs = SupabaseProjectTab.entries.map { it.label },
            selectedIndex = state.tab.ordinal,
            onSelect = { viewModel.selectTab(SupabaseProjectTab.entries[it]) },
        )
        when (state.tab) {
            SupabaseProjectTab.OVERVIEW -> OverviewTab(state, viewModel)
            SupabaseProjectTab.SQL -> SqlTab(state, viewModel)
            SupabaseProjectTab.TABLES -> TablesTab(state, viewModel)
            SupabaseProjectTab.SECRETS -> SecretsTab(state, viewModel)
            SupabaseProjectTab.FUNCTIONS -> FunctionsTab(state, viewModel)
        }
    }
}

private fun LazyListScope.statusMessage(state: SupabaseProjectUiState, onDismiss: () -> Unit) {
    val message = state.message ?: return
    item { MessageBanner(message = message, isError = state.messageIsError, onDismiss = onDismiss) }
}

@Composable
private fun OverviewTab(state: SupabaseProjectUiState, viewModel: SupabaseProjectViewModel) {
    var confirmPause by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val paused = state.project?.status.equals("INACTIVE", ignoreCase = true)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        statusMessage(state) { viewModel.dismissMessage() }

        item {
            OpsCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionHeader("Service health", Modifier.weight(1f))
                    IconButton(onClick = viewModel::loadHealth) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh health", tint = TextPrimary)
                    }
                }
                when {
                    state.healthError != null -> MessageBanner(state.healthError, isError = true)
                    state.health.isEmpty() && state.healthLoading -> OpsInlineSpinner()
                    state.health.isEmpty() -> Text(
                        text = "No health data found.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    else -> state.health.forEach { service ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = service.name,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            if (service.status == "UNKNOWN" && !service.error.isNullOrBlank()) {
                                Text(
                                    text = service.error,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            } else {
                                StatusPill(service.health)
                            }
                        }
                    }
                }
            }
        }

        state.project?.let { project ->
            item {
                OpsCard {
                    SectionHeader("Project")
                    Spacer(Modifier.height(8.dp))
                    InfoRow("Organization", project.organizationName)
                    InfoRow("Region", project.region.ifBlank { "Unknown" })
                    InfoRow("Status", project.status, mono = true)
                    InfoRow("Reference", project.ref, mono = true)
                    project.dbHost?.let { InfoRow("Database host", it, mono = true) }
                    InfoRow("Created", formatIso(project.createdAt))
                }
            }
        }

        item {
            OpsCard {
                SectionHeader("Actions")
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "These actions change the hosted project. Destructive actions ask for confirmation.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OpsButton(
                        text = if (state.busy) "Working…" else "Restart",
                        onClick = viewModel::restartProject,
                        modifier = Modifier.weight(1f),
                        enabled = !state.busy,
                    )
                    OpsButton(
                        text = if (paused) "Restore" else "Pause",
                        onClick = { if (paused) viewModel.restoreProject() else confirmPause = true },
                        modifier = Modifier.weight(1f),
                        tonal = true,
                        enabled = !state.busy,
                    )
                }
                Spacer(Modifier.height(8.dp))
                OpsButton(
                    text = "Delete project",
                    onClick = { confirmDelete = true },
                    modifier = Modifier.fillMaxWidth(),
                    destructive = true,
                    enabled = !state.busy,
                )
            }
        }
    }

    if (confirmPause) {
        OpsConfirmDialog(
            title = "Pause project",
            message = "Pausing stops the database and APIs for this project. You can restore it later from this screen.",
            confirmLabel = "Pause",
            destructive = false,
            onConfirm = viewModel::pauseProject,
            onDismiss = { confirmPause = false },
        )
    }
    if (confirmDelete) {
        val name = state.project?.name ?: "this project"
        OpsConfirmDialog(
            title = "Delete project",
            message = "This permanently deletes $name and all its data. This cannot be undone.",
            confirmLabel = "Delete project",
            onConfirm = viewModel::deleteProject,
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
private fun SqlTab(state: SupabaseProjectUiState, viewModel: SupabaseProjectViewModel) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        statusMessage(state) { viewModel.dismissMessage() }

        item {
            OpsCard {
                SectionHeader("SQL editor")
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Run any SQL against the project database. Turn read-only off to insert, update, or delete data.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = state.sql,
                    onValueChange = viewModel::updateSql,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 140.dp),
                    textStyle = MonoStyle.copy(color = TextPrimary, fontSize = 13.sp),
                    placeholder = { Text("select * from ...", color = TextSecondary) },
                    shape = RoundedCornerShape(12.dp),
                    colors = opsFieldColors(),
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { viewModel.toggleReadOnly() },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = state.readOnly,
                            onCheckedChange = { viewModel.toggleReadOnly() },
                            colors = CheckboxDefaults.colors(checkedColor = Accent, uncheckedColor = TextSecondary),
                        )
                        Text(
                            text = "Read-only",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                        )
                    }
                    OpsButton(
                        text = "Run",
                        onClick = viewModel::runQuery,
                        busy = state.queryRunning,
                        enabled = !state.queryRunning,
                    )
                }
            }
        }

        state.queryError?.let { error ->
            item { MessageBanner(message = error, isError = true) }
        }

        state.queryResult?.let { result ->
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OpsLabel("Result")
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = if (result.columns.isEmpty()) "Done" else plural(result.rows.size, "row", "rows"),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                    )
                }
            }
            if (result.rows.isNotEmpty()) {
                item { ResultTable(result) }
                if (result.rows.size > MAX_DISPLAY_ROWS) {
                    item {
                        Text(
                            text = "Showing the first $MAX_DISPLAY_ROWS rows.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
            }
            result.raw?.let { raw ->
                item {
                    Surface(shape = CardShape, color = SurfaceHigh, border = CardBorder) {
                        Text(
                            text = raw,
                            style = MonoStyle.copy(color = TextPrimary),
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultTable(result: SqlResultSet) {
    val horizontal = rememberScrollState()
    val rows = result.rows.take(MAX_DISPLAY_ROWS)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = CardShape,
        color = SurfaceHigh,
        border = CardBorder,
    ) {
        Column(
            modifier = Modifier
                .horizontalScroll(horizontal)
                .padding(12.dp),
        ) {
            Row {
                result.columns.forEach { column ->
                    Text(
                        text = column.uppercase(),
                        style = LabelCapsStyle,
                        color = Accent,
                        modifier = Modifier
                            .width(CELL_WIDTH)
                            .padding(end = 12.dp),
                    )
                }
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = OutlineColor)
            rows.forEach { row ->
                Row(modifier = Modifier.padding(vertical = 3.dp)) {
                    row.forEach { cell ->
                        Text(
                            text = cell,
                            style = MonoStyle.copy(color = TextPrimary),
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .width(CELL_WIDTH)
                                .padding(end = 12.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TablesTab(state: SupabaseProjectUiState, viewModel: SupabaseProjectViewModel) {
    val selected = state.selectedTable
    if (selected != null) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OpsButton(text = "All tables", onClick = viewModel::closeTable, tonal = true)
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = viewModel::loadTable) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Reload rows", tint = TextPrimary)
                    }
                }
            }
            item {
                Column {
                    Text(
                        text = selected.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )
                    Text(text = selected.schema, style = MonoStyle)
                }
            }
            state.tableError?.let { error -> item { MessageBanner(message = error, isError = true) } }
            when {
                state.tableLoading -> item { OpsInlineSpinner() }
                state.tableResult != null -> {
                    val result = state.tableResult
                    item {
                        Text(
                            text = if (result.columns.isEmpty()) "No rows" else plural(result.rows.size, "row", "rows"),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                    }
                    if (result.rows.isNotEmpty()) item { ResultTable(result) }
                }
            }
            item {
                Text(
                    text = "Rows are read-only here. Use the SQL tab to insert, update, or delete data.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        statusMessage(state) { viewModel.dismissMessage() }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    SectionHeader("Tables")
                    Text(
                        text = state.project?.let { "Public and custom schemas in ${it.ref}" } ?: "Database tables",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                IconButton(onClick = viewModel::loadTables) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh tables", tint = TextPrimary)
                }
            }
        }
        if (state.tablesLoading && state.tables.isEmpty()) item { OpsInlineSpinner() }
        state.tablesError?.let { error -> item { MessageBanner(message = error, isError = true) } }
        if (!state.tablesLoading && state.tablesError == null && state.tables.isEmpty()) {
            item {
                Text(
                    text = "No tables found in this project.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }
        items(state.tables, key = { "${it.schema}.${it.name}" }) { table ->
            OpsCard(onClick = { viewModel.openTable(table) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = table.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(text = table.schema, style = MonoStyle)
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = TextSecondary)
                }
            }
        }
    }
}

@Composable
private fun SecretsTab(state: SupabaseProjectUiState, viewModel: SupabaseProjectViewModel) {
    var showAdd by remember { mutableStateOf(false) }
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
                    SectionHeader("Project secrets")
                    Text(
                        text = "Environment variables for Edge Functions.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                IconButton(onClick = viewModel::toggleSecretsVisible) {
                    Icon(
                        imageVector = if (state.secretsVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (state.secretsVisible) "Hide values" else "Show values",
                        tint = TextPrimary,
                    )
                }
                IconButton(onClick = viewModel::loadSecrets) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh secrets", tint = TextPrimary)
                }
            }
        }
        item {
            OpsButton(
                text = "Add secret",
                onClick = { showAdd = true },
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.busy,
            )
        }
        if (state.secretsLoading && state.secrets.isEmpty()) item { OpsInlineSpinner() }
        state.secretsError?.let { error -> item { MessageBanner(message = error, isError = true) } }
        if (!state.secretsLoading && state.secretsError == null && state.secrets.isEmpty()) {
            item {
                Text(
                    text = "No secrets in this project yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }
        items(state.secrets, key = { it.name }) { secret ->
            OpsCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = secret.name,
                            style = MonoStyle.copy(color = TextPrimary),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (state.secretsVisible) secret.value else "••••••••••",
                            style = MonoStyle,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (secret.name.startsWith("SUPABASE_", ignoreCase = true)) {
                        Text(
                            text = "system",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                        )
                    } else {
                        IconButton(onClick = { pendingDelete = secret.name }, enabled = !state.busy) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete ${secret.name}", tint = Danger)
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        SecretDialog(
            title = "Add secret",
            initialName = "",
            initialValue = "",
            nameEditable = true,
            onDismiss = { showAdd = false },
            onSave = { name, value ->
                showAdd = false
                viewModel.saveSecret(name, value)
            },
        )
    }
    pendingDelete?.let { name ->
        OpsConfirmDialog(
            title = "Delete secret",
            message = "Delete the secret \"$name\"? Edge Functions that use it will fail until you add it again.",
            confirmLabel = "Delete",
            onConfirm = {
                pendingDelete = null
                viewModel.deleteSecret(name)
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

@Composable
private fun SecretDialog(
    title: String,
    initialName: String,
    initialValue: String,
    nameEditable: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var value by remember { mutableStateOf(initialValue) }
    var visible by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceHigh,
        titleContentColor = TextPrimary,
        title = { Text(text = title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    enabled = nameEditable,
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
                    singleLine = true,
                    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { visible = !visible }) {
                            Icon(
                                imageVector = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (visible) "Hide value" else "Show value",
                                tint = TextSecondary,
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = opsFieldColors(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, value) }) {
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
private fun FunctionsTab(state: SupabaseProjectUiState, viewModel: SupabaseProjectViewModel) {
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
                    SectionHeader("Edge Functions")
                    Text(
                        text = "Functions deployed to this project.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                IconButton(onClick = viewModel::loadFunctions) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh functions", tint = TextPrimary)
                }
            }
        }
        if (state.functionsLoading && state.functions.isEmpty()) item { OpsInlineSpinner() }
        state.functionsError?.let { error -> item { MessageBanner(message = error, isError = true) } }
        if (!state.functionsLoading && state.functionsError == null && state.functions.isEmpty()) {
            item {
                Text(
                    text = "No Edge Functions in this project yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }
        items(state.functions, key = { it.slug }) { function ->
            OpsCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = function.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(text = function.slug, style = MonoStyle)
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val color = when (function.status.uppercase()) {
                                "ACTIVE" -> com.opsdeck.core.designsystem.Success
                                "THROTTLED" -> com.opsdeck.core.designsystem.Warning
                                else -> Danger
                            }
                            Pill(function.status.lowercase().replaceFirstChar { it.uppercase() }, color)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "v${function.version}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                            )
                        }
                    }
                    IconButton(
                        onClick = { pendingDelete = function.slug },
                        enabled = !state.busy,
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete ${function.slug}", tint = Danger)
                    }
                }
            }
        }
        item {
            Text(
                text = "Deploying or editing function code from the app is not available yet.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
    }

    pendingDelete?.let { slug ->
        OpsConfirmDialog(
            title = "Delete function",
            message = "Delete the Edge Function \"$slug\"? Requests to it will fail after deletion.",
            confirmLabel = "Delete",
            onConfirm = {
                pendingDelete = null
                viewModel.deleteFunction(slug)
            },
            onDismiss = { pendingDelete = null },
        )
    }
}

private val CELL_WIDTH = 150.dp
private const val MAX_DISPLAY_ROWS = 200
