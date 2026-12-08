package com.example.androidai.domain.usecase

import app.cash.turbine.test
import com.example.androidai.domain.common.DomainError
import com.example.androidai.domain.common.DomainResult
import com.example.androidai.fakes.FakeGenerativeAiRepository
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
        repository.streamFlowFactory = {
            flowOf(
                DomainResult.Success("Hello"),
                DomainResult.Success(" "),
                DomainResult.Success("world!"),
            )
        }

        useCase("Say hi").test {
            assertEquals(DomainResult.Success("Hello"), awaitItem())
            assertEquals(DomainResult.Success(" "), awaitItem())
            assertEquals(DomainResult.Success("world!"), awaitItem())
            awaitComplete()
        }
    }

    @Test
    fun `invoke emits DomainResult failure when stream fails`() = runTest {
        repository.streamFlowFactory = {
            flowOf(
                DomainResult.Success("Partial"),
                DomainResult.Failure(DomainError.Network("Stream error")),
            )
        }

        useCase("Fail").test {
            assertEquals(DomainResult.Success("Partial"), awaitItem())
            assertEquals(DomainResult.Failure(DomainError.Network("Stream error")), awaitItem())
            awaitComplete()
        }
    }
}
