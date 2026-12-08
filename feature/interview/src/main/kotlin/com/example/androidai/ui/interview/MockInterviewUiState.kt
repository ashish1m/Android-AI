package com.example.androidai.ui.interview

import com.example.androidai.domain.model.ScorecardFeedback
import com.example.androidai.domain.model.Usage

sealed interface MockInterviewScreen {
    data object Setup : MockInterviewScreen
    data object Interview : MockInterviewScreen
    data object Scorecard : MockInterviewScreen
}

data class InterviewMessage(
    val id: Int,
    val text: String,
    val fromInterviewer: Boolean,
)

data class UiState(
    val screen: MockInterviewScreen = MockInterviewScreen.Setup,
    val selectedTopic: String = InterviewOptions.topics.first(),
    val selectedLevel: String = InterviewOptions.levels[1],
    val answer: String = "",
    val messages: List<InterviewMessage> = emptyList(),
    val questionNumber: Int = 0,
    val isWaiting: Boolean = false,
    val errorMessage: String? = null,
    val totalUsage: Usage = Usage(input = 0, output = 0),
    val requestInputTokens: List<Int> = emptyList(),
    val fullMemoryScorecard: ScorecardFeedback? = null,
    val lastThreeTurnsScorecard: ScorecardFeedback? = null,
)
