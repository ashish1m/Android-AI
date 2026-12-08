package com.example.androidai.ui.interview

import com.example.androidai.domain.model.ScorecardFeedback

object InterviewPreviewData {
    val messages = listOf(
        InterviewMessage(
            id = 1,
            text = "Let's talk about recomposition. What are a few common causes of unnecessary recompositions in Compose?",
            fromInterviewer = true,
        ),
        InterviewMessage(
            id = 2,
            text = "I would look for unstable parameters and state being read too high in the tree.",
            fromInterviewer = false,
        ),
        InterviewMessage(
            id = 3,
            text = "Good start. How would you confirm which composables are recomposing and reduce that work?",
            fromInterviewer = true,
        ),
    )

    val requestInputTokens = listOf(128, 246, 410)

    val fullMemoryScorecard = ScorecardFeedback(
        score = "7/10",
        strongest = "Answer 4 connected stable parameters to skipping unnecessary recompositions.",
        weakest = "Answer 2 could be more specific about measuring recomposition frequency.",
        studyNext = "Practice using Layout Inspector and Compose compiler stability reports.",
        inputTokens = 1_240,
    )

    val lastThreeTurnsScorecard = ScorecardFeedback(
        score = "6.5/10",
        strongest = "Answer 4 clearly identified stable parameters.",
        weakest = "Answer 2 did not include a concrete measurement approach.",
        studyNext = "Review Compose compiler stability reports.",
        inputTokens = 420,
    )
}
