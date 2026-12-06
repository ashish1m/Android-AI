package com.example.androidai.domain.usecase

import com.example.androidai.domain.model.WordProbability
import com.example.androidai.domain.service.probabilities
import com.example.androidai.domain.service.scores
import com.example.androidai.domain.service.shortlist
import javax.inject.Inject

class EvaluateSamplingUseCase @Inject constructor() {

    operator fun invoke(
        wordScores: Map<String, Double> = scores,
        temperature: Double,
        topK: Int,
        topP: Double,
    ): List<WordProbability> {
        val allProbabilities = probabilities(wordScores, temperature)
        val shortlistedProbabilities = shortlist(allProbabilities, topK, topP).toMap()

        return allProbabilities.map { [word, rawProbability] ->
            val keptProbability = shortlistedProbabilities[word]
            WordProbability(
                word = word,
                probability = keptProbability ?: rawProbability,
                isIncluded = keptProbability != null,
            )
        }
    }
}
