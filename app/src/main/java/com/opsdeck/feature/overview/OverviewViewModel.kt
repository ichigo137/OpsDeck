package com.opsdeck.feature.overview

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.opsdeck.domain.model.Connection
import com.opsdeck.domain.model.ConnectionStatus
import com.opsdeck.domain.model.InfrastructureStatus
import com.opsdeck.domain.model.RenderService
import com.opsdeck.domain.model.SupabaseProject
import com.opsdeck.domain.repository.ConnectionRepository
import com.opsdeck.domain.repository.RenderRepository
import com.opsdeck.domain.repository.SupabaseRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class OverviewUiState(
    val supabaseConnections: List<Connection> = emptyList(),
    val renderConnections: List<Connection> = emptyList(),
    val supabaseProjects: List<SupabaseProject> = emptyList(),
    val renderServices: List<RenderService> = emptyList(),
    val refreshing: Boolean = false,
    val message: String? = null,
) {
    val supabaseConnected: Boolean get() = supabaseConnections.isNotEmpty()
    val renderConnected: Boolean get() = renderConnections.isNotEmpty()
    val hasConnections: Boolean get() = supabaseConnected || renderConnected

    val lastSyncedAt: Long?
        get() = (supabaseConnections + renderConnections).mapNotNull { it.lastSyncedAt }.maxOrNull()

    val supabaseHealth: InfrastructureStatus
        get() = aggregateHealth(
            connections = supabaseConnections,
            statuses = supabaseProjects.map { it.health },
        )

    val renderHealth: InfrastructureStatus
        get() = aggregateHealth(
            connections = renderConnections,
            statuses = renderServices.map { it.health },
        )

    val failedServices: List<RenderService>
        get() = renderServices.filter { it.health == InfrastructureStatus.DOWN }

    val expiredConnections: List<Connection>
        get() = (supabaseConnections + renderConnections).filter { it.status != ConnectionStatus.ACTIVE }
}

private fun aggregateHealth(connections: List<Connection>, statuses: List<InfrastructureStatus>): InfrastructureStatus {
    if (connections.isEmpty()) return InfrastructureStatus.UNKNOWN
    if (connections.any { it.status != ConnectionStatus.ACTIVE }) return InfrastructureStatus.DEGRADED
    if (statuses.isEmpty()) return InfrastructureStatus.OPERATIONAL
    if (statuses.any { it == InfrastructureStatus.DOWN }) return InfrastructureStatus.DOWN
    if (statuses.any { it == InfrastructureStatus.DEGRADED }) return InfrastructureStatus.DEGRADED
    if (statuses.all { it == InfrastructureStatus.UNKNOWN }) return InfrastructureStatus.UNKNOWN
    return InfrastructureStatus.OPERATIONAL
}

@HiltViewModel
class OverviewViewModel @Inject constructor(
    private val connectionRepository: ConnectionRepository,
    supabaseRepository: SupabaseRepository,
    renderRepository: RenderRepository,
) : ViewModel() {

    private val refreshing = MutableStateFlow(false)
    private val message = MutableStateFlow<String?>(null)

    private val data = combine(
        connectionRepository.observeConnections(),
        supabaseRepository.observeProjects(),
        renderRepository.observeServices(),
    ) { connections, projects, services -> Triple(connections, projects, services) }

    val uiState: StateFlow<OverviewUiState> = combine(data, refreshing, message) { (connections, projects, services), isRefreshing, msg ->
        OverviewUiState(
            supabaseConnections = connections.filter { it.provider.name == "SUPABASE" },
            renderConnections = connections.filter { it.provider.name == "RENDER" },
            supabaseProjects = projects,
            renderServices = services,
            refreshing = isRefreshing,
            message = msg,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = OverviewUiState(),
    )

    fun refreshAll() {
        if (refreshing.value) return
        viewModelScope.launch {
            refreshing.value = true
            message.value = null
            val connections = connectionRepository.observeConnections().first()
            if (connections.isEmpty()) {
                message.value = "Add a connection first."
                refreshing.value = false
                return@launch
            }
            val failures = connections.mapNotNull { connection ->
                connectionRepository.refresh(connection.id).exceptionOrNull()?.message
            }
            message.value = when {
                failures.isEmpty() -> "Synced with providers."
                failures.size == 1 -> failures.first()
                else -> "${failures.size} connections could not refresh. Showing cached data."
            }
            refreshing.value = false
        }
    }

    fun dismissMessage() {
        message.value = null
    }
}
