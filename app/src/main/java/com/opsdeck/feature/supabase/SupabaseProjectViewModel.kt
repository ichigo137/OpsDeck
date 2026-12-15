package com.opsdeck.feature.supabase

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.opsdeck.domain.model.DatabaseTable
import com.opsdeck.domain.model.EdgeFunction
import com.opsdeck.domain.model.ProjectSecret
import com.opsdeck.domain.model.ProjectServiceHealth
import com.opsdeck.domain.model.SqlResultSet
import com.opsdeck.domain.model.SupabaseProject
import com.opsdeck.domain.repository.ConnectionRepository
import com.opsdeck.domain.repository.SupabaseRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class SupabaseProjectTab(val label: String) {
    OVERVIEW("Overview"),
    SQL("SQL"),
    TABLES("Tables"),
    SECRETS("Secrets"),
    FUNCTIONS("Functions"),
}

data class SupabaseProjectUiState(
    val project: SupabaseProject? = null,
    val tab: SupabaseProjectTab = SupabaseProjectTab.OVERVIEW,
    val busy: Boolean = false,
    val message: String? = null,
    val messageIsError: Boolean = false,
    val deleted: Boolean = false,
    val health: List<ProjectServiceHealth> = emptyList(),
    val healthLoading: Boolean = false,
    val healthError: String? = null,
    val sql: String = "",
    val readOnly: Boolean = true,
    val queryRunning: Boolean = false,
    val queryResult: SqlResultSet? = null,
    val queryError: String? = null,
    val tables: List<DatabaseTable> = emptyList(),
    val tablesLoading: Boolean = false,
    val tablesError: String? = null,
    val selectedTable: DatabaseTable? = null,
    val tableResult: SqlResultSet? = null,
    val tableLoading: Boolean = false,
    val tableError: String? = null,
    val secrets: List<ProjectSecret> = emptyList(),
    val secretsLoading: Boolean = false,
    val secretsError: String? = null,
    val secretsVisible: Boolean = false,
    val functions: List<EdgeFunction> = emptyList(),
    val functionsLoading: Boolean = false,
    val functionsError: String? = null,
)

