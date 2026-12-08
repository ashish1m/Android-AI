package com.example.androidai.ui.crorepati

internal object PreviewQuizData {
    fun questions(topic: String): List<QuizQuestion> = (1..10).map { step ->
        QuizQuestion(
            id = step,
            prompt = "Preview question $step about $topic?",
            options = listOf("Alpha", "Beta", "Gamma", "Delta"),
            correctIndex = (step - 1) % 4,
            explanation = "This preview answer explains the result.",
            aiHint = "The answer is connected to a key fact about $topic.",
        )
    }
}
