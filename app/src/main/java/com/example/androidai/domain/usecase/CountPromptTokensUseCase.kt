package com.example.androidai.domain.usecase

import com.example.androidai.domain.repository.GenerativeAiRepository

class CountPromptTokensUseCase(
    private val repository: GenerativeAiRepository
) {
    suspend operator fun invoke(prompt: String): Int =
        repository.countTokens(prompt)
}
