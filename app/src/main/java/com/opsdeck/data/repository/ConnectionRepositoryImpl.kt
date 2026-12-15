package com.opsdeck.data.repository

import androidx.room.withTransaction
import com.opsdeck.core.common.plural
import com.opsdeck.core.security.SecretCipher
import com.opsdeck.data.local.ConnectionEntity
import com.opsdeck.data.local.OpsDeckDao
import com.opsdeck.data.local.OpsDeckDatabase
import com.opsdeck.data.local.RenderOwnerEntity
import com.opsdeck.data.local.RenderServiceEntity
import com.opsdeck.data.local.SupabaseOrganizationEntity
import com.opsdeck.data.local.SupabaseProjectEntity
import com.opsdeck.data.mapper.toDomain
import com.opsdeck.domain.model.Connection
import com.opsdeck.domain.model.ConnectionStatus
import com.opsdeck.domain.model.Provider
import com.opsdeck.domain.model.ProviderFailure
import com.opsdeck.domain.model.RenderSnapshot
import com.opsdeck.domain.model.SupabaseSnapshot
import com.opsdeck.domain.repository.ConnectionRepository
import com.opsdeck.domain.repository.RenderRepository
import com.opsdeck.domain.repository.SupabaseRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ConnectionRepositoryImpl @Inject constructor(
    private val dao: OpsDeckDao,
    private val database: OpsDeckDatabase,
    private val cipher: SecretCipher,
    private val supabaseRepository: SupabaseRepository,
    private val renderRepository: RenderRepository,
) : ConnectionRepository {

    override fun observeConnections(): Flow<List<Connection>> =
        dao.observeConnections().map { list -> list.map { it.toDomain() } }

    override fun observeConnections(provider: Provider): Flow<List<Connection>> =
        dao.observeConnectionsByProvider(provider.name).map { list -> list.map { it.toDomain() } }

    override suspend fun connect(provider: Provider, label: String, secret: String): Result<Connection> {
        val credential = secret.trim()
        if (credential.isEmpty()) {
            return Result.failure(ProviderFailure.Remote("Enter a credential first."))
        }
        val displayLabel = label.trim().ifEmpty { "${provider.displayName} account" }

        val snapshot = when (provider) {
            Provider.SUPABASE -> supabaseRepository.fetchSnapshot(credential)
            Provider.RENDER -> renderRepository.fetchSnapshot(credential)
        }
        return snapshot.fold(
            onSuccess = { value ->
                val connectionId = UUID.randomUUID().toString()
                val now = System.currentTimeMillis()
                val encrypted = try {
                    cipher.encrypt(credential)
                } catch (e: Exception) {
                    return Result.failure(
                        ProviderFailure.Remote("Could not protect the credential on this device."),
                    )
                }
                val entity = ConnectionEntity(
                    id = connectionId,
                    provider = provider.name,
                    label = displayLabel,
                    accountSummary = null,
                    encryptedSecret = encrypted,
                    status = ConnectionStatus.ACTIVE.name,
                    lastError = null,
                    lastSyncedAt = now,
                    createdAt = now,
                )
                database.withTransaction {
                    dao.upsertConnection(entity)
                    when (value) {
                        is SupabaseSnapshot -> writeSupabase(connectionId, value)
                        is RenderSnapshot -> writeRender(connectionId, value)
                    }
                    dao.updateConnectionState(
                        id = connectionId,
                        status = ConnectionStatus.ACTIVE.name,
                        lastError = null,
                        lastSyncedAt = now,
                        accountSummary = summaryOf(value),
                    )
                }
                Result.success(dao.getConnection(connectionId)?.toDomain() ?: entity.toDomain())
            },
            onFailure = { Result.failure(it) },
        )
    }

    override suspend fun disconnect(connectionId: String) {
        database.withTransaction {
            dao.deleteOrganizationsFor(connectionId)
            dao.deleteProjectsFor(connectionId)
            dao.deleteOwnersFor(connectionId)
            dao.deleteServicesFor(connectionId)
            dao.deleteConnection(connectionId)
        }
    }

    override suspend fun refresh(connectionId: String): Result<Unit> {
        val entity = dao.getConnection(connectionId)
            ?: return Result.failure(ProviderFailure.Remote("Connection not found."))
        val provider = runCatching { Provider.valueOf(entity.provider) }.getOrNull()
            ?: return Result.failure(ProviderFailure.Remote("Unknown provider."))

        val secret = try {
            cipher.decrypt(entity.encryptedSecret)
        } catch (e: Exception) {
            val failure = ProviderFailure.InvalidCredentials(
                "Stored credential cannot be read. Remove this connection and add it again.",
            )
            dao.updateConnectionState(
                id = entity.id,
                status = ConnectionStatus.EXPIRED.name,
                lastError = failure.message,
                lastSyncedAt = entity.lastSyncedAt,
                accountSummary = entity.accountSummary,
            )
            return Result.failure(failure)
        }

        val snapshot = when (provider) {
            Provider.SUPABASE -> supabaseRepository.fetchSnapshot(secret)
            Provider.RENDER -> renderRepository.fetchSnapshot(secret)
        }

        return snapshot.fold(
            onSuccess = { value ->
                val now = System.currentTimeMillis()
                database.withTransaction {
                    when (value) {
                        is SupabaseSnapshot -> writeSupabase(entity.id, value)
                        is RenderSnapshot -> writeRender(entity.id, value)
                    }
                    dao.updateConnectionState(
                        id = entity.id,
                        status = ConnectionStatus.ACTIVE.name,
                        lastError = null,
                        lastSyncedAt = now,
                        accountSummary = summaryOf(value),
                    )
                }
                Result.success(Unit)
            },
            onFailure = { failure ->
                val expired = failure is ProviderFailure.InvalidCredentials
                dao.updateConnectionState(
                    id = entity.id,
                    status = if (expired) ConnectionStatus.EXPIRED.name else entity.status,
                    lastError = failure.message,
                    lastSyncedAt = entity.lastSyncedAt,
                    accountSummary = entity.accountSummary,
                )
                Result.failure(failure)
            },
        )
    }

    override suspend fun refreshAll() {
        dao.getAllConnections().forEach { connection -> refresh(connection.id) }
    }

    private suspend fun writeSupabase(connectionId: String, snapshot: SupabaseSnapshot) {
        dao.deleteOrganizationsFor(connectionId)
        dao.deleteProjectsFor(connectionId)
        dao.upsertOrganizations(
            snapshot.organizations.map {
                SupabaseOrganizationEntity(
                    id = it.id,
                    connectionId = connectionId,
                    slug = it.slug,
                    name = it.name,
                )
            },
        )
        dao.upsertProjects(
            snapshot.projects.map {
                SupabaseProjectEntity(
                    ref = it.ref,
                    connectionId = connectionId,
                    organizationId = it.organizationId,
                    organizationName = it.organizationName,
                    name = it.name,
                    region = it.region,
                    status = it.status,
                    createdAt = it.createdAt,
                    dbHost = it.dbHost,
                )
            },
        )
    }

    private suspend fun writeRender(connectionId: String, snapshot: RenderSnapshot) {
        dao.deleteOwnersFor(connectionId)
        dao.deleteServicesFor(connectionId)
        dao.upsertOwners(
            snapshot.owners.map {
                RenderOwnerEntity(
                    id = it.id,
                    connectionId = connectionId,
                    name = it.name,
                    email = it.email,
                    type = it.type,
                )
            },
        )
        dao.upsertServices(
            snapshot.services.map {
                RenderServiceEntity(
                    id = it.id,
                    connectionId = connectionId,
                    ownerId = it.ownerId,
                    ownerName = it.ownerName,
                    name = it.name,
                    type = it.type,
                    region = it.region,
                    suspended = it.suspended,
                    dashboardUrl = it.dashboardUrl,
                    serviceUrl = it.serviceUrl,
                    repo = it.repo,
                    branch = it.branch,
                    updatedAt = it.updatedAt,
                )
            },
        )
    }

    private fun summaryOf(snapshot: Any): String = when (snapshot) {
        is SupabaseSnapshot -> "${plural(snapshot.organizations.size, "organization", "organizations")} · " +
            plural(snapshot.projects.size, "project", "projects")
        is RenderSnapshot -> "${plural(snapshot.owners.size, "workspace", "workspaces")} · " +
            plural(snapshot.services.size, "service", "services")
        else -> ""
    }
}
