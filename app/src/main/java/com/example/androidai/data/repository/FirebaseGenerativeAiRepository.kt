package com.example.androidai.data.repository

import com.example.androidai.domain.common.CoroutineDispatchers
import com.example.androidai.domain.repository.GenerativeAiRepository
import com.google.firebase.ai.GenerativeModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.withContext
import javax.inject.Inject

interface GenerativeModelDataSource {
    suspend fun countTokens(prompt: String): Int
    fun generateContentStream(prompt: String): Flow<String?>
}

class FirebaseGenerativeModelDataSource @Inject constructor(
    private val model: GenerativeModel
) : GenerativeModelDataSource {
    override suspend fun countTokens(prompt: String): Int =
        model.countTokens(prompt).totalTokens

    override fun generateContentStream(prompt: String): Flow<String?> =
        model.generateContentStream(prompt).map { it.text }
}

class FirebaseGenerativeAiRepository @Inject constructor(
    private val dataSource: GenerativeModelDataSource,
    private val dispatchers: CoroutineDispatchers
) : GenerativeAiRepository {
    override suspend fun countTokens(prompt: String): Int =
        withContext(dispatchers.io) {
            dataSource.countTokens(prompt)
        }

    override fun generateContentStream(prompt: String): Flow<String> =
        dataSource.generateContentStream(prompt)
            .mapNotNull { it?.takeIf(String::isNotEmpty) }
            .flowOn(dispatchers.io)
}
