package com.example.androidai.domain.usecase

import com.example.androidai.domain.service.pick
import com.example.androidai.domain.service.probabilities
import com.example.androidai.domain.service.scores
import com.example.androidai.domain.service.shortlist
import javax.inject.Inject

class PickSampleWordsUseCase(
    private val picker: (List<Pair<String, Double>>) -> String,
) {
    @Inject
    constructor() : this(::pick)

    operator fun invoke(
        wordScores: Map<String, Double> = scores,
        temperature: Double,
        topK: Int,
        topP: Double,
        count: Int = 20,
    ): Map<String, Int> {
        val allProbabilities = probabilities(wordScores, temperature)
        val shortlisted = shortlist(allProbabilities, topK, topP)
        val counts = linkedMapOf<String, Int>()
        repeat(count) {
            val word = picker(shortlisted)
            counts[word] = (counts[word] ?: 0) + 1
        }
        return counts.entries
            .sortedByDescending { it.value }
            .associate { it.key to it.value }
    }
}
