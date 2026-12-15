package com.example.androidai.di

import com.example.androidai.data.repository.FirebaseGenerativeAiRepository
import com.example.androidai.data.repository.FirebaseInterviewSessionFactory
import com.example.androidai.data.repository.FirebaseGenerativeModelDataSource
import com.example.androidai.data.repository.FirebaseQuizModelDataSource
import com.example.androidai.data.repository.FirebaseQuizRepository
import com.example.androidai.data.repository.FirebaseQuizHintModelDataSource
import com.example.androidai.data.repository.FirebaseQuizHintRepository
import com.example.androidai.data.repository.QuizHintModelDataSource
import com.example.androidai.data.repository.NanoSummariserSessionFactory
import com.example.androidai.data.repository.FirebaseRawRoastModelFactory
import com.example.androidai.data.repository.FirebaseRoastClientFactory
import com.example.androidai.data.repository.GenerativeModelDataSource
import com.example.androidai.data.repository.QuizModelDataSource
import com.example.androidai.data.repository.RawRoastModelFactory
import com.example.androidai.domain.repository.GenerativeAiRepository
import com.example.androidai.domain.repository.InterviewSessionFactory
import com.example.androidai.domain.repository.QuizRepository
import com.example.androidai.domain.repository.QuizHintRepository
import com.example.androidai.domain.repository.RoastClientFactory
import com.example.androidai.domain.repository.SummariserSessionFactory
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

    @Binds
    @Singleton
    abstract fun bindQuizModelDataSource(
        impl: FirebaseQuizModelDataSource,
    ): QuizModelDataSource

    @Binds
    @Singleton
    abstract fun bindQuizRepository(
        impl: FirebaseQuizRepository,
    ): QuizRepository

    @Binds
    @Singleton
    abstract fun bindQuizHintModelDataSource(
        impl: FirebaseQuizHintModelDataSource,
    ): QuizHintModelDataSource

    @Binds
    @Singleton
    abstract fun bindQuizHintRepository(
        impl: FirebaseQuizHintRepository,
    ): QuizHintRepository

    @Binds
    @Singleton
    abstract fun bindSummariserSessionFactory(
        impl: NanoSummariserSessionFactory,
    ): SummariserSessionFactory
}
