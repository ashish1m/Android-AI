package com.example.androidai.domain.repository

import com.example.androidai.domain.common.DomainResult
import com.example.androidai.domain.model.Question

fun interface QuizRepository {
    suspend fun generateQuestions(topic: String): DomainResult<List<Question>>
}
