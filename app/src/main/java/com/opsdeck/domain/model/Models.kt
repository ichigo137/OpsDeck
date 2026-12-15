package com.opsdeck.domain.model

enum class Provider(val displayName: String) {
    SUPABASE("Supabase"),
    RENDER("Render"),
}

enum class InfrastructureStatus {
    OPERATIONAL,
    DEGRADED,
    DOWN,
    UNKNOWN,
}

enum class ConnectionStatus {
    ACTIVE,
    EXPIRED,
    ERROR,
}

data class Connection(
    val id: String,
    val provider: Provider,
    val label: String,
    val accountSummary: String?,
    val status: ConnectionStatus,
    val lastError: String?,
    val lastSyncedAt: Long?,
    val createdAt: Long,
)

data class SupabaseOrganization(
    val id: String,
    val slug: String,
    val name: String,
    val connectionId: String,
)

data class SupabaseProject(
    val ref: String,
    val organizationId: String,
    val organizationName: String,
    val name: String,
    val region: String,
    val status: String,
    val createdAt: String,
    val dbHost: String?,
    val connectionId: String,
) {
    val health: InfrastructureStatus get() = supabaseProjectStatus(status)
}

data class SupabaseSnapshot(
    val organizations: List<SupabaseOrganization>,
    val projects: List<SupabaseProject>,
)

data class RenderOwner(
    val id: String,
    val name: String,
    val email: String?,
    val type: String?,
    val connectionId: String,
)

data class RenderService(
    val id: String,
    val ownerId: String,
    val ownerName: String,
    val name: String,
    val type: String,
    val region: String?,
    val suspended: Boolean,
    val dashboardUrl: String?,
    val serviceUrl: String?,
    val repo: String?,
    val branch: String?,
    val updatedAt: String?,
    val connectionId: String,
) {
    val health: InfrastructureStatus get() = renderServiceStatus(suspended)
}

data class RenderSnapshot(
    val owners: List<RenderOwner>,
    val services: List<RenderService>,
)

fun supabaseProjectStatus(raw: String): InfrastructureStatus = when (raw.uppercase()) {
    "ACTIVE_HEALTHY" -> InfrastructureStatus.OPERATIONAL
    "ACTIVE_UNHEALTHY", "COMING_UP", "UPGRADING", "RESTORING", "PAUSING", "RESTARTING",
    "RESIZING", "PROMOTING", "RIGHTSIZING" -> InfrastructureStatus.DEGRADED
    "INACTIVE", "INIT_FAILED", "REMOVED", "PAUSE_FAILED", "RESTORE_FAILED", "GOING_DOWN" ->
        InfrastructureStatus.DOWN
    else -> InfrastructureStatus.UNKNOWN
}

fun renderServiceStatus(suspended: Boolean): InfrastructureStatus =
    if (suspended) InfrastructureStatus.DOWN else InfrastructureStatus.OPERATIONAL
