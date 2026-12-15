package com.opsdeck.feature.supabase

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.opsdeck.domain.model.Connection
import com.opsdeck.domain.model.Provider
import com.opsdeck.domain.model.SupabaseOrganization
import com.opsdeck.domain.model.SupabaseProject
import com.opsdeck.domain.repository.ConnectionRepository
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

data class OrganizationGroup(
    val organization: SupabaseOrganization,
    val projects: List<SupabaseProject>,
)

data class SupabaseUiState(
    val connections: List<Connection> = emptyList(),
    val groups: List<OrganizationGroup> = emptyList(),
    val refreshing: Boolean = false,
    val message: String? = null,
) {
    val projectCount: Int get() = groups.sumOf { it.projects.size }
    val hasConnections: Boolean get() = connections.isNotEmpty()
    val expiredConnections: List<Connection> get() = connections.filter { it.status.name != "ACTIVE" }
}

@HiltViewModel
class SupabaseViewModel @Inject constructor(
    private val connectionRepository: ConnectionRepository,
    supabaseRepository: SupabaseRepository,
) : ViewModel() {

    private val refreshing = MutableStateFlow(false)
    private val message = MutableStateFlow<String?>(null)

    private val data = combine(
        connectionRepository.observeConnections(Provider.SUPABASE),
        supabaseRepository.observeOrganizations(),
        supabaseRepository.observeProjects(),
    ) { connections, organizations, projects -> Triple(connections, organizations, projects) }

    val uiState: StateFlow<SupabaseUiState> = combine(data, refreshing, message) { (connections, organizations, projects), isRefreshing, msg ->
        val groups = organizations
            .map { org -> OrganizationGroup(org, projects.filter { it.organizationId == org.id }) }
            .sortedBy { it.organization.name.lowercase() }
        SupabaseUiState(
            connections = connections,
            groups = groups,
            refreshing = isRefreshing,
            message = msg,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SupabaseUiState(),
    )

    fun refresh() {
        if (refreshing.value) return
        viewModelScope.launch {
            refreshing.value = true
            message.value = null
            val connections = connectionRepository.observeConnections(Provider.SUPABASE).first()
            if (connections.isEmpty()) {
                message.value = "Connect a Supabase account first."
                refreshing.value = false
                return@launch
            }
            val failures = connections.mapNotNull { connection ->
                connectionRepository.refresh(connection.id).exceptionOrNull()?.message
            }
            message.value = when {
                failures.isEmpty() -> "Supabase data is up to date."
                failures.size == 1 -> failures.first()
                else -> "${failures.size} Supabase connections could not refresh. Showing cached data."
            }
            refreshing.value = false
        }
    }

    fun dismissMessage() {
        message.value = null
    }
}
