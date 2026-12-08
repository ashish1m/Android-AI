package com.example.androidai.ui.interview

import com.example.androidai.domain.service.InterviewConfig

object InterviewOptions {
    val topics = listOf("Compose", "Coroutines", "Architecture", "Performance", "Testing")
    val levels = listOf("Junior", "Mid", "Senior")
    const val questionCount = InterviewConfig.QUESTION_COUNT
}
