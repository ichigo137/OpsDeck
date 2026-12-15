package com.opsdeck.data.repository

import com.opsdeck.core.network.toProviderFailure
import com.opsdeck.data.local.OpsDeckDao
import com.opsdeck.data.local.SupabaseOrganizationEntity
import com.opsdeck.data.local.SupabaseProjectEntity
import com.opsdeck.data.mapper.toDomain
import com.opsdeck.data.remote.SupabaseApi
import com.opsdeck.data.remote.SupabaseQueryBody
import com.opsdeck.data.remote.SupabaseSecretUpsert
import com.opsdeck.domain.model.DatabaseTable
import com.opsdeck.domain.model.EdgeFunction
import com.opsdeck.domain.model.ProjectSecret
import com.opsdeck.domain.model.ProjectServiceHealth
import com.opsdeck.domain.model.Provider
import com.opsdeck.domain.model.SqlResultSet
import com.opsdeck.domain.model.SupabaseOrganization
import com.opsdeck.domain.model.SupabaseProject
import com.opsdeck.domain.model.SupabaseSnapshot
import com.opsdeck.domain.repository.SupabaseRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import retrofit2.HttpException
import retrofit2.Response
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SupabaseRepositoryImpl @Inject constructor(
    private val api: SupabaseApi,
    private val dao: OpsDeckDao,
    private val credentials: CredentialResolver,
) : SupabaseRepository {

    override fun observeOrganizations(): Flow<List<SupabaseOrganization>> =
        dao.observeOrganizations().map { list -> list.map { it.toDomain() } }

    override fun observeProjects(): Flow<List<SupabaseProject>> =
        dao.observeProjects().map { list -> list.map { it.toDomain() } }

    override suspend fun fetchSnapshot(token: String): Result<SupabaseSnapshot> = try {
        val auth = "Bearer $token"
        val organizations = api.organizations(auth).map { dto ->
            val key = dto.slug?.takeIf { it.isNotBlank() } ?: dto.id
            SupabaseOrganizationEntity(
                id = key,
                connectionId = "",
                slug = key,
                name = dto.name.ifBlank { key },
            )
        }.filter { it.id.isNotBlank() }.distinctBy { it.id }

        val organizationNames = organizations.associate { it.id to it.name }

        val projects = api.projects(auth).mapNotNull { dto ->
            val ref = dto.ref?.takeIf { it.isNotBlank() } ?: dto.id?.takeIf { it.isNotBlank() }
                ?: return@mapNotNull null
            val organizationKey = dto.organizationSlug?.takeIf { it.isNotBlank() }
                ?: dto.organizationId?.takeIf { it.isNotBlank() }
                ?: ""
            SupabaseProjectEntity(
                ref = ref,
                connectionId = "",
                organizationId = organizationKey,
                organizationName = organizationNames[organizationKey] ?: organizationKey.ifBlank { "Personal" },
                name = dto.name.ifBlank { ref },
                region = dto.region,
                status = dto.status,
                createdAt = dto.createdAt.orEmpty(),
                dbHost = dto.database?.host,
            )
        }.distinctBy { it.ref }

        Result.success(
            SupabaseSnapshot(
                organizations = organizations.map { it.toDomain() },
                projects = projects.map { it.toDomain() },
            ),
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        Result.failure(e.toProviderFailure(Provider.SUPABASE))
    }

    override suspend fun health(connectionId: String, ref: String): Result<List<ProjectServiceHealth>> =
        guard(connectionId) { auth ->
            api.health(auth, ref, "auth,db,rest,storage,realtime,pooler").map { dto ->
                val status = dto.status?.takeIf { it.isNotBlank() }
                    ?: if (dto.healthy == true) "ACTIVE_HEALTHY" else "UNKNOWN"
                ProjectServiceHealth(
                    name = dto.name.ifBlank { "service" },
                    status = status,
                    healthy = dto.healthy ?: (status == "ACTIVE_HEALTHY"),
                    error = dto.error,
                )
            }
        }

    override suspend fun restartProject(connectionId: String, ref: String): Result<Unit> =
        guard(connectionId) { auth -> api.restartProject(auth, ref).requireSuccess() }

    override suspend fun pauseProject(connectionId: String, ref: String): Result<Unit> =
        guard(connectionId) { auth -> api.pauseProject(auth, ref).requireSuccess() }

    override suspend fun restoreProject(connectionId: String, ref: String): Result<Unit> =
        guard(connectionId) { auth -> api.restoreProject(auth, ref).requireSuccess() }

    override suspend fun deleteProject(connectionId: String, ref: String): Result<Unit> =
        guard(connectionId) { auth -> api.deleteProject(auth, ref).requireSuccess() }

    override suspend fun runSql(
        connectionId: String,
        ref: String,
        sql: String,
        readOnly: Boolean,
    ): Result<SqlResultSet> = guard(connectionId) { auth ->
        api.runQuery(auth, ref, SupabaseQueryBody(query = sql, read_only = readOnly)).toResultSet()
    }

    override suspend fun listTables(connectionId: String, ref: String): Result<List<DatabaseTable>> =
        guard(connectionId) { auth ->
            val sql = "select table_schema, table_name from information_schema.tables " +
                "where table_type in ('BASE TABLE', 'VIEW') " +
                "and table_schema not in ('pg_catalog', 'information_schema') " +
                "order by table_schema, table_name"
            val result = api.runQuery(auth, ref, SupabaseQueryBody(query = sql, read_only = true)).toResultSet()
            val schemaIndex = result.columns.indexOf("table_schema").takeIf { it >= 0 } ?: 0
            val nameIndex = result.columns.indexOf("table_name").takeIf { it >= 0 } ?: 1
            result.rows.mapNotNull { row ->
                val schema = row.getOrNull(schemaIndex)?.takeIf { it != "null" } ?: return@mapNotNull null
                val name = row.getOrNull(nameIndex)?.takeIf { it != "null" } ?: return@mapNotNull null
                DatabaseTable(schema = schema, name = name)
            }
        }

    override suspend fun loadTable(
        connectionId: String,
        ref: String,
        schema: String,
        table: String,
        limit: Int,
    ): Result<SqlResultSet> = guard(connectionId) { auth ->
        val safeSchema = schema.replace("\"", "\"\"")
        val safeTable = table.replace("\"", "\"\"")
        val sql = "select * from \"$safeSchema\".\"$safeTable\" limit ${limit.coerceIn(1, 500)}"
        api.runQuery(auth, ref, SupabaseQueryBody(query = sql, read_only = true)).toResultSet()
    }

    override suspend fun listSecrets(connectionId: String, ref: String): Result<List<ProjectSecret>> =
        guard(connectionId) { auth ->
            api.secrets(auth, ref).map { dto ->
                ProjectSecret(name = dto.name, value = dto.value, updatedAt = dto.updatedAt)
            }
        }

    override suspend fun createSecret(
        connectionId: String,
        ref: String,
        name: String,
        value: String,
    ): Result<Unit> = guard(connectionId) { auth ->
        api.createSecrets(auth, ref, listOf(SupabaseSecretUpsert(name = name, value = value))).requireSuccess()
    }

    override suspend fun deleteSecrets(connectionId: String, ref: String, names: List<String>): Result<Unit> =
        guard(connectionId) { auth -> api.deleteSecrets(auth, ref, names).requireSuccess() }

    override suspend fun listFunctions(connectionId: String, ref: String): Result<List<EdgeFunction>> =
        guard(connectionId) { auth ->
            api.functions(auth, ref).map { dto ->
                EdgeFunction(
                    id = dto.id,
                    slug = dto.slug,
                    name = dto.name.ifBlank { dto.slug },
                    status = dto.status,
                    version = dto.version,
                    updatedAt = dto.updatedAt,
                )
            }
        }

    override suspend fun deleteFunction(connectionId: String, ref: String, slug: String): Result<Unit> =
        guard(connectionId) { auth -> api.deleteFunction(auth, ref, slug).requireSuccess() }

    private suspend fun <T> guard(connectionId: String, block: suspend (String) -> T): Result<T> = try {
        val auth = "Bearer ${credentials.secret(connectionId)}"
        Result.success(block(auth))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        Result.failure(e.toProviderFailure(Provider.SUPABASE))
    }
}

private fun Response<*>.requireSuccess() {
    if (!isSuccessful) throw HttpException(this)
}

private fun JsonElement.display(): String = when (this) {
    is JsonNull -> "null"
    is JsonPrimitive -> content
    else -> toString()
}

private fun JsonElement.toResultSet(): SqlResultSet {
    if (this is JsonArray) {
        if (isEmpty()) return SqlResultSet(emptyList(), emptyList(), null)
        val objects = filterIsInstance<JsonObject>()
        if (objects.isEmpty()) {
            return SqlResultSet(listOf("result"), map { listOf(it.display()) }, null)
        }
        val columns = LinkedHashSet<String>()
        objects.take(50).forEach { columns.addAll(it.keys) }
        val columnList = columns.toList()
        val rows = objects.map { obj -> columnList.map { column -> obj[column]?.display() ?: "null" } }
        return SqlResultSet(columnList, rows, null)
    }
    return SqlResultSet(emptyList(), emptyList(), if (this is JsonNull) "OK (no rows)" else display())
}
