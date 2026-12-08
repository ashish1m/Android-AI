package com.example.androidai.domain.usecase

import com.example.androidai.domain.common.DomainResult
import com.example.androidai.domain.model.InterviewMemory
import com.example.androidai.domain.model.InterviewReply
import com.example.androidai.domain.repository.InterviewSession
import com.example.androidai.domain.service.InterviewConfig

class AskInitialInterviewQuestionUseCase {
    suspend operator fun invoke(session: InterviewSession): DomainResult<InterviewReply> {
        val message = InterviewConfig.initialQuestionPrompt()
        val result = session.ask(message, InterviewMemory.FULL)
        if (result is DomainResult.Success) {
            val remembered = session.remember(message, result.value)
            if (remembered is DomainResult.Failure) return remembered
        }
        return result
    }
}

class SubmitInterviewAnswerUseCase {
    suspend operator fun invoke(
        session: InterviewSession,
        questionNumber: Int,
        totalQuestions: Int,
        answer: String,
    ): DomainResult<InterviewReply> {
        val message = InterviewConfig.answerPrompt(questionNumber, totalQuestions, answer)
        val result = session.ask(message, InterviewMemory.FULL)
        if (result is DomainResult.Success) {
            val remembered = session.remember(message, result.value)
            if (remembered is DomainResult.Failure) return remembered
        }
        return result
    }
}

class EvaluateFinalInterviewTurnUseCase {
    suspend operator fun invoke(
        session: InterviewSession,
        questionNumber: Int,
        totalQuestions: Int,
        answer: String,
        memory: InterviewMemory,
    ): DomainResult<InterviewReply> {
        val message = InterviewConfig.answerPrompt(questionNumber, totalQuestions, answer)
        val result = session.ask(message, memory)
        if (result is DomainResult.Success) {
            session.discard(result.value)
        }
        return result
    }
}
