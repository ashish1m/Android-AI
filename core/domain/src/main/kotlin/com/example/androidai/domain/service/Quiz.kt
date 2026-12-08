package com.example.androidai.domain.service

object QuizConfig {
    const val QUESTIONS_PER_GAME = 10
    const val MAX_GENERATION_ATTEMPTS = 2

    val PRIZES = listOf(
        "₹1,000", "₹2,000", "₹5,000", "₹10,000", "₹20,000",
        "₹50,000", "₹1,00,000", "₹12,50,000", "₹50,00,000", "₹1 crore",
    )

    fun topicPrompt(topic: String): String = "Topic: ${topic.trim()}"
}

val quizMaster = """
    You write questions for a TV-style quiz game.
    - Write 12 questions on the player's topic, from easy to hard.
    - Each question has exactly 4 options, and only one is correct.
    - "answer" is the position of the correct option: 0, 1, 2 or 3.
    - Use well-known facts only. If you are not sure, pick another question.
    - "explanation" is one short sentence on why the answer is right.
    - If the topic is unsafe or makes no sense, use "General knowledge".
""".trimIndent()
