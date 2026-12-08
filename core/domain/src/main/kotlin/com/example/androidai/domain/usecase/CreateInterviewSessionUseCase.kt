package com.example.androidai.domain.usecase

import com.example.androidai.domain.repository.InterviewSession
import com.example.androidai.domain.repository.InterviewSessionFactory
class CreateInterviewSessionUseCase(
    private val sessionFactory: InterviewSessionFactory,
) {
    operator fun invoke(topic: String, level: String): InterviewSession =
        sessionFactory.create(topic, level)
}
