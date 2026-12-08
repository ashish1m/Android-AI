package com.example.androidai.domain.model

data class Usage(val input: Int, val output: Int) {
    // gemini-3.5-flash-lite, paid tier, December 2026
    val usd get() = (input * 0.30 + output * 2.50) / 1_000_000
}
