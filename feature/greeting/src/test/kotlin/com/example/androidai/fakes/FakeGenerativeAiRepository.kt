package com.example.androidai.fakes

import com.example.androidai.common.CoroutineDispatchers
import com.example.androidai.domain.common.DomainError
import com.example.androidai.domain.common.DomainResult
import com.example.androidai.domain.repository.GenerativeAiRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher

class TestCoroutineDispatchers(
    val testDispatcher: TestDispatcher = StandardTestDispatcher()
) : CoroutineDispatchers {
    override val main: CoroutineDispatcher = testDispatcher
    override val io: CoroutineDispatcher = testDispatcher
    override val default: CoroutineDispatcher = testDispatcher
}

class FakeGenerativeAiRepository : GenerativeAiRepository {

    var tokenCountResult: Int = 10
    var countTokensError: DomainError? = null
    var onCountTokens: (suspend (String) -> DomainResult<Int>)? = null

    var recordedPrompts: MutableList<String> = mutableListOf()
    var streamFlowFactory: (String) -> Flow<DomainResult<String>> = { flow { } }

    override suspend fun countTokens(prompt: String): DomainResult<Int> {
        recordedPrompts.add(prompt)
        countTokensError?.let { return DomainResult.Failure(it) }
        return onCountTokens?.invoke(prompt) ?: DomainResult.Success(tokenCountResult)
    }

    override fun generateContentStream(prompt: String): Flow<DomainResult<String>> {
        return streamFlowFactory(prompt)
    }
}