@HiltViewModel
class SupabaseProjectViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val supabaseRepository: SupabaseRepository,
    private val connectionRepository: ConnectionRepository,
) : ViewModel() {

    private val connectionId: String = savedStateHandle.get<String>("connectionId").orEmpty()
    private val ref: String = savedStateHandle.get<String>("ref").orEmpty()

    private val _state = MutableStateFlow(SupabaseProjectUiState())
    val uiState: StateFlow<SupabaseProjectUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            supabaseRepository.observeProjects().collect { projects ->
                val project = projects.firstOrNull { it.ref == ref && it.connectionId == connectionId }
                _state.update { it.copy(project = project) }
            }
        }
        loadHealth()
        loadTables()
        loadSecrets()
        loadFunctions()
    }

    fun selectTab(tab: SupabaseProjectTab) {
        _state.update { it.copy(tab = tab) }
    }

    fun dismissMessage() {
        _state.update { it.copy(message = null) }
    }

    // Overview actions

    fun loadHealth() {
        viewModelScope.launch {
            _state.update { it.copy(healthLoading = true, healthError = null) }
            supabaseRepository.health(connectionId, ref).fold(
                onSuccess = { list -> _state.update { it.copy(healthLoading = false, health = list) } },
                onFailure = { error ->
                    _state.update { it.copy(healthLoading = false, healthError = error.message ?: "Could not load health.") }
                },
            )
        }
    }

    fun restartProject() = runAction("Restart requested.") {
        supabaseRepository.restartProject(connectionId, ref)
    }

    fun pauseProject() = runAction("Pause requested.") {
        supabaseRepository.pauseProject(connectionId, ref)
    }

    fun restoreProject() = runAction("Restore requested.") {
        supabaseRepository.restoreProject(connectionId, ref)
    }

    fun deleteProject() {
        if (_state.value.busy) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, message = null) }
            supabaseRepository.deleteProject(connectionId, ref).fold(
                onSuccess = {
                    connectionRepository.refresh(connectionId)
                    _state.update { it.copy(busy = false, deleted = true) }
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(
                            busy = false,
                            message = error.message ?: "Could not delete project.",
                            messageIsError = true,
                        )
                    }
                },
            )
        }
    }

    // SQL

    fun updateSql(text: String) {
        _state.update { it.copy(sql = text) }
    }

    fun toggleReadOnly() {
        _state.update { it.copy(readOnly = !it.readOnly) }
    }

    fun runQuery() {
        val query = _state.value.sql.trim()
        if (query.isEmpty()) {
            _state.update { it.copy(queryError = "Enter a SQL statement first.") }
            return
        }
        if (_state.value.queryRunning) return
        viewModelScope.launch {
            _state.update { it.copy(queryRunning = true, queryError = null) }
            supabaseRepository.runSql(connectionId, ref, query, _state.value.readOnly).fold(
                onSuccess = { result ->
                    _state.update { it.copy(queryRunning = false, queryResult = result) }
                    loadTables()
                    loadSecrets()
                },
                onFailure = { error ->
                    _state.update { it.copy(queryRunning = false, queryError = error.message ?: "Query failed.") }
                },
            )
        }
    }

    // Tables

    fun loadTables() {
        viewModelScope.launch {
            _state.update { it.copy(tablesLoading = true, tablesError = null) }
            supabaseRepository.listTables(connectionId, ref).fold(
                onSuccess = { list -> _state.update { it.copy(tablesLoading = false, tables = list) } },
                onFailure = { error ->
                    _state.update { it.copy(tablesLoading = false, tablesError = error.message ?: "Could not load tables.") }
                },
            )
        }
    }

    fun openTable(table: DatabaseTable) {
        viewModelScope.launch {
            _state.update {
                it.copy(selectedTable = table, tableLoading = true, tableError = null, tableResult = null)
            }
            supabaseRepository.loadTable(connectionId, ref, table.schema, table.name).fold(
                onSuccess = { result -> _state.update { it.copy(tableLoading = false, tableResult = result) } },
                onFailure = { error ->
                    _state.update { it.copy(tableLoading = false, tableError = error.message ?: "Could not load rows.") }
                },
            )
        }
    }

    fun closeTable() {
        _state.update { it.copy(selectedTable = null, tableResult = null, tableError = null) }
    }

    fun loadTable() {
        val table = _state.value.selectedTable ?: return
        openTable(table)
    }

    // Secrets

    fun loadSecrets() {
        viewModelScope.launch {
            _state.update { it.copy(secretsLoading = true, secretsError = null) }
            supabaseRepository.listSecrets(connectionId, ref).fold(
                onSuccess = { list -> _state.update { it.copy(secretsLoading = false, secrets = list) } },
                onFailure = { error ->
                    _state.update { it.copy(secretsLoading = false, secretsError = error.message ?: "Could not load secrets.") }
                },
            )
        }
    }

    fun toggleSecretsVisible() {
        _state.update { it.copy(secretsVisible = !it.secretsVisible) }
    }

    fun saveSecret(name: String, value: String) {
        val key = name.trim()
        if (key.isEmpty()) {
            _state.update { it.copy(message = "Enter a secret name.", messageIsError = true) }
            return
        }
        runAction("Secret saved.") {
            supabaseRepository.createSecret(connectionId, ref, key, value)
        }
    }

    fun deleteSecret(name: String) {
        runAction("Secret deleted.") {
            supabaseRepository.deleteSecrets(connectionId, ref, listOf(name))
        }
    }

    // Functions

    fun loadFunctions() {
        viewModelScope.launch {
            _state.update { it.copy(functionsLoading = true, functionsError = null) }
            supabaseRepository.listFunctions(connectionId, ref).fold(
                onSuccess = { list -> _state.update { it.copy(functionsLoading = false, functions = list) } },
                onFailure = { error ->
                    _state.update {
                        it.copy(functionsLoading = false, functionsError = error.message ?: "Could not load functions.")
                    }
                },
            )
        }
    }

    fun deleteFunction(slug: String) {
        runAction("Function deleted.") {
            supabaseRepository.deleteFunction(connectionId, ref, slug)
        }
    }

    private fun runAction(successMessage: String, block: suspend () -> Result<Unit>) {
        if (_state.value.busy) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, message = null) }
            block().fold(
                onSuccess = {
                    _state.update { it.copy(busy = false, message = successMessage, messageIsError = false) }
                    val tab = _state.value.tab
                    when (tab) {
                        SupabaseProjectTab.OVERVIEW -> loadHealth()
                        SupabaseProjectTab.SECRETS -> loadSecrets()
                        SupabaseProjectTab.FUNCTIONS -> loadFunctions()
                        SupabaseProjectTab.TABLES -> loadTables()
                        SupabaseProjectTab.SQL -> Unit
                    }
                    if (tab == SupabaseProjectTab.SQL) loadTables()
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(
                            busy = false,
                            message = error.message ?: "Request failed.",
                            messageIsError = true,
                        )
                    }
                },
            )
        }
    }
}
