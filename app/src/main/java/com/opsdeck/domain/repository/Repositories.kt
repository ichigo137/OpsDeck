package com.opsdeck.domain.repository

import com.opsdeck.domain.model.Connection
import com.opsdeck.domain.model.DatabaseTable
import com.opsdeck.domain.model.EdgeFunction
import com.opsdeck.domain.model.ProjectSecret
import com.opsdeck.domain.model.ProjectServiceHealth
import com.opsdeck.domain.model.Provider
import com.opsdeck.domain.model.RenderDeploy
import com.opsdeck.domain.model.RenderEnvVar
import com.opsdeck.domain.model.RenderLogEntry
import com.opsdeck.domain.model.RenderOwner
import com.opsdeck.domain.model.RenderService
import com.opsdeck.domain.model.RenderSnapshot
import com.opsdeck.domain.model.SqlResultSet
import com.opsdeck.domain.model.SupabaseOrganization
import com.opsdeck.domain.model.SupabaseProject
import com.opsdeck.domain.model.SupabaseSnapshot
import kotlinx.coroutines.flow.Flow

interface ConnectionRepository {
    fun observeConnections(): Flow<List<Connection>>
    fun observeConnections(provider: Provider): Flow<List<Connection>>
    suspend fun connect(provider: Provider, label: String, secret: String): Result<Connection>
    suspend fun disconnect(connectionId: String)
    suspend fun refresh(connectionId: String): Result<Unit>
    suspend fun refreshAll()
}

interface SupabaseRepository {
    fun observeOrganizations(): Flow<List<SupabaseOrganization>>
    fun observeProjects(): Flow<List<SupabaseProject>>
    suspend fun fetchSnapshot(token: String): Result<SupabaseSnapshot>

    suspend fun health(connectionId: String, ref: String): Result<List<ProjectServiceHealth>>
    suspend fun restartProject(connectionId: String, ref: String): Result<Unit>
    suspend fun pauseProject(connectionId: String, ref: String): Result<Unit>
    suspend fun restoreProject(connectionId: String, ref: String): Result<Unit>
    suspend fun deleteProject(connectionId: String, ref: String): Result<Unit>
    suspend fun runSql(connectionId: String, ref: String, sql: String, readOnly: Boolean): Result<SqlResultSet>
    suspend fun listTables(connectionId: String, ref: String): Result<List<DatabaseTable>>
    suspend fun loadTable(
        connectionId: String,
        ref: String,
        schema: String,
        table: String,
        limit: Int = 100,
    ): Result<SqlResultSet>
    suspend fun listSecrets(connectionId: String, ref: String): Result<List<ProjectSecret>>
    suspend fun createSecret(connectionId: String, ref: String, name: String, value: String): Result<Unit>
    suspend fun deleteSecrets(connectionId: String, ref: String, names: List<String>): Result<Unit>
    suspend fun listFunctions(connectionId: String, ref: String): Result<List<EdgeFunction>>
    suspend fun deleteFunction(connectionId: String, ref: String, slug: String): Result<Unit>
}

interface RenderRepository {
    fun observeOwners(): Flow<List<RenderOwner>>
    fun observeServices(): Flow<List<RenderService>>
    suspend fun fetchSnapshot(apiKey: String): Result<RenderSnapshot>

    suspend fun restartService(connectionId: String, serviceId: String): Result<Unit>
    suspend fun suspendService(connectionId: String, serviceId: String): Result<Unit>
    suspend fun resumeService(connectionId: String, serviceId: String): Result<Unit>
    suspend fun scaleService(connectionId: String, serviceId: String, numInstances: Int): Result<Unit>
    suspend fun deleteService(connectionId: String, serviceId: String): Result<Unit>
    suspend fun deploys(connectionId: String, serviceId: String): Result<List<RenderDeploy>>
    suspend fun triggerDeploy(connectionId: String, serviceId: String, clearCache: Boolean): Result<Unit>
    suspend fun cancelDeploy(connectionId: String, serviceId: String, deployId: String): Result<Unit>
    suspend fun rollback(connectionId: String, serviceId: String, deployId: String): Result<Unit>
    suspend fun envVars(connectionId: String, serviceId: String): Result<List<RenderEnvVar>>
    suspend fun putEnvVar(connectionId: String, serviceId: String, key: String, value: String): Result<Unit>
    suspend fun deleteEnvVar(connectionId: String, serviceId: String, key: String): Result<Unit>
    suspend fun logs(connectionId: String, ownerId: String, serviceId: String): Result<List<RenderLogEntry>>
}
