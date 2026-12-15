package com.opsdeck.data.repository

import com.opsdeck.core.network.toProviderFailure
import com.opsdeck.data.local.OpsDeckDao
import com.opsdeck.data.local.RenderOwnerEntity
import com.opsdeck.data.local.RenderServiceEntity
import com.opsdeck.data.mapper.toDomain
import com.opsdeck.data.remote.RenderApi
import com.opsdeck.data.remote.RenderEnvVarBody
import com.opsdeck.data.remote.RenderOwnerEntryDto
import com.opsdeck.data.remote.RenderRollbackBody
import com.opsdeck.data.remote.RenderScaleBody
import com.opsdeck.data.remote.RenderServiceEntryDto
import com.opsdeck.data.remote.RenderTriggerDeployBody
import com.opsdeck.domain.model.Provider
import com.opsdeck.domain.model.RenderDeploy
import com.opsdeck.domain.model.RenderEnvVar
import com.opsdeck.domain.model.RenderLogEntry
import com.opsdeck.domain.model.RenderOwner
import com.opsdeck.domain.model.RenderService
import com.opsdeck.domain.model.RenderSnapshot
import com.opsdeck.domain.repository.RenderRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import retrofit2.HttpException
import retrofit2.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RenderRepositoryImpl @Inject constructor(
    private val api: RenderApi,
    private val dao: OpsDeckDao,
    private val credentials: CredentialResolver,
) : RenderRepository {

    override fun observeOwners(): Flow<List<RenderOwner>> =
        dao.observeOwners().map { list -> list.map { it.toDomain() } }

    override fun observeServices(): Flow<List<RenderService>> =
        dao.observeServices().map { list -> list.map { it.toDomain() } }

    override suspend fun fetchSnapshot(apiKey: String): Result<RenderSnapshot> = try {
        val auth = "Bearer $apiKey"

        val owners = mutableListOf<RenderOwnerEntity>()
        var ownerCursor: String? = null
        var ownerPages = 0
        do {
            val page: List<RenderOwnerEntryDto> = api.owners(auth, PAGE_SIZE, ownerCursor)
            page.mapNotNullTo(owners) { entry ->
                val id = entry.owner.id.takeIf { it.isNotBlank() } ?: return@mapNotNullTo null
                RenderOwnerEntity(
                    id = id,
                    connectionId = "",
                    name = entry.owner.name.ifBlank { id },
                    email = entry.owner.email,
                    type = entry.owner.type,
                )
            }
            val next = page.lastOrNull()?.cursor
            ownerCursor = if (next != null && next != ownerCursor && page.isNotEmpty()) next else null
            ownerPages++
        } while (ownerCursor != null && ownerPages < MAX_PAGES)
        val uniqueOwners = owners.distinctBy { it.id }

        val ownerNames = uniqueOwners.associate { it.id to it.name }
        val defaultOwnerId = uniqueOwners.firstOrNull()?.id.orEmpty()

        val services = mutableListOf<RenderServiceEntity>()
        var serviceCursor: String? = null
        var servicePages = 0
        do {
            val page: List<RenderServiceEntryDto> = api.services(auth, PAGE_SIZE, serviceCursor)
            page.mapNotNullTo(services) { entry ->
                val dto = entry.service
                val id = dto.id.takeIf { it.isNotBlank() } ?: return@mapNotNullTo null
                val ownerId = dto.ownerId?.takeIf { it.isNotBlank() } ?: defaultOwnerId
                RenderServiceEntity(
                    id = id,
                    connectionId = "",
                    ownerId = ownerId,
                    ownerName = ownerNames[ownerId] ?: "Workspace",
                    name = dto.name.ifBlank { id },
                    type = dto.type.orEmpty().ifBlank { "service" },
                    region = dto.serviceDetails?.region,
                    suspended = dto.suspended.equals("suspended", ignoreCase = true),
                    dashboardUrl = dto.dashboardUrl,
                    serviceUrl = dto.serviceDetails?.url,
                    repo = dto.repo,
                    branch = dto.branch,
                    updatedAt = dto.updatedAt,
                )
            }
            val next = page.lastOrNull()?.cursor
            serviceCursor = if (next != null && next != serviceCursor && page.isNotEmpty()) next else null
            servicePages++
        } while (serviceCursor != null && servicePages < MAX_PAGES)

        Result.success(
            RenderSnapshot(
                owners = uniqueOwners.map { it.toDomain() },
                services = services.distinctBy { it.id }.map { it.toDomain() },
            ),
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        Result.failure(e.toProviderFailure(Provider.RENDER))
    }

    override suspend fun restartService(connectionId: String, serviceId: String): Result<Unit> =
        guard(connectionId) { auth -> api.restartService(auth, serviceId).requireSuccess() }

    override suspend fun suspendService(connectionId: String, serviceId: String): Result<Unit> =
        guard(connectionId) { auth -> api.suspendService(auth, serviceId).requireSuccess() }

    override suspend fun resumeService(connectionId: String, serviceId: String): Result<Unit> =
        guard(connectionId) { auth -> api.resumeService(auth, serviceId).requireSuccess() }

    override suspend fun scaleService(
        connectionId: String,
        serviceId: String,
        numInstances: Int,
    ): Result<Unit> = guard(connectionId) { auth ->
        api.scaleService(auth, serviceId, RenderScaleBody(numInstances)).requireSuccess()
    }

    override suspend fun deleteService(connectionId: String, serviceId: String): Result<Unit> =
        guard(connectionId) { auth -> api.deleteService(auth, serviceId).requireSuccess() }

    override suspend fun deploys(connectionId: String, serviceId: String): Result<List<RenderDeploy>> =
        guard(connectionId) { auth ->
            api.deploys(auth, serviceId, limit = 30).mapNotNull { entry ->
                val dto = entry.deploy
                if (dto.id.isBlank()) return@mapNotNull null
                RenderDeploy(
                    id = dto.id,
                    status = dto.status.ifBlank { "unknown" },
                    trigger = dto.trigger,
                    commitId = dto.commit?.id,
                    commitMessage = dto.commit?.message,
                    createdAt = dto.createdAt,
                    finishedAt = dto.finishedAt,
                )
            }
        }

    override suspend fun triggerDeploy(
        connectionId: String,
        serviceId: String,
        clearCache: Boolean,
    ): Result<Unit> = guard(connectionId) { auth ->
        val body = RenderTriggerDeployBody(clearCache = if (clearCache) "clear" else "do_not_clear")
        api.triggerDeploy(auth, serviceId, body).requireSuccess()
    }

    override suspend fun cancelDeploy(connectionId: String, serviceId: String, deployId: String): Result<Unit> =
        guard(connectionId) { auth -> api.cancelDeploy(auth, serviceId, deployId).requireSuccess() }

    override suspend fun rollback(connectionId: String, serviceId: String, deployId: String): Result<Unit> =
        guard(connectionId) { auth ->
            api.rollback(auth, serviceId, RenderRollbackBody(deployId)).requireSuccess()
        }

    override suspend fun envVars(connectionId: String, serviceId: String): Result<List<RenderEnvVar>> =
        guard(connectionId) { auth ->
            val result = mutableListOf<RenderEnvVar>()
            var cursor: String? = null
            var pages = 0
            do {
                val page = api.envVars(auth, serviceId, limit = 100, cursor = cursor)
                page.forEach { entry ->
                    if (entry.envVar.key.isNotBlank()) {
                        result.add(RenderEnvVar(key = entry.envVar.key, value = entry.envVar.value))
                    }
                }
                val next = page.lastOrNull()?.cursor
                cursor = if (next != null && next != cursor && page.isNotEmpty()) next else null
                pages++
            } while (cursor != null && pages < MAX_PAGES)
            result.distinctBy { it.key }.sortedBy { it.key }
        }

    override suspend fun putEnvVar(
        connectionId: String,
        serviceId: String,
        key: String,
        value: String,
    ): Result<Unit> = guard(connectionId) { auth ->
        api.putEnvVar(auth, serviceId, key, RenderEnvVarBody(value)).requireSuccess()
    }

    override suspend fun deleteEnvVar(connectionId: String, serviceId: String, key: String): Result<Unit> =
        guard(connectionId) { auth -> api.deleteEnvVar(auth, serviceId, key).requireSuccess() }

    override suspend fun logs(
        connectionId: String,
        ownerId: String,
        serviceId: String,
    ): Result<List<RenderLogEntry>> = guard(connectionId) { auth ->
        val response = api.logs(auth, ownerId = ownerId, resource = serviceId, limit = 100)
        response.logs.map { dto ->
            RenderLogEntry(
                id = dto.id,
                timestamp = dto.timestamp,
                message = dto.message,
                level = dto.labels.firstOrNull { it.name == "level" }?.value,
            )
        }
    }

    private suspend fun <T> guard(connectionId: String, block: suspend (String) -> T): Result<T> = try {
        val auth = "Bearer ${credentials.secret(connectionId)}"
        Result.success(block(auth))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        Result.failure(e.toProviderFailure(Provider.RENDER))
    }

    companion object {
        private const val PAGE_SIZE = 100
        private const val MAX_PAGES = 20
    }
}

private fun Response<*>.requireSuccess() {
    if (!isSuccessful) throw HttpException(this)
}
