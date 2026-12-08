package com.example.androidai.domain.model

import kotlin.random.Random

data class Question(
    val question: String,
    val options: List<String>,
    val answer: Int,
    val explanation: String,
    val level: String,
)

fun Question.isValid(): Boolean =
    question.isNotBlank() &&
        options.size == 4 &&
        options.all { it.isNotBlank() } &&
        options.map { it.trim().lowercase() }.distinct().size == 4 &&
        answer in 0..3

fun Question.shuffled(random: Random = Random.Default): Question {
    val order = options.indices.shuffled(random)
    return copy(
        options = order.map { options[it] },
        answer = order.indexOf(answer),
    )
}

fun Question.fiftyFifty(random: Random = Random.Default): Set<Int> =
    (options.indices - answer).shuffled(random).take(2).toSet()
