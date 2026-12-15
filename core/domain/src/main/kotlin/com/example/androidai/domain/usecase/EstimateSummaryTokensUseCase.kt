package com.example.androidai.domain.usecase

class EstimateSummaryTokensUseCase {
    operator fun invoke(text: String): Int = text.length / CHARS_PER_TOKEN

    companion object {
        const val CHARS_PER_TOKEN = 4
        const val ON_DEVICE_TOKEN_LIMIT = 3_500
    }
}
