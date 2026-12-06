package com.example.androidai.domain.usecase

import com.example.androidai.domain.repository.GenerativeAiRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class StreamPromptResponseUseCase @Inject constructor(
    private val repository: GenerativeAiRepository
) {
    operator fun invoke(prompt: String): Flow<String> =
        repository.generateContentStream(prompt)
}
