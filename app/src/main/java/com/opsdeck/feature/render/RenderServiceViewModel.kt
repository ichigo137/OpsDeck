package com.opsdeck.feature.render

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.opsdeck.domain.model.RenderDeploy
import com.opsdeck.domain.model.RenderEnvVar
import com.opsdeck.domain.model.RenderLogEntry
import com.opsdeck.domain.model.RenderService
import com.opsdeck.domain.repository.ConnectionRepository
import com.opsdeck.domain.repository.RenderRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class RenderServiceTab(val label: String) {
    OVERVIEW("Overview"),
    DEPLOYS("Deploys"),
    ENV_VARS("Env vars"),
    LOGS("Logs"),
}

data class RenderServiceUiState(
    val service: RenderService? = null,
    val tab: RenderServiceTab = RenderServiceTab.OVERVIEW,
    val busy: Boolean = false,
    val message: String? = null,
    val messageIsError: Boolean = false,
    val deleted: Boolean = false,
    val deploys: List<RenderDeploy> = emptyList(),
    val deploysLoading: Boolean = false,
    val deploysError: String? = null,
    val clearCache: Boolean = false,
    val envVars: List<RenderEnvVar> = emptyList(),
    val envVarsLoading: Boolean = false,
    val envVarsError: String? = null,
    val envVarsVisible: Boolean = false,
    val logs: List<RenderLogEntry> = emptyList(),
    val logsLoading: Boolean = false,
    val logsError: String? = null,
    val instances: String = "",
)

@HiltViewModel
class RenderServiceViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val renderRepository: RenderRepository,
    private val connectionRepository: ConnectionRepository,
) : ViewModel() {

    private val connectionId: String = savedStateHandle.get<String>("connectionId").orEmpty()
    private val serviceId: String = savedStateHandle.get<String>("serviceId").orEmpty()

    private val _state = MutableStateFlow(RenderServiceUiState())
    val uiState: StateFlow<RenderServiceUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            renderRepository.observeServices().collect { services ->
                val service = services.firstOrNull { it.id == serviceId && it.connectionId == connectionId }
                _state.update { it.copy(service = service) }
            }
        }
        loadDeploys()
        loadEnvVars()
        loadLogs()
    }

    fun selectTab(tab: RenderServiceTab) {
        _state.update { it.copy(tab = tab) }
        when (tab) {
            RenderServiceTab.DEPLOYS -> loadDeploys()
            RenderServiceTab.ENV_VARS -> loadEnvVars()
            RenderServiceTab.LOGS -> loadLogs()
            RenderServiceTab.OVERVIEW -> Unit
        }
    }

    fun dismissMessage() {
        _state.update { it.copy(message = null) }
    }

    fun updateInstances(value: String) {
        _state.update { it.copy(instances = value.filter { it.isDigit() }.take(3)) }
    }

    fun toggleClearCache() {
        _state.update { it.copy(clearCache = !it.clearCache) }
    }

    // Deploys

    fun loadDeploys() {
        viewModelScope.launch {
            _state.update { it.copy(deploysLoading = true, deploysError = null) }
            renderRepository.deploys(connectionId, serviceId).fold(
                onSuccess = { list -> _state.update { it.copy(deploysLoading = false, deploys = list) } },
                onFailure = { error ->
                    _state.update { it.copy(deploysLoading = false, deploysError = error.message ?: "Could not load deploys.") }
                },
            )
        }
    }

    fun triggerDeploy() = runAction("Deploy requested.", reloadDeploys = true) {
        renderRepository.triggerDeploy(connectionId, serviceId, _state.value.clearCache)
    }

    fun cancelDeploy(deployId: String) = runAction("Deploy cancelled.", reloadDeploys = true) {
        renderRepository.cancelDeploy(connectionId, serviceId, deployId)
    }

    fun rollback(deployId: String) = runAction("Rollback requested.", reloadDeploys = true) {
        renderRepository.rollback(connectionId, serviceId, deployId)
    }

    // Service actions

    fun restart() {
        runAction("Restart requested.") { renderRepository.restartService(connectionId, serviceId) }
    }

    fun toggleSuspend() {
        val suspended = _state.value.service?.suspended == true
        val action = if (suspended) "Service resumed." else "Service suspended."
        runAction(action) {
            if (suspended) renderRepository.resumeService(connectionId, serviceId)
            else renderRepository.suspendService(connectionId, serviceId)
        }
    }

    fun scale() {
        val count = _state.value.instances.toIntOrNull()
        if (count == null || count < 0) {
            _state.update { it.copy(message = "Enter a valid instance count.", messageIsError = true) }
            return
        }
        runAction("Scale requested to $count instance(s).") {
            renderRepository.scaleService(connectionId, serviceId, count)
        }
    }

    fun deleteService() {
        if (_state.value.busy) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, message = null) }
            renderRepository.deleteService(connectionId, serviceId).fold(
                onSuccess = {
                    connectionRepository.refresh(connectionId)
                    _state.update { it.copy(busy = false, deleted = true) }
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(busy = false, message = error.message ?: "Could not delete service.", messageIsError = true)
                    }
                },
            )
        }
    }

    // Env vars

    fun loadEnvVars() {
        viewModelScope.launch {
            _state.update { it.copy(envVarsLoading = true, envVarsError = null) }
            renderRepository.envVars(connectionId, serviceId).fold(
                onSuccess = { list -> _state.update { it.copy(envVarsLoading = false, envVars = list) } },
                onFailure = { error ->
                    _state.update { it.copy(envVarsLoading = false, envVarsError = error.message ?: "Could not load env vars.") }
                },
            )
        }
    }

    fun toggleEnvVarsVisible() {
        _state.update { it.copy(envVarsVisible = !it.envVarsVisible) }
    }

    fun saveEnvVar(key: String, value: String) {
        val name = key.trim()
        if (name.isEmpty()) {
            _state.update { it.copy(message = "Enter a variable name.", messageIsError = true) }
            return
        }
        runAction("Environment variable saved.") {
            renderRepository.putEnvVar(connectionId, serviceId, name, value)
        }
    }

    fun deleteEnvVar(key: String) {
        runAction("Environment variable deleted.") {
            renderRepository.deleteEnvVar(connectionId, serviceId, key)
        }
    }

    // Logs

    fun loadLogs() {
        val ownerId = _state.value.service?.ownerId.orEmpty()
        if (ownerId.isBlank()) {
            _state.update { it.copy(logsError = "This service has no workspace ID, so logs cannot load.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(logsLoading = true, logsError = null) }
            renderRepository.logs(connectionId, ownerId, serviceId).fold(
                onSuccess = { list -> _state.update { it.copy(logsLoading = false, logs = list) } },
                onFailure = { error ->
                    _state.update { it.copy(logsLoading = false, logsError = error.message ?: "Could not load logs.") }
                },
            )
        }
    }

    private fun runAction(
        successMessage: String,
        reloadDeploys: Boolean = false,
        block: suspend () -> Result<Unit>,
    ) {
        if (_state.value.busy) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true, message = null) }
            block().fold(
                onSuccess = {
                    _state.update { it.copy(busy = false, message = successMessage, messageIsError = false) }
                    when {
                        reloadDeploys -> loadDeploys()
                        _state.value.tab == RenderServiceTab.DEPLOYS -> loadDeploys()
                        _state.value.tab == RenderServiceTab.ENV_VARS -> loadEnvVars()
                        else -> Unit
                    }
                },
                onFailure = { error ->
                    _state.update {
                        it.copy(busy = false, message = error.message ?: "Request failed.", messageIsError = true)
                    }
                },
            )
        }
    }
}
