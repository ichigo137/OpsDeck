package com.opsdeck.domain.model

data class ProjectServiceHealth(
    val name: String,
    val status: String,
    val healthy: Boolean,
    val error: String?,
) {
    val health: InfrastructureStatus get() = supabaseProjectStatus(status)
}

data class SqlResultSet(
    val columns: List<String>,
    val rows: List<List<String>>,
    val raw: String? = null,
)

data class DatabaseTable(
    val schema: String,
    val name: String,
)

data class ProjectSecret(
    val name: String,
    val value: String,
    val updatedAt: String?,
)

data class EdgeFunction(
    val id: String,
    val slug: String,
    val name: String,
    val status: String,
    val version: Int,
    val updatedAt: Long?,
)

data class RenderDeploy(
    val id: String,
    val status: String,
    val trigger: String?,
    val commitId: String?,
    val commitMessage: String?,
    val createdAt: String?,
    val finishedAt: String?,
) {
    val isInProgress: Boolean
        get() = status in setOf(
            "created", "queued", "build_in_progress", "update_in_progress", "pre_deploy_in_progress",
        )
    val isLive: Boolean get() = status == "live"
}

data class RenderEnvVar(
    val key: String,
    val value: String,
)

data class RenderLogEntry(
    val id: String,
    val timestamp: String?,
    val message: String,
    val level: String?,
)
