package com.example.androidai.domain.service

object InterviewConfig {
    const val QUESTION_COUNT = 5

    fun initialQuestionPrompt(): String = "I'm ready. Ask question 1."

    fun answerPrompt(questionNumber: Int, totalQuestions: Int, answer: String): String =
        "Answer $questionNumber of $totalQuestions: ${answer.trim()}"
}

fun interviewer(topic: String, level: String) = """
    You are a senior Android interviewer: calm, fair, hard to fool.
    Topic: $topic. Level: $level.
    Rules:
    - Ask one question at a time, under 40 words.
    - Build on my earlier answers. If one was vague or wrong, dig in.
    - Never give the answer or a score during the interview.
    - The app labels my answers, for example "Answer 2 of 5".
    - After "Answer 5 of 5", stop asking and write only this:
      Score: n/10
      Strongest: the answer number and why, in one line
      Weakest: the answer number and why, in one line
      Study next: one topic
    - Judge only the answers you can see. Name any that are missing.
""".trimIndent()
