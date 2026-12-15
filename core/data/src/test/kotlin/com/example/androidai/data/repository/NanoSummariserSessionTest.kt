package com.example.androidai.data.repository

import app.cash.turbine.test
import com.example.androidai.data.model.Event
import com.example.androidai.data.network.NetworkChecker
import com.example.androidai.domain.common.DomainError
import com.example.androidai.domain.common.DomainResult
import com.example.androidai.domain.model.SummaryRoute
import com.example.androidai.domain.model.SummaryStreamEvent
import com.example.androidai.fakes.TestCoroutineDispatchers
import com.google.mlkit.genai.common.GenAiException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class NanoSummariserSessionTest {

    @Test
    fun `ensureReady forwards progress and returns success`() = runTest {
        val dispatchers = TestCoroutineDispatchers(kotlinx.coroutines.test.StandardTestDispatcher(testScheduler))
        val client = FakeNanoSummarizerClient(
            ensureReadyImpl = { onProgress ->
                onProgress(0.42f)
                onProgress(1f)
                true
            },
        )
        val session = NanoSummariserSession(client, dispatchers, NetworkChecker.ALWAYS_ONLINE)
        val reported = mutableListOf<Float>()

        val result = session.ensureReady { reported += it }

        assertEquals(DomainResult.Success(true), result)
        assertEquals(listOf(0.42f, 1f), reported)
    }

    @Test
    fun `ensureReady maps error to friendly DomainResult Failure and rethrows CancellationException`() = runTest {
        val dispatchers = TestCoroutineDispatchers(kotlinx.coroutines.test.StandardTestDispatcher(testScheduler))
        val failingSession = NanoSummariserSession(
            FakeNanoSummarizerClient(
                ensureReadyImpl = { throw GenAiException("Download error", null, GenAiException.ErrorCode.BUSY) },
            ),
            dispatchers,
            NetworkChecker.ALWAYS_ONLINE,
        )

        val failure = failingSession.ensureReady {}
        assertTrue(failure is DomainResult.Failure)
        assertTrue((failure as DomainResult.Failure).error.message?.isNotBlank() == true)

        val cancellingSession = NanoSummariserSession(
            FakeNanoSummarizerClient(
                ensureReadyImpl = { throw CancellationException("cancelled") },
            ),
            dispatchers,
            NetworkChecker.ALWAYS_ONLINE,
        )
        var cancelled = false
        try {
            cancellingSession.ensureReady {}
        } catch (_: CancellationException) {
            cancelled = true
        }
        assertTrue(cancelled)
    }

    @Test
    fun `chooseRoute maps Router routes to domain SummaryRoute`() {
        val dispatchers = TestCoroutineDispatchers()
        val session = NanoSummariserSession(FakeNanoSummarizerClient(), dispatchers, NetworkChecker.ALWAYS_ONLINE)

        assertEquals(
            SummaryRoute.Blocked("Too short. Paste more text."),
            session.chooseRoute("short", nanoReady = true, cloudAllowed = true),
        )
        assertEquals(
            SummaryRoute.OnDevice,
            session.chooseRoute("a".repeat(400), nanoReady = true, cloudAllowed = true),
        )
        assertEquals(
            SummaryRoute.Cloud("No Gemini Nano on this phone"),
            session.chooseRoute("a".repeat(400), nanoReady = false, cloudAllowed = true),
        )
        assertEquals(
            SummaryRoute.Cloud("Too long for on-device"),
            session.chooseRoute("a".repeat(14_004), nanoReady = true, cloudAllowed = true),
        )
        assertEquals(
            SummaryRoute.Blocked("No Gemini Nano on this phone, and the cloud is off."),
            session.chooseRoute("a".repeat(400), nanoReady = false, cloudAllowed = false),
        )
    }

    @Test
    fun `summarizeWithFallback maps Source Piece Reset and errors`() = runTest {
        val dispatchers = TestCoroutineDispatchers(kotlinx.coroutines.test.StandardTestDispatcher(testScheduler))
        val client = FakeNanoSummarizerClient(
            fallbackFlow = flowOf(
                Event.Source("On this phone · Gemini Nano"),
                Event.Piece("* Partial"),
                Event.Reset,
                Event.Source("Cloud · Gemini Nano was busy"),
                Event.Piece("* Final bullet"),
            ),
        )
        val session = NanoSummariserSession(client, dispatchers, NetworkChecker.ALWAYS_ONLINE)

        session.summarizeWithFallback("a".repeat(400), cloudAllowed = true).test {
            assertEquals(DomainResult.Success(SummaryStreamEvent.Source("On this phone · Gemini Nano")), awaitItem())
            assertEquals(DomainResult.Success(SummaryStreamEvent.Piece("* Partial")), awaitItem())
            assertEquals(DomainResult.Success(SummaryStreamEvent.Reset), awaitItem())
            assertEquals(DomainResult.Success(SummaryStreamEvent.Source("Cloud · Gemini Nano was busy")), awaitItem())
            assertEquals(DomainResult.Success(SummaryStreamEvent.Piece("* Final bullet")), awaitItem())
            awaitComplete()
        }
    }

    @Test
    fun `summarizeWithFallback maps GenAiException to friendly DomainResult Failure`() = runTest {
        val dispatchers = TestCoroutineDispatchers(kotlinx.coroutines.test.StandardTestDispatcher(testScheduler))
        val client = FakeNanoSummarizerClient(
            fallbackFlow = flow {
                throw GenAiException("Blocked", null, GenAiException.ErrorCode.BACKGROUND_USE_BLOCKED)
            },
        )
        val session = NanoSummariserSession(client, dispatchers, NetworkChecker.ALWAYS_ONLINE)

        session.summarizeWithFallback("a".repeat(400), cloudAllowed = true).test {
            val item = awaitItem()
            assertTrue(item is DomainResult.Failure)
            assertTrue((item as DomainResult.Failure).error.message?.isNotBlank() == true)
            awaitComplete()
        }
    }

    @Test
    fun `summarizeInCloud returns Network error when offline and streams when online`() = runTest {
        val dispatchers = TestCoroutineDispatchers(kotlinx.coroutines.test.StandardTestDispatcher(testScheduler))
        val offlineSession = NanoSummariserSession(
            FakeNanoSummarizerClient(),
            dispatchers,
            NetworkChecker { true },
        )
        offlineSession.summarizeInCloud("a".repeat(400)).test {
            val item = awaitItem()
            assertTrue(item is DomainResult.Failure)
            assertTrue((item as DomainResult.Failure).error is DomainError.Network)
            awaitComplete()
        }

        val onlineSession = NanoSummariserSession(
            FakeNanoSummarizerClient(cloudFlow = flowOf("* Bullet 1", "* Bullet 2")),
            dispatchers,
            NetworkChecker.ALWAYS_ONLINE,
        )
        onlineSession.summarizeInCloud("a".repeat(400)).test {
            assertEquals(DomainResult.Success("* Bullet 1"), awaitItem())
            assertEquals(DomainResult.Success("* Bullet 2"), awaitItem())
            awaitComplete()
        }

        val failingOnlineSession = NanoSummariserSession(
            FakeNanoSummarizerClient(cloudFlow = flow { throw IOException("socket closed") }),
            dispatchers,
            NetworkChecker.ALWAYS_ONLINE,
        )
        failingOnlineSession.summarizeInCloud("a".repeat(400)).test {
            val item = awaitItem()
            assertTrue(item is DomainResult.Failure)
            assertTrue((item as DomainResult.Failure).error is DomainError.Network)
            awaitComplete()
        }
    }

    @Test
    fun `close delegates to underlying client`() {
        val client = FakeNanoSummarizerClient()
        val session = NanoSummariserSession(client, TestCoroutineDispatchers(), NetworkChecker.ALWAYS_ONLINE)

        session.close()

        assertTrue(client.closed)
    }

    private class FakeNanoSummarizerClient(
        private val ensureReadyImpl: suspend ((Float) -> Unit) -> Boolean = { true },
        private val fallbackFlow: Flow<Event> = flowOf(),
        private val cloudFlow: Flow<String> = flowOf(),
    ) : NanoSummarizerClient {
        var closed: Boolean = false

        override suspend fun ensureReady(onProgress: (Float) -> Unit): Boolean =
            ensureReadyImpl(onProgress)

        override fun summarizeWithFallback(text: String, cloudAllowed: Boolean): Flow<Event> =
            fallbackFlow

        override fun summarizeInCloud(text: String): Flow<String> = cloudFlow

        override fun close() {
            closed = true
        }
    }
}
