package com.example.androidai.data.repository

import com.example.androidai.common.CoroutineDispatchers
import com.example.androidai.data.mapper.toDomainError
import com.example.androidai.data.model.retryStreamIfNoEmit
import com.example.androidai.data.model.safeModel
import com.example.androidai.data.model.withRetry
import com.example.androidai.data.network.NetworkChecker
import com.example.androidai.domain.common.DomainResult
import com.example.androidai.domain.repository.GenerativeAiRepository
import com.google.firebase.ai.GenerativeModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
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
    private val model: GenerativeModel = safeModel,
    private val networkChecker: NetworkChecker = NetworkChecker.ALWAYS_ONLINE,
) : GenerativeModelDataSource {
    override suspend fun countTokens(prompt: String): Int =
        withRetry(isOffline = networkChecker::isOffline) {
            model.countTokens(prompt).totalTokens
        }

    override fun generateContentStream(prompt: String): Flow<String?> =
        retryStreamIfNoEmit(isOffline = networkChecker::isOffline) {
            model.generateContentStream(prompt).map { it.text }
        }
}

class FirebaseGenerativeAiRepository @Inject constructor(
    private val dataSource: GenerativeModelDataSource,
    private val dispatchers: CoroutineDispatchers,
) : GenerativeAiRepository {
    override suspend fun countTokens(prompt: String): DomainResult<Int> =
        withContext(dispatchers.io) {
            try {
                DomainResult.Success(dataSource.countTokens(prompt))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                DomainResult.Failure(e.toDomainError())
            }
        }

    override fun generateContentStream(prompt: String): Flow<DomainResult<String>> =
        dataSource.generateContentStream(prompt)
            .mapNotNull { it?.takeIf(String::isNotEmpty) }
            .map<String, DomainResult<String>> { DomainResult.Success(it) }
            .catch { e ->
                if (e is CancellationException) throw e
                emit(DomainResult.Failure(e.toDomainError()))
            }
            .flowOn(dispatchers.io)
}
