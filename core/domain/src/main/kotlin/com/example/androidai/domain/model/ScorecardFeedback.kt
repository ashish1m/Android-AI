package com.example.androidai.domain.model

data class ScorecardFeedback(
    val score: String? = null,
    val strongest: String? = null,
    val weakest: String? = null,
    val studyNext: String? = null,
    val plainReply: String? = null,
    val inputTokens: Int = 0,
)
