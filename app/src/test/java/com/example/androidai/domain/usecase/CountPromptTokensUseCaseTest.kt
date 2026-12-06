package com.example.androidai.domain.usecase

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

        assertEquals(42, result)
        assertEquals(listOf("Hello Gemini"), repository.recordedPrompts)
    }

    @Test(expected = IllegalStateException::class)
    fun `invoke propagates repository exception`() = runTest {
        repository.countTokensError = IllegalStateException("Token count failed")

        useCase("Hello Gemini")
    }
}
