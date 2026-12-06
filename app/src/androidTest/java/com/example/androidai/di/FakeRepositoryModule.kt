package com.example.androidai.di

import com.example.androidai.domain.repository.GenerativeAiRepository
import com.example.androidai.domain.repository.RoastClientFactory
import com.example.androidai.domain.repository.RoastCodeClient
import com.example.androidai.domain.service.Style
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

@Singleton
class FakeAndroidRoastClientFactory @Inject constructor() : RoastClientFactory {
    override fun create(style: Style): RoastCodeClient = RoastCodeClient {
        flowOf("Roast: Test roast.\nFix: val x = 1\nScore: 8/10")
    }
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

    @Binds
    @Singleton
    abstract fun bindRoastClientFactory(
        impl: FakeAndroidRoastClientFactory
    ): RoastClientFactory
}
