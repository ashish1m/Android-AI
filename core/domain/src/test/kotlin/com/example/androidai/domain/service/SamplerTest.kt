package com.example.androidai.domain.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SamplerTest {

    @Test
    fun `probabilities add up to 1 across temperatures`() {
        val temperatures = listOf(0.1, 0.5, 1.0, 1.5, 2.0)

        for (temperature in temperatures) {
            val probs = probabilities(scores, temperature)
            assertEquals(scores.size, probs.size)
            assertEquals(
                "Probabilities should sum to 1.0 at temperature=$temperature",
                1.0,
                probs.sumOf { it.second },
                1e-9,
            )
            assertTrue(probs.all { it.second >= 0.0 })
        }
    }

    @Test
    fun `shortlist probabilities add up to 1 across topK and topP`() {
        val probs = probabilities(scores, temperature = 1.0)

        for (topK in 1..6) {
            for (topP in listOf(0.1, 0.5, 0.8, 1.0)) {
                val kept = shortlist(probs, topK = topK, topP = topP)
                assertTrue(kept.isNotEmpty())
                assertTrue(kept.size <= topK)
                assertEquals(
                    "Shortlist should sum to 1.0 at topK=$topK, topP=$topP",
                    1.0,
                    kept.sumOf { it.second },
                    1e-9,
                )
            }
        }
    }

    @Test
    fun `topK 1 always picks flexible`() {
        val temperatures = listOf(0.1, 1.0, 2.0)

        for (temperature in temperatures) {
            val probs = probabilities(scores, temperature)
            val kept = shortlist(probs, topK = 1, topP = 1.0)

            assertEquals(listOf("flexible" to 1.0), kept)
            repeat(100) {
                assertEquals("flexible", pick(kept))
            }
        }
    }

    @Test
    fun `probabilities are sorted descending by probability`() {
        val probs = probabilities(scores, temperature = 1.0)
        val expectedOrder = listOf("flexible", "open", "fun", "everywhere", "chaotic", "purple")

        assertEquals(expectedOrder, probs.map { it.first })
    }
}
