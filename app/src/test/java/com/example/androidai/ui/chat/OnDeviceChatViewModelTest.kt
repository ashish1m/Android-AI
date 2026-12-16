package com.example.androidai.ui.chat

import app.cash.turbine.test
import com.example.androidai.common.CoroutineDispatchers
import com.example.androidai.data.model.ReplyStats
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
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
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class OnDeviceChatViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state shows file missing when model file does not exist`() = runTest(testDispatcher) {
        val fakeClient = FakeLocalLlmClient(fileExists = false)
        val viewModel = OnDeviceChatViewModel(fakeClient, FakeCoroutineDispatchers(testDispatcher))

        val state = viewModel.uiState.value

        assertTrue(state.isModelFileMissing)
        assertEquals(ModelLoadState.NOT_LOADED, state.modelLoadState)
        assertTrue(state.adbPushCommand.contains("adb push gemma.litertlm"))
    }

    @Test
    fun `initial state shows NOT_LOADED when model file exists`() = runTest(testDispatcher) {
        val fakeClient = FakeLocalLlmClient(fileExists = true)
        val viewModel = OnDeviceChatViewModel(fakeClient, FakeCoroutineDispatchers(testDispatcher))

        val state = viewModel.uiState.value

        assertFalse(state.isModelFileMissing)
        assertEquals(ModelLoadState.NOT_LOADED, state.modelLoadState)
    }

    @Test
    fun `loadModel transitions to LOADING then LOADED with load time and backend`() = runTest(testDispatcher) {
        val fakeClient = FakeLocalLlmClient(fileExists = true, loadTimeMs = 3420L, backend = "GPU")
        val viewModel = OnDeviceChatViewModel(fakeClient, FakeCoroutineDispatchers(testDispatcher))

        viewModel.uiState.test {
            assertEquals(ModelLoadState.NOT_LOADED, awaitItem().modelLoadState)

            viewModel.loadModel()
            runCurrent()

            val loadingState = awaitItem()
            assertEquals(ModelLoadState.LOADING, loadingState.modelLoadState)

            advanceUntilIdle()

            val loadedState = awaitItem()
            assertEquals(ModelLoadState.LOADED, loadedState.modelLoadState)
            assertEquals(3420L, loadedState.loadTimeMs)
            assertEquals("GPU", loadedState.backend)
        }
    }

    @Test
    fun `loadModel failure sets error message without crashing`() = runTest(testDispatcher) {
        val fakeClient = FakeLocalLlmClient(
            fileExists = true,
            loadError = IllegalStateException("Out of memory")
        )
        val viewModel = OnDeviceChatViewModel(fakeClient, FakeCoroutineDispatchers(testDispatcher))

        viewModel.loadModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(ModelLoadState.FAILED, state.modelLoadState)
        assertEquals("Failed to load model: Out of memory", state.errorMessage)
    }

    @Test
    fun `sendMessage streams text and records stats upon completion`() = runTest(testDispatcher) {
        val fakeClient = FakeLocalLlmClient(
            fileExists = true,
            streamPieces = listOf("Hello", " there!"),
            replyStats = ReplyStats(firstTokenMs = 640L, tokensPerSecond = 24.0)
        )
        val viewModel = OnDeviceChatViewModel(fakeClient, FakeCoroutineDispatchers(testDispatcher))
        viewModel.loadModel()
        advanceUntilIdle()

        viewModel.onInputTextChange("Hi Gemma")
        viewModel.sendMessage()

        runCurrent()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(2, state.messages.size)
        assertEquals(Sender.USER, state.messages[0].sender)
        assertEquals("Hi Gemma", state.messages[0].text)

        val modelMsg = state.messages[1]
        assertEquals(Sender.MODEL, modelMsg.sender)
        assertEquals("Hello there!", modelMsg.text)
        assertFalse(modelMsg.isStreaming)
        val stats = checkNotNull(modelMsg.stats)
        assertEquals(640L, stats.firstTokenMs)
        assertEquals(24.0, stats.tokensPerSecond, 0.01)
    }

    @Test
    fun `stopStreaming cancels streaming job`() = runTest(testDispatcher) {
        val gate = CompletableDeferred<Unit>()
        val fakeClient = FakeLocalLlmClient(
            fileExists = true,
            streamGate = gate
        )
        val viewModel = OnDeviceChatViewModel(fakeClient, FakeCoroutineDispatchers(testDispatcher))
        viewModel.loadModel()
        advanceUntilIdle()

        viewModel.onInputTextChange("Hello")
        viewModel.sendMessage()

        runCurrent()
        assertTrue(viewModel.uiState.value.isStreaming)

        viewModel.stopStreaming()
        runCurrent()

        assertFalse(viewModel.uiState.value.isStreaming)
    }

    @Test
    fun `newChat clears message list and resets input text`() = runTest(testDispatcher) {
        val fakeClient = FakeLocalLlmClient(
            fileExists = true,
            streamPieces = listOf("Response")
        )
        val viewModel = OnDeviceChatViewModel(fakeClient, FakeCoroutineDispatchers(testDispatcher))
        viewModel.loadModel()
        advanceUntilIdle()

        viewModel.onInputTextChange("Hello")
        viewModel.sendMessage()
        advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.messages.size)

        viewModel.newChat()

        val state = viewModel.uiState.value
        assertTrue(state.messages.isEmpty())
        assertEquals("", state.inputText)
        assertEquals(1, fakeClient.newChatCalls)
    }

    private class FakeCoroutineDispatchers(
        private val dispatcher: CoroutineDispatcher,
    ) : CoroutineDispatchers {
        override val main: CoroutineDispatcher = dispatcher
        override val io: CoroutineDispatcher = dispatcher
        override val default: CoroutineDispatcher = dispatcher
    }

    private class FakeLocalLlmClient(
        override val modelFile: File = File("/fake/gemma.litertlm"),
        private val fileExists: Boolean = true,
        private val loadTimeMs: Long = 1000L,
        override var backend: String = "GPU",
        private val loadError: Throwable? = null,
        private val streamPieces: List<String> = emptyList(),
        private val replyStats: ReplyStats = ReplyStats(640L, 24.0),
        private val streamGate: CompletableDeferred<Unit>? = null,
    ) : LocalLlmClient {

        var newChatCalls = 0
            private set
        var closed = false
            private set

        override fun isModelFileExists(): Boolean = fileExists

        override suspend fun loadModel(model: File): Long {
            loadError?.let { throw it }
            return loadTimeMs
        }

        override fun newChat() {
            newChatCalls++
        }

        override suspend fun sendMeasured(text: String, onPiece: (String) -> Unit): ReplyStats {
            streamPieces.forEach { piece ->
                onPiece(piece)
            }
            streamGate?.await()
            return replyStats
        }

        override fun close() {
            closed = true
        }
    }
}
