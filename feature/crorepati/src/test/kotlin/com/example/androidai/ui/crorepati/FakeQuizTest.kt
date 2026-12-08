package com.example.androidai.ui.crorepati

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FakeQuizTest {

    @Test
    fun `every default topic returns 10 valid four-option questions`() {
        AiCrorepatiUiState.DEFAULT_TOPICS.forEach { topic ->
            val questions = FakeQuiz.getQuestions(topic)
            assertEquals("Expected 10 questions for $topic", 10, questions.size)
            questions.forEach { question ->
                assertTrue("Blank prompt in $topic", question.prompt.isNotBlank())
                assertEquals("Expected 4 options in $topic", 4, question.options.size)
                assertTrue(
                    "Blank option in $topic",
                    question.options.all { it.isNotBlank() },
                )
                assertTrue(
                    "Invalid correctIndex ${question.correctIndex} in $topic",
                    question.correctIndex in 0..3,
                )
                assertTrue("Blank explanation in $topic", question.explanation.isNotBlank())
                assertTrue("Blank AI hint in $topic", question.aiHint.isNotBlank())
            }
        }
    }

    @Test
    fun `custom topic returns 10 valid questions mentioning or tailored to topic`() {
        val questions = FakeQuiz.getQuestions("Quantum Computing")
        assertEquals(10, questions.size)
        assertTrue(questions.all { it.options.size == 4 && it.correctIndex in 0..3 })
        assertTrue(questions.first().prompt.contains("Quantum Computing"))
    }
}
