package com.opsdeck.feature.render

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.opsdeck.domain.model.Connection
import com.opsdeck.domain.model.Provider
import com.opsdeck.domain.model.RenderOwner
import com.opsdeck.domain.model.RenderService
import com.opsdeck.domain.repository.ConnectionRepository
import com.opsdeck.domain.repository.RenderRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WorkspaceGroup(
    val owner: RenderOwner,
    val services: List<RenderService>,
)

data class RenderUiState(
    val connections: List<Connection> = emptyList(),
    val groups: List<WorkspaceGroup> = emptyList(),
    val refreshing: Boolean = false,
    val message: String? = null,
) {
    val serviceCount: Int get() = groups.sumOf { it.services.size }
    val hasConnections: Boolean get() = connections.isNotEmpty()
}

@HiltViewModel
class RenderViewModel @Inject constructor(
    private val connectionRepository: ConnectionRepository,
    renderRepository: RenderRepository,
) : ViewModel() {

    private val refreshing = MutableStateFlow(false)
    private val message = MutableStateFlow<String?>(null)

    private val data = combine(
        connectionRepository.observeConnections(Provider.RENDER),
        renderRepository.observeOwners(),
        renderRepository.observeServices(),
    ) { connections, owners, services -> Triple(connections, owners, services) }

    val uiState: StateFlow<RenderUiState> = combine(data, refreshing, message) { (connections, owners, services), isRefreshing, msg ->
        val groups = owners
            .map { owner -> WorkspaceGroup(owner, services.filter { it.ownerId == owner.id }) }
            .sortedBy { it.owner.name.lowercase() }
        RenderUiState(
            connections = connections,
            groups = groups,
            refreshing = isRefreshing,
            message = msg,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RenderUiState(),
    )

    fun refresh() {
        if (refreshing.value) return
        viewModelScope.launch {
            refreshing.value = true
            message.value = null
            val connections = connectionRepository.observeConnections(Provider.RENDER).first()
            if (connections.isEmpty()) {
                message.value = "Connect a Render account first."
                refreshing.value = false
                return@launch
            }
            val failures = connections.mapNotNull { connection ->
                connectionRepository.refresh(connection.id).exceptionOrNull()?.message
            }
            message.value = when {
                failures.isEmpty() -> "Render data is up to date."
                failures.size == 1 -> failures.first()
                else -> "${failures.size} Render connections could not refresh. Showing cached data."
            }
            refreshing.value = false
        }
    }

    fun dismissMessage() {
        message.value = null
    }
}
