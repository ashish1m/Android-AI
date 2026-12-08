package com.example.androidai.domain.model

data class WordProbability(
    val word: String,
    val probability: Double,
    val isIncluded: Boolean,
)
