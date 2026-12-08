package com.example.androidai.domain.usecase

import com.example.androidai.domain.common.DomainError
import com.example.androidai.domain.common.DomainResult
import com.example.androidai.domain.model.Question
import com.example.androidai.domain.repository.QuizRepository
import com.example.androidai.domain.service.QuizConfig
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GenerateQuizUseCaseTest {

    @Test
    fun `blank topic returns InvalidState without calling repository`() = runTest {
        var calls = 0
        val useCase = GenerateQuizUseCase(
            quizRepository = {
                calls++
                DomainResult.Success(emptyList())
            },
            random = Random(1),
        )

        val result = useCase("   ")

        assertEquals(0, calls)
        assertTrue(result is DomainResult.Failure)
        assertTrue((result as DomainResult.Failure).error is DomainError.InvalidState)
    }

    @Test
    fun `filters invalid questions, takes 10, and shuffles options`() = runTest {
        val valid = (1..11).map { index -> validQuestion(index) }
        val invalid = validQuestion(99).copy(options = listOf("Only", "Two"))
        val useCase = GenerateQuizUseCase(
            quizRepository = QuizRepository {
                DomainResult.Success(listOf(invalid) + valid)
            },
            random = Random(123),
        )

        val result = useCase("Space")

        assertTrue(result is DomainResult.Success)
        val questions = (result as DomainResult.Success).value
        assertEquals(QuizConfig.QUESTIONS_PER_GAME, questions.size)
        questions.forEachIndexed { idx, q ->
            val expectedCorrectOption = "Correct ${idx + 1}"
            assertEquals(expectedCorrectOption, q.options[q.answer])
        }
    }

    @Test
    fun `retries once when first attempt has fewer than 10 valid questions`() = runTest {
        var attempts = 0
        val useCase = GenerateQuizUseCase(
            quizRepository = QuizRepository {
                attempts++
                if (attempts == 1) {
                    DomainResult.Success((1..5).map { validQuestion(it) })
                } else {
                    DomainResult.Success((1..10).map { validQuestion(it) })
                }
            },
            random = Random(5),
        )

        val result = useCase("Cricket")

        assertEquals(2, attempts)
        assertTrue(result is DomainResult.Success)
        assertEquals(10, (result as DomainResult.Success).value.size)
    }

    @Test
    fun `fails with InvalidResponse when both attempts return fewer than 10 valid questions`() = runTest {
        var attempts = 0
        val useCase = GenerateQuizUseCase(
            quizRepository = QuizRepository {
                attempts++
                DomainResult.Success((1..4).map { validQuestion(it) })
            },
            random = Random(5),
        )

        val result = useCase("History")

        assertEquals(QuizConfig.MAX_GENERATION_ATTEMPTS, attempts)
        assertTrue(result is DomainResult.Failure)
        assertTrue((result as DomainResult.Failure).error is DomainError.InvalidResponse)
    }

    @Test
    fun `propagates repository failure after attempts`() = runTest {
        val networkError = DomainError.Network("Offline")
        val useCase = GenerateQuizUseCase(
            quizRepository = QuizRepository { DomainResult.Failure(networkError) },
            random = Random(5),
        )

        val result = useCase("Science")

        assertEquals(DomainResult.Failure(networkError), result)
    }

    private fun validQuestion(index: Int) = Question(
        question = "Question $index?",
        options = listOf("Correct $index", "Wrong A $index", "Wrong B $index", "Wrong C $index"),
        answer = 0,
        explanation = "Because $index.",
        level = "easy",
    )
}
