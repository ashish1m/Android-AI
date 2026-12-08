package com.example.androidai.ui.crorepati

import com.example.androidai.domain.common.DomainResult
import com.example.androidai.domain.model.Question
import com.example.androidai.domain.repository.QuizHintRepository
import com.example.androidai.domain.usecase.GenerateQuizUseCase
import javax.inject.Inject

class FirebaseQuizProvider @Inject constructor(
    private val generateQuizUseCase: GenerateQuizUseCase,
    private val quizHintRepository: QuizHintRepository,
) : QuizProvider {
    override suspend fun getQuestions(topic: String): List<QuizQuestion>? =
        when (val result = generateQuizUseCase(topic)) {
            is DomainResult.Success -> result.value.mapIndexed { index, question ->
                question.toUiQuestion(index)
            }
            is DomainResult.Failure -> null
        }

    override suspend fun getHint(topic: String, question: QuizQuestion): String? =
        quizHintRepository.generateHint(
            topic,
            Question(
                question = question.prompt,
                options = question.options,
                answer = question.correctIndex,
                explanation = question.explanation,
                level = "easy",
            ),
        )

    private fun Question.toUiQuestion(index: Int): QuizQuestion =
        QuizQuestion(
            id = index,
            prompt = question,
            options = options,
            correctIndex = answer,
            explanation = explanation,
            aiHint = "",
        )
}
