package com.example.androidai.domain.repository

import com.example.androidai.domain.common.DomainResult
import com.example.androidai.domain.model.SummaryRoute
import com.example.androidai.domain.model.SummaryStreamEvent
import kotlinx.coroutines.flow.Flow

interface SummariserSession {
    suspend fun ensureReady(onProgress: (Float) -> Unit): DomainResult<Boolean>
    fun chooseRoute(text: String, nanoReady: Boolean, cloudAllowed: Boolean): SummaryRoute
    fun summarizeWithFallback(text: String, cloudAllowed: Boolean): Flow<DomainResult<SummaryStreamEvent>>
    fun summarizeInCloud(text: String): Flow<DomainResult<String>>
    fun close()
}

fun interface SummariserSessionFactory {
    fun create(): SummariserSession
}
