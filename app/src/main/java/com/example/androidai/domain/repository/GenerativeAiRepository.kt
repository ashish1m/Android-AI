package com.example.androidai.domain.repository

import kotlinx.coroutines.flow.Flow

interface GenerativeAiRepository {
    suspend fun countTokens(prompt: String): Int
    fun generateContentStream(prompt: String): Flow<String>
}
