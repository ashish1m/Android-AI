package com.example.androidai.di

import com.example.androidai.domain.common.DomainResult
import com.example.androidai.domain.model.InterviewMemory
import com.example.androidai.domain.model.InterviewReply
import com.example.androidai.domain.model.Question
import com.example.androidai.domain.model.SummaryRoute
import com.example.androidai.domain.model.SummaryStreamEvent
import com.example.androidai.domain.model.Usage
import com.example.androidai.domain.repository.GenerativeAiRepository
import com.example.androidai.domain.repository.InterviewSession
import com.example.androidai.domain.repository.InterviewSessionFactory
import com.example.androidai.domain.repository.QuizRepository
import com.example.androidai.domain.repository.RoastClientFactory
import com.example.androidai.domain.repository.RoastCodeClient
import com.example.androidai.domain.repository.SummariserSession
import com.example.androidai.domain.repository.SummariserSessionFactory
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

    override suspend fun countTokens(prompt: String): DomainResult<Int> =
        DomainResult.Success(tokenCountResult)

    override fun generateContentStream(prompt: String): Flow<DomainResult<String>> =
        flowOf(*responseChunks.map { DomainResult.Success(it) }.toTypedArray())
}

@Singleton
class FakeAndroidRoastClientFactory @Inject constructor() : RoastClientFactory {
    override fun create(style: Style): RoastCodeClient = RoastCodeClient {
        flowOf(DomainResult.Success("Roast: Test roast.\nFix: val x = 1\nScore: 8/10"))
    }
}

@Singleton
class FakeAndroidInterviewSessionFactory @Inject constructor() : InterviewSessionFactory {
    override fun create(topic: String, level: String): InterviewSession = object : InterviewSession {
        override suspend fun ask(message: String, memory: InterviewMemory): DomainResult<InterviewReply> =
            DomainResult.Success(InterviewReply("What is a Composable?", Usage(input = 1, output = 1)))

        override fun remember(message: String, reply: InterviewReply): DomainResult<Unit> =
            DomainResult.Success(Unit)

        override fun discard(reply: InterviewReply) = Unit
    }
}

@Singleton
class FakeAndroidQuizRepository @Inject constructor() : QuizRepository {
    override suspend fun generateQuestions(topic: String): DomainResult<List<Question>> =
        DomainResult.Success(
            (1..10).map { index ->
                Question(
                    question = "Sample question $index about $topic?",
                    options = listOf("Option A", "Option B", "Option C", "Option D"),
                    answer = 0,
                    explanation = "Sample explanation $index.",
                    level = "easy",
                )
            },
        )
}

@Singleton
class FakeAndroidSummariserSessionFactory @Inject constructor() : SummariserSessionFactory {
    override fun create(): SummariserSession = object : SummariserSession {
        override suspend fun ensureReady(onProgress: (Float) -> Unit): DomainResult<Boolean> =
            DomainResult.Success(true)

        override fun chooseRoute(
            text: String,
            nanoReady: Boolean,
            cloudAllowed: Boolean,
        ): SummaryRoute = SummaryRoute.OnDevice

        override fun summarizeWithFallback(
            text: String,
            cloudAllowed: Boolean,
        ): Flow<DomainResult<SummaryStreamEvent>> = flowOf(
            DomainResult.Success(SummaryStreamEvent.Source("On this phone · Gemini Nano")),
            DomainResult.Success(SummaryStreamEvent.Piece("* Sample summary bullet")),
        )

        override fun summarizeInCloud(text: String): Flow<DomainResult<String>> =
            flowOf(DomainResult.Success("* Sample cloud bullet"))

        override fun close() = Unit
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

    @Binds
    @Singleton
    abstract fun bindInterviewSessionFactory(
        impl: FakeAndroidInterviewSessionFactory,
    ): InterviewSessionFactory

    @Binds
    @Singleton
    abstract fun bindQuizRepository(
        impl: FakeAndroidQuizRepository,
    ): QuizRepository

    @Binds
    @Singleton
    abstract fun bindSummariserSessionFactory(
        impl: FakeAndroidSummariserSessionFactory,
    ): SummariserSessionFactory
}
