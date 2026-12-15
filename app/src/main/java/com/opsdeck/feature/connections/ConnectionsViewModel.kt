package com.opsdeck.feature.connections

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.opsdeck.domain.model.Connection
import com.opsdeck.domain.model.Provider
import com.opsdeck.domain.repository.ConnectionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ConnectionsUiState(
    val connections: List<Connection> = emptyList(),
    val busyIds: Set<String> = emptySet(),
    val message: String? = null,
)

@HiltViewModel
class ConnectionsViewModel @Inject constructor(
    private val connectionRepository: ConnectionRepository,
) : ViewModel() {

    private val busyIds = MutableStateFlow<Set<String>>(emptySet())
    private val message = MutableStateFlow<String?>(null)

    val uiState: StateFlow<ConnectionsUiState> =
        combine(connectionRepository.observeConnections(), busyIds, message) { connections, busy, msg ->
            ConnectionsUiState(connections = connections, busyIds = busy, message = msg)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ConnectionsUiState(),
        )

    fun refresh(connectionId: String) {
        if (connectionId in busyIds.value) return
        viewModelScope.launch {
            busyIds.value = busyIds.value + connectionId
            message.value = null
            val failure = connectionRepository.refresh(connectionId).exceptionOrNull()
            message.value = failure?.message ?: "Connection refreshed."
            busyIds.value = busyIds.value - connectionId
        }
    }

    fun disconnect(connectionId: String) {
        viewModelScope.launch {
            connectionRepository.disconnect(connectionId)
            message.value = "Connection removed. Cached data was deleted."
        }
    }

    fun dismissMessage() {
        message.value = null
    }
}

data class AddConnectionUiState(
    val provider: Provider = Provider.SUPABASE,
    val label: String = "",
    val secret: String = "",
    val secretVisible: Boolean = false,
    val submitting: Boolean = false,
    val error: String? = null,
    val connected: Boolean = false,
) {
    val canSubmit: Boolean get() = secret.isNotBlank() && !submitting
}

@HiltViewModel
class AddConnectionViewModel @Inject constructor(
    private val connectionRepository: ConnectionRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val initialProvider: Provider = when (savedStateHandle.get<String>("provider")?.uppercase()) {
        "RENDER" -> Provider.RENDER
        else -> Provider.SUPABASE
    }

    private val state = MutableStateFlow(AddConnectionUiState(provider = initialProvider))
    val uiState: StateFlow<AddConnectionUiState> = state

    fun selectProvider(provider: Provider) {
        state.value = state.value.copy(provider = provider, error = null)
    }

    fun updateLabel(value: String) {
        state.value = state.value.copy(label = value)
    }

    fun updateSecret(value: String) {
        state.value = state.value.copy(secret = value, error = null)
    }

    fun toggleSecretVisibility() {
        state.value = state.value.copy(secretVisible = !state.value.secretVisible)
    }

    fun submit() {
        val current = state.value
        if (!current.canSubmit) return
        viewModelScope.launch {
            state.value = current.copy(submitting = true, error = null)
            val result = connectionRepository.connect(current.provider, current.label, current.secret)
            state.value = result.fold(
                onSuccess = { state.value.copy(submitting = false, connected = true) },
                onFailure = { state.value.copy(submitting = false, error = it.message ?: "Connection failed.") },
            )
        }
    }
}
