package com.example.androidai.data.mapper

import com.example.androidai.domain.common.DomainError
import com.example.androidai.domain.common.DomainResult
import com.example.androidai.domain.model.Question
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuizJsonMapperTest {

    @Test
    fun `parse extracts questions from valid json including escaped characters`() {
        val json = """
            {
              "questions": [
                {
                  "question": "Which planet is known as the \"Red Planet\"?",
                  "options": ["Venus", "Mars", "Jupiter", "Saturn"],
                  "answer": 1,
                  "explanation": "Iron oxide gives Mars its reddish color.",
                  "level": "easy"
                }
              ]
            }
        """.trimIndent()

        val result = QuizJsonMapper.parse(json)

        assertEquals(
            DomainResult.Success(
                listOf(
                    Question(
                        question = "Which planet is known as the \"Red Planet\"?",
                        options = listOf("Venus", "Mars", "Jupiter", "Saturn"),
                        answer = 1,
                        explanation = "Iron oxide gives Mars its reddish color.",
                        level = "easy",
                    )
                )
            ),
            result,
        )
    }

    @Test
    fun `parse returns InvalidResponse on malformed json`() {
        val result = QuizJsonMapper.parse("{not valid json")

        assertTrue(result is DomainResult.Failure)
        assertTrue((result as DomainResult.Failure).error is DomainError.InvalidResponse)
    }

    @Test
    fun `parse returns InvalidResponse when questions array is missing or wrong type`() {
        val result = QuizJsonMapper.parse("""{"items": []}""")

        assertTrue(result is DomainResult.Failure)
        assertTrue((result as DomainResult.Failure).error is DomainError.InvalidResponse)
    }

    @Test
    fun `parse returns InvalidResponse when a question is missing required fields`() {
        val json = """
            {
              "questions": [
                {
                  "question": "Incomplete?",
                  "options": ["A", "B", "C", "D"]
                }
              ]
            }
        """.trimIndent()

        val result = QuizJsonMapper.parse(json)

        assertTrue(result is DomainResult.Failure)
        assertTrue((result as DomainResult.Failure).error is DomainError.InvalidResponse)
    }
}
