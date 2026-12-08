package com.example.androidai.ui.crorepati

fun interface QuizProvider {
    fun getQuestions(topic: String): List<QuizQuestion>
}
