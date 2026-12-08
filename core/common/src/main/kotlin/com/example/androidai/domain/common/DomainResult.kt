package com.example.androidai.domain.common

sealed interface DomainError {
    val message: String?

    data class Network(override val message: String? = null) : DomainError
    data class InvalidResponse(override val message: String? = null) : DomainError
    data class InvalidState(override val message: String? = null) : DomainError
    data class Unknown(override val message: String? = null) : DomainError
}

sealed interface DomainResult<out T> {
    data class Success<T>(val value: T) : DomainResult<T>
    data class Failure(val error: DomainError) : DomainResult<Nothing>
}

inline fun <T, R> DomainResult<T>.map(transform: (T) -> R): DomainResult<R> = when (this) {
    is DomainResult.Success -> DomainResult.Success(transform(value))
    is DomainResult.Failure -> this
}
