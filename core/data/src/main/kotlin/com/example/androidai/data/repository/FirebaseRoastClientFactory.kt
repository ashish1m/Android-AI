package com.example.androidai.data.repository

import com.example.androidai.common.CoroutineDispatchers
import com.example.androidai.data.mapper.toDomainError
import com.example.androidai.data.model.retryStreamIfNoEmit
import com.example.androidai.data.model.safeGenerativeModel
import com.example.androidai.data.network.NetworkChecker
import com.example.androidai.domain.common.DomainResult
import com.example.androidai.domain.repository.RoastClientFactory
import com.example.androidai.domain.repository.RoastCodeClient
import com.example.androidai.domain.service.Style
import com.example.androidai.domain.service.systemInstructionFor
import com.google.firebase.ai.FirebaseAI
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import javax.inject.Inject

private const val ROAST_MODEL_NAME = "gemini-3.5-flash-lite"

fun interface RawRoastModel {
    fun generateContentStream(prompt: String): Flow<String?>
}

fun interface RawRoastModelFactory {
    fun create(style: Style): RawRoastModel
}

class FirebaseRawRoastModelFactory @Inject constructor(
    private val firebaseAi: FirebaseAI,
    private val networkChecker: NetworkChecker = NetworkChecker.ALWAYS_ONLINE,
) : RawRoastModelFactory {
    override fun create(style: Style): RawRoastModel {
        val instruction = systemInstructionFor(style)
        val model = firebaseAi.safeGenerativeModel(
            modelName = ROAST_MODEL_NAME,
            systemInstruction = instruction?.let { content { text(it) } },
        )
        return RawRoastModel { prompt ->
            retryStreamIfNoEmit(isOffline = networkChecker::isOffline) {
                model.generateContentStream(prompt).map { it.text }
            }
        }
    }
}

class FirebaseRoastClientFactory @Inject constructor(
    private val rawModelFactory: RawRoastModelFactory,
    private val dispatchers: CoroutineDispatchers,
) : RoastClientFactory {
    override fun create(style: Style): RoastCodeClient {
        val rawModel = rawModelFactory.create(style)
        return RoastCodeClient { code ->
            rawModel.generateContentStream(code)
                .mapNotNull { it?.takeIf(String::isNotEmpty) }
                .map<String, DomainResult<String>> { DomainResult.Success(it) }
                .catch { e ->
                    if (e is CancellationException) throw e
                    emit(DomainResult.Failure(e.toDomainError()))
                }
                .flowOn(dispatchers.io)
        }
    }
}
