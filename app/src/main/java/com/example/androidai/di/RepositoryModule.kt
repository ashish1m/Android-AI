package com.example.androidai.di

import com.example.androidai.data.repository.FirebaseGenerativeAiRepository
import com.example.androidai.data.repository.FirebaseGenerativeModelDataSource
import com.example.androidai.data.repository.GenerativeModelDataSource
import com.example.androidai.domain.repository.GenerativeAiRepository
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
    abstract fun bindGenerativeModelDataSource(
        impl: FirebaseGenerativeModelDataSource
    ): GenerativeModelDataSource

    @Binds
    @Singleton
    abstract fun bindGenerativeAiRepository(
        impl: FirebaseGenerativeAiRepository
    ): GenerativeAiRepository
}
