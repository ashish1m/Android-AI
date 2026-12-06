package com.example.androidai.di

import com.example.androidai.domain.repository.GenerativeAiRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FakeAndroidGenerativeAiRepository @Inject constructor() : GenerativeAiRepository {
    var tokenCountResult: Int = 7
    var responseChunks: List<String> = listOf("Hello ", "from Hilt!")

    override suspend fun countTokens(prompt: String): Int = tokenCountResult

    override fun generateContentStream(prompt: String): Flow<String> =
        flowOf(*responseChunks.toTypedArray())
}

@Module
@TestInstallIn(
    components = [SingletonComponent::class],
    replaces = [RepositoryModule::class]
)
abstract class FakeRepositoryModule {

    @Binds
    @Singleton
    abstract fun bindGenerativeAiRepository(
        impl: FakeAndroidGenerativeAiRepository
    ): GenerativeAiRepository
}
