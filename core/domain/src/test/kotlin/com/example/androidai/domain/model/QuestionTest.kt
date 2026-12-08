package com.example.androidai.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class QuestionTest {

    @Test
    fun `isValid returns true for valid question`() {
        val question = validQuestion()

        assertTrue(question.isValid())
    }

    @Test
    fun `isValid returns false for blank question text`() {
        assertFalse(validQuestion(question = "   ").isValid())
    }

    @Test
    fun `isValid returns false when option count is not 4`() {
        assertFalse(validQuestion(options = listOf("A", "B", "C")).isValid())
        assertFalse(validQuestion(options = listOf("A", "B", "C", "D", "E")).isValid())
    }

    @Test
    fun `isValid returns false when options have case-insensitive or whitespace duplicates`() {
        val duplicateOptions = listOf("Kotlin", " kotlin ", "Java", "Dart")
        assertFalse(validQuestion(options = duplicateOptions).isValid())
    }

    @Test
    fun `isValid returns false when any option is blank`() {
        val blankOption = listOf("Kotlin", "   ", "Java", "Dart")
        assertFalse(validQuestion(options = blankOption).isValid())
    }

    @Test
    fun `isValid returns false when answer index is out of bounds`() {
        assertFalse(validQuestion(answer = -1).isValid())
        assertFalse(validQuestion(answer = 4).isValid())
    }

    @Test
    fun `shuffled keeps all options and tracks correct answer index`() {
        val original = validQuestion(
            options = listOf("Alpha", "Beta", "Gamma", "Delta"),
            answer = 2,
        )

        val shuffled = original.shuffled(Random(42))

        assertEquals(original.options.toSet(), shuffled.options.toSet())
        assertEquals(original.options.size, shuffled.options.size)
        assertEquals("Gamma", shuffled.options[shuffled.answer])
    }

    @Test
    fun `fiftyFifty returns two distinct wrong option indices`() {
        val original = validQuestion(answer = 1)

        val eliminated = original.fiftyFifty(Random(7))

        assertEquals(2, eliminated.size)
        assertFalse(original.answer in eliminated)
        assertTrue(eliminated.all { it in original.options.indices })
    }

    private fun validQuestion(
        question: String = "Which language targets the JVM?",
        options: List<String> = listOf("Kotlin", "Swift", "Rust", "Zig"),
        answer: Int = 0,
    ) = Question(
        question = question,
        options = options,
        answer = answer,
        explanation = "Kotlin runs on the JVM.",
        level = "easy",
    )
}
