package com.example.androidai.domain.usecase

import com.example.androidai.domain.common.DomainError
import com.example.androidai.domain.common.DomainResult
import com.example.androidai.fakes.FakeGenerativeAiRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class CountPromptTokensUseCaseTest {

    private lateinit var repository: FakeGenerativeAiRepository
    private lateinit var useCase: CountPromptTokensUseCase

    @Before
    fun setup() {
        repository = FakeGenerativeAiRepository()
        useCase = CountPromptTokensUseCase(repository)
    }

    @Test
    fun `invoke returns token count from repository`() = runTest {
        repository.tokenCountResult = 42

        val result = useCase("Hello Gemini")

        assertEquals(DomainResult.Success(42), result)
        assertEquals(listOf("Hello Gemini"), repository.recordedPrompts)
    }

    @Test
    fun `invoke returns DomainError failure from repository`() = runTest {
        repository.countTokensError = DomainError.Network("Token count failed")

        val result = useCase("Hello Gemini")

        assertEquals(DomainResult.Failure(DomainError.Network("Token count failed")), result)
    }
}
