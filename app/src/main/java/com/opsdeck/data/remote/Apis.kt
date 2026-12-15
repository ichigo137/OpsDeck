package com.opsdeck.data.remote

import kotlinx.serialization.json.JsonElement
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.HTTP
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Supabase Management API. Base URL: https://api.supabase.com/ */
interface SupabaseApi {
    @GET("v1/organizations")
    suspend fun organizations(@Header("Authorization") authorization: String): List<SupabaseOrganizationDto>

    @GET("v1/projects")
    suspend fun projects(@Header("Authorization") authorization: String): List<SupabaseProjectDto>

    @POST("v1/projects/{ref}/database/query")
    suspend fun runQuery(
        @Header("Authorization") authorization: String,
        @Path("ref") ref: String,
        @Body body: SupabaseQueryBody,
    ): JsonElement

    @GET("v1/projects/{ref}/health")
    suspend fun health(
        @Header("Authorization") authorization: String,
        @Path("ref") ref: String,
        @Query("services") services: String,
    ): List<SupabaseHealthDto>

    @POST("v1/projects/{ref}/restart")
    suspend fun restartProject(
        @Header("Authorization") authorization: String,
        @Path("ref") ref: String,
    ): Response<Unit>

    @POST("v1/projects/{ref}/pause")
    suspend fun pauseProject(
        @Header("Authorization") authorization: String,
        @Path("ref") ref: String,
    ): Response<Unit>

    @POST("v1/projects/{ref}/restore")
    suspend fun restoreProject(
        @Header("Authorization") authorization: String,
        @Path("ref") ref: String,
    ): Response<Unit>

    @DELETE("v1/projects/{ref}")
    suspend fun deleteProject(
        @Header("Authorization") authorization: String,
        @Path("ref") ref: String,
    ): Response<Unit>

    @GET("v1/projects/{ref}/secrets")
    suspend fun secrets(
        @Header("Authorization") authorization: String,
        @Path("ref") ref: String,
    ): List<SupabaseSecretDto>

    @POST("v1/projects/{ref}/secrets")
    suspend fun createSecrets(
        @Header("Authorization") authorization: String,
        @Path("ref") ref: String,
        @Body body: List<SupabaseSecretUpsert>,
    ): Response<Unit>

    @HTTP(method = "DELETE", path = "v1/projects/{ref}/secrets", hasBody = true)
    suspend fun deleteSecrets(
        @Header("Authorization") authorization: String,
        @Path("ref") ref: String,
        @Body names: List<String>,
    ): Response<Unit>

    @GET("v1/projects/{ref}/functions")
    suspend fun functions(
        @Header("Authorization") authorization: String,
        @Path("ref") ref: String,
    ): List<SupabaseFunctionDto>

    @DELETE("v1/projects/{ref}/functions/{slug}")
    suspend fun deleteFunction(
        @Header("Authorization") authorization: String,
        @Path("ref") ref: String,
        @Path("slug") slug: String,
    ): Response<Unit>
}

/** Render REST API. Base URL: https://api.render.com/ */
interface RenderApi {
    @GET("v1/owners")
    suspend fun owners(
        @Header("Authorization") authorization: String,
        @Query("limit") limit: Int = 100,
        @Query("cursor") cursor: String? = null,
    ): List<RenderOwnerEntryDto>

    @GET("v1/services")
    suspend fun services(
        @Header("Authorization") authorization: String,
        @Query("limit") limit: Int = 100,
        @Query("cursor") cursor: String? = null,
    ): List<RenderServiceEntryDto>

    @DELETE("v1/services/{serviceId}")
    suspend fun deleteService(
        @Header("Authorization") authorization: String,
        @Path("serviceId") serviceId: String,
    ): Response<Unit>

    @POST("v1/services/{serviceId}/restart")
    suspend fun restartService(
        @Header("Authorization") authorization: String,
        @Path("serviceId") serviceId: String,
    ): Response<Unit>

    @POST("v1/services/{serviceId}/suspend")
    suspend fun suspendService(
        @Header("Authorization") authorization: String,
        @Path("serviceId") serviceId: String,
    ): Response<Unit>

    @POST("v1/services/{serviceId}/resume")
    suspend fun resumeService(
        @Header("Authorization") authorization: String,
        @Path("serviceId") serviceId: String,
    ): Response<Unit>

    @POST("v1/services/{serviceId}/scale")
    suspend fun scaleService(
        @Header("Authorization") authorization: String,
        @Path("serviceId") serviceId: String,
        @Body body: RenderScaleBody,
    ): Response<Unit>

    @GET("v1/services/{serviceId}/deploys")
    suspend fun deploys(
        @Header("Authorization") authorization: String,
        @Path("serviceId") serviceId: String,
        @Query("limit") limit: Int = 30,
        @Query("cursor") cursor: String? = null,
    ): List<RenderDeployEntryDto>

    @POST("v1/services/{serviceId}/deploys")
    suspend fun triggerDeploy(
        @Header("Authorization") authorization: String,
        @Path("serviceId") serviceId: String,
        @Body body: RenderTriggerDeployBody,
    ): Response<Unit>

    @POST("v1/services/{serviceId}/deploys/{deployId}/cancel")
    suspend fun cancelDeploy(
        @Header("Authorization") authorization: String,
        @Path("serviceId") serviceId: String,
        @Path("deployId") deployId: String,
    ): Response<Unit>

    @POST("v1/services/{serviceId}/rollback")
    suspend fun rollback(
        @Header("Authorization") authorization: String,
        @Path("serviceId") serviceId: String,
        @Body body: RenderRollbackBody,
    ): Response<Unit>

    @GET("v1/services/{serviceId}/env-vars")
    suspend fun envVars(
        @Header("Authorization") authorization: String,
        @Path("serviceId") serviceId: String,
        @Query("limit") limit: Int = 100,
        @Query("cursor") cursor: String? = null,
    ): List<RenderEnvVarEntryDto>

    @PUT("v1/services/{serviceId}/env-vars/{key}")
    suspend fun putEnvVar(
        @Header("Authorization") authorization: String,
        @Path("serviceId") serviceId: String,
        @Path("key") key: String,
        @Body body: RenderEnvVarBody,
    ): Response<Unit>

    @DELETE("v1/services/{serviceId}/env-vars/{key}")
    suspend fun deleteEnvVar(
        @Header("Authorization") authorization: String,
        @Path("serviceId") serviceId: String,
        @Path("key") key: String,
    ): Response<Unit>

    @GET("v1/logs")
    suspend fun logs(
        @Header("Authorization") authorization: String,
        @Query("ownerId") ownerId: String,
        @Query("resource") resource: String,
        @Query("limit") limit: Int = 100,
        @Query("direction") direction: String = "backward",
    ): RenderLogsResponseDto
}
