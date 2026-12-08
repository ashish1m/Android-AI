package com.example.androidai.domain.repository

import com.example.androidai.domain.common.DomainResult
import kotlinx.coroutines.flow.Flow

interface GenerativeAiRepository {
    suspend fun countTokens(prompt: String): DomainResult<Int>
    fun generateContentStream(prompt: String): Flow<DomainResult<String>>
}
