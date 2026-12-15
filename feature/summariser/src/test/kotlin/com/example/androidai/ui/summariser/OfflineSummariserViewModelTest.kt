package com.example.androidai.ui.summariser

import com.example.androidai.common.CoroutineDispatchers
import com.example.androidai.common.ElapsedTimeClock
import com.example.androidai.domain.common.DomainError
import com.example.androidai.domain.common.DomainResult
import com.example.androidai.domain.model.SummaryRoute
import com.example.androidai.domain.model.SummaryStreamEvent
import com.example.androidai.domain.repository.SummariserSession
import com.example.androidai.domain.repository.SummariserSessionFactory
import com.example.androidai.domain.usecase.CreateSummariserSessionUseCase
import com.example.androidai.domain.usecase.EstimateSummaryTokensUseCase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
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

@OptIn(ExperimentalCoroutinesApi::class)
class OfflineSummariserViewModelTest {

    private lateinit var testDispatcher: TestDispatcher
    private lateinit var fakeSession: FakeSummariserSession
    private lateinit var fakeClock: FakeElapsedTimeClock

    @Before
    fun setup() {
        testDispatcher = StandardTestDispatcher()
        Dispatchers.setMain(testDispatcher)
        fakeSession = FakeSummariserSession()
        fakeClock = FakeElapsedTimeClock()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): TestableOfflineSummariserViewModel =
        TestableOfflineSummariserViewModel(
            createSession = CreateSummariserSessionUseCase(SummariserSessionFactory { fakeSession }),
            estimateTokens = EstimateSummaryTokensUseCase(),
            dispatchers = object : CoroutineDispatchers {
                override val main: CoroutineDispatcher = testDispatcher
                override val io: CoroutineDispatcher = testDispatcher
                override val default: CoroutineDispatcher = testDispatcher
            },
            clock = fakeClock,
        )

    @Test
    fun `init runs ensureReady once off main thread and updates download progress to Ready`() = runTest {
        val gate = CompletableDeferred<Boolean>()
        var progressCallback: ((Float) -> Unit)? = null
        fakeSession.ensureReadyHandler = { onProgress ->
            progressCallback = onProgress
            gate.await()
        }

        val viewModel = createViewModel()
        assertEquals(NanoReadinessState.Checking, viewModel.uiState.value.nanoState)
        assertTrue(viewModel.uiState.value.allowCloud)

        runCurrent()
        assertEquals(1, fakeSession.ensureReadyCalls)

        progressCallback?.invoke(0.42f)
        assertEquals(NanoReadinessState.Downloading(42), viewModel.uiState.value.nanoState)

        gate.complete(true)
        advanceUntilIdle()
        assertEquals(NanoReadinessState.Ready, viewModel.uiState.value.nanoState)
    }

    @Test
    fun `init sets Unavailable when ensureReady returns false or fails`() = runTest {
        fakeSession.ensureReadyHandler = { false }
        val unavailableVm = createViewModel()
        advanceUntilIdle()
        assertEquals(NanoReadinessState.Unavailable, unavailableVm.uiState.value.nanoState)

        fakeSession.ensureReadyCalls = 0
        fakeSession.ensureReadyHandler = { throw IllegalStateException("broken") }
        val errorVm = createViewModel()
        advanceUntilIdle()
        assertEquals(NanoReadinessState.Unavailable, errorVm.uiState.value.nanoState)
    }

    @Test
    fun `onCleared closes nano session`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.triggerCleared()

