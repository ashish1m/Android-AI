package com.example.androidai.data.repository

import app.cash.turbine.test
import com.example.androidai.domain.common.DomainError
import com.example.androidai.domain.common.DomainResult
import com.example.androidai.fakes.TestCoroutineDispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

private class FakeGenerativeModelDataSource : GenerativeModelDataSource {
    var tokens: Int = 0
    var countError: Throwable? = null
    var chunks: Flow<String?> = flowOf()

    override suspend fun countTokens(prompt: String): Int {
        countError?.let { throw it }
        return tokens
    }

    override fun generateContentStream(prompt: String): Flow<String?> = chunks
}

class FirebaseGenerativeAiRepositoryTest {

    private lateinit var dataSource: FakeGenerativeModelDataSource
    private lateinit var dispatchers: TestCoroutineDispatchers
    private lateinit var repository: FirebaseGenerativeAiRepository

    @Before
    fun setup() {
        dataSource = FakeGenerativeModelDataSource()
        dispatchers = TestCoroutineDispatchers()
        repository = FirebaseGenerativeAiRepository(dataSource, dispatchers)
    }

    @Test
    fun `countTokens returns Success with token count from data source`() =
        runTest(dispatchers.testDispatcher) {
            dataSource.tokens = 19

            val result = repository.countTokens("Test prompt")

            assertEquals(DomainResult.Success(19), result)
        }

    @Test
    fun `countTokens maps IOException to DomainError Network`() =
        runTest(dispatchers.testDispatcher) {
            dataSource.countError = IOException("Offline")

            val result = repository.countTokens("Test prompt")

            assertEquals(DomainResult.Failure(DomainError.Network("No internet. Connect and tap Retry.")), result)
        }

    @Test
    fun `countTokens rethrows CancellationException`() = runTest(dispatchers.testDispatcher) {
        dataSource.countError = CancellationException("Cancelled")

        val thrown = runCatching { repository.countTokens("Test prompt") }.exceptionOrNull()

        assertTrue(thrown is CancellationException)
    }

    @Test
    fun `generateContentStream filters out null and empty chunks and maps errors`() =
        runTest(dispatchers.testDispatcher) {
            dataSource.chunks = flow {
                emit(null)
                emit("")
                emit("Hello")
                emit(null)
                emit(" Gemini")
                emit("")
                throw IOException("Dropped")
            }

            repository.generateContentStream("Greet").test {
                assertEquals(DomainResult.Success("Hello"), awaitItem())
                assertEquals(DomainResult.Success(" Gemini"), awaitItem())
                assertEquals(DomainResult.Failure(DomainError.Network("No internet. Connect and tap Retry.")), awaitItem())
                awaitComplete()
            }
        }
}
