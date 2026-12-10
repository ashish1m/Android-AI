package com.example.androidai.data.model

import com.google.firebase.Firebase
import com.google.firebase.ai.FirebaseAI
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerationConfig
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.InvalidAPIKeyException
import com.google.firebase.ai.type.PromptBlockedException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestOptions
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ServiceDisabledException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.io.IOException
import kotlin.random.Random

sealed interface AiError {
    val message: String
    val retry: Boolean
}

data class Temporary(
    override val message: String,
) : AiError {
    override val retry = true
}

data class Permanent(
    override val message: String,
) : AiError {
    override val retry = false
}

fun Throwable.toAiError(): AiError = when {
    this is IOException || cause is IOException ->
        Temporary("No internet. Connect and tap Retry.")

    this is QuotaExceededException ->
        Temporary("Lots of people here. Trying again...")

    this is ServerException ->
        Temporary("The AI is busy. Trying again...")

    this is RequestTimeoutException ->
        Temporary("Taking too long. Check your internet.")

    this is PromptBlockedException ->
        Permanent("That was blocked. Try other words.")

    this is ResponseStoppedException ->
        Permanent("The AI stopped early. Try again.")

    this is InvalidAPIKeyException ||
            this is ServiceDisabledException ->
        Permanent("App isn't set up right. Update it.")

    else -> Permanent("Something went wrong. Tap Retry.")
}

suspend fun <T> withRetry(
    times: Int = 3,
    isOffline: () -> Boolean = { false },
    block: suspend () -> T,
): T {
    if (isOffline()) {
        throw IOException("No internet. Connect and tap Retry.")
    }
    var wait = 1_000L
    repeat(times - 1) {
        try {
            return block()
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            if (isOffline()) {
                throw IOException("No internet. Connect and tap Retry.")
            }
            if (!e.toAiError().retry) throw e
            delay((wait + Random.nextLong(250)))
            wait *= 2
        }
    }
    if (isOffline()) {
        throw IOException("No internet. Connect and tap Retry.")
    }
    return block()
}

fun <T> retryStreamIfNoEmit(
    times: Int = 3,
    isOffline: () -> Boolean = { false },
    createFlow: () -> Flow<T>,
): Flow<T> = flow {
    var wait = 1_000L
    var attempt = 0
    while (true) {
        attempt++
        if (isOffline()) {
            throw IOException("No internet. Connect and tap Retry.")
        }
        var hasEmitted = false
        try {
            createFlow().collect { value ->
                hasEmitted = true
                emit(value)
            }
            break
        } catch (e: Throwable) {
            if (e is CancellationException) throw e
            if (isOffline()) {
                throw IOException("No internet. Connect and tap Retry.")
            }
            if (hasEmitted || attempt >= times || !e.toAiError().retry) {
                throw e
            }
            delay(wait + Random.nextLong(250))
            wait *= 2
        }
    }
}

val safeModel: GenerativeModel by lazy {
    Firebase.ai(backend = GenerativeBackend.googleAI())
        .generativeModel(
            modelName = "gemini-3.5-flash-lite",
            requestOptions = RequestOptions(
                timeoutInMillis = 30_000,
            ),
        )
}

fun FirebaseAI.safeGenerativeModel(
    modelName: String = "gemini-3.5-flash-lite",
    systemInstruction: Content? = null,
    generationConfig: GenerationConfig? = null,
): GenerativeModel = generativeModel(
    modelName = modelName,
    systemInstruction = systemInstruction,
    generationConfig = generationConfig,
    requestOptions = RequestOptions(
        timeoutInMillis = 30_000,
    ),
)
