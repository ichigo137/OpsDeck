package com.opsdeck.data.mapper

import com.opsdeck.data.local.ConnectionEntity
import com.opsdeck.data.local.RenderOwnerEntity
import com.opsdeck.data.local.RenderServiceEntity
import com.opsdeck.data.local.SupabaseOrganizationEntity
import com.opsdeck.data.local.SupabaseProjectEntity
import com.opsdeck.domain.model.Connection
import com.opsdeck.domain.model.ConnectionStatus
import com.opsdeck.domain.model.Provider
import com.opsdeck.domain.model.RenderOwner
import com.opsdeck.domain.model.RenderService
import com.opsdeck.domain.model.SupabaseOrganization
import com.opsdeck.domain.model.SupabaseProject

fun ConnectionEntity.toDomain(): Connection = Connection(
    id = id,
    provider = Provider.valueOf(provider),
    label = label,
    accountSummary = accountSummary,
    status = runCatching { ConnectionStatus.valueOf(status) }.getOrDefault(ConnectionStatus.ERROR),
    lastError = lastError,
    lastSyncedAt = lastSyncedAt,
    createdAt = createdAt,
)

fun SupabaseOrganizationEntity.toDomain(): SupabaseOrganization = SupabaseOrganization(
    id = id,
    slug = slug,
    name = name,
    connectionId = connectionId,
)

fun SupabaseProjectEntity.toDomain(): SupabaseProject = SupabaseProject(
    ref = ref,
    organizationId = organizationId,
    organizationName = organizationName,
    name = name,
    region = region,
    status = status,
    createdAt = createdAt,
    dbHost = dbHost,
    connectionId = connectionId,
)

fun RenderOwnerEntity.toDomain(): RenderOwner = RenderOwner(
    id = id,
    name = name,
    email = email,
    type = type,
    connectionId = connectionId,
)

fun RenderServiceEntity.toDomain(): RenderService = RenderService(
    id = id,
    ownerId = ownerId,
    ownerName = ownerName,
    name = name,
    type = type,
    region = region,
    suspended = suspended,
    dashboardUrl = dashboardUrl,
    serviceUrl = serviceUrl,
    repo = repo,
    branch = branch,
    updatedAt = updatedAt,
    connectionId = connectionId,
)
