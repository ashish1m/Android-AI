package com.example.androidai.domain.usecase

import app.cash.turbine.test
import com.example.androidai.fakes.FakeGenerativeAiRepository
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class StreamPromptResponseUseCaseTest {

    private lateinit var repository: FakeGenerativeAiRepository
    private lateinit var useCase: StreamPromptResponseUseCase

    @Before
    fun setup() {
        repository = FakeGenerativeAiRepository()
        useCase = StreamPromptResponseUseCase(repository)
    }

    @Test
    fun `invoke emits chunks from repository stream`() = runTest {
        repository.streamFlowFactory = { flowOf("Hello", " ", "world!") }

        useCase("Say hi").test {
            assertEquals("Hello", awaitItem())
            assertEquals(" ", awaitItem())
            assertEquals("world!", awaitItem())
            awaitComplete()
        }
    }

    @Test
    fun `invoke propagates stream errors`() = runTest {
        repository.streamFlowFactory = {
            flow {
                emit("Partial")
                throw RuntimeException("Stream error")
            }
        }

        useCase("Fail").test {
            assertEquals("Partial", awaitItem())
            val error = awaitError()
            assertEquals("Stream error", error.message)
        }
    }
}
