package com.example.androidai.di

import com.example.androidai.data.repository.FirebaseGenerativeAiRepository
import com.example.androidai.data.repository.FirebaseInterviewSessionFactory
import com.example.androidai.data.repository.FirebaseGenerativeModelDataSource
import com.example.androidai.data.repository.FirebaseRawRoastModelFactory
import com.example.androidai.data.repository.FirebaseRoastClientFactory
import com.example.androidai.data.repository.GenerativeModelDataSource
import com.example.androidai.data.repository.RawRoastModelFactory
import com.example.androidai.domain.repository.GenerativeAiRepository
import com.example.androidai.domain.repository.InterviewSessionFactory
import com.example.androidai.domain.repository.RoastClientFactory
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

    @Binds
    @Singleton
    abstract fun bindRawRoastModelFactory(
        impl: FirebaseRawRoastModelFactory
    ): RawRoastModelFactory

    @Binds
    @Singleton
    abstract fun bindRoastClientFactory(
        impl: FirebaseRoastClientFactory
    ): RoastClientFactory

    @Binds
    @Singleton
    abstract fun bindInterviewSessionFactory(
        impl: FirebaseInterviewSessionFactory,
    ): InterviewSessionFactory
}
