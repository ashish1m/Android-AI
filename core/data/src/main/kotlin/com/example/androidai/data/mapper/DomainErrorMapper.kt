package com.example.androidai.data.mapper

import com.example.androidai.data.model.Permanent
import com.example.androidai.data.model.toAiError
import com.example.androidai.domain.common.DomainError
import com.google.mlkit.genai.common.GenAiException
import kotlinx.coroutines.CancellationException
import java.io.IOException

internal fun Throwable.toDomainError(): DomainError {
    if (this is CancellationException) throw this
    if (this is GenAiException) return toGenAiDomainError()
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

private fun GenAiException.toGenAiDomainError(): DomainError {
    val friendlyMessage = when (errorCode) {
        GenAiException.ErrorCode.BACKGROUND_USE_BLOCKED ->
            "On-device AI can't run in the background. Return to the app and try again."
        GenAiException.ErrorCode.BUSY ->
            "Gemini Nano is busy right now. Please try again in a moment."
        GenAiException.ErrorCode.PER_APP_BATTERY_USE_QUOTA_EXCEEDED ->
            "On-device AI quota used up. Allow cloud or try again later."
        GenAiException.ErrorCode.REQUEST_TOO_LARGE ->
            "Text is too long for on-device Gemini Nano."
        GenAiException.ErrorCode.NOT_AVAILABLE ->
            "Gemini Nano isn't available on this phone."
        else ->
            "On-device AI couldn't finish (code $errorCode). Please try again."
    }
    return DomainError.InvalidState(friendlyMessage)
}

