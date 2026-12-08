package com.example.androidai.ui.crorepati

sealed interface CrorepatiScreen {
    data object Topic : CrorepatiScreen
    data object Question : CrorepatiScreen
    data object Result : CrorepatiScreen
}

data class ReportedWrongQuestion(
    val topic: String,
    val question: QuizQuestion,
)

data class QuizQuestion(
    val id: Int,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val aiHint: String,
)

data class AiCrorepatiUiState(
    val screen: CrorepatiScreen = CrorepatiScreen.Topic,
    val availableTopics: List<String> = DEFAULT_TOPICS,
    val selectedPresetTopic: String? = DEFAULT_TOPICS.first(),
    val customTopic: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val questions: List<QuizQuestion> = emptyList(),
    val currentQuestionIndex: Int = 0,
    val selectedOptionIndex: Int? = null,
    val eliminatedOptionIndices: Set<Int> = emptySet(),
    val fiftyFiftyUsed: Boolean = false,
    val askAiUsed: Boolean = false,
    val aiHintMessage: String? = null,
    val hasReportedCurrentQuestion: Boolean = false,
    val correctCount: Int = 0,
    val missedQuestion: QuizQuestion? = null,
    val wonPrize: String = ZERO_PRIZE,
) {
    val activeTopic: String
        get() = customTopic.trim().ifEmpty { selectedPresetTopic.orEmpty() }

    val currentQuestion: QuizQuestion?
        get() = questions.getOrNull(currentQuestionIndex)

    val currentQuestionNumber: Int
        get() = currentQuestionIndex + 1

    val totalQuestions: Int
        get() = questions.size

    val currentPrize: String
        get() = PRIZE_LADDER.getOrElse(currentQuestionIndex) { PRIZE_LADDER.last() }

    val isAnswerRevealed: Boolean
        get() = selectedOptionIndex != null

    val isCurrentAnswerCorrect: Boolean
        get() = selectedOptionIndex != null && selectedOptionIndex == currentQuestion?.correctIndex

    companion object {
        const val ZERO_PRIZE = "₹0"
        val OPTION_LABELS = listOf("A", "B", "C", "D")
        val DEFAULT_TOPICS = listOf(
            "Cricket",
            "Bollywood",
            "Space",
            "Indian history",
            "Food",
            "Geography",
        )
        val PRIZE_LADDER = listOf(
            "₹1,000",
            "₹2,000",
            "₹5,000",
            "₹10,000",
            "₹25,000",
            "₹50,000",
            "₹1,00,000",
            "₹5,00,000",
            "₹12,50,000",
            "₹1,00,00,000",
        )
    }
}
