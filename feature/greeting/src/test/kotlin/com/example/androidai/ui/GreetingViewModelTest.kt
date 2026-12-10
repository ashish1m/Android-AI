package com.example.androidai.ui

import app.cash.turbine.test
import com.example.androidai.domain.common.DomainError
import com.example.androidai.domain.common.DomainResult
import com.example.androidai.domain.usecase.CountPromptTokensUseCase
import com.example.androidai.domain.usecase.StreamPromptResponseUseCase
import com.example.androidai.fakes.FakeGenerativeAiRepository
import com.example.androidai.ui.greeting.GreetingViewModel
import com.example.androidai.ui.greeting.PromptUiState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource

@OptIn(ExperimentalCoroutinesApi::class)
class GreetingViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: FakeGenerativeAiRepository
    private lateinit var timeSource: TestTimeSource
    private lateinit var viewModel: GreetingViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repository = FakeGenerativeAiRepository()
        timeSource = TestTimeSource()
        viewModel = GreetingViewModel(
            countPromptTokens = CountPromptTokensUseCase(repository),
            streamPromptResponse = StreamPromptResponseUseCase(repository),
            timeSource = timeSource
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state is Initial`() {
        assertEquals(PromptUiState.Initial, viewModel.uiState.value)
        assertEquals("", viewModel.promptInput.value)
    }

    @Test
    fun `onPromptChanged updates hoisted promptInput`() {
        viewModel.onPromptChanged("Hello Gemini")
        assertEquals("Hello Gemini", viewModel.promptInput.value)
    }

    @Test
    fun `sendPrompt with blank text does nothing`() = runTest(testDispatcher) {
        viewModel.sendPrompt("   \n\t  ")
        runCurrent()

        assertEquals(PromptUiState.Initial, viewModel.uiState.value)
        assertTrue(repository.recordedPrompts.isEmpty())
    }

    @Test
    fun `sendPrompt sets Loading immediately to prevent double-tap race before dispatch`() =
        runTest(testDispatcher) {
            repository.tokenCountResult = 5
            repository.streamFlowFactory = { flow { } }

            viewModel.sendPrompt("First")
            assertEquals(PromptUiState.Loading, viewModel.uiState.value)

            viewModel.sendPrompt("Second")
            runCurrent()

            assertEquals(listOf("First"), repository.recordedPrompts)
        }

    @Test
    fun `sendPrompt streams chunks appends text preserves token count and measures TTFT and total time`() =
        runTest(testDispatcher) {
            val channel = Channel<DomainResult<String>>(Channel.UNLIMITED)
            repository.tokenCountResult = 27
            repository.streamFlowFactory = { channel.receiveAsFlow() }

            viewModel.uiState.test {
                assertEquals(PromptUiState.Initial, awaitItem())

                viewModel.sendPrompt("  Explain Kotlin  ")
                assertEquals(PromptUiState.Loading, awaitItem())
                runCurrent()

                assertEquals(listOf("Explain Kotlin"), repository.recordedPrompts)

                timeSource += 150.milliseconds
                channel.send(DomainResult.Success("Kotlin "))
                runCurrent()

                val firstChunkState = awaitItem() as PromptUiState.Success
                assertEquals("Kotlin ", firstChunkState.responseText)
                assertEquals(27, firstChunkState.tokenCount)
                assertTrue(firstChunkState.isStreaming)
                assertEquals(150L, firstChunkState.ttftMillis)
                assertNull(firstChunkState.totalSeconds)

                timeSource += 350.milliseconds
                channel.send(DomainResult.Success("is concise."))
                runCurrent()

                val secondChunkState = awaitItem() as PromptUiState.Success
                assertEquals("Kotlin is concise.", secondChunkState.responseText)
                assertEquals(27, secondChunkState.tokenCount)
                assertTrue(secondChunkState.isStreaming)
                assertEquals(150L, secondChunkState.ttftMillis)
                assertNull(secondChunkState.totalSeconds)

                timeSource += 500.milliseconds
                channel.close()
                runCurrent()

                val completedState = awaitItem() as PromptUiState.Success
                assertEquals("Kotlin is concise.", completedState.responseText)
                assertEquals(27, completedState.tokenCount)
                assertFalse(completedState.isStreaming)
                assertEquals(150L, completedState.ttftMillis)
                assertEquals(1.0, completedState.totalSeconds ?: -1.0, 0.001)

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `sendPrompt is ignored while a reply is already streaming`() = runTest(testDispatcher) {
        val channel = Channel<DomainResult<String>>(Channel.UNLIMITED)
        repository.tokenCountResult = 12
        repository.streamFlowFactory = { channel.receiveAsFlow() }

        viewModel.sendPrompt("First prompt")
        runCurrent()
        assertEquals(PromptUiState.Loading, viewModel.uiState.value)

        // While Loading
        viewModel.sendPrompt("Second prompt while loading")
        runCurrent()
        assertEquals(listOf("First prompt"), repository.recordedPrompts)

        // While streaming chunks
        channel.send(DomainResult.Success("Chunk 1"))
        runCurrent()
        assertTrue((viewModel.uiState.value as PromptUiState.Success).isStreaming)

        viewModel.sendPrompt("Third prompt while streaming")
        runCurrent()
        assertEquals(listOf("First prompt"), repository.recordedPrompts)

        channel.close()
        runCurrent()
    }

    @Test
    fun `cancelStreaming during Loading resets to Initial without error`() = runTest(testDispatcher) {
        val gate = CompletableDeferred<DomainResult<Int>>()
        repository.onCountTokens = { gate.await() }

        viewModel.uiState.test {
            assertEquals(PromptUiState.Initial, awaitItem())

            viewModel.sendPrompt("Slow prompt")
            assertEquals(PromptUiState.Loading, awaitItem())
            runCurrent()

            viewModel.cancelStreaming()
            runCurrent()
            assertEquals(PromptUiState.Initial, awaitItem())

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `cancelStreaming mid-stream preserves partial reply token count and stops streaming`() =
        runTest(testDispatcher) {
            val channel = Channel<DomainResult<String>>(Channel.UNLIMITED)
            repository.tokenCountResult = 18
            repository.streamFlowFactory = { channel.receiveAsFlow() }

            viewModel.uiState.test {
                assertEquals(PromptUiState.Initial, awaitItem())

                viewModel.sendPrompt("Long story")
                assertEquals(PromptUiState.Loading, awaitItem())
                runCurrent()

                timeSource += 200.milliseconds
                channel.send(DomainResult.Success("Once upon "))
                runCurrent()

                val streamingState = awaitItem() as PromptUiState.Success
                assertTrue(streamingState.isStreaming)
                assertEquals("Once upon ", streamingState.responseText)

                timeSource += 400.milliseconds
                viewModel.cancelStreaming()
                runCurrent()

                val cancelledState = awaitItem() as PromptUiState.Success
                assertFalse(cancelledState.isStreaming)
                assertEquals("Once upon ", cancelledState.responseText)
                assertEquals(18, cancelledState.tokenCount)
                assertEquals(200L, cancelledState.ttftMillis)
                assertEquals(0.6, cancelledState.totalSeconds ?: -1.0, 0.001)

                expectNoEvents()
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `error during countTokens emits Error state`() = runTest(testDispatcher) {
        repository.countTokensError = DomainError.Network("Network unavailable")

        viewModel.uiState.test {
            assertEquals(PromptUiState.Initial, awaitItem())

            viewModel.sendPrompt("Hello")
            assertEquals(PromptUiState.Loading, awaitItem())
            runCurrent()

            val errorState = awaitItem() as PromptUiState.Error
            assertEquals("Network unavailable", errorState.errorMessage)

            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `error during stream emits Error state`() = runTest(testDispatcher) {
        repository.tokenCountResult = 5
        repository.streamFlowFactory = {
            flow {
                emit(DomainResult.Success("Partial"))
                emit(DomainResult.Failure(DomainError.Network("Stream interrupted")))
            }
        }

        viewModel.uiState.test {
            assertEquals(PromptUiState.Initial, awaitItem())

            viewModel.sendPrompt("Hello")
            assertEquals(PromptUiState.Loading, awaitItem())
            runCurrent()

            assertTrue((awaitItem() as PromptUiState.Success).isStreaming)
            val errorState = awaitItem() as PromptUiState.Error
            assertEquals("Stream interrupted", errorState.errorMessage)

            cancelAndIgnoreRemainingEvents()
        }
    }
}
