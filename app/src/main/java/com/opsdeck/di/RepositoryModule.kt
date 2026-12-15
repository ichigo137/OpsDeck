package com.opsdeck.di

import com.opsdeck.core.security.CryptoManager
import com.opsdeck.core.security.SecretCipher
import com.opsdeck.data.repository.ConnectionRepositoryImpl
import com.opsdeck.data.repository.RenderRepositoryImpl
import com.opsdeck.data.repository.SupabaseRepositoryImpl
import com.opsdeck.domain.repository.ConnectionRepository
import com.opsdeck.domain.repository.RenderRepository
import com.opsdeck.domain.repository.SupabaseRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindSecretCipher(impl: CryptoManager): SecretCipher

    @Binds
    @Singleton
    abstract fun bindConnectionRepository(impl: ConnectionRepositoryImpl): ConnectionRepository

    @Binds
    @Singleton
    abstract fun bindSupabaseRepository(impl: SupabaseRepositoryImpl): SupabaseRepository

    @Binds
    @Singleton
    abstract fun bindRenderRepository(impl: RenderRepositoryImpl): RenderRepository
}
