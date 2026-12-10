package com.example.androidai.data.repository

import com.example.androidai.domain.common.DomainError
import com.example.androidai.domain.common.DomainResult
import com.example.androidai.domain.model.Question
import com.example.androidai.fakes.TestCoroutineDispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import kotlin.coroutines.ContinuationInterceptor

class FirebaseQuizRepositoryTest {

    @Test
    fun `generateQuestions runs on io dispatcher and maps valid json`() = runTest {
        val ioDispatcher = StandardTestDispatcher(testScheduler)
        var capturedDispatcher: CoroutineDispatcher? = null
        var capturedTopic: String? = null
        val repository = FirebaseQuizRepository(
            dataSource = { topic ->
                capturedDispatcher = currentCoroutineContext()[ContinuationInterceptor] as? CoroutineDispatcher
                capturedTopic = topic
                """
                {
                  "questions": [
                    {
                      "question": "Capital of India?",
                      "options": ["Mumbai", "New Delhi", "Chennai", "Kolkata"],
                      "answer": 1,
                      "explanation": "New Delhi is the capital of India.",
                      "level": "easy"
                    }
                  ]
                }
                """.trimIndent()
            },
            dispatchers = TestCoroutineDispatchers(ioDispatcher),
        )

        val result = repository.generateQuestions("Geography")

        assertSame(ioDispatcher, capturedDispatcher)
        assertEquals("Geography", capturedTopic)
        assertEquals(
            DomainResult.Success(
                listOf(
                    Question(
                        question = "Capital of India?",
                        options = listOf("Mumbai", "New Delhi", "Chennai", "Kolkata"),
                        answer = 1,
                        explanation = "New Delhi is the capital of India.",
                        level = "easy",
                    )
                )
            ),
            result,
        )
    }

    @Test
    fun `generateQuestions returns InvalidResponse when dataSource returns blank or null`() = runTest {
        val dispatchers = TestCoroutineDispatchers(StandardTestDispatcher(testScheduler))
        val repository = FirebaseQuizRepository(
            dataSource = QuizModelDataSource { "   " },
            dispatchers = dispatchers,
        )

        val result = repository.generateQuestions("Space")

        assertTrue(result is DomainResult.Failure)
        assertTrue((result as DomainResult.Failure).error is DomainError.InvalidResponse)
    }

    @Test
    fun `generateQuestions maps IOException to DomainError Network`() = runTest {
        val dispatchers = TestCoroutineDispatchers(StandardTestDispatcher(testScheduler))
        val repository = FirebaseQuizRepository(
            dataSource = QuizModelDataSource { throw IOException("No internet") },
            dispatchers = dispatchers,
        )

        val result = repository.generateQuestions("Space")

        assertEquals(DomainResult.Failure(DomainError.Network("No internet. Connect and tap Retry.")), result)
    }

    @Test(expected = CancellationException::class)
    fun `generateQuestions rethrows CancellationException`() = runTest {
        val dispatchers = TestCoroutineDispatchers(StandardTestDispatcher(testScheduler))
        val repository = FirebaseQuizRepository(
            dataSource = QuizModelDataSource { throw CancellationException("Cancelled") },
            dispatchers = dispatchers,
        )

        repository.generateQuestions("Space")
    }
}
