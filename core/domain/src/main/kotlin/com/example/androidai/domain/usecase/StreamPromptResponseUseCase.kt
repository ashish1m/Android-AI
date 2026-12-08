package com.example.androidai.domain.usecase

import com.example.androidai.domain.common.DomainResult
import com.example.androidai.domain.repository.GenerativeAiRepository
import kotlinx.coroutines.flow.Flow

class StreamPromptResponseUseCase(
    private val repository: GenerativeAiRepository
) {
    operator fun invoke(prompt: String): Flow<DomainResult<String>> =
        repository.generateContentStream(prompt)
}
