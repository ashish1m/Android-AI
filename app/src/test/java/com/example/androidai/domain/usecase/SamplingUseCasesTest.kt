package com.example.androidai.domain.usecase

import com.example.androidai.domain.service.scores
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SamplingUseCasesTest {

    private val evaluateSampling = EvaluateSamplingUseCase()
    private val pickSampleWords = PickSampleWordsUseCase()

    @Test
    fun `evaluateSampling returns all words and marks excluded words by topK`() {
        val result = evaluateSampling(
            wordScores = scores,
            temperature = 1.0,
            topK = 2,
            topP = 1.0,
        )

        assertEquals(scores.size, result.size)
        val included = result.filter { it.isIncluded }
        val excluded = result.filterNot { it.isIncluded }

        assertEquals(listOf("flexible", "open"), included.map { it.word })
        assertEquals(listOf("fun", "everywhere", "chaotic", "purple"), excluded.map { it.word })
        assertEquals(1.0, included.sumOf { it.probability }, 1e-9)
        assertTrue(excluded.all { it.probability > 0.0 })
    }

    @Test
    fun `evaluateSampling marks excluded words by topP`() {
        val result = evaluateSampling(
            wordScores = scores,
            temperature = 1.0,
            topK = 6,
            topP = 0.5,
        )

        // At temp 1.0, "flexible" is ~0.426, "open" is ~0.285 (cumulative reaches > 0.5 after open)
        val included = result.filter { it.isIncluded }
        assertEquals(listOf("flexible", "open"), included.map { it.word })
        assertFalse(result.first { it.word == "fun" }.isIncluded)
        assertEquals(1.0, included.sumOf { it.probability }, 1e-9)
    }

    @Test
    fun `pickSampleWords picks 20 words and topK 1 always picks flexible 20 times`() {
        val counts = pickSampleWords(
            wordScores = scores,
            temperature = 1.0,
            topK = 1,
            topP = 1.0,
            count = 20,
        )

        assertEquals(mapOf("flexible" to 20), counts)
        assertEquals(20, counts.values.sum())
    }

    @Test
    fun `pickSampleWords total count equals requested count`() {
        val counts = pickSampleWords(
            wordScores = scores,
            temperature = 1.5,
            topK = 6,
            topP = 1.0,
            count = 20,
        )

        assertEquals(20, counts.values.sum())
        assertTrue(counts.keys.all { it in scores.keys })
    }
}
