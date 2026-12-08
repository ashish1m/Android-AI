package com.example.androidai.ui.crorepati

fun interface QuizProvider {
    suspend fun getQuestions(topic: String): List<QuizQuestion>?

    suspend fun getHint(topic: String, question: QuizQuestion): String? = null
}
