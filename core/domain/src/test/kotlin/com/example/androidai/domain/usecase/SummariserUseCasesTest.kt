package com.example.androidai.domain.usecase

import com.example.androidai.domain.common.DomainResult
import com.example.androidai.domain.model.SummaryRoute
import com.example.androidai.domain.model.SummaryStreamEvent
import com.example.androidai.domain.repository.SummariserSession
import com.example.androidai.domain.repository.SummariserSessionFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class SummariserUseCasesTest {

    @Test
    fun `estimateSummaryTokens returns chars divided by four`() {
        val estimateTokens = EstimateSummaryTokensUseCase()

        assertEquals(0, estimateTokens(""))
        assertEquals(100, estimateTokens("a".repeat(400)))
        assertEquals(3501, estimateTokens("a".repeat(14_004)))
    }

    @Test
    fun `createSummariserSession returns session created by factory`() {
        val expectedSession = object : SummariserSession {
            override suspend fun ensureReady(onProgress: (Float) -> Unit): DomainResult<Boolean> =
                DomainResult.Success(true)

            override fun chooseRoute(
                text: String,
                nanoReady: Boolean,
                cloudAllowed: Boolean,
            ): SummaryRoute = SummaryRoute.OnDevice

            override fun summarizeWithFallback(
                text: String,
                cloudAllowed: Boolean,
            ): Flow<DomainResult<SummaryStreamEvent>> = emptyFlow()

            override fun summarizeInCloud(text: String): Flow<DomainResult<String>> = emptyFlow()

            override fun close() = Unit
        }
        val useCase = CreateSummariserSessionUseCase(SummariserSessionFactory { expectedSession })

        assertSame(expectedSession, useCase())
    }
}
