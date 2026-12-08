package com.example.androidai.data.mapper

import com.example.androidai.domain.common.DomainError
import kotlinx.coroutines.CancellationException
import java.io.IOException

internal fun Throwable.toDomainError(): DomainError {
    if (this is CancellationException) throw this
    return when (this) {
        is IOException -> DomainError.Network(localizedMessage ?: message)
        is IllegalStateException -> DomainError.InvalidResponse(localizedMessage ?: message)
        is IllegalArgumentException -> DomainError.InvalidState(localizedMessage ?: message)
        else -> DomainError.Unknown(localizedMessage ?: message)
    }
}
