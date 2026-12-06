package com.example.androidai.fakes

import com.example.androidai.domain.common.CoroutineDispatchers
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
    var countTokensError: Throwable? = null
    var onCountTokens: (suspend (String) -> Int)? = null

    var recordedPrompts: MutableList<String> = mutableListOf()
    var streamFlowFactory: (String) -> Flow<String> = { flow { } }

    override suspend fun countTokens(prompt: String): Int {
        recordedPrompts.add(prompt)
        countTokensError?.let { throw it }
        return onCountTokens?.invoke(prompt) ?: tokenCountResult
    }

    override fun generateContentStream(prompt: String): Flow<String> {
        return streamFlowFactory(prompt)
    }
}
