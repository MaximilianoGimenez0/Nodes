package com.maxigimenez.nodes.di

import com.maxigimenez.nodes.data.local.SettingsDataStore
import com.maxigimenez.nodes.data.repository.FirebaseAuthRepository
import com.maxigimenez.nodes.data.repository.FirebaseNodeRepository
import com.maxigimenez.nodes.data.repository.FirebaseUserRepository
import com.maxigimenez.nodes.domain.repository.AuthRepository
import com.maxigimenez.nodes.domain.repository.NodeRepository
import com.maxigimenez.nodes.domain.repository.SettingsRepository
import com.maxigimenez.nodes.domain.repository.UserRepository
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
    abstract fun bindAuthRepository(impl: FirebaseAuthRepository): AuthRepository

    @Binds
    @Singleton
    abstract fun bindUserRepository(impl: FirebaseUserRepository): UserRepository

    @Binds
    @Singleton
    abstract fun bindNodeRepository(impl: FirebaseNodeRepository): NodeRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: SettingsDataStore): SettingsRepository
}
