package com.example.androidai.domain.model

sealed interface ParsedRoast {
    data class Structured(
        val roast: String,
        val fix: String,
        val score: Int,
    ) : ParsedRoast

    data class Plain(
        val text: String,
    ) : ParsedRoast
}
