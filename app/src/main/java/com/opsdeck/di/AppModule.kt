package com.opsdeck.di

import android.content.Context
import androidx.room.Room
import com.opsdeck.data.local.OpsDeckDao
import com.opsdeck.data.local.OpsDeckDatabase
import com.opsdeck.data.remote.RenderApi
import com.opsdeck.data.remote.SupabaseApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class SupabaseRetrofit

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class RenderRetrofit

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .callTimeout(60, TimeUnit.SECONDS)
        .build()

    @Provides
    @Singleton
    @SupabaseRetrofit
    fun provideSupabaseRetrofit(client: OkHttpClient, json: Json): Retrofit = Retrofit.Builder()
        .baseUrl("https://api.supabase.com/")
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    @Provides
    @Singleton
    @RenderRetrofit
    fun provideRenderRetrofit(client: OkHttpClient, json: Json): Retrofit = Retrofit.Builder()
        .baseUrl("https://api.render.com/")
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    @Provides
    @Singleton
    fun provideSupabaseApi(@SupabaseRetrofit retrofit: Retrofit): SupabaseApi =
        retrofit.create(SupabaseApi::class.java)

    @Provides
    @Singleton
    fun provideRenderApi(@RenderRetrofit retrofit: Retrofit): RenderApi =
        retrofit.create(RenderApi::class.java)

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): OpsDeckDatabase =
        Room.databaseBuilder(context, OpsDeckDatabase::class.java, "opsdeck.db").build()

    @Provides
    fun provideDao(database: OpsDeckDatabase): OpsDeckDao = database.dao()
}
