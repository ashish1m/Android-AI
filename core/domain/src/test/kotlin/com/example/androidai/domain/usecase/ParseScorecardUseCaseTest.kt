package com.example.androidai.domain.usecase

import com.example.androidai.domain.model.ScorecardFeedback
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ParseScorecardUseCaseTest {

    private val useCase = ParseScorecardUseCase()

    @Test
    fun `parses structured scorecard fields and preserves input tokens`() {
        val reply = """
            Score: 8/10
            Strongest: Answer 4, clear reasoning.
            Weakest: Answer 2, missing example.
            Study next: Compose stability.
        """.trimIndent()

        val result = useCase(reply, inputTokens = 142)

        assertEquals(
            ScorecardFeedback(
                score = "8/10",
                strongest = "Answer 4, clear reasoning.",
                weakest = "Answer 2, missing example.",
                studyNext = "Compose stability.",
                plainReply = null,
                inputTokens = 142,
            ),
            result,
        )
    }

    @Test
    fun `preserves plain reply when any required label is missing`() {
        val plainReply = """
            Score: 8/10
            Strongest: Clear reasoning.
            Study next: Compose performance.
        """.trimIndent()

        val result = useCase(plainReply, inputTokens = 8)

        assertEquals(plainReply, result.plainReply)
        assertNull(result.score)
        assertEquals(8, result.inputTokens)
    }

    @Test
    fun `preserves plain reply when a required label has empty value`() {
        val plainReply = """
            Score: 8/10
            Strongest: 
            Weakest: Answer 2.
            Study next: Testing.
        """.trimIndent()

        val result = useCase(plainReply, inputTokens = 10)

        assertEquals(plainReply, result.plainReply)
        assertNull(result.score)
    }
}
