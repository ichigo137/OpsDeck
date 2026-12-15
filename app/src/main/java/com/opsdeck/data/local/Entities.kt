package com.opsdeck.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "connections")
data class ConnectionEntity(
    @PrimaryKey val id: String,
    val provider: String,
    val label: String,
    val accountSummary: String?,
    /** AES-256-GCM payload produced by CryptoManager. Never stored in plaintext. */
    val encryptedSecret: String,
    val status: String,
    val lastError: String?,
    val lastSyncedAt: Long?,
    val createdAt: Long,
)

@Entity(tableName = "supabase_organizations")
data class SupabaseOrganizationEntity(
    @PrimaryKey val id: String,
    val connectionId: String,
    val slug: String,
    val name: String,
)

@Entity(tableName = "supabase_projects")
data class SupabaseProjectEntity(
    @PrimaryKey val ref: String,
    val connectionId: String,
    val organizationId: String,
    val organizationName: String,
    val name: String,
    val region: String,
    val status: String,
    val createdAt: String,
    val dbHost: String?,
)

@Entity(tableName = "render_owners")
data class RenderOwnerEntity(
    @PrimaryKey val id: String,
    val connectionId: String,
    val name: String,
    val email: String?,
    val type: String?,
)

@Entity(tableName = "render_services")
data class RenderServiceEntity(
    @PrimaryKey val id: String,
    val connectionId: String,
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
)
