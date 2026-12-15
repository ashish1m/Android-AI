package com.example.androidai.domain.usecase

import com.example.androidai.domain.repository.SummariserSession
import com.example.androidai.domain.repository.SummariserSessionFactory

class CreateSummariserSessionUseCase(
    private val sessionFactory: SummariserSessionFactory,
) {
    operator fun invoke(): SummariserSession = sessionFactory.create()
}
