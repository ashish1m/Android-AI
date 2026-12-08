package com.example.androidai.domain.repository

import com.example.androidai.domain.model.Question

fun interface QuizHintRepository {
    suspend fun generateHint(topic: String, question: Question): String?
}
