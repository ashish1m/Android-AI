package com.example.androidai.data.repository

import app.cash.turbine.test
import com.example.androidai.fakes.TestCoroutineDispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

private class FakeGenerativeModelDataSource : GenerativeModelDataSource {
    var tokens: Int = 0
    var chunks: Flow<String?> = flowOf()

    override suspend fun countTokens(prompt: String): Int = tokens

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
    fun `countTokens delegates to data source`() = runTest(dispatchers.testDispatcher) {
        dataSource.tokens = 19

        val result = repository.countTokens("Test prompt")

        assertEquals(19, result)
    }

    @Test
    fun `generateContentStream filters out null and empty chunks`() = runTest(dispatchers.testDispatcher) {
        dataSource.chunks = flowOf(null, "", "Hello", null, " Gemini", "")

        repository.generateContentStream("Greet").test {
            assertEquals("Hello", awaitItem())
            assertEquals(" Gemini", awaitItem())
            awaitComplete()
        }
    }
}
