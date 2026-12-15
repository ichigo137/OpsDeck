package com.opsdeck.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SupabaseOrganizationDto(
    val id: String = "",
    val slug: String? = null,
    val name: String = "",
)

@Serializable
data class SupabaseDatabaseDto(
    val host: String? = null,
    val version: String? = null,
)

@Serializable
data class SupabaseProjectDto(
    val id: String? = null,
    val ref: String? = null,
    @SerialName("organization_id") val organizationId: String? = null,
    @SerialName("organization_slug") val organizationSlug: String? = null,
    val name: String = "",
    val region: String = "",
    val status: String = "UNKNOWN",
    @SerialName("created_at") val createdAt: String? = null,
    val database: SupabaseDatabaseDto? = null,
)

@Serializable
data class SupabaseQueryBody(
    val query: String,
    val read_only: Boolean? = null,
    val disable_statement_timeout: Boolean? = null,
)

@Serializable
data class SupabaseHealthDto(
    val name: String = "",
    val healthy: Boolean? = null,
    val status: String? = null,
    val error: String? = null,
)

@Serializable
data class SupabaseSecretDto(
    val name: String = "",
    val value: String = "",
    @SerialName("updated_at") val updatedAt: String? = null,
)

@Serializable
data class SupabaseSecretUpsert(
    val name: String,
    val value: String,
)

@Serializable
data class SupabaseFunctionDto(
    val id: String = "",
    val slug: String = "",
    val name: String = "",
    val status: String = "",
    val version: Int = 0,
    @SerialName("updated_at") val updatedAt: Long? = null,
)

@Serializable
data class RenderOwnerDto(
    val id: String = "",
    val name: String = "",
    val email: String? = null,
    val type: String? = null,
)

@Serializable
data class RenderOwnerEntryDto(
    val cursor: String? = null,
    val owner: RenderOwnerDto,
)

@Serializable
data class RenderServiceDetailsDto(
    val url: String? = null,
    val region: String? = null,
    val runtime: String? = null,
)

@Serializable
data class RenderServiceDto(
    val id: String = "",
    val name: String = "",
    val type: String? = null,
    val ownerId: String? = null,
    val suspended: String? = null,
    val dashboardUrl: String? = null,
    val repo: String? = null,
    val branch: String? = null,
    val updatedAt: String? = null,
    val serviceDetails: RenderServiceDetailsDto? = null,
)

@Serializable
data class RenderServiceEntryDto(
    val cursor: String? = null,
    val service: RenderServiceDto,
)

@Serializable
data class RenderCommitDto(
    val id: String? = null,
    val message: String? = null,
    val createdAt: String? = null,
)

@Serializable
data class RenderImageDto(
    val ref: String? = null,
)

@Serializable
data class RenderDeployDto(
    val id: String = "",
    val status: String = "",
    val trigger: String? = null,
    val commit: RenderCommitDto? = null,
    val image: RenderImageDto? = null,
    val createdAt: String? = null,
    val finishedAt: String? = null,
)

@Serializable
data class RenderDeployEntryDto(
    val cursor: String? = null,
    val deploy: RenderDeployDto,
)

@Serializable
data class RenderTriggerDeployBody(
    val clearCache: String = "do_not_clear",
)

@Serializable
data class RenderRollbackBody(
    val deployId: String,
)

@Serializable
data class RenderScaleBody(
    val numInstances: Int,
)

@Serializable
data class RenderEnvVarDto(
    val key: String = "",
    val value: String = "",
)

@Serializable
data class RenderEnvVarEntryDto(
    val cursor: String? = null,
    val envVar: RenderEnvVarDto,
)

@Serializable
data class RenderEnvVarBody(
    val value: String,
)

@Serializable
data class RenderLogLabelDto(
    val name: String = "",
    val value: String = "",
)

@Serializable
data class RenderLogDto(
    val id: String = "",
    val message: String = "",
    val timestamp: String? = null,
    val labels: List<RenderLogLabelDto> = emptyList(),
)

@Serializable
data class RenderLogsResponseDto(
    val hasMore: Boolean = false,
    val logs: List<RenderLogDto> = emptyList(),
)