        assertTrue(fakeSession.closed)
    }

    @Test
    fun `text changes update char count, token estimate, and over-limit flag`() = runTest {
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onTextChanged("a".repeat(400))
        assertEquals(400, viewModel.uiState.value.charCount)
        assertEquals(100, viewModel.uiState.value.estimatedTokens)
        assertFalse(viewModel.uiState.value.willUseCloudForLength)

        viewModel.onTextChanged("a".repeat(14_004))
        assertEquals(14_004, viewModel.uiState.value.charCount)
        assertEquals(3_501, viewModel.uiState.value.estimatedTokens)
        assertTrue(viewModel.uiState.value.willUseCloudForLength)
    }

    @Test
    fun `summarise on Route Blocked shows reason and calls nothing`() = runTest {
        fakeSession.routeResult = SummaryRoute.Blocked("Too short. Paste more text.")
        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.onTextChanged("Too short")
        viewModel.summarise()
        advanceUntilIdle()

        assertEquals("Too short. Paste more text.", viewModel.uiState.value.blockedReason)
        assertEquals(0, fakeSession.fallbackCalls)
        assertEquals(0, fakeSession.cloudCalls)
        assertFalse(viewModel.uiState.value.isRunning)
    }

    @Test
    fun `summarise on Route OnDevice handles Source, Piece, Reset, and elapsed timing`() = runTest {
        fakeSession.routeResult = SummaryRoute.OnDevice
        val streamChannel = Channel<DomainResult<SummaryStreamEvent>>(Channel.UNLIMITED)
        fakeSession.fallbackFlow = streamChannel.receiveAsFlow()

        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onTextChanged("a".repeat(500))

        fakeClock.nowMillis = 1_000L
        viewModel.summarise()
        runCurrent()
        assertTrue(viewModel.uiState.value.isRunning)
        assertEquals(1, fakeSession.fallbackCalls)
        assertEquals(0, fakeSession.cloudCalls)

        streamChannel.send(DomainResult.Success(SummaryStreamEvent.Source("On this phone · Gemini Nano")))
        runCurrent()
        assertEquals("On this phone · Gemini Nano", viewModel.uiState.value.sourceLabel)
        assertEquals(SummarySourceKind.ON_DEVICE, viewModel.uiState.value.sourceKind)

        fakeClock.nowMillis = 1_120L
        streamChannel.send(DomainResult.Success(SummaryStreamEvent.Piece("* Partial text")))
        runCurrent()
        assertEquals("* Partial text", viewModel.uiState.value.summaryText)
        assertEquals(120L, viewModel.uiState.value.firstWordsMillis)

        streamChannel.send(DomainResult.Success(SummaryStreamEvent.Reset))
        streamChannel.send(DomainResult.Success(SummaryStreamEvent.Source("Cloud · Gemini Nano was busy")))
        runCurrent()
        assertEquals("", viewModel.uiState.value.summaryText)
        assertNull(viewModel.uiState.value.firstWordsMillis)
        assertEquals("Cloud · Gemini Nano was busy", viewModel.uiState.value.sourceLabel)
        assertEquals(SummarySourceKind.CLOUD, viewModel.uiState.value.sourceKind)

        fakeClock.nowMillis = 1_350L
        streamChannel.send(DomainResult.Success(SummaryStreamEvent.Piece("* Cloud bullet 1\n")))
        runCurrent()
        fakeClock.nowMillis = 1_800L
        streamChannel.send(DomainResult.Success(SummaryStreamEvent.Piece("* Cloud bullet 2")))
        streamChannel.close()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isRunning)
        assertEquals("* Cloud bullet 1\n* Cloud bullet 2", viewModel.uiState.value.summaryText)
        assertEquals(350L, viewModel.uiState.value.firstWordsMillis)
        assertEquals(800L, viewModel.uiState.value.doneMillis)
    }

    @Test
    fun `summarise on Route Cloud calls summarizeInCloud with reason and timings`() = runTest {
        fakeSession.routeResult = SummaryRoute.Cloud("Too long for on-device")
        val cloudChannel = Channel<DomainResult<String>>(Channel.UNLIMITED)
        fakeSession.cloudFlow = cloudChannel.receiveAsFlow()

        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onTextChanged("a".repeat(14_500))

        fakeClock.nowMillis = 2_000L
        viewModel.summarise()
        runCurrent()

        assertEquals(0, fakeSession.fallbackCalls)
        assertEquals(1, fakeSession.cloudCalls)
        assertEquals("Cloud · Too long for on-device", viewModel.uiState.value.sourceLabel)
        assertEquals(SummarySourceKind.CLOUD, viewModel.uiState.value.sourceKind)

        fakeClock.nowMillis = 2_250L
        cloudChannel.send(DomainResult.Success("* First"))
        runCurrent()
        fakeClock.nowMillis = 2_900L
        cloudChannel.send(DomainResult.Success("\n* Second"))
        cloudChannel.close()
        advanceUntilIdle()

        assertEquals("* First\n* Second", viewModel.uiState.value.summaryText)
        assertEquals(250L, viewModel.uiState.value.firstWordsMillis)
        assertEquals(900L, viewModel.uiState.value.doneMillis)
        assertFalse(viewModel.uiState.value.isRunning)
    }

    @Test
    fun `cancel stops running summarisation without showing error`() = runTest {
        fakeSession.routeResult = SummaryRoute.OnDevice
        val streamChannel = Channel<DomainResult<SummaryStreamEvent>>(Channel.UNLIMITED)
        fakeSession.fallbackFlow = streamChannel.receiveAsFlow()

        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onTextChanged("a".repeat(500))
        viewModel.summarise()
        runCurrent()
        assertTrue(viewModel.uiState.value.isRunning)

        viewModel.cancel()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isRunning)
        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `errors during streaming become friendly messages and never crash`() = runTest {
        fakeSession.routeResult = SummaryRoute.Cloud("No Gemini Nano on this phone")
        fakeSession.cloudFlow = flowOf(DomainResult.Failure(DomainError.Network("No internet. Connect and tap Retry.")))

        val viewModel = createViewModel()
        advanceUntilIdle()
        viewModel.onTextChanged("a".repeat(500))
        viewModel.summarise()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isRunning)
        assertEquals("No internet. Connect and tap Retry.", viewModel.uiState.value.errorMessage)

        fakeSession.cloudFlow = flow { throw RuntimeException("unexpected crash") }
        viewModel.summarise()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isRunning)
        assertTrue(viewModel.uiState.value.errorMessage?.isNotBlank() == true)
    }

    private class TestableOfflineSummariserViewModel(
        createSession: CreateSummariserSessionUseCase,
        estimateTokens: EstimateSummaryTokensUseCase,
        dispatchers: CoroutineDispatchers,
        clock: ElapsedTimeClock,
    ) : OfflineSummariserViewModel(createSession, estimateTokens, dispatchers, clock) {
        fun triggerCleared() {
            onCleared()
        }
    }

    private class FakeElapsedTimeClock : ElapsedTimeClock {
        var nowMillis: Long = 0L
        override fun elapsedRealtimeMillis(): Long = nowMillis
    }

    private class FakeSummariserSession : SummariserSession {
        var ensureReadyCalls: Int = 0
        var fallbackCalls: Int = 0
        var cloudCalls: Int = 0
        var closed: Boolean = false
        var ensureReadyHandler: suspend ((Float) -> Unit) -> Boolean = { true }
        var routeResult: SummaryRoute = SummaryRoute.OnDevice
        var fallbackFlow: Flow<DomainResult<SummaryStreamEvent>> = flowOf()
        var cloudFlow: Flow<DomainResult<String>> = flowOf()

        override suspend fun ensureReady(onProgress: (Float) -> Unit): DomainResult<Boolean> {
            ensureReadyCalls++
            return try {
                DomainResult.Success(ensureReadyHandler(onProgress))
            } catch (e: Throwable) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                DomainResult.Failure(DomainError.Unknown(e.message))
            }
        }

        override fun chooseRoute(
            text: String,
            nanoReady: Boolean,
            cloudAllowed: Boolean,
        ): SummaryRoute = routeResult

        override fun summarizeWithFallback(
            text: String,
            cloudAllowed: Boolean,
        ): Flow<DomainResult<SummaryStreamEvent>> {
            fallbackCalls++
            return fallbackFlow
        }

        override fun summarizeInCloud(text: String): Flow<DomainResult<String>> {
            cloudCalls++
            return cloudFlow
        }

        override fun close() {
            closed = true
        }
    }
}
