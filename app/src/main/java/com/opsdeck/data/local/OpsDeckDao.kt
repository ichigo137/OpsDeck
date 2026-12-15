package com.opsdeck.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface OpsDeckDao {

    // Connections
    @Query("SELECT * FROM connections ORDER BY createdAt ASC")
    fun observeConnections(): Flow<List<ConnectionEntity>>

    @Query("SELECT * FROM connections WHERE provider = :provider ORDER BY createdAt ASC")
    fun observeConnectionsByProvider(provider: String): Flow<List<ConnectionEntity>>

    @Query("SELECT * FROM connections ORDER BY createdAt ASC")
    suspend fun getAllConnections(): List<ConnectionEntity>

    @Query("SELECT * FROM connections WHERE id = :id")
    suspend fun getConnection(id: String): ConnectionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConnection(connection: ConnectionEntity)

    @Query("DELETE FROM connections WHERE id = :id")
    suspend fun deleteConnection(id: String)

    @Query(
        "UPDATE connections SET status = :status, lastError = :lastError, " +
            "lastSyncedAt = :lastSyncedAt, accountSummary = :accountSummary WHERE id = :id",
    )
    suspend fun updateConnectionState(
        id: String,
        status: String,
        lastError: String?,
        lastSyncedAt: Long?,
        accountSummary: String?,
    )

    // Supabase
    @Query("SELECT * FROM supabase_organizations ORDER BY name ASC")
    fun observeOrganizations(): Flow<List<SupabaseOrganizationEntity>>

    @Query("SELECT * FROM supabase_projects ORDER BY organizationName ASC, name ASC")
    fun observeProjects(): Flow<List<SupabaseProjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOrganizations(organizations: List<SupabaseOrganizationEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProjects(projects: List<SupabaseProjectEntity>)

    @Query("DELETE FROM supabase_organizations WHERE connectionId = :connectionId")
    suspend fun deleteOrganizationsFor(connectionId: String)

    @Query("DELETE FROM supabase_projects WHERE connectionId = :connectionId")
    suspend fun deleteProjectsFor(connectionId: String)

    // Render
    @Query("SELECT * FROM render_owners ORDER BY name ASC")
    fun observeOwners(): Flow<List<RenderOwnerEntity>>

    @Query("SELECT * FROM render_services ORDER BY ownerName ASC, name ASC")
    fun observeServices(): Flow<List<RenderServiceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOwners(owners: List<RenderOwnerEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertServices(services: List<RenderServiceEntity>)

    @Query("DELETE FROM render_owners WHERE connectionId = :connectionId")
    suspend fun deleteOwnersFor(connectionId: String)

    @Query("DELETE FROM render_services WHERE connectionId = :connectionId")
    suspend fun deleteServicesFor(connectionId: String)
}
