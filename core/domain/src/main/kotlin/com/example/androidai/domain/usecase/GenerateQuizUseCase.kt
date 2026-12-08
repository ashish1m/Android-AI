package com.example.androidai.domain.usecase

import com.example.androidai.domain.common.DomainError
import com.example.androidai.domain.common.DomainResult
import com.example.androidai.domain.model.Question
import com.example.androidai.domain.model.isValid
import com.example.androidai.domain.model.shuffled
import com.example.androidai.domain.repository.QuizRepository
import com.example.androidai.domain.service.QuizConfig
import kotlin.random.Random

class GenerateQuizUseCase(
    private val quizRepository: QuizRepository,
    private val random: Random,
) {
    constructor(quizRepository: QuizRepository) : this(quizRepository, Random.Default)

    suspend operator fun invoke(topic: String): DomainResult<List<Question>> {
        val trimmedTopic = topic.trim()
        if (trimmedTopic.isBlank()) {
            return DomainResult.Failure(DomainError.InvalidState("Topic must not be blank."))
        }

        var lastFailure: DomainError? = null
        repeat(QuizConfig.MAX_GENERATION_ATTEMPTS) {
            when (val result = quizRepository.generateQuestions(trimmedTopic)) {
                is DomainResult.Success -> {
                    val validQuestions = result.value.filter { it.isValid() }
                    if (validQuestions.size >= QuizConfig.QUESTIONS_PER_GAME) {
                        val selected = validQuestions
                            .asSequence()
                            .take(QuizConfig.QUESTIONS_PER_GAME)
                            .map { it.shuffled(random) }
                            .toList()
                        return DomainResult.Success(selected)
                    }
                    lastFailure = DomainError.InvalidResponse(
                        "Generated ${validQuestions.size} valid questions; expected at least ${QuizConfig.QUESTIONS_PER_GAME}.",
                    )
                }

                is DomainResult.Failure -> {
                    if (result.error !is DomainError.InvalidResponse) {
                        return result
                    }
                    lastFailure = result.error
                }
            }
        }

        return DomainResult.Failure(
            lastFailure ?: DomainError.InvalidResponse("Failed to generate quiz questions."),
        )
    }
}
