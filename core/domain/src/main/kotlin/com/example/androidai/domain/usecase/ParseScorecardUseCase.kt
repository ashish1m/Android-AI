package com.example.androidai.domain.usecase

import com.example.androidai.domain.model.ScorecardFeedback

class ParseScorecardUseCase {
    operator fun invoke(reply: String, inputTokens: Int): ScorecardFeedback {
        fun field(label: String): String? = reply.lineSequence()
            .map(String::trim)
            .firstOrNull { it.startsWith(label) }
            ?.removePrefix(label)
            ?.trim()
            ?.takeIf(String::isNotEmpty)

        val score = field(SCORE_LABEL)
        val strongest = field(STRONGEST_LABEL)
        val weakest = field(WEAKEST_LABEL)
        val studyNext = field(STUDY_NEXT_LABEL)
        if (score == null || strongest == null || weakest == null || studyNext == null) {
            return ScorecardFeedback(plainReply = reply, inputTokens = inputTokens)
        }
        return ScorecardFeedback(
            score = score,
            strongest = strongest,
            weakest = weakest,
            studyNext = studyNext,
            inputTokens = inputTokens,
        )
    }

    private companion object {
        const val SCORE_LABEL = "Score:"
        const val STRONGEST_LABEL = "Strongest:"
        const val WEAKEST_LABEL = "Weakest:"
        const val STUDY_NEXT_LABEL = "Study next:"
    }
}
