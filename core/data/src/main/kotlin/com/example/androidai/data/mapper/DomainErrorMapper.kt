package com.example.androidai.data.mapper

import com.example.androidai.data.model.Permanent
import com.example.androidai.data.model.toAiError
import com.example.androidai.domain.common.DomainError
import kotlinx.coroutines.CancellationException
import java.io.IOException

internal fun Throwable.toDomainError(): DomainError {
    if (this is CancellationException) throw this
    val aiError = toAiError()
    val fallbackMessage = localizedMessage ?: message
    val messageText = if (aiError is Permanent && aiError.message == "Something went wrong. Tap Retry." && !fallbackMessage.isNullOrBlank()) {
        fallbackMessage
    } else {
        aiError.message
    }
    return when (this) {
        is IOException -> DomainError.Network(messageText)
        is IllegalStateException -> DomainError.InvalidResponse(messageText)
        is IllegalArgumentException -> DomainError.InvalidState(messageText)
        else -> DomainError.Unknown(messageText)
    }
}

