package com.example.androidai.data.repository

import com.example.androidai.common.CoroutineDispatchers
import com.example.androidai.data.model.safeGenerativeModel
import com.example.androidai.data.model.withRetry
import com.example.androidai.data.network.NetworkChecker
import com.example.androidai.domain.model.Usage
import com.example.androidai.domain.repository.InterviewSession
import com.example.androidai.domain.repository.InterviewSessionFactory
import com.example.androidai.domain.service.interviewer
import com.google.firebase.ai.FirebaseAI
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerateContentResponse
import com.google.firebase.ai.type.content
import javax.inject.Inject

class FirebaseInterviewSessionFactory @Inject constructor(
    private val firebaseAi: FirebaseAI,
    private val dispatchers: CoroutineDispatchers,
    private val networkChecker: NetworkChecker = NetworkChecker.ALWAYS_ONLINE,
) : InterviewSessionFactory {
    override fun create(topic: String, level: String): InterviewSession =
        FirebaseInterviewSession(
            client = FirebaseInterviewModelClient(createModel(topic, level), networkChecker),
            dispatchers = dispatchers,
        )

    private fun createModel(topic: String, level: String): GenerativeModel =
        firebaseAi.safeGenerativeModel(
            modelName = MODEL_NAME,
            systemInstruction = content { text(interviewer(topic, level)) },
        )

    private companion object {
        const val MODEL_NAME = "gemini-3.5-flash-lite"
    }
}

internal fun interface InterviewModelClient {
    suspend fun send(message: String, history: List<Content>): FirebaseInterviewResponse
}

internal data class FirebaseInterviewResponse(
    val text: String,
    val usage: Usage,
    val candidateContent: Content?,
)

private class FirebaseInterviewModelClient(
    private val model: GenerativeModel,
    private val networkChecker: NetworkChecker = NetworkChecker.ALWAYS_ONLINE,
) : InterviewModelClient {
    override suspend fun send(message: String, history: List<Content>): FirebaseInterviewResponse =
        withRetry(isOffline = networkChecker::isOffline) {
            val response = model.startChat(history).sendMessage(message)
            FirebaseInterviewResponse(
                text = response.text.orEmpty(),
                usage = response.toUsage(),
                candidateContent = response.candidates.firstOrNull()?.content,
            )
        }
}

private fun GenerateContentResponse.toUsage() = Usage(
    input = usageMetadata?.promptTokenCount ?: 0,
    output = (usageMetadata?.candidatesTokenCount ?: 0) +
        (usageMetadata?.thoughtsTokenCount ?: 0),
)
