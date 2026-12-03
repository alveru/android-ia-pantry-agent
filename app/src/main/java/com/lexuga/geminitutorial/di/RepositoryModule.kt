package com.lexuga.geminitutorial.di

import com.lexuga.geminitutorial.data.ai.GeminiAgentService
import com.lexuga.geminitutorial.data.ai.MultiProviderAgentService
import com.lexuga.geminitutorial.data.local.RoomShoppingRepository
import com.lexuga.geminitutorial.domain.repository.ShoppingRepository
import com.lexuga.geminitutorial.domain.service.AgentService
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
    abstract fun bindShoppingRepository(
        impl: RoomShoppingRepository
    ) : ShoppingRepository

    @Binds
    @Singleton
    abstract fun bindAgentService(
        impl: MultiProviderAgentService
    ) : AgentService

}