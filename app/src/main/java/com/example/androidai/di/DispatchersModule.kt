package com.example.androidai.di

import com.example.androidai.domain.common.CoroutineDispatchers
import com.example.androidai.domain.common.DefaultCoroutineDispatchers
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DispatchersModule {

    @Binds
    @Singleton
    abstract fun bindCoroutineDispatchers(
        impl: DefaultCoroutineDispatchers
    ): CoroutineDispatchers
}
