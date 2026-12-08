package com.example.androidai.domain.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuizConfigTest {

    @Test
    fun `prizes ladder has 10 tiers from 1000 to 1 crore`() {
        assertEquals(QuizConfig.QUESTIONS_PER_GAME, QuizConfig.PRIZES.size)
        assertEquals("₹1,000", QuizConfig.PRIZES.first())
        assertEquals("₹1 crore", QuizConfig.PRIZES.last())
    }

    @Test
    fun `topicPrompt trims topic and adds Topic prefix`() {
        assertEquals("Topic: Space", QuizConfig.topicPrompt("  Space  "))
    }

    @Test
    fun `quizMaster specifies expected quiz rules`() {
        assertTrue(quizMaster.contains("12 questions"))
        assertTrue(quizMaster.contains("4 options"))
        assertTrue(quizMaster.contains("General knowledge"))
    }
}
