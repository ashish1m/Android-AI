package com.example.androidai.domain.usecase

import com.example.androidai.domain.repository.GenerativeAiRepository
import javax.inject.Inject

class CountPromptTokensUseCase @Inject constructor(
    private val repository: GenerativeAiRepository
) {
    suspend operator fun invoke(prompt: String): Int =
        repository.countTokens(prompt)
}
