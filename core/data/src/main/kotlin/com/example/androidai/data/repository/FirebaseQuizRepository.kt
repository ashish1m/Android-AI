package com.example.androidai.data.repository

import com.example.androidai.common.CoroutineDispatchers
import com.example.androidai.data.mapper.QuizJsonMapper
import com.example.androidai.data.mapper.toDomainError
import com.example.androidai.data.model.QuizModelSpec
import com.example.androidai.data.model.safeGenerativeModel
import com.example.androidai.data.model.withRetry
import com.example.androidai.data.network.NetworkChecker
import com.example.androidai.domain.common.DomainError
import com.example.androidai.domain.common.DomainResult
import com.example.androidai.domain.model.Question
import com.example.androidai.domain.repository.QuizRepository
import com.example.androidai.domain.service.QuizConfig
import com.example.androidai.domain.service.quizMaster
import com.google.firebase.ai.FirebaseAI
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import javax.inject.Inject

fun interface QuizModelDataSource {
    suspend fun generateQuizJson(topic: String): String?
}

class FirebaseQuizModelDataSource @Inject constructor(
    private val firebaseAi: FirebaseAI,
    private val networkChecker: NetworkChecker = NetworkChecker.ALWAYS_ONLINE,
) : QuizModelDataSource {
    override suspend fun generateQuizJson(topic: String): String? {
        val model = firebaseAi.safeGenerativeModel(
            modelName = QuizModelSpec.MODEL_NAME,
            systemInstruction = content { text(quizMaster) },
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = QuizModelSpec.responseSchema
            },
        )
        return withRetry(isOffline = networkChecker::isOffline) {
            model.generateContent(QuizConfig.topicPrompt(topic)).text
        }
    }
}

class FirebaseQuizRepository @Inject constructor(
    private val dataSource: QuizModelDataSource,
    private val dispatchers: CoroutineDispatchers,
) : QuizRepository {
    override suspend fun generateQuestions(topic: String): DomainResult<List<Question>> =
        withContext(dispatchers.io) {
            val rawJson = try {
                dataSource.generateQuizJson(topic)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                return@withContext DomainResult.Failure(e.toDomainError())
            }

            if (rawJson.isNullOrBlank()) {
                return@withContext DomainResult.Failure(
                    DomainError.InvalidResponse("Quiz model returned an empty response."),
                )
            }

            QuizJsonMapper.parse(rawJson)
        }
}

fun interface QuizHintModelDataSource {
    suspend fun generateHint(topic: String, question: Question): String?
}

class FirebaseQuizHintModelDataSource @Inject constructor(
    private val firebaseAi: FirebaseAI,
    private val networkChecker: NetworkChecker = NetworkChecker.ALWAYS_ONLINE,
) : QuizHintModelDataSource {
    override suspend fun generateHint(topic: String, question: Question): String? {
        val model = firebaseAi.safeGenerativeModel(
            modelName = QuizModelSpec.MODEL_NAME,
            systemInstruction = content {
                text(
                    """
                    You give a one-line hint for a quiz question.
                    - Do not name or quote the correct answer.
                    - Do not name or quote its option label.
                    - Give only useful context or a clue.
                    """.trimIndent(),
                )
            },
        )
        val prompt = """
            Topic: ${topic.trim()}
            Question: ${question.question}
            Options: ${question.options.joinToString("; ") }
            Correct answer: ${question.options.getOrElse(question.answer) { "" }}
            Give one short hint. Do not reveal or quote the correct answer.
        """.trimIndent()
        return withRetry(isOffline = networkChecker::isOffline) {
            model.generateContent(prompt).text?.trim()
        }
    }
}

class FirebaseQuizHintRepository @Inject constructor(
    private val dataSource: QuizHintModelDataSource,
    private val dispatchers: CoroutineDispatchers,
) : com.example.androidai.domain.repository.QuizHintRepository {
    override suspend fun generateHint(topic: String, question: Question): String? =
        withContext(dispatchers.io) {
            try {
                dataSource.generateHint(topic, question)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                null
            }
        }
}
